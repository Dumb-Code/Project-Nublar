package net.dumbcode.projectnublar.client.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.dumbcode.projectnublar.client.machine.WorkLoops.Action;
import org.junit.jupiter.api.Test;

class WorkLoopsTest {
    @Test
    void aWorkingEntryWithNoActiveSoundIsStarted() {
        assertEquals(Action.START, WorkLoops.decide(true, false, false, true));
    }

    @Test
    void aWorkingEntryWithAnActiveSoundIsNotStartedAgain() {
        assertEquals(Action.START, WorkLoops.decide(true, false, false, true));
        assertEquals(Action.KEEP, WorkLoops.decide(true, true, false, true));
    }

    @Test
    void anEntryOfARemovedOwnerOrAnotherLevelIsDropped() {
        assertEquals(Action.START, WorkLoops.decide(true, false, false, true));
        assertEquals(Action.DROP, WorkLoops.decide(true, false, true, true));
        assertEquals(Action.DROP, WorkLoops.decide(true, false, false, false));
        assertEquals(Action.DROP, WorkLoops.decide(true, true, true, true));
        assertEquals(Action.DROP, WorkLoops.decide(true, true, false, false));
    }

    @Test
    void anEntryThatStillFadesIsKept() {
        assertEquals(Action.KEEP, WorkLoops.decide(false, true, false, true));
        assertEquals(Action.DROP, WorkLoops.decide(false, false, false, true));
        assertEquals(Action.DROP, WorkLoops.decide(false, true, true, true));
        assertEquals(Action.DROP, WorkLoops.decide(false, true, false, false));
    }
}
