package net.dumbcode.projectnublar.power.rule;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The flicker guard: 4 flips of a network's power in 100 ticks hold it unpowered for 100 ticks. */
class FlickerGuardTest {

    @Test
    void fourFlipsIn100TicksHoldFor100Ticks() {
        FlickerGuard guard = new FlickerGuard();
        guard.recordFlip(1_000L);
        guard.recordFlip(1_030L);
        guard.recordFlip(1_060L);
        assertFalse(guard.isHolding(1_060L));

        guard.recordFlip(1_099L);

        assertTrue(guard.isHolding(1_099L));
        assertTrue(guard.isHolding(1_198L));
    }

    @Test
    void threeFlipsDoNotHold() {
        FlickerGuard guard = new FlickerGuard();
        guard.recordFlip(0L);
        guard.recordFlip(10L);
        guard.recordFlip(20L);

        assertFalse(guard.isHolding(20L));
    }

    @Test
    void fourFlipsSpreadOverMoreThan100TicksDoNotHold() {
        FlickerGuard guard = new FlickerGuard();
        guard.recordFlip(0L);
        guard.recordFlip(40L);
        guard.recordFlip(80L);
        guard.recordFlip(100L);

        assertFalse(guard.isHolding(100L));

        // The last four flips now fall within 100 ticks: 40, 80, 100, 130.
        guard.recordFlip(130L);
        assertTrue(guard.isHolding(130L));
    }

    @Test
    void theHoldEnds() {
        FlickerGuard guard = new FlickerGuard();
        guard.recordFlip(0L);
        guard.recordFlip(1L);
        guard.recordFlip(2L);
        guard.recordFlip(3L);

        assertTrue(guard.isHolding(102L));
        assertFalse(guard.isHolding(103L));
    }
}
