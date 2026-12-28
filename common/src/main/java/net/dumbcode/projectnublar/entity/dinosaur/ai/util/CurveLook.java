package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep.Curve;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep.Limits;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep.Pose;
import org.jetbrains.annotations.Nullable;

/**
 * The look of the {@link WalkPlanner}: it finds the soonest free curve to the places ahead (F2.2,
 * rule 4). Each place at each of four speeds is a candidate. The candidates are tested in the order
 * of their arrival at the end of the path, first with room round the trunk and then without. The
 * first one whose whole way is free is the result.
 *
 * <p>A look has a limit of work per tick and goes on in the next one. The limit changes when the
 * result comes, never which one.
 *
 * <p>To order the candidates their curves must be played, and that costs more than the tests. So a
 * candidate is only played when it could be the soonest one ({@link State}).
 */
final class CurveLook {

    /** The free room round the trunk that a look asks for first, in blocks (design, section 4). */
    private static final double ROOM = 0.2;

    /** The speeds of a place, as shares of the wanted one; the slowest pace comes after them. */
    private static final double[] SHARES = {1, 0.7, 0.45};

    /**
     * Two arrivals this near each other are the same, in ticks: a curve is counted in whole ticks.
     */
    private static final double SAME_TICKS = 1;

    /**
     * A look has the places up to so many ahead, and the next pass point however far it is (review
     * of W9). With all of a long path one look lasted for minutes. No way is lost: later places
     * come up at the next look, and when a corner fails, the search finds any other way that is
     * really there.
     */
    private static final int PLACES_AHEAD = 16;

    /** Puts a candidate behind all others, in ticks: more than any walk takes. */
    private static final double SECOND_CHOICE_TICKS = 1.0E6;

    /** The turn of a curve is over below this heading error, in radians (a guess). */
    private static final double STRAIGHT_ERROR = 0.03;

    /** The bend grows from straight to full over this share of the radius (design, "Turn"). */
    private static final double EASE_RADII = 0.4;

    /** Nearer to the middle of its circle than this share of the radius a body cannot come. */
    private static final double INSIDE_SHARE = 0.95;

    /** A curve can end this far beside its place, in blocks ({@link CurveStep#isAtEnd}). */
    private static final double END_BLOCKS = 0.25;

    private static final double FULL_CIRCLE = Math.PI * 2;

    private final WalkPlanner.Body body;
    private final int testsPerTick;
    private final int playsPerTick;

    private boolean isRunning;
    private Places places;
    private Walk walk;
    private Pose from;
    private double margin;

    /** The margin of the last pass through the list. */
    private double lastMargin;

    private final List<Candidate> candidates = new ArrayList<>();

    /** The candidate that is tested, and after the look the free one; null for none. */
    private @Nullable Candidate tested;

    /** How far the test came: the pose, and the steps to it. */
    private Pose at;

    private int steps;

    /** The candidate of each pace that was refused last in a test. */
    private final Candidate[] refused = new Candidate[SHARES.length + 1];

    private int testsLeft;
    private int playsLeft;

    /** What the looks record while the debug or test switch is on; else null. */
    private @Nullable LookRecord record;

    /**
     * Makes the look of an animal.
     *
     * @param body the animal
     * @param testsPerTick the interval tests in one tick
     * @param playsPerTick the ticks of curves that are played in one tick; the last curve may go
     *     over it
     */
    CurveLook(WalkPlanner.Body body, int testsPerTick, int playsPerTick) {
        this.body = body;
        this.testsPerTick = testsPerTick;
        this.playsPerTick = playsPerTick;
    }

    /** Places to walk to, in their order. */
    interface Places {
        /** Returns how many places there are. The last one is the goal. */
        int count();

        /** Returns where the middle of the body stands at a place. */
        double x(int index);

        /** Returns where the middle of the body stands at a place. */
        double z(int index);

        /** Returns the yaw of the line through a pass point, in radians; NaN for no pass point. */
        double lineYaw(int index);

        /** Returns how far before the goal the walk ends, in blocks. */
        double stopDistance();

        /** Returns the speed of the goal along x, in blocks per tick. */
        double goalSpeedX();

        /** Returns the speed of the goal along z, in blocks per tick. */
        double goalSpeedZ();

        /** Returns the first pass point from a place on, or the goal when there is none. */
        default int passPointFrom(int index) {
            int place = index;
            while (place < this.count() - 1 && Double.isNaN(this.lineYaw(place))) {
                place++;
            }
            return place;
        }
    }

    /**
     * How the animal walks now.
     *
     * @param speed the wanted speed, in blocks per tick; 0 to stand
     * @param isSprint whether the top rate of turn holds
     * @param limits what the body can do
     */
    record Walk(double speed, boolean isSprint, Limits limits) {}

    /** How well the time of a candidate is known. */
    private enum State {
        /** Its time is that of the shortest way: hardly any curve beats it. */
        GUESSED,
        /** Its curve and its time are sure. */
        READY,
        /** A step of its way was not free. */
        REFUSED,
        /** No curve leads there, or the animal may not go there. */
        IMPOSSIBLE
    }

    /** A place at a speed. */
    private static final class Candidate {
        private final int place;
        private final int paceIndex;
        private final double pace;

        /** The ticks from its place to the end of the path at the wanted speed. */
        private final double restTicks;

        /** The ticks to its place. */
        private double ticks;

        private @Nullable Curve curve;
        private State state = State.GUESSED;

        /** The step that was not free, and how many steps lead to it. */
        private Pose blockedStep;

        private int stepsToBlock;

        private Candidate(int place, int paceIndex, double pace, double restTicks) {
            this.place = place;
            this.paceIndex = paceIndex;
            this.pace = pace;
            this.restTicks = restTicks;
        }

        private boolean isLeft() {
            return this.state != State.REFUSED && this.state != State.IMPOSSIBLE;
        }

        private double total() {
            return this.ticks + this.restTicks;
        }
    }

    // The planner's side.

    boolean isRunning() {
        return this.isRunning;
    }

    void stop() {
        this.isRunning = false;
    }

    /** Returns the free curve of a finished look, or null when there was none. */
    @Nullable
    Curve found() {
        return this.tested == null ? null : this.tested.curve;
    }

    /** Returns the place to which the free curve leads. */
    int foundPlace() {
        return this.tested.place;
    }

    /** Returns the room round the trunk with which the free curve was tested, in blocks. */
    double margin() {
        return this.margin;
    }

    /** Returns the pose from which the look works. */
    Pose from() {
        return this.from;
    }

    /**
     * Begins a look at some places. When the last one is a pass point, the curves onto its line
     * come first: from a nearer place the body may not be able to line up any more.
     *
     * @param places the places
     * @param first the first one that counts
     * @param last the last one that counts, at most the next pass point
     * @param pose the pose of the body
     * @param walk how the animal walks
     */
    void begin(Places places, int first, int last, Pose pose, Walk walk) {
        this.start(places, pose, walk, ROOM, 0);
        boolean endsAtPassPoint = !Double.isNaN(places.lineYaw(last));
        double restBlocks = 0;
        for (int place = places.count() - 1; place >= first; place--) {
            if (place < places.count() - 1) {
                restBlocks +=
                        Math.hypot(
                                places.x(place + 1) - places.x(place),
                                places.z(place + 1) - places.z(place));
            }
            boolean isPassPoint = place == last && endsAtPassPoint;
            if (isPassPoint || place <= Math.min(last, first + PLACES_AHEAD)) {
                this.addPlace(place, restBlocks, endsAtPassPoint && place < last);
            }
        }
    }

    /**
     * Begins a look at one curve only, worked out again from another pose.
     *
     * @param places the places
     * @param place the place of the curve
     * @param curve the curve from that pose, or null when it has none
     * @param margin the room round the trunk with which it is tested, in blocks
     * @param pose the pose of the body
     * @param walk how the animal walks
     */
    void beginWith(
            Places places, int place, @Nullable Curve curve, double margin, Pose pose, Walk walk) {
        this.start(places, pose, walk, margin, margin);
        if (curve != null) {
            Candidate only = new Candidate(place, 0, curve.wantedSpeed(), 0);
            only.curve = curve;
            only.state = State.READY;
            this.candidates.add(only);
        }
    }

    private void start(Places places, Pose pose, Walk walk, double firstMargin, double lastMargin) {
        this.isRunning = true;
        this.places = places;
        this.from = pose;
        this.walk = walk;
        this.margin = firstMargin;
        this.lastMargin = lastMargin;
        this.candidates.clear();
        this.tested = null;
        this.forgetRefused();
        this.body.resetTested();
        if (this.record != null) {
            this.record.start(this.body.boxTests());
        }
    }

    private void addPlace(int place, double restBlocks, boolean isSecondChoice) {
        double x = this.places.x(place);
        double z = this.places.z(place);
        boolean isAllowed = this.body.mayAimAt(x, z);
        Limits limits = this.walk.limits;
        double way = shortestWay(this.from, x, z, limits.radius());
        double restTicks = restBlocks / this.pace(0) + (isSecondChoice ? SECOND_CHOICE_TICKS : 0);
        for (int i = 0; i <= SHARES.length; i++) {
            double pace = this.pace(i);
            Candidate candidate = new Candidate(place, i, pace, restTicks);
            // At the pace all the way, and what it loses while it speeds up to it.
            double faster = Math.max(0, pace - this.from.speed());
            candidate.ticks = (way + faster * faster / (2 * limits.speedUp())) / pace;
            this.candidates.add(candidate);
            if (!isAllowed) {
                this.giveUp(candidate, Refusal.Reason.NOT_AT_HOME);
            }
            if (pace == limits.slowestPace()) {
                return;
            }
        }
    }

    /** Returns one of the four speeds. None is below the slowest pace of the body. */
    private double pace(int index) {
        double slowest = this.walk.limits.slowestPace();
        return index == SHARES.length
                ? slowest
                : Math.max(this.walk.speed * SHARES[index], slowest);
    }

    // The work.

    /** Gives the look the work of a new tick. */
    void startTick() {
        this.testsLeft = this.testsPerTick;
        this.playsLeft = this.playsPerTick;
    }

    /** Works until the look is through or the work of this tick is done. */
    void goOn() {
        if (this.record != null) {
            this.record.ticks++;
        }
        while (this.isRunning) {
            if (this.tested == null && !this.pick()) {
                return;
            }
            if (this.tested != null) {
                if (!this.testOn()) {
                    return;
                }
                if (this.tested != null) {
                    this.finish();
                }
            } else if (this.margin > this.lastMargin) {
                this.margin = this.lastMargin;
                this.takeAllAgain();
            } else {
                this.finish();
            }
        }
    }

    private void finish() {
        this.isRunning = false;
        if (this.record != null) {
            this.record.finish(this.body.boxTests());
        }
    }

    private void takeAllAgain() {
        this.forgetRefused();
        for (Candidate candidate : this.candidates) {
            if (candidate.state == State.REFUSED) {
                candidate.state = candidate.curve == null ? State.GUESSED : State.READY;
            }
        }
    }

    private void forgetRefused() {
        Arrays.fill(this.refused, null);
    }

    /**
     * Tests the way of the candidate on, interval by interval. {@link #tested} is null after it
     * when one was not free.
     *
     * @return false when the work of this tick is done before the way is
     */
    private boolean testOn() {
        Candidate candidate = this.tested;
        while (!CurveStep.isAtEnd(candidate.curve, this.at)) {
            if (this.testsLeft == 0) {
                return false;
            }
            this.testsLeft--;
            if (this.record != null) {
                this.record.intervals++;
            }
            Pose to = CurveStep.along(candidate.curve, this.at, this.walk.limits);
            this.steps++;
            if (!this.body.isFree(this.at, to, this.margin)) {
                candidate.blockedStep = to;
                candidate.stepsToBlock = this.steps;
                this.refused[candidate.paceIndex] = candidate;
                this.refuse(candidate, to);
                this.tested = null;
                return true;
            }
            this.at = to;
        }
        return true;
    }

    /**
     * Picks the soonest candidate that is left, and plays curves until its time is sure.
     *
     * @return false when the work of this tick is done before that
     */
    private boolean pick() {
        while (true) {
            Candidate soonest = this.soonest();
            if (soonest != null && this.playsLeft <= 0) {
                return false;
            }
            if (soonest == null
                    || (!this.isKnownBlocked(soonest) && soonest.state == State.READY)) {
                this.tested = soonest;
                this.at = this.from;
                this.steps = 0;
                return true;
            }
            if (soonest.isLeft()) {
                this.workOut(soonest);
            }
        }
    }

    /**
     * Returns the soonest candidate that is left, as far as its time is known. Among those of the
     * same tick it is the farthest one that is tested in one tick, else the nearest: on a straight
     * way all places are the same, and a long test would make the animal brake.
     */
    private @Nullable Candidate soonest() {
        double least = Double.POSITIVE_INFINITY;
        for (Candidate candidate : this.candidates) {
            if (candidate.isLeft()) {
                least = Math.min(least, candidate.total());
            }
        }
        Candidate best = null;
        double bestRank = Double.NEGATIVE_INFINITY;
        for (Candidate candidate : this.candidates) {
            if (candidate.isLeft() && candidate.total() < least + SAME_TICKS) {
                double ticks = candidate.ticks;
                double rank = ticks <= WalkPlanner.TESTS_PER_TICK ? ticks : -ticks;
                if (rank > bestRank) {
                    best = candidate;
                    bestRank = rank;
                }
            }
        }
        return best;
    }

    /**
     * Refuses a candidate that comes through the step at which the last one of its pace was
     * refused. Curves to many places are the same as long as they turn. So it is only played to
     * that step, with no block read. In a dead end nearly all candidates end here.
     */
    private boolean isKnownBlocked(Candidate candidate) {
        Candidate other = this.refused[candidate.paceIndex];
        boolean isGuessed = candidate.state == State.GUESSED;
        if (other == null || (isGuessed && !Double.isNaN(this.places.lineYaw(candidate.place)))) {
            return false;
        }
        Curve curve =
                isGuessed
                        ? this.curveTo(this.from, candidate.place, candidate.pace, candidate.pace)
                        : candidate.curve;
        Pose pose = this.from;
        for (int i = 0; i < other.stepsToBlock; i++) {
            if (CurveStep.isAtEnd(curve, pose)) {
                return false;
            }
            pose = CurveStep.along(curve, pose, this.walk.limits);
            this.playsLeft--;
        }
        // Before it must brake, a curve is the same for each speed at which it may arrive.
        if (!pose.equals(other.blockedStep)
                || (isGuessed
                        && distance(curve, pose) <= brakingWay(pose.speed(), this.walk.limits))) {
            return false;
        }
        this.refuse(candidate, pose);
        return true;
    }

    /** Plays the curve of a candidate, so that its time is sure. */
    private void workOut(Candidate candidate) {
        boolean isGoal = candidate.place == this.places.count() - 1;
        double arriveSpeed = isGoal ? 0 : candidate.pace;
        candidate.state = State.READY;
        this.play(candidate, this.curveTo(this.from, candidate.place, candidate.pace, arriveSpeed));
        if (candidate.state != State.READY) {
            return;
        }
        if (isGoal) {
            this.stopBeforeTheGoal(candidate);
            return;
        }
        arriveSpeed = this.arriveSpeed(candidate);
        if (arriveSpeed < candidate.pace) {
            this.play(candidate, withArriveSpeed(candidate.curve, arriveSpeed));
        }
    }

    /**
     * Lets the curve to the goal end at the stop distance before it, on the straight way to it,
     * with the speed of the goal along that way.
     */
    private void stopBeforeTheGoal(Candidate candidate) {
        Curve curve = candidate.curve;
        double stop = this.places.stopDistance();
        double goalX = this.places.goalSpeedX();
        double goalZ = this.places.goalSpeedZ();
        if (!Double.isNaN(curve.lineYaw()) || (stop == 0 && goalX == 0 && goalZ == 0)) {
            return;
        }
        Pose turned = this.afterItsTurn(curve);
        double toX = curve.placeX() - turned.x();
        double toZ = curve.placeZ() - turned.z();
        double way = Math.hypot(toX, toZ);
        if (way > 0) {
            double back = Math.min(stop, way) / way;
            double goalSpeed = (goalX * toX + goalZ * toZ) / way;
            this.play(
                    candidate,
                    new Curve(
                            curve.from(),
                            curve.placeX() - back * toX,
                            curve.placeZ() - back * toZ,
                            curve.lineYaw(),
                            curve.wantedSpeed(),
                            Math.clamp(goalSpeed, 0, candidate.pace),
                            curve.side(),
                            curve.isSprint()));
        }
    }

    /**
     * Returns the highest speed of its place at which a curve leads on from the end of a candidate
     * to a later place, up to the pass point after it; 0 when there is none. It is not above the
     * pace of the candidate.
     */
    private double arriveSpeed(Candidate candidate) {
        Curve curve = candidate.curve;
        boolean hasLine = !Double.isNaN(curve.lineYaw());
        double yaw = hasLine ? curve.lineYaw() : this.afterItsTurn(curve).yaw();
        int last = this.places.passPointFrom(candidate.place + 1);
        for (int i = candidate.paceIndex; i <= SHARES.length; i++) {
            double speed = this.pace(i);
            Pose end = new Pose(curve.placeX(), curve.placeZ(), yaw, speed, 0);
            // A far place lies outside the circle, so it nearly always answers at once.
            for (int place = last; place > candidate.place; place--) {
                double x = this.places.x(place);
                double z = this.places.z(place);
                if (this.body.mayAimAt(x, z)
                        && !isInsideTheCircle(end, x, z, this.walk)
                        && this.ticksOf(this.curveTo(end, place, speed, speed), speed)
                                != Integer.MAX_VALUE) {
                    return speed;
                }
            }
        }
        return 0;
    }

    /** Returns the pose of a curve in which its turn is over, or its end. */
    private Pose afterItsTurn(Curve curve) {
        Pose pose = curve.from();
        while (!isStraight(curve, pose) && !CurveStep.isAtEnd(curve, pose)) {
            pose = CurveStep.along(curve, pose, this.walk.limits);
            this.playsLeft--;
        }
        return pose;
    }

    /**
     * Returns a curve to a place. To a pass point it is null when there is none. To any other place
     * it is not played yet: its side is plain, and {@link CurveStep#curveTo} would play it and not
     * tell its ticks.
     */
    private @Nullable Curve curveTo(Pose start, int place, double pace, double arriveSpeed) {
        double x = this.places.x(place);
        double z = this.places.z(place);
        double line = this.places.lineYaw(place);
        boolean isSprint = this.walk.isSprint;
        if (Double.isNaN(line)) {
            int side = turnTo(start, x, z) < 0 ? -1 : 1;
            return new Curve(start, x, z, line, pace, arriveSpeed, side, isSprint);
        }
        return CurveStep.curveTo(start, x, z, line, pace, arriveSpeed, this.walk.limits, isSprint);
    }

    /** Gives a candidate its curve and the ticks of it. One that does not arrive is given up. */
    private void play(Candidate candidate, @Nullable Curve curve) {
        int ticks = this.ticksOf(curve, candidate.pace);
        candidate.curve = curve;
        candidate.ticks = ticks;
        if (ticks == Integer.MAX_VALUE) {
            this.giveUp(candidate, Refusal.Reason.NO_CURVE);
        }
    }

    /** Returns the ticks of a curve, {@link Integer#MAX_VALUE} for null or one with no end. */
    private int ticksOf(@Nullable Curve curve, double pace) {
        int ticks =
                curve == null ? Integer.MAX_VALUE : CurveStep.arrivalTicks(curve, this.walk.limits);
        // A curve that fails was played for about a whole circle.
        this.playsLeft -=
                ticks < Integer.MAX_VALUE
                        ? ticks
                        : (int) (FULL_CIRCLE * circle(pace, this.walk) / pace);
        if (this.record != null) {
            this.record.plays++;
        }
        return ticks;
    }

    private void refuse(Candidate candidate, Pose step) {
        candidate.state = State.REFUSED;
        this.note(candidate, Refusal.Reason.NOT_FREE, step.x(), step.z());
    }

    private void giveUp(Candidate candidate, Refusal.Reason reason) {
        candidate.state = State.IMPOSSIBLE;
        this.note(
                candidate, reason, this.places.x(candidate.place), this.places.z(candidate.place));
    }

    // Geometry.

    static boolean isStraight(Curve curve, Pose pose) {
        return Math.abs(turnTo(pose, curve.placeX(), curve.placeZ())) <= STRAIGHT_ERROR;
    }

    static double distance(Curve curve, Pose pose) {
        return Math.hypot(curve.placeX() - pose.x(), curve.placeZ() - pose.z());
    }

    /** Returns the way to a stand, with one tick more in which the body does not brake yet. */
    static double brakingWay(double speed, Limits limits) {
        return speed * speed / (2 * limits.brake()) + Math.abs(speed);
    }

    /** Returns the turn from the heading of a body to a place, from -π to π. */
    private static double turnTo(Pose pose, double x, double z) {
        return Math.IEEEremainder(Math.atan2(pose.x() - x, z - pose.z()) - pose.yaw(), FULL_CIRCLE);
    }

    /** Returns the radius of the tightest turn at a pace, in blocks. */
    private static double circle(double pace, Walk walk) {
        double rate = walk.isSprint ? walk.limits.topRate() : walk.limits.calmRate();
        return Math.max(walk.limits.radius(), pace / rate);
    }

    private static Curve withArriveSpeed(Curve curve, double arriveSpeed) {
        return new Curve(
                curve.from(),
                curve.placeX(),
                curve.placeZ(),
                curve.lineYaw(),
                curve.wantedSpeed(),
                arriveSpeed,
                curve.side(),
                curve.isSprint());
    }

    /**
     * Whether a place lies well inside the circle that a body with no bend goes into at a steady
     * speed. No curve gets there. Without this question a look near the end of a path plays some
     * ten thousand ticks of circles in vain.
     */
    static boolean isInsideTheCircle(Pose from, double x, double z, Walk walk) {
        double radius = walk.limits.radius();
        double circle = circle(from.speed(), walk);
        double turn = Math.abs(turnTo(from, x, z));
        double distance = Math.hypot(x - from.x(), z - from.z());
        // While the bend grows the body goes on, so the circle lies half of that way ahead.
        double easeWay = EASE_RADII * radius * radius / circle;
        double ahead = distance * Math.cos(turn) - easeWay / 2;
        double aside = distance * Math.sin(turn) - circle;
        return Math.hypot(ahead, aside) < INSIDE_SHARE * circle - END_BLOCKS;
    }

    /**
     * Returns the shortest way to a place: round the smallest circle and straight on. Inside the
     * circle it is the straight line, which no way beats either.
     */
    private static double shortestWay(Pose from, double x, double z, double radius) {
        double turn = Math.abs(turnTo(from, x, z));
        double distance = Math.hypot(x - from.x(), z - from.z());
        double ahead = distance * Math.cos(turn);
        double aside = distance * Math.sin(turn) - radius;
        double toMiddle = Math.hypot(ahead, aside);
        if (toMiddle <= radius) {
            return distance;
        }
        double straight = Math.sqrt(toMiddle * toMiddle - radius * radius);
        double onCircle = Math.atan2(ahead, -aside) - Math.atan2(straight, radius);
        return radius * (onCircle < 0 ? onCircle + FULL_CIRCLE : onCircle) + straight;
    }

    // The record.

    /**
     * Turns the record of the looks on or off. Off it costs nothing.
     *
     * @param isOn whether to record
     */
    void recordLooks(boolean isOn) {
        this.record = isOn ? new LookRecord() : null;
    }

    /** Returns the record of the looks; null while it is off. */
    @Nullable
    LookRecord record() {
        return this.record;
    }

    private void note(Candidate candidate, Refusal.Reason reason, double x, double z) {
        if (this.record != null) {
            this.record.refusals.add(
                    new Refusal(candidate.place, candidate.pace, this.margin, reason, x, z));
        }
    }

    /**
     * Why a look refused a candidate.
     *
     * @param place the index of its place in the path
     * @param speed its speed, in blocks per tick
     * @param margin the room of the test, in blocks
     * @param reason the reason
     * @param x where it was refused
     * @param z where it was refused
     */
    record Refusal(int place, double speed, double margin, Reason reason, double x, double z) {
        /** The kind of a refusal. */
        enum Reason {
            /** The smallest circle does not lead there. */
            NO_CURVE,
            /** The body does not fit at a step of the curve. */
            NOT_FREE,
            /** A lab hatchling may not aim there. */
            NOT_AT_HOME
        }

        @Override
        public String toString() {
            return String.format(
                    Locale.ROOT,
                    "place %d at %.3f b/t, room %.1f: %s at %.2f, %.2f",
                    this.place,
                    this.speed,
                    this.margin,
                    this.reason,
                    this.x,
                    this.z);
        }
    }

    /** What the last look did, and the most work of a look since the record is on. */
    static final class LookRecord {
        private final List<Refusal> refusals = new ArrayList<>();
        private int ticks;
        private int plays;
        private int intervals;
        private long boxesBefore;
        private long boxes;
        private int worstTicks;
        private int worstIntervals;
        private long worstBoxes;

        private void start(long boxTests) {
            this.refusals.clear();
            this.ticks = 0;
            this.plays = 0;
            this.intervals = 0;
            this.boxesBefore = boxTests;
        }

        private void finish(long boxTests) {
            this.boxes = boxTests - this.boxesBefore;
            this.worstTicks = Math.max(this.worstTicks, this.ticks);
            this.worstIntervals = Math.max(this.worstIntervals, this.intervals);
            this.worstBoxes = Math.max(this.worstBoxes, this.boxes);
        }

        /** Returns why the last look refused its candidates, in the order of the tests. */
        List<Refusal> refusals() {
            return List.copyOf(this.refusals);
        }

        /** Returns the ticks of the last look. */
        int ticks() {
            return this.ticks;
        }

        /** Returns the most ticks of a look. */
        int worstTicks() {
            return this.worstTicks;
        }

        /** Returns the most interval tests of a look. */
        int worstIntervals() {
            return this.worstIntervals;
        }

        /** Returns the numbers and the refusals as text. */
        @Override
        public String toString() {
            StringBuilder text = new StringBuilder();
            text.append("Look: ").append(this.ticks).append(" ticks, ");
            text.append(this.plays).append(" curves, ");
            text.append(this.intervals).append(" intervals, ");
            text.append(this.boxes).append(" boxes; worst ");
            text.append(this.worstTicks).append(" ticks, ");
            text.append(this.worstIntervals).append(" intervals, ");
            text.append(this.worstBoxes).append(" boxes");
            for (Refusal refusal : this.refusals) {
                text.append('\n').append(refusal);
            }
            return text.toString();
        }
    }
}
