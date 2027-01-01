package net.dumbcode.projectnublar.gametest;

import java.util.LinkedHashMap;
import java.util.Map;
import net.dumbcode.projectnublar.block.entity.DinosaurFeederBlockEntity;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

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

    /** The fence blocks of a pen, one on the other. */
    private static final int PEN_HEIGHT = 5;

    private final GameTestHelper helper;

    /** What was at each place before the test. */
    private final Map<BlockPos, BlockState> before = new LinkedHashMap<>();

    PlacedBlocks(GameTestHelper helper) {
        this.helper = helper;
        helper.runBeforeTestEnd(this::remove);
    }

    /** A meat feeder with a stack of beef and its lid shut. */
    PlacedBlocks meatFeeder(BlockPos pos) {
        return feeder(pos, Items.BEEF, false);
    }

    /** A meat feeder with a stack of this food and its lid open. */
    PlacedBlocks openFeeder(BlockPos pos, Item food) {
        return feeder(pos, food, true);
    }

    /** A meat feeder with a stack of this food and its lid shut. */
    PlacedBlocks feeder(BlockPos pos, Item food) {
        return feeder(pos, food, false);
    }

    private PlacedBlocks feeder(BlockPos pos, Item food, boolean isOpen) {
        set(pos, BlockInit.CARNIVORE_FEEDER_ONE.get());
        guarded(
                        () -> {
                            DinosaurFeederBlockEntity feeder =
                                    helper.getBlockEntity(pos, DinosaurFeederBlockEntity.class);
                            helper.assertTrue(
                                    feeder.fill(new ItemStack(food, 64)),
                                    "the feeder took no " + food);
                            if (isOpen) {
                                feeder.dispenseFood();
                            }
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

    /** One block of water in stone, with two blocks of stone between it and the floor. */
    PlacedBlocks buriedWater(int x, int z) {
        BlockPos water = new BlockPos(x, BabyGameTests.FLOOR_Y - 3, z);
        for (BlockPos pos :
                BlockPos.betweenClosed(water.offset(-1, -1, -1), water.offset(1, 1, 1))) {
            set(pos, Blocks.STONE);
        }
        set(water, Blocks.WATER);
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

    /** A closed pen of oak fences round a place, higher than any animal jumps. */
    PlacedBlocks fencePen(BlockPos middle, int radius) {
        for (BlockPos pos :
                BlockPos.betweenClosed(
                        middle.offset(-radius, 0, -radius),
                        middle.offset(radius, PEN_HEIGHT - 1, radius))) {
            int fromMiddle =
                    Math.max(
                            Math.abs(pos.getX() - middle.getX()),
                            Math.abs(pos.getZ() - middle.getZ()));
            if (fromMiddle == radius) {
                set(pos, Blocks.OAK_FENCE);
            }
        }
        return this;
    }

    /**
     * Stone in place of the grass blocks of the whole floor, also below the walls. A plant eater
     * finds no food on it.
     */
    PlacedBlocks stoneFloor() {
        return floor(Blocks.STONE);
    }

    /** One block in place of the whole floor. */
    PlacedBlocks floor(Block block) {
        AABB arena = helper.getRelativeBounds();
        int floorY = BabyGameTests.FLOOR_Y - 1;
        return fill(
                new BlockPos(0, floorY, 0),
                BlockPos.containing(arena.maxX - 1, floorY, arena.maxZ - 1),
                block);
    }

    /** A box of one block. */
    PlacedBlocks fill(BlockPos from, BlockPos to, Block block) {
        for (BlockPos pos : BlockPos.betweenClosed(from, to)) {
            set(pos, block);
        }
        return this;
    }

    /** A box of oak leaves that stay with no log near them. */
    PlacedBlocks leaves(BlockPos from, BlockPos to) {
        BlockState leaves =
                Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        for (BlockPos pos : BlockPos.betweenClosed(from, to)) {
            set(pos, leaves);
        }
        return this;
    }

    private void set(BlockPos pos, Block block) {
        set(pos, block.defaultBlockState());
    }

    private void set(BlockPos pos, BlockState state) {
        before.putIfAbsent(pos.immutable(), helper.getBlockState(pos));
        helper.setBlock(pos, state);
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

        Steps thenIdle(int ticks) {
            sequence.thenIdle(ticks);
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
