package net.dumbcode.projectnublar.client.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.IntUnaryOperator;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.dumbcode.projectnublar.entity.vehicle.rule.BodySprings;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarInput;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarModel;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarSpace;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarState;
import net.dumbcode.projectnublar.entity.vehicle.rule.EdgeSlide;
import net.dumbcode.projectnublar.entity.vehicle.rule.GroundPose;
import net.dumbcode.projectnublar.entity.vehicle.rule.WheelGround;
import org.junit.jupiter.api.Test;

/**
 * A vehicle that leaves a ledge over its side with the gas held, tick by tick, as a player sees it:
 * from the edge to the ground the body moves evenly, and its tail does not go up. The slide, the
 * flight and the picture come from the real rules. Only the mover is a small copy.
 */
class SideFallTest {
    /** One tick of a fall: what the vehicle does, and where its nose and its tail are drawn. */
    private record Moment(
            boolean slides,
            boolean air,
            boolean touched,
            double y,
            double pitch,
            double roll,
            double middle,
            double nose,
            double tail) {
        /** Returns how far the nose or the tail has gone since another tick, up or down. */
        double wayFrom(Moment before) {
            return Math.max(Math.abs(nose - before.nose), Math.abs(tail - before.tail));
        }
    }

    /** A vehicle on its way over the side, seen by its driver or by another player. */
    private static final class Fall {
        private final VehicleKind kind;
        private final VehicleSpec spec;
        private final double ledge;
        private final double speed;
        private final int side;
        private final float yaw;
        private final boolean watched;
        private final CarState car = new CarState();
        private final CarSpace space = new CarSpace();
        private final CarSpace.Boxes boxes = new CarSpace.Boxes();
        private final WheelGround wheels;
        private final WheelGround drawnWheels;
        private final GroundPose carPose;
        private final BodyMotion motion = new BodyMotion();
        private final BodyMotion.Tick tick = VehicleBonesTest.standing();
        private final List<Moment> seen = new ArrayList<>();
        private double x;
        private double y;
        private double z;
        private double drawnX;
        private double drawnY;
        private double drawnZ;
        private double drawnPitch;
        private boolean landedBadly;

        /** The ledge ends at x 0. With side 1 the free side is to the east of it. */
        Fall(VehicleKind kind, double ledge, double speed, int side, boolean watched) {
            this(kind, ledge, speed, side, watched, 10.0F, 0.0);
        }

        /** The same at another angle, and with its place a little further back at the start. */
        Fall(
                VehicleKind kind,
                double ledge,
                double speed,
                int side,
                boolean watched,
                float slant,
                double back) {
            this.kind = kind;
            this.ledge = ledge;
            this.speed = speed;
            this.side = side;
            this.watched = watched;
            spec = kind.spec();
            yaw = -side * slant;
            wheels = reader(spec);
            drawnWheels = reader(spec);
            carPose = new GroundPose(spec.wheelCount());
            boxes.set(
                    CarSpace.Outline.of(spec.length(), spec.bodyWidth(), spec.nose(), ahead -> 2.0),
                    yaw);
            space.addSolid(side > 0 ? -90.0 : 0.0, 0.0, -90.0, side > 0 ? 0.0 : 90.0, ledge, 90.0);
            x = -side * (spec.bodyWidth() / 2.0 + 0.6 + back);
            y = ledge;
            drawnX = x;
            drawnY = y;
            car.standing = true;
            car.heading = -Math.toRadians(yaw);
            CarModel.forgetGround(car);
        }

        private static WheelGround reader(VehicleSpec spec) {
            return new WheelGround(spec.nose(), spec.tail(), spec.wheelForward(), spec.wheelLeft());
        }

        private double top(int column, int row) {
            return side > 0 == column < 0 ? ledge : 0.0;
        }

        private void solve(WheelGround reader, GroundPose out) {
            GroundPose.solve(
                    out,
                    reader,
                    spec.wheelForward(),
                    spec.wheelLeft(),
                    spec.baseline(),
                    spec.track(),
                    BodySprings.Setting.STRONG.travel(kind == VehicleKind.TRUCK));
        }

        /** Drives with the keys of each tick until the vehicle has been down for some ticks. */
        Fall drive(IntUnaryOperator keys) {
            int down = 0;
            for (int i = 0; i < 400 && down < 12; i++) {
                drive(CarInput.ofBits(keys.applyAsInt(car.airTicks)));
                down = y == 0.0 && car.standing ? down + 1 : 0;
            }
            assertEquals(0.0, y, 0.0, "it has come down");
            return this;
        }

        /** Drives one tick, as {@code VehicleDrive} does it, at an even speed. */
        private void drive(CarInput input) {
            car.speed = speed;
            CarModel.step(car, input, kind.handling(), spec.wheelbase(), 1.0, 1.0, false);
            car.speed = speed;
            x += VehicleSpec.offsetX(speed / 20.0, 0.0, yaw) + car.slideX;
            z += VehicleSpec.offsetZ(speed / 20.0, 0.0, yaw) + car.slideZ;
            double oldY = y;
            boolean carried = y == 0.0 || space.at(x, y, z).isAtEdge(boxes);
            car.standing = car.airTicks == 0 && carried;
            if (car.airTicks > 0) {
                fly();
            } else if (car.standing) {
                rollOverTheEdge();
            } else {
                CarModel.forgetGround(car);
                CarModel.unheld(car, true);
            }
            see(oldY);
        }

        private void fly() {
            y = Math.max(0.0, y + car.verticalSpeed);
            car.standing = y == 0.0;
            if (car.standing) {
                landedBadly |= CarModel.land(car, kind.handling(), 0.0, 0.0);
            } else if (car.verticalSpeed <= 0.0) {
                car.touched |= wheels.touches(this::top, x, y, z, yaw, car.airPitch, car.airRoll);
            }
        }

        private void rollOverTheEdge() {
            wheels.read(this::top, x, y, z, yaw);
            solve(wheels, carPose);
            boolean onTheLedge = y == ledge && wheels.isHanging();
            CarModel.slide(car, onTheLedge && EdgeSlide.push(car, space, boxes, yaw, ledge - 1.0));
            car.overSide = wheels.isOverASide();
            CarModel.follow(
                    car, wheels.middleHeight(), carPose.pitchDegrees(), carPose.rollDegrees());
        }

        /** Tells the picture what the driver's client or another player's client knows. */
        private void see(double oldY) {
            double beforeX = drawnX;
            double beforeY = watched ? drawnY : oldY;
            double beforeZ = drawnZ;
            // The game draws the cars of others a third of the way nearer in each tick.
            double share = watched ? 1.0 / 3.0 : 1.0;
            drawnX += (x - drawnX) * share;
            drawnY += (y - drawnY) * share;
            drawnZ += (z - drawnZ) * share;
            drawnPitch += (car.airPitch - drawnPitch) * share;
            tick.count++;
            tick.speed = speed;
            tick.heading = car.heading;
            tick.air = car.airTicks > 0;
            tick.stands = car.standing;
            tick.airPitch = drawnPitch;
            tick.airRoll = car.airRoll;
            tick.pitchComesLate = watched;
            tick.landing = car.landingSpeed > 0.0 ? car.landingSpeed : -1.0;
            tick.oldY = beforeY;
            tick.y = drawnY;
            tick.way = Math.hypot(drawnX - beforeX, drawnZ - beforeZ);
            tellOfTheSide();
            motion.step(kind, tick, this::readTheGround);
            note();
        }

        private void tellOfTheSide() {
            if (!watched) {
                tick.slidesOff = car.slides && car.overSide;
                tick.leansOver = car.sideFall;
                return;
            }
            boolean leans = tick.air ? tick.leansOver : drawnWheels.isOverASide();
            int bits = CarModel.bits(car, CarInput.ofBits(0));
            tick.leansOver = leans || (bits & CarModel.SIDE_FALL) != 0;
            tick.slidesOff = tick.stands && drawnWheels.isOverASide() && drawnWheels.isHanging();
        }

        private void readTheGround(GroundPose pose) {
            if (tick.air) {
                drawnWheels.forget();
            }
            drawnWheels.read(this::top, drawnX, drawnY, drawnZ, yaw);
            solve(drawnWheels, pose);
            Arrays.setAll(motion.wheelTops(), drawnWheels::top);
        }

        private void note() {
            double[] axles = spec.wheelForward();
            double pivot = (axles[0] + axles[axles.length - 1]) / 2.0;
            double up = Math.sin(Math.toRadians(motion.pitchDegrees()));
            double middle = drawnY + motion.height();
            seen.add(
                    new Moment(
                            tick.slidesOff,
                            tick.air,
                            car.touched,
                            drawnY,
                            motion.pitchDegrees(),
                            motion.rollDegrees(),
                            middle,
                            middle + (spec.nose() - pivot) * up,
                            middle + (spec.tail() - pivot) * up));
        }

        /**
         * Returns the first tick after the last wheel has left the ledge. Another player's client
         * knows of it a tick later than the driver's.
         */
        int edge() {
            for (int i = 0; i < seen.size(); i++) {
                if (seen.get(i).slides || seen.get(i).air) {
                    return i;
                }
            }
            throw new AssertionError("it never left the ledge");
        }

        /** Returns the first tick after the edge in which the body is as good as down. */
        int ground() {
            for (int i = edge(); i < seen.size(); i++) {
                Moment now = seen.get(i);
                if (now.middle < 0.05 && Math.abs(now.pitch) < 1.0) {
                    return i;
                }
            }
            throw new AssertionError("it never came down: " + this);
        }

        /** Returns one line for each tick, for a person to read. */
        @Override
        public String toString() {
            StringBuilder table = new StringBuilder();
            table.append(
                    String.format(
                            Locale.ROOT,
                            "%s, %.0f high, %.0f blocks per second, side %d, seen by %s%n",
                            kind,
                            ledge,
                            speed,
                            side,
                            watched ? "others" : "the driver"));
            for (int i = Math.max(1, edge() - 2); i < seen.size(); i++) {
                Moment now = seen.get(i);
                table.append(
                        String.format(
                                Locale.ROOT,
                                "%3d %s y %5.2f pitch %6.2f roll %6.2f middle %5.2f nose %5.2f"
                                        + " tail %5.2f%n",
                                i,
                                now.air ? "air   " : now.slides ? "slides" : "ground",
                                now.y,
                                now.pitch,
                                now.roll,
                                now.middle,
                                now.nose,
                                now.tail));
            }
            return table.toString();
        }
    }

    /** Both vehicles, over both sides, at a third, two thirds and all of the top speed. */
    private static List<Fall> falls(double ledge, IntUnaryOperator keys, boolean... watched) {
        List<Fall> falls = new ArrayList<>();
        for (VehicleKind kind : VehicleKind.values()) {
            double top = kind == VehicleKind.TRUCK ? 20.0 : 28.0;
            for (double speed : new double[] {top / 3.0, top * 2.0 / 3.0, top}) {
                for (int side = -1; side <= 1; side += 2) {
                    for (boolean others : watched) {
                        falls.add(new Fall(kind, ledge, speed, side, others).drive(keys));
                    }
                }
            }
        }
        return falls;
    }

    /**
     * The body stood still for up to 5 ticks at the edge, and again for up to 5 with its nose on
     * the ground and its tail in the air. Then it slammed down.
     */
    @Test
    void fromTheEdgeToTheGroundTheBodyNeverStandsStill() {
        for (Fall fall : falls(2.0, airTicks -> CarInput.GAS, false, true)) {
            for (int i = fall.edge(); i < fall.ground(); i++) {
                Moment before = fall.seen.get(i - 1);
                Moment now = fall.seen.get(i);
                int number = i;
                assertTrue(
                        now.wayFrom(before) > 0.015,
                        () -> "still in tick " + number + " of " + fall);
            }
        }
    }

    /**
     * At top speed a Jeep is drawn up to 3 blocks behind, and it flies for its driver while its
     * wheels are still drawn on the ledge. The model took that for a jump: it stood still for 3
     * ticks, and its tail came down by 0.8 block in one tick at the end.
     */
    @Test
    void anotherPlayerSeesTheFallOfAFastJeepAtEveryAngle() {
        for (float slant : new float[] {12.0F, 16.0F, 20.0F, 25.0F, 30.0F}) {
            for (int side = -1; side <= 1; side += 2) {
                for (double back = 0.0; back < 1.0; back += 0.125) {
                    Fall fall = new Fall(VehicleKind.JEEP, 2.0, 28.0, side, true, slant, back);
                    fall.drive(airTicks -> CarInput.GAS);
                    for (int i = fall.edge(); i < fall.ground(); i++) {
                        Moment before = fall.seen.get(i - 1);
                        Moment now = fall.seen.get(i);
                        assertTrue(before.tail - now.tail < 0.6, () -> slant + " " + fall);
                        assertTrue(now.wayFrom(before) > 0.015, () -> slant + " " + fall);
                    }
                }
            }
        }
    }

    /** The gas lifted the tail of a truck by 1.66 blocks and that of a Jeep by 0.75. */
    @Test
    void theTailDoesNotGoUpWithTheSinkingNose() {
        for (Fall fall : falls(2.0, airTicks -> CarInput.GAS, false, true)) {
            double atTheEdge = fall.seen.get(fall.edge() - 1).tail;
            for (Moment now : fall.seen.subList(fall.edge(), fall.seen.size())) {
                assertTrue(now.tail - atTheEdge <= 0.3, fall::toString);
            }
        }
    }

    /**
     * The turn and the fall change by little from one tick to the next. The largest change is the
     * contact: the nose sinks by 1.26 degrees per tick and then rises.
     */
    @Test
    void theBodyFallsEvenlyAndDoesNotCatchUp() {
        assertFallsEvenly(2.0, 4.0, 0.12);
        // From 3 blocks up a Jeep is still tilted when it lands, and turns by 4.9 then.
        assertFallsEvenly(3.0, 6.2, 0.18);
    }

    private static void assertFallsEvenly(double ledge, double mostTurn, double mostHeight) {
        for (Fall fall : falls(ledge, airTicks -> CarInput.GAS, false, true)) {
            for (int i = fall.edge() + 1; i <= fall.ground(); i++) {
                Moment first = fall.seen.get(i - 2);
                Moment before = fall.seen.get(i - 1);
                Moment now = fall.seen.get(i);
                double turn = now.pitch - 2.0 * before.pitch + first.pitch;
                double height = now.middle - 2.0 * before.middle + first.middle;
                assertTrue(Math.abs(turn) <= mostTurn, fall::toString);
                assertTrue(Math.abs(height) <= mostHeight, fall::toString);
            }
        }
    }

    /**
     * The tail came down only with the landing: 3 ticks after the touch, or 5 for a truck, and then
     * by 0.9 block per tick.
     */
    @Test
    void afterTheFirstTouchTheTailComesDownAtOnce() {
        for (Fall fall : falls(2.0, airTicks -> CarInput.GAS, false)) {
            int touch = 0;
            while (!fall.seen.get(touch).touched) {
                touch++;
            }
            for (int i = touch; fall.seen.get(i - 1).tail > 0.1; i++) {
                double falls = fall.seen.get(i - 1).tail - fall.seen.get(i).tail;
                assertTrue(falls > 0.05 && falls < 0.6, fall::toString);
            }
        }
    }

    /** A body that turns about its middle lifts its nose by half a block, and falls once more. */
    @Test
    void theNoseStaysOnTheGroundWhileTheTailComesDown() {
        for (Fall fall : falls(2.0, airTicks -> CarInput.GAS, false, true)) {
            double lowest = Double.POSITIVE_INFINITY;
            for (Moment now : fall.seen.subList(fall.edge(), fall.seen.size())) {
                lowest = Math.min(lowest, now.nose);
                assertTrue(now.nose - lowest < 0.05, fall::toString);
            }
        }
    }

    @Test
    void aFallOfTwoBlocksWithTheGasHeldEndsWell() {
        for (Fall fall : falls(2.0, airTicks -> CarInput.GAS, false)) {
            assertFalse(fall.landedBadly, fall::toString);
        }
    }

    /** What the driver holds since before the edge changes nothing, a new press does. */
    @Test
    void onlyAKeyThatIsPressedInTheAirTiltsTheFallingCar() {
        for (VehicleKind kind : VehicleKind.values()) {
            double nothing = lowestNose(kind, airTicks -> 0);
            double held = lowestNose(kind, airTicks -> CarInput.GAS);
            double again = lowestNose(kind, airTicks -> airTicks == 1 ? 0 : CarInput.GAS);
            assertEquals(nothing, held, 1.0E-9);
            assertTrue(again < held - 3.0, kind + " " + again + " and " + held);
        }
    }

    private static double lowestNose(VehicleKind kind, IntUnaryOperator keys) {
        Fall fall = new Fall(kind, 2.0, 15.0, 1, false).drive(keys);
        return fall.seen.stream().mapToDouble(now -> now.pitch).min().orElseThrow();
    }
}
