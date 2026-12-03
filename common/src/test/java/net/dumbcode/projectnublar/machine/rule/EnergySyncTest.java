package net.dumbcode.projectnublar.machine.rule;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * A shown energy value syncs at once when it reaches or leaves empty or full, else only after a
 * change of at least 1 % of the capacity and at most once per interval.
 */
class EnergySyncTest {
    /**
     * A test buffer whose 1 % is not a whole number: 2.56 FE, so 3 FE is the smallest change. The
     * Basic Generator's 20,000 FE buffer follows the same rule: a change of at least 200 FE.
     */
    private static final int CAPACITY = 256;

    @Test
    void noChangeNeverSyncs() {
        assertFalse(EnergySync.isDue(100, 100, CAPACITY, true));
        assertFalse(EnergySync.isDue(0, 0, CAPACITY, true));
        assertFalse(EnergySync.isDue(CAPACITY, CAPACITY, CAPACITY, true));
    }

    @Test
    void reachingOrLeavingEmptySyncsAtOnce() {
        assertTrue(EnergySync.isDue(1, 0, CAPACITY, false), "to empty");
        assertTrue(EnergySync.isDue(0, 1, CAPACITY, false), "from empty");
    }

    @Test
    void reachingOrLeavingFullSyncsAtOnce() {
        assertTrue(EnergySync.isDue(CAPACITY - 1, CAPACITY, CAPACITY, false), "to full");
        assertTrue(EnergySync.isDue(CAPACITY, CAPACITY - 1, CAPACITY, false), "from full");
    }

    @Test
    void aChangeBelowOnePercentWaits() {
        assertFalse(EnergySync.isDue(100, 102, CAPACITY, true), "2 FE is below 2.56 FE");
        assertFalse(EnergySync.isDue(100, 98, CAPACITY, true), "2 FE down is below 2.56 FE");
    }

    @Test
    void aChangeOfOnePercentSyncsOnlyAfterTheInterval() {
        assertFalse(EnergySync.isDue(100, 103, CAPACITY, false), "within the interval");
        assertTrue(EnergySync.isDue(100, 103, CAPACITY, true), "after the interval");
        assertTrue(EnergySync.isDue(100, 97, CAPACITY, true), "down, after the interval");
    }

    @Test
    void aLargeCapacityDoesNotOverflow() {
        assertTrue(EnergySync.isDue(1, Integer.MAX_VALUE - 1, Integer.MAX_VALUE, true));
        assertFalse(EnergySync.isDue(1, 2, Integer.MAX_VALUE, true));
    }

    @Test
    void aCapacityBelowOneIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> EnergySync.isDue(0, 1, 0, true));
    }
}
