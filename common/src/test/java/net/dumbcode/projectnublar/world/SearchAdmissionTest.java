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
        SearchAdmission gate = new SearchAdmission(4, 0);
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
        SearchAdmission gate = new SearchAdmission(1, 0);
        assertTrue(ask(1, NOW, gate));
        assertFalse(ask(2, NOW, gate));

        assertFalse(ask(3, NOW + 20, gate), "the place of asker 2 is gone");
        assertTrue(ask(2, NOW + 20, gate));
        // The one behind it moved up.
        assertFalse(ask(4, NOW + 21, gate));
        assertTrue(ask(3, NOW + 21, gate));
    }

    @Test
    void anAskerThatIsSilentForTwentyOneTicksLosesItsPlace() {
        SearchAdmission gate = new SearchAdmission(1, 0);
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
        SearchAdmission gate = new SearchAdmission(1, 0);
        assertTrue(ask(1, NOW, gate));
        assertFalse(ask(2, NOW, gate));
        assertFalse(ask(3, NOW + 10, gate), "the place belongs to asker 2");

        assertFalse(ask(2, NOW + 21, gate), "asker 3 waits longer now");
        assertTrue(ask(3, NOW + 21, gate));
    }

    @Test
    void withTwoGatesAPlaceIsSpentOnlyWhenBothHaveOne() {
        SearchAdmission herd = new SearchAdmission(2, 0);
        SearchAdmission level = new SearchAdmission(1, 0);
        assertTrue(ask(1, NOW, herd, level));
        assertFalse(ask(2, NOW, herd, level), "the level has no place");
        // The herd still has its second place, because asker 2 spent none.
        assertTrue(ask(3, NOW, herd));
        assertFalse(ask(4, NOW, herd));
        assertTrue(ask(2, NOW + 1, herd, level));
    }

    @Test
    void anAskerThatTheFirstGateHoldsBackTakesNoPlaceOfTheSecond() {
        SearchAdmission herd = new SearchAdmission(1, 0);
        SearchAdmission level = new SearchAdmission(2, 0);
        assertTrue(ask(1, NOW, herd, level));
        assertFalse(ask(2, NOW, herd, level), "the herd has no place");
        assertTrue(ask(3, NOW, level), "asker 2 took a place of the level");
        assertFalse(ask(4, NOW, level));

        // Asker 5 waits in the line of the level, and then its herd holds it back.
        SearchAdmission otherHerd = new SearchAdmission(1, 0);
        assertFalse(ask(5, NOW, otherHerd, level));
        assertTrue(ask(6, NOW + 1, otherHerd));
        assertFalse(ask(5, NOW + 1, otherHerd, level));
        assertTrue(ask(4, NOW + 1, level));
        assertTrue(ask(7, NOW + 1, level), "asker 5 keeps a place that it cannot use");
        // It did not lose its place in the line of the level.
        assertTrue(ask(8, NOW + 2, level));
        assertFalse(ask(9, NOW + 2, level));
        assertTrue(ask(5, NOW + 2, otherHerd, level));
    }

    @Test
    void anAskerKeepsItsOrderInTheLineOfEachOfItsGates() {
        SearchAdmission herd = new SearchAdmission(1, 0);
        SearchAdmission level = new SearchAdmission(1, 0);
        assertTrue(ask(1, NOW, level));
        assertFalse(ask(2, NOW, herd, level), "the level has no place");
        assertTrue(ask(3, NOW, herd));
        assertFalse(ask(4, NOW, herd, level), "the herd has no place");

        assertFalse(ask(5, NOW + 1, herd), "the place belongs to asker 4");
        assertFalse(ask(4, NOW + 1, herd, level), "the level's place belongs to asker 2");
        assertFalse(ask(2, NOW + 1, herd, level), "the herd's place belongs to asker 5 now");

        // Asker 2 waited first, so it comes before both in the line of the herd too.
        assertFalse(ask(4, NOW + 2, herd, level));
        assertTrue(ask(2, NOW + 2, herd, level));
        assertTrue(ask(4, NOW + 3, herd, level));
        assertTrue(ask(5, NOW + 4, herd));
    }

    @Test
    void aRefusedAskWithNoQueueStandsInNoLineAndDelaysNoOtherAsker() {
        SearchAdmission gate = new SearchAdmission(1, 0);
        assertTrue(SearchAdmission.admitNoQueue(id(1), NOW, gate));
        assertFalse(SearchAdmission.admitNoQueue(id(2), NOW, gate));
        assertTrue(ask(3, NOW + 1, gate), "asker 2 stands in the line");

        // It comes after each one that waits, also after its own older request.
        assertFalse(ask(4, NOW + 1, gate));
        assertFalse(SearchAdmission.admitNoQueue(id(2), NOW + 2, gate));
        assertFalse(SearchAdmission.admitNoQueue(id(4), NOW + 2, gate));
        assertTrue(ask(4, NOW + 2, gate));
    }

    @Test
    void aWithdrawnAskerDelaysNoOtherAskerAndKeepsItsTimeBetweenGrants() {
        SearchAdmission gate = new SearchAdmission(1, 60);
        assertTrue(ask(1, NOW, gate));
        assertFalse(ask(2, NOW, gate));
        assertFalse(ask(3, NOW, gate));
        SearchAdmission.withdraw(id(2), gate);
        assertTrue(ask(3, NOW + 1, gate), "the withdrawn asker is still before it");

        SearchAdmission.withdraw(id(1), gate);
        assertFalse(ask(1, NOW + 59, gate), "its time between two grants is gone");
        assertTrue(ask(1, NOW + 60, gate));
    }

    @Test
    void aNewGoalOfAnAnimalThatWaitsStartsAtTheEndOfTheLine() {
        SearchAdmission gate = new SearchAdmission(1, 0);
        assertTrue(ask(1, NOW, gate));
        assertFalse(ask(2, NOW, gate));
        assertFalse(ask(3, NOW, gate));
        // The animal gives up its request and makes another one.
        SearchAdmission.withdraw(id(2), gate);
        assertFalse(ask(2, NOW, gate));

        assertFalse(ask(2, NOW + 1, gate));
        assertTrue(ask(3, NOW + 1, gate));
        assertTrue(ask(2, NOW + 2, gate));
    }

    @Test
    void aRestartedWaitCountsAlsoWithNoGrantBeforeAndAForgottenAskerHasNone() {
        SearchAdmission gate = new SearchAdmission(2, 60);
        gate.restartWait(id(1), NOW);
        assertFalse(ask(1, NOW + 59, gate));
        // An asker that may not search yet keeps no place from the others.
        assertTrue(ask(2, NOW + 59, gate));
        assertTrue(ask(3, NOW + 59, gate));

        assertFalse(ask(2, NOW + 60, gate));
        gate.forget(id(2));
        assertTrue(ask(2, NOW + 60, gate));
    }

    private static boolean ask(int asker, long gameTime, SearchAdmission... gates) {
        return SearchAdmission.admitAll(id(asker), gameTime, gates);
    }

    private static UUID id(int asker) {
        return new UUID(0, asker);
    }
}
