package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.api.dinosaur.WaterMotion.Column;
import net.dumbcode.projectnublar.api.dinosaur.WaterMotion.FloatState;
import net.dumbcode.projectnublar.api.dinosaur.WaterMotion.Mode;
import net.dumbcode.projectnublar.api.dinosaur.WaterMotion.Surface;
import org.junit.jupiter.api.Test;

/** The numbers of an animal in water: the modes, the float line, the sprint ramp and the drain. */
class WaterMotionTest {
    private static final double EXACT = 1.0E-9;
    private static final double WADE_SHARE = 0.55;
    private static final double GAP_SHARE = 0.2;
    private static final double GAP_MIN = 0.25;
    private static final double SETTLED = 0.05;
    private static final double MAX_SPEED = 0.8;
    private static final Column NO_WATER =
            new Column(0, false, Surface.NONE, Double.NaN, Double.NaN, Double.NaN);

    @Test
    void theModeTableForAHeightOfTwo() {
        assertEquals(1.1, WaterMotion.swimEntryDepth(WADE_SHARE, 2), EXACT);
        assertEquals(0.85, WaterMotion.exitDepth(1.1, GAP_SHARE, GAP_MIN, 1), EXACT);

        assertEquals(Mode.WADE, nextForTwo(Mode.LAND, water(1.1), true));
        assertEquals(Mode.SWIM, nextForTwo(Mode.LAND, water(1.11), true));
        assertEquals(Mode.SWIM, nextForTwo(Mode.LAND, deepWater(), true));
        assertEquals(Mode.WADE, nextForTwo(Mode.WADE, water(1.1), true));
        assertEquals(Mode.SWIM, nextForTwo(Mode.WADE, water(1.11), true));

        assertEquals(Mode.SWIM, nextForTwo(Mode.SWIM, water(1.0), true));
        assertEquals(Mode.SWIM, nextForTwo(Mode.SWIM, water(0.8), false));
        assertEquals(Mode.WADE, nextForTwo(Mode.SWIM, water(0.8), true));

        for (Mode mode : Mode.values()) {
            assertEquals(Mode.LAND, nextForTwo(mode, NO_WATER, true), "no water, from " + mode);
        }

        assertEquals(Mode.WADE, nextForTwo(Mode.UNSET, water(1.0), true));
        assertEquals(Mode.SWIM, nextForTwo(Mode.UNSET, water(1.0), false));
        assertEquals(Mode.WADE, nextForTwo(Mode.UNSET, water(0.5), false));
        assertEquals(Mode.SWIM, nextForTwo(Mode.UNSET, water(1.2), true));
        assertEquals(
                Mode.UNSET,
                WaterMotion.nextMode(
                        Mode.UNSET, water(1.0), Double.NaN, Double.NaN, true, Double.NaN));
    }

    @Test
    void aHatchlingCanStillLeaveTheWater() {
        double entry = WaterMotion.swimEntryDepth(WADE_SHARE, 0.24);
        double exit = WaterMotion.exitDepth(entry, GAP_SHARE, GAP_MIN, 0.12);
        assertEquals(0.066, exit, EXACT);
        assertEquals(
                Mode.WADE, WaterMotion.nextMode(Mode.SWIM, water(0.05), entry, exit, true, 0.24));
    }

    /** The values of its file: a wade share of 0.52, and a waterline of 0.64 of 3.3 blocks. */
    @Test
    void theGallimimusDepths() {
        double entry = WaterMotion.swimEntryDepth(0.52, 3.3);
        assertEquals(1.716, entry, EXACT);
        assertEquals(1.3728, WaterMotion.exitDepth(entry, GAP_SHARE, GAP_MIN, 2.112), EXACT);
    }

    /** An adult Brachiosaurus floats with its feet above a floor that is 5.39 blocks deep. */
    @Test
    void aSwimmerThatFloatsAboveTheFloorDoesNotWadeThere() {
        double height = 12.43;
        double floatDepth = 0.42 * height;
        double entry = WaterMotion.swimEntryDepth(WADE_SHARE, height);
        double exit = WaterMotion.exitDepth(entry, GAP_SHARE, GAP_MIN, floatDepth);
        assertEquals(floatDepth, exit, EXACT);
        assertEquals(
                Mode.SWIM, WaterMotion.nextMode(Mode.SWIM, water(5.39), entry, exit, true, height));
        assertEquals(
                Mode.WADE, WaterMotion.nextMode(Mode.SWIM, water(5.2), entry, exit, true, height));
    }

    @Test
    void oneColumnIsWadeForAnAdultAndSwimForItsHatchling() {
        Column column = water(1.5);
        assertEquals(Mode.WADE, WaterMotion.classify(column, 1.815));
        assertEquals(Mode.SWIM, WaterMotion.classify(column, 0.145));
    }

    @Test
    void theFloatTargets() {
        Column open = new Column(4, false, Surface.OPEN, 64, Double.NaN, 64);
        Column roofed = new Column(4, false, Surface.ROOFED, 64, 64.5, 64);
        Column submerged = new Column(5, true, Surface.SUBMERGED, Double.NaN, Double.NaN, 45);
        assertEquals(63, WaterMotion.floatTarget(open, 60, 0.5, 2), EXACT);
        assertEquals(62.5, WaterMotion.floatTarget(roofed, 60, 0.5, 2), EXACT);
        assertEquals(41, WaterMotion.floatTarget(submerged, 40, 0.5, 2), EXACT);

        Column highRoof = new Column(4, false, Surface.ROOFED, 64, 66, 64);
        assertEquals(63, WaterMotion.floatTarget(highRoof, 60, 0.5, 2), EXACT, "the line is lower");
        assertEquals(60, WaterMotion.floatTarget(NO_WATER, 60, 0.5, 2), EXACT, "no water");
    }

    @Test
    void theFloatNeverPassesTheLineFromRest() {
        for (double height : new double[] {0.01, 0.168, 3.3, 12.43}) {
            for (double waterline : new double[] {0.2, 0.9}) {
                for (double cap : new double[] {0.2, 1.5}) {
                    String body = height + " high, waterline " + waterline + ", cap " + cap;
                    FloatState state = new FloatState();
                    double feet = -1;
                    for (int tick = 1; tick <= 600; tick++) {
                        double vy = WaterMotion.nextFloat(state, feet, 0, waterline, height, cap);
                        feet += vy;
                        assertTrue(Math.abs(vy) <= MAX_SPEED, body + ": vy " + vy);
                        assertTrue(feet <= 0, body + ": above the line in tick " + tick);
                    }
                    assertEquals(0, feet, 1.0E-6, body);
                }
            }
        }
    }

    @Test
    void oneFloatStepFollowsTheFormula() {
        // 0.08 / (0.5 x 0.16) = 1, so omega is 1 and the damping is 1 / 2.715.
        FloatState state = new FloatState();
        assertEquals(0.026335, WaterMotion.nextFloat(state, -0.1, 0, 0.5, 0.16, 1.5), 1.0E-6);
        assertEquals(0.036832, state.velocity, 1.0E-6);
    }

    @Test
    void aBodyOfThreeBlocksSettlesInTwentyOneTicks() {
        assertEquals(21, ticksToSettle(0.5, 3, 1));
    }

    @Test
    void theBrachiosaurusAtWaterlineZeroPointNineSettlesInFiftySevenTicks() {
        assertEquals(57, ticksToSettle(0.9, 12.43, 0.2));
    }

    @Test
    void aPushDownAtZeroPointEightReturnsWithoutRisingAboveTheLine() {
        for (double height : new double[] {0.01, 0.168, 3.3, 12.43}) {
            FloatState state = new FloatState();
            state.velocity = -MAX_SPEED;
            double feet = 0;
            double lowest = 0;
            for (int tick = 1; tick <= 600; tick++) {
                feet += WaterMotion.nextFloat(state, feet, 0, 0.5, height, 1);
                lowest = Math.min(lowest, feet);
                assertTrue(feet <= 0, height + " high: above the line in tick " + tick);
            }
            assertTrue(lowest < -SETTLED, height + " high: the push moved the body");
            assertEquals(0, feet, 1.0E-6, height + " high");
        }
    }

    @Test
    void theVerticalSpeedStaysWithinItsLimit() {
        for (double start : new double[] {-10, 10}) {
            FloatState state = new FloatState();
            double feet = start;
            double fastest = 0;
            for (int tick = 1; tick <= 600; tick++) {
                double vy = WaterMotion.nextFloat(state, feet, 0, 0.5, 0.24, 1);
                feet += vy;
                fastest = Math.max(fastest, Math.abs(vy));
                assertTrue(feet * start >= 0, "from " + start + ": past the line, tick " + tick);
            }
            assertEquals(MAX_SPEED, fastest, 0, "from " + start);
            assertEquals(0, feet, 1.0E-6, "from " + start);
        }
    }

    @Test
    void aFactorAboveTheSprintFactorStillComesDown() {
        assertEquals(1.375, WaterMotion.nextSwimFactor(1.5, 1, 1, 6, 4), EXACT);
    }

    @Test
    void theSprintRampTakesTheAccelerationTicks() {
        assertEquals(6, ticksToFactor(1.0, 1.5, 6, 4), "an adult speeds up");
        assertEquals(4, ticksToFactor(1.5, 1.0, 6, 4), "an adult brakes");
        assertEquals(2, ticksToFactor(1.0, 1.5, 2, 2), "a hatchling speeds up");
        assertEquals(2, ticksToFactor(1.5, 1.0, 2, 2), "a hatchling brakes");
        assertEquals(1.25, WaterMotion.nextSwimFactor(1.0, 1.5, 1.5, 2, 2), EXACT);
    }

    @Test
    void aCalmSwimEmptiesAFullBarIn120Seconds() {
        assertEquals(1.691667, WaterMotion.swimDrainPerSecond(203, 60, 0.5, false), 1.0E-6);
        assertEquals(1.241667, WaterMotion.swimDrainPerSecond(149, 60, 0.5, false), 1.0E-6);
        assertEquals(3.383333, WaterMotion.swimDrainPerSecond(203, 60, 0.5, true), 1.0E-6);
        assertEquals(2.483333, WaterMotion.swimDrainPerSecond(149, 60, 0.5, true), 1.0E-6);
    }

    /** The ticks until a body that starts at rest, 1 block under its line, is within 0.05 of it. */
    private static int ticksToSettle(double waterline, double height, double cap) {
        FloatState state = new FloatState();
        double feet = -1;
        int ticks = 0;
        while (Math.abs(feet) > SETTLED && ticks < 600) {
            feet += WaterMotion.nextFloat(state, feet, 0, waterline, height, cap);
            ticks++;
        }
        return ticks;
    }

    /** The steps until the factor is exactly the goal, with a sprint factor of 1.5. */
    private static int ticksToFactor(double from, double goal, int upTicks, int downTicks) {
        double factor = from;
        int ticks = 0;
        while (factor != goal && ticks < 600) {
            factor = WaterMotion.nextSwimFactor(factor, goal, 1.5, upTicks, downTicks);
            ticks++;
        }
        return ticks;
    }

    private static Mode nextForTwo(Mode mode, Column column, boolean onGround) {
        return WaterMotion.nextMode(mode, column, 1.1, 0.85, onGround, 2);
    }

    /** Open water of this depth over ground at y 60. */
    private static Column water(double depth) {
        double surface = 60 + depth;
        return new Column(depth, false, Surface.OPEN, surface, Double.NaN, Math.ceil(surface));
    }

    /** Water with no ground in reach; the scan saw 0.5 blocks of it. */
    private static Column deepWater() {
        return new Column(0.5, true, Surface.OPEN, 60.5, Double.NaN, 61);
    }
}
