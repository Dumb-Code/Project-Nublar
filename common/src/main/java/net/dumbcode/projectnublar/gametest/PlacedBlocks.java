package net.dumbcode.projectnublar.gametest;

import java.util.LinkedHashMap;
import java.util.Map;
import net.dumbcode.projectnublar.block.entity.DinosaurFeederBlockEntity;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The food and water that a GameTest places, which it takes away again at its end. The arenas stay
 * in the world, and an animal of the next test sees a feeder or water up to 20 blocks away: it
 * walks there for good.
 *
 * <p>The blocks go after the last step, when a step of {@link #startSequence} or the placing fails,
 * and one tick before the time limit. {@code runBeforeTestEnd} alone would miss an early success.
 */
final class PlacedBlocks {
    /** No drops, no neighbour updates: water beside a block that goes must not flow. */
    private static final int REMOVE_FLAGS =
            Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SKIP_ALL_SIDEEFFECTS;

    private final GameTestHelper helper;

    /** What was at each place before the test. */
    private final Map<BlockPos, BlockState> before = new LinkedHashMap<>();

    PlacedBlocks(GameTestHelper helper) {
        this.helper = helper;
        helper.runBeforeTestEnd(this::remove);
    }

    /** A meat feeder with a stack of beef. */
    PlacedBlocks meatFeeder(BlockPos pos) {
        set(pos, BlockInit.CARNIVORE_FEEDER_ONE.get());
        guarded(
                        () -> {
                            DinosaurFeederBlockEntity feeder =
                                    helper.getBlockEntity(pos, DinosaurFeederBlockEntity.class);
                            helper.assertTrue(
                                    feeder.fill(new ItemStack(Items.BEEF, 64)),
                                    "the feeder took no beef");
                        })
                .run();
        return this;
    }

    /** One block of water in the floor. */
    PlacedBlocks water(int x, int z) {
        set(new BlockPos(x, BabyGameTests.FLOOR_Y - 2, z), Blocks.STONE);
        set(new BlockPos(x, BabyGameTests.FLOOR_Y - 1, z), Blocks.WATER);
        return this;
    }

    /**
     * A pit of 5 x 5 blocks with walls of stone. Its water is 2 blocks deep, and the top block of
     * the water is 2 blocks below the floor blocks round the pit.
     */
    PlacedBlocks deepPool(int middleX, int middleZ) {
        BlockPos edge = new BlockPos(middleX, BabyGameTests.FLOOR_Y - 1, middleZ);
        for (BlockPos pos : BlockPos.betweenClosed(edge.offset(-3, -4, -3), edge.offset(3, 0, 3))) {
            set(pos, Blocks.STONE);
        }
        for (BlockPos pos :
                BlockPos.betweenClosed(edge.offset(-2, -3, -2), edge.offset(2, -2, 2))) {
            set(pos, Blocks.WATER);
        }
        for (BlockPos pos : BlockPos.betweenClosed(edge.offset(-2, -1, -2), edge.offset(2, 0, 2))) {
            set(pos, Blocks.AIR);
        }
        return this;
    }

    private void set(BlockPos pos, Block block) {
        before.putIfAbsent(pos.immutable(), helper.getBlockState(pos));
        helper.setBlock(pos, block);
    }

    /** Puts back what was there. Again it does nothing. */
    void remove() {
        before.forEach((pos, state) ->
                helper.getLevel().setBlock(helper.absolutePos(pos), state, REMOVE_FLAGS));
        before.clear();
    }

    /** The step, which takes the blocks away when it fails: a failed step ends the test. */
    private Runnable guarded(Runnable step) {
        return () -> {
            try {
                step.run();
            } catch (RuntimeException e) {
                remove();
                throw e;
            }
        };
    }

    /** A sequence whose steps take the blocks away at the end of the test. */
    Steps startSequence() {
        return new Steps(helper.startSequence());
    }

    /** The steps of {@link GameTestSequence} that these tests use. */
    final class Steps {
        private final GameTestSequence sequence;

        private Steps(GameTestSequence sequence) {
            this.sequence = sequence;
        }

        Steps thenExecute(Runnable step) {
            sequence.thenExecute(guarded(step));
            return this;
        }

        Steps thenExecuteAfter(int ticks, Runnable step) {
            sequence.thenExecuteAfter(ticks, guarded(step));
            return this;
        }

        Steps thenExecuteFor(int ticks, Runnable step) {
            sequence.thenExecuteFor(ticks, guarded(step));
            return this;
        }

        /** Not guarded: a wait that fails tries again in the next tick, up to the time limit. */
        Steps thenWaitUntil(Runnable assertion) {
            sequence.thenWaitUntil(assertion);
            return this;
        }

        void thenSucceed() {
            sequence.thenExecute(PlacedBlocks.this::remove).thenSucceed();
        }
    }
}
