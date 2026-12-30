package net.dumbcode.projectnublar.entity.vehicle.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The limits that the server holds against a changed client. */
class MoveGuardTest {
    private static final double TOLERANCE = 1.0E-6;
    private static final double LAUNCH = 0.7;
    private static final double JEEP_WHEELBASE = 3.37;
    private static final double TRUCK_WHEELBASE = 6.41;
    private static final CarInput GAS = CarInput.ofBits(CarInput.GAS);

    @Test
    void theGuardSpeedOfTheJeepIsThirtyEightPointFive() {
        assertEquals(38.5, MoveGuard.guardSpeed(VehicleHandling.JEEP_START), TOLERANCE);
        assertEquals(1.925, MoveGuard.wayPerTick(VehicleHandling.JEEP_START), TOLERANCE);
        assertEquals(27.5, MoveGuard.guardSpeed(VehicleHandling.TRUCK_START), TOLERANCE);
    }

    @Test
    void aGroundFactorAboveOneRaisesTheGuardSpeed() {
        assertEquals(46.2, MoveGuard.guardSpeed(jeep(28.0, 1.2)), TOLERANCE);
    }

    @Test
    void theGuardSpeedNeverPassesFortyEightPointFour() {
        assertEquals(48.4, MoveGuard.guardSpeed(jeep(44.0, 1.5)), TOLERANCE);
    }

    /** At the start values both are far slower than a road. The boost of 25 percent counts. */
    @Test
    void deepWaterAndTheCableHaveAGuardSpeedOfTheirOwn() {
        VehicleHandling jeep = VehicleHandling.JEEP_START;
        assertEquals(5.9125, MoveGuard.guardSpeedInDeepWater(jeep), TOLERANCE);
        assertEquals(3.3, MoveGuard.guardSpeedOfACable(jeep.extras().winchSpeed()), TOLERANCE);

        VehicleHandling slowOnTheRoad = jeep(5.0, 1.0, 20.0, 10.0);
        assertEquals(6.875, MoveGuard.guardSpeed(slowOnTheRoad), TOLERANCE);
        assertEquals(27.5, MoveGuard.guardSpeedInDeepWater(slowOnTheRoad), TOLERANCE);
        assertEquals(
                11.0, MoveGuard.guardSpeedOfACable(slowOnTheRoad.extras().winchSpeed()), TOLERANCE);
    }

    /** The server's own car goes on with the speed that it had in the water or on the cable. */
    /** The limit comes from the Jeep that drags, not from the truck, which has no winch. */
    @Test
    void aDraggedTruckMayBeAsFastAsTheTowSpeedOfItsJeep() {
        assertEquals(1.1 * 8.4, MoveGuard.guardSpeedOnTheTow(VehicleHandling.JEEP_START), 1.0E-9);
        assertEquals(
                0.0,
                MoveGuard.guardSpeedOfACable(VehicleHandling.TRUCK_START.extras().winchSpeed()));
    }

    @Test
    void aTruckWithNoPullerHasNoCableAllowance() {
        double own = VehicleHandling.TRUCK_START.extras().winchSpeed();
        assertEquals(0.0, MoveGuard.cableWayPerTick(own));
    }

    /** 12.6 blocks per second. That of the winch, 4.5, would set an honest drag at 8.4 back. */
    @Test
    void theTowAllowanceIsOneAndAHalfTimesTheTowSpeedAndNotTheWinchSpeed() {
        double tow = WinchRule.towSpeed(VehicleHandling.JEEP_START);
        assertEquals(12.6 / 20.0, MoveGuard.cableWayPerTick(tow), 1.0E-9);
        double winch = VehicleHandling.JEEP_START.extras().winchSpeed();
        assertEquals(4.5 / 20.0, MoveGuard.cableWayPerTick(winch), 1.0E-9);
    }

    @Test
    void aTakenOverCarKeepsTheSpeedOfFastWaterAndOfAFastCable() {
        VehicleHandling inWater = jeep(5.0, 1.0, 20.0, 2.0);
        assertEquals(25.0, CarModel.possibleSpeed(154.0, inWater), TOLERANCE);
        assertEquals(-20.0 / 3.0, CarModel.possibleSpeed(-154.0, inWater), TOLERANCE);
        assertEquals(10.0, CarModel.possibleSpeed(154.0, jeep(5.0, 1.0, 4.3, 10.0)), TOLERANCE);
    }

    /** The bottom of the water is four times as fast as a road. The car starts from rest. */
    @Test
    void aCarInFastDeepWaterStaysBelowTheGuardSpeedThere() {
        VehicleHandling jeep = jeep(5.0, 1.0, 20.0, 2.0);
        CarState car = new CarState();
        car.standing = true;
        car.deepWater = true;
        double fastest = 0.0;
        for (int tick = 0; tick < 200; tick++) {
            CarModel.step(car, GAS, jeep, JEEP_WHEELBASE, 20.0 / 5.0, 1.0, false);
            fastest = Math.max(fastest, CarModel.wantedForward(car) * 20.0);
        }
        assertTrue(fastest > 19.0, "it drove only " + fastest);
        assertTrue(fastest < MoveGuard.guardSpeedInDeepWater(jeep));
        assertTrue(fastest > MoveGuard.guardSpeed(jeep), "the guard of the road would refuse it");
    }

    /**
     * The server owner sets the top speed from 28 to 5 while a Jeep drives with its boost. With the
     * gas held it loses 0.4 per tick, and with no key 0.15.
     */
    @Test
    void afterALowerTopSpeedTheGuardSpeedFallsNoFasterThanTheCar() {
        VehicleHandling slow = jeep(5.0, 1.0);
        for (CarInput keys : new CarInput[] {GAS, CarInput.ofBits(0)}) {
            CarState car = new CarState();
            car.standing = true;
            car.speed = 35.0;
            double guard = MoveGuard.guardSpeed(VehicleHandling.JEEP_START);
            for (int tick = 0; tick < 215; tick++) {
                guard = MoveGuard.nextGuardSpeed(guard, 6.875, slow, true);
                CarModel.step(car, keys, slow, JEEP_WHEELBASE, 1.0, 1.0, false);
                double speed = CarModel.wantedForward(car) * 20.0;
                assertTrue(speed < guard, speed + " in tick " + tick + ", allowed " + guard);
            }
            assertEquals(6.875, guard, 0.0, "after eleven seconds the new limit holds");
        }
    }

    @Test
    void theGuardSpeedRisesAtOnceAndFallsOnlyOnTheGround() {
        VehicleHandling jeep = VehicleHandling.JEEP_START;
        assertEquals(38.5, MoveGuard.nextGuardSpeed(6.0, 38.5, jeep, true), 0.0);
        assertEquals(38.35, MoveGuard.nextGuardSpeed(38.5, 6.0, jeep, true), TOLERANCE);
        assertEquals(38.5, MoveGuard.nextGuardSpeed(38.5, 6.0, jeep, false), 0.0);
        assertEquals(6.0, MoveGuard.nextGuardSpeed(6.1, 6.0, jeep, true), 0.0);
    }

    /**
     * A boosted Jeep comes into water that stalls it. It rolls out for 35 ticks, on the bottom or
     * above it, and the guard is above it in each of them and is at 0 soon after.
     */
    @Test
    void theGuardSpeedOfAStalledCarFallsByTheWaterDrag() {
        VehicleHandling jeep = VehicleHandling.JEEP_START;
        for (boolean stands : new boolean[] {true, false}) {
            CarState car = new CarState();
            car.standing = stands;
            car.deepWater = true;
            car.speed = 35.0;
            double guard = MoveGuard.guardSpeed(jeep);
            for (int tick = 0; tick < 39; tick++) {
                guard = MoveGuard.nextGuardSpeedInAStall(guard, 0.0);
                CarModel.step(car, CarInput.ofBits(0), jeep, JEEP_WHEELBASE, 0.0, 1.0, false);
                double speed = CarModel.wantedForward(car) * 20.0;
                assertTrue(
                        speed < guard || speed == 0.0,
                        speed + " in tick " + tick + ", allowed " + guard);
            }
            assertEquals(0.0, car.speed, 0.0, "it stands");
            assertEquals(0.0, guard, 0.0, "nothing is left for a changed client");
        }
    }

    /** The news of the cable is there before the first pull, so the limit waits for nothing. */
    @Test
    void theGuardSpeedOfAStalledCarRisesAtOnceToThatOfItsCable() {
        double cable =
                MoveGuard.guardSpeedOfACable(VehicleHandling.JEEP_START.extras().winchSpeed());
        assertEquals(cable, MoveGuard.nextGuardSpeedInAStall(0.0, cable), 0.0);
        assertEquals(37.5, MoveGuard.nextGuardSpeedInAStall(38.5, cable), TOLERANCE);
    }

    /** The slide of 12 ticks over the longest way to a free side. */
    @Test
    void theLongestSlideOffAnEdgeStaysBelowItsGuardSpeed() {
        double speed = 0.05;
        double way = speed;
        while (way < EdgeSlide.MOST_WAY - 0.02) {
            speed += 0.04;
            way += speed;
        }
        assertTrue(20.0 * speed < MoveGuard.guardSpeedOffAnEdge(), "it slides at " + speed);
        assertTrue(20.0 * speed > MoveGuard.guardSpeedOffAnEdge() / 1.2, "the limit is too high");
    }

    /** The brake only takes speed away, so a weak one makes no car faster than its guard. */
    @Test
    void aCarThatBrakesOnIceStaysBelowTheGuardSpeed() {
        VehicleHandling jeep = VehicleHandling.JEEP_START;
        CarState car = new CarState();
        car.brakeGrip = 0.25;
        car.speed = 35.0;
        for (int tick = 0; tick < 100; tick++) {
            double before = car.speed;
            CarModel.step(car, CarInput.ofBits(CarInput.BRAKE), jeep, 3.37, 1.0, 0.25, false);
            assertTrue(car.speed < before, "in tick " + tick);
            assertTrue(CarModel.wantedForward(car) < MoveGuard.wayPerTick(jeep));
        }
    }

    /** At full speed on ice: into the slide, over to the other side, and out of it. */
    @Test
    void theTurnAllowanceHoldsTheSlideOnIce() {
        assertTurnOnIce(VehicleHandling.JEEP_START, JEEP_WHEELBASE);
        assertTurnOnIce(VehicleHandling.TRUCK_START, TRUCK_WHEELBASE);
    }

    private static void assertTurnOnIce(VehicleHandling handling, double wheelbase) {
        double most = MoveGuard.turnPerTick(handling, wheelbase);
        for (double share : new double[] {0.3, 1.0}) {
            CarState car = new CarState();
            car.brakeGrip = 0.25;
            car.speed = share * handling.engine().topSpeed();
            int[] keys = {CarInput.LEFT, CarInput.RIGHT, 0};
            double widest = 0.0;
            for (int tick = 0; tick < 60; tick++) {
                float before = car.yawDegrees();
                CarInput input = CarInput.ofBits(CarInput.GAS | keys[tick / 20]);
                CarModel.step(car, input, handling, wheelbase, 1.0, 0.25, false);
                double turn = Math.abs(car.yawDegrees() - before);
                assertTrue(turn < most, "it turns by " + turn + " in tick " + tick);
                widest = Math.max(widest, turn);
            }
            assertTrue(widest > 2.9, "there was no slide: " + widest);
        }
    }

    /** His game starts two or three ticks behind the place that the server has. */
    @Test
    void theStepBackOfANewDriverIsNoSpeedInReverse() {
        assertEquals(20.0, MoveGuard.firstSpeed(20.0, -20.0), 0.0);
        assertEquals(20.0, MoveGuard.firstSpeed(20.0, 0.0), 0.0);
        assertEquals(20.0, MoveGuard.firstSpeed(20.0, 6.0), 0.0);
        assertEquals(21.0, MoveGuard.firstSpeed(20.0, 21.0), 0.0);
        assertEquals(-8.0, MoveGuard.firstSpeed(-8.0, 8.0), 0.0);
        assertEquals(-9.0, MoveGuard.firstSpeed(-8.0, -9.0), 0.0);
    }

    @Test
    void theFirstMoveWithACarAtRestTellsItsSpeed() {
        assertEquals(38.5, MoveGuard.firstSpeed(0.0, 38.5), 0.0);
        assertEquals(-2.0, MoveGuard.firstSpeed(0.0, -2.0), 0.0);
    }

    /** The truck turns by at most 10.36 degrees in a tick. */
    @Test
    void theTurnOfSomeTicksIsLookedAtInAsManyParts() {
        assertEquals(1, MoveGuard.turnParts(0.0, 10.36));
        assertEquals(1, MoveGuard.turnParts(-10.36, 10.36));
        assertEquals(2, MoveGuard.turnParts(10.4, 10.36));
        assertEquals(9, MoveGuard.turnParts(-90.0, 10.36));
        assertEquals(10, MoveGuard.turnParts(103.6, 10.36));
        assertEquals(10, MoveGuard.turnParts(180.0, 10.36), "the owner of the world pays no turn");
    }

    /** The heading turns by at most 5.73 and 3.08 degrees, and a slide of 38 goes in 6 ticks. */
    @Test
    void theTurnOfOneTickIsTheSharpestCurveAndTheEndOfASlide() {
        assertEquals(
                13.27, MoveGuard.turnPerTick(VehicleHandling.JEEP_START, JEEP_WHEELBASE), 0.01);
        assertEquals(
                10.36, MoveGuard.turnPerTick(VehicleHandling.TRUCK_START, TRUCK_WHEELBASE), 0.01);
    }

    // ---- How high a car can be ----

    /** The most that it can be above the ground is 6.48, and a climbed ledge comes on top. */
    @Test
    void aJumpPeaksNearSixBlocksAndEndsBelowItsStart() {
        MoveGuard.Flight flight = jumpFrom(100.0);
        assertHighest(100.7, flight);
        flight.move(false);
        assertHighest(101.36, flight);

        double peak = 0.0;
        int movesAboveTheGround = 2;
        for (int move = 2; move < 200; move++) {
            flight.move(false);
            double highest = highest(flight);
            peak = Math.max(peak, highest);
            movesAboveTheGround += highest > 100.0 ? 1 : 0;
        }
        assertEquals(106.48, peak, 0.001);
        assertEquals(35, movesAboveTheGround);
    }

    @Test
    void theClimbOfALedgeComesOnTop() {
        MoveGuard.Flight flight = jumpFrom(0.0);
        assertTrue(flight.allows(1.7, 1.0));
        assertFalse(flight.allows(1.701, 1.0));
    }

    /** A client that sends one move in four ticks does not fly four times as long. */
    @Test
    void timeBringsACarDownAsMovesDo() {
        MoveGuard.Flight often = jumpFrom(0.0);
        MoveGuard.Flight seldom = jumpFrom(0.0);
        for (int tick = 1; tick <= 60; tick++) {
            often.tick(10, false);
            often.move(false);
            seldom.tick(10, false);
            if (tick % 4 == 0) {
                seldom.move(false);
            }
        }
        // 60 moves; 60 ticks less the 10 that are spare for late moves.
        assertHighest(-24.02, often);
        assertHighest(-13.02, seldom);
    }

    /** Ten ticks of silence are a bad connection, and take nothing from the flight. */
    @Test
    void theSpareTicksTakeNothingFromAFlight() {
        MoveGuard.Flight flight = new MoveGuard.Flight();
        flight.fallFrom(0.0);
        for (int tick = 0; tick < 10; tick++) {
            flight.tick(10, false);
        }
        assertHighest(0.0, flight);
        for (int tick = 0; tick < 4; tick++) {
            flight.tick(10, false);
        }
        assertHighest(-0.24, flight);
    }

    /** What the client of a car that was set back does: it falls from rest. */
    @Test
    void aCarThatFallsFromRestStaysUnderTheLimit() {
        MoveGuard.Flight flight = new MoveGuard.Flight();
        flight.fallFrom(50.0);
        assertTrue(flight.fallsFromRest() && flight.isInTheAir());
        double height = 50.0;
        double speed = 0.0;
        for (int move = 0; move < 60; move++) {
            speed = Math.max(-1.0, speed - 0.04);
            height += speed;
            assertTrue(flight.allows(height, 0.0), "move " + move);
            flight.move(false);
        }
        assertFalse(flight.allows(height + 0.1, 0.0), "the limit hangs in the air");
        flight.stand(height, LAUNCH);
        assertFalse(flight.fallsFromRest() || flight.isInTheAir());
    }

    /**
     * The car hangs at 20 for two seconds, because its client waits for a chunk, and is set back.
     * Then it does the same again. Nobody else lets the car of the owner of the world fall.
     */
    @Test
    void onlyTheOwnerOfTheWorldFallsAnewAfterEachRefusedMove() {
        for (boolean ownsTheWorld : new boolean[] {true, false}) {
            MoveGuard.Flight flight = jumpFrom(20.0);
            for (int time = 1; time <= 2; time++) {
                for (int move = 0; move < 40; move++) {
                    flight.move(false);
                }
                assertFalse(flight.allows(20.0, 0.0), "it hangs in the air");
                flight.setBack(20.0, ownsTheWorld);
                assertEquals(time == 1 || ownsTheWorld, flight.allows(19.96, 0.0));
            }
        }
    }

    /**
     * The new driver's client begins a fall from rest, and its first move needs 10 ticks more. In
     * the same flight that helps once only: else two friends who change seats could glide.
     */
    @Test
    void aNewDriverInTheAirFallsFromRestOnceInAFlight() {
        MoveGuard.Flight flight = jumpFrom(0.0);
        for (int move = 0; move < 25; move++) {
            flight.move(false);
        }
        assertTrue(flight.changeDriver(3.0, 10));
        assertTrue(flight.isInTheAir());
        for (int tick = 0; tick < 20; tick++) {
            flight.tick(10, false);
        }
        assertHighest(3.0, flight);
        for (int move = 0; move < 12; move++) {
            flight.move(false);
        }
        assertHighest(1.2, flight);
        assertFalse(flight.changeDriver(1.2, 10), "a second fall from rest");
        assertHighest(1.2, flight);
        flight.stand(0.0, LAUNCH);
        assertTrue(flight.changeDriver(0.0, 10));
    }

    /** After a refusal in the air the car falls, whoever sits down at the wheel. */
    @Test
    void aNewDriverDoesNotEndTheFallAfterARefusal() {
        MoveGuard.Flight flight = new MoveGuard.Flight();
        flight.fallFrom(5.0);
        for (int move = 0; move < 11; move++) {
            flight.move(false);
        }
        assertHighest(2.36, flight);
        assertFalse(flight.changeDriver(5.0, 10));
        assertHighest(2.36, flight);
        assertTrue(flight.fallsFromRest());
    }

    /** On the way up the jump itself allows more than a fall from rest. */
    @Test
    void aNewDriverOnTheWayUpKeepsTheJump() {
        MoveGuard.Flight flight = jumpFrom(0.0);
        for (int move = 0; move < 5; move++) {
            flight.move(false);
        }
        assertHighest(3.6, flight);
        assertTrue(flight.changeDriver(1.0, 10));
        assertHighest(3.6, flight);
        assertFalse(flight.changeDriver(1.0, 10), "a second change in one flight");
    }

    /** A car sinks by 0.1 per tick, and the water needs 9 ticks to stop its fall of 1. */
    @Test
    void inWaterTheLimitSinksAsSlowlyAsACar() {
        MoveGuard.Flight flight = new MoveGuard.Flight();
        flight.fallFrom(200.0);
        double height = 200.0;
        double speed = 0.0;
        for (int move = 0; move < 120; move++) {
            boolean inWater = move >= 40;
            speed = inWater ? Math.min(-0.1, speed + 0.1) : Math.max(-1.0, speed - 0.04);
            height += speed;
            assertTrue(flight.allows(height, 1.0), "move " + move);
            flight.move(inWater);
        }
        assertFalse(flight.allows(height + 1.2, 0.0), "the limit hangs in the water");
        assertEquals(-0.1, MoveGuard.fall(0.0, true), TOLERANCE);
        assertEquals(-0.1, MoveGuard.fall(-0.1, true), TOLERANCE);
        assertEquals(-0.9, MoveGuard.fall(-1.0, true), TOLERANCE);
        assertEquals(-0.04, MoveGuard.fall(0.0, false), TOLERANCE);
        assertEquals(-1.0, MoveGuard.fall(-1.0, false), TOLERANCE);
    }

    // ---- What the allowance gives ----

    /** From rest a Jeep gains about 0.045 block per tick in each tick, for 3 ticks. */
    @Test
    void aCarThatWasSetBackInTheAirHasTheWayOfAStartFromRest() {
        double jeep = MoveGuard.wayFromRest(VehicleHandling.JEEP_START);
        assertTrue(jeep > 0.14 && jeep < 0.3, "the way of a Jeep is " + jeep);
        double truck = MoveGuard.wayFromRest(VehicleHandling.TRUCK_START);
        assertTrue(truck > 0.1 && truck < 0.3, "the way of a truck is " + truck);
    }

    /** The client drives 20 ticks per second, also when the server does 10. */
    @Test
    void aSlowServerGivesTheWayOfMoreThanOneTick() {
        assertEquals(2.0, MoveGuard.ticksOfDriving(100.0, 50.0), TOLERANCE);
        assertEquals(1.0, MoveGuard.ticksOfDriving(8.0, 50.0), TOLERANCE);
        assertEquals(1.0, MoveGuard.ticksOfDriving(8.0, 0.0), TOLERANCE);
    }

    private static MoveGuard.Flight jumpFrom(double height) {
        MoveGuard.Flight flight = new MoveGuard.Flight();
        flight.stand(height, LAUNCH);
        return flight;
    }

    private static void assertHighest(double expected, MoveGuard.Flight flight) {
        assertEquals(expected, highest(flight), 0.001);
    }

    /** Looks for the highest place that the next move can reach with no climb. */
    private static double highest(MoveGuard.Flight flight) {
        double low = -500.0;
        double high = 500.0;
        while (high - low > 1.0E-5) {
            double middle = (low + high) / 2.0;
            if (flight.allows(middle, 0.0)) {
                low = middle;
            } else {
                high = middle;
            }
        }
        return low;
    }

    private static VehicleHandling jeep(double topSpeed, double roadSpeed) {
        return jeep(topSpeed, roadSpeed, 4.3, 2.0);
    }

    private static VehicleHandling jeep(
            double topSpeed, double roadSpeed, double deepWaterSpeed, double winchSpeed) {
        VehicleHandling start = VehicleHandling.JEEP_START;
        VehicleHandling.Extras extras = start.extras();
        VehicleHandling.Engine engine = start.engine();
        VehicleHandling.GroundTable ground = start.ground();
        return new VehicleHandling(
                new VehicleHandling.Engine(
                        topSpeed,
                        engine.secondsToTopSpeed(),
                        engine.engineTrim(),
                        engine.reverseShare(),
                        engine.braking(),
                        engine.hardBrakeShare(),
                        engine.coasting()),
                start.steering(),
                start.drift(),
                start.slipstream(),
                start.air(),
                new VehicleHandling.GroundTable(
                        new VehicleHandling.Surface(roadSpeed, 1.0),
                        ground.grass(),
                        ground.dirt(),
                        ground.sand(),
                        ground.mud(),
                        ground.ice(),
                        ground.wadeSpeedShare(),
                        deepWaterSpeed),
                start.hits(),
                new VehicleHandling.Extras(
                        extras.winchRange(),
                        winchSpeed,
                        extras.winchLiftSpeed(),
                        extras.cameraDistance()));
    }
}
