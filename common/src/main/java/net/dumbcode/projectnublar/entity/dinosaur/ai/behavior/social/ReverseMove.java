package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import java.util.function.Predicate;
import net.dumbcode.projectnublar.api.dinosaur.WaterMotion;
import net.dumbcode.projectnublar.api.dinosaur.WaterMotion.Mode;
import net.dumbcode.projectnublar.entity.dinosaur.BlockFilter;
import net.dumbcode.projectnublar.entity.dinosaur.BodyMass;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.LabHatchling;
import net.dumbcode.projectnublar.entity.dinosaur.ReverseLimits;
import net.dumbcode.projectnublar.entity.dinosaur.ThinCover;
import net.dumbcode.projectnublar.entity.dinosaur.WaterProbe;
import net.dumbcode.projectnublar.entity.dinosaur.ai.WaterSpots;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.NodeEvaluator;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The walk backward of an animal that makes room before it turns (F2.1, D753): slow, straight back,
 * with the body turned as it was. One object is one reverse.
 *
 * <p>Before each step it tests the place that the step leads to. It never goes into a block, off an
 * edge, into deep water, into a fence, onto another animal or toward a threat, and it stops at once
 * when the next step is not possible. It also ends after {@code movement.reverse.max_blocks} and
 * {@code movement.reverse.max_ticks}, with its braking in them.
 *
 * <p>Cost: in each tick of a reverse one test of the box, one search for entities in it and one
 * block under it, and the blocks in the same space. Nothing for an animal that does not reverse.
 * The server thread only.
 */
public final class ReverseMove implements BodyMove {
    /** What makes an animal walk backward. */
    public enum Trigger {
        /** It leaves the feeder or the water in front of it. */
        DEPARTURE,
        /** It has no room for a tight turn. */
        TIGHT_TURN,
        /** It flees into a dead end. */
        BLOCKED_FLIGHT,
        /** It and other animals hold each other ({@link HoldRing}). */
        RING
    }

    /** The speed of a reverse as a share of the animal's own walk. */
    private static final double SPEED_SHARE = 1.0 / 3;

    /** The part of the animal's acceleration ticks in which the reverse gets its full speed. */
    private static final double SPEED_UP_SHARE = 2.0 / 3;

    /** How near a threat behind the animal stops it, in blocks (start value). */
    private static final double THREAT_BLOCKS = 16;

    /** The cosine of 60 degrees (start value): a block this near to straight ahead is faced. */
    private static final double FACED_COSINE = 0.5;

    /** What vanilla leaves of a fall speed in each tick. */
    private static final double FALL_KEPT = 0.98;

    /** Two boxes that only touch do not overlap. In blocks. */
    private static final double TOUCH = 1.0E-7;

    /** A mate so near behind the animal holds its way back, in blocks (start value). */
    private static final double MATE_BLOCKS = 0.5;

    /** A slower step is none, in blocks per tick. */
    private static final double STILL = 1.0E-5;

    private final Vec3 facing;
    private final Vec3 start;

    /** The block that the animal leaves, at each height, {@code null} for none. */
    private final @Nullable AABB faced;

    private final ReverseLimits limits;

    /** Whether the animal keeps the least gap to the trunks behind it, as on its way ahead. */
    private final boolean keepsGap;

    private final double topSpeed;
    private final int accelerationTicks;

    /** What the speed loses in each tick of the braking. */
    private final double brake;

    private int ticks;
    private double speed;
    private double fallSpeed;

    /** Whether the animal has the space that it wanted, and only slows down. */
    private boolean isBraking;

    private ReverseMove(
            Dinosaur animal,
            Vec3 facing,
            @Nullable BlockPos faced,
            ReverseLimits limits,
            boolean keepsGap) {
        this.facing = facing;
        this.start = animal.position();
        this.faced =
                faced == null
                        ? null
                        : new AABB(faced)
                                .setMinY(Double.NEGATIVE_INFINITY)
                                .setMaxY(Double.POSITIVE_INFINITY);
        this.limits = limits;
        this.keepsGap = keepsGap;
        double attribute = animal.getAttributeValue(Attributes.MOVEMENT_SPEED);
        this.topSpeed = topSpeed(GroundSpeed.groundSpeed(1, attribute));
        this.accelerationTicks = BodyMass.accelerationTicks(animal);
        this.brake = this.topSpeed / BodyMass.brakingTicks(animal);
    }

    // The start and the end.

    /**
     * Starts a reverse when one is possible now. An animal that cannot reverse goes on as before.
     *
     * @param animal the animal, on the server
     * @param trigger why it makes room
     * @param faced the block that it leaves; with {@link Trigger#DEPARTURE} no reverse starts for
     *     {@code null} or for a block that is not in front of the animal
     * @return whether the reverse runs now
     */
    public static boolean tryStart(Dinosaur animal, Trigger trigger, @Nullable BlockPos faced) {
        ReverseLimits limits = ReverseLimits.current();
        if (!limits.areOn()
                || !animal.isReverseReady()
                || !animal.isAlive()
                || !(animal.getMoveControl() instanceof HerdMoveControl control)
                || control.moveOperation() != MoveOperation.NONE) {
            return false;
        }
        Vec3 facing = Vec3.directionFromRotation(0, animal.yBodyRot);
        if (trigger == Trigger.DEPARTURE && (faced == null || !isFaced(animal, facing, faced))) {
            return false;
        }

        boolean keepsGap = trigger == Trigger.RING;
        ReverseMove move = new ReverseMove(animal, facing, faced, limits, keepsGap);
        double firstSpeed = move.isClear(animal) ? 0 : move.nextSpeed(animal);
        if (firstSpeed <= STILL
                || !mayStep(animal, facing, facing.scale(-firstSpeed))
                || !move.hasGapBehind(animal)
                || !control.request(MoveOperation.REVERSE, move)) {
            return false;
        }
        animal.startReverse();
        return true;
    }

    /**
     * Ends the reverse of an animal: it stands, and the time until its next reverse begins. A walk
     * that began during the reverse goes on from here.
     *
     * @param animal an animal that walks backward now
     */
    public static void stop(Dinosaur animal) {
        if (animal.getMoveControl() instanceof HerdMoveControl control) {
            control.end(MoveOperation.REVERSE);
        }
        // With no pull down a body loses the ground for a tick, and in it no path can be planned.
        animal.setDeltaMovement(0, nextFallSpeed(animal, animal.getDeltaMovement().y), 0);
        animal.endReverse();
    }

    // The reverse, tick by tick.

    /** One step back, and down when the ground there is lower. */
    @Override
    public @Nullable Vec3 motion(Dinosaur animal) {
        this.isBraking |= this.isClear(animal);
        this.speed = this.nextSpeed(animal);
        Vec3 step = this.facing.scale(-this.speed);
        if (this.speed <= STILL
                || !mayStep(animal, this.facing, step)
                || !this.hasGapBehind(animal)) {
            stop(animal);
            return null;
        }
        this.ticks++;
        this.fallSpeed = nextFallSpeed(animal, this.fallSpeed);
        return new Vec3(step.x, this.fallSpeed, step.z);
    }

    @Override
    public boolean afterMove(Dinosaur animal) {
        if (animal.verticalCollisionBelow) {
            this.fallSpeed = 0;
        }
        return true;
    }

    /** Returns the fall speed one tick later, as vanilla's gravity has it. */
    static double nextFallSpeed(Dinosaur animal, double fallSpeed) {
        return (fallSpeed - animal.getGravity()) * FALL_KEPT;
    }

    /** Whether the front of the animal is far enough from the block that it leaves. */
    private boolean isClear(Dinosaur animal) {
        return this.faced != null
                && animal.getBoundingBox().distanceToSqr(this.faced)
                        >= this.limits.clearBlocks() * this.limits.clearBlocks();
    }

    private double nextSpeed(Dinosaur animal) {
        double wanted =
                this.isBraking
                        ? this.speed - this.brake
                        : speedUp(this.speed, this.topSpeed, this.accelerationTicks);
        double blocksLeft =
                this.limits.maxBlocks() - this.start.subtract(animal.position()).dot(this.facing);
        double limit =
                speedToStopWithin(blocksLeft, this.limits.maxTicks() - this.ticks, this.brake);
        return Math.min(wanted, limit);
    }

    static double topSpeed(double walkSpeed) {
        return walkSpeed * SPEED_SHARE;
    }

    /** The speed one tick later, on a straight line to the full speed. */
    static double speedUp(double speed, double topSpeed, int accelerationTicks) {
        return Math.min(topSpeed, speed + topSpeed / (accelerationTicks * SPEED_UP_SHARE));
    }

    /**
     * Returns the highest speed of the next tick from which a body stands again inside both limits
     * when each tick after it is slower by {@code brake}.
     */
    static double speedToStopWithin(double blocksLeft, int ticksLeft, double brake) {
        if (blocksLeft <= 0 || ticksLeft <= 0 || brake <= 0) {
            return 0;
        }
        // From speed v the way is v + (v - brake) + ... = v * (v + brake) / (2 * brake).
        double byBlocks = brake * (Math.sqrt(1 + 8 * blocksLeft / brake) - 1) / 2;
        return Math.min(Math.min(byBlocks, blocksLeft), brake * ticksLeft);
    }

    // The test of a step.

    /**
     * Whether a block is in front of the animal; not one beside it or in the column of its feet. An
     * animal that wades drinks from the water at its feet, and can never get clear of it.
     */
    private static boolean isFaced(Dinosaur animal, Vec3 facing, BlockPos block) {
        if (block.getX() == animal.getBlockX() && block.getZ() == animal.getBlockZ()) {
            return false;
        }
        Vec3 way = Vec3.atCenterOf(block).subtract(animal.position()).horizontal();
        return way.dot(facing) > way.length() * FACED_COSINE;
    }

    /** Whether the animal may take a level step now. */
    private static boolean mayStep(Dinosaur animal, Vec3 facing, Vec3 step) {
        boolean isFree =
                !animal.isVehicle()
                        && !animal.isPassenger()
                        && !animal.isEating()
                        && !animal.isDrinking()
                        && !animal.isSitting()
                        && !animal.isResting()
                        && animal.waterMode() != Mode.SWIM;
        if (!isFree || hasThreatBehind(animal, facing)) {
            return false;
        }
        Level level = animal.level();
        AABB box = animal.getBoundingBox().move(step);
        Vec3 middle = box.getCenter();
        BlockFilter filter = animal.blockFilter();
        return !LabHatchling.blocksMove(animal, middle.x, middle.z)
                && BlockReads.isFreeFor(
                        level, animal, box.deflate(TOUCH), ThinCover.readAsAir(animal), filter)
                && BlockReads.fullSupport(level, box, filter)
                && !meetsDanger(animal, box)
                && !entersAnimal(animal, step);
    }

    /**
     * Whether the way straight back keeps the least gap to all herd animals. Only a reverse out of
     * a ring has to: in a lane, where the others are used, mates stand nearer than that.
     */
    private boolean hasGapBehind(Dinosaur animal) {
        if (!this.keepsGap || !(animal.level() instanceof ServerLevel level)) {
            return true;
        }
        LevelBodies bodies = LevelBodies.of(level);
        LevelBodies.Body self = bodies.bodyOf(animal.getUUID());
        return self == null || mayGoBack(bodies, self);
    }

    /** Whether nobody is so near behind a body that it may not go straight back. */
    static boolean mayGoBack(LevelBodies bodies, LevelBodies.Body self) {
        Vec3 facing = Vec3.directionFromRotation(0, self.yaw());
        return bodies.blockerAt(self, -facing.x, -facing.z, HerdMoveControl.GUARD_AHEAD, false)
                == null;
    }

    /** Whether the attack target of the animal or the mob that hurt it is near and behind it. */
    private static boolean hasThreatBehind(Dinosaur animal, Vec3 facing) {
        return isThreatBehind(animal, facing, animal.getTarget())
                || isThreatBehind(animal, facing, animal.getLastHurtByMob());
    }

    private static boolean isThreatBehind(
            Dinosaur animal, Vec3 facing, @Nullable LivingEntity threat) {
        return threat != null
                && threat.isAlive()
                && threat.level() == animal.level()
                && threat.closerThan(animal, THREAT_BLOCKS)
                && isBehind(facing, threat.position().subtract(animal.position()));
    }

    /**
     * Returns whether a step back leads nearer to a place.
     *
     * @param facing the level direction in which the animal looks
     * @param way the way from the animal to the place
     */
    static boolean isBehind(Vec3 facing, Vec3 way) {
        return way.dot(facing) < 0;
    }

    /**
     * Whether the body would go into another animal or a player, or deeper into one that it
     * touches: during a reverse nothing pushes it back. A herd mate at its side, whose box often
     * touches it at a feeder, does not hold it. A small animal at the foot of a step does: the body
     * goes down there, by one block at most ({@link BodyFit#fullSupport}). Two dinosaurs meet with
     * their whole bodies ({@link Dinosaur#bodyBox}), not only with their legs.
     *
     * @param step the step of the animal, level
     */
    private static boolean entersAnimal(Dinosaur animal, Vec3 step) {
        return entersAnimal(animal, step, ReverseMove::isBody);
    }

    /**
     * Returns whether a mate holds the way back of an animal and leaves it soon: it stands right
     * behind the animal, it backs out too or turns where it stands, and its own way back leads
     * away. Of two that back toward each other none waits for the other one.
     */
    static boolean isMateBackingOut(Dinosaur animal) {
        Vec3 facing = Vec3.directionFromRotation(0, animal.yBodyRot);
        return entersAnimal(
                animal,
                facing.scale(-MATE_BLOCKS),
                other ->
                        other instanceof Dinosaur mate
                                && mate.isAlive()
                                && mate.getMoveControl() instanceof HerdMoveControl control
                                && (control.turnsOnPurpose()
                                        || control.moveOperation() == MoveOperation.REVERSE)
                                && isSameWay(facing, mate.yBodyRot));
    }

    /** Whether an animal with this body yaw backs away from one behind which it stands. */
    static boolean isSameWay(Vec3 facing, float bodyYaw) {
        return facing.dot(Vec3.directionFromRotation(0, bodyYaw)) > 0;
    }

    private static boolean entersAnimal(Dinosaur animal, Vec3 step, Predicate<Entity> which) {
        AABB before = animal.bodyBoxInWorld();
        AABB after = before.move(step);
        AABB way = after.setMinY(after.minY - BodyFit.STEP_HEIGHT);
        // Vanilla finds an animal by its hitbox, which can be narrower than its body.
        AABB search =
                way.inflate(HerdSpacing.BODY_BESIDE_HITBOX, 0, HerdSpacing.BODY_BESIDE_HITBOX);
        for (Entity other : animal.level().getEntities(animal, search, which)) {
            AABB body =
                    other instanceof Dinosaur dinosaur
                            ? dinosaur.bodyBoxInWorld()
                            : other.getBoundingBox();
            if (overlap(way, body) > overlap(before, body) + TOUCH) {
                return true;
            }
        }
        return false;
    }

    /**
     * Returns how deep two bodies are in each other: the shortest level way that parts them, in
     * blocks, 0 when they do not touch, also when one is below the other.
     */
    static double overlap(AABB body, AABB other) {
        if (body.minY >= other.maxY || other.minY >= body.maxY) {
            return 0;
        }
        double alongX = Math.min(body.maxX, other.maxX) - Math.max(body.minX, other.minX);
        double alongZ = Math.min(body.maxZ, other.maxZ) - Math.max(body.minZ, other.minZ);
        return Math.max(0, Math.min(alongX, alongZ));
    }

    private static boolean isBody(Entity entity) {
        return entity instanceof LivingEntity && entity.isAlive() && !entity.isSpectator();
    }

    /** Whether a body in a box touches a fence, fire or powder snow, or would swim there. */
    private static boolean meetsDanger(Dinosaur animal, AABB box) {
        BlockPos.MutableBlockPos cell = new BlockPos.MutableBlockPos();
        int topY = Mth.floor(box.maxY - TOUCH);
        int feetY = Mth.floor(box.minY + TOUCH);
        for (int x = Mth.floor(box.minX + TOUCH); x <= Mth.floor(box.maxX - TOUCH); x++) {
            for (int z = Mth.floor(box.minZ + TOUCH); z <= Mth.floor(box.maxZ - TOUCH); z++) {
                if (isColumnDangerous(animal, cell.set(x, topY, z), feetY)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Reads one column from {@code cell} down to the ground: as far under the feet as {@link
     * BodyFit#fullSupport} looks for it, because the body goes down there.
     */
    private static boolean isColumnDangerous(
            Dinosaur animal, BlockPos.MutableBlockPos cell, int feetY) {
        Level level = animal.level();
        BlockFilter filter = animal.blockFilter();
        for (int y = cell.getY(); y > feetY - BodyFit.NODE_GROUND_ROWS; y--) {
            BlockState state = level.getBlockState(cell.setY(y));
            if (state.isAir()) {
                continue;
            }
            if (isDanger(level, cell, state)) {
                return true;
            }
            if (y <= feetY) {
                if (WaterSpots.isWater(state) && isDeep(animal, cell)) {
                    return true;
                }
                if (!BlockReads.shape(level, cell, state, filter).isEmpty()) {
                    return false;
                }
            }
        }
        return false;
    }

    private static boolean isDanger(Level level, BlockPos cell, BlockState state) {
        return BodyFit.isFenceLike(level, cell)
                || NodeEvaluator.isBurningBlock(state)
                || state.is(Blocks.POWDER_SNOW);
    }

    /** Whether the animal would swim in the water at a cell, by the test of its water mode. */
    private static boolean isDeep(Dinosaur animal, BlockPos cell) {
        double height = BodyMass.heightBlocks(animal);
        double entry = WaterMotion.swimEntryDepth(BodyMass.profile(animal).wadeShare(), height);
        WaterMotion.Column column =
                WaterProbe.probe(
                        animal.level(),
                        cell,
                        entry,
                        height,
                        ThinCover.readAsAir(animal),
                        animal.blockFilter());
        return WaterMotion.classify(column, entry) == Mode.SWIM;
    }
}
