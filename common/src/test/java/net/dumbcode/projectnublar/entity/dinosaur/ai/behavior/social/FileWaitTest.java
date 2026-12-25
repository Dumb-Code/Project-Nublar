package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class FileWaitTest {
    /**
     * A log of a follower that paced before its own free gap: its place on the trail each 20 ticks,
     * and between these it yielded to a mate again and again.
     */
    private static final double[] PACES = {
        18.9, 20.1, 21.1, 21.1, 20.4, 19.3, 19.2, 19.2, 19.2, 19.6, 20.8, 21.0, 21.1, 21.1, 21.1,
        21.1
    };

    private final FileWait wait = new FileWait();

    @Test
    void aFollowerThatPacesBeforeTheGapWaitsTooLong() {
        int first = -1;
        for (int now = 0; now < 20 * PACES.length && first < 0; now++) {
            first = this.wait.isTooLong(PACES[now / 20], false, true, now) ? now : -1;
        }
        // At 40 it is the farthest, and the time counts from there.
        assertEquals(200, first);
    }

    @Test
    void oneThatGetsOnOrIsHeldByAnotherHerdDoesNot() {
        for (int now = 0; now < 1_000; now++) {
            assertFalse(this.wait.isTooLong(0.01 * now, false, true, now), "tick " + now);
        }
        for (int now = 1_000; now < 2_000; now++) {
            assertFalse(this.wait.isTooLong(10, true, true, now), "tick " + now);
        }
    }

    /** Its last ask found no path, so it may not ask before tick 200. */
    @Test
    void theAnswerWaitsUntilTheFollowerMayAskButNotWhenItGetsOnBefore() {
        for (int now = 0; now < 200; now++) {
            assertFalse(this.wait.isTooLong(10, false, false, now), "tick " + now);
        }
        assertTrue(this.wait.isTooLong(10, false, true, 200));
        assertFalse(this.wait.isTooLong(10, false, true, 201), "it asked");

        FileWait getsOn = new FileWait();
        for (int now = 0; now < 200; now++) {
            getsOn.isTooLong(10, false, false, now);
        }
        assertFalse(getsOn.isTooLong(11, false, true, 200));
    }

    /** It waits for its turn in the file every 100 ticks: nobody looks then. */
    @Test
    void aTickWithoutALookBeginsANewWait() {
        for (int now = 0; now < 1_000; now++) {
            if (now % 100 != 0) {
                assertFalse(this.wait.isTooLong(10, false, true, now), "tick " + now);
            }
        }
    }
}
