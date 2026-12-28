package net.dumbcode.projectnublar.entity.vehicle.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.entity.vehicle.rule.BodySprings.Setting;
import net.dumbcode.projectnublar.entity.vehicle.rule.BodySprings.State;
import org.junit.jupiter.api.Test;

/**
 * The body on its springs. The numbers with five digits come from the accepted page's own formula,
 * run with the same inputs.
 */
class BodySpringsTest {

    private static final double TOLERANCE = 1.0E-5;
    private static final boolean JEEP = false;
    private static final boolean TRUCK = true;

    @Test
    void pullingAwayLiftsTheNose() {
        State jeep = new State();
        push(jeep, JEEP, 12.0);
        assertEquals(0.00712, jeep.noseRadians(), TOLERANCE);
        assertEquals(0.0, jeep.oldNoseRadians(), 0.0);
        push(jeep, JEEP, 12.0);
        assertEquals(0.01926, jeep.noseRadians(), TOLERANCE);
        assertEquals(0.00712, jeep.oldNoseRadians(), TOLERANCE);
        assertTrue(jeep.liftBlocks() < 0.0, "the body also sinks a little");
        run(jeep, JEEP, 12.0, 60);
        assertEquals(0.0324, jeep.noseRadians(), 1.0E-4);
        assertEquals(-0.0138, jeep.liftBlocks(), 1.0E-4);

        State truck = new State();
        push(truck, TRUCK, 12.0);
        assertEquals(0.00520, truck.noseRadians(), TOLERANCE);
        run(truck, TRUCK, 12.0, 80);
        assertEquals(0.0465, truck.noseRadians(), 1.0E-4);

        assertEquals(12.0, BodySprings.accel(6.6, 6.0), 1.0E-9);
    }

    @Test
    void brakingDipsTheNose() {
        State springs = new State();
        for (int tick = 0; tick < 28; tick++) {
            brake(springs, -20.0);
        }
        assertEquals(-0.0540, springs.noseRadians(), 1.0E-4);
        assertEquals(-20.0, BodySprings.accel(27.0, 28.0), 1.0E-9);
    }

    @Test
    void aStopRocksBackAndSettlesInsideTwoSeconds() {
        for (boolean heavy : new boolean[] {JEEP, TRUCK}) {
            State springs = new State();
            for (int tick = 0; tick < 28; tick++) {
                step(springs, Setting.STRONG, heavy, -20.0, 0.0, false, true, 0.0, 0.0);
            }

            double highest = 0.0;
            for (int tick = 0; tick < 40; tick++) {
                push(springs, heavy, 0.0);
                highest = Math.max(highest, springs.noseRadians());
            }
            assertEquals(heavy ? 0.0155 : 0.0108, highest, 1.0E-4);

            for (int tick = 0; tick < 40; tick++) {
                push(springs, heavy, 0.0);
                assertEquals(0.0, springs.noseRadians(), 1.0E-3);
                assertEquals(0.0, springs.liftBlocks(), 1.0E-3);
            }
        }
    }

    @Test
    void aTurnLeansTheBodyOutward() {
        // A turn to the left: the heading grows, and the left side of the body goes up.
        double side = BodySprings.side(10.0, 0.05, 0.0, false);
        assertEquals(10.0, side, 1.0E-9);
        State left = new State();
        turn(left, JEEP, side);
        assertEquals(-0.0097, left.leanRadians(), 1.0E-4);
        turn(left, JEEP, side);
        assertEquals(-0.0262, left.leanRadians(), 1.0E-4);
        assertEquals(-0.0097, left.oldLeanRadians(), 1.0E-4);

        State right = new State();
        turn(right, JEEP, BodySprings.side(10.0, -0.05, 0.0, false));
        assertEquals(0.0097, right.leanRadians(), 1.0E-4);

        State truck = new State();
        turn(truck, TRUCK, side);
        assertEquals(-0.0101, truck.leanRadians(), 1.0E-4);
    }

    @Test
    void aDriftLeansMore() {
        double turn = BodySprings.side(10.0, 0.05, 0.0, false);
        double drift = BodySprings.side(10.0, 0.05, 0.0, true);
        assertEquals(15.5, drift, 1.0E-9);

        State turning = new State();
        State drifting = new State();
        turn(turning, JEEP, turn);
        turn(drifting, JEEP, drift);
        assertTrue(drifting.leanRadians() < turning.leanRadians());
    }

    /** The most that the tyres hold on a road: 20 blocks per second squared, and 11. */
    @Test
    void aSteadyHardTurnLeansFiveDegreesInTheJeepAndFivePointSevenInTheTruck() {
        assertEquals(5.0, steadyLeanDegrees(Setting.STRONG, JEEP, 20.0), 0.1);
        assertEquals(5.7, steadyLeanDegrees(Setting.STRONG, TRUCK, 11.0), 0.1);
    }

    @Test
    void aDriftLeansSixDegreesAndNoMore() {
        double jeep = BodySprings.side(28.0, 20.0 / 28.0 / 20.0, 0.0, true);
        double truck = BodySprings.side(20.0, 11.0 / 20.0 / 20.0, 0.0, true);
        assertEquals(6.0, steadyLeanDegrees(Setting.STRONG, JEEP, jeep), 0.05);
        assertEquals(6.0, steadyLeanDegrees(Setting.STRONG, TRUCK, truck), 0.05);
        assertEquals(6.0, steadyLeanDegrees(Setting.STRONG, JEEP, 1000.0), 0.05);
    }

    @Test
    void theLightAndTheVerySoftSettingKeepTheirShare() {
        for (double side : new double[] {20.0, 1000.0}) {
            double strong = steadyLeanDegrees(Setting.STRONG, JEEP, side);
            assertEquals(0.38 * strong, steadyLeanDegrees(Setting.LIGHT, JEEP, side), 0.01);
            assertEquals(1.68 * strong, steadyLeanDegrees(Setting.VERY_SOFT, JEEP, side), 0.01);
        }
    }

    /** Returns the lean to the outside after 5 seconds of the same turn to the left. */
    private static double steadyLeanDegrees(Setting setting, boolean heavy, double side) {
        State springs = new State();
        for (int tick = 0; tick < 100; tick++) {
            step(springs, setting, heavy, 0.0, side, false, false, 0.0, 0.0);
        }
        return Math.toDegrees(-springs.leanRadians());
    }

    @Test
    void aTurnAcrossPlusAndMinusOneHundredEightyDegreesDoesNotKick() {
        double almostHalf = Math.PI - 0.01;
        assertEquals(4.0, BodySprings.side(10.0, -almostHalf, almostHalf, false), 1.0E-9);
        assertEquals(-4.0, BodySprings.side(10.0, almostHalf, -almostHalf, false), 1.0E-9);
        // CarState does not keep its heading inside one full turn.
        assertEquals(4.0, BodySprings.side(10.0, 20.0 * Math.PI + 0.02, 0.0, false), 1.0E-9);
    }

    @Test
    void aLandingPressesTheBodyDownAndItBouncesOnce() {
        for (boolean heavy : new boolean[] {JEEP, TRUCK}) {
            State springs = new State();
            step(springs, Setting.STRONG, heavy, 0.0, 0.0, false, false, 0.9, 0.0);
            assertEquals(heavy ? -0.0963 : -0.1083, springs.liftBlocks(), 1.0E-4);

            double lowest = 0.0;
            double highest = 0.0;
            int crossings = 0;
            for (int tick = 0; tick < 60; tick++) {
                push(springs, heavy, 0.0);
                lowest = Math.min(lowest, springs.liftBlocks());
                highest = Math.max(highest, springs.liftBlocks());
                if (springs.oldLiftBlocks() < 0.0 && springs.liftBlocks() > 0.0) {
                    crossings++;
                }
            }
            assertEquals(heavy ? -0.1501 : -0.1312, lowest, 1.0E-4);
            assertEquals(heavy ? 0.0306 : 0.0263, highest, 1.0E-4);
            assertEquals(1, crossings);
            assertEquals(0.0, springs.liftBlocks(), 0.0);
        }
    }

    @Test
    void aLandingOnARaisedBodyStillBouncesOnce() {
        State springs = new State();
        step(springs, Setting.VERY_SOFT, JEEP, 0.0, 0.0, false, false, 0.0, 0.45);
        for (int tick = 0; tick < 2; tick++) {
            step(springs, Setting.VERY_SOFT, JEEP, 0.0, 0.0, false, false, 0.0, 0.0);
        }
        step(springs, Setting.VERY_SOFT, JEEP, 0.0, 0.0, false, false, 0.1, 0.0);

        boolean pressed = false;
        boolean bounced = false;
        for (int tick = 0; tick < 60; tick++) {
            step(springs, Setting.VERY_SOFT, JEEP, 0.0, 0.0, false, false, 0.0, 0.0);
            pressed |= springs.liftBlocks() < -0.005;
            bounced |= pressed && springs.liftBlocks() > 0.001;
        }
        assertTrue(pressed, "the body goes below its rest");
        assertTrue(bounced, "and comes up once");
    }

    @Test
    void brakingAfterALandingStillDipsInFull() {
        State braking = new State();
        State coasting = new State();
        step(braking, Setting.STRONG, JEEP, -20.0, 0.0, false, true, 0.9, 0.0);
        step(coasting, Setting.STRONG, JEEP, -20.0, 0.0, false, false, 0.9, 0.0);

        assertEquals(-0.01187, braking.noseRadians(), TOLERANCE);
        assertEquals(0.22 * -0.01187, coasting.noseRadians(), TOLERANCE);

        // After the bounce a kick counts in full again.
        for (int tick = 0; tick < 60; tick++) {
            push(coasting, JEEP, 0.0);
        }
        push(coasting, JEEP, -20.0);
        assertEquals(-0.01187, coasting.noseRadians(), TOLERANCE);
    }

    @Test
    void aBumpThrowsTheBodyUp() {
        State springs = new State();
        step(springs, Setting.STRONG, JEEP, 0.0, 0.0, false, false, 0.0, 0.22);
        assertEquals(0.0060, springs.liftBlocks(), 1.0E-4);

        assertEquals(0.1, BodySprings.rough(0.3, 0.2, false), 1.0E-9);
        assertEquals(-0.22, BodySprings.rough(0.0, 1.0, false), 1.0E-9);
        assertEquals(0.45, BodySprings.rough(1.0, 0.0, true), 1.0E-9);
    }

    @Test
    void lightIsStiffAndSmallAndVerySoftIsSlowAndLarge() {
        assertSetting(Setting.LIGHT, 0.00412, 0.00949, -0.01020, 0.00170);
        assertSetting(Setting.VERY_SOFT, 0.00620, 0.01899, -0.07347, 0.01221);
    }

    /** Checks the nose after one and two ticks of pulling away, a landing and a bump. */
    private static void assertSetting(
            Setting setting, double noseOne, double noseTwo, double landed, double bumped) {
        State pulling = new State();
        step(pulling, setting, JEEP, 12.0, 0.0, false, false, 0.0, 0.0);
        assertEquals(noseOne, pulling.noseRadians(), TOLERANCE);
        step(pulling, setting, JEEP, 12.0, 0.0, false, false, 0.0, 0.0);
        assertEquals(noseTwo, pulling.noseRadians(), TOLERANCE);

        State landing = new State();
        step(landing, setting, JEEP, 0.0, 0.0, false, false, 0.3, 0.0);
        assertEquals(landed, landing.liftBlocks(), TOLERANCE);

        State bump = new State();
        step(bump, setting, JEEP, 0.0, 0.0, false, false, 0.0, 0.22);
        assertEquals(bumped, bump.liftBlocks(), TOLERANCE);
    }

    @Test
    void aCrashKicksNoHarderThanTheLargestKick() {
        // From 28 blocks per second to 0 in one tick.
        State springs = new State();
        push(springs, JEEP, -560.0);
        assertEquals(-0.01780, springs.noseRadians(), TOLERANCE);
        assertEquals(-0.00758, springs.liftBlocks(), TOLERANCE);
    }

    @Test
    void aLandingHidesTheBumpAndTheSinkOfPullingAway() {
        State bump = new State();
        step(bump, Setting.STRONG, JEEP, 0.0, 0.0, false, false, 0.9, 0.45);
        assertEquals(-0.1083, bump.liftBlocks(), 1.0E-4);

        State pulling = new State();
        step(pulling, Setting.STRONG, JEEP, 20.0, 0.0, false, false, 0.9, 0.0);
        assertEquals(-0.1083, pulling.liftBlocks(), 1.0E-4);
        push(pulling, JEEP, 20.0);
        assertEquals(-0.1312, pulling.liftBlocks(), 1.0E-4);
    }

    @Test
    void aBodyAtItsLimitComesBackAtOnce() {
        State jeep = new State();
        turn(jeep, JEEP, 1000.0);
        assertEquals(-0.10500, jeep.leanRadians(), TOLERANCE);
        turn(jeep, JEEP, 0.0);
        assertEquals(-0.08193, jeep.leanRadians(), TOLERANCE);
    }

    @Test
    void noValuePassesItsLimit() {
        assertLimits(Setting.LIGHT, JEEP, 0.02242, 0.0399, 0.065);
        assertLimits(Setting.STRONG, JEEP, 0.059, 0.105, 0.17);
        assertLimits(Setting.VERY_SOFT, JEEP, 0.09912, 0.1764, 0.264);
        assertLimits(Setting.LIGHT, TRUCK, 0.0342, 0.0399, 0.09);
        assertLimits(Setting.STRONG, TRUCK, 0.09, 0.105, 0.223);
        assertLimits(Setting.VERY_SOFT, TRUCK, 0.1512, 0.1764, 0.321);
    }

    private static void assertLimits(
            Setting setting, boolean heavy, double nose, double lean, double lift) {
        State springs = new State();
        double mostNose = 0.0;
        double mostLean = 0.0;
        double mostLift = 0.0;
        for (int tick = 0; tick < 80; tick++) {
            int sign = tick / 20 % 2 == 0 ? 1 : -1;
            step(
                    springs,
                    setting,
                    heavy,
                    sign * 1000.0,
                    sign * 1000.0,
                    false,
                    true,
                    tick % 20 == 0 ? 10.0 : 0.0,
                    0.0);
            mostNose = Math.max(mostNose, Math.abs(springs.noseRadians()));
            mostLean = Math.max(mostLean, Math.abs(springs.leanRadians()));
            mostLift = Math.max(mostLift, Math.abs(springs.liftBlocks()));
        }
        assertEquals(nose, mostNose, 1.0E-9);
        assertEquals(lean, mostLean, 1.0E-9);
        // A stiff spring is on its way back from the limit when the tick ends.
        assertTrue(mostLift <= lift && mostLift > 0.7 * lift, setting + " lift " + mostLift);
        assertEquals(lift, setting.travel(heavy), 0.0);
    }

    @Test
    void offMovesNothing() {
        State springs = new State();
        step(springs, Setting.OFF, JEEP, 20.0, 20.0, false, false, 1.0, 0.45);
        assertAtRest(springs, 0.0);

        // The player turns the setting off while the body swings: it stands still at once.
        step(springs, Setting.STRONG, JEEP, 20.0, 20.0, false, false, 1.0, 0.45);
        step(springs, Setting.OFF, JEEP, 20.0, 20.0, false, false, 0.0, 0.0);
        assertAtRest(springs, 0.0);
        push(springs, JEEP, 0.0);
        assertAtRest(springs, 0.0);
        assertEquals(0.0, Setting.OFF.travel(JEEP), 0.0);
    }

    @Test
    void theTruckIsSlowerThanTheJeep() {
        // Ticks from the stop until the nose is back at its height at rest.
        assertEquals(4, ticksToRockBack(JEEP));
        assertEquals(5, ticksToRockBack(TRUCK));
        assertTrue(ticksToHighestNose(TRUCK) > ticksToHighestNose(JEEP));
        assertEquals(5, ticksToHighestNose(JEEP));
        assertEquals(8, ticksToHighestNose(TRUCK));
    }

    private static int ticksToRockBack(boolean heavy) {
        State springs = afterBraking(heavy);
        int ticks = 0;
        while (springs.noseRadians() < 0.0 && ticks < 100) {
            push(springs, heavy, 0.0);
            ticks++;
        }
        return ticks;
    }

    private static int ticksToHighestNose(boolean heavy) {
        State springs = afterBraking(heavy);
        int highestTick = 0;
        double highest = 0.0;
        for (int tick = 1; tick <= 40; tick++) {
            push(springs, heavy, 0.0);
            if (springs.noseRadians() > highest) {
                highest = springs.noseRadians();
                highestTick = tick;
            }
        }
        return highestTick;
    }

    private static State afterBraking(boolean heavy) {
        State springs = new State();
        for (int tick = 0; tick < 28; tick++) {
            step(springs, Setting.STRONG, heavy, -20.0, 0.0, false, true, 0.0, 0.0);
        }
        return springs;
    }

    @Test
    void inTheAirTheSpringsGoToRest() {
        State springs = new State();
        for (int tick = 0; tick < 20; tick++) {
            step(springs, Setting.STRONG, JEEP, 20.0, 10.0, false, false, 0.0, 0.0);
        }
        assertTrue(springs.noseRadians() > 0.05);
        assertTrue(springs.leanRadians() < -0.04);
        assertTrue(springs.liftBlocks() < -0.02);

        for (int tick = 0; tick < 40; tick++) {
            step(springs, Setting.STRONG, JEEP, 20.0, 10.0, true, false, 0.0, 0.45);
        }
        assertAtRest(springs, 1.0E-3);
    }

    @Test
    void clearPutsTheBodyBackWithNoSwing() {
        State springs = new State();
        step(springs, Setting.STRONG, JEEP, 20.0, 10.0, false, false, 0.9, 0.0);
        springs.clear();
        assertAtRest(springs, 0.0);
        assertEquals(0.0, springs.oldNoseRadians(), 0.0);
        assertEquals(0.0, springs.oldLeanRadians(), 0.0);
        assertEquals(0.0, springs.oldLiftBlocks(), 0.0);
        push(springs, JEEP, 0.0);
        assertAtRest(springs, 0.0);
    }

    private static void assertAtRest(State springs, double tolerance) {
        assertEquals(0.0, springs.noseRadians(), tolerance);
        assertEquals(0.0, springs.leanRadians(), tolerance);
        assertEquals(0.0, springs.liftBlocks(), tolerance);
    }

    private static void run(State springs, boolean heavy, double accel, int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            push(springs, heavy, accel);
        }
    }

    private static void push(State springs, boolean heavy, double accel) {
        step(springs, Setting.STRONG, heavy, accel, 0.0, false, false, 0.0, 0.0);
    }

    private static void brake(State springs, double accel) {
        step(springs, Setting.STRONG, JEEP, accel, 0.0, false, true, 0.0, 0.0);
    }

    private static void turn(State springs, boolean heavy, double side) {
        step(springs, Setting.STRONG, heavy, 0.0, side, false, false, 0.0, 0.0);
    }

    private static void step(
            State springs,
            Setting setting,
            boolean heavy,
            double accel,
            double side,
            boolean inAir,
            boolean braking,
            double landing,
            double rough) {
        BodySprings.step(springs, setting, heavy, accel, side, inAir, braking, landing, rough);
    }
}
