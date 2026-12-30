package net.dumbcode.projectnublar.entity.dinosaur.animation;

import it.unimi.dsi.fastutil.objects.ReferenceArraySet;
import java.util.Set;
import net.dumbcode.projectnublar.client.renderer.detail.CarriedAnimals;
import net.dumbcode.projectnublar.client.renderer.detail.RenderNotices;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.TurnIntent;
import net.dumbcode.projectnublar.util.DinoAnimationAvailability;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.state.AnimationTest;
import com.geckolib.animation.state.AnimationTimeline;
import com.geckolib.animation.state.KeyFrameEvent;
import com.geckolib.cache.animation.Animation;
import com.geckolib.cache.animation.BoneAnimation;
import com.geckolib.cache.animation.keyframeevent.KeyFrameData;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;

import java.util.Arrays;

import java.util.function.Function;

/**
 * Chooses a dinosaur's animations on the client (fix P10), for every species: each state plays the first
 * {@link AnimationChoice} candidate that the file of the animal's model has ({@link DinoAnimationAvailability}), or a
 * random one for variants. {@link ModelClips} keeps the picks and lengths of that file, and starts empty when the
 * animal gets another model and after a resource reload. Four controllers use it:
 * <ul>
 *   <li>{@link #movement}: stand, walk or run from the smoothed ground speed, with a minimum time in each gait, and
 *       the leg cycle rate scaled by the ground speed over the model's own stride ({@link MovementGait}, fix P12a,
 *       Task 45). While the animal turns where it stands ({@link Dinosaur#getTurnIntent}) the walk clip plays at a
 *       slow pace, for every species, so no animal spins on still legs (D346, D1115). While the server walks the animal
 *       backward ({@link Dinosaur#REVERSING}) it plays the walk from its end ({@link ReversedClip}), or the legs stand.
 *       It stops for a dead animal, so a corpse that knockback slides does not walk.</li>
 *   <li>{@link #main}, in priority order: dead, flinch, roar, attack, the server's one-shot action
 *       ({@link OneShotAction}: call, sentry, startled), sit down, get up, rest, drink, eat, swim, standing idle.
 *       Eat, drink and get up play the idle choice when the model has none of their names; dead plays
 *       nothing then (base pose). A rest with no clip of its own keeps the last frame of the lie-down clip
 *       ({@link ModelClips#rest}). A get-up with no animation of its own, and every idle while the herd travels
 *       ({@link Dinosaur#herdTravels}) or the animal floats in deep water, play the main idle only (P13b). An animal
 *       whose model has no main idle stands still in its place ({@link ModelClips#STAND_STILL}).</li>
 *   <li>{@link #turnPose}: while the animal steps through a turn, the species' turn pose, added to the walk on the
 *       bones of the body ({@link TurnPoseController}). Only the Tyrannosaurus and the Velociraptor have one.</li>
 *   <li>{@link #stance}: while the animal stands, its feet stay where its last walk put them ({@link Stance}), until it
 *       walks on or an action moves its legs. After some seconds it steps back into its default pose.</li>
 * </ul>
 * The attack variant is picked when the state starts. A standing animal is calm in its main idle
 * for a time that its species gives, then it does one act to its end, and it is calm again ({@link
 * IdleRhythm}). These picks use client randomness: they are visual only. The server picks the
 * variant of a meal and of a drink ({@link Dinosaur#ACTION_VARIANT}), so every player sees the same
 * one. Nothing here allocates per frame.
 * <p>
 * Blends (P12a): the movement controller blends into a new animation over
 * {@link #MOVEMENT_TRANSITION_TICKS}, and the main one over the ticks of
 * {@link AnimationChoice#blendTicks}, except for a bite that takes the pose of a run
 * ({@link #RUN_ATTACK_TRANSITION_TICKS}).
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
 * other starts. A walk or run takes the main controller's whole pose ({@link #playGait}), so a bone only the main
 * clip moves fades to rest in the walk's ease-in. A main clip blends from the movement controller's pose (the stop
 * pose while it blends to rest) on the bones the main clip moves ({@link #playMain}); the movement controller keeps
 * the others. The pose handed over keeps its own clip time, so no bone that {@code
 * query.anim_time} moves jumps.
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
 * controller plays it before every state, also before the death, and the other three stop at once.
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
     * A bite out of a run can turn a Velociraptor foot by 129 degrees. Seven ticks is the
     * shortest full GeckoLib blend that keeps each step below 25 degrees at 20 frames per second.
     */
    private static final int RUN_ATTACK_TRANSITION_TICKS = 7;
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

    private final Dinosaur dinosaur;
    private final ClipSource source;
    /** The two controllers, kept from their handlers, so each can hand its pose to the other (hand-over). */
    private @Nullable RestartableAnimationController<?> movementController;
    private @Nullable RestartableAnimationController<?> mainController;

    // State from the client tick.
    private final MovementGait gait = new MovementGait();
    /** The turn on the spot that the legs step for ({@link #followTurn}), and for how many ticks it has been so. */
    private TurnIntent turn = TurnIntent.NONE;
    private int turnTicks = MovementGait.HOLD_TICKS;
    /** The walk clip plays for a turn, or stays on from one until the walk takes over. */
    private boolean stepping;
    /** The rate of the walk clip in a turn on the spot. */
    private double stepRate = 1D;
    /** How far the walk or run clip goes on each frame. */
    private final LegClock legClock = new LegClock();
    /** Where the feet of the animal stand; another one for another model file ({@link #followModel}). */
    private Stance stance = new Stance(null);
    /**
     * Whether an animal with two gaits ({@link TwoLegs}) walks on two legs; while it stands, whether its next walk is
     * on two.
     */
    private boolean walksUpright;
    /** Whether the last clip that moved the legs of such an animal had it on two legs. */
    private boolean isUpright;

    /** The model's pose for {@link #turn}; {@code null} with none. */
    private @Nullable RawAnimation turnPose;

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
        Identifier species = EntityType.getKey(this.dinosaur.getType());
        ModelClips now = this.source.clipsOf(this.clips, this.dinosaur.drawnModel(), species);
        if (now != this.clips) {
            this.clips = now;
            this.actions.forgetPicks();
            this.walksUpright = false;
            this.isUpright = false;
            this.stance =
                    new Stance(
                            WalkLegs.of(
                                    this.dinosaur.drawnModel().getPath(), species.getPath()));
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

    /** Once per client tick, after the entity moved: the gait and the starts of states. */
    public void clientTick() {
        ModelClips clips = followModel();
        if (this.preview != null
                && this.dinosaur.tickCount - this.previewSince >= this.previewTicks) {
            endPreview();
        }
        clips.followScale(this.dinosaur.scaleFactor());
        // On a vehicle that carries it only its own steps there count, not the way of the vehicle.
        double dx = CarriedAnimals.ownStep(this.dinosaur, Direction.Axis.X);
        double dz = CarriedAnimals.ownStep(this.dinosaur, Direction.Axis.Z);
        // A hatchling that crawls out of a lying egg is only drawn on its way: the entity stands.
        double groundSpeed = Math.sqrt(dx * dx + dz * dz) + this.dinosaur.eggCrawlStep();
        double attribute = this.dinosaur.getAttributeBaseValue(Attributes.MOVEMENT_SPEED);
        boolean isReversing = this.dinosaur.getEntityData().get(Dinosaur.REVERSING);
        boolean wasMoving = this.gait.moving();
        MovementGait.LegClip walk = this.walksUpright ? clips.uprightClip() : clips.walkClip();
        if (isReversing) {
            this.gait.backTick(backwardSpeed(dx, dz, this.dinosaur.yBodyRot), clips.walkClip());
        } else if (floats()) {
            this.gait.swimTick(groundSpeed, attribute, clips.walkClip(), clips.runClip());
        } else {
            this.gait.tick(groundSpeed, attribute, walk, clips.runClip());
        }
        followPosture(clips, wasMoving);
        followTurn();
        // The walk of a turn can last on into a reverse, and it goes forward.
        this.stepping &= !isReversing;
        this.legClock.tick(legRate());

        observeActions();
        followHeldState();
    }

    /**
     * Decides on how many legs an animal with two gaits walks ({@link TwoLegs}). It comes out of a run on two legs, and
     * it walks on two when it stood on two. Any other walk is on two by chance, and only where there is room for it.
     * Each client decides for itself, as it does for the idles.
     *
     * @param wasMoving whether the legs moved on the tick before
     */
    private void followPosture(ModelClips clips, boolean wasMoving) {
        if (!clips.hasTwoGaits() || floats() || this.gait.gait() == MovementGait.Gait.BACK) {
            this.walksUpright = false;
        } else if (this.gait.gait() == MovementGait.Gait.RUN || clips.standsUp()) {
            this.walksUpright = true;
        } else if (wasMoving && !this.gait.moving()) {
            this.walksUpright = this.dinosaur.getRandom().nextDouble() < TwoLegs.CALM_WALK_CHANCE;
        } else if (!wasMoving && this.gait.moving() && this.walksUpright) {
            this.walksUpright = hasRoomOnTwoLegs();
        }
    }

    /** Whether nothing is over the animal that its head would go into on two legs. */
    private boolean hasRoomOnTwoLegs() {
        AABB box = this.dinosaur.getBoundingBox();
        return this.dinosaur.level()
                .noCollision(this.dinosaur, box.expandTowards(0D, TwoLegs.ROOM_ABOVE * box.getYsize(), 0D));
    }

    /**
     * Returns how far a body goes against its facing, in blocks; below 0 when it goes ahead.
     *
     * @param dx      the move along x
     * @param dz      the move along z
     * @param bodyYaw the yaw of the body, in degrees
     */
    private static double backwardSpeed(double dx, double dz, float bodyYaw) {
        Vec3 facing = Vec3.directionFromRotation(0F, bodyYaw);
        return -(dx * facing.x + dz * facing.z);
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

        /** Plays the clip after one with the entry {@code fromTicks}, or 0 for none. */
        PlayState play(AnimationTest<?> state, @Nullable RestartableAnimationController<?> movement,
                MovementGait.Gait gait, int fromTicks) {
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
            boolean attack = this.choice == AnimationChoice.ATTACK;
            if (attack && gait == MovementGait.Gait.RUN && movement != null
                    && movement.isAnimatingBones() && !controller.isAnimatingBones()) {
                controller.setTransitionTicks(RUN_ATTACK_TRANSITION_TICKS);
                controller.setAnimation(this.clip, movement,
                        RestartableAnimationController.HandOver.PREVIOUS_SHARED_BONES);
                return PlayState.CONTINUE;
            }
            controller.setTransitionTicks(blendTicks(controller, fromTicks, this.choice));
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

    /**
     * Follows the server's turn intent, the one sign of a turn on the spot: the gait of such an animal stands. Like a
     * gait, a turn lasts at least {@link MovementGait#HOLD_TICKS} before it changes. The time between two turns has no
     * such least length: a short turn would be over before its legs step. Each counts for itself: a turn can start while
     * the last walk still blends out, and it goes on from the pose that shows
     * ({@link RestartableAnimationController#blendsFromFadingPose}).
     */
    private void followTurn() {
        TurnIntent wanted = this.dinosaur.getTurnIntent();
        if (this.turnTicks < MovementGait.HOLD_TICKS) {
            this.turnTicks++;
        }
        if (wanted != this.turn && (this.turn == TurnIntent.NONE || this.turnTicks >= MovementGait.HOLD_TICKS)) {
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
        double authored = this.clips.walkClip().authoredSpeed();
        if (authored <= 0D) {
            return 1D;
        }
        double rate = STEP_TURN_PACE * this.dinosaur.walkBlocksPerTick() / authored;
        return Math.max(MovementGait.MIN_ANIMATION_SPEED, Math.min(MovementGait.MAX_ANIMATION_SPEED, rate));
    }

    /**
     * The pose of the drawn model for a turn, or {@code null} when its file has none. Asked once per turn, and not by
     * an {@link AnimationChoice}, which warns of each file with no clip: four species have none yet.
     */
    private @Nullable RawAnimation findTurnPose(TurnIntent intent) {
        if (intent == TurnIntent.NONE) {
            return null;
        }
        RawAnimation pose = intent == TurnIntent.LEFT ? TURN_LEFT_POSE : TURN_RIGHT_POSE;
        return this.clips.hasClip(pose.getAnimationStages().getFirst().animationName()) ? pose : null;
    }

    /** Whether the walk or the run clip plays: for the gait, or for a turn on the spot. */
    private boolean legsMove() {
        return this.gait.moving() || this.stepping && !floats();
    }

    /**
     * The movement controller: walk or run while the gait moves, or the walk at a slow pace while the animal turns where
     * it stands; never for a dead animal (replaces GeckoLib's generic walk controller). The leg cycle plays at
     * {@link #legRate}, its ease-in at speed 1 or more ({@link #playGait}), and the clip runs on at its own rate
     * under that ease-in, so the feet step from the first tick. On each frame the clip goes as far as the body is drawn
     * to go ({@link RestartableAnimationController#followLegs}). A walk starts in the phase in which the animal stands
     * ({@link Stance#walks}). The controller must be a {@link RestartableAnimationController}, so a stop can blend the
     * legs to rest.
     */
    public PlayState movement(AnimationTest<Dinosaur> state) {
        this.movementController = (RestartableAnimationController<?>) state.controller();
        if (this.preview != null) {
            this.stance.stops(this.movementController);
            return stopController(state);
        }
        if (this.dinosaur.isDeadOrDying() || !legsMove()) {
            this.stance.stops(this.movementController);
            return blendToRest(state);
        }
        ModelClips clips = followModel();
        if (this.gait.gait() == MovementGait.Gait.BACK) {
            RawAnimation walkBack = clips.walkBack();
            return walkBack == null
                    ? blendToRest(state)
                    : playLegs(state, walkBack, this.stance.walksBack(this.legClock.rate()));
        }
        AnimationChoice choice = legChoice();
        RawAnimation animation = clips.first(choice);
        if (animation == null) {
            AnimationChoice fallback = AnimationChoice.resolve(choice, false);
            animation = fallback == null ? null : clips.first(fallback);
        }
        if (animation == null) {
            return blendToRest(state);
        }
        boolean isWalk = choice == AnimationChoice.WALK;
        boolean goesUpright = clips.hasTwoGaits() && !isWalk;
        // From four legs to two, or back, in the middle of a way: the whole body turns.
        boolean changesLegs = goesUpright != this.isUpright && !this.movementController.isAtRest();
        this.isUpright = goesUpright;
        PlayState played = playLegs(state, animation, this.stance.walks(isWalk, this.legClock.rate()));
        if (changesLegs) {
            this.movementController.setTransitionTicks(FAR_TRANSITION_TICKS);
        }
        return played;
    }

    /** The state whose clip the legs play now: a run, a walk, or a walk on two legs. */
    private AnimationChoice legChoice() {
        if (this.gait.gait() == MovementGait.Gait.RUN) {
            return AnimationChoice.RUN;
        }
        return this.walksUpright && this.gait.moving() ? AnimationChoice.WALK_UPRIGHT : AnimationChoice.WALK;
    }

    /** Plays a leg clip on the {@link #legClock}, from {@code startPhase} when it starts on this frame. */
    private PlayState playLegs(AnimationTest<Dinosaur> state, RawAnimation animation, double startPhase) {
        this.movementController.followLegs(this.legClock, startPhase);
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
     * the default pose ({@link Stance#play}). Package-private for the test.
     */
    PlayState stance(AnimationTest<Dinosaur> state) {
        boolean isOnFeet = !legsMove() && !floats() && !this.dinosaur.isDeadOrDying();
        RawAnimation walk = followModel().first(AnimationChoice.WALK);
        if (this.preview != null
                || state.renderState().getGeckolibData(RestartableAnimationController.BACK_IN_VIEW)
                        != null) {
            // The walk did not blend out in view, and a walk that began out of view does not blend in.
            // The legs of a previewed clip do not stand as the last walk left them.
            this.stance.forget();
            return stopController(state);
        }
        return this.stance.play((StanceController<?>) state.controller(), walk, isOnFeet, this.mainController);
    }

    /**
     * Plays the walk or run clip {@code animation} at the leg rate {@code gaitRate}, but its ease-in at speed 1, so
     * the ease-in lasts its transition ticks whatever the rate of the legs. A start with nothing playing blends from
     * the whole pose of the main controller {@code main} (class comment, hand-over), which usually stops on the same
     * frame; an attack, eat or drink plays on. Package-private for the test.
     * <p>
     * At a slow walk's rate (0.25 when a Velociraptor grazes) the ease-in would last 5 / 0.25 = 20 ticks, longer than
     * a gait's shortest hold ({@link MovementGait#HOLD_TICKS}): a short walk would end before it
     * shows.
     * <p>
     * GeckoLib moves the time on before it calls the handler, and on the frame that selects a new clip the controller
     * still tells of the old one: so that frame sets speed 1 too. Only the first stage is the ease-in: GeckoLib is
     * also in a transition while it wraps a loop, and the next stride must keep the leg rate. A clip that goes with a
     * {@link LegClock} gets its speed from {@link RestartableAnimationController#followLegs} instead.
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
        if (floats() && this.gait.moving()) {
            return play(state, AnimationChoice.SWIM, clips.first(AnimationChoice.SWIM));
        }
        if (!legsMove() && dino.isIdle()) {
            return idle(state, AnimationChoice.mainIdleOnly(AnimationChoice.IDLE, dino.herdTravels(), floats()));
        }
        return stop(state);
    }

    /** Plays the clip of {@link #preview}. It goes on while no frame draws the animal. */
    private PlayState playPreview(AnimationTest<Dinosaur> state) {
        this.lastEntryTicks = 0;
        this.mainController.setStateSeconds(secondsSince(this.previewSince, state));
        state.controller().setTransitionTicks(0);
        return show(state, this.clips, this.preview, null);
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
        // A walk on two legs is as far from an attack as a run is.
        MovementGait.Gait from = legsMove() && this.isUpright ? MovementGait.Gait.RUN : this.gait.gait();
        if (!legsMove()) {
            this.isUpright = this.clips.isHighMeal(action.clip);
        }
        return action.play(state, this.movementController, from, fromTicks);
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
     * Package-private for the test.
     */
    PlayState turnPose(AnimationTest<Dinosaur> state) {
        if (this.preview != null) {
            return stopController(state);
        }
        if (this.turnPose == null || this.clips.isPlaying() || floats() || this.dinosaur.isDeadOrDying()) {
            return blendToRest(state);
        }
        state.controller().setAnimation(this.turnPose);
        return PlayState.CONTINUE;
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
            return set(state, animation);
        }
        if (AnimationChoice.resolve(choice, false) == AnimationChoice.IDLE) {
            return idle(state, AnimationChoice.mainIdleOnly(choice, this.dinosaur.herdTravels(), floats()));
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
     * {@code mainOnly} (P13b, {@link AnimationChoice#mainIdleOnly}: the herd travels, the animal
     * floats, or a get-up with no get-up animation): the main idle plays ({@link
     * ModelClips#mainIdle}), and an act that plays blends out. The calm time begins when that is
     * over. So the first act comes one whole calm time after the herd stops travelling, the animal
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
