package net.dumbcode.projectnublar.entity.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.TestBootstrap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The roof over a body 2.4 blocks wide: one block in row 6 over the block column (2, 2). The middle
 * of the body is at z 2.5.
 */
class BodyRoomTest {
    private static final BlockPos ROOF = new BlockPos(2, 6, 2);
    private static final double WIDTH = 2.4;
    private static final double TINY = 1.0E-4;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void onlyABlockBetweenTheTwoHeightsIsARoof() {
        BlockState stone = Blocks.STONE.defaultBlockState();
        assertTrue(isUnder(stone, 2.5, 5.74, 13));
        assertTrue(isUnder(stone, 2.01, 6.5, 13), "a part of the block");
        assertFalse(isUnder(stone, 2.5, 7, 13), "the box is over it");
        assertFalse(isUnder(stone, 2.5, 2, 6), "it is as high as the body needs");
        assertTrue(isUnder(stone, 0.9, 5.74, 13), "0.1 blocks of its side are under it");
        assertFalse(isUnder(stone, 0.805, 5.74, 13), "it stands right beside it");
    }

    @Test
    void theShapeOfTheBlockForTheBodyCounts() {
        BlockState topSlab =
                Blocks.STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
        assertFalse(isUnder(topSlab, 2.5, 5.74, 6.4));
        assertTrue(isUnder(topSlab, 2.5, 5.74, 6.6));
        assertFalse(isUnder(Blocks.OAK_LEAVES.defaultBlockState(), 2.5, 5.74, 13));
    }

    /** The roof hangs over the column (2, 2) only, so with that one left out there is none. */
    @Test
    void onlyTheRoofsOfTheAskedColumnsCount() {
        OneBlock level = new OneBlock(Blocks.STONE.defaultBlockState());
        AABB zone = BodyRoom.roofZone(2.5, 0, 2.5, WIDTH, 5.74, 13);
        assertTrue(isUnder(level, zone, (x, z) -> x == 2));
        assertFalse(isUnder(level, zone, (x, z) -> x != 2));
    }

    @Test
    void theHeadRoomCountsFromTheFloorUnderACover() {
        assertEquals(68, BodyRoom.topOver(64, 2.81, 4), TINY);
        assertEquals(68, BodyRoom.topOver(64.0625, 2.81, 4), TINY, "on a carpet");
        assertEquals(68, BodyRoom.topOver(64.09375, 2.81, 4), TINY, "on a lily pad");
        assertEquals(68.125, BodyRoom.topOver(64.125, 2.81, 4), TINY, "on snow");
        assertEquals(66.8725, BodyRoom.topOver(64.0625, 2.81, 2.81), TINY, "room for its box");
        assertEquals(66.0225, BodyRoom.topOver(64.0625, 1.96, 2), TINY, "never less than its box");
    }

    private static boolean isUnder(BlockState roof, double x, double low, double high) {
        BlockFilter filter =
                state -> isLeaf(state.getBlock()) ? BlockFilter.Pass.PASS : BlockFilter.Pass.SOLID;
        AABB zone = BodyRoom.roofZone(x, 0, 2.5, WIDTH, low, high);
        return BodyRoom.isUnderRoof(
                new OneBlock(roof), filter, state -> false, zone, BodyRoom.ANY_COLUMN);
    }

    private static boolean isUnder(OneBlock level, AABB zone, BodyRoom.ColumnTest columns) {
        return BodyRoom.isUnderRoof(level, BlockFilter.VANILLA, state -> false, zone, columns);
    }

    private static boolean isLeaf(Block block) {
        return block == Blocks.OAK_LEAVES;
    }

    /** Air with one block in it. */
    private record OneBlock(BlockState roof) implements BlockGetter {
        @Override
        public @Nullable BlockEntity getBlockEntity(BlockPos pos) {
            return null;
        }

        @Override
        public BlockState getBlockState(BlockPos pos) {
            return pos.equals(ROOF) ? this.roof : Blocks.AIR.defaultBlockState();
        }

        @Override
        public FluidState getFluidState(BlockPos pos) {
            return this.getBlockState(pos).getFluidState();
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
