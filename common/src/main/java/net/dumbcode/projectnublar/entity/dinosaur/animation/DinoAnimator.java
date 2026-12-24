package net.dumbcode.projectnublar.entity.dinosaur.animation;

import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.TurnIntent;
import net.dumbcode.projectnublar.util.DinoAnimationAvailability;
import net.dumbcode.projectnublar.util.DinoAnimationLengths;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.jetbrains.annotations.Nullable;
import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.state.AnimationTest;
import com.geckolib.animation.state.AnimationTimeline;
import com.geckolib.cache.GeckoLibResources;
import com.geckolib.cache.animation.Animation;
import com.geckolib.cache.animation.BakedAnimations;
import com.geckolib.cache.animation.BoneAnimation;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;

import java.util.Arrays;

/**
 * Chooses a dinosaur's animations on the client (fix P10), for every species: each state plays the first
 * {@link AnimationChoice} candidate the species has ({@link DinoAnimationAvailability}), or a random one for
 * variants. Four controllers use it:
 * <ul>
 *   <li>{@link #movement}: stand, walk or run from the smoothed ground speed, with a minimum time in each gait, and
 *       the leg cycle rate scaled by the ground speed over the species' own stride ({@link MovementGait}, fix P12a,
 *       Task 45). While the animal turns where it stands ({@link Dinosaur#getTurnIntent}) the walk clip plays at a
 *       slow pace, for every species, so no animal spins on still legs (D346, D1115). It stops for a dead animal, so a
 *       corpse that knockback slides does not walk.</li>
 *   <li>{@link #main}, in priority order: dead, flinch, roar, attack, the server's one-shot action
 *       ({@link OneShotAction}: call, sentry, startled), sit down, get up, rest, drink, eat, swim, standing idle.
 *       Eat, drink and get up play the idle choice when the species has none of their names; dead plays
 *       nothing then (base pose). A get-up with no animation of its own, and every idle while the herd travels
 *       ({@link Dinosaur#herdTravels}) or the animal floats in deep water, play the main idle only (P13b).</li>
 *   <li>{@link #turnPose}: while the animal steps through a turn, the species' turn pose, added to the walk on the
 *       bones of the body ({@link TurnPoseController}). Only the Tyrannosaurus and the Velociraptor have one.</li>
 *   <li>{@link #stance}: while the animal stands, its feet stay where its last walk put them ({@link Stance}), until it
 *       walks on or an action moves its legs. After some seconds it steps back into its default pose.</li>
 * </ul>
 * Variant picks (attack, eat, drink) are made when the state starts; the idle pick changes after its cycle
 * finishes or after 4-8 s, but not before one full cycle played, with the main idle weighted most. These picks use
 * client randomness: they are visual only. Nothing here allocates per frame.
 * <p>
 * Blends (P12a): the controllers blend into a new animation over {@link #MOVEMENT_TRANSITION_TICKS} and
 * {@link #MAIN_TRANSITION_TICKS} instead of snapping; flinch and attack use the shorter
 * {@link #REACTION_TRANSITION_TICKS}, so a hit or a bite shows at once.
 * <p>
 * A missing name is never requested (GeckoLib logs an error, once for each name); the controller
 * stops instead.
 * <p>
 * Stop: in GeckoLib 5.5.8 a handler that only returns {@code STOP} ends a looping or holding clip
 * with GeckoLib's own end blend, which runs at the controller's speed and does not blend from the
 * pose on screen: it blends from the clip's end pose, or, before the clip's first loop wrap, from
 * the point the clip's start blended from. So every stop here ends the animation through
 * {@code reset()}. The movement controller first blends the legs back to rest over its transition
 * ticks ({@link #blendToRest}, Task 53), as GeckoLib 4 did, then ends it; the stance controller adds the
 * pose of the legs in the same ticks, so the feet do not slide. The main controller ends
 * at once ({@link #stopController}): it is written over the walk, so a blend to rest would hold the
 * bones it shares with the walk on a fading pose and hide the walk. It stops mostly when a walk
 * starts, and the walk has then taken its pose over (hand-over).
 * <p>
 * Hand-over (Task 58): a start with nothing playing blends from the other controller's pose instead of from rest
 * ({@link RestartableAnimationController}), so the shared bones do not snap to rest when one controller stops as the
 * other starts. A walk or run takes the main controller's whole pose ({@link #playGait}), so a bone only the main
 * clip moves fades to rest in the walk's ease-in. A main clip blends from the movement controller's pose (the stop
 * pose while it blends to rest) on the bones the main clip moves ({@link #playMain}); the movement controller keeps
 * the others. The pose handed over keeps its own clip time, so no bone that {@code query.anim_time} moves jumps. A
 * controller still in its own ease-in would hand over its clip's first frame, not the pose shown; at the usual walk
 * start the idle began when the gait stopped, at least {@link MovementGait#HOLD_TICKS} earlier, and main clips play
 * at GeckoLib's default speed 1 (nothing here sets another), so their ease-in is over, as the walk's is (Task 56).
 * The hold does not cover the other way: a main clip (an attack, a flinch, a roar) that starts within
 * {@link #MOVEMENT_TRANSITION_TICKS} of a gait start takes the walk's ease-in point, its first frame, not the pose
 * shown. That is no worse than before the hand-over, when every such start blended from rest.
 */
public final class DinoAnimator {
    /**
     * Blend of the movement controller into walk or run, in ticks (Mowzie's Mobs uses 4-5 on such controllers).
     * GeckoLib 5 plays a blend to its end only at some lengths (5, 7, 9, 10 ticks; none under 5), because it turns
     * the ticks into seconds as a float and counts a length a hair over n ticks as n + 1: 4 ticks end at 80 % and step.
     */
    public static final int MOVEMENT_TRANSITION_TICKS = 5;
    /**
     * Blend into a walk from a stand, in ticks: longer, because the whole body goes into the walk while the animal
     * speeds up slowly. In 5 ticks all bones of a Brachiosaurus together moved twice as much per tick as in its steady
     * walk. It gets shorter when the legs step fast ({@link RestartableAnimationController#blendSpeed}).
     */
    static final int WALK_START_TICKS = 13;
    /** The same when the legs still stand as the last walk left them: they are nearer to the walk. */
    static final int WALK_ON_TICKS = 10;
    /** Blend of the main controller into a new state or idle pick, in ticks. */
    public static final int MAIN_TRANSITION_TICKS = 5;
    /**
     * Blend into flinch and attack, in ticks: shorter, so the reaction does not lag the hit. GeckoLib 5.5.8 counts
     * these 2 ticks as 3 (the float seconds of {@link #MOVEMENT_TRANSITION_TICKS}), so the blend ends two thirds of
     * the way and the clip steps the last third, also in a hand-over.
     */
    public static final int REACTION_TRANSITION_TICKS = 2;
    /**
     * The pace of the legs in a turn on the spot, as a share of the animal's own walk (start value for the playtest).
     */
    static final double STEP_TURN_PACE = 0.75D;
    /**
     * After a turn on the spot the walk clip stays on until the walk takes over, unless the animal is slower than this:
     * then it stands. In blocks per tick, smoothed. A heavy animal needs some ticks after its turn to reach a walk.
     */
    private static final double STANDING_SPEED = 0.002D;
    /**
     * The legs step for a turn while the drawn body turns by this much in a tick, in degrees: as the server's {@code
     * Dinosaur.TURN_STEP_DEGREES}. A body that turns less eases into its new direction.
     */
    private static final float TURNING_DEGREES = 0.5F;
    /** The turn poses: one held pose each, with no steps. */
    private static final RawAnimation TURN_LEFT_POSE = RawAnimation.begin().thenPlayAndHold("turn_left");
    private static final RawAnimation TURN_RIGHT_POSE = RawAnimation.begin().thenPlayAndHold("turn_right");
    /** {@link #walkCycleTicks} before the first look-up. */
    private static final int CYCLE_NOT_READ = Integer.MIN_VALUE;

    private final Dinosaur dinosaur;
    /** The two controllers, kept from their handlers, so each can hand its pose to the other (hand-over). */
    private @Nullable RestartableAnimationController<?> movementController;
    private @Nullable RestartableAnimationController<?> mainController;

    // State from the client tick.
    private final MovementGait gait = new MovementGait();
    /** The species' walk and run lengths in ticks, read once ({@link DinoAnimationLengths}). */
    private int walkCycleTicks = CYCLE_NOT_READ;
    private int runCycleTicks;
    /** The species' leg strides, read with the lengths ({@link MovementGait#strides}). */
    private MovementGait.Strides strides = MovementGait.Strides.NOT_MEASURED;
    /** The walk and run clips for the gait at {@link #clipScale}; rebuilt when the render scale changes. */
    private MovementGait.LegClip walkClip = MovementGait.LegClip.NOT_MEASURED;
    private MovementGait.LegClip runClip = MovementGait.LegClip.NOT_MEASURED;
    /** The render scale the clips were built for; NaN before the first build. */
    private float clipScale = Float.NaN;
    /** The turn on the spot that the legs step for ({@link #followTurn}), and for how many ticks it has been so. */
    private TurnIntent turn = TurnIntent.NONE;
    private int turnTicks = MovementGait.HOLD_TICKS;
    /** The walk clip plays for a turn, or stays on from one until the walk takes over. */
    private boolean stepping;
    /** The rate of the walk clip in a turn on the spot. */
    private double stepRate = 1D;
    /** How far the walk or run clip goes on each frame. */
    private final LegClock legClock = new LegClock();
    /** Where the feet of the animal stand; with no stance until the species is read. */
    private Stance stance = new Stance(null);
    /** The species' pose for {@link #turn}; {@code null} with none. */
    private @Nullable RawAnimation turnPose;
    private boolean wasAttacking;
    private boolean wasEating;
    private boolean wasDrinking;
    private @Nullable RawAnimation attackPick;
    private @Nullable RawAnimation eatPick;
    private @Nullable RawAnimation drinkPick;
    private OneShotAction lastOneShot = OneShotAction.NONE;

    // State of the main controller.
    /** What {@link #main} last asked the controller to play; {@code null} after it stopped. */
    private @Nullable RawAnimation playing;
    /** Play this from its start even if it is already playing (a new attack, a new one-shot, a repeated idle). */
    private @Nullable RawAnimation restartTarget;
    private @Nullable RawAnimation idlePick;
    private long idlePickedAt;
    private long idleChangeAt;
    /** The pick's timer roll and cycle length, kept for a restart after an interruption. */
    private long idleTimerTicks;
    private int idleCycleTicks;

    public DinoAnimator(Dinosaur dinosaur) {
        this.dinosaur = dinosaur;
    }

    /** Once per client tick, after the entity moved: the gait and the starts of states. */
    public void clientTick() {
        if (this.walkCycleTicks == CYCLE_NOT_READ) {
            EntityType<?> type = this.dinosaur.getType();
            this.walkCycleTicks = DinoAnimationLengths.lengthTicks(type, AnimationChoice.WALK);
            this.runCycleTicks = DinoAnimationLengths.lengthTicks(type, AnimationChoice.RUN);
            String speciesId = BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath();
            this.strides = MovementGait.strides(speciesId);
            this.stance = new Stance(WalkLegs.of(speciesId));
        }
        // The render scale grows with the animal (growth stage, SIZE gene), and the speeds its leg clips are made
        // for grow with it.
        float scale = this.dinosaur.scaleFactor();
        if (scale != this.clipScale) {
            this.clipScale = scale;
            this.walkClip = MovementGait.LegClip.of(this.strides.walk(), scale, this.walkCycleTicks);
            // A species with no run clip plays its walk for a run (movement()), so its run is the walk clip.
            this.runClip = this.runCycleTicks == AnimationChoice.LENGTH_NOT_DEFINED
                    ? this.walkClip
                    : MovementGait.LegClip.of(this.strides.run(), scale, this.runCycleTicks);
        }
        double dx = this.dinosaur.getX() - this.dinosaur.xo;
        double dz = this.dinosaur.getZ() - this.dinosaur.zo;
        double groundSpeed = Math.sqrt(dx * dx + dz * dz);
        double attribute = this.dinosaur.getAttributeBaseValue(Attributes.MOVEMENT_SPEED);
        if (floats()) {
            this.gait.swimTick(groundSpeed, attribute, this.walkClip, this.runClip);
        } else {
            this.gait.tick(groundSpeed, attribute, this.walkClip, this.runClip);
        }
        followTurn();
        this.legClock.tick(legRate());

        boolean attacking = this.dinosaur.isAttacking();
        if (attacking && !this.wasAttacking) {
            this.attackPick = pick(AnimationChoice.ATTACK);
            this.restartTarget = this.attackPick;
        }
        this.wasAttacking = attacking;
        boolean eating = this.dinosaur.isEating();
        if (eating && !this.wasEating) {
            this.eatPick = pick(AnimationChoice.EAT);
        }
        this.wasEating = eating;
        boolean drinking = this.dinosaur.isDrinking();
        if (drinking && !this.wasDrinking) {
            this.drinkPick = pick(AnimationChoice.DRINK);
        }
        this.wasDrinking = drinking;

        OneShotAction oneShot = this.dinosaur.oneShot();
        if (oneShot != this.lastOneShot && oneShot != OneShotAction.NONE) {
            this.restartTarget = first(oneShot.choice());
        }
        this.lastOneShot = oneShot;
    }

    /**
     * Follows the server's turn intent, the one sign of a turn on the spot: the gait of such an animal stands. Like a
     * gait, a turn lasts at least {@link MovementGait#HOLD_TICKS} before it changes. Each counts for itself: a turn can
     * start while the last walk still blends out, and it goes on from the pose that shows
     * ({@link RestartableAnimationController#blendsFromFadingPose}).
     */
    private void followTurn() {
        TurnIntent wanted = this.dinosaur.getTurnIntent();
        if (this.turnTicks < MovementGait.HOLD_TICKS) {
            this.turnTicks++;
        }
        if (wanted != this.turn && this.turnTicks >= MovementGait.HOLD_TICKS) {
            this.turn = wanted;
            this.turnTicks = 0;
            this.turnPose = findTurnPose(wanted);
        }
        if (this.turn != TurnIntent.NONE) {
            this.stepping = true;
            this.stepRate = stepRate();
        } else if (this.gait.moving() || this.gait.groundSpeed() < STANDING_SPEED) {
            this.stepping = false;
        }
    }

    private double legRate() {
        double groundRate = this.gait.moving() ? this.gait.animationSpeed() : MovementGait.MIN_ANIMATION_SPEED;
        float bodyTurn = Mth.degreesDifferenceAbs(this.dinosaur.yBodyRotO, this.dinosaur.yBodyRot);
        return legRate(groundRate, this.stepRate, this.stepping, bodyTurn);
    }

    /**
     * Returns the rate of the walk or run clip in one tick: that of the ground, and at least the pace of a turn while
     * the body turns. When the body has its new direction, the legs are at once at the pace of the ground, also while
     * the turn intent lasts on. Package-private for the test.
     *
     * @param groundRate the rate at which the clip keeps pace with the ground
     * @param stepRate   the rate of a turn on the spot
     * @param isStepping whether the animal is in a turn on the spot
     * @param bodyTurn   how far the drawn body turns in this tick, in degrees, 0 or more
     */
    static double legRate(double groundRate, double stepRate, boolean isStepping, float bodyTurn) {
        return isStepping && bodyTurn >= TURNING_DEGREES ? Math.max(groundRate, stepRate) : groundRate;
    }

    /** The rate at which the walk clip keeps pace with {@link #STEP_TURN_PACE} of the animal's walk. */
    private double stepRate() {
        double authored = this.walkClip.authoredSpeed();
        if (authored <= 0D) {
            return 1D;
        }
        double rate = STEP_TURN_PACE * this.dinosaur.walkBlocksPerTick() / authored;
        return Math.max(MovementGait.MIN_ANIMATION_SPEED, Math.min(MovementGait.MAX_ANIMATION_SPEED, rate));
    }

    /**
     * The pose of the species for a turn, or {@code null} when its file has none. Asked once per turn, and not through
     * {@link DinoAnimationAvailability}, which warns of each species with no clip: four species have none yet.
     */
    private @Nullable RawAnimation findTurnPose(TurnIntent intent) {
        if (intent == TurnIntent.NONE) {
            return null;
        }
        Identifier key = BuiltInRegistries.ENTITY_TYPE.getKey(this.dinosaur.getType());
        BakedAnimations clips = GeckoLibResources.getBakedAnimations().cache()
                .get(Identifier.fromNamespaceAndPath(key.getNamespace(), "entity/" + key.getPath()));
        RawAnimation pose = intent == TurnIntent.LEFT ? TURN_LEFT_POSE : TURN_RIGHT_POSE;
        return clips != null && clips.getAnimation(pose.getAnimationStages().getFirst().animationName()) != null
                ? pose : null;
    }

    /** Whether the walk or the run clip plays: for the gait, or for a turn on the spot. */
    private boolean legsMove() {
        return this.gait.moving() || this.stepping && !floats();
    }

    /**
     * The movement controller: walk or run while the gait moves, or the walk at a slow pace while the animal turns where
     * it stands; never for a dead animal (replaces GeckoLib's generic walk controller). The leg cycle plays at
     * {@link #legRate}, its ease-in at a speed of at least 1 ({@link #playGait}), and the clip runs on at its own rate
     * under that ease-in, so the feet step from the first tick. On each frame the clip goes as far as the body is drawn
     * to go ({@link RestartableAnimationController#followLegs}). A walk starts in the phase in which the animal stands
     * ({@link Stance#walks}). The controller must be a {@link RestartableAnimationController}, so a stop can blend the
     * legs to rest.
     */
    public PlayState movement(AnimationTest<Dinosaur> state) {
        this.movementController = (RestartableAnimationController<?>) state.controller();
        if (this.dinosaur.isDeadOrDying() || !legsMove()) {
            this.stance.stops(this.movementController);
            return blendToRest(state);
        }
        AnimationChoice choice = this.gait.gait() == MovementGait.Gait.RUN ? AnimationChoice.RUN : AnimationChoice.WALK;
        RawAnimation animation = first(choice);
        if (animation == null) {
            AnimationChoice fallback = AnimationChoice.resolve(choice, false);
            animation = fallback == null ? null : first(fallback);
        }
        if (animation == null) {
            return blendToRest(state);
        }
        boolean isWalk = choice == AnimationChoice.WALK;
        this.movementController.followLegs(this.legClock, this.stance.walks(isWalk, this.legClock.rate()));
        this.movementController.setTransitionTicks(
                this.movementController.isAtRest() ? this.stance.blendTicks() : MOVEMENT_TRANSITION_TICKS);
        return playGait(state, animation, this.legClock.rate(), this.mainController);
    }

    /** Returns a new controller for the stance of one animal. It is registered after those that it adds to. */
    public AnimationController<Dinosaur> newStanceController() {
        return new StanceController<>("stance", MOVEMENT_TRANSITION_TICKS, this::stance,
                StanceController.standsSeconds(this.dinosaur.getId()));
    }

    /**
     * The stance controller: it keeps the feet in their place while the animal stands, and later takes the legs back to
     * the default pose ({@link Stance#play}).
     */
    private PlayState stance(AnimationTest<Dinosaur> state) {
        boolean isOnFeet = !legsMove() && !floats() && !this.dinosaur.isDeadOrDying();
        return this.stance.play((StanceController<?>) state.controller(), first(AnimationChoice.WALK), isOnFeet,
                this.mainController);
    }

    /**
     * Plays the walk or run clip {@code animation} at the gait's leg rate {@code gaitRate}, but its ease-in at a speed
     * of at least 1 (Task 56). A start with nothing playing blends from the whole pose of the main controller
     * {@code main} (class comment, hand-over), which usually stops on the same frame; an attack, eat or drink plays
     * on. Package-private for the test.
     * <p>
     * Why: GeckoLib plays the ease-in at the controller's speed, so at a slow walk's rate (0.25 when a Velociraptor
     * grazes) it lasted 5 / 0.25 = 20 ticks, longer than a gait's shortest hold ({@link MovementGait#HOLD_TICKS}).
     * During an ease-in GeckoLib's point is the clip's first frame, not the pose shown, and a stop
     * ({@link #blendToRest}) or a walk to run switch blends from that point: a jump of up to the whole first-frame
     * pose. At a speed of at least 1 the ease-in lasts at most {@link #MOVEMENT_TRANSITION_TICKS}, so every stop and
     * every switch starts from the pose on screen. A walk from a stand eases in for longer, and the controller itself
     * goes on from the pose on screen there ({@link Stance#blendTicks}).
     * <p>
     * GeckoLib reads the speed before it calls the handler, and on the frame a clip starts the controller is not yet
     * in its ease-in: the first frame of an ease-in still plays at the gait rate, so it lasts up to one render frame
     * longer than the transition ticks.
     */
    static PlayState playGait(AnimationTest<?> state, RawAnimation animation, double gaitRate,
            @Nullable RestartableAnimationController<?> main) {
        RestartableAnimationController<?> controller = (RestartableAnimationController<?>) state.controller();
        controller.setAnimationSpeed(controller.isEasingIn() ? Math.max(1D, gaitRate) : gaitRate);
        controller.setAnimation(animation, main, RestartableAnimationController.HandOver.WHOLE_POSE);
        return PlayState.CONTINUE;
    }

    /**
     * The main controller: action states in priority order (class comment). The controller must be a
     * {@link RestartableAnimationController}, so a state can start its animation again.
     */
    public PlayState main(AnimationTest<Dinosaur> state) {
        this.mainController = (RestartableAnimationController<?>) state.controller();
        Dinosaur dino = this.dinosaur;
        boolean reaction = !dino.isDeadOrDying() && (dino.isFlinching() || dino.isAttacking());
        state.controller().setTransitionTicks(reaction ? REACTION_TRANSITION_TICKS : MAIN_TRANSITION_TICKS);
        if (dino.isDeadOrDying()) {
            return play(state, AnimationChoice.DEAD, first(AnimationChoice.DEAD));
        }
        if (dino.isFlinching()) {
            return play(state, AnimationChoice.FLINCH, first(AnimationChoice.FLINCH));
        }
        if (dino.isRoaring()) {
            return play(state, AnimationChoice.ROAR, first(AnimationChoice.ROAR));
        }
        if (dino.isAttacking()) {
            if (this.attackPick == null) {
                this.attackPick = pick(AnimationChoice.ATTACK);
            }
            return play(state, AnimationChoice.ATTACK, this.attackPick);
        }
        OneShotAction oneShot = dino.oneShot();
        if (oneShot != OneShotAction.NONE) {
            RawAnimation animation = first(oneShot.choice());
            if (animation != null) {
                return set(state, animation);
            }
        }
        if (dino.isSitting()) {
            return play(state, AnimationChoice.SIT, first(AnimationChoice.SIT));
        }
        if (dino.isRising()) {
            return play(state, AnimationChoice.GET_UP, first(AnimationChoice.GET_UP));
        }
        if (dino.isResting()) {
            return play(state, AnimationChoice.REST, first(AnimationChoice.REST));
        }
        if (dino.isDrinking()) {
            return play(state, AnimationChoice.DRINK, this.drinkPick != null ? this.drinkPick : first(AnimationChoice.DRINK));
        }
        if (dino.isEating()) {
            return play(state, AnimationChoice.EAT, this.eatPick != null ? this.eatPick : first(AnimationChoice.EAT));
        }
        if (floats() && this.gait.moving()) {
            return play(state, AnimationChoice.SWIM, first(AnimationChoice.SWIM));
        }
        if (!legsMove() && dino.isIdle()) {
            return idle(state, AnimationChoice.mainIdleOnly(AnimationChoice.IDLE, dino.herdTravels(), floats()));
        }
        return stop(state);
    }

    /**
     * Returns a new controller for the turn pose of one animal. It is registered after the other two, because it adds
     * its pose to theirs.
     */
    public AnimationController<Dinosaur> newTurnPoseController() {
        return new TurnPoseController<>("turn_pose", MOVEMENT_TRANSITION_TICKS, this::turnPose);
    }

    /**
     * The turn pose controller: the species' pose while the animal steps through a turn, blended in and out over the
     * transition ticks. Not while the main controller plays an action, whose own pose counts.
     */
    private PlayState turnPose(AnimationTest<Dinosaur> state) {
        if (this.turnPose == null || this.playing != null || floats() || this.dinosaur.isDeadOrDying()) {
            return blendToRest(state);
        }
        state.controller().setAnimation(this.turnPose);
        return PlayState.CONTINUE;
    }

    /** Whether the animal is in deep water. The server's flag, not {@code isInWater}: an animal that wades walks. */
    private boolean floats() {
        return this.dinosaur.getEntityData().get(Dinosaur.IS_SWIMMING_STATE);
    }

    /** Plays {@code animation} for {@code choice}, or the choice's fallback when the species has none. */
    private PlayState play(AnimationTest<Dinosaur> state, AnimationChoice choice, @Nullable RawAnimation animation) {
        if (animation != null) {
            return set(state, animation);
        }
        if (AnimationChoice.resolve(choice, false) == AnimationChoice.IDLE) {
            return idle(state, AnimationChoice.mainIdleOnly(choice, this.dinosaur.herdTravels(), floats()));
        }
        return stop(state);
    }

    /**
     * Standing idle: a weighted pick of the species' idles, changed after a finished cycle or after 4-8 s, but not
     * before one full cycle of the pick played ({@link AnimationChoice#idleChangeAt}). A pick that plays again after
     * an interruption starts from its first frame, so its timer starts again ({@link AnimationChoice#idleTimerStarts}).
     * <p>
     * {@code mainOnly} (P13b, {@link AnimationChoice#mainIdleOnly}: the herd travels, the animal floats, or a get-up
     * with no get-up animation): the main idle plays, a variant that plays blends out, and the main idle becomes the
     * pick with its timer held at its start. So the first variant comes one full timer (4-8 s) after the herd stops
     * travelling, the animal leaves the water or is up, not at once.
     */
    private PlayState idle(AnimationTest<Dinosaur> state, boolean mainOnly) {
        long now = this.dinosaur.tickCount;
        if (mainOnly) {
            return mainIdle(state, now);
        }
        boolean finished = this.playing != null && this.playing == this.idlePick && state.controller().hasAnimationFinished();
        boolean picked = this.idlePick == null || AnimationChoice.shouldRepickIdle(finished, now, this.idlePickedAt, this.idleChangeAt);
        if (picked) {
            int index = pickIndex(AnimationChoice.IDLE);
            if (index < 0) {
                return stop(state);
            }
            RawAnimation next = DinoAnimationAvailability.raw(AnimationChoice.IDLE, index);
            if (next == this.idlePick && finished) {
                this.restartTarget = next;
            }
            this.idlePick = next;
            this.idleTimerTicks = AnimationChoice.idleTicks(this.dinosaur.getRandom().nextDouble());
            this.idleCycleTicks = DinoAnimationLengths.lengthTicks(this.dinosaur.getType(), AnimationChoice.IDLE, index);
        }
        if (AnimationChoice.idleTimerStarts(picked, this.playing == this.idlePick)) {
            this.idlePickedAt = now;
            this.idleChangeAt = AnimationChoice.idleChangeAt(now, this.idleTimerTicks, this.idleCycleTicks, MAIN_TRANSITION_TICKS);
        }
        return set(state, this.idlePick);
    }

    /**
     * The main idle for {@link #idle} with {@code mainOnly}: the first idle candidate the species has. Every
     * species' {@code misc.idle} loops (its file), so no finished-cycle restart is needed here.
     */
    private PlayState mainIdle(AnimationTest<Dinosaur> state, long now) {
        int[] available = DinoAnimationAvailability.available(this.dinosaur.getType(), AnimationChoice.IDLE);
        if (available.length == 0) {
            return stop(state);
        }
        RawAnimation main = DinoAnimationAvailability.raw(AnimationChoice.IDLE, available[0]);
        if (this.idlePick != main) {
            this.idlePick = main;
            this.idleTimerTicks = AnimationChoice.idleTicks(this.dinosaur.getRandom().nextDouble());
            this.idleCycleTicks = DinoAnimationLengths.lengthTicks(this.dinosaur.getType(), AnimationChoice.IDLE, available[0]);
        }
        this.idlePickedAt = now;
        this.idleChangeAt = AnimationChoice.idleChangeAt(now, this.idleTimerTicks, this.idleCycleTicks, MAIN_TRANSITION_TICKS);
        return set(state, main);
    }

    /**
     * Asks the controller to play {@code animation}. GeckoLib does not restart an animation it already plays,
     * so a new start of the same one (or the first play after a stop) forces a reset.
     */
    private PlayState set(AnimationTest<Dinosaur> state, RawAnimation animation) {
        if (animation != this.playing || animation == this.restartTarget) {
            ((RestartableAnimationController<?>) state.controller()).forceAnimationReset();
        }
        this.playing = animation;
        this.restartTarget = null;
        return playMain(state, animation, this.movementController);
    }

    /**
     * Plays the main clip {@code animation}. A start with nothing playing blends from the pose of the movement
     * controller {@code movement} on the bones the clip moves (class comment, hand-over): the movement controller
     * keeps playing or blending its other bones. Package-private for the test.
     */
    static PlayState playMain(AnimationTest<?> state, RawAnimation animation,
            @Nullable RestartableAnimationController<?> movement) {
        ((RestartableAnimationController<?>) state.controller())
                .setAnimation(animation, movement, RestartableAnimationController.HandOver.SHARED_BONES);
        return PlayState.CONTINUE;
    }

    /** Stops the main controller. */
    private PlayState stop(AnimationTest<Dinosaur> state) {
        this.playing = null;
        return stopController(state);
    }

    /**
     * Ends the controller's animation at once and returns {@code STOP}: in GeckoLib 5.5.8,
     * {@code STOP} alone ends the clip with GeckoLib's own end blend (class comment).
     * Package-private for the test.
     */
    static PlayState stopController(AnimationTest<?> state) {
        state.controller().reset();
        return PlayState.STOP;
    }

    /**
     * Stops the movement controller with a blend of the legs to rest, then ends its animation
     * ({@link RestartableAnimationController#blendToRest}). Package-private for the test.
     */
    static PlayState blendToRest(AnimationTest<?> state) {
        return ((RestartableAnimationController<?>) state.controller()).blendToRest();
    }

    private @Nullable RawAnimation first(AnimationChoice choice) {
        return DinoAnimationAvailability.first(this.dinosaur.getType(), choice);
    }

    /** A random variant of {@code choice} among those the species has, or {@code null}. */
    private @Nullable RawAnimation pick(AnimationChoice choice) {
        int index = pickIndex(choice);
        return index < 0 ? null : DinoAnimationAvailability.raw(choice, index);
    }

    /** The candidate index of a random variant of {@code choice} among those the species has, or -1. */
    private int pickIndex(AnimationChoice choice) {
        int[] available = DinoAnimationAvailability.available(this.dinosaur.getType(), choice);
        return choice.pick(available, this.dinosaur.getRandom().nextDouble());
    }

    /**
     * Adds a held pose to what the controllers before it play, on the bones of the body only (D1115): hips, shoulders,
     * belly, neck, head and tail. The turn clips hold a pose for some leg bones and arms too, and a leg with that pose
     * would stand still while the other one steps. GeckoLib skips the bones of a clip that the model does not have.
     * Package-private for the test.
     *
     * @param <T> the animatable type
     */
    static final class TurnPoseController<T extends GeoAnimatable> extends RestartableAnimationController<T> {
        /** The bones of the body, by how their names begin. */
        private static final String[] BODY_BONES = {"hips", "shoulders", "belly", "neck", "head", "tail"};

        TurnPoseController(String name, int transitionTicks, AnimationStateHandler<T> handler) {
            super(name, transitionTicks, handler);
            additiveAnimations();
        }

        /** GeckoLib's start of a clip, with a clip that moves only the body. It runs once per start of a pose. */
        @Override
        protected void initializeNewAnimation(T animatable, GeoRenderState renderState, GeoModel<T> model,
                double previousSpeed, int previousTransitionTicks) {
            super.initializeNewAnimation(animatable, renderState, model, previousSpeed, previousTransitionTicks);
            if (this.timeline == null || this.animationPoint == null) {
                return;
            }
            AnimationTimeline.Stage[] stages = this.timeline.stages().clone();
            Animation whole = null;
            Animation body = null;
            for (int i = 0; i < stages.length; i++) {
                AnimationTimeline.Stage stage = stages[i];
                if (stage.animation() != whole) {
                    // The blends round a clip hold the same clip object, and GeckoLib compares them by it.
                    whole = stage.animation();
                    body = bodyOf(whole);
                }
                stages[i] = new AnimationTimeline.Stage(stage.startTime(), stage.endTime(), stage.isTransition(), body,
                        stage.loopType());
            }
            this.timeline = new AnimationTimeline(stages);
            this.animationPoint = this.timeline.createAnimationPoint(this.timelineTime, null, this.easingOverride);
        }

        private static Animation bodyOf(Animation clip) {
            BoneAnimation[] kept = Arrays.stream(clip.boneAnimations())
                    .filter(bone -> isBodyBone(bone.boneName()))
                    .toArray(BoneAnimation[]::new);
            return new Animation(clip.name(), clip.length(), clip.loopType(), kept, clip.usedVariables(),
                    clip.keyframeMarkers());
        }

        static boolean isBodyBone(String name) {
            for (String start : BODY_BONES) {
                if (name.startsWith(start)) {
                    return true;
                }
            }
            return false;
        }
    }
}
