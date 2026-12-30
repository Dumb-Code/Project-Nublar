package net.dumbcode.projectnublar.entity.dinosaur.animation;

import it.unimi.dsi.fastutil.objects.ReferenceArraySet;
import java.util.Set;
import net.dumbcode.projectnublar.client.renderer.detail.CarriedAnimals;
import net.dumbcode.projectnublar.client.renderer.detail.RenderNotices;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.GaitMix;
import net.dumbcode.projectnublar.entity.dinosaur.GaitNumbers;
import net.dumbcode.projectnublar.entity.dinosaur.animation.RestartableAnimationController.HandOver;
import net.dumbcode.projectnublar.util.DinoAnimationAvailability;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.state.AnimationPoint;
import com.geckolib.animation.state.AnimationTest;
import com.geckolib.animation.state.KeyFrameEvent;
import com.geckolib.cache.animation.Animation;
import com.geckolib.cache.animation.keyframeevent.KeyFrameData;

import java.util.function.Function;

/**
 * Chooses a dinosaur's animations on the client (fix P10), for every species: each state plays the first
 * {@link AnimationChoice} candidate that the file of the animal's model has ({@link DinoAnimationAvailability}), or a
 * random one for variants. {@link ModelClips} keeps the picks and lengths of that file, and starts empty when the
 * animal gets another model and after a resource reload. Three controllers use it:
 * <ul>
 *   <li>{@link #movement}: the legs while the body moves. They show the mix of the walk clip and the run clip
 *       ({@link MixedGait}) for the step of the animal ({@link GaitMix.Phase}), which each client tick moves on by the
 *       way of the body ({@link #followStep}): forward, or backward while the server walks the animal backward
 *       ({@link Dinosaur#REVERSING}). So no foot slides at any pace, and no clip changes between a walk and a run. An
 *       animal with two gaits ({@link TwoLegs}) shows its walk alone on four legs, and such a mix on two. It stops
 *       for a dead animal, so a corpse that knockback slides does not walk. In the low pose ({@code LowPose}) it shows
 *       the stalk clip in place of the mix, also while the animal stands ({@link #stalk}); the other two then play no
 *       idle and hold no feet. An action that moves the legs takes them from it.</li>
 *   <li>{@link #main}, in priority order: dead, flinch, roar, attack, the server's one-shot action
 *       ({@link OneShotAction}: startled), sit down, get up, rest, drink, eat, swim, standing idle.
 *       Eat, drink and get up play the idle choice when the model has none of their names; dead plays
 *       nothing then (base pose). A rest with no clip of its own keeps the last frame of the lie-down clip
 *       ({@link ModelClips#rest}). A get-up with no animation of its own, and every idle while the
 *       animal floats in deep water, play the main idle only (P13b). An animal
 *       whose model has no main idle stands still in its place ({@link ModelClips#STAND_STILL}).</li>
 *   <li>{@link #stance}: while the animal stands, its feet stay where its last walk put them ({@link Stance}), until it
 *       walks on or an action moves its legs. After the time that its species gives it steps back into its default
 *       pose.</li>
 * </ul>
 * The attack variant is picked when the state starts. A standing animal is calm in its main idle
 * for a time that its species gives, then it does one act to its end, and it is calm again ({@link
 * IdleRhythm}). These picks use client randomness: they are visual only. The server picks the
 * variant of a meal and of a drink ({@link Dinosaur#ACTION_VARIANT}), so every player sees the same
 * one. Nothing here allocates per frame.
 * <p>
 * Blends (P12a): the movement controller blends into a new animation over
 * {@link #MOVEMENT_TRANSITION_TICKS}, and the main one over the ticks of
 * {@link AnimationChoice#blendTicks}. An attack out of a walk or a run blends in longer
 * ({@link #MOVING_ATTACK_TRANSITION_TICKS}).
 * <p>
 * A missing name is never requested (GeckoLib logs an error, once for each name); the controller
 * stops instead.
 * <p>
 * Stop: in GeckoLib 5.5.8 a handler that only returns {@code STOP} ends a looping or holding clip
 * with GeckoLib's own end blend, which runs at the controller's speed and does not blend from the
 * pose on screen: it blends from the clip's end pose. So every stop here ends the animation through
 * {@code reset()}. The movement controller first blends the legs back to rest over its transition
 * ticks ({@link #blendToRest}, Task 53), as GeckoLib 4 did, then ends it; the stance controller adds the
 * pose of the legs in the same ticks, so the feet do not slide. The main controller ends
 * at once ({@link #stopController}): it is written over the walk, so a blend to rest would hold the
 * bones it shares with the walk on a fading pose and hide the walk. It stops mostly when a walk
 * starts, and the walk has then taken its pose over (hand-over). Only an animal that stands still
 * for want of a main idle blends to rest here too ({@link #show}): no walk plays then.
 * <p>
 * Hand-over (Task 58): a start with nothing playing blends from the other controller's pose instead of from rest
 * ({@link RestartableAnimationController}), so the shared bones do not snap to rest when one controller stops as the
 * other starts. A walk takes the main controller's whole pose ({@link #playGait}), so a bone only the main
 * clip moves fades to rest in the walk's ease-in. A main clip blends from the movement controller's pose (the stop
 * pose while it blends to rest) on the bones the main clip moves ({@link #playMain}); the movement controller keeps
 * the others. The pose handed over keeps its own clip time, so no bone that {@code
 * query.anim_time} moves jumps. An attack or a flinch takes the pose of the frame before, as numbers.
 * <p>
 * Cut of a blend: a hit can come while the head goes down to the water, and a walk while it comes
 * up again. The clip that cuts a blend, on the same controller or on the other one, goes on from
 * the pose that shows ({@link RestartableAnimationController}). Its own blend is no shorter than
 * the one that it cuts ({@link #blendTicks}), because the animal can still be near the far pose: a
 * rest ends one tick before the animal gets up, and an idle begins in that tick.
 * <p>
 * The age of a state: {@link #clientTick} notes when a state began whose clip plays once and stays on its last frame
 * ({@link #heldState}). It runs while no frame draws the animal, and a resource reload does not touch it. A clip that
 * could not follow its state is then set to the age of the state ({@link RestartableAnimationController}): when the
 * animal comes back into view, in the first frame that draws it, and when its clips start again from another file. So
 * an animal that died or lay down behind the player lies when he looks, and does not fall then. An animal that was in
 * the state when the client got it has no known start, and its first frame starts the clip.
 * <p>
 * Preview: {@link #preview} plays one clip for an operator in place of all of the above. The main
 * controller plays it before every state, also before the death, and the other two stop at once.
 */
public final class DinoAnimator {
    /**
     * Blend of the movement controller to rest, in ticks (Mowzie's Mobs uses 4-5 on such controllers).
     * GeckoLib 5 plays a blend to its end only at some lengths (5, 7, 9, 10 ticks; none under 5), because it turns
     * the ticks into seconds as a float and counts a length a hair over n ticks as n + 1: 4 ticks end at 80 % and step.
     */
    public static final int MOVEMENT_TRANSITION_TICKS = 5;
    /**
     * Blend into a walk from a stand, in ticks: longer, because the whole body goes into the walk while the animal
     * speeds up slowly. In 5 ticks all bones of a Brachiosaurus together moved twice as much per tick as in its steady
     * walk. The legs step from the first frame of it.
     */
    static final int WALK_START_TICKS = 13;
    /** The same when the legs still stand as the last walk left them: they are nearer to the walk. */
    static final int WALK_ON_TICKS = 10;
    /** Blend of the main controller into a new state or idle pick, in ticks. */
    public static final int MAIN_TRANSITION_TICKS = 5;
    /**
     * Blend into and out of a state whose pose is far from a stand, in ticks: the head goes down to
     * the water, or the body to the ground (guess, by eye). One of the lengths that GeckoLib plays
     * to the end ({@link #MOVEMENT_TRANSITION_TICKS}).
     */
    public static final int FAR_TRANSITION_TICKS = 10;
    /**
     * Blend into flinch and attack, in ticks: shorter, so the reaction does not lag the hit. GeckoLib 5.5.8 counts
     * these 2 ticks as 3 (the float seconds of {@link #MOVEMENT_TRANSITION_TICKS}), so the blend ends two thirds of
     * the way and the clip steps the last third, also in a hand-over.
     */
    public static final int REACTION_TRANSITION_TICKS = 2;
    /**
     * Blend into an attack while the legs walk or run, in ticks. A bite can turn a Velociraptor foot by 129 degrees
     * there. Seven ticks is the shortest full GeckoLib blend that keeps each step of a species below 25 degrees at 20
     * frames per second, at every pace.
     */
    private static final int MOVING_ATTACK_TRANSITION_TICKS = 7;
    /**
     * An animal in deep water swims from this smoothed speed on, in blocks per tick. Its slowest stroke, at the
     * steering floor, moves it 0.0113 (vanilla's water: a tenth of the speed). This is about a third of that, so a
     * stroke that the body misses does not end the swim clip.
     */
    private static final double SWIMMING_SPEED = 0.004D;
    /** The weight of the newest tick in that smoothed speed, as in the speed of the step. */
    private static final double SWIM_SMOOTHING = 0.3D;
    /** What the movement controller plays. */
    private static final RawAnimation GAIT = RawAnimation.begin().thenLoop(MixedGait.CLIP);
    private static final RawAnimation GAIT_ON_TWO_LEGS =
            RawAnimation.begin().thenLoop(ModelClips.GAIT_ON_TWO_LEGS);
    private static final RawAnimation STALK = RawAnimation.begin().thenLoop(ModelClips.STALK);

    private final Dinosaur dinosaur;
    private final ClipSource source;
    /** The two controllers, kept from their handlers, so each can hand its pose to the other (hand-over). */
    private @Nullable RestartableAnimationController<?> movementController;
    private @Nullable RestartableAnimationController<?> mainController;

    // State from the client tick.
    /** The step of the animal, which the legs show. */
    private final GaitMix.Phase phase = new GaitMix.Phase();
    private final GaitNumbers gaitNumbers = new GaitNumbers();
    private double swimSpeed;
    /** Where the feet of the animal stand; another one for another model file ({@link #followModel}). */
    private Stance stance = new Stance(null);
    /** Whether the server says that the animal goes on two legs, and else on four ({@link GaitMix#isOnTwoLegs}). */
    private boolean serverOnTwoLegs;
    /** Whether an animal with two gaits ({@link TwoLegs}) walks on two legs, or did in its last walk. */
    private boolean walksUpright;
    /** Whether the last clip that moved the legs of such an animal had it on two legs. */
    private boolean isUpright;
    /** Whether the legs moved in the last frame or since. */
    private boolean legsMoved;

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
    /**
     * The entry of the clip that the main controller played last ({@link
     * AnimationChoice#entryTicks(int)}); 0 after a stop or a {@link #preview}.
     */
    private int lastEntryTicks;

    /** What this animator keeps of the file of the model that the animal draws; null before {@link #followModel}. */
    private @Nullable ModelClips clips;
    /** The {@link #clips} of the last frame ({@link #restartChangedClips}); null before the first. */
    private @Nullable ModelClips clipsOfLastFrame;

    /**
     * The keyframe events that this animal reported ({@link #report}), by identity: a clip that repeats makes no new
     * text. A resource reload makes new ones, so the log can name them again.
     */
    private final Set<KeyFrameData> reportedEvents = new ReferenceArraySet<>();

    /** The clip that {@link #preview} plays now, or null with none. */
    private @Nullable RawAnimation preview;
    /** The client tick at which the preview began, and for how many ticks it plays. */
    private long previewSince;
    private int previewTicks;

    public DinoAnimator(Dinosaur dinosaur) {
        this(dinosaur, ModelClips::of);
    }

    /** An animator that gets its clips from {@code source}: a unit test has no loaded GeckoLib files. */
    DinoAnimator(Dinosaur dinosaur, ClipSource source) {
        this.dinosaur = dinosaur;
        this.source = source;
    }

    /** Gives the clips of a model, as {@link ModelClips#of(ModelClips, Identifier)} does. */
    @FunctionalInterface
    interface ClipSource {
        /** Returns {@code before} for the same model with the same loaded file, else a new object. */
        ModelClips clipsOf(@Nullable ModelClips before, Identifier model);
    }

    /**
     * Returns the clips of the model that the animal draws now: with another model, or after a resource reload, new
     * ones with nothing picked, so an action that lasts gets a clip of the new file. The client tick and each handler
     * call it first; what they call then reads {@link #clips}.
     */
    private ModelClips followModel() {
        ModelClips now = this.source.clipsOf(this.clips, this.dinosaur.drawnModel());
        if (now != this.clips) {
            this.clips = now;
            this.actions.forgetPicks();
            this.walksUpright = false;
            this.isUpright = false;
            // A model can have a walk of its own.
            this.stance = new Stance(this.dinosaur.walkLegs());
            endPreview();
        }
        return now;
    }

    /**
     * Plays one clip of the present model in place of every other clip, on this client only: the
     * command {@code /projectnublar debug pose}. It starts at its first frame with no blend, so all
     * of it shows when the ticks are its length. A clip that is over before stays on its last
     * frame, or starts again when it loops. Its keyframes are not reported
     * ({@link #reportKeyframes}).
     * <p>
     * The preview is over after its ticks, and at once when the animal gets another model or a
     * resource reload loads the files again. Then each controller starts again as after such a
     * reload ({@link #restartChangedClips}). An animal that leaves the client's world takes its
     * preview with it.
     *
     * @param clip  the name of the clip, or null for none
     * @param ticks for how many client ticks it plays; 0 ends the preview
     */
    public void preview(@Nullable String clip, int ticks) {
        ModelClips clips = followModel();
        endPreview();
        if (clip == null || ticks <= 0) {
            return;
        }
        this.preview = clips.alone(clip);
        this.previewSince = this.dinosaur.tickCount;
        this.previewTicks = ticks;
        if (this.preview == null) {
            // The server knows the file in the mod, not the one of a resource pack.
            RenderNotices.once(RenderNotices.Reason.MISSING_CLIP,
                    clip + " in " + this.dinosaur.drawnModel().withPrefix("entity/"));
        }
    }

    private void endPreview() {
        if (this.preview != null) {
            this.preview = null;
            restart(this.mainController);
        }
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
     * A {@link #preview} is silent: it names none.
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
        if (this.preview == null && this.reportedEvents.add(event.keyframeData())) {
            String clip = event.controller().getCurrentAnimationPoint().animation().name();
            RenderNotices.once(RenderNotices.Reason.BAD_KEYFRAME_NAME,
                    name + " in " + clip + " of " + this.dinosaur.drawnModel().withPrefix("entity/"));
        }
    }

    /** Once per client tick, after the entity moved: the step and the starts of states. */
    public void clientTick() {
        followModel();
        if (this.preview != null
                && this.dinosaur.tickCount - this.previewSince >= this.previewTicks) {
            endPreview();
        }
        followPosture();
        followStep();
        this.legsMoved |= areLegsBusy();
        observeActions();
        followHeldState();
    }

    /**
     * Decides on how many legs an animal with two gaits walks ({@link TwoLegs}): as the server
     * says, which counts the landings of its feet. One that stands on two legs to look around when
     * a walk on four begins comes down in the blend into that walk.
     */
    private void followPosture() {
        this.walksUpright = this.clips.hasTwoGaits() && !floats() && this.serverOnTwoLegs;
    }

    /** The gait numbers of the animal, on as many legs as it walks on now. */
    private GaitMix.Numbers gaitNow() {
        return this.gaitNumbers.of(this.dinosaur, this.walksUpright);
    }

    /**
     * Moves the step on by the way of this tick: the part of the move along the facing of the body. While the server
     * walks the animal backward, a way against its facing is a step back, up to the end of that way as it is drawn.
     * Any other one, and each one while the server says that the animal does not walk, is a push: the legs step forward
     * by it, and no foot counts as landed.
     */
    private void followStep() {
        // On a vehicle that carries it only its own steps there count, not the way of the vehicle.
        double dx = CarriedAnimals.ownStep(this.dinosaur, Direction.Axis.X);
        double dz = CarriedAnimals.ownStep(this.dinosaur, Direction.Axis.Z);
        // A hatchling that crawls out of a lying egg is only drawn on its way: the entity stands.
        double crawl = this.dinosaur.eggCrawlStep();
        double moved = Math.sqrt(dx * dx + dz * dz) + crawl;
        double ahead = ahead(dx, dz) + crawl;

        GaitMix.Numbers numbers = gaitNow();
        if (isReversing() || (ahead >= 0D ? this.phase.stepsItself() : this.phase.stepsBack())) {
            this.phase.tick(ahead, moved * AnimationChoice.TICKS_PER_SECOND, numbers);
        } else {
            this.phase.drift(moved, numbers);
        }
        // From two legs it comes down on four when it stops, and stands in no step then.
        if (this.walksUpright || this.dinosaur.hasLegsOutOfStep()) {
            this.phase.dropPoint();
        }
        if (showsStalk()) {
            this.phase.standAtStart(numbers);
        }
        this.swimSpeed += SWIM_SMOOTHING * (moved - this.swimSpeed);
    }

    /** Returns how much of a level move goes along the facing of the body, in blocks. */
    private double ahead(double dx, double dz) {
        double facing = Math.toRadians(this.dinosaur.yBodyRot);
        return dz * Math.cos(facing) - dx * Math.sin(facing);
    }

    private boolean isReversing() {
        return this.dinosaur.getEntityData().get(Dinosaur.REVERSING);
    }

    /**
     * The step state of the server has come ({@link Dinosaur#STEP_STATE}). The place that belongs to it came with it,
     * and the drawn body goes there in the next ticks.
     */
    public void takeStepState(int state) {
        Vec3 left = this.dinosaur.getInterpolation().position().subtract(this.dinosaur.position());
        double ahead = ahead(left.x, left.z);
        double wayLeft = isReversing() || this.phase.stepsBack() ? ahead : Math.abs(ahead);
        this.serverOnTwoLegs = GaitMix.isOnTwoLegs(state);
        this.phase.take(state, wayLeft, this.gaitNumbers.of(this.dinosaur, this.serverOnTwoLegs));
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

        /**
         * Plays the clip after one with the entry {@code fromTicks}, or 0 for none.
         *
         * @param legsMove whether the animal walks or runs on this frame
         */
        PlayState play(AnimationTest<?> state, @Nullable RestartableAnimationController<?> movement,
                boolean legsMove, int fromTicks) {
            assert this.choice != null && this.clip != null;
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
            int ticks = blendTicks(controller, fromTicks, this.choice);
            controller.setTransitionTicks(legsMove && this.choice == AnimationChoice.ATTACK
                    ? Math.max(ticks, MOVING_ATTACK_TRANSITION_TICKS) : ticks);
            return playMain(state, this.clip, movement, handOverTo(this.choice));
        }
    }

    /** An attack and a flinch cut into a walk: they start from the pose that the last frame showed. */
    private static HandOver handOverTo(AnimationChoice choice) {
        return choice == AnimationChoice.ATTACK || choice == AnimationChoice.FLINCH
                ? HandOver.PREVIOUS_SHARED_BONES
                : HandOver.SHARED_BONES;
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
        if (showsFlinch()) {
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
        return secondsSince(this.heldSince, state);
    }

    /** The time from a client tick to this frame, in seconds. */
    private static double secondsSince(long tick, AnimationTest<Dinosaur> state) {
        double ticks = state.renderState().getAnimatableAge() - tick;
        return Math.max(0D, ticks) / AnimationChoice.TICKS_PER_SECOND;
    }

    /** Whether the legs step ({@link GaitMix.Phase#isWalking}). In deep water the smoothed speed decides. */
    private boolean legsMove() {
        return floats()
                ? this.swimSpeed >= SWIMMING_SPEED
                : this.phase.isWalking();
    }

    /** Whether the legs step, or a rest, a drink or a swim has them. */
    private boolean areLegsBusy() {
        return legsMove() || this.dinosaur.hasLegsOutOfStep();
    }

    /**
     * The mix that the legs show; {@code null} when the file of the model has no walk. With two gaits it is the one on
     * four legs, in which the animal also stands.
     */
    private @Nullable MixedGait mixedGait() {
        return followModel().gait(this.gaitNumbers.of(this.dinosaur), this.phase);
    }

    /** The mix that the legs show on two legs; {@code null} for an animal with one gait ({@link TwoLegs}). */
    private @Nullable MixedGait gaitOnTwoLegs() {
        return followModel().gaitOnTwoLegs(this.gaitNumbers.of(this.dinosaur, true), this.phase);
    }

    /**
     * Returns a clip that the mod makes for this animal from the file of its model, or {@code null} for the name of any
     * other clip: {@link MixedGait#CLIP}, {@link ModelClips#GAIT_ON_TWO_LEGS} and {@link ModelClips#STALK}. The model
     * asks for it at each start of a clip.
     */
    public @Nullable Animation madeClip(String name) {
        MixedGait gait = switch (name) {
            case MixedGait.CLIP -> mixedGait();
            case ModelClips.GAIT_ON_TWO_LEGS -> gaitOnTwoLegs();
            case ModelClips.STALK -> stalkGait();
            default -> null;
        };
        return gait == null ? null : gait.clip();
    }

    private @Nullable MixedGait stalkGait() {
        return followModel().stalk(this.gaitNumbers.of(this.dinosaur), this.phase);
    }

    /** Whether the animal shows its low pose: the server set the pose, and the file of the model has the clip. */
    private boolean isLow() {
        Dinosaur dino = this.dinosaur;
        return dino.isCrouching() && !dino.isDeadOrDying() && !floats() && stalkGait() != null;
    }

    /** Whether the legs show it: the clip of the main controller on the last frame leaves them alone. */
    private boolean showsStalk() {
        AnimationPoint action = this.mainController == null || this.mainController.getCurrentRawAnimation() == null
                ? null : this.mainController.getCurrentAnimationPoint();
        return isLow() && (action == null || !WalkLegs.areMovedBy(action.animation()));
    }

    /** Returns a new controller for the legs of one animal. It is registered before the others. */
    public AnimationController<Dinosaur> newMovementController() {
        return new RestartableAnimationController<>("movement", MOVEMENT_TRANSITION_TICKS, this::movement, true);
    }

    /**
     * The movement controller: the mix of the walk and the run while the legs move; never for a dead animal (replaces
     * GeckoLib's generic walk controller). The mix shows the step of the animal on each frame, also under a blend, so
     * the feet step from the first tick. Package-private for the test.
     */
    PlayState movement(AnimationTest<Dinosaur> state) {
        RestartableAnimationController<?> controller = (RestartableAnimationController<?>) state.controller();
        this.movementController = controller;
        float partialTick = state.renderState().getPartialTick();
        double point = this.phase.pointAt(partialTick);
        if (this.preview == null && showsStalk()) {
            return stalk(state, point, controller);
        }
        boolean walks = legsMove() && !this.dinosaur.isDeadOrDying()
                && (this.walksUpright ? gaitOnTwoLegs() : mixedGait()) != null;
        if (this.preview != null || !walks) {
            this.stance.stops(point, this.phase.shareAt(partialTick), controller.easedInShare());
            if (this.isUpright) {
                this.stance.forget();
            }
            return this.preview != null ? stopController(state) : blendToRest(state);
        }
        this.stance.walks(point);
        boolean isStart = controller.isAtRest();
        // From four legs to two, or back, in the middle of a way: the whole body turns.
        boolean changesLegs = !isStart && this.walksUpright != this.isUpright;
        this.isUpright = this.walksUpright;
        if (this.isUpright) {
            // It has no stance on two legs: it comes down when it stops.
            this.stance.forget();
        }
        int blendTicks = changesLegs ? FAR_TRANSITION_TICKS : MOVEMENT_TRANSITION_TICKS;
        controller.setTransitionTicks(isStart ? this.stance.blendTicks() : blendTicks);
        return playGait(state, this.isUpright ? GAIT_ON_TWO_LEGS : GAIT, this.mainController);
    }

    /**
     * Plays the low pose: the stalk clip at the step of the animal, also while it stands in it. The stance holds no
     * feet in it, and a walk that goes on when the animal stands up is no new walk for the stance.
     */
    private PlayState stalk(AnimationTest<Dinosaur> state, double point,
            RestartableAnimationController<?> controller) {
        if (legsMove()) {
            this.stance.walks(point);
        } else {
            this.stance.stops(point, 0, controller.easedInShare());
        }
        this.stance.forget();
        controller.setTransitionTicks(FAR_TRANSITION_TICKS);
        return playGait(state, STALK, this.mainController);
    }

    /** Returns a new controller for the stance of one animal. It is registered after those that it adds to. */
    public AnimationController<Dinosaur> newStanceController() {
        return new StanceController<>("stance", MOVEMENT_TRANSITION_TICKS, this::stance);
    }

    /**
     * The stance controller: it keeps the feet in their place while the animal stands, and later takes the legs back to
     * the default pose ({@link Stance#play}). Package-private for the test.
     */
    PlayState stance(AnimationTest<Dinosaur> state) {
        boolean isOnFeet = !legsMove() && !floats() && !this.dinosaur.isDeadOrDying();
        boolean isBack = state.renderState()
                        .getGeckolibData(RestartableAnimationController.BACK_IN_VIEW)
                != null;
        boolean movedUnseen = isBack && this.legsMoved;
        this.legsMoved = areLegsBusy();
        if (this.preview != null || movedUnseen) {
            // The walk did not blend out in view, and a walk that began out of view does not blend in.
            // The legs of a previewed clip do not stand as the last walk left them.
            this.stance.forget();
            return stopController(state);
        }
        if (isBack) {
            // It stood all the time, so its feet are where the player saw them last.
            ((StanceController<?>) state.controller()).endWalkFade();
        }
        int settleTicks = this.gaitNumbers.of(this.dinosaur).settleTicks();
        return this.stance.play((StanceController<?>) state.controller(), mixedGait(), settleTicks, isOnFeet,
                this.mainController);
    }

    /**
     * Plays the clip of the legs. A start with nothing playing blends from the whole pose of the main controller
     * {@code main} (class comment, hand-over), which usually stops on the same frame; an attack, eat or drink plays on.
     * Package-private for the test.
     */
    static PlayState playGait(AnimationTest<?> state, RawAnimation animation,
            @Nullable RestartableAnimationController<?> main) {
        ((RestartableAnimationController<?>) state.controller())
                .setAnimation(animation, main, HandOver.WHOLE_POSE);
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
        if (this.preview != null) {
            return playPreview(state);
        }
        Action action = observeActions();
        if (dino.isDeadOrDying()) {
            return play(state, AnimationChoice.DEAD, clips.first(AnimationChoice.DEAD));
        }
        if (showsFlinch()) {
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
        if (floats() && legsMove()) {
            return play(state, AnimationChoice.SWIM, clips.first(AnimationChoice.SWIM));
        }
        if (isLow()) {
            // The movement controller shows it, also while the animal stands.
            return stop(state);
        }
        if (!legsMove() && dino.isIdle()) {
            return idle(state, AnimationChoice.mainIdleOnly(AnimationChoice.IDLE, floats()));
        }
        return stop(state);
    }

    /** Plays the clip of {@link #preview}. It goes on while no frame draws the animal. */
    private PlayState playPreview(AnimationTest<Dinosaur> state) {
        this.lastEntryTicks = 0;
        this.mainController.setStateSeconds(secondsSince(this.previewSince, state));
        state.controller().setTransitionTicks(0);
        return show(state, this.clips, this.preview, null, HandOver.SHARED_BONES);
    }

    private PlayState playAction(AnimationTest<Dinosaur> state, Action action) {
        assert action.choice != null;
        if (action.clip == null) {
            return play(state, action.choice, null);
        }
        // The action decides on its own start. An idle that comes after it must start again.
        this.clips.play(action.clip);
        int fromTicks = this.lastEntryTicks;
        this.lastEntryTicks = action.choice.entryTicks();
        if (!legsMove()) {
            this.isUpright = this.clips.isHighMeal(action.clip);
        }
        return action.play(state, this.movementController, legsMove(), fromTicks);
    }

    /**
     * Whether a hit shows. A model with no flinch clip goes on with what it does, as the Triceratops. So does an animal
     * that runs or walks on two legs: its flinch has it on four, and it would drop and rise again on the way.
     */
    private boolean showsFlinch() {
        return this.dinosaur.isFlinching() && this.clips.first(AnimationChoice.FLINCH) != null
                && !(this.isUpright && legsMove());
    }

    /** Whether the animal is in deep water. The server's flag, not {@code isInWater}: an animal that wades walks. */
    private boolean floats() {
        return this.dinosaur.getEntityData().get(Dinosaur.IS_SWIMMING_STATE);
    }

    /** Plays {@code animation} for {@code choice}, or the choice's fallback when the model has none. */
    private PlayState play(AnimationTest<Dinosaur> state, AnimationChoice choice, @Nullable RawAnimation animation) {
        if (animation != null) {
            this.isUpright = false;
            blendInto(state, choice);
            return show(state, this.clips, animation, this.movementController, handOverTo(choice));
        }
        if (AnimationChoice.resolve(choice, false) == AnimationChoice.IDLE) {
            return idle(state, AnimationChoice.mainIdleOnly(choice, floats()));
        }
        return stop(state);
    }

    /**
     * Sets the blend into the clip of {@code choice}, which the main controller plays in this
     * frame. It counts in the frame in which the clip starts: GeckoLib reads it there.
     */
    private void blendInto(AnimationTest<Dinosaur> state, AnimationChoice choice) {
        state.controller().setTransitionTicks(
                blendTicks(state.controller(), this.lastEntryTicks, choice));
        this.lastEntryTicks = choice.entryTicks();
    }

    /**
     * The blend of the main controller from the clip that played last into the next state, in
     * ticks. A clip that cuts a blend takes at least as long as that one ({@link
     * AnimationChoice#blendTicks}).
     */
    private static int blendTicks(AnimationController<?> main, int fromTicks, AnimationChoice to) {
        boolean isCut = ((RestartableAnimationController<?>) main).isEasingIn();
        return AnimationChoice.blendTicks(fromTicks, to, isCut ? main.getTransitionTicks() : 0);
    }

    /**
     * Standing idle ({@link ModelClips#idle}): the main idle for a calm time, then one act of the
     * model, and so on. The blend into an act that sniffs at the ground, and out of it, is as long
     * as that of a drink.
     * <p>
     * {@code mainOnly} (P13b, {@link AnimationChoice#mainIdleOnly}: the animal
     * floats, or a get-up with no get-up animation): the main idle plays ({@link
     * ModelClips#mainIdle}), and an act that plays blends out. The calm time begins when that is
     * over. So the first act comes one whole calm time after the animal
     * leaves the water or is up, not at once. A model with no main idle stands still for as long as
     * the main idle would play, and never plays another idle in its place.
     * <p>
     * An animal on a screen, such as the ones of the Sequencer, plays the main idle alone too: the screen makes it as
     * large as its frame, and a head that sniffs the air or sneezes would leave that frame.
     */
    private PlayState idle(AnimationTest<Dinosaur> state, boolean mainOnly) {
        int blendTicks = blendTicks(state.controller(), this.lastEntryTicks, AnimationChoice.IDLE);
        if (state.renderState().getGeckolibData(RestartableAnimationController.BACK_IN_VIEW)
                != null) {
            this.clips.comeBackIntoView(this.dinosaur.tickCount);
        }
        long now = this.dinosaur.tickCount;
        if (this.isUpright) {
            this.isUpright = false;
            this.clips.comeDown(now, blendTicks);
        }
        boolean onlyMain = mainOnly || this.dinosaur.drawnSkin().screenRoom() != null;
        RawAnimation idle = onlyMain && !this.clips.isComingDown(now)
                ? this.clips.mainIdle()
                : this.clips.idle(this.dinosaur.tickCount, blendTicks, this.dinosaur.idleHabits(),
                        this.dinosaur.getRandom());
        this.lastEntryTicks = this.clips.idleEntryTicks();
        state.controller().setTransitionTicks(Math.max(blendTicks, this.lastEntryTicks));
        return show(state, this.clips, idle, this.movementController, HandOver.SHARED_BONES);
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
            @Nullable RestartableAnimationController<?> movement, HandOver bones) {
        boolean starts = clips.play(animation);
        if (animation == ModelClips.STAND_STILL) {
            return blendToRest(state);
        }
        if (starts) {
            ((RestartableAnimationController<?>) state.controller()).forceAnimationReset();
        }
        playMain(state, animation, movement, bones);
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
     *
     * @param bones the pose of the movement controller that counts: the one of this frame or of the last one
     */
    static PlayState playMain(AnimationTest<?> state, RawAnimation animation,
            @Nullable RestartableAnimationController<?> movement, HandOver bones) {
        ((RestartableAnimationController<?>) state.controller()).setAnimation(animation, movement, bones);
        return PlayState.CONTINUE;
    }

    /** Stops the main controller. */
    private PlayState stop(AnimationTest<Dinosaur> state) {
        this.lastEntryTicks = 0;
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

    /**
     * A one-shot uses the first available clip, and an attack a random variant. A meal and a drink
     * use the variant that the server picked ({@link Dinosaur#ACTION_VARIANT}).
     */
    private @Nullable RawAnimation pickAction(AnimationChoice choice) {
        ModelClips picks = this.clips;
        return switch (choice) {
            case ATTACK -> {
                RandomSource random = this.dinosaur.getRandom();
                picks.startAttack(random);
                yield picks.attack(random);
            }
            case EAT -> {
                picks.startEating(this.dinosaur.actionVariant());
                yield picks.eat();
            }
            case DRINK -> {
                picks.startDrinking(this.dinosaur.actionVariant());
                yield picks.drink();
            }
            default -> picks.first(choice);
        };
    }
}
