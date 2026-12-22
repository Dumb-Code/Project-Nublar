package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.BodyFit;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The numbers of the path search on land: the step rule, the goal tolerance and the support. */
class StepRuleTest {
    /** The feet of the boxes stand on the top of the blocks at y 0. */
    private static final int FEET = 1;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void theSearchTriesTheCeilingOfTheStep() {
        assertEquals(1, StepRule.riseCells(1.0));
        assertEquals(2, StepRule.riseCells(1.2));
        assertEquals(3, StepRule.riseCells(2.5));
        assertEquals(4, StepRule.riseCells(3.5));
        assertEquals(1, StepRule.riseCells(0.6));
    }

    @Test
    void aRiseAboveTheStepIsRefused() {
        assertTrue(StepRule.allowed(1.0, 1.0));
        assertFalse(StepRule.allowed(1.0625, 1.0));
        assertFalse(StepRule.allowed(1.125, 1.0));
        assertTrue(StepRule.allowed(2.5, 2.5));
        assertFalse(StepRule.allowed(3.0, 2.5));
    }

    @Test
    void theFootprintCells() {
        assertEquals(1, BodyFit.cells(1.0F));
        assertEquals(3, BodyFit.cells(3.0F));
        assertEquals(2, BodyFit.cells(1.56F));
    }

    @Test
    void theGoalToleranceIsHalfTheCells() {
        assertEquals(0, FenceAwareNavigation.reachRange(0, 1.0F));
        assertEquals(1, FenceAwareNavigation.reachRange(0, 2.0F));
        assertEquals(1, FenceAwareNavigation.reachRange(0, 3.0F));
        // A caller that asks for more keeps its own distance.
        assertEquals(4, FenceAwareNavigation.reachRange(4, 3.0F));
    }

    @Test
    void aBoxOnFlatGroundHasIt() {
        BlockMap blocks = floor(3);
        assertTrue(BodyFit.fullSupport(blocks, boxAt(1.5, 1.5, 2.4)));
        // One step down under one column is still ground; two steps down is not.
        blocks.set(new BlockPos(0, 0, 0), Blocks.AIR);
        blocks.set(new BlockPos(0, -1, 0), Blocks.STONE);
        assertTrue(BodyFit.fullSupport(blocks, boxAt(1.5, 1.5, 2.4)));
        blocks.set(new BlockPos(0, -1, 0), Blocks.AIR);
        blocks.set(new BlockPos(0, -2, 0), Blocks.STONE);
        assertFalse(BodyFit.fullSupport(blocks, boxAt(1.5, 1.5, 2.4)));
    }

    @Test
    void aBoxWithOneColumnOverAnEdgeHasNoFullSupport() {
        BlockMap blocks = floor(3);
        blocks.set(new BlockPos(2, 0, 2), Blocks.AIR);
        assertFalse(BodyFit.fullSupport(blocks, boxAt(1.5, 1.5, 2.4)));
        // The same box, away from the hole: it covers the columns 0 and 1 only.
        assertTrue(BodyFit.fullSupport(blocks, boxAt(1.0, 1.0, 1.9)));
        // Water has no collision shape, so it does not hold the body.
        blocks.set(new BlockPos(2, 0, 2), Blocks.WATER);
        assertFalse(BodyFit.fullSupport(blocks, boxAt(1.5, 1.5, 2.4)));
    }

    /** A box with its feet on the floor; {@code middleX} and {@code middleZ} are its middle. */
    private static AABB boxAt(double middleX, double middleZ, double width) {
        double half = width / 2;
        return new AABB(
                middleX - half, FEET, middleZ - half, middleX + half, FEET + 2, middleZ + half);
    }

    private static BlockMap floor(int size) {
        BlockMap blocks = new BlockMap();
        for (int x = 0; x < size; x++) {
            for (int z = 0; z < size; z++) {
                blocks.set(new BlockPos(x, 0, z), Blocks.STONE);
            }
        }
        return blocks;
    }

    /** A small world of blocks; every other place is air. */
    static final class BlockMap implements BlockGetter {
        private final Map<BlockPos, BlockState> states = new HashMap<>();
        private int reads;

        /** How many blocks were read so far. */
        int reads() {
            return this.reads;
        }

        void set(BlockPos pos, Block block) {
            this.set(pos, block.defaultBlockState());
        }

        void set(BlockPos pos, BlockState state) {
            this.states.put(pos.immutable(), state);
        }

        @Override
        public BlockState getBlockState(BlockPos pos) {
            this.reads++;
            return this.states.getOrDefault(pos.immutable(), Blocks.AIR.defaultBlockState());
        }

        @Override
        public FluidState getFluidState(BlockPos pos) {
            return this.getBlockState(pos).getFluidState();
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
