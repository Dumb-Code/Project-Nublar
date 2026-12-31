package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import java.util.function.Predicate;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep.Limits;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep.Pose;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/**
 * The way out of a place in which an animal has no room to turn (F2.2): backward once, and out
 * forward. A Triceratops at the end of a lane backs along the way by which it came. At the first
 * place where its trunk clears the walls it swings its tail into a curve, and after about an eighth
 * of a circle it walks off forward on the same turn, with no stop between.
 *
 * <p>A {@link Look} plays the way back ahead of the body, some blocks at a time, and at each pose
 * of it the curve out to both sides. An animal whose way back ends with no free curve does not
 * begin. Each step is tested once more in its own tick. For another animal that goes first ({@link
 * Passage}) it begins only when the whole way back is free up to a curve out.
 *
 * <p>It has the body from its start to the end of the curve out, on land and in deep water. From
 * land it goes into water in which it would swim only where it came through it. A body that
 * something holds or pushes gets no farther, and then there is no way out ({@link Headway}). The
 * way out is a calm walk, also in an order that lets the animal sprint ({@link Limits#calm}). Plain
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
    private final Headway headway = new Headway();

    private State state = State.NONE;
    private Paces paces = Paces.NONE;

    /** How far the body got back so far, and how far when the look began, in blocks. */
    private double backedBlocks;

    /** So far back lies the last bend of the trail from where the way out began, in blocks. */
    private double bentBlocks;

    private double lookedFrom;

    /** Where the body was in the last tick. */
    private Pose last;

    /** Where the last step leads; null after a tick with none. */
    private @Nullable Pose planned;

    /** The way back at which a step was not free although the look had passed it; NaN for none. */
    private double blockedAt;

    private int waitedTicks;

    /** The bend that the body had on its curve out when its wait began. */
    private double heldBend;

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
        NO_WAY,
        /** An animal or a player stood in its way for too long. */
        HELD
    }

    /** The animal, as its way out sees it. */
    interface Body extends WalkPlanner.Body {
        /** Returns whether the nose is at most a quarter block deep in a block at a pose. */
        boolean hasNoseRoom(Pose pose);

        /** Returns whether an animal or a player stands in the way of a step backward. */
        boolean meetsBody(Pose from, Pose to);

        /** Returns whether another body, and no block, made the last step not free. */
        boolean isStoppedByBody();

        /** Gives a body that stands the bend of its next step. */
        void takeBend(double bend);

        /** Returns {@link SweptBody#leadsIntoWater}. */
        boolean leadsIntoWater(Pose from, Pose to);

        /** Returns the pace of its calm walk, in blocks per tick; 0 while it must stand. */
        double calmPace();
    }

    // The way out.

    /**
     * Begins a way out from where the body is. It stands in the first ticks, while it looks.
     *
     * @param trail the way by which it came; with no place it goes straight back. It is the way
     *     out's own until that ends, and then what is left of it
     * @param wayOn where its way leads on
     */
    void begin(Trail trail, WayOn wayOn) {
        Pose here = this.body.pose();
        this.last = here;
        this.headway.begin(here);
        this.aim.way = wayOn;
        trail.noteEnd(here);
        this.way.begin(trail, 0, 0);
        this.bentBlocks = trail.bentBlocks();
        this.backedBlocks = 0;
        this.blockedAt = Double.NaN;
        this.waitedTicks = 0;
        this.planned = null;
        this.look.isWhole = false;
        this.lookAnew();
    }

    /**
     * Begins a way out for another animal that wants to come past: the body turns round there. It
     * sets off only when its whole way back is free, up to a curve out.
     *
     * @param trail the way by which it came, as in {@link #begin}
     */
    void beginForOther(Trail trail) {
        this.begin(trail, from -> from.yaw() + Math.PI);
        this.look.isWhole = true;
    }

    /** Hears that its way leads on elsewhere. A body on its way back goes on meanwhile. */
    void noteNewWay() {
        if (this.state == State.LOOKS || this.state == State.BACK) {
            Pose pose = this.poseOnWay();
            this.countWayBack(pose);
            this.beginLook(pose);
        }
    }

    /** Looks from where the body is now, which stands or brakes until that is far enough. */
    private void lookAnew() {
        this.state = State.LOOKS;
        this.beginLook(this.poseOnWay());
    }

    private void beginLook(Pose from) {
        this.lookedFrom = this.backedBlocks;
        this.look.begin(from, this.way, this.backedBlocks);
    }

    /** Returns the pose of the body. One that stands goes on with the bend that it had there. */
    private Pose poseOnWay() {
        Pose now = this.body.pose();
        if (now.speed() != 0) {
            return now;
        }
        if (this.state == State.OUT) {
            if (this.waitedTicks > 0) {
                this.body.takeBend(this.heldBend);
            }
        } else if (this.way.isOnTrail()) {
            this.body.takeBend(this.way.bendAlong(now, this.body.limits()));
        }
        return this.body.pose();
    }

    /** Leaves the body as it is. */
    void stop() {
        this.leaveTrail();
    }

    /** Returns whether it has the body. */
    boolean isRunning() {
        return this.state != State.NONE;
    }

    /** Returns whether it still looks if its whole way back is free, and has not set off. */
    boolean looksToEnd() {
        return this.isRunning() && this.look.isWhole;
    }

    /** Returns whether the body stands now because an animal or a player is in its way. */
    boolean isWaiting() {
        return this.isRunning() && this.waitedTicks > 0;
    }

    /**
     * Returns the ticks for the whole trail, or for the way that it has looked at, and the curve
     * out: it takes no more than these.
     */
    int workedOutTicks() {
        double curve = WHOLE_TURN * this.body.limits().radius();
        double back = Math.max(LOOK_BLOCKS + this.way.trail.blocks(), this.look.blocks);
        double blocks = back + curve;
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
        back.begin(this.way.trail, this.way.last, this.way.lead);
        CurveOut curve = this.curveOut.copy();
        Paces now = Paces.of(this.body);
        Limits limits = this.body.limits().calm();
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
            this.planned = null;
            return Answer.GOES_ON;
        }
        this.paces = Paces.of(this.body);
        Pose pose = this.poseOnWay();
        boolean mayGoOn = this.paces.ahead() > 0 && (this.goesForward() || this.paces.back() > 0);
        if (!mayGoOn || (this.waitedTicks == 0 && this.headway.isLost(pose))) {
            return this.end(Answer.NO_WAY);
        }
        if (this.state == State.OUT) {
            return this.goOut(pose);
        }
        this.countWayBack(pose);
        if (this.planned != null && isApart(pose, this.planned)) {
            this.lookAnew();
        }
        this.planned = null;
        int tests = this.look.goOn(this.lookBlocks(), this.paces, WalkPlanner.TESTS_PER_TICK);
        while (this.look.isClosed && this.bentBlocks > 0 && this.way.takesNextLead()) {
            this.beginLook(pose);
            int left = WalkPlanner.TESTS_PER_TICK - tests;
            tests += this.look.goOn(this.lookBlocks(), this.paces, left);
        }
        return this.goBack(pose);
    }

    /** Returns how far the look goes from where it began: past the last bend of the trail. */
    private double lookBlocks() {
        if (this.look.isWhole) {
            return Double.POSITIVE_INFINITY;
        }
        return Math.max(this.backedBlocks + LOOK_BLOCKS, this.bentBlocks) - this.lookedFrom;
    }

    /** Whether only the way forward of its curve is left. */
    private boolean goesForward() {
        return this.state == State.OUT && this.curveOut.goesForward;
    }

    /**
     * Counts how far the body got since the last count: before each look, or its curve out would
     * begin a step beside where that found it. What pushes the body counts too.
     */
    private void countWayBack(Pose pose) {
        this.backedBlocks += blocksBack(this.last, pose);
        this.last = pose;
    }

    private static double blocksBack(Pose from, Pose to) {
        double x = to.x() - from.x();
        double z = to.z() - from.z();
        return x * Math.sin(from.yaw()) - z * Math.cos(from.yaw());
    }

    private Answer goBack(Pose pose) {
        double free = this.look.blocks - (this.backedBlocks - this.lookedFrom);
        if (this.look.hasFound() && free <= Math.abs(pose.speed()) / 2) {
            this.look.isWhole = false;
            this.state = State.OUT;
            this.curveOut.begin(pose, this.look.turn, BACK_TURN);
            return this.goOut(pose);
        }
        if (!this.look.hasFound()) {
            if (this.look.isClosed && pose.speed() == 0) {
                return this.end(Answer.NO_WAY);
            }
            boolean waits = this.state == State.LOOKS && !this.look.isThrough;
            double brakingWay = this.body.limits().calm().brakingWay(pose.speed());
            if (this.look.isClosed || waits || free <= brakingWay + this.body.interval()) {
                this.brake(pose);
                return Answer.GOES_ON;
            }
        }

        this.look.isWhole = false;
        this.state = State.BACK;
        Pose next = this.way.step(pose, this.paces.back(), this.body.limits().calm());
        if (this.makesStep(pose, next)) {
            return this.waitedTicks > WAIT_TICKS ? this.end(Answer.HELD) : Answer.GOES_ON;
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
        Pose next = this.curveOut.step(pose, this.paces, this.body.limits().calm());
        if (this.makesStep(pose, next)) {
            return this.waitedTicks > WAIT_TICKS ? this.end(Answer.HELD) : Answer.GOES_ON;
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
        double margin = this.state == State.BACK ? this.way.margin() : 0;
        boolean isHeld = next.speed() < 0 && this.body.meetsBody(pose, next);
        if (!isHeld && !isFree(this.body, pose, next, margin)) {
            if (!this.body.isStoppedByBody()) {
                return false;
            }
            isHeld = true;
        }
        if (isHeld) {
            this.heldBend = pose.bend();
            this.waitedTicks++;
            this.body.halt();
            return true;
        }
        if (this.entersWater(pose, next)) {
            return false;
        }
        this.waitedTicks = 0;
        this.body.drive(next.speed(), next.bend(), false);
        this.planned = next;
        return true;
    }

    private boolean entersWater(Pose pose, Pose next) {
        return !(this.state == State.BACK && this.way.isOnTrail())
                && this.body.leadsIntoWater(pose, next);
    }

    /** Brakes on the present bend. A step that is not free is not made. */
    private void brake(Pose pose) {
        Pose next = CurveStep.next(pose, 0, pose.bend(), this.body.limits().calm(), false);
        if (next.speed() == 0 || isFree(this.body, pose, next)) {
            this.body.drive(0, pose.bend(), false);
        } else {
            this.body.halt();
        }
    }

    private static boolean isFree(Body body, Pose from, Pose to) {
        return isFree(body, from, to, 0);
    }

    private static boolean isFree(Body body, Pose from, Pose to, double margin) {
        return body.mayAimAt(to.x(), to.z()) && body.isFree(from, to, margin);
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
     * Goes tail first along a trail, and straight on back behind its last place. First pose for
     * pose with the bend that the body had there: it walked that trail itself, so it has the room.
     * But where it went backward once on its way in, for the room of a turn, the trail has a kink
     * that no body follows. Then it makes for a place of the trail that lies farther behind it, and
     * so it turns in before the kink.
     */
    private static final class TailFirst {
        /** On its way in the body had a hair of the planner, and it goes back as near to that. */
        private static final double HAIR_BLOCKS = 2 * WalkPlan.HAIR_BLOCKS;

        /** An error of place or heading is mended over so many radii of way (a guess). */
        private static final double MEND_RADII = 0.5;

        /** How far behind it that place lies, in radii: 0 for pose for pose (guesses). */
        private static final double[] LEADS = {0, 0.5, 1, 1.5};

        private Trail trail;

        /** The last place that the body has passed. */
        private int last;

        /** The index of its lead. */
        private int lead;

        private void begin(Trail trail, int last, int lead) {
            this.trail = trail;
            this.last = last;
            this.lead = lead;
        }

        /** Takes the next lead. Returns false when there is none, or the trail is behind it. */
        private boolean takesNextLead() {
            if (!this.isOnTrail() || this.lead + 1 == LEADS.length) {
                return false;
            }
            this.lead++;
            return true;
        }

        /** Whether the body came by where it goes now. */
        private boolean isOnTrail() {
            return this.last + 1 < this.trail.count();
        }

        /** Returns the margin of the tests: where the body was once it may touch a corner. */
        private double margin() {
            return this.isOnTrail() && this.lead == 0 ? -HAIR_BLOCKS : 0;
        }

        /** Returns the pose one tick later. */
        private Pose step(Pose now, double pace, Limits limits) {
            // Of two places at the same spot the first one is passed too.
            while (this.isOnTrail() && !(this.along(now) < 1)) {
                this.last++;
            }
            double bend = this.isOnTrail() ? this.bendAlong(now, limits) : 0;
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

        /** Returns the bend that leads the body along its trail. */
        private double bendAlong(Pose now, Limits limits) {
            double blocks = LEADS[this.lead] * limits.radius();
            double bend = blocks == 0 ? this.bendBack(now, limits) : this.bendTo(now, blocks);
            return Math.clamp(bend, -1 / limits.radius(), 1 / limits.radius());
        }

        /** Returns the bend that the body had there, with what brings it back onto its trail. */
        private double bendBack(Pose now, Limits limits) {
            double wayX = this.trail.x(this.last + 1) - this.trail.x(this.last);
            double wayZ = this.trail.z(this.last + 1) - this.trail.z(this.last);
            double x = now.x() - this.trail.x(this.last);
            double z = now.z() - this.trail.z(this.last);
            double toTheRight = (z * wayX - x * wayZ) / Math.hypot(wayX, wayZ);
            double part = Math.clamp(this.along(now), 0, 1);
            double turn = wrap(this.trail.yaw(this.last + 1) - this.trail.yaw(this.last));
            double yaw = this.trail.yaw(this.last) + turn * part;
            double bend =
                    Mth.lerp(part, this.trail.bend(this.last), this.trail.bend(this.last + 1));
            double mend = MEND_RADII * limits.radius();
            // Backward the same bend turns the body the other way.
            return -bend - 2 * wrap(now.yaw() - yaw) / mend - toTheRight / (mend * mend);
        }

        /** Returns the bend of the circle to the place that lies so far behind on the trail. */
        private double bendTo(Pose now, double blocks) {
            int place = this.last + 1;
            double left = blocks;
            double x = now.x();
            double z = now.z();
            double way = Math.hypot(this.trail.x(place) - x, this.trail.z(place) - z);
            while (way < left && place + 1 < this.trail.count()) {
                left -= way;
                x = this.trail.x(place);
                z = this.trail.z(place);
                place++;
                way = Math.hypot(this.trail.x(place) - x, this.trail.z(place) - z);
            }
            double yaw = this.trail.yaw(place);
            boolean isBehindTrail = way < left;
            double toX =
                    isBehindTrail
                            ? this.trail.x(place) + (left - way) * Math.sin(yaw)
                            : Mth.lerp(left / way, x, this.trail.x(place));
            double toZ =
                    isBehindTrail
                            ? this.trail.z(place) - (left - way) * Math.cos(yaw)
                            : Mth.lerp(left / way, z, this.trail.z(place));
            double beside =
                    (toX - now.x()) * Math.cos(now.yaw()) + (toZ - now.z()) * Math.sin(now.yaw());
            double far = Math.hypot(toX - now.x(), toZ - now.z());
            return far == 0 ? 0 : 2 * beside / (far * far);
        }
    }

    /** Where the way of the animal leads on behind its way out. */
    interface WayOn {
        /** Returns the yaw in which the way leads on from a pose, in radians. */
        double yawFrom(Pose pose);
    }

    /**
     * The curves out that a pose offers, in their order. First a turn until the body looks where
     * its way leads on. When that is behind it, and after some blocks with no such turn, also a
     * turn round to either side: any way out is better than a long way backward.
     */
    private static final class Aim {
        /** A way on that is so near to straight back asks for a turn round, in radians. */
        private static final double BACK_ANGLE = 0.1;

        private WayOn way = Pose::yaw;

        /** The angle from the heading to the way on, above 0 to where the yaw grows. */
        private double angle;

        /** Takes the pose from which the next curves begin. */
        private void lookFrom(Pose from) {
            this.angle = wrap(this.way.yawFrom(from) - from.yaw());
            if (this.isBack()) {
                this.angle = WHOLE_TURN;
            }
        }

        private boolean isBack() {
            return Math.abs(this.angle) >= WHOLE_TURN - BACK_ANGLE;
        }

        /** Returns how many curves out there are after a way back of so many blocks. */
        private int count(double blocks) {
            if (this.isBack()) {
                return 2;
            }
            return Math.abs(this.angle) <= Math.PI / 2 && blocks < LOOK_BLOCKS ? 1 : 3;
        }

        /** Returns the turn of one of them, in radians, above 0 where the yaw grows. */
        private double turn(int index) {
            double least = BACK_TURN + LEAST_AHEAD_TURN;
            double turn = index == 0 ? Math.max(Math.abs(this.angle), least) : WHOLE_TURN;
            boolean isOther = index == (this.isBack() ? 1 : 2);
            return Math.copySign(turn, isOther ? -this.angle : this.angle);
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
         * @param turn the turn of the whole curve, in radians, above 0 where the yaw grows
         * @param backTurn the part of it that the body makes backward, above 0; 0 for none
         */
        private void begin(Pose from, double turn, double backTurn) {
            this.wholeTurn = Math.abs(turn);
            this.side = turn > 0 ? 1 : -1;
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

        /**
         * Whether the body has not set off, and does so only when the whole way is free: then an
         * animal or a player behind it closes that too.
         */
        private boolean isWhole;

        /** Whether the body only has to turn round where it stands on the first curves. */
        private boolean turnsRoundFirst;

        private double blocksBefore;

        /** The pose on the way back that is looked at, and the way to it in blocks. */
        private Pose at;

        private double blocks;

        /** The curves out from there that are not free, and how far the test of the next came. */
        private int refused;

        private @Nullable Pose onCurve;

        /**
         * Whether that test goes on in the steps of the body. A long trunk can come past a corner
         * in the longer steps of the first test, and not in its own.
         */
        private boolean isStepByStep;

        /** The turn of the free curve out, in radians, above 0 where the yaw grows; 0 for none. */
        private double turn;

        /** Whether the way back ends with no free curve. */
        private boolean isClosed;

        /** Whether the way was free as far as it was asked for. */
        private boolean isThrough;

        private Look(Body body, Aim aim) {
            this.body = body;
            this.aim = aim;
        }

        /** Returns a look for the turns round of a body at single poses ({@link #beginAt}). */
        static Look round(Body body) {
            Aim aim = new Aim();
            aim.way = pose -> pose.yaw() + Math.PI;
            return new Look(body, aim);
        }

        /**
         * Begins the look from a pose on a way back.
         *
         * @param blocksBefore how far the body got back before that, in blocks
         */
        private void begin(Pose from, TailFirst way, double blocksBefore) {
            this.way.begin(way.trail, way.last, way.lead);
            this.blocksBefore = blocksBefore;
            this.begin(from);
        }

        /** Begins the look at one pose: whether the body can turn round there, forward or not. */
        void beginAt(Pose from) {
            this.turnsRoundFirst = true;
            this.begin(from);
        }

        private void begin(Pose from) {
            this.at = from;
            this.aim.lookFrom(from);
            this.blocks = 0;
            this.refused = 0;
            this.onCurve = null;
            this.isStepByStep = false;
            this.turn = 0;
            this.isClosed = false;
            this.isThrough = false;
        }

        /** Returns whether a curve out is free. */
        boolean hasFound() {
            return this.turn != 0;
        }

        /** Returns whether no curve is free as far as it was asked for. */
        boolean isThrough() {
            return this.isThrough;
        }

        /**
         * Goes on with the look at one pose, at the pace of the smallest circle.
         *
         * @param mostTests how many intervals it may test
         * @return the tests that it made
         */
        int goOnThere(int mostTests) {
            Limits limits = this.body.limits();
            double onCircle = limits.calmRate() * limits.radius();
            return this.goOn(0, new Paces(onCircle, onCircle), mostTests);
        }

        /**
         * Goes on with the work of one tick.
         *
         * @param mostBlocks how far back it looks, in blocks of way
         * @param paces the paces of the body now
         * @param mostTests how many intervals it may test
         * @return the tests that it made
         */
        private int goOn(double mostBlocks, Paces paces, int mostTests) {
            this.paces = paces;
            this.isThrough = false;
            int tests = 0;
            while (!this.hasFound() && !this.isClosed && tests < mostTests) {
                if (this.refused < this.aim.count(this.blocksBefore + this.blocks)) {
                    this.testCurve();
                } else if (this.turnsRoundFirst) {
                    this.turnsRoundFirst = false;
                    this.refused = 0;
                } else if (this.blocks >= mostBlocks) {
                    this.isThrough = true;
                    return tests + 1;
                } else {
                    this.testWay();
                }
                tests++;
            }
            return tests;
        }

        /** Tests one interval of a curve out. */
        private void testCurve() {
            if (this.onCurve == null) {
                this.onCurve = this.at;
                double backTurn = this.turnsRoundFirst ? 0 : BACK_TURN;
                this.curveOut.begin(this.at, this.aim.turn(this.refused), backTurn);
            }
            Limits limits = this.body.limits().calm();
            Pose from = this.onCurve;
            Pose to = from;
            double way = 0;
            do {
                Pose next = this.curveOut.step(to, this.paces, limits);
                if (way > 0 && next.speed() * to.speed() < 0) {
                    // An interval ends where the body changes its direction.
                    break;
                }
                to = next;
                way += Math.abs(next.speed());
            } while (!this.isStepByStep && way < this.body.interval() && !this.curveOut.isOver(to));
            if (!isFree(this.body, from, to)
                    || !this.body.hasNoseRoom(to)
                    || this.body.leadsIntoWater(from, to)) {
                this.refused++;
                this.onCurve = null;
                this.isStepByStep = false;
            } else if (this.curveOut.isOver(to) && !this.isStepByStep) {
                this.onCurve = null;
                this.isStepByStep = true;
            } else if (this.curveOut.isOver(to)) {
                this.turn = this.curveOut.side * this.curveOut.wholeTurn;
            } else {
                this.onCurve = to;
            }
        }

        /** Tests one interval of the way back. */
        private void testWay() {
            Limits limits = this.body.limits().calm();
            Pose to = this.at;
            double way = 0;
            do {
                to = this.way.step(to, this.paces.back(), limits);
                way += Math.abs(to.speed());
            } while (way < this.body.interval());
            if ((this.isWhole && this.body.meetsBody(this.at, to))
                    || !isFree(this.body, this.at, to, this.way.margin())
                    || (!this.way.isOnTrail() && this.body.leadsIntoWater(this.at, to))) {
                this.isClosed = true;
                return;
            }
            this.at = to;
            this.aim.lookFrom(to);
            this.blocks += way;
            this.refused = 0;
        }
    }

    /**
     * Tells when a body that goes out backward gets no farther: a lead, a current or other animals
     * can push it back in each tick.
     */
    static final class Headway {
        /** A body gets on when it is so far from where it was, in blocks. */
        private static final double BLOCKS = 1;

        private static final int TICKS = 100;

        private double fromX;
        private double fromZ;
        private boolean isForward;
        private int ticks;

        void begin(Pose pose) {
            this.isForward = pose.speed() > 0;
            this.fromX = pose.x();
            this.fromZ = pose.z();
            this.ticks = 0;
        }

        /**
         * Counts a tick in which it does not wait for another body. At the turn to forward the
         * count begins again: from there the body comes back past the places of its way back.
         */
        boolean isLost(Pose pose) {
            boolean turnsForward = pose.speed() > 0 && !this.isForward;
            if (turnsForward
                    || Math.hypot(pose.x() - this.fromX, pose.z() - this.fromZ) >= BLOCKS) {
                this.begin(pose);
            }
            this.ticks++;
            return this.ticks > TICKS;
        }
    }

    /**
     * The poses by which an animal came, the last one first. It keeps the newest of them, close
     * together where it turned: so it can go back through a corner in which it has no room to
     * spare.
     */
    static final class Trail {
        private static final int PLACES = 128;

        /** The places are so far apart in a turn, and on a straight way, in blocks (guesses). */
        private static final double TURN_STEP = 0.25;

        private static final double STRAIGHT_STEP = 1;

        /** The same place, in blocks. */
        private static final double SAME_BLOCKS = 0.01;

        /** A place lies straight behind the body so far beside it, in blocks and in radians. */
        private static final double LINE_BLOCKS = 0.25;

        private static final double LINE_ANGLE = 0.25;

        /** One that goes back finds onto its trail again from so far beside it (guesses). */
        private static final double LOST_BLOCKS = 1;

        private static final double LOST_ANGLE = 0.8;

        /** An animal that is this far from its last place did not walk there, in blocks. */
        private static final double GAP_BLOCKS = 3;

        private final double[] placesX = new double[PLACES];
        private final double[] placesZ = new double[PLACES];
        private final float[] yaws = new float[PLACES];
        private final float[] bends = new float[PLACES];
        private int newest;
        private int count;

        /**
         * Notes where the animal is, once per tick. One that goes back along its trail forgets what
         * it passes, and one that leaves it backward begins a new one. After a short way back for
         * the room of a turn the old trail still leads on from there.
         */
        void note(Pose pose) {
            if (pose.speed() < 0) {
                this.goBackTo(pose);
            }
            double gap =
                    this.count == 0 ? 0 : Math.hypot(pose.x() - this.x(0), pose.z() - this.z(0));
            if (gap > GAP_BLOCKS) {
                this.count = 0;
            }
            boolean isStraight = this.count > 0 && pose.bend() == 0 && this.bend(0) == 0;
            if (this.count == 0 || gap >= (isStraight ? STRAIGHT_STEP : TURN_STEP)) {
                this.add(pose);
            }
        }

        /** Notes where the way ends. */
        private void noteEnd(Pose pose) {
            if (this.count > 0
                    && Math.hypot(pose.x() - this.x(0), pose.z() - this.z(0)) > SAME_BLOCKS) {
                this.add(pose);
            }
        }

        private void add(Pose pose) {
            // A body that stands has no bend, but it came there on one.
            double bend = pose.speed() == 0 && this.count > 0 ? this.bend(0) : pose.bend();
            this.newest = (this.newest + 1) % PLACES;
            this.placesX[this.newest] = pose.x();
            this.placesZ[this.newest] = pose.z();
            this.yaws[this.newest] = (float) pose.yaw();
            this.bends[this.newest] = (float) bend;
            this.count = Math.min(this.count + 1, PLACES);
        }

        private void goBackTo(Pose pose) {
            double aheadX = -Math.sin(pose.yaw());
            double aheadZ = Math.cos(pose.yaw());
            while (this.count > 0
                    && (this.x(0) - pose.x()) * aheadX + (this.z(0) - pose.z()) * aheadZ >= 0) {
                this.forget(1);
            }
            if (this.count > 0 && !this.isInLine(0, pose, LOST_BLOCKS, LOST_ANGLE)) {
                this.clear();
            }
        }

        /** Whether a place lies about on the line of a body that looks about as it did there. */
        private boolean isInLine(int index, Pose pose, double blocks, double angle) {
            double beside =
                    (this.x(index) - pose.x()) * Math.cos(pose.yaw())
                            + (this.z(index) - pose.z()) * Math.sin(pose.yaw());
            return Math.abs(beside) <= blocks
                    && Math.abs(wrap(this.yaw(index) - pose.yaw())) <= angle;
        }

        /** Returns {@link WalkPlanner.Body#straightBehind}. */
        double straightBehind(Pose pose) {
            for (int i = 0; i < this.count; i++) {
                if (!this.isInLine(i, pose, LINE_BLOCKS, LINE_ANGLE)) {
                    return Math.hypot(this.x(i) - pose.x(), this.z(i) - pose.z());
                }
            }
            return Double.POSITIVE_INFINITY;
        }

        /** Forgets the newest places: the animal went back past them. */
        void forget(int places) {
            // A jump on the way back can have cleared the trail meanwhile.
            int most = Math.min(places, this.count);
            this.newest = Math.floorMod(this.newest - most, PLACES);
            this.count -= most;
        }

        void clear() {
            this.count = 0;
        }

        /** Returns the way to the last place on a bend; 0 for a straight trail. */
        double bentBlocks() {
            double blocks = 0;
            double bent = 0;
            for (int i = 1; i < this.count; i++) {
                blocks += Math.hypot(this.x(i) - this.x(i - 1), this.z(i) - this.z(i - 1));
                bent = this.yaw(i) == this.yaw(i - 1) ? bent : blocks;
            }
            return bent;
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

        /** Returns the bend of its way there, in 1/blocks. */
        double bend(int index) {
            return this.bends[Math.floorMod(this.newest - index, PLACES)];
        }
    }

    private static double wrap(double angle) {
        return Math.IEEEremainder(angle, 2 * Math.PI);
    }
}
