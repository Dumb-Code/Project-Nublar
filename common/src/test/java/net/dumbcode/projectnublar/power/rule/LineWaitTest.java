package net.dumbcode.projectnublar.power.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.dumbcode.projectnublar.power.rule.LineWait.LineState;
import net.dumbcode.projectnublar.power.rule.LineWait.Verdict;

import org.junit.jupiter.api.Test;

/** When a line runs, waits or gets the work of the time away, and how the lines share a tick. */
class LineWaitTest {

    @Test
    void changedMembersComeFirst() {
        assertEquals(Verdict.DROP, LineWait.verdict(new LineState(true, 0, 0, true, true, 0)));
        assertEquals(Verdict.DROP, LineWait.verdict(new LineState(true, 0, 2, true, true, 0)));
        assertEquals(Verdict.DROP, LineWait.verdict(new LineState(true, 1, 2, true, true, 400)));
        assertEquals(Verdict.DROP, LineWait.verdict(new LineState(true, 1, 2, false, true, 0)));
    }

    @Test
    void aWholeLineThatOwesNothingRuns() {
        assertEquals(Verdict.RUN, LineWait.verdict(new LineState(false, 0, 0, true, true, 0)));
        assertEquals(Verdict.RUN, LineWait.verdict(new LineState(false, 0, 0, false, true, 0)));
    }

    @Test
    void aWholeLineThatOwesTimeSettlesAtOnce() {
        assertEquals(Verdict.SETTLE, LineWait.verdict(new LineState(false, 0, 1, true, true, 0)));
        assertEquals(Verdict.SETTLE, LineWait.verdict(new LineState(false, 0, 3, false, true, 0)));
        assertEquals(Verdict.SETTLE, LineWait.verdict(new LineState(false, 0, 1, true, true, 400)));
    }

    @Test
    void aWaitWithNoTickingGeneratorHasNoLimit() {
        assertEquals(Verdict.WAIT, LineWait.verdict(new LineState(false, 1, 0, false, true, 0)));
        assertEquals(
                Verdict.WAIT, LineWait.verdict(new LineState(false, 1, 2, false, true, 1_000_000)));
    }

    @Test
    void aGeneratorAloneWaitsWithoutALimit() {
        assertEquals(
                Verdict.WAIT, LineWait.verdict(new LineState(false, 1, 1, true, false, 1_000_000)));
    }

    @Test
    void theWaitEndsAtFourHundredTicks() {
        assertEquals(Verdict.WAIT, LineWait.verdict(new LineState(false, 1, 2, true, true, 0)));
        assertEquals(Verdict.WAIT, LineWait.verdict(new LineState(false, 1, 2, true, true, 399)));
        assertEquals(
                Verdict.SETTLE_WITHOUT_ABSENT,
                LineWait.verdict(new LineState(false, 1, 2, true, true, 400)));
    }

    @Test
    void theLinesTakeTurns() {
        assertTurns(1, 2_000, 2_000, 1, 1);
        assertTurns(3, 666, 2_000, 3, 1);
        assertTurns(10, 200, 2_000, 10, 1);
        assertTurns(10, 200, 2_000, 5_000, 1);
        assertTurns(1, 150, 150, 1, 1);

        // A line with more members has shorter turns, but never one of no tick.
        assertTurns(1, 200, 2_000, 1, 10);
        assertTurns(2, 250, 2_000, 2, 4);
        assertTurns(10, 100, 2_000, 20, 2);
        assertTurns(1, 1, 150, 1, 300);
    }

    private static void assertTurns(
            int turns, int sliceTicks, int budgetMemberTicks, int lines, int members) {
        assertEquals(turns, LineWait.turns(budgetMemberTicks, lines));
        assertEquals(sliceTicks, LineWait.sliceTicks(budgetMemberTicks, lines, members));
    }
}
