package net.dumbcode.projectnublar.entity.dinosaur;

import net.dumbcode.projectnublar.api.dinosaur.WaterMotion.Mode;
import net.dumbcode.projectnublar.entity.dinosaur.ai.LedgeSwimmer;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.BodyMove;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.MoveOperation;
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
 * Vanilla movement plus the mod's own layer, for every dinosaur. It keeps the order of the tick and
 * passes the work on to its parts. The order of one tick (F2.2):
 *
 * <ol>
 *   <li>a running operation ({@link BodyOperations}), and then nothing else;
 *   <li>the edge of the home of a lab hatchling, and the climb out of the water that a path starts;
 *   <li>the turn to the point to which the navigation leads ({@link TurnGate}): slower, on the
 *       spot, or backward out of a lane. A hunter with no point turns to the prey beside it;
 *   <li>the brake before a bend, and the step to the speed of this tick ({@link SpeedStep});
 *   <li>vanilla turns the body (at most the animal's own top turn per tick, eased in and out:
 *       {@link TurnEasing}) and sets the forward input;
 *   <li>the look whether blocks hold the animal, and what it does to get free ({@link
 *       StuckLadder}). One of its rungs gives the point of step 3 instead of the path.
 * </ol>
 *
 * While a {@link MoveOperation} runs (F2.1, row B20b, {@link #request}), this control only asks it
 * for the motion of the tick, and {@code Dinosaur.travel} moves the body by it. And while the game
 * moves the body, the control says whether this move may step up ({@link #beginMove}).
 *
 * <p>An animal that sits down or rests ({@link #lyingDown}) stands still, whatever set a wanted
 * position.
 *
 * <p>The ground speed is quadratic in the modifier ({@link GroundSpeed}); the slow-down factors act
 * on the ground speed, and no wanted speed is below {@link GroundSpeed#minWalkModifier} (the walk
 * animation's floor for the animal's own speed, {@link #setWantedPosition}).
 */
public class HerdMoveControl extends MoveControl implements LedgeSwimmer {

    /**
     * An animal whose point lies at most this far beside its heading walks on; with more it turns
     * first or slows down ({@link TurnGate}). In degrees (start value).
     */
    public static final double TURN_DEGREES = 15D;

    /** No bend on the way asks for a lower speed ({@link #walkOnPath}). */
    private static final double NO_BEND = Double.POSITIVE_INFINITY;

    private final Dinosaur dinosaur;
    private final BodyOperations bodyOperations;
    private final TightGround tightGround;
    private final TurnGate turnGate;

    /** How the animal gathers speed and slows down. */
    private final SpeedStep speedStep = new SpeedStep();

    /** Something else moved or stopped the body in the last tick ({@link #holdInput}). */
    private boolean isInputHeld;

    /** The stand and fit tests of this animal ({@link BodyFit#of}). */
    private final BodyFit ownFit = new BodyFit();

    /**
     * Of the wanted position: the speed modifier at which the animal still gets round the next
     * bends.
     */
    private double bendModifier = NO_BEND;

    /**
     * Of the wanted position: the animal would go on over an edge or into a hazard while it turns
     * to it.
     */
    private boolean isDangerAhead;

    /** A wall stands on the curve of the turn ({@link #closeCurve}). */
    private boolean isCurveClosed;

    /** The place for which the animal turns to the wanted position ({@link #aimFor}). */
    private double goalX;

    private double goalZ;
    private double goalReach;

    /** For how many ticks in a row the animal has been swimming. */
    private int swimTicks;

    /**
     * The last speed modifier above 0 that a walk asked for, before a turn or a bend lowered it.
     */
    private double wantedModifier = 1D;

    /** What the animal does when blocks hold it. */
    private final StuckLadder stuckLadder;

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

    public HerdMoveControl(Dinosaur dinosaur) {
        super(dinosaur);
        this.dinosaur = dinosaur;
        this.bodyOperations = new BodyOperations(dinosaur, this);
        this.tightGround = new TightGround(dinosaur);
        this.turnGate = new TurnGate(dinosaur, this);
        this.stuckLadder = new StuckLadder(dinosaur, this);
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
     * Asks the running operation for its motion of this control tick ({@link
     * BodyOperations#chooseOperationMotion}).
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
     * Before the game moves the body: settles whether this move may step up ({@link
     * BodyFit#beginMove}). A push by a piston, a jump, another move operation and a swim step keep
     * the step of the animal, and so does every move on a client. {@code Dinosaur.move} calls it.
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
        return this.ownFit.beginMove(this.dinosaur, mayBeWalk, motion);
    }

    /** After the game moved the body, or failed to: {@link #beginMove} gave the answer before. */
    public void endMove(boolean refusedBefore) {
        this.ownFit.endMove(refusedBefore);
    }

    /** Whether the move of the body that runs now takes no step up. */
    public boolean refusesStep() {
        return this.ownFit.refusesStep();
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
     * {@code true} only while something means to move the body (a path in progress, a wanted
     * position, a run beside its prey, {@link SpeedStep#runsBesidePrey}, or the walk of a stuck
     * animal, {@link StuckLadder#leadsWalk}) <b>and</b> the body moves ({@link GroundSpeed#moving}:
     * the stored velocity above the walking threshold). The stamina rule in {@code Dinosaur} drains
     * on this (playtest 2 fix P8a, traffic cause R6): a shove from another animal is velocity
     * without intent and does not count.
     */
    public boolean isSelfPropelled() {
        boolean intends =
                this.mob.getNavigation().isInProgress()
                        || hasWanted()
                        || this.speedStep.runsBesidePrey()
                        || this.stuckLadder.leadsWalk();
        Vec3 velocity = this.mob.getDeltaMovement();
        // zza is last tick's forward input: 0 for a body that stands, so a shove is no drain.
        return intends && this.mob.zza > 0F && GroundSpeed.moving(velocity.x, velocity.z);
    }

    /**
     * Playtest 4 fix P12b (lead decision): {@code true} while the animal sits down (the ~69-tick
     * sit phase of {@code Rest}) or rests. It then stands still: the move control holds speed 0.
     */
    private boolean lyingDown() {
        return this.dinosaur.isSitting() || this.dinosaur.isResting();
    }

    /**
     * Whether the ground across this body was tight at the last measure ({@link
     * TightGround#tightGround}). Public for GameTests.
     */
    public boolean tightGround() {
        return this.tightGround.tightGround();
    }

    /** The stand and fit tests of this animal. Read them through {@link BodyFit#of}. */
    BodyFit ownFit() {
        return this.ownFit;
    }

    /**
     * How the animal takes the turn to its point ({@link TurnGate}). It turns on the spot or walks
     * backward on purpose, so an animal that does one of the two is not stuck.
     */
    TurnGate.Verdict turnVerdict() {
        return this.turnGate.verdict();
    }

    /**
     * Whether the animal turns on the spot or backs out of a lane for its turn. It makes no way to
     * its point then, and it is not stuck: a clock that ends the path of an animal that gets no
     * further must not count this time.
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
     * Whether the animal is in a turn that still has its time, on a curve or on the spot ({@link
     * TurnGate#isTurning}). A clock for an animal that gets no further must not count this time.
     */
    public boolean isTurning() {
        return this.turnGate.isTurning();
    }

    /**
     * Returns what the animal does to get free of the blocks that hold it, {@code NONE} while they
     * do not. Public for GameTests.
     */
    public StuckRung stuckRung() {
        return this.stuckLadder.rung();
    }

    /**
     * Returns the last speed modifier above 0 that a walk asked for; a turn and a bend do not lower
     * it.
     */
    double wantedModifier() {
        return this.wantedModifier;
    }

    /**
     * Returns the ground speed that {@link #wantedModifier} gives this animal, in blocks per tick.
     */
    public double wantedPace() {
        return GroundSpeed.groundSpeed(
                this.wantedModifier, this.mob.getAttributeValue(Attributes.MOVEMENT_SPEED));
    }

    /**
     * Sets the animal down at a place, where it stands still at first. Only for the last rung of
     * the {@link StuckLadder}: nothing else moves an animal that it does not walk.
     */
    void setDown(Vec3 feet) {
        this.mob.setPos(feet);
        this.mob.setDeltaMovement(Vec3.ZERO);
        holdInput();
    }

    /**
     * Moves the animal for one tick, in the order of the class comment. A move operation that runs
     * has the tick for itself ({@link #request}). Else first the one check of a lone lab
     * hatchling's home ({@link LabHatchling#blocksMove}): every walk of a dinosaur sets a wanted
     * position of this control, so here a walk target, a path in use and a direct call all stop at
     * the edge.
     */
    @Override
    public void tick() {
        this.swimTicks = swims() ? this.swimTicks + 1 : 0;
        if (chooseOperationMotion()) {
            holdInput();
            return;
        }
        // Not while it waits: the old point of a walk that ended is no move, and it would stop each
        // new path, also the way home.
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
        Profiler.get().push("dinosaurMove");
        walk(level);
        Profiler.get().pop();
    }

    /** Steps 3 to 6 of the tick: the turn, the speed, vanilla's move, the stuck look. */
    private void walk(ServerLevel level) {
        if (this.isInputHeld) {
            // The end of an operation can stop the body after its last move, as the landing of a
            // jump does.
            this.speedStep.followBody(this.dinosaur);
            this.isInputHeld = false;
        }
        this.tightGround.refreshTightGround(level);
        if (this.stuckLadder.leadsWalk()) {
            // After the navigation: it has set the next place of a path in use, and that path
            // stays.
            this.stuckLadder.leadToRunEnd();
        }
        boolean lying = lyingDown();
        if (lying) {
            // Holds speed 0 whatever set a wanted position (a need walk's path included): vanilla
            // WAIT sets no input.
            this.operation = Operation.WAIT;
        }
        if (takeTurn(level) == TurnGate.Verdict.REVERSE) {
            // The walk backward has begun, and it has this tick.
            chooseOperationMotion();
            holdInput();
            return;
        }
        moveAtStepSpeed(lying);
        this.speedStep.afterMove(this.dinosaur);
        this.stuckLadder.tick(level);
    }

    /**
     * Step 3 of the tick, and the brake of step 4: takes the turn to the wanted position. It can
     * only lower the wanted speed. At the point it moves the wanted position onto the heading, so
     * that vanilla does not turn the body. With {@link TurnGate.Verdict#REVERSE} the walk backward
     * has started.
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
        double speed =
                GroundSpeed.groundSpeed(
                        this.speedModifier, this.mob.getAttributeValue(Attributes.MOVEMENT_SPEED));
        boolean isDanger = this.isDangerAhead || leavesLandInTurn(dx, dz);
        TurnGate.Verdict verdict =
                this.turnGate.pass(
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
        double slower =
                GroundSpeed.pathModifier(
                        this.speedModifier * factor,
                        this.mob.getAttributeValue(Attributes.MOVEMENT_SPEED));
        this.speedModifier = Math.min(this.speedModifier, Math.min(slower, this.bendModifier));
        return verdict;
    }

    /**
     * Turns a hunter to the prey beside it, for which it has no path ({@link
     * SpeedStep#preyBeside}). Its look turns only the body: it would run after its prey along the
     * old yaw, and its body would swing back. The turn begins from the body and keeps the turning
     * circle.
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
     * Whether an animal that walks with no path would go on over an edge or into a hazard in its
     * turn: at a shore it turns where it stands. On a path the navigation has told it ({@link
     * #walkOnPath}).
     */
    private boolean leavesLandInTurn(double dx, double dz) {
        if (this.mob.getNavigation().isInProgress() || TurnGate.isAtPoint(dx, dz)) {
            return false;
        }
        float wantedYaw = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90F;
        return TurnGate.degreesLeft(this.mob.getYRot(), wantedYaw) > TURN_DEGREES
                && this.dinosaur.rollsOffLand();
    }

    /**
     * Steps 4 and 5 of the tick: vanilla moves the body at the speed that the step gives for this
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
            // No jump comes in leaves that the animal passes, so it goes on turning in the next
            // tick too.
            this.operation = Operation.WAIT;
        }
        if (rollsOut && now > 0) {
            double attribute = this.mob.getAttributeValue(Attributes.MOVEMENT_SPEED);
            this.mob.setSpeed((float) (now * attribute));
        }
    }

    /**
     * Sets the point to walk to, at no less than the least walk modifier of this animal ({@link
     * GroundSpeed#minWalkModifier}). Vanilla navigation calls this in each tick of a path, so the
     * one floor holds every path walk, also with a modifier that is too slow for a slow species. A
     * modifier of 0 is a stop and stays 0: the body turns on the spot ({@link
     * GroundSpeed#pathModifier}).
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
     * Sets the place for which the animal turns to its wanted position, and how near it has to
     * come. A place of a path counts from some way off. The animal walks so slowly through its turn
     * that it does not circle round this place. Call it after {@link #setWantedPosition}, which
     * sets the wanted position itself with a reach of 0.
     *
     * @param reach how near the animal has to come to the place, in blocks
     */
    public void aimFor(double x, double z, double reach) {
        this.goalX = x;
        this.goalZ = z;
        this.goalReach = reach;
    }

    /**
     * Sets the point to walk to on a path, as {@link #setWantedPosition}, with what the walk along
     * the path knows of the way there. {@code PathFollow} calls it in each tick of a path.
     *
     * @param bendModifier the speed modifier at which the animal still gets round the next bends
     *     and stops at the goal, at least that of the slowest walk; infinite for no limit ({@link
     *     BendBrake#modifier})
     * @param isDangerAhead whether the animal would go on over an edge or into a hazard before its
     *     turn to the point ends: it then turns where it stands
     */
    public void walkOnPath(
            double x,
            double y,
            double z,
            double speedModifier,
            double bendModifier,
            boolean isDangerAhead) {
        setWantedPosition(x, y, z, speedModifier);
        this.bendModifier = bendModifier;
        this.isDangerAhead = isDangerAhead;
    }

    /**
     * Tells that the curve of the turn to the wanted position would lead into a wall: the animal
     * turns where it stands. That is no danger: beside a long wall a walk backward gives it no
     * room. Call it after {@link #walkOnPath}, which opens the curve again.
     */
    public void closeCurve() {
        this.isCurveClosed = true;
    }

    /**
     * Drops the walk of a lone lab hatchling that would leave its home, and gives it no move in
     * this tick.
     */
    private void stopAtHomeEdge() {
        this.mob.getNavigation().stop();
        this.holdInput();
    }

    /**
     * Gives the body no forward input in this tick, and forgets the wanted position. Something else
     * moves the body or stops it, so the next step of the speed starts from the speed that the body
     * has.
     */
    private void holdInput() {
        this.setWait();
        this.mob.setZza(0.0F);
        this.speedStep.followBody(this.dinosaur);
        this.isInputHeld = true;
    }
}
