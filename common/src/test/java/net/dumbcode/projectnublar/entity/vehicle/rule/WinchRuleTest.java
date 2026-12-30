package net.dumbcode.projectnublar.entity.vehicle.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * A Jeep on its winch cable. It looks to the south (+z) and stands at the middle of the world, on
 * ground of height 0. The winch is 2.8 blocks ahead of it and 0.8 above the ground. A hole has a
 * wall 3 blocks ahead of the Jeep, so its nose stands 0.2 block before it.
 */
class WinchRuleTest {
    private static final VehicleHandling JEEP = VehicleHandling.JEEP_START;
    private static final CarSpace.Outline OUTLINE =
            CarSpace.Outline.of(5.89, 2.80, 2.80, ahead -> 1.75);
    private static final CarInput GAS = CarInput.ofBits(CarInput.GAS);
    private static final CarInput NO_KEY = CarInput.ofBits(0);
    private static final double NOSE = 2.8;
    private static final double REAR = -1.69;
    private static final double WINCH_UP = 0.8;
    private static final double WHEELBASE = 3.37;
    private static final double WALL = 3.0;
    private static final double EXACT = 1.0E-9;

    private final CarState car = new CarState();
    private final WinchRule.State winch = car.winch;
    private final CarSpace space = new CarSpace();
    private final CarSpace.Boxes boxes = new CarSpace.Boxes();
    private final CarSpace.Way way = new CarSpace.Way();

    private double x;
    private double y;
    private double z;
    private double hookX;
    private double hookY;
    private double hookZ;
    private double bank = Double.NaN;
    private boolean onlyAnimalsAhead;
    private boolean motor;
    private double range = Double.POSITIVE_INFINITY;

    // ---- The hook ----

    @Test
    void reachIsOkUpToTheRangeAndTooFarBeyond() {
        assertEquals(WinchRule.Reach.OK, WinchRule.reach(0.0, 24.0));
        assertEquals(WinchRule.Reach.OK, WinchRule.reach(24.0, 24.0));
        assertEquals(WinchRule.Reach.TOO_FAR, WinchRule.reach(24.01, 24.0));
        assertEquals(WinchRule.Reach.TOO_FAR, WinchRule.reach(0.0, 0.0), "no winch");
    }

    /** "Too far: 25 of 24 blocks", and never 24 of 24. */
    @Test
    void theShownBlocksRoundUp() {
        assertEquals(24, WinchRule.shownBlocks(24.0));
        assertEquals(25, WinchRule.shownBlocks(24.01));
        assertEquals(7, WinchRule.shownBlocks(6.1));
        assertEquals(0, WinchRule.shownBlocks(0.0));
    }

    /** Between the range and that length the hook still holds. */
    @Test
    void aCableThatIsFourBlocksTooLongComesLoose() {
        assertFalse(WinchRule.isTooLong(28.0, 24.0, true));
        assertTrue(WinchRule.isTooLong(28.01, 24.0, true));
    }

    /** The server owner has set the range to 0 while a hook held: there is no winch any more. */
    @Test
    void withARangeOfZeroEveryHookLetsGo() {
        assertTrue(WinchRule.isTooLong(3.0, 0.0, true));
        assertFalse(WinchRule.isTooLong(3.0, 1.0, true));
    }

    /** The cable steers the car, so nobody sees its front wheels turn. */
    @Test
    void aTightCableTakesTheSteeringFromTheDriverAndFromTheWheelsThatOthersSee() {
        CarInput held = CarInput.ofBits(CarInput.GAS | CarInput.LEFT);
        ground();
        hookX = Double.NaN;
        tick(held);
        assertEquals(CarModel.GAS | CarModel.STEER_LEFT, seen(held), "with no cable");

        hookAt(0.0, 0.5, 14.0);
        ticks(held, 10);
        assertEquals(CarModel.GAS, seen(held));

        // Faster than the cable: it is loose, and the driver steers again.
        car.speed = 10.0;
        tick(held);
        assertEquals(CarModel.GAS | CarModel.STEER_LEFT, seen(held));
    }

    /** Returns what others see of the gas and the steering. */
    private int seen(CarInput held) {
        int asked = CarModel.GAS | CarModel.STEER_LEFT | CarModel.STEER_RIGHT;
        return CarModel.bits(car, held) & asked;
    }

    /** The winch pulls with 3 blocks per second; a jump from a ramp is much faster. */
    @Test
    void aFastVehicleInTheAirDoesNotHangOnItsCable() {
        assertTrue(WinchRule.isAsSlowAsACable(-3.0, JEEP.extras()));
        assertTrue(WinchRule.isAsSlowAsACable(4.5, JEEP.extras()));
        assertFalse(WinchRule.isAsSlowAsACable(4.6, JEEP.extras()));
        assertFalse(WinchRule.isAsSlowAsACable(-8.0, JEEP.extras()));
    }

    // ---- The pull ----

    /** The car state carries the winch along: into a copy, and away when it is cleared. */
    @Test
    void aCopyOfACarHasEveryValueOfItsWinch() throws IllegalAccessException {
        int number = 1;
        for (var field : WinchRule.State.class.getDeclaredFields()) {
            field.setAccessible(true);
            if (field.getType() == double.class) {
                field.setDouble(car.winch, number);
            } else if (field.getType() == int.class) {
                field.setInt(car.winch, number);
            } else {
                field.setBoolean(car.winch, true);
            }
            number++;
        }
        CarState copy = new CarState();
        copy.copyFrom(car);
        for (var field : WinchRule.State.class.getDeclaredFields()) {
            field.setAccessible(true);
            assertEquals(field.get(car.winch), field.get(copy.winch), field.getName());
        }
        copy.clear();
        for (var field : WinchRule.State.class.getDeclaredFields()) {
            field.setAccessible(true);
            assertEquals(field.get(new WinchRule.State()), field.get(copy.winch), field.getName());
        }
    }

    /** Somebody takes the hook off just before the car has come to it. */
    @Test
    void aCableThatIsLostRightAtItsHookDoesNotStartTheEngine() {
        hookAt(0.0, 0.5, 7.0);
        ground();
        while (Math.hypot(hookY - WINCH_UP, hookZ - noseZ()) > 2.05 && z < 5.0) {
            tick(GAS);
        }
        hookX = Double.NaN;
        ticks(GAS, 40);
        assertEquals(0.0, car.speed, EXACT);
        assertTrue(noseZ() < 6.5, "it drove on to its hook: " + noseZ());
    }

    /** The hook is 20 degrees to the left. The nose goes 0.15 blocks per tick, straight to it. */
    @Test
    void thePullGoesTowardTheHookAtTheWinchSpeed() {
        hookAt(10.0 * Math.sin(Math.toRadians(20.0)), 0.5, NOSE + 10.0 * 0.9396926);
        ground();
        ticks(GAS, 10);
        for (int tick = 0; tick < 20; tick++) {
            double noseX = noseX();
            double noseZ = noseZ();
            double wayX = hookX - noseX;
            double wayZ = hookZ - noseZ;
            double length = Math.hypot(wayX, wayZ);
            tick(GAS);
            assertEquals(0.15 * wayX / length, noseX() - noseX, 1.5E-3);
            assertEquals(0.15 * wayZ / length, noseZ() - noseZ, 1.5E-3);
        }
        assertTrue(car.heading > 0.05, "the car turns to the left, to its hook: " + car.heading);
    }

    @Test
    void thePullStartsSoftlyAndEndsSoftlyAtTheHook() {
        hookAt(1.0, 0.5, 12.0);
        ground();
        double speed = 0.0;
        for (int tick = 0; tick < 200; tick++) {
            tick(GAS);
            assertEquals(speed, car.speed, 0.41, "speed in tick " + tick);
            speed = car.speed;
        }
        double left = Math.hypot(hookX - noseX(), hookZ - noseZ());
        assertEquals(0.0, car.speed, EXACT, "it stands, although the gas is held");
        assertTrue(left > 0.5 && left < 2.0, "it stands at its hook and not in it: " + left);
    }

    @Test
    void afterItHasComeToItsHookTheEngineWaitsForANewPress() {
        hookAt(0.0, 0.5, 7.0);
        ground();
        ticks(GAS, 100);
        double place = z;
        hookX = Double.NaN;
        ticks(GAS, 20);
        assertEquals(place, z, EXACT);
        tick(NO_KEY);
        ticks(GAS, 20);
        assertTrue(z > place + 1.0, "it drives again: " + (z - place));
    }

    @Test
    void whenTheHookIsGoneTheEngineIsThereAtOnce() {
        hookAt(0.0, 0.5, 15.0);
        ground();
        ticks(GAS, 20);
        double speed = car.speed;
        hookX = Double.NaN;
        tick(GAS);
        assertTrue(car.speed > speed, "speed " + speed + " and then " + car.speed);
    }

    @Test
    void thePullEndsTwoBlocksFromTheHookAndTheHookStays() {
        hookAt(0.0, 0.5, 12.0);
        ground();
        double left = hookZ - noseZ();
        while (left > WinchRule.SHORTEST) {
            tick(GAS);
            assertTrue(winch.isPulling(), "it pulls no more at " + left);
            left = hookZ - noseZ();
        }
        tick(GAS);
        assertFalse(winch.isPulling());
        assertTrue(winch.hasArrived());
        ticks(GAS, 60);
        assertEquals(0.0, car.speed, EXACT);
        left = hookZ - noseZ();
        assertTrue(left > 0.8 && left < WinchRule.SHORTEST, "it stands " + left + " before it");
    }

    @Test
    void theMotorPullsWithNoGas() {
        hookAt(0.0, 0.5, 15.0);
        ground();
        motor = true;
        ticks(NO_KEY, 40);
        assertTrue(z > 4.0, "it came only " + z);
        motor = false;
        ticks(NO_KEY, 40);
        assertEquals(0.0, car.speed, EXACT, "it stands when the motor is off");
    }

    @Test
    void theBrakeHoldsACarAgainstTheMotor() {
        hookAt(0.0, 0.5, 15.0);
        ground();
        motor = true;
        ticks(CarInput.ofBits(CarInput.BRAKE), 40);
        assertEquals(0.0, z, EXACT, "the foot brake");
        ticks(CarInput.ofBits(CarInput.HANDBRAKE), 40);
        assertEquals(0.0, z, EXACT, "the handbrake");
    }

    /** Its tail points at the hook. The nose turns first, and then the cable pulls as usual. */
    @Test
    void aCarWithItsHookStraightBehindTurnsAndDoesNotRollAway() {
        hookAt(0.0, 0.5, -14.0);
        ground();
        double rearZ = z + REAR;
        double length = wayToHook();
        tick(GAS);
        assertTrue(car.heading > 0.0, "it does not turn to the left: " + car.heading);
        assertTrue(winch.isTurning());
        assertEquals(rearZ, z + REAR * Math.cos(car.heading), EXACT, "the rear point rolls");
        for (int tick = 0; tick < 200; tick++) {
            assertTrue(wayToHook() <= length + EXACT, "in tick " + tick + " it rolls away");
            length = wayToHook();
            tick(GAS);
        }
        assertTrue(length < 10.0, "it is still " + length + " away");
        double aside = Math.atan2(hookX - noseX(), hookZ - noseZ()) - car.heading;
        assertTrue(Math.cos(aside) > 0.9, "it does not point at its hook: " + aside);
    }

    @Test
    void aCarTurnsToTheSideOnWhichItsHookBehindItIs() {
        hookAt(-5.0, 0.5, -14.0);
        ground();
        ticks(GAS, 10);
        assertTrue(car.heading < 0.0, "it turns to the left: " + car.heading);
        assertEquals(0.0, car.speed, EXACT);
    }

    @Test
    void aHookAtNinetyDegreesPullsAsBefore() {
        hookAt(12.0, 0.5, NOSE);
        ground();
        ticks(GAS, 10);
        assertFalse(winch.isTurning());
        assertTrue(car.speed > 0.0, "it does not roll ahead");
        assertTrue(car.heading > 0.0, "it does not turn to its hook");
    }

    /** It rolls in reverse at the end of 24 blocks. Along the cable it stops, across it goes on. */
    @Test
    void aStepAwayFromABlockHookAtTheEndOfTheCableIsCut() {
        range = 24.0;
        hookAt(0.0, WINCH_UP, NOSE + 23.0);
        ground();
        ticks(CarInput.ofBits(CarInput.BRAKE), 60);
        assertEquals(24.0, wayToHook(), 1.0E-6);
        assertEquals(0.0, car.speed, 0.05);

        car.clear();
        x = 0.0;
        z = 0.0;
        hookAt(24.0, WINCH_UP, NOSE);
        car.speed = 5.0;
        ticks(NO_KEY, 5);
        assertTrue(z > 1.0, "it is held across the cable too: " + z);
        assertTrue(wayToHook() <= 24.0 + 1.0E-6, "the cable is " + wayToHook() + " long");
        assertTrue(car.speed > 4.0, "it lost too much speed: " + car.speed);
    }

    // ---- The drag ----

    @Test
    void onAVehicleTheCableHoldsTheJeepFourBlocksLater() {
        assertEquals(24.0, WinchRule.heldAt(24.0, true));
        assertEquals(28.0, WinchRule.heldAt(24.0, false));
        assertFalse(WinchRule.isTooLong(28.5, 24.0, false), "at the end of its way it lets go");
        assertTrue(WinchRule.isTooLong(32.01, 24.0, false));
        assertTrue(WinchRule.isTooLong(1.0, 0.0, false), "no winch");
    }

    @Test
    void aTightCableToAVehicleSlowsTheJeepToTheTowSpeed() {
        assertEquals(8.4, WinchRule.towSpeed(JEEP), EXACT);
        car.speed = 28.0;
        WinchRule.slowThePuller(car, 13.0, 1.0, 0.0, JEEP);
        assertEquals(28.0, car.speed, EXACT, "with a loose cable");
        WinchRule.slowThePuller(car, 22.9, -1.0, 0.0, JEEP);
        assertEquals(28.0, car.speed, EXACT, "on its way back to the other one");
        WinchRule.slowThePuller(car, Double.NaN, 1.0, 0.0, JEEP);
        assertEquals(28.0, car.speed, EXACT, "with no hook");
        WinchRule.slowThePuller(car, 23.1, -1.0, 0.0, JEEP);
        assertEquals(8.4, car.speed, EXACT);
        car.speed = -14.0;
        WinchRule.slowThePuller(car, 23.1, 1.0, 0.0, JEEP);
        assertEquals(-8.4, car.speed, EXACT, "in reverse");
    }

    /** At its top speed it goes to the end of a slack cable, on full gas. */
    @Test
    void theJeepGetsSlowOverHalfASecondAndNotInOneTick() {
        car.speed = 28.0;
        double length = 5.0;
        int ticks = 0;
        while (length < 23.0) {
            double before = car.speed;
            car.speed = 28.0;
            WinchRule.slowThePuller(car, length, 1.0, 0.0, JEEP);
            assertTrue(before - car.speed < 2.8, "it loses " + (before - car.speed) + " at once");
            ticks += car.speed < 28.0 ? 1 : 0;
            length += car.speed * 0.05;
        }
        assertTrue(ticks >= 8 && ticks <= 13, "it gets slow in " + ticks + " ticks");
    }

    /** The other one drives ahead of it at 20 blocks per second, and the Jeep follows at 16. */
    @Test
    void aFasterVehicleAheadSlowsTheJeepBeforeTheCableIsTight() {
        double length = 15.0;
        double before = 16.0;
        int ticks = 0;
        while (before > 8.4) {
            car.speed = 16.0;
            WinchRule.slowThePuller(car, length, -1.0, 20.0, JEEP);
            assertTrue(before - car.speed < 2.1, "it loses " + (before - car.speed) + " at once");
            ticks += car.speed < 16.0 ? 1 : 0;
            before = car.speed;
            length += (20.0 - car.speed) * 0.05;
            assertTrue(length < 24.0, "it is still at " + before + " on a tight cable");
        }
        assertTrue(ticks >= 4, "it gets slow in " + ticks + " ticks");
    }

    /** Right before the end of the cable, behind one that is slower or faster than a tow. */
    @Test
    void aSlowerVehicleAheadDoesNotSlowTheJeep() {
        for (double other : new double[] {8.0, 14.0, 15.9}) {
            assertEquals(16.0, slowed(16.0, 16.0, 22.9, other), EXACT, "behind one at " + other);
        }
    }

    @Test
    void aJeepAsFastAsTheOtherIsNotSlowed() {
        assertEquals(14.0, slowed(14.0, 14.0, 22.9, 14.0), EXACT);
        // Ahead of the other one, which comes after it as fast.
        car.speed = 14.0;
        car.oldSpeed = 14.0;
        WinchRule.slowThePuller(car, 22.9, 1.0, -14.0, JEEP);
        assertEquals(14.0, car.speed, EXACT);
    }

    /** It falls from just above the speed of the other one to just below it, on full gas. */
    @Test
    void aJeepThatFallsBackALittleGetsSlowWithNoJump() {
        double other = 14.0;
        double length = 22.9;
        double before = slowed(14.1, 14.1, length, other);
        assertEquals(14.1, before, EXACT);
        double wanted = 13.9;
        int ticks = 0;
        while (before > 8.4) {
            double now = slowed(before, wanted, length, other);
            assertTrue(before - now < 2.0 + EXACT, "it loses " + (before - now) + " at once");
            before = now;
            wanted = now + 0.4;
            length += (other - now) * 0.05;
            assertTrue(length < 24.0, "it is still at " + now + " at the end of the cable");
            ticks++;
        }
        assertTrue(ticks >= 3, "it gets slow in " + ticks + " ticks");
    }

    /** At the end of the cable it has the tow speed at once, also on its way to the other one. */
    @Test
    void atTheEndOfTheCableTheLimitIsHard() {
        assertEquals(8.4, slowed(16.0, 16.0, 24.0, 14.0), EXACT);
        assertEquals(14.0, slowed(16.0, 16.0, 23.9, 14.0), EXACT, "in the last block before it");
    }

    /**
     * Returns the speed of a Jeep after one tick in which it follows the other one.
     *
     * @param before its speed one tick before
     * @param wanted its speed after its own step
     * @param other the speed of the one ahead
     */
    private double slowed(double before, double wanted, double length, double other) {
        car.oldSpeed = before;
        car.speed = wanted;
        WinchRule.slowThePuller(car, length, -1.0, other, JEEP);
        return car.speed;
    }

    /** The cable is tight at once, with a Jeep at the tow speed at its other end. */
    @Test
    void theDraggedVehicleGetsTheTowSpeedOverHalfASecond() {
        hookAt(0.0, 0.8, NOSE + 24.0);
        int ticks = 0;
        while (car.speed < 8.39) {
            hookZ += 8.4 * 0.05;
            double before = car.speed;
            dragTicks(NO_KEY, NOSE, 1);
            assertTrue(car.speed - before < 0.9, "it gains " + (car.speed - before) + " at once");
            assertTrue(++ticks < 20, "it never has the tow speed");
        }
        assertTrue(ticks >= 9, "it has the tow speed after " + ticks + " ticks");
    }

    @Test
    void aSlackCableMovesNothing() {
        hookAt(0.0, 0.8, NOSE + 24.0);
        dragTicks(NO_KEY, NOSE, 40);
        assertEquals(0.0, z, EXACT);
        assertEquals(0.0, car.speed, EXACT);
    }

    /** The one that drags drives ahead at the tow speed for 5 seconds. */
    @Test
    void aTightCableBringsTheVehicleAfterItsPullerNoseFirst() {
        hookAt(0.0, 0.8, NOSE + 24.0);
        for (int tick = 0; tick < 100; tick++) {
            hookZ += 8.4 * 0.05;
            dragTicks(NO_KEY, NOSE, 1);
            assertTrue(hookZ - noseZ() < 27.0, "the cable is " + (hookZ - noseZ()) + " long");
        }
        assertTrue(z > 39.0, "it came only " + z);
        assertEquals(0.0, x, 1.0E-6);
        assertTrue(car.wheelTravel > 39.0, "its wheels rolled only " + car.wheelTravel);
    }

    @Test
    void hookedAtTheTailItComesTailFirst() {
        hookAt(0.0, 0.8, -NOSE - 24.0);
        for (int tick = 0; tick < 100; tick++) {
            hookZ -= 8.4 * 0.05;
            dragTicks(NO_KEY, -NOSE, 1);
        }
        assertTrue(z < -39.0, "it came only " + z);
        assertEquals(0.0, car.heading, 1.0E-6, "it turned round");
        assertTrue(car.speed < 0.0, "it does not run backward: " + car.speed);
    }

    /** The one that drags drives off to the side, for each of the two ends. */
    @Test
    void theDraggedVehicleTurnsIntoTheLineOfTheCable() {
        for (double end : new double[] {NOSE, -NOSE}) {
            car.clear();
            x = 0.0;
            z = 0.0;
            hookAt(24.0, 0.8, end);
            for (int tick = 0; tick < 100; tick++) {
                hookX += 8.4 * 0.05;
                double before = car.heading;
                dragTicks(NO_KEY, end, 1);
                double turn = Math.toDegrees(Math.abs(car.heading - before));
                double most = JEEP.largestHeadingTurnDegrees(WHEELBASE);
                assertTrue(turn <= most + EXACT, "it turns by " + turn + " degrees in a tick");
            }
            double wanted = end > 0.0 ? Math.PI / 2.0 : -Math.PI / 2.0;
            assertEquals(wanted, car.heading, 0.1, "hooked at " + end);
            assertTrue(x > 30.0, "it came only " + x);
        }
    }

    /** With each brake, and with the gas away from the cable, it gets nowhere. */
    @Test
    void theBrakeOfTheDraggedVehicleHoldsIt() {
        for (double end : new double[] {NOSE, -NOSE}) {
            for (int key : new int[] {CarInput.BRAKE, CarInput.HANDBRAKE}) {
                car.clear();
                z = 0.0;
                hookAt(0.0, 0.8, end + Math.signum(end) * 27.0);
                dragTicks(CarInput.ofBits(key), end, 60);
                assertEquals(0.0, z, EXACT, "key " + key + " hooked at " + end);
            }
        }
        // The one that drags is behind it: at its nose it has just driven past that one.
        for (double end : new double[] {NOSE, -NOSE}) {
            for (double speed : new double[] {0.0, 15.0}) {
                car.clear();
                z = 0.0;
                hookAt(0.0, 0.8, end - 23.0);
                car.speed = speed;
                dragTicks(speed == 0.0 ? GAS : NO_KEY, end, 60);
                String how = " hooked at " + end + " from " + speed;
                assertEquals(1.0, z, 1.0E-6, "the way to the end of its cable," + how);
                assertEquals(0.0, car.speed, EXACT, "the speed there," + how);
            }
        }
    }

    /** At a speed of 1.0E-13 it would never be at rest, and be moved in every tick. */
    @Test
    void afterADragTheVehicleComesToRest() {
        for (double beyond = 1.0E-4; beyond < 0.5; beyond *= 1.7) {
            car.clear();
            x = 0.0;
            z = 1234.5;
            hookAt(0.0, 0.8, z + NOSE + 24.0 + beyond);
            dragTicks(NO_KEY, NOSE, 100);
            assertTrue(CarModel.isAtRest(car), beyond + ": it still rolls at " + car.speed);
        }
    }

    /**
     * The one that drags stands, so the cable is as short as its range at some height or on the
     * edge. The dragged car hangs still there: it does not fall and rise for ever.
     */
    @Test
    void aCarOnACableThatGoesNoFartherHangsStill() {
        ground();
        bank(3.0);
        for (double end : new double[] {NOSE, -NOSE}) {
            for (double beyond = 0.05; beyond < 1.5; beyond += 0.05) {
                car.clear();
                car.heading = end > 0.0 ? 0.0 : Math.PI;
                x = 0.0;
                y = 0.0;
                z = 0.0;
                hookAt(0.0, 3.0 + WINCH_UP, NOSE + 24.0 + beyond);
                dragTicksAtTheBank(NO_KEY, end, 300);
                double height = y;
                double pitch = car.airPitch;
                String where = " beyond by " + beyond + " hooked at " + end;
                for (int tick = 0; tick < 100; tick++) {
                    dragTicksAtTheBank(NO_KEY, end, 1);
                    assertEquals(height, y, EXACT, "its height," + where);
                    assertEquals(pitch, car.airPitch, EXACT, "its pitch," + where);
                }
            }
        }
    }

    /** Somebody takes the hook off its tail while it hangs. Its tail comes down, not its nose. */
    @Test
    void theRaisedEndIsUpUntilTheCarHasLanded() {
        ground();
        bank(6.0);
        car.heading = Math.PI;
        hookAt(0.0, 6.0 + WINCH_UP, NOSE + 27.0);
        dragTicksAtTheBank(NO_KEY, -NOSE, 60);
        assertTrue(y > 1.5 && car.airPitch < -20.0, "it does not hang: " + car.airPitch);
        double before = car.airPitch;
        for (int tick = 0; tick < 40 && winch.isLifted(); tick++) {
            car.standing = false;
            WinchRule.pulls(winch, false, Double.NaN, false);
            CarModel.step(car, NO_KEY, JEEP, WHEELBASE, 1.0, 1.0, false);
            go(heldStep(-NOSE, car.heading), false, false);
            assertTrue(
                    car.airPitch <= 0.0 && car.airPitch >= before - EXACT,
                    "its pitch goes from " + before + " to " + car.airPitch);
            before = car.airPitch;
        }
        assertFalse(winch.isLifted(), "it still hangs");
        assertEquals(0.0, y, 1.0E-6);
    }

    /**
     * The one that drags is on the bank already. It waits at the end of its cable, and drives on.
     */
    @Test
    void aDraggedCarComesOverABankOfThreeWithItsHookedEndUp() {
        ground();
        bank(3.0);
        for (double end : new double[] {NOSE, -NOSE}) {
            double side = Math.signum(end);
            car.clear();
            car.heading = end > 0.0 ? 0.0 : Math.PI;
            x = 0.0;
            y = 0.0;
            z = 0.0;
            hookAt(0.0, 3.0 + WINCH_UP, NOSE + 20.0);
            double raised = 0.0;
            double lowered = 0.0;
            for (int tick = 0; tick < 180; tick++) {
                hookZ = Math.min(hookZ + 8.4 * 0.05, z + NOSE + 28.0);
                dragTicksAtTheBank(NO_KEY, end, 1);
                raised = Math.max(raised, side * car.airPitch);
                lowered = Math.min(lowered, side * car.airPitch);
                assertTrue(y <= 3.0 + 1.0E-6, "it is " + y + " up");
            }
            assertEquals(3.0, y, 1.0E-6, "hooked at " + end);
            assertTrue(z > 10.0, "it came only to " + z);
            assertTrue(raised > 20.0, "its hooked end was up by " + raised + " degrees");
            assertTrue(lowered > -1.0, "its hooked end was down by " + lowered + " degrees");
        }
    }

    /**
     * The hook is a little off the line of the nose. Held at the end, it must not swing round it.
     */
    @Test
    void aCarThatOnlyPullsAtItsCableComesToRest() {
        for (double off : new double[] {2.0, 10.0, 45.0}) {
            for (int steer : new int[] {0, CarInput.LEFT}) {
                car.clear();
                x = 0.0;
                z = 0.0;
                range = 24.0;
                double angle = Math.toRadians(off);
                hookAt(24.0 * Math.sin(angle), WINCH_UP, NOSE + 24.0 * Math.cos(angle));
                ground();
                ticks(CarInput.ofBits(CarInput.BRAKE | steer), 200);
                assertEquals(0.0, car.speed, EXACT, off + " degrees off");
                assertEquals(0.0, Math.hypot(x, z), 1.0E-3, off + " degrees off");
                assertEquals(0.0, car.heading, EXACT, off + " degrees off");
            }
        }
    }

    /** It passes the hook at 20 blocks per second. The cable only ever takes speed away. */
    @Test
    void aCarThatRollsPastItsHookIsStoppedWithNoSlide() {
        range = 24.0;
        hookAt(5.0, WINCH_UP, NOSE - 15.0);
        ground();
        car.speed = 20.0;
        double before = car.speed;
        for (int tick = 0; tick < 100; tick++) {
            tick(NO_KEY);
            assertTrue(car.speed <= before + EXACT, "it gets faster in tick " + tick);
            assertEquals(0.0, car.skid, EXACT, "it slides in tick " + tick);
            assertTrue(wayToHook() <= 24.0 + 1.0E-6, "the cable is " + wayToHook() + " long");
            before = car.speed;
        }
        assertEquals(0.0, car.speed, EXACT);
    }

    /** It gets no farther, and it can come back. */
    @Test
    void aCarBeyondTheEndOfItsCableGetsNoFarther() {
        assertEquals(0.0, WinchRule.beyondTheEnd(26.0, 25.9, 0.0, 24.0), EXACT);
        assertEquals(0.1, WinchRule.beyondTheEnd(26.0, 26.1, 0.0, 24.0), EXACT);
        assertEquals(0.0, WinchRule.beyondTheEnd(23.0, 24.0, 0.0, 24.0), EXACT);
        assertEquals(0.5, WinchRule.beyondTheEnd(5.0, 5.5, -13.0, 13.0), EXACT, "straight below");
    }

    /** On a slope the box of the raised end reaches beyond the body. */
    @Test
    void aPlaceBeyondTheHookedEndCounts() {
        assertTrue(WinchRule.isAtEnd(NOSE + 0.72, NOSE));
        assertTrue(WinchRule.isAtEnd(NOSE - 0.5, NOSE));
        assertFalse(WinchRule.isAtEnd(NOSE - 0.6, NOSE));
        assertTrue(WinchRule.isAtEnd(-NOSE - 0.72, -NOSE));
        assertTrue(WinchRule.isAtEnd(-NOSE + 0.5, -NOSE));
        assertFalse(WinchRule.isAtEnd(-NOSE + 0.6, -NOSE));
        assertFalse(WinchRule.isAtEnd(NOSE, -NOSE), "the other end");
    }

    @Test
    void noPullWithoutGas() {
        hookAt(3.0, 0.5, 12.0);
        ground();
        ticks(NO_KEY, 20);
        assertEquals(0.0, x, EXACT);
        assertEquals(0.0, z, EXACT);
        assertEquals(0.0, car.heading, EXACT);
        assertFalse(winch.isPulling());
    }

    @Test
    void theBrakeHoldsACarOnItsCable() {
        hookAt(0.0, 0.5, 15.0);
        ground();
        ticks(CarInput.ofBits(CarInput.GAS | CarInput.BRAKE), 40);
        assertEquals(0.0, z, EXACT, "it neither goes to the hook nor into reverse");
    }

    /** The hook is straight ahead, and the driver turns the wheel to the left. */
    @Test
    void aTightCableSteersTheCarAndNotTheDriver() {
        hookAt(0.0, 0.5, 15.0);
        ground();
        ticks(CarInput.ofBits(CarInput.GAS | CarInput.LEFT), 60);
        assertTrue(z > 4.0, "way " + z);
        assertEquals(0.0, x, 0.02);
        assertEquals(0.0, car.heading, 0.01);
    }

    /** At 12 blocks per second the cable is loose: the driver steers and the car rolls out. */
    @Test
    void aCarThatIsFasterThanItsCableRollsOutAndSteers() {
        hookAt(0.0, 0.5, 60.0);
        ground();
        car.speed = 12.0;
        ticks(CarInput.ofBits(CarInput.GAS | CarInput.LEFT), 10);
        assertEquals(10.5, car.speed, EXACT, "it loses 3 blocks per second in a second");
        assertTrue(car.heading > 0.3, "heading " + car.heading);
        double turned = car.heading;
        ticks(GAS, 100);
        assertEquals(3.0, Math.hypot(car.speed, sideways()), 0.05);
        assertTrue(car.heading < turned, "the tight cable turns it back to the hook");
    }

    /** A hook at the side: another vehicle has gone round the Jeep with it. */
    @Test
    void aCarTurnsRoundToAHookBesideIt() {
        hookAt(9.0, 0.5, 3.0);
        ground();
        ticks(GAS, 60);
        double left = Math.hypot(hookX - noseX(), hookZ - noseZ());
        assertTrue(car.heading > 0.8, "heading " + car.heading);
        assertTrue(left < 5.0, "the hook is still " + left + " blocks away");
    }

    // ---- The lift ----

    /** The post stands on the bank, 4 blocks behind the edge of a hole that is 2 blocks deep. */
    @Test
    void aBlockedPullRisesWhenTheHookIsHigher() {
        hookAt(0.0, 3.5, 9.0);
        ground();
        bank(2.0);
        ticks(GAS, 20);
        assertTrue(winch.isLifted());
        assertTrue(y > 0.5 && y < 1.0, "one block per second: " + y);
        ticks(GAS, 50);
        assertFalse(winch.isLifted(), "the front wheels are on the bank");
        assertEquals(2.0, y, 1.0E-6);
        assertTrue(car.standing);
        ticks(GAS, 40);
        assertTrue(z > 3.0, "it is on its way onto the bank: " + z);
    }

    /** A glancing hit gives a car a slide to the side, and a cable must not keep that going. */
    @Test
    void aJeepThatComesToTheBankAtASlantIsLiftedAndDoesNotCreepAlongIt() {
        for (int degrees = -39; degrees <= 39; degrees += 3) {
            car.clear();
            car.faceYaw(degrees);
            x = 0.0;
            y = 0.0;
            z = -0.1 - Math.abs(Math.sin(Math.toRadians(degrees)));
            space.clear();
            hookAt(0.0, 2.0, 12.0);
            ground();
            bank(1.5);
            for (int tick = 0; tick < 160; tick++) {
                tick(GAS);
                assertTrue(Math.abs(x) < 2.0, "at " + degrees + " it creeps to x = " + x);
            }
            assertEquals(1.5, y, 1.0E-6, "at " + degrees + " degrees");
        }
    }

    /** When the car has risen 1.2 blocks, the hook is lower than its winch. */
    @Test
    void aLowTreeTrunkLiftsACarOverATwoBlockBankToo() {
        hookAt(0.0, 2.0, 12.0);
        ground();
        bank(2.0);
        ticks(GAS, 120);
        assertEquals(2.0, y, 1.0E-6);
        assertTrue(z > 3.0, "way " + z);
    }

    /** The hook of a parked truck in a hole of its own is lower than the winch. */
    @Test
    void aLowHookLiftsACarOverABankOfTwoBlocks() {
        hookAt(0.0, 0.5, 12.0);
        ground();
        bank(2.0);
        ticks(GAS, 120);
        assertEquals(2.0, y, 1.0E-6);
    }

    @Test
    void aBlockedPullAtAThreeBlockBankWithALowHookDoesNotRise() {
        hookAt(0.0, 0.5, 12.0);
        ground();
        bank(3.0);
        ticks(GAS, 60);
        assertEquals(0.0, y, EXACT);
        assertFalse(winch.isLifted());
        assertEquals(WALL - NOSE, z, 1.0E-6, "the nose is at the bank");
    }

    @Test
    void theCableLiftsACarToTheHeightOfItsHook() {
        hookAt(0.0, 8.5, 9.0);
        ground();
        bank(7.0);
        ticks(GAS, 260);
        assertEquals(7.0, y, 1.0E-6);
        assertTrue(z > 1.0, "it gets over a bank of 7 blocks: " + z);
    }

    @Test
    void theCableLiftsACarByThreeBlocksToALowHook() {
        hookAt(0.0, 3.0, 9.0);
        ground();
        bank(3.0);
        ticks(GAS, 160);
        assertEquals(3.0, y, 1.0E-6);
        assertTrue(z > 1.0, "it gets over a bank of 3 blocks: " + z);
    }

    /** On the ground of the bank the hook is just as high as the wheels must come. */
    @Test
    void theLiftEndsWhenTheWheelsAreAsHighAsTheHook() {
        hookAt(0.0, 5.0, 9.0);
        ground();
        bank(5.0);
        for (int tick = 0; tick < 220; tick++) {
            tick(GAS);
            assertTrue(y <= 5.0 + EXACT, "it rises above its hook: " + y);
        }
        assertEquals(5.0, y, 1.0E-6);
        assertTrue(z > 1.0, "it gets over a bank of 5 blocks: " + z);
        assertFalse(winch.isLifted());
    }

    @Test
    void aHookBelowTheEdgeOfADeepBankLeavesTheCarHanging() {
        hookAt(0.0, 4.5, 9.0);
        ground();
        bank(5.0);
        ticks(GAS, 220);
        assertEquals(4.5, y, EXACT);
        assertTrue(winch.isLifted());
    }

    @Test
    void theLiftToALowHookEndsAtThreeBlocks() {
        hookAt(0.0, 2.0, 9.0);
        ground();
        bank(5.0);
        ticks(GAS, 200);
        assertEquals(3.0, y, EXACT);
        assertTrue(winch.isLifted());
    }

    @Test
    void aCarHangsAtAHigherBankAndFallsWhenTheDriverLetsGo() {
        hookAt(0.0, 2.5, 9.0);
        ground();
        bank(7.0);
        ticks(GAS, 200);
        assertEquals(3.0, y, EXACT);
        assertTrue(winch.isLifted());
        assertTrue(car.airTicks > 0, "for the others it is in the air");
        ticks(NO_KEY, 30);
        assertEquals(0.0, y, EXACT);
        assertFalse(winch.isLifted());
    }

    /** With each of the two brakes, for 5 seconds; after that the motor lifts it on. */
    @Test
    void theBrakeHoldsACarThatHangs() {
        hookAt(0.0, 8.5, 9.0);
        ground();
        bank(7.0);
        motor = true;
        ticks(NO_KEY, 100);
        double height = y;
        assertTrue(height > 2.0 && height < 6.0, "it hangs at " + height);
        ticks(CarInput.ofBits(CarInput.BRAKE), 100);
        assertEquals(height, y, 0.051, "the foot brake");
        ticks(CarInput.ofBits(CarInput.HANDBRAKE), 100);
        assertEquals(height, y, 0.051, "the handbrake");
        assertTrue(winch.isLifted());
        ticks(NO_KEY, 200);
        assertEquals(7.0, y, 1.0E-6);
    }

    /** No step of the lift changes the speed upward by more than a quarter of the lift speed. */
    @Test
    void theLiftHasNoJerk() {
        hookAt(0.0, 3.5, 9.0);
        ground();
        bank(2.0);
        double rise = 0.0;
        for (int tick = 0; tick < 38; tick++) {
            double before = y;
            tick(GAS);
            assertTrue(y - before >= 0.0 && y - before <= 0.05 + EXACT, "rise " + (y - before));
            assertTrue(y - before <= rise + 0.0125 + EXACT, "from " + rise + " to " + (y - before));
            rise = y - before;
        }
        assertTrue(y > 1.5, "height " + y);
    }

    /** The gas goes at 1.5 blocks and comes back in the fall. */
    @Test
    void theNoseComesDownWithTheCarAndTheCableCatchesItSoftly() {
        hookAt(0.0, 3.5, 9.0);
        ground();
        bank(2.0);
        while (y < 1.5) {
            tick(GAS);
        }
        for (int tick = 0; tick < 8; tick++) {
            tick(NO_KEY);
            assertTrue(winch.isLifted(), "its rear wheels are still in the hole");
            assertEquals(WinchRule.pitchDegrees(y, 3.37), car.airPitch, 1.0E-6);
        }
        assertTrue(car.verticalSpeed < -0.2, "it falls: " + car.verticalSpeed);
        double speed = car.verticalSpeed;
        for (int tick = 0; tick < 8; tick++) {
            tick(GAS);
            assertTrue(
                    car.verticalSpeed - speed <= 0.12, "a blow of " + (car.verticalSpeed - speed));
            speed = car.verticalSpeed;
        }
        assertTrue(speed > 0.0 && y > 0.1, "it rises again: " + speed + " at " + y);
    }

    /** The bank is 2 blocks high, and the trunk stands in the third row behind its edge. */
    @Test
    void aTrunkInTheThirdRowBringsTheCarOntoTheBank() {
        hookAt(0.0, 3.5, WALL + 2.5);
        ground();
        bank(2.0);
        space.addSolid(-0.5, 2.0, WALL + 2.0, 0.5, 7.0, WALL + 3.0);
        ticks(GAS, 120);
        assertEquals(2.0, y, 1.0E-6);
        assertTrue(z + 1.69 > WALL, "its front wheels are on the bank");
    }

    /** From the hole the cable took a log 5 blocks above the bank. */
    @Test
    void aCarThatIsOutDoesNotClimbTheTrunkToItsHook() {
        hookAt(0.0, 7.5, WALL + 5.5);
        ground();
        bank(2.0);
        space.addSolid(-0.5, 2.0, WALL + 5.0, 0.5, 9.0, WALL + 6.0);
        ticks(GAS, 240);
        assertEquals(2.0, y, 1.0E-6);
        assertFalse(winch.isLifted());
        assertTrue(noseZ() < WALL + 5.0, "it stands before the trunk: " + noseZ());
    }

    /** The trunk itself is in the way. The car hangs for as long as the gas is held. */
    @Test
    void aTrunkAtTheEdgeHoldsTheCarAndDoesNotDropIt() {
        hookAt(0.0, 2.5, WALL + 0.5);
        ground();
        bank(2.0);
        space.addSolid(-0.5, 2.0, WALL, 0.5, 7.0, WALL + 1.0);
        ticks(GAS, 80);
        for (int tick = 0; tick < 100; tick++) {
            assertEquals(3.0, y, 1.0E-6, "tick " + tick);
            tick(GAS);
        }
        ticks(NO_KEY, 30);
        assertEquals(0.0, y, EXACT);
        assertFalse(winch.isLifted());
    }

    /** Something as large as a bank is in the way, but it is alive. */
    @Test
    void anAnimalInTheWayDoesNotBeginALift() {
        hookAt(0.0, 3.5, 9.0);
        ground();
        bank(2.0);
        onlyAnimalsAhead = true;
        ticks(GAS, 60);
        assertEquals(0.0, y, EXACT);
        assertFalse(winch.isLifted());
    }

    /** A cow stands before the car that hangs already. */
    @Test
    void anAnimalInTheWayDoesNotLiftTheCarFurther() {
        hookAt(0.0, 3.5, 9.0);
        ground();
        bank(2.0);
        while (y < 1.0) {
            tick(GAS);
        }
        onlyAnimalsAhead = true;
        tick(GAS);
        double height = y;
        ticks(GAS, 40);
        assertEquals(height, y, 0.06);
        assertTrue(winch.isLifted(), "it waits on its cable");
    }

    /**
     * The nose comes down while the front wheels go onto the bank, and not in one blow after it.
     */
    @Test
    void theNoseGoesUpAndComesDownSlowly() {
        hookAt(0.0, 3.5, 12.0);
        ground();
        bank(2.0);
        double pitch = 0.0;
        double highest = 0.0;
        while (!winch.isLifted()) {
            tick(GAS);
        }
        for (int tick = 0; tick < 200 && winch.isLifted(); tick++) {
            pitch = car.airPitch;
            highest = Math.max(highest, pitch);
            tick(GAS);
            if (winch.isLifted()) {
                assertEquals(pitch, car.airPitch, 2.0 + EXACT, "in tick " + tick);
            }
        }
        assertFalse(winch.isLifted());
        assertTrue(highest > 30.0, "the nose goes up: " + highest);
        assertTrue(pitch < 2.5, "it is level when the cable has done its work: " + pitch);
        assertTrue(car.standing && car.airTicks == 0);
    }

    /** Behind a thin wall there is no bank: the car does not float on to its hook. */
    @Test
    void aCarThatIsOverAThinWallComesDownBehindIt() {
        hookAt(0.0, 3.5, 30.0);
        ground();
        space.addSolid(-9.0, 0.0, WALL, 9.0, 1.5, WALL + 0.25);
        for (int tick = 0; tick < 260 && z < WALL + 6.0; tick++) {
            tick(GAS);
        }
        assertTrue(z >= WALL + 6.0, "its tail is behind the wall: " + z);
        assertTrue(winch.isPulling(), "the hook is still far away");
        assertEquals(0.0, y, EXACT);
    }

    @Test
    void theNoseIsUpWhileTheRearWheelsStandInTheHole() {
        assertEquals(0.0, WinchRule.pitchDegrees(0.0, 3.37), EXACT);
        assertEquals(17.262, WinchRule.pitchDegrees(1.0, 3.37), 1.0E-3);
        assertEquals(0.5, WinchRule.middleBelowFront(17.262, 3.37), 1.0E-4);
        assertEquals(36.0, WinchRule.pitchDegrees(3.0, 3.37), EXACT);
        assertEquals(0.0, WinchRule.pitchDegrees(-0.2, 3.37), EXACT);
    }

    // ---- A Jeep that drives as VehicleDrive does it ----

    private void hookAt(double newX, double newY, double newZ) {
        hookX = newX;
        hookY = newY;
        hookZ = newZ;
    }

    private void ground() {
        space.addSolid(-90.0, -1.0, -90.0, 90.0, 0.0, 90.0);
    }

    private void bank(double height) {
        bank = height;
        space.addSolid(-90.0, 0.0, WALL, 90.0, height, 90.0);
    }

    /** Returns the speed with which the nose goes to the side, in blocks per second. */
    private double sideways() {
        double aside = Math.atan2(hookX - noseX(), hookZ - noseZ()) - car.heading;
        return 3.0 * Math.sin(aside);
    }

    private double noseX() {
        return x + NOSE * Math.sin(car.heading + car.slip);
    }

    private double noseZ() {
        return z + NOSE * Math.cos(car.heading + car.slip);
    }

    /** Where a car wants to go in one tick: the swing of its turn and the way of its rear point. */
    private record Step(double swingX, double swingZ, double rearX, double rearZ) {}

    /** Returns how far a step and a turn lead one end of the car beyond the end of its cable. */
    private double beyondTheEnd(double before, Step step, double yaw, double end) {
        double nextX = hookX - (x + step.swingX + step.rearX + end * Math.sin(yaw));
        double nextZ = hookZ - (z + step.swingZ + step.rearZ + end * Math.cos(yaw));
        double up = hookY - y - WINCH_UP;
        return WinchRule.beyondTheEnd(before, Math.hypot(nextX, nextZ), up, range);
    }

    /**
     * Returns the step after {@link CarModel#step}, cut at the end of the cable.
     *
     * @param end the end of the car on which the cable is
     * @param oldYaw the yaw before the step
     */
    private Step heldStep(double end, double oldYaw) {
        double wayX = hookX - (x + end * Math.sin(oldYaw));
        double wayZ = hookZ - (z + end * Math.cos(oldYaw));
        double before = Math.hypot(wayX, wayZ);
        double way = CarModel.wantedForward(car);
        double angle = car.heading - car.skid;
        double newYaw = car.heading + car.slip;
        Step step =
                new Step(
                        REAR * (Math.sin(oldYaw) - Math.sin(newYaw)),
                        REAR * (Math.cos(oldYaw) - Math.cos(newYaw)),
                        way * Math.sin(angle),
                        way * Math.cos(angle));
        double beyond = beyondTheEnd(before, step, newYaw, end);
        if (way == 0.0 || Double.isNaN(before) || beyond == 0.0) {
            return step;
        }
        double left = WinchRule.slowAtTheEnd(car, step.rearX, step.rearZ, wayX, wayZ, beyond);
        boolean stops = car.speed == 0.0;
        if (stops) {
            car.heading = car.oldHeading;
            newYaw = oldYaw;
        }
        step =
                new Step(
                        stops ? 0.0 : step.swingX,
                        stops ? 0.0 : step.swingZ,
                        left * step.rearX,
                        left * step.rearZ);
        double back = beyondTheEnd(before, step, newYaw, end);
        double nextX = hookX - (x + step.swingX + step.rearX + end * Math.sin(newYaw));
        double nextZ = hookZ - (z + step.swingZ + step.rearZ + end * Math.cos(newYaw));
        double next = Math.hypot(nextX, nextZ);
        return new Step(
                step.swingX,
                step.swingZ,
                step.rearX + nextX / next * back,
                step.rearZ + nextZ / next * back);
    }

    /** Runs a car on open ground that hangs with one end on the cable of another one. */
    private void dragTicks(CarInput held, double end, int ticks) {
        range = 24.0;
        for (int tick = 0; tick < ticks; tick++) {
            car.standing = true;
            double oldYaw = car.heading;
            dragStep(held, end);
            Step step = heldStep(end, oldYaw);
            x += step.swingX + step.rearX;
            z += step.swingZ + step.rearZ;
        }
    }

    /** Runs a car before a bank in the same way. */
    private void dragTicksAtTheBank(CarInput held, double end, int ticks) {
        range = 24.0;
        for (int tick = 0; tick < ticks; tick++) {
            double oldYaw = car.heading;
            dragStep(held, end);
            go(heldStep(end, oldYaw), hookY > y + WINCH_UP, end < 0.0);
        }
    }

    /** One step of the car model with a hook on one end; the car does not move yet. */
    private void dragStep(CarInput held, double end) {
        double wayX = hookX - (x + end * Math.sin(car.heading));
        double wayZ = hookZ - (z + end * Math.cos(car.heading));
        double wayY = hookY - y - WINCH_UP;
        double beyond = Math.sqrt(wayX * wayX + wayY * wayY + wayZ * wayZ) - 24.0;
        boolean isDragged = WinchRule.drags(beyond, winch.isLifted());
        if (isDragged) {
            WinchRule.tighten(winch);
        } else {
            WinchRule.pulls(winch, false, Double.NaN, false);
        }
        CarInput keys = isDragged ? WinchRule.dragKeys(car, held) : held;
        CarModel.step(car, keys, JEEP, WHEELBASE, 1.0, 1.0, false);
        if (isDragged) {
            WinchRule.Cable cable = new WinchRule.Cable(wayX, wayZ, hookY - WINCH_UP, end - REAR);
            double most = Math.toRadians(JEEP.largestHeadingTurnDegrees(WHEELBASE));
            WinchRule.drag(winch, car, held, cable, beyond, y, JEEP, most);
        }
    }

    private double wayToHook() {
        return Math.hypot(hookX - noseX(), hookZ - noseZ());
    }

    private void ticks(CarInput held, int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            tick(held);
        }
    }

    private void tick(CarInput held) {
        double wayX = hookX - noseX();
        double wayZ = hookZ - noseZ();
        double distance = Math.sqrt(wayX * wayX + wayZ * wayZ);
        boolean isBelow = bank > y + 1.0 && hookZ > WALL;
        boolean pulls = WinchRule.pulls(winch, held.gas() || motor, distance, isBelow);
        double oldYaw = car.heading + car.slip;
        CarModel.step(car, WinchRule.keys(winch, car, held), JEEP, 3.37, 1.0, 1.0, false);
        if (pulls) {
            WinchRule.Cable cable = new WinchRule.Cable(wayX, wayZ, hookY, NOSE - REAR);
            WinchRule.pull(winch, car, held, cable, y, JEEP.extras());
        }

        go(heldStep(NOSE, oldYaw), hookY > y + WINCH_UP, false);
    }

    /** Moves the car through the solids, and does what the mover and the cable do after that. */
    private void go(Step step, boolean isPulledUp, boolean isTailFirst) {
        double swingX = step.swingX;
        double swingZ = step.swingZ;
        double rearX = step.rearX;
        double rearZ = step.rearZ;
        boxes.set(OUTLINE, (float) -Math.toDegrees(car.heading + car.slip));
        boolean stood = car.standing;
        space.at(x + swingX, y, z + swingZ)
                .move(boxes, stood, rearX, car.verticalSpeed, rearZ, 1.0, way);
        x += swingX + way.x;
        y += way.y;
        z += swingZ + way.z;
        car.standing = space.at(x, y, z).stands(boxes);
        CarModel.afterMove(car, rearX, rearZ, way.x, way.z, way.cutX || way.cutZ);

        WinchRule.moved(winch, car, y, Math.hypot(rearX, rearZ), Math.hypot(way.x, way.z));
        if (WinchRule.isBlocked(winch) && !onlyAnimalsAhead) {
            WinchRule.stoppedByBlocks(winch);
        }
        if (WinchRule.mayLift(winch)
                && (isPulledUp || WinchRule.isBankLow(winch, space, boxes, x, z, rearX, rearZ))) {
            WinchRule.lift(winch, car, isTailFirst);
        }
        if (winch.isLifted()) {
            double underEnd = z + 1.69 > WALL ? bank - y : -y;
            WinchRule.hang(winch, car, y, underEnd, WHEELBASE);
            if (!winch.isLifted() && car.standing) {
                space.at(x, y, z).move(boxes, 0.0, -0.05, 0.0, 0.0, way);
                y += way.y;
            }
        } else if (car.standing && car.airTicks > 0) {
            CarModel.endFlight(car);
        }
    }
}
