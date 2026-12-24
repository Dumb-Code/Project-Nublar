package net.dumbcode.projectnublar.entity.dinosaur.animation;

import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.util.DinoAnimationAvailability;
import net.dumbcode.projectnublar.util.DinoAnimationLengths;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.jetbrains.annotations.Nullable;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.state.AnimationTest;

import java.util.function.Function;

/**
 * Chooses a dinosaur's animations on the client (fix P10), for every species: each state plays the first
 * {@link AnimationChoice} candidate the species has ({@link DinoAnimationAvailability}), or a random one for
 * variants. Two controllers use it:
 * <ul>
 *   <li>{@link #movement}: stand, walk or run from the smoothed ground speed, with a minimum time in each gait, and
 *       the leg cycle rate scaled by the ground speed over the species' own stride ({@link MovementGait}, fix P12a,
 *       Task 45). It stops for a dead animal, so a corpse that knockback slides does not walk.</li>
 *   <li>{@link #main}, in priority order: dead, flinch, roar, attack, the server's one-shot action
 *       ({@link OneShotAction}: call, sentry, startled), sit down, get up, rest, drink, eat, swim, standing idle.
 *       Eat, drink and get up play the idle choice when the species has none of their names; dead plays
 *       nothing then (base pose). A get-up with no animation of its own, and every idle while the herd travels
 *       ({@link Dinosaur#herdTravels}) or the animal floats in deep water, play the main idle only (P13b).</li>
 * </ul>
 * Variant picks (attack, eat, drink) are made when the state starts; the idle pick changes after its cycle
 * finishes or after 4-8 s, but not before one full cycle played, with the main idle weighted most. These picks use
 * client randomness: they are visual only. Nothing here allocates per frame.
 * <p>
 * Blends (P12a): the controllers blend into a new animation over {@link #MOVEMENT_TRANSITION_TICKS} and
 * {@link #MAIN_TRANSITION_TICKS}. Flinches and bites use {@link #REACTION_TRANSITION_TICKS},
 * except for a bite that takes the pose of a run ({@link #RUN_ATTACK_TRANSITION_TICKS}).
 * <p>
 * A missing name is never requested (GeckoLib logs an error, once for each name); the controller
 * stops instead.
 * <p>
 * Stop: in GeckoLib 5.5.8 a handler that only returns {@code STOP} ends a looping or holding clip
 * with GeckoLib's own end blend, which runs at the controller's speed and does not blend from the
 * pose on screen: it blends from the clip's end pose, or, before the clip's first loop wrap, from
 * the point the clip's start blended from. So every stop here ends the animation through
 * {@code reset()}. The movement controller first blends the legs back to rest over its transition
 * ticks ({@link #blendToRest}, Task 53), as GeckoLib 4 did, then ends it. The main controller ends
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
    /** Blend of the main controller into a new state or idle pick, in ticks. */
    public static final int MAIN_TRANSITION_TICKS = 5;
    /**
     * Blend into flinch and attack, in ticks: shorter, so the reaction does not lag the hit. GeckoLib 5.5.8 counts
     * these 2 ticks as 3 (the float seconds of {@link #MOVEMENT_TRANSITION_TICKS}), so the blend ends two thirds of
     * the way and the clip steps the last third, also in a hand-over.
     */
    public static final int REACTION_TRANSITION_TICKS = 2;
    /**
     * A bite out of a run can turn a Velociraptor foot by 129 degrees. Seven ticks is the
     * shortest full GeckoLib blend that keeps each step below 25 degrees at 20 frames per second.
     */
    private static final int RUN_ATTACK_TRANSITION_TICKS = 7;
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

    // Action starts belong to both the client tick and the frame.
    private final Actions actions = new Actions(this::pickAction);

    // State of the main controller.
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
            this.strides = MovementGait.strides(BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath());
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

        observeActions();
    }

    /** A frame can see a synced flag before the next tick. Both take the same start. */
    private @Nullable Action observeActions() {
        Dinosaur dino = this.dinosaur;
        return this.actions.observe(dino.isAttacking(), dino.oneShot(), dino.isDrinking(),
                dino.isEating());
    }

    /** Each flag keeps its pick while a higher action plays. */
    static final class Actions {
        private final Function<AnimationChoice, RawAnimation> picker;
        private final Action attack = new Action();
        private final Action oneShot = new Action();
        private final Action drink = new Action();
        private final Action eat = new Action();

        Actions(Function<AnimationChoice, RawAnimation> picker) {
            this.picker = picker;
        }

        @Nullable Action observe(boolean attacking, OneShotAction shot, boolean drinking,
                boolean eating) {
            this.attack.update(attacking ? AnimationChoice.ATTACK : null, this.picker);
            this.oneShot.update(shot.choice(), this.picker);
            this.drink.update(drinking ? AnimationChoice.DRINK : null, this.picker);
            this.eat.update(eating ? AnimationChoice.EAT : null, this.picker);

            if (attacking) {
                return this.attack;
            }
            if (this.oneShot.clip != null) {
                return this.oneShot;
            }
            if (drinking) {
                return this.drink;
            }
            return eating ? this.eat : null;
        }
    }

    /** One pick and one start per change of the synced state, even if the clip repeats. */
    static final class Action {
        private @Nullable AnimationChoice choice;
        private @Nullable RawAnimation clip;
        private boolean pending;

        private void update(@Nullable AnimationChoice next,
                Function<AnimationChoice, RawAnimation> picker) {
            if (next == this.choice) {
                return;
            }
            this.choice = next;
            this.clip = next == null ? null : picker.apply(next);
            this.pending = this.clip != null;
        }

        PlayState play(AnimationTest<?> state, @Nullable RestartableAnimationController<?> movement,
                MovementGait.Gait gait) {
            assert this.clip != null;
            RestartableAnimationController<?> controller =
                    (RestartableAnimationController<?>) state.controller();
            // GeckoLib starts a different clip itself, including one that resumes after a cut.
            // Only a fresh pick of the same clip needs a reset.
            if (this.clip.equals(controller.getCurrentRawAnimation())) {
                if (!this.pending) {
                    return PlayState.CONTINUE;
                }
                controller.forceAnimationReset();
            }
            this.pending = false;
            boolean attack = this.choice == AnimationChoice.ATTACK;
            if (attack && gait == MovementGait.Gait.RUN && movement != null
                    && movement.isAnimatingBones() && !controller.isAnimatingBones()) {
                controller.setTransitionTicks(RUN_ATTACK_TRANSITION_TICKS);
                controller.setAnimation(this.clip, movement,
                        RestartableAnimationController.HandOver.PREVIOUS_SHARED_BONES);
                return PlayState.CONTINUE;
            }
            controller.setTransitionTicks(attack
                    ? REACTION_TRANSITION_TICKS : MAIN_TRANSITION_TICKS);
            return playMain(state, this.clip, movement);
        }
    }

    /**
     * The movement controller: walk or run while the gait moves, never for a dead animal (replaces GeckoLib's generic
     * walk controller). The leg cycle plays at {@link MovementGait#animationSpeed}, its ease-in at
     * speed 1 ({@link #playGait}). The controller must be a
     * {@link RestartableAnimationController}, so a stop can blend the legs to rest.
     */
    public PlayState movement(AnimationTest<Dinosaur> state) {
        this.movementController = (RestartableAnimationController<?>) state.controller();
        if (this.dinosaur.isDeadOrDying() || !this.gait.moving()) {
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
        return playGait(state, animation, this.gait.animationSpeed(), this.mainController);
    }

    /**
     * Blends into a walk or run for {@link #MOVEMENT_TRANSITION_TICKS} at speed 1, then plays
     * the legs at the current gait rate. A start from a stand takes the whole main pose.
     *
     * <p>GeckoLib advances time before it calls the handler. On the frame that selects a new
     * clip, {@code isTransitioning()} still describes the old clip. Set speed 1 on that frame
     * too. Only the first stage is the ease-in. The last stage is also a transition while
     * GeckoLib wraps a loop, and the next stride must keep the gait rate.
     */
    static PlayState playGait(AnimationTest<?> state, RawAnimation animation, double gaitRate,
            @Nullable RestartableAnimationController<?> main) {
        RestartableAnimationController<?> controller = (RestartableAnimationController<?>) state.controller();
        boolean starting = !animation.equals(controller.getCurrentRawAnimation());
        controller.setAnimationSpeed(starting || controller.isInFirstStage() ? 1D : gaitRate);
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
        Action action = observeActions();
        if (dino.isDeadOrDying()) {
            return play(state, AnimationChoice.DEAD, first(AnimationChoice.DEAD));
        }
        if (dino.isFlinching()) {
            return play(state, AnimationChoice.FLINCH, first(AnimationChoice.FLINCH));
        }
        if (dino.isRoaring()) {
            return play(state, AnimationChoice.ROAR, first(AnimationChoice.ROAR));
        }
        if (action == this.actions.attack || action == this.actions.oneShot) {
            return playAction(state, action);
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
        if (action != null) {
            return playAction(state, action);
        }
        if (floats() && this.gait.moving()) {
            return play(state, AnimationChoice.SWIM, first(AnimationChoice.SWIM));
        }
        if (!this.gait.moving() && dino.isIdle()) {
            return idle(state, AnimationChoice.mainIdleOnly(AnimationChoice.IDLE, dino.herdTravels(), floats()));
        }
        return stopController(state);
    }

    private PlayState playAction(AnimationTest<Dinosaur> state, Action action) {
        assert action.choice != null;
        if (action.clip == null) {
            return play(state, action.choice, null);
        }
        return action.play(state, this.movementController, this.gait.gait());
    }

    /** Whether the animal is in deep water. The server's flag, not {@code isInWater}: an animal that wades walks. */
    private boolean floats() {
        return this.dinosaur.getEntityData().get(Dinosaur.IS_SWIMMING_STATE);
    }

    /** Plays {@code animation} for {@code choice}, or the choice's fallback when the species has none. */
    private PlayState play(AnimationTest<Dinosaur> state, AnimationChoice choice, @Nullable RawAnimation animation) {
        if (animation != null) {
            state.controller().setTransitionTicks(choice == AnimationChoice.FLINCH
                    ? REACTION_TRANSITION_TICKS : MAIN_TRANSITION_TICKS);
            return playMain(state, animation, this.movementController);
        }
        if (AnimationChoice.resolve(choice, false) == AnimationChoice.IDLE) {
            return idle(state, AnimationChoice.mainIdleOnly(choice, this.dinosaur.herdTravels(), floats()));
        }
        return stopController(state);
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
        state.controller().setTransitionTicks(MAIN_TRANSITION_TICKS);
        long now = this.dinosaur.tickCount;
        if (mainOnly) {
            return mainIdle(state, now);
        }
        RawAnimation playing = state.controller().getCurrentRawAnimation();
        boolean finished = playing != null && playing == this.idlePick
                && state.controller().hasAnimationFinished();
        boolean picked = this.idlePick == null || AnimationChoice.shouldRepickIdle(finished, now, this.idlePickedAt, this.idleChangeAt);
        if (picked) {
            int index = pickIndex(AnimationChoice.IDLE);
            if (index < 0) {
                return stopController(state);
            }
            RawAnimation next = DinoAnimationAvailability.raw(AnimationChoice.IDLE, index);
            if (next == this.idlePick && finished) {
                ((RestartableAnimationController<?>) state.controller()).forceAnimationReset();
            }
            this.idlePick = next;
            this.idleTimerTicks = AnimationChoice.idleTicks(this.dinosaur.getRandom().nextDouble());
            this.idleCycleTicks = DinoAnimationLengths.lengthTicks(this.dinosaur.getType(), AnimationChoice.IDLE, index);
        }
        if (AnimationChoice.idleTimerStarts(picked, playing == this.idlePick)) {
            this.idlePickedAt = now;
            this.idleChangeAt = AnimationChoice.idleChangeAt(now, this.idleTimerTicks, this.idleCycleTicks, MAIN_TRANSITION_TICKS);
        }
        return playMain(state, this.idlePick, this.movementController);
    }

    /**
     * The main idle for {@link #idle} with {@code mainOnly}: the first idle candidate the species has. Every
     * species' {@code misc.idle} loops (its file), so no finished-cycle restart is needed here.
     */
    private PlayState mainIdle(AnimationTest<Dinosaur> state, long now) {
        int[] available = DinoAnimationAvailability.available(this.dinosaur.getType(), AnimationChoice.IDLE);
        if (available.length == 0) {
            return stopController(state);
        }
        RawAnimation main = DinoAnimationAvailability.raw(AnimationChoice.IDLE, available[0]);
        if (this.idlePick != main) {
            this.idlePick = main;
            this.idleTimerTicks = AnimationChoice.idleTicks(this.dinosaur.getRandom().nextDouble());
            this.idleCycleTicks = DinoAnimationLengths.lengthTicks(this.dinosaur.getType(), AnimationChoice.IDLE, available[0]);
        }
        this.idlePickedAt = now;
        this.idleChangeAt = AnimationChoice.idleChangeAt(now, this.idleTimerTicks, this.idleCycleTicks, MAIN_TRANSITION_TICKS);
        return playMain(state, main, this.movementController);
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

    /** A one-shot uses the first available clip. Attack, eat and drink use a random variant. */
    private @Nullable RawAnimation pickAction(AnimationChoice choice) {
        if (choice != AnimationChoice.ATTACK && choice != AnimationChoice.EAT
                && choice != AnimationChoice.DRINK) {
            return first(choice);
        }
        int index = pickIndex(choice);
        return index < 0 ? null : DinoAnimationAvailability.raw(choice, index);
    }

    /** The candidate index of a random variant of {@code choice} among those the species has, or -1. */
    private int pickIndex(AnimationChoice choice) {
        int[] available = DinoAnimationAvailability.available(this.dinosaur.getType(), choice);
        return choice.pick(available, this.dinosaur.getRandom().nextDouble());
    }
}
