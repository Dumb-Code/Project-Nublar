package net.dumbcode.projectnublar.entity.dinosaur.animation;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.EasingType;
import com.geckolib.animation.object.LoopType;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.state.AnimationPoint;
import com.geckolib.animation.state.AnimationTimeline;
import com.geckolib.cache.animation.Animation;
import com.geckolib.cache.animation.BoneAnimation;
import com.geckolib.cache.animation.Keyframe;
import com.geckolib.cache.animation.KeyframeStack;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.loading.math.value.Constant;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.Objects;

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
 * that clip's first frame, not the pose shown, and a clip that replaces it there blends from that
 * first frame too.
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
    /** The new clip's first frame with rest keys, shown in its ease-in; {@code null} otherwise. */
    private @Nullable AnimationPoint easeInPoint;
    /** The first sample of a clip with a post key at zero, also used at a loop wrap. */
    private @Nullable AnimationPoint firstPoint;
    /** GeckoLib's own point while showing a substitute, given back before each frame step. */
    private @Nullable AnimationPoint clipPoint;
    /** The clip and time on the last frame. GeckoLib can reuse the key indices. */
    private @Nullable AnimationPoint previousPoint;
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
    }

    /**
     * Stops the controller with a blend of its bones from their current pose to rest over the transition ticks
     * (class comment), then ends the animation as {@code reset()} does. The state handler calls it, and returns
     * its result, on every frame the controller should not play. When nothing plays, it ends at once.
     * <p>
     * The blend plays at speed 1, so it lasts the transition ticks whatever the speed of the clip that stopped.
     * GeckoLib blends from one clip's pose, never from a pose between two: a clip that starts during the blend blends
     * in from the empty clip's pose (rest), and a stop while the clip itself still blends in blends from the clip's
     * own point (its first frame), not from the pose shown. {@link DinoAnimator} never stops a walk there: its
     * ease-in plays at speed 1 ({@link DinoAnimator#playGait}), so it is over before the
     * gait's shortest hold ends.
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

    /**
     * Give GeckoLib its own point back before each step so it can reuse its key indices.
     * Only the displayed point changes. The timeline and keyframe events keep their times. A frame
     * that takes up a state goes to its time ({@link #showPresentPose}); a clip that starts there
     * needs the guard of its first sample too ({@link #showStartPose}).
     */
    @Override
    protected boolean checkControllerState(T animatable, GeoRenderState renderState, AnimatableManager<T> manager,
            GeoModel<T> model) {
        this.previousPoint = this.animationPoint;
        if (this.animationPoint != null && this.clipPoint != null) {
            this.animationPoint = this.clipPoint;
        }
        var previousTimeline = this.timeline;
        boolean animating = super.checkControllerState(animatable, renderState, manager, model);
        this.clipPoint = null;
        if (this.animationPoint != null && this.timeline != previousTimeline) {
            this.firstPoint = firstPostPoint(this.animationPoint);
        }
        boolean isTakenUp = this.takesUpState && this.stateSeconds != NOT_HELD;
        this.takesUpState = false;
        if (isTakenUp || renderState.getGeckolibData(BACK_IN_VIEW) != null) {
            showPresentPose();
            showStartPose();
            return isAnimatingBones();
        }
        copyHandOverPoints();
        showStartPose();
        return animating;
    }

    /**
     * Ends the blend that runs, or that starts in this frame, and drops the pose that it comes from: the bones stand
     * as the present clip has them, or at rest when the controller blends to rest. A clip that holds its last frame
     * goes to the age of its state. Any other new clip starts at its first frame, and one that is past its blend
     * keeps the time that GeckoLib gave it for the whole gap.
     */
    private void showPresentPose() {
        if (this.currentRawAnimation == REST_BLEND) {
            reset();
            return;
        }
        this.handOverBones = null;
        this.easeInPoint = null;
        if (this.timeline == null || this.animationPoint == null) {
            return;
        }
        this.transitionFromPoint = null;
        boolean isBlendingIn = isTransitioning() && isInFirstStage();
        if (this.stateSeconds == NOT_HELD && !isBlendingIn) {
            return;
        }
        AnimationTimeline.Stage clip = this.timeline.getAnimationStage(0D);
        this.timelineTime = clip.startTime() + presentTime(clip);
        this.animationPoint = this.timeline.createAnimationPoint(this.timelineTime, null, this.easingOverride);
    }

    /** The time of a clip at the age of its state, in seconds; 0 for one that does not hold its last frame. */
    private double presentTime(AnimationTimeline.Stage clip) {
        double length = clip.animation().length();
        if (this.stateSeconds == NOT_HELD || length <= 0D) {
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
        if (this.easeInPoint != null && isTransitioning() && isInFirstStage()) {
            this.clipPoint = this.animationPoint;
            this.animationPoint = this.easeInPoint;
            return;
        }
        this.easeInPoint = null;
        if (this.firstPoint != null && this.animationPoint.animTime() < FIRST_POST_TIME) {
            this.clipPoint = this.animationPoint;
            this.animationPoint = this.firstPoint;
        }
    }

    /**
     * The movement controller has already advanced when a bite starts. A fast run can move a
     * foot more than 25 degrees in that step. Use the last frame's clip time for the bite.
     * {@link #copyHandOverPoints} builds fresh key indices at that time.
     */
    private @Nullable AnimationPoint handOverPose(HandOver bones) {
        if (!isAnimatingBones()) {
            return null;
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
        return Animation.create(from.name(), from.length(), from.loopType(), Arrays.copyOf(kept, count),
                Animation.KeyframeMarkers.EMPTY);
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
}
