package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import java.util.UUID;
import net.dumbcode.projectnublar.api.dinosaur.WaterMotion.Mode;
import net.dumbcode.projectnublar.entity.dinosaur.DinoBodyRotationControl;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.LabHatchling;
import net.dumbcode.projectnublar.entity.dinosaur.LeafShapes;
import net.dumbcode.projectnublar.entity.dinosaur.ai.LedgeSwimmer;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.LevelBodies.Body;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Vanilla movement plus the mod's own layer, for every dinosaur, and the herd's per-tick layer for a member
 * of a herd (spec: redesign, "Context steering" and "Guard"). It keeps the order of the tick and passes the
 * work on to its parts. The order of one tick (F2.2):
 * <ol>
 *   <li>a running operation ({@link BodyOperations}), and then nothing else;</li>
 *   <li>the edge of the home of a lab hatchling, and the climb out of the water that a path starts;</li>
 *   <li>the intent: a path, else crowd relief ({@link CrowdRelief}), else steering ({@link HerdSteering}); each
 *       gives a point and a wanted speed;</li>
 *   <li>the turn to that point ({@link TurnGate}): slower, on the spot, or backward out of a lane. A hunter with no
 *       point turns to the prey beside it;</li>
 *   <li>the brake before a bend, and the step to the speed of this tick ({@link SpeedStep});</li>
 *   <li>vanilla turns the body and sets the forward input;</li>
 *   <li>the guard ({@link BodyGuard}), which can only lower the speed;</li>
 *   <li>the look whether blocks hold the animal, and what it does to get free ({@link StuckLadder}). One of its
 *       rungs gives the point of step 3 instead of the path.</li>
 * </ol>
 * What the herd layer adds:
 * <ul>
 *   <li><b>Stop</b>: no wanted position; vanilla sets no forward input.</li>
 *   <li><b>Steer</b> ({@link #steerTo}): once per cadence (see {@link HerdSteering#EVALUATE_EVERY_TICKS}; the first
 *       evaluation is staggered by entity id, and a member the herd's cap of
 *       {@link DinoGroup#MAX_EVALUATIONS_PER_TICK} refused stays due) the 12 headings of
 *       {@link ContextSteering} are scored. A heading is masked when the movement box cannot stand
 *       {@link HerdSteering#PROBE_NEAR} blocks ahead ({@link BodyFit}: fit, ground, hazards), when it would bring the
 *       trunk too near to another herd animal, of this herd or of another one, within 10 ticks
 *       ({@link LevelBodies}), or, for the heading that would be
 *       picked, when the body cannot stand where the guard looks (the near probe misses a corner). The previous heading
 *       and the {@link HerdSteering#DEEP_PROBES} best open headings are also probed {@link HerdSteering#PROBE_MID} (mask) and
 *       {@link HerdSteering#PROBE_FAR} (danger) blocks ahead; the other open headings are not probed and count as
 *       masked. Between evaluations the last heading is kept.</li>
 *   <li><b>Path</b>: navigation sets the wanted position (the leader, fallback paths, needs). Navigation
 *       always wins over steering.</li>
 *   <li><b>Unstack</b> and <b>side step</b> (spec "Spacing and stacking", Review Focus 7): a member inside
 *       the hard minimum of an animal to which it yields ({@link HerdSpacing#yields}) steers away ({@link CrowdRelief#updateUnstack}); a standing member a walker's
 *       guard stopped at or yielded to ({@link CrowdRelief#makeWay}, playtest 2 fix P8b: the spec's "leader blocked"
 *       for every walker, {@link HerdSpacing#asksToMakeWay}), or one in the leader's line at a journey
 *       start, steps out of the line ({@link #requestSideStepOutOf}). Both run through the same steering and take
 *       priority over the follower's {@link #steerTo} for their duration ({@link #stopSteering} leaves them
 *       alone); a path still wins, but not over a step out of the way of another herd
 *       ({@link CrowdRelief#stepsOffPath}).</li>
 *   <li><b>Ghosting</b> (lead decision, playtest 2 fix P8b): while the member walks a herd fallback path
 *       ({@link #ghosting}), the mates of its own herd do not stop it: the guard tests blocks and the
 *       animals of other herds only, and on land it and its mates do not push each other
 *       ({@link PassingMates}). An unstack is not armed meanwhile, nor for
 *       {@link BodyGuard#GHOST_GRACE_TICKS} after.</li>
 *   <li><b>Move operation</b> (F2.1, row B20b, {@link #request}): while a {@link MoveOperation}
 *       runs, this control only asks it for the motion of the tick, and {@code Dinosaur.travel}
 *       moves the body by it. Everything above waits.</li>
 *   <li><b>Way out of the water</b> (F2.1, {@link BodyOperations#climbOnPath}): a swimmer whose path goes on over
 *       a ledge, or over a high shelf under water, kicks itself onto it. The guard does not hold a
 *       swimmer on a path.</li>
 * </ul>
 * The least gap to every herd animal is the tight one ({@link HerdSpacing#TIGHT_GAP}) while either body
 * stands in tight ground: side room across the body under {@link HerdSpacing#tightThreshold}, measured here
 * ({@link #tightGround}, re-measured once the body has moved {@link TightGround#TIGHT_REFRESH_DISTANCE}, never per
 * probe) and carried in the snapshot of the level ({@link LevelBodies}), so the masks, the guard,
 * the unstack and the side-step clearance all keep one rule.
 * After vanilla has turned the body (at most the animal's own top turn per tick, eased in and out:
 * {@link TurnEasing}) and set the forward input, the <b>guard</b> tests the movement box {@link #GUARD_AHEAD} blocks ahead along the real
 * body yaw, and the members' hard minimums the same distance ahead along the move direction (playtest 4 fix
 * P12b: a turn's yaw no longer brakes; {@link #GUARD_TURN_LIMIT_DEGREES}), in every
 * mode: if it does not fit, or it does not stand there (fix P12c: a drop past the rim, {@link GroundSupport#standTop};
 * not while the body walks a vanilla path facing its next node, {@link GroundSupport#guardChecksGround}), or it
 * enters a member's hard minimum, the forward input is 0 for this tick and
 * the horizontal velocity is cut to {@link #GUARD_VELOCITY_FACTOR} of itself (vanilla friction alone would
 * let the body coast on 1.2 times its last move: 0.24 blocks at the catch-up speed, {@link GroundSpeed}).
 * Speeds: the ground speed is quadratic in the modifier ({@link GroundSpeed}: 0.050 blocks per tick at the
 * graze speed 0.6, 0.088 at the journey speed 0.8, 0.20 at the catch-up speed 1.2); the slow-down factors
 * act on the ground speed, and no wanted speed, steered or on a path, is below {@link GroundSpeed#minWalkModifier}
 * (the walk animation's floor for the animal's own speed, {@link #setWantedPosition}). So spacing (T4) and
 * fitting (T8) hold between evaluations and on vanilla paths too. While steering, a guard stop at blocks counts as a blocked tick (lead decision 14:
 * blocked by blocks is stuck), so a corner the probes miss still leads to a fallback path. A fallback path the
 * guard holds for {@link BodyGuard#PATH_HOLD_TICKS} is stopped ({@link BodyGuard#holdPath}): vanilla's own stuck detection is
 * blind while the guard keeps the speed at 0. Herd work is timed.
 * <p>
 * Playtest 4 fix P12b: a walker closing on a moving herd mate ahead matches its speed early and smoothly
 * ({@link ContextSteering#matchedSpeed}, in the member masks and every tick), instead of running into the
 * mask and the guard. An animal that sits down or rests ({@link #lyingDown}) stands still: no steering, no
 * override, speed 0; crowding never gets it up, and herd mates walk round it as round any standing body. Only
 * the leader's make-way ask gets a resting member up, after its sit-down phase ({@link #askToMakeWay}).
 */
public class HerdMoveControl extends MoveControl implements LedgeSwimmer {

    /** The guard tests the box this far ahead along the body yaw (spec: 0.6). */
    static final double GUARD_AHEAD = 0.6D;
    /** When the guard fires, the body keeps this fraction of its horizontal velocity. */
    static final double GUARD_VELOCITY_FACTOR = 0.2D;
    /**
     * Playtest 4 fix P12b (motion cause 3): the guard's member test looks along the move direction (toward the
     * wanted position: the steering heading or the next path node) while the yaw is within this many degrees
     * of it, so the yaw sweeping through a 30-degree heading change no longer brakes the body mid-turn. In a
     * larger turn the body arcs far off its heading, so the test looks along the yaw as before.
     * <p>
     * Trade-off (fix round 1, accepted): within this limit the member test looks along the move direction
     * while the body moves along its yaw, so up to about 0.42 blocks of the real path (0.6 x sin 45) beside
     * the tested point go untested at {@link #GUARD_AHEAD}; the masks tested the heading itself. Beyond the
     * limit the yaw test still brakes the body mid-turn.
     */
    static final double GUARD_TURN_LIMIT_DEGREES = 45D;
    /**
     * An animal whose point lies at most this far beside its heading walks on; with more it turns first or slows
     * down ({@link TurnGate}). In degrees (start value).
     */
    public static final double TURN_DEGREES = 15D;
    /** No bend on the way asks for a lower speed ({@link #walkOnPath}). */
    private static final double NO_BEND = Double.POSITIVE_INFINITY;

    private final Dinosaur dinosaur;
    private final BodyOperations bodyOperations;
    private final HerdSteering herdSteering;
    private final BodyGuard bodyGuard;
    private final TightGround tightGround;
    /** See {@link #setInFile}. */
    private boolean isInFile;
    private final CrowdRelief crowdRelief;
    private final TurnGate turnGate;
    /** How the animal gathers speed and slows down. */
    private final SpeedStep speedStep = new SpeedStep();
    /** Something else moved or stopped the body in the last tick ({@link #holdInput}). */
    private boolean isInputHeld;
    /** The stand and fit tests of this animal while it has no herd ({@link BodyFit#of}). */
    private final BodyFit ownFit = new BodyFit();
    private long lastProgressTick;
    /** Of the wanted position: the speed modifier at which the animal still gets round the next bends. */
    private double bendModifier = NO_BEND;
    /** Of the wanted position: the animal would go on over an edge or into a hazard while it turns to it. */
    private boolean isDangerAhead;
    /** A wall stands on the curve of the turn ({@link #closeCurve}). */
    private boolean isCurveClosed;
    /** The place for which the animal turns to the wanted position ({@link #aimFor}). */
    private double goalX;
    private double goalZ;
    private double goalReach;
    /** For how many ticks in a row the animal has been swimming. */
    private int swimTicks;
    /** The last speed modifier above 0 that a walk asked for, before a turn or a bend lowered it. */
    private double wantedModifier = 1D;
    /** What the animal does when blocks hold it. */
    private final StuckLadder stuckLadder;
    /** What the animal does when it and others hold each other. */
    private final HoldRing holdRing;

    /** How far a stuck animal has come in its tries to get free ({@link StuckLadder}). */
    public enum StuckRung {
        /** It is not stuck. */
        NONE,
        /** It has asked a new path round the place that held it. */
        NEW_PATH,
        /** It walks in the direction with the longest free way, or it did. */
        FREE_WAY,
        /** It was set on the nearest free spot, or found none, and waits. */
        SNAP
    }

    /** What the herd layer is doing with the body this tick, for the debug visuals ({@link #debugState}). */
    enum DebugState {
        /** Walking a heading, or standing at its target. */
        WALKING,
        /** Standing on purpose: held back (speed 0) or yielding to members. */
        WAITING,
        /**
         * Held by a lower-ranked standing herd mate it asks to make way
         * ({@link CrowdRelief#makeWay}), on a heading or yielding.
         */
        ASKING,
        /** Stopped by blocks: every heading masked, or the guard stopped the body at blocks this tick. */
        BLOCKED
    }

    public HerdMoveControl(Dinosaur dinosaur) {
        super(dinosaur);
        this.dinosaur = dinosaur;
        this.bodyOperations = new BodyOperations(dinosaur, this);
        this.herdSteering = new HerdSteering(dinosaur, this);
        this.bodyGuard = new BodyGuard(dinosaur, this, this.herdSteering);
        this.tightGround = new TightGround(dinosaur);
        this.crowdRelief = new CrowdRelief(
                dinosaur, this, this.herdSteering, this.bodyGuard, this.tightGround);
        this.turnGate = new TurnGate(dinosaur, this);
        this.stuckLadder = new StuckLadder(dinosaur, this, this.herdSteering, this.bodyGuard);
        this.holdRing = new HoldRing(dinosaur, this);
    }

    /**
     * Asks for the body for some ticks (row B20b), see {@link BodyOperations#request}. While the
     * operation runs, only its move moves the body.
     *
     * @param operation the operation, not {@code NONE}
     * @param move the move that starts; not used when the same operation runs already
     * @return {@code true} if the operation runs now. {@code false} if another one runs, or if it
     *     is not open to this animal
     */
    public boolean request(MoveOperation operation, BodyMove move) {
        boolean runs = this.bodyOperations.request(operation, move);
        if (runs && operation == MoveOperation.REVERSE) {
            this.turnGate.noteReverse();
        }
        return runs;
    }

    /** Ends an operation, if it is the one that runs. */
    public void end(MoveOperation operation) {
        this.bodyOperations.end(operation);
    }

    /** Returns the operation that owns the body, {@code NONE} for none. */
    public MoveOperation moveOperation() {
        return this.bodyOperations.moveOperation();
    }

    /**
     * Asks the running operation for its motion of this control tick
     * ({@link BodyOperations#chooseOperationMotion}).
     */
    boolean chooseOperationMotion() {
        return this.bodyOperations.chooseOperationMotion();
    }

    /**
     * Returns the motion that the running operation chose in this tick's control tick, {@code null}
     * for none, and forgets it: one motion moves the body once. {@code Dinosaur.travel} calls it.
     */
    public @Nullable Vec3 takeOperationMotion() {
        return this.bodyOperations.takeOperationMotion();
    }

    /**
     * Lets the running operation look at the body after {@code Dinosaur.travel} moved it, and ends
     * the operation if it is done.
     */
    public void afterOperationMove() {
        this.bodyOperations.afterOperationMove();
    }

    /**
     * Before the game moves the body: settles whether this move may step up
     * ({@link BodyGuard#beginMove}). A push by a piston, a jump, another move operation and a swim
     * step keep the step of the animal, and so does every move on a client. {@code Dinosaur.move}
     * calls it.
     *
     * @return the answer for the move inside which this one runs, for {@link #endMove}
     */
    public boolean beginMove(MoverType type, Vec3 motion) {
        boolean mayBeWalk =
                type == MoverType.SELF
                        && !this.mob.level().isClientSide()
                        && this.operation != Operation.JUMPING
                        && moveOperation() == MoveOperation.NONE
                        && !swims();
        return this.bodyGuard.beginMove(mayBeWalk, motion);
    }

    /** After the game moved the body, or failed to: {@link #beginMove} gave the answer before. */
    public void endMove(boolean refusedBefore) {
        this.bodyGuard.endMove(refusedBefore);
    }

    /** Whether the move of the body that runs now takes no step up. */
    public boolean refusesStep() {
        return this.bodyGuard.refusesStep();
    }

    /** Whether the animal swims now; an animal that wades does not. */
    boolean swims() {
        return this.dinosaur.waterMode() == Mode.SWIM;
    }

    @Override
    public int swimTicks() {
        return this.swimTicks;
    }

    @Override
    public @Nullable Path findPathToLedge() {
        return this.bodyOperations.findPathToLedge();
    }

    /**
     * Steer toward (x, z) at the speed modifier {@code speed} until {@link #stopSteering}. Called every tick
     * by the follower behaviour. Speed 0 means "wait where you stand" (counts as waiting).
     */
    public void steerTo(double x, double z, double speed) {
        this.herdSteering.steerTo(x, z, speed);
    }

    /** Whether the animal lets a mate pass that asked it aside ({@link CrowdRelief#letsMatePass}). Public for GameTests. */
    public boolean letsMatePass() {
        return this.crowdRelief.letsMatePass();
    }

    /** Ends a side step for a follower that passes ({@link CrowdRelief#endMakingWay}). */
    void endMakingWay(DinoGroup group) {
        this.crowdRelief.endMakingWay(group);
    }

    /** Steers back to make room for a mate ({@link HerdSteering#stepBackTo}). */
    void stepBackTo(double x, double z, double speed) {
        this.herdSteering.stepBackTo(x, z, speed);
    }

    /**
     * The follower no longer wants to steer; an unstack or side step that runs goes on
     * ({@link HerdSteering#stopSteering}).
     */
    public void stopSteering() {
        this.herdSteering.stopSteering();
    }

    /** Whether the animal walks, runs or rolls out, and nobody drags or pushes it. */
    boolean movesItself() {
        return this.speedStep.isMoving();
    }

    /** {@code true} while an unstack or side step moves the animal instead of follower steering. */
    boolean overriding() {
        return this.crowdRelief.overriding();
    }

    /**
     * {@code true} while the herd layer moves the animal ({@link HerdSteering#isSteering}). Read by
     * the stamina rule in {@code Dinosaur} (such moves are self-propelled).
     */
    public boolean isSteering() {
        return this.herdSteering.isSteering();
    }

    /**
     * {@code true} only while something means to move the body (a path in progress, a wanted position,
     * {@link #isSteering}, or a run beside its prey, {@link SpeedStep#runsBesidePrey}) <b>and</b> the body
     * moves ({@link GroundSpeed#moving}: the stored velocity above the walking threshold). The stamina rule in {@code Dinosaur} drains on this (playtest 2 fix P8a, traffic
     * cause R6): a body the guard holds (speed 0, velocity cut each tick) stops counting within a tick, so a
     * jammed member does not tire and lie down in the jam; a shove from a herd mate is velocity without
     * intent and does not count either.
     */
    public boolean isSelfPropelled() {
        boolean intends = this.mob.getNavigation().isInProgress() || hasWanted() || isSteering()
                || this.speedStep.runsBesidePrey() || this.stuckLadder.leadsWalk();
        Vec3 velocity = this.mob.getDeltaMovement();
        // zza is last tick's forward input after the guard: 0 for a held body, so a shove while held is no drain.
        return intends && this.mob.zza > 0F && GroundSpeed.moving(velocity.x, velocity.z);
    }

    /**
     * The follower asks for a fallback path to {@code goal}
     * ({@link BodyGuard#fallbackRequested}). Public for GameTests.
     */
    public void fallbackRequested(BlockPos goal) {
        StuckLadder.logEpisode(this.dinosaur, "gets a herd path to " + goal);
        this.bodyGuard.fallbackRequested(goal);
    }

    /** Read-only: the goal of the fallback path that is asked for or walked ({@link BodyGuard#fallbackGoal}). */
    @Nullable BlockPos fallbackGoal() {
        return this.bodyGuard.fallbackGoal();
    }

    /** Whether steering takes water in which the animal swims for a way ({@link HerdSteering#setSwimAllowed}). */
    void setSwimAllowed(boolean allowed) {
        this.herdSteering.setSwimAllowed(allowed);
    }

    /**
     * Whether the animal follows in single file: the trail right ahead has room for one ({@link TravelFollow}). It
     * keeps the tight gap to its mates then, also before the narrow place, where the ground beside it is still open.
     * With the open gap a herd that wants to go in blocks its own way. It counts for the distances between animals only:
     * the turn and the brake before a bend go by the real ground ({@link #tightGround}).
     */
    void setInFile(boolean isInFile) {
        this.isInFile = isInFile;
    }

    boolean isInFile() {
        return this.isInFile;
    }

    /** The mate for which the steering stands, because it closes every way ({@link HerdSteering#yieldBlocker}); or null. */
    @Nullable UUID yieldBlocker() {
        return this.herdSteering.yieldBlocker();
    }

    /**
     * Whether another herd animal stops this one on its way in this tick ({@link BodyGuard#blocker}). Not while a
     * move operation has the body: the guard does not run then, and its last answer is old. An animal that waits
     * with its reverse for a mate behind it is still held.
     */
    boolean isHeldByAnimal() {
        return this.bodyGuard.blocker() != null && moveOperation() == MoveOperation.NONE;
    }

    /** Returns the animal that stops this one on its way in this tick, or that closes every way; or null. */
    private @Nullable UUID holder() {
        Body ahead = this.bodyGuard.blocker();
        if (ahead != null) {
            return ahead.id();
        }
        boolean isStopped = this.herdSteering.isActive() && heading() == ContextSteering.STOP;
        return isStopped ? yieldBlocker() : null;
    }

    HoldRing holdRing() {
        return this.holdRing;
    }

    /**
     * Playtest 4 fix P12b (lead decision): {@code true} while the animal sits down (the ~69-tick sit phase of
     * {@code Rest}) or rests. It then stands still: the move control holds speed 0 and runs no steering or
     * override, and crowding never clears its rest state (herd mates walk round it as round any standing body;
     * only the leader's make-way ask gets a resting member up, {@link #askToMakeWay}).
     * <p>
     * The hold ({@link #tick}) is a deliberate rule outside {@link HerdSpacing#applies} (fix round 1 ruling):
     * it runs for every dinosaur, in a herd or not, because an animal that lies down must not walk. The
     * spacing switch still gates all herd work (steering, guard, unstack, side steps).
     */
    boolean lyingDown() {
        return this.dinosaur.isSitting() || this.dinosaur.isResting();
    }

    /** {@code true} if the animal stood this tick on purpose ({@link HerdSteering#isWaiting}). */
    public boolean isWaiting() {
        return this.herdSteering.isWaiting();
    }

    /**
     * Ticks in a row that steering stood because of blocks, not members
     * ({@link HerdSteering#blockedTicks}).
     */
    public int blockedTicks() {
        return this.herdSteering.blockedTicks();
    }

    /**
     * {@code true} while steering has stood too long for members
     * ({@link HerdSteering#yieldTimedOut}).
     */
    public boolean yieldTimedOut() {
        return this.herdSteering.yieldTimedOut();
    }

    /** Game time of the last progress, wait or path move. Public for GameTests. */
    public long lastProgressTick() {
        return this.lastProgressTick;
    }

    void markProgress(long gameTime) {
        this.lastProgressTick = gameTime;
    }

    /** Ticks in a row the guard stopped the animal at blocks (a wall or trunk), in every mode. Public for GameTests. */
    public int wallBlockedTicks() {
        return this.bodyGuard.wallBlockedTicks();
    }

    /**
     * Read-only, for {@code HerdDebugVisuals}: what the herd layer does with the body, or {@code null} while
     * it does nothing (no steering request, no unstack, no side step: a path or idling moves the animal). A
     * guard stop at blocks shows as blocked whatever the heading; a hold by a lower-ranked standing member
     * (the make-way count runs) shows as asking; a stop pick is waiting when steering counted it as such,
     * blocked otherwise; a body that has arrived (stop pick, nothing counted) walks.
     */
    @Nullable DebugState debugState() {
        if (!this.herdSteering.isActive()) {
            return null;
        }
        if (this.bodyGuard.isWall()
                || heading() == ContextSteering.STOP && !isWaiting() && blockedTicks() > 0) {
            return DebugState.BLOCKED;
        }
        if (this.crowdRelief.isAsking()) {
            return DebugState.ASKING;
        }
        return isWaiting() ? DebugState.WAITING : DebugState.WALKING;
    }

    /** Read-only: this tick the member walks its herd fallback path and the mates of its own herd do not stop it (lead decision, playtest 2 fix P8b). */
    boolean ghosting() {
        return this.bodyGuard.ghosting();
    }

    /**
     * {@code true} while the member ghosts, or shortly after ({@link BodyGuard#ghostExempt}).
     * Public for GameTests.
     */
    public boolean ghostExempt() {
        return this.bodyGuard.ghostExempt();
    }

    /** {@code true} while something means to move the body ({@link HerdSteering#wantsToMove}). */
    boolean wantsToMove() {
        return this.herdSteering.wantsToMove() || this.stuckLadder.leadsWalk();
    }

    /**
     * Whether the ground across this body was tight at the last measure
     * ({@link TightGround#tightGround}). Public for GameTests.
     */
    public boolean tightGround() {
        return this.tightGround.tightGround();
    }

    /**
     * Read-only: a side step is in progress, its wait through a get-up included
     * ({@link CrowdRelief#sideStepping}). Public for GameTests.
     */
    public boolean sideStepping() {
        return this.crowdRelief.sideStepping();
    }

    /**
     * Read-only: the animal steers away from a mate that stands too near
     * ({@link CrowdRelief#updateUnstack}). Public for GameTests.
     */
    public boolean unstacking() {
        return this.crowdRelief.unstacking();
    }

    /** Read-only: the heading index steering walks, or {@link ContextSteering#STOP}. */
    int heading() {
        return this.herdSteering.heading();
    }

    /**
     * Read-only: x of the latest steering target (meaningful while {@link #debugState} is not
     * {@code null}).
     */
    double lastTargetX() {
        return this.herdSteering.lastTargetX();
    }

    /** Read-only: z of the latest steering target. */
    double lastTargetZ() {
        return this.herdSteering.lastTargetZ();
    }

    /** Read-only: game time of the guard's latest stop at blocks, {@link DinoGroup#UNSET} if it never stopped at blocks. */
    long guardWallTick() {
        return this.bodyGuard.guardWallTick();
    }

    /** Read-only: x of the guard's test point at its latest stop at blocks (the box's bottom centre). */
    double guardWallX() {
        return this.bodyGuard.guardWallX();
    }

    /** Read-only: feet height of the guard's test at its latest stop at blocks. */
    double guardWallY() {
        return this.bodyGuard.guardWallY();
    }

    /** Read-only: z of the guard's test point at its latest stop at blocks. */
    double guardWallZ() {
        return this.bodyGuard.guardWallZ();
    }

    /**
     * Spec "Leader blocked" and Review Focus 7: step to (x, z), beside the leader's line
     * ({@link CrowdRelief#requestSideStep}).
     */
    public void requestSideStep(double x, double z) {
        this.crowdRelief.requestSideStep(x, z);
    }

    /**
     * Step out of the line through (lineX, lineZ) along the unit direction (dirX, dirZ), until the
     * body is {@code clear} beside the line ({@link CrowdRelief#requestSideStepOutOf}).
     *
     * @return {@code false} if the body already stands {@code clear} beside the line (nothing
     *     requested)
     */
    public boolean requestSideStepOutOf(
            double lineX, double lineZ, double dirX, double dirZ, double clear) {
        return this.crowdRelief.requestSideStepOutOf(lineX, lineZ, dirX, dirZ, clear);
    }

    /**
     * A walker held by this standing member asks it to step out of its line
     * ({@link CrowdRelief#askToMakeWay}).
     *
     * @return {@code true} if a side step was requested
     */
    boolean askToMakeWay(long now, CrowdRelief.MakeWayAsk ask) {
        return this.crowdRelief.askToMakeWay(now, ask);
    }

    /** The stand and fit tests of this animal while it has no herd. Read them through {@link BodyFit#of}. */
    BodyFit ownFit() {
        return this.ownFit;
    }

    /**
     * How the animal takes the turn to its point ({@link TurnGate}). It turns on the spot or walks backward on
     * purpose, so an animal that does one of the two is not stuck.
     */
    TurnGate.Verdict turnVerdict() {
        return this.turnGate.verdict();
    }

    /**
     * Whether the animal turns on the spot or backs out of a lane for its turn. It makes no way to its point then,
     * and it is not stuck: a clock that ends the path of an animal that gets no further must not count this time.
     */
    public boolean turnsOnPurpose() {
        TurnGate.Verdict verdict = turnVerdict();
        return verdict == TurnGate.Verdict.STEP_TURN || verdict == TurnGate.Verdict.REVERSE;
    }

    /** Whether the animal has a part of its turn to its point left, on a curve or on the spot. */
    public boolean isInTurn() {
        return turnVerdict() != TurnGate.Verdict.WALK;
    }

    /**
     * Whether the animal is in a turn that still has its time, on a curve or on the spot ({@link TurnGate#isTurning}).
     * A clock for an animal that gets no further must not count this time.
     */
    public boolean isTurning() {
        return this.turnGate.isTurning();
    }

    /**
     * Returns what the animal does to get free of the blocks that hold it, {@code NONE} while they do not. Public
     * for GameTests.
     */
    public StuckRung stuckRung() {
        return this.stuckLadder.rung();
    }

    /** Returns the last speed modifier above 0 that a walk asked for; a turn and a bend do not lower it. */
    double wantedModifier() {
        return this.wantedModifier;
    }

    /** Returns the ground speed that {@link #wantedModifier} gives this animal, in blocks per tick. */
    public double wantedPace() {
        return GroundSpeed.groundSpeed(
                this.wantedModifier, this.mob.getAttributeValue(Attributes.MOVEMENT_SPEED));
    }

    /**
     * Sets the animal down at a place, where it stands still at first. Only for the last rung of the
     * {@link StuckLadder}: nothing else moves an animal that it does not walk.
     */
    void setDown(Vec3 feet) {
        this.mob.setPos(feet);
        this.mob.setDeltaMovement(Vec3.ZERO);
        holdInput();
    }

    /**
     * Moves the animal for one tick, in the order of the class comment. A move operation that runs has the
     * tick for itself ({@link #request}). Else first the one check of a lone lab hatchling's home
     * ({@link LabHatchling#blocksMove}): every walk of a dinosaur sets a wanted position of this control, so here a
     * walk target, a path in use and a direct steering call all stop at the edge.
     */
    @Override
    public void tick() {
        this.swimTicks = swims() ? this.swimTicks + 1 : 0;
        if (chooseOperationMotion()) {
            holdInput();
            return;
        }
        // Not while it waits: the old point of a walk that ended is no move, and it would stop each new path, also the
        // way home.
        if (this.operation != Operation.WAIT
                && LabHatchling.blocksMove(this.dinosaur, this.getWantedX(), this.getWantedZ())) {
            stopAtHomeEdge();
            return;
        }
        this.bodyOperations.climbOnPath();
        if (chooseOperationMotion()) {
            holdInput();
            return;
        }
        ServerLevel level = (ServerLevel) this.mob.level();
        long start = System.nanoTime();
        Profiler.get().push("herdMove");
        walk(level);
        Profiler.get().pop();
        HerdTimings.record(level.getGameTime(), System.nanoTime() - start);
    }

    /** Steps 3 to 8 of the tick: the intent, the turn, the speed, vanilla's move, the guard, the stuck look. */
    private void walk(ServerLevel level) {
        if (this.isInputHeld) {
            // The end of an operation can stop the body after its last move, as the landing of a jump does.
            this.speedStep.followBody(this.dinosaur);
            this.isInputHeld = false;
        }
        this.herdSteering.startTick();
        // The walk of a stuck animal out of the place that holds it wins over all others.
        boolean isLedOut = this.stuckLadder.leadsWalk();
        boolean onPath = !isLedOut && this.mob.getNavigation().isInProgress()
                && !this.crowdRelief.stepsOffPath();
        if (isLedOut || onPath) {
            // A path wins over steering, unstacking and side steps alike, but for a step out of the way of another herd.
            this.herdSteering.yieldToPath();
            this.crowdRelief.cancelOverrides();
        }
        // Deliberately outside HerdSpacing.applies (lyingDown): every dinosaur that lies down stands still.
        boolean lying = lyingDown();
        if (lying) {
            // P12b: sitting down or resting, the animal stands still; an override must not walk it afterwards.
            this.crowdRelief.cancelOverrides();
        }
        this.tightGround.refreshTightGround(level);
        DinoGroup group = HerdSpacing.applies(this.dinosaur) ? GroupManager.groupOf(this.dinosaur) : null;
        LevelBodies bodies = group == null ? null : LevelBodies.of(level);
        Body self = bodies == null ? null : bodies.bodyOf(this.dinosaur.getUUID());
        if (self != null) {
            this.crowdRelief.updateUnstack(level, bodies, self);
            // Lying down: no steering either (FollowFormation has stopped; the hold below covers anything else).
            if (!lying && !isLedOut && !this.crowdRelief.continueOverride(level, group, bodies, self)
                    && this.herdSteering.isRequested()) {
                this.herdSteering.steerToTarget(level, group, bodies, self);
            }
        }
        if (isLedOut) {
            // After the navigation: it has set the next place of a path in use, and that path stays.
            this.stuckLadder.leadToRunEnd();
        }
        if (lying) {
            // Holds speed 0 whatever set a wanted position (a need walk's path included): vanilla WAIT sets no input.
            this.operation = Operation.WAIT;
        }
        if (takeTurn(level) == TurnGate.Verdict.REVERSE) {
            // The walk backward has begun, and it has this tick.
            chooseOperationMotion();
            holdInput();
            return;
        }
        // The move direction for the guard's member test, read before vanilla consumes the wanted position.
        boolean moves = this.operation == Operation.MOVE_TO;
        double moveX = this.wantedX - this.mob.getX();
        double moveZ = this.wantedZ - this.mob.getZ();
        float yawBefore = this.mob.getYRot();
        moveAtStepSpeed(lying);
        if (self != null) {
            if (isLedOut) {
                // Off its herd path, so it does not pass through mates.
                this.bodyGuard.clear();
            } else {
                this.bodyGuard.updateGhosting(level.getGameTime());
            }
            this.bodyGuard.guardDirection(moves, moveX, moveZ, yawBefore);
            boolean facesNextNode = moves && ContextSteering.facesDirection(
                    this.mob.getYRot(), moveX, moveZ, BodyGuard.GUARD_PATH_TRUST_DEGREES);
            this.bodyGuard.guard(level, group, bodies, self, onPath, facesNextNode);
            this.crowdRelief.makeWay(level, group, bodies, self);
            this.holdRing.tick(level, holder());
            if (!isLedOut) {
                this.bodyGuard.holdPath(level, group);
            }
        } else {
            this.bodyGuard.clear();
            this.crowdRelief.clearMakeWay();
            this.crowdRelief.cancelOverrides();
        }
        this.speedStep.afterGuard(this.dinosaur);
        this.herdSteering.settleBlockedTicks(
                this.bodyGuard.isWall(), this.bodyGuard.isWallOnHeading());
        Vec3 velocity = this.mob.getDeltaMovement();
        if (this.mob.getNavigation().isInProgress() && GroundSpeed.moving(velocity.x, velocity.z)) {
            // Progress on a path: the body moves (a held body coasts under the threshold within a tick).
            markProgress(level.getGameTime());
        }
        this.stuckLadder.tick(level);
    }

    /**
     * Step 4 of the tick, and the brake of step 5: takes the turn to the wanted position. It can only lower the
     * wanted speed. At the point it moves the wanted position onto the heading, so that vanilla does not turn the
     * body. With {@link TurnGate.Verdict#REVERSE} the walk backward has started.
     */
    private TurnGate.Verdict takeTurn(ServerLevel level) {
        if (this.operation != Operation.MOVE_TO) {
            this.turnGate.pause(level.getGameTime());
            if (this.operation == Operation.WAIT) {
                turnToPreyBeside();
            }
            return TurnGate.Verdict.WALK;
        }
        double dx = this.wantedX - this.mob.getX();
        double dz = this.wantedZ - this.mob.getZ();
        Vec3 goal = new Vec3(this.goalX - this.mob.getX(), 0, this.goalZ - this.mob.getZ());
        double speed = GroundSpeed.groundSpeed(
                this.speedModifier, this.mob.getAttributeValue(Attributes.MOVEMENT_SPEED));
        boolean isDanger = this.isDangerAhead || leavesLandInTurn(dx, dz);
        TurnGate.Verdict verdict = this.turnGate.pass(
                level, dx, dz, goal, this.goalReach, speed, isDanger, this.isCurveClosed);
        if (verdict == TurnGate.Verdict.REVERSE) {
            return verdict;
        }
        if (TurnGate.isAtPoint(dx, dz)) {
            double distance = Math.sqrt(dx * dx + dz * dz);
            double yaw = Math.toRadians(this.mob.getYRot());
            this.wantedX = this.mob.getX() - Math.sin(yaw) * distance;
            this.wantedZ = this.mob.getZ() + Math.cos(yaw) * distance;
        }
        double share = this.turnGate.speedShare();
        // On land the ground speed is quadratic in the modifier, in water it is not.
        double factor = swims() ? share : GroundSpeed.modifierFactor(share);
        double slower = GroundSpeed.pathModifier(
                this.speedModifier * factor, this.mob.getAttributeValue(Attributes.MOVEMENT_SPEED));
        this.speedModifier = Math.min(this.speedModifier, Math.min(slower, this.bendModifier));
        return verdict;
    }

    /**
     * Turns a hunter to the prey beside it, for which it has no path ({@link SpeedStep#preyBeside}). Its look turns
     * only the body: it would run after its prey along the old yaw, and its body would swing back. The turn begins from
     * the body and keeps the turning circle.
     */
    private void turnToPreyBeside() {
        if (swims() || DinoBodyRotationControl.isDown(this.dinosaur)) {
            return;
        }
        LivingEntity prey = SpeedStep.preyBeside(this.dinosaur);
        if (prey == null) {
            return;
        }
        double dx = prey.getX() - this.mob.getX();
        double dz = prey.getZ() - this.mob.getZ();
        if (!TurnGate.isAtPoint(dx, dz)) {
            this.dinosaur.turnFromBody();
            this.mob.setYRot(TurnGate.yawTo(dx, dz));
        }
    }

    /**
     * Whether an animal that walks with no path, such as a follower, would go on over an edge or into a hazard in its
     * turn: at a shore it turns where it stands. On a path the navigation has told it ({@link #walkOnPath}).
     */
    private boolean leavesLandInTurn(double dx, double dz) {
        if (this.mob.getNavigation().isInProgress() || TurnGate.isAtPoint(dx, dz)) {
            return false;
        }
        float wantedYaw = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90F;
        return TurnGate.degreesLeft(this.mob.getYRot(), wantedYaw) > TURN_DEGREES && this.dinosaur.rollsOffLand();
    }

    /**
     * Steps 5 and 6 of the tick: vanilla moves the body at the speed that the step gives for this
     * tick. A body with no wanted position rolls out: vanilla has cleared its forward input, so the
     * step gives it a new one. The wanted speed stays for its readers.
     */
    private void moveAtStepSpeed(boolean lying) {
        boolean rollsOut = this.operation == Operation.WAIT;
        double wanted = this.speedModifier;
        double now =
                lying
                        ? this.speedStep.stop()
                        : this.speedStep.nextModifier(this.dinosaur, rollsOut ? 0 : wanted);
        this.speedModifier = now;
        super.tick();
        this.speedModifier = wanted;
        if (this.operation == Operation.JUMPING && LeafShapes.isNeedlessHop(this.dinosaur)) {
            // No jump comes in leaves that the animal passes, so it goes on turning in the next tick too.
            this.operation = Operation.WAIT;
        }
        if (rollsOut && now > 0) {
            double attribute = this.mob.getAttributeValue(Attributes.MOVEMENT_SPEED);
            this.mob.setSpeed((float) (now * attribute));
        }
    }

    /**
     * Sets the point to walk to, at no less than the least walk modifier of this animal
     * ({@link GroundSpeed#minWalkModifier}). Vanilla navigation calls this in each tick of a path, so the one floor
     * holds every path walk, also with a modifier that is too slow for a slow species. A modifier of 0 is a stop and
     * stays 0: the body turns on the spot ({@link GroundSpeed#pathModifier}).
     */
    @Override
    public void setWantedPosition(double x, double y, double z, double speedModifier) {
        double attribute = this.mob.getAttributeValue(Attributes.MOVEMENT_SPEED);
        double modifier = GroundSpeed.pathModifier(speedModifier, attribute);
        super.setWantedPosition(x, y, z, modifier);
        this.wantedModifier = modifier > 0D ? modifier : this.wantedModifier;
        this.bendModifier = NO_BEND;
        this.isDangerAhead = false;
        this.isCurveClosed = false;
        aimFor(x, z, 0);
    }

    /**
     * Sets the place for which the animal turns to its wanted position, and how near it has to come. The wanted
     * position of a steered animal only gives a direction, and a place of a path counts from some way off. The animal
     * walks so slowly through its turn that it does not circle round this place. Call it after
     * {@link #setWantedPosition}, which sets the wanted position itself with a reach of 0.
     *
     * @param reach how near the animal has to come to the place, in blocks
     */
    public void aimFor(double x, double z, double reach) {
        this.goalX = x;
        this.goalZ = z;
        this.goalReach = reach;
    }

    /**
     * Sets the point to walk to on a path, as {@link #setWantedPosition}, with what the walk along the path
     * knows of the way there. {@code PathFollow} calls it in each tick of a path.
     *
     * @param bendModifier the speed modifier at which the animal still gets round the next bends and stops at
     *     the goal, at least that of the slowest walk; infinite for no limit ({@link BendBrake#modifier})
     * @param isDangerAhead whether the animal would go on over an edge or into a hazard before its turn to the
     *     point ends: it then turns where it stands
     */
    public void walkOnPath(
            double x, double y, double z, double speedModifier, double bendModifier,
            boolean isDangerAhead) {
        setWantedPosition(x, y, z, speedModifier);
        this.bendModifier = bendModifier;
        this.isDangerAhead = isDangerAhead;
    }

    /**
     * Tells that the curve of the turn to the wanted position would lead into a wall: the animal turns where it
     * stands. That is no danger: beside a long wall a walk backward gives it no room. Call it after
     * {@link #walkOnPath}, which opens the curve again.
     */
    public void closeCurve() {
        this.isCurveClosed = true;
    }

    /** Drops the walk of a lone lab hatchling that would leave its home, and gives it no move in this tick. */
    private void stopAtHomeEdge() {
        this.mob.getNavigation().stop();
        this.holdInput();
    }

    /**
     * Gives the body no forward input in this tick, and forgets the wanted position. Something else moves the
     * body or stops it, so the next step of the speed starts from the speed that the body has.
     */
    private void holdInput() {
        this.setWait();
        this.mob.setZza(0.0F);
        this.speedStep.followBody(this.dinosaur);
        this.isInputHeld = true;
    }
}
