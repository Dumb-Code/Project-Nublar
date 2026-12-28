package net.dumbcode.projectnublar.entity.vehicle.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * How the Jeep and the truck drive at their start values. The expected numbers are the measured
 * values of the task plan, taken from the accepted driving page.
 */
class CarModelTest {

    private static final double DT = 0.05;
    private static final double EXACT = 1.0E-9;

    private static final CarInput NONE = keys(0);
    private static final CarInput GAS = keys(CarInput.GAS);
    private static final CarInput BRAKE = keys(CarInput.BRAKE);
    private static final CarInput GAS_AND_BRAKE = keys(CarInput.GAS | CarInput.BRAKE);
    private static final CarInput LEFT = keys(CarInput.LEFT);
    private static final CarInput GAS_LEFT = keys(CarInput.GAS | CarInput.LEFT);
    private static final CarInput HANDBRAKE = keys(CarInput.HANDBRAKE);
    private static final CarInput DRIFT_LEFT =
            keys(CarInput.GAS | CarInput.LEFT | CarInput.HANDBRAKE);
    private static final CarInput DRIFT_RIGHT =
            keys(CarInput.GAS | CarInput.RIGHT | CarInput.HANDBRAKE);
    private static final CarInput DRIFT_STRAIGHT = keys(CarInput.GAS | CarInput.HANDBRAKE);

    @Test
    void theHeldBitsGiveTheKeys() {
        assertEquals(new CarInput(true, false, 1, true), CarInput.ofBits(1 | 4 | 16));
        assertEquals(new CarInput(false, true, -1, false), CarInput.ofBits(2 | 8));
        assertEquals(new CarInput(false, false, 0, false), CarInput.ofBits(4 | 8 | 32));
    }

    @Test
    void steeringAtRestTurnsNothingButTheLock() {
        for (Car car : cars()) {
            car.state.faceYaw(37.0F);
            double heading = car.state.heading;

            car.run(LEFT, 60);

            assertEquals(heading, car.state.heading, 0.0);
            assertEquals(37.0F, car.state.yawDegrees(), 1.0E-4F);
            assertEquals(1.0, car.state.lock, EXACT);
            assertEquals(34.0, Math.toDegrees(car.state.steer), EXACT);
        }
    }

    @Test
    void fullLockTakesFourTicksAndTheWayBackThree() {
        Car car = jeep();
        car.run(LEFT, 3);
        assertEquals(0.75, car.state.lock, EXACT);
        car.run(LEFT, 1);
        assertEquals(1.0, car.state.lock, EXACT);
        car.run(NONE, 2);
        assertEquals(1.0 / 3.0, car.state.lock, EXACT);
        car.run(NONE, 1);
        assertEquals(0.0, car.state.lock, EXACT);
    }

    @Test
    void steeringLeftTurnsTheEntityYawDown() {
        Car car = jeep().at(10.0);
        car.run(GAS_LEFT, 10);
        assertTrue(car.state.heading > 0.0);
        assertTrue(car.state.yawDegrees() < 0.0F);
    }

    @Test
    void theSpeedAtTickTwentyAndAtTickForty() {
        assertSpeedsFromRest(jeep(), 6.37, 12.12);
        assertSpeedsFromRest(truck(), 3.62, 7.02);
    }

    private static void assertSpeedsFromRest(Car car, double atTwenty, double atForty) {
        car.run(GAS, 20);
        assertEquals(atTwenty, car.state.speed, 0.02);
        car.run(GAS, 20);
        assertEquals(atForty, car.state.speed, 0.02);
    }

    @Test
    void fourteenBlocksPerSecondComesAtTickFortyEight() {
        assertEquals(48, jeep().ticksOfGasTo(14.0));
        assertEquals(95, truck().ticksOfGasTo(14.0));
    }

    @Test
    void ninetyFivePercentComesAtTick159AndNotBefore() {
        assertEquals(159, jeep().ticksOfGasTo(26.6));
    }

    @Test
    void ninetyFivePercentOfTheTruckComesAtTick200AndNotBefore() {
        assertEquals(200, truck().ticksOfGasTo(19.0));
    }

    /** After 1.15 and 2.4 seconds in the Jeep, and after 1.4 and 3 seconds in the truck. */
    @Test
    void theSpeedAtTwentyFivePercentAndAtHalf() {
        assertEquals(23, jeep().ticksOfGasTo(7.0), 1);
        assertEquals(48, jeep().ticksOfGasTo(14.0), 1);
        assertEquals(28, truck().ticksOfGasTo(5.0), 1);
        assertEquals(60, truck().ticksOfGasTo(10.0), 1);
    }

    @Test
    void aFullTurnAtTopSpeedKeepsTheSpeed() {
        assertFullTurnKeepsTheSpeed(jeep(), 28.0);
        assertFullTurnKeepsTheSpeed(truck(), 20.0);
    }

    private static void assertFullTurnKeepsTheSpeed(Car car, double top) {
        car.at(top);
        int ticks = 0;
        while (car.state.heading < 2.0 * Math.PI && ticks < 400) {
            car.run(GAS_LEFT, 1);
            assertEquals(top, car.state.speed, EXACT);
            ticks++;
        }
        assertTrue(ticks < 400, "the car did not turn round");
    }

    @Test
    void coastingLosesTheSameSpeedStraightAndTurning() {
        for (Car straight : cars()) {
            Car turning = new Car(straight.handling, straight.wheelbase).at(20.0);
            straight.at(20.0);

            straight.run(NONE, 20);
            turning.run(LEFT, 20);

            assertEquals(17.0, straight.state.speed, EXACT);
            assertEquals(17.0, turning.state.speed, EXACT);
            assertTrue(turning.state.heading > 0.3, "the turning car did not turn");
        }
    }

    @Test
    void brakingFromTopSpeedTakesNineteenPointSixBlocks() {
        assertBrakingWay(jeep().at(28.0), 28, 19.6);
        assertBrakingWay(truck().at(20.0), 31, 15.39);
    }

    @Test
    void onIceTheBrakeNeedsFourTimesTheWay() {
        assertBrakingWay(onIce(jeep()).at(28.0), 112, 78.4);
        assertBrakingWay(onIce(truck()).at(20.0), 124, 61.55);
    }

    /**
     * The handbrake of the truck is weaker on ice than its engine at no gas. A braking tick counts
     * the mean of its two speeds and a rolling one only the lower, which is half a tick of way.
     */
    @Test
    void onIceNoBrakeLengthensTheWay() {
        for (CarInput brake : new CarInput[] {BRAKE, HANDBRAKE}) {
            for (Car car : cars()) {
                double top = car.handling.engine().topSpeed();
                double rolling = wayToRest(onIce(new Car(car.handling, car.wheelbase)), NONE);
                double braking = wayToRest(onIce(car), brake);
                assertTrue(braking < rolling + top * DT / 2.0 + EXACT, braking + ", " + rolling);
            }
        }
    }

    private static double wayToRest(Car car, CarInput input) {
        car.at(car.handling.engine().topSpeed());
        double way = 0.0;
        for (int tick = 0; tick < 300 && car.state.speed > 0.0; tick++) {
            car.run(input, 1);
            way += CarModel.wantedForward(car.state);
        }
        assertEquals(0.0, car.state.speed, 0.0);
        return way;
    }

    @Test
    void onGrassTheBrakeIsAsOnRoad() {
        Car car = jeep().at(28.0);
        car.groundSpeed = 0.9;
        car.groundGrip = 0.85;
        assertBrakingWay(car, 28, 19.6);
    }

    private static void assertBrakingWay(Car car, int expectedTicks, double expectedBlocks) {
        double way = 0.0;
        int ticks = 0;
        while (car.state.speed > 0.0 && ticks < 200) {
            car.run(BRAKE, 1);
            way += CarModel.wantedForward(car.state);
            ticks++;
        }
        assertEquals(expectedTicks, ticks);
        assertEquals(expectedBlocks, way, 0.05);
    }

    @Test
    void theTurningCircleAtFiveBlocksPerSecond() {
        assertEquals(10.0, circleAcross(jeep(), 5.0), 0.05);
        assertEquals(19.0, circleAcross(truck(), 5.0), 0.05);
    }

    @Test
    void theTurningCircleAtTopSpeed() {
        assertEquals(78.4, circleAcross(jeep(), 28.0), 0.2);
        assertEquals(72.7, circleAcross(truck(), 20.0), 0.2);
    }

    /** The circle that the car drives at a steady speed with the wheel at full lock, in blocks. */
    private static double circleAcross(Car car, double speed) {
        car.at(speed + 3.0 * DT);
        car.state.lock = 1.0;
        car.run(LEFT, 1);
        assertEquals(speed, car.state.speed, EXACT);
        double turn = car.state.heading - car.state.oldHeading;
        return 2.0 * CarModel.wantedForward(car.state) / turn;
    }

    @Test
    void fortyTicksOfDriftKeepTheSpeedShare() {
        assertEquals(0.956, driftFromTopSpeed(jeep(), 40).state.speed / 28.0, 0.002);
        assertEquals(0.931, driftFromTopSpeed(truck(), 40).state.speed / 20.0, 0.002);
    }

    @Test
    void theSlideReachesThirtyEightDegreesAndIsGoneSixTicksAfterRelease() {
        assertSlide(jeep(), 9);
        assertSlide(truck(), 13);
    }

    private static void assertSlide(Car car, int ticksToFull) {
        driftFromTopSpeed(car, ticksToFull - 1);
        assertTrue(Math.toDegrees(car.state.slip) < 37.0);
        car.run(DRIFT_LEFT, 1);
        assertEquals(38.0, Math.toDegrees(car.state.slip), 1.0E-6);
        car.run(DRIFT_LEFT, 40 - ticksToFull);
        assertEquals(38.0, Math.toDegrees(car.state.slip), 1.0E-6);

        car.run(GAS, 5);
        assertTrue(Math.toDegrees(car.state.slip) > 6.0);
        car.run(GAS, 1);
        assertEquals(0.0, Math.toDegrees(car.state.slip), 1.0E-6);
    }

    @Test
    void theFrontWheelsTurnLessAtTopSpeed() {
        assertWheelAngle(jeep().at(28.0), 4.9);
        assertWheelAngle(truck().at(20.0), 10.0);
    }

    private static void assertWheelAngle(Car car, double degrees) {
        car.run(GAS_LEFT, 10);
        assertEquals(degrees, Math.toDegrees(car.state.steer), 0.1);
    }

    @Test
    void aSteeredDriftTurnsTheHeadingAsFarAsTheGripAllows() {
        assertDriftTurn(driftFromTopSpeed(jeep(), 1), 2.051);
        assertDriftTurn(driftFromTopSpeed(truck(), 1), 1.580);
    }

    private static void assertDriftTurn(Car car, double degreesInOneTick) {
        double turn = car.state.heading - car.state.oldHeading;
        assertEquals(degreesInOneTick, Math.toDegrees(turn), 0.002);
    }

    @Test
    void aDriftWithNoSteeringSlidesAndTurnsLess() {
        Car car = driftFromTopSpeed(jeep(), 20);
        double steered = car.state.heading - car.state.oldHeading;
        car.run(DRIFT_STRAIGHT, 20);
        assertEquals(1, car.state.drift);
        assertEquals(22.8, Math.toDegrees(car.state.slip), 1.0E-6);
        assertEquals(0.14 * steered, car.state.heading - car.state.oldHeading, 0.003 * steered);
    }

    @Test
    void aReleaseAtFortyTicksGivesTheFullBoost() {
        for (Car car : cars()) {
            driftFromTopSpeed(car, 40);
            assertBoost(car, GAS, 40);
        }
    }

    @Test
    void aReleaseAtTwentyTicksGivesTheSmallBoost() {
        for (Car car : cars()) {
            driftFromTopSpeed(car, 20);
            assertBoost(car, GAS, 20);
        }
    }

    // ---- The switch of the drift ----

    /** A held Space brakes with 68 % of the brake, also in a turn. */
    @Test
    void withTheDriftOffSpaceAndSteeringBrakeARollingCar() {
        for (Car car : cars()) {
            double top = car.handling.engine().topSpeed();
            double loss = 0.68 * car.handling.engine().braking() * DT;
            car.withDrift(false).at(top);
            for (int tick = 1; tick <= 20; tick++) {
                car.run(DRIFT_LEFT, 1);
                assertEquals(top - tick * loss, car.state.speed, EXACT, "in tick " + tick);
                assertEquals(1 | 2 | 16 | 64, car.bits(DRIFT_LEFT), "in tick " + tick);
            }
        }
    }

    /** The owner changes the setting at drift tick 30, and the driver lets Space go at 45. */
    @Test
    void switchingTheDriftOffInADriftEndsItWithNoBoost() {
        for (Car car : cars()) {
            driftFromTopSpeed(car, 30).withDrift(false);
            car.run(DRIFT_LEFT, 1);
            assertEquals(1 | 2 | 16 | 64, car.bits(DRIFT_LEFT));
            car.run(DRIFT_LEFT, 14);
            car.run(GAS, 1);
            assertEquals(0.0, car.state.boostShare, EXACT);
            assertEquals(1, car.bits(GAS));
        }
    }

    @Test
    void switchingTheDriftOffInTheAirEndsIt() {
        Car car = driftFromTopSpeed(jeep(), 25);
        car.state.standing = false;
        CarModel.unheld(car.state, true);
        car.run(DRIFT_LEFT, 1);
        assertEquals(1, car.state.drift, "a drift lives through a flight");

        car.withDrift(false).run(DRIFT_LEFT, 1);
        assertEquals(1 | 16 | 16_384, car.bits(DRIFT_LEFT));
        assertEquals(0, car.state.charge);
        car.withDrift(true).state.standing = true;
        CarModel.land(car.state, car.handling, 0.0, 0.0);
        car.run(GAS, 1);
        assertEquals(0.0, car.state.boostShare, EXACT);
    }

    @Test
    void withTheDriftOffTheBurnoutAndTheSlipstreamStillBoost() {
        for (Car car : cars()) {
            car.withDrift(false).run(GAS_AND_BRAKE, 60);
            assertBoost(car, GAS, 20);
            car.runBehindLeader(GAS, 30);
            assertEquals(0.15, car.state.boostShare, EXACT);
        }
    }

    // ---- The boosts ----

    /** Runs the input that fires the boost and checks +25 % for just that many ticks. */
    private static void assertBoost(Car car, CarInput input, int ticks) {
        for (int tick = 1; tick <= ticks; tick++) {
            car.run(input, 1);
            assertEquals(0.25, car.state.boostShare, EXACT, "in tick " + tick);
            assertTrue((car.bits(input) & 4096) != 0, "in tick " + tick);
        }
        car.run(input, 1);
        assertEquals(0.0, car.state.boostShare, EXACT);
        assertEquals(0, car.bits(input) & 4096);
    }

    @Test
    void aSecondDriftBoostTurnsTheBoostBitOffForOneTickAndOnAgain() {
        // The first boost has 40 ticks. A second drift of 20 ticks ends while it still runs, and
        // one of 39 ticks ends in the tick right after its last one.
        for (int secondDrift : new int[] {20, 39}) {
            Car car = driftFromTopSpeed(jeep(), 40);
            car.run(GAS, 1);
            for (int tick = 0; tick < secondDrift; tick++) {
                car.run(DRIFT_LEFT, 1);
                assertEquals(4096, car.bits(DRIFT_LEFT) & 4096, "in tick " + tick);
            }
            double old = car.state.speed;

            car.run(GAS, 1);
            assertEquals(0, car.bits(GAS) & 4096);
            assertEquals(0.25, car.state.boostShare, EXACT);
            assertTrue(car.state.speed > old, "the gap slowed the car");
            for (int tick = 2; tick <= 20; tick++) {
                car.run(GAS, 1);
                assertEquals(4096, car.bits(GAS) & 4096, "in tick " + tick);
            }
            car.run(GAS, 1);
            assertEquals(0, car.bits(GAS) & 4096);
        }
    }

    @Test
    void aWeakerBoostLeavesNoGapInTheBoostBit() {
        Car car = driftFromTopSpeed(jeep(), 20);
        CarModel.boost(car.state, 0.3, 40);
        car.run(DRIFT_LEFT, 1);
        car.run(GAS, 1);
        assertEquals(0, car.state.charge);
        assertEquals(0.3, car.state.boostShare, EXACT);
        assertEquals(1 | 4096, car.bits(GAS));
    }

    @Test
    void aFullBoostIsFasterThanTopSpeed() {
        Car car = driftFromTopSpeed(jeep(), 40);
        car.run(GAS, 40);
        assertTrue(car.state.speed > 31.0, "speed " + car.state.speed);
        assertTrue(car.state.speed <= 35.0, "speed " + car.state.speed);
    }

    @Test
    void aReleaseBelowTwentyTicksGivesNoBoost() {
        for (Car car : cars()) {
            driftFromTopSpeed(car, 19);
            car.run(GAS, 1);
            assertEquals(0.0, car.state.boostShare, EXACT);
            assertEquals(0, car.state.charge);
        }
    }

    @Test
    void steeringTheOtherWayEndsTheDriftAndStartsNoNewOne() {
        for (Car car : cars()) {
            driftFromTopSpeed(car, 10);
            assertEquals(1, car.state.drift);

            for (int tick = 0; tick < 10; tick++) {
                car.run(DRIFT_RIGHT, 1);
                assertEquals(0, car.state.drift);
            }
            car.run(DRIFT_LEFT, 1);
            assertEquals(0, car.state.drift);

            car.run(GAS, 1);
            car.run(DRIFT_RIGHT, 1);
            assertEquals(-1, car.state.drift);
        }
    }

    @Test
    void aDriftBelowTheStartSpeedDoesNotStart() {
        assertDriftStartsAbove(jeep(), jeep(), 11.2);
        assertDriftStartsAbove(truck(), truck(), 8.0);
    }

    private static void assertDriftStartsAbove(Car slow, Car fast, double speed) {
        slow.at(speed - 0.1).run(DRIFT_LEFT, 1);
        assertEquals(0, slow.state.drift);
        fast.at(speed + 0.1).run(DRIFT_LEFT, 1);
        assertEquals(1, fast.state.drift);
    }

    @Test
    void aDriftThatGetsTooSlowEndsWithNoBoost() {
        CarInput braking = keys(CarInput.BRAKE | CarInput.LEFT | CarInput.HANDBRAKE);
        Car car = driftFromTopSpeed(jeep(), 40);
        car.run(braking, 20);
        assertEquals(0, car.state.drift);
        assertEquals(0, car.state.charge);
        car.run(GAS, 1);
        assertEquals(0.0, car.state.boostShare, EXACT);
    }

    @Test
    void aCutStepToNothingDropsTheChargeWithNoBoost() {
        for (Car car : cars()) {
            driftFromTopSpeed(car, 40);
            float yaw = car.state.yawDegrees();

            CarModel.afterMove(car.state, 1.0, 1.0, 0.002, 0.0, true);

            assertEquals(0.0, car.state.speed, 0.0);
            assertEquals(0, car.state.drift);
            assertEquals(0, car.state.charge);
            assertEquals(yaw, car.state.yawDegrees(), 1.0E-4F);
            car.run(GAS, 1);
            assertEquals(0.0, car.state.boostShare, EXACT);
        }
    }

    @Test
    void aGlancingCutKeepsTheSpeedAlongTheWallAndTheNextStepDoesNotGoBackIn() {
        assertGlancingCut(jeep(), 20.0, 17.3205);
        assertGlancingCut(truck(), 20.0, 17.3205);
        assertGlancingCut(jeep(), -8.0, -6.9282);
    }

    /** The wall runs along z. The car meets it at 30 degrees and keeps cos 30 of its speed. */
    private static void assertGlancingCut(Car car, double speed, double speedAlongTheWall) {
        double angle = Math.toRadians(30.0);
        car.at(speed);
        car.state.heading = angle;
        double wantedX = speed * DT * Math.sin(angle);
        double wantedZ = speed * DT * Math.cos(angle);

        CarModel.afterMove(car.state, wantedX, wantedZ, 0.0, wantedZ, true);
        assertEquals(speedAlongTheWall, car.state.speed, 0.001);
        assertEquals(30.0, Math.toDegrees(car.state.skid), 1.0E-6);

        // The tyres pull the car back onto its heading by at most 0.063 rad in each tick.
        car.run(NONE, 1);
        assertEquals(0.063, car.state.heading - car.state.skid, EXACT);
    }

    @Test
    void theSkidOfAGlancingCutFadesAway() {
        Car car = jeep().at(20.0);
        car.state.skid = 0.1;
        car.run(GAS, 1);
        assertEquals(0.037, car.state.skid, EXACT);
        car.run(GAS, 1);
        assertEquals(0.0, car.state.skid, EXACT);
    }

    @Test
    void aBrakeAlongAWallIsAsStrongAsInTheOpen() {
        Car car = jeep().at(20.0);
        car.run(BRAKE, 1);
        // The brake takes 1 block per second in a tick, and a wall that takes nothing adds none.
        double way = 19.5 * DT;
        CarModel.afterMove(car.state, 0.0, way, 0.0, way, true);
        assertEquals(19.0, car.state.speed, EXACT);
    }

    @Test
    void anUncutStepLeavesTheSpeedOfTheModel() {
        for (Car car : cars()) {
            car.at(15.0);
            car.state.skid = 0.2;
            CarModel.afterMove(car.state, 0.0, 0.75, 0.0, 0.3, false);
            assertEquals(15.0, car.state.speed, 0.0);
            assertEquals(0.2, car.state.skid, 0.0);
        }
    }

    @Test
    void aWeakerBoostDoesNotReplaceAStrongerOne() {
        CarState state = new CarState();
        CarModel.boost(state, 0.25, 10);
        CarModel.boost(state, 0.15, 40);
        assertEquals(0.25, state.boostShare, EXACT);
        assertEquals(10, state.boostTicks);

        CarModel.boost(state, 0.30, 5);
        assertEquals(0.30, state.boostShare, EXACT);
        assertEquals(5, state.boostTicks);
    }

    @Test
    void boostsDoNotAddUp() {
        Car car = jeep().at(28.0);
        car.runBehindLeader(GAS, 30);
        CarModel.boost(car.state, 0.25, 200);
        double fastest = 0.0;
        for (int tick = 0; tick < 199; tick++) {
            car.runBehindLeader(GAS, 1);
            fastest = Math.max(fastest, car.state.speed);
        }
        assertEquals(35.0, fastest, 0.01);
    }

    @Test
    void noBoostPassesFortyFourBlocksPerSecond() {
        Car car = jeep().at(28.0);
        CarModel.boost(car.state, 0.6, 400);
        car.run(GAS, 399);
        assertEquals(44.0, car.state.speed, 0.01);
        assertTrue(car.state.speed <= 44.0);
    }

    @Test
    void theHandbrakeAloneLocksTheWheelsAndBrakesAtSixtyEightPercent() {
        assertHandbrake(jeep().at(20.0), 13.6);
        assertHandbrake(truck().at(20.0), 8.84);
    }

    private static void assertHandbrake(Car car, double lostPerSecond) {
        car.run(HANDBRAKE, 20);
        assertEquals(20.0 - lostPerSecond, car.state.speed, EXACT);
        assertTrue(car.state.wheelsLocked);
        assertEquals(0.0, car.state.rearWheelTravel, 0.0);
        assertTrue(car.state.wheelTravel > 10.0);
        assertEquals(2 | 64, car.bits(HANDBRAKE));

        car.run(NONE, 1);
        assertFalse(car.state.wheelsLocked);
        assertTrue(car.state.rearWheelTravel > 0.0);
    }

    @Test
    void brakeAtRestReversesAfterFiveTicksToExactlyAThirdOfTopSpeed() {
        assertReverse(jeep(), -0.45, -28.0 / 3.0);
        assertReverse(truck(), -0.2925, -20.0 / 3.0);
    }

    private static void assertReverse(Car car, double firstSpeed, double lastSpeed) {
        car.run(BRAKE, 5);
        assertEquals(0.0, car.state.speed, 0.0);
        car.run(BRAKE, 1);
        assertEquals(firstSpeed, car.state.speed, EXACT);
        assertEquals(8, car.bits(BRAKE));
        car.run(BRAKE, 60);
        assertEquals(lastSpeed, car.state.speed, EXACT);
        car.run(GAS, 1);
        assertTrue(car.state.braking, "gas does not brake a car in reverse");
        assertTrue(car.state.speed > lastSpeed && car.state.speed < 0.0);
    }

    // ---- The handbrake holds a standing car ----

    @Test
    void spaceHoldsAStoppedCarWithGasAndSteering() {
        for (Car car : cars()) {
            assertHeld(car, DRIFT_LEFT);
            assertEquals(0.0, car.state.heading, 0.0);
        }
    }

    @Test
    void spaceHoldsAStoppedCarWithBrakeAndSteering() {
        CarInput held = keys(CarInput.BRAKE | CarInput.LEFT | CarInput.HANDBRAKE);
        for (Car car : cars()) {
            assertHeld(car, held);
            car.run(keys(CarInput.BRAKE | CarInput.LEFT), 5);
            assertEquals(0.0, car.state.speed, 0.0, "it has counted the way to reverse");
        }
    }

    private static void assertHeld(Car car, CarInput input) {
        for (int tick = 1; tick <= 100; tick++) {
            car.run(input, 1);
            assertEquals(0.0, car.state.speed, 0.0, "in tick " + tick);
            assertTrue(car.state.wheelsLocked, "in tick " + tick);
        }
    }

    @Test
    void spaceHeldStoresNoLaunch() {
        CarInput allThree = keys(CarInput.GAS | CarInput.BRAKE | CarInput.HANDBRAKE);
        for (Car car : cars()) {
            car.run(allThree, 40);
            assertEquals(0, car.state.burnTicks);
            car.run(DRIFT_STRAIGHT, 1);
            assertEquals(0.0, car.state.boostShare, EXACT);
            assertEquals(0.0, car.state.speed, 0.0);

            car.run(GAS_AND_BRAKE, 40);
            car.run(DRIFT_STRAIGHT, 1);
            assertEquals(0.0, car.state.boostShare, EXACT, "Space came in for the brake");
            car.run(GAS, 1);
            assertEquals(0.0, car.state.boostShare, EXACT);
        }
    }

    @Test
    void aBurnoutWithNoSpaceStillLaunches() {
        for (Car car : cars()) {
            car.run(HANDBRAKE, 40);
            car.run(GAS_AND_BRAKE, 40);
            assertBoost(car, GAS, 20);
        }
    }

    /**
     * The counter-steer blocks a new drift, and Space stays held until the car stands. The full
     * charge of the drift is gone then: letting go of Space is a start with no boost.
     */
    @Test
    void afterTheLatchAStoppedCarIsHeld() {
        for (Car car : cars()) {
            driftFromTopSpeed(car, 45).run(DRIFT_RIGHT, 1);
            car.run(HANDBRAKE, 100);
            assertEquals(0.0, car.state.speed, 0.0);
            assertTrue(car.state.driftLatch);
            assertHeld(car, DRIFT_LEFT);

            car.run(GAS, 1);
            assertEquals(0.0, car.state.boostShare, EXACT);
            assertEquals(1, car.bits(GAS));
        }
    }

    @Test
    void aDriftAboveTheStartSpeedStillStarts() {
        for (Car car : cars()) {
            car.run(DRIFT_LEFT, 20);
            car.run(GAS, 60);
            car.run(DRIFT_LEFT, 1);
            assertEquals(1, car.state.drift);
            assertFalse(car.state.wheelsLocked);
        }
    }

    // ---- Ice ----

    @Test
    void aStoppedCarOnIceIsHeld() {
        for (Car car : cars()) {
            assertHeld(onIce(car), DRIFT_LEFT);
        }
    }

    /** It comes in as fast as the slide of a drift, so half of it takes 5 and 7 ticks. */
    @Test
    void onIceATurnLetsTheTailOut() {
        assertSlideOnIce(jeep(), 5);
        assertSlideOnIce(truck(), 7);
    }

    private static void assertSlideOnIce(Car car, int ticks) {
        onIce(car).at(car.handling.engine().topSpeed());
        car.run(GAS_LEFT, ticks - 1);
        assertTrue(Math.toDegrees(car.state.slip) < 18.0, "slide " + car.state.slip);
        car.run(GAS_LEFT, 1);
        assertEquals(19.0, Math.toDegrees(car.state.slip), 1.0E-6);
        car.run(GAS_LEFT, 40);
        assertEquals(19.0, Math.toDegrees(car.state.slip), 1.0E-6);
        assertTrue(car.state.yawDegrees() < -Math.toDegrees(car.state.heading), "the tail is in");
    }

    @Test
    void theSlideOnIceChargesNothingAndGivesNoBoost() {
        for (Car car : cars()) {
            double top = car.handling.engine().topSpeed();
            onIce(car).at(top);
            for (int tick = 0; tick < 60; tick++) {
                car.run(GAS_LEFT, 1);
                assertEquals(0, car.state.charge);
                assertEquals(1 | 16, car.bits(GAS_LEFT), "in tick " + tick);
            }
            car.at(0.3 * top).run(DRIFT_LEFT, 1);
            assertEquals(1 | 16, car.bits(DRIFT_LEFT));
            car.run(GAS_LEFT, 1);
            assertEquals(0.0, car.state.boostShare, EXACT);
            assertEquals(1 | 16, car.bits(GAS_LEFT));
        }
    }

    @Test
    void theSlideGoesWithinFourTicksAfterTheKey() {
        for (Car car : cars()) {
            onIce(car).at(20.0).run(GAS_LEFT, 20);
            assertTrue(car.state.slip > 0.3);
            car.run(GAS, 4);
            assertEquals(0.0, car.state.slip, EXACT);
        }
    }

    @Test
    void atHalfOfTheDriftStartSpeedTheSlideIsHalf() {
        for (Car car : cars()) {
            double speed = 0.2 * car.handling.engine().topSpeed();
            onIce(car);
            for (int tick = 0; tick < 10; tick++) {
                car.at(speed + 3.0 * DT).run(LEFT, 1);
            }
            assertEquals(speed, car.state.speed, EXACT);
            assertEquals(9.5, Math.toDegrees(car.state.slip), 1.0E-6);
        }
    }

    @Test
    void onRoadATurnHasNoSlide() {
        for (Car car : cars()) {
            car.at(20.0);
            car.run(GAS_LEFT, 20);
            assertEquals(0.0, car.state.slip, 0.0);
        }
    }

    @Test
    void inReverseOnIceThereIsNoSlide() {
        for (Car car : cars()) {
            onIce(car).at(-5.0).run(LEFT, 10);
            assertTrue(car.state.speed < -3.0);
            assertEquals(0.0, car.state.slip, 0.0);
        }
    }

    @Test
    void theSlideStaysWithTheDriftSwitchedOff() {
        for (Car car : cars()) {
            onIce(car).withDrift(false).at(20.0).run(GAS_LEFT, 13);
            assertEquals(19.0, Math.toDegrees(car.state.slip), 1.0E-6);
        }
    }

    // ---- Reverse and burnout ----

    @Test
    void inReverseTheCarTurnsTheOtherWay() {
        for (Car car : cars()) {
            car.at(-5.0).run(LEFT, 10);
            assertTrue(car.state.heading < -0.1, "heading " + car.state.heading);
        }
    }

    @Test
    void aBurnoutStartGivesTheBoostForTwentyTicks() {
        for (Car car : cars()) {
            car.run(GAS_AND_BRAKE, 60);
            assertEquals(0.0, car.state.speed, 0.0);
            assertEquals(60, car.state.burnTicks);
            assertEquals(0.0, car.state.wheelTravel, 0.0);
            assertEquals(60.0, car.state.rearWheelTravel, EXACT);
            assertEquals(1 | 2048, car.bits(GAS_AND_BRAKE));

            assertBoost(car, GAS, 20);
        }
    }

    @Test
    void aBurnoutThatEndsWithNoGasGivesNoBoost() {
        Car car = jeep();
        car.run(GAS_AND_BRAKE, 60);
        car.run(NONE, 1);
        car.run(GAS, 1);
        assertEquals(0.0, car.state.boostShare, EXACT);
    }

    @Test
    void sandLowersTheLimitAndTheGrip() {
        assertSand(jeep(), 19.6, 13.0);
        assertSand(truck(), 14.0, 7.15);
    }

    private static void assertSand(Car car, double limit, double pull) {
        car.groundSpeed = 0.7;
        car.groundGrip = 0.65;
        car.run(GAS, 400);
        assertEquals(limit, car.state.speed, 0.01);

        car.run(GAS_LEFT, 10);
        double turn = car.state.heading - car.state.oldHeading;
        assertEquals(pull, car.state.speed * turn / DT, 0.02);
    }

    @Test
    void aBoostThatEndsBleedsTheSpeedDown() {
        for (Car car : cars()) {
            double top = car.handling.engine().topSpeed();
            car.at(top + 1.0);
            car.run(GAS, 1);
            assertEquals(top + 0.6, car.state.speed, EXACT);
            car.run(GAS, 1);
            assertEquals(top + 0.2, car.state.speed, EXACT);
            car.run(GAS, 1);
            assertEquals(top, car.state.speed, EXACT);
        }
    }

    @Test
    void offTheGroundTheCarFallsFasterEachTickDownToOneBlock() {
        for (Car car : cars()) {
            car.state.standing = false;
            car.run(NONE, 1);
            assertEquals(-0.04, car.state.verticalSpeed, EXACT);
            car.run(NONE, 1);
            assertEquals(-0.08, car.state.verticalSpeed, EXACT);
            car.run(NONE, 60);
            assertEquals(-1.0, car.state.verticalSpeed, EXACT);

            car.state.standing = true;
            car.run(NONE, 1);
            assertEquals(0.0, car.state.verticalSpeed, 0.0);
        }
    }

    @Test
    void thirtyTicksBehindALeaderGiveTheSlipstreamAndTwentyNineDoNot() {
        for (Car car : cars()) {
            car.at(15.0).runBehindLeader(GAS, 29);
            assertEquals(0.0, car.state.boostShare, EXACT);
            car.runBehindLeader(GAS, 1);
            assertEquals(0.15, car.state.boostShare, EXACT);
        }
    }

    @Test
    void aBreakInTheSlipstreamStartsTheCountAgain() {
        Car car = jeep().at(15.0);
        car.runBehindLeader(GAS, 29);
        car.run(GAS, 1);
        car.runBehindLeader(GAS, 29);
        assertEquals(0.0, car.state.boostShare, EXACT);
    }

    @Test
    void theSlipstreamLastsFortyTicksAfterLeavingAndNotFortyOne() {
        for (Car car : cars()) {
            car.at(15.0).runBehindLeader(GAS, 100);
            car.run(GAS, 40);
            assertEquals(0.15, car.state.boostShare, EXACT);
            car.run(GAS, 1);
            assertEquals(0.0, car.state.boostShare, EXACT);
        }
    }

    @Test
    void aFiredBoostWinsOverTheSlipstreamWhichPullsOnAfterIt() {
        Car car = jeep().at(28.0);
        car.runBehindLeader(GAS, 30);
        assertEquals(1 | 8192, car.bits(GAS));

        CarModel.boost(car.state, 0.25, 10);
        car.runBehindLeader(GAS, 9);
        assertEquals(0.25, car.state.boostShare, EXACT);
        assertEquals(1 | 4096 | 8192, car.bits(GAS));
        car.runBehindLeader(GAS, 1);
        assertEquals(0.15, car.state.boostShare, EXACT);
        assertEquals(1 | 8192, car.bits(GAS));
    }

    @Test
    void aBrakeFromAboveHalfOfTopSpeedIsAHardBrakeUntilTheCarStands() {
        for (Car car : cars()) {
            car.at(car.handling.engine().topSpeed() * 0.51);
            int ticks = 0;
            while (car.state.speed > 0.0 && ticks < 100) {
                assertEquals(ticks > 0, car.state.hardBrake, "before tick " + ticks);
                car.run(BRAKE, 1);
                ticks++;
            }
            assertTrue(ticks > 10, "the brake took " + ticks + " ticks");
            assertFalse(car.state.hardBrake);
        }
    }

    @Test
    void aHardBrakeEndsWhenAWallStopsTheCar() {
        Car car = jeep().at(28.0);
        car.run(BRAKE, 2);
        assertTrue(car.state.hardBrake);
        CarModel.afterMove(car.state, 0.0, 1.3, 0.0, 0.0, true);
        assertFalse(car.state.hardBrake);
    }

    @Test
    void aNewBrakeAtLowSpeedIsNoHardBrake() {
        Car car = jeep().at(15.0);
        car.run(BRAKE, 5);
        assertEquals(2 | 4, car.bits(BRAKE));
        car.run(NONE, 1);
        assertFalse(car.state.hardBrake);
        car.run(BRAKE, 1);
        assertFalse(car.state.hardBrake);
    }

    @Test
    void aBrakeFromAThirdOfTopSpeedIsNoHardBrake() {
        for (Car car : cars()) {
            car.at(car.handling.engine().topSpeed() / 3.0);
            car.run(BRAKE, 5);
            assertTrue(car.state.braking);
            assertFalse(car.state.hardBrake);
        }
    }

    @Test
    void theHandbrakeAloneIsNoHardBrake() {
        for (Car car : cars()) {
            car.at(car.handling.engine().topSpeed());
            car.run(HANDBRAKE, 5);
            assertTrue(car.state.braking);
            assertFalse(car.state.hardBrake);
        }
    }

    @Test
    void theBitsOfAFullChargeAreDriftChargeSmallAndChargeFull() {
        for (Car car : cars()) {
            driftFromTopSpeed(car, 19);
            assertEquals(1 | 16 | 128, car.bits(DRIFT_LEFT));
            car.run(DRIFT_LEFT, 1);
            assertEquals(1 | 16 | 128 | 512, car.bits(DRIFT_LEFT));
            car.run(DRIFT_LEFT, 19);
            assertEquals(1 | 16 | 128 | 512, car.bits(DRIFT_LEFT));
            car.run(DRIFT_LEFT, 1);
            assertEquals(1 | 16 | 128 | 512 | 1024, car.bits(DRIFT_LEFT));
        }
        Car right = jeep().at(28.0);
        right.run(DRIFT_RIGHT, 1);
        assertEquals(1 | 32 | 256, right.bits(DRIFT_RIGHT));
    }

    @Test
    void aFlightSetsTheAirBit() {
        CarState state = new CarState();
        assertEquals(0, CarModel.bits(state, NONE));
        state.airTicks = 1;
        assertEquals(16384, CarModel.bits(state, NONE));
    }

    /** Other players see a fall and no jump. The three bits below this one are the server's. */
    @Test
    void aFallOverASideSetsItsOwnBitTogetherWithTheAirBit() {
        CarState state = new CarState();
        state.sideFall = true;
        assertEquals(0, CarModel.bits(state, NONE), "it is on the ground");
        state.airTicks = 1;
        assertEquals(262_144 + 16_384, CarModel.bits(state, NONE));
    }

    @Test
    void aCopyHasEveryValueAndAClearedStateHasNone() throws IllegalAccessException {
        CarState filled = new CarState();
        CarState fresh = new CarState();
        int number = 1;
        for (var field : valuesOfACar()) {
            if (field.getType() == double.class) {
                field.setDouble(filled, number);
            } else if (field.getType() == int.class) {
                field.setInt(filled, number);
            } else {
                field.setBoolean(filled, !field.getBoolean(fresh));
            }
            number++;
        }

        CarState copy = new CarState();
        copy.copyFrom(filled);
        for (var field : valuesOfACar()) {
            assertEquals(field.get(filled), field.get(copy), field.getName());
        }
        copy.clear();
        for (var field : valuesOfACar()) {
            assertEquals(field.get(fresh), field.get(copy), field.getName());
        }
    }

    /** The winch is an object of its own; {@code WinchRuleTest} copies its values. */
    private static List<Field> valuesOfACar() {
        return Arrays.stream(CarState.class.getDeclaredFields())
                .filter(field -> field.getType() != WinchRule.State.class)
                .toList();
    }

    private static CarInput keys(int held) {
        return CarInput.ofBits(held);
    }

    private static Car jeep() {
        return new Car(VehicleHandling.JEEP_START, 3.37);
    }

    private static Car truck() {
        return new Car(VehicleHandling.TRUCK_START, 6.41);
    }

    private static Car[] cars() {
        return new Car[] {jeep(), truck()};
    }

    /** The two factors of ice: the tyres and the brake hold with a quarter of their strength. */
    private static Car onIce(Car car) {
        car.groundGrip = 0.25;
        car.state.brakeGrip = 0.25;
        return car;
    }

    private static Car driftFromTopSpeed(Car car, int ticks) {
        car.at(car.handling.engine().topSpeed()).run(DRIFT_LEFT, ticks);
        assertEquals(1, car.state.drift);
        assertEquals(ticks, car.state.charge);
        return car;
    }

    /** One vehicle on a road with nothing in its way. */
    private static final class Car {

        final CarState state = new CarState();
        final double wheelbase;
        VehicleHandling handling;
        double groundSpeed = 1.0;
        double groundGrip = 1.0;

        Car(VehicleHandling handling, double wheelbase) {
            this.handling = handling;
            this.wheelbase = wheelbase;
        }

        /** Turns the drift on or off in the settings, as a reload does. */
        Car withDrift(boolean enabled) {
            VehicleHandling.Drift now = handling.drift();
            handling =
                    new VehicleHandling(
                            handling.engine(),
                            handling.steering(),
                            new VehicleHandling.Drift(
                                    now.driftSlide(),
                                    now.driftMinSpeed(),
                                    now.driftSpeedLoss(),
                                    now.driftSmallTicks(),
                                    now.driftFullTicks(),
                                    now.driftBoost(),
                                    now.driftBoostSmallTicks(),
                                    now.driftBoostFullTicks(),
                                    now.burnoutBoostTicks(),
                                    enabled),
                            handling.slipstream(),
                            handling.air(),
                            handling.ground(),
                            handling.hits(),
                            handling.extras());
            return this;
        }

        Car at(double speed) {
            state.speed = speed;
            return this;
        }

        void run(CarInput input, int ticks) {
            run(input, ticks, false);
        }

        void runBehindLeader(CarInput input, int ticks) {
            run(input, ticks, true);
        }

        private void run(CarInput input, int ticks, boolean behindLeader) {
            for (int tick = 0; tick < ticks; tick++) {
                CarModel.step(
                        state, input, handling, wheelbase, groundSpeed, groundGrip, behindLeader);
            }
        }

        int bits(CarInput input) {
            return CarModel.bits(state, input);
        }

        /** The tick in which the car first has that speed, from rest on the gas. */
        int ticksOfGasTo(double speed) {
            for (int tick = 1; tick <= 400; tick++) {
                run(GAS, 1);
                if (state.speed >= speed) {
                    return tick;
                }
            }
            throw new AssertionError("the car never reached " + speed);
        }
    }
}
