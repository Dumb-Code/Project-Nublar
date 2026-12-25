package net.dumbcode.projectnublar;

import net.dumbcode.projectnublar.energy.TeamRebornEnergySwitch;
import net.dumbcode.projectnublar.gametest.power.AdvancedGeneratorFixtures;
import net.fabricmc.fabric.api.lookup.v1.block.BlockApiLookup;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import org.jetbrains.annotations.Nullable;
import team.reborn.energy.api.EnergyStorage;

/** Checks Team Reborn Energy lookups and transfers at the generator cells. */
final class FabricAdvancedGeneratorBridgeGameTest {
    private static final BlockApiLookup<EnergyStorage, Direction> disabled = disabledLookup();

    private FabricAdvancedGeneratorBridgeGameTest() {
        throw new AssertionError();
    }

    private static EnergyStorage find(
            GameTestHelper helper, BlockPos cell, @Nullable Direction side) {
        var storage = EnergyStorage.SIDED.find(helper.getLevel(), cell, side);
        helper.assertTrue(storage != null, "missing energy view at " + cell + " on " + side);
        return storage;
    }

    private static void draw(
            GameTestHelper helper, EnergyStorage storage, long visible, long drawn, String where) {
        helper.assertValueEqual(storage.getAmount(), visible, "stored FE " + where);
        helper.assertValueEqual(
                storage.getCapacity(), visible == 0 ? 0L : 80_000L, "capacity " + where);
        try (var tx = Transaction.openOuter()) {
            helper.assertValueEqual(storage.extract(100, tx), drawn, "draw " + where);
            tx.commit();
        }
        helper.assertValueEqual(storage.getAmount(), visible - drawn, "remaining FE " + where);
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
        var kept = find(helper, placed.leftSocket(), Direction.WEST);
        draw(helper, kept, 0, 0, "before the console");
        placed.assertStored(400);
        placed.finishAssembly();
        draw(helper, kept, 400, 100, "after the console");
        placed.assertStored(300);
        helper.succeed();
    }

    static void anAnswerKeptAtASocketFollowsARemovedAndAReplacedCore(GameTestHelper helper) {
        var placed = AdvancedGeneratorFixtures.charged(helper);
        var kept = find(helper, placed.leftSocket(), Direction.WEST);
        draw(helper, kept, 400, 100, "original core");
        placed.assertStored(300);
        placed.removeCore();
        draw(helper, kept, 0, 0, "no core");
        var replacement = placed.replaceCore();
        draw(helper, kept, 70, 70, "new core");
        replacement.assertStored(0);
        placed.assertStored(300);
        helper.succeed();
    }

    static void aTransferThatIsTakenBackLosesNoEnergy(GameTestHelper helper) {
        var placed = AdvancedGeneratorFixtures.charged(helper);
        var kept = find(helper, placed.leftSocket(), Direction.WEST);
        try (var tx = Transaction.openOuter()) {
            helper.assertValueEqual(kept.extract(100, tx), 100L, "trial draw");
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
        try (var tx = Transaction.openOuter()) {
            helper.assertValueEqual(kept.extract(100, tx), 100L, "trial draw");
            placed.assertStored(300);
            placed.removeCore();
            replacement = placed.replaceCore();
            helper.assertValueEqual(kept.getAmount(), 70L, "new charge before rollback");
        }
        placed.assertStored(400);
        replacement.assertStored(70);
        draw(helper, kept, 70, 70, "after rollback");
        replacement.assertStored(0);
        helper.succeed();
    }

    private static BlockApiLookup<EnergyStorage, Direction> disabledLookup() {
        var lookup =
                BlockApiLookup.get(
                        Constants.modLoc("gametest_disabled_energy"),
                        EnergyStorage.class,
                        Direction.class);
        TeamRebornEnergySwitch.registerProviders(lookup, false);
        return lookup;
    }

    static void aBridgeThatIsOffGivesNothingAtASocket(GameTestHelper helper) {
        var placed = AdvancedGeneratorFixtures.charged(helper);
        BlockPos cell = placed.leftSocket();
        draw(helper, find(helper, cell, Direction.WEST), 400, 100, "bridge on");
        placed.assertStored(300);
        checkDisabled(helper, cell, Direction.WEST);
        checkDisabled(helper, cell.east(), Direction.EAST);
        var core = placed.core().getBlockPos();
        checkDisabled(helper, core, Direction.NORTH);
        checkDisabled(helper, core.east().north(3).above(), Direction.NORTH);
        placed.assertStored(300);
        helper.succeed();
    }

    private static void checkDisabled(GameTestHelper helper, BlockPos pos, Direction side) {
        var storage = disabled.find(helper.getLevel(), pos, side);
        helper.assertTrue(storage == EnergyStorage.EMPTY, "disabled bridge missed " + pos);
        draw(helper, storage, 0, 0, "bridge off at " + pos);
    }
}
