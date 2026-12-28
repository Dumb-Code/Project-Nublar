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

    /** The mix shows from this share of the walk clip's speed on (design, section 4). */
    private static final double SHOWN_FROM = 0.12;

    /** The part of the rest that a fade goes in a tick: a time constant of 3 ticks (design). */
    private static final double FADE_PER_TICK = 1 - Math.exp(-1.0 / 3);

    /** A fade ends when this much of it is left: a weight that nobody sees (guess). */
    private static final double NEGLIGIBLE_WEIGHT = 0.01;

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
     * Returns whether the animal took a step of its own in the tick of a state.
     *
     * @param state a value of {@link Phase#state}
     */
    public static boolean isStepping(int state) {
        return (state & 1) != 0;
    }

    private static double fraction(double value) {
        double fraction = value - Math.floor(value);
        // A value just below a whole number rounds up to 1, which is the start of the next cycle.
        return fraction < 1 ? fraction : 0;
    }

    /**
     * The state of one animal: the point of the step, the share of the run clip, and how much of
     * the mix shows. Call {@link #tick} or {@link #drift} once in each tick, never both. Not
     * thread-safe: it belongs to the thread of its game side.
     */
    public static final class Phase {
        private double point;
        private double pointBefore;
        private double share;
        private double shareBefore;
        private double shown;

        /** The average of the speed, in blocks per second. */
        private double averageSpeed;

        /** Whether the last way was backward. A tick with no way keeps it. */
        private boolean isBackward;

        /** Whether the last tick had a controlled way. */
        private boolean isStepping;

        /** Whether the legs stand as the last walk left them, and not in the default pose. */
        private boolean keepsPoint;

        /** The ticks since {@link #shown} reached 0. */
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
            advance(signedBlocks, speed, numbers);
            if (this.isStepping) {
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
            this.isStepping = false;
            this.countsLandings = false;
        }

        private void advance(double signedBlocks, double speed, Numbers numbers) {
            // A move to the side has hardly any way along the body, so the speed counts too.
            double moved = Math.max(Math.abs(signedBlocks), speed / TICKS_PER_SECOND);
            boolean isTeleport = moved > MAX_STEP_BLOCKS;
            double way = isTeleport ? 0 : signedBlocks;
            this.legShifts = numbers.legShifts;
            this.isStepping = way != 0;
            if (way != 0) {
                this.isBackward = way < 0;
            }
            if (!isTeleport) {
                this.averageSpeed += SMOOTHING * (speed - this.averageSpeed);
            }

            countStand(numbers);
            fade(numbers);
            if (way != 0 || this.shown > 0) {
                leaveStand(numbers);
            }
            moveShare(numbers);
            movePoint(way, numbers);
        }

        /**
         * Counts a tick of a stand. From half of the way back on, the legs do not keep the point.
         */
        private void countStand(Numbers numbers) {
            if (this.shown > 0) {
                return;
            }
            this.standingTicks++;
            double halfBack = numbers.settleTicks + numbers.returnTicks / 2.0;
            if (numbers.settleTicks > 0 && this.standingTicks >= halfBack) {
                this.keepsPoint = false;
            }
        }

        /** The legs step or show the mix: from the kept point, else from the start phase. */
        private void leaveStand(Numbers numbers) {
            if (!this.keepsPoint) {
                this.point = numbers.startPhase;
                this.keepsPoint = true;
            }
            this.standingTicks = 0;
        }

        private void fade(Numbers numbers) {
            double aim = this.averageSpeed >= SHOWN_FROM * numbers.walkClipSpeed ? 1 : 0;
            this.shown += FADE_PER_TICK * (aim - this.shown);
            if (Math.abs(aim - this.shown) < NEGLIGIBLE_WEIGHT) {
                this.shown = aim;
            }
        }

        private void moveShare(Numbers numbers) {
            this.shareBefore = this.share;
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

        /** Returns how much of the mix shows: exactly 0 for the idle pose, 1 for the mix alone. */
        public double shown() {
            return this.shown;
        }

        /**
         * Returns how often a foot landed in the last tick, forward or backward. Only a controlled
         * way and a change of the share count.
         *
         * @param leg the place of the leg in {@link Numbers#legShifts}
         * @param landsAt the phase of the walk clip in which its foot lands, 0 to 1
         */
        public int landings(int leg, double landsAt) {
            if (!this.countsLandings) {
                return 0;
            }
            double shift = this.legShifts[leg];
            double from = this.landingsFrom + this.shareBefore * shift - landsAt;
            double to = this.point + this.share * shift - landsAt;
            // Whole numbers between the two, without the start and with the end.
            return (int)
                    (to >= from
                            ? Math.floor(to) - Math.floor(from)
                            : Math.ceil(from) - Math.ceil(to));
        }

        /**
         * Returns the point of the step within its cycle and whether the animal took a step of its
         * own in the last tick, as one value to sync. {@link GaitMix#isStepping} reads the second.
         */
        public int state() {
            int part = (int) (fraction(this.point) * STATE_PARTS);
            return part << 1 | (this.isStepping ? 1 : 0);
        }

        /**
         * Moves the point onto that of a state from the server, the short way round the cycle: at
         * once while the idle shows, else over the next 5 ticks. No foot lands by it. When the
         * state says that the animal steps, its walk has begun at that point.
         *
         * @param state the value of {@link #state} on the server
         */
        public void take(int state) {
            double way = (double) (state >> 1) / STATE_PARTS - fraction(this.point);
            way -= Math.rint(way);
            if (this.shown == 0) {
                this.point += way;
                this.pointBefore = this.point;
                this.landingsFrom = this.point;
                this.correctionTicks = 0;
            } else {
                this.correctionPerTick = way / CORRECTION_TICKS;
                this.correctionTicks = CORRECTION_TICKS;
            }
            if (GaitMix.isStepping(state)) {
                this.keepsPoint = true;
                this.standingTicks = 0;
            }
        }
    }
}
