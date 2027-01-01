package net.dumbcode.projectnublar.entity.dinosaur;

import net.dumbcode.projectnublar.api.dinosaur.MassRules;
import net.dumbcode.projectnublar.api.dinosaur.SkinNumbers;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesGait;
import net.dumbcode.projectnublar.api.dinosaur.WaterMotion.Mode;
import net.dumbcode.projectnublar.entity.dinosaur.ai.BrainCount;
import net.dumbcode.projectnublar.entity.dinosaur.ai.LedgeSwimmer;
import net.dumbcode.projectnublar.entity.dinosaur.ai.task.Rest;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.BodyMove;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep.Limits;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep.Pose;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.FenceAwareNavigation;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.MoveOperation;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.OrderProgress;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.OrderProgress.Answer;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.SweptBody;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Owner;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Slot;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * The one move control of a dinosaur (F2.2, rule 6). The planner of its navigation says how fast
 * and on which bend the body goes ({@link #drive}); this control moves the body by exactly that
 * step of {@link CurveStep}. It chooses no place and no way. The order of one tick:
 *
 * <ol>
 *   <li>the walk of an activity that the brain has just left lets go of the body ({@link
 *       #letGoOf});
 *   <li>a running operation ({@link BodyOperations}) gives the motion, and nothing else runs;
 *   <li>the edge of the home of a lab hatchling, and the climb out of the water on a path;
 *   <li>an animal that sits down or rests stands at once;
 *   <li>the step of the planner. With none the body brakes on its bend, or a hunter keeps up with
 *       the prey beside it;
 *   <li>the look whether the order of the animal gets on ({@link StuckLadder}).
 * </ol>
 *
 * <p><b>Its own step and the motion from outside are two things.</b> The velocity of the entity
 * carries only what pushed the body: a push, a hit, an explosion, a current. The own step joins it
 * in the one move of the tick ({@link #joinStep}) and is never left in the velocity. After the move
 * the control works out how much of its own step the body made ({@link Walk#ownWay}). Only that way
 * turns the body, by at most the way ÷ the radius of its smallest circle, and only that way counts
 * as walked ({@link #ownMove}).
 *
 * <p>In the air the legs reach no ground: the body goes on along its heading and does not turn.
 *
 * <p>The server thread only.
 */
public class DinoMoveControl extends MoveControl<Dinosaur> implements LedgeSwimmer {

    /** The smallest circle of a species whose file names none, in blocks (task W10). */
    private static final double DEFAULT_RADIUS = 0.5;

    /** The slowest pace that the planner may ask for, as a share of the walk (design, rule 6). */
    private static final double SLOWEST_SHARE = 1.0 / 5;

    /** An exempt move takes each speed at once: a change of so much in a tick, in blocks. */
    private static final double ANY_CHANGE = 100;

    /** No limit of a body is 0: that of an animal with no speed at all is this (a guess). */
    private static final double TINY = 1.0E-4;

    /**
     * A limit or a pace that changed by less than this share is still the same (a guess). A young
     * animal grows in each tick, and the planner drops its curve when a limit changes.
     */
    private static final double SAME_SHARE = 0.01;

    /**
     * Prey this far beyond the reach of a bite is still beside the hunter, in blocks: as far as a
     * bite that has started still lands ({@code BiteAttack}).
     */
    private static final double BESIDE_PREY_BLOCKS = 1.0;

    /**
     * A walk to a goal this near to the last one is the same walk ({@link OrderProgress#begin}).
     */
    private static final int SAME_GOAL_BLOCKS = 1;

    /** No animal goes backward toward a threat that is this near, in blocks (start value). */
    private static final double THREAT_BLOCKS = 16;

    /** The planner hears of a ramp of the swim factor in steps of so much (a guess). */
    private static final double SWIM_FACTOR_STEP = 0.1;

    /** The way that a body rolls on is tested at places at most so far apart, in blocks. */
    private static final double ROLL_STEP = 1.0;

    /** What the body has of its speed in the next tick in the air: vanilla's drag. */
    private static final double KEPT_IN_AIR = GroundSpeed.AIR_DRAG;

    private final BodyOperations bodyOperations;

    /** What the animal does when blocks hold it. */
    private final StuckLadder stuckLadder;

    /** The stand and fit tests of this animal ({@link BodyFit#of}). */
    private final BodyFit ownFit = new BodyFit();

    private final Walk walk = new Walk();

    /** What the planner asked for in this tick ({@link #drive}, {@link #halt}). */
    private boolean isDriven;

    private boolean isHalted;
    private double wantedSpeed;
    private double wantedBend;

    /** Whether the order lets the animal sprint; a roll-out keeps the last answer. */
    private boolean isSprint;

    /** Whether the step of the last tick went backward, which is never a sprint. */
    private boolean isBackStep;

    /** Whether the step of the last tick was one toward a goal, or beside prey. */
    private boolean isWalking;

    /** Whether another body stopped the step backward of the last tick. */
    private boolean isHeldBackward;

    /** Whether a move with its own timing takes each speed at once ({@link #setSpeedExempt}). */
    private boolean isExempt;

    /** Whether the animal follows an attack target at a run that its stamina does not end. */
    private boolean runsInChase;

    /** Whether its stamina lets it sprint in this tick ({@link RunGait#maySprint}). */
    private boolean maySprint = true;

    /** The limits of the body ({@link #limits}), and what they were last worked out for. */
    private @Nullable Limits limits;

    private int limitsTick = Integer.MIN_VALUE;
    private boolean areSprintLimits;

    /** The last answer of {@link #groundSpeed}, and the modifier that it was for. */
    private double pace;

    private double paceModifier = Double.NaN;

    /** The swim factor that the planner counts with, and the one of the last tick. */
    private double plannedSwimFactor = 1;

    /** Whether the clients were told that the walk goes backward ({@link #showReverse}). */
    private boolean isBackward;

    private double lastSwimFactor = 1;

    /** For how many ticks in a row the animal has been swimming. */
    private int swimTicks;

    /** The last speed modifier above 0 that a walk asked for. */
    private double wantedModifier = 1;

    /**
     * Whose walk the body follows: the writer of {@link #drivenWalk}. Null while no order runs, for
     * a path with no walk target, and for a walk that nobody has written down.
     */
    private @Nullable Owner driver;

    /**
     * The walk of the order at the end of the last tick. The path, its requests and the step that
     * the planner asks for before the next brain tick are for this one, whatever the memory holds.
     */
    private @Nullable WalkTarget drivenWalk;

    /** How far a stuck animal has come in its tries to get free ({@link StuckLadder}). */
    public enum StuckRung {
        /** It gets on, or it wants to go nowhere. */
        NONE,
        /** It has asked a new path round the place that held it. */
        NEW_PATH,
        /** It walks in the direction with the longest free way, or it did. */
        FREE_WAY,
        /** It was set on the nearest free spot, or found none: the last try of its order. */
        SNAP
    }

    /**
     * Makes the control of an animal.
     *
     * @param dinosaur the animal
     */
    public DinoMoveControl(Dinosaur dinosaur) {
        super(dinosaur);
        this.bodyOperations = new BodyOperations(dinosaur, this);
        this.stuckLadder = new StuckLadder(dinosaur, this);
    }

    // The planner's side.

    /** Returns the pose that the body has now, after all that moved it. */
    public Pose pose() {
        return this.walk.poseAt(
                this.mob.getX(), this.mob.getZ(), Math.toRadians(this.mob.getYRot()));
    }

    /**
     * Moves the body by one step of {@link CurveStep#next} in this tick. The planner calls it once
     * per tick, before the tick of the control. In a tick with no call the body brakes on its bend.
     *
     * @param wantedSpeed the speed to go toward, in blocks per tick; 0 to brake
     * @param wantedBend the bend to go toward, in 1/blocks
     * @param isSprint whether the top rate of turn holds, not the calm one
     */
    public void drive(double wantedSpeed, double wantedBend, boolean isSprint) {
        this.isDriven = true;
        this.isHalted = false;
        this.wantedSpeed = wantedSpeed;
        this.wantedBend = wantedBend;
        this.isSprint = isSprint;
    }

    /**
     * Gives a body that stands the bend of its next step. A walk begins straight on, but one back
     * along the way that it came begins with the bend that the body had there.
     *
     * @param bend the bend, in 1/blocks
     */
    public void takeBend(double bend) {
        this.walk.takeBend(bend);
    }

    /**
     * Returns whether another body behind it stopped its step backward in the last tick. That is
     * for land only.
     */
    public boolean isHeldBackward() {
        return this.isHeldBackward;
    }

    /** Stands at once in this tick: not even the next step of the braking is free. */
    public void halt() {
        this.isDriven = true;
        this.isHalted = true;
    }

    /**
     * Works out for this tick whether the animal sprints ({@link #isSprint}). It does when its walk
     * follows its attack target and its stamina lets it, whatever the speed of the order is.
     *
     * @param speedModifier the speed modifier of the order; it does not count
     */
    public void noteOrder(double speedModifier) {
        this.isSprint = this.isSprintOrder();
        this.isBackStep = false;
    }

    /** Returns whether a walk that begins now is a sprint ({@link #noteOrder}). */
    public boolean isSprintOrder() {
        return this.maySprint && this.followsPrey();
    }

    /** Notes that the order of the animal is no sprint: a walk with no path, whatever its goal. */
    public void noteCalmOrder() {
        this.isSprint = false;
    }

    private boolean followsPrey() {
        LivingEntity prey = this.mob.getTarget();
        if (prey == null) {
            return false;
        }
        WalkTarget walk = BrainUtil.getMemory(this.mob, MemoryModuleType.WALK_TARGET);
        return walk != null
                && walk.getTarget() instanceof EntityTracker tracker
                && tracker.getEntity() == prey;
    }

    /**
     * Returns whether the animal sprints: the one answer for the planner, the stamina and the
     * leaves. An animal that rolls out keeps the last one, so it brakes as in its sprint. One that
     * goes backward on its way does not sprint in that step. The planner asks after {@link
     * #noteOrder}, which begins a new tick.
     */
    public boolean isSprint() {
        return this.isSprint && !this.isBackStep;
    }

    /**
     * Returns the ground speed that a speed modifier gives this animal now, in blocks per tick. One
     * that may not sprint ({@link RunGait#maySprint}) goes at its stroll at most, and one in the
     * low pose at its amble, but never below the slowest walk of the animal. 0 for a modifier of 0,
     * and while the animal sits or rests.
     *
     * @param speedModifier the speed modifier of a walk
     */
    public double groundSpeed(double speedModifier) {
        if (this.lyingDown() || speedModifier <= 0) {
            return 0;
        }
        double speed = this.speedOf(speedModifier);
        if (speedModifier != this.paceModifier || !isSame(speed, this.pace)) {
            this.paceModifier = speedModifier;
            this.pace = speed;
        }
        return this.pace;
    }

    /** Returns the ground speed of the fastest stroll now, in blocks per tick. */
    public double fastestStroll() {
        return this.speedOf(this.mob.fastestStrollModifier());
    }

    private double speedOf(double speedModifier) {
        double attribute = this.speedAttribute();
        double modifier = GroundSpeed.pathModifier(speedModifier, attribute);
        // In water the swim factor has the ramp and the stamina rule of a sprint (SwimEffort).
        return this.swims()
                ? SwimTravel.calmSpeed(this.mob, modifier) * this.plannedSwimFactor
                : GroundSpeed.groundSpeed(this.allowedModifier(modifier, attribute), attribute)
                        * GroundSpeed.soilShare(this.mob.soilFactor());
    }

    private double allowedModifier(double modifier, double attribute) {
        boolean isLow = this.mob.isCrouching();
        if (this.maySprint && !isLow) {
            return modifier;
        }
        // The slowest walk of a slow animal has a high modifier, and it is no sprint.
        double most =
                Math.max(
                        this.mob.paceModifier(isLow ? 0 : Dinosaur.STROLL),
                        GroundSpeed.minWalkModifier(attribute));
        return Math.min(modifier, most);
    }

    /** Once per tick: a chase that began above a third of the stamina goes on below it. */
    private void followTheStamina() {
        double stamina =
                DinoNeedsUtils.getCurrentStamina(this.mob) / DinoNeedsUtils.getMaxStamina(this.mob);
        this.runsInChase =
                RunGait.runsInChase(this.runsInChase, this.mob.getTarget() != null, stamina);
        this.maySprint = RunGait.maySprint(stamina, this.runsInChase);
    }

    // What the body can do.

    /**
     * Returns what the body can do now, with its species, its size, its genes and its effects. It
     * is the same object until one of the numbers really changed.
     */
    public Limits limits() {
        if (this.limits != null
                && this.limitsTick == this.mob.tickCount
                && this.areSprintLimits == this.isSprint) {
            return this.limits;
        }
        Limits now = this.limitsNow();
        if (this.limits == null || !isSame(now, this.limits)) {
            this.limits = now;
        }
        this.limitsTick = this.mob.tickCount;
        this.areSprintLimits = this.isSprint;
        return this.limits;
    }

    private Limits limitsNow() {
        SpeciesData.Movement movement = this.mob.skinProfile().movement();
        double ratio = BodyMass.sizeRatio(this.mob);
        double size = Double.isNaN(ratio) ? 1 : ratio;
        double radius = movement.turnRadiusBlocks() * size;
        double topDegrees = this.mob.maxTurnDegrees();
        double topRate = Math.toRadians(topDegrees);
        double calmRate = topRate;
        double run = this.runSpeed();
        double speedUp = run / BodyMass.accelerationTicks(this.mob);
        double brake = run / BodyMass.brakingTicks(this.mob);
        double calmSpeedUp = speedUp;
        double calmBrake = brake;
        SpeciesData.Pace pace = movement.pace().orElse(null);
        if (pace != null) {
            double adultDegrees = this.mob.skinSet().numbers().turnRateDegrees();
            calmRate = calmRate(pace.calmHalfTurnSeconds(), topDegrees / adultDegrees);
            calmSpeedUp = perTick(pace.speedUpPerSecond(), size);
            calmBrake = perTick(pace.brakePerSecond(), size);
            if (!this.isSprint) {
                speedUp = calmSpeedUp;
                brake = calmBrake;
            }
        }
        double slowest = SLOWEST_SHARE * this.walkSpeed();
        return new Limits(
                radius > 0 ? radius : DEFAULT_RADIUS,
                calmRate,
                topRate,
                this.isExempt ? ANY_CHANGE : speedUp,
                this.isExempt ? ANY_CHANGE : brake,
                this.swims() ? slowest : Math.max(slowest, GroundSpeed.MIN_WALK_BLOCKS_PER_TICK),
                this.isExempt ? ANY_CHANGE : calmSpeedUp,
                this.isExempt ? ANY_CHANGE : calmBrake);
    }

    /**
     * Returns the most turn of a calm walk in one tick, in radians.
     *
     * @param halfTurnSeconds the time of a half turn of an adult
     * @param share the turn rate of the animal against that of an adult of its species
     */
    static double calmRate(double halfTurnSeconds, double share) {
        return Math.PI / (halfTurnSeconds * SharedConstants.TICKS_PER_SECOND) * share;
    }

    /**
     * Returns the change of speed of a calm animal in one tick, in blocks per tick. A smaller one
     * changes its speed faster.
     *
     * @param perSecond that of an adult, in blocks per second for each second
     * @param size the size of the animal against that adult
     */
    static double perTick(double perSecond, double size) {
        return perSecond
                / (SharedConstants.TICKS_PER_SECOND * SharedConstants.TICKS_PER_SECOND)
                / size;
    }

    private static boolean isSame(Limits one, Limits other) {
        return isSame(one.radius(), other.radius())
                && isSame(one.calmRate(), other.calmRate())
                && isSame(one.topRate(), other.topRate())
                && isSame(one.speedUp(), other.speedUp())
                && isSame(one.brake(), other.brake())
                && isSame(one.slowestPace(), other.slowestPace())
                && isSame(one.backSpeedUp(), other.backSpeedUp())
                && isSame(one.backBrake(), other.backBrake());
    }

    private static boolean isSame(double one, double other) {
        return Math.abs(one - other) <= SAME_SHARE * other;
    }

    private double speedAttribute() {
        return this.mob.getAttributeValue(Attributes.MOVEMENT_SPEED);
    }

    /** The calm pace of the body as it moves now, in blocks per tick, above 0. */
    private double walkSpeed() {
        double speed =
                this.swims() ? SwimTravel.calmSpeed(this.mob, 1) : this.mob.walkBlocksPerTick();
        return Math.max(speed, TINY);
    }

    /**
     * Returns the pace at which the body may go backward now for the room of its turn, in blocks
     * per tick; 0 when it may not. A swimmer goes at its calm pace, and on land {@link
     * #landBackPace} counts.
     */
    public double backPace() {
        if (this.swims()) {
            return this.walkSpeed();
        }
        if (!this.mob.onGround() || !this.mayGoBackward()) {
            return 0;
        }
        SkinNumbers numbers = this.mob.skinSet().numbers();
        boolean isLow = this.mob.isCrouching();
        return landBackPace(numbers, this.mob.drawnModel(), isLow, this.walkSpeed());
    }

    /**
     * Returns the pace of an animal backward on land, in blocks per tick: that of {@link
     * MassRules#backSpeed} for the walk clip that it draws, in the low pose at most the amble, as
     * much slower or faster as the body is than its species now. No body is faster than {@link
     * MassRules#MAX_BACK_SPEED}. A species with no gait shows its walk clip as it walks. One that
     * names no walk speed does not go backward.
     *
     * @param numbers how the species moves
     * @param model the name of the model that the animal draws
     * @param isLow whether it is in the low pose
     * @param ownWalk the walk of the animal now, in blocks per tick
     */
    static double landBackPace(
            SkinNumbers numbers, Identifier model, boolean isLow, double ownWalk) {
        double walk = numbers.walkSpeed();
        if (walk == 0) {
            return 0;
        }
        SpeciesGait gait = GaitNumbers.gaitOf(numbers, model);
        double back = MassRules.backSpeed(gait == null ? walk : gait.walkClipSpeed());
        double pace = isLow ? Math.min(back, numbers.ambleSpeed()) : back;
        return Math.min(
                ownWalk * pace / walk, MassRules.MAX_BACK_SPEED / SharedConstants.TICKS_PER_SECOND);
    }

    /**
     * Whether nothing holds the animal, and it goes no nearer to a mob that hurt it. Its own target
     * is no threat: a hunter turns round to its prey.
     */
    private boolean mayGoBackward() {
        LivingEntity threat = this.mob.getLastHurtByMob();
        return !this.mob.isVehicle()
                && !this.mob.isPassenger()
                && !this.mob.isEating()
                && !this.mob.isDrinking()
                && !this.mob.isSitting()
                && !this.mob.isResting()
                && (threat == null || threat == this.mob.getTarget() || !this.isBehind(threat));
    }

    /** Whether a threat is near and behind the animal, on its floor. */
    private boolean isBehind(LivingEntity threat) {
        return threat.isAlive()
                && threat.level() == this.mob.level()
                && threat.closerThan(this.mob, THREAT_BLOCKS)
                && Math.abs(threat.getY() - this.mob.getY()) <= this.mob.getBbHeight()
                && threat.position().subtract(this.mob.position()).dot(this.heading()) < 0;
    }

    /** Its fastest pace. */
    private double runSpeed() {
        return this.swims()
                ? this.walkSpeed() * Math.max(1, this.plannedSwimFactor)
                : Math.max(this.mob.runBlocksPerTick(), GroundSpeed.MIN_WALK_BLOCKS_PER_TICK);
    }

    /**
     * Lets a move with its own timing, such as a charge or a pounce, take each wanted speed at
     * once. When the exemption ends, the body goes on from the speed at that time.
     *
     * @param exempt whether it may
     */
    public void setSpeedExempt(boolean exempt) {
        this.isExempt = exempt;
        this.limitsTick = Integer.MIN_VALUE;
    }

    // The operations.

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
        return this.bodyOperations.request(operation, move);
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
     * Returns the motion that the running operation chose in this tick's control tick, {@code null}
     * for none, and forgets it: one motion moves the body once. {@code Dinosaur.travel} calls it.
     */
    public @Nullable Vec3 takeOperationMotion() {
        return this.bodyOperations.takeOperationMotion();
    }

    /**
     * Lets the running operation look at the body after {@code Dinosaur.travel} moved it, and ends
     * the operation if it is done. Nothing of its level motion stays in the velocity.
     */
    public void afterOperationMove() {
        this.bodyOperations.afterOperationMove();
        this.mob.setDeltaMovement(0, this.mob.getDeltaMovement().y, 0);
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
     * Returns whether a place of a path lies on a ledge that this animal has to climb out of the
     * water now. The climb begins by itself when the ledge is in reach.
     *
     * @param path the path
     * @param index the number of the place; one past the end is none
     */
    public boolean isLedgeAt(Path path, int index) {
        return index < path.getNodeCount()
                && this.swims()
                && LedgeSearch.findLedgeAt(this.mob, path, index) != null;
    }

    /**
     * Returns the height of the highest ledge onto which this animal climbs out of the water from
     * where it is now, or NaN while it does not swim.
     */
    public double highestLedge() {
        return this.swims() ? ClimbOut.highestLedge(this.mob) : Double.NaN;
    }

    /** Returns whether the animal swims now ({@link #swims}). */
    public boolean isSwimming() {
        return this.swims();
    }

    /** Whether the animal swims now; an animal that wades does not. */
    boolean swims() {
        return this.mob.waterMode() == Mode.SWIM;
    }

    // Where it wants to go.

    /**
     * Asks for a walk straight to a place in the next tick, with no path ({@code
     * WalkPlanner.direct}). Ask again in each tick, as with vanilla's control. While the animal
     * goes along a path the request does nothing.
     *
     * <p>Such a walk never fails: nothing is reported when the body cannot come there, so the
     * caller needs a time limit.
     */
    @Override
    public void setWantedPosition(double x, double y, double z, double speedModifier) {
        if (this.mob.getNavigation() instanceof FenceAwareNavigation navigation) {
            if (navigation.isInProgress()) {
                return;
            }
            navigation.walkStraightTo(x, y, z, speedModifier);
        }
        this.noteWalk(x, y, z, speedModifier);
    }

    /**
     * Notes where a walk leads in this tick, for the home edge of a lab hatchling and for all that
     * asks a control where its mob goes. No speed modifier above 0 counts as less than that of the
     * slowest walk of the animal ({@link GroundSpeed#pathModifier}).
     *
     * @param x the next place of the walk, in blocks
     * @param y the height of its floor, in blocks
     * @param z the next place of the walk, in blocks
     * @param speedModifier the speed modifier of the walk
     */
    public void noteWalk(double x, double y, double z, double speedModifier) {
        double modifier = GroundSpeed.pathModifier(speedModifier, this.speedAttribute());
        super.setWantedPosition(x, y, z, modifier);
        this.wantedModifier = modifier > 0 ? modifier : this.wantedModifier;
    }

    /** Returns the ground speed that a walk asked for last, in blocks per tick. */
    public double wantedPace() {
        return GroundSpeed.groundSpeed(this.wantedModifier, this.speedAttribute());
    }

    // The order of its walk, for the behaviours: their packages may not know OrderProgress.

    /**
     * Begins the order of a walk, or goes on with the one to the same goal ({@link
     * OrderProgress#begin}). Call it before the first search of the walk.
     */
    public void beginOrder(WalkTarget walk) {
        // The failure record of F1.15 has no name for a kind of goal.
        BlockPos goal = walk.getTarget().currentBlockPosition();
        this.mob.orderProgress().begin(walk, null, goal, this.mob.level().getGameTime());
    }

    /** Returns whether the order of the last walk goes on: the animal walks or waits. */
    public boolean hasOrder() {
        return this.mob.orderProgress().isRunning();
    }

    /** Returns whether the last order is that of this very walk. */
    public boolean isOrderOf(WalkTarget walk) {
        return this.mob.orderProgress().owner() == walk;
    }

    /** Ends the order: the animal is at the goal of its walk. */
    public void endOrderThere() {
        this.mob.orderProgress().end(Answer.ARRIVED);
    }

    /** Ends the order: who gave it sees no way there. The next one begins with all its ways. */
    public void endOrderWithNoWay() {
        this.mob.orderProgress().end(Answer.NO_WAY);
    }

    /**
     * Returns whether the last order ended with "no way".
     *
     * @param walk its walk target, or null for that of any walk
     */
    public boolean hasNoWay(@Nullable WalkTarget walk) {
        OrderProgress order = this.mob.orderProgress();
        return order.answer() == Answer.NO_WAY && (walk == null || order.owner() == walk);
    }

    /**
     * Ends the movement of a walk whose activity the brain has just left: its order, its path and
     * the step that the planner asked for in this tick. So the body brakes in this tick already.
     * Call it after the walk target of that walk is gone. A walk of anything else goes on:
     *
     * <ul>
     *   <li>One that the body follows already, and a path with no walk target, keep all.
     *   <li>One that has just come and goes to the same goal takes the order, the path and the step
     *       over.
     *   <li>One that has just come and goes elsewhere keeps its own order, and its path if it has
     *       one already.
     * </ul>
     *
     * @param left the activity that was left
     */
    void letGoOf(Activity left) {
        if (this.driver == null || !this.driver.home().equals(left)) {
            return;
        }
        WalkTarget next = BrainUtil.getMemory(this.mob, MemoryModuleType.WALK_TARGET);
        BlockPos nextGoal = next == null ? null : next.getTarget().currentBlockPosition();
        BlockPos goal = this.drivenWalk.getTarget().currentBlockPosition();
        if (nextGoal != null && nextGoal.distChessboard(goal) <= SAME_GOAL_BLOCKS) {
            return;
        }

        this.dropStep();
        OrderProgress order = this.mob.orderProgress();
        FenceAwareNavigation navigation = this.mob.ownNavigation();
        if (next != null && order.owner() == next) {
            // The walker has begun the next walk in this brain tick: its request stays.
            navigation.withdrawRequestTo(goal);
        } else {
            // Whatever its goal: that of a hunt is its prey, and the prey is gone already.
            navigation.withdrawRequest();
            if (order.isRunning()) {
                order.end(Answer.NONE);
            }
        }
        if (nextGoal == null || !leadsTo(navigation.getPath(), nextGoal)) {
            navigation.stop();
        }
    }

    /** Whether a path goes to a goal. The game can move the end of a path up or down. */
    private static boolean leadsTo(@Nullable Path path, BlockPos goal) {
        if (path == null) {
            return false;
        }
        BlockPos end = path.getTarget();
        return Math.abs(end.getX() - goal.getX()) <= SAME_GOAL_BLOCKS
                && Math.abs(end.getZ() - goal.getZ()) <= SAME_GOAL_BLOCKS;
    }

    /** Takes back the step that the planner asked for in this tick: the body brakes on its bend. */
    private void dropStep() {
        this.isDriven = false;
    }

    /** Notes at the end of a tick whose walk the body follows until the next one. */
    private void noteDriver() {
        OrderProgress order = this.mob.orderProgress();
        // The order of a path with no walk target, as of a climb out of water, has the path.
        this.drivenWalk =
                order.isRunning() && order.owner() instanceof WalkTarget walk ? walk : null;
        this.driver =
                this.drivenWalk == null
                        ? null
                        : this.mob.ledger().ownerOf(Slot.WALK, this.drivenWalk);
    }

    // Its tries.

    /**
     * Returns what the animal does to get free of the blocks that hold it, {@code NONE} while they
     * do not. Public for GameTests.
     */
    public StuckRung stuckRung() {
        return this.stuckLadder.rung();
    }

    /**
     * Returns the end of the run on which a stuck animal gets free, or null when it makes none. The
     * planner walks straight there, whatever path is in use.
     */
    public @Nullable Vec3 freeRunEnd() {
        return this.stuckLadder.runEnd();
    }

    /** Returns whether that run goes straight back. */
    public boolean isFreeRunBack() {
        return this.stuckLadder.isRunBack();
    }

    /**
     * Sets the animal down at a place, where it stands still at first. Only for the last rung of
     * the {@link StuckLadder}: nothing else moves an animal that it does not walk.
     */
    void setDown(Vec3 feet) {
        this.mob.setPos(feet);
        this.mob.setDeltaMovement(Vec3.ZERO);
        this.stand();
    }

    // The tick.

    /** Runs right after the brain tick, so here that span ends and the one of the move begins. */
    @Override
    public void tick() {
        BrainCount.brainEnds();
        this.mob.afterBrainTick();
        this.chooseMotion();
        this.noteDriver();
        BrainCount.moveEnds();
    }

    /** Chooses the step of this tick, in the order of the class comment. */
    private void chooseMotion() {
        this.followTheWater();
        this.followTheStamina();
        double ownMove = this.ownMove();
        boolean isDriven = this.isDriven;
        this.isDriven = false;
        boolean hasPlace = this.hasWanted();
        this.operation = Operation.WAIT;
        if (this.chooseOperationMotion()) {
            return;
        }
        // Not while nothing leads it: the old place of a walk that ended is no move, and it would
        // stop each new path, also the way home.
        if (hasPlace && LabHatchling.blocksMove(this.mob, this.wantedX, this.wantedZ)) {
            this.mob.getNavigation().stop();
            this.mob.orderProgress().wayFailed(this.mob.level().getGameTime());
            this.stand();
            return;
        }
        this.bodyOperations.climbOnPath();
        if (this.chooseOperationMotion()) {
            return;
        }
        Profiler.get().push("dinosaurMove");
        this.chooseStep(isDriven);
        this.stuckLadder.tick((ServerLevel) this.mob.level(), ownMove);
        Profiler.get().pop();
    }

    /**
     * Asks the running operation for its motion of this tick.
     *
     * @return whether an operation ran, so the body makes no step of its own
     */
    boolean chooseOperationMotion() {
        if (!this.bodyOperations.chooseOperationMotion()) {
            return false;
        }
        this.stand();
        return true;
    }

    private void followTheWater() {
        this.swimTicks = this.swims() ? this.swimTicks + 1 : 0;
        // The swim factor changes in each tick of a ramp. The planner hears of it in a few steps,
        // or it would drop its curve in each of these ticks.
        double factor = this.mob.swimFactor();
        if (factor == this.lastSwimFactor || !isSameFactor(factor, this.plannedSwimFactor)) {
            this.plannedSwimFactor = factor;
        }
        this.lastSwimFactor = factor;
    }

    private static boolean isSameFactor(double one, double other) {
        return Math.abs(one - other) < SWIM_FACTOR_STEP;
    }

    /** Steps 4 and 5 of the tick. */
    private void chooseStep(boolean isDriven) {
        Pose pose = this.pose();
        this.isWalking = false;
        this.isHeldBackward = false;
        this.isBackStep = false;
        if (this.lyingDown() || this.mob.isPassenger() || (isDriven && this.isHalted)) {
            this.stand();
            return;
        }
        if (this.isInAir()) {
            this.plan(pose, inAir(pose), true);
            return;
        }
        double speed = this.wantedSpeed;
        double bend = this.wantedBend;
        if (!isDriven) {
            speed = this.speedBesidePrey();
            // A roll-out keeps its bend. Beside its prey a hunter runs on along its heading.
            bend = speed > 0 ? 0 : pose.bend();
            this.isSprint = speed > 0 ? this.maySprint : this.isSprint && pose.speed() > 0;
        }
        Pose planned = CurveStep.next(pose, speed, bend, this.limits(), this.isSprint);
        if (planned.speed() < 0) {
            boolean mayGo = this.swims() || this.mayGoBackward();
            // Swimmers push each other aside: one that waited here would close the way out of the
            // water for all of them.
            this.isHeldBackward =
                    mayGo && !this.swims() && SweptBody.meetsBody(this.mob, pose, planned);
            if (!mayGo || this.isHeldBackward) {
                this.stand();
                return;
            }
            this.isBackStep = true;
            if (!this.swims()) {
                this.showReverse(true);
            }
        }
        boolean isTested = isDriven && speed != 0;
        if (!isTested && planned.speed() != 0 && !this.mayRollOn(pose, planned)) {
            this.stand();
            return;
        }
        // A planner tests the steps of its braking too. With none nobody has looked at this one.
        if (!isDriven && planned.speed() != 0 && !this.isFree(pose, planned)) {
            this.stand();
            return;
        }
        this.isWalking = speed != 0;
        this.plan(pose, planned, false);
    }

    /** Whether the swept body has room for a step, as {@link SweptBody} tests a planned one. */
    private boolean isFree(Pose pose, Pose planned) {
        return SweptBody.isFree(this.mob, pose, planned, 0, this.mob.isCrouching());
    }

    private void plan(Pose pose, Pose planned, boolean isInAir) {
        this.walk.plan(pose, planned, isInAir);
        if (planned.speed() >= 0) {
            this.showReverse(false);
        }
        double attribute = this.speedAttribute();
        // Vanilla's checks of a path read it, and so does the forward input.
        this.mob.setSpeed(
                (float)
                        (GroundSpeed.modifierFor(Math.abs(planned.speed()), attribute)
                                * attribute));
    }

    /** Tells the clients that the walk goes backward now. */
    private void showReverse(boolean isReverse) {
        if (this.isBackward != isReverse) {
            this.isBackward = isReverse;
            this.mob.setReversing(isReverse);
        }
    }

    /** The body makes no step of its own in this tick, and the next one begins from rest. */
    private void stand() {
        this.walk.stand();
        this.showReverse(false);
        this.isBackStep = false;
        this.isWalking = false;
        this.mob.setSpeed(0);
    }

    /** Whether the body falls: it can neither push itself on nor turn. */
    public boolean isInAir() {
        return !this.mob.onGround() && !this.swims();
    }

    /** The step of a body in the air: along its heading, a little slower in each tick. */
    private static Pose inAir(Pose pose) {
        double speed = pose.speed() * KEPT_IN_AIR;
        return new Pose(
                pose.x() - speed * Math.sin(pose.yaw()),
                pose.z() + speed * Math.cos(pose.yaw()),
                pose.yaw(),
                speed,
                pose.bend());
    }

    /** While the animal sits down or rests it stands still, whatever leads it. */
    private boolean lyingDown() {
        return this.mob.isSitting() || this.mob.isResting();
    }

    // A walk with no goal.

    /**
     * Returns how fast a hunter with no path runs on along its heading, in blocks per tick; 0 for
     * any other animal. While the prey is in reach the brain takes the walk away, also when the
     * prey runs. A bite takes 20 ticks, and a hunter that braked in that time missed a player who
     * walked away.
     */
    private double speedBesidePrey() {
        LivingEntity prey = this.mob.getTarget();
        if (prey == null
                || this.swims()
                // An animal that is cut out of its rest gets up where it lies.
                || Rest.isDown(this.mob)
                || this.mob.getNavigation().isInProgress()
                || !this.mob.isWithinBiteReach(prey, BESIDE_PREY_BLOCKS)) {
            return 0;
        }
        Vec3 way = prey.position().subtract(this.mob.position());
        double speed =
                speedBeside(way, prey.getKnownSpeed(), this.heading(), this.mob.runBlocksPerTick());
        double attribute = this.speedAttribute();
        double modifier = GroundSpeed.modifierFor(speed, attribute);
        return GroundSpeed.groundSpeed(this.allowedModifier(modifier, attribute), attribute);
    }

    /**
     * Returns the speed with which a hunter keeps its place behind prey that runs from it: that of
     * the prey along the heading of the hunter, at most the run of the hunter. 0 for prey that
     * stands, comes nearer or is behind the hunter, and for a speed below the slowest walk.
     *
     * @param way the way from the hunter to its prey
     * @param preySpeed how far the prey moved in the last tick, in blocks
     * @param heading the heading of the hunter, of length 1
     * @param run the run of the hunter, in blocks per tick
     */
    static double speedBeside(Vec3 way, Vec3 preySpeed, Vec3 heading, double run) {
        double along = preySpeed.dot(heading);
        boolean runsAhead = way.dot(heading) > 0 && along >= GroundSpeed.MIN_WALK_BLOCKS_PER_TICK;
        return runsAhead ? Math.min(along, run) : 0;
    }

    private Vec3 heading() {
        return Vec3.directionFromRotation(0, this.mob.getYRot());
    }

    /** How far the motion from outside still takes the body before friction has used it up. */
    private Vec3 glide() {
        return this.mob
                .getDeltaMovement()
                .multiply(1, 0, 1)
                .scale(1 / (1 - GroundSpeed.VELOCITY_KEPT));
    }

    /**
     * Whether a body that no planner leads may take one more step. The step must end on ground,
     * inside the home of a lone lab hatchling, and in no hazard that is new to the body ({@link
     * BlockReads#entersHazard}). A push that still carries the body on is part of the step. A
     * swimmer cannot fall.
     */
    private boolean mayRollOn(Pose pose, Pose planned) {
        if (this.swims()) {
            return true;
        }
        Vec3 way = this.glide().add(planned.x() - pose.x(), 0, planned.z() - pose.z());
        Level level = this.mob.level();
        BlockFilter filter = this.mob.blockFilter();
        AABB body = this.mob.getBoundingBox();
        AABB ahead = body.move(way);
        return BlockReads.fullSupport(level, ahead, filter)
                && !BlockReads.entersHazard(level, body, ahead, filter)
                && !LabHatchling.blocksMove(
                        this.mob, this.mob.getX() + way.x, this.mob.getZ() + way.z);
    }

    /**
     * Whether the body would go on over an edge, or into a hazard that is new to it ({@link
     * BlockReads#entersHazard}), before it comes to rest from its real speed. A body that stands is
     * tested as if it walked at its slowest. A swimmer cannot fall. Land that is not loaded counts
     * as a danger: after a hard push the look goes that far. No wall counts, and it loads no chunk.
     */
    public boolean rollsOffLand() {
        if (this.swims()) {
            return false;
        }
        Level level = this.mob.level();
        BlockFilter filter = this.mob.blockFilter();
        AABB body = this.mob.getBoundingBox();
        double speed = Math.max(this.walk.speed, GroundSpeed.MIN_WALK_BLOCKS_PER_TICK);
        Vec3 way = this.heading().scale(this.limits().brakingWay(speed)).add(this.glide());
        AABB sweep = body.expandTowards(way);
        if (!BlockReads.isLoaded(level, sweep.minX, sweep.minZ, sweep.maxX, sweep.maxZ)) {
            return true;
        }
        int steps = Mth.ceil(way.horizontalDistance() / ROLL_STEP);
        for (int step = 1; step <= steps; step++) {
            AABB ahead = body.move(way.scale((double) step / steps));
            if (!BlockReads.fullSupport(level, ahead, filter)
                    || BlockReads.entersHazard(level, body, ahead, filter)) {
                return true;
            }
        }
        return false;
    }

    // The move.

    /** Before the one move of this tick: its own step joins it ({@link #joinStep}). */
    void beginTravel() {
        this.walk.isTravelling = true;
    }

    /** After it. A step that no move took is over too. */
    void endTravel() {
        this.walk.isTravelling = false;
        this.walk.planned = null;
    }

    /**
     * Returns the own step of this tick that no move has taken yet; none for a body that stands.
     */
    Vec3 step() {
        return this.walk.step();
    }

    /**
     * Adds the own step to the move that the game makes of what came from outside. {@code
     * Dinosaur.move} calls it. Only the first move of {@code Dinosaur.travel} takes the step.
     *
     * @param type the kind of the move
     * @param outside the motion of the move
     * @return the whole motion, or the same object when no step joins it
     */
    Vec3 joinStep(MoverType type, Vec3 outside) {
        return type == MoverType.SELF && this.walk.isTravelling && this.walk.hasStep()
                ? outside.add(this.walk.step())
                : outside;
    }

    /**
     * Takes the yaw and the walked way of the own step after the move that it joined.
     *
     * @param outside the part of the move that came from outside
     * @param from where the body was before the move
     */
    void afterStep(Vec3 outside, Vec3 from) {
        Vec3 made = this.mob.position().subtract(from);
        Pose after =
                this.walk.settle(outside, made, this.mob.getX(), this.mob.getZ(), this.limits());
        if (after.yaw() != this.walk.before.yaw()) {
            this.mob.turnTo((float) Math.toDegrees(after.yaw()));
        }
    }

    /**
     * Returns the signed controlled level way that the body really made in the last tick, in
     * blocks, below 0 backward: 0 for a blocked step, a push, a slide, a snap, a jump, a fall and a
     * teleport. Yaw, progress and the step of the legs read this.
     */
    public double ownMove() {
        return this.walk.ownMove;
    }

    /** Something set the body elsewhere: it made no way of its own, and it begins from rest. */
    void forgetMove() {
        this.stand();
        this.walk.ownMove = 0;
    }

    /**
     * Returns whether the animal wants to move now and its own legs move it: along a path, to a
     * place, or beside its prey. The stamina drains on this. A push from another animal is no walk,
     * and a roll-out costs nothing.
     */
    public boolean isSelfPropelled() {
        return this.isWalking && Math.abs(this.walk.ownMove) > GroundSpeed.WALKING_SPEED;
    }

    /** Returns whether something leads the animal on now, also when a block or a body holds it. */
    public boolean isWalking() {
        return this.isWalking;
    }

    /**
     * Before the game moves the body: settles whether this move may step up ({@link
     * BodyFit#beginMove}). A push by a piston, a move operation and a swim step keep the step of
     * the animal, and so does every move on a client. {@code Dinosaur.move} calls it.
     *
     * @param type the kind of the move
     * @param motion the whole motion
     * @return the answer for the move inside which this one runs, for {@link #endMove}
     */
    public boolean beginMove(MoverType type, Vec3 motion) {
        boolean mayBeWalk =
                type == MoverType.SELF
                        && !this.mob.level().isClientSide()
                        && this.moveOperation() == MoveOperation.NONE
                        && !this.swims();
        // What only pushes the body keeps its step too.
        return this.ownFit.beginMove(this.mob, mayBeWalk && this.walk.hasStep(), motion);
    }

    /** After the game moved the body, or failed to: {@link #beginMove} gave the answer before. */
    public void endMove(boolean refusedBefore) {
        this.ownFit.endMove(refusedBefore);
    }

    /** Whether the move of the body that runs now takes no step up. */
    public boolean refusesStep() {
        return this.ownFit.refusesStep();
    }

    /** The stand and fit tests of this animal. Read them through {@link BodyFit#of}. */
    BodyFit ownFit() {
        return this.ownFit;
    }

    // The walk as numbers.

    /** The own walk of a body: its speed and its bend, and the step of this tick. It is plain. */
    static final class Walk {
        /** What the rounding of a move can take from a step, in blocks: vanilla's own. */
        private static final double ROUNDING = 1.0E-7;

        private double speed;
        private double bend;
        private double ownMove;

        /** Whether the one move of this tick runs, which takes the step. */
        private boolean isTravelling;

        /** The step of this tick, from pose to pose; null for a body that stands. */
        private @Nullable Pose before;

        private @Nullable Pose planned;

        /** Whether the step is only the swing of a body in the air. */
        private boolean isInAir;

        /** Returns the pose of a body that is at a place now. */
        Pose poseAt(double x, double z, double yaw) {
            return new Pose(x, z, yaw, this.speed, this.bend);
        }

        /** Sets the step of this tick. */
        void plan(Pose before, Pose planned, boolean isInAir) {
            this.before = before;
            this.planned = planned.speed() == 0 ? null : planned;
            this.isInAir = isInAir;
            this.ownMove = 0;
            if (this.planned == null) {
                // A body at rest begins each walk straight on.
                this.speed = 0;
                this.bend = 0;
            }
        }

        void takeBend(double bend) {
            if (this.speed == 0) {
                this.bend = bend;
            }
        }

        /** Takes the step of this tick away, and all speed. */
        void stand() {
            this.planned = null;
            this.speed = 0;
            this.bend = 0;
            this.ownMove = 0;
        }

        boolean hasStep() {
            return this.planned != null;
        }

        /** Returns the step of this tick that no move has taken yet. */
        Vec3 step() {
            return this.planned == null
                    ? Vec3.ZERO
                    : new Vec3(
                            this.planned.x() - this.before.x(),
                            0,
                            this.planned.z() - this.before.z());
        }

        /**
         * Ends the step of this tick after its move.
         *
         * @param outside the part of the move that came from outside
         * @param made the move that the body really made
         * @param x where the body is now
         * @param z where the body is now
         * @param limits what the body can do
         * @return the pose of the body: its turn is held to its own way ÷ the radius. The swing in
         *     the air gives no turn
         */
        Pose settle(Vec3 outside, Vec3 made, double x, double z, Limits limits) {
            double most = Math.abs(this.planned.speed());
            double way = Math.min(ownWay(this.step(), outside, made), most);
            // Down a step backward it still goes backward.
            double speed = Math.copySign(way, this.planned.speed());
            Pose after;
            if (this.isInAir) {
                after = new Pose(x, z, this.before.yaw(), speed, this.before.bend());
            } else {
                // A push or a current can take the step away again: the legs go, and the body gets
                // no farther. It keeps its speed, or it would never get on against that.
                double moved = Math.min(way, made.horizontalDistance());
                after = CurveStep.after(this.before, this.planned, moved, x, z, limits);
                this.ownMove = Math.copySign(moved, speed);
            }
            this.speed = speed;
            this.bend = after.bend();
            this.planned = null;
            return after;
        }

        /**
         * Returns how much of its own step a body made, in blocks, from 0 to the whole step. A
         * block stops each axis of a move, and with it what came from outside and the own step
         * alike. So of each axis the part from outside that the move let through is taken away, and
         * what is left counts along the step.
         *
         * @param step the own step
         * @param outside the part of the move that came from outside
         * @param made the move that the body really made
         */
        static double ownWay(Vec3 step, Vec3 outside, Vec3 made) {
            double length = step.horizontalDistance();
            if (length == 0) {
                return 0;
            }
            double x = made.x - outside.x * shareLetThrough(outside.x + step.x, made.x);
            double z = made.z - outside.z * shareLetThrough(outside.z + step.z, made.z);
            double along = (x * step.x + z * step.z) / length;
            return along >= length - ROUNDING ? length : Math.max(0, along);
        }

        private static double shareLetThrough(double asked, double made) {
            return Math.abs(asked) <= ROUNDING ? 1 : Math.clamp(made / asked, 0, 1);
        }
    }
}
