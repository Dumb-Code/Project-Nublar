package net.dumbcode.projectnublar.machine.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Work at one speed and the readings of the same work at other speeds. */
class RunShareTest {
    private static final long FULL = 1L << 50;

    @Test
    void aRunOfNTicksEndsExactlyAtTickN() {
        assertEquals(FULL, RunShare.FULL);
        for (int time : new int[] {1, 2, 7, 1200, 4800, 11_520_000}) {
            long step = RunShare.perTick(time);
            assertTrue((time - 1) * step < FULL, "early finish at " + time);
            assertTrue(time * step >= FULL, "late finish at " + time);
        }
    }

    @Test
    void ticksAndShareRoundTripWithinOneTick() {
        for (int time : new int[] {1, 2, 7, 1200, 4800, 36_000, 11_520_000}) {
            for (int ticks : new int[] {0, time / 3, time / 2, time - 1}) {
                assertEquals(ticks, RunShare.ticks(RunShare.ofTicks(ticks, time), time));
            }
            long share = FULL / 3;
            int shown = RunShare.ticks(share, time);
            assertTrue(Math.abs(RunShare.ofTicks(shown, time) - share) < Math.ceilDiv(FULL, time));
        }
        assertEquals(0, RunShare.ofTicks(-1, 8));
        assertEquals(7 * (FULL / 8), RunShare.ofTicks(Integer.MAX_VALUE, 8));
    }

    @Test
    void ticksRoundToTheNearestTickHalfUp() {
        long done = RunShare.ofTicks(9001, 36_000);
        assertEquals(7501, RunShare.ticks(done, 30_000));
        assertEquals(4501, RunShare.ticks(done, 18_000));
        assertEquals(0, RunShare.ticks(FULL / 16 - 1, 8));
        assertEquals(1, RunShare.ticks(FULL / 16, 8));
    }

    @Test
    void ticksNeverGiveTheWholeRunBelowFull() {
        for (int time : new int[] {1, 2, 200, 36_000, 11_520_000}) {
            assertEquals(time - 1, RunShare.ticks(FULL - 1, time));
        }
    }

    @Test
    void largeSharesConvertRightAt36000And11520000Ticks() {
        assertEquals(9000, RunShare.ticks(FULL / 4, 36_000));
        assertEquals(18_000, RunShare.ticks(FULL / 2, 36_000));
        assertEquals(35_999, RunShare.ticks(FULL - 31_274_997_413L, 36_000));
        assertEquals(2_880_000, RunShare.ticks(FULL / 4, 11_520_000));
        assertEquals(5_760_000, RunShare.ticks(FULL / 2, 11_520_000));
        assertEquals(11_519_999, RunShare.ticks(FULL - 97_734_367L, 11_520_000));
    }

    @Test
    void aChangedRunTimeKeepsThePerMille() {
        long done = RunShare.ofTicks(3, 8);
        assertEquals(375, RunShare.perMille(done));
        assertEquals(2, RunShare.ticks(done, 4));
        assertEquals(375, RunShare.perMille(done));
        assertEquals(999, RunShare.perMille(FULL - 1));
    }

    @Test
    void aHundredChangesWithNoTickAddNothing() {
        long done = RunShare.ofTicks(9001, 36_000);
        for (int i = 0; i < 100; i++) {
            boolean hot = i % 2 == 0;
            assertEquals(hot ? 4501 : 9001, RunShare.ticks(done, hot ? 18_000 : 36_000));
        }
        assertEquals(9001, RunShare.ticks(done, 36_000));
    }
}
