package net.dumbcode.projectnublar.entity.dinosaur;

import java.util.function.Predicate;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.BlockReads;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Whether food can come to an animal that is near enough to eat it: a meal at a feeder and one at a
 * carcass ask the same. No full block, fence, wall, gate or electric fence lies on the shortest
 * line between the body and the food. Glass panes, iron bars, slabs and doors let the food through,
 * and so do leaves that the animal goes through (D1115).
 *
 * <p>Cost: the blocks on that line, a few for an animal in eating reach. Ask for the distance
 * first.
 */
public final class FoodWay {
    /**
     * The line ends this part of its length before the food. Else, at a corner of a feeder's block,
     * rounding decides which of the blocks that meet there the line enters last.
     */
    private static final double LINE_END = 1.0E-4;

    private FoodWay() {
        throw new AssertionError("No FoodWay instances");
    }

    /**
     * Returns whether the way to food in a block is free. The line goes to the block and not to its
     * middle, because a line to the middle can cut the corner of a niche.
     *
     * @param animal the animal
     * @param food the block that holds the food, which does not hold it back
     */
    public static boolean isFreeToBlock(Dinosaur animal, BlockPos food) {
        return isFree(animal, new AABB(food), food::equals);
    }

    /**
     * Returns whether the way to a body that the animal eats from is free.
     *
     * @param animal the animal
     * @param food the body, in the same world
     */
    public static boolean isFreeToBody(Dinosaur animal, Entity food) {
        return isFree(animal, food.getBoundingBox(), cell -> false);
    }

    private static boolean isFree(Dinosaur animal, AABB food, Predicate<BlockPos> holdsFood) {
        // From the whole body: a long neck reaches food above the torso.
        AABB body = animal.bodyBoxInWorld();
        BlockFilter filter = animal.blockFilter();
        Vec3 from = nearestPoint(body, food);
        Vec3 to = nearestPoint(food, body).lerp(from, LINE_END);
        return BlockGetter.traverseBlocks(
                from,
                to,
                animal.level(),
                (level, cell) ->
                        !holdsFood.test(cell) && holdsFoodBack(level, cell, filter)
                                ? Boolean.FALSE
                                : null,
                level -> Boolean.TRUE);
    }

    private static boolean holdsFoodBack(BlockGetter level, BlockPos cell, BlockFilter filter) {
        return BlockReads.isFullBlock(level, cell, level.getBlockState(cell), filter)
                || BlockReads.isFenceLike(level, cell);
    }

    /**
     * The point of a box that is nearest to another box: on each axis that the two share, the
     * middle of that part.
     */
    private static Vec3 nearestPoint(AABB box, AABB other) {
        return new Vec3(
                nearest(box, other, Direction.Axis.X),
                nearest(box, other, Direction.Axis.Y),
                nearest(box, other, Direction.Axis.Z));
    }

    private static double nearest(AABB box, AABB other, Direction.Axis axis) {
        double low = Math.max(box.min(axis), other.min(axis));
        double high = Math.min(box.max(axis), other.max(axis));
        if (low <= high) {
            return (low + high) / 2;
        }
        return box.max(axis) < other.min(axis) ? box.max(axis) : box.min(axis);
    }
}
