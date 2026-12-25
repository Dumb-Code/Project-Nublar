package net.dumbcode.projectnublar.entity.dinosaur.animation;

import it.unimi.dsi.fastutil.objects.ReferenceArraySet;
import java.util.Set;
import net.dumbcode.projectnublar.client.renderer.detail.RenderNotices;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.util.DinoAnimationAvailability;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.jetbrains.annotations.Nullable;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.state.AnimationTest;
import com.geckolib.animation.state.KeyFrameEvent;
import com.geckolib.cache.animation.keyframeevent.KeyFrameData;

import java.util.function.Function;

/**
 * Chooses a dinosaur's animations on the client (fix P10), for every species: each state plays the first
 * {@link AnimationChoice} candidate that the file of the animal's model has ({@link DinoAnimationAvailability}), or a
 * random one for variants. {@link ModelClips} keeps the picks and lengths of that file, and starts empty when the
 * animal gets another model and after a resource reload. Two controllers use it:
 * <ul>
 *   <li>{@link #movement}: stand, walk or run from the smoothed ground speed, with a minimum time in each gait, and
 *       the leg cycle rate scaled by the ground speed over the model's own stride ({@link MovementGait}, fix P12a,
 *       Task 45). It stops for a dead animal, so a corpse that knockback slides does not walk.</li>
 *   <li>{@link #main}, in priority order: dead, flinch, roar, attack, the server's one-shot action
 *       ({@link OneShotAction}: call, sentry, startled), sit down, get up, rest, drink, eat, swim, standing idle.
 *       Eat, drink and get up play the idle choice when the model has none of their names; dead plays
 *       nothing then (base pose). A rest with no clip of its own keeps the last frame of the lie-down clip
 *       ({@link ModelClips#rest}). A get-up with no animation of its own, and every idle while the herd travels
 *       ({@link Dinosaur#herdTravels}) or the animal floats in deep water, play the main idle only (P13b). An animal
 *       whose model has no main idle stands still in its place ({@link ModelClips#STAND_STILL}).</li>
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
 * starts, and the walk has then taken its pose over (hand-over). Only an animal that stands still
 * for want of a main idle blends to rest here too ({@link #show}): no walk plays then.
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
 * <p>
 * The age of a state: {@link #clientTick} notes when a state began whose clip plays once and stays on its last frame
 * ({@link #heldState}). It runs while no frame draws the animal, and a resource reload does not touch it. A clip that
 * could not follow its state is then set to the age of the state ({@link RestartableAnimationController}): when the
 * animal comes back into view, in the first frame that draws it, and when its clips start again from another file. So
 * an animal that died or lay down behind the player lies when he looks, and does not fall then. An animal that was in
 * the state when the client got it has no known start, and its first frame starts the clip.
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

    private final Dinosaur dinosaur;
    private final ClipSource source;
    /** The two controllers, kept from their handlers, so each can hand its pose to the other (hand-over). */
    private @Nullable RestartableAnimationController<?> movementController;
    private @Nullable RestartableAnimationController<?> mainController;

    // State from the client tick.
    private final MovementGait gait = new MovementGait();

    // Action starts belong to both the client tick and the frame.
    private final Actions actions = new Actions(this::pickAction);

    /**
     * The state whose clip stays on its last frame ({@link #heldState}), or null, and the client tick at which it
     * began. A state goes on while no frame draws the animal, and its clip does not.
     */
    private @Nullable AnimationChoice held;
    private long heldSince;
    /** Whether the client had the animal in another state before {@link #held}, so that its start is known. */
    private boolean sawHeldStart;
    /** Whether {@link #followHeldState} has looked at the animal before. */
    private boolean knowsState;

    /** What this animator keeps of the file of the model that the animal draws; null before {@link #followModel}. */
    private @Nullable ModelClips clips;
    /** The {@link #clips} of the last frame ({@link #restartChangedClips}); null before the first. */
    private @Nullable ModelClips clipsOfLastFrame;

    /**
     * The keyframe events that this animal reported ({@link #report}), by identity: a clip that repeats makes no new
     * text. A resource reload makes new ones, so the log can name them again.
     */
    private final Set<KeyFrameData> reportedEvents = new ReferenceArraySet<>();

    public DinoAnimator(Dinosaur dinosaur) {
        this(dinosaur, ModelClips::of);
    }

    /** An animator that gets its clips from {@code source}: a unit test has no loaded GeckoLib files. */
    DinoAnimator(Dinosaur dinosaur, ClipSource source) {
        this.dinosaur = dinosaur;
        this.source = source;
    }

    /** Gives the clips of a model, as {@link ModelClips#of(ModelClips, Identifier, Identifier)} does. */
    @FunctionalInterface
    interface ClipSource {
        /** Returns {@code before} for the same model with the same loaded file, else a new object. */
        ModelClips clipsOf(@Nullable ModelClips before, Identifier model, Identifier species);
    }

    /**
     * Returns the clips of the model that the animal draws now: with another model, or after a resource reload, new
     * ones with nothing picked, so an action that lasts gets a clip of the new file. The client tick and each handler
     * call it first; what they call then reads {@link #clips}.
     */
    private ModelClips followModel() {
        ModelClips now = this.source.clipsOf(this.clips, this.dinosaur.drawnModel(),
                EntityType.getKey(this.dinosaur.getType()));
        if (now != this.clips) {
            this.clips = now;
            this.actions.forgetPicks();
        }
        return now;
    }

    /**
     * Starts the running clip of each controller again when its file is another one than in the last frame: the animal
     * draws another model, or a resource reload loaded the files again. Nothing that this animator kept of the old
     * file stays: not a pick, not a length. GeckoLib alone would play the old walk on, because the new file has a walk
     * of the same name. The legs and the body blend from their last pose, as at every start. A clip that stays on its
     * last frame goes on at the age of its state: a dead animal does not fall again, and the one of a carcass, whose
     * time stands still, lies on. No allocation while the file is the same.
     */
    public void restartChangedClips() {
        ModelClips before = this.clipsOfLastFrame;
        this.clipsOfLastFrame = followModel();
        if (before == null || before == this.clipsOfLastFrame) {
            return;
        }
        this.reportedEvents.clear();
        restart(this.movementController);
        restart(this.mainController);
    }

    private static void restart(@Nullable RestartableAnimationController<?> controller) {
        if (controller != null) {
            controller.forceAnimationReset();
            controller.takeUpState();
        }
    }

    /**
     * Makes the log name each keyframe event of a clip that the mod has no handler for: a sound, a particle or an
     * instruction that an artist wrote into the clip. Today the mod handles none, so nothing plays for any of them.
     * With no handler at all GeckoLib would log a warning at every start of such a clip.
     *
     * @param controller a controller of this animal
     * @return {@code controller}
     */
    public AnimationController<Dinosaur> reportKeyframes(AnimationController<Dinosaur> controller) {
        return controller
                .setSoundKeyframeHandler(event -> report(event, event.keyframeData().getSound()))
                .setParticleKeyframeHandler(event -> report(event, event.keyframeData().getEffect()))
                .setCustomInstructionKeyframeHandler(event -> report(event, event.keyframeData().getInstructions()));
    }

    /** Logs the name of a keyframe event once for each clip until the next resource reload. */
    private void report(KeyFrameEvent<Dinosaur, ?> event, String name) {
        if (this.reportedEvents.add(event.keyframeData())) {
            String clip = event.controller().getCurrentAnimationPoint().animation().name();
            RenderNotices.once(RenderNotices.Reason.BAD_KEYFRAME_NAME,
                    name + " in " + clip + " of " + this.dinosaur.drawnModel().withPrefix("entity/"));
        }
    }

    /** Once per client tick, after the entity moved: the gait and the starts of states. */
    public void clientTick() {
        ModelClips clips = followModel();
        clips.followScale(this.dinosaur.scaleFactor());
        double dx = this.dinosaur.getX() - this.dinosaur.xo;
        double dz = this.dinosaur.getZ() - this.dinosaur.zo;
        double groundSpeed = Math.sqrt(dx * dx + dz * dz);
        double attribute = this.dinosaur.getAttributeBaseValue(Attributes.MOVEMENT_SPEED);
        if (floats()) {
            this.gait.swimTick(groundSpeed, attribute, clips.walkClip(), clips.runClip());
        } else {
            this.gait.tick(groundSpeed, attribute, clips.walkClip(), clips.runClip());
        }

        observeActions();
        followHeldState();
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

        /** Drops the picks, which came from another file: an action that lasts picks and starts again. */
        void forgetPicks() {
            this.attack.forget();
            this.oneShot.forget();
            this.drink.forget();
            this.eat.forget();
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

        private void forget() {
            this.choice = null;
            this.clip = null;
            this.pending = false;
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

    /** Notes the tick at which another held state began. The client tick calls it, and the main handler too. */
    private void followHeldState() {
        AnimationChoice now = heldState();
        if (now != this.held) {
            // With no clip of its own a rest goes on with the lie-down clip, so it is as old as the lie-down.
            boolean goesOn = this.held == AnimationChoice.SIT && now == AnimationChoice.REST;
            if (!goesOn) {
                this.heldSince = this.dinosaur.tickCount;
            }
            this.held = now;
            this.sawHeldStart = this.knowsState;
        }
        this.knowsState = true;
    }

    /**
     * Returns the state that {@link #main} shows now when a clip for it can play once and then stay on its last frame,
     * else null; the order is that of {@link #main}. Whether the file has that clip does not count here, so another
     * file changes neither the state nor its age; {@link #heldSeconds} asks for it.
     */
    private @Nullable AnimationChoice heldState() {
        Dinosaur dino = this.dinosaur;
        if (dino.isDeadOrDying()) {
            return AnimationChoice.DEAD;
        }
        if (dino.isFlinching()) {
            return AnimationChoice.FLINCH;
        }
        if (dino.isRoaring() || dino.isAttacking()) {
            return null;
        }
        OneShotAction oneShot = dino.oneShot();
        if (oneShot != OneShotAction.NONE && this.clips.first(oneShot.choice()) != null) {
            return oneShot.choice();
        }
        if (dino.isSitting()) {
            return AnimationChoice.SIT;
        }
        if (dino.isRising()) {
            return AnimationChoice.GET_UP;
        }
        return dino.isResting() ? AnimationChoice.REST : null;
    }

    /** The age of the held state in this frame, in seconds, or {@link RestartableAnimationController#NOT_HELD}. */
    private double heldSeconds(AnimationTest<Dinosaur> state) {
        if (this.held == null || !this.clips.holds(this.held)) {
            return RestartableAnimationController.NOT_HELD;
        }
        double ticks = state.renderState().getAnimatableAge() - this.heldSince;
        return Math.max(0D, ticks) / AnimationChoice.TICKS_PER_SECOND;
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
        ModelClips clips = followModel();
        RawAnimation animation = clips.first(choice);
        if (animation == null) {
            AnimationChoice fallback = AnimationChoice.resolve(choice, false);
            animation = fallback == null ? null : clips.first(fallback);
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
        boolean isFirstFrame = this.mainController == null;
        this.mainController = (RestartableAnimationController<?>) state.controller();
        Dinosaur dino = this.dinosaur;
        ModelClips clips = followModel();
        followHeldState();
        this.mainController.setStateSeconds(heldSeconds(state));
        if (isFirstFrame && this.sawHeldStart) {
            this.mainController.takeUpState();
        }
        Action action = observeActions();
        if (dino.isDeadOrDying()) {
            return play(state, AnimationChoice.DEAD, clips.first(AnimationChoice.DEAD));
        }
        if (dino.isFlinching()) {
            return play(state, AnimationChoice.FLINCH, clips.first(AnimationChoice.FLINCH));
        }
        if (dino.isRoaring()) {
            return play(state, AnimationChoice.ROAR, clips.first(AnimationChoice.ROAR));
        }
        if (action == this.actions.attack || action == this.actions.oneShot) {
            return playAction(state, action);
        }
        if (dino.isSitting()) {
            return play(state, AnimationChoice.SIT, clips.lieDown());
        }
        if (dino.isRising()) {
            return play(state, AnimationChoice.GET_UP, clips.first(AnimationChoice.GET_UP));
        }
        if (dino.isResting()) {
            return play(state, AnimationChoice.REST, clips.rest(this.sawHeldStart));
        }
        if (action != null) {
            return playAction(state, action);
        }
        if (floats() && this.gait.moving()) {
            return play(state, AnimationChoice.SWIM, clips.first(AnimationChoice.SWIM));
        }
        if (!this.gait.moving() && dino.isIdle()) {
            return idle(state, AnimationChoice.mainIdleOnly(AnimationChoice.IDLE, dino.herdTravels(), floats()));
        }
        return stop(state);
    }

    private PlayState playAction(AnimationTest<Dinosaur> state, Action action) {
        assert action.choice != null;
        if (action.clip == null) {
            return play(state, action.choice, null);
        }
        // The action decides on its own start. An idle that comes after it must start again.
        this.clips.play(action.clip);
        return action.play(state, this.movementController, this.gait.gait());
    }

    /** Whether the animal is in deep water. The server's flag, not {@code isInWater}: an animal that wades walks. */
    private boolean floats() {
        return this.dinosaur.getEntityData().get(Dinosaur.IS_SWIMMING_STATE);
    }

    /** Plays {@code animation} for {@code choice}, or the choice's fallback when the model has none. */
    private PlayState play(AnimationTest<Dinosaur> state, AnimationChoice choice, @Nullable RawAnimation animation) {
        if (animation != null) {
            state.controller().setTransitionTicks(choice == AnimationChoice.FLINCH
                    ? REACTION_TRANSITION_TICKS : MAIN_TRANSITION_TICKS);
            return set(state, animation);
        }
        if (AnimationChoice.resolve(choice, false) == AnimationChoice.IDLE) {
            return idle(state, AnimationChoice.mainIdleOnly(choice, this.dinosaur.herdTravels(), floats()));
        }
        return stop(state);
    }

    /**
     * Standing idle ({@link ModelClips#idle}): a weighted pick of the model's idles that changes now and then.
     * <p>
     * {@code mainOnly} (P13b, {@link AnimationChoice#mainIdleOnly}: the herd travels, the animal floats, or a get-up
     * with no get-up animation): the main idle plays ({@link ModelClips#mainIdle}), a variant that plays blends out,
     * and the main idle becomes the pick with its timer held at its start. So the first variant comes one full timer
     * (4-8 s) after the herd stops travelling, the animal leaves the water or is up, not at once. A model with no
     * main idle stands still for as long as the main idle would play, and never plays another idle in its place.
     * <p>
     * An animal on a screen, such as the ones of the Sequencer, plays the main idle alone too: the screen makes it as
     * large as its frame, and a head that sniffs the air or sneezes would leave that frame.
     */
    private PlayState idle(AnimationTest<Dinosaur> state, boolean mainOnly) {
        state.controller().setTransitionTicks(MAIN_TRANSITION_TICKS);
        long now = this.dinosaur.tickCount;
        RawAnimation idle;
        if (mainOnly || this.dinosaur.drawnSkin().screenRoom() != null) {
            idle = this.clips.mainIdle(now, this.dinosaur.getRandom());
        } else {
            boolean finished = this.clips.playsIdlePick() && state.controller().hasAnimationFinished();
            idle = this.clips.idle(finished, now, this.dinosaur.getRandom());
        }
        return set(state, idle);
    }

    /** Asks the controller to play {@code animation} ({@link #show}). */
    private PlayState set(AnimationTest<Dinosaur> state, RawAnimation animation) {
        return show(state, this.clips, animation, this.movementController);
    }

    /**
     * Asks the main controller to play {@code animation}, a clip of {@code clips}. GeckoLib does not restart an
     * animation it already plays, so a new start of the same one (or the first play after a stop) forces a reset.
     * Package-private for the test.
     * <p>
     * {@link ModelClips#STAND_STILL} is no clip: the pose of the clip before it blends to the base pose, and then
     * nothing plays. {@link ModelClips#LYING} is set to its end on every frame. GeckoLib starts a clip at its first
     * frame, whatever its time is set to, but the first frame of a blend still shows the pose before it. So the animal
     * lies from the second frame on, and the lie-down itself never shows. An animal that comes back into view lies in
     * the first frame already ({@link RestartableAnimationController#BACK_IN_VIEW}).
     */
    static PlayState show(AnimationTest<?> state, ModelClips clips, RawAnimation animation,
            @Nullable RestartableAnimationController<?> movement) {
        boolean starts = clips.play(animation);
        if (animation == ModelClips.STAND_STILL) {
            return blendToRest(state);
        }
        if (starts) {
            ((RestartableAnimationController<?>) state.controller()).forceAnimationReset();
        }
        playMain(state, animation, movement);
        if (animation == ModelClips.LYING) {
            // Both calls take a time past the end of the clip as its end.
            state.controller().setAnimationTime(Double.MAX_VALUE);
            ((RestartableAnimationController<?>) state.controller()).setStateSeconds(Double.MAX_VALUE);
        }
        return PlayState.CONTINUE;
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
        this.clips.stop();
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
     * Stops the controller with a blend of its bones to rest, then ends its animation
     * ({@link RestartableAnimationController#blendToRest}): the movement controller when the legs stop, the main one
     * for {@link ModelClips#STAND_STILL}. Package-private for the test.
     */
    static PlayState blendToRest(AnimationTest<?> state) {
        return ((RestartableAnimationController<?>) state.controller()).blendToRest();
    }

    /** A one-shot uses the first available clip. Attack, eat and drink use a random variant. */
    private @Nullable RawAnimation pickAction(AnimationChoice choice) {
        ModelClips picks = this.clips;
        RandomSource random = this.dinosaur.getRandom();
        return switch (choice) {
            case ATTACK -> {
                picks.startAttack(random);
                yield picks.attack(random);
            }
            case EAT -> {
                picks.startEating(random);
                yield picks.eat();
            }
            case DRINK -> {
                picks.startDrinking(random);
                yield picks.drink();
            }
            default -> picks.first(choice);
        };
    }
}
