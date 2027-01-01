package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep.Curve;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep.Limits;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep.Pose;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.LookRecord.Refusal;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.LookRecord.Refusal.Reason;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/**
 * The look of {@link WalkPlanner} for the soonest free way to a place ahead. A way is one curve to
 * a place, at one speed. It begins where the body is, or after a run-up: some way straight on, at
 * the end of which the body has the speed of the curve. So it brakes before a bend, and turns in at
 * the place from which the turn is free.
 *
 * <p>The ways are ranked by {@link CurveSums}, the soonest first. To a place that is not the last
 * one the rest of the path counts too, and a body that comes there across the path has to turn
 * again. Only the soonest way is played and tested against the blocks, and when it is not free the
 * next one is. The first free one is the result.
 *
 * <p>First all ways are tested with some free room round the trunk, then again with none. A look
 * that is longer than the work of one tick goes on in the next one. It leaves no way out.
 *
 * <p>Before a tight bend an animal that runs goes to the outer side of its lane ({@link
 * #beginOutside}), and the next look finds the turn from there.
 */
final class CurveLook {

    /** The free room round the trunk that a look asks for first, in blocks (design, section 4). */
    static final double ROOM = 0.2;

    /**
     * After so many interval tests with that room and no result the look goes on with none (a
     * guess: the work of 4 ticks). Each way that is free with it is free without it too, so none is
     * lost, and a body that walks does not come to the end of its way before the look is through.
     */
    private static final int ROOM_TESTS = 256;

    /** So it does after so many ticks of played curves: also the work of 4 ticks (a guess). */
    private static final int ROOM_PLAYS = 6000;

    /**
     * So many played ticks of a curve to a place count as one: a tick of a curve onto a line takes
     * three times as long (measured 0.4 and 0.14 µs).
     */
    private static final int STEPS_AS_ONE = 3;

    /**
     * The speeds of a curve from where the body is, as shares of the wanted one. With them go the
     * fastest pace on the smallest circle and the slowest pace of the body ({@link #findPaces}).
     * Behind a run-up only the speeds down to that on the smallest circle count: a slower one gives
     * no tighter turn.
     */
    private static final double[] SHARES = {1, 0.7, 0.45};

    private static final int MOST_PACES = SHARES.length + 2;

    /** A kept way is changed only for one that is so much sooner, in ticks (a guess). */
    private static final double CHANGE_TICKS = 2;

    /** A curve that turns so much more than its sum went past its place, in radians (a guess). */
    private static final double PAST_TURN = Math.toRadians(20);

    /** Curves with turns this near to each other go straight on along one line, in radians. */
    private static final double SAME_TURN = 1.0E-3;

    /** A turn of the sums is no more than this off, in radians (a guess). */
    private static final double SUM_ERROR = 0.05;

    private static final double TINY = 1.0E-6;

    /**
     * A look has the places up to so many ahead, and the next pass point however far it is (review
     * of W9). With all of a long path one look lasted for minutes. No way is lost: later places
     * come up at the next look.
     */
    static final int PLACES_AHEAD = 16;

    /**
     * For a large body the places reach farther, by so many radii behind its braking way. A square
     * corner needs two: one to turn, and one for the straight way behind it, on which its places
     * lie outside the circle (4 is a guess).
     */
    private static final double RADII_AHEAD = 4;

    /** Behind a place the way on shows within so many radii (a guess). */
    private static final double SIGHT_RADII = 2.5;

    /** The most places of a look. */
    private static final int MOST_AIMS = 48;

    /** The run-ups are this much of the radius apart (a guess: 0.25 blocks for 5). */
    private static final double RUN_UP_RADII = 0.05;

    /**
     * The ways back are this much of the radius apart, or this much of their length where that is
     * more (guesses).
     */
    private static final double BACK_STEP_RADII = 0.1;

    private static final double BACK_STEP_SHARE = 0.05;

    /** No rule limits a way back: this only bounds the work of a look, in blocks (a guess). */
    private static final double MOST_BACK_BLOCKS = 20;

    /** They are at most so many radii longer than the path (a guess). */
    private static final double PAST_PATH_RADII = 2.5;

    /** For a light body with a long way behind it they are so many blocks apart (a guess). */
    private static final double BACK_STEP_BLOCKS = 0.4;

    /**
     * The body goes backward only once for its turn, so the curve behind a way back leads as far
     * along the path as it can: each block of the path that is left counts as so many more blocks
     * of the way (a guess).
     */
    private static final double BACK_REST_BLOCKS = 2;

    /**
     * A way ends at a corner that failed when its end is at most this far past it or beside it,
     * this far before it, and turned by at most this from it. In blocks and radians (guesses).
     */
    private static final double FAILED_PAST = 0.5;

    private static final double FAILED_BEFORE = 8;

    private static final double FAILED_ANGLE = Math.toRadians(20);

    /** A curve to a place behind the body goes against the path beyond this angle (a guess). */
    private static final double OPPOSITE_COS = Math.cos(Math.toRadians(135));

    /** So far from its place a way back ends at least, in blocks (a guess): it comes in forward. */
    private static final double LEAST_EXIT_BLOCKS = 1;

    /** A run-up goes at most so many radii past a place: from there on each turn is longer. */
    private static final double RUN_UP_PAST_RADII = 1.2;

    /**
     * A run-up that is over sooner than this comes behind others by the ticks that it lacks (a
     * guess): its test takes some ticks, and by then the body would have walked past its end.
     */
    private static final int LOOK_TICKS = 5;

    /**
     * A body that goes straight on may pass a place at most so many radii beside it (a guess). A
     * path leads along the inner side of a lane, but the turn at its end often fits only from the
     * outer side. So a body that is there stays there until it sees the way through the corner.
     */
    private static final double BESIDE_RADII = 0.6;

    /**
     * The rest of the path behind a place is counted as so much longer (a guess), so that a way
     * that leads far along the path comes before one that ends soon.
     */
    private static final double REST_SHARE = 1.25;

    /**
     * The path goes in steps from block to block, so its yaw behind a place and its line there are
     * read over so many blocks (a guess).
     */
    private static final double YAW_BLOCKS = 2.5;

    /** The places of a straight stretch lie at most so far beside its line, in blocks (a guess). */
    private static final double LINE_BLOCKS = 0.5;

    /**
     * A place farther away than the circle is wide needs no greater turn than this, in radians, if
     * its way is free: 233° for one right behind the body. A greater one goes round something, and
     * comes after all other ways.
     */
    static final double MOST_TURN = Math.toRadians(240);

    /**
     * A run-up ends at most so far from the path: so many radii, and the blocks of a step aside (a
     * guess). A free way round everything, far off the path, is not what the search looked at.
     */
    private static final double STRAY_RADII = 1.25;

    private static final double STRAY_BLOCKS = 2;

    /** Run-ups this near a refused one wait behind others, in radii (a guess). */
    private static final double NEAR_RADII = 0.25;

    /** So do the places less than so many places from a refused one (a guess). */
    private static final int NEAR_PLACES = 4;

    /** So long they wait: the time for so many blocks on the smallest circle (a guess). */
    private static final double WAIT_BLOCKS = 2;

    /** A refused place, and those near it, wait only for this share of that (a guess). */
    private static final double PLACE_WAIT_SHARE = 0.2;

    /** How many spots at which a way was refused last are tested first (a guess). */
    private static final int SPOTS = 12;

    /** Puts a way behind all others, in ticks: more than any walk takes. */
    private static final double SECOND_CHOICE_TICKS = 1.0E6;

    /**
     * A walk that ends beside its goal comes behind each one onto it that takes no more ticks than
     * this longer (a guess): a small turn to it is walked, a loop of a whole circle is not.
     */
    private static final double BESIDE_GOAL_TICKS = 40;

    /** A curve beside the goal ends so far outside the circle, in blocks, so that it arrives. */
    private static final double OUTSIDE_BLOCKS = 0.05;

    /** The end of the free way back is found to so many blocks (a guess). */
    private static final double BACK_END_BLOCKS = 0.1;

    /**
     * So many radii a body passes a place in a bend on its outer side (a guess). Before a bend the
     * lines along the outer side of the lane are so far apart, up to {@link #BESIDE_RADII}.
     */
    private static final double OUTSIDE_RADII = 0.15;

    /** Where the path turns by less than this at a place it has no outer side, in radians. */
    private static final double LEAST_BEND = Math.toRadians(30);

    /** The turn of a curve is over below this heading error, in radians (a guess). */
    private static final double STRAIGHT_ERROR = 0.03;

    /** A way with a smaller bend is straight ({@link SweptBody}), in 1/blocks. */
    private static final double STRAIGHT_BEND = 1.0E-9;

    /**
     * After so many tests the heights of the first poses may be forgotten ({@link SweptBody} keeps
     * 512 of them), so a run-up is tested from its start again.
     */
    private static final int KEPT_TESTS = 400;

    /** The upper 9 bits of its key are the slot of a tested interval: 512 of them (a guess). */
    private static final int STEP_SLOT_SHIFT = 55;

    /** Spreads the bits of a key: 2 to the 64th over the golden ratio. */
    private static final long KEY_FACTOR = 0x9E3779B97F4A7C15L;

    private static final double FULL_CIRCLE = Math.PI * 2;

    private final WalkPlanner.Body body;
    private final int testsPerTick;
    private final int playsPerTick;

    private boolean isRunning;
    private Places places;
    private Walk walk;
    private Pose from;
    private double margin;

    /** The margin of the last pass through the ways. */
    private double lastMargin;

    /** Whether it leaves out the pass with no room round the trunk. */
    private boolean isOnlyWithRoom;

    /** Whether the ways of this look have a run-up. */
    private boolean hasRunUps;

    /** Only a way that is sooner than this is looked for, in ticks. */
    private double latest;

    // The places of this look, the nearest first: their index and the rest of the path from there.
    private final int[] aims = new int[MOST_AIMS];
    private final double[] restBlocks = new double[MOST_AIMS];

    /** The yaw in which the path goes on behind a place, in radians; NaN where it ends. */
    private final double[] yawsOn = new double[MOST_AIMS];

    /** The yaw in which the path comes to its goal, in radians; NaN when it is that place only. */
    private double goalYaw;

    /** The way from a place to its outer side, in blocks; NaN where the path does not bend. */
    private final double[] outsideX = new double[MOST_AIMS];

    private final double[] outsideZ = new double[MOST_AIMS];

    /** The line of the path at a place; its yaw is NaN where the path bends. */
    private final double[] linesX = new double[MOST_AIMS];

    private final double[] linesZ = new double[MOST_AIMS];
    private final double[] lineYaws = new double[MOST_AIMS];

    /**
     * The ticks for which a place waits behind others, for each kind of way: one to it was refused.
     * A way of another kind may be free there, as the one that comes onto the line of a lane.
     */
    private final double[][] waits = new double[Kind.values().length][MOST_AIMS];

    private int aimCount;

    /** The way of the body beyond which a run-up may not go: a step there was not free. */
    private double freeWay;

    /** The farthest way back that was free, and the one that was not; 0 and less, in blocks. */
    private double freeBack;

    /** The end of that way, and the tests since its start was tested. */
    private Pose backEnd;

    private int backTests;

    private double closedBack;

    /** The end of the farthest run-up that was free, its way, and the tests before it. */
    private Pose runUpEnd;

    private double runUpWay;
    private int runUpTests;

    /** How many ticks of the turn before the run-ups are tested, and the pose after them. */
    private int turnTested;

    private Pose turnEnd;

    /** Where the body goes straight, once its turn is over, and the ticks until then. */
    private Pose straightFrom;

    /** The sines and cosines of the yaws of {@link #from} and {@link #straightFrom}. */
    private double fromSin;

    private double fromCos;
    private double straightSin;
    private double straightCos;

    private int turnTicks;

    /**
     * For how many of them the body goes along the kept curve; after that it eases its bend out.
     */
    private int keptTicks;

    /** The kept curve in whose turn the body is; null for a body that eases its bend out. */
    private @Nullable Curve kept;

    /** The curve that is tested behind the one of a single way; null for none. */
    private @Nullable Curve then;

    /**
     * The way back that a look was given to test ({@link #beginWith}), and the curve behind it;
     * null for none. The pass with no room tests the same two: {@link #workOut} makes only ways
     * forward from its start, and would take its pace below 0 for one to the first place.
     */
    private @Nullable Curve givenWayBack;

    private @Nullable Curve givenExit;

    /** The pace of the ways back, in blocks per tick. */
    private double backPace;

    /** Whether a way straight on past a place met a block. */
    private boolean isStraightClosed;

    /** Whether the looks may find a way that goes backward first. */
    private boolean mayGoBack;

    /** Where the body stood when no way led on ({@link #avoid}); null for none. */
    private @Nullable Pose failedCorner;

    /** The spots at which ways were refused last, also in the looks before this one. */
    private final double[] spotsX = new double[SPOTS];

    private final double[] spotsZ = new double[SPOTS];

    /** After so many blocks the last curve behind a way back to the left, or right, was closed. */
    private final double[] closedAfter = {Double.NaN, Double.NaN};

    /**
     * The intervals that this look tested: the {@link #keyOf} of a closed one, and the complement
     * of it for a free one. A newer one takes the slot.
     */
    private final long[] testedSteps = new long[1 << Long.SIZE - STEP_SLOT_SHIFT];

    private int nextSpot;

    /** Whether all places of this look lie as high as the body stands. */
    private boolean isLevel;

    /**
     * So far from the body its ways are level, in blocks: up to the first place that lies higher or
     * lower. There the spots may be tested first.
     */
    private double levelBlocks;

    /** The starts of the curves; the first {@link #startCount} of them count. */
    private final List<Start> starts = new ArrayList<>();

    private int startCount;

    /** The start whose way is tested, and after the look the free one; null for none. */
    private @Nullable Start tested;

    /** How far the test came: null before the run-up is tested, then a pose of the curve. */
    private @Nullable Pose at;

    /** How much of that curve is free so far, in blocks. */
    private double freeBlocks;

    /** The way on behind the pass point to which it leads; null before that is tested. */
    private @Nullable WayOn wayOn;

    /** The way through that point exactly on its line, when the way on is closed; else null. */
    private @Nullable WayOn wayOnLine;

    private final CurveSums sums = new CurveSums();
    private final CurveStep.Player player = new CurveStep.Player();

    /** The last interval that ended on its curve: that curve, its end and the pose behind that. */
    private @Nullable Curve partCurve;

    private Pose partEnd;
    private Pose behindPart;

    /** The speeds of this look, the fastest first, and how many they are. */
    private final double[] paces = new double[MOST_PACES];

    private int paceCount;

    /** The tests of its curves since the look began. */
    private int allTests;

    /** The ticks of curves that it played in the ticks before this one. */
    private int allPlays;

    private int testsLeft;
    private int playsLeft;

    /** Follows the plays of this look. */
    private final Follower follower = new Follower();

    private boolean keepsTestedSpace;

    /** Whether the sums lead to a place beside the goal, and where it is from their start. */
    private boolean isBesideGoal;

    private double goalAhead;
    private double goalRight;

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
        Arrays.fill(this.spotsX, Double.NaN);
        this.playsPerTick = playsPerTick;
    }

    /** Lets the looks add to the tested space of the look that they belong to. */
    void keepTestedSpace() {
        this.keepsTestedSpace = true;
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

        /**
         * Returns how far a body goes straight on through a pass point, in blocks: until its trunk
         * is out, or up to a take-off. NaN where that way is not tested: at any other place, and
         * where a swimmer climbs out of the water.
         *
         * @param end the pose in which the body comes to the point
         */
        default double wayThrough(int index, Pose end) {
            return Double.NaN;
        }

        /**
         * Returns whether the body can jump at the end of the way through a pass point. True for
         * one with no jump.
         *
         * @param end the pose at the end of that way, which was tested last
         */
        default boolean isFlightFree(int index, Pose end) {
            return true;
        }

        /**
         * Returns whether the places from one to another lie as high as the body stands. Then a
         * part of a way can be tested before the way to it: the height of the floor is known.
         */
        boolean isLevel(int from, int to);

        /**
         * Returns whether the body stands on the floor of a place at the end of a way to it. A path
         * can lead back over its own start, on a stair or a bridge.
         *
         * @param end the pose at the end of the way that was tested last
         */
        default boolean isOnFloorOf(int index, Pose end) {
            return true;
        }

        /**
         * Returns whether a swimmer still has to climb out of the water behind a place. Near a bank
         * it has no room to turn, so the ways over the bank come first.
         */
        default boolean isBeforeLedge(int index) {
            return false;
        }

        /**
         * Returns whether a way to a place may end where it does. A walk to an act may not end
         * behind a wall, near as its goal is.
         *
         * @param end the pose at the end of the way that was tested last
         */
        default boolean mayEndAt(int index, Pose end) {
            return true;
        }

        /**
         * Returns whether the body may come to a place more slowly than on its smallest circle. It
         * does not when the walk can end elsewhere too.
         */
        default boolean mayCreepTo(int index) {
            return true;
        }

        /** Returns whether the body may go backward first for the room of its turn to a place. */
        default boolean mayGoBackFor(int index) {
            return true;
        }

        /** Returns how far before the goal the walk ends, in blocks. */
        double stopDistance();

        /** Returns how far beside the goal a walk straight on may end, in blocks. */
        default double besideGoal() {
            return 0;
        }

        /**
         * Returns whether the animal has arrived at a place beside the last one. The path can end
         * before the goal of the walk, on the side from which it came: beside its end the body can
         * be too far from the goal.
         */
        default boolean isNearGoal(double x, double z) {
            return true;
        }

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

        /** Returns the first of these places onto which a swimmer climbs; the last one for none. */
        default int ledgeFrom(int index, int last) {
            int place = index;
            boolean isLedge = index > 0 && this.isBeforeLedge(index - 1);
            while (place < last && (this.isBeforeLedge(place) || !isLedge)) {
                isLedge = this.isBeforeLedge(place);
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
    record Walk(double speed, boolean isSprint, Limits limits) {
        private double rate() {
            return this.isSprint ? this.limits.topRate() : this.limits.calmRate();
        }

        /** Returns the radius of the tightest turn at a pace, in blocks. */
        double circle(double pace) {
            return Math.max(this.limits.radius(), pace / this.rate());
        }

        /** Returns the fastest pace of this walk on the smallest circle, in blocks per tick. */
        double paceOnCircle() {
            return Math.min(this.rate() * this.limits.radius(), this.speed);
        }
    }

    /** How a body comes to a place. */
    private enum Kind {
        /** On one curve and straight to it, or onto the line of a pass point. */
        TO_PLACE,
        /** As before, with the turn to the other side: away from a wall beside the body. */
        LONG_WAY,
        /** Straight on, past the place or to beside the goal. */
        STRAIGHT_ON,
        /** Onto the line of the path at the place, so that it is ready for the next bend. */
        ONTO_PATH,
        /** Past a place in a bend of the path on its outer side: a wide body needs that room. */
        OUTSIDE
    }

    /** A body that went back comes in again: to a place, or on the line of a lane. */
    private static final Kind[] WAYS_BEHIND_A_WAY_BACK = {
        Kind.TO_PLACE, Kind.OUTSIDE, Kind.ONTO_PATH, Kind.LONG_WAY
    };

    /** Where a curve begins, at one speed, with the soonest place that is left for it. */
    private static final class Start {
        /** The way of the run-up, in blocks; 0 for a curve from where the body is. */
        private double way;

        private double pace;

        private Kind kind = Kind.TO_PLACE;

        /** How far the line of the path is moved to the outer side of the next bend, in blocks. */
        private double aside;

        /** The ticks of the run-up. */
        private double runUpTicks;

        /** The places that are refused with this margin, and those that no curve leads to. */
        private long gone;

        private long never;

        /** The ticks of the whole walk over each place. */
        private float[] ticks = new float[0];

        /** The ticks for which it waits behind other starts, because one near it was refused. */
        private double wait;

        /**
         * The soonest place that was left for it when that was last looked up, or -1 for none, and
         * the ticks to there with all waits. While {@link #isRanked} they may still hold.
         */
        private int best;

        private double least;
        private boolean isRanked;

        /** The ticks and the two waits from which {@link #least} was summed up. */
        private double bestTicks;

        private double bestWait;
        private double bestPlaceWait;

        /** The place to which its curve leads, and whether that was played: it surely arrives. */
        private int aim;

        private boolean isSure;

        private @Nullable Curve runUp;

        /** The pose at the end of the run-up; null before it was played. */
        private @Nullable Pose end;

        private @Nullable Curve curve;

        /** A curve that turns by more than this does not come to its place, in radians. */
        private double mostTurn;

        private void begin(double way, double pace, double runUpTicks) {
            this.way = way;
            this.pace = pace;
            this.runUpTicks = runUpTicks;
            this.kind = Kind.TO_PLACE;
            this.aside = 0;
            this.gone = 0;
            this.never = 0;
            this.wait = 0;
            this.isRanked = false;
            this.isSure = false;
            this.runUp = null;
            this.end = null;
            this.curve = null;
            this.mostTurn = Double.POSITIVE_INFINITY;
        }

        /**
         * Whether its soonest place is still that one. Until all are ranked again, places are only
         * closed and waits only grow. So another place comes before it only when it is closed
         * itself or its own ticks changed.
         */
        private boolean isStillRanked(double[] waitsOfKind) {
            return this.isRanked
                    && (this.best < 0
                            || (((this.gone | this.never) & 1L << this.best) == 0
                                    && this.ticks[this.best] == this.bestTicks
                                    && this.wait == this.bestWait
                                    && waitsOfKind[this.best] == this.bestPlaceWait));
        }
    }

    /** The test of a straight way through a pass point. It can take more ticks than one. */
    private static final class WayOn {
        private final Pose from;

        /** How long it is, and how much of it is done, in blocks. */
        private final double blocks;

        private double done;

        /** The pose up to which it was tested. */
        private Pose at;

        private boolean isOver;
        private boolean isFree;

        private WayOn(Pose from, double blocks) {
            this.from = from;
            this.blocks = blocks;
            this.at = from;
            // With no length there is nothing to test.
            this.isOver = Double.isNaN(blocks);
            this.isFree = this.isOver;
        }

        /** Returns the pose after so many blocks of it. */
        private Pose after(double way) {
            double yaw = this.from.yaw();
            double x = this.from.x() - way * Math.sin(yaw);
            double z = this.from.z() + way * Math.cos(yaw);
            return new Pose(x, z, yaw, 0, 0);
        }
    }

    // The planner's side.

    boolean isRunning() {
        return this.isRunning;
    }

    void stop() {
        this.isRunning = false;
    }

    /**
     * Sets whether the looks from now on may find a way that goes backward first.
     *
     * @param mayGoBack whether the body may go backward for its next turn
     */
    void setMayGoBack(boolean mayGoBack) {
        this.mayGoBack = mayGoBack;
    }

    /** Whether this look has ways that go backward first. */
    boolean hasWaysBack() {
        return this.hasRunUps && this.backPace > 0;
    }

    /** Whether the free way of a finished look goes backward first. */
    boolean goesBack() {
        return this.tested.way < 0;
    }

    /** Goes on with a finished look in the next tick: the way that it found is no good. */
    void refuseFound() {
        this.tested.never |= 1L << this.tested.aim;
        this.tested.isSure = false;
        this.tested = null;
        this.isRunning = true;
    }

    /**
     * As {@link #refuseFound}, for a way that ends too near, or that begins at a stand which the
     * body has left. When that way goes forward, the same holds for the others forward: the ways
     * back come now.
     */
    void refuseItsKind() {
        if (this.tested.way >= 0 && this.hasWaysBack()) {
            for (int i = 0; i < this.startCount; i++) {
                Start start = this.starts.get(i);
                start.never |= start.way >= 0 ? -1 : 0;
            }
        }
        this.refuseFound();
    }

    /** Whether the curves of this look begin behind a run-up. */
    boolean hasRunUps() {
        return this.hasRunUps;
    }

    /** Whether a finished look found a free way. */
    boolean hasFound() {
        return this.tested != null;
    }

    /**
     * Whether the work of a tick ended on the way behind a pass point: the curve to the point is
     * free, and only the rest of the way through it is not tested yet.
     */
    boolean isOnTheWayThrough() {
        return this.isRunning && this.tested != null && this.wayOn != null;
    }

    /** Returns the free curve of a finished look: the one behind the run-up, if it has one. */
    Curve found() {
        return this.tested.curve;
    }

    /** Returns the straight way before that curve; null when the body turns at once. */
    @Nullable
    Curve foundRunUp() {
        return this.tested.runUp;
    }

    /**
     * Returns the curve that is under test, if so much of it is free that the body can walk it
     * while the rest is tested; null for none.
     */
    @Nullable
    Curve firstStretch() {
        Limits limits = this.walk.limits;
        boolean isLong =
                this.tested != null
                        && this.at != null
                        && this.tested.way == 0
                        && this.freeBlocks >= limits.radius() + limits.brakingWay(this.walk.speed);
        return isLong ? this.tested.curve : null;
    }

    /** Returns the place to which the free curve leads, or the one under test. */
    int foundPlace() {
        return this.aims[this.tested.aim];
    }

    /** Whether a place is the last one of this look. */
    boolean ends(int place) {
        return this.farthestAim() == place;
    }

    private int farthestAim() {
        return this.aims[this.aimCount - 1];
    }

    /** Whether that is the last place of this look. */
    boolean isFarthest() {
        return this.tested.aim == this.aimCount - 1;
    }

    /** Whether the found way ends before the next bend or in it, and no way with room beyond it. */
    boolean endsAtTheBend() {
        return !this.isFarthest() && this.foundPlace() <= this.nextBend();
    }

    /** Returns the room round the trunk with which the free way was tested, in blocks. */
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
     * @param kept the curve that the body walks, or null: a run-up goes on along the straight way
     *     behind its turn
     * @param hasRunUps whether the curves begin behind a run-up, or where the body is
     */
    void begin(
            Places places,
            int first,
            int last,
            Pose pose,
            Walk walk,
            @Nullable Curve kept,
            boolean hasRunUps) {
        this.start(places, pose, walk, ROOM, 0);
        this.kept = hasRunUps && kept != null && Double.isNaN(kept.lineYaw()) ? kept : null;
        this.findStraight();
        this.hasRunUps = hasRunUps;
        this.isLevel = places.isLevel(first, Math.min(last, first + MOST_AIMS));
        this.findPaces(!hasRunUps && places.mayCreepTo(last));
        this.findAims(first, last);
        this.findLevelBlocks();
        if (hasRunUps) {
            this.addStart(0, this.walk.paceOnCircle(), 0).kind = Kind.LONG_WAY;
            this.addRunUps();
            boolean goesBack = this.mayGoBack && this.isStanding() && places.mayGoBackFor(last);
            this.backPace = goesBack ? this.body.backPace() : 0;
            if (this.backPace > 0) {
                this.addWaysBack();
            }
        } else {
            this.addStart(0, this.paces[0], 0).kind = Kind.STRAIGHT_ON;
            this.addStart(0, this.walk.paceOnCircle(), 0).kind = Kind.ONTO_PATH;
            for (int i = 0; i < this.paceCount; i++) {
                this.addStart(0, this.paces[i], 0);
            }
            // A place right behind it may have room on the other side only.
            this.addStart(0, this.walk.paceOnCircle(), 0).kind = Kind.LONG_WAY;
        }
        this.sumUpAll();
    }

    /**
     * Begins a look at the ways onto a line along the outer side of the lane before a bend. The
     * line that is farthest out comes first, and on it the fastest pace. The last one is the line
     * on which the body is, for it goes no nearer to the inner side; from there that of the path.
     *
     * @param places the places
     * @param first the first one that counts
     * @param bend the place of the bend ({@link #nextBend})
     * @param pose the pose of the body
     * @param walk how the animal walks
     */
    void beginOutside(Places places, int first, int bend, Pose pose, Walk walk) {
        this.start(places, pose, walk, ROOM, 0);
        this.hasRunUps = false;
        this.findPaces(false);
        this.findAims(first, bend);
        double side = this.outerSide(bend);
        for (int i = 0; i < this.aimCount; i++) {
            this.outsideX[i] = side * Math.cos(this.lineYaws[i]);
            this.outsideZ[i] = side * Math.sin(this.lineYaws[i]);
        }
        this.isLevel = places.isLevel(first, this.farthestAim());
        this.findLevelBlocks();
        double own =
                (pose.x() - this.linesX[0]) * this.outsideX[0]
                        + (pose.z() - this.linesZ[0]) * this.outsideZ[0];
        for (int lines = (int) (BESIDE_RADII / OUTSIDE_RADII); lines > 0; lines--) {
            double aside = lines * OUTSIDE_RADII * walk.limits.radius();
            // Where the path has no line beside the body, its own one is not known (NaN).
            if (!(aside <= own)) {
                this.addLine(aside);
            }
        }
        if (!Double.isNaN(own)) {
            this.addLine(Math.max(own, 0));
        }
        this.sumUpAll();
        for (int i = 0; i < this.startCount; i++) {
            this.leadOnlyToTheTurn(this.starts.get(i), bend);
        }
    }

    /** Adds the ways onto a line beside that of the path, behind all others. */
    private void addLine(double aside) {
        for (int i = 0; i < this.paceCount; i++) {
            double order = this.startCount * SECOND_CHOICE_TICKS;
            Start start = this.addStart(0, this.paces[i], order);
            start.kind = Kind.ONTO_PATH;
            start.aside = aside;
        }
    }

    /** Leaves one place to a start: the last one from which it can brake for a bend, and turn. */
    private void leadOnlyToTheTurn(Start start, int bend) {
        Limits limits = this.walk.limits;
        double needed =
                limits.radius() + CurveSums.brakeWay(start.pace, this.walk.paceOnCircle(), limits);
        int aim = this.aimCount - 1;
        while (aim >= 0 && this.stretch(this.aims[aim], bend) < needed) {
            aim--;
        }
        start.never |= aim < 0 ? -1 : ~(1L << aim);
    }

    /**
     * Begins a look at one way only, worked out again from another pose. It says no more than
     * whether that way is free.
     *
     * @param places the places
     * @param curve the curve from that pose
     * @param then the curve that follows at its end; null for none
     * @param margin the room round the trunk with which it is tested first, in blocks; a way that
     *     is not free with that may have none
     * @param pose the pose of the body
     * @param walk how the animal walks
     */
    void beginWith(
            Places places, Curve curve, @Nullable Curve then, double margin, Pose pose, Walk walk) {
        this.start(places, pose, walk, margin, 0);
        this.hasRunUps = false;
        this.isLevel = false;
        this.levelBlocks = 0;
        this.aims[0] = 0;
        this.aimCount = 1;
        this.then = then;
        // TODO(BUG): a given way forward is worked out anew to the first place in the second pass.
        boolean isBack = curve.wantedSpeed() < 0;
        this.givenWayBack = isBack ? curve : null;
        this.givenExit = isBack ? then : null;
        Start only = this.addStart(0, curve.wantedSpeed(), 0);
        only.end = pose;
        only.curve = curve;
        only.aim = 0;
        only.ticks = new float[1];
        only.isSure = true;
    }

    private void start(Places places, Pose pose, Walk walk, double firstMargin, double lastMargin) {
        this.isRunning = true;
        Arrays.fill(this.testedSteps, 0);
        this.places = places;
        this.from = pose;
        this.walk = walk;
        this.margin = firstMargin;
        this.lastMargin = lastMargin;
        this.isOnlyWithRoom = false;
        this.latest = Double.POSITIVE_INFINITY;
        this.startCount = 0;
        this.tested = null;
        this.at = null;
        this.wayOn = null;
        this.partCurve = null;
        this.allTests = 0;
        this.allPlays = 0;
        this.kept = null;
        this.then = null;
        this.givenWayBack = null;
        this.givenExit = null;
        this.failedCorner = null;
        this.isStraightClosed = false;
        this.straightFrom = pose;
        this.fromSin = Math.sin(pose.yaw());
        this.fromCos = Math.cos(pose.yaw());
        this.straightSin = this.fromSin;
        this.straightCos = this.fromCos;
        this.turnTicks = 0;
        this.keptTicks = 0;
        this.forgetWaits();
        this.forgetRunUps();
        if (!this.keepsTestedSpace) {
            this.body.resetTested();
        }
        if (this.record != null) {
            this.record.start(this.body.boxTests());
        }
    }

    /** Finds where the body goes straight: behind the turn of its curve, or its bend eased out. */
    private void findStraight() {
        while (this.kept != null
                && !CurveStep.isAtEnd(this.kept, this.straightFrom)
                && !(isStraight(this.straightFrom.bend())
                        && isStraight(this.kept, this.straightFrom))) {
            this.straightFrom = CurveStep.along(this.kept, this.straightFrom, this.walk.limits);
            this.turnTicks++;
        }
        this.keptTicks = this.turnTicks;
        while (!isStraight(this.straightFrom.bend())) {
            this.straightFrom = this.easedOut(this.straightFrom);
            this.turnTicks++;
        }
        this.straightSin = Math.sin(this.straightFrom.yaw());
        this.straightCos = Math.cos(this.straightFrom.yaw());
        this.playsLeft -= this.turnTicks;
    }

    private Pose easedOut(Pose pose) {
        double pace = Math.max(pose.speed(), this.walk.limits.slowestPace());
        return CurveStep.next(pose, pace, 0, this.walk.limits, this.walk.isSprint);
    }

    /**
     * Returns how far along the path a look sees more than its next places, in blocks: at least as
     * far as the body needs to brake and to turn onto the line of a pass point.
     *
     * @param speed the wanted speed, in blocks per tick
     */
    static double sight(Limits limits, double speed) {
        return RADII_AHEAD * limits.radius() + limits.brakingWay(speed);
    }

    /** Sets the places that count, and what the rest of the path costs behind each of them. */
    private void findAims(int first, int last) {
        Limits limits = this.walk.limits;
        double farthest = sight(limits, this.walk.speed);
        boolean endsAtPassPoint = !Double.isNaN(this.places.lineYaw(last));
        this.aimCount = 0;
        double way = 0;
        for (int place = first; place <= last; place++) {
            if (place > first) {
                way += this.stretch(place - 1, place);
            }
            boolean isNear = place - first <= PLACES_AHEAD || way <= farthest;
            boolean isLastPassPoint = place == last && endsAtPassPoint;
            if (isLastPassPoint || (isNear && this.aimCount < MOST_AIMS - 1)) {
                this.aims[this.aimCount] = place;
                this.restBlocks[this.aimCount] = way;
                this.yawsOn[this.aimCount] = this.yawBehind(place);
                this.findOuterSide(this.aimCount);
                this.findLine(this.aimCount);
                this.aimCount++;
            } else if (!endsAtPassPoint) {
                break;
            }
        }
        this.goalYaw = this.yawBefore(this.places.count() - 1);
        double all = this.restBlocks[this.aimCount - 1];
        for (int i = 0; i < this.aimCount; i++) {
            this.restBlocks[i] = all - this.restBlocks[i];
        }
    }

    /** Whether the body is at rest, or so slow that it is at rest in the next ticks. */
    private boolean isStanding() {
        return this.from.speed() < this.walk.limits.slowestPace();
    }

    private void findLevelBlocks() {
        this.levelBlocks = Double.POSITIVE_INFINITY;
        for (int i = 0; i < this.aimCount && !this.isLevel; i++) {
            int place = this.aims[i];
            if (!this.places.isLevel(place, place)) {
                double x = this.places.x(place) - this.from.x();
                double z = this.places.z(place) - this.from.z();
                this.levelBlocks = i == 0 ? 0 : Mth.length(x, z) - 1;
                return;
            }
        }
    }

    private double stretch(int from, int to) {
        return Mth.length(
                this.places.x(to) - this.places.x(from), this.places.z(to) - this.places.z(from));
    }

    /** Returns the yaw of the path behind a place, over the way on which a bend grows. */
    private double yawBehind(int place) {
        if (place == this.places.count() - 1 || !Double.isNaN(this.places.lineYaw(place))) {
            return Double.NaN;
        }
        int next = place + 1;
        while (next < this.places.count() - 1 && this.stretch(place, next) < YAW_BLOCKS) {
            next++;
        }
        double x = this.places.x(next) - this.places.x(place);
        double z = this.places.z(next) - this.places.z(place);
        return Angles.atan2(-x, z);
    }

    /** Returns the yaw in which the path comes to a place; NaN at its first one. */
    private double yawBefore(int place) {
        int before = place;
        while (before > 0 && this.stretch(before, place) < YAW_BLOCKS) {
            before--;
        }
        double x = this.places.x(place) - this.places.x(before);
        double z = this.places.z(place) - this.places.z(before);
        return before == place ? Double.NaN : Angles.atan2(-x, z);
    }

    /** The outer side of a bend lies half between the way that came and back from the way on. */
    private void findOuterSide(int aim) {
        double on = this.yawsOn[aim];
        double before = this.yawBefore(this.aims[aim]);
        double x = Math.sin(on) - Math.sin(before);
        double z = Math.cos(before) - Math.cos(on);
        double share = OUTSIDE_RADII * this.walk.limits.radius() / Mth.length(x, z);
        boolean isBend = this.isInBend(this.aims[aim]);
        this.outsideX[aim] = isBend ? x * share : Double.NaN;
        this.outsideZ[aim] = isBend ? z * share : Double.NaN;
    }

    /** Returns by how much the path bends at a place; NaN at its ends. */
    private double bendAt(int place) {
        double bend = this.yawBehind(place) - this.yawBefore(place);
        return Math.abs(Math.IEEEremainder(bend, FULL_CIRCLE));
    }

    private boolean isInBend(int place) {
        return this.bendAt(place) >= LEAST_BEND;
    }

    /**
     * Finds the line on which the path goes on from a place. The path goes in steps from block to
     * block, so this is the middle line of the next places, if all of them lie along it. The places
     * before it do not count: a body that shifts into a lane is on its line at the entrance.
     */
    private void findLine(int aim) {
        this.lineYaws[aim] = Double.NaN;
        int first = this.aims[aim];
        int place = first;
        int last = place;
        while (last < this.places.count() - 1 && this.stretch(place, last) < YAW_BLOCKS) {
            last++;
        }
        if (Double.isNaN(this.yawsOn[aim]) || last == place) {
            return;
        }
        double x = 0;
        double z = 0;
        for (int i = first; i <= last; i++) {
            x += this.places.x(i) / (last - first + 1);
            z += this.places.z(i) / (last - first + 1);
        }
        double yaw =
                Angles.atan2(
                        this.places.x(first) - this.places.x(last),
                        this.places.z(last) - this.places.z(first));
        for (int i = first; i <= last; i++) {
            double beside =
                    (this.places.x(i) - x) * Math.cos(yaw) + (this.places.z(i) - z) * Math.sin(yaw);
            if (Math.abs(beside) > LINE_BLOCKS) {
                return;
            }
        }
        double along =
                (this.places.z(place) - z) * Math.cos(yaw)
                        - (this.places.x(place) - x) * Math.sin(yaw);
        this.linesX[aim] = x - along * Math.sin(yaw);
        this.linesZ[aim] = z + along * Math.cos(yaw);
        this.lineYaws[aim] = yaw;
    }

    /** Sums up each way. None leads to a place outside the home of a hatchling. */
    private void sumUpAll() {
        long outside = 0;
        for (int i = 0; i < this.aimCount; i++) {
            double x = this.places.x(this.aims[i]);
            double z = this.places.z(this.aims[i]);
            if (!this.body.mayAimAt(x, z)) {
                outside |= 1L << i;
                Start first = this.starts.getFirst();
                first.aim = i;
                this.note(first, Reason.NOT_AT_HOME, x, z);
            }
        }
        for (int i = 0; i < this.startCount; i++) {
            Start start = this.starts.get(i);
            start.never = outside;
            this.sumUp(start);
        }
    }

    /** Sums up the ticks from a start over each place. */
    private void sumUp(Start start) {
        if (start.ticks.length < this.aimCount) {
            start.ticks = new float[this.aimCount];
        }
        for (int i = 0; i < this.aimCount; i++) {
            start.ticks[i] = (float) this.ticksOf(start, i);
        }
        start.isRanked = false;
    }

    /**
     * Finds the speeds of this look, each one once. None is above the wanted speed or below the
     * slowest pace of the body. On the smallest circle the body turns as fast as it may at one
     * pace: faster it needs a wider circle, and slower it takes longer.
     *
     * @param mayCreep whether the slower ones count too
     */
    private void findPaces(boolean mayCreep) {
        this.paceCount = 0;
        double onCircle = this.walk.paceOnCircle();
        for (double share : SHARES) {
            double pace = this.walk.speed * share;
            if (onCircle > pace) {
                this.addPace(onCircle);
            }
            if (onCircle <= pace || mayCreep) {
                this.addPace(pace);
            }
        }
        this.addPace(onCircle);
        if (mayCreep) {
            this.addPace(this.walk.limits.slowestPace());
        }
    }

    /** Adds a speed that is slower than all before it; any other one is there already. */
    private void addPace(double speed) {
        double pace = Math.max(speed, this.walk.limits.slowestPace());
        if (this.paceCount == 0 || pace < this.paces[this.paceCount - 1]) {
            this.paces[this.paceCount] = pace;
            this.paceCount++;
        }
    }

    /** Adds the run-ups of each speed, up to a way behind which each turn is longer. */
    private void addRunUps() {
        Limits limits = this.walk.limits;
        double speed = this.straightFrom.speed();
        double farthest = 0;
        for (int i = 0; i < this.aimCount; i++) {
            farthest = Math.max(farthest, this.ahead(this.straightFrom, this.aims[i]));
        }
        farthest = Math.min(farthest + RUN_UP_PAST_RADII * limits.radius(), this.wayNearThePath());
        double step = RUN_UP_RADII * limits.radius();
        for (int i = 0; i < this.paceCount; i++) {
            double pace = this.paces[i];
            double least = CurveSums.brakeWay(speed, pace, limits);
            double first = Math.ceil(least / step + TINY) * step;
            for (double way = first; way <= farthest; way += step) {
                double ticks = CurveSums.straightTicks(way, speed, this.walk.speed, pace, limits);
                double runUpTicks = this.turnTicks + ticks;
                this.addStart(way, pace, runUpTicks).wait = Math.max(0, LOOK_TICKS - runUpTicks);
                if (i == 0 && way == first) {
                    this.addStart(way, pace, runUpTicks).kind = Kind.STRAIGHT_ON;
                }
            }
        }
    }

    /**
     * Adds the ways straight back, for a body that stands and may go backward: it keeps its facing
     * until its circle has room, before a wall and in a small pool. They come after all other ways.
     */
    private void addWaysBack() {
        Limits limits = this.walk.limits();
        double pace = this.walk.paceOnCircle();
        double past = PAST_PATH_RADII * limits.radius();
        // Round a bend it goes back by the way that it came: here only for the room of a turn.
        boolean isBent = this.body.straightBehind() < MOST_BACK_BLOCKS;
        double behind = isBent ? limits.radius() : MOST_BACK_BLOCKS;
        // That turn can fit from some hundredths of a block only, so the steps to it stay small.
        double least = isBent ? 0 : BACK_STEP_BLOCKS;
        double step = Math.max(BACK_STEP_RADII * limits.radius(), least);
        double most = Math.min(behind, this.restBlocks[0] + past);
        for (double way = step; way <= most; way += Math.max(step, BACK_STEP_SHARE * way)) {
            double ticks = CurveSums.straightBackTicks(way, this.backPace, limits);
            for (Kind kind : WAYS_BEHIND_A_WAY_BACK) {
                this.addStart(-way, pace, ticks + SECOND_CHOICE_TICKS / 8).kind = kind;
            }
        }
    }

    /** Returns the way straight on after which the body has left the path too far behind. */
    private double wayNearThePath() {
        double near = STRAY_RADII * this.walk.limits.radius() + STRAY_BLOCKS;
        double farthest = near;
        // The place before the first one counts too: the path leads from there to the first one.
        for (int place = Math.max(0, this.aims[0] - 1); place <= this.farthestAim(); place++) {
            double beside = this.right(this.straightFrom, place);
            if (Math.abs(beside) < near) {
                double along = Math.sqrt(near * near - beside * beside);
                farthest = Math.max(farthest, this.ahead(this.straightFrom, place) + along);
            }
        }
        return farthest;
    }

    private Start addStart(double way, double pace, double runUpTicks) {
        if (this.startCount == this.starts.size()) {
            this.starts.add(new Start());
        }
        Start start = this.starts.get(this.startCount);
        start.begin(way, pace, runUpTicks);
        this.startCount++;
        return start;
    }

    // The work.

    /** Gives the looks the work of a new tick. */
    void startTick() {
        this.testsLeft = this.testsPerTick;
        this.allPlays += this.playsPerTick - this.playsLeft;
        this.playsLeft = this.playsPerTick;
    }

    /**
     * Tells the look that the body walked on. A run-up that it can no longer make is given up.
     *
     * @param pose the pose of the body now
     */
    void walkedTo(Pose pose) {
        double yaw = this.isRunning && this.hasRunUps ? this.straightFrom.yaw() : Double.NaN;
        if (!(Math.abs(yaw - pose.yaw()) <= STRAIGHT_ERROR) || pose.equals(this.from)) {
            return;
        }
        double x = pose.x() - this.straightFrom.x();
        double z = pose.z() - this.straightFrom.z();
        double gone = z * Math.cos(yaw) - x * Math.sin(yaw);
        for (int i = 0; i < this.startCount; i++) {
            Start start = this.starts.get(i);
            if (start.way < gone + CurveSums.brakeWay(pose.speed(), start.pace, this.walk.limits)) {
                start.never = -1;
                this.tested = this.tested == start ? null : this.tested;
            }
        }
    }

    /** Returns the sharpest place of the first bend that this look has before it; -1 for none. */
    int nextBend() {
        int aim = 0;
        while (aim < this.aimCount && !this.isInBend(this.aims[aim])) {
            aim++;
        }
        while (aim + 1 < this.aimCount
                && this.bendAt(this.aims[aim + 1]) > this.bendAt(this.aims[aim])) {
            aim++;
        }
        return aim < this.aimCount ? this.aims[aim] : -1;
    }

    /** Whether the path comes to a bend in a lane ({@link WalkPlanner.Body#isInALane}). */
    boolean isInALane(int bend) {
        int place = this.placeBefore(bend);
        double yaw = this.yawAt(place);
        return this.body.isInALane(new Pose(this.places.x(place), this.places.z(place), yaw, 0, 0));
    }

    /** Whether the body heads along the path before a bend, and not into another bend before it. */
    boolean headsTo(int bend, Pose pose) {
        double off = pose.yaw() - this.yawAt(this.placeBefore(bend));
        return Math.abs(Math.IEEEremainder(off, FULL_CIRCLE)) < LEAST_BEND;
    }

    /** Returns the last place before a bend. */
    private int placeBefore(int bend) {
        int place = bend;
        while (place > 0 && this.isInBend(place)) {
            place--;
        }
        return place;
    }

    private double yawAt(int place) {
        return place == 0 ? this.yawBehind(0) : this.yawBefore(place);
    }

    /** Returns 1 when the outer side of a bend is to the left of the path before it, else -1. */
    private double outerSide(int bend) {
        return Math.signum(Math.sin(this.yawBehind(bend) - this.yawBefore(bend)));
    }

    /** Returns the last place of a bend. */
    int endOfBend(int bend) {
        int place = bend;
        while (place + 1 < this.places.count() && this.isInBend(place + 1)) {
            place++;
        }
        return place;
    }

    /** Whether all its places lie at one height. */
    boolean isLevel() {
        return this.isLevel;
    }

    /** Lets the look end when no way has room round the trunk: it squeezes through nowhere. */
    void onlyWithRoom() {
        this.isOnlyWithRoom = true;
    }

    boolean isOnlyWithRoom() {
        return this.isOnlyWithRoom;
    }

    /** Works until the look is through or the work of this tick is done. */
    void goOn() {
        if (this.record != null) {
            this.record.countTick();
        }
        while (this.isRunning) {
            if (this.tested == null
                    && this.margin > this.lastMargin
                    && (this.allTests > ROOM_TESTS || this.allPlays > ROOM_PLAYS)) {
                this.takeAllAgain();
                continue;
            }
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

    /** Begins the pass with no room round the trunk, if there is one. */
    private void takeAllAgain() {
        if (this.isOnlyWithRoom) {
            this.finish();
            return;
        }
        this.margin = this.lastMargin;
        for (int slot = 0; slot < this.testedSteps.length; slot++) {
            // What was free with room is free without it. A closed one has the key of its slot.
            if (this.testedSteps[slot] >>> STEP_SLOT_SHIFT == slot) {
                this.testedSteps[slot] = 0;
            }
        }
        this.forgetRunUps();
        for (int i = 0; i < this.startCount; i++) {
            Start start = this.starts.get(i);
            start.gone = 0;
            start.wait = 0;
            start.isRanked = false;
        }
        if (this.givenWayBack != null) {
            Start only = this.starts.getFirst();
            only.curve = this.givenWayBack;
            only.isSure = true;
            this.then = this.givenExit;
        }
        this.forgetWaits();
    }

    private void forgetWaits() {
        for (double[] waitsOfKind : this.waits) {
            Arrays.fill(waitsOfKind, 0);
        }
    }

    private void forgetRunUps() {
        this.freeWay = Double.POSITIVE_INFINITY;
        this.freeBack = 0;
        this.backEnd = this.from;
        this.backTests = 0;
        this.closedBack = Double.NEGATIVE_INFINITY;
        this.forgetRunUp();
    }

    /**
     * Picks the soonest way that is left, and plays its curve to be sure that it arrives. The ticks
     * of a curve from where the body is are only sure after its play, so it is compared again.
     *
     * @return false when the work of this tick is done before that
     */
    private boolean pick() {
        while (true) {
            Start soonest = this.soonest();
            if (soonest == null) {
                return true;
            }
            if (this.playsLeft <= 0 || this.testsLeft <= 0) {
                return false;
            }
            if (soonest.isSure) {
                this.tested = soonest;
                this.at = null;
                this.wayOn = null;
                return true;
            }
            this.workOut(soonest);
        }
    }

    /**
     * Whether a way straight on waits for the pass with no room round the trunk: the look met a
     * block farther on along it, and the body stands. It would lead to a dead end, before a lane
     * into which the body has to shift at once. A body that walks takes it, and looks on from it.
     */
    private boolean isTooSoon(Start start) {
        return start.kind == Kind.STRAIGHT_ON
                && this.isStraightClosed
                && this.margin > this.lastMargin
                && this.isStanding()
                && !this.hasRunUps;
    }

    /** Returns the start of the soonest way that is left, and sets its place. */
    private @Nullable Start soonest() {
        Start soonest = null;
        int aim = 0;
        double least = Double.POSITIVE_INFINITY;
        for (int i = 0; i < this.startCount; i++) {
            Start start = this.starts.get(i);
            long closed = start.gone | start.never;
            if (closed == -1
                    || start.way >= this.freeWay
                    || start.way <= this.closedBack
                    || this.isTooSoon(start)) {
                continue;
            }
            double[] waitsOfKind = this.waits[start.kind.ordinal()];
            if (!start.isStillRanked(waitsOfKind)) {
                this.rank(start, waitsOfKind);
            }
            if (start.best >= 0 && start.least < least) {
                soonest = start;
                aim = start.best;
                least = start.least;
            }
        }
        if (soonest != null && soonest.aim != aim) {
            soonest.aim = aim;
            soonest.isSure = false;
        }
        return soonest;
    }

    /** Looks up the soonest place that is left for a start: of two as soon, the nearer one. */
    private void rank(Start start, double[] waitsOfKind) {
        long closed = start.gone | start.never;
        start.isRanked = true;
        start.best = -1;
        start.least = Double.POSITIVE_INFINITY;
        for (int i = 0; i < this.aimCount; i++) {
            double ticks = start.ticks[i];
            double withWaits = ticks + start.wait + waitsOfKind[i];
            if (withWaits < start.least && ticks < this.latest && (closed & 1L << i) == 0) {
                start.best = i;
                start.least = withWaits;
            }
        }
        if (start.best >= 0) {
            start.bestTicks = start.ticks[start.best];
            start.bestWait = start.wait;
            start.bestPlaceWait = waitsOfKind[start.best];
        }
    }

    /**
     * Tests the tested way on, interval by interval. {@link #tested} is null after it when one was
     * not free.
     *
     * @return false when the work of this tick is done before the way is
     */
    private boolean testOn() {
        Start start = this.tested;
        if (this.at == null) {
            if (this.testsLeft <= 0) {
                return false;
            }
            // Up to the closed way back only while the end of the free one is still searched.
            if (start.way <= this.closedBack || !this.isRunUpFree(start)) {
                if (start.way < 0) {
                    this.closedBack = Math.max(start.way, this.closedBack);
                    if (!this.isWayBackClosed()) {
                        return false;
                    }
                } else {
                    this.freeWay = start.way;
                }
                this.tested = null;
                return true;
            }
            if (start.way < 0 ? start.way < this.freeBack : start.way > this.runUpWay) {
                // The rest of the straight way takes the tests of the next tick.
                return false;
            }
            if (this.isLevel && start.way > 0 && this.body.isOnABank(start.end)) {
                // It would come back into the water for its place.
                this.freeWay = start.way;
                this.tested = null;
                return true;
            }
            this.at = start.end;
            this.freeBlocks = 0;
        }
        while (!this.isAtItsEnd(start)) {
            if (this.testsLeft <= 0) {
                return false;
            }
            Pose to = this.interval(start.curve, this.at);
            if (!this.test(this.at, to, 0)) {
                if (start.way < 0) {
                    double step = Mth.length(to.x() - this.at.x(), to.z() - this.at.z());
                    this.closedAfter[sideOf(start.curve)] = this.freeBlocks + step / 2;
                }
                this.refuse(start, to);
                this.tested = null;
                return true;
            }
            this.freeBlocks += Mth.length(to.x() - this.at.x(), to.z() - this.at.z());
            this.at = to;
            if (Math.abs(to.yaw() - start.end.yaw()) > start.mostTurn) {
                // It goes round the place and never comes to it.
                start.never |= 1L << start.aim;
                start.isSure = false;
                this.tested = null;
                return true;
            }
        }
        int place = this.aims[start.aim];
        if (this.wayOn == null) {
            if (this.leavesTheClimbOut(place) || !this.places.mayEndAt(place, this.at)) {
                start.never |= 1L << start.aim;
                start.isSure = false;
                this.tested = null;
                return true;
            }
            this.wayOn = new WayOn(this.at, this.places.wayThrough(place, this.at));
            this.wayOnLine = null;
        }
        return this.testWayOn(start, place);
    }

    /**
     * Tests the way on behind a pass point. One that comes to the point a little beside its line
     * can meet a block there. Then the way on the line itself is tested too.
     *
     * @return false when the work of this tick is done before that is known
     */
    private boolean testWayOn(Start start, int place) {
        if (!this.isThrough(this.wayOn, place)) {
            return false;
        }
        if (this.wayOn.isFree) {
            return true;
        }
        if (this.wayOnLine == null) {
            double yaw = this.places.lineYaw(place);
            Pose onLine = new Pose(this.places.x(place), this.places.z(place), yaw, 0, 0);
            this.wayOnLine = new WayOn(onLine, this.places.wayThrough(place, onLine));
        }
        if (!this.isThrough(this.wayOnLine, place)) {
            return false;
        }
        this.closeWayOn(start, this.wayOnLine.isFree);
        return true;
    }

    /**
     * Tests a way through a pass point on, interval by interval, and at its end the jump. A gap
     * needs no room beside the trunk, in the first pass too: what is closed here stays closed.
     *
     * @return false when the work of this tick is done before the way is
     */
    private boolean isThrough(WayOn way, int place) {
        while (!way.isOver && this.testsLeft > 0) {
            way.done += this.partBlocks();
            boolean isLast = way.done >= way.blocks;
            Pose next = way.after(isLast ? way.blocks : way.done);
            this.countTests(1);
            way.isFree =
                    this.body.isFree(way.at, next, 0)
                            && (!isLast || this.places.isFlightFree(place, next));
            way.isOver = isLast || !way.isFree;
            way.at = next;
        }
        return way.isOver;
    }

    /**
     * Refuses a way that comes to a pass point a little beside its line and then meets a block. If
     * the line itself is not free, no other way leads through there either.
     */
    private void closeWayOn(Start start, boolean isLineFree) {
        for (int i = 0; i < this.startCount; i++) {
            Start each = this.starts.get(i);
            if (each == start || !isLineFree) {
                each.never |= 1L << start.aim;
                each.isSure = false;
            }
        }
        this.note(start, Reason.NO_WAY_ON, this.at.x(), this.at.z());
        this.tested = null;
    }

    /**
     * Whether the way that was tested ends below or above its place, and also below or above the
     * place before it: it leaves out the part of the path that goes up or down. A single place at
     * another height is no reason: the body goes there, and then its corner fails.
     */
    private boolean leavesTheClimbOut(int place) {
        return place > 0
                && !this.places.isOnFloorOf(place, this.at)
                && !this.places.isOnFloorOf(place - 1, this.at);
    }

    /** Whether the test is through with a way. Behind the first curve it goes on with the next. */
    private boolean isAtItsEnd(Start start) {
        if (this.then != null && CurveStep.isAtEnd(start.curve, this.at)) {
            start.curve = this.then;
            this.at = this.then.from();
            this.then = null;
        }
        return this.player.isAtEnd(start.curve, this.at, this.walk.limits);
    }

    /**
     * Follows the play of a way tick by tick. In the one play of a candidate it tests the parts
     * that are likely closed, so most ways that are not free need no test of the way to there:
     *
     * <ul>
     *   <li>those past the spots at which others were refused last, for most of them meet the same
     *       block;
     *   <li>behind a way back the part that is as far along as the last closed part of a curve to
     *       the same side was: in a lane all of them meet its wall after the same blocks.
     * </ul>
     */
    private final class Follower implements CurveStep.Steps {
        private double x;
        private double z;
        private double yaw;
        private double speed;
        private double bend;

        /** The candidate; null for a play with no tests. */
        private @Nullable Start start;

        /** Whether no other way took a test of this tick. */
        private boolean isFirst;

        /** Whether the play goes on to the end of the curve behind the last part to test. */
        private boolean isToItsEnd;

        /** So many blocks of the way that are left can lead past a spot. */
        private double spotBlocks;

        /**
         * The blocks to the part that is as far along as the last closed one; not above 0: none.
         */
        private double farBlocks;

        /**
         * The start of the part that is played, an interval of the body, and what is left of it.
         */
        private Pose from = new Pose(0, 0, 0, 0, 0);

        private double partBlocks;
        private boolean hasPart;

        /** Whether the candidate is left for now: refused, or it waits for the next tick. */
        private boolean isLeft;

        private void follow(
                @Nullable Start start, double way, boolean isFirst, boolean isToItsEnd) {
            this.start = start;
            this.isFirst = isFirst;
            this.isToItsEnd = isToItsEnd;
            this.isLeft = false;
            this.hasPart = false;
            if (start != null) {
                this.from = start.end;
                this.spotBlocks = way;
                this.farBlocks =
                        start.way < 0 ? CurveLook.this.closedAfter[sideOf(start.curve)] : 0;
            }
        }

        @Override
        public boolean goesOn(double x, double z, double yaw, double speed, double bend) {
            double way = Math.abs(speed);
            boolean isPartOver =
                    this.hasPart
                            && (way > this.partBlocks || isStraight(this.bend) != isStraight(bend));
            if (isPartOver && !this.endPart()) {
                return false;
            }
            if (this.start != null && !this.hasPart) {
                this.hasPart = true;
                this.partBlocks = CurveLook.this.body.interval();
            }
            this.partBlocks -= way;
            this.x = x;
            this.z = z;
            this.yaw = yaw;
            this.speed = speed;
            this.bend = bend;
            return true;
        }

        /** Ends the last part of a play that came to its end. */
        private void end() {
            if (this.hasPart) {
                this.endPart();
            }
        }

        /** Tests the part up to the last pose, if it is a likely one. Returns whether to go on. */
        private boolean endPart() {
            this.hasPart = false;
            double interval = CurveLook.this.body.interval();
            Pose to = this.pose();
            boolean isAtSpot = this.spotBlocks > 0 && CurveLook.this.isAtASpot(to, 2 * interval);
            this.spotBlocks -= Math.max(interval / 2, Math.abs(this.speed));
            boolean wasNearer = this.farBlocks > 0;
            this.farBlocks -= Mth.length(to.x() - this.from.x(), to.z() - this.from.z());
            if (CurveLook.this.isBeyondLevel(to)) {
                this.stopTests();
            } else if ((isAtSpot || (wasNearer && this.farBlocks <= 0)) && !this.isPartFree(to)) {
                return false;
            }
            this.from = to;
            if (!(this.spotBlocks > 0 || this.farBlocks > 0)) {
                this.stopTests();
                return this.isToItsEnd;
            }
            return true;
        }

        private boolean isPartFree(Pose to) {
            if (CurveLook.this.testsLeft <= 0) {
                // It is worked out again in the next tick. One that took all tests is not: it
                // would never come farther.
                this.isLeft = !this.isFirst;
                this.stopTests();
            } else if (!CurveLook.this.test(this.from, to, 0)) {
                CurveLook.this.refuse(this.start, to);
                this.isLeft = true;
            }
            return !this.isLeft;
        }

        private void stopTests() {
            this.start = null;
            this.spotBlocks = 0;
            this.farBlocks = 0;
        }

        /** Returns the pose after the last tick. */
        private Pose pose() {
            return new Pose(this.x, this.z, this.yaw, this.speed, this.bend);
        }
    }

    private boolean isBeyondLevel(Pose pose) {
        double x = pose.x() - this.from.x();
        double z = pose.z() - this.from.z();
        return Mth.length(x, z) > this.levelBlocks;
    }

    private boolean isAtASpot(Pose pose, double near) {
        for (int i = 0; i < SPOTS; i++) {
            if (Mth.lengthSquared(pose.x() - this.spotsX[i], pose.z() - this.spotsZ[i])
                    <= near * near) {
                return true;
            }
        }
        return false;
    }

    private static int sideOf(Curve curve) {
        return curve.side() < 0 ? 0 : 1;
    }

    /**
     * Tests one interval of the body. A long straight one costs as much as its parts. One that was
     * tested before in this look costs nothing: the curves to all places begin with the same bend.
     * Where the way goes up or down a free one is tested again, for the height of the body there.
     */
    private boolean test(Pose start, Pose to, double way) {
        long key = keyOf(start, to);
        int slot = (int) (key >>> STEP_SLOT_SHIFT);
        boolean wasFree = this.testedSteps[slot] == ~key;
        if (this.testedSteps[slot] == key || (wasFree && !this.isBeyondLevel(to))) {
            return wasFree;
        }
        int parts = Math.max(1, (int) (way / this.partBlocks()));
        this.countTests(parts);
        this.allTests += parts;
        boolean isFree = this.body.isFree(start, to, this.margin);
        this.testedSteps[slot] = isFree ? ~key : key;
        return isFree;
    }

    private void countTests(int count) {
        this.testsLeft -= count;
        this.runUpTests += count;
        this.backTests += count;
        if (this.record != null) {
            this.record.countIntervals(count);
        }
    }

    /** Returns a number that stands for an interval. */
    private static long keyOf(Pose start, Pose to) {
        long key = Double.doubleToLongBits(start.x()) * KEY_FACTOR;
        key = (key ^ key >>> 32 ^ Double.doubleToLongBits(start.z())) * KEY_FACTOR;
        key = (key ^ key >>> 32 ^ Double.doubleToLongBits(to.x())) * KEY_FACTOR;
        key = (key ^ key >>> 32 ^ Double.doubleToLongBits(to.z())) * KEY_FACTOR;
        return (key ^ key >>> 32 ^ Double.doubleToLongBits(to.yaw())) * KEY_FACTOR;
    }

    /** Returns the pose of a curve after so many ticks as one interval of the body holds. */
    private Pose interval(Curve curve, Pose start) {
        Limits limits = this.walk.limits;
        double left = this.body.interval();
        // The interval before this one ended because its next pose was too far on: it is this one.
        boolean isKnown = curve == this.partCurve && start == this.partEnd;
        Pose to = isKnown ? this.behindPart : this.player.along(curve, start, limits);
        this.partCurve = null;
        while (!this.player.isAtEnd(curve, to, limits)) {
            left -= Math.abs(to.speed());
            Pose next = this.player.along(curve, to, limits);
            if (Math.abs(next.speed()) > left || !isSameKind(to, next)) {
                this.partCurve = curve;
                this.partEnd = to;
                this.behindPart = next;
                break;
            }
            to = next;
        }
        return to;
    }

    /** Whether two steps can be one interval: both on a straight way, or both on a turn. */
    static boolean isSameKind(Pose step, Pose next) {
        return isStraight(step.bend()) == isStraight(next.bend());
    }

    private static boolean isStraight(double bend) {
        return Math.abs(bend) <= STRAIGHT_BEND;
    }

    /**
     * Tests the straight way to the start of a curve. All run-ups lie on one line, so only the part
     * behind the farthest one so far is new, and so do the ways back. Where the path is not level,
     * a shorter one is tested again: the test of its curve needs the height of the body at its
     * start. On level ground the part before a block stays known too.
     *
     * <p>A test goes only as far as the tests left in this tick do, and the next tick goes on from
     * there ({@link #runUpWay}, {@link #freeBack}).
     */
    private boolean isRunUpFree(Start start) {
        if (start.way == 0) {
            return true;
        }
        if (start.way < 0) {
            return this.isWayBackFree(start);
        }
        boolean isKnown = this.runUpEnd != this.from;
        if (isKnown && this.isLevel && start.way <= this.runUpWay) {
            return true;
        }
        boolean isForgotten = start.way < this.runUpWay || this.runUpTests > KEPT_TESTS;
        if (isKnown && isForgotten && !this.isLevel) {
            this.forgetRunUp();
        }
        if (this.runUpEnd == this.from) {
            if (!this.isTurnFree()) {
                this.forgetRunUp();
                return false;
            }
            this.runUpEnd = this.turnTested < this.turnTicks ? this.from : this.straightFrom;
        }
        if (this.testsLeft <= 0) {
            return true;
        }
        double way = start.way - this.runUpWay;
        double share = this.shareNow(way);
        Pose end = partOf(this.runUpEnd, start.end, share);
        if (!this.test(this.runUpEnd, end, way * share)) {
            if (!this.isLevel) {
                this.forgetRunUp();
            }
            return false;
        }
        this.runUpEnd = end;
        this.runUpWay = share == 1 ? start.way : this.runUpWay + way * share;
        return true;
    }

    /** Returns which share of a straight way the tests left in this tick can test. */
    private double shareNow(double way) {
        return Math.min(1, this.testsLeft * this.partBlocks() / way);
    }

    /** Returns how much of a straight way counts as one test, in blocks. */
    private double partBlocks() {
        return Math.max(this.body.interval(), 0.1);
    }

    private static Pose partOf(Pose from, Pose to, double share) {
        if (share == 1) {
            return to;
        }
        double x = from.x() + share * (to.x() - from.x());
        double z = from.z() + share * (to.z() - from.z());
        return new Pose(x, z, to.yaw(), to.speed(), to.bend());
    }

    private boolean isWayBackFree(Start start) {
        boolean isFarther = start.way < this.freeBack;
        if (!isFarther && this.isLevel) {
            return true;
        }
        if (!isFarther || this.freeBack == 0 || this.backTests > KEPT_TESTS) {
            this.backTests = 0;
            this.freeBack = 0;
            this.backEnd = this.from;
        }
        double way = this.freeBack - start.way;
        double share = this.shareNow(way);
        Pose end = partOf(this.backEnd, start.end, share);
        if (!this.test(this.backEnd, end, way * share)) {
            return false;
        }
        this.freeBack = share == 1 ? start.way : this.freeBack - way * share;
        this.backEnd = end;
        return true;
    }

    /**
     * Closes a way back and all farther ones. In a tight place the last half block before a wall
     * decides whether the body can turn: the nearest closed starts move to the end of the free way.
     *
     * @return false when the tests of this tick are used up before that end is found
     */
    private boolean isWayBackClosed() {
        while (this.freeBack - this.closedBack > BACK_END_BLOCKS) {
            if (this.testsLeft <= 0) {
                return false;
            }
            double most = this.testsLeft * this.partBlocks();
            double way = Math.min((this.freeBack - this.closedBack) / 2, most);
            Pose end = this.straightAhead(this.freeBack - way);
            if (this.test(this.backEnd, end, way)) {
                this.freeBack -= way;
                this.backEnd = end;
            } else {
                this.closedBack = this.freeBack - way;
            }
        }
        double nearer = 0;
        double farther = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < this.startCount; i++) {
            double each = this.starts.get(i).way;
            nearer = each >= this.freeBack ? Math.min(nearer, each) : nearer;
            farther = each < this.freeBack ? Math.max(farther, each) : farther;
        }
        for (int i = 0; i < this.startCount && nearer - this.freeBack > BACK_END_BLOCKS; i++) {
            Start start = this.starts.get(i);
            if (start.way == farther) {
                start.way = this.freeBack;
                start.end = null;
                start.isSure = false;
                this.sumUp(start);
            }
        }
        return true;
    }

    /** Returns the pose of the body so many blocks straight ahead, or behind it below 0. */
    private Pose straightAhead(double way) {
        Pose line = this.straightFrom;
        double x = line.x() - way * Math.sin(line.yaw());
        double z = line.z() + way * Math.cos(line.yaw());
        return new Pose(x, z, line.yaw(), 0, 0);
    }

    /** Tests the rest of the turn in which the body is, as far as the tests of this tick go. */
    private boolean isTurnFree() {
        Pose pose = this.turnEnd;
        double way = 0;
        for (int i = this.turnTested + 1; i <= this.turnTicks && this.testsLeft > 0; i++) {
            if (i == this.turnTicks) {
                pose = this.straightFrom;
            } else {
                pose =
                        i <= this.keptTicks
                                ? CurveStep.along(this.kept, pose, this.walk.limits)
                                : this.easedOut(pose);
            }
            way += Math.abs(pose.speed());
            if (i == this.turnTicks || way + Math.abs(pose.speed()) > this.body.interval()) {
                if (!this.test(this.turnEnd, pose, 0)) {
                    return false;
                }
                this.turnEnd = pose;
                this.turnTested = i;
                way = 0;
            }
        }
        return true;
    }

    private void forgetRunUp() {
        this.runUpEnd = this.from;
        this.runUpWay = 0;
        this.runUpTests = 0;
        this.turnEnd = this.from;
        this.turnTested = 0;
    }

    /**
     * Refuses the place of a start, and each other place to which the body would go through the
     * step that was not free: as long as curves turn, they are the same, and behind the same turn
     * they go along one line.
     */
    private void refuse(Start start, Pose step) {
        this.noteSpot(step);
        this.note(start, Reason.NOT_FREE, step.x(), step.z());
        boolean isSummed = this.sum(start, start.aim);
        double side = Math.signum(this.sums.turn());
        double circle = this.walk.circle(start.pace);
        double radius = this.walk.limits.radius();
        double easeTurn = CurveSums.easeWay(circle, radius) / (2 * circle);
        double turned = side * (step.yaw() - start.end.yaw());
        boolean isInTurn =
                isSummed
                        && start.kind != Kind.STRAIGHT_ON
                        && start.kind != Kind.ONTO_PATH
                        && turned < side * this.sums.turn() - easeTurn;
        // A body that turns already is a little ahead of the sums.
        double slack = SUM_ERROR + start.end.bend() * easeTurn * radius;
        double turn = this.sums.turn();
        double way = this.sums.straightWay();
        for (int i = 0; start.kind != Kind.ONTO_PATH && i < this.aimCount; i++) {
            if (Double.isNaN(this.places.lineYaw(this.aims[i])) && this.sum(start, i)) {
                boolean isSame =
                        isInTurn
                                ? side * this.sums.turn() - easeTurn - Math.abs(slack) >= turned
                                : Math.abs(this.sums.turn() - turn) <= SAME_TURN
                                        && this.sums.straightWay() >= way;
                start.gone |= isSame ? 1L << i : 0;
            }
        }
        start.gone |= 1L << start.aim;
        start.isSure = false;
        if (start.way >= 0) {
            this.letWaysNearItWait(start, isInTurn);
        } else if (isInTurn) {
            this.refuseSameBend(start, turned + easeTurn + Math.abs(slack), side);
        }
        if (start.kind == Kind.STRAIGHT_ON) {
            this.isStraightClosed = true;
            start.wait += this.isStanding() && !this.hasRunUps ? SECOND_CHOICE_TICKS / 16 : 0;
        }
    }

    /**
     * Refuses the curves of the other kinds that begin at the end of the same way back, turn to the
     * same side and are still in that turn where the refused one met a block.
     *
     * @param least the least turn of such a curve, in radians
     */
    private void refuseSameBend(Start refused, double least, double side) {
        for (int i = 0; i < this.startCount; i++) {
            Start start = this.starts.get(i);
            if (start == refused
                    || start.way != refused.way
                    || start.pace != refused.pace
                    || start.kind == Kind.ONTO_PATH) {
                continue;
            }
            for (int j = 0; j < this.aimCount; j++) {
                boolean isLine = !Double.isNaN(this.places.lineYaw(this.aims[j]));
                if (!isLine && this.sum(start, j) && side * this.sums.turn() >= least) {
                    start.gone |= 1L << j;
                    start.isSure &= start.aim != j;
                }
            }
        }
    }

    private void noteSpot(Pose step) {
        if (this.isAtASpot(step, this.body.interval())) {
            return;
        }
        this.spotsX[this.nextSpot] = step.x();
        this.spotsZ[this.nextSpot] = step.z();
        this.nextSpot = (this.nextSpot + 1) % SPOTS;
    }

    /**
     * The ways near a refused one mostly meet the same block: they wait behind others that are a
     * little later. So a look soon comes to ways of another kind, and leaves none out.
     */
    private void letWaysNearItWait(Start refused, boolean isInTurn) {
        double radius = this.walk.limits.radius();
        double wait = WAIT_BLOCKS / this.walk.paceOnCircle();
        double near = NEAR_RADII * radius;
        for (int i = 0; i < this.startCount; i++) {
            Start start = this.starts.get(i);
            double share = 1 - Math.abs(start.way - refused.way) / near;
            if (share > 0) {
                start.wait += wait * share;
            }
        }
        for (int i = 0; !isInTurn && i < this.aimCount; i++) {
            double share = 1 - Math.abs(i - refused.aim) / (double) NEAR_PLACES;
            this.waits[refused.kind.ordinal()][i] += Math.max(0, PLACE_WAIT_SHARE * wait * share);
        }
    }

    /** Plays the run-up of a start and the curve to its place, so that it surely arrives. */
    private void workOut(Start start) {
        boolean isFirst = this.testsLeft == this.testsPerTick;
        if (start.end == null && !this.playRunUp(start)) {
            start.never = -1;
            return;
        }
        int place = this.aims[start.aim];
        boolean isGoal = place == this.places.count() - 1;
        Curve curve =
                switch (start.kind) {
                    case TO_PLACE ->
                            isGoal && this.sum(start, start.aim) && this.isBesideGoal
                                    ? this.besideTheGoal(start)
                                    : this.curveTo(
                                            start.end, place, start.pace, isGoal ? 0 : start.pace);
                    case OUTSIDE -> this.pastTheOuterSide(start);
                    case LONG_WAY -> this.longWayTo(start.end, place, isGoal ? 0 : start.pace);
                    case STRAIGHT_ON -> this.straightOn(start);
                    case ONTO_PATH -> this.ontoPath(start);
                };
        if (isGoal) {
            curve = this.stopBeforeTheGoal(curve, start.pace);
        }
        start.curve = curve;
        boolean isKnown = this.sum(start, start.aim);
        double way = isKnown ? this.sums.turnWay() + this.sums.straightWay() : this.farthest(start);
        // Behind a run-up its exact ticks do not count, and the test shows whether it arrives. The
        // sums do not know a line, so there its play does.
        boolean isTested = isKnown && start.way != 0 && Double.isNaN(curve.lineYaw());
        start.mostTurn =
                isTested ? Math.abs(this.sums.turn()) + PAST_TURN : Double.POSITIVE_INFINITY;
        this.follower.follow(start, way, isFirst, !isTested);
        int ticks = this.play(curve, start.pace, this.follower);
        if (ticks < Integer.MAX_VALUE) {
            this.follower.end();
        }
        if (this.follower.isLeft) {
            return;
        }
        if (ticks == Integer.MAX_VALUE) {
            start.never |= 1L << start.aim;
            this.note(start, Reason.NO_CURVE, this.places.x(place), this.places.z(place));
            return;
        }
        if (!isGoal && this.endsAtFailedCorner(start, curve)) {
            start.never |= 1L << start.aim;
            return;
        }
        start.isSure = true;
        if (start.kind == Kind.LONG_WAY && !Double.isNaN(this.places.lineYaw(place))) {
            // The last place of the look: nothing is left behind it.
            start.ticks[start.aim] = (float) (start.runUpTicks + ticks);
        } else if (start.way == 0) {
            this.sum(start, start.aim);
            start.ticks[start.aim] =
                    (float)
                            (ticks
                                    - (isGoal ? this.brakeTicks(start.pace) : 0)
                                    + this.lastChoiceTicks(start, start.aim)
                                    + this.restTicks(start.aim, this.endYaw(start, start.aim)));
        }
    }

    /** Returns more blocks than a curve onto a line needs: a whole circle, and the way there. */
    private double farthest(Start start) {
        double x = this.places.x(this.aims[start.aim]) - start.end.x();
        double z = this.places.z(this.aims[start.aim]) - start.end.z();
        return FULL_CIRCLE * this.walk.circle(start.pace) + Mth.length(x, z);
    }

    private Curve pastTheOuterSide(Start start) {
        double x = this.places.x(this.aims[start.aim]) + this.outsideX[start.aim];
        double z = this.places.z(this.aims[start.aim]) + this.outsideZ[start.aim];
        int side = turnTo(start.end, x, z) < 0 ? -1 : 1;
        double pace = start.pace;
        return new Curve(start.end, x, z, Double.NaN, pace, pace, side, this.walk.isSprint);
    }

    /** Returns the curve to beside the goal that the sums found. */
    private Curve besideTheGoal(Start start) {
        Pose line = start.way == 0 ? this.from : this.straightFrom;
        double ahead = start.way + this.goalAhead;
        double x = xOf(line, ahead, this.goalRight);
        double z = zOf(line, ahead, this.goalRight);
        int side = this.goalRight < 0 ? -1 : 1;
        return new Curve(start.end, x, z, Double.NaN, start.pace, 0, side, this.walk.isSprint);
    }

    /** Returns the x of a place so far ahead of one of these poses and to its right, in blocks. */
    private double xOf(Pose pose, double ahead, double right) {
        return pose.x() - ahead * this.sin(pose) - right * this.cos(pose);
    }

    private double zOf(Pose pose, double ahead, double right) {
        return pose.z() + ahead * this.cos(pose) - right * this.sin(pose);
    }

    /** Returns the straight way to where the body passes the place of a start. */
    private Curve straightOn(Start start) {
        Pose line = this.straightFrom;
        double way = this.ahead(line, this.aims[start.aim]);
        double x = line.x() - way * Math.sin(line.yaw());
        double z = line.z() + way * Math.cos(line.yaw());
        double pace = start.pace;
        double arriveSpeed = this.aims[start.aim] == this.places.count() - 1 ? 0 : pace;
        return new Curve(start.end, x, z, Double.NaN, pace, arriveSpeed, 1, this.walk.isSprint);
    }

    /** Returns the curve onto the line of the path at the place of a start. */
    private Curve ontoPath(Start start) {
        double x = this.lineX(start, start.aim);
        double z = this.lineZ(start, start.aim);
        double line = this.lineYaws[start.aim];
        double pace = start.pace;
        Curve curve = new Curve(start.end, x, z, line, pace, pace, 1, this.walk.isSprint);
        return CurveStep.onItsSide(curve, this.walk.limits);
    }

    /**
     * Plays the run-up of a start to its end. A body that stopped in a turn still has its bend: it
     * swings off a short way, and would come back to its end only by a circle.
     */
    private boolean playRunUp(Start start) {
        if (start.way == 0) {
            start.end = this.from;
            return true;
        }
        Pose line = this.straightFrom;
        double x = line.x() - start.way * Math.sin(line.yaw());
        double z = line.z() + start.way * Math.cos(line.yaw());
        boolean isBack = start.way < 0;
        Curve runUp =
                new Curve(
                        this.from,
                        x,
                        z,
                        Double.NaN,
                        isBack ? -this.backPace : Math.max(this.walk.speed, start.pace),
                        isBack ? 0 : start.pace,
                        this.kept == null ? 1 : this.kept.side(),
                        this.walk.isSprint);
        if (!this.body.mayAimAt(x, z)) {
            return false;
        }
        this.follower.follow(null, 0, false, true);
        int ticks = this.play(runUp, start.pace, this.follower);
        if (ticks == Integer.MAX_VALUE) {
            return false;
        }
        Pose end = ticks == 0 ? this.from : this.follower.pose();
        if (Math.abs(end.yaw() - this.from.yaw()) > MOST_TURN) {
            return false;
        }
        start.runUp = runUp;
        start.end = end;
        return true;
    }

    /**
     * Lets the curve to the goal end at the stop distance before it, on the straight way to it,
     * with the speed of the goal along that way.
     */
    private Curve stopBeforeTheGoal(Curve curve, double pace) {
        double stop = this.places.stopDistance();
        double goalX = this.places.goalSpeedX();
        double goalZ = this.places.goalSpeedZ();
        if (!Double.isNaN(curve.lineYaw())
                || (stop == 0 && goalX == 0 && goalZ == 0)
                || this.play(curve, pace, null) == Integer.MAX_VALUE) {
            return curve;
        }
        Pose turned = this.afterItsTurn(curve);
        double toX = curve.placeX() - turned.x();
        double toZ = curve.placeZ() - turned.z();
        double way = Mth.length(toX, toZ);
        if (way == 0) {
            return curve;
        }
        double back = Math.min(stop, way) / way;
        double goalSpeed = (goalX * toX + goalZ * toZ) / way;
        return new Curve(
                curve.from(),
                curve.placeX() - back * toX,
                curve.placeZ() - back * toZ,
                curve.lineYaw(),
                curve.wantedSpeed(),
                Math.clamp(goalSpeed, 0, pace),
                curve.side(),
                curve.isSprint());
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

    /** Returns a curve to a place, or onto the line of a pass point. It is not played yet. */
    private Curve curveTo(Pose start, int place, double pace, double arriveSpeed) {
        double x = this.places.x(place);
        double z = this.places.z(place);
        double line = this.places.lineYaw(place);
        boolean isSprint = this.walk.isSprint;
        if (Double.isNaN(line)) {
            int side = turnTo(start, x, z) < 0 ? -1 : 1;
            return new Curve(start, x, z, line, pace, arriveSpeed, side, isSprint);
        }
        Curve curve = new Curve(start, x, z, line, pace, arriveSpeed, 1, isSprint);
        return CurveStep.onItsSide(curve, this.walk.limits);
    }

    /**
     * Returns the curve to a place that begins with a turn away from it; to a pass point the one
     * onto its line. It is not played yet.
     */
    private Curve longWayTo(Pose start, int place, double arriveSpeed) {
        double x = this.places.x(place);
        double z = this.places.z(place);
        double line = this.places.lineYaw(place);
        double pace = this.walk.paceOnCircle();
        boolean isSprint = this.walk.isSprint;
        if (!Double.isNaN(line)) {
            return CurveStep.longWayOnto(start, x, z, line, pace, this.walk.limits, isSprint);
        }
        int side = turnTo(start, x, z) < 0 ? 1 : -1;
        return new Curve(start, x, z, line, pace, arriveSpeed, side, isSprint);
    }

    /** Returns the ticks of a curve, {@link Integer#MAX_VALUE} for one with no end. */
    private int play(Curve curve, double pace, @Nullable Follower steps) {
        int ticks = CurveStep.arrivalTicks(curve, this.walk.limits, steps);
        // A curve that fails was played for about a whole circle.
        int played =
                ticks < Integer.MAX_VALUE
                        ? ticks
                        : (int) (FULL_CIRCLE * this.walk.circle(pace) / pace);
        this.playsLeft -=
                Double.isNaN(curve.lineYaw()) ? Math.ceilDiv(played, STEPS_AS_ONE) : played;
        if (this.record != null) {
            this.record.countPlay(played);
        }
        return ticks;
    }

    // The sums.

    /**
     * Sums up the curve from a start to a place.
     *
     * @return false when no curve leads there
     */
    private boolean sum(Start start, int aim) {
        this.isBesideGoal = false;
        if (start.kind == Kind.ONTO_PATH && !this.canLineUp(start, aim)) {
            return false;
        }
        double radius = this.walk.limits.radius();
        if (start.kind == Kind.STRAIGHT_ON) {
            double ahead = this.ahead(this.straightFrom, this.aims[aim]);
            double beside = Math.abs(this.right(this.straightFrom, this.aims[aim]));
            boolean isGoal = this.aims[aim] == this.places.count() - 1;
            double most = isGoal ? this.places.besideGoal() : BESIDE_RADII * radius;
            // Behind a run-up it leads to the goal only: the run-ups pass the other places.
            // A place that lies more beside the body than ahead of it is none that it passes.
            boolean isPassed =
                    ahead > start.way + TINY
                            && beside <= most
                            && (isGoal
                                    ? this.isNearGoal(this.straightFrom, ahead, 0)
                                    : (start.way == 0
                                            && ahead >= beside
                                            && !Double.isNaN(this.yawsOn[aim])));
            return isPassed && this.sums.curveTo(ahead - start.way, 0, radius, 0);
        }
        Pose line = start.way == 0 ? this.from : this.straightFrom;
        double circle = this.walk.circle(start.pace);
        if (start.kind == Kind.LONG_WAY) {
            return Double.isNaN(this.places.lineYaw(this.aims[aim]))
                    && this.sums.longWayTo(
                            this.ahead(line, this.aims[aim]) - start.way,
                            this.right(line, this.aims[aim]),
                            circle,
                            CurveSums.easeWay(circle, radius));
        }
        double ahead = this.ahead(line, this.aims[aim]) - start.way;
        double right = this.right(line, this.aims[aim]);
        double easeWay = CurveSums.easeWay(circle, radius);
        if (start.kind == Kind.OUTSIDE) {
            ahead += this.outsideZ[aim] * this.cos(line) - this.outsideX[aim] * this.sin(line);
            right -= this.outsideX[aim] * this.cos(line) + this.outsideZ[aim] * this.sin(line);
            return !Double.isNaN(ahead) && this.sums.curveTo(ahead, right, circle, easeWay);
        }
        return this.sums.curveTo(ahead, right, circle, easeWay)
                || (start.kind == Kind.TO_PLACE
                        && this.aims[aim] == this.places.count() - 1
                        && this.sumBesideTheGoal(line, start.way, ahead, right, circle, easeWay));
    }

    private boolean isNearGoal(Pose line, double ahead, double right) {
        return this.places.isNearGoal(xOf(line, ahead, right), zOf(line, ahead, right));
    }

    /**
     * Sums up the curve that goes round on the circle past a goal a little inside of it. The body
     * is there when the goal lies under its side, so it needs no loop and no way back for it.
     *
     * @param line the pose from which the run-up of the curve goes
     * @param way that run-up, in blocks
     */
    private boolean sumBesideTheGoal(
            Pose line, double way, double ahead, double right, double circle, double easeWay) {
        double inside = CurveSums.blocksInside(ahead, right, circle, easeWay);
        if (inside > this.places.besideGoal()
                || !Double.isNaN(this.places.lineYaw(this.places.count() - 1))) {
            return false;
        }
        double share = (circle + OUTSIDE_BLOCKS) / (circle - inside);
        double middle = easeWay / 2;
        this.goalAhead = middle + (ahead - middle) * share;
        this.goalRight = Math.signum(right) * (circle - (circle - Math.abs(right)) * share);
        if (!this.isNearGoal(line, way + this.goalAhead, this.goalRight)) {
            return false;
        }
        this.isBesideGoal = true;
        return this.sums.curveTo(this.goalAhead, this.goalRight, circle, easeWay);
    }

    /** Returns where the line of the path is at a place, or the one beside it for a start. */
    private double lineX(Start start, int aim) {
        return this.linesX[aim] + (start.aside == 0 ? 0 : start.aside * this.outsideX[aim]);
    }

    private double lineZ(Start start, int aim) {
        return this.linesZ[aim] + (start.aside == 0 ? 0 : start.aside * this.outsideZ[aim]);
    }

    /** Whether the path has a line at a place, and a start may have the room to come onto it. */
    private boolean canLineUp(Start start, int aim) {
        double line = this.lineYaws[aim];
        if (Double.isNaN(line)) {
            return false;
        }
        Pose from = start.way == 0 ? this.from : this.straightFrom;
        double x = this.lineX(start, aim) - from.x() + start.way * this.sin(from);
        double z = this.lineZ(start, aim) - from.z() - start.way * this.cos(from);
        double sin = Math.sin(line);
        double cos = Math.cos(line);
        return CurveSums.canLineUp(
                z * cos - x * sin,
                -x * cos - z * sin,
                from.yaw() - line,
                this.walk.circle(start.pace));
    }

    /**
     * Whether a way back ends right at a place, with the tail to it. At its goal the animal could
     * not do what it came for. At any other place its one way back would be lost for nothing.
     */
    private boolean isOnlyBackedOnto(Start start, int aim) {
        double ahead = this.ahead(this.from, this.aims[aim]) - start.way;
        double beside = this.right(this.from, this.aims[aim]);
        return Mth.length(ahead, beside) < LEAST_EXIT_BLOCKS;
    }

    /** Returns the ticks of the walk from a start over a place to the end of the look. */
    private double ticksOf(Start start, int aim) {
        Limits limits = this.walk.limits;
        double pace = start.pace;
        boolean isBack = start.way < 0 && this.ahead(this.from, this.aims[aim]) > 0;
        if (start.way < 0 && this.isOnlyBackedOnto(start, aim)) {
            return Double.POSITIVE_INFINITY;
        }
        if (isBack
                && this.places.isBeforeLedge(this.aims[aim])
                && Double.isNaN(this.places.lineYaw(this.aims[aim]))) {
            // It goes backward once: to climb out, and not to swim to the same bank again. For a
            // ledge behind it, or to line up with one, the way back gives the room to turn.
            return Double.POSITIVE_INFINITY;
        }
        if (!this.sum(start, aim)) {
            boolean isOntoPoint = start.kind == Kind.TO_PLACE || start.kind == Kind.LONG_WAY;
            if (!isOntoPoint || Double.isNaN(this.places.lineYaw(this.aims[aim]))) {
                return Double.POSITIVE_INFINITY;
            }
            // Through a pass point a curve can begin to the other side: only its play tells.
            Pose line = this.straightFrom;
            double way =
                    Mth.length(
                            this.ahead(line, this.aims[aim]) - start.way,
                            this.right(line, this.aims[aim]));
            double more = start.kind == Kind.LONG_WAY ? Math.PI * limits.radius() : 0;
            return start.runUpTicks + (way + more) / pace;
        }
        if (isBack && Math.abs(this.sums.turn()) <= SAME_TURN) {
            // It only comes back to where it stands.
            return Double.POSITIVE_INFINITY;
        }
        double ticks = start.runUpTicks + this.sums.turnWay() / pace;
        if (start.way < 0 && this.leadsBackPast(start, aim, isBack ? 0 : OPPOSITE_COS)) {
            if (this.aims[aim] < this.places.count() - 1) {
                return Double.POSITIVE_INFINITY;
            }
            // Only where no turn fits it goes backward all the way to its goal.
            ticks += SECOND_CHOICE_TICKS / 4;
        }
        if (start.way == 0) {
            double faster = Math.max(0, pace - this.from.speed());
            ticks +=
                    this.sums.straightWay() / pace
                            + faster * faster / (2 * limits.speedUp() * pace);
        } else {
            double most = this.walk.speed;
            ticks += CurveSums.straightTicks(this.sums.straightWay(), pace, most, most, limits);
        }
        return ticks
                + (start.way < 0 ? BACK_REST_BLOCKS * this.restBlocks[aim] / pace : 0)
                + this.lastChoiceTicks(start, aim)
                + this.restTicks(aim, this.endYaw(start, aim));
    }

    /**
     * Whether the way back leads past a place of the path that the curve behind it comes to from
     * the other side: the path goes on where the way back ended already.
     *
     * @param mostCos the cosine of the angle between that curve and the path from which on it does
     */
    private boolean leadsBackPast(Start start, int aim, double mostCos) {
        boolean isGoal = this.aims[aim] == this.places.count() - 1;
        double yawOn = isGoal ? this.goalYaw : this.yawsOn[aim];
        Pose line = this.straightFrom;
        double ahead = this.ahead(line, this.aims[aim]) - start.way;
        double right = this.right(line, this.aims[aim]);
        double turn = yawOn - line.yaw();
        return ahead * Math.cos(turn) + right * Math.sin(turn) < mostCos * Mth.length(ahead, right);
    }

    /**
     * Returns the ticks that a body loses while it brakes to a stand: a place on the way has none.
     */
    private double brakeTicks(double speed) {
        return speed / (2 * this.walk.limits.brake());
    }

    /**
     * Puts the curve that was summed up last behind all others when it is a needless loop, or
     * slower than the smallest circle needs: that turns no tighter.
     */
    private double lastChoiceTicks(Start start, int aim) {
        if (start.pace < this.walk.paceOnCircle()) {
            return SECOND_CHOICE_TICKS / 4;
        }
        if (start.kind == Kind.STRAIGHT_ON) {
            return this.aims[aim] == this.places.count() - 1 ? BESIDE_GOAL_TICKS : 0;
        }
        if (Math.abs(this.sums.turn()) <= MOST_TURN) {
            return this.isBesideGoal ? BESIDE_GOAL_TICKS : 0;
        }
        Pose line = this.straightFrom;
        double ahead = this.ahead(line, this.aims[aim]) - start.way;
        double way = Mth.length(ahead, this.right(line, this.aims[aim]));
        return way > 2 * this.walk.circle(start.pace) ? SECOND_CHOICE_TICKS / 2 : 0;
    }

    /** Returns the yaw at the end of the curve that was summed up last. */
    private double endYaw(Start start, int aim) {
        if (start.kind == Kind.ONTO_PATH) {
            return this.lineYaws[aim];
        }
        return (start.way == 0 ? this.from : this.straightFrom).yaw() + this.sums.turn();
    }

    /**
     * Returns the ticks that count for the rest of the path behind a place: at the pace of its
     * bends, and with a turn from the yaw in which the body comes there.
     */
    private double restTicks(int aim, double yaw) {
        double pace = this.walk.paceOnCircle();
        double yawOn = this.yawsOn[aim];
        double turn = Double.isNaN(yawOn) ? 0 : Math.abs(CurveStep.wrap(yawOn - yaw));
        boolean isBeforePassPoint =
                aim < this.aimCount - 1
                        && (this.places.isBeforeLedge(this.aims[aim])
                                || !Double.isNaN(
                                        this.places.lineYaw(this.aims[this.aimCount - 1])));
        return (REST_SHARE * this.restBlocks[aim] + turn * this.walk.limits.radius()) / pace
                + (isBeforePassPoint ? SECOND_CHOICE_TICKS : 0);
    }

    /**
     * Lets the look that began leave some places out.
     *
     * @param tried a bit for each of them, the first one for a place
     * @param base that place
     * @param withNearOnes whether to leave those out too that are so near that the body would have
     *     to stop there
     */
    void leaveOut(long tried, int base, boolean withNearOnes) {
        Limits limits = this.walk.limits;
        double near = limits.radius() + limits.brakingWay(this.walk.speed);
        for (int i = 0; i < this.aimCount; i++) {
            int bit = this.aims[i] - base;
            boolean isTried = bit >= 0 && bit < Long.SIZE && (tried & 1L << bit) != 0;
            double x = this.places.x(this.aims[i]) - this.from.x();
            double z = this.places.z(this.aims[i]) - this.from.z();
            if (isTried || (withNearOnes && Mth.length(x, z) < near)) {
                for (int j = 0; j < this.startCount; j++) {
                    this.starts.get(j).never |= 1L << i;
                }
            }
        }
    }

    /** Lets the look that began find no way that only goes past its places. */
    void leaveOutStraightOn() {
        for (int i = 0; i < this.startCount; i++) {
            Start start = this.starts.get(i);
            start.never |= start.kind == Kind.STRAIGHT_ON ? -1 : 0;
        }
    }

    /**
     * Lets the look that began find no way that ends where the body stood when no way led on, or on
     * the straight way to there.
     */
    void avoid(Pose corner) {
        this.failedCorner = corner;
    }

    private boolean endsAtFailedCorner(Start start, Curve curve) {
        // A way back that leads to where the body stands now is none.
        Pose corner = start.way < 0 && this.failedCorner == null ? this.from : this.failedCorner;
        if (corner == null) {
            return false;
        }
        double x = curve.placeX() - corner.x();
        double z = curve.placeZ() - corner.z();
        double past = z * Math.cos(corner.yaw()) - x * Math.sin(corner.yaw());
        double beside = x * Math.cos(corner.yaw()) + z * Math.sin(corner.yaw());
        if (past > FAILED_PAST || past < -FAILED_BEFORE || Math.abs(beside) > FAILED_PAST) {
            return false;
        }
        this.sum(start, start.aim);
        double turn = Math.IEEEremainder(this.endYaw(start, start.aim) - corner.yaw(), FULL_CIRCLE);
        return Math.abs(turn) <= FAILED_ANGLE;
    }

    /** Lets the look that began find no needless loop and no slower walk. */
    void noLastChoice() {
        this.latest = SECOND_CHOICE_TICKS / 8;
    }

    /**
     * Whether the look saw so far behind its first place that a way on from there would have shown:
     * to the end of the path, or over the room of a turn.
     */
    boolean hasSeenAWayOn() {
        return this.aims[this.aimCount - 1] == this.places.count() - 1
                || this.restBlocks[0] >= SIGHT_RADII * this.walk.limits.radius();
    }

    /**
     * Lets the look that began find only a way that is sooner than the kept one.
     *
     * @param ticks the ticks of the kept way to its place, from where the body is
     * @param place its place
     * @param yaw the yaw of the body there, in radians
     */
    void onlySoonerThan(double ticks, int place, double yaw) {
        for (int i = 0; i < this.aimCount; i++) {
            if (this.aims[i] == place) {
                boolean isGoal = place == this.places.count() - 1;
                double braking = isGoal ? this.brakeTicks(this.walk.speed) : 0;
                this.latest = ticks - braking + this.restTicks(i, yaw) - CHANGE_TICKS;
            }
        }
    }

    /** Returns how far a place is ahead of {@link #from} or {@link #straightFrom}, in blocks. */
    private double ahead(Pose pose, int place) {
        double x = this.places.x(place) - pose.x();
        double z = this.places.z(place) - pose.z();
        return z * this.cos(pose) - x * this.sin(pose);
    }

    private double right(Pose pose, int place) {
        double x = this.places.x(place) - pose.x();
        double z = this.places.z(place) - pose.z();
        return -x * this.cos(pose) - z * this.sin(pose);
    }

    /** Returns the sine of the yaw of one of these two poses. */
    private double sin(Pose pose) {
        return pose == this.from ? this.fromSin : this.straightSin;
    }

    private double cos(Pose pose) {
        return pose == this.from ? this.fromCos : this.straightCos;
    }

    /** Whether the first turn of a curve is behind a body: it goes straight on now. */
    static boolean hasTurned(Curve curve, Pose pose, Limits limits) {
        return CurveStep.firstTurnLeft(curve, pose, limits) <= STRAIGHT_ERROR;
    }

    /** Whether a body has only the straight end of its curve before it. */
    static boolean isStraight(Curve curve, Pose pose) {
        double line = curve.lineYaw();
        return Math.abs(turnTo(pose, curve.placeX(), curve.placeZ())) <= STRAIGHT_ERROR
                && (Double.isNaN(line)
                        || Math.abs(Math.IEEEremainder(line - pose.yaw(), FULL_CIRCLE))
                                <= STRAIGHT_ERROR);
    }

    static double distance(Curve curve, Pose pose) {
        return Mth.length(curve.placeX() - pose.x(), curve.placeZ() - pose.z());
    }

    /** Returns the turn from the heading of a body to a place, from -π to π. */
    private static double turnTo(Pose pose, double x, double z) {
        return CurveStep.wrap(Angles.atan2(pose.x() - x, z - pose.z()) - pose.yaw());
    }

    // The record.

    /**
     * Turns the record of the looks on or off. Off it costs nothing.
     *
     * @param isOn whether to record
     */
    void recordLooks(boolean isOn) {
        this.record = isOn ? new LookRecord(null) : null;
    }

    /** As {@link #recordLooks}, and a test hears why each way is refused. */
    void tellRefusals(Consumer<String> listener) {
        this.record = new LookRecord(listener);
    }

    /** Returns the record of the looks; null while it is off. */
    @Nullable
    LookRecord record() {
        return this.record;
    }

    private void note(Start start, Reason reason, double x, double z) {
        if (this.record != null) {
            this.record.add(
                    new Refusal(
                            this.aims[start.aim],
                            start.pace,
                            start.way,
                            this.margin,
                            reason,
                            x,
                            z));
        }
    }
}
