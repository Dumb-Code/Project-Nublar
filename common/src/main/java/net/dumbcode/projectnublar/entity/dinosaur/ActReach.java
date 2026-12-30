package net.dumbcode.projectnublar.entity.dinosaur;

import net.dumbcode.projectnublar.entity.dinosaur.ai.util.MoveOperation;
import net.minecraft.core.BlockPos;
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
        /** Returns whether the animal is near enough, at a height that it reaches. */
        boolean holds(Dinosaur animal);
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
     * Returns whether an animal can do an act where it stands and as it faces now.
     *
     * @param animal the animal
     * @param aim what it wants to act on
     */
    public static boolean canAct(Dinosaur animal, Aim aim) {
        return aim.reach().holds(animal) && isBeforeMouth(animal, aim.place(), aim.halfAngle());
    }

    /**
     * Returns whether an animal that stands could act as soon as it faces its aim. Such an animal
     * gets no walk and does not give its goal up: its body turns after its look, which the walk
     * sets.
     *
     * <p>TODO(W17, second half): remove this method and all that asks it. Until the planner takes
     * the animal in again from a place that works, no walk ends the wait of an animal that has its
     * food beside or behind it.
     *
     * @param animal the animal
     * @param aim what it wants to act on
     */
    public static boolean needsTurnOnly(Dinosaur animal, Aim aim) {
        return !animal.getNavigation().isInProgress()
                && aim.reach().holds(animal)
                && isBeforeMouth(animal, aim.place(), ANY_SIDE);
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
        if (!isOnItsFloor(animal)) {
            return false;
        }
        double x = place.x - animal.getX();
        double z = place.z - animal.getZ();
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
        return isWayFree(animal, place, distance, facingX, facingZ);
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
     * goal nearer than the head has the straight way.
     */
    private static boolean isWayFree(
            Dinosaur animal, Vec3 place, double distance, double facingX, double facingZ) {
        BlockPos goal = BlockPos.containing(place);
        double x = animal.getX();
        double z = animal.getZ();
        double low = Math.max(place.y, animal.getY() + LOW_BLOCKS) + CLEARANCE;
        double y = Math.min(low, animal.getY() + animal.bodyBox().height());
        double front = Math.min(animal.getBbWidth() / 2, distance);
        Vec3 from = new Vec3(x + facingX * front, y, z + facingZ * front);
        // Not to its middle: a line to the middle can cut the corner of a niche.
        Vec3 to = new Vec3(insideColumn(x, goal.getX()), y, insideColumn(z, goal.getZ()));
        double ratio = BodyMass.sizeRatio(animal);
        double nose = animal.bodySpine().noseReach() * (Double.isNaN(ratio) ? 1 : ratio);
        if (distance > nose) {
            Vec3 head = new Vec3(x + facingX * nose, y, z + facingZ * nose);
            if (!isLineFree(animal, from, head, goal)) {
                return false;
            }
            from = head;
        }
        double end = Mth.clamp(y, goal.getY() - CLEARANCE, goal.getY() + 1 + CLEARANCE);
        return isLineFree(animal, from, to, goal)
                && isLineFree(animal, to, new Vec3(to.x, end, to.z), goal);
    }

    private static double insideColumn(double place, int block) {
        return Mth.clamp(place, block + CLEARANCE, block + 1 - CLEARANCE);
    }

    private static boolean isLineFree(Dinosaur animal, Vec3 from, Vec3 to, BlockPos goal) {
        BlockFilter filter = animal.blockFilter();
        return BlockGetter.traverseBlocks(
                from,
                to,
                animal.level(),
                (level, cell) ->
                        !cell.equals(goal) && stopsMouth(level, cell, filter, from, to)
                                ? Boolean.FALSE
                                : null,
                level -> Boolean.TRUE);
    }

    /**
     * Whether the line meets the shape of a block. A fence has its whole cell; an open gate none.
     */
    private static boolean stopsMouth(
            BlockGetter level, BlockPos cell, BlockFilter filter, Vec3 from, Vec3 to) {
        BlockState state = level.getBlockState(cell);
        if (state.isAir()) {
            return false;
        }
        VoxelShape shape = BlockReads.shape(level, cell, state, filter);
        return !shape.isEmpty()
                && (shape.clip(from, to, cell) != null || BlockReads.isFenceLike(level, cell));
    }
}
