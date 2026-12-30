package net.dumbcode.projectnublar.entity.dinosaur;

import net.dumbcode.projectnublar.api.dinosaur.MassRules;

/**
 * The mix of the walk clip and the run clip of an animal: one point of the step for both clips, and
 * how much of each shows. The server counts the landings of the feet with it and the client draws
 * the legs with it, so the two cannot differ. Pure; no Minecraft class.
 *
 * <p>A point of the step is a count of step cycles that is never wrapped: 2.25 is a quarter through
 * the third cycle, and it falls while the animal walks backward.
 */
public final class GaitMix {
    /** The weight of the newest tick in the average of the speed: that of the gait before F2.2. */
    private static final double SMOOTHING = 0.3;

    /**
     * A walk ends when the body has stood for this many ticks (design, section 4). Until then a
     * position packet can come late.
     */
    private static final int LAST_TICKS = 3;

    /**
     * On a client a walk also ends after this many ticks of a stand (guess), when no word of its
     * end comes: the server sends nothing of an animal outside the simulation distance.
     */
    private static final int LAST_TICKS_WITH_NO_WORD = 20;

    /** A body that moves by less in a tick stands, in blocks: vanilla takes less for no motion. */
    private static final double LEAST_MOVE_BLOCKS = 0.003;

    /**
     * The legs step at most this many times as fast as the clips were made (guess for the young).
     */
    private static final double MAX_LEG_RATE = 2.0;

    /** A longer move in one tick is a teleport or a correction, in blocks (backlog, D411). */
    private static final double MAX_STEP_BLOCKS = 3.0;

    /** A drawn step goes onto the point of the server in this many ticks (guess). */
    private static final int CORRECTION_TICKS = 5;

    private static final double TICKS_PER_SECOND = 20.0;

    /** The parts of a cycle in a synced state: 16 bits, a tenth of a millimetre of way. */
    private static final int STATE_PARTS = 1 << 16;

    /**
     * Set in a synced state of an animal that goes on two legs now and else on four: above the
     * parts and the bit of {@link #isStepping}. {@link Phase} does not read it.
     */
    static final int ON_TWO_LEGS = 1 << 17;

    private GaitMix() {
        throw new AssertionError();
    }

    /**
     * The gait numbers of one animal. The speeds and the ways per cycle are those of its model,
     * times its render scale against the adult's. Make it anew when the animal grows, not per tick.
     *
     * @param walkClipSpeed the speed that the walk clip is made for, in blocks per second, above 0
     * @param runClipSpeed the speed that the run clip is made for, in blocks per second; infinite
     *     for a model with no run clip, whose share of it is then always 0
     * @param walkCycle the way of one cycle of the walk clip, in blocks, above 0
     * @param runCycle the way of one cycle of the run clip, in blocks, above 0
     * @param walkTicks the exact length of the walk clip, in ticks, above 0
     * @param runTicks the exact length of the run clip, in ticks, above 0
     * @param runShift the shift of the run clip, in cycles
     * @param legShifts the shift of each leg, in cycles, in the order left hind, right hind, left
     *     front, right front, as {@code WalkLegs.Leg} declares them; two for a biped. The table of
     *     the design has another order: left hind, left front, right hind, right front
     * @param startPhase the phase in which a walk from the default pose begins, 0 to 1
     * @param settleTicks the ticks from the end of a walk until the legs begin to go back to the
     *     default pose; 0 for an animal whose legs stay as they landed
     * @param returnTicks the ticks that the legs then need to get there
     */
    public record Numbers(
            double walkClipSpeed,
            double runClipSpeed,
            double walkCycle,
            double runCycle,
            double walkTicks,
            double runTicks,
            double runShift,
            double[] legShifts,
            double startPhase,
            int settleTicks,
            int returnTicks) {
        /** Copies the shifts, so that no later change of the array reaches the numbers. */
        public Numbers {
            legShifts = legShifts.clone();
        }

        /** Returns the way of one mixed cycle at a share of the run clip, in blocks. */
        private double cycleBlocks(double share) {
            return this.walkCycle + share * (this.runCycle - this.walkCycle);
        }

        /** Returns the length of one mixed cycle at a share of the run clip, in ticks. */
        private double cycleTicks(double share) {
            return this.walkTicks + share * (this.runTicks - this.walkTicks);
        }
    }

    /**
     * Returns where the walk clip is sampled.
     *
     * @param point the point of the step
     * @param share the share of the run clip, 0 to 1
     * @param legShift the shift of the bone's leg, in cycles; 0 for a bone of no leg
     * @return the phase of the clip, from 0 up to but not 1
     */
    public static double walkSample(double point, double share, double legShift) {
        return fraction(point + share * legShift);
    }

    /**
     * Returns where the run clip is sampled.
     *
     * @param point the point of the step
     * @param share the share of the run clip, 0 to 1
     * @param runShift the shift of the run clip, in cycles
     * @param legShift the shift of the bone's leg, in cycles; 0 for a bone of no leg
     * @return the phase of the clip, from 0 up to but not 1
     */
    public static double runSample(double point, double share, double runShift, double legShift) {
        return fraction(point - runShift - (1 - share) * legShift);
    }

    /**
     * Returns whether the animal walks by itself in the tick of a state.
     *
     * @param state a value of {@link Phase#state}
     */
    public static boolean isStepping(int state) {
        return (state & 1) != 0;
    }

    /**
     * Returns whether an animal that also walks on four legs goes on two in the tick of a state.
     *
     * @param state a value of {@code Dinosaur.STEP_STATE}
     */
    public static boolean isOnTwoLegs(int state) {
        return (state & ON_TWO_LEGS) != 0;
    }

    private static double fraction(double value) {
        double fraction = value - Math.floor(value);
        // A value just below a whole number rounds up to 1, which is the start of the next cycle.
        return fraction < 1 ? fraction : 0;
    }

    /**
     * The state of one animal: the point of the step, the share of the run clip, and whether the
     * animal walks. Call {@link #tick} or {@link #drift} once in each tick, never both. Not
     * thread-safe: it belongs to the thread of its game side.
     */
    public static final class Phase {
        private double point;
        private double pointBefore;
        private double share;
        private double shareBefore;

        /** Whether the legs show the mix; else the animal stands. */
        private boolean isWalking;

        /** For how many ticks the body has not moved. */
        private int stillTicks;

        /** On a client: whether the server says that the animal walks ({@link #take}). */
        private boolean serverSteps;

        /** The average of the speed in the ticks with a move, in blocks per second. */
        private double averageSpeed;

        /** Whether the last way was backward. A tick with no way keeps it. */
        private boolean isBackward;

        /** Whether the legs stand as the last walk left them, and not in the default pose. */
        private boolean keepsPoint;

        /** The ticks since the walk ended. */
        private int standingTicks;

        /** The correction that is left ({@link #take}): so much per tick, for so many ticks. */
        private double correctionPerTick;

        private int correctionTicks;

        /** Whether the animal has taken a step of its own since the last push: landings count. */
        private boolean countsLandings;

        /** Where the point was when the landings of the last tick began. */
        private double landingsFrom;

        private double[] legShifts;

        /**
         * One tick in which the animal walks by itself or stands.
         *
         * @param signedBlocks the controlled level way of the tick, in blocks: above 0 forward,
         *     below 0 backward, 0 for a stand, a jump, a fall and a teleport
         * @param speed the level speed of the body in the tick, in blocks per second, 0 or more;
         *     more than 3 blocks in the tick are a teleport, which leaves the step as it is
         * @param numbers the gait numbers of the animal
         */
        public void tick(double signedBlocks, double speed, Numbers numbers) {
            if (advance(signedBlocks, speed, numbers) != 0) {
                this.countsLandings = true;
            }
        }

        /**
         * One tick in which something else moves the animal, a push for example. Its legs step
         * forward by that way, whatever its direction. No foot counts as landed until the animal
         * takes a step of its own again.
         *
         * @param blocks the level way of the tick, in blocks
         * @param numbers the gait numbers of the animal
         */
        public void drift(double blocks, Numbers numbers) {
            double way = Math.abs(blocks);
            advance(way, way * TICKS_PER_SECOND, numbers);
            this.countsLandings = false;
        }

        /** Returns the way that the legs stepped, in blocks: 0 for a teleport. */
        private double advance(double signedBlocks, double speed, Numbers numbers) {
            // A move to the side has hardly any way along the body, so the speed counts too.
            double moved = Math.max(Math.abs(signedBlocks), speed / TICKS_PER_SECOND);
            boolean isTeleport = moved > MAX_STEP_BLOCKS;
            double way = isTeleport ? 0 : signedBlocks;
            this.legShifts = numbers.legShifts;
            if (way != 0) {
                this.isBackward = way < 0;
            }

            boolean walked = this.isWalking;
            followWalk(isTeleport ? 0 : moved, speed);
            if (this.isWalking) {
                leaveStand(numbers);
            } else {
                countStand(numbers);
            }
            moveShare(way, numbers);
            if (!walked) {
                // The legs blend from the stand into the new share: no foot lands by it.
                this.shareBefore = this.share;
            }
            movePoint(way, numbers);
            return way;
        }

        /**
         * A walk begins in the first tick in which the body moves, however slowly. A client waits
         * for the server to end it: with late packets the body stands there on its way. Such a tick
         * does not slow the average down either.
         */
        private void followWalk(double moved, double speed) {
            if (moved >= LEAST_MOVE_BLOCKS) {
                this.averageSpeed += SMOOTHING * (speed - this.averageSpeed);
                this.isWalking = true;
                this.stillTicks = 0;
                return;
            }
            this.stillTicks++;
            if (this.stillTicks >= (this.serverSteps ? LAST_TICKS_WITH_NO_WORD : LAST_TICKS)) {
                this.averageSpeed = 0;
                this.isWalking = false;
            }
        }

        /**
         * Counts a tick of a stand. From half of the way back on, the legs do not keep the point.
         */
        private void countStand(Numbers numbers) {
            this.standingTicks++;
            double halfBack = numbers.settleTicks + numbers.returnTicks / 2.0;
            if (numbers.settleTicks > 0 && this.standingTicks >= halfBack) {
                this.keepsPoint = false;
            }
        }

        /** The animal walks: from the kept point, else from the start phase. */
        private void leaveStand(Numbers numbers) {
            if (!this.keepsPoint) {
                this.point = numbers.startPhase;
                this.keepsPoint = true;
            }
            this.standingTicks = 0;
        }

        /**
         * The share follows the smoothed speed. In a tick with no way it stays, as the point does:
         * the pose of a standing body does not change from the run to the walk.
         */
        private void moveShare(double way, Numbers numbers) {
            this.shareBefore = this.share;
            if (way == 0 || this.stillTicks > 0) {
                return;
            }
            this.share =
                    this.isBackward
                            ? 0
                            : MassRules.runClipShare(
                                    this.averageSpeed, numbers.walkClipSpeed, numbers.runClipSpeed);
        }

        private void movePoint(double way, Numbers numbers) {
            this.pointBefore = this.point;
            // The correction is no step of the animal: the landings begin behind it.
            this.landingsFrom = this.point + nextCorrection();
            double most = MAX_LEG_RATE / numbers.cycleTicks(this.share);
            double cycles = way / numbers.cycleBlocks(this.share);
            this.point = this.landingsFrom + Math.clamp(cycles, -most, most);
        }

        private double nextCorrection() {
            if (this.correctionTicks == 0) {
                return 0;
            }
            this.correctionTicks--;
            return this.correctionPerTick;
        }

        /**
         * Returns the point of the step on a frame, not wrapped. It runs evenly through the tick.
         *
         * @param partialTick the part of the tick that is over, 0 to 1
         */
        public double pointAt(float partialTick) {
            return this.pointBefore + (this.point - this.pointBefore) * partialTick;
        }

        /**
         * Returns the share of the run clip on a frame, 0 to 1. It runs evenly through the tick.
         *
         * @param partialTick the part of the tick that is over, 0 to 1
         */
        public double shareAt(float partialTick) {
            return this.shareBefore + (this.share - this.shareBefore) * partialTick;
        }

        /**
         * Returns whether the animal walks: from the first tick in which its body moves until it
         * has stood for 3 ticks, or for 20 on a client that still waits for the word of the server.
         * The settling time of its legs counts from that end.
         */
        public boolean isWalking() {
            return this.isWalking;
        }

        /**
         * Returns whether a move of the body is a step of its own on a client: while the server
         * says so, and on the last way of such a walk, which the client draws a little later.
         */
        public boolean stepsItself() {
            return this.serverSteps || this.isWalking && this.countsLandings;
        }

        /**
         * Returns whether the last way of the body was a step back of its own. A client still draws
         * the rest of such a way when the server has ended it.
         */
        public boolean stepsBack() {
            return this.isWalking && this.countsLandings && this.isBackward;
        }

        /**
         * Something else moves the legs of the animal: a rest, a drink or a swim. They do not stand
         * in the last step any more, so the next walk begins at the start phase. A walk that goes
         * on below it keeps its point.
         */
        public void dropPoint() {
            if (!this.isWalking && !this.serverSteps) {
                this.keepsPoint = false;
            }
        }

        /**
         * The legs show the point while the animal stands, as in the low pose. When they keep none,
         * they stand at the start phase, where the next walk begins.
         */
        public void standAtStart(Numbers numbers) {
            if (!this.isWalking && !this.keepsPoint) {
                this.point = numbers.startPhase;
                this.pointBefore = this.point;
                this.landingsFrom = this.point;
            }
        }

        /**
         * Returns how often a foot landed in the last tick, forward or backward. Only a controlled
         * way and a change of the share count.
         *
         * @param leg the place of the leg in {@link Numbers#legShifts}; a leg behind their end has
         *     the shift 0, as the clips show it
         * @param landsAt the phase of the walk clip in which its foot lands, 0 to 1
         */
        public int landings(int leg, double landsAt) {
            if (!this.countsLandings) {
                return 0;
            }
            double shift = leg < this.legShifts.length ? this.legShifts[leg] : 0;
            double from = this.landingsFrom + this.shareBefore * shift - landsAt;
            double to = this.point + this.share * shift - landsAt;
            // Whole numbers between the two, without the start and with the end.
            return (int)
                    (to >= from
                            ? Math.floor(to) - Math.floor(from)
                            : Math.ceil(from) - Math.ceil(to));
        }

        /**
         * Returns the point of the step within its cycle and whether the animal walks by itself, as
         * one value to sync. {@link GaitMix#isStepping} reads the second.
         */
        public int state() {
            int part = (int) (fraction(this.point) * STATE_PARTS);
            return part << 1 | (this.isWalking && this.countsLandings ? 1 : 0);
        }

        /**
         * Takes the state from the server: moves the point onto its point, the short way round the
         * cycle, at once while the animal stands, else over the next 5 ticks. No foot lands by it.
         * When the state says that the animal steps, its walk begins at that point with the first
         * move of the body, and it goes on until another state comes. A state that ends a walk does
         * not move the point: the feet would slide below a body that stands.
         *
         * @param state the value of {@link #state} on the server
         * @param wayLeft how far the legs will still step until the drawn body is where the server
         *     had it in that state, in blocks: above 0 forward, below 0 backward
         * @param numbers the gait numbers of the animal
         */
        public void take(int state, double wayLeft, Numbers numbers) {
            double pointThere = this.point + wayLeft / numbers.cycleBlocks(this.share);
            int part = state >> 1 & STATE_PARTS - 1;
            double way = (double) part / STATE_PARTS - fraction(pointThere);
            way -= Math.rint(way);
            if (!this.isWalking) {
                this.point += way;
                this.pointBefore = this.point;
                this.landingsFrom = this.point;
                this.correctionTicks = 0;
            } else if (GaitMix.isStepping(state)) {
                this.correctionPerTick = way / CORRECTION_TICKS;
                this.correctionTicks = CORRECTION_TICKS;
            }
            this.serverSteps = GaitMix.isStepping(state);
            if (this.serverSteps) {
                this.keepsPoint = true;
                this.standingTicks = 0;
            }
        }
    }
}
