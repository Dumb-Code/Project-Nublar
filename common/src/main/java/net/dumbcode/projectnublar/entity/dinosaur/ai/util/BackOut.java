package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import java.util.function.Predicate;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep.Limits;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep.Pose;
import org.jetbrains.annotations.Nullable;

/**
 * The way out of a place in which an animal has no room to turn (F2.2): backward once, and out
 * forward. A Triceratops at the end of a lane backs along the way by which it came. At the first
 * place where its trunk clears the walls it swings its tail into a curve, and after about an eighth
 * of a circle it walks off forward on the same turn, with no stop between.
 *
 * <p>A {@link Look} plays the way back ahead of the body, some blocks at a time, and at each pose
 * of it the curve out to both sides. An animal whose way back ends with no free curve does not
 * begin. Each step is tested once more in its own tick.
 *
 * <p>It has the body from its start to the end of the curve out, on land and in deep water. Plain
 * logic: it sees the animal through {@link Body}. One per animal, for the game thread only.
 */
final class BackOut {

    /** The turn of the curve out while the body still goes backward, in radians (design). */
    static final double BACK_TURN = 0.75;

    /** The turn of the whole curve out of a dead end, in radians: it leaves the way it came. */
    static final double WHOLE_TURN = Math.PI;

    /** The curve out goes forward for at least so much of its turn, in radians (a guess). */
    private static final double LEAST_AHEAD_TURN = 0.1;

    /** The way back is looked at so far ahead of the body, in blocks (task W13). */
    static final double LOOK_BLOCKS = 8;

    /** So long it waits for a body behind it, in ticks: 5 seconds (design, rule 8, a guess). */
    static final int WAIT_TICKS = 100;

    /** The curve out is over when less than this is left of its turn, in radians. */
    private static final double TURN_ROUNDING = 0.01;

    /** A body that is farther than this from its planned place was pushed, in blocks (a guess). */
    private static final double PUSHED_BLOCKS = 0.05;

    private final Body body;
    private final Aim aim = new Aim();
    private final Look look;
    private final TailFirst way = new TailFirst();
    private final CurveOut curveOut = new CurveOut();

    private State state = State.NONE;
    private Paces paces = Paces.NONE;

    /** The way that the body went back so far, and that at which the look began, in blocks. */
    private double backedBlocks;

    private double lookedFrom;

    /** Where the last step leads; null after a tick with none. */
    private @Nullable Pose planned;

    /** The way back at which a step was not free although the look had passed it; NaN for none. */
    private double blockedAt;

    private int waitedTicks;

    /**
     * Makes the way out of an animal.
     *
     * @param body the animal
     */
    BackOut(Body body) {
        this.body = body;
        this.look = new Look(body, this.aim);
    }

    private enum State {
        /** It does not have the body. */
        NONE,
        /** The body stands until the look is far enough ahead. */
        LOOKS,
        /** Backward along the way. */
        BACK,
        /** On the curve out. */
        OUT
    }

    /** What a tick says. */
    enum Answer {
        /** It has the body. */
        GOES_ON,
        /** The body walks forward at the end of its curve out. This tick has not moved it yet. */
        IS_OUT,
        /** No curve out is free on the way back, or something stopped the body on it. */
        NO_WAY
    }

    /** The animal, as its way out sees it. */
    interface Body extends WalkPlanner.Body {
        /** Returns whether the nose is at most a quarter block deep in a block at a pose. */
        boolean hasNoseRoom(Pose pose);

        /** Returns whether an animal or a player stands in the way of a step backward. */
        boolean meetsBody(Pose from, Pose to);

        /** Returns the pace of its calm walk, in blocks per tick; 0 while it must stand. */
        double calmPace();
    }

    // The way out.

    /**
     * Begins a way out from where the body is. It stands in the first ticks, while it looks.
     *
     * @param trail the way by which it came; with no place it goes straight back. It is the way
     *     out's own until that ends, and then what is left of it
     * @param placeX the place to which its way leads on, in blocks. When that is behind the body it
     *     turns round, else it turns only until it looks there
     * @param placeZ the place, in blocks
     */
    void begin(Trail trail, double placeX, double placeZ) {
        this.aim.begin(this.body.pose(), placeX, placeZ);
        this.way.begin(trail, 0);
        this.backedBlocks = 0;
        this.blockedAt = Double.NaN;
        this.waitedTicks = 0;
        this.planned = null;
        this.lookAnew();
    }

    /** Looks from where the body is now, which stands or brakes until that is far enough. */
    private void lookAnew() {
        this.state = State.LOOKS;
        this.lookedFrom = this.backedBlocks;
        this.look.begin(this.body.pose(), this.way);
    }

    /** Leaves the body as it is. */
    void stop() {
        this.leaveTrail();
    }

    /** Returns whether it has the body. */
    boolean isRunning() {
        return this.state != State.NONE;
    }

    /** Returns whether the body stands now because an animal or a player is in its way. */
    boolean isWaiting() {
        return this.isRunning() && this.waitedTicks > 0;
    }

    /** Returns the ticks for the whole trail and the curve out: it takes no more than these. */
    int workedOutTicks() {
        double curve = WHOLE_TURN * this.body.limits().radius();
        double blocks = LOOK_BLOCKS + this.way.trail.blocks() + curve;
        return (int) Math.ceil(blocks / Paces.of(this.body).back());
    }

    /**
     * Returns whether the body comes to a pose of a kind on its next blocks: along its way back, or
     * on the curve out once that began.
     *
     * @param blocks how far it looks, in blocks of way
     * @param partBlocks how far apart the poses are that it looks at, in blocks
     */
    boolean comesTo(double blocks, double partBlocks, Predicate<Pose> kind) {
        boolean isOut = this.state == State.OUT;
        TailFirst back = new TailFirst();
        back.begin(this.way.trail, this.way.last);
        CurveOut curve = this.curveOut.copy();
        Paces now = Paces.of(this.body);
        Limits limits = this.body.limits();
        Pose at = this.body.pose();
        double way = 0;
        double seen = 0;
        while (way < blocks && !(isOut && curve.isOver(at))) {
            at = isOut ? curve.step(at, now, limits) : back.step(at, now.back(), limits);
            if (at.speed() == 0) {
                // Something holds the body.
                return false;
            }
            way += Math.abs(at.speed());
            if (way - seen >= partBlocks) {
                seen = way;
                if (kind.test(at)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Drives the body for one tick. When it no longer has the body it says why, once. */
    Answer tick() {
        if (this.body.isInAir()) {
            // Down a step. After the landing it goes on from there.
            return Answer.GOES_ON;
        }
        if (this.body.backPace() == 0 || this.body.calmPace() == 0) {
            return this.end(Answer.NO_WAY);
        }
        this.paces = Paces.of(this.body);

        Pose pose = this.body.pose();
        if (this.state == State.OUT) {
            return this.goOut(pose);
        }
        this.backedBlocks += Math.max(0, -pose.speed());
        if (this.planned != null && isApart(pose, this.planned)) {
            this.lookAnew();
        }
        this.planned = null;
        this.look.goOn(this.backedBlocks - this.lookedFrom + LOOK_BLOCKS, this.paces);
        return this.goBack(pose);
    }

    private Answer goBack(Pose pose) {
        double free = this.look.blocks - (this.backedBlocks - this.lookedFrom);
        if (this.look.hasFound() && free <= Math.abs(pose.speed()) / 2) {
            this.state = State.OUT;
            this.curveOut.begin(pose, this.look.side, BACK_TURN, this.aim.turn(pose));
            return this.goOut(pose);
        }
        if (!this.look.hasFound()) {
            if (this.look.isClosed && pose.speed() == 0) {
                return this.end(Answer.NO_WAY);
            }
            boolean waits = this.state == State.LOOKS && !this.look.isThrough;
            double brakingWay = this.body.limits().brakingWay(pose.speed());
            if (this.look.isClosed || waits || free <= brakingWay + this.body.interval()) {
                this.brake(pose);
                return Answer.GOES_ON;
            }
        }

        this.state = State.BACK;
        Pose next = this.way.step(pose, this.paces.back(), this.body.limits());
        if (this.makesStep(pose, next)) {
            return this.waitedTicks > WAIT_TICKS ? this.end(Answer.NO_WAY) : Answer.GOES_ON;
        }
        // Something changed since the look. It looks once more from here.
        this.body.halt();
        if (this.blockedAt == this.backedBlocks) {
            return this.end(Answer.NO_WAY);
        }
        this.blockedAt = this.backedBlocks;
        this.lookAnew();
        return Answer.GOES_ON;
    }

    private Answer goOut(Pose pose) {
        if (this.curveOut.isOver(pose)) {
            return this.end(Answer.IS_OUT);
        }
        Pose next = this.curveOut.step(pose, this.paces, this.body.limits());
        if (this.makesStep(pose, next) && this.waitedTicks <= WAIT_TICKS) {
            return Answer.GOES_ON;
        }
        this.body.halt();
        return this.end(Answer.NO_WAY);
    }

    private Answer end(Answer answer) {
        this.leaveTrail();
        return answer;
    }

    /** What lies behind the body is still its way, but a curve leads off it. */
    private void leaveTrail() {
        if (this.state == State.OUT) {
            this.way.trail.clear();
        } else if (this.state != State.NONE) {
            this.way.trail.forget(this.way.last);
        }
        this.state = State.NONE;
    }

    /**
     * Drives the body to its next pose, or lets it stand while another body is in its way.
     *
     * @return false when a block is in the way: then it drove nothing
     */
    private boolean makesStep(Pose pose, Pose next) {
        if (next.speed() < 0 && this.body.meetsBody(pose, next)) {
            this.waitedTicks++;
            this.body.halt();
            return true;
        }
        if (!isFree(this.body, pose, next)) {
            return false;
        }
        this.waitedTicks = 0;
        this.body.drive(next.speed(), next.bend(), false);
        this.planned = next;
        return true;
    }

    /** Brakes on the present bend. A step that is not free is not made. */
    private void brake(Pose pose) {
        Pose next = CurveStep.next(pose, 0, pose.bend(), this.body.limits(), false);
        if (next.speed() == 0 || isFree(this.body, pose, next)) {
            this.body.drive(0, pose.bend(), false);
        } else {
            this.body.halt();
        }
    }

    private static boolean isFree(Body body, Pose from, Pose to) {
        return body.mayAimAt(to.x(), to.z()) && body.isFree(from, to, 0);
    }

    private static boolean isApart(Pose one, Pose other) {
        return Math.hypot(one.x() - other.x(), one.z() - other.z()) > PUSHED_BLOCKS;
    }

    // The two parts of the way, tick by tick.

    /** The paces backward and on the curve out, in blocks per tick. */
    private record Paces(double back, double ahead) {
        private static final Paces NONE = new Paces(0, 0);

        /** On its smallest circle the body goes no faster than it may turn there. */
        private static Paces of(Body body) {
            double onCircle = body.limits().calmRate() * body.limits().radius();
            return new Paces(
                    Math.min(body.backPace(), onCircle), Math.min(body.calmPace(), onCircle));
        }
    }

    /**
     * Goes tail first along a trail, and straight on back behind its last place. The body walked
     * that trail itself, so each bend of it is one that it can take.
     */
    private static final class TailFirst {
        /** An error of place or heading is mended over so many radii of way (a guess). */
        private static final double MEND_RADII = 0.5;

        private Trail trail;

        /** The last place that the body has passed. */
        private int last;

        private void begin(Trail trail, int last) {
            this.trail = trail;
            this.last = last;
        }

        /** Returns the pose one tick later. */
        private Pose step(Pose now, double pace, Limits limits) {
            while (this.last + 1 < this.trail.count() && this.along(now) >= 1) {
                this.last++;
            }
            double bend = this.last + 1 < this.trail.count() ? this.bendAlong(now, limits) : 0;
            return CurveStep.next(now, -pace, bend, limits, false);
        }

        /** Returns how far the body is from the last place to the next: 0 there, 1 at the next. */
        private double along(Pose now) {
            double wayX = this.trail.x(this.last + 1) - this.trail.x(this.last);
            double wayZ = this.trail.z(this.last + 1) - this.trail.z(this.last);
            double x = now.x() - this.trail.x(this.last);
            double z = now.z() - this.trail.z(this.last);
            return (x * wayX + z * wayZ) / (wayX * wayX + wayZ * wayZ);
        }

        /** Returns the bend of the trail, with what brings the body back onto it. */
        private double bendAlong(Pose now, Limits limits) {
            double wayX = this.trail.x(this.last + 1) - this.trail.x(this.last);
            double wayZ = this.trail.z(this.last + 1) - this.trail.z(this.last);
            double blocks = Math.hypot(wayX, wayZ);
            double x = now.x() - this.trail.x(this.last);
            double z = now.z() - this.trail.z(this.last);
            double toTheRight = (z * wayX - x * wayZ) / blocks;
            double part = Math.clamp(this.along(now), 0, 1);
            double yaw = this.trail.yaw(this.last) + this.turnAfter(this.last) * part;

            // The bend grows and falls with the way, so the body begins half of that way before.
            double easing = 1 / (limits.radius() * limits.easing());
            int ahead = this.last + (int) Math.round(part + easing / 2 / blocks);
            double mend = MEND_RADII * limits.radius();
            return this.turnAfter(ahead) / blocks
                    - 2 * wrap(now.yaw() - yaw) / mend
                    - toTheRight / (mend * mend);
        }

        /** Returns the turn from a place to the next, in radians; 0 behind the last one. */
        private double turnAfter(int place) {
            return place + 1 < this.trail.count()
                    ? wrap(this.trail.yaw(place + 1) - this.trail.yaw(place))
                    : 0;
        }

        private static double wrap(double angle) {
            return Math.IEEEremainder(angle, 2 * Math.PI);
        }
    }

    /** Where the body looks at the end of its curve out. */
    private static final class Aim {
        private double placeX;
        private double placeZ;

        /** Whether that lies behind the body: then it leaves by the way that it came. */
        private boolean isBehind;

        private void begin(Pose from, double placeX, double placeZ) {
            this.placeX = placeX;
            this.placeZ = placeZ;
            this.isBehind = Math.abs(this.angle(from)) > Math.PI / 2;
        }

        /** Returns the angle from the heading to the place, above 0 to where the yaw grows. */
        private double angle(Pose from) {
            double yaw = Math.atan2(from.x() - this.placeX, this.placeZ - from.z());
            return Math.IEEEremainder(yaw - from.yaw(), 2 * Math.PI);
        }

        /** Returns the side to which it turns first: 1 where the yaw grows, -1 where it falls. */
        private int side(Pose from) {
            return this.isBehind || this.angle(from) >= 0 ? 1 : -1;
        }

        /** Returns to how many sides it may turn: only round it may go either way. */
        private int sides() {
            return this.isBehind ? 2 : 1;
        }

        /** Returns the turn of the curve out, in radians. */
        private double turn(Pose from) {
            return this.isBehind
                    ? WHOLE_TURN
                    : Math.max(Math.abs(this.angle(from)), BACK_TURN + LEAST_AHEAD_TURN);
        }
    }

    /**
     * The curve out: backward with the bend growing, over to forward on the same side of the turn
     * with the full bend, and at its end the bend goes back.
     */
    private static final class CurveOut {
        private int side;
        private double startYaw;
        private double backTurn;
        private double wholeTurn;
        private boolean goesForward;

        /**
         * Begins the curve.
         *
         * @param side 1 where the yaw grows, -1 where it falls
         * @param backTurn the turn that the body makes backward, in radians; 0 for none
         * @param wholeTurn the turn of the whole curve, in radians
         */
        private void begin(Pose from, int side, double backTurn, double wholeTurn) {
            this.wholeTurn = wholeTurn;
            this.side = side;
            this.startYaw = from.yaw();
            this.backTurn = backTurn;
            this.goesForward = false;
        }

        private CurveOut copy() {
            CurveOut copy = new CurveOut();
            copy.side = this.side;
            copy.startYaw = this.startYaw;
            copy.backTurn = this.backTurn;
            copy.wholeTurn = this.wholeTurn;
            copy.goesForward = this.goesForward;
            return copy;
        }

        private double turned(Pose now) {
            return (now.yaw() - this.startYaw) * this.side;
        }

        private boolean isOver(Pose now) {
            return this.goesForward && this.turned(now) >= this.wholeTurn - TURN_ROUNDING;
        }

        private Pose step(Pose now, Paces paces, Limits limits) {
            double speed = Math.abs(now.speed());
            double turnToStand = speed * speed / (2 * limits.brake()) * Math.abs(now.bend());
            this.goesForward |= this.turned(now) + turnToStand >= this.backTurn;
            double wanted = -paces.back();
            double bend = 1 / limits.radius();
            if (this.goesForward) {
                wanted = paces.ahead();
                double next = Math.min(wanted, speed + limits.speedUp());
                bend = CurveStep.bendForTurn(this.wholeTurn - this.turned(now), next, limits);
            }
            return CurveStep.next(now, wanted, this.side * bend, limits, false);
        }
    }

    // The look ahead.

    /**
     * Plays the way back from a pose, and at each pose of it the curve out, against the blocks. A
     * look that is longer than the work of one tick goes on in the next one.
     */
    static final class Look {
        private final Body body;
        private final Aim aim;
        private final TailFirst way = new TailFirst();
        private final CurveOut curveOut = new CurveOut();
        private Paces paces = Paces.NONE;

        /** Whether the body only has to turn round where it stands on the first curves. */
        private boolean turnsRoundFirst;

        /** The pose on the way back that is looked at, and the way to it in blocks. */
        private Pose at;

        private double blocks;

        /** The curves out from there that are not free, and how far the test of the next came. */
        private int refused;

        private @Nullable Pose onCurve;

        /** The side of the free curve out; 0 for none. */
        private int side;

        /** Whether the way back ends with no free curve. */
        private boolean isClosed;

        /** Whether the way was free as far as it was asked for. */
        private boolean isThrough;

        Look(Body body, Aim aim) {
            this.body = body;
            this.aim = aim;
        }

        /** Begins the look from a pose on a way back. */
        private void begin(Pose from, TailFirst way) {
            this.way.begin(way.trail, way.last);
            this.begin(from);
        }

        private void begin(Pose from) {
            this.at = from;
            this.blocks = 0;
            this.refused = 0;
            this.onCurve = null;
            this.side = 0;
            this.isClosed = false;
            this.isThrough = false;
        }

        /** Returns whether a curve out is free. */
        boolean hasFound() {
            return this.side != 0;
        }

        /** Returns whether the way back ends with no free curve out. */
        boolean isClosed() {
            return this.isClosed;
        }

        /**
         * Goes on with the work of one tick.
         *
         * @param mostBlocks how far back it looks, in blocks of way
         * @param paces the paces of the body now
         */
        private void goOn(double mostBlocks, Paces paces) {
            this.paces = paces;
            this.isThrough = false;
            int tests = 0;
            while (!this.hasFound() && !this.isClosed && tests < WalkPlanner.TESTS_PER_TICK) {
                if (this.refused < this.aim.sides()) {
                    this.testCurve();
                } else if (this.turnsRoundFirst) {
                    this.turnsRoundFirst = false;
                    this.refused = 0;
                } else if (this.blocks >= mostBlocks) {
                    this.isThrough = true;
                    return;
                } else {
                    this.testWay();
                }
                tests++;
            }
        }

        /** Tests one interval of a curve out. */
        private void testCurve() {
            if (this.onCurve == null) {
                this.onCurve = this.at;
                int side = this.refused == 0 ? this.aim.side(this.at) : -this.aim.side(this.at);
                double backTurn = this.turnsRoundFirst ? 0 : BACK_TURN;
                this.curveOut.begin(this.at, side, backTurn, this.aim.turn(this.at));
            }
            Pose from = this.onCurve;
            Pose to = from;
            double way = 0;
            do {
                Pose next = this.curveOut.step(to, this.paces, this.body.limits());
                if (way > 0 && next.speed() * to.speed() < 0) {
                    // An interval ends where the body changes its direction.
                    break;
                }
                to = next;
                way += Math.abs(next.speed());
            } while (way < this.body.interval() && !this.curveOut.isOver(to));
            if (!isFree(this.body, from, to) || !this.body.hasNoseRoom(to)) {
                this.refused++;
                this.onCurve = null;
            } else if (this.curveOut.isOver(to)) {
                this.side = this.curveOut.side;
            } else {
                this.onCurve = to;
            }
        }

        /** Tests one interval of the way back. */
        private void testWay() {
            Pose to = this.at;
            double way = 0;
            do {
                to = this.way.step(to, this.paces.back(), this.body.limits());
                way += Math.abs(to.speed());
            } while (way < this.body.interval());
            if (!isFree(this.body, this.at, to)) {
                this.isClosed = true;
                return;
            }
            this.at = to;
            this.blocks += way;
            this.refused = 0;
        }
    }

    /** The places by which an animal came, the last one first. It keeps the newest of them. */
    static final class Trail {
        private static final int PLACES = 128;

        /**
         * The places are a quarter of the radius of its circle apart, in these limits (guesses).
         */
        private static final double STEP_RADII = 0.25;

        private static final double LEAST_STEP = 0.25;
        private static final double MOST_STEP = 1;

        /** An animal that is this far from its last place did not walk there, in blocks. */
        private static final double GAP_BLOCKS = 3;

        private final double[] placesX = new double[PLACES];
        private final double[] placesZ = new double[PLACES];
        private final float[] yaws = new float[PLACES];
        private int newest;
        private int count;

        /**
         * Notes where the animal is, once per tick. One that goes backward begins a new trail.
         *
         * @param radius the radius of its smallest circle, in blocks
         */
        void note(Pose pose, double radius) {
            double gap =
                    this.count == 0 ? 0 : Math.hypot(pose.x() - this.x(0), pose.z() - this.z(0));
            if (gap > GAP_BLOCKS || pose.speed() < 0) {
                this.count = 0;
            }
            double step = Math.clamp(STEP_RADII * radius, LEAST_STEP, MOST_STEP);
            if (this.count == 0 || gap >= step) {
                this.newest = (this.newest + 1) % PLACES;
                this.placesX[this.newest] = pose.x();
                this.placesZ[this.newest] = pose.z();
                this.yaws[this.newest] = (float) pose.yaw();
                this.count = Math.min(this.count + 1, PLACES);
            }
        }

        /** Forgets the newest places: the animal went back past them. */
        void forget(int places) {
            this.newest = Math.floorMod(this.newest - places, PLACES);
            this.count -= places;
        }

        void clear() {
            this.count = 0;
        }

        /** Returns the way along all places. */
        double blocks() {
            double blocks = 0;
            for (int i = 1; i < this.count; i++) {
                blocks += Math.hypot(this.x(i) - this.x(i - 1), this.z(i) - this.z(i - 1));
            }
            return blocks;
        }

        int count() {
            return this.count;
        }

        double x(int index) {
            return this.placesX[Math.floorMod(this.newest - index, PLACES)];
        }

        double z(int index) {
            return this.placesZ[Math.floorMod(this.newest - index, PLACES)];
        }

        /** Returns the yaw that the body had at a place, in radians. */
        double yaw(int index) {
            return this.yaws[Math.floorMod(this.newest - index, PLACES)];
        }
    }
}
