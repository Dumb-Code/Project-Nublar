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
 * curve the animal brakes, and the planner <b>looks</b>: each place ahead at each of a few speeds
 * is a candidate, the soonest first, and the first one whose whole way is free is kept. A look that
 * is longer than the work of one tick goes on in the next one. It leaves no candidate out.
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

    /**
     * After a look that found no way on, the next one begins so many ticks later: from a nearer
     * pose there may be one (a guess, as the pause after a failed corner).
     */
    static final int CLOSED_TICKS = 20;

    /** On a straight way the animal looks for a sooner one so often: half a second (design). */
    private static final int LOOK_AGAIN_TICKS = 10;

    /**
     * A direct place that stood for so many ticks is the planned one exactly (20 is a guess). Many
     * behaviours refresh their place only every few ticks: planned anew at each stop between two
     * moves, the animal would never get to walk.
     */
    private static final int STANDING_TICKS = 20;

    /** A body can be past a place that is less far away than this, in blocks: vanilla's rule. */
    private static final double PAST_BLOCKS = 2;

    /** A body is on the line of a pass point within this, in blocks and radians (task W7). */
    static final double LINE_BLOCKS = 0.25;

    static final double LINE_ANGLE = Math.toRadians(3);

    /** So many radii a body needs to turn onto a line (task W11). */
    static final int LINE_UP_RADII = 2;

    /**
     * A body this near an end before its place is there, in blocks (a guess). It comes nearer in
     * halves, so it stands at most twice as far from what is in its way.
     */
    private static final double NEARER_BLOCKS = 0.1;

    /** For so long a body stands at most to look on from the exits of its ways back (a guess). */
    private static final int MOST_EXIT_TICKS = 8;

    /** A blocked body slides back to its lane from at most so far beside it, in blocks (D388). */
    private static final double LANE_BLOCKS = 0.25;

    /** A body that is less than this beside its lane is in it, in blocks (a guess). */
    private static final double LANE_ROUNDING = 1.0E-3;

    /** How far a body slides back to its lane in one tick, in blocks (today's start value). */
    private static final double SLIDE_BLOCKS = 0.02;

    /** So near a corner that failed another failure is the same one, in blocks (a guess). */
    private static final double FAILED_BLOCKS = 8;

    /** After so many ticks the body may try a corner that failed again (a guess). */
    private static final int FAILED_TICKS = 400;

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

    /**
     * A place on the straight way to the direct one, while no curve leads to that: the animal goes
     * as near to it as it can, as a hunter does whose prey stands behind a fence. Null for none.
     */
    private @Nullable DirectPlace nearer;

    /** The part of the straight way that the last try took, and when the next one may begin. */
    private double nearerShare = 1;

    private int nearerTick;

    /** For how many ticks the direct request has stood still. */
    private int stoodTicks;

    /** The places of the walk: the path or the direct request. */
    private @Nullable Places places;

    /** The curves that are kept. */
    private final WalkPlan plan;

    /** What the look that runs is for. */
    private Purpose purpose = Purpose.ANY;

    /** The ticks of this planner so far. */
    private int ticks;

    /** The ticks until the next look for a sooner way. */
    private int lookAgainTicks;

    /** A way that ends near, while a look for a longer one runs; null for none. */
    private WalkPlan.@Nullable Leg shortWay;

    /** Looks on from the exit of a way back, while the body still stands. */
    private final CurveLook exitLook;

    /** The way back whose exit it looks on from; null for none. */
    private @Nullable WayBack wayBack;

    /** The best one of this stand. It is taken when nothing leads on from any. */
    private @Nullable WayBack bestWayBack;

    private int exitTicks;

    /** Whether the plan begins with a way back, or with the curve behind one. */
    private boolean isComingOut;

    /**
     * The way that the body walks while its look still tests the rest of it; null for none. Until
     * then the plan holds this way.
     */
    private @Nullable Curve firstStretch;

    /**
     * Whether nothing led on from the end of its last way. It takes no short way straight on from
     * there before it has looked at all others: it would go from place to place and stop at each.
     */
    private boolean isAtDeadEnd;

    /** The places from which nothing led on: a bit for each, the first one for a place. */
    private long tried;

    private int triedBase;

    /** Whether a standing body moves to the middle of its lane, tick by tick. */
    private boolean isSliding;

    /** Whether the body went backward already on its way to the direct place. */
    private boolean hasGoneBack;

    /** Where the body stood when a corner failed; null for none. */
    private @Nullable Pose failedAt;

    private int failedTick;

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
        this.exitLook = new CurveLook(body, testsPerTick, playsPerTick);
        this.exitLook.keepTestedSpace();
        this.plan = new WalkPlan(body);
    }

    /** A way straight back and the curve behind it. */
    private record WayBack(WalkPlan.Leg back, WalkPlan.Leg exit) {}

    /** What a look is for. */
    private enum Purpose {
        /** The body has no way: any one will do. */
        ANY,
        /** A sooner way than the kept one. */
        SOONER,
        /** A way on from the kept one. */
        WAY_ON,
        /** Another way in place of the kept one: nothing leads on from that. */
        OTHER,
        /** None: it tests the rest of a way that is in doubt. */
        RECHECK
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

        /** Returns whether the body falls, with nothing under it and no water round it. */
        boolean isInAir();

        /**
         * Returns the pace at which the body may go backward now to get room for its circle, in
         * blocks per tick; 0 when it may not.
         */
        double backPace();

        /** Returns whether a block stopped the last move, or the body lies in one. */
        boolean isBlocked();

        /** Returns the longest way of one interval test, in blocks. */
        double interval();

        /**
         * Moves the body aside with no turn, if its box is free there or gets out of a block.
         *
         * @return whether the body moved
         */
        boolean slide(double x, double z);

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

        /** Returns whether the places from one to another lie as high as the body stands. */
        boolean isLevel(Path path, int from, int to);

        /**
         * Returns whether the body stands on the floor of a place at the end of a way to it.
         *
         * @param end the pose at the end of the way that was tested last
         */
        boolean isOnFloorOf(Path path, int index, Pose end);

        /**
         * Returns the yaw of the line through a pass point, in radians; NaN for a place that is
         * none, or is none any more.
         */
        double lineYaw(Path path, int index);

        /**
         * Returns whether the way goes on behind a pass point, in the world of this tick: straight
         * on until the trunk is out, or the flight of a jump. True for any other place.
         *
         * @param end the pose in which the body comes to the point
         */
        default boolean isWayOnFree(Path path, int index, Pose end) {
            return true;
        }

        /** Returns whether a body is lined up in a pass point, until its trunk is out. */
        default boolean isOnLine(Pose pose) {
            return false;
        }

        /** Returns whether a swimmer still has to climb out of the water behind a place. */
        default boolean isBeforeLedge(Path path, int index) {
            return false;
        }

        /**
         * Gives up the line through the next gap of the path in use: from where the body stands no
         * way leads onto it.
         *
         * @return whether there was one
         */
        default boolean giveUpGap() {
            return false;
        }

        /**
         * Moves a path on by one place.
         *
         * @param isThere whether the body came to the place, or only went past it
         */
        void moveOn(Path path, boolean isThere);

        /**
         * Returns the last place to which the body can walk: the take-off of the next jump, else
         * the goal. Only {@link WalkPlanner#passJump} moves a path on from a take-off.
         */
        int lastPlace(Path path);

        /** Returns the speed modifier of the walk. */
        double speedModifier();

        /** Returns whether the order lets the animal sprint now. */
        boolean isSprint();

        /** Returns how far before the last place of the path the walk ends, in blocks. */
        double stopDistance();

        /** Returns how far beside the last place of the path a walk may end, in blocks. */
        default double besideGoal() {
            return 0;
        }

        /** Returns the speed of the goal along x, in blocks per tick: that of the prey, or 0. */
        double goalSpeedX();

        /** Returns the speed of the goal along z, in blocks per tick: that of the prey, or 0. */
        double goalSpeedZ();

        /**
         * Returns whether a path ends at a place because the animal acts there: it eats, drinks or
         * bites. Such a walk is over when it can, and not when the body is near the place.
         */
        default boolean endsAtAct(Path path, int index) {
            return false;
        }

        /** Returns whether the animal can act where it stands. */
        default boolean canAct() {
            return false;
        }

        /** Returns {@link CurveLook.Places#mayEndAt}. */
        default boolean mayEndAt(Path path, int index, Pose end) {
            return true;
        }

        /** Returns {@link CurveLook.Places#mayCreepTo}. */
        default boolean mayCreepTo(Path path, int index) {
            return true;
        }

        /** Returns {@link CurveLook.Places#mayGoBackFor}. */
        default boolean mayGoBackFor(Path path, int index) {
            return true;
        }

        /**
         * Hears that no curve leads to the end of the path, and may move that end to another pose
         * from which the animal can act.
         *
         * @return whether it did, or gave the walk up; false when the look goes on as for any place
         */
        default boolean comesInElsewhere() {
            return false;
        }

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
        this.look.begin(places, index, index, pose, this.walkOnPath(), null, false);
        this.look.startTick();
        this.look.goOn();
        boolean isFree = !this.look.isRunning() && this.look.hasFound();
        this.look.stop();
        return isFree;
    }

    /**
     * Moves the path in use on from a take-off to its landing: the jump begins now.
     *
     * @param path the path in use
     */
    void passJump(Path path) {
        path.advance();
        this.dropCurve();
    }

    /** Drops the curve and the look: the path ends elsewhere now. */
    void lookAnew() {
        this.dropCurve();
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
        double moveX = this.lastAsked == null ? 0 : x - this.lastAsked.placeX();
        double moveZ = this.lastAsked == null ? 0 : z - this.lastAsked.placeZ();
        this.asked = new DirectPlace(x, z, speedModifier, moveX, moveZ);
        this.stoodTicks = this.asked.isStanding() ? this.stoodTicks + 1 : 0;
    }

    // The tick.

    /** Drives the body for one tick. With nowhere to go it does nothing: then the body brakes. */
    void tick() {
        this.ticks++;
        this.lookAgainTicks--;
        DirectPlace request = this.asked;
        this.asked = null;
        this.lastAsked = request;
        if (this.body.hasOperation()) {
            this.dropCurve();
            return;
        }
        if (this.body.isInAir()) {
            // No step is free for a body high over the ground. Its plan waits until it has landed.
            return;
        }
        if (this.hasPath()) {
            this.slideIntoLane(this.path);
        }
        if (this.isSliding) {
            // All the way first: a look from each hair of it would take seconds.
            this.isSliding = this.hasPath() && this.slideToLane(this.path);
            if (this.isSliding) {
                return;
            }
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

        this.dropWhatChanged(pose);
        boolean waits =
                this.direct == null
                        ? this.hasPath() && this.waitsForItsJump(this.path, pose)
                        : this.nearer == null && this.ticks < this.nearerTick;
        if (this.plan.isEmpty() && waits) {
            this.brake(pose);
            return;
        }
        if (this.walk.speed() > 0) {
            this.checkPlan(pose);
            if (this.direct != null && (this.nearer != null || request.isStanding())) {
                this.brakeToItsEnd(pose);
            }
            if (this.plan.isEmpty()
                    || this.look.isRunning()
                    || this.isWayOnDue()
                    || this.isNearItsEnd(pose)
                    || this.mayFindSooner(pose)) {
                this.look(pose);
            }
        }
        if (this.plan.isEmpty()) {
            this.brake(pose);
        } else {
            Pose next = this.plan.planned();
            this.body.drive(next.speed(), next.bend(), this.walk.isSprint());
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
            this.hasGoneBack = false;
            this.goAllTheWay();
            this.nearerTick = 0;
        }
        if (this.nearer != null && this.isAtNearer(pose)) {
            this.dropCurve();
            this.goAllTheWay();
        }
        this.directModifier = request == null ? 0 : request.speedModifier();
        this.places = request == null ? this.pathPlaces : this.direct;
        if (this.nearer != null) {
            this.places = this.nearer;
        }
    }

    private void goAllTheWay() {
        this.nearer = null;
        this.nearerShare = 1;
    }

    /** No curve leads to the direct place: the next look is for one that ends before it. */
    private void tryNearer(Pose pose) {
        this.nearerShare /= 2;
        this.nearer = this.direct.onTheWay(pose, this.nearerShare);
        if (this.isAtNearer(pose)) {
            this.goAllTheWay();
            this.nearerTick = this.ticks + CLOSED_TICKS;
        }
    }

    private boolean isAtNearer(Pose pose) {
        return this.nearer.isNear(pose.x(), pose.z(), NEARER_BLOCKS);
    }

    /**
     * Whether a request stands for good. Near the body that counts at once: in the time of the wait
     * it would come into its braking distance and run past the place.
     */
    private boolean isExact(DirectPlace request, Pose pose) {
        double near = STANDING_TICKS * pose.speed() + this.body.limits().brakingWay(pose.speed());
        return this.stoodTicks >= STANDING_TICKS
                || (this.stoodTicks > 0 && request.isNear(pose.x(), pose.z(), near));
    }

    /**
     * Drops the curve and the look when the pace, the order, the body or its line changed. Only a
     * new pace does not end a way backward: the body would go forward again to where it came from.
     */
    private void dropWhatChanged(Pose pose) {
        Walk now =
                this.direct == null ? this.walkOnPath() : this.walkAt(this.directModifier, false);
        boolean hasLineMoved =
                !this.plan.isEmpty()
                        && this.plan.last().place() >= this.nextPlace()
                        && Double.compare(
                                        this.plan.last().line(),
                                        this.places.lineYaw(this.plan.last().place()))
                                != 0;
        double backPace = this.goesBackward() ? this.body.backPace() : 0;
        if (this.progress.order() != this.order || hasLineMoved) {
            this.dropCurve();
        } else if (now != this.walk && (backPace == 0 || now.speed() == 0)) {
            this.dropCurve();
        } else if (now != this.walk) {
            this.plan.changePaces(now.speed(), backPace);
            this.workOutAgain(pose, now);
        }
        this.walk = now;
        this.order = this.progress.order();
    }

    /** Goes on along the plan from where the body is now, while a look tests the rest of it. */
    private void workOutAgain(Pose pose, Walk walk) {
        this.look.stop();
        this.firstStretch = null;
        if (this.plan.workOutAgain(pose, walk)) {
            this.purpose = Purpose.RECHECK;
            Curve now = this.plan.first().curve();
            double room = this.plan.first().room();
            this.look.beginWith(this.places, now, this.plan.second(), room, pose, walk);
            this.plan.goOn(pose, walk);
        }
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
     * Tests the next steps of the plan. A body that is not where the curve put it is on no tested
     * way, however near it is: the rest of the curve is worked out and tested again. While that
     * runs the body goes on only if its braking distance is free, else it brakes.
     */
    private void checkPlan(Pose pose) {
        if (this.plan.isEmpty()) {
            return;
        }
        if (this.plan.isDone(pose)) {
            this.isAtDeadEnd = this.plan.last().hasBeenClosed();
            this.dropCurve();
        } else if (this.plan.isKept(pose)) {
            this.plan.goOn(pose, this.walk);
        } else {
            this.workOutAgain(pose, this.walk);
        }
    }

    /**
     * Brakes on the present bend, or straight on the line of a pass point. A step that is not free
     * is not made.
     */
    private void brake(Pose pose) {
        double bend = this.hasPath() && this.route.isOnLine(pose) ? 0 : pose.bend();
        Pose next = CurveStep.next(pose, 0, bend, this.walk.limits(), this.walk.isSprint());
        if (next.speed() == 0 || this.body.isFree(pose, next, 0)) {
            this.body.drive(0, bend, this.walk.isSprint());
        } else {
            this.body.halt();
        }
    }

    private void dropCurve() {
        this.plan.clear();
        this.firstStretch = null;
        this.shortWay = null;
        this.wayBack = null;
        this.bestWayBack = null;
        this.isComingOut = false;
        this.tried = 0;
        this.look.stop();
    }

    // The path.

    private boolean hasPath() {
        return this.path != null && !this.path.isDone();
    }

    /** Moves the path on past each place that the body reached. */
    private void movePathOn(Path path, Pose pose) {
        int end = -1;
        if (!this.plan.isEmpty()
                && this.plan.isDone(pose)
                && !this.plan.last().isRunUp()
                && this.route.isAtHeight(path, this.plan.last().place())) {
            end = this.plan.last().place();
        }
        while (!path.isDone()) {
            int next = path.getNextNodeIndex();
            if (this.isTakeOff(path, next)) {
                return;
            }
            boolean isThere = this.isThere(path, next, pose) || next == end;
            if (!isThere && next > end && !this.isPast(path, next, pose)) {
                return;
            }
            this.route.moveOn(path, isThere);
        }
    }

    /**
     * Whether the kept curve is over and its place is not reached: it lies at another height, or it
     * is a take-off with no jump.
     */
    private boolean endedAtAnotherHeight(Pose pose) {
        return !this.plan.isEmpty()
                && this.hasPath()
                && this.plan.isDone(pose)
                && !this.plan.last().isRunUp()
                && this.nextPlace() <= this.plan.last().place();
    }

    /** Whether only a jump goes on from a place of the path. */
    private boolean isTakeOff(Path path, int index) {
        return index == this.route.lastPlace(path) && index < path.getNodeCount() - 1;
    }

    /** Whether the body came to its next take-off. It stands there, and turns back to no place. */
    private boolean waitsForItsJump(Path path, Pose pose) {
        int next = path.getNextNodeIndex();
        return this.isTakeOff(path, next) && this.isThere(path, next, pose);
    }

    private boolean goesBackward() {
        return !this.plan.isEmpty() && this.plan.first().curve().wantedSpeed() < 0;
    }

    /** Whether the body came to a place; to a pass point only on its line. */
    private boolean isThere(Path path, int index, Pose pose) {
        if (!this.route.isAtHeight(path, index)) {
            return false;
        }
        if (this.route.endsAtAct(path, index)) {
            return pose.speed() == 0 && this.route.canAct();
        }
        if (index == path.getNodeCount() - 1 && this.goesBackward()) {
            // It passes its goal on the way back that gives it room to come there.
            return false;
        }
        double x = this.route.x(path, index) - pose.x();
        double z = this.route.z(path, index) - pose.z();
        double line = this.route.lineYaw(path, index);
        if (!Double.isNaN(line)) {
            double ahead = z * Math.cos(line) - x * Math.sin(line);
            return ahead <= Math.abs(pose.speed()) / 2
                    && ahead > -PAST_BLOCKS
                    && isOnLine(pose, this.route.x(path, index), this.route.z(path, index), line);
        }
        double reach = this.route.reach(path, index);
        return (Math.abs(x) < reach && Math.abs(z) < reach)
                || (index == path.getNodeCount() - 1
                        && Math.hypot(x, z) <= this.route.stopDistance());
    }

    /** Whether a body is on the line through a place, and faces along it. */
    static boolean isOnLine(Pose pose, double x, double z, double lineYaw) {
        double aside = (x - pose.x()) * Math.cos(lineYaw) + (z - pose.z()) * Math.sin(lineYaw);
        return Math.abs(aside) <= LINE_BLOCKS && Math.abs(wrap(lineYaw - pose.yaw())) <= LINE_ANGLE;
    }

    /**
     * Whether the body is past a place along the stretch that leads to it. On a curve to a later
     * place it may be any way beside it, and also past it along the stretch behind it.
     */
    private boolean isPast(Path path, int index, Pose pose) {
        if (index == path.getNodeCount() - 1 || !Double.isNaN(this.route.lineYaw(path, index))) {
            return false;
        }
        boolean isPassedOnCurve = !this.plan.isEmpty() && this.plan.last().place() > index;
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
        if (this.body.isBlocked() && !this.isLiningUp()) {
            this.slideToLane(path);
        }
    }

    /** Moves the body a hair to the middle of its lane, and returns whether it was beside it. */
    private boolean slideToLane(Path path) {
        int next = path.getNextNodeIndex();
        if (next == 0) {
            return false;
        }
        Pose pose = this.body.pose();
        double fromX = this.route.x(path, next - 1);
        double fromZ = this.route.z(path, next - 1);
        double laneX = this.route.x(path, next) - fromX;
        double laneZ = this.route.z(path, next) - fromZ;
        double lengthSqr = laneX * laneX + laneZ * laneZ;
        if (lengthSqr == 0) {
            return false;
        }
        double wayX = pose.x() - fromX;
        double wayZ = pose.z() - fromZ;
        double share = (wayX * laneX + wayZ * laneZ) / lengthSqr;
        double asideX = share * laneX - wayX;
        double asideZ = share * laneZ - wayZ;
        double blocks = Math.hypot(asideX, asideZ);
        if (blocks <= LANE_ROUNDING || blocks > LANE_BLOCKS) {
            return false;
        }
        double step = Math.min(1, SLIDE_BLOCKS / blocks);
        return this.body.slide(asideX * step, asideZ * step);
    }

    // The look.

    /**
     * Whether the way on from the last curve is not looked for yet. When the body walks that curve,
     * and it leads as far as the look saw, a sooner way to a later place comes first.
     */
    private boolean isWayOnDue() {
        return !this.plan.isEmpty()
                && !this.plan.isFull()
                && !this.goesBack()
                && !(this.plan.isOnLast() && this.isFarEnough())
                && this.plan.last().place() < this.places.count() - 1
                && !this.plan.last().isClosed(this.ticks)
                && !this.isLiningUp();
    }

    /**
     * Whether the last curve leads as far as the look saw, and that was a short time ago. On the
     * straight end of a curve the look for a sooner way tells when there is more to see.
     */
    private boolean isFarEnough() {
        WalkPlan.Leg last = this.plan.last();
        return last.isFarthest()
                && (this.lookAgainTicks > 0
                        || CurveLook.isStraight(last.curve(), this.body.pose()));
    }

    /**
     * Whether the body is so near the end of its last curve that it must know the next one. Past a
     * pass point it looks only when it has come to the point.
     */
    private boolean isNearItsEnd(Pose pose) {
        if (this.plan.isEmpty() || !this.plan.isOnLast() || this.goesBack()) {
            return false;
        }
        double headStart = LOOK_AHEAD_TICKS * pose.speed();
        Curve curve = this.plan.last().curve();
        return !this.isLiningUp()
                && this.plan.last().place() + 1 < this.places.count()
                && CurveStep.wayLeft(curve, pose, this.walk.limits())
                        <= this.walk.limits().brakingWay(pose.speed()) + headStart;
    }

    /**
     * Whether the plan ends with a way backward. The body goes to its end: a look on the way would
     * lead it forward again to where it came from.
     */
    private boolean goesBack() {
        return this.plan.last().curve().wantedSpeed() < 0;
    }

    /**
     * Whether it is time to look for a sooner way: later places came near, or the body came out of
     * its turn and can go faster. Before a line the way that is kept is walked.
     */
    private boolean mayFindSooner(Pose pose) {
        if (!this.plan.isOnLast() || this.isLiningUp() || this.goesBack()) {
            return false;
        }
        Curve curve = this.plan.last().curve();
        boolean isLast = this.plan.last().place() == this.places.count() - 1;
        boolean isFastest = curve.wantedSpeed() >= this.walk.speed();
        return this.lookAgainTicks <= 0
                && !(isLast && isFastest)
                && CurveLook.isStraight(curve, pose);
    }

    /** Goes on with the look, or begins one, and takes its result. */
    private void look(Pose pose) {
        if (this.wayBack != null) {
            this.lookOnFromTheExit(pose);
            return;
        }
        if (this.plan.isEmpty() && this.purpose != Purpose.RECHECK && this.purpose != Purpose.ANY) {
            // The way that was kept is lost, and with it what the look was for.
            this.look.stop();
        }
        this.look.startTick();
        if (!this.look.isRunning()) {
            if (this.isNearItsEnd(pose) && this.plan.last().isClosed(this.ticks)) {
                this.brakeToItsEnd(pose);
                return;
            }
            this.beginLook(pose);
        } else if (this.purpose != Purpose.WAY_ON || this.plan.isOnLast()) {
            this.look.walkedTo(pose);
        }
        // A look that is through early leaves the rest of its work to the one that follows it.
        while (this.look.isRunning()) {
            this.look.goOn();
            if (this.look.isRunning()) {
                this.walkFirstStretch(pose);
                this.brakeWhenNear(pose);
                return;
            }
            this.dropFirstStretch();
            if (this.look.hasFound()) {
                this.take(pose);
            } else {
                this.lookFailed(pose);
            }
        }
    }

    /**
     * Lets a body that moves go on along the way under test while it looks for its first one. A
     * light body stands after 3 ticks of braking, and the test of a long way takes as many.
     */
    private void walkFirstStretch(Pose pose) {
        if (this.purpose != Purpose.ANY || this.look.hasRunUps()) {
            return;
        }
        Curve way = pose.speed() > 0 ? this.look.firstStretch() : null;
        if (way != null && way == this.firstStretch && !this.plan.isEmpty()) {
            return;
        }
        this.dropFirstStretch();
        if (way != null) {
            int place = this.look.foundPlace();
            WalkPlan.Leg leg = new WalkPlan.Leg(way, this.places, place, this.look.margin(), false);
            this.firstStretch = this.plan.replace(null, leg, pose, this.walk) ? way : null;
        }
    }

    private void dropFirstStretch() {
        if (this.firstStretch != null) {
            this.firstStretch = null;
            this.plan.clear();
        }
    }

    private void beginLook(Pose pose) {
        if (this.plan.isEmpty()) {
            this.beginLook(Purpose.ANY, pose, false);
        } else if (this.isWayOnDue() || this.isNearItsEnd(pose)) {
            this.lookForAWayOn(pose);
        } else if (!this.isComingOut || this.plan.last().isFarthest()) {
            this.beginLook(Purpose.SOONER, pose, false);
        } else {
            // The exit of a way back was chosen for the way that leads on from it.
            this.lookForAWayOn(pose);
        }
    }

    /**
     * Whether the body may go backward for its next turn: once, until it has got on along its way
     * ({@link OrderProgress#beginBackOut}).
     */
    private boolean mayGoBack() {
        return this.direct == null
                ? !isNearAShortEnd(this.path) && this.progress.mayBackOut(this.corner(this.path))
                : !this.hasGoneBack;
    }

    /**
     * Whether the next places of a path end short of its goal, before a wall or a bank. No animal
     * goes backward to stand nearer to a goal that it cannot reach.
     */
    static boolean isNearAShortEnd(Path path) {
        return !path.canReach()
                && path.getNodeCount() - path.getNextNodeIndex() <= CurveLook.PLACES_AHEAD;
    }

    private void noteWayBack() {
        if (this.direct == null) {
            this.progress.beginBackOut(this.corner(this.path));
        } else {
            this.hasGoneBack = true;
        }
    }

    /** Returns the last place of a path that the body came to: the corner that fails with it. */
    private BlockPos corner(Path path) {
        return path.getNodePos(Math.max(path.getNextNodeIndex() - 1, 0));
    }

    private void beginLook(Purpose why, Pose pose, boolean hasRunUps) {
        this.purpose = why;
        this.look.setMayGoBack(why == Purpose.ANY && this.mayGoBack());
        int first = this.nextPlace();
        int last = this.places.passPointFrom(first);
        this.look.begin(this.places, first, last, pose, this.walk, null, hasRunUps);
        this.avoidFailedCorner();
        if (why == Purpose.SOONER) {
            Curve curve = this.plan.last().curve();
            Curve now = WalkPlan.again(curve, pose, this.walk);
            double ticks =
                    now == null
                            ? Double.POSITIVE_INFINITY
                            : CurveStep.arrivalTicks(now, this.walk.limits());
            double yaw = WalkPlan.endOf(curve, this.walk).yaw();
            this.look.onlySoonerThan(ticks, this.plan.last().place(), yaw);
        } else if (why == Purpose.OTHER) {
            this.look.leaveOut(this.tried, this.triedBase, true);
            if (this.isComingOut) {
                // Straight on it would only come back to where it stood.
                this.look.leaveOutStraightOn();
            }
        }
    }

    /**
     * Looks for a way that goes on from the last curve: from the straight way behind its turn, or
     * from its end when it leads onto a line or backward.
     */
    private void lookForAWayOn(Pose pose) {
        this.purpose = Purpose.WAY_ON;
        this.look.setMayGoBack(false);
        WalkPlan.Leg end = this.plan.last();
        int first = Math.max(end.place() + 1, this.nextPlace());
        int last = this.places.passPointFrom(first);
        boolean isFromItsEnd = !end.goesOnFromTurn();
        Pose from = this.plan.isOnLast() ? pose : end.curve().from();
        if (isFromItsEnd) {
            from = WalkPlan.endOf(end.curve(), this.walk);
        }
        Curve kept = isFromItsEnd ? null : end.curve();
        this.look.begin(this.places, first, last, from, this.walk, kept, true);
        this.avoidFailedCorner();
        this.look.leaveOut(end.tried(), end.place() + 1, false);
        // Near a short end no way back will come, so straight on is as good now as after a stop.
        boolean hasNoWayBack = this.direct == null && isNearAShortEnd(this.path);
        if (!hasNoWayBack && !this.isNearItsEnd(pose)) {
            this.look.noLastChoice();
        }
    }

    private int nextPlace() {
        return this.direct == null ? this.path.getNextNodeIndex() : 0;
    }

    /**
     * Takes the way of a finished look, from where the body is now. The plan stays when the first
     * steps of the new way are not free any more.
     */
    private void take(Pose pose) {
        this.lookAgainTicks = LOOK_AGAIN_TICKS;
        // The body can have gone past the place while the look ran.
        if (this.purpose == Purpose.RECHECK || this.look.foundPlace() < this.nextPlace()) {
            return;
        }
        int place = this.look.foundPlace();
        double room = this.look.margin();
        WalkPlan.Leg found = new WalkPlan.Leg(this.look.found(), this.places, place, room, false);
        found.setFarthest(this.look.isFarthest());
        if (this.purpose == Purpose.ANY && !this.look.hasRunUps() && this.isShort(found, pose)) {
            this.shortWay = found;
            this.beginLook(Purpose.ANY, pose, true);
            return;
        }
        if (this.purpose == Purpose.ANY && this.mustGiveUpGap(found, pose)) {
            this.beginLook(Purpose.ANY, pose, false);
            return;
        }
        if (this.purpose == Purpose.ANY && this.missesLine(found, pose) && !this.lookedStanding()) {
            // It brakes, and goes backward from its stand.
            this.shortWay = null;
            return;
        }
        this.isAtDeadEnd = false;
        if (this.shortWay != null && place < this.shortWay.place()) {
            if (this.look.goesBack()) {
                // Another way back may still lead farther.
                this.look.refuseFound();
            } else {
                this.takeShortWay(pose);
            }
            return;
        }
        Curve way = this.look.foundRunUp();
        boolean isOn = this.purpose == Purpose.WAY_ON;
        int before = isOn ? this.plan.last().place() : this.nextPlace() - 1;
        WalkPlan.Leg runUp =
                way == null ? null : new WalkPlan.Leg(way, this.places, before, room, true);
        if (runUp != null && this.look.goesBack() && !found.isFarthest()) {
            this.beginExitLook(new WayBack(runUp, found));
            return;
        }
        if (isOn) {
            if (!this.plan.extend(runUp, found, pose, this.walk) && !this.plan.isEmpty()) {
                this.closeWayOn();
            }
        } else {
            this.tried = this.purpose == Purpose.OTHER ? this.tried : 0;
            if (this.plan.replace(runUp, found, pose, this.walk)) {
                this.isComingOut = this.look.goesBack();
                if (this.isComingOut) {
                    this.noteWayBack();
                }
            } else if (this.purpose == Purpose.ANY && pose.speed() == 0) {
                // Step by step it is not free: the next look would only find it again.
                this.look.refuseFound();
                return;
            }
        }
        this.shortWay = null;
        this.bestWayBack = null;
        // Until a way on is found, the body must be able to stand there.
        this.brakeWhenNear(pose);
    }

    /**
     * Looks on from the exit of a way back before the body takes it. The body goes backward once
     * for a turn, so the way must lead on behind it.
     */
    private void beginExitLook(WayBack found) {
        if (this.bestWayBack == null) {
            this.bestWayBack = found;
            this.exitTicks = 0;
        }
        this.wayBack = found;
        Curve exit = found.exit().curve();
        boolean isFromItsEnd = !found.exit().goesOnFromTurn();
        Pose from = isFromItsEnd ? WalkPlan.endOf(exit, this.walk) : exit.from();
        int first = found.exit().place() + 1;
        int last = this.places.passPointFrom(first);
        Curve kept = isFromItsEnd ? null : exit;
        this.exitLook.begin(this.places, first, last, from, this.walk, kept, true);
        this.exitLook.noLastChoice();
    }

    private void lookOnFromTheExit(Pose pose) {
        if (!this.look.from().equals(pose)) {
            // Something moved the body: its ways begin elsewhere now.
            this.dropCurve();
            return;
        }
        this.exitTicks++;
        this.exitLook.startTick();
        this.exitLook.goOn();
        boolean isOver = this.exitTicks >= MOST_EXIT_TICKS;
        if (this.exitLook.isRunning() && !isOver) {
            return;
        }
        WayBack checked = this.wayBack;
        this.wayBack = null;
        if (!this.exitLook.isRunning() && this.leadsOn(checked.exit().curve())) {
            this.takeWayBack(checked, pose);
        } else if (isOver) {
            this.takeWayBack(this.bestWayBack, pose);
        } else {
            this.look.refuseFound();
        }
    }

    /** Whether the look from the exit found a way that leads on farther than to the next bend. */
    private boolean leadsOn(Curve exit) {
        if (!this.exitLook.hasFound()) {
            return !this.exitLook.hasSeenAWayOn();
        }
        int place = this.exitLook.foundPlace();
        double x = this.places.x(place) - exit.placeX();
        double z = this.places.z(place) - exit.placeZ();
        return this.exitLook.isFarthest() || Math.hypot(x, z) >= this.walk.limits().radius();
    }

    private void takeWayBack(WayBack way, Pose pose) {
        this.look.stop();
        this.shortWay = null;
        this.bestWayBack = null;
        if (this.plan.replace(way.back(), way.exit(), pose, this.walk)) {
            this.isComingOut = true;
            this.noteWayBack();
            this.brakeWhenNear(pose);
        } else {
            this.reportCorner(pose);
        }
    }

    /** Takes the short way of the first look: no way with a run-up leads farther. */
    private void takeShortWay(Pose pose) {
        WalkPlan.Leg way = this.shortWay;
        this.shortWay = null;
        this.bestWayBack = null;
        if (this.plan.replace(null, way, pose, this.walk)) {
            this.brakeWhenNear(pose);
        } else if (this.direct == null && pose.speed() == 0) {
            this.reportCorner(pose);
        }
    }

    /**
     * Whether a way ends so near that there is no room to plan on from it. Then a run-up may lead
     * farther, and the short way is taken only when none does. So is one that does not lead onto
     * the line of a pass point near the body, for from its end there is less room to line up, and
     * one that leads onto it only at a creep.
     */
    private boolean isShort(WalkPlan.Leg found, Pose pose) {
        if (this.direct != null) {
            return false;
        }
        if (found.isFarthest()) {
            return !Double.isNaN(found.line())
                    && found.curve().wantedSpeed() < this.walk.paceOnCircle();
        }
        Limits limits = this.walk.limits();
        int last = this.places.passPointFrom(found.place());
        if (!Double.isNaN(this.places.lineYaw(last))) {
            double x = this.places.x(last) - pose.x();
            double z = this.places.z(last) - pose.z();
            return Math.hypot(x, z) < CurveLook.sight(limits, this.walk.speed());
        }
        // Each run-up begins with a straight way: the body walks it, and looks for a way on.
        return (!CurveLook.isStraight(found.curve(), pose)
                        || pose.speed() == 0
                        || this.isAtDeadEnd
                        || this.places.isBeforeLedge(found.place()))
                && CurveLook.distance(found.curve(), pose)
                        < limits.radius() + limits.brakingWay(this.walk.speed());
    }

    /**
     * Whether a standing body found only a way that ends before a gap, after a look with all
     * run-ups and ways back. Nearer to the gap it would have still less room to line up, so it goes
     * through as it can.
     */
    private boolean mustGiveUpGap(WalkPlan.Leg found, Pose pose) {
        return this.direct == null
                && this.look.hasRunUps()
                && this.lookedStanding()
                && !found.isFarthest()
                && this.route.giveUpGap();
    }

    /** Whether the body stood when the look began: only then the look has ways back. */
    private boolean lookedStanding() {
        return this.look.from().speed() == 0;
    }

    /**
     * Whether a way does not lead onto the line of the next pass point, after a look with all
     * run-ups, and the body is nearer to that point than the room that it needs to line up.
     */
    private boolean missesLine(WalkPlan.Leg found, Pose pose) {
        if (this.direct != null || !this.look.hasRunUps() || found.isFarthest()) {
            return false;
        }
        int last = this.places.passPointFrom(found.place());
        double x = this.places.x(last) - pose.x();
        double z = this.places.z(last) - pose.z();
        return !Double.isNaN(this.places.lineYaw(last))
                && Math.hypot(x, z) < LINE_UP_RADII * this.walk.limits().radius();
    }

    /** Goes on after a look that found nothing: with the next kind of ways, if there is one. */
    private void lookFailed(Pose pose) {
        this.lookAgainTicks = LOOK_AGAIN_TICKS;
        switch (this.purpose) {
            // The real look begins in the next tick.
            case RECHECK -> this.dropCurve();
            case ANY -> {
                if (!this.look.hasRunUps()) {
                    this.beginLook(Purpose.ANY, pose, true);
                } else if (this.shortWay != null && this.mustGiveUpGap(this.shortWay, pose)) {
                    this.beginLook(Purpose.ANY, pose, false);
                } else if (this.shortWay != null
                        && this.missesLine(this.shortWay, pose)
                        && !this.lookedStanding()) {
                    // It brakes, and goes backward from its stand.
                    this.shortWay = null;
                } else if (this.shortWay != null) {
                    this.takeShortWay(pose);
                } else if (this.bestWayBack != null) {
                    this.takeWayBack(this.bestWayBack, pose);
                } else if (this.direct == null
                        && pose.speed() == 0
                        && this.look.from().isSameStand(pose)) {
                    // From any other pose than this one the look says nothing: it is made again. A
                    // body that still moves brakes first: at rest it may go backward too. Only at
                    // its food, where others push it, a hair to the side does not count.
                    if (this.route.comesInElsewhere()) {
                        // The look for the other end begins in the next tick.
                        this.dropCurve();
                    } else if (this.look.from().equals(pose)) {
                        this.reportCorner(pose);
                    }
                } else if (this.direct != null && this.look.from().equals(pose)) {
                    this.tryNearer(pose);
                }
            }
            case SOONER -> this.plan.last().setFarthest(this.look.ends(this.plan.last().place()));
            case WAY_ON -> this.nothingLeadsOn(pose);
            case OTHER -> {
                this.closeWayOn();
                this.brakeWhenNear(pose);
            }
        }
    }

    /**
     * Takes the last curve back, when the look saw far enough behind its place. So another way is
     * looked for from the curve before it, or from the body.
     */
    private void nothingLeadsOn(Pose pose) {
        if (!this.look.hasSeenAWayOn()) {
            this.closeWayOn();
            this.brakeWhenNear(pose);
        } else if (this.plan.endsWithAWayBackAndItsExit()) {
            // The two are one move: with no exit the body would go back for nothing.
            this.closeWayOn();
        } else if (!this.plan.isOnLast() && !this.plan.endsWithARunUpAndItsTurn()) {
            this.plan.takeBack();
        } else {
            if (this.tried == 0) {
                this.triedBase = this.nextPlace();
            }
            int bit = this.plan.last().place() - this.triedBase;
            if (bit >= 0 && bit < Long.SIZE) {
                this.tried |= 1L << bit;
            }
            this.closeWayOn();
            this.beginLook(Purpose.OTHER, pose, false);
        }
    }

    /** Looks for no way on from the last curve for a short time: a look found none. */
    private void closeWayOn() {
        this.plan.last().closeUntil(this.ticks + CLOSED_TICKS);
    }

    /** Lets the body come to a stand at the end of its curve: no way leads on that it knows. */
    private void brakeWhenNear(Pose pose) {
        if (this.isNearItsEnd(pose)) {
            this.brakeToItsEnd(pose);
        }
    }

    /** Holds the speed of the last curve so that the body stands at its end. */
    private void brakeToItsEnd(Pose pose) {
        if (this.plan.isEmpty()
                || !this.plan.isOnLast()
                || this.plan.last().curve().arriveSpeed() == 0) {
            return;
        }
        Curve braking = WalkPlan.again(this.plan.last().curve(), pose, 0, this.walk);
        if (braking == null) {
            this.plan.clear();
        } else {
            this.plan.change(braking);
            this.plan.goOn(pose, this.walk);
        }
    }

    /**
     * Lets the look that began find no way that only leads back to a corner that failed: the body
     * went backward from there for the room of its turn, and has to go farther.
     */
    private void avoidFailedCorner() {
        if (this.failedAt != null && this.ticks - this.failedTick <= FAILED_TICKS) {
            this.look.avoid(this.failedAt);
        }
    }

    /**
     * Names the way that failed: from the place before the last one reached to the next one, or
     * through the next one when that is a pass point.
     */
    private void reportCorner(Pose pose) {
        if (pose.speed() == 0 && this.slideToLane(this.path)) {
            this.isSliding = true;
            return;
        }
        this.shortWay = null;
        if (this.failedAt == null
                || this.ticks - this.failedTick > FAILED_TICKS
                || isBeyond(pose, this.failedAt)) {
            this.failedAt = pose;
        }
        this.failedTick = this.ticks;
        Path failed = this.path;
        int next = failed.getNextNodeIndex();
        boolean isPassPoint = !Double.isNaN(this.route.lineYaw(failed, next));
        int corner = isPassPoint ? next : Math.max(next - 1, 0);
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

    /** Whether a pose is another corner than one that failed, or the same one farther on. */
    private static boolean isBeyond(Pose pose, Pose failed) {
        double x = pose.x() - failed.x();
        double z = pose.z() - failed.z();
        double past = z * Math.cos(failed.yaw()) - x * Math.sin(failed.yaw());
        return past > 0 || Math.hypot(x, z) > FAILED_BLOCKS;
    }

    private static double wrap(double angle) {
        return Math.IEEEremainder(angle, 2 * Math.PI);
    }

    // For the Debug Stick and the tests.

    /** Whether the kept curve leads onto the line of a pass point. */
    boolean isLiningUp() {
        return !this.plan.isEmpty() && !Double.isNaN(this.plan.last().line());
    }

    /** Returns the kept curve; null while the animal brakes. */
    @Nullable
    Curve curve() {
        return this.plan.isEmpty() ? null : this.plan.first().curve();
    }

    /** Returns the curve that follows the one that the body walks; null for none. */
    @Nullable
    Curve turn() {
        return this.plan.second();
    }

    /** Returns the room round the trunk with which the kept curve was tested, in blocks. */
    double room() {
        return this.plan.isEmpty() ? 0 : this.plan.first().room();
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
    LookRecord looks() {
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
            return route.lastPlace(this.path) + 1;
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
        public boolean isWayOnFree(int index, Pose end) {
            return route.isWayOnFree(this.path, index, end);
        }

        @Override
        public boolean isLevel(int from, int to) {
            return route.isLevel(this.path, from, to);
        }

        @Override
        public boolean isOnFloorOf(int index, Pose end) {
            return route.isOnFloorOf(this.path, index, end);
        }

        @Override
        public boolean isBeforeLedge(int index) {
            return route.isBeforeLedge(this.path, index);
        }

        @Override
        public boolean mayEndAt(int index, Pose end) {
            return route.mayEndAt(this.path, index, end);
        }

        @Override
        public boolean mayCreepTo(int index) {
            return route.mayCreepTo(this.path, index);
        }

        @Override
        public boolean mayGoBackFor(int index) {
            return route.mayGoBackFor(this.path, index);
        }

        @Override
        public double stopDistance() {
            return route.stopDistance();
        }

        @Override
        public double besideGoal() {
            return route.besideGoal();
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
}
