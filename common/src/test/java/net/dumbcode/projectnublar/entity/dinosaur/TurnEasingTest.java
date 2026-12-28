package net.dumbcode.projectnublar.entity.dinosaur;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TurnEasingTest {

    private static final float EPSILON = 1.0E-4F;

    /** The top turn of an adult and of a Velociraptor hatchling, in degrees per tick. */
    private static final double ADULT = 10D;

    private static final double HATCHLING = 20D;

    /** The speed-up and the braking of a turn at a top turn of 10: the constants before F2.1. */
    private static final float ADULT_RAMP = 2F;

    private static float[] turn(float total) {
        return turn(total, ADULT);
    }

    /** Turns toward a fixed target yaw change from rest; returns the steps, one per tick. */
    private static float[] turn(float total, double maxTurn) {
        float[] steps = new float[100];
        float done = 0F;
        float rate = 0F;
        int tick = 0;
        while (Math.abs(total - done) > 0F && tick < steps.length) {
            rate = TurnEasing.yawStep(total - done, rate, maxTurn);
            steps[tick++] = rate;
            done += rate;
        }
        return java.util.Arrays.copyOf(steps, tick);
    }

    @Test
    void aTurnStartsSlowly() {
        // P12b: the turn rate ramps in instead of jumping to the full 10 degrees in the first tick.
        assertEquals(ADULT_RAMP, TurnEasing.yawStep(30F, 0F, ADULT), EPSILON);
        assertEquals(-ADULT_RAMP, TurnEasing.yawStep(-30F, 0F, ADULT), EPSILON);
        assertEquals(4F, TurnEasing.yawStep(30F, 0F, HATCHLING), EPSILON);
    }

    @Test
    void aTurnLandsExactlyWithoutOvershootAndNeverPassesTheTopRate() {
        for (float total : new float[] {2F, 5F, 30F, -30F, 60F, 90F, -179F}) {
            float[] steps = turn(total);
            float done = 0F;
            for (float step : steps) {
                assertTrue(
                        Math.signum(step) == Math.signum(total),
                        "a step against the turn for " + total);
                assertTrue(Math.abs(step) <= ADULT + EPSILON, "above the top rate for " + total);
                done += step;
                assertTrue(Math.abs(done) <= Math.abs(total) + EPSILON, "overshoot for " + total);
            }
            assertEquals(total, done, EPSILON, "did not land for " + total);
            assertTrue(
                    steps.length <= 30, "too slow for " + total + ": " + steps.length + " ticks");
        }
    }

    @Test
    void aLongTurnReachesTheTopRateThenEasesOut() {
        float[] steps = turn(90F);
        float peak = 0F;
        int peakAt = 0;
        for (int i = 0; i < steps.length; i++) {
            if (steps[i] > peak) {
                peak = steps[i];
                peakAt = i;
            }
        }
        assertEquals(ADULT, peak, EPSILON);
        for (int i = 1; i <= peakAt; i++) {
            assertTrue(
                    steps[i] - steps[i - 1] <= ADULT_RAMP + EPSILON,
                    "ramp-in faster than the acceleration");
        }
        for (int i = peakAt + 1; i < steps.length; i++) {
            assertTrue(steps[i] <= steps[i - 1] + EPSILON, "the rate rises again after the peak");
        }
        assertTrue(
                steps[steps.length - 1] < peak / 2F,
                "no easing out: last step " + steps[steps.length - 1]);
    }

    @Test
    void aTurnTheOtherWayStartsFromRest() {
        assertEquals(ADULT_RAMP, TurnEasing.yawStep(30F, -10F, ADULT), EPSILON);
        assertEquals(0F, TurnEasing.yawStep(0F, 7F, ADULT), EPSILON);
    }

    @Test
    void theBodyEasesTowardTheYaw() {
        // P12b: the body yaw moves a fraction of the way each tick (at most 15 degrees), instead of
        // copying the yaw.
        assertEquals(10F * TurnEasing.BODY_TURN_FRACTION, TurnEasing.bodyStep(10F, ADULT), EPSILON);
        assertEquals(
                -10F * TurnEasing.BODY_TURN_FRACTION, TurnEasing.bodyStep(-10F, ADULT), EPSILON);
        assertEquals(15F, TurnEasing.bodyStep(170F, ADULT), EPSILON);
        assertEquals(0.5F, TurnEasing.bodyStep(0.5F, ADULT), EPSILON, "a small gap closes at once");
        float gap = 90F;
        int ticks = 0;
        while (gap != 0F && ticks < 50) {
            gap -= TurnEasing.bodyStep(gap, ADULT);
            ticks++;
        }
        assertEquals(0F, gap, EPSILON);
        assertTrue(ticks < 20, "the body takes too long: " + ticks);
    }

    @Test
    void aThirtyDegreeTurnIsSofterAndNeverOvershoots() {
        // P13b item 4 (ruling 8): a slower ramp, 2, 4, 6, 8, 6.3, 3.7 degrees (P12b: 3, 6, 9, 8.5,
        // 3.5). The gap to
        // the new heading only shrinks while the turn runs.
        float[] steps = turn(30F);
        float[] expected = {2F, 4F, 6F, 8F, 6.325F, 3.675F};
        assertEquals(expected.length, steps.length, "ticks for a 30-degree turn");
        float left = 30F;
        for (int i = 0; i < steps.length; i++) {
            assertEquals(expected[i], steps[i], 1.0E-3F, "step " + i);
            left -= steps[i];
            assertTrue(left >= -1.0E-3F, "overshoots the heading at tick " + i);
        }
    }

    @Test
    void theBodyEasesGentlerButStillCatchesUpWithAFullRateTurn() {
        // P13b item 4: the body closes a third of its gap per tick (P12b: half). The step cap stays
        // above the top
        // turn rate, or a body that lags a full-rate turn could never catch up.
        assertEquals(1F / 3F, TurnEasing.BODY_TURN_FRACTION, EPSILON);
        float yaw = 0F;
        float body = -60F;
        for (int tick = 0; tick < 40; tick++) {
            yaw += (float) ADULT;
            body += TurnEasing.bodyStep(yaw - body, ADULT);
        }
        // Steady lag after the step: 10 x (1 - f) / f = 20 degrees.
        assertEquals(20F, yaw - body, 0.1F, "the body lag behind a full-rate turn");
    }

    // F2.1: the top turn of the animal.

    @Test
    void theTopRateIsTheGivenMaxTurn() {
        for (double maxTurn : new double[] {13D, 7D}) {
            float done = 0F;
            float peak = 0F;
            for (float step : turn(90F, maxTurn)) {
                peak = Math.max(peak, step);
                done += step;
                assertTrue(done <= 90F + EPSILON, "overshoot at a top turn of " + maxTurn);
            }
            assertEquals(maxTurn, peak, EPSILON, "the top rate");
            assertEquals(90F, done, EPSILON, "did not land at a top turn of " + maxTurn);
        }
    }

    @Test
    void aHalfTurnFromRestTakes22To13TicksAsTheTopTurnRises() {
        double[] maxTurns = {10D, 12D, 15D, 18D, 20D};
        int[] halfTurnTicks = {22, 19, 16, 14, 13};
        int[] quarterTurnTicks = {13, 11, 10, 9, 8};
        for (int i = 0; i < maxTurns.length; i++) {
            assertEquals(
                    halfTurnTicks[i],
                    turn(180F, maxTurns[i]).length,
                    "a half turn at " + maxTurns[i]);
            assertEquals(
                    quarterTurnTicks[i],
                    turn(90F, maxTurns[i]).length,
                    "a quarter turn at " + maxTurns[i]);
        }
    }

    @Test
    void anAdultTurnIsTickForTickTheOldOne() {
        // The steps that the two constants of 2 degrees gave before the ramps followed the top
        // turn.
        assertArrayEquals(new float[] {2F, 4F, 6F, 8F, 6.3F, 3.7F}, turn(30F, ADULT), 0.05F);
    }

    @Test
    void theBodyOfAHatchlingKeepsUpInALongTurn() {
        // With a cap of 15 the body fell 5 degrees more behind in each tick of the turn: 304
        // degrees.
        BodyTurn turn = BodyTurn.of(1200F, HATCHLING);
        assertTrue(
                turn.largestGap() <= 40F + 1.0E-3F,
                "the body lags " + turn.largestGap() + " degrees");
        assertEquals(
                9, turn.bodyTicks() - turn.yawTicks(), "ticks from the yaw's end to the body's");
    }

    @Test
    void afterAHalfTurnTheBodyArrivesAtTick22ForAHatchlingAndTick29ForAnAdult() {
        BodyTurn hatchling = BodyTurn.of(180F, HATCHLING);
        assertEquals(13, hatchling.yawTicks(), "the yaw of a hatchling");
        assertEquals(22, hatchling.bodyTicks(), "the body of a hatchling");
        BodyTurn adult = BodyTurn.of(180F, ADULT);
        assertEquals(22, adult.yawTicks(), "the yaw of an adult");
        assertEquals(29, adult.bodyTicks(), "the body of an adult");
    }

    @Test
    void theBodyCatchesUpAtFifteenDegreesForASlowTurner() {
        assertEquals(15F, TurnEasing.bodyStep(170F, 7D), EPSILON);
        assertEquals(-15F, TurnEasing.bodyStep(-170F, 7D), EPSILON);
        assertEquals(19.5F, TurnEasing.bodyStep(170F, 13D), EPSILON);
    }

    /**
     * A turn from rest in which the body follows the yaw: the ticks in which each arrives, and the
     * largest gap.
     */
    private record BodyTurn(int yawTicks, int bodyTicks, float largestGap) {
        private static final int MOST_TICKS = 200;

        static BodyTurn of(float total, double maxTurn) {
            float yaw = 0F;
            float rate = 0F;
            float body = 0F;
            float largestGap = 0F;
            int yawTicks = 0;
            for (int tick = 1; tick <= MOST_TICKS; tick++) {
                if (yaw != total) {
                    rate = TurnEasing.yawStep(total - yaw, rate, maxTurn);
                    // The last step closes the turn; in floats the sum can miss it by a hair.
                    yaw = Math.abs(total - yaw - rate) < EPSILON ? total : yaw + rate;
                    yawTicks = tick;
                }
                body += TurnEasing.bodyStep(yaw - body, maxTurn);
                largestGap = Math.max(largestGap, Math.abs(yaw - body));
                if (yaw == total && Math.abs(total - body) < EPSILON) {
                    return new BodyTurn(yawTicks, tick, largestGap);
                }
            }
            throw new AssertionError("the body did not arrive in " + MOST_TICKS + " ticks");
        }
    }
}
