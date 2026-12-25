package net.dumbcode.projectnublar.gametest.power;

import static net.dumbcode.projectnublar.gametest.power.GridMemoryFixtures.chunkWait;
import static net.dumbcode.projectnublar.gametest.power.GridMemoryFixtures.isLoaded;

import java.util.List;
import net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Water and lava at the front of complete lab machines in a remote chunk. */
public final class SolidBlockReloadGameTests {
    // The grid memory and network tabs tests use regions 0 through 9.
    private static final int REGION = 10;
    private static final int FLOW_TICKS = 200;
    private static final int ROW_HEIGHT = 4;
    private static final int WIDTH = 14;

    private SolidBlockReloadGameTests() {
        throw new AssertionError("No instances");
    }

    /** All three rows must stay dry for 200 ticks and through a chunk unload and reload. */
    public static void waterAndLavaLeaveEveryLabBlockStanding(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ChunkPos chunk = GridMemoryFixtures.regionChunk(helper, REGION);
        int y = helper.absolutePos(BlockPos.ZERO).getY() + 10;
        BlockPos first = chunk.getBlockAt(1, y, 5);
        ProcessorBlockEntity[] before = new ProcessorBlockEntity[1];
        Runnable ready =
                chunkWait(
                        helper,
                        () ->
                                helper.assertTrue(
                                        isLoaded(level, chunk)
                                                && level.isPositionTickingWithEntitiesLoaded(
                                                        chunk.pack()),
                                        "Waiting for blocks and entities in " + chunk));
        level.setChunkForced(chunk.x(), chunk.z(), true);
        helper.startSequence()
                .thenWaitUntil(ready)
                .thenExecute(() -> placeRows(helper, chunk, first))
                .thenExecuteAfter(
                        FLOW_TICKS, () -> before[0] = checkAndRelease(helper, chunk, first))
                // A chunk can disappear from getChunkNow while its unload is still pending.
                .thenWaitUntil(
                        chunkWait(
                                helper,
                                () ->
                                        helper.assertTrue(
                                                before[0].isRemoved() && !isLoaded(level, chunk),
                                                "Waiting for unload of " + chunk)))
                .thenExecute(() -> level.setChunkForced(chunk.x(), chunk.z(), true))
                .thenWaitUntil(ready)
                .thenExecute(() -> checkReloaded(helper, chunk, first, before[0]))
                .thenSucceed();
    }

    private static void placeRows(GameTestHelper helper, ChunkPos chunk, BlockPos first) {
        boolean placed = false;
        try {
            for (Exposure exposure : Exposure.values()) {
                exposure.place(helper, first);
            }
            placed = true;
        } finally {
            if (!placed) {
                clearAndRelease(helper.getLevel(), chunk, first);
            }
        }
    }

    private static ProcessorBlockEntity checkAndRelease(
            GameTestHelper helper, ChunkPos chunk, BlockPos first) {
        try {
            checkRows(helper, first);
            return GridMemoryFixtures.blockEntityAt(
                    helper, first.east(), ProcessorBlockEntity.class);
        } finally {
            helper.getLevel().setChunkForced(chunk.x(), chunk.z(), false);
        }
    }

    private static void checkReloaded(
            GameTestHelper helper, ChunkPos chunk, BlockPos first, ProcessorBlockEntity before) {
        try {
            var after =
                    GridMemoryFixtures.blockEntityAt(
                            helper, before.getBlockPos(), ProcessorBlockEntity.class);
            helper.assertTrue(
                    after != before, "Same Processor after reload at " + before.getBlockPos());
            checkRows(helper, first);
        } finally {
            clearAndRelease(helper.getLevel(), chunk, first);
        }
    }

    private static void checkRows(GameTestHelper helper, BlockPos first) {
        for (Exposure exposure : Exposure.values()) {
            exposure.check(helper, first);
        }
        AABB area = AABB.encapsulatingFullBlocks(first.offset(-1, -1, -3), farCorner(first));
        helper.assertTrue(
                helper.getLevel().getEntitiesOfClass(ItemEntity.class, area).isEmpty(),
                "A lab block dropped an item");
    }

    private static BlockPos farCorner(BlockPos first) {
        return first.offset(WIDTH, 2 * ROW_HEIGHT + 2, 3);
    }

    private static void clearAndRelease(ServerLevel level, ChunkPos chunk, BlockPos first) {
        try {
            for (BlockPos pos :
                    BlockPos.betweenClosed(first.offset(-1, -1, -3), farCorner(first))) {
                level.setBlockAndUpdate(pos.immutable(), Blocks.AIR.defaultBlockState());
            }
        } finally {
            level.setChunkForced(chunk.x(), chunk.z(), false);
        }
    }

    private enum Exposure {
        WATER_SOURCE(0, Blocks.WATER, 1),
        FLOWING_WATER(ROW_HEIGHT, Blocks.WATER, 2),
        LAVA(2 * ROW_HEIGHT, Blocks.LAVA, 2);

        private final int height;
        private final Block liquid;
        private final int distance;

        Exposure(int height, Block liquid, int distance) {
            this.height = height;
            this.liquid = liquid;
            this.distance = distance;
        }

        // Four pairs of machine cells, two generator cells, two small generators and two cables
        // fill the width between the walls. The deeper machines extend south.
        private void place(GameTestHelper helper, BlockPos first) {
            ServerLevel level = helper.getLevel();
            BlockPos row = first.above(height);
            for (BlockPos pos :
                    BlockPos.betweenClosed(row.offset(-1, -1, -3), row.offset(WIDTH, -1, 3))) {
                level.setBlockAndUpdate(pos.immutable(), Blocks.STONE.defaultBlockState());
            }
            for (int x = -1; x <= WIDTH; x++) {
                level.setBlockAndUpdate(
                        row.east(x).north(distance + 1), Blocks.STONE.defaultBlockState());
            }
            for (int z = 1; z <= distance; z++) {
                level.setBlockAndUpdate(row.west().north(z), Blocks.STONE.defaultBlockState());
                level.setBlockAndUpdate(row.east(WIDTH).north(z), Blocks.STONE.defaultBlockState());
            }

            placeItem(helper, row.east(), BlockInit.PROCESSOR_MACHINE.assembledItem().get());
            placeItem(helper, row.east(3), BlockInit.SEQUENCER.assembledItem().get());
            placeItem(helper, row.east(5), BlockInit.EGG_PRINTER.assembledItem().get());
            placeItem(helper, row.east(7), BlockInit.INCUBATOR.assembledItem().get());
            placeItem(helper, row.east(9), BlockInit.ADVANCED_GENERATOR.get().asItem());
            level.setBlockAndUpdate(
                    row.east(10), BlockInit.BASIC_GENERATOR.get().defaultBlockState());
            level.setBlockAndUpdate(
                    row.east(11), BlockInit.CREATIVE_GENERATOR.get().defaultBlockState());
            level.setBlockAndUpdate(
                    row.east(12), BlockInit.POWER_CONDUIT.get().defaultBlockState());
            level.setBlockAndUpdate(
                    row.east(13), BlockInit.GOLD_POWER_CONDUIT.get().defaultBlockState());
            for (int x = 0; x < WIDTH; x++) {
                level.setBlockAndUpdate(row.east(x).north(distance), liquid.defaultBlockState());
            }
        }

        private void check(GameTestHelper helper, BlockPos first) {
            ServerLevel level = helper.getLevel();
            List<Block> front =
                    List.of(
                            BlockInit.PROCESSOR_MACHINE.partBlock().get(),
                            BlockInit.PROCESSOR_MACHINE.block().get(),
                            BlockInit.SEQUENCER.partBlock().get(),
                            BlockInit.SEQUENCER.block().get(),
                            BlockInit.EGG_PRINTER.partBlock().get(),
                            BlockInit.EGG_PRINTER.block().get(),
                            BlockInit.INCUBATOR.partBlock().get(),
                            BlockInit.INCUBATOR.block().get(),
                            BlockInit.ADVANCED_GENERATOR.get(),
                            BlockInit.ADVANCED_GENERATOR.get(),
                            BlockInit.BASIC_GENERATOR.get(),
                            BlockInit.CREATIVE_GENERATOR.get(),
                            BlockInit.POWER_CONDUIT.get(),
                            BlockInit.GOLD_POWER_CONDUIT.get());
            for (int x = 0; x < WIDTH; x++) {
                BlockPos pos = first.above(height).east(x);
                var fluid = level.getFluidState(pos.north());
                boolean reached =
                        switch (this) {
                            case WATER_SOURCE -> fluid.isSourceOfType(Fluids.WATER);
                            case FLOWING_WATER -> fluid.getType() == Fluids.FLOWING_WATER;
                            case LAVA -> fluid.getType() == Fluids.FLOWING_LAVA;
                        };
                helper.assertTrue(reached, this + " did not reach " + pos);
                helper.assertValueEqual(
                        level.getBlockState(pos).getBlock(), front.get(x), this + " at " + pos);
                helper.assertTrue(level.getFluidState(pos).isEmpty(), "Fluid inside " + pos);
            }
        }
    }

    // A player facing south puts both kinds of multiblock west and south of the clicked cell.
    private static void placeItem(GameTestHelper helper, BlockPos pos, Item item) {
        var player = helper.makeMockPlayer(GameType.CREATIVE);
        player.setYRot(0);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
        BlockPos floor = pos.below();
        var hit =
                new BlockHitResult(
                        Vec3.atCenterOf(floor).add(0, 0.5, 0), Direction.UP, floor, false);
        var result =
                player.getMainHandItem()
                        .useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
        helper.assertTrue(result.consumesAction(), "Could not place " + item + " at " + pos);
    }
}
