package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Tests when an animal may ask a new path to the same goal. The numbers are times in ticks. */
class PathReplanTest {
    private static final long NOW = 1_000;

    @Test
    void theFirstNewPathIsAskedAtOnce() {
        assertTrue(PathReplan.mayAsk(NOW, PathReplan.NEVER, PathReplan.NEVER));
        assertTrue(PathReplan.mayAsk(0, PathReplan.NEVER, PathReplan.NEVER));
    }

    @Test
    void theNextOneIsAskedTwentyOneTicksLater() {
        assertFalse(PathReplan.mayAsk(NOW, NOW - 1, PathReplan.NEVER));
        assertFalse(PathReplan.mayAsk(NOW, NOW - 20, PathReplan.NEVER));
        assertTrue(PathReplan.mayAsk(NOW, NOW - 21, PathReplan.NEVER));
    }

    @Test
    void afterOneThatFoundNoWayTheNextOneToThatGoalIsAskedFortyTicksLater() {
        assertFalse(PathReplan.mayAsk(NOW, NOW - 21, NOW - 21));
        assertFalse(PathReplan.mayAsk(NOW, NOW - 39, NOW - 39));
        assertTrue(PathReplan.mayAsk(NOW, NOW - 40, NOW - 40));
    }

    /** The last plan went to this goal, and the one that failed went to it before. */
    @Test
    void bothWaitsCount() {
        assertFalse(PathReplan.mayAsk(NOW, NOW - 5, NOW - 50));
        assertTrue(PathReplan.mayAsk(NOW, NOW - 25, NOW - 50));
    }
}
