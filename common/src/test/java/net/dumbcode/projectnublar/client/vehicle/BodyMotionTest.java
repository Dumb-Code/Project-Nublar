package net.dumbcode.projectnublar.client.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.ToDoubleFunction;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.dumbcode.projectnublar.entity.vehicle.rule.BodySprings;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarInput;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarModel;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarState;
import net.dumbcode.projectnublar.entity.vehicle.rule.Footprint;
import net.dumbcode.projectnublar.entity.vehicle.rule.GroundPose;
import net.dumbcode.projectnublar.entity.vehicle.rule.WheelGround;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/**
 * A vehicle that drives over the edges of ramps, tick by tick, as a player sees it: no jump, no
 * rocking back and forth, no wheel that snaps. The ground, the flight and the landing come from the
 * real rules; only the world and the mover are small copies.
 */
class BodyMotionTest {
    /** The drawn pitch and the drawn roll change by at most this many degrees in a tick. */
    private static final double MOST_TURN = 4.9;

    private static final double ROUNDING = 1.0E-6;

    /** The side edges of each ramp are at x −3 and 3. */
    private static final int HALF_WIDTH = 3;

    /** The world of a test: the highest and the mean top of each block column. */
    private enum Land {
        /** Half a block up per block, up to 8 blocks. */
        SLABS(8.0) {
            @Override
            double top(int z) {
                return 0.5 * (z + 1);
            }
        },
        /** A block up on every second block. */
        BLOCKS(8.0) {
            @Override
            double top(int z) {
                return z / 2 + 1.0;
            }
        },
        /** A block up per block. */
        STAIRS(8.0) {
            @Override
            double top(int z) {
                return z + 1.0;
            }

            @Override
            double mean(int x, int z) {
                double top = highest(x, z);
                return top > 0.0 && top < 8.0 ? top - 0.25 : top;
            }
        },
        /** The ramp of slabs, and nothing behind its upper end. */
        JUMP(8.0) {
            @Override
            double top(int z) {
                return z < 16 ? 0.5 * (z + 1) : 0.0;
            }
        },
        /** A causeway of one block. */
        KERB(1.0) {
            @Override
            double top(int z) {
                return 1.0;
            }
        };

        private final double end;

        Land(double end) {
            this.end = end;
        }

        abstract double top(int z);

        double highest(int x, int z) {
            boolean beside = x < -HALF_WIDTH || x >= HALF_WIDTH || z < 0;
            return beside ? 0.0 : Math.min(end, top(z));
        }

        double mean(int x, int z) {
            return highest(x, z);
        }
    }

    /** What a player sees after one tick. */
    private record Seen(
            double x,
            double y,
            boolean air,
            double pitch,
            double roll,
            double height,
            double[] wheels,
            double lift,
            double eye,
            double seat,
            double gap) {}

    /** A vehicle on its way, seen by its driver or by another player. */
    private static final class Ride {
        private final VehicleKind kind;
        private final Land land;
        private final double speed;
        private final boolean watched;
        private final float yaw;
        private final CarState car = new CarState();
        private final WheelGround carWheels;
        private final GroundPose carPose;
        private final WheelGround wheels;
        private final BodyMotion motion = new BodyMotion();
        private final BodyMotion.Tick tick = VehicleBonesTest.standing();
        private final List<Seen> seen = new ArrayList<>();
        private double x;
        private double y;
        private double z;

        // Where another player sees the vehicle, and its pitch in the air there.
        private double drawnX;
        private double drawnY;
        private double drawnZ;
        private double drawnPitch;

        /** The eyes of the driver's entity after the last tick. */
        private Vec3 eyes;

        Ride(VehicleKind kind, Land land, double speed, double x, double z, float yaw, boolean w) {
            this.kind = kind;
            this.land = land;
            this.speed = speed;
            this.x = x;
            this.z = z;
            this.yaw = yaw;
            watched = w;
            VehicleSpec spec = kind.spec();
            carWheels = reader(spec);
            wheels = reader(spec);
            carPose = new GroundPose(spec.wheelCount());
            y = support();
            car.standing = true;
            car.heading = -Math.toRadians(yaw);
            CarModel.forgetGround(car);
            drawnX = x;
            drawnY = y;
            drawnZ = z;
        }

        private static WheelGround reader(VehicleSpec spec) {
            return new WheelGround(spec.nose(), spec.tail(), spec.wheelForward(), spec.wheelLeft());
        }

        /** Returns the highest ground under the outline of the vehicle. */
        private double support() {
            VehicleSpec spec = kind.spec();
            double[] boxX = new double[100];
            double[] boxZ = new double[100];
            int boxes =
                    Footprint.boxes(spec.length(), spec.bodyWidth(), spec.nose(), yaw, boxX, boxZ);
            double highest = Double.NEGATIVE_INFINITY;
            for (int box = 0; box < boxes; box++) {
                int fromX = (int) Math.floor(x + boxX[box] - 0.5 + ROUNDING);
                int toX = (int) Math.floor(x + boxX[box] + 0.5 - ROUNDING);
                int fromZ = (int) Math.floor(z + boxZ[box] - 0.5 + ROUNDING);
                int toZ = (int) Math.floor(z + boxZ[box] + 0.5 - ROUNDING);
                for (int column = fromX; column <= toX; column++) {
                    for (int row = fromZ; row <= toZ; row++) {
                        highest = Math.max(highest, land.highest(column, row));
                    }
                }
            }
            return highest;
        }

        private GroundPose groundPose(WheelGround reader, GroundPose out, Vec3 place) {
            double lowest = place.y - kind.spec().length() / 2.0;
            WheelGround.Columns columns =
                    (column, row) -> {
                        double top = land.mean(column, row);
                        return top >= lowest ? top : Double.NaN;
                    };
            if (car.airTicks > 0) {
                reader.forget();
            }
            reader.read(columns, place.x, place.y, place.z, yaw);
            VehicleSpec spec = kind.spec();
            GroundPose.solve(
                    out,
                    reader,
                    spec.wheelForward(),
                    spec.wheelLeft(),
                    spec.baseline(),
                    spec.track(),
                    BodySprings.Setting.STRONG.travel(kind == VehicleKind.TRUCK));
            return out;
        }

        void drive(int ticks) {
            for (int i = 0; i < ticks; i++) {
                drive();
            }
        }

        /** Drives one tick, as {@code VehicleDrive} does it, at an even speed. */
        void drive() {
            Vec3 from = new Vec3(x, y, z);
            boolean stood = car.standing;
            car.speed = speed;
            CarModel.step(
                    car,
                    CarInput.ofBits(0),
                    kind.handling(),
                    kind.spec().wheelbase(),
                    1.0,
                    1.0,
                    false);
            car.speed = speed;
            x += VehicleSpec.offsetX(speed / 20.0, 0.0, yaw);
            z += VehicleSpec.offsetZ(speed / 20.0, 0.0, yaw);
            move(stood);
            followTheGround();
            see(from);
        }

        private void move(boolean stood) {
            double support = support();
            double wanted = y + car.verticalSpeed;
            double hold = kind.handling().air().downhillHold();
            car.standing = support >= wanted && support <= y + 1.0;
            if (car.standing) {
                y = support;
            } else if (stood && car.airTicks == 0 && wanted - support <= hold) {
                y = support;
                car.standing = true;
            } else {
                y = wanted;
                if (car.airTicks == 0) {
                    CarModel.forgetGround(car);
                    CarModel.unheld(car, stood);
                }
            }
        }

        private void followTheGround() {
            if (!car.standing) {
                if (car.airTicks > 1 && car.verticalSpeed <= 0.0) {
                    car.touched |= touches();
                }
                return;
            }
            car.unheldTicks = 0;
            groundPose(carWheels, carPose, new Vec3(x, y, z));
            double pitch = carPose.pitchDegrees();
            double roll = carPose.rollDegrees();
            if (car.airTicks > 0) {
                CarModel.land(car, kind.handling(), pitch, roll);
            }
            boolean hangs = carWheels.isFrontHanging();
            double behind = kind.spec().wheelForward()[0] - kind.spec().tail();
            boolean jumps = hangs && !car.overLip && carWheels.isDropAcross(true);
            if (jumps && CarModel.jump(car, kind.handling(), behind)) {
                return;
            }
            car.overLip = hangs;
            CarModel.follow(car, carWheels.middleHeight(), pitch, roll);
        }

        private boolean touches() {
            return carWheels.touches(land::mean, x, y, z, yaw, car.airPitch, car.airRoll);
        }

        /** Tells the picture what the driver's client or another player's client knows. */
        private void see(Vec3 from) {
            tick.count++;
            tick.speed = speed;
            tick.heading = car.heading;
            tick.air = car.airTicks > 0;
            tick.stands = car.standing;
            tick.airRoll = car.airRoll;
            tick.landing = car.landingSpeed > 0.0 ? car.landingSpeed : -1.0;
            Vec3 before = watched ? new Vec3(drawnX, drawnY, drawnZ) : from;
            if (watched) {
                // The game draws the cars of others a third of the way nearer in each tick.
                drawnX += (x - drawnX) / 3.0;
                drawnY += (y - drawnY) / 3.0;
                drawnZ += (z - drawnZ) / 3.0;
                drawnPitch += ((tick.air ? car.airPitch : 0.0) - drawnPitch) / 3.0;
            } else {
                drawnX = x;
                drawnY = y;
                drawnZ = z;
                drawnPitch = car.airPitch;
            }
            tick.pitchComesLate = watched;
            tick.airPitch = drawnPitch;
            tick.oldY = before.y;
            tick.y = drawnY;
            tick.way = Math.hypot(drawnX - before.x, drawnZ - before.z);
            Vec3 place = new Vec3(drawnX, drawnY, drawnZ);
            motion.step(kind, tick, pose -> groundPose(wheels, pose, place));
            note(before.add(place).scale(0.5));
        }

        private void note(Vec3 middle) {
            double[] offsets = new double[kind.spec().wheelCount()];
            for (int wheel = 0; wheel < offsets.length; wheel++) {
                offsets[wheel] = motion.wheelOffset(wheel);
            }
            seen.add(
                    new Seen(
                            drawnX,
                            drawnY,
                            tick.air,
                            motion.pitchDegrees(),
                            motion.rollDegrees(),
                            drawnY + motion.height(),
                            offsets,
                            motion.springs().liftBlocks(),
                            eyeOfDriver(),
                            seatOfDriver(),
                            gapToTheDrawnHead(middle)));
        }

        /**
         * Returns how far the eyes of the driver's entity are from his drawn head in the middle of
         * the tick. The game blends his place between two ticks, and the car its tilt.
         */
        private double gapToTheDrawnHead(Vec3 middleOfTick) {
            Vec3 now = new Vec3(drawnX, drawnY, drawnZ).add(headIn(motion.seatPose()));
            Vec3 blended = eyes == null ? now : eyes.add(now).scale(0.5);
            double gap =
                    eyes == null
                            ? 0.0
                            : blended.distanceTo(middleOfTick.add(headIn(motion.pose(0.5F))));
            eyes = now;
            return gap;
        }

        private Vec3 headIn(BodyMotion.Pose pose) {
            VehicleSpec.Point seat = kind.spec().seats().getFirst();
            return RiderPose.placeOf(pose, seat.forward(), seat.left(), seat.up() + 1.02, yaw);
        }

        /** Returns the height of the driver's camera in the world. */
        private double eyeOfDriver() {
            VehicleView view = new VehicleView();
            VehicleView.Ride ride = view.ride();
            ride.kind = kind;
            ride.pose = motion.pose(1.0F);
            ride.y = drawnY;
            ride.eyeUp = 1.02;
            view.place(VehicleView.Mode.WHEEL);
            return view.y();
        }

        /** Returns the height of the drawn driver's seat in the world. */
        private double seatOfDriver() {
            VehicleSpec.Point seat = kind.spec().seats().getFirst();
            Vec3 shift =
                    RiderPose.seatShift(
                            motion.pose(1.0F), seat.forward(), seat.left(), seat.up(), yaw);
            return drawnY + seat.up() + shift.y;
        }

        /** Returns the largest change of a number from one tick to the next. */
        double largestStep(ToDoubleFunction<Seen> number) {
            double largest = 0.0;
            for (int i = 1; i < seen.size(); i++) {
                largest = Math.max(largest, Math.abs(stepAt(number, i)));
            }
            return largest;
        }

        private double stepAt(ToDoubleFunction<Seen> number, int i) {
            return number.applyAsDouble(seen.get(i)) - number.applyAsDouble(seen.get(i - 1));
        }

        /** Returns how often a number turns round, by more than a given size. */
        int turns(ToDoubleFunction<Seen> number, double size) {
            double extreme = number.applyAsDouble(seen.getFirst());
            int direction = 0;
            int turns = 0;
            for (Seen moment : seen) {
                double now = number.applyAsDouble(moment);
                double way = now - extreme;
                if (direction == 0 ? Math.abs(way) > size : way * direction < -size) {
                    turns += direction == 0 ? 0 : 1;
                    direction = way > 0.0 ? 1 : -1;
                    extreme = now;
                } else if (way * direction > 0.0) {
                    extreme = now;
                }
            }
            return turns;
        }

        /** Returns the largest move that goes back in the next tick: a player sees it as a jerk. */
        double largestJerk(ToDoubleFunction<Seen> number) {
            double largest = 0.0;
            for (int i = 2; i < seen.size(); i++) {
                double first = stepAt(number, i - 1);
                double second = stepAt(number, i);
                if (first * second < 0.0) {
                    largest = Math.max(largest, Math.min(Math.abs(first), Math.abs(second)));
                }
            }
            return largest;
        }

        /** Returns the most by which a turn gets faster in one tick, before the landing. */
        double largestStart(ToDoubleFunction<Seen> number) {
            double largest = 0.0;
            for (int i = 2; i < seen.size() && !hasLanded(i); i++) {
                double before = stepAt(number, i - 1);
                double now = stepAt(number, i);
                double same = before * now > 0.0 ? Math.abs(before) : 0.0;
                largest = Math.max(largest, Math.abs(now) - same);
            }
            return largest;
        }

        private boolean hasLanded(int i) {
            return seen.get(i - 1).air && !seen.get(i).air;
        }

        /** Returns one line for each tick in which the picture changes, for a person to read. */
        String table() {
            StringBuilder table = new StringBuilder();
            table.append(
                    "%s, %s, %.0f blocks per second, yaw %.0f, seen by %s%n"
                            .formatted(kind, land, speed, yaw, watched ? "others" : "the driver"));
            for (int i = 1; i < seen.size(); i++) {
                double change =
                        Math.abs(stepAt(Seen::pitch, i))
                                + Math.abs(stepAt(Seen::roll, i))
                                + Math.abs(stepAt(Seen::height, i));
                if (change > 0.005) {
                    addLine(table, i);
                }
            }
            return table.toString();
        }

        private void addLine(StringBuilder table, int i) {
            Seen now = seen.get(i);
            table.append(
                    String.format(
                            Locale.ROOT,
                            "%3d x %5.2f y %5.2f %s pitch %5.1f %+5.1f roll %5.1f %+5.1f"
                                    + " height %5.2f %+5.2f eye %+5.2f seat %+5.2f wheels",
                            i,
                            now.x,
                            now.y,
                            now.air ? "air   " : "ground",
                            now.pitch,
                            stepAt(Seen::pitch, i),
                            now.roll,
                            stepAt(Seen::roll, i),
                            now.height,
                            stepAt(Seen::height, i),
                            stepAt(Seen::eye, i),
                            stepAt(Seen::seat, i)));
            for (double wheel : now.wheels) {
                table.append(String.format(Locale.ROOT, " %5.2f", wheel));
            }
            table.append(String.format(Locale.ROOT, " lift %5.2f%n", now.lift));
        }
    }

    /**
     * Both vehicles leave each ramp over its left and its right side, slowly and fast. The driver
     * and another player look on.
     */
    @Test
    void overTheSideOfARampNothingJumpsAndNothingRocks() {
        for (VehicleKind kind : VehicleKind.values()) {
            for (Land land : List.of(Land.SLABS, Land.BLOCKS, Land.STAIRS, Land.KERB)) {
                for (double speed : new double[] {3.0, 10.0, 20.0, 28.0}) {
                    for (int side = -1; side <= 1; side += 2) {
                        leavesTheRamp(kind, land, speed, side, false);
                        leavesTheRamp(kind, land, speed, side, true);
                    }
                }
            }
        }
    }

    /** At this yaw it goes to the side by a quarter of its way: to +x with side 1. */
    private static void leavesTheRamp(
            VehicleKind kind, Land land, double speed, int side, boolean watched) {
        boolean truck = kind == VehicleKind.TRUCK;
        double x = side * (truck ? 1.2 : 1.5);
        Ride ride = new Ride(kind, land, speed, x, truck ? 8.0 : 3.0, side * -14.0F, watched);
        ride.drive((int) (700.0 / speed) + 60);

        double least = ride.seen.stream().mapToDouble(now -> now.roll * side).min().orElseThrow();
        double most = ride.seen.stream().mapToDouble(now -> now.roll * side).max().orElseThrow();
        assertTrue(least > -1.0, () -> "it leans to the wrong side: " + ride.table());
        assertTrue(most > 10.0 && most < 26.0, () -> "it leans over the edge: " + ride.table());
        assertSmooth(ride);
        Seen last = ride.seen.getLast();
        assertEquals(0.0, last.y, 1.0E-3, ride::table);
        assertEquals(0.0, last.pitch, 0.1, ride::table);
        assertEquals(0.0, last.roll, 0.1, ride::table);
        assertEquals(0.0, last.height, 0.01, ride::table);
    }

    private static void assertSmooth(Ride ride) {
        assertTrue(ride.largestStep(Seen::pitch) <= MOST_TURN + ROUNDING, ride::table);
        assertTrue(ride.largestStep(Seen::roll) <= MOST_TURN + ROUNDING, ride::table);
        // The nose sinks by 1.26 degrees per tick in the air, and a landing lifts it at once.
        assertTrue(ride.largestJerk(Seen::pitch) <= 1.27, ride::table);
        assertTrue(ride.largestJerk(Seen::roll) <= 1.16, ride::table);
        assertTrue(ride.largestJerk(Seen::height) <= 0.15, ride::table);

        // The fall from 8 blocks ends with 0.8 in a tick; a ramp at 20 blocks per second rises
        // by 1. The camera and the seat also turn with the body, 2.4 blocks from the middle.
        double most = Math.max(0.8, ride.speed / 20.0 + 0.5) + ROUNDING;
        assertTrue(ride.largestStep(Seen::height) <= most, ride::table);
        assertTrue(ride.largestStep(Seen::eye) <= most + 0.25, ride::table);
        assertTrue(ride.largestStep(Seen::seat) <= most + 0.25, ride::table);

        for (int wheel = 0; wheel < ride.kind.spec().wheelCount(); wheel++) {
            int number = wheel;
            assertTrue(
                    ride.largestStep(seen -> seen.wheels[number]) <= 0.1 + ROUNDING, ride::table);
        }
        assertTrue(ride.largestStart(Seen::roll) <= 1.6 + ROUNDING, ride::table);
        for (Seen moment : ride.seen) {
            // A rider sees the car from where he is drawn, also between two ticks.
            assertTrue(moment.gap < 0.02, ride::table);
            // Only the landing presses the springs, never an edge under a wheel. Another player
            // hears of the landing while he still sees the car a block above the ground.
            assertTrue(moment.y < 2.0 || Math.abs(moment.lift) < 0.03, ride::table);
        }
    }

    /** The outer wheels roll up the ramp on its very edge, a little on it or a little off. */
    @Test
    void alongTheEdgeOfARampNothingJumpsAndNothingRocks() {
        for (VehicleKind kind : VehicleKind.values()) {
            double halfTrack = kind == VehicleKind.TRUCK ? 1.37 : 1.08;
            for (Land land : List.of(Land.SLABS, Land.STAIRS)) {
                for (int side = -1; side <= 1; side += 2) {
                    for (double off = -0.1; off < 0.11; off += 0.05) {
                        double x = side * (3.0 - halfTrack + off);
                        Ride ride = new Ride(kind, land, 10.0, x, -3.0, side * 0.5F, false);
                        ride.drive(100);
                        assertSmooth(ride);
                    }
                }
            }
        }
    }

    /**
     * A car that rolls on the edge of a ramp neither stands nor flies. Another player still sees it
     * glide up the ramp then, and the model must stay on its wheels.
     */
    @Test
    void aCarOnTheEdgeThatNeitherStandsNorFliesStaysOnItsWheels() {
        BodyMotion motion = new BodyMotion();
        BodyMotion.Tick tick = VehicleBonesTest.standing();
        tick.way = 0.5;
        tick.stands = false;
        for (int i = 0; i < 20; i++) {
            tick.count = i;
            tick.oldY = tick.y;
            tick.y = 1.0 + 0.03 * i;
            motion.step(
                    VehicleKind.JEEP,
                    tick,
                    pose -> {
                        // The wheels are at 0, and the vehicle's place is up on the edge.
                        double up = -tick.y;
                        VehicleBonesTest.onHeights(VehicleKind.JEEP, pose, up, up, up, up);
                    });
            assertEquals(0.0, tick.y + motion.height(), 1.0E-6, "tick " + i);
            assertEquals(0.0, motion.wheelOffset(0), 1.0E-6);
        }
    }

    /**
     * At the last moment the car lies on the edge of a ramp with no wheel on the ground. The slabs
     * under its corners come and go there, and the model does not hop with them.
     */
    @Test
    void aCarThatLiesOnTheEdgeDoesNotHopWithTheSlabsUnderIt() {
        BodyMotion motion = new BodyMotion();
        BodyMotion.Tick tick = VehicleBonesTest.standing();
        motion.step(VehicleKind.JEEP, tick, pose -> tilt(pose, 0.0, 20.0));
        double before = motion.height();
        for (int i = 1; i < 20; i++) {
            tick.count = i;
            tick.way = 0.04;
            tick.oldY = tick.y;
            tick.y = i % 2 == 0 ? 0.0 : 0.5;
            motion.step(VehicleKind.JEEP, tick, BodyMotionTest::noGround);
            assertEquals(before, tick.y + motion.height(), 0.01, "tick " + i);
            assertEquals(20.0, motion.rollDegrees(), 0.1);
        }
    }

    @Test
    void aWheelThatFindsAndLosesTheSameEdgeDoesNotRockTheCar() {
        assertTrue(rockingAt(Double.NaN) < 0.01, "the ground beside the edge is too deep");
        // A ground of 0.9 blocks lower would lean the car by 24.6 degrees in every second tick.
        assertTrue(rockingAt(-0.9) < 1.0, "the ground beside the edge is near");
    }

    /** Returns the range of the roll while the left wheels have two heights in turns. */
    private static double rockingAt(double low) {
        BodyMotion motion = new BodyMotion();
        BodyMotion.Tick tick = VehicleBonesTest.standing();
        tick.way = 0.5;
        double least = Double.POSITIVE_INFINITY;
        double most = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < 60; i++) {
            double left = i % 2 == 0 ? 0.0 : low;
            tick.count = i;
            motion.step(
                    VehicleKind.JEEP,
                    tick,
                    pose -> VehicleBonesTest.onHeights(VehicleKind.JEEP, pose, left, left, 0, 0));
            if (i >= 10) {
                least = Math.min(least, motion.rollDegrees());
                most = Math.max(most, motion.rollDegrees());
                assertEquals(0.0, motion.springs().liftBlocks(), 0.01, "the springs are quiet");
                assertEquals(0.0, motion.height(), 0.2, "the right side carries the car");
            }
        }
        return most - least;
    }

    /** Beside an edge the flight can begin and end in turns while the car still stands. */
    @Test
    void aFlightThatIsToldWhileTheCarStandsChangesNothing() {
        BodyMotion motion = new BodyMotion();
        BodyMotion.Tick tick = VehicleBonesTest.standing();
        tick.way = 0.5;
        tick.airPitch = -20.0;
        tick.airRoll = 15.0;
        for (int i = 0; i < 20; i++) {
            tick.count = i;
            tick.air = i % 2 == 1;
            motion.step(VehicleKind.JEEP, tick, pose -> tilt(pose, 0.0, 0.0));
            assertEquals(0.0, motion.pitchDegrees(), ROUNDING);
            assertEquals(0.0, motion.rollDegrees(), ROUNDING);
            assertEquals(0.0, motion.height(), 0.01);
        }
    }

    @Test
    void overTheEndOfARampBothVehiclesFlySmoothlyAndLandSmoothly() {
        for (VehicleKind kind : VehicleKind.values()) {
            for (double speed : new double[] {10.0, 20.0}) {
                for (boolean watched : new boolean[] {false, true}) {
                    Ride ride = new Ride(kind, Land.JUMP, speed, 0.0, -3.0, 0.0F, watched);
                    ride.drive(150);
                    assertTrue(ride.seen.stream().anyMatch(now -> now.air), "it flies");
                    assertSmooth(ride);
                }
            }
        }
    }

    /**
     * The winch lifts a Jeep over a bank of 2 blocks: the front wheels go up along the bank, and
     * the rear wheels stay on the floor of the hole. The nose touches the bank at the end.
     */
    @Test
    void aJeepOnItsCableHasItsNoseUpAndItsRearWheelsOnTheOldGround() {
        for (boolean watched : new boolean[] {false, true}) {
            BodyMotion motion = new BodyMotion();
            BodyMotion.Tick tick = VehicleBonesTest.standing();
            tick.pitchComesLate = watched;
            motion.step(VehicleKind.JEEP, tick, pose -> tilt(pose, 0.0, 0.0));
            double middle = 0.0;
            for (int i = 1; i <= 50; i++) {
                tick.count = i;
                tick.oldY = tick.y;
                tick.y = Math.min(2.0, 0.05 * i);
                tick.air = true;
                tick.hangs = true;
                tick.stands = i > 40;
                tick.airPitch = Math.toDegrees(Math.asin(tick.y / 3.37));
                motion.step(VehicleKind.JEEP, tick, BodyMotionTest::noGround);

                double nowMiddle = tick.y + motion.height();
                double half = 3.37 / 2.0 * Math.sin(Math.toRadians(motion.pitchDegrees()));
                assertEquals(0.0, nowMiddle - half, 0.12, "the rear wheels, tick " + i);
                assertEquals(tick.y, nowMiddle + half, 0.12, "the front wheels, tick " + i);
                assertEquals(middle, nowMiddle, 0.1, "the middle jumps in tick " + i);
                middle = nowMiddle;
            }
            assertEquals(36.4, motion.pitchDegrees(), 0.1);
        }
    }

    /** The angle of a slope of 1 in 2 is 26.6 degrees. */
    @Test
    void threeTicksAfterItsLastWheelsAreOnASlopeOfOneInTwoTheJeepHasItsAngle() {
        for (double speed : new double[] {5.0, 14.0, 28.0}) {
            Ride ride = new Ride(VehicleKind.JEEP, Land.SLABS, speed, 0.0, -4.0, 0.0F, false);
            int ticksOnSlope = 0;
            while (ticksOnSlope < 3) {
                ride.drive();
                // The rear axle is 1.69 behind the middle, and the slope begins at 0.
                ticksOnSlope += ride.z > 2.2 ? 1 : 0;
            }
            assertEquals(26.6, ride.motion.pitchDegrees(), 2.5, ride::table);
        }
    }

    /**
     * Another player sees a command take a car 20 blocks up. The game draws that way in 3 ticks.
     */
    @Test
    void aTeleportedCarStandsOnItsNewGroundAFewTicksLater() {
        BodyMotion motion = new BodyMotion();
        BodyMotion.Tick tick = VehicleBonesTest.standing();
        motion.step(VehicleKind.JEEP, tick, pose -> tilt(pose, 0.0, 0.0));
        double[] places = {6.7, 13.3, 20.0, 20.0, 20.0, 20.0};
        for (double place : places) {
            tick.count++;
            tick.oldY = tick.y;
            tick.y = place;
            boolean there = place == 20.0;
            motion.step(
                    VehicleKind.JEEP,
                    tick,
                    pose -> {
                        if (there) {
                            tilt(pose, 0.0, 0.0);
                        } else {
                            noGround(pose);
                        }
                    });
            assertTrue(Math.abs(motion.height()) <= 1.5 + ROUNDING, "at " + place);
        }
        assertEquals(0.0, motion.height(), ROUNDING);
    }

    /** In the first tick of a new driver his car can say that it stands. */
    @Test
    void aHandOverToAnotherDriverDoesNotRockTheBody() {
        BodyMotion motion = new BodyMotion();
        BodyMotion.Tick tick = VehicleBonesTest.standing();
        double most = 0.0;
        for (int i = 0; i < 40; i++) {
            tick.count = i;
            tick.way = 0.5;
            tick.speed = i == 20 ? 0.0 : 10.0;
            tick.handedOver = i >= 20 && i < 23;
            motion.step(VehicleKind.JEEP, tick, pose -> tilt(pose, 0.0, 0.0));
            most = Math.max(most, Math.abs(motion.springs().noseRadians()));
        }
        assertEquals(0.0, most, 1.0E-6);
    }

    /** The aim of a rider does not tremble with the engine. */
    @Test
    void theRidersSitInAPoseWithoutTheShakeOfTheEngine() {
        BodyMotion motion = new BodyMotion();
        BodyMotion.Tick tick = VehicleBonesTest.standing();
        tick.engineOn = true;
        double most = 0.0;
        for (int i = 0; i < 40; i++) {
            tick.count = i;
            motion.step(VehicleKind.JEEP, tick, pose -> tilt(pose, 0.0, 0.0));
            assertEquals(1.14, seatUp(motion.seatPose()), 1.0E-6);
            most = Math.max(most, Math.abs(seatUp(motion.pose(1.0F)) - 1.14));
        }
        assertTrue(most > 0.002, "the drawn body shakes");
    }

    private static double seatUp(BodyMotion.Pose pose) {
        return RiderPose.placeOf(pose, -0.43, 0.57, 1.14, 0.0F).y;
    }

    private static void tilt(GroundPose pose, double pitch, double roll) {
        VehicleBonesTest.tilted(VehicleKind.JEEP, pose, pitch, roll);
    }

    private static void noGround(GroundPose pose) {
        double none = Double.NaN;
        VehicleBonesTest.onHeights(VehicleKind.JEEP, pose, none, none, none, none);
    }
}
