package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import net.dumbcode.projectnublar.api.dinosaur.BodySpine;
import net.dumbcode.projectnublar.entity.dinosaur.BlockFilter;
import net.dumbcode.projectnublar.entity.dinosaur.BodyMass;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Node;
import org.jetbrains.annotations.Nullable;

/**
 * What a bend of a path costs a long animal (F2.2). In game a Tyrannosaurus takes the corner where
 * its neck and tail have room, and it still takes a tight corner when that is the only way.
 *
 * <p>A step that turns the heading by more than 45 degrees pays {@value #PRICE} for each end of the
 * body that lies in a solid block after the turn: the tip of the nose and the tip of the tail. It
 * is the price of a step, not of a place, and it is never a wall. Pure: it keeps nothing.
 */
public final class CornerCost {
    /** The price of one end of the body in a solid block (a guess, for the playtest). */
    private static final float PRICE = 4;

    /** An animal that reaches no farther than this, in blocks, turns anywhere. */
    private static final double SHORT_REACH = 2;

    /** The cosine of 45 degrees, a hair lower: a step to a corner turns by exactly 45 degrees. */
    private static final double MAX_FREE_TURN = Math.cos(Math.toRadians(45)) - 1.0E-6;

    private CornerCost() {
        throw new AssertionError("No CornerCost instances");
    }

    /**
     * How far the two ends of a body reach from its middle.
     *
     * @param nose to the tip of the nose, along the heading, in blocks
     * @param tail to the tip of the tail, against the heading, in blocks
     * @param noseHeight the height of the front of the trunk over the feet, at its middle
     * @param tailHeight the height of the rear of the trunk over the feet, at its middle
     * @param columns the block columns under the body on each axis, as the path search counts them
     */
    public record Ends(
            double nose, double tail, double noseHeight, double tailHeight, int columns) {
        private static Ends of(Dinosaur animal) {
            BodySpine spine = animal.bodySpine();
            double ratio = BodyMass.sizeRatio(animal);
            return new Ends(
                    spine.noseReach() * ratio,
                    spine.tailReach() * ratio,
                    middleOf(spine.front()) * ratio,
                    middleOf(spine.rear()) * ratio,
                    Mth.floor(animal.getBbWidth() + 1.0F));
        }

        private static double middleOf(BodySpine.TrunkBox trunk) {
            return (trunk.bottom() + trunk.top()) / 2;
        }

        private boolean areShort() {
            return !(this.nose > SHORT_REACH) && !(this.tail > SHORT_REACH);
        }
    }

    /** Tells whether a block stops the body. */
    @FunctionalInterface
    public interface Solid {
        /** Returns whether the block at a place is solid for the body. */
        boolean isSolid(int x, int y, int z);
    }

    /**
     * Returns the price of a step of a path.
     *
     * @param animal the animal
     * @param level the blocks of the search
     * @param before the place before the step begins, or null for the first step, which has no
     *     heading to turn from
     * @param from where the step begins, and where the body turns
     * @param to where it ends
     * @return 0, 4 or 8
     */
    public static float stepCost(
            Dinosaur animal, BlockGetter level, @Nullable Node before, Node from, Node to) {
        if (!turns(before, from, to)) {
            return 0;
        }
        BlockFilter filter = animal.blockFilter();
        BlockPos.MutableBlockPos cell = new BlockPos.MutableBlockPos();
        return endCost(
                Ends.of(animal),
                (x, y, z) -> {
                    BlockState state = level.getBlockState(cell.set(x, y, z));
                    return !BlockReads.shape(level, cell, state, filter).isEmpty();
                },
                from,
                to);
    }

    /**
     * Returns the price of a step for the numbers of a body.
     *
     * @param ends the body
     * @param blocks the blocks
     * @param before the place before, or null for none
     * @param from where the step begins
     * @param to where it ends
     */
    public static float stepCost(
            Ends ends, Solid blocks, @Nullable Node before, Node from, Node to) {
        return turns(before, from, to) ? endCost(ends, blocks, from, to) : 0;
    }

    /** Whether the heading changes by more than 45 degrees. A step straight up has no heading. */
    private static boolean turns(@Nullable Node before, Node from, Node to) {
        if (before == null) {
            return false;
        }
        double oldX = from.x - before.x;
        double oldZ = from.z - before.z;
        double newX = to.x - from.x;
        double newZ = to.z - from.z;
        double lengths = Math.hypot(oldX, oldZ) * Math.hypot(newX, newZ);
        return lengths > 0 && oldX * newX + oldZ * newZ < MAX_FREE_TURN * lengths;
    }

    /** The price of the ends of a body that stands where the step begins and looks along it. */
    private static float endCost(Ends ends, Solid blocks, Node from, Node to) {
        if (ends.areShort()) {
            return 0;
        }
        double length = Math.hypot(to.x - from.x, to.z - from.z);
        double headingX = (to.x - from.x) / length;
        double headingZ = (to.z - from.z) / length;
        double middleX = from.x + ends.columns() / 2.0;
        double middleZ = from.z + ends.columns() / 2.0;
        boolean isNoseIn =
                blocks.isSolid(
                        Mth.floor(middleX + headingX * ends.nose()),
                        Mth.floor(from.y + ends.noseHeight()),
                        Mth.floor(middleZ + headingZ * ends.nose()));
        boolean isTailIn =
                blocks.isSolid(
                        Mth.floor(middleX - headingX * ends.tail()),
                        Mth.floor(from.y + ends.tailHeight()),
                        Mth.floor(middleZ - headingZ * ends.tail()));
        return (isNoseIn ? PRICE : 0) + (isTailIn ? PRICE : 0);
    }
}
