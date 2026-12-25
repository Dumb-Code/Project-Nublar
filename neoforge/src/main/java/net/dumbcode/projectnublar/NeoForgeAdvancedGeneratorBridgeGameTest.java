package net.dumbcode.projectnublar;

import net.dumbcode.projectnublar.gametest.power.AdvancedGeneratorFixtures;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.jetbrains.annotations.Nullable;

/** Checks NeoForge energy capabilities and transfers at the generator cells. */
final class NeoForgeAdvancedGeneratorBridgeGameTest {
    private NeoForgeAdvancedGeneratorBridgeGameTest() {
        throw new AssertionError();
    }

    private static EnergyHandler find(
            GameTestHelper helper, BlockPos cell, @Nullable Direction side) {
        var storage = helper.getLevel().getCapability(Capabilities.Energy.BLOCK, cell, side);
        helper.assertTrue(storage != null, "missing energy view at " + cell + " on " + side);
        return storage;
    }

    private static void draw(
            GameTestHelper helper, EnergyHandler storage, long visible, long drawn, String where) {
        helper.assertValueEqual(storage.getAmountAsLong(), visible, "stored FE " + where);
        helper.assertValueEqual(
                storage.getCapacityAsLong(), visible == 0 ? 0L : 80_000L, "capacity " + where);
        try (var tx = Transaction.openRoot()) {
            helper.assertValueEqual((long) storage.extract(100, tx), drawn, "draw " + where);
            tx.commit();
        }
        helper.assertValueEqual(
                storage.getAmountAsLong(), visible - drawn, "remaining FE " + where);
    }

    private static AdvancedGeneratorFixtures.EnergyCheck lookup(GameTestHelper helper) {
        return (cell, side, visible, drawn) ->
                draw(
                        helper,
                        find(helper, cell, side),
                        visible,
                        drawn,
                        "at " + cell + " on " + side);
    }

    static void aSocketGivesEnergyAndNoOtherOfThe40FacesDoes(GameTestHelper helper) {
        AdvancedGeneratorFixtures.charged(helper).checkOutsideFaces(lookup(helper));
        helper.succeed();
    }

    static void aQuestionWithNoSideGivesNothingAtEachOfThe16Cells(GameTestHelper helper) {
        AdvancedGeneratorFixtures.charged(helper).checkWithoutSide(lookup(helper));
        helper.succeed();
    }

    static void anAnswerKeptBeforeTheLastPartGivesEnergyAfterIt(GameTestHelper helper) {
        var placed = AdvancedGeneratorFixtures.unfinished(helper);
        var cache =
                BlockCapabilityCache.create(
                        Capabilities.Energy.BLOCK,
                        helper.getLevel(),
                        placed.leftSocket(),
                        Direction.WEST);
        var kept = cache.getCapability();
        helper.assertTrue(kept != null, "missing socket before the last part");
        draw(helper, kept, 0, 0, "before the console");
        placed.assertStored(400);
        placed.finishAssembly();
        draw(helper, kept, 400, 100, "after the console");
        placed.assertStored(300);
        helper.assertValueEqual(cache.getCapability().getAmountAsInt(), 300, "cached charge");
        helper.succeed();
    }

    static void anAnswerKeptAtASocketFollowsARemovedAndAReplacedCore(GameTestHelper helper) {
        var placed = AdvancedGeneratorFixtures.charged(helper);
        var cache =
                BlockCapabilityCache.create(
                        Capabilities.Energy.BLOCK,
                        helper.getLevel(),
                        placed.leftSocket(),
                        Direction.WEST);
        var kept = cache.getCapability();
        helper.assertTrue(kept != null, "missing socket");
        draw(helper, kept, 400, 100, "original core");
        placed.assertStored(300);
        placed.removeCore();
        draw(helper, kept, 0, 0, "no core");
        helper.assertValueEqual(cache.getCapability().getAmountAsInt(), 0, "cached without core");
        var replacement = placed.replaceCore();
        helper.assertValueEqual(cache.getCapability().getAmountAsInt(), 70, "cached new charge");
        draw(helper, kept, 70, 70, "new core");
        replacement.assertStored(0);
        placed.assertStored(300);
        helper.succeed();
    }

    static void aTransferThatIsTakenBackLosesNoEnergy(GameTestHelper helper) {
        var placed = AdvancedGeneratorFixtures.charged(helper);
        var kept = find(helper, placed.leftSocket(), Direction.WEST);
        try (var tx = Transaction.openRoot()) {
            helper.assertValueEqual(kept.extract(100, tx), 100, "trial draw");
            placed.assertStored(300);
        }
        placed.assertStored(400);
        draw(helper, kept, 400, 100, "after rollback");
        placed.assertStored(300);
        helper.succeed();
    }

    static void aTransferThatIsTakenBackAfterTheCoreWasReplacedLosesNoEnergyAndFillsNoOtherBuffer(
            GameTestHelper helper) {
        var placed = AdvancedGeneratorFixtures.charged(helper);
        var kept = find(helper, placed.leftSocket(), Direction.WEST);
        AdvancedGeneratorFixtures replacement;
        try (var tx = Transaction.openRoot()) {
            helper.assertValueEqual(kept.extract(100, tx), 100, "trial draw");
            placed.assertStored(300);
            placed.removeCore();
            replacement = placed.replaceCore();
            helper.assertValueEqual(kept.getAmountAsLong(), 70L, "new charge before rollback");
        }
        placed.assertStored(400);
        replacement.assertStored(70);
        draw(helper, kept, 70, 70, "after rollback");
        replacement.assertStored(0);
        helper.succeed();
    }

    // NeoForge has no bridge switch. Its socket is always output only.
    static void aSocketRefusesAnInsertion(GameTestHelper helper) {
        var placed = AdvancedGeneratorFixtures.charged(helper);
        var socket = find(helper, placed.leftSocket(), Direction.WEST);
        draw(helper, socket, 400, 100, "socket output");
        placed.assertStored(300);
        try (var tx = Transaction.openRoot()) {
            helper.assertValueEqual(socket.insert(100, tx), 0, "socket input");
            tx.commit();
        }
        placed.assertStored(300);
        helper.succeed();
    }
}
