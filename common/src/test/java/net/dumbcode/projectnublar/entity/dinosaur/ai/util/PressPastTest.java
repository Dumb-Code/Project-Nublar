package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PressPastTest {
    private static final int ORDER = 7;
    private static final long START = 1_000;

    private final PressPast press = new PressPast();

    /** Waits in so many ticks, one after the other, and returns the last one. */
    private long waitFor(int ticks, long from) {
        for (int i = 0; i < ticks; i++) {
            this.press.countWait(ORDER, from + i);
        }
        return from + ticks - 1;
    }

    @Test
    void itPressesOnAfterAShortWaitAndOnlyForSoLong() {
        assertFalse(this.press.isOn(ORDER, START));
        long last = this.waitFor(PressPast.WAIT_TICKS - 1, START);
        assertFalse(this.press.isOn(ORDER, last + 1));
        last = this.waitFor(1, last + 1);
        assertTrue(this.press.isOn(ORDER, last + PressPast.PRESS_TICKS - 1));
        assertFalse(this.press.isOn(ORDER, last + PressPast.PRESS_TICKS));
    }

    @Test
    void twoCallsInATickCountOnce() {
        for (int i = 0; i < PressPast.WAIT_TICKS; i++) {
            this.press.countWait(ORDER, START);
        }
        assertFalse(this.press.isOn(ORDER, START));
    }

    @Test
    void afterAPauseTheCountBeginsAnew() {
        long last = this.waitFor(PressPast.WAIT_TICKS - 1, START);
        long later = last + PressPast.PAUSE_TICKS + 1;
        this.press.countWait(ORDER, later);
        assertFalse(this.press.isOn(ORDER, later));
    }

    @Test
    void theNextOrderBeginsAnew() {
        long last = this.waitFor(PressPast.WAIT_TICKS, START);
        assertTrue(this.press.isOn(ORDER, last + 1));
        assertFalse(this.press.isOn(ORDER + 1, last + 1));
        this.press.countWait(ORDER + 1, last + 1);
        assertFalse(this.press.isOn(ORDER + 1, last + 1));
    }
}
