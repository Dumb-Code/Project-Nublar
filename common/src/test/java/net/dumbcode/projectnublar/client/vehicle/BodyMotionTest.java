package net.dumbcode.projectnublar.client.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.ToDoubleBiFunction;
import java.util.function.ToDoubleFunction;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.dumbcode.projectnublar.entity.vehicle.rule.BodySprings;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarInput;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarModel;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarState;
import net.dumbcode.projectnublar.entity.vehicle.rule.Footprint;
import net.dumbcode.projectnublar.entity.vehicle.rule.GroundPose;
import net.dumbcode.projectnublar.entity.vehicle.rule.LashRule;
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
        /** The ramp of stairs, and nothing behind its upper end. */
        STEEP_JUMP(8.0) {
            @Override
            double top(int z) {
                return z < 8 ? STAIRS.top(z) : 0.0;
            }

            @Override
            double mean(int x, int z) {
                return z < 8 ? STAIRS.mean(x, z) : 0.0;
            }
        },
        /** The jump of the scene in the game: a ramp of slabs, 2 blocks high. */
        LOW_JUMP(2.0) {
            @Override
            double top(int z) {
                return z < 4 ? 0.5 * (z + 1) : 0.0;
            }
        },
        /** The same, 3 blocks high. */
        HIGH_JUMP(3.0) {
            @Override
            double top(int z) {
                return z < 6 ? 0.5 * (z + 1) : 0.0;
            }
        },
        /** A causeway of one block. */
        KERB(1.0) {
            @Override
            double top(int z) {
                return 1.0;
            }
        },
        /** As the ramps of the scene in the game: 2 blocks high, with room beside the vehicle. */
        LOW_SLABS(2.0, 6) {
            @Override
            double top(int z) {
                return SLABS.top(z);
            }
        },
        LOW_BLOCKS(2.0, 6) {
            @Override
            double top(int z) {
                return BLOCKS.top(z);
            }
        },
        LOW_STAIRS(2.0, 6) {
            @Override
            double top(int z) {
                return STAIRS.top(z);
            }

            @Override
            double mean(int x, int z) {
                double top = highest(x, z);
                return top > 0.0 && z < 2 ? top - 0.25 : top;
            }
        };

        private final double end;
        private final int halfWidth;

        Land(double end) {
            this(end, HALF_WIDTH);
        }

        Land(double end, int halfWidth) {
            this.end = end;
            this.halfWidth = halfWidth;
        }

        abstract double top(int z);

        double highest(int x, int z) {
            boolean beside = x < -halfWidth || x >= halfWidth || z < 0;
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
            double gap,
            double[] riders,
            double sunk,
            double inBlocks,
            double viewPitch) {}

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

        /** The keys that the driver holds in the air, as {@link CarInput} counts them. */
        private int keysInTheAir;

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

        /** Reads the ground for the car itself, or deeper for its picture. */
        private GroundPose groundPose(WheelGround reader, GroundPose out, Vec3 place) {
            double deepest = kind == VehicleKind.TRUCK ? 10.45 : 5.49;
            double lowest = place.y - (reader == wheels ? deepest : kind.spec().length() / 2.0);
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

        /**
         * Drives on until the car itself turns no more in its jump: a wheel is down, or its nose.
         */
        void driveWhileItTurns(int mostTicks) {
            for (int i = 0; i < mostTicks && !car.touched; i++) {
                drive();
                if (car.airPitch <= CarModel.LOWEST_PITCH) {
                    return;
                }
            }
        }

        /** Drives one tick, as {@code VehicleDrive} does it, at an even speed. */
        void drive() {
            Vec3 from = new Vec3(x, y, z);
            boolean stood = car.standing;
            car.speed = speed;
            CarModel.step(
                    car,
                    CarInput.ofBits(car.airTicks > 0 ? keysInTheAir : 0),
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
            motion.step(
                    kind,
                    tick,
                    pose -> {
                        groundPose(wheels, pose, place);
                        Arrays.setAll(motion.wheelTops(), wheels::top);
                    });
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
                            gapToTheDrawnHead(middle),
                            eyesOfTheRiders(),
                            deepestTyre(this::smoothGround),
                            deepestTyre(this::blocksUnder),
                            pitchOfTheView()));
        }

        /** Returns the pitch in degrees with which the camera of the driver tilts, no springs. */
        private double pitchOfTheView() {
            BodyMotion.Pose pose = motion.drawnPose(1.0F);
            double springs = pose.bodyPitch() - pose.groundPitch();
            return Math.toDegrees(pose.viewPitch() - springs);
        }

        /** Returns the height in the world of the eyes of each rider's entity. */
        private double[] eyesOfTheRiders() {
            double[] eyes = new double[kind.spec().seats().size()];
            for (int seat = 0; seat < eyes.length; seat++) {
                VehicleSpec.Point place = kind.spec().seats().get(seat);
                double up = place.up() + 1.02;
                eyes[seat] =
                        drawnY
                                + RiderPose.placeOf(
                                                motion.seatPose(),
                                                place.forward(),
                                                place.left(),
                                                up,
                                                yaw)
                                        .y;
            }
            return eyes;
        }

        /** Returns how deep the deepest tyre is drawn in a ground, 0 when none is in it. */
        private double deepestTyre(ToDoubleBiFunction<Integer, Vec3> ground) {
            if (tick.air) {
                return 0.0;
            }
            double deepest = 0.0;
            for (int wheel = 0; wheel < kind.spec().wheelCount(); wheel++) {
                Vec3 low =
                        RiderPose.placeOf(
                                        motion.seatPose(),
                                        kind.spec().wheelForward()[wheel],
                                        kind.spec().wheelLeft()[wheel],
                                        0.0,
                                        yaw)
                                .add(drawnX, drawnY + motion.wheelOffset(wheel), drawnZ);
                deepest = Math.max(deepest, ground.applyAsDouble(wheel, low) - low.y);
            }
            return deepest;
        }

        /** Returns the even ground of a wheel in the world, or a very low one when it has none. */
        private double smoothGround(int wheel, Vec3 low) {
            return motion.groundOfWheel(wheel);
        }

        /** Returns the top of the blocks under a place; a block above the tyre is a wall. */
        private double blocksUnder(int wheel, Vec3 low) {
            double top = land.mean((int) Math.floor(low.x), (int) Math.floor(low.z));
            return top > low.y + 1.2 ? low.y : top;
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

        /** Returns the largest step down from one tick to the next, below 0. */
        double deepestStep(ToDoubleFunction<Seen> number) {
            double deepest = 0.0;
            for (int i = 1; i < seen.size(); i++) {
                deepest = Math.min(deepest, stepAt(number, i));
            }
            return deepest;
        }

        /** Returns for how many ticks in a row a number is above a limit, at most. */
        int longestAbove(ToDoubleFunction<Seen> number, double limit) {
            int longest = 0;
            int ticks = 0;
            for (Seen moment : seen) {
                ticks = number.applyAsDouble(moment) > limit ? ticks + 1 : 0;
                longest = Math.max(longest, ticks);
            }
            return longest;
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

        /** Returns the largest turn of the pitch in a tick, from the first tick in the air on. */
        double largestTurnAfterAFlight() {
            double largest = 0.0;
            boolean flew = false;
            for (int i = 1; i < seen.size(); i++) {
                flew |= seen.get(i - 1).air;
                if (flew) {
                    double turn = seen.get(i).pitch - seen.get(i - 1).pitch;
                    largest = Math.max(largest, Math.abs(turn));
                }
            }
            return largest;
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

        /**
         * Returns the most by which the turn of the nose changes from one tick to the next, from
         * the take-off to the first touch. For another player the flight begins while he still sees
         * the car drive up the ramp, so there the first tick counts only as the start.
         */
        double largestJumpOfTheTurnInTheAir() {
            double largest = 0.0;
            for (int i = 2; i < seen.size(); i++) {
                if (seen.get(i).air && (!watched || seen.get(i - 1).air)) {
                    double change = stepAt(Seen::pitch, i) - stepAt(Seen::pitch, i - 1);
                    largest = Math.max(largest, Math.abs(change));
                }
            }
            return largest;
        }

        /**
         * Returns the smallest turn of the nose in one direction in some ticks of the flight; below
         * 0 it turned the other way.
         *
         * @param way 1 for up and -1 for down
         * @param from the first tick of the flight that counts, from 1
         * @param to the last one
         */
        double leastTurnInTheAir(double way, int from, int to) {
            double least = Double.POSITIVE_INFINITY;
            int ticks = 0;
            for (int i = 1; i < seen.size(); i++) {
                ticks = seen.get(i).air ? ticks + 1 : 0;
                if (ticks >= from && ticks <= to) {
                    least = Math.min(least, way * stepAt(Seen::pitch, i));
                }
            }
            return least;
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
        // A ramp turns a fast car as fast as it lifts its axles, one after the other.
        double way = Math.toDegrees(ride.speed / 20.0 / ride.kind.spec().wheelbase());
        boolean truck = ride.kind == VehicleKind.TRUCK;
        double share = truck ? 1.25 : 0.7;
        double mostPitch = Math.max(MOST_TURN, share * way) + ROUNDING;
        assertTrue(ride.largestStep(Seen::pitch) <= mostPitch, ride::table);
        // The camera of the driver tilts more calmly.
        assertTrue(ride.largestStep(Seen::viewPitch) <= MOST_TURN + ROUNDING, ride::table);
        assertTrue(ride.largestStep(Seen::roll) <= MOST_TURN + ROUNDING, ride::table);
        // The nose sinks by 1.26 degrees per tick in the air, and a landing lifts it at once.
        assertTrue(ride.largestJerk(Seen::pitch) <= 1.27, ride::table);
        assertTrue(ride.largestJerk(Seen::roll) <= 1.16, ride::table);
        assertTrue(ride.largestTurnAfterAFlight() <= MOST_TURN + ROUNDING, ride::table);
        assertTrue(ride.largestJerk(Seen::height) <= 0.15, ride::table);

        // The fall from 8 blocks ends with 0.8 in a tick; a ramp at 20 blocks per second rises
        // by 1. The camera and the seat also turn with the body, 2.4 blocks from the middle.
        double most = Math.max(0.8, ride.speed / 20.0 + 0.5) + ROUNDING;
        assertTrue(ride.largestStep(Seen::height) <= most, ride::table);
        assertTrue(ride.largestStep(Seen::eye) <= most + 0.25, ride::table);
        assertTrue(ride.largestStep(Seen::seat) <= most + 0.25, ride::table);

        for (int wheel = 0; wheel < ride.kind.spec().wheelCount(); wheel++) {
            int number = wheel;
            // The ground pushes a wheel up as fast as it comes; down it goes evenly.
            double mostUp = Math.max(0.1, 0.4 * ride.speed / 20.0) + ROUNDING;
            assertTrue(ride.largestStep(seen -> seen.wheels[number]) <= mostUp, ride::table);
            assertTrue(ride.deepestStep(seen -> seen.wheels[number]) >= -0.1 - ROUNDING);
        }
        assertTrue(ride.largestStart(Seen::roll) <= 1.6 + ROUNDING, ride::table);
        for (Seen moment : ride.seen) {
            // A rider sees the car from where he is drawn, also between two ticks. In a fast turn
            // of the pitch his straight way between them leaves the arc: by 0.028 in a Jeep, and by
            // 0.048 in a truck at 28; the top speed of a truck is 20.
            assertTrue(moment.gap < (truck && ride.speed > 20.0 ? 0.05 : 0.03), ride::table);
            // Only the landing presses the springs, never an edge under a wheel. Another player
            // hears of the landing while he still sees the car a block above the ground.
            assertTrue(moment.y < 2.0 || Math.abs(moment.lift) < 0.04, ride::table);
        }
    }

    /**
     * The rides of the scene in the game: off the side of a ramp of 2 blocks at 10 degrees, at a
     * third, two thirds and all of the top speed. The slabs come at another moment in each.
     */
    private static List<Ride> ridesOffALowRamp() {
        List<Ride> rides = new ArrayList<>();
        for (VehicleKind kind : VehicleKind.values()) {
            double top = kind == VehicleKind.TRUCK ? 20.0 : 28.0;
            double inside = 6.0 - kind.spec().bodyWidth() / 2.0 - 0.6;
            for (Land land : List.of(Land.LOW_SLABS, Land.LOW_STAIRS, Land.LOW_BLOCKS)) {
                for (double speed : new double[] {top / 3.0, top * 2.0 / 3.0, top}) {
                    for (int side = -1; side <= 1; side += 2) {
                        for (double z = -4.0; z > -5.0; z -= 0.25) {
                            float yaw = side * -10.0F;
                            Ride ride = new Ride(kind, land, speed, side * inside, z, yaw, false);
                            ride.drive((int) (560.0 / speed) + 40);
                            rides.add(ride);
                        }
                    }
                }
            }
        }
        return rides;
    }

    /**
     * The front wheels of the truck are over the edge while its rear ones still climb. The body
     * turns about them then. It went up as a whole, and the driver by 0.5 block in one tick.
     */
    @Test
    void overTheSideOfALowRampNoRiderHopsAndFallsBack() {
        for (Ride ride : ridesOffALowRamp()) {
            assertTrue(ride.largestJerk(Seen::eye) <= 0.15, ride::table);
            assertTrue(ride.largestJerk(Seen::height) <= 0.1 + ROUNDING, ride::table);
            for (int seat = 0; seat < ride.kind.spec().seats().size(); seat++) {
                int number = seat;
                assertTrue(ride.largestJerk(seen -> seen.riders[number]) <= 0.18, ride::table);
            }
        }
    }

    /** A step is up to a block high, and the tyres cut its corner on the way over it. */
    @Test
    void upARampAndOffItsSideNoTyreIsDrawnDeepInIt() {
        List<Ride> rides = ridesOffALowRamp();
        for (VehicleKind kind : VehicleKind.values()) {
            for (Land land : List.of(Land.LOW_SLABS, Land.LOW_STAIRS, Land.LOW_BLOCKS)) {
                for (double speed : new double[] {3.0, 10.0, 20.0, 28.0}) {
                    Ride ride = new Ride(kind, land, speed, 0.0, -4.0, 0.0F, false);
                    ride.drive((int) (560.0 / speed) + 40);
                    rides.add(ride);
                }
            }
        }
        for (Ride ride : rides) {
            // The tyres of a Jeep may be 0.15 deeper than those of a truck.
            boolean truck = ride.kind == VehicleKind.TRUCK;
            assertEquals(0, ride.longestAbove(Seen::sunk, truck ? 0.2 : 0.32), ride::table);
            assertTrue(ride.longestAbove(Seen::sunk, 0.25) <= 1, ride::table);
            int most = ride.land == Land.LOW_BLOCKS ? 5 : 3;
            assertTrue(ride.longestAbove(Seen::inBlocks, 0.25) <= most, ride::table);
        }
    }

    /**
     * Straight up a stair ramp of 45 degrees and 8 blocks, and over its top. The rear wheels are
     * more than half a length below the vehicle's place there. Without their ground the car was
     * drawn flat in the ramp, and swung up at its top.
     */
    @Test
    void upALongSteepRampTheCarLiesOnItAndTheDriverDoesNotHopAtItsTop() {
        for (VehicleKind kind : VehicleKind.values()) {
            double top = kind == VehicleKind.TRUCK ? 20.0 : 28.0;
            for (double speed : new double[] {top * 2.0 / 3.0, top}) {
                for (double z = -4.0; z > -5.0; z -= 0.05) {
                    Ride ride = new Ride(kind, Land.STAIRS, speed, 0.0, z, 0.0F, false);
                    ride.drive((int) (560.0 / speed));
                    assertTrue(ride.largestJerk(Seen::eye) <= 0.15, ride::table);
                    double steepest = ride.seen.stream().mapToDouble(Seen::pitch).max().orElse(0);
                    assertTrue(steepest > 40.0, ride::table);
                    assertTrue(ride.largestStep(Seen::viewPitch) <= 4.9 + ROUNDING, ride::table);
                }
            }
        }
    }

    /**
     * Up a stair ramp at 45 degrees, and off its side. Another player sees the car a little late,
     * and its lowest wheel is then further below it than its ground is looked for.
     */
    @Test
    void anotherPlayerSeesACarOnASteepRampAndNotInIt() {
        for (VehicleKind kind : VehicleKind.values()) {
            for (double x : new double[] {-2.53, -1.66, -0.79}) {
                for (double z : new double[] {-4.6, -4.4, -4.2}) {
                    Ride ride = new Ride(kind, Land.STAIRS, 9.33, x, z, -20.0F, true);
                    ride.drive(100);
                    assertTrue(ride.longestAbove(Seen::sunk, 0.25) <= 1, ride::table);
                    assertEquals(0, ride.longestAbove(Seen::sunk, 1.0), ride::table);
                }
            }
        }
    }

    /**
     * On a high ramp the vehicle's place goes up and down by a slab or a stair from tick to tick
     * while its body lies on the edge with no wheel on the ground. The model hopped with it.
     */
    @Test
    void overTheSideOfAHighRampTheModelDoesNotHopWithThePlaceOfTheVehicle() {
        Ride jeep = new Ride(VehicleKind.JEEP, Land.SLABS, 9.33, 1.519, -4.7, -10.0F, false);
        jeep.drive(100);
        assertTrue(jeep.largestJerk(Seen::height) <= 0.1 + ROUNDING, jeep::table);
        assertTrue(jeep.largestStep(Seen::eye) <= 0.6, jeep::table);

        Ride truck = new Ride(VehicleKind.TRUCK, Land.STAIRS, 6.67, 0.889, -4.4, -20.0F, false);
        truck.drive(124);
        assertTrue(truck.largestJerk(Seen::height) <= 0.1 + ROUNDING, truck::table);
        assertTrue(truck.largestStep(Seen::eye) <= 0.8, truck::table);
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

    /**
     * A car that lies across a ditch has no wheel on the ground, and to another player it seems to
     * slide off. Its nose sank by 49 degrees while it drove along the ditch.
     */
    @Test
    void aCarAcrossADitchSinksForAFewTicksAndStaysThere() {
        for (boolean watched : new boolean[] {false, true}) {
            BodyMotion motion = new BodyMotion();
            BodyMotion.Tick tick = VehicleBonesTest.standing();
            tick.pitchComesLate = watched;
            tick.way = 0.2;
            motion.step(VehicleKind.JEEP, tick, pose -> tilt(pose, 0.0, 0.0));
            tick.slidesOff = true;
            for (int i = 1; i < 80; i++) {
                tick.count = i;
                motion.step(VehicleKind.JEEP, tick, BodyMotionTest::noGround);
            }
            assertEquals(watched ? -2.52 : -7.56, motion.pitchDegrees(), 0.05);
            assertEquals(watched ? -0.2 : -0.6, motion.height(), 0.01);
        }
    }

    /**
     * It fell from a ledge 10 blocks up. The top of the ledge is still beside its rear wheels, and
     * that is not the ground on which it comes down.
     */
    @Test
    void afterAFallOverASideTheBodyComesLevelOnceAWheelIsOnTheLowGround() {
        BodyMotion motion = new BodyMotion();
        BodyMotion.Tick tick = slidOff(motion);
        for (int i = 0; i < 6; i++) {
            fallOn(motion, tick, 0.2, 10.0);
        }
        assertEquals(-12.0, motion.pitchDegrees(), 0.01);
        assertEquals(20.0, motion.rollDegrees(), 0.01);

        int ticks = 0;
        while (motion.pitchDegrees() < -11.9) {
            fallOn(motion, tick, 0.2, 8.0);
            ticks++;
            assertTrue(ticks < 12, "it does not come level");
        }
        assertTrue(ticks > 3, "it came level above the ground");
        for (int i = 0; i < 5; i++) {
            fallOn(motion, tick, 0.2, 8.0);
        }
        assertEquals(0.0, motion.pitchDegrees(), 0.01);
        assertEquals(0.0, motion.rollDegrees(), 0.01);
    }

    /**
     * On its way over the side a wheel brushed the slope of the ramp, which is lower than the edge.
     * The model took that for the ground and kept its tilt for the whole fall.
     */
    @Test
    void aWheelThatOnlyBrushesTheRampDoesNotHoldTheTiltOfTheFall() {
        BodyMotion motion = new BodyMotion();
        BodyMotion.Tick tick = slidOff(motion);
        tick.airPitch = 0.0;
        for (int i = 0; i < 6; i++) {
            fallOn(motion, tick, 0.2, 9.0);
        }
        double brushed = motion.rollDegrees();
        assertTrue(brushed < 19.0, "no wheel has touched the slope");
        tick.airPitch = -12.0;
        for (int i = 0; i < 6; i++) {
            fallOn(motion, tick, 0.2, 0.0);
        }
        assertEquals(-12.0, motion.pitchDegrees(), 0.01);
    }

    /** The picture must forget the ledge, or the next jump over a ramp would level out too. */
    @Test
    void aJumpAfterAFallOverASideKeepsItsTiltUntilItLands() {
        BodyMotion motion = new BodyMotion();
        BodyMotion.Tick tick = slidOff(motion);
        fallOn(motion, tick, 2.0, 8.0);
        tick.air = false;
        tick.stands = true;
        tick.leansOver = false;
        for (int i = 0; i < 20; i++) {
            fallOn(motion, tick, 0.0, 8.0);
        }
        assertEquals(0.0, motion.pitchDegrees(), 0.01);

        tick.air = true;
        tick.stands = false;
        for (int i = 0; i < 6; i++) {
            fallOn(motion, tick, -0.3, 8.0);
        }
        // Its nose is on the ground at the end, and the vehicle's place is still above it.
        for (int i = 0; i < 8; i++) {
            fallOn(motion, tick, 0.2, 8.0);
        }
        assertEquals(-12.0, motion.pitchDegrees(), 0.01);
        assertEquals(20.0, motion.rollDegrees(), 0.01);
    }

    /** Returns the first tick of a flight that began over a side edge 10 blocks up. */
    private static BodyMotion.Tick slidOff(BodyMotion motion) {
        BodyMotion.Tick tick = VehicleBonesTest.standing();
        tick.y = 10.0;
        tick.oldY = 10.0;
        motion.step(VehicleKind.JEEP, tick, pose -> tilt(pose, 0.0, 20.0));
        tick.count++;
        tick.way = 0.5;
        tick.slidesOff = true;
        motion.step(VehicleKind.JEEP, tick, BodyMotionTest::noGround);
        tick.slidesOff = false;
        tick.stands = false;
        tick.air = true;
        tick.leansOver = true;
        tick.airPitch = -12.0;
        tick.airRoll = 20.0;
        return tick;
    }

    /** Lets a car fall on by a way, with the top of the blocks under its wheels at a height. */
    private static void fallOn(BodyMotion motion, BodyMotion.Tick tick, double way, double top) {
        tick.count++;
        tick.oldY = tick.y;
        tick.y -= way;
        motion.step(
                VehicleKind.JEEP,
                tick,
                pose -> {
                    double up = top - tick.y;
                    VehicleBonesTest.onHeights(VehicleKind.JEEP, pose, up, up, up, up);
                    Arrays.fill(motion.wheelTops(), up);
                });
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
     * Off the ends of both ramps, at top speed and at half of it, with no key, with W and with S.
     * The wheels meet the last blocks at another moment from each start place, and in some of them
     * the nose sinks already in the tick before the take-off: it goes on with that turn.
     */
    @Test
    void theDrawnNoseHasNoJerkInAFlight() {
        for (VehicleKind kind : VehicleKind.values()) {
            double top = kind.handling().engine().topSpeed();
            for (Land land : List.of(Land.STEEP_JUMP, Land.JUMP)) {
                for (double speed : new double[] {0.5 * top, top}) {
                    for (int place = 0; place < 28; place++) {
                        assertNoJerkInTheAir(kind, land, speed, -3.0 - 0.05 * place);
                    }
                }
            }
        }
    }

    private static void assertNoJerkInTheAir(
            VehicleKind kind, Land land, double speed, double start) {
        for (int keys : new int[] {0, CarInput.GAS, CarInput.BRAKE}) {
            for (boolean watched : new boolean[] {false, true}) {
                Ride ride = new Ride(kind, land, speed, 0.0, start, 0.0F, watched);
                ride.keysInTheAir = keys;
                ride.drive(100);
                assertTrue(ride.seen.stream().anyMatch(now -> now.air), "it flies");
                assertTrue(ride.largestJumpOfTheTurnInTheAir() <= 0.5 + ROUNDING, ride::table);
            }
        }
    }

    /**
     * With the gas held the nose goes down and with the brake held up, all the time. The turn that
     * it brings along from a short ramp runs out in the first five ticks. The brake lifts the car
     * for ten ticks, and then the nose drops by its own weight. The jump is looked at for as long
     * as the car itself turns: not on its first wheel, and not at its lowest pitch.
     */
    @Test
    void theDrawnNoseNeverSwingsBackInAJump() {
        for (VehicleKind kind : VehicleKind.values()) {
            double top = kind.handling().engine().topSpeed();
            for (Land land : List.of(Land.LOW_JUMP, Land.HIGH_JUMP, Land.JUMP, Land.STEEP_JUMP)) {
                for (double speed : new double[] {0.5 * top, top}) {
                    for (int place = 0; place < 28; place++) {
                        double start = -3.0 - 0.05 * place;
                        Ride gas = new Ride(kind, land, speed, 0.0, start, 0.0F, false);
                        gas.keysInTheAir = CarInput.GAS;
                        gas.driveWhileItTurns(100);
                        assertTrue(gas.leastTurnInTheAir(-1.0, 6, 100) > 0.0, gas::table);

                        Ride brake = new Ride(kind, land, speed, 0.0, start, 0.0F, false);
                        brake.keysInTheAir = CarInput.BRAKE;
                        brake.driveWhileItTurns(100);
                        assertTrue(brake.leastTurnInTheAir(1.0, 6, 10) > 0.0, brake::table);
                    }
                }
            }
        }
    }

    /** The jump of a Jeep lasts 44 ticks here. In the first half the nose finds its pitch. */
    @Test
    void theDrawnNoseComesToThePitchOfTheCarInAFlight() {
        for (int keys : new int[] {0, CarInput.GAS, CarInput.BRAKE}) {
            Ride ride = new Ride(VehicleKind.JEEP, Land.STEEP_JUMP, 28.0, 0.0, -3.0, 0.0F, false);
            ride.keysInTheAir = keys;
            while (ride.car.airTicks < 22) {
                ride.drive();
            }
            for (int tick = 0; tick < 22; tick++) {
                assertEquals(ride.car.airPitch, ride.motion.pitchDegrees(), 0.1, ride::table);
                ride.drive();
            }
        }
    }

    /** The drawn nose is still on its way down when the car lands. Only the car's pitch counts. */
    @Test
    void theLandingIsJudgedByTheModelsPitchAsBefore() {
        for (double pitch : new double[] {-31.0, -29.0}) {
            Ride ride = new Ride(VehicleKind.JEEP, Land.STEEP_JUMP, 28.0, 0.0, -3.0, 0.0F, false);
            ride.keysInTheAir = CarInput.GAS;
            while (ride.car.airTicks < 6) {
                ride.drive();
            }
            ride.car.airPitch = pitch;
            assertTrue(ride.motion.pitchDegrees() > 30.0, ride::table);
            boolean bad = CarModel.land(ride.car, VehicleKind.JEEP.handling(), 0.0, 0.0);
            assertEquals(pitch < -30.0, bad);
            assertEquals(bad ? 14.0 : 28.0, ride.car.speed, ROUNDING);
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

    /**
     * Another player comes near while a Jeep is in a long jump, 3 blocks over flat ground. The
     * first packets tell him its tilt.
     */
    @Test
    void aCarThatComesIntoViewInItsFlightIsTiltedInTheAirFromTheFirstTickOn() {
        BodyMotion motion = new BodyMotion();
        BodyMotion.Tick tick = comesIntoView(-30.0, 15.0);
        tick.y = 67.0;
        for (int i = 0; i < 6; i++) {
            tick.count = i;
            tick.oldY = tick.y;
            tick.y -= i == 0 ? 0.0 : 0.2;
            motion.step(
                    VehicleKind.JEEP,
                    tick,
                    pose ->
                            VehicleBonesTest.onHeights(
                                    VehicleKind.JEEP, pose, -3.0, -3.0, -3.0, -3.0));
            for (float part = 0.0F; part <= 1.0F; part += 0.5F) {
                BodyMotion.Pose pose = motion.pose(part);
                String when = "tick " + i + " and " + part;
                assertEquals(-30.0, Math.toDegrees(pose.groundPitch()), ROUNDING, when);
                assertEquals(0.0, pose.height(), ROUNDING, when);
            }
            assertEquals(15.0, motion.rollDegrees(), ROUNDING);
        }
    }

    /** The nose is up by 20 degrees, so the middle is 3.37 / 2 x sin 20 below the front wheels. */
    @Test
    void aJeepThatComesIntoViewOnItsCableHangsThereFromTheFirstTickOn() {
        BodyMotion motion = new BodyMotion();
        BodyMotion.Tick tick = comesIntoView(20.0, 0.0);
        tick.hangs = true;
        for (int i = 0; i < 6; i++) {
            tick.count = i;
            motion.step(VehicleKind.JEEP, tick, BodyMotionTest::noGround);
            assertEquals(20.0, motion.pitchDegrees(), ROUNDING, "tick " + i);
            assertEquals(-0.5763, motion.height(), 0.001, "tick " + i);
        }
    }

    /** Returns a tick of another player's car that is off the ground. */
    private static BodyMotion.Tick comesIntoView(double pitch, double roll) {
        BodyMotion.Tick tick = VehicleBonesTest.standing();
        tick.stands = false;
        tick.air = true;
        tick.pitchComesLate = true;
        tick.airPitch = pitch;
        tick.airRoll = roll;
        return tick;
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

    /**
     * On the deck of a truck on a hill. The Jeep comes into the tilt in half a second. Then each of
     * its points is where the drawn deck has it, also when the Jeep looks to the rear or stands at
     * a slant.
     */
    @Test
    void aLashedJeepTakesThePitchAndRollOfItsTruck() {
        BodyMotion truck = new BodyMotion();
        BodyMotion.Tick stands = VehicleBonesTest.standing();
        for (int i = 0; i < 40; i++) {
            stands.count = i;
            truck.step(
                    VehicleKind.TRUCK,
                    stands,
                    pose -> VehicleBonesTest.tilted(VehicleKind.TRUCK, pose, 12.0, 5.0));
        }
        for (float yaw : new float[] {0.0F, 180.0F, 30.0F}) {
            LashRule.Place place = new LashRule.Place(-6.0F, 0.2F, 1.94F, yaw);
            BodyMotion jeep = new BodyMotion();
            BodyMotion.Tick tick = VehicleBonesTest.standing();
            jeep.step(VehicleKind.JEEP, tick, pose -> tilt(pose, 0.0, 0.0));
            double last = 0.0;
            for (int i = 1; i <= 20; i++) {
                tick.count = i;
                jeep.standOn(truck, place);
                jeep.step(VehicleKind.JEEP, tick, pose -> tilt(pose, 0.0, 0.0));
                double pitch = Math.toDegrees(jeep.pose(1.0F).groundPitch());
                assertTrue(Math.abs(pitch - last) < 2.0, "it jumps to " + pitch + " at " + i);
                last = pitch;
            }
            assertOnTheDeck(truck, jeep, place);
            if (yaw == 0.0F) {
                BodyMotion.Pose below = truck.pose(1.0F);
                assertTrue(below.bodyPitch() > Math.toRadians(10.0), "the truck is on a hill");
                assertTrue(below.bodyRoll() > Math.toRadians(4.0), "it leans to the left");
                BodyMotion.Pose pose = jeep.pose(1.0F);
                assertEquals(below.bodyPitch(), pose.bodyPitch(), 1.0E-4);
                assertEquals(below.bodyRoll(), pose.bodyRoll(), 1.0E-4);
                assertEquals(below.viewPitch(), pose.viewPitch(), 1.0E-4);
            }
        }
    }

    /** Checks the hood and the four seats of a Jeep against the same points on the truck. */
    private static void assertOnTheDeck(BodyMotion truck, BodyMotion jeep, LashRule.Place place) {
        List<VehicleSpec.Point> points = new ArrayList<>(VehicleSpec.JEEP.seats());
        points.add(new VehicleSpec.Point(2.5, 0.0, 1.5));
        for (VehicleSpec.Point point : points) {
            Vec3 onJeep =
                    RiderPose.placeOf(
                                    jeep.pose(1.0F),
                                    point.forward(),
                                    point.left(),
                                    point.up(),
                                    place.yaw())
                            .add(place.x(0.0, 0.0), place.up(), place.z(0.0, 0.0));
            double left = VehicleSpec.offsetX(point.forward(), point.left(), place.yaw());
            double forward = VehicleSpec.offsetZ(point.forward(), point.left(), place.yaw());
            Vec3 onTruck =
                    RiderPose.placeOf(
                            truck.pose(1.0F),
                            place.forward() + forward,
                            place.left() + left,
                            place.up() + point.up(),
                            0.0F);
            assertEquals(0.0, onJeep.distanceTo(onTruck), 1.0E-4, point + " at " + place);
        }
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
