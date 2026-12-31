package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveLook.Walk;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep.Curve;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep.Pose;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/**
 * The curves that {@link WalkPlanner} keeps: the one that the body walks now, and those that follow
 * at its end. So the way through the next bend is known before the body comes to it, and when
 * nothing leads on from there, another way is taken while there is still room for it.
 *
 * <p>Plain logic, for the game thread only.
 */
final class WalkPlan {

    /** More curves than this are not planned: about two bends (a guess). */
    private static final int MOST_LEGS = 3;

    /**
     * A body this near the pose that was planned is there, in blocks and radians: more than the
     * rounding of a move, and less than any push (a guess).
     */
    private static final double ROUNDING = 1.0E-4;

    /**
     * So far past the end of the plan a body may come to its stand, in blocks: a curve that brakes
     * to its end stops within this of it.
     */
    private static final double PAST_END_BLOCKS = 0.25;

    /** So much deeper than in its look the trunk may touch a corner, in blocks (a guess). */
    static final double HAIR_BLOCKS = 0.02;

    /**
     * A place so far beside the line of a pass point lies behind a turn of the path, in blocks: a
     * step across a corner goes so far.
     */
    private static final double TURN_BLOCKS = 1;

    private final WalkPlanner.Body body;
    private final List<Leg> legs = new ArrayList<>();
    private final CurveStep.Player player = new CurveStep.Player();

    /** Where the body is after the next step. */
    private @Nullable Pose planned;

    WalkPlan(WalkPlanner.Body body) {
        this.body = body;
    }

    /** One curve of the plan. */
    static final class Leg {
        private Curve curve;

        /** The pose at the end of a curve, and that curve with the walk on which it was played. */
        private @Nullable Pose end;

        private @Nullable Curve endedCurve;
        private @Nullable Walk endedWalk;

        private final CurveLook.Places places;

        /** The place to which it leads; for a run-up the place of the curve before it. */
        private final int place;

        /** The yaw of the line there when the curve was found, in radians; NaN for none. */
        private final double line;

        /** The room round the trunk with which it was tested, in blocks. */
        private double room;

        /** Whether it is a straight way to the next curve, and leads to no place. */
        private final boolean isRunUp;

        /**
         * Whether no way on is looked for before the body is there: it is the goal, or a pass
         * point. At any other end the body must be able to stand, for nothing may lead on.
         */
        private final boolean endsTheWalk;

        /** The places behind this one from which nothing led on: a bit for each. */
        private long tried;

        /** Whether the look saw no place farther than this one. */
        private boolean isFarthest;

        /** Whether it holds the turn behind a way back, and the body has not made it yet. */
        private boolean isExit;

        /** The tick until which nothing leads on from here, for a look found nothing. */
        private int closedUntil = Integer.MIN_VALUE;

        Leg(Curve curve, CurveLook.Places places, int place, double room, boolean isRunUp) {
            this.curve = curve;
            this.places = places;
            this.place = place;
            this.line = isRunUp ? Double.NaN : places.lineYaw(place);
            this.endsTheWalk =
                    !isRunUp && (!Double.isNaN(this.line) || place == places.count() - 1);
            this.room = room;
            this.isRunUp = isRunUp;
        }

        /** Makes a copy. */
        private Leg(Leg other) {
            this.curve = other.curve;
            this.end = other.end;
            this.endedCurve = other.endedCurve;
            this.endedWalk = other.endedWalk;
            this.places = other.places;
            this.place = other.place;
            this.line = other.line;
            this.room = other.room;
            this.isRunUp = other.isRunUp;
            this.endsTheWalk = other.endsTheWalk;
            this.tried = other.tried;
            this.isFarthest = other.isFarthest;
            this.isExit = other.isExit;
            this.closedUntil = other.closedUntil;
        }

        Curve curve() {
            return this.curve;
        }

        /** Returns the pose at the end of its curve. A curve is played once for it. */
        Pose end(Walk walk) {
            if (this.end == null || this.endedCurve != this.curve || this.endedWalk != walk) {
                this.end = CurveStep.endOf(this.curve, walk.limits());
                this.endedCurve = this.curve;
                this.endedWalk = walk;
            }
            return this.end;
        }

        int place() {
            return this.place;
        }

        double line() {
            return this.line;
        }

        double room() {
            return this.room;
        }

        boolean isRunUp() {
            return this.isRunUp;
        }

        /**
         * Whether the next curve can begin on the straight way behind its turn. Behind a line, and
         * behind a way backward, it begins at its end.
         */
        boolean goesOnFromTurn() {
            return Double.isNaN(this.curve.lineYaw()) && this.curve.wantedSpeed() > 0;
        }

        long tried() {
            return this.tried;
        }

        boolean isFarthest() {
            return this.isFarthest;
        }

        void setFarthest(boolean isFarthest) {
            this.isFarthest = isFarthest;
        }

        /** Notes that the body goes back for the room of this curve. */
        void markExit() {
            this.isExit = true;
        }

        /** Whether a look for a way on from here found nothing a short time ago. */
        boolean isClosed(int tick) {
            return tick < this.closedUntil;
        }

        /** Whether a look for a way on from here ever found nothing. */
        boolean hasBeenClosed() {
            return this.closedUntil != Integer.MIN_VALUE;
        }

        /** Nothing leads on from here, until a tick: from a nearer pose there may be a way. */
        void closeUntil(int tick) {
            this.closedUntil = tick;
        }

        /**
         * Whether a run-up, or a way back, leads to its end only by a circle. In the air over a
         * step nothing turns the body, so it comes down beside its way. The end of a run-up is no
         * place of the path: the body goes on to the curve behind it.
         */
        private boolean isWholeCircle(Walk walk) {
            double turn = this.end(walk).yaw() - this.curve.from().yaw();
            return Math.abs(turn) > CurveLook.MOST_TURN;
        }

        /** Marks a place behind this one from which nothing led on. */
        private void noteTried(int from) {
            int bit = from - this.place - 1;
            if (bit >= 0 && bit < Long.SIZE) {
                this.tried |= 1L << bit;
            }
        }
    }

    boolean isEmpty() {
        return this.legs.isEmpty();
    }

    /** Whether the body walks the last curve of the plan. */
    boolean isOnLast() {
        return this.legs.size() == 1;
    }

    /** Whether the body goes backward now for the curve that ends the plan. */
    boolean endsWithAWayBackAndItsExit() {
        return this.legs.size() == 2 && this.first().curve.wantedSpeed() < 0;
    }

    /** Whether the body is on its way back, or still turns on the curve behind that. */
    boolean isBackingOut() {
        return !this.legs.isEmpty()
                && (this.first().curve.wantedSpeed() < 0 || this.first().isExit);
    }

    /** Whether the body walks a run-up now and the turn behind it ends the plan. */
    boolean endsWithARunUpAndItsTurn() {
        return this.legs.size() == 2 && this.first().isRunUp();
    }

    /** Whether the plan reaches as far as it may. A run-up is a part of the curve behind it. */
    boolean isFull() {
        int curves = 0;
        for (Leg leg : this.legs) {
            curves += leg.isRunUp ? 0 : 1;
        }
        return curves >= MOST_LEGS;
    }

    /** Returns the curve that the body walks now. */
    Leg first() {
        return this.legs.getFirst();
    }

    /** Returns the last curve of the plan. */
    Leg last() {
        return this.legs.getLast();
    }

    /** Returns the curve that follows the one that the body walks; null for none. */
    @Nullable
    Curve second() {
        return this.legs.size() < 2 ? null : this.legs.get(1).curve;
    }

    /** Returns where the body is after the next step. */
    Pose planned() {
        return this.planned;
    }

    void clear() {
        this.legs.clear();
    }

    /** Whether the body is where the last step was to bring it. */
    boolean isKept(Pose pose) {
        return isAt(pose, this.planned);
    }

    /** Whether the body is at the end of the last curve. */
    boolean isDone(Pose pose) {
        return this.isOnLast() && CurveStep.isAtEnd(this.first().curve, pose);
    }

    /**
     * Takes a way in place of the whole plan. When its first steps are not free, the plan stays.
     *
     * @param runUp the straight way to the curve; null when the body turns at once
     * @param found the curve
     * @return whether the plan was changed
     */
    boolean replace(@Nullable Leg runUp, Leg found, Pose pose, Walk walk) {
        List<Leg> old = this.copy();
        this.legs.clear();
        if (runUp != null) {
            this.legs.add(runUp);
        }
        this.legs.add(found);
        if (!this.connect(pose, walk) || !this.pass(pose, walk) || !this.test(pose, walk)) {
            this.restore(old, pose, walk);
            return false;
        }
        return true;
    }

    /**
     * Puts a way at the end of the plan.
     *
     * @param runUp the straight way to the curve; null for none
     * @param found the curve
     * @return whether the plan was changed
     */
    boolean extend(@Nullable Leg runUp, Leg found, Pose pose, Walk walk) {
        List<Leg> old = this.copy();
        if (runUp != null) {
            runUp.tried = this.last().tried;
            if (this.last().goesOnFromTurn()) {
                // The run-up holds the turn of the last curve, and so takes its place.
                runUp.isExit = this.last().isExit;
                this.legs.removeLast();
            }
            this.legs.add(runUp);
        }
        this.legs.add(found);
        if (!this.connect(pose, walk) || !this.pass(pose, walk) || !this.test(pose, walk)) {
            this.restore(old, pose, walk);
            return false;
        }
        return true;
    }

    /** Returns the plan as it is: a try to change it changes the curves of its legs. */
    private List<Leg> copy() {
        List<Leg> copy = new ArrayList<>();
        for (Leg leg : this.legs) {
            copy.add(new Leg(leg));
        }
        return copy;
    }

    private void restore(List<Leg> old, Pose pose, Walk walk) {
        this.legs.clear();
        if (old.isEmpty()) {
            return;
        }
        this.legs.addAll(old);
        if (!this.test(pose, walk)) {
            this.legs.clear();
        }
    }

    /** Takes the last curve back: nothing leads on from its place. */
    void takeBack() {
        Leg taken = this.legs.removeLast();
        if (taken.place == this.last().place) {
            // A run-up leads to no place: what was tried behind it was tried behind this curve.
            this.last().tried |= taken.tried;
        } else {
            this.last().noteTried(taken.place);
        }
    }

    /** Puts another curve in place of the one that the body walks, to the same place. */
    void change(Curve curve) {
        this.first().curve = curve;
    }

    /**
     * Works the plan out again from where the body really is, and drops all behind the next curve.
     *
     * @return false when no curve leads on from there: then the plan is empty
     */
    boolean workOutAgain(Pose pose, Walk walk) {
        while (this.legs.size() > 2) {
            this.legs.removeLast();
        }
        Leg first = this.first();
        first.curve = again(first.curve, pose, walk);
        if (this.legs.size() > 1
                && first.isRunUp()
                && (first.curve == null || first.isWholeCircle(walk))) {
            this.legs.removeFirst();
            first = this.first();
            first.curve = again(first.curve, pose, walk);
        }
        boolean isThere = first.curve != null && this.connect(pose, walk);
        if (!isThere) {
            this.legs.clear();
        }
        return isThere;
    }

    /**
     * Takes the paces that the body may have now for all curves of the plan. The plan must be
     * worked out again after it.
     *
     * @param pace the pace forward, in blocks per tick
     * @param backPace the pace backward, in blocks per tick
     */
    void changePaces(double pace, double backPace) {
        for (Leg leg : this.legs) {
            Curve curve = leg.curve;
            double wanted = Math.clamp(curve.wantedSpeed(), -backPace, pace);
            leg.curve =
                    new Curve(
                            curve.from(),
                            curve.placeX(),
                            curve.placeZ(),
                            curve.lineYaw(),
                            wanted,
                            Math.min(curve.arriveSpeed(), Math.abs(wanted)),
                            curve.side(),
                            curve.isSprint());
        }
    }

    /**
     * Lets each curve begin where the one before it ends. A way back is refused when only a circle
     * leads to its end: the body can stand a little beside the place from which it was looked for.
     */
    private boolean connect(Pose pose, Walk walk) {
        Pose from = pose;
        for (int i = 0; i < this.legs.size(); i++) {
            Leg leg = this.legs.get(i);
            boolean isWalked = i == 0 && !leg.curve.from().equals(pose);
            if (isWalked || !isAt(from, leg.curve.from())) {
                leg.curve = again(leg.curve, from, walk);
            }
            boolean isBack = leg.curve != null && leg.curve.wantedSpeed() < 0;
            if (leg.curve == null || (isBack && leg.isWholeCircle(walk))) {
                return false;
            }
            from = i == this.legs.size() - 1 ? from : leg.end(walk);
        }
        return true;
    }

    /**
     * Goes on to the next curve at the end of one, and tests each step inside the braking distance.
     * When one is not free, the plan is empty.
     */
    void goOn(Pose pose, Walk walk) {
        if (!this.pass(pose, walk) || !this.test(pose, walk)) {
            this.legs.clear();
            return;
        }
        Leg now = this.first();
        if (now.isExit && CurveLook.hasTurned(now.curve, pose, walk.limits())) {
            // Out: what is left of its curve is a way like any other, also the turn onto a line.
            now.isExit = false;
        }
    }

    /**
     * Drops each curve at whose end the body is, but the last one. A body that walked on past the
     * end of a short curve would turn a whole circle back to it.
     *
     * @return false when the next curve leads nowhere from here
     */
    private boolean pass(Pose pose, Walk walk) {
        while (this.legs.size() > 1 && CurveStep.isAtEnd(this.first().curve, pose)) {
            this.legs.removeFirst();
            Leg next = this.first();
            if (!isAt(pose, next.curve.from())) {
                next.curve = again(next.curve, pose, walk);
            }
            if (next.curve == null) {
                return false;
            }
        }
        return true;
    }

    /**
     * Tests the way inside the braking distance, also on the curves that follow. The step of this
     * tick is a test of its own, and behind it so many steps are one test as an interval of the
     * body holds. All of it is tested in each tick: not every change of a block is told.
     */
    private boolean test(Pose pose, Walk walk) {
        int now = 0;
        int steps = 0;
        Pose at = pose;
        Pose to = this.player.along(this.legs.get(now).curve, pose, walk.limits());
        this.planned = to;
        double way = walk.limits().brakingWay(to.speed());
        // Full, so the first step takes no other one with it.
        double tested = this.body.interval();
        while (true) {
            Leg leg = this.legs.get(now);
            way -= Math.abs(to.speed());
            tested += Math.abs(to.speed());
            steps++;
            while (now < this.legs.size() - 1
                    && this.player.isAtEnd(this.legs.get(now).curve, to, walk.limits())) {
                now++;
            }
            Curve curve = this.legs.get(now).curve;
            // Nothing has proven that the curve ends from here, so a stand ends the play too.
            boolean isOver = way <= 0 || to.speed() == 0;
            boolean isAtEnd = !isOver && this.player.isAtEnd(curve, to, walk.limits());
            Pose next = isOver || isAtEnd ? to : this.player.along(curve, to, walk.limits());
            boolean goesOn =
                    next != to
                            && leg == this.legs.get(now)
                            && tested + Math.abs(next.speed()) <= this.body.interval()
                            && CurveLook.isSameKind(to, next);
            if (!goesOn) {
                if (!this.isFree(at, to, leg) && !this.isEachStepFree(at, steps, leg, walk)) {
                    return false;
                }
                at = to;
                tested = 0;
                steps = 0;
            }
            if (isOver) {
                return true;
            }
            if (isAtEnd) {
                return this.last().endsTheWalk
                        ? this.isWayThroughFree(to, way)
                        : way <= PAST_END_BLOCKS;
            }
            to = next;
        }
    }

    /**
     * Whether a body that comes fast to a pass point can still brake behind it. It goes straight on
     * there until the point lets go of it. Behind that the test follows the path for as long as it
     * goes straight on too: where it turns, a curve can lead round what is in the way. At a
     * take-off the body jumps and does not brake, and onto a ledge it climbs. A goal has no way on.
     *
     * @param end the pose at the end of the plan
     * @param braking the way that the body still needs from there to its stand, in blocks
     */
    private boolean isWayThroughFree(Pose end, double braking) {
        CurveLook.Places places = this.last().places;
        int point = this.last().place;
        double through = places.wayThrough(point, end);
        if (Double.isNaN(through)) {
            return true;
        }
        double sin = Math.sin(end.yaw());
        double cos = Math.cos(end.yaw());
        double blocks = Math.min(braking, through);
        Pose at = this.goStraight(end, -blocks * sin, blocks * cos);
        double left = braking - through;
        for (int i = point + 1; at != null && left > 0 && i < places.count(); i++) {
            double aside = (places.x(i) - end.x()) * cos + (places.z(i) - end.z()) * sin;
            boolean isOnto = places.isBeforeLedge(i - 1) && !places.isBeforeLedge(i);
            if (isOnto || Math.abs(aside) >= TURN_BLOCKS) {
                return true;
            }
            double x = places.x(i) - at.x();
            double z = places.z(i) - at.z();
            boolean isAhead = z * cos - x * sin > 0;
            if (isAhead) {
                double way = Mth.length(x, z);
                double share = Math.min(1, left / way);
                at = this.goStraight(at, share * x, share * z);
                left -= way;
            }
        }
        return at != null;
    }

    /**
     * Tests a way with no turn, interval by interval.
     *
     * @return the pose at its end, or null when it is not free
     */
    private @Nullable Pose goStraight(Pose from, double x, double z) {
        double step = Math.max(this.body.interval(), Math.abs(from.speed()));
        int parts = (int) Math.ceil(Mth.length(x, z) / step);
        Pose at = from;
        for (int part = 1; part <= parts; part++) {
            double share = part / (double) parts;
            Pose next =
                    new Pose(
                            from.x() + share * x,
                            from.z() + share * z,
                            from.yaw(),
                            from.speed(),
                            0);
            if (!this.body.isFree(at, next, -HAIR_BLOCKS)) {
                return null;
            }
            at = next;
        }
        return at;
    }

    /**
     * Tests a part of a curve step by step. The look cut the curve at other places, and a corner of
     * a long body reaches some hundredths of a block deeper between two far cuts than on its way.
     * So the end of a step can be deeper than the look saw, right before the body comes out again:
     * a step that is not free goes on for as long as an interval of the look.
     */
    private boolean isEachStepFree(Pose from, int steps, Leg leg, Walk walk) {
        Pose at = from;
        Pose to = from;
        double left = this.body.interval();
        for (int i = 0; i < steps || at != to; i++) {
            Pose next = this.player.along(leg.curve, to, walk.limits());
            left -= Math.abs(next.speed());
            boolean isFirst = at == to;
            if (!isFirst
                    && (left < 0
                            || !CurveLook.isSameKind(to, next)
                            || this.player.isAtEnd(leg.curve, to, walk.limits()))) {
                return false;
            }
            to = next;
            if (this.isFree(at, to, leg)) {
                at = to;
                left = this.body.interval();
            }
        }
        return true;
    }

    /**
     * Tests a part of a curve. The room round the trunk is a wish: a body that lost some of it, for
     * its curve was worked out again or something came near, goes on with none. The look cut the
     * curve into other parts than these: a corner may reach a hair deeper between two of them.
     */
    private boolean isFree(Pose from, Pose to, Leg leg) {
        if (this.body.isFree(from, to, leg.room)) {
            return true;
        }
        if (!(leg.room > 0 && this.body.isFree(from, to, 0))
                && !this.body.isFree(from, to, -HAIR_BLOCKS)) {
            return false;
        }
        leg.room = 0;
        return true;
    }

    /** Returns the rest of a curve from another pose, or null when it has none. */
    static @Nullable Curve again(Curve curve, Pose pose, Walk walk) {
        return again(curve, pose, curve.arriveSpeed(), walk);
    }

    /**
     * Returns the rest of a curve with another speed at its end, or null when it has none. It turns
     * to the same side while that leads there, for that is the way that was tested: beside a wall,
     * or onto a line, it can be the longer one.
     */
    static @Nullable Curve again(Curve curve, Pose pose, double arriveSpeed, Walk walk) {
        Curve same = toTheSameSide(curve, pose, arriveSpeed);
        return CurveStep.arrivalTicks(same, walk.limits()) == Integer.MAX_VALUE
                ? toTheNearerSide(curve, pose, arriveSpeed, walk)
                : same;
    }

    /**
     * Returns the ticks of the rest of a curve from another pose, or infinity when it has none. It
     * is the curve of {@link #again(Curve, Pose, Walk)}. That plays a curve for its answer and does
     * not tell the ticks, so here each curve is played once for both.
     */
    static double ticksLeft(Curve curve, Pose pose, Walk walk) {
        Curve same = toTheSameSide(curve, pose, curve.arriveSpeed());
        int ticks = CurveStep.arrivalTicks(same, walk.limits());
        if (ticks == Integer.MAX_VALUE) {
            Curve nearer = CurveStep.onItsSide(same, walk.limits());
            ticks = nearer == same ? ticks : CurveStep.arrivalTicks(nearer, walk.limits());
        }
        return ticks == Integer.MAX_VALUE ? Double.POSITIVE_INFINITY : ticks;
    }

    private static Curve toTheSameSide(Curve curve, Pose pose, double arriveSpeed) {
        return new Curve(
                pose,
                curve.placeX(),
                curve.placeZ(),
                curve.lineYaw(),
                curve.wantedSpeed(),
                arriveSpeed,
                curve.side(),
                curve.isSprint());
    }

    private static @Nullable Curve toTheNearerSide(
            Curve curve, Pose pose, double arriveSpeed, Walk walk) {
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
        double turn = Math.IEEEremainder(pose.yaw() - planned.yaw(), 2 * Math.PI);
        return Math.abs(pose.x() - planned.x()) <= ROUNDING
                && Math.abs(pose.z() - planned.z()) <= ROUNDING
                && Math.abs(turn) <= ROUNDING;
    }
}
