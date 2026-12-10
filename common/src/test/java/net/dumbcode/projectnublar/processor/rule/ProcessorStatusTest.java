package net.dumbcode.projectnublar.processor.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.dumbcode.projectnublar.machine.rule.MachineIssue;
import net.dumbcode.projectnublar.processor.rule.ProcessorStatus.Kind;
import org.junit.jupiter.api.Test;

class ProcessorStatusTest {
    @Test
    void theFirstMissingInputWinsInOrder() {
        assertEquals(Kind.INSERT_FILTER, ProcessorStatus.of(false, false, false, false, false, 0));
        assertEquals(Kind.ADD_WATER, ProcessorStatus.of(true, false, false, false, false, 0));
        assertEquals(Kind.INSERT_TEST_TUBE, ProcessorStatus.of(true, true, false, false, false, 0));
        assertEquals(Kind.INSERT_FOSSIL, ProcessorStatus.of(true, true, true, false, false, 0));
    }

    @Test
    void allInputsGiveProcessing() {
        assertEquals(Kind.PROCESSING, ProcessorStatus.of(true, true, true, true, false, 0));
        assertEquals(Kind.PROCESSING, ProcessorStatus.of(true, true, true, true, true, 0));
    }

    @Test
    void withAllInputsNoPowerAndAFullOutputNameTheFault() {
        int noPower = MachineIssue.maskOf(MachineIssue.NO_POWER);
        int outputFull = MachineIssue.maskOf(MachineIssue.OUTPUT_FULL);
        assertEquals(Kind.NO_POWER, ProcessorStatus.of(true, true, true, true, false, noPower));
        assertEquals(
                Kind.OUTPUT_FULL, ProcessorStatus.of(true, true, true, true, true, outputFull));
    }

    @Test
    void noPowerWinsOverAFullOutput() {
        int both = MachineIssue.maskOf(MachineIssue.OUTPUT_FULL, MachineIssue.NO_POWER);
        assertEquals(Kind.NO_POWER, ProcessorStatus.of(true, true, true, true, true, both));
    }

    @Test
    void otherIssuesKeepTheRunChip() {
        int others = MachineIssue.maskOf(MachineIssue.NO_INPUT, MachineIssue.WRONG_FILTER);
        assertEquals(Kind.PROCESSING, ProcessorStatus.of(true, true, true, true, false, others));
    }

    @Test
    void aMissingSupplyWinsOverAFault() {
        int both = MachineIssue.maskOf(MachineIssue.NO_POWER, MachineIssue.OUTPUT_FULL);
        assertEquals(Kind.INSERT_FILTER, ProcessorStatus.of(false, true, true, true, false, both));
        assertEquals(Kind.DONE, ProcessorStatus.of(true, true, false, true, true, both));
    }

    @Test
    void aTubeInTheGridWithAnInputMissingGivesDone() {
        assertEquals(Kind.DONE, ProcessorStatus.of(false, true, true, true, true, 0));
    }

    @Test
    void noTubeAndAMissingInputAsksForIt() {
        assertEquals(Kind.ADD_WATER, ProcessorStatus.of(true, false, true, true, false, 0));
    }

    @Test
    void fourMinutesShowAs4m0s() {
        assertEquals(4, ProcessorStatus.minutesLeft(4800));
        assertEquals(0, ProcessorStatus.secondsLeft(4800));
    }

    @Test
    void theTimeCountsDownInWholeSeconds() {
        assertEquals(3, ProcessorStatus.minutesLeft(4660));
        assertEquals(53, ProcessorStatus.secondsLeft(4660));
        assertEquals(1, ProcessorStatus.secondsLeft(1));
        assertEquals(1, ProcessorStatus.minutesLeft(1199));
        assertEquals(0, ProcessorStatus.secondsLeft(1199));
    }
}
