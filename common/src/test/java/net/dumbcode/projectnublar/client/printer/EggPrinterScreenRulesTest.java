package net.dumbcode.projectnublar.client.printer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.block.entity.EggPrinterMachine;
import net.dumbcode.projectnublar.client.printer.EggPrinterScreenRules.Glow;
import net.dumbcode.projectnublar.client.printer.EggPrinterScreenRules.Look;
import net.dumbcode.projectnublar.client.printer.EggPrinterScreenRules.OutputHistory;
import net.dumbcode.projectnublar.client.printer.EggPrinterScreenRules.TimeText;
import net.dumbcode.projectnublar.client.printer.EggPrinterScreenRules.UpgradeText;
import net.dumbcode.projectnublar.printer.rule.PrintFacts;
import net.dumbcode.projectnublar.printer.rule.PrintFacts.EggOutput;
import net.dumbcode.projectnublar.printer.rule.PrintRules;
import net.dumbcode.projectnublar.printer.rule.PrintState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Checks the printer screen against the approved places and the server's print states. */
class EggPrinterScreenRulesTest {
    private static final String KEY = "gui.projectnublar.egg_printer.";

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void theGaugeFillsFiftyFourPixelsAtThirty() {
        assertEquals(0, EggPrinterScreenRules.gaugeFillPx(0));
        assertEquals(27, EggPrinterScreenRules.gaugeFillPx(15));
        assertEquals(54, EggPrinterScreenRules.gaugeFillPx(30));
    }

    @Test
    void oneUnitInTheGaugeFillsTwoPixels() {
        assertEquals(2, EggPrinterScreenRules.gaugeFillPx(1));
    }

    @Test
    void theEggFillsSixtySixPixelsAtFullProgress() {
        assertEquals(0, EggPrinterScreenRules.eggFillPx(0.0F));
        assertEquals(26, EggPrinterScreenRules.eggFillPx(0.4F));
        assertEquals(50, EggPrinterScreenRules.eggFillPx(0.75F));
        assertEquals(66, EggPrinterScreenRules.eggFillPx(1.0F));
    }

    @Test
    void theTwoLinesAreAtTheFillTopAndThreeBelow() {
        assertEquals(List.of(40, 43), EggPrinterScreenRules.lineRows(26));
        assertEquals(List.of(62, 65), EggPrinterScreenRules.lineRows(4));
    }

    @Test
    void noLineShowsAtNoProgressAndAtFullProgress() {
        assertTrue(EggPrinterScreenRules.lineRows(0).isEmpty());
        assertTrue(EggPrinterScreenRules.lineRows(66).isEmpty());
    }

    @Test
    void aLineUnderThePictureIsLeftOut() {
        assertEquals(List.of(64), EggPrinterScreenRules.lineRows(2));
        assertEquals(List.of(63), EggPrinterScreenRules.lineRows(3));
    }

    @Test
    void eachStateHasItsChipTextAndLook() {
        assertChip(PrintState.IDLE, KEY + "chip.idle", Look.OK);
        assertChip(PrintState.NEEDS_SYRINGE, KEY + "chip.add_syringe", Look.WARN);
        assertChip(PrintState.NEEDS_BONE_MEAL, KEY + "chip.add_bone_meal", Look.WARN);
        assertChip(PrintState.PRINTING, KEY + "chip.printing", Look.RUN);
        assertChip(PrintState.DONE, KEY + "chip.done", Look.OK);
        assertChip(PrintState.FAILED, KEY + "chip.failed", Look.FAULT);
        assertChip(PrintState.NO_POWER, "issue.projectnublar.no_power", Look.FAULT);
        assertChip(PrintState.OUTPUT_FULL, "issue.projectnublar.output_full", Look.FAULT);
    }

    private static void assertChip(PrintState state, String key, Look look) {
        var chip = EggPrinterScreenRules.chip(state);
        assertEquals(key, chip.key());
        assertEquals(look, chip.look());
    }

    @Test
    void eachStateGlowsItsSlot() {
        assertNull(EggPrinterScreenRules.glowSlot(PrintState.IDLE));
        assertNull(EggPrinterScreenRules.glowSlot(PrintState.PRINTING));
        assertNull(EggPrinterScreenRules.glowSlot(PrintState.NO_POWER));
        assertEquals(
                new Glow(0, Look.WARN), EggPrinterScreenRules.glowSlot(PrintState.NEEDS_SYRINGE));
        assertEquals(
                new Glow(1, Look.WARN), EggPrinterScreenRules.glowSlot(PrintState.NEEDS_BONE_MEAL));
        assertEquals(new Glow(2, Look.OK), EggPrinterScreenRules.glowSlot(PrintState.DONE));
        assertEquals(new Glow(2, Look.WARN), EggPrinterScreenRules.glowSlot(PrintState.FAILED));
        assertEquals(
                new Glow(3, Look.WARN), EggPrinterScreenRules.glowSlot(PrintState.OUTPUT_FULL));
    }

    @Test
    void outputFullGlowsTheEmptySyringeOutput() {
        var facts = new PrintFacts(true, 16, 0, 16, EggOutput.EMPTY, false);
        PrintState state = PrintRules.state(false, false, facts);
        assertEquals(PrintState.OUTPUT_FULL, state);
        assertEquals(
                new Glow(EggPrinterMachine.SLOT_SYRINGE_OUTPUT, Look.WARN),
                EggPrinterScreenRules.glowSlot(state));
    }

    @Test
    void aGoodEggWithASyringeWaitingIsDoneInGreen() {
        var facts = new PrintFacts(true, 16, 0, 16, EggOutput.EGG, false);
        PrintState state = PrintRules.state(false, false, facts);
        assertChip(state, KEY + "chip.done", Look.OK);
        assertEquals(
                new Glow(EggPrinterMachine.SLOT_EGG_OUTPUT, Look.OK),
                EggPrinterScreenRules.glowSlot(state));
    }

    @Test
    void aBrokenEggGlowsTheEggOutputInTheWarnLook() {
        var facts = new PrintFacts(true, 16, 0, 16, EggOutput.OTHER, false);
        PrintState state = PrintRules.state(false, false, facts);
        assertChip(state, KEY + "chip.failed", Look.FAULT);
        assertEquals(
                new Glow(EggPrinterMachine.SLOT_EGG_OUTPUT, Look.WARN),
                EggPrinterScreenRules.glowSlot(state));
    }

    @Test
    void theOutputOverridesTheClockAndTheHoverNeedsProgress() {
        assertEquals(1.0F, EggPrinterScreenRules.eggProgress(EggOutput.EGG, 0.0F));
        assertEquals(0.0F, EggPrinterScreenRules.eggProgress(EggOutput.OTHER, 1.0F));
        assertEquals(0.4F, EggPrinterScreenRules.eggProgress(EggOutput.EMPTY, 0.4F));
        assertFalse(EggPrinterScreenRules.showTime(EggOutput.EGG, 1.0F));
        assertFalse(EggPrinterScreenRules.showTime(EggOutput.OTHER, 0.4F));
        assertFalse(EggPrinterScreenRules.showTime(EggOutput.EMPTY, 0.0F));
        assertTrue(EggPrinterScreenRules.showTime(EggOutput.EMPTY, 0.001F));
    }

    @Test
    void eggReadyShowsOnlyWhenAGoodEggArrives() {
        assertFalse(EggPrinterScreenRules.eggArrived(null, EggOutput.EGG));
        assertFalse(EggPrinterScreenRules.eggArrived(EggOutput.EGG, EggOutput.EGG));
        assertFalse(EggPrinterScreenRules.eggArrived(EggOutput.EMPTY, EggOutput.OTHER));
        assertFalse(EggPrinterScreenRules.eggArrived(EggOutput.EGG, EggOutput.EMPTY));
        assertTrue(EggPrinterScreenRules.eggArrived(EggOutput.EMPTY, EggOutput.EGG));
        assertTrue(EggPrinterScreenRules.eggArrived(EggOutput.OTHER, EggOutput.EGG));
    }

    @Test
    void anEggThatCameWhileThePrinterWasAwayGivesNoMessage() {
        var outputs = new OutputHistory();
        outputs.keep(EggOutput.EMPTY);
        outputs.settled(1);
        assertFalse(outputs.eggArrived(EggOutput.EGG));
        outputs.keep(EggOutput.EGG);

        outputs.keep(EggOutput.EMPTY);
        outputs.settled(1);
        assertTrue(outputs.eggArrived(EggOutput.EGG), "the next egg is news");
    }

    @Test
    void theTimeTextCountsDown() {
        assertEquals(new TimeText(10, 0, 0), EggPrinterScreenRules.timeText(0, 12_000));
        assertEquals(new TimeText(6, 0, 40), EggPrinterScreenRules.timeText(4800, 12_000));
        assertEquals(new TimeText(0, 1, 99), EggPrinterScreenRules.timeText(11_999, 12_000));
        assertEquals(new TimeText(0, 0, 100), EggPrinterScreenRules.timeText(12_000, 12_000));
        assertEquals(new TimeText(60, 0, 50), EggPrinterScreenRules.timeText(72_000, 144_000));
        TimeText shown = EggPrinterScreenRules.timeText(4800, 12_000);
        assertTrue(shown.matches(4819, 12_000));
        assertFalse(shown.matches(4820, 12_000));
        assertFalse(EggPrinterScreenRules.timeText(4, 10).matches(5, 10));
    }

    @Test
    void theInstalledChipWaitsForTheSyncedPrintTime() {
        assertNull(EggPrinterScreenRules.installedChipText(0));
        assertEquals(
                new UpgradeText(KEY + "tooltip.chip.installed", "7"),
                EggPrinterScreenRules.installedChipText(8400));
        assertEquals(
                new UpgradeText(KEY + "tooltip.chip.installed", "0.017"),
                EggPrinterScreenRules.installedChipText(20));
    }

    @Test
    void theUpgradeTextsNameTheChipTimeAndTheSensor() {
        assertEquals(
                new UpgradeText(KEY + "tooltip.chip.empty", null),
                EggPrinterScreenRules.emptyChipText());
        assertEquals(
                new UpgradeText(KEY + "tooltip.chip.installed", "8"),
                EggPrinterScreenRules.installedChipText(9600));
        assertEquals(
                new UpgradeText(KEY + "tooltip.chip.installed", "4"),
                EggPrinterScreenRules.installedChipText(4800));
        assertEquals(
                new UpgradeText(KEY + "tooltip.chip.installed", "0.008"),
                EggPrinterScreenRules.installedChipText(10));
        assertEquals(
                new UpgradeText(KEY + "tooltip.sensor.empty", null),
                EggPrinterScreenRules.sensorText(false));
        assertEquals(
                new UpgradeText(KEY + "tooltip.sensor.installed", null),
                EggPrinterScreenRules.sensorText(true));
    }

    @Test
    void theUpgradeSlotsAreSideBySideUnderTheEgg() {
        var slots = EggPrinterMachine.LAYOUT.slots();
        var chip = slots.get(EggPrinterMachine.SLOT_CHIP);
        var sensor = slots.get(EggPrinterMachine.SLOT_SENSOR);
        assertEquals(61, chip.x());
        assertEquals(104, chip.y());
        assertEquals(99, sensor.x());
        assertEquals(104, sensor.y());
        assertEquals(58, EggPrinterScreenRules.frameStart(chip.x()));
        assertEquals(101, EggPrinterScreenRules.frameStart(chip.y()));
        assertEquals(96, EggPrinterScreenRules.frameStart(sensor.x()));
        assertEquals(101, EggPrinterScreenRules.frameStart(sensor.y()));
    }
}
