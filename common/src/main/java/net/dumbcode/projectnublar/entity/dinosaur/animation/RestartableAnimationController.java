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
import com.geckolib.cache.animation.Animation;
import com.geckolib.cache.animation.BoneAnimation;
import com.geckolib.cache.animation.Keyframe;
import com.geckolib.cache.animation.KeyframeStack;
import com.geckolib.loading.math.MathValue;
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
 * that clip's first frame (a leg clip that runs under its ease-in: the frame where it is), not the
 * pose shown, and a clip that replaces it there blends from that first frame too.
 * <p>
 * Molang time: each clip point has its own {@code query.anim_time}, the time of that point
 * ({@code MolangQueries}, 5.5.8 source). So the pose a blend starts from keeps its time through the
 * blend, and every clip starts at its own time 0.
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
 * A stop of this controller must go through {@code reset()} or {@link #blendToRest}: after a bare
 * {@code STOP} GeckoLib 5.5.8 takes the same clip again, and this class would not see that start.
 *
 * @param <T> the animatable type
 */
public class RestartableAnimationController<T extends GeoAnimatable> extends AnimationController<T> {
    /** The pose a start from rest blends from: an empty one-tick clip, so every bone blends from rest. */
    private static final AnimationPoint REST =
            AnimationPoint.createFor(Animation.generateWaitAnimation(0.05), null, LoopType.PLAY_ONCE, 0);
    /**
     * The clip {@link #blendToRest} plays: an empty one-tick wait. Its timeline starts with the blend (the
     * controller's transition ticks); the blend ends before the clip itself plays.
     */
    private static final RawAnimation REST_BLEND = RawAnimation.begin().thenWait(1);

    /** Which bones of the old pose a new clip blends from. */
    enum HandOver {
        /**
         * Every bone: the other controller stops, or the new clip replaces a clip of this
         * controller, so a bone only the old clip moves fades to rest here.
         */
        WHOLE_POSE,
        /** Only the bones the new clip moves: the other controller keeps playing or blending the others. */
        SHARED_BONES
    }

    /**
     * Set when a hand-over or a clip that replaces a clip starts, until GeckoLib loaded the new
     * clip; {@code null} otherwise.
     */
    private @Nullable HandOver handOverBones;
    /** The new clip's first frame with rest keys, shown in its ease-in; {@code null} otherwise. */
    private @Nullable AnimationPoint easeInPoint;
    /** GeckoLib's own point during that ease-in, given back to GeckoLib before each frame step. */
    private @Nullable AnimationPoint clipPoint;
    /** The rate that {@link #runUnderBlend} gave on this frame; 0 for none. */
    private double rateUnderBlend;
    /** The clock that {@link #followLegs} gave on this frame; {@code null} for none. */
    private @Nullable LegClock legClock;
    /** Where the clock was on the last frame that moved the clip. */
    private double legTicks;
    /** Set when a clip that runs under its ease-in starts, until GeckoLib loaded it. */
    private boolean startsUnderBlend;
    /** The clip that runs on under its ease-in now; {@code null} for none. */
    private @Nullable RunningClip runningClip;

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
        this.runningClip = null;
        this.startsUnderBlend = this.rateUnderBlend > 0D;
        if (this.transitionFromPoint != null) {
            // GeckoLib blends from the clip that played here. The empty clip of a blend to rest
            // needs no rest keys: GeckoLib fades every bone it lacks.
            if (animation != REST_BLEND) {
                this.handOverBones = HandOver.WHOLE_POSE;
            }
            return;
        }
        AnimationPoint pose = giver == null ? null : giver.handOverPose();
        if (pose == null) {
            this.transitionFromPoint = REST;
            return;
        }
        // Copied in checkControllerState, once GeckoLib loaded the new clip, before the giver moves on.
        this.transitionFromPoint = pose;
        this.handOverBones = bones;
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
     *
     * @param clock how far the clip is meant to be
     */
    void followLegs(LegClock clock) {
        this.legClock = clock;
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
     * GeckoLib blends from one clip's pose, never from a pose between two: a clip that starts during the blend blends
     * in from the empty clip's pose (rest), and a stop while the clip itself still blends in blends from the clip's
     * own point (its first frame), not from the pose shown. {@link DinoAnimator} never stops a walk there: its
     * ease-in plays at a speed of at least 1 ({@link DinoAnimator#playGait}, Task 56), so it is over before the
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
     * GeckoLib's frame step, wrapped for the rest keys (class comment). Through an ease-in with
     * rest keys GeckoLib gets its own clip point back before each step, so it makes no new point
     * per frame; after the step come the points of a new blend ({@link #copyHandOverPoints}), a clip
     * that runs under its ease-in ({@link #runUnderBlend}) and the ease-in point ({@link
     * #showEaseInPoint}).
     */
    @Override
    protected boolean checkControllerState(T animatable, GeoRenderState renderState, AnimatableManager<T> manager,
            GeoModel<T> model) {
        if (this.easeInPoint != null && this.animationPoint == this.easeInPoint) {
            this.animationPoint = this.clipPoint;
        }
        LegClock clock = this.legClock;
        double lastRate = clock == null ? this.rateUnderBlend : rateSinceLastFrame(clock, renderState);
        this.legClock = null;
        this.rateUnderBlend = 0D;
        if (this.runningClip != null) {
            // The ease-in keeps its length, however fast the legs step under it.
            setAnimationSpeed(1D);
        } else if (clock != null) {
            setAnimationSpeed(lastRate);
        }
        double lastTime = this.timelineTime;
        double lastSpeed = this.animationSpeed;
        boolean animating = super.checkControllerState(animatable, renderState, manager, model);
        if (clock == null && this.legClock != null) {
            this.legTicks = this.legClock.at(renderState.getPartialTick());
        }
        copyHandOverPoints();
        if (this.startsUnderBlend) {
            startRunningClip();
        } else if (this.runningClip != null && lastSpeed > 0D) {
            // GeckoLib moved the timeline on by the time of the frame times the controller's speed.
            moveRunningClip(Math.max(0D, this.timelineTime - lastTime) / lastSpeed * lastRate);
        }
        showEaseInPoint();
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
        this.runningClip = new RunningClip(this.animationPoint);
        this.easeInPoint = AnimationPoint.createFor(this.runningClip.asEaseIn(), null, this.animationPoint.loopType(),
                0D);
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
     * On the frame a hand-over or a clip that replaces a clip starts, once GeckoLib loaded the new
     * clip: makes the from-point a copy of the old clip's point (the giver's, or this controller's
     * own), with only the new clip's bones for {@link HandOver#SHARED_BONES}, and builds the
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
        Animation from = this.handOverBones == HandOver.SHARED_BONES
                ? sharedBones(pose.animation(), clip)
                : pose.animation();
        this.transitionFromPoint = AnimationPoint.createFor(from, pose.easingOverride(), pose.loopType(),
                pose.animTime());
        this.easeInPoint = AnimationPoint.createFor(withRestKeys(clip), this.animationPoint.easingOverride(),
                this.animationPoint.loopType(), 0D);
        this.handOverBones = null;
    }

    /**
     * Through an ease-in with rest keys, shows the ease-in point and keeps GeckoLib's own clip
     * point to give back; when the ease-in ends, drops both, so the clip itself plays. The ease-in
     * is the timeline's first stage: GeckoLib is also transitioning in the last one, where a held
     * clip stays after its end.
     */
    private void showEaseInPoint() {
        if (this.easeInPoint == null) {
            return;
        }
        if (isEasingIn()) {
            this.clipPoint = this.animationPoint;
            this.animationPoint = this.easeInPoint;
        } else {
            this.easeInPoint = null;
            this.clipPoint = null;
            this.runningClip = null;
        }
    }

    /**
     * The pose this controller hands over: during {@link #blendToRest} the pose the blend starts from, else its clip
     * point (under an ease-in that of a running clip, not the pose shown); {@code null} when it animates no bone.
     */
    private @Nullable AnimationPoint handOverPose() {
        if (!isAnimatingBones()) {
            return null;
        }
        if (this.runningClip != null) {
            return this.runningClip.point();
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
    private boolean isInFirstStage() {
        return this.timeline != null && this.timelineTime >= 0D
                && this.timelineTime < this.timeline.stages()[0].endTime();
    }

    /**
     * A clip that runs on under its ease-in. GeckoLib blends into the start value of one key of each axis, so the clip
     * of the ease-in ({@link #asEaseIn}) has one key per axis, and its value is that axis of this clip at the time
     * where it is now.
     */
    private static final class RunningClip {
        private AnimationPoint point;
        /** The frame state that {@link #stateAtPoint} was made from. */
        private @Nullable ControllerState frameState;
        private @Nullable ControllerState stateAtPoint;

        RunningClip(AnimationPoint start) {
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

        private KeyframeStack keys(int bone, AnimationPoint.Transform transform) {
            return new KeyframeStack(
                    key(bone, transform, AnimationPoint.Axis.X),
                    key(bone, transform, AnimationPoint.Axis.Y),
                    key(bone, transform, AnimationPoint.Axis.Z));
        }

        private Keyframe[] key(int bone, AnimationPoint.Transform transform, AnimationPoint.Axis axis) {
            MathValue value = state -> valueAt(state, bone, transform, axis);
            return new Keyframe[] {new Keyframe(0D, 0D, value, value, EasingType.LINEAR)};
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
