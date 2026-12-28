package net.dumbcode.projectnublar.entity.vehicle.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Ramps, flight, landings and deep water, at the start values of the Jeep. */
class CarModelAirTest {
    private static final double EXACT = 1.0E-9;
    private static final double WHEELBASE = 3.37;

    /** From the front axle of a Jeep to its tail. */
    private static final double BEHIND = 4.78;

    private static final CarInput NONE = CarInput.ofBits(0);
    private static final CarInput GAS = CarInput.ofBits(CarInput.GAS);
    private static final CarInput BRAKE = CarInput.ofBits(CarInput.BRAKE);

    /** The nose drops by 1.26 degrees per tick by itself; a key shifts it by 2.2 more. */
    @Test
    void gasLowersTheNoseAndBrakeLiftsIt() {
        CarState still = flying(10.0, 0.0);
        CarState gas = flying(10.0, 0.0);
        CarState brake = flying(10.0, 0.0);
        fly(still, NONE, 5);
        fly(gas, GAS, 5);
        fly(brake, BRAKE, 5);
        assertEquals(3.7, still.airPitch, EXACT);
        assertEquals(-7.3, gas.airPitch, EXACT);
        assertEquals(14.7, brake.airPitch, EXACT);
    }

    @Test
    void theTiltNeverPassesTwentyDegreesOfTrim() {
        CarState gas = flying(20.0, 0.0);
        CarState still = flying(20.0, 0.0);
        fly(gas, GAS, 25);
        fly(still, NONE, 25);
        assertEquals(-20.0, gas.trim, EXACT);
        assertEquals(-20.0, gas.airPitch - still.airPitch, EXACT);

        CarState up = flying(45.0, 0.0);
        fly(up, BRAKE, 3);
        assertEquals(47.0, up.airPitch, EXACT);
        fly(gas, GAS, 60);
        assertEquals(-43.0, gas.airPitch, EXACT);
    }

    @Test
    void steeringDoesNotTurnTheCarInTheAir() {
        CarState car = flying(0.0, 0.0);
        car.speed = 28.0;
        car.slip = 0.2;
        CarInput everything = CarInput.ofBits(CarInput.GAS | CarInput.LEFT | CarInput.HANDBRAKE);
        fly(car, everything, 20);
        assertEquals(0.0, car.heading, 0.0);
        assertEquals(0.2, car.slip, 0.0);
        assertEquals(28.0, car.speed, 0.0);
        assertEquals(0, car.drift);
        assertEquals(0, CarModel.bits(car, everything) & CarModel.BRAKING);
        assertFalse(car.wheelsLocked);
        assertEquals(1.0, car.lock, EXACT);
    }

    @Test
    void aLevelLandingKeepsTheSpeed() {
        CarState car = flying(-12.0, 5.0);
        car.speed = 28.0;
        car.verticalSpeed = -0.52;
        assertFalse(CarModel.land(car, VehicleHandling.JEEP_START, 0.0, 0.0));
        assertEquals(28.0, car.speed, 0.0);
        assertEquals(0.52, car.landingSpeed, EXACT);
        assertEquals(0.0, car.airPitch, 0.0);
        assertEquals(0.0, car.airRoll, 0.0);
        assertEquals(0, CarModel.bits(car, NONE) & CarModel.AIR);

        drive(car, NONE);
        assertEquals(0.0, car.landingSpeed, 0.0);
    }

    @Test
    void aLandingThirtyOneDegreesOffHalvesTheSpeed() {
        CarState nose = flying(-31.0, 0.0);
        nose.speed = 28.0;
        assertTrue(CarModel.land(nose, VehicleHandling.JEEP_START, 0.0, 0.0));
        assertEquals(14.0, nose.speed, EXACT);

        // The slope of the ground counts: nose down on a slope down is no bad landing.
        CarState slope = flying(-31.0, 0.0);
        slope.speed = 28.0;
        assertFalse(CarModel.land(slope, VehicleHandling.JEEP_START, -26.0, 0.0));
        CarState uphill = flying(-10.0, 0.0);
        assertTrue(CarModel.land(uphill, VehicleHandling.JEEP_START, 26.0, 0.0));
        CarState justRight = flying(30.0, 0.0);
        assertFalse(CarModel.land(justRight, VehicleHandling.JEEP_START, 0.0, 0.0));
    }

    @Test
    void aRollOfThirtyOneDegreesOffIsABadLandingToo() {
        CarState car = flying(0.0, 31.0);
        car.speed = -8.0;
        assertTrue(CarModel.land(car, VehicleHandling.JEEP_START, 0.0, 0.0));
        assertEquals(-4.0, car.speed, EXACT);
        CarState other = flying(0.0, -31.0);
        assertTrue(CarModel.land(other, VehicleHandling.JEEP_START, 0.0, 0.0));
    }

    @Test
    void theRollLevelsInTheAir() {
        CarState left = flying(0.0, 25.0);
        CarState right = flying(0.0, -25.0);
        fly(left, NONE, 10);
        fly(right, NONE, 10);
        assertEquals(13.5, left.airRoll, EXACT);
        assertEquals(-13.5, right.airRoll, EXACT);
        fly(left, NONE, 15);
        assertEquals(0.0, left.airRoll, EXACT);
    }

    /** The nose is on the ground two ticks before the car is: from there it cannot sink deeper. */
    @Test
    void onceAWheelTouchesTheCarTiltsNoFurther() {
        CarState car = flying(-20.0, 12.0);
        car.touched = true;
        fly(car, GAS, 5);
        assertEquals(-20.0, car.airPitch, 0.0);
        assertEquals(12.0, car.airRoll, 0.0);
        assertEquals(6, car.airTicks);
    }

    /** The driver holds the gas over the side of a ramp. A jump over its end tilts at once. */
    @Test
    void aKeyThatIsHeldOverASideTiltsTheCarOnlyWhenItIsPressedAnew() {
        CarState car = overASide(10.0, 0.0, GAS);
        fly(car, GAS, 5);
        assertEquals(3.7, car.airPitch, EXACT);
        assertEquals(0.0, car.trim, 0.0);
        fly(car, NONE, 1);
        assertEquals(2.44, car.airPitch, EXACT);
        fly(car, GAS, 2);
        assertEquals(-4.4, car.trim, EXACT);
        assertEquals(-4.48, car.airPitch, EXACT);

        CarState slows = overASide(10.0, 0.0, BRAKE);
        fly(slows, BRAKE, 5);
        assertEquals(3.7, slows.airPitch, EXACT);
        fly(slows, GAS, 1);
        assertEquals(-2.2, slows.trim, EXACT);
        fly(slows, BRAKE, 1);
        assertEquals(0.0, slows.trim, EXACT);
    }

    /** The other key is a new press, also while the first one stays down. */
    @Test
    void theBrakeLiftsTheNoseInAFallOverASideWithTheGasHeld() {
        CarState car = overASide(0.0, 0.0, GAS);
        fly(car, CarInput.ofBits(CarInput.GAS | CarInput.BRAKE), 3);
        assertEquals(6.6, car.trim, EXACT);
    }

    /** Both wheels of an axle can hang beside the ramp when the car jumps from its end. */
    @Test
    void aJumpOverTheEndOfARampIsNoFallOverItsSide() {
        CarState car = climbing(10.0, 0.25);
        car.overSide = true;
        car.heldKeys = CarInput.GAS;
        assertTrue(CarModel.jump(car, VehicleHandling.JEEP_START, 0.0));
        fly(car, GAS, 2);
        assertEquals(-4.4, car.trim, EXACT);
        double pitch = car.airPitch;
        car.touched = true;
        fly(car, GAS, 3);
        assertEquals(pitch, car.airPitch, 0.0);
    }

    /** The nose is on the ground first. The tail would wait in the air for the landing. */
    @Test
    void afterAFallOverASideTheCarComesLevelFromItsFirstTouchOn() {
        CarState car = overASide(-15.0, 12.0, GAS);
        car.touched = true;
        fly(car, GAS, 2);
        assertEquals(-5.26, car.airPitch, EXACT);
        assertEquals(2.26, car.airRoll, EXACT);
        fly(car, GAS, 2);
        assertEquals(0.0, car.airPitch, 0.0);
        assertEquals(0.0, car.airRoll, 0.0);
    }

    /** From high up the nose is far down when it hits. That stays a bad landing. */
    @Test
    void aFallOverASideIsJudgedByItsFirstTouch() {
        CarState high = overASide(-30.0, 0.0, NONE);
        high.speed = 20.0;
        fly(high, NONE, 1);
        high.touched = true;
        fly(high, NONE, 5);
        assertTrue(CarModel.land(high, VehicleHandling.JEEP_START, 0.0, 0.0));

        CarState leans = overASide(0.0, 33.0, NONE);
        fly(leans, NONE, 1);
        leans.touched = true;
        fly(leans, NONE, 5);
        assertTrue(CarModel.land(leans, VehicleHandling.JEEP_START, 0.0, 0.0));

        CarState low = overASide(-20.0, 25.0, NONE);
        fly(low, NONE, 1);
        low.touched = true;
        fly(low, NONE, 5);
        assertFalse(CarModel.land(low, VehicleHandling.JEEP_START, 0.0, 0.0));
        assertFalse(low.sideFall);
    }

    /** On the edge its body still carries it, and its nose begins to sink. */
    @Test
    void theNoseSinksWhileTheCarSlidesOffOverItsSide() {
        CarState car = new CarState();
        car.slides = true;
        car.overSide = true;
        car.slideTicks = 3;
        CarModel.follow(car, 2.0, 0.0, 24.8);
        CarModel.unheld(car, true);
        assertEquals(-1.89, car.airPitch, EXACT);
        assertEquals(24.8, car.airRoll, EXACT);

        CarState overTheEnd = new CarState();
        overTheEnd.slides = true;
        overTheEnd.slideTicks = 3;
        CarModel.follow(overTheEnd, 2.0, 0.0, 0.0);
        CarModel.unheld(overTheEnd, true);
        assertEquals(0.0, overTheEnd.airPitch, 0.0);
    }

    @Test
    void theFirstStandingTickEndsTheFlightWhateverTheTilt() {
        CarState car = flying(-43.0, 32.0);
        car.speed = 20.0;
        car.verticalSpeed = -0.8;
        car.standing = true;
        assertTrue(CarModel.land(car, VehicleHandling.JEEP_START, 0.0, 0.0));
        assertEquals(0, car.airTicks);

        CarInput steersAndBrakes = CarInput.ofBits(CarInput.BRAKE | CarInput.LEFT);
        drive(car, steersAndBrakes);
        assertEquals(9.0, car.speed, EXACT);
        assertTrue(car.heading > 0.0);
        assertEquals(0.0, car.verticalSpeed, 0.0);
        assertEquals(0, CarModel.bits(car, steersAndBrakes) & CarModel.AIR);
    }

    /** It has climbed a whole block in one tick, at 3 blocks per second. */
    @Test
    void theUpwardSpeedAtTakeOffIsNeverAboveTheDrivingSpeed() {
        CarState car = climbing(3.0, 1.0);
        assertTrue(CarModel.jump(car, VehicleHandling.JEEP_START, 0.0));
        assertEquals(0.15, car.verticalSpeed, EXACT);

        CarState backward = climbing(-3.0, 1.0);
        assertTrue(CarModel.jump(backward, VehicleHandling.JEEP_START, 0.0));
        assertEquals(0.15, backward.verticalSpeed, EXACT);
    }

    /** 28 blocks per second up a stair ramp is a climb of 1.4 blocks in a tick. */
    @Test
    void aStairRampAtTopSpeedThrowsTheCarUpByAtMostTheLaunchLimit() {
        CarState car = climbing(28.0, 1.4);
        assertTrue(CarModel.jump(car, VehicleHandling.JEEP_START, BEHIND));
        assertEquals(0.7, car.verticalSpeed, EXACT);
        assertEquals(1, car.airTicks);

        double height = 0.0;
        double highest = 0.0;
        for (int tick = 0; tick < 60; tick++) {
            fly(car, NONE, 1);
            height += car.verticalSpeed;
            highest = Math.max(highest, height);
        }
        assertEquals(5.78, highest, EXACT);
    }

    @Test
    void aFlightStartsWithTheTiltOfTheRamp() {
        CarState car = climbing(28.0, 0.7);
        CarModel.follow(car, 12.7, 26.5, -8.0);
        assertTrue(CarModel.jump(car, VehicleHandling.JEEP_START, BEHIND));
        assertEquals(26.5, car.airPitch, EXACT);
        assertEquals(-8.0, car.airRoll, EXACT);
        fly(car, NONE, 1);
        assertEquals(25.24, car.airPitch, EXACT);
        assertEquals(-6.85, car.airRoll, EXACT);
    }

    /** The climb of the last tick is small, because the wheels are on the flat end already. */
    @Test
    void theSteeperOfTheLastTwoClimbsCounts() {
        CarState car = climbing(28.0, 0.5);
        CarModel.follow(car, car.groundHeight + 0.12, 20.0, 0.0);
        assertTrue(CarModel.jump(car, VehicleHandling.JEEP_START, BEHIND));
        assertEquals(0.5, car.verticalSpeed, EXACT);

        CarState later = climbing(28.0, 0.5);
        CarModel.follow(later, later.groundHeight, 10.0, 0.0);
        CarModel.follow(later, later.groundHeight, 0.0, 0.0);
        assertFalse(CarModel.jump(later, VehicleHandling.JEEP_START, BEHIND));
    }

    /** It would come down on the ramp again before its tail has left it. */
    @Test
    void aSlowCarDoesNotHopOverTheEndOfARamp() {
        CarState slow = climbing(6.0, 0.15);
        assertFalse(CarModel.jump(slow, VehicleHandling.JEEP_START, BEHIND));
        assertEquals(0, slow.airTicks);
        assertEquals(0.0, slow.verticalSpeed, 0.0);

        CarState level = climbing(28.0, 0.0);
        assertFalse(CarModel.jump(level, VehicleHandling.JEEP_START, BEHIND));
    }

    @Test
    void aCarThatNothingHoldsIsInTheAirFromTheThirdTickOrAtOnceOverADrop() {
        CarState bump = new CarState();
        CarModel.unheld(bump, false);
        CarModel.unheld(bump, false);
        assertEquals(0, bump.airTicks);
        CarModel.unheld(bump, false);
        assertEquals(1, bump.airTicks);

        CarState cliff = new CarState();
        CarModel.unheld(cliff, true);
        assertEquals(1, cliff.airTicks);
        assertEquals(CarModel.AIR, CarModel.bits(cliff, NONE));
    }

    /** Over the side of a ramp: between two boxes of the car the edge is gone for a moment. */
    @Test
    void aCarOnAnEdgeDoesNotFallForThreeBlocksOfWayOrThirtyTicks() {
        CarState car = new CarState();
        car.standing = false;
        car.atEdge = true;
        car.speed = 10.0;
        drive(car, GAS);
        assertEquals(0.0, car.verticalSpeed, 0.0);
        assertEquals(0, car.airTicks);

        car.speed = 14.0;
        assertEquals(4, ticksOnAnEdge(car));
        CarState slow = new CarState();
        slow.speed = 0.3;
        assertEquals(30, ticksOnAnEdge(slow), 1);
    }

    /** Only its body lies on the edge: no key stops it there, in either direction. */
    @Test
    void aCarThatSlidesOffAnEdgeKeepsItsSpeedAndItsHeadingWhateverIsHeld() {
        CarInput everything = CarInput.ofBits(CarInput.BRAKE | CarInput.HANDBRAKE | CarInput.LEFT);
        for (double speed : new double[] {0.0, 0.4, -9.0, 28.0}) {
            CarState car = new CarState();
            car.standing = true;
            car.speed = speed;
            car.slideX = 0.05;
            CarModel.slide(car, true);
            for (int tick = 0; tick < 12; tick++) {
                drive(car, everything);
                drive(car, GAS);
            }
            assertEquals(speed, car.speed, 0.0);
            assertEquals(0.05, car.slideX, 0.0);
            assertEquals(0.0, car.heading, 0.0);
            assertEquals(0, CarModel.bits(car, everything) & CarModel.BRAKING);
        }

        CarState free = new CarState();
        free.standing = true;
        free.speed = 28.0;
        CarModel.slide(free, true);
        CarModel.slide(free, false);
        drive(free, BRAKE);
        assertEquals(27.0, free.speed, EXACT);
    }

    /** Else a car would rest in the air, or stop with a jerk where its slide ends. */
    @Test
    void aCarIsNotAtRestBeforeItsSlideHasRunOut() {
        CarState car = new CarState();
        car.standing = true;
        assertTrue(CarModel.isAtRest(car));
        car.slideZ = -0.1;
        CarModel.slide(car, true);
        assertFalse(CarModel.isAtRest(car));
        CarModel.slide(car, false);
        drive(car, NONE);
        assertEquals(-0.07, car.slideZ, EXACT);
        assertFalse(CarModel.isAtRest(car));
        for (int tick = 0; tick < 7; tick++) {
            drive(car, NONE);
        }
        assertTrue(CarModel.isAtRest(car));
    }

    /** The slide goes to the east and the car rolls to the south. */
    @Test
    void aWallTakesTheSlideOrTheSpeedAndNotBoth() {
        CarState beside = new CarState();
        beside.speed = 10.0;
        beside.slideX = 0.2;
        CarModel.afterMove(beside, 0.2, 0.5, 0.05, 0.5, true);
        assertEquals(10.0, beside.speed, EXACT);
        assertEquals(0.0, beside.skid, EXACT);
        assertEquals(0.05, beside.slideX, EXACT);

        CarState ahead = new CarState();
        ahead.speed = 10.0;
        ahead.slideX = 0.2;
        CarModel.afterMove(ahead, 0.2, 0.5, 0.2, 0.25, true);
        assertEquals(5.0, ahead.speed, EXACT);
        assertEquals(0.0, ahead.skid, EXACT);
        assertEquals(0.2, ahead.slideX, EXACT);

        CarModel.afterMove(ahead, 0.2, 0.25, 0.2, 0.0, true);
        assertEquals(0.0, ahead.speed, 0.0);
        assertEquals(0.2, ahead.slideX, EXACT);
    }

    /** Else its nose would spring back to the tilt of the ramp that it left long ago. */
    @Test
    void aFlightThroughAWaterfallGoesOnWithItsTilt() {
        CarState car = flying(26.0, 5.0);
        fly(car, NONE, 10);
        double pitch = car.airPitch;
        CarModel.endFlight(car);
        CarModel.unheld(car, true);
        assertEquals(26.0 - 12.6, car.airPitch, EXACT);
        assertEquals(pitch, car.airPitch, 0.0);
        assertEquals(0.0, car.airRoll, 0.0);
    }

    private static int ticksOnAnEdge(CarState car) {
        int ticks = 0;
        while (CarModel.isOnEdge(car)) {
            ticks++;
        }
        return ticks;
    }

    /** It keeps its drift and its charge, and the release after the landing fires the boost. */
    @Test
    void aJumpInADriftDoesNotLoseTheCharge() {
        CarState car = new CarState();
        car.speed = 28.0;
        CarInput drift = CarInput.ofBits(CarInput.GAS | CarInput.LEFT | CarInput.HANDBRAKE);
        for (int tick = 0; tick < 25; tick++) {
            drive(car, drift);
        }
        car.standing = false;
        CarModel.unheld(car, true);
        fly(car, NONE, 10);
        assertEquals(25, car.charge);
        assertEquals(1, car.drift);

        car.standing = true;
        CarModel.land(car, VehicleHandling.JEEP_START, 0.0, 0.0);
        drive(car, GAS);
        assertEquals(CarModel.BOOST, CarModel.bits(car, GAS) & CarModel.BOOST);
    }

    /** From a fall of one block per tick it slows down to 0.1, and no key drives it. */
    @Test
    void inDeepWaterACarSinksSlowlyAndLosesItsSpeed() {
        CarState car = new CarState();
        car.standing = false;
        car.deepWater = true;
        car.verticalSpeed = -1.0;
        car.speed = 28.0;
        // At a top speed of 28 this share is 4.3 blocks per second.
        double share = 4.3 / 28.0;
        for (int tick = 0; tick < 9; tick++) {
            CarModel.step(car, GAS, VehicleHandling.JEEP_START, WHEELBASE, share, 1.0, false);
        }
        assertEquals(-0.1, car.verticalSpeed, EXACT);
        assertEquals(19.0, car.speed, EXACT);
        for (int tick = 0; tick < 40; tick++) {
            CarModel.step(car, GAS, VehicleHandling.JEEP_START, WHEELBASE, share, 1.0, false);
        }
        assertEquals(-0.1, car.verticalSpeed, EXACT);
        assertEquals(4.3, car.speed, EXACT);

        // On the bottom it crawls: the gas works again, up to the same speed.
        car.standing = true;
        car.speed = 0.0;
        for (int tick = 0; tick < 200; tick++) {
            CarModel.step(car, GAS, VehicleHandling.JEEP_START, WHEELBASE, share, 1.0, false);
        }
        assertEquals(4.3, car.speed, 0.02);
    }

    /** The water takes 1 block per second in each tick, and the cable gives 3 all the same. */
    @Test
    void aCableStillPullsACarWhoseEngineDeepWaterHasStopped() {
        CarState car = new CarState();
        car.standing = true;
        car.deepWater = true;
        VehicleHandling jeep = VehicleHandling.JEEP_START;
        WinchRule.Cable cable = new WinchRule.Cable(0.0, 15.0, 0.0, 4.49);
        for (int tick = 0; tick < 40; tick++) {
            assertTrue(WinchRule.pulls(car.winch, true, 15.0, false));
            CarInput keys = WinchRule.keys(car.winch, car, GAS).withoutPedals();
            CarModel.step(car, keys, jeep, WHEELBASE, 0.0, 1.0, false);
            WinchRule.pull(car.winch, car, GAS, cable, 0.0, jeep.extras());
        }
        assertEquals(3.0, car.speed, EXACT);
    }

    /** The other end is 1 block beyond its range in each tick, so the cable takes in all it can. */
    @Test
    void aTowStillDragsACarWhoseEngineDeepWaterHasStopped() {
        CarState car = new CarState();
        car.standing = true;
        car.deepWater = true;
        VehicleHandling jeep = VehicleHandling.JEEP_START;
        WinchRule.Cable cable = new WinchRule.Cable(0.0, 25.0, 0.0, 4.49);
        for (int tick = 0; tick < 40; tick++) {
            WinchRule.tighten(car.winch);
            CarInput keys = WinchRule.dragKeys(car, GAS).withoutPedals();
            CarModel.step(car, keys, jeep, WHEELBASE, 0.0, 1.0, false);
            WinchRule.drag(car.winch, car, GAS, cable, 1.0, 0.0, jeep, 0.1);
            assertEquals(WinchRule.towSpeed(jeep), car.speed, EXACT, "in tick " + tick);
        }
    }

    @Test
    void withoutPedalsTheSteeringAndTheHandbrakeStay() {
        for (int side : new int[] {0, CarInput.LEFT, CarInput.RIGHT}) {
            CarInput left = CarInput.ofBits(side | CarInput.HANDBRAKE);
            CarInput all =
                    CarInput.ofBits(side | CarInput.HANDBRAKE | CarInput.GAS | CarInput.BRAKE);
            assertSame(left, all.withoutPedals());
        }
        assertSame(NONE, GAS.withoutPedals());
    }

    @Test
    void leavesSlowACarDownToALimitAndNoFurther() {
        CarState car = new CarState();
        car.speed = 20.0;
        CarModel.slowDown(car, 6.0, 4.0);
        assertEquals(19.7, car.speed, EXACT);
        car.speed = 4.1;
        CarModel.slowDown(car, 6.0, 4.0);
        assertEquals(4.0, car.speed, EXACT);
        car.speed = 3.0;
        CarModel.slowDown(car, 6.0, 4.0);
        assertEquals(3.0, car.speed, 0.0);
    }

    /** A drift that ends in a dead stop turns the heading by the whole slide of 38 degrees. */
    @Test
    void theViewOfTheRidersTurnsByAtMostTheSharpestCurveInATick() {
        double owed = 38.0;
        int ticks = 0;
        while (owed != 0.0) {
            double turn = CarModel.riderTurn(owed, VehicleHandling.JEEP_START, WHEELBASE);
            assertTrue(turn > 0.0 && turn < 5.74, "a turn of " + turn);
            owed -= turn;
            ticks++;
        }
        assertEquals(7, ticks);
        // The curves of normal driving come through at once.
        assertEquals(-5.7, CarModel.riderTurn(-5.7, VehicleHandling.JEEP_START, WHEELBASE), 0.0);
        assertEquals(3.0, CarModel.riderTurn(3.0, VehicleHandling.TRUCK_START, 6.41), 0.0);
    }

    /** A changed client claimed 154 blocks per second. */
    @Test
    void aClaimedSpeedCountsUpToTheMostThatTheCarCanDrive() {
        VehicleHandling jeep = VehicleHandling.JEEP_START;
        assertEquals(35.0, CarModel.possibleSpeed(154.0, jeep), EXACT);
        assertEquals(-28.0 / 3.0, CarModel.possibleSpeed(-154.0, jeep), EXACT);
        assertEquals(20.0, CarModel.possibleSpeed(20.0, jeep), 0.0);
        assertEquals(25.0, CarModel.possibleSpeed(154.0, VehicleHandling.TRUCK_START), EXACT);
    }

    /** The driver changes while the Jeep falls over the side of a ramp, with 12 degrees of roll. */
    @Test
    void aFallOverASideStaysOneForANewDriver() {
        CarState car = new CarState();
        CarModel.flyOn(car, -20.0, 12.0, true);
        assertEquals(CarModel.AIR | CarModel.SIDE_FALL, CarModel.bits(car, NONE));

        // He has held the gas since before he took the wheel, so it does not lower the nose.
        fly(car, GAS, 2);
        assertEquals(-22.52, car.airPitch, EXACT);
        fly(car, NONE, 1);
        fly(car, GAS, 1);
        assertEquals(-27.24, car.airPitch, EXACT, "he has pressed it anew");

        car.touched = true;
        fly(car, GAS, 40);
        assertEquals(0.0, car.airPitch, 0.0, "once a wheel stands, the rest comes down level");
        assertEquals(0.0, car.airRoll, 0.0);
    }

    @Test
    void aJumpStaysAJumpForANewDriver() {
        CarState car = new CarState();
        CarModel.flyOn(car, -20.0, 12.0, false);
        assertEquals(CarModel.AIR, CarModel.bits(car, NONE));
        fly(car, GAS, 1);
        assertEquals(-23.46, car.airPitch, EXACT);
        car.touched = true;
        fly(car, GAS, 40);
        assertEquals(-23.46, car.airPitch, EXACT, "the landing is judged by this tilt");
    }

    private static CarState flying(double pitch, double roll) {
        CarState car = new CarState();
        CarModel.follow(car, 10.0, pitch, roll);
        car.standing = false;
        CarModel.unheld(car, true);
        return car;
    }

    /** A car that has just gone over the side of a ramp, with some keys held on it. */
    private static CarState overASide(double pitch, double roll, CarInput held) {
        CarState car = new CarState();
        drive(car, held);
        car.overSide = true;
        CarModel.follow(car, 2.0, pitch, roll);
        CarModel.unheld(car, true);
        return car;
    }

    /** A car whose ground has risen by so much in the last tick. */
    private static CarState climbing(double speed, double climb) {
        CarState car = new CarState();
        car.speed = speed;
        CarModel.follow(car, 10.0, 0.0, 0.0);
        CarModel.follow(car, 10.0 + climb, 0.0, 0.0);
        return car;
    }

    private static void fly(CarState car, CarInput input, int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            car.standing = false;
            drive(car, input);
        }
    }

    private static void drive(CarState car, CarInput input) {
        CarModel.step(car, input, VehicleHandling.JEEP_START, WHEELBASE, 1.0, 1.0, false);
    }
}
