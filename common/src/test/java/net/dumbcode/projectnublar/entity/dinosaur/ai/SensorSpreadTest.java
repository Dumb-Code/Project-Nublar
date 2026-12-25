package net.dumbcode.projectnublar.entity.dinosaur.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.entity.dinosaur.ai.sensor.SensorSpread;
import org.junit.jupiter.api.Test;

/** The scans of a herd that loads in one tick. SmartBrainLib scans at the first tick when due. */
class SensorSpreadTest {
    private static final int PERIOD = 20;
    private static final int HERD = 100;
    private static final long START = 12_345;

    @Test
    void afterTheFirstScanAHerdScansFiveAtATime() {
        int[] scans = new int[5 * PERIOD];
        for (int id = 700; id < 700 + HERD; id++) {
            for (int tick = 0; tick < scans.length; ) {
                scans[tick]++;
                tick += SensorSpread.ticksToNextScan(START + tick, id, PERIOD);
            }
        }

        assertEquals(HERD, scans[0], "the first tick has every animal");
        for (int tick = 1; tick < scans.length; tick++) {
            assertEquals(HERD / PERIOD, scans[tick], "scans in tick " + tick);
        }
    }

    @Test
    void aScanComesOneTickBeforeTheLeaderLooks() {
        for (int id = 0; id < 45; id++) {
            long scan = START + SensorSpread.ticksToNextScan(START, id, PERIOD);
            assertEquals(0, Math.floorMod(scan + 1 + id, PERIOD), "id " + id);
        }
    }

    @Test
    void aMissedTickLosesNoScan() {
        for (int step : new int[] {2, 3, 7, 33}) {
            long due = START;
            int scans = 0;
            for (long now = START; now < START + 100L * PERIOD; now += step) {
                if (due <= now) {
                    due = now + SensorSpread.ticksToNextScan(now, 7, PERIOD);
                    scans++;
                }
            }
            int fewest = step < PERIOD ? 99 : 100 * PERIOD / step;
            assertTrue(scans >= fewest, scans + " scans with a tick in every " + step);
        }
    }

    @Test
    void theWaitIsOneTickToOnePeriod() {
        for (int period : new int[] {1, 20, 200}) {
            for (long time : new long[] {0, 1, 19, 1_000_000_000_000L}) {
                for (int id : new int[] {0, 1, Integer.MAX_VALUE}) {
                    int wait = SensorSpread.ticksToNextScan(time, id, period);
                    assertTrue(wait >= 1 && wait <= period, wait + " of " + period);
                }
            }
        }
    }
}
