package net.dumbcode.projectnublar;

import java.util.List;
import net.dumbcode.projectnublar.block.entity.LargeGeneratorBlockEntity;
import net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests;
import net.dumbcode.projectnublar.gametest.power.LargeGeneratorFixtures;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;

/** NeoForge has no bridge switch. Both energy capabilities must drain the same buffer. */
final class NeoForgeLargeGeneratorBridgeGameTest {
    private NeoForgeLargeGeneratorBridgeGameTest() {
        throw new AssertionError();
    }

    static void largeGeneratorHidesFromADisabledBridgeLookup(GameTestHelper helper) {
        var core = new BlockPos(4, 1, 5);
        var player = MachineFrameworkGameTests.makeMenuPlayer(helper, core);
        var placed = LargeGeneratorFixtures.place(helper, player, core, Direction.NORTH);
        placed.core().getEnergyStorage().setEnergy(400);
        // The network reserves the entire buffer until its first feed.
        helper.startSequence()
                .thenExecuteAfter(3, () -> checkBothCells(placed, core))
                .thenSucceed();
    }

    private static void checkBothCells(LargeGeneratorFixtures placed, BlockPos core) {
        var helper = placed.helper();
        var buffer = placed.core().getEnergyStorage();
        int remaining = 400;
        BlockPos part = core.east().north(3).above();
        for (var cell : List.of(core, part)) {
            placed.checkFuelTransfer(cell, NeoForgeItemPipe::move);
            var storage =
                    helper.getLevel()
                            .getCapability(
                                    Capabilities.Energy.BLOCK,
                                    helper.absolutePos(cell),
                                    Direction.NORTH);
            helper.assertTrue(storage != null, "missing energy capability at " + cell);
            helper.assertValueEqual(storage.getAmountAsInt(), remaining, "stored FE at " + cell);
            try (var tx = Transaction.openRoot()) {
                helper.assertValueEqual(storage.extract(100, tx), 100, "FE extracted at " + cell);
                tx.commit();
            }
            remaining -= 100;
            helper.assertValueEqual(buffer.getEnergy(), remaining, "core after draw at " + cell);
        }
        checkPartCache(helper, core, part);
    }

    private static void checkPartCache(GameTestHelper helper, BlockPos core, BlockPos part) {
        var level = helper.getLevel();
        var cache =
                BlockCapabilityCache.create(
                        Capabilities.Energy.BLOCK,
                        level,
                        helper.absolutePos(part),
                        Direction.NORTH);
        checkCachedEnergy(helper, cache, 200);

        BlockPos pos = helper.absolutePos(core);
        var state = level.getBlockState(pos);
        int silent = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
        helper.assertTrue(
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), silent), "remove core");
        checkCachedEnergy(helper, cache, 0);

        helper.assertTrue(level.setBlock(pos, state, silent), "replace core");
        var replacement = helper.getBlockEntity(core, LargeGeneratorBlockEntity.class);
        replacement.getEnergyStorage().setEnergy(300);
        checkCachedEnergy(helper, cache, 300);
    }

    private static void checkCachedEnergy(
            GameTestHelper helper, BlockCapabilityCache<EnergyHandler, Direction> cache, int fe) {
        var storage = cache.getCapability();
        helper.assertTrue(storage != null, "missing cached part capability");
        helper.assertValueEqual(storage.getAmountAsInt(), fe, "cached part FE");
    }
}
