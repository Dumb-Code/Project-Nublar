package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import java.util.Arrays;
import java.util.UUID;
import net.dumbcode.projectnublar.api.dinosaur.BodySpine;
import net.dumbcode.projectnublar.entity.dinosaur.BodyMass;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.BodyFit.Footing;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.LevelBodies.Body;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.jetbrains.annotations.Nullable;

/**
 * The steering of one herd member: it scores the 12 headings of {@link ContextSteering} once per
 * cadence and walks the best one between two evaluations. The follower, an unstack and a side step
 * all steer through it. A part of {@link HerdMoveControl}, which keeps the order of the tick. The
 * server thread only.
 */
final class HerdSteering {
    /** Steering stops this close to its target. */
    static final double ARRIVED = 1.0D;

    /**
     * So near its curve has to bring a member to its target, in blocks: half of {@link #ARRIVED},
     * because a body that still brakes swings wider ({@code TurnWalkTest}).
     */
    private static final double REACH = 0.5;

    static final double PROBE_NEAR = 1.0D;
    static final double PROBE_MID = 2.0D;
    static final double PROBE_FAR = 3.0D;

    /**
     * Open headings probed 2 and 3 blocks ahead, besides the previous heading: the best by
     * interest.
     */
    static final int DEEP_PROBES = 4;

    /**
     * The shortest cadence between two evaluations of one member. A band larger than this times
     * {@link DinoGroup#MAX_EVALUATIONS_PER_TICK} gets a longer cadence ({@link #cadence}), so the
     * cap spreads the evaluations over the cadence and every member gets one within it instead of
     * the last ones starving.
     */
    static final int EVALUATE_EVERY_TICKS = 2;

    /** A member of a band of up to 30 steers by no older heading, in ticks ({@link #isTooOld}). */
    static final int OLDEST_HEADING_TICKS = 3;

    /** The wanted position lies this far ahead along the chosen heading. */
    static final double WANTED_AHEAD = 2.0D;

    private final Dinosaur dinosaur;
    private final HerdMoveControl control;
    private final boolean[] masked = new boolean[ContextSteering.HEADINGS];

    /**
     * Headings open to blocks that the hard minimum of another animal masked in this evaluation.
     */
    private final boolean[] crowded = new boolean[ContextSteering.HEADINGS];

    /** Per crowded heading, the nearest animal that masked it; empty between two evaluations. */
    private final Body[] crowder = new Body[ContextSteering.HEADINGS];

    private final double[] danger = new double[ContextSteering.HEADINGS];

    /** Headings probed 2 and 3 blocks ahead in the current evaluation. */
    private final boolean[] deep = new boolean[ContextSteering.HEADINGS];

    /** Of the {@link #deep} headings, those on which the body does not stand 3 blocks ahead. */
    private final boolean[] farBlocked = new boolean[ContextSteering.HEADINGS];

    /**
     * Feet height the box stands at {@link #PROBE_NEAR} ahead per heading (NaN: cannot stand); the
     * mid probe starts from it.
     */
    private final double[] nearY = new double[ContextSteering.HEADINGS];

    private boolean steering;
    private double targetX;
    private double targetZ;
    private double targetSpeed;
    private int heading = ContextSteering.STOP;

    /**
     * How far the last evaluation found the picked heading free of blocks ({@link #PROBE_MID} or
     * {@link #PROBE_FAR}). The members' part of the free distance is measured every tick ({@link
     * #moveToward}).
     */
    private double blockFree = PROBE_FAR;

    /**
     * The last evaluation stopped for other animals: a heading only they masked would otherwise
     * have been walked ({@link ContextSteering#yieldHeading}). Stopped for blocks otherwise.
     */
    private boolean yieldingOnly;

    /**
     * The member the last evaluation yielded to (it masked the heading that would have won), or
     * {@code null}; with the heading's direction.
     */
    private @Nullable UUID yieldBlocker;

    private double yieldDirX;
    private double yieldDirZ;

    /**
     * Ticks in a row steering picked {@link ContextSteering#STOP} or stood matched behind a mate
     * ({@link #matchStanding}), against {@link ContextSteering#MAX_WAIT_TICKS}.
     */
    private int stopTicks;

    /**
     * Playtest 4 fix P12b, fix round 1: this tick steering walks a heading but stands, because
     * speed matching ({@link ContextSteering#matchedSpeed}) holds it behind a moving mate slower
     * than the walk floor. A wait for members like a yield: counted in {@link #stopTicks} against
     * {@link ContextSteering#MAX_WAIT_TICKS}, then blocked. Set by {@link #moveToward}, cleared at
     * the start of every {@link HerdMoveControl#tick}.
     */
    private boolean matchStanding;

    /**
     * Game time of this member's last evaluation; {@link DinoGroup#UNSET} before the first (then
     * staggered by id).
     */
    private long lastEvaluationTick = DinoGroup.UNSET;

    private boolean waiting;
    private int blockedTicks;

    /**
     * The target of the latest {@link #moveToward} (follower steering, unstack or side step), for
     * the debug visuals.
     */
    private double lastTargetX;

    private double lastTargetZ;

    /** Whether the follower's steering makes room for a mate ({@link #stepBackTo}). */
    private boolean isSteppingBack;

    /** Whether water in which the animal swims is a way for it ({@link #setSwimAllowed}). */
    private boolean isSwimAllowed;

    HerdSteering(Dinosaur dinosaur, HerdMoveControl control) {
        this.dinosaur = dinosaur;
        this.control = control;
    }

    /**
     * Steer toward (x, z) at the speed modifier {@code speed} until {@link #stopSteering}. Called
     * every tick by the follower behaviour. Speed 0 means "wait where you stand" (counts as
     * waiting).
     */
    void steerTo(double x, double z, double speed) {
        this.steering = true;
        this.targetX = x;
        this.targetZ = z;
        this.targetSpeed = speed;
        this.isSteppingBack = false;
    }

    /**
     * Steers as {@link #steerTo}, to make room for a mate that has no way because of this animal.
     */
    void stepBackTo(double x, double z, double speed) {
        steerTo(x, z, speed);
        this.isSteppingBack = true;
    }

    /**
     * The follower no longer wants to steer. While an unstack or side step runs (they take priority
     * over follower steering for their duration) only the request is dropped: the heading and the
     * counts are theirs, and a reset every tick would cancel their move. They reset them when they
     * end.
     */
    void stopSteering() {
        boolean wasSteering = this.steering;
        this.steering = false;
        if (this.control.overriding()) {
            return;
        }
        if (wasSteering) {
            this.control.setWait();
        }
        resetHeading();
    }

    /**
     * Forget the heading and the counts of whatever moved the animal, so the next mover starts
     * afresh.
     */
    void resetHeading() {
        this.heading = ContextSteering.STOP;
        this.waiting = false;
        this.yieldingOnly = false;
        this.yieldBlocker = null;
        this.blockedTicks = 0;
        this.stopTicks = 0;
    }

    /**
     * Whether the steering and the guard take water in which the animal swims for a way. The
     * follower says so while the trail ahead is marked as swum by the leader. Without it such water
     * is a hazard, and water in which the animal wades is ground in both cases.
     */
    void setSwimAllowed(boolean allowed) {
        this.isSwimAllowed = allowed;
    }

    /** Where the animal may stand while it steers, for the masks and the guard. */
    Footing footing() {
        return this.isSwimAllowed ? Footing.SWIM : Footing.WADE;
    }

    /** Starts the steering of one tick: speed matching has not held the body in it yet. */
    void startTick() {
        this.matchStanding = false;
    }

    /** A path in progress wins over steering: drops the request of the follower. */
    void yieldToPath() {
        this.steering = false;
        this.waiting = false;
    }

    /** Whether the follower asks for steering ({@link #steerTo}). */
    boolean isRequested() {
        return this.steering;
    }

    /**
     * Whether the animal moves out of the way of another one: with an unstack, a side step or a
     * step back in single file.
     */
    private boolean makesRoom() {
        return this.isSteppingBack || this.control.overriding();
    }

    /** Whether steering moves the animal: the follower's, an unstack or a side step. */
    boolean isActive() {
        return this.steering || this.control.overriding();
    }

    /**
     * {@code true} while the herd layer moves the animal: follower steering that walks a heading
     * (not a speed-0 wait, not a stop pick: standing on purpose is not self-propelled), an unstack
     * or a side step. Read by the stamina rule in {@code Dinosaur} (such moves are self-propelled).
     */
    boolean isSteering() {
        return this.steering && !this.waiting && this.heading != ContextSteering.STOP
                || this.control.overriding();
    }

    /**
     * {@code true} if the animal stood this tick on purpose: held back (speed 0) or yielding to
     * members (for at most {@link ContextSteering#MAX_WAIT_TICKS} in a row).
     */
    boolean isWaiting() {
        return this.waiting;
    }

    /**
     * Ticks in a row that steering stood because of blocks, not members: every heading masked by
     * blocks, the guard stopping the body at blocks on the heading it walks, or a yield to members
     * that outlasted {@link ContextSteering#MAX_WAIT_TICKS} (counted from then on).
     */
    int blockedTicks() {
        return this.blockedTicks;
    }

    /**
     * {@code true} while steering stands for members (a yield, or a matched stand, {@link
     * #matchStanding}) and has done so longer than {@link ContextSteering#MAX_WAIT_TICKS}: the
     * ticks {@link #blockedTicks} counts now come from the time-out, not from blocks. The follower
     * ignores such a stop while the leader waits or settles.
     */
    boolean yieldTimedOut() {
        return (this.heading == ContextSteering.STOP && this.yieldingOnly || this.matchStanding)
                && this.stopTicks > ContextSteering.MAX_WAIT_TICKS;
    }

    /**
     * {@code true} while something means to move the body: a path in progress, an unstack or side
     * step, or follower steering that walks a heading or yields to a member (a yield is a wish to
     * move). {@code false} when it stands at its target, is held back on purpose (speed 0), is
     * stopped by blocks, rests or eats (no steering then). Carried in the herd's snapshot for
     * {@link HerdSpacing#asksToMakeWay}: a standing member that does not want to move is asked to
     * make way by a walker of any rank.
     */
    boolean wantsToMove() {
        return this.dinosaur.getNavigation().isInProgress()
                || this.control.overriding()
                || this.steering
                        && (this.heading != ContextSteering.STOP && !this.waiting
                                || this.yieldingOnly);
    }

    /** Read-only: the heading index steering walks, or {@link ContextSteering#STOP}. */
    int heading() {
        return this.heading;
    }

    /**
     * Ticks in a row that steering stood on its heading choice, against {@link
     * ContextSteering#MAX_WAIT_TICKS}.
     */
    int stopTicks() {
        return this.stopTicks;
    }

    /** The member the last evaluation yielded to, or {@code null} when it yielded to none. */
    @Nullable
    UUID yieldBlocker() {
        return this.yieldBlocker;
    }

    /** The x part of the heading on which the last evaluation yielded. */
    double yieldDirX() {
        return this.yieldDirX;
    }

    /** The z part of the heading on which the last evaluation yielded. */
    double yieldDirZ() {
        return this.yieldDirZ;
    }

    /**
     * Read-only: x of the latest {@link #moveToward} target (meaningful while {@link
     * HerdMoveControl#debugState} is not {@code null}).
     */
    double lastTargetX() {
        return this.lastTargetX;
    }

    /** Read-only: z of the latest {@link #moveToward} target. */
    double lastTargetZ() {
        return this.lastTargetZ;
    }

    /**
     * Settles the count of blocked ticks after the guard of this tick.
     *
     * @param guardWall the guard stopped the body at blocks
     * @param wallOnHeading it did so on the heading that the body walks
     */
    void settleBlockedTicks(boolean guardWall, boolean wallOnHeading) {
        if (isActive() && this.heading != ContextSteering.STOP && !this.matchStanding) {
            // Walking a heading the probes called open: a guard stop at blocks on it (a trunk
            // corner on a diagonal) still counts as blocked (lead decision 14); a free step clears
            // the count. A stop while the yaw still lags the heading is neither (the stop was not
            // on this heading): the count holds. A matched stand settled the count in moveToward
            // (P12b fix round 1).
            if (!guardWall) {
                this.blockedTicks = 0;
            } else if (wallOnHeading) {
                this.blockedTicks++;
            }
        }
    }

    /**
     * Ticks between two evaluations of one member of a band this size: the cap spread over the
     * whole band.
     */
    static int cadence(int bandSize) {
        int spread =
                (bandSize + DinoGroup.MAX_EVALUATIONS_PER_TICK - 1)
                        / DinoGroup.MAX_EVALUATIONS_PER_TICK;
        return Math.max(EVALUATE_EVERY_TICKS, spread);
    }

    /**
     * Whether a heading is too old to walk by. Such a member asks for an evaluation in each tick,
     * and gets one after fewer refusals than its {@link #cadence} has ticks: in that time each of
     * the others takes one at most, and there is a place for every member. So it stands at most 1
     * tick longer, or 2 in a band of 21 to 30. In a band of more than 30, which only a data pack
     * can have, a heading may be as old as the cadence, or its members would stand again and again.
     *
     * @param ageTicks the ticks since the evaluation that chose the heading
     * @param cadence the ticks between two evaluations of the member
     */
    static boolean isTooOld(long ageTicks, int cadence) {
        return ageTicks > Math.max(OLDEST_HEADING_TICKS, cadence);
    }

    /**
     * The ground speed of the slowest walk ({@link GroundSpeed#minWalkModifier}) for this
     * attribute.
     */
    private static double walkFloor(double attribute) {
        return GroundSpeed.groundSpeed(GroundSpeed.minWalkModifier(attribute), attribute);
    }

    /**
     * The nearest animal whose hard minimum the walker would enter within 10 ticks on a heading, or
     * {@code null} ({@link LevelBodies#crowder}).
     *
     * <p>The walker goes at {@code fullPerTick}, or, when the nearest animal ahead on that heading
     * moves by the masks' own rule ({@link LevelBodies#isPredicted}), at the speed matched to it
     * ({@link ContextSteering#matchedSpeed}, playtest 4 fix P12b) as the body will really walk it
     * (0 to stand, else at least the floor). So the heading behind a slower mate stays open while
     * the walker slows, instead of being masked by a prediction at full speed (motion cause 2).
     *
     * <p>A mate into which the turn to the heading swings the trunk counts too ({@link
     * LevelBodies#mateInTurn}). It does not for an animal that makes room: that one has to get away
     * and may swing past a mate.
     */
    @Nullable
    Body crowderOn(
            LevelBodies bodies, Body self, int heading, double fullPerTick, double attribute) {
        double hx = ContextSteering.dirX(heading);
        double hz = ContextSteering.dirZ(heading);
        // At least as far ahead as the guard looks. A slow walker kept a heading that the guard
        // refused in each tick, and stood there without waiting.
        double perTick =
                Math.max(fullPerTick, HerdMoveControl.GUARD_AHEAD / HerdBodies.PREDICT_TICKS);
        Body ahead = bodies.nearestAhead(self, hx, hz, ContextSteering.MATCH_RANGE);
        if (ahead != null && LevelBodies.isPredicted(self, ahead)) {
            double matched =
                    ContextSteering.matchedSpeed(
                            fullPerTick,
                            ahead.speedAlong(hx, hz),
                            bodies.freeTo(self, ahead, hx, hz),
                            walkFloor(attribute));
            perTick =
                    GroundSpeed.groundSpeed(
                            GroundSpeed.walkModifier(
                                    GroundSpeed.modifierFor(matched, attribute), attribute),
                            attribute);
        }
        Body crowder = bodies.crowder(self, hx, hz, perTick);
        return crowder == null && !makesRoom() ? bodies.mateInTurn(self, hx, hz) : crowder;
    }

    /** One tick of the follower's steering toward the target of {@link #steerTo}. */
    void steerToTarget(ServerLevel level, DinoGroup group, LevelBodies bodies, Body self) {
        // Another herd goes through the gap ahead first: the member waits before it.
        boolean waits = GapTurns.holdsSteering(level, self, this.targetX, this.targetZ);
        double speed = waits ? 0D : this.targetSpeed;
        moveToward(level, group, bodies, self, this.targetX, this.targetZ, speed);
    }

    /**
     * One tick of context steering toward (targetX, targetZ): evaluate when due, then walk the
     * heading.
     */
    void moveToward(
            ServerLevel level,
            DinoGroup group,
            LevelBodies bodies,
            Body self,
            double targetX,
            double targetZ,
            double speed) {
        this.lastTargetX = targetX;
        this.lastTargetZ = targetZ;
        double attribute = this.dinosaur.getAttributeValue(Attributes.MOVEMENT_SPEED);
        if (GroundSpeed.walkModifier(speed, attribute) <= 0D) {
            // Held back (speed 0, or under the stop threshold: the slow-down factors only lower
            // it): waiting, wherever the body stands (checked before arrival, so it reports as
            // waiting). A deliberate wait, not a yield: it does not count against MAX_WAIT_TICKS.
            this.waiting = true;
            this.yieldingOnly = false;
            this.yieldBlocker = null;
            this.blockedTicks = 0;
            this.stopTicks = 0;
            this.control.setWait();
            return;
        }
        double dx = targetX - this.dinosaur.getX();
        double dz = targetZ - this.dinosaur.getZ();
        double distance = Math.sqrt(dx * dx + dz * dz);
        if (distance < ARRIVED) {
            this.heading = ContextSteering.STOP;
            this.waiting = false;
            this.yieldingOnly = false;
            this.yieldBlocker = null;
            this.blockedTicks = 0;
            this.stopTicks = 0;
            this.control.setWait();
            return;
        }
        long now = level.getGameTime();
        int cadence = cadence(group.membersPerBand(this.dinosaur));
        if (this.lastEvaluationTick == DinoGroup.UNSET) {
            // The first evaluation is staggered by entity id, so a herd that spawned together does
            // not all evaluate on the same tick.
            this.lastEvaluationTick = now - cadence + Math.floorMod(this.dinosaur.getId(), cadence);
        }
        // Due from one cadence after the last evaluation until one happens: a member the herd's cap
        // refused stays due, so the members that tick last are not starved. A stopped member
        // re-evaluates on the same cadence, not every tick.
        if (now - this.lastEvaluationTick >= cadence && group.tryEvaluate(this.dinosaur, now)) {
            this.lastEvaluationTick = now;
            BodyFit fit = group.fit();
            fit.startBatch(this.dinosaur);
            try {
                this.heading = evaluate(level, group, bodies, self, dx, dz, speed);
            } finally {
                fit.endBatch();
                Arrays.fill(this.crowder, null);
            }
        }
        if (this.heading == ContextSteering.STOP) {
            // Stopped by members (a heading they alone masked would have been walked): waiting, not
            // stuck. Stopped by blocks, or standing longer than MAX_WAIT_TICKS whatever the cause:
            // not waiting, and counted, so the follower asks for a fallback path (decision 14:
            // blocked by blocks is stuck; a yield that never ends is a deadlock only a path
            // breaks). The count runs over every stop tick, so evaluations that alternate between
            // the two causes cannot hold both counts at zero.
            this.stopTicks++;
            this.waiting = ContextSteering.waiting(this.yieldingOnly, this.stopTicks);
            this.blockedTicks = this.waiting ? 0 : this.blockedTicks + 1;
            this.control.setWait();
            return;
        }
        if (isTooOld(now - this.lastEvaluationTick, cadence)) {
            // It waited, and the herd has used its evaluations of this tick: it stands on until it
            // gets one, and does not set off in the direction from before its wait. This is no wait
            // for a mate, so nothing else changes.
            this.control.setWait();
            return;
        }
        // stopTicks is settled below: a matched stand counts on, an easing-in stand or a walk
        // clears it.
        double hx = ContextSteering.dirX(this.heading);
        double hz = ContextSteering.dirZ(this.heading);
        // The free distance every tick (P12b; before, only at evaluations, so the slow-down
        // stepped): blocks from the last evaluation, members from this tick's snapshot (one pass).
        Body ahead = bodies.nearestAhead(self, hx, hz, ContextSteering.MATCH_RANGE);
        double memberFree =
                ahead == null ? ContextSteering.MATCH_RANGE : bodies.freeTo(self, ahead, hx, hz);
        double free = Math.min(this.blockFree, Math.min(PROBE_FAR, memberFree));
        // The slow-down factors are fractions of the ground speed, so the modifier takes their
        // square root.
        double ground =
                GroundSpeed.groundSpeed(
                        speed
                                * GroundSpeed.modifierFactor(
                                        ContextSteering.speedFactor(distance, free)),
                        attribute);
        boolean matchHolds = false;
        if (ahead != null && LevelBodies.isPredicted(self, ahead)) {
            // P12b: closing on a moving mate ahead, match its speed early and smoothly (motion
            // cause 2). A stand only the matching causes (the unmatched speed would walk) is a wait
            // for the mate.
            matchHolds =
                    GroundSpeed.walkModifier(GroundSpeed.modifierFor(ground, attribute), attribute)
                            > 0D;
            ground =
                    ContextSteering.matchedSpeed(
                            ground, ahead.speedAlong(hx, hz), memberFree, walkFloor(attribute));
        }
        // Floored at the walk animation's modifier, or the body stands if it is under the stop
        // threshold (a follower easing into its slot behind a stopped leader, or matched behind a
        // mate slower than the floor).
        double wanted =
                GroundSpeed.walkModifier(GroundSpeed.modifierFor(ground, attribute), attribute);
        if (wanted <= 0D) {
            if (matchHolds) {
                // P12b fix round 1: matched behind a mate slower than the floor, counted like a
                // yield, so a mate that never gets clear times the wait out (MAX_WAIT_TICKS) and
                // the stuck rule takes over.
                this.matchStanding = true;
                this.stopTicks++;
                this.waiting = ContextSteering.waiting(true, this.stopTicks);
                this.blockedTicks = this.waiting ? 0 : this.blockedTicks + 1;
            } else {
                // Easing in: a deliberate wait, not counted.
                this.stopTicks = 0;
                this.waiting = true;
                this.blockedTicks = 0;
            }
            this.control.setWait();
            return;
        }
        this.stopTicks = 0;
        // blockedTicks is settled in HerdMoveControl.tick() after the guard: a wall stop on this
        // heading counts, a free step clears it.
        this.waiting = false;
        this.control.setWantedPosition(
                this.dinosaur.getX() + ContextSteering.dirX(this.heading) * WANTED_AHEAD,
                this.dinosaur.getY(),
                this.dinosaur.getZ() + ContextSteering.dirZ(this.heading) * WANTED_AHEAD,
                wanted);
        this.control.aimFor(targetX, targetZ, REACH);
        // Only an evaluation gives a heading, so the time of the last one is the age of this
        // heading.
        HerdCounters.steered(this.dinosaur, (int) (now - this.lastEvaluationTick));
    }

    /**
     * Scores the 12 headings (spec steps 1-5) and returns the pick; also sets the pick's free
     * distance from blocks ({@link #blockFree}) for the speed. Stage 1 probes every heading one
     * block ahead and the members. Stage 2 probes only the previous heading (if open) and the
     * {@link #DEEP_PROBES} best open headings two blocks ahead (mask) and three blocks ahead
     * (danger); the other open headings are not probed and count as masked. So a wall ahead still
     * leaves the headings along the wall, and a dead end still gives "stop", at a third of the
     * probes. The headings of stage 2 also get a danger for the ends of the body ({@link
     * #spineDanger}). The probes chain heights like {@link BodyFit#reachY}: the mid probe starts
     * from the near probe's stand height and the far probe from the mid one's, so a 1-in-1 rise
     * (one step up per block) stays open. Stage 3 looks at the pick once more, right before the
     * body ({@link #pickPastCorners}).
     */
    private int evaluate(
            ServerLevel level,
            DinoGroup group,
            LevelBodies bodies,
            Body self,
            double dx,
            double dz,
            double speed) {
        BodyFit fit = group.fit();
        Footing footing = footing();
        double x = this.dinosaur.getX();
        double y = this.dinosaur.getY();
        double z = this.dinosaur.getZ();
        float yaw = this.dinosaur.getYRot();
        double maxTurn = this.dinosaur.maxTurnDegrees();
        // The walker's own move per tick for the member masks, by the same law as the measured
        // velocities of the others: the most it will walk this evaluation (the floor can lift a
        // slow wanted speed; the slow-down factors only lower it), matched per heading to a moving
        // mate ahead (P12b, crowderOn).
        double attribute = this.dinosaur.getAttributeValue(Attributes.MOVEMENT_SPEED);
        double fullPerTick =
                GroundSpeed.groundSpeed(GroundSpeed.walkModifier(speed, attribute), attribute);
        double width = this.dinosaur.spacingWidth();
        double spacing = HerdArea.grazeSpacing(HerdSpacing.personalSpace(width, width));
        // Spec danger "a member within the graze spacing" applies while grazing; travel slots are
        // 2.8 to 4.2 apart (Gallimimus), so in TRAVEL it would push every follower off the line
        // behind the member ahead.
        boolean memberDanger = group.state() == HerdState.GRAZE;
        for (int h = 0; h < ContextSteering.HEADINGS; h++) {
            double hx = ContextSteering.dirX(h);
            double hz = ContextSteering.dirZ(h);
            this.nearY[h] =
                    fit.standY(
                            level,
                            this.dinosaur,
                            x + hx * PROBE_NEAR,
                            y,
                            z + hz * PROBE_NEAR,
                            footing);
            boolean open = !Double.isNaN(this.nearY[h]);
            this.crowder[h] = open ? crowderOn(bodies, self, h, fullPerTick, attribute) : null;
            boolean crowded = this.crowder[h] != null;
            this.masked[h] = !open || crowded;
            this.crowded[h] = crowded;
            this.danger[h] =
                    !this.masked[h]
                                    && memberDanger
                                    && bodies.anyWithin(
                                            self, x + hx * PROBE_NEAR, z + hz * PROBE_NEAR, spacing)
                            ? ContextSteering.DANGER_NEAR_MEMBER
                            : 0D;
            this.deep[h] = false;
            this.farBlocked[h] = false;
        }
        int next = this.heading >= 0 && !this.masked[this.heading] ? this.heading : -1;
        for (int n = 0; n <= DEEP_PROBES; n++) {
            if (next < 0) {
                double bestScore = Double.NEGATIVE_INFINITY;
                for (int h = 0; h < ContextSteering.HEADINGS; h++) {
                    if (!this.masked[h] && !this.deep[h]) {
                        double score =
                                ContextSteering.interest(h, dx, dz, yaw, maxTurn) - this.danger[h];
                        if (score > bestScore) {
                            bestScore = score;
                            next = h;
                        }
                    }
                }
                if (next < 0) {
                    break;
                }
            }
            this.deep[next] = true;
            double hx = ContextSteering.dirX(next);
            double hz = ContextSteering.dirZ(next);
            double midY =
                    fit.standY(
                            level,
                            this.dinosaur,
                            x + hx * PROBE_MID,
                            this.nearY[next],
                            z + hz * PROBE_MID,
                            footing);
            if (Double.isNaN(midY)) {
                this.masked[next] = true;
            } else {
                if (!fit.canStand(
                        level,
                        this.dinosaur,
                        x + hx * PROBE_FAR,
                        midY,
                        z + hz * PROBE_FAR,
                        footing)) {
                    this.danger[next] += ContextSteering.DANGER_BLOCKED_FAR;
                    this.farBlocked[next] = true;
                }
                this.danger[next] += spineDanger(level, fit, hx, hz);
            }
            next = -1;
        }
        for (int h = 0; h < ContextSteering.HEADINGS; h++) {
            if (!this.deep[h]) {
                this.masked[h] = true;
            }
        }
        int pick = pickPastCorners(level, fit, dx, dz, yaw, maxTurn);
        if (pick != ContextSteering.STOP) {
            this.blockFree = this.farBlocked[pick] ? PROBE_MID : PROBE_FAR;
        }
        // A stop is a yield only if a member-masked heading would have won (lead decision 14). A
        // crowded heading was not probed deeper, so its score is its interest alone: the member is
        // the nearer cause. The member that masked that heading is the one the walker yields to
        // (the make-way ask, P8b).
        int yieldHeading =
                pick == ContextSteering.STOP
                        ? ContextSteering.yieldHeading(
                                dx, dz, yaw, this.crowded, this.masked, this.danger, maxTurn)
                        : ContextSteering.STOP;
        this.yieldingOnly = yieldHeading != ContextSteering.STOP;
        if (this.yieldingOnly) {
            this.yieldBlocker = this.crowder[yieldHeading].id();
            this.yieldDirX = ContextSteering.dirX(yieldHeading);
            this.yieldDirZ = ContextSteering.dirZ(yieldHeading);
        } else {
            this.yieldBlocker = null;
        }
        return pick;
    }

    /**
     * The danger that the nose or the tail tip is in a block once the body has turned to a unit
     * direction on its place ({@link ContextSteering#spineDanger}). The nose is at the height of
     * the eyes, the tail at the middle of the hips.
     */
    private double spineDanger(ServerLevel level, BodyFit fit, double hx, double hz) {
        BodySpine spine = this.dinosaur.bodySpine();
        double ratio = BodyMass.sizeRatio(this.dinosaur);
        double size = Double.isNaN(ratio) ? 1 : ratio;
        double x = this.dinosaur.getX();
        double z = this.dinosaur.getZ();
        double nose = spine.noseReach() * size;
        double tail = spine.tailReach() * size;
        double tailY =
                this.dinosaur.getY() + (spine.rear().bottom() + spine.rear().top()) / 2 * size;
        return ContextSteering.spineDanger(
                fit.isSolidAt(
                        level,
                        this.dinosaur,
                        x + hx * nose,
                        this.dinosaur.getEyeY(),
                        z + hz * nose),
                fit.isSolidAt(level, this.dinosaur, x - hx * tail, tailY, z - hz * tail));
    }

    /**
     * Returns the best open heading on which the guard lets the body go on, or {@link
     * ContextSteering#STOP}. A heading that it does not is masked, and the next best one is asked.
     *
     * <p>The near probe is a block ahead, so it misses a corner between the body and that place,
     * and it rounds to the grid. Without this look the body stood at such a corner for ever: the
     * guard held it on that heading, and each evaluation took the same heading again.
     */
    private int pickPastCorners(
            ServerLevel level, BodyFit fit, double dx, double dz, float yaw, double maxTurn) {
        while (true) {
            int pick =
                    ContextSteering.pick(
                            dx, dz, yaw, this.heading, this.masked, this.danger, maxTurn);
            if (pick == ContextSteering.STOP || isOpenAtGuard(level, fit, pick)) {
                return pick;
            }
            this.masked[pick] = true;
        }
    }

    /**
     * Whether the body can go on to the place where the guard looks on a heading ({@link
     * HerdMoveControl#GUARD_AHEAD}). It must stand there, rounded to the grid as the guard tests
     * it, and nothing solid may be in its way at the very place, because the body can touch a block
     * by less than the rounding.
     */
    private boolean isOpenAtGuard(ServerLevel level, BodyFit fit, int heading) {
        double x =
                this.dinosaur.getX() + ContextSteering.dirX(heading) * HerdMoveControl.GUARD_AHEAD;
        double z =
                this.dinosaur.getZ() + ContextSteering.dirZ(heading) * HerdMoveControl.GUARD_AHEAD;
        double y = this.dinosaur.getY();
        return fit.canStand(level, this.dinosaur, x, y, z, footing())
                && fit.hasRoomExactly(level, this.dinosaur, x, y, z)
                && !fit.isBurningAt(level, this.dinosaur, x, y, z);
    }
}
