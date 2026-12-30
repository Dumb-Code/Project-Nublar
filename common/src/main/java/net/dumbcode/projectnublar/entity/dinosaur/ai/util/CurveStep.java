package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import org.jetbrains.annotations.Nullable;

/**
 * The one calculation of turn and speed of a walking body (F2.2, rule 6). The planner plays a turn
 * ahead with it, and the control moves the body with it, so what is planned is what moves.
 *
 * <p>A body turns only by the way that it makes: the turn of a tick is the way of the tick times
 * the bend, and the bend is never more than 1 ÷ the radius of the smallest circle.
 *
 * <p>Yaw is Minecraft's, but in radians: 0 looks to +z, and it grows clockwise seen from above, so
 * a quarter turn looks to -x. It is never wrapped here. Speeds are in blocks per tick, ways in
 * blocks, bends in 1/blocks.
 *
 * <p>Pure and stateless. A call makes no object but the one that it returns and, for a curve onto a
 * line, one {@link LineTurn} for all its ticks.
 */
public final class CurveStep {

    /** The bend goes from straight to full over this share of the radius (design, "Turn"). */
    private static final double EASE_RADII = 0.4;

    /** The speed on each side of a change of direction: 0.2 blocks per second (design). */
    private static final double CHANGE_SPEED = 0.01;

    /** The most that a curve may turn in all (task W7). More is a circle round the place. */
    private static final double MOST_TURN = Math.toRadians(350);

    /** How far a body may be from its line at the end, in radians and blocks (task W7, a guess). */
    private static final double LINE_ANGLE = Math.toRadians(3);

    private static final double LINE_BLOCKS = 0.25;

    /** This near to its place, in blocks, a body no longer corrects its heading (a guess). */
    private static final double NEAR_BLOCKS = 0.25;

    /**
     * The turn onto a line is planned this much wider than it must be, to correct in (a guess).
     * With no such room a few lines get no curve at a run.
     */
    private static final double LINE_ROOM = 1.05;

    /** A body on the turn onto its line is at most this far off that turn, in radians (a guess). */
    private static final double ON_LINE_TURN = 0.6;

    /**
     * A smaller heading error, in radians, is only the rounding of a real body: its yaw is a float.
     * It goes straight on with it. A body that corrected it would never quite stop turning, and its
     * trunk would need room beside a straight way.
     */
    private static final double ROUNDING_TURN = 1.0E-5;

    /**
     * An error that is surely smaller than {@link #ROUNDING_TURN}: with this one a play needs no
     * exact angle. The tenth between them is far more than the rounding of a yaw.
     */
    private static final double SURELY_STRAIGHT = 0.9 * ROUNDING_TURN;

    /** Below this heading error, in radians, the way left is the straight one (a guess). */
    private static final double STRAIGHT_ERROR = 0.1;

    /** Halvings in the search for the bend onto a line: to a millionth of the full bend. */
    private static final int BEND_HALVINGS = 20;

    private static final double QUARTER = Math.PI / 2;
    private static final double FULL = Math.PI * 2;

    private CurveStep() {
        throw new AssertionError();
    }

    /**
     * What a body can do, as it is now. Backward it never sprints, whatever its order is: there it
     * turns at the calm rate, and it speeds up and brakes as in a calm walk.
     *
     * @param radius the radius of the smallest circle, in blocks, above 0
     * @param calmRate the most turn in a tick of a calm walk, in radians, above 0
     * @param topRate the most turn in a tick of a sprint, in radians, above 0
     * @param speedUp the most that the speed forward rises in a tick, in blocks per tick, above 0
     * @param brake the most that the speed forward falls in a tick, in blocks per tick, above 0
     * @param slowestPace the slowest wanted speed that the planner may ask for, in blocks per tick,
     *     above 0. Starting and braking go below it, but no curve is played longer than its way
     *     takes at this pace
     * @param backSpeedUp the most that the speed backward rises in a tick, as {@code speedUp}
     * @param backBrake the most that the speed backward falls in a tick, as {@code brake}
     */
    public record Limits(
            double radius,
            double calmRate,
            double topRate,
            double speedUp,
            double brake,
            double slowestPace,
            double backSpeedUp,
            double backBrake) {

        /**
         * Checks the limits.
         *
         * @throws IllegalArgumentException if a value that must be above 0 is not
         */
        public Limits {
            boolean isMobile = speedUp > 0 && brake > 0 && slowestPace > 0;
            boolean isMobileBackward = backSpeedUp > 0 && backBrake > 0;
            if (!(radius > 0 && calmRate > 0 && topRate > 0 && isMobile && isMobileBackward)) {
                throw new IllegalArgumentException(
                        "Limits must be above 0: radius %s, rates %s, %s, speeds %s, %s, %s, %s, %s"
                                .formatted(
                                        radius,
                                        calmRate,
                                        topRate,
                                        speedUp,
                                        brake,
                                        slowestPace,
                                        backSpeedUp,
                                        backBrake));
            }
        }

        /** The limits of a calm body: backward it speeds up and brakes as forward. */
        public Limits(
                double radius,
                double calmRate,
                double topRate,
                double speedUp,
                double brake,
                double slowestPace) {
            this(radius, calmRate, topRate, speedUp, brake, slowestPace, speedUp, brake);
        }

        /**
         * Returns the limits of this body in a calm walk, whatever its order is: it speeds up and
         * brakes forward as backward.
         */
        Limits calm() {
            return this.speedUp == this.backSpeedUp && this.brake == this.backBrake
                    ? this
                    : new Limits(
                            this.radius,
                            this.calmRate,
                            this.topRate,
                            this.backSpeedUp,
                            this.backBrake,
                            this.slowestPace);
        }

        /**
         * Returns the way to a stand from a speed, with one tick more in which the body does not
         * brake yet, in blocks.
         *
         * @param speed the speed, in blocks per tick; below 0 is backward
         */
        public double brakingWay(double speed) {
            return speed * speed / (2 * this.brakeAt(speed)) + Math.abs(speed);
        }

        /** Returns the most that the speed rises in a tick in the direction of a speed. */
        private double speedUpAt(double speed) {
            return speed < 0 ? this.backSpeedUp : this.speedUp;
        }

        /** Returns the most that a speed falls in a tick. */
        private double brakeAt(double speed) {
            return speed < 0 ? this.backBrake : this.brake;
        }

        /** Returns the fullest bend at a speed: the smallest circle, or the rate's wider one. */
        private double fullBend(double speed, boolean isSprint) {
            double rate = isSprint && speed >= 0 ? this.topRate : this.calmRate;
            return Math.min(1 / this.radius, rate / Math.abs(speed));
        }

        /** Returns the change of the bend for each block of way. */
        double easing() {
            return 1 / (EASE_RADII * this.radius * this.radius);
        }
    }

    /**
     * A body on the ground plan.
     *
     * @param x the place, in blocks
     * @param z the place, in blocks
     * @param yaw the heading of the body, in radians
     * @param speed the way of the last tick, in blocks; below 0 it was backward
     * @param bend the bend of the way, in 1/blocks. Above 0 the yaw grows, below 0 it falls,
     *     forward and backward alike
     */
    public record Pose(double x, double z, double yaw, double speed, double bend) {
        /** A push of less than this moves a standing body nowhere else, in blocks (a guess). */
        private static final double PUSH_BLOCKS = 0.05;

        /**
         * Returns whether a body stands at this pose and at another one, but for a small push. One
         * that has just stopped in a curve still has its bend, and other ways than a tick later.
         */
        boolean isSameStand(Pose other) {
            return this.speed == 0
                    && other.speed == 0
                    && this.yaw == other.yaw
                    && this.bend == other.bend
                    && Math.hypot(this.x - other.x, this.z - other.z) < PUSH_BLOCKS;
        }
    }

    /**
     * A planned turn and the stretch behind it, as its numbers. {@link #along} plays it.
     *
     * @param from the pose that it starts from
     * @param placeX the place where it ends, in blocks
     * @param placeZ the place where it ends, in blocks
     * @param lineYaw the yaw that the body has at the end, on the line through the place along that
     *     yaw, in radians; NaN for a place with no line
     * @param wantedSpeed the speed of the walk, in blocks per tick; below 0 the tail goes first
     * @param arriveSpeed the speed at the end, in blocks per tick; only its size counts
     * @param side the side of the first turn: 1 where the yaw grows, -1 where it falls
     * @param isSprint whether the top rate of turn holds, not the calm one
     */
    public record Curve(
            Pose from,
            double placeX,
            double placeZ,
            double lineYaw,
            double wantedSpeed,
            double arriveSpeed,
            int side,
            boolean isSprint) {

        private boolean hasLine() {
            return !Double.isNaN(this.lineYaw);
        }

        private Curve toOtherSide() {
            return new Curve(
                    this.from,
                    this.placeX,
                    this.placeZ,
                    this.lineYaw,
                    this.wantedSpeed,
                    this.arriveSpeed,
                    -this.side,
                    this.isSprint);
        }

        /** Returns the direction in which a body with this yaw goes: backward, that of the tail. */
        private double course(double yaw) {
            return this.wantedSpeed < 0 ? yaw + Math.PI : yaw;
        }

        private double distance(double x, double z) {
            return Math.hypot(this.placeX - x, this.placeZ - z);
        }

        /** Returns how far the end lies ahead of a place along a course, in blocks. */
        private double ahead(double x, double z, double course) {
            return (this.placeX - x) * alongX(course) + (this.placeZ - z) * alongZ(course);
        }
    }

    /**
     * The line of a curve, as the directions along it and to the right of it. They hold on the
     * whole way, so they are worked out once.
     */
    private record Line(double alongX, double alongZ, double rightX, double rightZ) {
        /** Returns the line of a curve, or null for one with no line. */
        static @Nullable Line of(Curve curve) {
            if (!curve.hasLine()) {
                return null;
            }
            double end = curve.course(curve.lineYaw);
            return new Line(
                    CurveStep.alongX(end),
                    CurveStep.alongZ(end),
                    CurveStep.alongX(end + QUARTER),
                    CurveStep.alongZ(end + QUARTER));
        }
    }

    /**
     * The turn onto the line of a curve: its circle on each side of the line. It holds on the whole
     * way too.
     *
     * @param radius the radius of that turn at the wanted speed, in blocks
     * @param ease half the way over which its bend grows, and goes back, in blocks
     * @param runOut the way from where its circle touches the line to the place, in blocks. An
     *     eased turn ends half its easing way behind that point. One step more is left there, so
     *     that a fast body is along the line when it comes to the place, not a tick later
     * @param rightX the middle of the circle on the right of the line
     * @param rightZ the middle of the circle on the right of the line
     * @param leftX the middle of the circle on the left of the line
     * @param leftZ the middle of the circle on the left of the line
     */
    private record LineTurn(
            Line line,
            double radius,
            double ease,
            double runOut,
            double rightX,
            double rightZ,
            double leftX,
            double leftZ) {
        /** Returns the turn onto the line of a curve, or null for one with no line. */
        static @Nullable LineTurn of(Curve curve, Limits limits) {
            Line line = Line.of(curve);
            if (line == null) {
                return null;
            }
            double end = curve.course(curve.lineYaw);
            double radius = LINE_ROOM / fullBend(curve, limits);
            double ease = 1 / (2 * limits.easing() * radius);
            double runOut = ease + Math.abs(curve.wantedSpeed);
            double touchX = curve.placeX - runOut * line.alongX;
            double touchZ = curve.placeZ - runOut * line.alongZ;
            return new LineTurn(
                    line,
                    radius,
                    ease,
                    runOut,
                    touchX + radius * line.rightX,
                    touchZ + radius * line.rightZ,
                    touchX + radius * CurveStep.alongX(end - QUARTER),
                    touchZ + radius * CurveStep.alongZ(end - QUARTER));
        }

        /** Returns the side of the turn: a body on the right of the line turns to the right. */
        int side(Curve curve, double x, double z) {
            return toTheRight(curve, this.line, x, z) < 0 ? 1 : -1;
        }

        double toX(int side, double x) {
            return (side > 0 ? this.rightX : this.leftX) - x;
        }

        double toZ(int side, double z) {
            return (side > 0 ? this.rightZ : this.leftZ) - z;
        }

        /** Returns the course past the circle, whose middle lies so far away. */
        double course(int side, double toX, double toZ, double distance) {
            double aside = Math.min(1, this.radius / distance);
            return courseTo(toX, toZ) - side * Math.asin(aside);
        }
    }

    /** Returns how far to the right of a place the line of a curve lies, in blocks. */
    private static double toTheRight(Curve curve, Line line, double x, double z) {
        return (curve.placeX - x) * line.rightX + (curve.placeZ - z) * line.rightZ;
    }

    /**
     * Returns the pose one tick later. A speed of 0 gives no turn.
     *
     * @param now the pose of the body
     * @param wantedSpeed the speed to go toward, in blocks per tick; below 0 is backward
     * @param wantedBend the bend to go toward, in 1/blocks
     * @param limits what the body can do
     * @param isSprint whether the top rate of turn holds, not the calm one
     */
    public static Pose next(
            Pose now, double wantedSpeed, double wantedBend, Limits limits, boolean isSprint) {
        double speed = nextSpeed(now.speed, wantedSpeed, limits);
        double bend = nextBend(now.bend, wantedBend, speed, limits, isSprint);
        return moved(now, speed, bend);
    }

    /**
     * Returns the next pose of a curve. Its speed is held so that the body comes to the end with
     * the arrive speed, if it can still brake in time.
     *
     * @param curve the curve
     * @param now the pose of the body, on the curve
     * @param limits what the body can do
     */
    public static Pose along(Curve curve, Pose now, Limits limits) {
        return along(curve, LineTurn.of(curve, limits), now, limits);
    }

    private static Pose along(Curve curve, @Nullable LineTurn onto, Pose now, Limits limits) {
        double speed = curveSpeed(curve, onto, now.x, now.z, now.yaw, now.speed, limits);
        double bend = curveBend(curve, onto, now.x, now.z, now.yaw, speed, now.bend, limits);
        return moved(now, speed, bend);
    }

    /**
     * Plays curves step by step with the answers of {@link #along} and {@link #isAtEnd}. It keeps
     * the turn onto the line of the last curve, which holds on its whole way: to work it out again
     * takes longer than a step. For one thread.
     */
    static final class Player {
        private @Nullable Curve curve;
        private @Nullable Limits limits;
        private @Nullable LineTurn onto;

        /** Returns the next pose of a curve ({@link CurveStep#along}). */
        Pose along(Curve curve, Pose now, Limits limits) {
            this.take(curve, limits);
            return CurveStep.along(curve, this.onto, now, limits);
        }

        /** Returns whether a body is at the end of a curve ({@link CurveStep#isAtEnd}). */
        boolean isAtEnd(Curve curve, Pose now, Limits limits) {
            this.take(curve, limits);
            return CurveStep.isAtEnd(curve, this.onto == null ? null : this.onto.line, now);
        }

        private void take(Curve curve, Limits limits) {
            if (curve != this.curve || limits != this.limits) {
                this.curve = curve;
                this.limits = limits;
                this.onto = LineTurn.of(curve, limits);
            }
        }
    }

    /**
     * Returns a curve from a pose to a place or onto a line. Its first turn goes to the side on
     * which its way lies.
     *
     * @param from the pose of the body
     * @param placeX the place where it ends, in blocks
     * @param placeZ the place where it ends, in blocks
     * @param lineYaw the yaw that the body must have at the end, on the line through the place
     *     along that yaw, in radians; NaN for a place with no line
     * @param wantedSpeed the speed of the walk, in blocks per tick; below 0 the tail goes first.
     *     The caller must not ask for less than the slowest pace of the limits: such a curve may be
     *     refused, because it takes too long
     * @param arriveSpeed the speed at the end, in blocks per tick; only its size counts
     * @param limits what the body can do
     * @param isSprint whether the top rate of turn holds, not the calm one
     * @return the curve, or null when it would turn more than 350° or miss its line, and for a
     *     wanted speed of 0
     */
    public static @Nullable Curve curveTo(
            Pose from,
            double placeX,
            double placeZ,
            double lineYaw,
            double wantedSpeed,
            double arriveSpeed,
            Limits limits,
            boolean isSprint) {
        if (wantedSpeed == 0) {
            return null;
        }

        Curve curve =
                onItsSide(
                        new Curve(
                                from,
                                placeX,
                                placeZ,
                                lineYaw,
                                wantedSpeed,
                                arriveSpeed,
                                1,
                                isSprint),
                        limits);
        return arrivalTicks(curve, limits) == Integer.MAX_VALUE ? null : curve;
    }

    /**
     * Returns the curve of a calm or a fast walk onto a line whose first turn goes to the other
     * side than that of {@link #curveTo}: the long way round. It is not played, so it may turn too
     * far or miss its line ({@link #arrivalTicks}).
     *
     * @param from the pose of the body
     * @param placeX the place where it ends, in blocks
     * @param placeZ the place where it ends, in blocks
     * @param lineYaw the yaw of the line through that place, in radians
     * @param speed the speed on the whole curve, in blocks per tick, above 0
     * @param limits what the body can do
     * @param isSprint whether the top rate of turn holds, not the calm one
     */
    static Curve longWayOnto(
            Pose from,
            double placeX,
            double placeZ,
            double lineYaw,
            double speed,
            Limits limits,
            boolean isSprint) {
        Curve curve = new Curve(from, placeX, placeZ, lineYaw, speed, speed, 1, isSprint);
        return onItsSide(curve, limits).toOtherSide();
    }

    /** Returns the same curve, or that to the other side when its way lies there. */
    static Curve onItsSide(Curve curve, Limits limits) {
        Pose from = curve.from;
        // The course to take does not depend on the side of the curve, so either side may ask.
        double way = wayCourse(curve, LineTurn.of(curve, limits), from.x, from.z);
        int side = wrap(way - curve.course(from.yaw)) >= 0 ? 1 : -1;
        return side == curve.side ? curve : curve.toOtherSide();
    }

    /**
     * Returns about how long the way of a calm walk onto a line is, in blocks. It is summed up and
     * not played, so it does not tell whether the curve arrives ({@link #curveTo}).
     *
     * @param from the pose of the body
     * @param placeX the place where it ends, in blocks
     * @param placeZ the place where it ends, in blocks
     * @param lineYaw the yaw of the line through that place, in radians
     * @param speed the speed of the walk, in blocks per tick, above 0
     * @param limits what the body can do
     */
    static double wayOntoLine(
            Pose from, double placeX, double placeZ, double lineYaw, double speed, Limits limits) {
        Curve curve = new Curve(from, placeX, placeZ, lineYaw, speed, 0, 1, false);
        return wayLeft(onItsSide(curve, limits), from, limits);
    }

    /**
     * Returns the ticks of a curve to its end, with its real speeding up, braking and easing. It
     * plays the curve and reads no block.
     *
     * <p>Each play ends, whatever the curve and its start: before the first tick it works out the
     * longest way that a curve can have and the ticks for that way at the slowest pace, and it
     * gives up when either is used up.
     *
     * @param curve the curve, with finite numbers
     * @param limits what the body can do
     * @return the ticks, 0 at the end already; {@link Integer#MAX_VALUE} for a curve that does not
     *     get there
     */
    public static int arrivalTicks(Curve curve, Limits limits) {
        return arrivalTicks(curve, limits, null);
    }

    /** Follows a play tick by tick ({@link #arrivalTicks(Curve, Limits, Steps)}). */
    @FunctionalInterface
    interface Steps {
        /**
         * Takes the pose after the next tick, the same one that {@link #along} gives.
         *
         * @return false to end the play here
         */
        boolean goesOn(double x, double z, double yaw, double speed, double bend);
    }

    /**
     * Returns the ticks of a curve, as {@link #arrivalTicks(Curve, Limits)}, and shows each pose on
     * the way.
     *
     * <p>Most ticks of a play are on the straight way behind the turn. There the bend stays 0 and
     * the yaw stays the same, so such a tick needs no angle. It gives the very numbers that {@link
     * #along} gives.
     *
     * @param steps gets the poses; null for none
     * @return the ticks to the end, or up to where the play was ended
     */
    static int arrivalTicks(Curve curve, Limits limits, @Nullable Steps steps) {
        double x = curve.from.x;
        double z = curve.from.z;
        double yaw = curve.from.yaw;
        double speed = curve.from.speed;
        double bend = curve.from.bend;
        LineTurn onto = LineTurn.of(curve, limits);
        Line line = onto == null ? null : onto.line;

        // The straight way, two whole circles, and to brake and come back: no curve is longer.
        double brake = Math.min(limits.brakeAt(speed), limits.brakeAt(curve.wantedSpeed));
        double wayLeft =
                curve.distance(x, z) + 2 * FULL / fullBend(curve, limits) + speed * speed / brake;
        double turnLeft = MOST_TURN;
        // That way at the slowest pace, and the time to stop, to speed up and to stop again.
        double mostTicks =
                wayLeft / limits.slowestPace
                        + (Math.abs(speed) + Math.abs(curve.wantedSpeed)) / brake
                        + Math.abs(curve.wantedSpeed) / limits.speedUpAt(curve.wantedSpeed);
        int ticks = 0;
        double headYaw = Double.NaN;
        double headX = 0;
        double headZ = 0;
        double distance = curve.distance(x, z);
        while (!isAtEnd(curve, line, distance, x, z, yaw, speed)) {
            boolean isStraight = false;
            if (line == null && bend == 0 && speed * curve.wantedSpeed > 0) {
                if (yaw != headYaw) {
                    headYaw = yaw;
                    headX = alongX(yaw);
                    headZ = alongZ(yaw);
                }
                isStraight = isHeadedToPlace(curve, x, z, distance, headX, headZ);
            }
            if (isStraight) {
                speed = speedWithin(curve, distance, speed, limits);
                bend = 0;
            } else {
                speed = curveSpeed(curve, onto, x, z, yaw, speed, limits);
                bend = curveBend(curve, onto, x, z, yaw, speed, bend, limits);
            }
            double turn = Math.abs(speed) * bend;
            wayLeft -= Math.abs(speed);
            turnLeft -= Math.abs(turn);
            if (speed == 0 || wayLeft < 0 || turnLeft < 0 || ticks >= mostTicks) {
                return Integer.MAX_VALUE;
            }

            x += speed * (isStraight ? headX : alongX(yaw + turn / 2));
            z += speed * (isStraight ? headZ : alongZ(yaw + turn / 2));
            yaw += turn;
            ticks++;
            if (steps != null && !steps.goesOn(x, z, yaw, speed, bend)) {
                return ticks;
            }
            distance = line == null ? curve.distance(x, z) : distance;
        }
        return ticks;
    }

    /**
     * Whether the way of a body leads so straight to the place of a curve with no line that {@link
     * #bendToWay} surely gives no bend.
     *
     * @param headX the heading of the body along x, of length 1
     * @param headZ the heading of the body along z
     */
    private static boolean isHeadedToPlace(
            Curve curve, double x, double z, double distance, double headX, double headZ) {
        double toX = curve.placeX - x;
        double toZ = curve.placeZ - z;
        double ahead = toX * headX + toZ * headZ;
        return ahead * curve.wantedSpeed > 0
                && Math.abs(toX * headZ - toZ * headX) <= SURELY_STRAIGHT * distance;
    }

    /** Returns the pose at the end of a curve that gets there ({@link #arrivalTicks}). */
    static Pose endOf(Curve curve, Limits limits) {
        LastPose last = new LastPose(curve.from);
        arrivalTicks(curve, limits, last);
        return last.pose();
    }

    /** Keeps the last pose of a play. */
    private static final class LastPose implements Steps {
        private double x;
        private double z;
        private double yaw;
        private double speed;
        private double bend;

        private LastPose(Pose from) {
            this.goesOn(from.x, from.z, from.yaw, from.speed, from.bend);
        }

        @Override
        public boolean goesOn(double x, double z, double yaw, double speed, double bend) {
            this.x = x;
            this.z = z;
            this.yaw = yaw;
            this.speed = speed;
            this.bend = bend;
            return true;
        }

        private Pose pose() {
            return new Pose(this.x, this.z, this.yaw, this.speed, this.bend);
        }
    }

    /**
     * Returns the pose that the body really has after a move. Its turn is the planned one, held to
     * the controlled way that it really made ÷ the radius, and its speed is that way. A body that
     * made none keeps its yaw and stands.
     *
     * @param before the pose before the move
     * @param planned the pose that {@link #next} or {@link #along} gave for this tick
     * @param ownMovedBlocks the controlled level way that the body really made, in blocks, 0 or
     *     more, backward too: 0 for a blocked step, a push, a slide, a snap, a fall, a teleport
     * @param x the place where the body is now, in blocks
     * @param z the place where the body is now, in blocks
     * @param limits what the body can do
     */
    public static Pose after(
            Pose before, Pose planned, double ownMovedBlocks, double x, double z, Limits limits) {
        double way = Math.clamp(ownMovedBlocks, 0, Math.abs(planned.speed));
        double mostTurn = way / limits.radius;
        double turn = Math.clamp(planned.yaw - before.yaw, -mostTurn, mostTurn);
        return new Pose(x, z, before.yaw + turn, Math.copySign(way, planned.speed), planned.bend);
    }

    /**
     * Returns whether a body that plays a curve is at its end: within half a step of the place or
     * just past it. With a line the body must also be on the line, within 0.25 blocks beside it,
     * and along it, within 3°; it may then be up to a step past the place.
     *
     * @param curve the curve
     * @param now the pose of the body
     */
    public static boolean isAtEnd(Curve curve, Pose now) {
        return isAtEnd(curve, Line.of(curve), now);
    }

    private static boolean isAtEnd(Curve curve, @Nullable Line line, Pose now) {
        double distance = line == null ? curve.distance(now.x, now.z) : 0;
        return isAtEnd(curve, line, distance, now.x, now.z, now.yaw, now.speed);
    }

    /**
     * The same for the numbers of a pose.
     *
     * @param distance how far the place is from there, in blocks; with a line it does not count
     */
    private static boolean isAtEnd(
            Curve curve,
            @Nullable Line line,
            double distance,
            double x,
            double z,
            double yaw,
            double speed) {
        double step = Math.abs(speed);
        if (line == null) {
            return distance <= step / 2
                    || (distance <= NEAR_BLOCKS
                            && curve.ahead(x, z, curve.course(yaw)) <= step / 2);
        }
        double ahead = ahead(curve, line, x, z);
        return ahead <= step / 2
                && ahead >= -Math.max(NEAR_BLOCKS, step)
                && isLinedUp(curve, line, x, z, yaw);
    }

    /** Returns how far the place of a curve lies ahead along its line, in blocks. */
    private static double ahead(Curve curve, Line line, double x, double z) {
        return (curve.placeX - x) * line.alongX + (curve.placeZ - z) * line.alongZ;
    }

    /** Returns whether a body is on the line of a curve and along it. */
    private static boolean isLinedUp(Curve curve, Line line, double x, double z, double yaw) {
        return Math.abs(toTheRight(curve, line, x, z)) <= LINE_BLOCKS
                && Math.abs(wrap(curve.lineYaw - yaw)) <= LINE_ANGLE;
    }

    /**
     * Returns the way that is left to the end of a curve, in blocks; exact once its first turn is
     * done.
     */
    static double wayLeft(Curve curve, Pose now, Limits limits) {
        return curveWay(curve, LineTurn.of(curve, limits), now.x, now.z, now.yaw, limits);
    }

    private static Pose moved(Pose now, double speed, double bend) {
        double turn = Math.abs(speed) * bend;
        double middle = now.yaw + turn / 2;
        return new Pose(
                now.x + speed * alongX(middle),
                now.z + speed * alongZ(middle),
                now.yaw + turn,
                speed,
                bend);
    }

    private static double nextSpeed(double speed, double wanted, Limits limits) {
        double brake = limits.brakeAt(speed);
        if (speed * wanted < 0) {
            // The body changes its direction: it brakes to the change speed, then steps over 0.
            return Math.abs(speed) <= CHANGE_SPEED
                    ? Math.copySign(Math.min(CHANGE_SPEED, Math.abs(wanted)), wanted)
                    : Math.copySign(Math.max(CHANGE_SPEED, Math.abs(speed) - brake), speed);
        }

        double size =
                Math.clamp(
                        Math.abs(wanted),
                        Math.max(0, Math.abs(speed) - brake),
                        Math.abs(speed) + limits.speedUpAt(speed == 0 ? wanted : speed));
        return Math.copySign(size, wanted == 0 ? speed : wanted);
    }

    /** Returns the bend of a tick, whose new speed is given. */
    private static double nextBend(
            double bend, double wanted, double speed, Limits limits, boolean isSprint) {
        double sharpest = 1 / limits.radius;
        double change = Math.abs(speed) * limits.easing();
        double eased =
                Math.clamp(Math.clamp(wanted, -sharpest, sharpest), bend - change, bend + change);
        double full = limits.fullBend(speed, isSprint);
        return Math.clamp(eased, -full, full);
    }

    /** Returns the speed of the next tick of a curve. */
    private static double curveSpeed(
            Curve curve,
            @Nullable LineTurn onto,
            double x,
            double z,
            double yaw,
            double speed,
            Limits limits) {
        double way = 0;
        if (Math.abs(curve.arriveSpeed) < Math.abs(curve.wantedSpeed)) {
            // The way on the circle of the turn says nothing of a place inside that circle. No way
            // left is shorter than the straight line to where the body may stop. So it never
            // creeps to a stand before that.
            double straight = curve.distance(x, z) - NEAR_BLOCKS;
            way = Math.max(curveWay(curve, onto, x, z, yaw, limits), straight);
        }
        return speedWithin(curve, way, speed, limits);
    }

    /** Returns the speed of the next tick of a curve of which so much way is left, in blocks. */
    private static double speedWithin(Curve curve, double way, double speed, Limits limits) {
        double wanted = Math.abs(curve.wantedSpeed);
        double arrive = Math.abs(curve.arriveSpeed);
        if (arrive < wanted) {
            // The fastest first step of a row that falls by the brake to the arrive speed and is
            // as long as the way left.
            double brake = limits.brakeAt(curve.wantedSpeed);
            double half = brake / 2;
            double root = half * half + arrive * (arrive - brake) + 2 * brake * way;
            wanted = Math.min(wanted, Math.max(arrive, Math.sqrt(Math.max(0, root)) - half));
        }
        return nextSpeed(speed, Math.copySign(wanted, curve.wantedSpeed), limits);
    }

    /** Returns the bend of the next tick of a curve, whose new speed is given. */
    private static double curveBend(
            Curve curve,
            @Nullable LineTurn onto,
            double x,
            double z,
            double yaw,
            double speed,
            double bend,
            Limits limits) {
        double wanted;
        if (speed * curve.wantedSpeed < 0) {
            // Still in the old direction, before the change: it keeps to its side.
            wanted = bend;
        } else if (onto != null && isOnLineTurn(curve, onto, x, z, yaw)) {
            wanted = bendOntoLine(curve, onto, x, z, yaw, speed, bend, limits);
        } else {
            wanted = bendToWay(curve, onto, x, z, yaw, speed, bend, limits);
        }
        return nextBend(bend, wanted, speed, limits, curve.isSprint);
    }

    /**
     * Returns the bend that turns a body to its way: full, until easing it out from now on ends
     * with the body headed along the way.
     */
    private static double bendToWay(
            Curve curve,
            @Nullable LineTurn onto,
            double x,
            double z,
            double yaw,
            double speed,
            double bend,
            Limits limits) {
        double distance = curve.distance(x, z);
        if (!curve.hasLine() && distance <= NEAR_BLOCKS) {
            return 0;
        }

        // Where the body would be and look if it eased its bend out from here on. The middle course
        // of an easing out lies at two thirds of its turn.
        double easeWay = Math.max(0, Math.abs(bend) / limits.easing() - Math.abs(speed));
        double easeTurn = bend * easeWay / 2;
        double course = curve.course(yaw);
        double middle = course + easeTurn * 2 / 3;
        double shownWay = Math.min(easeWay, distance / 2);
        double way =
                wayCourse(
                        curve, onto, x + shownWay * alongX(middle), z + shownWay * alongZ(middle));

        double turn = easeTurn + curve.side * turnTo(curve.side, way - course - easeTurn);
        if (Math.abs(wrap(turn)) <= ROUNDING_TURN) {
            return 0;
        }
        return Math.copySign(bendForTurn(Math.abs(turn), speed, limits), turn);
    }

    /** Returns the largest bend for a tick from which easing out turns no more than is left. */
    static double bendForTurn(double turn, double speed, Limits limits) {
        if (speed == 0) {
            return 0;
        }
        double half = Math.abs(speed) * limits.easing() / 2;
        double bend = Math.sqrt(half * half + 2 * limits.easing() * turn) - half;
        return Math.min(bend, turn / Math.abs(speed));
    }

    /**
     * Returns the course to take from a place: at the place of the curve, or with a line, past the
     * circle of the turn onto it, so that this turn ends a step before the place.
     */
    private static double wayCourse(Curve curve, @Nullable LineTurn onto, double x, double z) {
        if (onto == null) {
            return courseTo(curve.placeX - x, curve.placeZ - z);
        }
        int side = onto.side(curve, x, z);
        double toX = onto.toX(side, x);
        double toZ = onto.toZ(side, z);
        return onto.course(side, toX, toZ, Math.hypot(toX, toZ));
    }

    /** Returns whether the body has come to its turn onto the line and is headed along it. */
    private static boolean isOnLineTurn(
            Curve curve, LineTurn onto, double x, double z, double yaw) {
        int side = onto.side(curve, x, z);
        double toX = onto.toX(side, x);
        double toZ = onto.toZ(side, z);
        double distance = Math.hypot(toX, toZ);
        if (tangent(distance, onto.radius) > onto.runOut) {
            return false;
        }
        double error = wrap(onto.course(side, toX, toZ, distance) - curve.course(yaw));
        return Math.abs(error) <= ON_LINE_TURN;
    }

    /** Returns the bend with which the turn from here ends on the line. */
    private static double bendOntoLine(
            Curve curve,
            LineTurn onto,
            double x,
            double z,
            double yaw,
            double speed,
            double bend,
            Limits limits) {
        int side = onto.side(curve, x, z);
        double turn = turnTo(side, curve.lineYaw - yaw);
        double last = bendForTurn(Math.abs(turn), speed, limits);
        if (turn <= 0) {
            // Along the line or turned past it: only the heading is left to mend.
            return -side * last;
        }

        double aside = Math.abs(toTheRight(curve, onto.line, x, z));
        double now = bend * side;
        double most =
                Math.min(
                        limits.fullBend(speed, curve.isSprint),
                        Math.sqrt(limits.easing() * turn + now * now / 2));
        double low = 0;
        double high = most;
        if (wayAside(now, most, turn, limits) < aside) {
            for (int i = 0; i < BEND_HALVINGS; i++) {
                double middle = (low + high) / 2;
                if (wayAside(now, middle, turn, limits) < aside) {
                    high = middle;
                } else {
                    low = middle;
                }
            }
        }
        return side * Math.min(high, last);
    }

    /**
     * Returns how far a turn carries a body toward its line: from the bend of now to another one,
     * along that, and out to straight.
     */
    private static double wayAside(double now, double bend, double turn, Limits limits) {
        double inWay = Math.abs(bend - now) / limits.easing();
        double inTurn = inWay * (now + bend) / 2;
        double outWay = bend / limits.easing();
        double outTurn = outWay * bend / 2;
        return inWay * Math.sin(turn - inWay * (2 * now + bend) / 6)
                + (Math.cos(outTurn) - Math.cos(turn - inTurn)) / bend
                + outWay * Math.sin(outTurn / 3);
    }

    /** Returns the way left to the end of a curve, in blocks; exact once the first turn is done. */
    private static double curveWay(
            Curve curve, @Nullable LineTurn onto, double x, double z, double yaw, Limits limits) {
        double distance = curve.distance(x, z);
        if (onto == null) {
            return turnWay(curve, null, x, z, yaw, distance, limits);
        }
        if (isLinedUp(curve, onto.line, x, z, yaw)) {
            // What the body is beside its line is no way that is left.
            return Math.max(0, ahead(curve, onto.line, x, z));
        }
        int side = onto.side(curve, x, z);
        if (isOnLineTurn(curve, onto, x, z, yaw)) {
            double half = Math.abs(turnTo(side, curve.lineYaw - yaw)) / 2;
            return half == 0 ? distance : distance * half / Math.sin(half);
        }

        double toTurn = tangent(Math.hypot(onto.toX(side, x), onto.toZ(side, z)), onto.radius);
        double lineTurn = turnTo(side, curve.course(curve.lineYaw) - wayCourse(curve, onto, x, z));
        return turnWay(curve, onto, x, z, yaw, toTurn, limits)
                + onto.radius * Math.abs(lineTurn)
                + onto.runOut;
    }

    /**
     * Returns the way of the first turn and the stretch behind it, in blocks.
     *
     * @param stretch the length of the straight way from where the body is now
     */
    private static double turnWay(
            Curve curve,
            @Nullable LineTurn onto,
            double x,
            double z,
            double yaw,
            double stretch,
            Limits limits) {
        double course = curve.course(yaw);
        double way = wayCourse(curve, onto, x, z);
        if (Math.abs(wrap(way - course)) <= STRAIGHT_ERROR) {
            return stretch;
        }

        // From the middle of the circle of the turn to the end of the stretch.
        double radius = 1 / fullBend(curve, limits);
        double middle = course + curve.side * QUARTER;
        double toX = stretch * alongX(way) - radius * alongX(middle);
        double toZ = stretch * alongZ(way) - radius * alongZ(middle);
        double straight = tangent(Math.hypot(toX, toZ), radius);
        double leave = courseTo(toX, toZ) + curve.side * Math.atan2(radius, straight);
        return radius * Math.abs(turnTo(curve.side, leave - course)) + straight;
    }

    /**
     * Returns the turn from the heading of a body to the straight way behind the first turn of its
     * curve, in radians. With a line that way ends at the turn onto it.
     *
     * @param curve the curve
     * @param now the pose of the body, on that first turn
     * @param limits what the body can do
     */
    static double firstTurnLeft(Curve curve, Pose now, Limits limits) {
        double way = wayCourse(curve, LineTurn.of(curve, limits), now.x, now.z);
        return Math.abs(wrap(way - curve.course(now.yaw)));
    }

    private static double fullBend(Curve curve, Limits limits) {
        return limits.fullBend(curve.wantedSpeed, curve.isSprint);
    }

    /** Returns the way from a place to where its straight line touches a circle; 0 inside it. */
    private static double tangent(double distance, double radius) {
        return Math.sqrt(Math.max(0, distance * distance - radius * radius));
    }

    /** Returns the yaw that looks along a way. */
    private static double courseTo(double x, double z) {
        return Math.atan2(-x, z);
    }

    private static double alongX(double yaw) {
        return -Math.sin(yaw);
    }

    private static double alongZ(double yaw) {
        return Math.cos(yaw);
    }

    /**
     * Returns the turn to one side that makes an angle: up to three quarters of a circle. An angle
     * of less than a quarter to the other side is no long way round but a small error, below 0.
     */
    private static double turnTo(int side, double angle) {
        double turn = wrap(angle * side);
        return turn < -QUARTER ? turn + FULL : turn;
    }

    /** Returns an angle as -π to π. The remainder of one that is that already is the angle. */
    static double wrap(double angle) {
        return Math.abs(angle) <= Math.PI ? angle : Math.IEEEremainder(angle, FULL);
    }
}
