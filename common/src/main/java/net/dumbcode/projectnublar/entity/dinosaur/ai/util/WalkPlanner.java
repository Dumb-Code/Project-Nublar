package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import java.util.Objects;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveLook.Places;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveLook.Walk;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep.Curve;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep.Limits;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep.Pose;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

/**
 * The one driver of a walking animal (F2.2, rules 4 and 5). It alone moves the path on, picks the
 * place and the speed together, and drives the body once per tick.
 *
 * <p>It keeps one curve and tests it in every tick, as far as the body needs to brake. With no
 * curve the animal brakes, and the planner <b>looks</b>: each place ahead at each of four speeds is
 * a candidate, the soonest first, and the first one whose whole way is free is kept. A look that is
 * longer than the work of one tick goes on in the next one. It leaves no candidate out.
 *
 * <p>Plain logic: it sees the animal through {@link Body} and its path through {@link Route}. One
 * per animal, for the game thread only.
 */
final class WalkPlanner {

    /** The interval tests of a look in one tick (task W9, a start value; P1 measures it). */
    static final int TESTS_PER_TICK = 64;

    /**
     * The ticks of curves that a look plays in one tick, with no block read (a guess: some 0.3 ms).
     * A play that began is finished, so one tick can go over it by one curve.
     */
    static final int PLAYS_PER_TICK = 1500;

    /**
     * The look for the next bend begins so many ticks before the body must brake for it (a guess).
     * A long stretch takes that many ticks to test. With no head start a Gallimimus stood there.
     */
    private static final int LOOK_AHEAD_TICKS = 10;

    /** A direct place that moves is planned anew when it is so far from the planned one (guess). */
    private static final double SAME_PLACE_BLOCKS = 1;

    /** The same as a share of the way to it, when that is more (guess). */
    private static final double SAME_PLACE_SHARE = 0.25;

    /**
     * A direct place that stood for so many ticks is the planned one exactly (20 is a guess). Many
     * behaviours refresh their place only every few ticks: planned anew at each stop between two
     * moves, the animal would never get to walk.
     */
    private static final int STANDING_TICKS = 20;

    /**
     * A body this near the pose that was planned is there, in blocks and radians: more than the
     * rounding of a move, and less than any push (a guess).
     */
    private static final double ROUNDING = 1.0E-4;

    /** A body can be past a place that is less far away than this, in blocks: vanilla's rule. */
    private static final double PAST_BLOCKS = 2;

    /** A body is on the line of a pass point within this, in blocks and radians (task W7). */
    private static final double LINE_BLOCKS = 0.25;

    private static final double LINE_ANGLE = Math.toRadians(3);

    /** A blocked body slides back to its lane from at most so far beside it, in blocks (D388). */
    private static final double LANE_BLOCKS = 0.25;

    /** How far a body slides back to its lane in one tick, in blocks (today's start value). */
    private static final double SLIDE_BLOCKS = 0.02;

    private final Body body;
    private final Route route;
    private final OrderProgress progress;
    private final CurveLook look;

    /** The path in use; null with none. */
    private @Nullable Path path;

    private @Nullable PathPlaces pathPlaces;

    /** The direct request since the last tick, the one before it, and the one that is walked to. */
    private @Nullable DirectPlace asked;

    private @Nullable DirectPlace lastAsked;
    private @Nullable DirectPlace direct;
    private double directModifier;

    /** For how many ticks the direct request has stood still. */
    private int stoodTicks;

    /** The places of the walk: the path or the direct request. */
    private @Nullable Places places;

    /** The kept curve, the place that it goes to and the room that it was tested with. */
    private @Nullable Curve curve;

    private int aim;
    private double room;

    /** Where the body is after the next step of the kept curve. */
    private @Nullable Pose planned;

    /** Whether the way on from the end of the kept curve was looked for, with no result. */
    private boolean isLastAim;

    /** Whether the look that runs asks for the way on from the end of the kept curve. */
    private boolean isLookAhead;

    /** Whether it tests the rest of a curve that is in doubt, before the real look. */
    private boolean isRecheck;

    /** What the kept curve and the look stand on. When it changes, both are dropped. */
    private Walk walk;

    private int order;

    /**
     * Makes the planner of an animal.
     *
     * @param body the animal
     * @param route what the planner asks about a path
     * @param progress the state of its order
     */
    WalkPlanner(Body body, Route route, OrderProgress progress) {
        this(body, route, progress, TESTS_PER_TICK, PLAYS_PER_TICK);
    }

    /** Makes a planner with its own work per tick, for a test. */
    WalkPlanner(
            Body body, Route route, OrderProgress progress, int testsPerTick, int playsPerTick) {
        this.body = body;
        this.route = route;
        this.progress = progress;
        this.look = new CurveLook(body, testsPerTick, playsPerTick);
    }

    /** The animal, as the planner sees it. Speeds are in blocks per tick, angles in radians. */
    interface Body {
        /** Returns the pose that the body really has now, after all that moved it. */
        Pose pose();

        /** Returns what the body can do now. The values stay equal until they really change. */
        Limits limits();

        /** Returns whether a move operation has the body. */
        boolean hasOperation();

        /**
         * Returns whether the body may go from one pose to the next, in the world of this tick.
         *
         * @param from the pose at the start
         * @param to the pose at the end
         * @param margin the free room round the trunk, in blocks
         */
        boolean isFree(Pose from, Pose to, double margin);

        /** Forgets the tested space. The box tests that were made count on. */
        void resetTested();

        /** Returns the space of all interval tests since the last reset, for a closed way. */
        AABB testedBox();

        /** Returns how many box tests the interval tests made so far; it only grows. */
        long boxTests();

        /** Returns whether the animal may aim at a place: a lone lab hatchling only at home. */
        boolean mayAimAt(double x, double z);

        /** Returns the ground speed of a speed modifier for this animal; 0 while it must stand. */
        double groundSpeed(double speedModifier);

        /** Returns whether a block stopped the last move. */
        boolean isBlocked();

        /** Moves the body aside with no turn, if its box is free there. */
        void slide(double x, double z);

        /**
         * Moves the body by one step of {@link CurveStep#next}.
         *
         * @param wantedSpeed the speed to go toward
         * @param wantedBend the bend to go toward, in 1/blocks
         * @param isSprint whether the top rate of turn holds
         */
        void drive(double wantedSpeed, double wantedBend, boolean isSprint);

        /** Stands at once: not even the next step of its braking is free. In place of a drive. */
        void halt();
    }

    /** What the planner asks about a path of its animal. It answers for any path, in use or not. */
    interface Route {
        /** Returns where the middle of the body stands at a place of a path. */
        double x(Path path, int index);

        /** Returns where the middle of the body stands at a place of a path. */
        double z(Path path, int index);

        /** Returns how near on each axis the body comes to a place to reach it, in blocks. */
        double reach(Path path, int index);

        /**
         * Returns whether the body is at the height of a place. A body in the air above the place
         * counts as at its height: it still falls to it. Without that a step down fails its corner,
         * for a curve that ends at another height is reported in the same tick.
         */
        boolean isAtHeight(Path path, int index);

        /**
         * Returns the yaw of the line through a pass point, in radians; NaN for a place that is
         * none, or is none any more.
         */
        double lineYaw(Path path, int index);

        /**
         * Moves a path on by one place.
         *
         * @param isThere whether the body came to the place, or only went past it
         */
        void moveOn(Path path, boolean isThere);

        /** Returns the speed modifier of the walk. */
        double speedModifier();

        /** Returns whether the order lets the animal sprint now. */
        boolean isSprint();

        /** Returns how far before the last place of the path the walk ends, in blocks. */
        double stopDistance();

        /** Returns the speed of the goal along x, in blocks per tick: that of the prey, or 0. */
        double goalSpeedX();

        /** Returns the speed of the goal along z, in blocks per tick: that of the prey, or 0. */
        double goalSpeedZ();

        /**
         * Hears that no way leads on from the last place that the body came to.
         *
         * @param way the way through that corner, with the space that the look tested
         */
        void cornerFailed(OrderProgress.Closure way);
    }

    // What comes in.

    /**
     * Takes a path into use, or moves the one in use on to a later place. Nothing else may do
     * either. An index past 0, or past the next place of the path in use, is a proposed shortcut:
     * with a pass point before it the path is taken up at that point. The way to the place where
     * the path is taken up must be free for the body as it is now.
     *
     * @param path the path
     * @param proposedIndex the place from which it would be walked
     * @return false when the path may not be used from there: the caller searches anew
     * @throws IndexOutOfBoundsException if the path has no such place
     */
    boolean adopt(Path path, int proposedIndex) {
        Objects.checkIndex(proposedIndex, path.getNodeCount());
        int first = path == this.path ? path.getNextNodeIndex() : 0;
        PathPlaces places = new PathPlaces(path);
        int index = Math.min(proposedIndex, places.passPointFrom(first));
        Pose pose = this.body.pose();
        this.progress.noteHeading(OrderProgress.headingOf(pose.yaw()));
        if (!this.progress.allows(path, index)
                || (index > first && !this.isConnected(places, index, pose))) {
            return false;
        }
        if (path != this.path || index != first) {
            path.setNextNodeIndex(index);
            this.path = path;
            this.pathPlaces = places;
            this.dropCurve();
        }
        return true;
    }

    /**
     * Whether the body can go to a place now: it is there already, or a look finds a free curve in
     * one tick. A way that needs more is not proven, and the path is searched anew: no way is lost.
     */
    private boolean isConnected(PathPlaces places, int index, Pose pose) {
        if (this.isThere(places.path, index, pose)) {
            return true;
        }
        this.look.begin(places, index, index, pose, this.walkOnPath());
        this.look.startTick();
        this.look.goOn();
        boolean isFree = !this.look.isRunning() && this.look.found() != null;
        this.look.stop();
        return isFree;
    }

    /** Forgets the path: the walk is over. */
    void stop() {
        this.path = null;
        this.dropCurve();
    }

    /**
     * Asks for a walk straight to a place in the next tick, with no path. Ask again in each tick,
     * as with vanilla's move control. While a path is in use the request does nothing. The place
     * may be refreshed in any rhythm, in each tick or only every few ticks.
     *
     * <p>A direct request never fails: nothing is reported when the body cannot come there. A place
     * inside its own turning circle is never reached, so the caller needs a time limit.
     *
     * @param x the place, in blocks
     * @param y not read: the floor under the way decides, as on a path
     * @param z the place, in blocks
     * @param speedModifier the speed modifier of the walk
     */
    void direct(double x, double y, double z, double speedModifier) {
        // A place that goes on with the animal is no end to brake for. It has a speed, as prey has.
        double moveX = this.lastAsked == null ? 0 : x - this.lastAsked.placeX;
        double moveZ = this.lastAsked == null ? 0 : z - this.lastAsked.placeZ;
        this.asked = new DirectPlace(x, z, speedModifier, moveX, moveZ);
        this.stoodTicks = this.asked.isStanding() ? this.stoodTicks + 1 : 0;
    }

    // The tick.

    /** Drives the body for one tick. With nowhere to go it does nothing: then the body brakes. */
    void tick() {
        DirectPlace request = this.asked;
        this.asked = null;
        this.lastAsked = request;
        if (this.body.hasOperation()) {
            this.dropCurve();
            return;
        }
        if (this.hasPath()) {
            this.slideIntoLane(this.path);
        }
        Pose pose = this.body.pose();
        if (this.hasPath()) {
            this.movePathOn(this.path, pose);
            if (this.endedAtAnotherHeight(pose)) {
                this.dropCurve();
                this.brake(pose);
                this.reportCorner(pose);
                return;
            }
        }
        this.choosePlaces(this.hasPath() ? null : request, pose);
        if (this.direct == null ? !this.hasPath() : this.direct.isReached(pose)) {
            this.dropCurve();
            return;
        }

        this.dropWhatChanged();
        if (this.walk.speed() > 0) {
            this.checkCurve(pose);
            if (this.direct != null && request.isStanding()) {
                this.brakeToItsEnd(pose);
            }
            if (this.curve == null || this.look.isRunning() || this.isNearItsEnd(pose)) {
                this.look(pose);
            }
        }
        if (this.curve == null) {
            this.brake(pose);
        } else {
            this.body.drive(this.planned.speed(), this.planned.bend(), this.walk.isSprint());
        }
    }

    /**
     * Takes the direct request of this tick, or the path with none. A request that still means the
     * planned place goes on with its look and its curve.
     */
    private void choosePlaces(@Nullable DirectPlace request, Pose pose) {
        boolean goesOn =
                request != null
                        && this.direct != null
                        && this.direct.isStillMeantBy(request, pose, this.isExact(request, pose))
                        && !this.direct.isReached(pose);
        if (!goesOn) {
            if (request != null || this.direct != null) {
                this.dropCurve();
            }
            this.direct = request;
        }
        this.directModifier = request == null ? 0 : request.speedModifier;
        this.places = request == null ? this.pathPlaces : this.direct;
    }

    /**
     * Whether a request stands for good. Near the body that counts at once: in the time of the wait
     * it would come into its braking distance and run past the place.
     */
    private boolean isExact(DirectPlace request, Pose pose) {
        double near =
                STANDING_TICKS * pose.speed()
                        + CurveLook.brakingWay(pose.speed(), this.body.limits());
        return this.stoodTicks >= STANDING_TICKS
                || (this.stoodTicks > 0 && request.isNear(pose.x(), pose.z(), near));
    }

    /** Drops the curve and the look when the pace, the order, the body or its line changed. */
    private void dropWhatChanged() {
        Walk now =
                this.direct == null ? this.walkOnPath() : this.walkAt(this.directModifier, false);
        boolean hasLineMoved =
                this.curve != null
                        && Double.compare(this.curve.lineYaw(), this.places.lineYaw(this.aim)) != 0;
        if (now != this.walk || this.progress.order() != this.order || hasLineMoved) {
            this.dropCurve();
        }
        this.walk = now;
        this.order = this.progress.order();
    }

    private Walk walkOnPath() {
        return this.walkAt(this.route.speedModifier(), this.route.isSprint());
    }

    /** Returns how the animal walks now: the same object as long as nothing changed. */
    private Walk walkAt(double speedModifier, boolean isSprint) {
        Limits limits = this.body.limits();
        double speed = this.body.groundSpeed(speedModifier);
        if (speed > 0) {
            speed = Math.max(speed, limits.slowestPace());
        }
        boolean isSame =
                this.walk != null
                        && this.walk.speed() == speed
                        && this.walk.isSprint() == isSprint
                        && this.walk.limits().equals(limits);
        return isSame ? this.walk : new Walk(speed, isSprint, limits);
    }

    /**
     * Tests the next steps of the kept curve. A body that is not where the curve put it is on no
     * tested way, however near it is: the rest of the curve is worked out and tested again. While
     * that runs the body goes on only if its braking distance is free, else it brakes.
     */
    private void checkCurve(Pose pose) {
        if (this.curve == null) {
            return;
        }
        if (CurveStep.isAtEnd(this.curve, pose)) {
            this.curve = null;
        } else if (isAt(pose, this.planned)) {
            this.keep(this.curve, pose);
        } else {
            Curve rest = again(this.curve, pose, this.curve.arriveSpeed(), this.walk);
            this.curve = null;
            if (rest != null) {
                this.keep(rest, pose);
            }
            this.isRecheck = true;
            this.look.beginWith(this.places, this.aim, rest, this.room, pose, this.walk);
        }
    }

    /**
     * Keeps a curve if its next step and each step inside the braking distance are free now. Else
     * there is none.
     */
    private void keep(Curve kept, Pose pose) {
        this.curve = null;
        Pose step = CurveStep.along(kept, pose, this.walk.limits());
        double way = CurveLook.brakingWay(step.speed(), this.walk.limits());
        Pose at = pose;
        Pose to = step;
        while (this.body.isFree(at, to, this.room)) {
            way -= Math.abs(to.speed());
            // Nothing has proven that the curve ends from here, so a stand ends the play too.
            if (way <= 0 || to.speed() == 0 || CurveStep.isAtEnd(kept, to)) {
                this.curve = kept;
                this.planned = step;
                return;
            }
            at = to;
            to = CurveStep.along(kept, at, this.walk.limits());
        }
    }

    /** Brakes on the present bend. A step that is not free is not made. */
    private void brake(Pose pose) {
        Pose next = CurveStep.next(pose, 0, pose.bend(), this.walk.limits(), this.walk.isSprint());
        if (next.speed() == 0 || this.body.isFree(pose, next, 0)) {
            this.body.drive(0, pose.bend(), this.walk.isSprint());
        } else {
            this.body.halt();
        }
    }

    private void dropCurve() {
        this.curve = null;
        this.isLastAim = false;
        this.look.stop();
    }

    // The path.

    private boolean hasPath() {
        return this.path != null && !this.path.isDone();
    }

    /** Moves the path on past each place that the body reached. */
    private void movePathOn(Path path, Pose pose) {
        int end = -1;
        if (this.curve != null
                && CurveStep.isAtEnd(this.curve, pose)
                && this.route.isAtHeight(path, this.aim)) {
            end = this.aim;
        }
        while (!path.isDone()) {
            int next = path.getNextNodeIndex();
            boolean isThere = this.isThere(path, next, pose) || next == end;
            if (!isThere && next > end && !this.isPast(path, next, pose)) {
                return;
            }
            this.route.moveOn(path, isThere);
        }
    }

    /** Whether the kept curve is over and its place, at another height, is not reached. */
    private boolean endedAtAnotherHeight(Pose pose) {
        return this.curve != null
                && this.hasPath()
                && this.nextPlace() <= this.aim
                && CurveStep.isAtEnd(this.curve, pose);
    }

    /** Whether the body came to a place; to a pass point only on its line. */
    private boolean isThere(Path path, int index, Pose pose) {
        if (!this.route.isAtHeight(path, index)) {
            return false;
        }
        double x = this.route.x(path, index) - pose.x();
        double z = this.route.z(path, index) - pose.z();
        double line = this.route.lineYaw(path, index);
        if (!Double.isNaN(line)) {
            double ahead = z * Math.cos(line) - x * Math.sin(line);
            double aside = x * Math.cos(line) + z * Math.sin(line);
            return ahead <= Math.abs(pose.speed()) / 2
                    && ahead > -PAST_BLOCKS
                    && Math.abs(aside) <= LINE_BLOCKS
                    && Math.abs(wrap(line - pose.yaw())) <= LINE_ANGLE;
        }
        double reach = this.route.reach(path, index);
        return (Math.abs(x) < reach && Math.abs(z) < reach)
                || (index == path.getNodeCount() - 1
                        && Math.hypot(x, z) <= this.route.stopDistance());
    }

    /**
     * Whether the body is past a place along the stretch that leads to it. On a curve to a later
     * place it may be any way beside it, and also past it along the stretch behind it.
     */
    private boolean isPast(Path path, int index, Pose pose) {
        if (index == path.getNodeCount() - 1 || !Double.isNaN(this.route.lineYaw(path, index))) {
            return false;
        }
        boolean isPassedOnCurve = this.curve != null && this.aim > index;
        double x = pose.x() - this.route.x(path, index);
        double z = pose.z() - this.route.z(path, index);
        if (!isPassedOnCurve && Math.hypot(x, z) >= PAST_BLOCKS) {
            return false;
        }
        boolean isPastBefore = index > 0 && this.isAlong(path, index - 1, x, z);
        return isPastBefore || (isPassedOnCurve && this.isAlong(path, index, x, z));
    }

    /** Whether a way goes along the stretch from a place to the next one. */
    private boolean isAlong(Path path, int index, double x, double z) {
        double alongX = this.route.x(path, index + 1) - this.route.x(path, index);
        double alongZ = this.route.z(path, index + 1) - this.route.z(path, index);
        return x * alongX + z * alongZ > 0;
    }

    /**
     * Moves a body that a block stops back to the middle of its lane, sideways and by a hair at a
     * time ({@value #SLIDE_BLOCKS} blocks). The search takes a gap that the body just fits, so a
     * body a hundredth of a block beside its lane is caught on the end of a wall. Its heading
     * brings it back ever more slowly: without this it stands there for good. It gives no turn.
     *
     * <p>The lane is the line from the place that the body left to the next one. On its curve onto
     * the line of a pass point a body has another lane.
     */
    private void slideIntoLane(Path path) {
        int next = path.getNextNodeIndex();
        if (next == 0 || !this.body.isBlocked() || this.isLiningUp()) {
            return;
        }
        Pose pose = this.body.pose();
        double fromX = this.route.x(path, next - 1);
        double fromZ = this.route.z(path, next - 1);
        double laneX = this.route.x(path, next) - fromX;
        double laneZ = this.route.z(path, next) - fromZ;
        double lengthSqr = laneX * laneX + laneZ * laneZ;
        if (lengthSqr == 0) {
            return;
        }
        double wayX = pose.x() - fromX;
        double wayZ = pose.z() - fromZ;
        double share = (wayX * laneX + wayZ * laneZ) / lengthSqr;
        double asideX = share * laneX - wayX;
        double asideZ = share * laneZ - wayZ;
        double blocks = Math.hypot(asideX, asideZ);
        if (blocks > 0 && blocks <= LANE_BLOCKS) {
            double step = Math.min(1, SLIDE_BLOCKS / blocks);
            this.body.slide(asideX * step, asideZ * step);
        }
    }

    // The look.

    /**
     * Whether the body is so near the end of its curve that it must know the next one. Past a pass
     * point it looks only when it has come to the point.
     */
    private boolean isNearItsEnd(Pose pose) {
        double headStart = LOOK_AHEAD_TICKS * pose.speed();
        return !this.isLastAim
                && !this.isLiningUp()
                && this.aim + 1 < this.places.count()
                && CurveLook.isStraight(this.curve, pose)
                && CurveLook.distance(this.curve, pose)
                        <= CurveLook.brakingWay(pose.speed(), this.walk.limits()) + headStart;
    }

    /** Goes on with the look, or begins one, and takes its result. */
    private void look(Pose pose) {
        this.look.startTick();
        if (!this.look.isRunning()) {
            this.beginLook(pose);
        }
        this.look.goOn();
        if (this.look.isRunning()) {
            this.brakeToItsEnd(pose);
        } else if (this.look.found() == null) {
            this.lookFailed(pose);
        } else {
            this.take(pose);
        }
    }

    /** Begins a look at the places ahead: with a kept curve, at those behind its end. */
    private void beginLook(Pose pose) {
        this.isRecheck = false;
        this.isLookAhead = this.curve != null;
        int first = this.isLookAhead ? Math.max(this.aim + 1, this.nextPlace()) : this.nextPlace();
        int last = this.places.passPointFrom(first);
        this.look.begin(this.places, first, last, pose, this.walk);
    }

    private int nextPlace() {
        return this.direct == null ? this.path.getNextNodeIndex() : 0;
    }

    /** Takes the curve of a finished look, from where the body is now. */
    private void take(Pose pose) {
        Curve found = this.look.found();
        this.aim = this.look.foundPlace();
        this.room = this.look.margin();
        this.curve = null;
        this.isLastAim = false;
        if (!this.look.from().equals(pose)) {
            // The body braked and moved while the look ran.
            boolean isPassed = this.aim < this.nextPlace();
            found = isPassed ? null : again(found, pose, found.arriveSpeed(), this.walk);
        }
        if (found != null) {
            this.keep(found, pose);
        }
    }

    private void lookFailed(Pose pose) {
        if (this.isRecheck) {
            // The curve that was in doubt is gone. The real look begins in the next tick.
            this.curve = null;
            return;
        }
        if (this.isLookAhead) {
            this.isLastAim = true;
            this.brakeToItsEnd(pose);
        } else if (this.direct == null && this.look.from().equals(pose)) {
            // From any other pose than this one the look says nothing: it is made again.
            this.reportCorner(pose);
        }
    }

    /** Holds the speed of the kept curve so that the body stands at its end. */
    private void brakeToItsEnd(Pose pose) {
        if (this.curve == null || this.curve.arriveSpeed() == 0) {
            return;
        }
        Curve braking = again(this.curve, pose, 0, this.walk);
        this.curve = null;
        if (braking != null) {
            this.keep(braking, pose);
        }
    }

    /** Names the way that failed: from the place before the last one reached to the next one. */
    private void reportCorner(Pose pose) {
        Path failed = this.path;
        int corner = Math.max(failed.getNextNodeIndex() - 1, 0);
        BlockPos from = corner > 0 ? failed.getNodePos(corner - 1) : null;
        BlockPos to = corner + 1 < failed.getNodeCount() ? failed.getNodePos(corner + 1) : null;
        this.route.cornerFailed(
                new OrderProgress.Closure(
                        from,
                        OrderProgress.headingOf(pose.yaw()),
                        failed.getNodePos(corner),
                        to,
                        this.body.testedBox()));
    }

    /** Returns the rest of a curve from another pose, or null when it has none. */
    private static @Nullable Curve again(Curve curve, Pose pose, double arriveSpeed, Walk walk) {
        return CurveStep.curveTo(
                pose,
                curve.placeX(),
                curve.placeZ(),
                curve.lineYaw(),
                curve.wantedSpeed(),
                arriveSpeed,
                walk.limits(),
                curve.isSprint());
    }

    private static boolean isAt(Pose pose, Pose planned) {
        return Math.abs(pose.x() - planned.x()) <= ROUNDING
                && Math.abs(pose.z() - planned.z()) <= ROUNDING
                && Math.abs(wrap(pose.yaw() - planned.yaw())) <= ROUNDING;
    }

    private static double wrap(double angle) {
        return Math.IEEEremainder(angle, 2 * Math.PI);
    }

    // For the Debug Stick and the tests.

    /** Whether the kept curve leads onto the line of a pass point. */
    boolean isLiningUp() {
        return this.curve != null && !Double.isNaN(this.curve.lineYaw());
    }

    /** Returns the kept curve; null while the animal brakes. */
    @Nullable
    Curve curve() {
        return this.curve;
    }

    /** Returns the room round the trunk with which the kept curve was tested, in blocks. */
    double room() {
        return this.room;
    }

    /**
     * Turns the record of the looks on or off. Off it costs nothing.
     *
     * @param isOn whether to record
     */
    void recordLooks(boolean isOn) {
        this.look.recordLooks(isOn);
    }

    /** Returns the record of the looks; null while it is off. */
    @Nullable
    CurveLook.LookRecord looks() {
        return this.look.record();
    }

    /** The places of a path. */
    private final class PathPlaces implements Places {
        private final Path path;

        private PathPlaces(Path path) {
            this.path = path;
        }

        @Override
        public int count() {
            return this.path.getNodeCount();
        }

        @Override
        public double x(int index) {
            return route.x(this.path, index);
        }

        @Override
        public double z(int index) {
            return route.z(this.path, index);
        }

        @Override
        public double lineYaw(int index) {
            return route.lineYaw(this.path, index);
        }

        @Override
        public double stopDistance() {
            return route.stopDistance();
        }

        @Override
        public double goalSpeedX() {
            return route.goalSpeedX();
        }

        @Override
        public double goalSpeedZ() {
            return route.goalSpeedZ();
        }
    }

    /**
     * The one place of a direct request.
     *
     * @param moveX how far the place moved since the request of the tick before, in blocks
     * @param moveZ how far the place moved since the request of the tick before, in blocks
     */
    private record DirectPlace(
            double placeX, double placeZ, double speedModifier, double moveX, double moveZ)
            implements Places {
        private boolean isReached(Pose pose) {
            return this.isNear(pose.x(), pose.z(), LINE_BLOCKS);
        }

        private boolean isNear(double x, double z, double blocks) {
            return Math.hypot(this.placeX - x, this.placeZ - z) <= blocks;
        }

        /**
         * Whether the planned place still serves a request: one that stands must be it exactly, for
         * there the animal comes to its rest.
         */
        private boolean isStillMeantBy(DirectPlace request, Pose pose, boolean isExact) {
            if (isExact) {
                return this.isNear(request.placeX, request.placeZ, 0);
            }
            double way = Math.hypot(request.placeX - pose.x(), request.placeZ - pose.z());
            double blocks = Math.max(SAME_PLACE_BLOCKS, SAME_PLACE_SHARE * way);
            return this.isNear(request.placeX, request.placeZ, blocks);
        }

        private boolean isStanding() {
            return this.moveX == 0 && this.moveZ == 0;
        }

        @Override
        public int count() {
            return 1;
        }

        @Override
        public double x(int index) {
            return this.placeX;
        }

        @Override
        public double z(int index) {
            return this.placeZ;
        }

        @Override
        public double lineYaw(int index) {
            return Double.NaN;
        }

        @Override
        public double stopDistance() {
            return 0;
        }

        @Override
        public double goalSpeedX() {
            return this.moveX;
        }

        @Override
        public double goalSpeedZ() {
            return this.moveZ;
        }
    }
}
