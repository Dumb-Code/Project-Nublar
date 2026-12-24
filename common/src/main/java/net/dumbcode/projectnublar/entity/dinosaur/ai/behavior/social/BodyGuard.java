package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * The guard of one herd member: it stops the body in the tick in which it would walk into a block,
 * over a rim or into a herd mate, and it ends a fallback path that it holds too long. A part of
 * {@link HerdMoveControl}, which keeps the order of the tick. The server thread only.
 */
final class BodyGuard {
    /**
     * Fix P12c (cliff cause 3): on a vanilla path the guard's ground test is skipped while the yaw
     * is within this many degrees of the next node ({@link GroundSupport#guardChecksGround}), so
     * the body stays within 0.16 blocks (0.6 x sin 15) of the straight line between two nodes that
     * passed the rim rules. Half a steering step: the tolerance {@link
     * ContextSteering#facesDirection} already uses for "faces its node". A wider yaw lag (a turn,
     * cliff cause 5) arcs the body off that line, and the ground is tested.
     */
    static final double GUARD_PATH_TRUST_DEGREES = ContextSteering.HALF_STEP_DEGREES;

    /**
     * A wanted position closer than this (blocks) gives no move direction: the guard's member test
     * uses the yaw.
     */
    static final double MOVE_DIRECTION_EPSILON = 1.0E-3D;

    /**
     * A herd fallback path the guard has held this many ticks in a row, with the body facing its
     * next node, is stopped ({@link #holdPath}). Turning ticks do not count, so the limit is
     * measured against the hold alone: shorter than the stuck window ({@link
     * ProgressMonitor#WINDOW_TICKS}, 40) and far shorter than the walk behaviour's own run limit
     * (150-249 ticks), which was the only exit before (playtest 2 fix P8a, geometry cause 3).
     */
    static final int PATH_HOLD_TICKS = 20;

    /**
     * After a herd fallback path ends, an unstack is not armed for this many ticks: the body
     * ghosted through its herd mates ({@link #ghosting}) and must not fight them the moment it
     * stops; vanilla pushing and the ordinary masks part them, and a pair still inside the minimum
     * after the grace unstacks as usual.
     */
    static final int GHOST_GRACE_TICKS = 20;

    private final Dinosaur dinosaur;
    private final HerdMoveControl control;
    private final HerdSteering steering;

    /**
     * The unit direction of the guard's member test this tick ({@link #guardDirection}); the line a
     * held walker asks the blocker to leave.
     */
    private double guardDirX;

    private double guardDirZ = 1D;

    /** The guard stopped the body at blocks this tick. */
    private boolean guardWall;

    /**
     * The guard stopped the body at blocks this tick on the heading it walks (the yaw within half a
     * step of it).
     */
    private boolean wallOnHeading;

    private int wallBlockedTicks;

    /**
     * Ticks in a row the guard held the body on a fallback path, against {@link #PATH_HOLD_TICKS}.
     */
    private int pathHoldTicks;

    /**
     * The goal of the fallback path the follower asked for ({@link #fallbackRequested}), or {@code
     * null}: the hold exit applies only to a path toward it. Dropped once no walk is wanted any
     * more (the walk behaviour cleared the walk target: the path is done, failed or was stopped) or
     * another path replaced it.
     */
    private @Nullable BlockPos fallbackGoal;

    /** Index in this tick's {@link HerdBodies} of the member the guard stopped for, or -1. */
    private int guardBlocker = -1;

    /**
     * This tick the member walks its herd fallback path: herd mates do not stop it ({@link
     * #ghosting}).
     */
    private boolean ghosting;

    /**
     * Game time until which no unstack is armed: the path ends ({@link #GHOST_GRACE_TICKS}); {@link
     * DinoGroup#UNSET} never ghosted.
     */
    private long ghostGraceUntil = DinoGroup.UNSET;

    /**
     * Game time and test point of the guard's latest stop at blocks ({@link DinoGroup#UNSET}:
     * never), for the debug visuals.
     */
    private long guardWallTick = DinoGroup.UNSET;

    private double guardWallX;
    private double guardWallY;
    private double guardWallZ;

    BodyGuard(Dinosaur dinosaur, HerdMoveControl control, HerdSteering steering) {
        this.dinosaur = dinosaur;
        this.control = control;
        this.steering = steering;
    }

    /**
     * The follower was granted a fallback path to {@code goal} ({@code
     * FollowFormation.requestFallback}): the walk the behaviour starts for it is a herd fallback
     * path, the only kind the hold exit ends ({@link #holdPath}). Need walks (water, food, a
     * feeder) and the leader's journey walks keep vanilla's exit (the walk behaviour's run limit):
     * they have no budget or cooldown, so a hold exit would give them a new path every {@link
     * #PATH_HOLD_TICKS}, and an urgent journey would "arrive" at a single hold.
     */
    void fallbackRequested(BlockPos goal) {
        this.fallbackGoal = goal;
        this.pathHoldTicks = 0;
    }

    /** Ticks in a row the guard stopped the animal at blocks (a wall or trunk), in every mode. */
    int wallBlockedTicks() {
        return this.wallBlockedTicks;
    }

    /**
     * Read-only: this tick the member walks its herd fallback path and herd mates do not stop it
     * (lead decision, playtest 2 fix P8b).
     */
    boolean ghosting() {
        return this.ghosting;
    }

    /**
     * {@code true} while the member ghosts through herd mates ({@link #ghosting}) or is within
     * {@link #GHOST_GRACE_TICKS} after its fallback path ended: the lead allowed such pairs inside
     * the hard minimum, so the spacing GameTests leave them out (T4 is measured on the other
     * pairs).
     */
    boolean ghostExempt() {
        return this.ghosting || isInGhostGrace(this.dinosaur.level().getGameTime());
    }

    /** Whether the fallback path ended less than {@link #GHOST_GRACE_TICKS} ago. */
    boolean isInGhostGrace(long gameTime) {
        return gameTime < this.ghostGraceUntil;
    }

    /** The guard stopped the body at blocks this tick. */
    boolean isWall() {
        return this.guardWall;
    }

    /** The guard stopped the body at blocks this tick on the heading that it walks. */
    boolean isWallOnHeading() {
        return this.wallOnHeading;
    }

    /** Index in this tick's {@link HerdBodies} of the member that the guard stopped for, or -1. */
    int blocker() {
        return this.guardBlocker;
    }

    /** The x part of the direction of this tick's member test ({@link #guardDirection}). */
    double dirX() {
        return this.guardDirX;
    }

    /** The z part of the direction of this tick's member test ({@link #guardDirection}). */
    double dirZ() {
        return this.guardDirZ;
    }

    /**
     * Read-only: game time of the guard's latest stop at blocks, {@link DinoGroup#UNSET} if it
     * never stopped at blocks.
     */
    long guardWallTick() {
        return this.guardWallTick;
    }

    /**
     * Read-only: x of the guard's test point at its latest stop at blocks (the box's bottom
     * centre).
     */
    double guardWallX() {
        return this.guardWallX;
    }

    /** Read-only: feet height of the guard's test at its latest stop at blocks. */
    double guardWallY() {
        return this.guardWallY;
    }

    /** Read-only: z of the guard's test point at its latest stop at blocks. */
    double guardWallZ() {
        return this.guardWallZ;
    }

    /** Forgets the stops of the last tick: the animal is in no herd that keeps its spacing now. */
    void clear() {
        this.wallBlockedTicks = 0;
        this.pathHoldTicks = 0;
        this.guardBlocker = -1;
        this.guardWall = false;
        this.wallOnHeading = false;
        this.ghosting = false;
    }

    /** Settles whether the member ghosts through herd mates in this tick, before the guard. */
    void updateGhosting(long gameTime) {
        this.ghosting = onFallbackPath();
        if (this.ghosting) {
            this.ghostGraceUntil = gameTime + GHOST_GRACE_TICKS;
        }
    }

    /**
     * Playtest 4 fix P12b (motion cause 3): the direction of the guard's member test this tick. The
     * move direction (toward the wanted position vanilla walked to: the steering heading's point or
     * the next path node) while the yaw is within {@link HerdMoveControl#GUARD_TURN_LIMIT_DEGREES}
     * of it; the yaw otherwise, and when no wanted position was set. During a heading change the
     * yaw sweeps across ground between the two headings for several ticks, and a mate's minimum
     * there braked the body mid-turn; the heading itself was tested free by the masks.
     */
    void guardDirection(boolean moves, double moveX, double moveZ) {
        double yaw = Math.toRadians(this.dinosaur.getYRot());
        this.guardDirX = -Math.sin(yaw);
        this.guardDirZ = Math.cos(yaw);
        double length = Math.sqrt(moveX * moveX + moveZ * moveZ);
        if (!moves
                || length < MOVE_DIRECTION_EPSILON
                || !ContextSteering.facesDirection(
                        this.dinosaur.getYRot(),
                        moveX,
                        moveZ,
                        HerdMoveControl.GUARD_TURN_LIMIT_DEGREES)) {
            return;
        }
        this.guardDirX = moveX / length;
        this.guardDirZ = moveZ / length;
    }

    /**
     * The guard (spec): no forward input this tick if the box 0.6 ahead along the real yaw does not
     * fit, or does not stand there (fix P12c, cliff cause 3: {@link BodyFit#canStand}, the centre
     * column rule; a planned drop of up to 3 blocks still stands), or the point 0.6 ahead along the
     * move direction ({@link #guardDirection}) enters a hard minimum. The ground is tested only for
     * a body on the ground and out of water, and on a vanilla path only while the yaw lags the next
     * node by more than {@link #GUARD_PATH_TRUST_DEGREES} ({@link
     * GroundSupport#guardChecksGround}): the nodes passed the rim rules, so a leader on a rim node
     * or a ridge is never held; a held body keeps turning toward its node and walks on once it
     * faces it. A bank that is too high for the fit test, and not for the step of this body, does
     * not stop it ({@link #stepsUp}). A swimmer on a path has no guard. The path search tests its
     * way with the hitbox, and the clearance box is wider, so it would hold the body beside a bank;
     * and a mate that stands on the ledge would keep it in the water. Bodies in water push each
     * other apart, as on the fallback path. The horizontal velocity is cut too: with friction alone
     * a body coasts on 1.2 times its last move (0.24 blocks at the catch-up speed), a good part of
     * the 0.6 the probe looked ahead. A stop at blocks (a wall or a drop) while steering remembers
     * the heading, so the next evaluation masks it and picks another.
     *
     * @param onPath a vanilla path is in progress (the leader's walks, need walks, fallback paths)
     * @param facesNextNode the yaw is within {@link #GUARD_PATH_TRUST_DEGREES} of the wanted
     *     position
     */
    void guard(
            ServerLevel level,
            DinoGroup group,
            HerdBodies bodies,
            int self,
            boolean onPath,
            boolean facesNextNode) {
        this.guardBlocker = -1;
        this.guardWall = false;
        this.wallOnHeading = false;
        if (this.dinosaur.zza <= 0F || onPath && this.control.swims()) {
            this.wallBlockedTicks = 0;
            return;
        }
        double yaw = Math.toRadians(this.dinosaur.getYRot());
        double aheadX = this.dinosaur.getX() - Math.sin(yaw) * HerdMoveControl.GUARD_AHEAD;
        double aheadZ = this.dinosaur.getZ() + Math.cos(yaw) * HerdMoveControl.GUARD_AHEAD;
        // Blocks ahead: the box must fit, and (fix P12c) stand unless guardChecksGround exempts
        // this tick.
        boolean clearAhead =
                group.fit()
                                .fits(
                                        level,
                                        this.dinosaur,
                                        this.control.box(),
                                        aheadX,
                                        this.dinosaur.getY(),
                                        aheadZ)
                        ? !GroundSupport.guardChecksGround(
                                        this.dinosaur.onGround() && !this.dinosaur.isInWater(),
                                        onPath,
                                        facesNextNode)
                                || group.fit()
                                        .canStand(
                                                level,
                                                this.dinosaur,
                                                this.control.box(),
                                                aheadX,
                                                this.dinosaur.getY(),
                                                aheadZ)
                        : stepsUp(level, group.fit(), aheadX, aheadZ);
        // Ghosting: on its herd fallback path the body passes herd mates (vanilla pushing keeps
        // them apart). Members along the move direction (P12b), so a turn's yaw does not brake the
        // body for a mate it turns away from.
        int blocker =
                this.ghosting
                        ? -1
                        : bodies.blockerAt(
                                self,
                                this.dinosaur.getX() + this.guardDirX * HerdMoveControl.GUARD_AHEAD,
                                this.dinosaur.getZ()
                                        + this.guardDirZ * HerdMoveControl.GUARD_AHEAD);
        if (!clearAhead || blocker >= 0) {
            this.dinosaur.setSpeed(0F);
            Vec3 velocity = this.dinosaur.getDeltaMovement();
            this.dinosaur.setDeltaMovement(
                    velocity.x * HerdMoveControl.GUARD_VELOCITY_FACTOR,
                    velocity.y,
                    velocity.z * HerdMoveControl.GUARD_VELOCITY_FACTOR);
        }
        if (!clearAhead) {
            this.guardWall = true;
            this.guardWallTick = level.getGameTime();
            this.guardWallX = aheadX;
            this.guardWallY = this.dinosaur.getY();
            this.guardWallZ = aheadZ;
            // Only a stop on the heading the body walks masks it (playtest 2 fix P8a, geometry
            // cause 4): the guard tests along the yaw, which lags a new heading by up to 30 degrees
            // for about six ticks after a pick (the eased turn, TurnEasing: 2, 4, 6, 8, 6.3, 3.7
            // degrees), so a stop during the turn (0.3 blocks beside the heading's line) says
            // nothing about the heading; the next evaluation probes it again instead of masking it
            // blind.
            this.wallOnHeading =
                    this.steering.isActive()
                            && ContextSteering.walksHeading(
                                    this.dinosaur.getYRot(), this.steering.heading());
            if (this.wallOnHeading) {
                this.steering.maskWalkedHeading();
            }
        }
        this.wallBlockedTicks = clearAhead ? 0 : this.wallBlockedTicks + 1;
        this.guardBlocker = blocker;
    }

    /**
     * Whether the body steps onto what is ahead, after {@link BodyFit#fits} found no room at its
     * own height and one block up: the box is free at the step height of this body or one block
     * below that. Only a body with a step above one block has this second try, such as a grown
     * Brachiosaurus. A fence holds it, as before: vanilla's step alone would take it over one.
     */
    private boolean stepsUp(ServerLevel level, BodyFit fit, double x, double z) {
        double step = this.dinosaur.maxUpStep();
        double raisedY = this.dinosaur.getY() + step - BodyFit.STEP_HEIGHT;
        return step > BodyFit.STEP_HEIGHT
                && fit.fits(level, this.dinosaur, this.control.box(), x, raisedY, z)
                && !isFenceAhead(level, x, z, step);
    }

    /** Whether the box ahead holds a fence, a wall or a gate, up to the step height. */
    private boolean isFenceAhead(ServerLevel level, double x, double z, double step) {
        double half = this.control.box().halfWidth();
        // From one row down: a fence there reaches half a block into the box.
        BlockPos lowest = BlockPos.containing(x - half, this.dinosaur.getY() - 1.0D, z - half);
        BlockPos highest = BlockPos.containing(x + half, this.dinosaur.getY() + step, z + half);
        for (BlockPos pos : BlockPos.betweenClosed(lowest, highest)) {
            if (BodyFit.isFenceLike(level, pos)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Whether the path in progress is the herd fallback path the follower asked for ({@link
     * #fallbackGoal}: the path's own target tells it from a need walk or a journey walk), with the
     * goal's bookkeeping: it is dropped when another path replaced the fallback, or when the walk
     * ended (done, failed, or stopped by {@link #holdPath}: no walk target is wanted any more).
     * Settled once per tick, before the guard ({@link #ghosting}).
     */
    private boolean onFallbackPath() {
        if (this.fallbackGoal == null) {
            return false;
        }
        Path path = this.dinosaur.getNavigation().getPath();
        boolean inProgress = this.dinosaur.getNavigation().isInProgress() && path != null;
        if (inProgress
                ? !this.fallbackGoal.equals(path.getTarget())
                : !BrainUtil.hasMemory(this.dinosaur, MemoryModuleType.WALK_TARGET)) {
            this.fallbackGoal = null;
            return false;
        }
        return inProgress;
    }

    /**
     * Playtest 2 fix P8a (geometry cause 3): a vanilla path the guard holds has no exit of its own.
     * Vanilla's stuck detection and node timeout scale by {@code getSpeed()}, which the guard sets
     * to 0, so they never fire, and only the walk behaviour's run limit (150-249 ticks) ended the
     * walk. A <b>herd fallback path</b> ({@link #onFallbackPath}; need walks and journey walks keep
     * vanilla's exit) held {@link #PATH_HOLD_TICKS} ticks in a row at blocks (herd mates never hold
     * it: {@link #ghosting}), while the body faces its next node ({@link
     * ContextSteering#facesDirection}: turning ticks do not count), is stopped: the walk behaviour
     * ends on {@code isDone()}, the walk target is cleared, and the follower's stuck rule re-plans
     * from where the body stands. The member's fallback cooldown restarts ({@link
     * FallbackBudget#holdEnded}), so it does not ask for the same path again at once. The leader
     * never walks fallback paths; its blocker steps aside instead ({@link CrowdRelief#makeWay}).
     */
    void holdPath(ServerLevel level, DinoGroup group) {
        if (!this.ghosting || !this.guardWall) {
            this.pathHoldTicks = 0;
            return;
        }
        Path path = this.dinosaur.getNavigation().getPath();
        Vec3 next = path.getNextEntityPos(this.dinosaur);
        if (!ContextSteering.facesDirection(
                this.dinosaur.getYRot(),
                next.x - this.dinosaur.getX(),
                next.z - this.dinosaur.getZ())) {
            // Still turning toward the node: the guard stop was on the arc, not a hold on the path.
            // The count waits.
            return;
        }
        if (++this.pathHoldTicks >= PATH_HOLD_TICKS) {
            this.pathHoldTicks = 0;
            this.fallbackGoal = null;
            this.dinosaur.getNavigation().stop();
            group.fallbacks().holdEnded(this.dinosaur.getUUID(), level.getGameTime());
        }
    }
}
