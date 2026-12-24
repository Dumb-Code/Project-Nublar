package net.dumbcode.projectnublar.entity.dinosaur;

import java.util.function.Predicate;
import net.dumbcode.projectnublar.api.dinosaur.WaterMotion;
import net.dumbcode.projectnublar.api.dinosaur.WaterMotion.Surface;
import net.dumbcode.projectnublar.entity.dinosaur.ai.WaterSpots;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.BlockReads;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Reads the water of one block column for one animal: its depth, its surface and a roof on it. */
public final class WaterProbe {
    /** The cells that the scan reads above the animal's height. */
    private static final int EXTRA_CELLS_UP = 2;

    /** The middle of a cell, from its side. */
    private static final double CELL_MIDDLE = 0.5;

    private static final WaterMotion.Column NO_WATER =
            new WaterMotion.Column(0, false, Surface.NONE, Double.NaN, Double.NaN, Double.NaN);

    private WaterProbe() {
        throw new AssertionError("No WaterProbe instances");
    }

    /**
     * Returns the water at the feet of an animal, or in the cell above them. Reads only water that
     * touches: at most ceil(depth) + 1 cells down, the feet cell included, and at most ceil(height)
     * + 2 cells up. Loads no chunk: a column in a chunk that is not loaded has no water.
     *
     * @param level the blocks
     * @param feet the block of the feet, in the centre column of the animal
     * @param depthBlocks how deep the scan for the ground goes, in blocks: at least the entry depth
     *     of the animal. A deeper scan changes no mode, because ground below the entry depth is
     *     below water in which the animal swims
     * @param heightBlocks the height of the animal, in blocks
     * @param readAsAir the blocks that count as air when they lie on the water
     * @return the column
     */
    public static WaterMotion.Column probe(
            BlockGetter level,
            BlockPos feet,
            double depthBlocks,
            double heightBlocks,
            Predicate<BlockState> readAsAir) {
        return probe(level, feet, depthBlocks, heightBlocks, readAsAir, BlockFilter.VANILLA);
    }

    /**
     * Returns the water at the feet of an animal, as {@link #probe(BlockGetter, BlockPos, double,
     * double, Predicate)}, for an animal that goes through some blocks: they are no ground under
     * the water and no roof on it.
     *
     * @param filter what blocks are for the animal
     */
    public static WaterMotion.Column probe(
            BlockGetter level,
            BlockPos feet,
            double depthBlocks,
            double heightBlocks,
            Predicate<BlockState> readAsAir,
            BlockFilter filter) {
        if (level instanceof Level world && !world.isLoaded(feet)) {
            return NO_WATER;
        }

        BlockPos.MutableBlockPos cell = feet.mutable();
        BlockState feetState = level.getBlockState(cell);

        // Up to the first cell with no water.
        BlockState topWater = WaterSpots.isWater(feetState) ? feetState : null;
        BlockState cover = null;
        int topY = feet.getY();
        int lastY = feet.getY() + Mth.ceil(heightBlocks) + EXTRA_CELLS_UP;
        for (int y = feet.getY() + 1; y <= lastY; y++) {
            BlockState state = level.getBlockState(cell.setY(y));
            if (!WaterSpots.isWater(state)) {
                cover = state;
                break;
            }
            topWater = state;
            topY = y;
        }
        if (topWater == null) {
            return NO_WATER;
        }

        double floorY = floorY(level, cell.setY(feet.getY()), feetState, depthBlocks, filter);
        boolean deep = Double.isNaN(floorY);
        double bottomY = deep ? cell.getY() : floorY;
        double waterTopY = topY + 1.0;
        if (cover == null) {
            return new WaterMotion.Column(
                    waterTopY - bottomY,
                    deep,
                    Surface.SUBMERGED,
                    Double.NaN,
                    Double.NaN,
                    waterTopY);
        }

        // The cell above holds no water, so this is what FluidState.getHeight gives, with no read.
        double surfaceY = topY + (double) topWater.getFluidState().getOwnHeight();
        double roofY = roofY(level, cell.setY(topY + 1), cover, readAsAir, filter);
        return new WaterMotion.Column(
                surfaceY - bottomY,
                deep,
                Double.isNaN(roofY) ? Surface.OPEN : Surface.ROOFED,
                surfaceY,
                roofY,
                waterTopY);
    }

    /**
     * Returns the top of the first collision shape from the feet cell down, also of a waterlogged
     * one, or NaN when the scan finds none under the water. The shape counts at the middle of its
     * cell, so a ladder at the side is no ground. Leaves {@code cell} at the lowest cell that the
     * water is known to reach.
     */
    private static double floorY(
            BlockGetter level,
            BlockPos.MutableBlockPos cell,
            BlockState feetState,
            double depthBlocks,
            BlockFilter filter) {
        int feetY = cell.getY();
        // These are ceil(depth) + 1 cells. When all of them hold water, it is too deep to wade.
        int lowestY = feetY - Mth.ceil(depthBlocks);
        for (int y = feetY; y >= lowestY; y--) {
            BlockState state = y == feetY ? feetState : level.getBlockState(cell.setY(y));
            double top =
                    BlockReads.shapeOfState(level, cell, state, filter)
                            .max(Direction.Axis.Y, CELL_MIDDLE, CELL_MIDDLE);
            if (Double.isFinite(top)) {
                return y + top;
            }
            if (!WaterSpots.isWater(state)) {
                cell.setY(y + 1);
                return Double.NaN;
            }
        }
        return Double.NaN;
    }

    /** Returns the bottom of the shape on the water, or NaN when nothing with a shape is there. */
    private static double roofY(
            BlockGetter level,
            BlockPos cell,
            BlockState cover,
            Predicate<BlockState> readAsAir,
            BlockFilter filter) {
        // At the middle of the cell, as the ground: a ladder at the side is no roof.
        double bottom =
                BlockReads.shapeOfState(level, cell, cover, filter)
                        .min(Direction.Axis.Y, CELL_MIDDLE, CELL_MIDDLE);
        return Double.isFinite(bottom) && !readAsAir.test(cover)
                ? cell.getY() + bottom
                : Double.NaN;
    }
}
