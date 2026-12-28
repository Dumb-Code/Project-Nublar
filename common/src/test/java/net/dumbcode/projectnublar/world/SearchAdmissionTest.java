package net.dumbcode.projectnublar.world;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Who may search in a tick, and who waits. The askers have the numbers 1, 2, 3 and so on. */
class SearchAdmissionTest {
    private static final long NOW = 1_000;

    @Test
    void fourAskersAreAdmittedInATickAndTheFifthIsServedFirstInTheNext() {
        SearchAdmission gate = new SearchAdmission(4);
        for (int asker = 1; asker <= 4; asker++) {
            assertTrue(ask(asker, NOW, gate), "asker " + asker);
        }
        assertFalse(ask(5, NOW, gate));
        assertFalse(ask(6, NOW, gate));

        // Three new ones ask before the two that wait. Two places are kept for these.
        assertTrue(ask(7, NOW + 1, gate));
        assertTrue(ask(8, NOW + 1, gate));
        assertFalse(ask(9, NOW + 1, gate));
        assertTrue(ask(5, NOW + 1, gate));
        assertTrue(ask(6, NOW + 1, gate));
        assertFalse(ask(10, NOW + 1, gate));
    }

    @Test
    void aGapOfExactlyTwentyTicksKeepsThePlace() {
        SearchAdmission gate = new SearchAdmission(1);
        assertTrue(ask(1, NOW, gate));
        assertFalse(ask(2, NOW, gate));

        assertFalse(ask(3, NOW + 20, gate), "the place of asker 2 is gone");
        assertTrue(ask(2, NOW + 20, gate));
        // The one behind it moved up.
        assertFalse(ask(4, NOW + 21, gate));
        assertTrue(ask(3, NOW + 21, gate));
    }

    @Test
    void anAskerThatAsksAgainKeepsItsPlaceInTheLine() {
        SearchAdmission gate = new SearchAdmission(1);
        assertTrue(ask(1, NOW, gate));
        assertFalse(ask(2, NOW, gate));
        assertFalse(ask(3, NOW, gate));
        assertFalse(ask(2, NOW, gate));

        assertFalse(ask(3, NOW + 1, gate), "asker 2 went to the end");
        assertTrue(ask(2, NOW + 1, gate));
    }

    @Test
    void theTwentyTicksCountFromTheLastAsk() {
        SearchAdmission gate = new SearchAdmission(1);
        assertTrue(ask(1, NOW, gate));
        assertFalse(ask(2, NOW, gate));
        assertFalse(ask(3, NOW, gate));
        assertFalse(ask(3, NOW + 15, gate));

        assertFalse(ask(4, NOW + 30, gate), "the place of asker 3 is gone");
        assertTrue(ask(3, NOW + 30, gate));
    }

    @Test
    void anAskerThatIsSilentForTwentyOneTicksLosesItsPlace() {
        SearchAdmission gate = new SearchAdmission(1);
        assertTrue(ask(1, NOW, gate));
        assertFalse(ask(2, NOW, gate));

        assertTrue(ask(3, NOW + 21, gate), "asker 2 still has its place");
        // Asker 2 begins again at the end.
        assertFalse(ask(4, NOW + 21, gate));
        assertFalse(ask(2, NOW + 21, gate));
        assertFalse(ask(2, NOW + 22, gate));
        assertTrue(ask(4, NOW + 22, gate));
    }

    @Test
    void aSilentAskerThatComesBackBeforeTheOthersAlsoStartsAtTheEnd() {
        SearchAdmission gate = new SearchAdmission(1);
        assertTrue(ask(1, NOW, gate));
        assertFalse(ask(2, NOW, gate));
        assertFalse(ask(3, NOW + 10, gate), "the place belongs to asker 2");

        assertFalse(ask(2, NOW + 21, gate), "asker 3 waits longer now");
        assertTrue(ask(3, NOW + 21, gate));
    }

    @Test
    void aRefusedAskWithNoQueueStandsInNoLineAndDelaysNoOtherAsker() {
        SearchAdmission gate = new SearchAdmission(1);
        assertTrue(gate.admitNoQueue(id(1), NOW));
        assertFalse(gate.admitNoQueue(id(2), NOW));
        assertTrue(ask(3, NOW + 1, gate), "asker 2 stands in the line");

        // It comes after each one that waits, also after its own older request.
        assertFalse(ask(4, NOW + 1, gate));
        assertFalse(gate.admitNoQueue(id(2), NOW + 2));
        assertFalse(gate.admitNoQueue(id(4), NOW + 2));
        assertTrue(ask(4, NOW + 2, gate));
    }

    @Test
    void aWithdrawnAskerDelaysNoOtherAsker() {
        SearchAdmission gate = new SearchAdmission(1);
        assertTrue(ask(1, NOW, gate));
        assertFalse(ask(2, NOW, gate));
        assertFalse(ask(3, NOW, gate));
        gate.withdraw(id(2));
        assertTrue(ask(3, NOW + 1, gate), "the withdrawn asker is still before it");
    }

    @Test
    void aNewGoalOfAnAnimalThatWaitsStartsAtTheEndOfTheLine() {
        SearchAdmission gate = new SearchAdmission(1);
        assertTrue(ask(1, NOW, gate));
        assertFalse(ask(2, NOW, gate));
        assertFalse(ask(3, NOW, gate));
        // The animal gives up its request and makes another one.
        gate.withdraw(id(2));
        assertFalse(ask(2, NOW, gate));

        assertFalse(ask(2, NOW + 1, gate));
        assertTrue(ask(3, NOW + 1, gate));
        assertTrue(ask(2, NOW + 2, gate));
    }

    private static boolean ask(int asker, long gameTime, SearchAdmission gate) {
        return gate.admit(id(asker), gameTime);
    }

    private static UUID id(int asker) {
        return new UUID(0, asker);
    }
}
