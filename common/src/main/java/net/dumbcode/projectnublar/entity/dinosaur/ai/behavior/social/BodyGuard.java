package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.LevelBodies.Body;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * The guard of one animal. It stops a herd member in the tick in which its body would walk into a
 * block, over a rim or into another herd animal, and it ends a fallback path that it holds too
 * long. It can only lower the speed. And it keeps every animal, with a herd or alone, from a step
 * up onto a fence or a wall while the game moves the body ({@link #beginMove}): the animal goes on
 * along the fence, as along a high wall. A part of {@link HerdMoveControl}, which keeps the order
 * of the tick. The server thread only.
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
     * A herd fallback path that an animal of another herd has held this many ticks in a row is
     * stopped too: the member does not pass through that animal, and the path leads through it. The
     * time covers one ask to make way and the step aside, so the path ends only when that did not
     * help. The steering then looks for a way round.
     */
    static final int OTHER_HERD_HOLD_TICKS = CrowdRelief.MAKE_WAY_COOLDOWN_TICKS;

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
     * Ticks in a row an animal of another herd held the body on a fallback path, against {@link
     * #OTHER_HERD_HOLD_TICKS}.
     */
    private int otherHerdHoldTicks;

    /**
     * The goal of the fallback path the follower asked for ({@link #fallbackRequested}), or {@code
     * null}: the hold exit applies only to a path toward it. Dropped once no walk is wanted any
     * more (the walk behaviour cleared the walk target: the path is done, failed or was stopped) or
     * another path replaced it.
     */
    private @Nullable BlockPos fallbackGoal;

    /** The animal for which the guard stopped the body in this tick. */
    private @Nullable Body guardBlocker;

    /** The animal for which the guard took back the turn of this tick ({@link #holdTurn}). */
    private @Nullable Body turnHeld;

    /**
     * This tick the member walks its herd fallback path: mates of its own herd do not stop it
     * ({@link #ghosting}).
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

    /** How far the wanted position of this tick is, in blocks ({@link #guardDirection}). */
    private double wantedDistance = Double.POSITIVE_INFINITY;

    /** The unit direction to the wanted position; (0, 0) without one. */
    private double wantedDirX;

    private double wantedDirZ;

    /** The yaw before the turn of this tick. */
    private float yawBefore;

    /** The move of the body that runs now takes no step up ({@link #beginMove}). */
    private boolean refusesStep;

    /**
     * How far the last move of the animal's own walk went over the ground, in blocks; 0 after a
     * move that something else gave it ({@link #isOwnWalk}).
     */
    private double lastWalkMove;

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
        this.otherHerdHoldTicks = 0;
    }

    /**
     * Read-only: the goal of the latest {@link #fallbackRequested}, or {@code null} once no path to
     * it is wanted any more. {@link FallbackBudget} tells a search for this goal from a need walk.
     */
    @Nullable
    BlockPos fallbackGoal() {
        return this.fallbackGoal;
    }

    /** Ticks in a row the guard stopped the animal at blocks (a wall or trunk), in every mode. */
    int wallBlockedTicks() {
        return this.wallBlockedTicks;
    }

    /**
     * Read-only: this tick the member walks its herd fallback path and the mates of its own herd do
     * not stop it (lead decision, playtest 2 fix P8b). An animal of another herd does.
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

    /** The animal for which the guard stopped the body in this tick, or {@code null}. */
    @Nullable
    Body blocker() {
        return this.guardBlocker;
    }

    /** Whether the guard took back a turn in this tick, and the animal stands for it. */
    boolean holdsTurn() {
        return this.turnHeld != null;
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

    // The step onto a fence.

    /**
     * Settles, before the game moves the body, whether this move may step up (D387). Vanilla's step
     * takes a body onto each top that its step height reaches, so a Brachiosaurus would walk over a
     * fence, and a small animal onto one that stands a block lower. The path search plans no such
     * step ({@code FenceAwareNodeEvaluator.canStepTo}), and here the same rule holds for the body:
     * where the way of the move meets such a block ({@link BodyFit#holdsStepStopper}), the step
     * height of this move is 0. The body then slides along the block as along a high wall, so the
     * rule never holds an animal that only passes it.
     *
     * <p>Only the animal's own walk has the rule ({@link #isOwnWalk}).
     *
     * @param mayBeWalk whether the walk can have given the body this move: it is no push by a
     *     piston, no jump, no other move operation and no swim step
     * @param motion the motion of the move
     * @return the answer for the move inside which this one runs, for {@link #endMove}
     */
    boolean beginMove(boolean mayBeWalk, Vec3 motion) {
        boolean refusedBefore = this.refusesStep;
        // The test reads the step height, so the old answer must be gone first.
        this.refusesStep = false;
        this.refusesStep = mayBeWalk && walksItself(motion) && meetsStepStopper(motion);
        return refusedBefore;
    }

    /** Ends a move of the body, also one that failed: {@link #beginMove} gave the answer before. */
    void endMove(boolean refusedBefore) {
        this.refusesStep = refusedBefore;
    }

    /** Whether the move of the body that runs now takes no step up. */
    boolean refusesStep() {
        return this.refusesStep;
    }

    /**
     * Whether this move is one of the animal's own walk ({@link #isOwnWalk}), and notes its way.
     */
    private boolean walksItself(Vec3 motion) {
        double blocks = motion.horizontalDistance();
        boolean isWalk = isOwnWalk(this.dinosaur.zza > 0F, blocks, this.lastWalkMove);
        this.lastWalkMove = isWalk ? blocks : 0;
        return isWalk;
    }

    /**
     * Whether the animal moves itself: it has forward input, or it still glides after its last
     * step. A glide only gets slower. A body that gets faster with no input of its own is pushed or
     * pulled, by a boat, a herd mate or a lead, and steps up as before.
     *
     * @param hasInput whether the animal has forward input in this tick
     * @param blocks how far this move goes over the ground, in blocks
     * @param lastBlocks how far the last move of its own walk went; 0 for none
     */
    static boolean isOwnWalk(boolean hasInput, double blocks, double lastBlocks) {
        return hasInput || blocks < lastBlocks;
    }

    /** Whether a step in this move could take the body onto a block that stops a step. */
    private boolean meetsStepStopper(Vec3 motion) {
        double feetY = this.dinosaur.getY();
        AABB zone =
                BodyFit.boxAt(
                                this.dinosaur,
                                this.dinosaur.getX(),
                                this.dinosaur.getZ(),
                                feetY,
                                feetY + this.dinosaur.maxUpStep())
                        .expandTowards(motion.x, 0, motion.z);
        return BodyFit.of(this.dinosaur)
                .holdsStepStopper((ServerLevel) this.dinosaur.level(), this.dinosaur, zone);
    }

    // The guard of a herd member.

    /** Forgets the stops of the last tick: the animal is in no herd that keeps its spacing now. */
    void clear() {
        this.wallBlockedTicks = 0;
        this.pathHoldTicks = 0;
        this.otherHerdHoldTicks = 0;
        this.guardBlocker = null;
        this.turnHeld = null;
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
     * there braked the body mid-turn; the heading itself was tested free by the masks. It also
     * notes how far the wanted position is, for the guard's look on a path ({@link #lookAhead}),
     * and what it needs for the look at the turn ({@link #holdTurn}).
     *
     * @param yawBefore the yaw before the turn of this tick
     */
    void guardDirection(boolean moves, double moveX, double moveZ, float yawBefore) {
        double yaw = Math.toRadians(this.dinosaur.getYRot());
        this.guardDirX = -Math.sin(yaw);
        this.guardDirZ = Math.cos(yaw);
        double length = Math.sqrt(moveX * moveX + moveZ * moveZ);
        this.wantedDistance = moves ? length : Double.POSITIVE_INFINITY;
        boolean hasWay = moves && length >= MOVE_DIRECTION_EPSILON;
        this.wantedDirX = hasWay ? moveX / length : 0;
        this.wantedDirZ = hasWay ? moveZ / length : 0;
        this.yawBefore = yawBefore;
        if (!hasWay
                || !ContextSteering.facesDirection(
                        this.dinosaur.getYRot(),
                        moveX,
                        moveZ,
                        HerdMoveControl.GUARD_TURN_LIMIT_DEGREES)) {
            return;
        }
        this.guardDirX = this.wantedDirX;
        this.guardDirZ = this.wantedDirZ;
    }

    /**
     * Takes the turn of this tick back when it swings the trunk into another herd animal, on a way
     * that this animal blocks ({@link LevelBodies#turnBlocker}). Before, a body that the guard held
     * on its path went on turning toward its next place, into the mate beside it. The body stands
     * then, and the blocker counts as on its way, so it is asked to make way as in front of it.
     *
     * <p>For a body that turns on the spot only an animal of another herd counts. Without this look
     * it swung its chest into one, and was held there, too near, at the end of the turn.
     *
     * @return the animal in the way, or null when the turn stands
     */
    private @Nullable Body holdTurn(LevelBodies bodies, Body self) {
        boolean hasWay = this.wantedDirX != 0 || this.wantedDirZ != 0;
        if (!hasWay || this.dinosaur.getYRot() == this.yawBefore) {
            return null;
        }
        boolean isOnTheSpot = this.dinosaur.zza <= 0F;
        Body blocker =
                bodies.turnBlocker(
                        self,
                        this.dinosaur.getYRot(),
                        this.wantedDirX,
                        this.wantedDirZ,
                        HerdMoveControl.GUARD_AHEAD,
                        this.ghosting || isOnTheSpot);
        if (blocker != null) {
            this.dinosaur.setYRot(this.yawBefore);
            this.guardDirX = this.wantedDirX;
            this.guardDirZ = this.wantedDirZ;
        }
        return blocker;
    }

    /**
     * The guard (spec): no forward input this tick if the box 0.6 ahead along the real yaw does not
     * fit, or does not stand there (fix P12c, cliff cause 3: {@link BodyFit#canStand}, the centre
     * column rule; a planned drop of up to 3 blocks still stands, and so does a body in water in
     * which it wades), or the trunk 0.6 ahead along the move direction ({@link #guardDirection})
     * comes too near to another herd animal, of this herd or of another one ({@link
     * LevelBodies#blockerAt}). The ground is tested only for a body on the ground that does not
     * swim, and on a vanilla path only while the yaw lags the next node by more than {@link
     * #GUARD_PATH_TRUST_DEGREES} ({@link GroundSupport#guardChecksGround}): the nodes passed the
     * rim rules, so a leader on a rim node or a ridge is never held; a held body keeps turning
     * toward its node and walks on once it faces it, unless the turn swings it into a mate ({@link
     * #holdTurn}). A bank that is too high for the fit test, and not for the step of this body,
     * does not stop it ({@link #stepsUp}). A body that walks along its path is stopped only by a
     * block in the place to which it goes, not by a corner beside its way ({@link #isWayFree}). A
     * swimmer on a path has no guard: at a bank its box touches the ground on which it climbs out,
     * and a mate that stands on the ledge would keep it in the water. Bodies in water push each
     * other apart, also on a fallback path ({@link PassingMates}). The horizontal velocity is cut too: with friction alone
     * a body coasts on 1.2 times its last move (0.24 blocks at the catch-up speed), a good part of
     * the 0.6 the probe looked ahead.
     *
     * @param onPath a vanilla path is in progress (the leader's walks, need walks, fallback paths)
     * @param facesNextNode the yaw is within {@link #GUARD_PATH_TRUST_DEGREES} of the wanted
     *     position
     */
    void guard(
            ServerLevel level,
            DinoGroup group,
            LevelBodies bodies,
            Body self,
            boolean onPath,
            boolean facesNextNode) {
        this.guardBlocker = null;
        this.turnHeld = null;
        this.guardWall = false;
        this.wallOnHeading = false;
        if (onPath && this.control.swims()) {
            this.wallBlockedTicks = 0;
            return;
        }
        if (this.dinosaur.zza <= 0F) {
            this.wallBlockedTicks = 0;
            this.turnHeld = holdTurn(bodies, self);
            this.guardBlocker = this.turnHeld;
            return;
        }
        this.turnHeld = holdTurn(bodies, self);
        double yaw = Math.toRadians(this.dinosaur.getYRot());
        double lookAhead = lookAhead(onPath);
        double aheadX = this.dinosaur.getX() - Math.sin(yaw) * lookAhead;
        double aheadZ = this.dinosaur.getZ() + Math.cos(yaw) * lookAhead;
        boolean clearAhead = isWayFree(level, group.fit(), aheadX, aheadZ, onPath, facesNextNode);
        // Ghosting: on its herd fallback path the body passes the mates of its own herd, and none
        // pushes the other (PassingMates). Bodies along the move direction (P12b), so a turn's yaw
        // does not brake the body for a mate it turns away from.
        Body blocker =
                this.turnHeld != null
                        ? this.turnHeld
                        : bodies.blockerAt(
                                self,
                                this.guardDirX,
                                this.guardDirZ,
                                HerdMoveControl.GUARD_AHEAD,
                                this.ghosting);
        if (blocker != null
                && this.dinosaur.getYRot() == this.yawBefore
                && goesStraightOn(
                        bodies, self, blocker, this.wantedDirX, this.wantedDirZ, this.ghosting)) {
            this.turnHeld = null;
            blocker = null;
        }
        if (!clearAhead || blocker != null) {
            holdBody();
        }
        if (!clearAhead) {
            rememberWall(level, aheadX, aheadZ);
            // Only a stop on the heading that the body walks counts as blocked (playtest 2 fix P8a,
            // geometry cause 4): the guard tests along the yaw, which lags a new heading by up to
            // 30 degrees for about six ticks after a pick (the eased turn, TurnEasing: 2, 4, 6, 8,
            // 6.3, 3.7 degrees), so a stop during the turn (0.3 blocks beside the heading's line)
            // says nothing about the heading. No stop masks a heading: the next evaluation looks at
            // the same place (HerdSteering.pickPastCorners).
            this.wallOnHeading =
                    this.steering.isActive()
                            && ContextSteering.walksHeading(
                                    this.dinosaur.getYRot(), this.steering.heading());
        }
        this.wallBlockedTicks = clearAhead ? 0 : this.wallBlockedTicks + 1;
        this.guardBlocker = blocker;
    }

    /**
     * Whether a body walks on straight ahead past an animal of another herd that holds it ({@link
     * LevelBodies#mayGoStraightOn}). It turned nowhere in this tick: a turn toward its way was
     * taken back ({@link #holdTurn}) or there was none. It turns when it is past. Before, it stood
     * in the lane, and the animals beside it had no room to step aside.
     *
     * @param blocker the animal that holds it
     * @param wayX the direction of the way that it wants to go; both are 0 for none
     * @param wayZ the direction of the way that it wants to go
     * @param passesOwnHerd as for {@link LevelBodies#blockerAt}
     */
    static boolean goesStraightOn(
            LevelBodies bodies,
            Body self,
            Body blocker,
            double wayX,
            double wayZ,
            boolean passesOwnHerd) {
        return blocker.herd() != self.herd()
                && (wayX != 0 || wayZ != 0)
                && bodies.mayGoStraightOn(
                        self, wayX, wayZ, HerdMoveControl.GUARD_AHEAD, passesOwnHerd);
    }

    /**
     * How far ahead the guard looks at the blocks: {@link HerdMoveControl#GUARD_AHEAD}, and on a
     * path no farther than the place to which the animal goes. The path can turn there, at a wall
     * right behind the place, and the body has to come near the middle of the place to go on.
     */
    private double lookAhead(boolean onPath) {
        return onPath
                ? Math.min(HerdMoveControl.GUARD_AHEAD, this.wantedDistance)
                : HerdMoveControl.GUARD_AHEAD;
    }

    /** Gives the body no forward input in this tick, and takes most of its speed. */
    private void holdBody() {
        this.dinosaur.setSpeed(0F);
        Vec3 velocity = this.dinosaur.getDeltaMovement();
        this.dinosaur.setDeltaMovement(
                velocity.x * HerdMoveControl.GUARD_VELOCITY_FACTOR,
                velocity.y,
                velocity.z * HerdMoveControl.GUARD_VELOCITY_FACTOR);
    }

    /** Notes a stop at blocks in this tick, and where the guard looked. */
    private void rememberWall(ServerLevel level, double aheadX, double aheadZ) {
        this.guardWall = true;
        this.guardWallTick = level.getGameTime();
        this.guardWallX = aheadX;
        this.guardWallY = this.dinosaur.getY();
        this.guardWallZ = aheadZ;
    }

    /**
     * Whether a herd member can go on to a place ahead: the box must fit there, and (fix P12c)
     * stand unless {@link GroundSupport#guardChecksGround} exempts this tick.
     *
     * <p>A body that faces the next place of its path goes on also where its box ahead does not
     * fit, as long as it fits at that place. Such a body cuts a corner, or it goes through a door
     * with a hair of room beside the panel, and the game moves it along what it touches, as it
     * moves an animal with no herd. The search tested the place, and a block that somebody sets
     * there later stops the body.
     */
    private boolean isWayFree(
            ServerLevel level,
            BodyFit fit,
            double x,
            double z,
            boolean onPath,
            boolean facesNextNode) {
        double feetY = this.dinosaur.getY();
        if (fit.fits(level, this.dinosaur, x, feetY, z)) {
            boolean isGrounded = this.dinosaur.onGround() && !this.control.swims();
            return !GroundSupport.guardChecksGround(isGrounded, onPath, facesNextNode)
                    || (fit.canStand(level, this.dinosaur, x, feetY, z, this.steering.footing())
                            && !fit.isBurningAt(level, this.dinosaur, x, feetY, z));
        }
        return stepsUp(level, fit, x, z)
                || (onPath && facesNextNode && fitsAtNextPlace(level, fit));
    }

    /**
     * Whether the body fits at the place to which it goes: the point to which the navigation leads
     * it, which lies beside the panel at an open door, or else the next place of its path.
     */
    private boolean fitsAtNextPlace(ServerLevel level, BodyFit fit) {
        if (fitsOrStepsUp(level, fit, this.control.getWantedX(), this.control.getWantedZ())) {
            return true;
        }
        Path path = this.dinosaur.getNavigation().getPath();
        if (path == null || path.isDone()) {
            return false;
        }
        Vec3 next = path.getNextEntityPos(this.dinosaur);
        return fitsOrStepsUp(level, fit, next.x, next.z);
    }

    private boolean fitsOrStepsUp(ServerLevel level, BodyFit fit, double x, double z) {
        return fit.fits(level, this.dinosaur, x, this.dinosaur.getY(), z)
                || stepsUp(level, fit, x, z);
    }

    /**
     * Whether the body steps onto what is ahead, after {@link BodyFit#fits} found no room at its
     * own height and one block up: the box is free at the step height of this body or one block
     * below that, and nothing there stops the step, as a fence does. Only a body with a step above
     * one block has this second try, such as a grown Brachiosaurus.
     */
    private boolean stepsUp(ServerLevel level, BodyFit fit, double x, double z) {
        double step = this.dinosaur.maxUpStep();
        double feetY = this.dinosaur.getY();
        return step > BodyFit.STEP_HEIGHT
                && fit.fits(level, this.dinosaur, x, feetY + step - BodyFit.STEP_HEIGHT, z)
                && !fit.holdsStepStopper(
                        level,
                        this.dinosaur,
                        BodyFit.boxAt(this.dinosaur, x, z, feetY, feetY + step));
    }

    /**
     * Whether the path in progress is the herd fallback path the follower asked for ({@link
     * #fallbackGoal}: the path's own target tells it from a need walk or a journey walk), with the
     * goal's bookkeeping: it is dropped when another path replaced the fallback, or when the walk
     * ended (done, failed, or stopped by {@link #holdPath}: no walk target is wanted any more).
     * Settled once per tick, before the guard ({@link #ghosting}).
     *
     * <p>Vanilla moves the target of a search up or down in its column to the ground ({@code
     * GroundPathNavigation.findSurfacePosition}), so only the columns of the two are compared.
     */
    private boolean onFallbackPath() {
        if (this.fallbackGoal == null) {
            return false;
        }
        Path path = this.dinosaur.getNavigation().getPath();
        boolean inProgress = this.dinosaur.getNavigation().isInProgress() && path != null;
        if (inProgress
                ? !isInOneColumn(this.fallbackGoal, path.getTarget())
                : !BrainUtil.hasMemory(this.dinosaur, MemoryModuleType.WALK_TARGET)) {
            this.fallbackGoal = null;
            return false;
        }
        return inProgress;
    }

    /** Whether two places lie one above the other. */
    static boolean isInOneColumn(BlockPos a, BlockPos b) {
        return a.getX() == b.getX() && a.getZ() == b.getZ();
    }

    /**
     * Playtest 2 fix P8a (geometry cause 3): a vanilla path the guard holds has no exit of its own.
     * Vanilla's stuck detection and node timeout scale by {@code getSpeed()}, which the guard sets
     * to 0, so they never fire, and only the walk behaviour's run limit (150-249 ticks) ended the
     * walk. A <b>herd fallback path</b> ({@link #onFallbackPath}; need walks and journey walks keep
     * vanilla's exit) held {@link #PATH_HOLD_TICKS} ticks in a row at blocks (herd mates never hold
     * it: {@link #ghosting}), or {@link #OTHER_HERD_HOLD_TICKS} ticks at an animal of another herd,
     * while the body faces its next node ({@link ContextSteering#facesDirection}: turning ticks do
     * not count), is stopped: the walk behaviour ends on {@code isDone()}, the walk target is
     * cleared, and the follower's stuck rule re-plans from where the body stands. The member's
     * fallback cooldown restarts ({@link FallbackBudget#holdEnded}), so it does not ask for the
     * same path again at once. The leader never walks fallback paths; its blocker steps aside
     * instead ({@link CrowdRelief#makeWay}).
     */
    void holdPath(ServerLevel level, DinoGroup group) {
        // Mates of its own herd do not hold a fallback path, so a blocker is of another one.
        boolean isHeldAtBlocks = this.ghosting && this.guardWall;
        boolean isHeldByHerd = this.ghosting && this.guardBlocker != null;
        this.pathHoldTicks = isHeldAtBlocks ? this.pathHoldTicks : 0;
        this.otherHerdHoldTicks = isHeldByHerd ? this.otherHerdHoldTicks : 0;
        if (!isHeldAtBlocks && !isHeldByHerd) {
            return;
        }
        Path path = this.dinosaur.getNavigation().getPath();
        Vec3 next = path.getNextEntityPos(this.dinosaur);
        boolean isTurnHeld = this.turnHeld != null;
        if (!isTurnHeld
                && !ContextSteering.facesDirection(
                        this.dinosaur.getYRot(),
                        next.x - this.dinosaur.getX(),
                        next.z - this.dinosaur.getZ())) {
            // Still turning toward the node: the guard stop was on the arc, not a hold on the path.
            // The count waits. A turn that is held gets no further, so it counts.
            return;
        }
        this.pathHoldTicks += isHeldAtBlocks ? 1 : 0;
        this.otherHerdHoldTicks += isHeldByHerd ? 1 : 0;
        if (this.pathHoldTicks >= PATH_HOLD_TICKS
                || this.otherHerdHoldTicks >= OTHER_HERD_HOLD_TICKS) {
            this.pathHoldTicks = 0;
            this.otherHerdHoldTicks = 0;
            this.fallbackGoal = null;
            this.dinosaur.getNavigation().stop();
            group.fallbacks().holdEnded(this.dinosaur.getUUID(), level.getGameTime());
        }
    }
}
