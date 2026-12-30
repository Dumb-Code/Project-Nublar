package net.dumbcode.projectnublar.entity.dinosaur;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.BodyMove;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.MoveOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockCollisions;
import net.minecraft.world.level.CollisionGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * The kick of a swimmer onto a ledge (D384, row B47b): straight up beside the ledge, then level
 * onto it, until the body stands. The whole way is tested before the kick starts ({@link #plan}),
 * so the body never enters a block. One object is one kick.
 *
 * <p>The feet end at most one step above the top of the highest water block. The limit counts from
 * the water and not from the feet, because an adult Tyrannosaurus floats with its feet 3.1 blocks
 * under the surface. A long rise is faster, so that it takes no more ticks than a short one.
 *
 * <p>On a path the ledge can also be a shelf under water that the animal does not reach with one
 * step ({@link LedgeSearch#findLedgeAt}).
 */
public final class ClimbOut implements BodyMove {
    /** The slowest rise in one tick, in blocks (start value). */
    static final double RISE_PER_TICK = 0.5;

    /** The ticks of a rise that is longer than this many ticks of {@link #RISE_PER_TICK}. */
    static final int LONG_RISE_TICKS = 7;

    /** The level move in one tick, in blocks (start value). */
    static final double CROSSING_PER_TICK = 0.2;

    /** The ticks of the longest level move. */
    static final int MAX_CROSSING_TICKS = 3;

    /** The ticks of the longest kick. */
    static final int MAX_TICKS = 10;

    /** The longest level move of a kick, in blocks: 0.6. */
    private static final double KICK_REACH = MAX_CROSSING_TICKS * CROSSING_PER_TICK;

    /**
     * The highest rise, in blocks. A Tyrannosaurus up to 5.3 blocks high gets onto a bank one block
     * over the water. A Brachiosaurus of base height, 12.43 blocks, gets onto no bank, and one
     * under 12.2 blocks onto a bank level with the water block.
     */
    static final double MAX_LIFT = 5.25;

    /** A body stands on a block that is this near under it, in blocks. */
    private static final double STAND_REACH = 0.05;

    /** Two boxes that only touch do not overlap, and two heights this close are equal. */
    static final double TOUCH = 1.0E-7;

    private final Kick kick;
    private int ticks;

    /** Whether the last motion went up. */
    private boolean isRising;

    ClimbOut(Kick kick) {
        this.kick = kick;
    }

    /**
     * A way onto a ledge that was tested.
     *
     * @param ledgeY the height at which the body stands on it
     * @param direction the level direction to the ledge, 1 long
     * @param risePerTick the rise in one tick, in blocks
     * @param liftTicks the ticks of the rise
     * @param crossingTicks the ticks of the level move until the body is over the ledge
     */
    record Kick(
            double ledgeY, Vec3 direction, double risePerTick, int liftTicks, int crossingTicks) {}

    // The test before the kick.

    /** The highest place for the feet after a kick: one step above the highest water block. */
    static double highestFeet(Dinosaur animal) {
        return animal.waterColumn().waterTopY() + animal.maxUpStep();
    }

    /** The highest ledge for a kick from where the animal is now. */
    static double highestLedge(Dinosaur animal) {
        return Math.min(highestFeet(animal), animal.getY() + MAX_LIFT);
    }

    /**
     * Returns whether a kick toward a place is long enough to bring the body over a ledge. The way
     * is longer for one that goes at an angle to the edge.
     *
     * @param animal a swimmer
     * @param ledge the free block on top of the ledge
     * @param aim where the middle of the body goes; its height does not count
     */
    static boolean isInReach(Dinosaur animal, BlockPos ledge, Vec3 aim) {
        return isInReach(animal.getBoundingBox(), ledge, directionTo(animal, aim));
    }

    static boolean isInReach(AABB box, BlockPos ledge, Vec3 direction) {
        AABB over = afterKick(box, direction);
        return over.intersects(
                ledge.getX(),
                over.minY,
                ledge.getZ(),
                ledge.getX() + 1,
                over.maxY,
                ledge.getZ() + 1);
    }

    /** Returns a box after the longest level move of a kick. */
    static AABB afterKick(AABB box, Vec3 direction) {
        return box.move(direction.scale(KICK_REACH)).deflate(TOUCH);
    }

    /** The level direction from an animal to a place, 1 long. */
    private static Vec3 directionTo(Dinosaur animal, Vec3 aim) {
        return new Vec3(aim.x - animal.getX(), 0, aim.z - animal.getZ()).normalize();
    }

    /**
     * Starts the kick toward a place when the way is free and short enough.
     *
     * @param animal a swimmer
     * @param ledge the free block on top of the ledge at that place
     * @param aim where the middle of the body goes; its height does not count
     * @return whether the kick runs now
     */
    static boolean tryKick(Dinosaur animal, BlockPos ledge, Vec3 aim) {
        Kick kick = plan(animal, highestFeet(animal), aim);
        if (kick == null && ledge.getY() < animal.waterColumn().waterTopY()) {
            // Under a low bridge the body has no room that high, but it can have room on the shelf.
            kick = plan(animal, ledge.getY(), aim);
        }
        return kick != null
                && animal.ownMoveControl().request(MoveOperation.CLIMB_OUT, new ClimbOut(kick));
    }

    /** The body climbs with its neck and its head, but it stands by the width of its hitbox. */
    private static @Nullable Kick plan(Dinosaur animal, double highestFeet, Vec3 aim) {
        AABB hitbox = animal.getBoundingBox();
        return plan(
                animal.level(),
                animal,
                hitbox.setMaxY(hitbox.minY + animal.bodyBox().height()),
                highestFeet,
                directionTo(animal, aim),
                ThinCover.readAsAir(animal));
    }

    /**
     * Tests the way of a kick from the place where the body is now: first the way over the ledge
     * with the feet at their highest place, then the time, then the way up.
     *
     * @param level the blocks and the entities
     * @param animal the animal, or {@code null} for none
     * @param box its box now
     * @param highestFeet the highest place for the feet
     * @param direction the level direction to the ledge, 1 long
     * @param readAsAir the blocks that count as air when they lie on water
     * @return the kick, or {@code null} when it cannot get onto the ledge
     */
    static @Nullable Kick plan(
            CollisionGetter level,
            @Nullable Entity animal,
            AABB box,
            double highestFeet,
            Vec3 direction,
            Predicate<BlockState> readAsAir) {
        double highestLift = highestFeet - box.minY;
        AABB raised = box.move(0, highestLift, 0);
        for (int crossing = 1; crossing <= MAX_CROSSING_TICKS; crossing++) {
            AABB over = raised.move(direction.scale(crossing * CROSSING_PER_TICK));
            if (!isFree(level, animal, over, readAsAir)) {
                return null;
            }
            double lift = highestLift - dropToGround(level, animal, over, highestLift, readAsAir);
            // Ground at the feet or below them is the floor of the pond.
            if (lift > TOUCH) {
                double risePerTick = Math.max(RISE_PER_TICK, lift / LONG_RISE_TICKS);
                int liftTicks = Mth.ceil((lift - TOUCH) / risePerTick);
                boolean isPossible =
                        lift <= MAX_LIFT + TOUCH
                                && isFree(level, animal, box.expandTowards(0, lift, 0), readAsAir);
                return isPossible
                        ? new Kick(box.minY + lift, direction, risePerTick, liftTicks, crossing)
                        : null;
            }
        }
        return null;
    }

    private static boolean isFree(
            CollisionGetter level,
            @Nullable Entity animal,
            AABB box,
            Predicate<BlockState> readAsAir) {
        return BodyFit.isFree(level, animal, box.deflate(TOUCH), readAsAir);
    }

    /** How far a box can sink until it meets a block, at most {@code reach}. */
    private static double dropToGround(
            CollisionGetter level,
            @Nullable Entity animal,
            AABB box,
            double reach,
            Predicate<BlockState> readAsAir) {
        BlockCollisions<VoxelShape> blocks =
                new BlockCollisions<>(
                        level,
                        animal,
                        box.expandTowards(0, -reach, 0),
                        false,
                        (pos, shape) ->
                                BodyFit.isBrokenCover(level, pos, readAsAir)
                                        ? Shapes.empty()
                                        : shape);
        List<VoxelShape> ground = new ArrayList<>();
        blocks.forEachRemaining(ground::add);
        return -Shapes.collide(Direction.Axis.Y, box, ground, -reach);
    }

    // The kick, tick by tick.

    @Override
    public @Nullable Vec3 motion(Dinosaur animal) {
        return this.nextMotion(animal.getY());
    }

    /** Up until the feet are level with the ledge, then level toward it. */
    @Nullable
    Vec3 nextMotion(double feetY) {
        if (this.ticks >= MAX_TICKS) {
            return null;
        }
        this.ticks++;
        double lift = this.kick.ledgeY() - feetY;
        this.isRising = lift > TOUCH;
        // The last tick takes the exact rest: feet a rounding error under the ledge hit its side.
        double rise = this.kick.risePerTick();
        return this.isRising
                ? new Vec3(0, lift <= rise + TOUCH ? lift : rise, 0)
                : this.kick.direction().scale(CROSSING_PER_TICK);
    }

    @Override
    public boolean afterMove(Dinosaur animal) {
        if (!this.isRising && this.standsOnGround(animal)) {
            animal.setDeltaMovement(animal.getDeltaMovement().multiply(1, 0, 1));
            return false;
        }
        return this.ticks < MAX_TICKS;
    }

    private boolean standsOnGround(Dinosaur animal) {
        return standsOnGround(
                animal.level(), animal, animal.getBoundingBox(), ThinCover.readAsAir(animal));
    }

    static boolean standsOnGround(
            CollisionGetter level,
            @Nullable Entity animal,
            AABB box,
            Predicate<BlockState> readAsAir) {
        return dropToGround(level, animal, box, STAND_REACH, readAsAir) < STAND_REACH;
    }
}
