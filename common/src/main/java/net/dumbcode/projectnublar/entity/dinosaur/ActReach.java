package net.dumbcode.projectnublar.entity.dinosaur;

import net.dumbcode.projectnublar.entity.dinosaur.ai.util.MoveOperation;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.LoadedLine;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The one test of whether an animal can eat, drink or bite something where it stands. The thing is
 * in the reach of the act, it lies before the mouth, and nothing that stops the body lies between.
 * It decides whether an animal walks to its food at all, and whether a sip, a bite or a share
 * counts in its tick.
 *
 * <p>Cost: the reach of the act first, then a few block reads. The server's only.
 */
public final class ActReach {
    /**
     * How far to each side of the facing an animal eats, drinks and bites, in degrees (a guess).
     */
    public static final double HALF_ANGLE = 40;

    /** The half angle of an act that has no direction: a young that follows its adult. */
    public static final double ANY_SIDE = 180;

    /**
     * The reach to food in a block, for a body that covers one block column: 2 blocks from the side
     * of the body to the middle of the block, so the width of the species does not count against
     * it.
     */
    private static final double FOOD_BLOCKS = 2;

    /**
     * What each further block column of the body adds to that reach, in blocks: the walk of a wide
     * body ends farther away. The path search calls the spot beside the food reached half the
     * columns of the body before it ({@code FenceAwareNavigation.reachRange}), and a path ends up
     * to half a block before its last place. So the side of a body two columns wide can stay 2.5
     * blocks from the middle of a feeder.
     */
    private static final double FOOD_BLOCKS_PER_COLUMN = 0.5;

    /**
     * The mouth goes over what is this high at the feet, in blocks (a guess): food on the ground
     * behind a slab is in reach.
     */
    private static final double LOW_BLOCKS = 0.5;

    /** A block and the 2 pixels by which a floor of mud or a path is lower than a full block. */
    private static final double ONE_UP_BLOCKS = 1.125;

    /**
     * The way of the mouth stays this far from the blocks that it goes along, in blocks (a guess):
     * above a slab, inside the column of its goal, and above a lily pad on the water.
     */
    private static final double CLEARANCE = 0.1;

    /**
     * A place this near to the middle of the feet lies in no direction, in blocks (a guess). An
     * animal that others push to and fro at its food keeps such a spot.
     */
    private static final double NO_DIRECTION = 0.25;

    private ActReach() {
        throw new AssertionError("No ActReach instances");
    }

    /**
     * The act's own test of distance and height, as it is today. Made once per walk, never per
     * tick.
     */
    @FunctionalInterface
    public interface Reach {
        /**
         * Returns whether the animal would be near enough somewhere, at a height that it reaches.
         *
         * @param animal the animal
         * @param feet the place of its feet
         */
        boolean holds(Dinosaur animal, Vec3 feet);

        /** Returns whether the animal is near enough where it is. */
        default boolean holds(Dinosaur animal) {
            return this.holds(animal, animal.position());
        }
    }

    /**
     * What an animal wants to act on. The block that holds the place does not count as a wall: it
     * is the feeder, the plant or the water itself.
     *
     * @param place where it is; the middle of a block for a feeder, a plant and water
     * @param reach the act's own reach
     * @param halfAngle how far from the facing of the body it may lie, in degrees to each side
     */
    public record Aim(Vec3 place, Reach reach, double halfAngle) {
        /** Returns this aim at the place where its thing is now: an item can move. */
        public Aim at(Vec3 now) {
            return now.equals(this.place) ? this : new Aim(now, this.reach, this.halfAngle);
        }
    }

    /**
     * Returns the reach of an animal to food in a block, a feeder or a plant: from the side of its
     * body to the middle of the block, in blocks.
     */
    public static double foodBlocks(Dinosaur animal) {
        int columns = BodyFit.cells(animal.bodyBox().width());
        return FOOD_BLOCKS + FOOD_BLOCKS_PER_COLUMN * (columns - 1);
    }

    /**
     * Returns whether an animal can do an act where it stands and as it faces now. One that rides,
     * as in a boat, cannot turn: it reaches its food and its water on any side.
     *
     * @param animal the animal
     * @param aim what it wants to act on
     */
    public static boolean canAct(Dinosaur animal, Aim aim) {
        double halfAngle = animal.isPassenger() ? ANY_SIDE : aim.halfAngle();
        return aim.reach().holds(animal) && isBeforeMouth(animal, aim.place(), halfAngle);
    }

    /**
     * Returns whether an animal could act if it stood somewhere and faced its aim. The planner asks
     * this for the places at which a walk to an act can end.
     *
     * @param animal the animal
     * @param aim what it wants to act on
     * @param feet the place of its feet, on a floor
     */
    public static boolean canActFrom(Dinosaur animal, Aim aim, Vec3 feet) {
        return aim.reach().holds(animal, feet) && isWayFree(animal, feet, aim.place(), ANY_SIDE);
    }

    /**
     * Returns whether the mouth of an animal gets to a place, whatever the distance: the animal has
     * the ground under it, the place lies before it, and the way is free. An act with a reach of
     * its own asks {@link #canAct}.
     *
     * @param animal the animal
     * @param place the place; its block does not count as a wall
     * @param halfAngle how far from the facing of the body it may lie, in degrees to each side
     */
    public static boolean isBeforeMouth(Dinosaur animal, Vec3 place, double halfAngle) {
        return isOnItsFloor(animal) && isWayFree(animal, animal.position(), place, halfAngle);
    }

    /**
     * Returns whether the mouth of an animal comes to a block from above where the animal stands:
     * it is a whole block of the ground, and its top is not above the way of the mouth. So it is
     * out of reach while another block shuts its top ({@link #isShutBy}). A plant on the ground and
     * a block that lies higher are eaten from the side.
     *
     * @param animal the animal
     * @param goal the place of the block
     * @param state the block
     */
    public static boolean isEatenFromAbove(Dinosaur animal, BlockPos goal, BlockState state) {
        return state.isCollisionShapeFullBlock(animal.level(), goal)
                && mouthY(animal, animal.getY(), goal.getY() + 0.5) >= goal.getY() + 1;
    }

    /**
     * Returns whether a block shuts the top of the block below it: the mouth gets down to that one
     * on no side, with the same test that stops it in {@link #canAct}. A plant, a carpet and a
     * torch leave it open. It reads no block.
     *
     * @param level the blocks
     * @param above the place of the block that may shut the top; it must be loaded
     * @param state that block
     * @param filter what blocks are for the body
     */
    public static boolean isShutBy(
            BlockGetter level, BlockPos above, BlockState state, BlockFilter filter) {
        if (state.isAir()) {
            return false;
        }
        for (int corner = 0; corner < 4; corner++) {
            double x = above.getX() + ((corner & 1) == 0 ? CLEARANCE : 1 - CLEARANCE);
            double z = above.getZ() + ((corner & 2) == 0 ? CLEARANCE : 1 - CLEARANCE);
            Vec3 from = new Vec3(x, above.getY() + LOW_BLOCKS + CLEARANCE, z);
            Vec3 to = new Vec3(x, above.getY() + CLEARANCE, z);
            if (!stopsMouth(level, above, state, filter, from, to)) {
                return false;
            }
        }
        return true;
    }

    /** Whether a place lies before the mouth of an animal at some feet, and the way is free. */
    private static boolean isWayFree(Dinosaur animal, Vec3 feet, Vec3 place, double halfAngle) {
        double x = place.x - feet.x;
        double z = place.z - feet.z;
        double distance = Math.sqrt(x * x + z * z);
        // The yaw of the animal can lie far from its body until it walks; a player sees the body.
        double yaw = Math.toRadians(animal.yBodyRot);
        double facingX = -Math.sin(yaw);
        double facingZ = Math.cos(yaw);
        if (distance > NO_DIRECTION) {
            if (halfAngle >= ANY_SIDE) {
                facingX = x / distance;
                facingZ = z / distance;
            } else if (x * facingX + z * facingZ < distance * Math.cos(Math.toRadians(halfAngle))) {
                return false;
            }
        }
        return isWayFree(animal, feet, place, distance, facingX, facingZ);
    }

    /**
     * Whether the animal is on a floor or in water, and not on its way to another one. A step down
     * in a run is no fall.
     */
    private static boolean isOnItsFloor(Dinosaur animal) {
        MoveOperation operation = animal.moveOperation();
        return operation != MoveOperation.JUMP
                && operation != MoveOperation.CLIMB_OUT
                && animal.fallDistance <= BodyFit.STEP_HEIGHT;
    }

    /**
     * Whether the way of the mouth is free: at one height from the middle of the body's front
     * through the place of the head to the column of the goal, and there up or down to its block. A
     * goal nearer than the head has the straight way. When the block of the goal begins above a
     * body lower than one block, it stands on another block, so there the way goes up before its
     * column and then in. A block more than one above the floor is on another floor.
     */
    private static boolean isWayFree(
            Dinosaur animal,
            Vec3 feet,
            Vec3 place,
            double distance,
            double facingX,
            double facingZ) {
        BlockPos goal = BlockPos.containing(place);
        double x = feet.x;
        double z = feet.z;
        double top = feet.y + animal.bodyBox().height();
        double y = mouthY(animal, feet.y, place.y);
        boolean isAbove = goal.getY() >= top && goal.getY() <= feet.y + ONE_UP_BLOCKS;
        double front = Math.min(animal.getBbWidth() / 2, distance);
        Vec3 from = new Vec3(x + facingX * front, y, z + facingZ * front);
        // Not to its middle: a line to the middle can cut the corner of a niche.
        Vec3 to = new Vec3(insideColumn(x, goal.getX()), y, insideColumn(z, goal.getZ()));
        double ratio = BodyMass.sizeRatio(animal);
        double nose = animal.bodySpine().noseReach() * (Double.isNaN(ratio) ? 1 : ratio);
        if (distance > nose) {
            Vec3 head = new Vec3(x + facingX * nose, y, z + facingZ * nose);
            head = isAbove ? beforeColumn(from, head, goal) : head;
            if (!isLineFree(animal, from, head, goal)) {
                return false;
            }
            from = head;
        }
        if (isAbove) {
            Vec3 before = beforeColumn(from, to, goal);
            Vec3 up = new Vec3(before.x, goal.getY() + CLEARANCE, before.z);
            return isLineFree(animal, from, before, goal)
                    && isLineFree(animal, before, up, goal)
                    && isLineFree(animal, up, new Vec3(to.x, up.y, to.z), goal);
        }
        double end = Mth.clamp(y, goal.getY() - CLEARANCE, goal.getY() + 1 + CLEARANCE);
        return isLineFree(animal, from, to, goal)
                && isLineFree(animal, to, new Vec3(to.x, end, to.z), goal);
    }

    /** Returns the height of the level way of the mouth to a place, for an animal at some feet. */
    private static double mouthY(Dinosaur animal, double feetY, double placeY) {
        double low = Math.max(placeY, feetY + LOW_BLOCKS) + CLEARANCE;
        return Math.min(low, feetY + animal.bodyBox().height());
    }

    private static double insideColumn(double place, int block) {
        return Mth.clamp(place, block + CLEARANCE, block + 1 - CLEARANCE);
    }

    /** Returns the last place of a level line before the column of a block, else its end. */
    private static Vec3 beforeColumn(Vec3 from, Vec3 to, BlockPos block) {
        double x = shareBefore(from.x, to.x, block.getX());
        double z = shareBefore(from.z, to.z, block.getZ());
        double share = Math.max(x, z) - CLEARANCE / Math.max(from.distanceTo(to), CLEARANCE);
        return from.lerp(to, Mth.clamp(share, 0, 1));
    }

    /** Returns the share of a line at which one of its two axes is level with a block. */
    private static double shareBefore(double from, double to, int block) {
        double side = Mth.clamp(from, block, block + 1);
        double way = side - from;
        if (way == 0) {
            return 0;
        }
        // Beyond the end: the line does not come so far.
        return way * (to - from) <= 0 ? 2 : way / (to - from);
    }

    /** Whether nothing stops the mouth between two places. Land that is not loaded stops it. */
    private static boolean isLineFree(Dinosaur animal, Vec3 from, Vec3 to, BlockPos goal) {
        BlockFilter filter = animal.blockFilter();
        return LoadedLine.isFree(
                animal.level(),
                from,
                to,
                (level, cell) ->
                        !cell.equals(goal) && isStopped(level, cell, goal, filter, from, to));
    }

    /** Whether the line is stopped in a cell, by its block or by a taller one below it. */
    private static boolean isStopped(
            BlockGetter level,
            BlockPos cell,
            BlockPos goal,
            BlockFilter filter,
            Vec3 from,
            Vec3 to) {
        if (stopsMouth(level, cell, filter, from, to)) {
            return true;
        }
        BlockPos below = cell.below();
        return !below.equals(goal)
                && isTall(level, below, filter)
                && stopsMouth(level, below, filter, from, to);
    }

    /** Whether a block can stop a body in the cell above it: a fence, a wall and a closed gate. */
    private static boolean isTall(BlockGetter level, BlockPos pos, BlockFilter filter) {
        BlockState state = level.getBlockState(pos);
        // Most blocks of a floor.
        if (state.isAir() || state.isCollisionShapeFullBlock(level, pos)) {
            return false;
        }
        VoxelShape shape = BlockReads.shape(level, pos, state, filter);
        return !shape.isEmpty()
                && (shape.max(Direction.Axis.Y) > 1 || BlockReads.isFenceLike(level, pos));
    }

    /**
     * Whether the line meets the shape of a block. A fence has its whole cell; an open gate none.
     */
    private static boolean stopsMouth(
            BlockGetter level, BlockPos cell, BlockFilter filter, Vec3 from, Vec3 to) {
        return stopsMouth(level, cell, level.getBlockState(cell), filter, from, to);
    }

    private static boolean stopsMouth(
            BlockGetter level,
            BlockPos cell,
            BlockState state,
            BlockFilter filter,
            Vec3 from,
            Vec3 to) {
        if (state.isAir()) {
            return false;
        }
        VoxelShape shape = BlockReads.shape(level, cell, state, filter);
        return !shape.isEmpty()
                && (shape.clip(from, to, cell) != null || BlockReads.isFenceLike(state));
    }
}
