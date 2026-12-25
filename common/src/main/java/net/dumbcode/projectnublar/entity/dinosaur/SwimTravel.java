package net.dumbcode.projectnublar.entity.dinosaur;

import java.util.function.Predicate;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.BodyProfile;
import net.dumbcode.projectnublar.api.dinosaur.MassRules;
import net.dumbcode.projectnublar.api.dinosaur.WaterMotion;
import net.dumbcode.projectnublar.api.dinosaur.WaterMotion.Column;
import net.dumbcode.projectnublar.api.dinosaur.WaterMotion.FloatState;
import net.dumbcode.projectnublar.api.dinosaur.WaterMotion.Mode;
import net.dumbcode.projectnublar.api.dinosaur.WaterMotion.Surface;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.config.SpeciesCoreConfig;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.BodyFit;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * How a dinosaur moves in water (F2.1, BD-15): its water mode, the swim step, and the things on the
 * water that it breaks or pushes away.
 *
 * <p>An animal wades as it walks on land, a little slower. In deeper water it swims: vanilla moves
 * it to the sides, and {@link WaterMotion} holds it at its waterline, with no gravity and no jump.
 * The server calls this from {@link Dinosaur#baseTick} and {@link Dinosaur#travel}. The game thread
 * only.
 */
public final class SwimTravel {
    /** How far beside its box an animal in water breaks covers, in blocks (a guess). */
    public static final double COVER_REACH = 0.3;

    /** What a boat with nobody in it gets from a big swimmer, in blocks per tick (start value). */
    public static final double BOAT_PUSH = 0.05;

    /** The ticks between two probes of an animal that stays in one block. */
    private static final int PROBE_TICKS = 4;

    /** A vertical motion that changed by more than this came from outside, such as a hit. */
    private static final double PUSH_TOLERANCE = 1.0E-4;

    /** Vanilla takes a slower motion on an axis for none ({@code LivingEntity.aiStep}). */
    private static final double VANILLA_STILL = 0.003;

    /** What rounding leaves of a side distance of 0, in blocks. */
    private static final double ROUNDING = 1.0E-6;

    private static final Identifier WADING =
            Identifier.fromNamespaceAndPath(Constants.MODID, "wading");

    private SwimTravel() {
        throw new AssertionError("No SwimTravel instances");
    }

    // The mode.

    /**
     * Sets the water mode for this tick. Call it after vanilla has looked for water at the body and
     * before the animal chooses its motion.
     *
     * <p>An animal that rides has the mode {@code LAND}. The mode does not change while the animal
     * climbs out, and it stays {@code UNSET} while the animal has no height yet.
     */
    static void updateMode(Dinosaur animal) {
        State state = animal.water();
        if (animal.isPassenger()) {
            setMode(animal, Mode.LAND);
            return;
        }
        boolean isInWater = animal.isInWater();
        if ((state.mode == Mode.LAND && !isInWater) || animal.isClimbingOut()) {
            return;
        }
        double height = BodyMass.heightBlocks(animal);
        if (Double.isNaN(height)) {
            return;
        }

        BodyProfile body = BodyMass.profile(animal);
        double entry = WaterMotion.swimEntryDepth(body.wadeShare(), height);
        BlockPos feet = animal.blockPosition();
        // With its water gone the animal must fall in this tick, so that probe does not wait.
        if (!isInWater || !feet.equals(state.probedFeet) || isProbeTick(animal)) {
            state.probedFeet = feet;
            state.column =
                    WaterProbe.probe(
                            animal.level(),
                            feet,
                            entry,
                            height,
                            ThinCover.readAsAir(animal),
                            animal.blockFilter());
        }
        SpeciesCoreConfig config = NublarConfig.species();
        double exit =
                WaterMotion.exitDepth(
                        entry,
                        config.exitGapShare(),
                        config.exitGapMinBlocks(),
                        body.waterline() * height);
        setMode(
                animal,
                WaterMotion.nextMode(
                        state.mode, state.column, entry, exit, animal.onGround(), height));
    }

    private static boolean isProbeTick(Dinosaur animal) {
        return (animal.tickCount + animal.getId()) % PROBE_TICKS == 0;
    }

    /**
     * The one writer of the mode and of all that follows from it: the wading speed, the synced swim
     * flag and the start of a swim. The first mode after a load is always a change, so a swim flag
     * from the save does not stay on for an animal whose water is gone.
     */
    private static void setMode(Dinosaur animal, Mode mode) {
        State state = animal.water();
        if (mode == state.mode) {
            return;
        }
        if (state.mode == Mode.WADE) {
            speedOf(animal).removeModifier(WADING);
        }
        state.mode = mode;
        if (mode == Mode.WADE) {
            speedOf(animal).addOrUpdateTransientModifier(wadingModifier());
        } else if (mode == Mode.SWIM) {
            // The body goes on at the speed at which it came into the water.
            state.floating.velocity = animal.getDeltaMovement().y;
            state.floating.lastVy = state.floating.velocity;
            state.lastMotion = Vec3.ZERO;
        }
        animal.getEntityData().set(Dinosaur.IS_SWIMMING_STATE, mode == Mode.SWIM);
    }

    private static AttributeInstance speedOf(Dinosaur animal) {
        AttributeInstance speed = animal.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) {
            throw new IllegalStateException(animal + " has no movement speed");
        }
        return speed;
    }

    private static AttributeModifier wadingModifier() {
        double factor = MassRules.attributeFactor(NublarConfig.species().wadeSpeedShare());
        return new AttributeModifier(
                WADING, factor - 1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    // The swim step.

    /**
     * Moves a swimming animal for one tick, with one move. To the sides it is vanilla's movement in
     * water at the pace of a walk ({@link #calmStroke}) times the swim factor. Up and down it is
     * one step of {@link WaterMotion#nextFloat} to the waterline.
     *
     * <p>Vanilla steps up only from the ground. A swimmer that is at a ledge steps up as well, but
     * not onto one above the surface: out of the water it goes by the climb-out.
     *
     * @param input the wanted motion of the animal, as {@link Dinosaur#travel} gets it
     */
    static void swim(Dinosaur animal, Vec3 input) {
        State state = animal.water();
        double factor = state.swimFactor;
        Vec3 stroke = calmStroke(animal, input);
        Vec3 before = motionBefore(animal, state, stroke);
        double rise = nextRise(animal, state, before.y);

        // Vanilla adds the input to the motion, so both take the factor, and the rest gives it
        // back.
        Vec3 motion = new Vec3(before.x * factor, rise, before.z * factor);
        breakCovers(animal, motion);
        animal.setDeltaMovement(motion);
        if (animal.horizontalCollision) {
            animal.setOnGround(true);
        }
        state.stepLimit = stepLimit(state.column, animal.getY());
        animal.travelInWaterWithNoGravity(new Vec3(stroke.x * factor, 0, stroke.z * factor));
        state.stepLimit = Double.POSITIVE_INFINITY;

        Vec3 left = animal.getDeltaMovement();
        if (animal.verticalCollision) {
            // At a wall vanilla's rest can be its hop out of the water, and not what a floor or a
            // roof left: the climb-out does that here.
            rise = animal.horizontalCollision ? 0 : left.y;
            state.floating.velocity = rise;
        }
        state.lastMotion = new Vec3(left.x / factor, rise, left.z / factor);
        animal.setDeltaMovement(state.lastMotion);
        state.floating.lastVy = Math.abs(rise) < VANILLA_STILL ? 0 : rise;
    }

    /**
     * The wanted motion, but not faster than a walk. On land a chase has a higher speed modifier;
     * in the water only the swim factor makes an animal faster.
     */
    private static Vec3 calmStroke(Dinosaur animal, Vec3 input) {
        double walk = speedOf(animal).getValue();
        double wanted = input.horizontalDistance();
        return wanted > walk ? input.scale(walk / wanted) : input;
    }

    /**
     * The motion at the start of this tick, with the slow motion to the sides that vanilla took
     * away. One stroke of a dinosaur is often slower than that limit, so without it the animal
     * would start from rest in each tick.
     */
    private static Vec3 motionBefore(Dinosaur animal, State state, Vec3 input) {
        Vec3 now = animal.getDeltaMovement();
        if (input.x == 0 && input.z == 0) {
            return now;
        }
        return new Vec3(
                keepSlow(now.x, state.lastMotion.x), now.y, keepSlow(now.z, state.lastMotion.z));
    }

    private static double keepSlow(double now, double last) {
        return now == 0 && Math.abs(last) < VANILLA_STILL ? last : now;
    }

    /** How far up a swimmer may step: to the surface, or with no surface in reach, any step. */
    private static double stepLimit(Column column, double feetY) {
        return column.surface() == Surface.SUBMERGED
                ? Double.POSITIVE_INFINITY
                : column.surfaceY() - feetY;
    }

    /** The vertical motion of this tick. A push from outside is the new speed of the float step. */
    private static double nextRise(Dinosaur animal, State state, double verticalMotion) {
        FloatState floating = state.floating;
        if (Math.abs(verticalMotion - floating.lastVy) > PUSH_TOLERANCE) {
            floating.velocity = verticalMotion;
        }
        double height = BodyMass.heightBlocks(animal);
        double waterline = BodyMass.profile(animal).waterline();
        double feetY = animal.getY();
        return WaterMotion.nextFloat(
                floating,
                feetY,
                WaterMotion.floatTarget(state.column, feetY, waterline, height),
                waterline,
                height,
                NublarConfig.species().omegaCap());
    }

    // Covers on the water.

    /**
     * Breaks the thin covers on water, such as lily pads, that would stop or carry the body in this
     * tick's move, each with its drop ({@link ThinCover}). With {@code mob_griefing} off, and on a
     * client, none breaks. Call it before the move.
     *
     * <ul>
     *   <li>An animal whose feet are in the block of a cover, because it came from the bank, breaks
     *       the covers under its box and goes into the water.
     *   <li>An animal in water breaks those that its box touches after the move, {@link
     *       #COVER_REACH} to each side. For the height the body counts, with the neck: in deep
     *       water a Brachiosaurus wades with its back under the covers. It looks again only when
     *       its box is over other blocks or its last move hit something.
     * </ul>
     *
     * @param motion the motion of this tick
     */
    static void breakCovers(Dinosaur animal, Vec3 motion) {
        State state = animal.water();
        BlockState atFeet = animal.getInBlockState();
        boolean isInWater = state.mode == Mode.WADE || state.mode == Mode.SWIM;
        if (!isInWater && atFeet.isAir()) {
            return;
        }

        Predicate<BlockState> covers = ThinCover.readAsAir(animal);
        BlockPos feet = animal.blockPosition();
        if (covers.test(atFeet) && BodyFit.isBrokenCover(animal.level(), feet, covers)) {
            breakLayer(animal, cellsUnder(animal.getBoundingBox(), feet.getY()), covers);
        }
        if (!isInWater) {
            return;
        }

        AABB box = animal.getBoundingBox().move(motion).inflate(COVER_REACH, 0, COVER_REACH);
        int coverY = Mth.floor(state.column.waterTopY());
        double bodyTop = box.minY + animal.bodyBox().height();
        if (box.minY >= coverY + 1 || bodyTop <= coverY) {
            return;
        }
        Cells cells = cellsUnder(box, coverY);
        boolean hitSomething =
                animal.horizontalCollision
                        || (animal.verticalCollision && !animal.verticalCollisionBelow);
        if (hitSomething || !cells.equals(state.searchedCells)) {
            state.searchedCells = cells;
            breakLayer(animal, cells, covers);
        }
    }

    private static Cells cellsUnder(AABB box, int y) {
        return new Cells(
                Mth.floor(box.minX),
                Mth.ceil(box.maxX) - 1,
                Mth.floor(box.minZ),
                Mth.ceil(box.maxZ) - 1,
                y);
    }

    private static void breakLayer(Dinosaur animal, Cells cells, Predicate<BlockState> covers) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = cells.minX; x <= cells.maxX; x++) {
            for (int z = cells.minZ; z <= cells.maxZ; z++) {
                pos.set(x, cells.y, z);
                if (BodyFit.isBrokenCover(animal.level(), pos, covers)) {
                    animal.level().destroyBlock(pos.immutable(), true, animal);
                }
            }
        }
    }

    // Boats.

    /**
     * Returns whether an animal goes through the place of an entity: a boat, while the animal wades
     * or swims and is too wide to sit in it. The boat is then not solid for it and does not push
     * it. A smaller animal and an animal on land keep vanilla's rule. Always false on a client,
     * which does not know the mode.
     *
     * @param animal the animal
     * @param other the entity at the animal
     */
    public static boolean pushesPast(Dinosaur animal, Entity other) {
        if (!(other instanceof AbstractBoat boat)) {
            return false;
        }
        Mode mode = animal.waterMode();
        return (mode == Mode.WADE || mode == Mode.SWIM) && isTooWideFor(animal, boat);
    }

    /**
     * Returns whether the body of an animal is too wide for a boat. Vanilla's {@code
     * AbstractBoat.hasEnoughSpaceFor} compares the box by which the animal walks, which can be
     * narrower than its body.
     */
    static boolean isTooWideFor(Dinosaur animal, AbstractBoat boat) {
        return animal.bodyBox().width() >= boat.getBbWidth();
    }

    /**
     * Pushes a boat with nobody in it away from an animal and to the side of its body, so that it
     * drifts out of the way: to the side where the boat is, or to the right when it is straight
     * ahead. A boat with somebody in it does not move.
     */
    static void shoveBoat(Dinosaur animal, AbstractBoat boat) {
        if (boat.isVehicle()) {
            return;
        }
        double yaw = Math.toRadians(animal.yBodyRot);
        Vec3 side = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw));
        Vec3 away = boat.position().subtract(animal.position()).horizontal();
        if (away.dot(side) < -ROUNDING) {
            side = side.reverse();
        }
        boat.push(away.normalize().add(side).normalize().scale(BOAT_PUSH));
    }

    /** What the water rules of one animal keep between two ticks. Only the tired flag is saved. */
    static final class State {
        private static final Column NOT_PROBED =
                new Column(0, false, Surface.NONE, Double.NaN, Double.NaN, Double.NaN);

        private final FloatState floating = new FloatState();
        private Mode mode = Mode.UNSET;
        private Column column = NOT_PROBED;

        /** The block of the feet at the last probe. */
        private @Nullable BlockPos probedFeet;

        /** The blocks at the last search for covers. */
        private @Nullable Cells searchedCells;

        /** The motion that the last swim step left. */
        private Vec3 lastMotion = Vec3.ZERO;

        /** The highest step of the move that runs now. */
        private double stepLimit = Double.POSITIVE_INFINITY;

        private double swimFactor = 1;

        /** The highest factor since the last calm swim. */
        private double topSwimFactor = 1;

        private boolean tired;

        Mode mode() {
            return mode;
        }

        Column column() {
            return column;
        }

        double stepLimit() {
            return stepLimit;
        }

        double swimFactor() {
            return swimFactor;
        }

        void setSwimFactor(double factor) {
            swimFactor = factor;
            topSwimFactor = factor > 1 ? Math.max(topSwimFactor, factor) : 1;
        }

        double topSwimFactor() {
            return topSwimFactor;
        }

        boolean isTired() {
            return tired;
        }

        void setTired(boolean isTired) {
            tired = isTired;
        }
    }

    /** One layer of blocks. */
    private record Cells(int minX, int maxX, int minZ, int maxZ, int y) {}
}
