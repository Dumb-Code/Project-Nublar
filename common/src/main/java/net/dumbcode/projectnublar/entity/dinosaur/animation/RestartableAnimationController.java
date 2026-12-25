package net.dumbcode.projectnublar.entity.dinosaur.animation;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.AnimationProcessor;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.EasingType;
import com.geckolib.animation.object.LoopType;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.state.AnimationPoint;
import com.geckolib.animation.state.ControllerState;
import com.geckolib.animation.state.AnimationTimeline;
import com.geckolib.cache.animation.Animation;
import com.geckolib.cache.animation.BoneAnimation;
import com.geckolib.cache.animation.Keyframe;
import com.geckolib.cache.animation.KeyframeStack;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.loading.math.MathValue;
import com.geckolib.loading.math.MolangQueries.Actor;
import com.geckolib.loading.math.value.Constant;
import com.geckolib.loading.math.value.Variable;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

/**
 * An {@link AnimationController} that can play its current animation again from the first frame, that blends
 * a start from rest or from another controller's pose, and that can blend its bones back to rest when it stops.
 * <p>
 * Why it exists: GeckoLib 4 had {@code AnimationController.forceAnimationReset()}. After that call, the next
 * {@code setAndContinue} started its animation from the first frame even when it was the animation already
 * playing, and blended into it from the current pose over the controller's transition ticks. GeckoLib 5 removed
 * the method: {@code setAnimation} ignores an animation equal to the current one, so a repeated attack, a new
 * one-shot or a repeated idle would not start again. {@link DinoAnimator} needs that restart.
 * <p>
 * {@link #forceAnimationReset} forgets which animation is current, so the next {@code setAnimation} takes
 * GeckoLib's own path for a new animation: a new timeline from the first frame, blended from the current pose.
 * <p>
 * Start from rest: when nothing plays (the first start, or a start after a stop), GeckoLib 5 has no pose to blend
 * from. It then fades from the clip's first frame toward rest and jumps back to the first frame when the blend ends
 * (75 degrees on a Velociraptor foot). {@link #setAnimation} gives such a start {@link #REST} to blend from instead,
 * so the bones blend from rest into the first frame, as in GeckoLib 4.
 * <p>
 * Hand-over (Task 58): a dinosaur's two controllers animate one model, the later one written over every bone they
 * share ({@code AnimationProcessor.createBoneSnapshots}, 5.5.8 source), so a start from rest as the
 * other one stops snaps the shared bones to rest.
 * {@link #setAnimation(RawAnimation, RestartableAnimationController, HandOver)} lets a start with
 * nothing playing blend from a copy of the other controller's clip point instead.
 * <p>
 * Rest keys: GeckoLib writes all three transforms of each bone a clip animates and, in a blend,
 * puts a transform the new clip has no keyframes for at rest at once
 * ({@code findTransitionPointValue}). So the ease-in of a hand-over, and of a clip that replaces a
 * clip of this controller, plays a copy of the new clip with a rest key there; then the clip plays
 * unchanged. GeckoLib blends from one clip point: a controller still in its own ease-in hands over
 * that clip's first frame (a leg clip that runs under its ease-in: the frame where it is), not the
 * pose shown, and a clip that replaces it there blends from that first frame too.
 * <p>
 * Molang time: each clip point has its own {@code query.anim_time}, the time of that point
 * ({@code MolangQueries}, 5.5.8 source). So the pose a blend starts from keeps its time through the
 * blend. A clip starts at its own time zero, including GeckoLib's offset for a first post key.
 * <p>
 * Stop with a blend (Task 53): GeckoLib's own stop (a handler that returns {@code STOP}) runs at
 * the controller's speed and does not blend from the pose on screen, so it is not used. After the
 * clip's first loop wrap it blends to rest from the clip's end pose; before it, the from-point of
 * the clip's start is still set, and it blends from that point. {@code reset()} alone snaps the
 * bones to rest. {@link #blendToRest} plays an empty clip ({@link #REST_BLEND}) instead. GeckoLib
 * keeps the pose of the clip that played as the point to blend from, and during the blend it moves
 * every bone of that point that the empty clip does not animate (all of them) from its pose to rest
 * ({@code createBoneSnapshots}). When the blend ends, {@code reset()} ends the animation, so no
 * bone moves after it. The empty clip must not play to its own end: GeckoLib keeps the from-point
 * through the clip, so the fade at the end of the clip would move the bones from the old pose to
 * rest a second time.
 * <p>
 * Leg clips (F2.2): through an ease-in GeckoLib holds the new clip on its first frame
 * ({@code AnimationTimeline.createAnimationPoint}, 5.5.8 source), so an animal that starts to walk slid on still legs
 * for the transition ticks. A handler that calls {@link #runUnderBlend} lets the clip run on under its ease-in from the
 * first frame, at a rate of its own; the ease-in keeps its length. When it ends, the clip goes on from where it is.
 * A clip whose handler does not call it waits on its first frame, as before.
 * <p>
 * Pace of the legs (F2.2): GeckoLib moves a clip on by the time since the last frame times the speed that the handler
 * gave on that last frame. So a change of the speed came one frame late, and a frame across the start of a tick used
 * the speed of the old tick for all of its time. A handler that calls {@link #followLegs} lets the clip go on each
 * frame exactly as far as its {@link LegClock} went since the last one, also under the ease-in.
 * <p>
 * Long ease-ins (F2.2): a walk from a stand eases in over more ticks than its gait holds
 * ({@link Stance#blendTicks}), so a stop, a switch or a hand-over can come inside it. It then blends from
 * the pose that shows ({@link #easingPose}). Such a pose is made of the old pose and the clip, and the old pose can be
 * made in this way too, so it becomes plain numbers on the frame of the cut ({@link #keepMixedPose}): else each cut
 * would make every frame after it slower. When the legs step faster than the clip was made for, such an ease-in gets
 * shorter ({@link #blendSpeed}).
 * <p>
 * A stop of this controller must go through {@code reset()} or {@link #blendToRest}: after a bare
 * {@code STOP} GeckoLib 5.5.8 takes the same clip again, and this class would not see that start.
 * <p>
 * Back in view: GeckoLib moves a clip on only in a frame that draws the animal. An animal that did
 * something else while no frame drew it would blend from its old pose in view of the player. In a
 * frame with the ticket {@link #BACK_IN_VIEW} the controller ends every blend at once, and a clip
 * that holds its last frame stands where it would stand by now ({@link #setStateSeconds}). A clip
 * that holds its last frame can do the same with no such frame ({@link #takeUpState}).
 *
 * @param <T> the animatable type
 */
public class RestartableAnimationController<T extends GeoAnimatable> extends AnimationController<T> {
    /** GeckoLib 5.5.8 adds this float to post keys in ActorBoneAnimationKeyframe.bake. */
    private static final double FIRST_POST_TIME = 1.0E-5F;
    /** The pose a start from rest blends from: an empty one-tick clip, so every bone blends from rest. */
    private static final AnimationPoint REST =
            AnimationPoint.createFor(Animation.generateWaitAnimation(0.05), null, LoopType.PLAY_ONCE, 0);
    /**
     * The clip {@link #blendToRest} plays: an empty one-tick wait. Its timeline starts with the blend (the
     * controller's transition ticks); the blend ends before the clip itself plays.
     */
    private static final RawAnimation REST_BLEND = RawAnimation.begin().thenWait(1);

    /** The ease-in of a clip with a {@link LegClock}. */
    private static final EasingType LEG_BLEND = EasingType.EASE_IN_OUT_SINE;

    /** The shortest ease-in of a leg clip, in ticks. */
    private static final double SHORTEST_LEG_BLEND_TICKS = DinoAnimator.MOVEMENT_TRANSITION_TICKS;

    /**
     * True in the first frame that draws an animal of the world again, after at least one frame that did not. The
     * renderer sets it before GeckoLib takes the state of the clips. An animal on a screen or of a carcass never has
     * it: its owner sets the time of its clips.
     */
    public static final DataTicket<Boolean> BACK_IN_VIEW =
            DataTicket.create("projectnublar_dinosaur_back_in_view", Boolean.class);

    /** The {@link #stateSeconds} of a state whose clip does not hold its last frame. */
    static final double NOT_HELD = -1D;

    /** Which bones of the old pose a new clip blends from. */
    enum HandOver {
        /**
         * Every bone: the other controller stops, or the new clip replaces a clip of this
         * controller, so a bone only the old clip moves fades to rest here.
         */
        WHOLE_POSE,
        /** Only the bones the new clip moves: the other controller keeps playing or blending the others. */
        SHARED_BONES,
        /** A bite out of a run takes the shared bones as they were on the last frame. */
        PREVIOUS_SHARED_BONES
    }

    /**
     * Set when a hand-over or a clip that replaces a clip starts, until GeckoLib loaded the new
     * clip; {@code null} otherwise.
     */
    private @Nullable HandOver handOverBones;
    /** Whether the pose to blend from is a mix of poses that must become numbers on this frame. */
    private boolean blendsFromMixedPose;
    /** The new clip's first frame with rest keys, shown in its ease-in; {@code null} otherwise. */
    private @Nullable AnimationPoint easeInPoint;
    /** The first sample of a clip with a post key at zero, also used at a loop wrap. */
    private @Nullable AnimationPoint firstPoint;
    /** GeckoLib's own point while showing a substitute, given back before each frame step. */
    private @Nullable AnimationPoint clipPoint;
    /** The clip and time on the last frame. GeckoLib can reuse the key indices. */
    private @Nullable AnimationPoint previousPoint;
    /** The rate that {@link #runUnderBlend} gave on this frame; 0 for none. */
    private double rateUnderBlend;
    /** The clock that {@link #followLegs} gave on this frame; {@code null} for none. */
    private @Nullable LegClock legClock;
    /** Where the clock was on the last frame that moved the clip. */
    private double legTicks;
    /** Set when a clip that runs under its ease-in starts, until GeckoLib loaded it. */
    private boolean startsUnderBlend;
    /** The part of the clip after which a leg clip starts ({@link #followLegs}). */
    private double startPhase;
    /** The clip that runs on under its ease-in now; {@code null} for none. */
    private @Nullable RunningClip runningClip;
    /** The age of the state that the clip shows, in seconds, or {@link #NOT_HELD}. */
    private double stateSeconds = NOT_HELD;
    /** Set by {@link #takeUpState} for the next frame. */
    private boolean takesUpState;

    /**
     * Same as {@link AnimationController#AnimationController(String, int, AnimationStateHandler)}.
     */
    public RestartableAnimationController(String name, int transitionTicks, AnimationStateHandler<T> handler) {
        super(name, transitionTicks, handler);
    }

    /**
     * Makes the next {@code setAnimation} (or {@code AnimationTest.setAndContinue}) start its animation from the
     * first frame, even when it is the animation already playing, blending from the current pose.
     */
    public void forceAnimationReset() {
        this.currentRawAnimation = null;
    }

    /**
     * Says how long the state lasts that the clip of this frame shows. It counts only in a frame with
     * {@link #BACK_IN_VIEW} or after {@link #takeUpState}: the clip then stands at this time, at most at its last
     * frame, and a clip that loops at this time of its loop. The state handler calls it on every frame.
     *
     * @param seconds the age of the state, or {@link #NOT_HELD} for a clip that starts at its first frame then
     */
    void setStateSeconds(double seconds) {
        this.stateSeconds = seconds;
    }

    /**
     * Makes the clip of the present or the next frame stand at the age of its state, with no blend into it. A clip
     * whose state has no age ({@link #NOT_HELD}) blends in as at every start. The state handler or its owner calls it.
     */
    void takeUpState() {
        this.takesUpState = true;
    }

    /** GeckoLib's {@code setAnimation}; a new animation with no pose to blend from blends from {@link #REST}. */
    @Override
    public void setAnimation(RawAnimation animation) {
        setAnimation(animation, null, HandOver.WHOLE_POSE);
    }

    /**
     * GeckoLib's {@code setAnimation} with a hand-over (class comment): a new animation with no pose to blend from
     * blends from {@code giver}'s pose, or from {@link #REST} when {@code giver} animates no bone.
     * A new animation that replaces a clip playing here blends from that clip's whole pose, with
     * rest keys through its ease-in (class comment). The handler calls it on every frame the clip
     * should play; it acts on the frame the clip starts.
     *
     * @param giver the animatable's other controller, or {@code null} for none
     * @param bones which bones of {@code giver}'s pose to blend from
     * @throws NullPointerException when {@code bones} is {@code null}
     */
    void setAnimation(RawAnimation animation, @Nullable RestartableAnimationController<?> giver,
            HandOver bones) {
        // A null in handOverBones means no hand-over: the from-point would stay the giver's own point.
        Objects.requireNonNull(bones, "bones");
        RawAnimation previous = this.currentRawAnimation;
        AnimationPoint fading = previous == REST_BLEND && isInFirstStage() ? this.transitionFromPoint : null;
        double shownShare = fading == null ? 0D : 1D - this.timelineTime / this.timeline.stages()[0].endTime();
        // The handler comes here on every frame: made only for a new clip.
        AnimationPoint easing = isEasingInLegs() && !animation.equals(previous) ? easingPose() : null;
        super.setAnimation(animation);
        // Only when super took a new animation: GeckoLib also clears the from-point while a clip plays (at each loop
        // wrap), and the handler calls this every frame, so without the check REST would be set on every frame of a
        // playing clip.
        if (this.currentRawAnimation == previous) {
            return;
        }
        this.handOverBones = null;
        this.easeInPoint = null;
        // A cut during the ease-in can make the raw time-zero point the next blend's source.
        if (this.transitionFromPoint != null && this.transitionFromPoint == this.clipPoint
                && this.firstPoint != null) {
            this.transitionFromPoint = this.firstPoint;
        }
        this.firstPoint = null;
        this.clipPoint = null;
        this.runningClip = null;
        this.blendsFromMixedPose = false;
        this.startsUnderBlend = this.rateUnderBlend > 0D;
        if (fading != null && blendsFromFadingPose()) {
            // The empty clip that plays here is not what shows: the legs would jump to rest.
            Animation shown = new RunningClip(fading, EasingType.LINEAR, shownShare).asEaseIn();
            this.transitionFromPoint = AnimationPoint.createFor(shown, null, fading.loopType(), 0D);
            this.handOverBones = HandOver.WHOLE_POSE;
            this.blendsFromMixedPose = true;
            return;
        }
        if (easing != null) {
            this.transitionFromPoint = easing;
            this.blendsFromMixedPose = true;
        }
        if (this.transitionFromPoint != null) {
            // GeckoLib blends from the clip that played here. The empty clip of a blend to rest
            // needs no rest keys: GeckoLib fades every bone it lacks.
            if (animation != REST_BLEND) {
                this.handOverBones = HandOver.WHOLE_POSE;
            }
            return;
        }
        AnimationPoint pose = giver == null ? null : giver.handOverPose(bones);
        if (pose == null) {
            this.transitionFromPoint = REST;
            return;
        }
        // Copied in checkControllerState, once GeckoLib loaded the new clip, before the giver moves on.
        this.transitionFromPoint = pose;
        this.handOverBones = bones;
        this.blendsFromMixedPose = giver.isEasingInLegs();
    }

    /** Whether nothing plays here, or only the rest of an old pose blends out. */
    boolean isAtRest() {
        return this.currentRawAnimation == null || this.currentRawAnimation == REST_BLEND;
    }

    /**
     * Returns the speed of a long ease-in of a leg clip: 1 up to the pace that the clip was made for, and above it as
     * fast as the legs step, but never so fast that the ease-in is shorter than a short one.
     *
     * @param legRate    the rate at which the leg clip plays
     * @param blendTicks the length of the ease-in at speed 1
     */
    static double blendSpeed(double legRate, double blendTicks) {
        return Math.clamp(legRate, 1D, Math.max(1D, blendTicks / SHORTEST_LEG_BLEND_TICKS));
    }

    /** How much of a clip with a {@link LegClock} shows, 0 to 1: less than 1 only in its ease-in. */
    double easedInShare() {
        if (!isEasingInLegs()) {
            return 1D;
        }
        double part = Math.min(1D, this.timelineTime / this.timeline.stages()[0].endTime());
        return (1D - Math.cos(Math.PI * part)) / 2D;
    }

    /** The time at which the clip is, also in the handler of a frame inside its ease-in. */
    double clipTime() {
        return this.runningClip == null ? getCurrentAnimationTime() : this.runningClip.time();
    }

    /** Whether a clip with a {@link LegClock} still eases in, or did so on the last frame. */
    private boolean isEasingInLegs() {
        return this.runningClip != null && this.runningClip.blend == LEG_BLEND && this.timeline != null;
    }

    /** The pose that shows in the ease-in of a leg clip: some of the old pose and some of the clip. */
    private AnimationPoint easingPose() {
        double share = easedInShare();
        RunningClip clip = new RunningClip(this.runningClip.point(), EasingType.LINEAR, share);
        AnimationPoint from = this.transitionFromPoint == null ? REST : this.transitionFromPoint;
        Animation pose = new RunningClip(from, EasingType.LINEAR, 1D - share).asEaseInWith(clip);
        return AnimationPoint.createFor(pose, null, LoopType.LOOP, 0D);
    }

    /**
     * Whether a clip that starts while {@link #blendToRest} still blends takes over what shows of the old pose. A
     * controller that begins such a clip inside its blend, at the share that shows, returns {@code false}.
     */
    protected boolean blendsFromFadingPose() {
        return true;
    }

    /**
     * Lets the clip of this frame run on under its ease-in (class comment, leg clips). The state handler calls it on
     * every frame on which a leg clip plays, before {@code setAnimation}. It changes nothing once the ease-in is over:
     * then the clip plays at the controller's speed.
     * <p>
     * Through the ease-in {@link #getCurrentAnimationTime} gives the time at which the clip is.
     *
     * @param rate the speed of the clip under the ease-in, above 0: 1 plays it as made. The ease-in itself plays at 1,
     *     whatever speed the handler gives the controller
     */
    public void runUnderBlend(double rate) {
        this.rateUnderBlend = rate;
    }

    /**
     * Lets the leg clip of this frame go with a clock, from this frame to the next one that the game draws (class
     * comment, pace of the legs). The state handler calls it as {@link #runUnderBlend}, which it includes. The speed
     * that the handler gives the controller then counts only for the ease-in of a clip that does not run under it.
     * The ease-in of such a clip starts and ends softly; the one of every other clip is even.
     *
     * @param clock      how far the clip is meant to be
     * @param startPhase where in the clip its legs begin when it starts on this frame: 0 for its first frame, 0.5 for
     *     its middle
     */
    void followLegs(LegClock clock, double startPhase) {
        this.legClock = clock;
        this.startPhase = startPhase;
        runUnderBlend(clock.rate());
    }

    /**
     * Whether the clip that plays still eases in. GeckoLib's {@link #isTransitioning} is also true on the frame on
     * which a clip starts its loop again, which is no ease-in.
     */
    boolean isEasingIn() {
        return isTransitioning() && isInFirstStage();
    }

    /**
     * Stops the controller with a blend of its bones from their current pose to rest over the transition ticks
     * (class comment), then ends the animation as {@code reset()} does. The state handler calls it, and returns
     * its result, on every frame the controller should not play. When nothing plays, it ends at once.
     * <p>
     * The blend plays at speed 1, so it lasts the transition ticks whatever the speed of the clip that stopped.
     * GeckoLib blends from one clip's pose, never from a pose between two. So a clip that starts during the blend gets
     * a clip of what still shows of the old pose to blend from ({@link #blendsFromFadingPose}). A stop while a clip
     * with a {@link LegClock} still blends in goes on from the pose that shows ({@link #easingPose}). A stop in the
     * ease-in of any other clip blends from that clip's first frame.
     *
     * @return {@code CONTINUE} while the blend plays, else {@code STOP}
     */
    public PlayState blendToRest() {
        if (this.currentRawAnimation != REST_BLEND) {
            if (!isAnimatingBones()) {
                reset();
                return PlayState.STOP;
            }
            // GeckoLib keeps the current point as the point to blend from (setAnimation).
            setAnimation(REST_BLEND);
            setAnimationSpeed(1D);
            return PlayState.CONTINUE;
        }
        if (isInFirstStage()) {
            return PlayState.CONTINUE;
        }
        reset();
        return PlayState.STOP;
    }

    /** GeckoLib's step to the state of a frame; a mixed pose to blend from becomes numbers here, once per blend. */
    @Override
    public @Nullable ControllerState extractControllerState(T animatable, GeoRenderState renderState,
            AnimatableManager<T> manager, Actor<T> actor, GeoModel<T> model) {
        ControllerState state = super.extractControllerState(animatable, renderState, manager, actor, model);
        if (state == null || !this.blendsFromMixedPose) {
            return state;
        }
        this.blendsFromMixedPose = false;
        if (this.transitionFromPoint == null) {
            return state;
        }
        this.transitionFromPoint = keepMixedPose(this.transitionFromPoint, state);
        return new ControllerState(state.animationPoint(), this.transitionFromPoint, state.transitionTime(),
                state.transitionTicks(), state.additive(), state.easingOverride(), state.renderState(),
                state.queryValues());
    }

    /**
     * Returns a mixed pose as plain numbers: its values on the frame of the cut. It has one key per axis, and it does
     * not move after the cut.
     */
    private static AnimationPoint keepMixedPose(AnimationPoint pose, ControllerState frame) {
        Animation mixed = pose.animation();
        BoneAnimation[] bones = new BoneAnimation[mixed.boneAnimations().length];
        for (int i = 0; i < bones.length; i++) {
            BoneAnimation bone = mixed.boneAnimations()[i];
            bones[i] = new BoneAnimation(bone.boneName(), numbersOf(bone.rotationKeyFrames(), frame),
                    numbersOf(bone.positionKeyFrames(), frame), numbersOf(bone.scaleKeyFrames(), frame));
        }
        Animation numbers = Animation.create(mixed.name(), mixed.length(), mixed.loopType(), bones,
                Animation.KeyframeMarkers.EMPTY);
        return AnimationPoint.createFor(numbers, null, pose.loopType(), 0D);
    }

    private static KeyframeStack numbersOf(KeyframeStack keys, ControllerState frame) {
        return new KeyframeStack(numberOf(keys.xKeyframes(), frame), numberOf(keys.yKeyframes(), frame),
                numberOf(keys.zKeyframes(), frame));
    }

    private static Keyframe[] numberOf(Keyframe[] keys, ControllerState frame) {
        if (keys.length == 0) {
            return keys;
        }
        Constant number = new Constant(keys[0].startValue().get(frame));
        return new Keyframe[] {new Keyframe(0D, 0D, number, number, EasingType.LINEAR)};
    }

    /**
     * GeckoLib's frame step (class comment). GeckoLib gets its own point back before each step, so it
     * can reuse its key indices: only the displayed point changes, and the timeline and the keyframe
     * events keep their times. After the step come the points of a new blend ({@link
     * #copyHandOverPoints}), a clip that runs under its ease-in ({@link #runUnderBlend}) and the
     * displayed point ({@link #showStartPose}). A frame that takes up a state goes to its time ({@link
     * #showPresentPose}); a clip that starts there needs the guard of its first sample too.
     */
    @Override
    protected boolean checkControllerState(T animatable, GeoRenderState renderState, AnimatableManager<T> manager,
            GeoModel<T> model) {
        // The point in an ease-in reads the running clip, which moves on in this step.
        this.previousPoint = this.runningClip == null ? this.animationPoint : this.runningClip.point();
        if (this.animationPoint != null && this.clipPoint != null) {
            this.animationPoint = this.clipPoint;
        }
        LegClock clock = this.legClock;
        double lastRate = clock == null ? this.rateUnderBlend : rateSinceLastFrame(clock, renderState);
        this.legClock = null;
        this.startPhase = 0D;
        this.rateUnderBlend = 0D;
        if (this.runningClip != null) {
            double blendTicks = this.timeline == null ? 0D : 20D * this.timeline.stages()[0].endTime();
            setAnimationSpeed(clock == null ? 1D : blendSpeed(clock.rate(), blendTicks));
        } else if (clock != null) {
            setAnimationSpeed(lastRate);
        }
        double lastTime = this.timelineTime;
        double lastSpeed = this.animationSpeed;
        AnimationTimeline lastTimeline = this.timeline;
        boolean animating = super.checkControllerState(animatable, renderState, manager, model);
        this.clipPoint = null;
        if (this.animationPoint != null && this.timeline != lastTimeline) {
            this.firstPoint = firstPostPoint(this.animationPoint);
        }
        if (clock == null && this.legClock != null) {
            this.legTicks = this.legClock.at(renderState.getPartialTick());
        }
        boolean isTakenUp = this.takesUpState && this.stateSeconds != NOT_HELD;
        this.takesUpState = false;
        if (isTakenUp || renderState.getGeckolibData(BACK_IN_VIEW) != null) {
            showPresentPose();
            showStartPose();
            return isAnimatingBones();
        }
        copyHandOverPoints();
        if (this.startsUnderBlend) {
            startRunningClip();
        } else if (this.runningClip != null && lastSpeed > 0D) {
            // GeckoLib moved the timeline on by the time of the frame times the controller's speed.
            moveRunningClip(Math.max(0D, this.timelineTime - lastTime) / lastSpeed * lastRate);
        }
        showStartPose();
        return animating;
    }

    /**
     * Returns the speed with which GeckoLib moves the clip as far on this frame as the clock went since the last frame.
     * A frame on which GeckoLib counts no time moves nothing: the next frame makes up for it.
     */
    private double rateSinceLastFrame(LegClock clock, GeoRenderState renderState) {
        double ageTicks = renderState.getAnimatableAge() - this.lastAnimatableAge;
        if (ageTicks <= 0D || renderState.getPartialTick() == 1F) {
            return 0D;
        }
        double now = clock.at(renderState.getPartialTick());
        double rate = (now - this.legTicks) / ageTicks;
        this.legTicks = now;
        return rate;
    }

    /** On the frame a clip starts that runs under its ease-in: its ease-in point reads the running clip. */
    private void startRunningClip() {
        this.startsUnderBlend = false;
        if (this.animationPoint == null) {
            return;
        }
        // A leg that goes into the walk has no corner in its speed.
        EasingType blend = this.legClock == null ? EasingType.LINEAR : LEG_BLEND;
        AnimationPoint start = this.firstPoint == null ? this.animationPoint : this.firstPoint;
        this.runningClip = new RunningClip(start, blend, 1D);
        this.runningClip.moveOn(this.startPhase * this.animationPoint.animation().length());
        this.easeInPoint = AnimationPoint.createFor(this.runningClip.asEaseIn(), null, this.animationPoint.loopType(),
                this.runningClip.time());
    }

    /**
     * Moves the running clip on. On the frame after the ease-in it puts the timeline to the time of the clip, which
     * GeckoLib would start from its first frame there.
     *
     * @param seconds how far the clip moves on this frame
     */
    private void moveRunningClip(double seconds) {
        this.runningClip.moveOn(seconds);
        if (isInFirstStage()) {
            this.easeInPoint = this.easeInPoint.createNext(this.runningClip.time());
            return;
        }
        if (this.timeline != null && this.animationPoint != null && this.timelineTime >= 0D) {
            this.timelineTime = this.timeline.stages()[0].endTime() + this.runningClip.time();
            this.animationPoint = this.timeline.createAnimationPoint(this.timelineTime, this.animationPoint,
                    this.easingOverride);
        }
        this.runningClip = null;
    }

    /**
     * Ends the blend that runs, or that starts in this frame, and drops the pose that it comes from: the bones stand
     * as the present clip has them, or at rest when the controller blends to rest. A clip that holds its last frame
     * goes to the age of its state. A leg clip goes on in its phase ({@link #followLegs}). Any other new clip starts
     * at its first frame, and one that is past its blend
     * keeps the time that GeckoLib gave it for the whole gap.
     */
    private void showPresentPose() {
        if (this.currentRawAnimation == REST_BLEND) {
            reset();
            return;
        }
        double legSeconds = this.runningClip == null ? 0D : this.runningClip.time();
        if (this.startsUnderBlend && this.animationPoint != null) {
            legSeconds = this.startPhase * this.animationPoint.animation().length();
        }
        this.handOverBones = null;
        this.easeInPoint = null;
        this.runningClip = null;
        this.startsUnderBlend = false;
        this.blendsFromMixedPose = false;
        if (this.timeline == null || this.animationPoint == null) {
            return;
        }
        this.transitionFromPoint = null;
        boolean isBlendingIn = isTransitioning() && isInFirstStage();
        if (this.stateSeconds == NOT_HELD && !isBlendingIn) {
            return;
        }
        AnimationTimeline.Stage clip = this.timeline.getAnimationStage(0D);
        this.timelineTime = clip.startTime() + (this.stateSeconds == NOT_HELD ? legSeconds : presentTime(clip));
        this.animationPoint = this.timeline.createAnimationPoint(this.timelineTime, null, this.easingOverride);
    }

    /** The time of a clip at the age of its state, in seconds. */
    private double presentTime(AnimationTimeline.Stage clip) {
        double length = clip.animation().length();
        if (length <= 0D) {
            return 0D;
        }
        LoopType loop = clip.loopType() == LoopType.DEFAULT ? clip.animation().loopType() : clip.loopType();
        return loop == LoopType.LOOP ? this.stateSeconds % length : Math.min(this.stateSeconds, length);
    }

    /**
     * A post key at time zero bakes just after zero. Before that key GeckoLib extrapolates a
     * Catmull-Rom curve at a negative fraction. Sample the key itself, without skipping to a
     * later authored key on a track that deliberately starts partway through the clip.
     */
    private static @Nullable AnimationPoint firstPostPoint(AnimationPoint point) {
        for (BoneAnimation bone : point.animation().boneAnimations()) {
            if (startsWithPost(bone.rotationKeyFrames()) || startsWithPost(bone.positionKeyFrames())
                    || startsWithPost(bone.scaleKeyFrames())) {
                return AnimationPoint.createFor(point.animation(), point.easingOverride(),
                        point.loopType(), FIRST_POST_TIME);
            }
        }
        return null;
    }

    private static boolean startsWithPost(KeyframeStack stack) {
        // GeckoLib bakes the three axes of a vector together.
        Keyframe[] keys = stack.xKeyframes();
        return keys.length > 0 && keys[0].startTime() == FIRST_POST_TIME;
    }

    /**
     * On the frame a hand-over or a clip that replaces a clip starts, once GeckoLib loaded the new
     * clip: makes the from-point a copy of the old clip's point (the giver's, or this controller's
     * own), with only the new clip's bones for a shared pose, and builds the
     * ease-in point, the new clip's first frame with rest keys. The copy is needed because GeckoLib
     * moves a point's keyframe indices on in place ({@code createNext}), so a giver that plays on
     * would move the from-point with it.
     */
    private void copyHandOverPoints() {
        if (this.handOverBones == null || this.animationPoint == null || this.transitionFromPoint == null) {
            return;
        }
        Animation clip = this.animationPoint.animation();
        AnimationPoint pose = this.transitionFromPoint;
        Animation from = this.handOverBones == HandOver.WHOLE_POSE
                ? pose.animation()
                : sharedBones(pose.animation(), clip);
        this.transitionFromPoint = AnimationPoint.createFor(from, pose.easingOverride(), pose.loopType(),
                pose.animTime());
        double start = this.firstPoint == null ? 0D : this.firstPoint.animTime();
        this.easeInPoint = AnimationPoint.createFor(withRestKeys(clip),
                this.animationPoint.easingOverride(), this.animationPoint.loopType(), start);
        this.handOverBones = null;
    }

    /**
     * Show rest keys during the ease-in. At the boundary and on loop wraps, guard the original
     * clip's first sample too. GeckoLib also reports a transition in the last stage.
     */
    private void showStartPose() {
        if (this.animationPoint == null) {
            return;
        }
        if (this.easeInPoint != null && isEasingIn()) {
            this.clipPoint = this.animationPoint;
            this.animationPoint = this.easeInPoint;
            return;
        }
        this.easeInPoint = null;
        this.runningClip = null;
        if (this.firstPoint != null && this.animationPoint.animTime() < FIRST_POST_TIME) {
            this.clipPoint = this.animationPoint;
            this.animationPoint = this.firstPoint;
        }
    }

    /**
     * The pose this controller hands over: during {@link #blendToRest} the pose the blend starts from, else its clip
     * point (under an ease-in that of a running clip, or the pose that shows when that clip has a {@link LegClock});
     * {@code null} when it animates no bone.
     * <p>
     * A bite out of a run takes the pose of the last frame. The movement controller has already moved
     * on when the bite starts, and a fast run can turn a foot by more than 25 degrees in that step.
     * {@link #copyHandOverPoints} builds fresh key indices at that time.
     */
    private @Nullable AnimationPoint handOverPose(HandOver bones) {
        if (!isAnimatingBones()) {
            return null;
        }
        if (this.runningClip != null) {
            return isEasingInLegs() ? easingPose() : this.runningClip.point();
        }
        if (bones == HandOver.PREVIOUS_SHARED_BONES && this.previousPoint != null) {
            return this.previousPoint;
        }
        return this.currentRawAnimation == REST_BLEND ? this.transitionFromPoint : this.animationPoint;
    }

    /** A copy of {@code from} with only the bones {@code clip} also animates. */
    private static Animation sharedBones(Animation from, Animation clip) {
        BoneAnimation[] kept = new BoneAnimation[from.boneAnimations().length];
        int count = 0;
        for (BoneAnimation bone : from.boneAnimations()) {
            for (BoneAnimation clipBone : clip.boneAnimations()) {
                if (clipBone.boneName().equals(bone.boneName())) {
                    kept[count++] = bone;
                    break;
                }
            }
        }
        // The keys of a mixed pose do not tell which variables they read, so the new clip takes all of them over.
        return new Animation(from.name(), from.length(), from.loopType(), Arrays.copyOf(kept, count),
                from.usedVariables(), Animation.KeyframeMarkers.EMPTY);
    }

    /**
     * A copy of {@code clip} with a rest key on every axis of every transform it has no keyframes for. A bone with
     * keys on every axis is kept as it is, so a clip start makes new objects only where a key is
     * missing.
     */
    private static Animation withRestKeys(Animation clip) {
        BoneAnimation[] bones = new BoneAnimation[clip.boneAnimations().length];
        for (int i = 0; i < bones.length; i++) {
            BoneAnimation bone = clip.boneAnimations()[i];
            KeyframeStack rotation = withRestKeys(bone.rotationKeyFrames(), 0D);
            KeyframeStack position = withRestKeys(bone.positionKeyFrames(), 0D);
            KeyframeStack scale = withRestKeys(bone.scaleKeyFrames(), 1D);
            boolean unchanged = rotation == bone.rotationKeyFrames() && position == bone.positionKeyFrames()
                    && scale == bone.scaleKeyFrames();
            bones[i] = unchanged ? bone : new BoneAnimation(bone.boneName(), rotation, position, scale);
        }
        return new Animation(clip.name(), clip.length(), clip.loopType(), bones, clip.usedVariables(),
                clip.keyframeMarkers());
    }

    /**
     * {@code stack} with a key at {@code rest} (0, or 1 for scale) on each axis that has none; {@code stack} itself
     * when every axis has keys.
     */
    private static KeyframeStack withRestKeys(KeyframeStack stack, double rest) {
        if (stack.xKeyframes().length > 0 && stack.yKeyframes().length > 0 && stack.zKeyframes().length > 0) {
            return stack;
        }
        Keyframe[] restKey = {new Keyframe(0D, 0D, new Constant(rest), new Constant(rest), EasingType.LINEAR)};
        return new KeyframeStack(
                stack.xKeyframes().length == 0 ? restKey : stack.xKeyframes(),
                stack.yKeyframes().length == 0 ? restKey : stack.yKeyframes(),
                stack.zKeyframes().length == 0 ? restKey : stack.zKeyframes());
    }

    /**
     * Whether the timeline is still in its first stage: the blend into the clip, when the
     * controller has transition ticks. Called after GeckoLib moved the time on for this frame, so
     * the frame that passes the end of the blend is already past it.
     */
    boolean isInFirstStage() {
        return this.timeline != null && this.timelineTime >= 0D
                && this.timelineTime < this.timeline.stages()[0].endTime();
    }

    /**
     * A clip that runs on under its ease-in. GeckoLib blends into the start value of one key of each axis, so the clip
     * of the ease-in ({@link #asEaseIn}) has one key per axis, and its value is that axis of this clip at the time
     * where it is now.
     */
    private static final class RunningClip {
        private final EasingType blend;
        private final double share;
        private AnimationPoint point;
        /** The frame state that {@link #stateAtPoint} was made from. */
        private @Nullable ControllerState frameState;
        private @Nullable ControllerState stateAtPoint;

        /**
         * @param blend how GeckoLib blends into the clip: it takes that from the key of the ease-in
         * @param share how much of the clip shows, 0 (rest) to 1
         */
        RunningClip(AnimationPoint start, EasingType blend, double share) {
            this.blend = blend;
            this.share = share;
            // A point of its own: GeckoLib moves the indices of its point on in place.
            this.point = AnimationPoint.createFor(start.animation(), start.easingOverride(), start.loopType(),
                    start.animTime());
        }

        AnimationPoint point() {
            return this.point;
        }

        double time() {
            return this.point.animTime();
        }

        void moveOn(double seconds) {
            double length = this.point.animation().length();
            if (length > 0D) {
                this.point = AnimationPoint.createFor(this.point.animation(), this.point.easingOverride(),
                        this.point.loopType(), (time() + seconds) % length);
            }
        }

        /** Returns a clip whose every axis is that of this clip now, at rest where this clip has no keys. */
        Animation asEaseIn() {
            Animation clip = this.point.animation();
            BoneAnimation[] bones = new BoneAnimation[clip.boneAnimations().length];
            for (int i = 0; i < bones.length; i++) {
                bones[i] = new BoneAnimation(clip.boneAnimations()[i].boneName(),
                        keys(i, AnimationPoint.Transform.ROTATION),
                        keys(i, AnimationPoint.Transform.TRANSLATION),
                        keys(i, AnimationPoint.Transform.SCALE));
            }
            return new Animation(clip.name(), clip.length(), clip.loopType(), bones, clip.usedVariables(),
                    clip.keyframeMarkers());
        }

        /**
         * Returns a clip whose every axis is the sum of this clip and another one, each with its share. At least one
         * of them has each bone of the new clip.
         */
        Animation asEaseInWith(RunningClip other) {
            Animation clip = this.point.animation();
            Animation otherClip = other.point.animation();
            Set<String> names = new LinkedHashSet<>();
            for (BoneAnimation bone : clip.boneAnimations()) {
                names.add(bone.boneName());
            }
            for (BoneAnimation bone : otherClip.boneAnimations()) {
                names.add(bone.boneName());
            }
            BoneAnimation[] bones = names.stream()
                    .map(name -> sumOf(name, boneIndex(name), other, other.boneIndex(name)))
                    .toArray(BoneAnimation[]::new);
            Set<Variable> variables = new HashSet<>(clip.usedVariables());
            variables.addAll(otherClip.usedVariables());
            return new Animation(otherClip.name(), otherClip.length(), otherClip.loopType(), bones, variables,
                    otherClip.keyframeMarkers());
        }

        private int boneIndex(String name) {
            BoneAnimation[] bones = this.point.animation().boneAnimations();
            for (int i = 0; i < bones.length; i++) {
                if (bones[i].boneName().equals(name)) {
                    return i;
                }
            }
            return -1;
        }

        private BoneAnimation sumOf(String name, int bone, RunningClip other, int otherBone) {
            KeyframeStack[] stacks = new KeyframeStack[3];
            AnimationPoint.Transform[] transforms = {AnimationPoint.Transform.ROTATION,
                    AnimationPoint.Transform.TRANSLATION, AnimationPoint.Transform.SCALE};
            for (int i = 0; i < transforms.length; i++) {
                AnimationPoint.Transform transform = transforms[i];
                stacks[i] = new KeyframeStack(
                        sumKey(bone, other, otherBone, transform, AnimationPoint.Axis.X),
                        sumKey(bone, other, otherBone, transform, AnimationPoint.Axis.Y),
                        sumKey(bone, other, otherBone, transform, AnimationPoint.Axis.Z));
            }
            return new BoneAnimation(name, stacks[0], stacks[1], stacks[2]);
        }

        private Keyframe[] sumKey(int bone, RunningClip other, int otherBone, AnimationPoint.Transform transform,
                AnimationPoint.Axis axis) {
            MathValue value = state -> transform.defaultValue
                    + wayFromRest(state, bone, transform, axis)
                    + other.wayFromRest(state, otherBone, transform, axis);
            return new Keyframe[] {new Keyframe(0D, 0D, value, value, this.blend)};
        }

        /** How far one axis is from rest with the share of this clip; a clip without the bone has it at rest. */
        private double wayFromRest(ControllerState frame, int bone, AnimationPoint.Transform transform,
                AnimationPoint.Axis axis) {
            return bone < 0 ? 0D : sharedValueAt(frame, bone, transform, axis) - transform.defaultValue;
        }

        private KeyframeStack keys(int bone, AnimationPoint.Transform transform) {
            return new KeyframeStack(
                    key(bone, transform, AnimationPoint.Axis.X),
                    key(bone, transform, AnimationPoint.Axis.Y),
                    key(bone, transform, AnimationPoint.Axis.Z));
        }

        private Keyframe[] key(int bone, AnimationPoint.Transform transform, AnimationPoint.Axis axis) {
            MathValue value = this.share == 1D
                    ? state -> valueAt(state, bone, transform, axis)
                    : state -> sharedValueAt(state, bone, transform, axis);
            return new Keyframe[] {new Keyframe(0D, 0D, value, value, this.blend)};
        }

        /** What GeckoLib's blend to rest shows of one axis: it goes the short way round. */
        private double sharedValueAt(ControllerState frame, int bone, AnimationPoint.Transform transform,
                AnimationPoint.Axis axis) {
            double value = valueAt(frame, bone, transform, axis);
            if (transform == AnimationPoint.Transform.ROTATION) {
                value = Math.toRadians(Mth.wrapDegrees(Math.toDegrees(value)));
            }
            return Mth.lerp(this.share, transform.defaultValue, value);
        }

        /** GeckoLib's own value of one axis of the clip, as when the clip plays with no blend. */
        private double valueAt(ControllerState frame, int bone, AnimationPoint.Transform transform,
                AnimationPoint.Axis axis) {
            if (this.frameState != frame || this.stateAtPoint.animationPoint() != this.point) {
                this.frameState = frame;
                // A transition time below 0 is no blend.
                this.stateAtPoint = new ControllerState(this.point, null, -1D, 0, frame.additive(),
                        frame.easingOverride(), frame.renderState(), frame.queryValues());
            }
            return AnimationProcessor.findAnimationPointValue(null, this.stateAtPoint, this.point, null, bone,
                    transform, axis, frame.easingOverride());
        }
    }
}
