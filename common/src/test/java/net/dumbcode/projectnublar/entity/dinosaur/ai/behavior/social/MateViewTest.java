package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import java.util.function.LongToDoubleFunction;
import org.junit.jupiter.api.Test;

class MateViewTest {
    private static final double EPSILON = 1.0E-9;

    @Test
    void aMateBehindIsNotSeen() {
        assertFalse(MateView.sees(1, 0, -4, 0), "straight behind");
        assertFalse(MateView.sees(1, 0, Math.cos(degrees(121)), Math.sin(degrees(121))));
        assertFalse(MateView.sees(1, 0, Math.cos(degrees(-121)), Math.sin(degrees(-121))));
        assertTrue(MateView.sees(1, 0, Math.cos(degrees(119)), Math.sin(degrees(119))));
        assertTrue(MateView.sees(1, 0, Math.cos(degrees(-119)), Math.sin(degrees(-119))));
        assertTrue(MateView.sees(0, 0.1, 3, 5), "ahead, with a heading of another length");
    }

    @Test
    void theMeanOffsetOfWeightsOneAndPointThreeFiveIsTheHandComputedOne() {
        // (4 x 1 + 2 x 1 + 10 x 0.35) / 2.35 and (0 + 6 x 1 - 4 x 0.35) / 2.35
        double[] out = new double[2];
        assertTrue(
                MateView.meanOffset(
                        new double[] {4, 0, 2, 6, 10, -4}, new double[] {1, 1, 0.35}, 3, out));
        assertEquals(4.042_553_191_489, out[0], EPSILON);
        assertEquals(1.957_446_808_511, out[1], EPSILON);
    }

    @Test
    void withAWeightSumOfZeroThereIsNoPull() {
        double[] out = {7, 8};
        assertFalse(MateView.meanOffset(new double[] {4, 0}, new double[] {1}, 0, out));
        assertFalse(MateView.meanOffset(new double[] {4, 0}, new double[] {0}, 1, out));
        assertArrayEquals(new double[] {7, 8}, out);
    }

    @Test
    void theOffsetIsTheSameTenThousandBlocksAway() {
        double[] mates = {3.25, 1.5, -2.75, 6.125, 5.5, -4.0625};
        double[] here = new double[2];
        double[] farAway = new double[2];
        double[] weights = {1, 0.35, 1};
        assertTrue(MateView.meanOffset(offsetsFrom(0, mates), weights, 3, here));
        assertTrue(MateView.meanOffset(offsetsFrom(10_000, mates), weights, 3, farAway));
        assertArrayEquals(here, farAway, EPSILON);
    }

    /** The offsets of mates as an animal takes them, when the whole herd stands so far along x. */
    private static double[] offsetsFrom(double far, double[] mates) {
        double selfX = far + 0.3;
        double selfZ = -far + 0.7;
        double[] offsets = new double[mates.length];
        for (int i = 0; i < mates.length; i += 2) {
            offsets[i] = far + mates[i] - selfX;
            offsets[i + 1] = -far + mates[i + 1] - selfZ;
        }
        return offsets;
    }

    private static double degrees(double angle) {
        return Math.toRadians(angle);
    }

    /** The first tick in which a member that follows its mates counts as stuck, or -1. */
    private static long stuckAt(LongToDoubleFunction way, LongToDoubleFunction nearest) {
        ProgressMonitor monitor = new ProgressMonitor();
        MateView.Progress progress = new MateView.Progress();
        monitor.reset(Double.NaN, 0);
        for (long tick = 0; tick <= 200; tick++) {
            double measure = progress.update(way.applyAsDouble(tick), nearest.applyAsDouble(tick));
            if (monitor.update(measure, false, tick, ProgressMonitor.WINDOW_TICKS)) {
                return tick;
            }
        }
        return -1;
    }

    @Test
    void aMemberThatWalksAsFastAsItsMateIsNotStuck() {
        // Seen in game: a Brachiosaurus 7.3 blocks behind the next one, both at 0.051 per tick.
        assertEquals(-1, stuckAt(tick -> 0.051 * tick, tick -> 7.3));
        assertEquals(-1, stuckAt(tick -> 0.051 * tick, tick -> 7.3 + 0.1 * tick), "it falls back");
    }

    @Test
    void aMemberThatStandsWhileAMateComesNearerIsNotStuck() {
        assertEquals(-1, stuckAt(tick -> 0, tick -> 20 - 0.05 * tick));
    }

    @Test
    void aMemberThatStandsIsStuckAfterOneWindow() {
        assertEquals(40, stuckAt(tick -> 0, tick -> 7.3));
        assertEquals(40, stuckAt(tick -> 0, tick -> 7.3 + 0.05 * tick), "its mate walks off");
    }

    @Test
    void swayingOnTheSpotIsNoProgress() {
        assertEquals(40, stuckAt(tick -> 0.3 * (tick % 2), tick -> 7.3 - 0.3 * (tick % 2)));
        assertEquals(40, stuckAt(tick -> 0, tick -> 7.3 + 0.4 * (tick % 2)), "its mate sways");
    }

    /** A Gallimimus that faces along z: its trunk is 1.23 blocks long to the front, 0.40 back. */
    private static LevelBodies.Body bodyAt(double x, double z, double speed) {
        return new LevelBodies.Body(
                1,
                new UUID(0, 1),
                null,
                x,
                64,
                z,
                0,
                speed,
                0,
                1,
                TrunkGapTest.GALLIMIMUS,
                440,
                false,
                false,
                false,
                false);
    }

    @Test
    void aPlaceOnWhichAMateStandsIsTaken() {
        LevelBodies.Body self = bodyAt(0, 0, 0.1);
        // In line, 2.63 blocks from place to place leave the 1 block that two must keep.
        assertTrue(MateView.isTaken(self, bodyAt(0, 10, 0), 0, 10, 0, 1), "on the same place");
        assertTrue(MateView.isTaken(self, bodyAt(0, 10, 0), 0, 7.4, 0, 1), "2.6 behind it");
        assertFalse(MateView.isTaken(self, bodyAt(0, 10, 0), 0, 7.3, 0, 1), "2.7 behind it");
        assertFalse(MateView.isTaken(self, bodyAt(0, 10, 0.1), 0, 10, 0, 1), "it walks on");
        assertFalse(
                MateView.isTaken(self, bodyAt(0, 1, 0), 0, 10, 0, 1), "it stands here, not there");
    }

    @Test
    void aMateThatStandsNearASlotIsNotInIt() {
        LevelBodies.Body self = bodyAt(0, 0, 0.1);
        // Slots lie 2.8 apart in a closed column, and a mate has arrived up to 1.0 beside its own.
        LevelBodies.Body arrived = bodyAt(0, 11.8, 0);
        assertTrue(MateView.isTaken(self, arrived, 0, 10, 0, 1), "nearer than the hard minimum");
        assertFalse(MateView.standsIn(self, arrived, 0, 10, 0, 1), "but the trunks do not touch");
        assertTrue(MateView.standsIn(self, bodyAt(0, 11.6, 0), 0, 10, 0, 1), "1.6: they touch");
        assertFalse(MateView.standsIn(self, bodyAt(0, 10, 0.1), 0, 10, 0, 1), "it walks on");
    }
}
