package net.dumbcode.projectnublar.processor.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.dumbcode.projectnublar.processor.rule.ProcessorStatus.Inputs;
import net.dumbcode.projectnublar.processor.rule.ProcessorStatus.Kind;
import org.junit.jupiter.api.Test;

class ProcessorStatusTest {
    @Test
    void theFirstMissingInputWinsInOrder() {
        assertEquals(
                Kind.INSERT_FILTER,
                ProcessorStatus.of(new Inputs(false, false, false, false), false));
        assertEquals(
                Kind.ADD_WATER, ProcessorStatus.of(new Inputs(true, false, false, false), false));
        assertEquals(
                Kind.INSERT_TEST_TUBE,
                ProcessorStatus.of(new Inputs(true, true, false, false), false));
        assertEquals(
                Kind.INSERT_FOSSIL, ProcessorStatus.of(new Inputs(true, true, true, false), false));
    }

    @Test
    void allInputsGiveProcessing() {
        Inputs ready = new Inputs(true, true, true, true);
        assertEquals(Kind.PROCESSING, ProcessorStatus.of(ready, false));
        assertEquals(Kind.PROCESSING, ProcessorStatus.of(ready, true));
    }

    @Test
    void aTubeInTheGridWithAnInputMissingGivesDone() {
        assertEquals(Kind.DONE, ProcessorStatus.of(new Inputs(false, true, true, true), true));
    }

    @Test
    void noTubeAndAMissingInputAsksForIt() {
        assertEquals(
                Kind.ADD_WATER, ProcessorStatus.of(new Inputs(true, false, true, true), false));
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
