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
import com.geckolib.animation.state.EasingState;
import com.geckolib.cache.animation.Animation;
import com.geckolib.cache.animation.BoneAnimation;
import com.geckolib.cache.animation.Keyframe;
import com.geckolib.cache.animation.KeyframeStack;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.loading.math.MolangQueries.Actor;
import com.geckolib.loading.math.value.Constant;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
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
 * unchanged.
 * <p>
 * Cut of a blend: GeckoLib blends from one clip point, never from a pose between two. A clip that
 * cuts an ease-in would start from the first frame of the clip that it cuts, and one that cuts a
 * blend to rest from rest: the animal would jump there. So the controller keeps the state of its
 * last frame ({@link #shownFrame}). A clip that cuts a blend, here or on the controller that takes
 * the pose over, starts from what that frame showed ({@link ShownPose}). The new clip can also move
 * bones that the old one here does not, while the other controller shows them: a drink soon after a
 * walk has the feet, and an idle has not. Those come from the other controller ({@link
 * #joinBones}). Such a pose is plain numbers. Its own old pose can come from a cut too, and else
 * each cut would make every frame after it slower. It is made once per cut. A walk that stops makes
 * none for the idle after it: the first frame of a blend shows the pose from which it starts.
 * <p>
 * Molang time: each clip point has its own {@code query.anim_time}, the time of that point
 * ({@code MolangQueries}, 5.5.8 source). So the pose a blend starts from keeps its time through the
 * blend. A clip starts at its own time zero, including GeckoLib's offset for a first post key.
 * <p>
 * Stop with a blend (Task 53): GeckoLib's own stop (a handler that returns {@code STOP}) runs at
 * the controller's speed and blends from the clip's end pose, not from the pose on screen, so it is
 * not used. {@code reset()} alone snaps the bones to rest. {@link #blendToRest} plays an empty clip
 * ({@link #REST_BLEND}) instead. GeckoLib keeps the pose of the clip that played as the point to
 * blend from, and during the blend it moves every bone of that point that the empty clip does not
 * animate (all of them) from its pose to rest ({@code createBoneSnapshots}). When the blend ends,
 * {@code reset()} ends the animation, so no bone moves after it.
 * <p>
 * End of an ease-in: GeckoLib keeps the pose from which a clip blends through the first cycle of
 * that clip. A clip that plays once would show it again for a frame after its end: an idle after a
 * walk ended with a twitch into the walk. So the controller drops that pose when the ease-in is
 * over.
 * <p>
 * Soft ease-ins (F2.2): GeckoLib blends into a clip with the easing of the key that it goes to. A controller that is
 * made with an easing gives its ease-in a copy of the new clip whose keys have it. The clip itself keeps its keys:
 * with an easing in them GeckoLib makes an object for each axis of each bone on every frame.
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
        /** The same bones as the last frame showed them: an action that cuts into a walk (an attack, a flinch). */
        PREVIOUS_SHARED_BONES
    }

    /** Whether an ease-in starts and ends softly; else it is even. */
    private final boolean isSoft;

    /**
     * Set when a hand-over or a clip that replaces a clip starts, until GeckoLib loaded the new
     * clip; {@code null} otherwise.
     */
    private @Nullable HandOver handOverBones;
    /**
     * With {@link #handOverBones}: a frame of the other controller, which can show more bones of the
     * new clip ({@link #joinBones}); {@code null} for none.
     */
    private @Nullable ControllerState otherFrame;
    /**
     * The state of the last frame, for a clip that cuts a blend (class comment); {@code null} when
     * nothing played.
     */
    private @Nullable ControllerState shownFrame;
    /** The state of the frame before {@link #shownFrame}. */
    private @Nullable ControllerState frameBefore;
    /** The new clip's first frame with rest keys, shown in its ease-in; {@code null} otherwise. */
    private @Nullable AnimationPoint easeInPoint;
    /** The first sample of a clip with a post key at zero, also used at a loop wrap. */
    private @Nullable AnimationPoint firstPoint;
    /** GeckoLib's own point while showing a substitute, given back before each frame step. */
    private @Nullable AnimationPoint clipPoint;
    /** The age of the state that the clip shows, in seconds, or {@link #NOT_HELD}. */
    private double stateSeconds = NOT_HELD;
    /** Set by {@link #takeUpState} for the next frame. */
    private boolean takesUpState;

    /**
     * Same as {@link AnimationController#AnimationController(String, int, AnimationStateHandler)}.
     */
    public RestartableAnimationController(String name, int transitionTicks, AnimationStateHandler<T> handler) {
        this(name, transitionTicks, handler, false);
    }

    /**
     * Makes a controller as {@link #RestartableAnimationController(String, int, AnimationStateHandler)} does.
     *
     * @param isSoft whether an ease-in starts and ends softly, so that a leg that goes into the walk has no corner in
     *     its speed; else it is even
     */
    RestartableAnimationController(String name, int transitionTicks, AnimationStateHandler<T> handler,
            boolean isSoft) {
        super(name, transitionTicks, handler);
        this.isSoft = isSoft;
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
     * A new animation that replaces a clip playing here blends from the whole pose that shows, with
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
        this.otherFrame = null;
        this.easeInPoint = null;
        // A cut on the first frame of a loop can make the raw time-zero point the next blend's
        // source.
        if (this.transitionFromPoint != null && this.transitionFromPoint == this.clipPoint
                && this.firstPoint != null) {
            this.transitionFromPoint = this.firstPoint;
        }
        this.firstPoint = null;
        this.clipPoint = null;
        if (isBlend(this.shownFrame) && (previous != REST_BLEND || blendsFromFadingPose())) {
            this.transitionFromPoint = poseOf(this.shownFrame);
        }
        // A clip that moves no bone shows nothing. The mod asks for none: an empty clip counts as
        // missing (DinoAnimationAvailability).
        if (this.transitionFromPoint != null && this.shownFrame != null) {
            // GeckoLib blends from the clip that played here. The empty clip of a blend to rest
            // needs no rest keys: GeckoLib fades every bone it lacks.
            if (animation != REST_BLEND) {
                this.handOverBones = HandOver.WHOLE_POSE;
                this.otherFrame = giver == null ? null : giver.frameToJoin(bones);
            }
            return;
        }
        AnimationPoint pose = giver == null ? null : giver.handOverPose(bones);
        if (pose == null) {
            this.transitionFromPoint = REST;
            this.handOverBones = this.isSoft ? HandOver.WHOLE_POSE : null;
            return;
        }
        // Copied in checkControllerState, once GeckoLib loaded the new clip, before the giver moves on.
        this.transitionFromPoint = pose;
        this.handOverBones = bones;
    }

    /** GeckoLib's {@code reset}: nothing shows after it that a clip could cut. */
    @Override
    public void reset() {
        super.reset();
        this.shownFrame = null;
        this.frameBefore = null;
    }

    /** Whether nothing plays here, or only the rest of an old pose blends out. */
    boolean isAtRest() {
        return this.currentRawAnimation == null || this.currentRawAnimation == REST_BLEND;
    }

    /**
     * How much of the clip that plays showed on the last frame, 0 to 1: less than 1 only in its
     * ease-in.
     */
    double easedInShare() {
        if (!isBlend(this.shownFrame) || this.currentRawAnimation == REST_BLEND) {
            return 1D;
        }
        double part = partOf(this.shownFrame);
        return this.isSoft ? (1D - Math.cos(Math.PI * part)) / 2D : part;
    }

    /**
     * Whether a clip that starts while {@link #blendToRest} still blends takes over what shows of the old pose. A
     * controller that begins such a clip inside its blend, at the share that shows, returns {@code false}.
     */
    protected boolean blendsFromFadingPose() {
        return true;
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
     * A clip that starts during the blend goes on from what still shows of the old pose ({@link
     * #blendsFromFadingPose}), and a stop in the ease-in of a clip from the pose that shows (class
     * comment).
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

    /** GeckoLib's step to the state of a frame, which it keeps for the next one. */
    @Override
    public @Nullable ControllerState extractControllerState(T animatable, GeoRenderState renderState,
            AnimatableManager<T> manager, Actor<T> actor, GeoModel<T> model) {
        ControllerState before = this.shownFrame;
        this.shownFrame =
                super.extractControllerState(animatable, renderState, manager, actor, model);
        this.frameBefore = before;
        return this.shownFrame;
    }

    /** Whether a frame shows a pose between two: an ease-in or a blend to rest. */
    private static boolean isBlend(@Nullable ControllerState frame) {
        return frame != null && frame.transitionTime() >= 0D && frame.prevAnimationPoint() != null;
    }

    /** The part of its blend that is over on a frame, 0 to 1, as GeckoLib counts it. */
    private static double partOf(ControllerState blend) {
        double ticks = blend.transitionTime() * AnimationChoice.TICKS_PER_SECOND;
        return Math.min(1D, ticks / blend.transitionTicks());
    }

    /**
     * The pose that a blend shows on a frame. Its first frame shows the pose from which it starts,
     * so the plain stop of a walk makes no new pose.
     */
    private static AnimationPoint poseOf(ControllerState blend) {
        return partOf(blend) == 0D ? blend.prevAnimationPoint() : new ShownPose(blend).point();
    }

    /** The state of a frame at another point: its clip plays there with no blend. */
    private static ControllerState stateAt(AnimationPoint point, ControllerState frame) {
        // A transition time below 0 is no blend.
        return new ControllerState(point, null, -1D, 0, frame.additive(), frame.easingOverride(),
                frame.renderState(), frame.queryValues());
    }

    /** GeckoLib's own value of one axis of the clip of a state that has no blend. */
    private static double valueAt(ControllerState state, int bone,
            AnimationPoint.Transform transform, AnimationPoint.Axis axis) {
        return AnimationProcessor.findAnimationPointValue(null, state, state.animationPoint(), null,
                bone, transform, axis, state.easingOverride());
    }

    /**
     * GeckoLib's frame step (class comment). GeckoLib gets its own point back before each step, so it
     * can reuse its key indices: only the displayed point changes, and the timeline and the keyframe
     * events keep their times. After the step come the points of a new blend ({@link
     * #copyHandOverPoints}) and the displayed point ({@link #showStartPose}). A frame that takes up a
     * state goes to its time ({@link #showPresentPose}); a clip that starts there needs the guard of
     * its first sample too.
     */
    @Override
    protected boolean checkControllerState(T animatable, GeoRenderState renderState, AnimatableManager<T> manager,
            GeoModel<T> model) {
        if (this.animationPoint != null && this.clipPoint != null) {
            this.animationPoint = this.clipPoint;
        }
        AnimationTimeline lastTimeline = this.timeline;
        boolean animating = super.checkControllerState(animatable, renderState, manager, model);
        this.clipPoint = null;
        if (this.animationPoint != null && this.timeline != lastTimeline) {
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
        this.otherFrame = null;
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
        this.timelineTime = clip.startTime() + (this.stateSeconds == NOT_HELD ? 0D : presentTime(clip));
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
        AnimationPoint pose = this.otherFrame == null
                ? this.transitionFromPoint
                : joinBones(this.transitionFromPoint, this.otherFrame, clip);
        this.otherFrame = null;
        Animation from = this.handOverBones == HandOver.WHOLE_POSE
                ? pose.animation()
                : sharedBones(pose.animation(), clip);
        this.transitionFromPoint = AnimationPoint.createFor(from, pose.easingOverride(), pose.loopType(),
                pose.animTime());
        double start = this.firstPoint == null ? 0D : this.firstPoint.animTime();
        Animation easeIn = this.isSoft ? withSoftKeys(withRestKeys(clip)) : withRestKeys(clip);
        this.easeInPoint = AnimationPoint.createFor(easeIn,
                this.animationPoint.easingOverride(), this.animationPoint.loopType(), start);
        this.handOverBones = null;
    }

    /**
     * Returns the pose that this controller shows, with the bones of the new clip that only the
     * other controller shows. The new clip is written over them, so they would jump to rest.
     *
     * @param pose the pose of this controller
     * @param otherFrame a frame of the other controller
     * @return {@code pose} itself when there is no such bone
     */
    private AnimationPoint joinBones(AnimationPoint pose, ControllerState otherFrame, Animation clip) {
        ShownPose other = new ShownPose(otherFrame);
        List<BoneAnimation> joined = new ArrayList<>();
        for (BoneAnimation bone : clip.boneAnimations()) {
            String name = bone.boneName();
            if (boneIndex(pose, name) < 0 && other.has(name)) {
                joined.add(other.bone(name));
            }
        }
        if (joined.isEmpty()) {
            return pose;
        }
        // Two poses have no time in common, so all bones become numbers.
        joined.addAll(List.of(new ShownPose(this.shownFrame).bones()));
        return ShownPose.pointOf(joined.toArray(BoneAnimation[]::new));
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
        if (!isEasingIn()) {
            // Else a clip that plays once shows it again at its end (class comment).
            this.transitionFromPoint = null;
        }
        if (this.firstPoint != null && this.animationPoint.animTime() < FIRST_POST_TIME) {
            this.clipPoint = this.animationPoint;
            this.animationPoint = this.firstPoint;
        }
    }

    /**
     * The pose this controller hands over: in a blend the pose that shows (class comment), else its
     * clip point; {@code null} when it animates no bone.
     * <p>
     * An action that cuts in takes the pose of the last frame, as numbers. The movement controller has
     * already moved on when the action starts, and a fast run can turn a foot by more than 25 degrees in
     * that step. The clip of a walk would go on with the step of the animal through the blend.
     */
    private @Nullable AnimationPoint handOverPose(HandOver bones) {
        if (bones == HandOver.PREVIOUS_SHARED_BONES) {
            return this.frameBefore == null ? null : new ShownPose(this.frameBefore).point();
        }
        // First, because a blend to rest can end in this frame.
        ControllerState blend = lastDrawnBlend(bones);
        if (blend != null) {
            return poseOf(blend);
        }
        return isAnimatingBones() ? this.animationPoint : null;
    }

    /**
     * Returns the frame of this controller whose bones join the pose of the other one there ({@link
     * #joinBones}), or {@code null} when it shows none.
     */
    private @Nullable ControllerState frameToJoin(HandOver bones) {
        if (bones == HandOver.WHOLE_POSE) {
            return null;
        }
        if (bones == HandOver.PREVIOUS_SHARED_BONES) {
            return this.frameBefore;
        }
        ControllerState blend = lastDrawnBlend(bones);
        return blend == null ? this.shownFrame : blend;
    }

    /**
     * Returns the blend that the player saw last here, or {@code null} for none. The main
     * controller takes shared bones after the movement controller has moved on in the same frame,
     * and gives its whole pose before its own step.
     */
    private @Nullable ControllerState lastDrawnBlend(HandOver bones) {
        if (bones != HandOver.WHOLE_POSE && isBlend(this.frameBefore)) {
            return this.frameBefore;
        }
        return isBlend(this.shownFrame) ? this.shownFrame : null;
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
        // The bones that are kept read these variables or fewer.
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

    /** A copy of {@code clip}, which has a key on every axis, with the soft easing in the first key of each. */
    private static Animation withSoftKeys(Animation clip) {
        BoneAnimation[] bones = Arrays.stream(clip.boneAnimations())
                .map(bone -> new BoneAnimation(bone.boneName(), withSoftKeys(bone.rotationKeyFrames()),
                        withSoftKeys(bone.positionKeyFrames()), withSoftKeys(bone.scaleKeyFrames())))
                .toArray(BoneAnimation[]::new);
        return new Animation(clip.name(), clip.length(), clip.loopType(), bones, clip.usedVariables(),
                clip.keyframeMarkers());
    }

    private static KeyframeStack withSoftKeys(KeyframeStack stack) {
        return new KeyframeStack(softKey(stack.xKeyframes()), softKey(stack.yKeyframes()),
                softKey(stack.zKeyframes()));
    }

    /** The first key alone: an ease-in goes to the start of the clip. */
    private static Keyframe[] softKey(Keyframe[] keys) {
        Keyframe first = keys[0];
        return new Keyframe[] {new Keyframe(first.startTime(), first.length(), first.startValue(), first.endValue(),
                EasingType.EASE_IN_OUT_SINE)};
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

    private static int boneIndex(AnimationPoint point, String name) {
        BoneAnimation[] bones = point.animation().boneAnimations();
        for (int i = 0; i < bones.length; i++) {
            if (bones[i].boneName().equals(name)) {
                return i;
            }
        }
        return -1;
    }

    /**
     * What one frame of a controller shows, as plain numbers: one key per axis. The controller can
     * have moved on since.
     */
    private static final class ShownPose {
        private final ControllerState frame;
        /** The frame at its clip, with no blend. */
        private final ControllerState clip;
        /** The frame at the pose from which it blends; {@code null} when it shows no blend. */
        private final @Nullable ControllerState old;

        ShownPose(ControllerState frame) {
            this.frame = frame;
            this.clip = stateAt(copyOf(frame.animationPoint()), frame);
            this.old = isBlend(frame) ? stateAt(copyOf(frame.prevAnimationPoint()), frame) : null;
        }

        /**
         * The same point with key indices of its own: GeckoLib moves those of its point on in
         * place.
         */
        private static AnimationPoint copyOf(AnimationPoint point) {
            return AnimationPoint.createFor(point.animation(), point.easingOverride(),
                    point.loopType(), point.animTime());
        }

        AnimationPoint point() {
            return pointOf(bones());
        }

        static AnimationPoint pointOf(BoneAnimation[] bones) {
            // Numbers read no variable. Animation.create would make a set for each key to find that
            // out.
            Animation pose = new Animation("shown_pose", 0D, LoopType.LOOP, bones, Set.of(),
                    Animation.KeyframeMarkers.EMPTY);
            return AnimationPoint.createFor(pose, null, LoopType.LOOP, 0D);
        }

        /** Every bone that the frame moves: those of the clip and those of the old pose. */
        BoneAnimation[] bones() {
            Set<String> names = new LinkedHashSet<>();
            addNames(names, this.clip);
            if (this.old != null) {
                addNames(names, this.old);
            }
            return names.stream().map(this::bone).toArray(BoneAnimation[]::new);
        }

        private static void addNames(Set<String> names, ControllerState state) {
            for (BoneAnimation bone : state.animationPoint().animation().boneAnimations()) {
                names.add(bone.boneName());
            }
        }

        boolean has(String name) {
            return boneIndex(this.clip.animationPoint(), name) >= 0
                    || this.old != null && boneIndex(this.old.animationPoint(), name) >= 0;
        }

        BoneAnimation bone(String name) {
            int bone = boneIndex(this.clip.animationPoint(), name);
            int oldBone = this.old == null ? -1 : boneIndex(this.old.animationPoint(), name);
            return new BoneAnimation(name,
                    keys(bone, oldBone, AnimationPoint.Transform.ROTATION),
                    keys(bone, oldBone, AnimationPoint.Transform.TRANSLATION),
                    keys(bone, oldBone, AnimationPoint.Transform.SCALE));
        }

        private KeyframeStack keys(int bone, int oldBone, AnimationPoint.Transform transform) {
            return new KeyframeStack(
                    key(bone, oldBone, transform, AnimationPoint.Axis.X),
                    key(bone, oldBone, transform, AnimationPoint.Axis.Y),
                    key(bone, oldBone, transform, AnimationPoint.Axis.Z));
        }

        private Keyframe[] key(int bone, int oldBone, AnimationPoint.Transform transform,
                AnimationPoint.Axis axis) {
            Constant number = new Constant(this.old == null
                    ? valueAt(this.clip, bone, transform, axis)
                    : blendedValue(bone, oldBone, transform, axis));
            return new Keyframe[] {new Keyframe(0D, 0D, number, number, EasingType.LINEAR)};
        }

        /**
         * One axis of a bone as GeckoLib blends it ({@code findTransitionPointValue} and {@code
         * findResetPointValue}, 5.5.8 source): into the start value of the clip's key with the
         * easing of that key, or evenly to rest for a bone that only the old pose has.
         *
         * @param bone    the index of the bone in the clip, or -1 for one that goes to rest
         * @param oldBone the index of the bone in the old pose, or -1 for one that comes from rest
         */
        private double blendedValue(int bone, int oldBone, AnimationPoint.Transform transform,
                AnimationPoint.Axis axis) {
            double part = partOf(this.frame);
            double from = oldBone < 0
                    ? transform.defaultValue
                    : valueAt(this.old, oldBone, transform, axis);
            if (transform == AnimationPoint.Transform.ROTATION) {
                from = Math.toRadians(Mth.wrapDegrees(Math.toDegrees(from)));
            }
            if (bone < 0) {
                return Mth.lerp(part, from, transform.defaultValue);
            }
            Keyframe key = this.clip.animationPoint().getCurrentKeyframe(bone, transform, axis);
            if (key == null) {
                return transform.defaultValue;
            }
            double to = key.startValue().get(this.clip);
            return new EasingState(key.easingType(), key.easingArgs(), part, from, to)
                    .interpolate(this.clip);
        }
    }
}
