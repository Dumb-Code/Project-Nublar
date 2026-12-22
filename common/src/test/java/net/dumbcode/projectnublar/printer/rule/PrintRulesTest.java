package net.dumbcode.projectnublar.printer.rule;

import static net.dumbcode.projectnublar.printer.rule.PrintFacts.EggOutput.EGG;
import static net.dumbcode.projectnublar.printer.rule.PrintFacts.EggOutput.EMPTY;
import static net.dumbcode.projectnublar.printer.rule.PrintFacts.EggOutput.OTHER;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import net.dumbcode.projectnublar.machine.rule.MachineIssue;
import org.junit.jupiter.api.Test;

/** The printer's inputs, result, screen state and machine faults. */
class PrintRulesTest {
    private static final PrintFacts READY = new PrintFacts(true, 16, 0, 16, EMPTY, true);
    private static final PrintFacts EMPTY_PRINTER = new PrintFacts(false, 0, 0, 16, EMPTY, true);
    private static final PrintFacts LOW_GAUGE = new PrintFacts(true, 15, 1, 16, EMPTY, true);
    private static final PrintFacts FULL_SYRINGES = new PrintFacts(true, 16, 0, 16, EMPTY, false);
    private static final PrintFacts GOOD_EGG = new PrintFacts(true, 16, 0, 16, EGG, true);
    private static final PrintFacts CRACKED_EGG = new PrintFacts(true, 16, 0, 16, OTHER, true);

    @Test
    void theGaugeTakesWhatFits() {
        assertEquals(30, PrintRules.intake(64, 0));
        assertEquals(16, PrintRules.intake(64, 14));
        assertEquals(0, PrintRules.intake(64, 30));
        assertEquals(0, PrintRules.intake(64, 31));
    }

    @Test
    void aStackOfSixtyFourPrintsFourEggs() {
        int slot = 64;
        int gauge = 0;
        int[] refills = {30, 16, 16, 2};
        int[] remaining = {34, 18, 2, 0};
        int[] afterPrint = {14, 14, 14, 0};
        for (int egg = 0; egg < 4; egg++) {
            int taken = PrintRules.intake(slot, gauge);
            assertEquals(refills[egg], taken);
            slot -= taken;
            gauge += taken;
            assertEquals(remaining[egg], slot);
            assertTrue(PrintRules.canRun(new PrintFacts(true, gauge, slot, 16, EMPTY, true)));
            gauge -= 16;
            assertEquals(afterPrint[egg], gauge);
        }
        assertEquals(0, PrintRules.intake(slot, gauge));
        assertFalse(PrintRules.canRun(new PrintFacts(true, gauge, slot, 16, EMPTY, true)));
    }

    @Test
    void aRollUnderTheChanceFails() {
        assertTrue(PrintRules.fails(0.05F, 0.10, false));
        assertFalse(PrintRules.fails(0.10F, 0.10, false));
        assertFalse(PrintRules.fails(0.25F, 0.25, false));
    }

    @Test
    void withASensorNoRollFails() {
        assertFalse(PrintRules.fails(0.0F, 1.0, true));
    }

    @Test
    void twoHundredRollsOfSeedSevenFailSixteenTimes() {
        assertEquals(16, failures(200));
    }

    @Test
    void theRateOverAHundredThousandRollsIsTenPercent() {
        assertEquals(9892, failures(100_000));
    }

    private static int failures(int rolls) {
        Random random = new Random(7);
        int count = 0;
        for (int i = 0; i < rolls; i++) {
            if (PrintRules.fails(random.nextFloat(), 0.10, false)) {
                count++;
            }
        }
        return count;
    }

    @Test
    void tenMinutesAreTwelveThousandTicks() {
        assertEquals(12_000, PrintRules.runTicks(10));
        assertEquals(144_000, PrintRules.runTicks(120));
    }

    @Test
    void aPrintNeedsBothInputsAndRoomInBothOutputs() {
        assertTrue(PrintRules.canRun(READY));
        assertEquals(0, PrintRules.issueBits(READY));
        assertFalse(PrintRules.canRun(new PrintFacts(false, 16, 0, 16, EMPTY, true)));
        assertFalse(PrintRules.canRun(LOW_GAUGE));
        assertFalse(PrintRules.canRun(GOOD_EGG));
        assertFalse(PrintRules.canRun(CRACKED_EGG));
        assertFalse(PrintRules.canRun(FULL_SYRINGES));
        assertTrue(PrintRules.canRun(new PrintFacts(true, 15, 0, 15, EMPTY, true)));
    }

    @Test
    void noPowerComesBeforeEveryOtherState() {
        PrintFacts needsSyringe = new PrintFacts(false, 1, 0, 16, EMPTY, true);
        PrintFacts[] cases = {
            EMPTY_PRINTER, needsSyringe, LOW_GAUGE, READY, FULL_SYRINGES, GOOD_EGG, CRACKED_EGG
        };
        for (PrintFacts facts : cases) {
            assertEquals(PrintState.NO_POWER, PrintRules.state(true, false, facts));
            assertEquals(PrintState.NO_POWER, PrintRules.state(true, true, facts));
        }
    }

    @Test
    void aRunningTaskWithAnEmptyEggOutputIsPrinting() {
        assertEquals(PrintState.PRINTING, PrintRules.state(false, true, READY));
        assertEquals(PrintState.PRINTING, PrintRules.state(false, true, FULL_SYRINGES));
    }

    @Test
    void aCrackedEggShowsPrintFailed() {
        PrintFacts cracked = new PrintFacts(false, 16, 0, 16, OTHER, true);
        assertEquals(PrintState.FAILED, PrintRules.state(false, false, cracked));
        assertEquals(0, PrintRules.issueBits(cracked));
    }

    @Test
    void anUnincubatedEggShowsDone() {
        PrintFacts waiting = new PrintFacts(false, 0, 0, 16, EGG, true);
        assertEquals(PrintState.DONE, PrintRules.state(false, false, waiting));
        assertEquals(0, PrintRules.issueBits(waiting));
    }

    @Test
    void aFullSyringeOutputBlocksTheNextPrint() {
        assertEquals(PrintState.OUTPUT_FULL, PrintRules.state(false, false, FULL_SYRINGES));
        assertEquals(
                MachineIssue.maskOf(MachineIssue.OUTPUT_FULL), PrintRules.issueBits(FULL_SYRINGES));
    }

    @Test
    void aSyringeThatWaitsForBoneMealRaisesNoInput() {
        assertEquals(PrintState.NEEDS_BONE_MEAL, PrintRules.state(false, false, LOW_GAUGE));
        assertEquals(MachineIssue.maskOf(MachineIssue.NO_INPUT), PrintRules.issueBits(LOW_GAUGE));
        PrintFacts blocked = new PrintFacts(true, 15, 0, 16, EMPTY, false);
        assertEquals(PrintState.NEEDS_BONE_MEAL, PrintRules.state(false, false, blocked));
        assertEquals(MachineIssue.maskOf(MachineIssue.NO_INPUT), PrintRules.issueBits(blocked));
    }

    @Test
    void boneMealInTheGaugeOrSlotNeedsASyringe() {
        PrintFacts gauge = new PrintFacts(false, 1, 0, 16, EMPTY, true);
        PrintFacts slot = new PrintFacts(false, 0, 1, 16, EMPTY, true);
        assertEquals(PrintState.NEEDS_SYRINGE, PrintRules.state(false, false, gauge));
        assertEquals(PrintState.NEEDS_SYRINGE, PrintRules.state(false, false, slot));
    }

    @Test
    void anEmptyPrinterIsIdle() {
        assertEquals(PrintState.IDLE, PrintRules.state(false, false, EMPTY_PRINTER));
    }

    @Test
    void aRunningTaskWithAnItemInTheEggOutputIsNotPrinting() {
        assertEquals(PrintState.FAILED, PrintRules.state(false, true, CRACKED_EGG));
        assertEquals(PrintState.DONE, PrintRules.state(false, true, GOOD_EGG));
    }

    @Test
    void aBrokenEggAndAWaitingEggComeBeforeOutputFull() {
        assertEquals(PrintState.FAILED, PrintRules.state(false, false, CRACKED_EGG));
        assertEquals(PrintState.DONE, PrintRules.state(false, false, GOOD_EGG));
        int full = MachineIssue.maskOf(MachineIssue.OUTPUT_FULL);
        assertEquals(full, PrintRules.issueBits(CRACKED_EGG));
        assertEquals(full, PrintRules.issueBits(GOOD_EGG));
    }

    @Test
    void aPrinterWithNoSyringeRaisesNoFault() {
        assertEquals(0, PrintRules.issueBits(EMPTY_PRINTER));
        assertEquals(0, PrintRules.issueBits(new PrintFacts(false, 16, 0, 16, EMPTY, false)));
    }

    @Test
    void anUnknownStateIdIsIdle() {
        assertEquals(PrintState.IDLE, PrintState.byId(-1));
        assertEquals(PrintState.IDLE, PrintState.byId(8));
    }

    @Test
    void theScreenStatesKeepTheirWireIds() {
        PrintState[] states = {
            PrintState.IDLE,
            PrintState.NEEDS_SYRINGE,
            PrintState.NEEDS_BONE_MEAL,
            PrintState.PRINTING,
            PrintState.NO_POWER,
            PrintState.OUTPUT_FULL,
            PrintState.DONE,
            PrintState.FAILED
        };
        for (int id = 0; id < states.length; id++) {
            assertEquals(id, states[id].id());
            assertEquals(states[id], PrintState.byId(id));
        }
    }
}
