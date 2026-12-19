package net.dumbcode.projectnublar.client.sequencer.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.client.sequencer.screen.SynthesisLayout.Tank;
import net.dumbcode.projectnublar.client.sequencer.screen.SynthesisTabRules.Begin;
import net.dumbcode.projectnublar.client.sequencer.screen.SynthesisTabRules.Chip;
import net.dumbcode.projectnublar.client.sequencer.screen.SynthesisTabRules.Glow;
import net.dumbcode.projectnublar.sequencer.rule.SynthesisBlock;
import org.junit.jupiter.api.Test;

/** The server's reason, the immediate answer to a click and the numbers above each bar. */
class SynthesisTabRulesTest {
    @Test
    void eachRowOfTheTableHasItsChipItsGlowAndItsBegin() {
        row(false, SynthesisBlock.WAIT, Chip.HIDDEN, Glow.NONE, Begin.DIM);
        row(false, SynthesisBlock.OUTPUT_FULL, Chip.DONE, Glow.RESULT, Begin.DIM);
        row(false, SynthesisBlock.DRIVE, Chip.NEXT, Glow.NONE, Begin.DIM);
        row(false, SynthesisBlock.DINOSAUR, Chip.NEXT, Glow.NONE, Begin.DIM);
        row(false, SynthesisBlock.DNA, Chip.NEXT, Glow.NONE, Begin.DIM);
        row(false, SynthesisBlock.NO_POWER, Chip.FAULT, Glow.NONE, Begin.DIM);
        row(false, SynthesisBlock.NONE, Chip.READY, Glow.BEGIN, Begin.READY);
        row(true, SynthesisBlock.NONE, Chip.RUNNING, Glow.NONE, Begin.CANCEL);
        row(true, SynthesisBlock.OUTPUT_FULL, Chip.FAULT, Glow.NONE, Begin.CANCEL);
        row(true, SynthesisBlock.NO_POWER, Chip.FAULT, Glow.NONE, Begin.CANCEL);
        for (boolean running : new boolean[] {false, true}) {
            Begin button = running ? Begin.CANCEL : Begin.DIM;
            row(running, SynthesisBlock.WATER, Chip.NEXT, Glow.WATER, button);
            row(running, SynthesisBlock.SUGAR, Chip.NEXT, Glow.SUGAR, button);
            row(running, SynthesisBlock.BONE_MATTER, Chip.NEXT, Glow.BONE_MATTER, button);
            row(running, SynthesisBlock.PLANT_MATTER, Chip.NEXT, Glow.PLANT_MATTER, button);
            row(running, SynthesisBlock.EMBRYO, Chip.NEXT, Glow.EMBRYO, button);
        }
    }

    private static void row(
            boolean running, SynthesisBlock reason, Chip chip, Glow glow, Begin begin) {
        assertEquals(chip, SynthesisTabRules.chip(running, reason), reason.name());
        assertEquals(glow, SynthesisTabRules.glow(running, reason), reason.name());
        assertEquals(begin, SynthesisTabRules.begin(running, reason), reason.name());
    }

    @Test
    void aResultInTheOutputSlotSaysDoneAndBeginSaysOutputFull() {
        assertEquals(Chip.DONE, SynthesisTabRules.chip(false, SynthesisBlock.OUTPUT_FULL));
        assertEquals(
                SynthesisBlock.OUTPUT_FULL,
                SynthesisTabRules.offReason(false, SynthesisBlock.OUTPUT_FULL));
        assertEquals(
                SynthesisBlock.NONE, SynthesisTabRules.offReason(true, SynthesisBlock.OUTPUT_FULL));
    }

    @Test
    void waitShowsNoChipAndADimBegin() {
        row(false, SynthesisBlock.WAIT, Chip.HIDDEN, Glow.NONE, Begin.DIM);
        assertFalse(SynthesisTabRules.canPress(true, false, false, SynthesisBlock.WAIT));
    }

    @Test
    void beginTakesClicksOnlyWithNoReasonOrWhileTheSwitchIsOn() {
        for (SynthesisBlock reason : SynthesisBlock.values()) {
            assertEquals(
                    reason == SynthesisBlock.NONE,
                    SynthesisTabRules.canPress(true, false, false, reason));
            assertTrue(SynthesisTabRules.canPress(true, false, true, reason));
        }
    }

    @Test
    void beginTakesNoClickUnderAPopUpOrOnAnotherTab() {
        for (boolean running : new boolean[] {false, true}) {
            assertFalse(SynthesisTabRules.canPress(true, true, running, SynthesisBlock.NONE));
            assertFalse(SynthesisTabRules.canPress(false, false, running, SynthesisBlock.NONE));
        }
    }

    @Test
    void onlyOneThingGlows() {
        for (SynthesisBlock reason : SynthesisBlock.values()) {
            for (boolean running : new boolean[] {false, true}) {
                Glow glow = SynthesisTabRules.glow(running, reason);
                assertEquals(!running && reason == SynthesisBlock.NONE, glow == Glow.BEGIN);
                assertEquals(!running && reason == SynthesisBlock.OUTPUT_FULL, glow == Glow.RESULT);
                if (glow != Glow.NONE && glow != Glow.RESULT && glow != Glow.BEGIN) {
                    assertEquals(reason.name(), glow.name());
                }
            }
        }
    }

    @Test
    void aPressShowsTheRunUntilTheServerAnswersOrTwentyTicksPass() {
        var press = new SynthesisTabRules.Press();
        press.begin(7);
        assertTrue(press.running(false, SynthesisBlock.NONE, 7));
        assertTrue(press.running(true, SynthesisBlock.NONE, 7));
        assertFalse(press.running(false, SynthesisBlock.NONE, 7));
        press.begin(7);
        assertFalse(press.running(false, SynthesisBlock.NO_POWER, 7));
        assertFalse(press.running(false, SynthesisBlock.NONE, 7));
        press.begin(7);
        assertFalse(press.running(false, SynthesisBlock.NONE, 8));
        press.begin(8);
        for (int tick = 0; tick < 20; tick++) {
            assertTrue(press.running(false, SynthesisBlock.NONE, 8));
            press.tick();
        }
        assertFalse(press.running(false, SynthesisBlock.NONE, 8));
        press.cancel();
        assertFalse(press.running(true, SynthesisBlock.NO_POWER, 8));
        assertFalse(press.running(false, SynthesisBlock.NONE, 8));
        assertTrue(press.running(true, SynthesisBlock.NONE, 8));
        press.cancel();
        for (int tick = 0; tick < 20; tick++) {
            assertFalse(press.running(true, SynthesisBlock.NONE, 8));
            press.tick();
        }
        assertTrue(press.running(true, SynthesisBlock.NONE, 8));
    }

    @Test
    void theFirstDoneCountShowsNoMessageAndAChangeShowsOne() {
        var runs = new SynthesisTabRules.Completions();
        assertFalse(runs.changed(32_767));
        assertFalse(runs.changed(32_767));
        assertTrue(runs.changed(0));
        assertFalse(runs.changed(0));
        runs.leave();
        assertFalse(runs.changed(2));
        assertTrue(runs.changed(3));
    }

    @Test
    void theRiskLineHidesAtBeginAndReturnsAtCancel() {
        var press = new SynthesisTabRules.Press();
        assertTrue(SynthesisTabRules.showsRisk(false));
        press.begin(7);
        assertFalse(SynthesisTabRules.showsRisk(press.running(false, SynthesisBlock.NONE, 7)));
        assertFalse(SynthesisTabRules.showsRisk(press.running(true, SynthesisBlock.NO_POWER, 7)));
        press.cancel();
        assertTrue(SynthesisTabRules.showsRisk(press.running(true, SynthesisBlock.NO_POWER, 7)));
    }

    @Test
    void onlyTheTankNamedByTheServerTurnsAmberDuringARun() {
        for (Tank tank : Tank.values()) {
            for (SynthesisBlock reason : SynthesisBlock.values()) {
                boolean named = tank.name().equals(reason.name());
                assertEquals(named, SynthesisTabRules.isTankLow(tank, true, reason, 7, 8));
                assertEquals(named, SynthesisTabRules.isTankLow(tank, true, reason, 8, 8));
                assertTrue(SynthesisTabRules.isTankLow(tank, false, reason, 7, 8));
                assertFalse(SynthesisTabRules.isTankLow(tank, false, reason, 8, 8));
            }
        }
    }

    @Test
    void aCompletionShowsDoneWhileTheSwitchIsStillOn() {
        var runs = new SynthesisTabRules.Completions();
        var press = new SynthesisTabRules.Press();
        assertFalse(SynthesisPage.noteCompletion(runs, press, 7));
        assertTrue(press.running(true, SynthesisBlock.NONE, 7));

        // The menu reports the result two ticks before the block update switches the run off.
        SynthesisBlock reason = SynthesisBlock.OUTPUT_FULL;
        assertTrue(SynthesisPage.noteCompletion(runs, press, 8));
        for (int tick = 0; tick < 2; tick++) {
            boolean running = press.running(true, reason, 8);
            assertFalse(running);
            assertTrue(SynthesisTabRules.showsRisk(running));
            row(running, reason, Chip.DONE, Glow.RESULT, Begin.DIM);
            press.tick();
            assertFalse(SynthesisPage.noteCompletion(runs, press, 8));
        }
        assertFalse(press.running(false, reason, 8));
        assertTrue(press.running(true, SynthesisBlock.NONE, 8));
    }

    @Test
    void thePercentCountsOnlyCompletedTicksAndStopsAtOneHundred() {
        assertEquals(0, SynthesisTabRules.progressPercent(0, 0));
        assertEquals(0, SynthesisTabRules.progressPercent(119, 12_000));
        assertEquals(42, SynthesisTabRules.progressPercent(5099, 12_000));
        assertEquals(99, SynthesisTabRules.progressPercent(11_999, 12_000));
        assertEquals(100, SynthesisTabRules.progressPercent(3000, 2400));
    }

    @Test
    void theTickIsAtOneRunsUse() {
        assertEquals(48, SynthesisTabRules.tickX(96, 8, 16));
        assertEquals(25, SynthesisTabRules.tickX(84, 3, 10));
        assertEquals(0, SynthesisTabRules.tickX(84, 0, 0));
    }

    @Test
    void theFillIsNeverWiderThanItsArea() {
        assertEquals(96, SynthesisTabRules.lit(96, 5000, 3000));
        assertEquals(1, SynthesisTabRules.lit(84, 1, 3000));
        assertEquals(0, SynthesisTabRules.lit(84, 0, 3000));
        assertEquals(0, SynthesisTabRules.lit(84, 0, 0));
        assertEquals(59, SynthesisTabRules.lit(84, 7, 10));
    }

    @Test
    void waterShowsItsRealPercentAboveTheLimit() {
        assertEquals(167, SynthesisTabRules.waterPercent(5000, 3000));
        assertEquals(67, SynthesisTabRules.waterPercent(1000, 1500));
    }

    @Test
    void aFullIronTankShowsOneHundredPercent() {
        assertEquals(100, SynthesisTabRules.waterPercent(1500, 1500));
    }
}
