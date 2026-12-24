package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class HoleWatchTest {
    private static final int RANK = 3;

    private final HoleWatch watch = new HoleWatch();

    @Test
    void aFollowerThatComesNoNearerIsKeptAwayAfterItsPatience() {
        assertFalse(this.walk(HoleWatch.PATIENCE_TICKS, 5, RANK));
        assertTrue(this.watch.update(5, RANK));
    }

    @Test
    void aStepNearerStartsTheTimeAgain() {
        this.walk(HoleWatch.PATIENCE_TICKS, 5, RANK);
        assertFalse(this.watch.update(4.4, RANK));
    }

    @Test
    void aSmallSwingToAndFroIsNoStep() {
        this.walk(HoleWatch.PATIENCE_TICKS - 1, 5, RANK);
        this.watch.update(4.6, RANK);
        assertTrue(this.watch.update(5.4, RANK));
    }

    @Test
    void anotherPlaceInTheOrderStartsTheTimeAgain() {
        this.walk(HoleWatch.PATIENCE_TICKS, 5, RANK);
        assertFalse(this.walk(HoleWatch.PATIENCE_TICKS, 5, RANK - 1));
    }

    @Test
    void aFollowerNearItsSlotOrWithNoneIsNeverKeptAway() {
        assertFalse(this.walk(2 * HoleWatch.PATIENCE_TICKS, HoleWatch.FAR_BLOCKS, RANK));
        assertFalse(this.walk(2 * HoleWatch.PATIENCE_TICKS, Double.NaN, RANK));
    }

    /** Walks so many ticks at one distance; returns the last answer. */
    private boolean walk(int ticks, double away, int rank) {
        boolean isKeptAway = false;
        for (int tick = 0; tick < ticks; tick++) {
            isKeptAway = this.watch.update(away, rank);
        }
        return isKeptAway;
    }
}
