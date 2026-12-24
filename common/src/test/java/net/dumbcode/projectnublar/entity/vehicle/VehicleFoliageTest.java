package net.dumbcode.projectnublar.entity.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.TestBootstrap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Which blocks a vehicle asks for when it looks for leaves in its way. */
class VehicleFoliageTest {
    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    /** The game and the server hung: from minus infinity the search went up to the largest int. */
    @Test
    void aColumnThatNoSectionCoversIsNotSearched() {
        Air air = new Air();
        VehicleFoliage.Way way = new VehicleFoliage.Way();
        way.searchBetween(air, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY, 0.0);
        assertEquals(List.of(), air.asked);
    }

    /** A block that the top only touches is not in the way. */
    @Test
    void aColumnIsSearchedFromTheBottomToTheTopOfTheSections() {
        Air air = new Air();
        VehicleFoliage.Way way = new VehicleFoliage.Way();
        way.searchBetween(air, 63.5, 66.0, 0.0);
        assertEquals(List.of(63, 64, 65), air.asked);

        air.asked.clear();
        way.searchBetween(air, 63.5, 66.1, 0.0);
        assertEquals(List.of(63, 64, 65, 66), air.asked);
    }

    /** Nothing but air. It ends a search that does not end by itself. */
    private static final class Air implements BlockGetter {
        private final List<Integer> asked = new ArrayList<>();

        @Override
        public BlockState getBlockState(BlockPos pos) {
            assertTrue(asked.size() < 1_000, "the search does not end");
            asked.add(pos.getY());
            return Blocks.AIR.defaultBlockState();
        }

        @Override
        public FluidState getFluidState(BlockPos pos) {
            return Blocks.AIR.defaultBlockState().getFluidState();
        }

        @Override
        public @Nullable BlockEntity getBlockEntity(BlockPos pos) {
            return null;
        }

        @Override
        public int getHeight() {
            return 384;
        }

        @Override
        public int getMinY() {
            return -64;
        }
    }
}
