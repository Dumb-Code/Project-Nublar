package net.dumbcode.projectnublar.entity.dinosaur.animation;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.animation.AnimationProcessor;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.EasingType;
import com.geckolib.animation.object.LoopType;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.state.AnimationPoint;
import com.geckolib.animation.state.AnimationTimeline;
import com.geckolib.animation.state.ControllerState;
import com.geckolib.cache.animation.Animation;
import com.geckolib.cache.animation.BoneAnimation;
import com.geckolib.cache.animation.Keyframe;
import com.geckolib.cache.animation.KeyframeStack;
import com.geckolib.loading.math.MathValue;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import it.unimi.dsi.fastutil.objects.Reference2DoubleOpenHashMap;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.DoubleSupplier;
import java.util.function.Function;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/**
 * Keeps the feet of a standing animal where its walk put them, so that no foot slides when it stops
 * or starts. {@link Stance} says when.
 *
 * <p>When a walk ends, the movement controller blends the legs to rest, side by side. The feet are
 * on the ground then, and the blend would pull them over it. This controller adds what is missing
 * to the motion that the animal shall have: a foot on the ground stays there, and one in the air is
 * put down softly below its place ({@link WalkLegs.Step}). The body settles into its default pose
 * in the same time, and the uppermost bone of each leg makes up for that. At the next walk the pose
 * blends out as the walk blends in, and the walk goes on from the same phase.
 *
 * <p>An animal that stands on for some seconds ({@link #standsSeconds}) takes its legs back to
 * their default pose in the order of its walk; each leg starts before the last one is down. All
 * bones of a leg move together from the first frame of the step to the last one, and their speed
 * has no corner. The foot follows a little later, so it rolls off the ground and onto it. The bend
 * that lifts it is a point of a clip that the species has ({@link WalkLegs.Lift}).
 *
 * <p>A walk from the default pose has some legs in the air at once. The blend would pull their feet
 * over the ground to their place in the walk, so this controller adds a small bend of these legs
 * for the time of the blend ({@link #liftForStart}).
 *
 * <p>GeckoLib does not blend a pose of this controller in: the pose begins with what the controller
 * showed on the frame before ({@link #shownNow}). A blend out goes on from the share that shows.
 *
 * @param <T> the animatable type
 */
final class StanceController<T extends GeoAnimatable> extends RestartableAnimationController<T> {
    /** Longer than any animal stands: GeckoLib gives a clip that is one pose this length too. */
    private static final double ENDLESS = Double.MAX_VALUE;

    /** The shortest time that an animal stands as its walk left it. A guess. */
    static final double LEAST_STANDS_SECONDS = 3;

    /**
     * How much longer an animal of a herd stands at most, so that the herd does not step in step.
     */
    static final double STANDS_SPREAD_SECONDS = 2;

    /** Part of the spread between two animals that came into the world one after the other. */
    private static final double SPREAD_STEP = 0.618;

    /** The time in which a foot is put down and the body settles after a walk. A guess. */
    private static final double SETTLE_SECONDS = 0.45;

    /**
     * The time of a step, in swings of the leg in the walk clip, and the part of it that is over
     * when the next leg starts. A biped has one foot on the ground at all times. Guesses.
     */
    private static final double BIPED_STEP_SWINGS = 1.7;

    private static final double BIPED_NEXT_STEP = 0.82;
    private static final double QUADRUPED_STEP_SWINGS = 1.15;
    private static final double QUADRUPED_NEXT_STEP = 0.6;

    /** The shortest step: the swing of a small animal is too quick for a calm one. A guess. */
    private static final double LEAST_STEP_SECONDS = 0.85;

    /** The parts of a step before and after the way of the foot, and those of its lift. */
    private static final double WAY_MARGIN = 0.15;

    private static final double LIFT_RISE = 0.4;

    /** The part of a step by which the foot bone follows the leg. */
    private static final double FOOT_FOLLOWS = 0.03;

    /**
     * What GeckoLib is told to play: an empty clip, in whose place the pose comes. So nothing takes
     * this for a controller that plays the walk, and no step of the walk clip makes a sound. It
     * must differ from the empty clip of a blend to rest.
     */
    private static final RawAnimation STANCE = RawAnimation.begin().thenWait(2);

    /** The same for the start of a walk. */
    private static final RawAnimation START = RawAnimation.begin().thenWait(3);

    /** How long the legs are lifted in a start: as long as the walk blends in. */
    private static final double START_SECONDS = DinoAnimator.WALK_START_TICKS / 20.0;

    /** The part of that time in which the legs come up, and in which they go down. */
    private static final double START_RISE = 0.3;

    private String walk;
    private WalkLegs legs;
    private double phase = Double.NaN;
    private double walkShare = 1;

    /** What this controller showed when the stance began, by bone: x, y and z of a transform. */
    private Map<String, Map<AnimationPoint.Transform, double[]>> left = Map.of();

    /** How long this animal stands as its walk left it. */
    private final double standsSeconds;

    /** The time from the stop until all legs are in their default pose, in seconds. */
    private double returnEnd;

    /** The length of the blend of the clip that plays, in seconds. */
    private double blendSeconds;

    /** The length of the blend in which the walk faded when the stance began. */
    private double walkFadeSeconds;

    /**
     * How long the animal stands, or its start lasts. It does not go on while the pose blends out.
     */
    private double stoodSeconds;

    /** The part of the blend out that is over, or 0 while the stance plays. */
    private double fadedPart;

    /**
     * @param standsSeconds how long the animal stands as its walk left it ({@link #standsSeconds})
     */
    StanceController(
            String name,
            int transitionTicks,
            AnimationStateHandler<T> handler,
            double standsSeconds) {
        super(name, transitionTicks, handler);
        this.standsSeconds = standsSeconds;
        additiveAnimations();
    }

    /** Returns how long an animal stands as its walk left it, by its entity id. */
    static double standsSeconds(int entityId) {
        double share = entityId * SPREAD_STEP;
        return LEAST_STANDS_SECONDS + STANDS_SPREAD_SECONDS * (share - Math.floor(share));
    }

    /**
     * Keeps the stance of one phase of the walk, and takes the legs back to their default pose
     * later. The state handler calls it on every frame on which the animal stands, and {@link
     * #blendToRest} on every other one.
     *
     * @param walk the walk clip of the species
     * @param legs the legs of the species
     * @param phase the phase in which the walk ended; it counts when a stance starts
     * @param walkShare how much of the walk showed then, 0 to 1
     */
    PlayState hold(RawAnimation walk, WalkLegs legs, double phase, double walkShare) {
        if (getCurrentRawAnimation() != STANCE) {
            this.left = shownNow();
            this.walk = walk.getAnimationStages().getFirst().animationName();
            this.legs = legs;
            this.phase = phase;
            this.walkShare = walkShare;
            setAnimation(STANCE);
        } else {
            this.stoodSeconds = poseSeconds();
        }
        return PlayState.CONTINUE;
    }

    /**
     * Lifts the legs that a walk has in the air when it starts from the default pose. The state
     * handler calls it from the frame on which the walk starts until it returns {@code STOP}: the
     * lift is over, or another pose still blends out.
     *
     * @param legs the legs of the species
     */
    PlayState liftForStart(WalkLegs legs) {
        if (getCurrentRawAnimation() != START) {
            if (getCurrentRawAnimation() != null) {
                // The rest of a stance still blends out.
                return PlayState.STOP;
            }
            this.legs = legs;
            setAnimation(START);
            return PlayState.CONTINUE;
        }
        this.stoodSeconds = poseSeconds();
        if (this.stoodSeconds < START_SECONDS) {
            return PlayState.CONTINUE;
        }
        // Nothing of the bend is left to blend out.
        reset();
        return PlayState.STOP;
    }

    /**
     * Returns how far the legs are on their way back to the default pose: 0 while the animal stands
     * as its walk left it, 1 when all legs are back.
     */
    double returnedShare() {
        if (getCurrentRawAnimation() != STANCE || this.timeline == null) {
            return 0;
        }
        double share = (poseSeconds() - this.standsSeconds) / (this.returnEnd - this.standsSeconds);
        return Math.clamp(share, 0, 1);
    }

    @Override
    public PlayState blendToRest() {
        if (getCurrentRawAnimation() != null && !playsPose()) {
            this.fadedPart = blendedPart();
        }
        return super.blendToRest();
    }

    /** A pose that starts then begins with what shows, without a blend of GeckoLib. */
    @Override
    protected boolean blendsFromFadingPose() {
        return false;
    }

    /** The part of the blend out which is over, 0 to 1. */
    private double blendedPart() {
        return this.timeline == null ? 0 : Math.clamp(this.timelineTime / this.blendSeconds, 0, 1);
    }

    /** How long the pose plays: it starts at the end of the blend in the timeline. */
    private double poseSeconds() {
        return this.timeline == null ? 0 : Math.max(0, this.timelineTime - this.blendSeconds);
    }

    /** Whether a pose plays, and not the blend out of one. */
    private boolean playsPose() {
        return getCurrentRawAnimation() == STANCE || getCurrentRawAnimation() == START;
    }

    /** What this controller adds to each bone now, also in the middle of a blend out. */
    private Map<String, Map<AnimationPoint.Transform, double[]>> shownNow() {
        AnimationPoint shown = playsPose() ? this.animationPoint : this.transitionFromPoint;
        if (getCurrentRawAnimation() == null || shown == null) {
            return Map.of();
        }
        this.fadedPart = playsPose() ? 0 : blendedPart();
        double share = 1 - this.fadedPart;
        Map<String, Map<AnimationPoint.Transform, double[]>> bones = new HashMap<>();
        for (BoneAnimation bone : shown.animation().boneAnimations()) {
            bones.put(
                    bone.boneName(),
                    Map.of(
                            AnimationPoint.Transform.ROTATION,
                            valuesNow(bone.rotationKeyFrames(), share),
                            AnimationPoint.Transform.TRANSLATION,
                            valuesNow(bone.positionKeyFrames(), share)));
        }
        return bones;
    }

    private static double[] valuesNow(KeyframeStack keys, double share) {
        return new double[] {
            share * keyValue(keys.xKeyframes()),
            share * keyValue(keys.yKeyframes()),
            share * keyValue(keys.zKeyframes())
        };
    }

    /** The value of a key of this controller, which reads nothing from the frame. */
    private static double keyValue(Keyframe[] keys) {
        return keys.length == 0 ? 0 : keys[0].startValue().get(null);
    }

    private double left(String bone, AnimationPoint.Transform transform, AnimationPoint.Axis axis) {
        Map<AnimationPoint.Transform, double[]> values = this.left.get(bone);
        return values == null ? 0 : values.get(transform)[axis.index];
    }

    /** What is left of a pose after a part of a blend, as {@code EasingType.EASE_IN_OUT_SINE}. */
    private static double easedOut(double part) {
        return (1 + Math.cos(Math.PI * part)) / 2;
    }

    /** GeckoLib's start of a clip. It runs once per blend, and puts the pose in. */
    @Override
    protected void initializeNewAnimation(
            T animatable,
            GeoRenderState renderState,
            GeoModel<T> model,
            double previousSpeed,
            int previousTransitionTicks) {
        super.initializeNewAnimation(
                animatable, renderState, model, previousSpeed, previousTransitionTicks);
        if (this.timeline == null) {
            return;
        }
        this.blendSeconds = this.timeline.stages()[0].endTime();
        if (playsPose()) {
            Function<String, @Nullable Animation> clips =
                    name -> model.getBakedAnimation(animatable, name);
            Animation pose =
                    getCurrentRawAnimation() == START
                            ? startClip(clips, renderState)
                            : stanceClip(clips, renderState);
            this.timeline = timelineOf(pose, this.blendSeconds);
            this.walkFadeSeconds = this.blendSeconds;
            this.timelineTime = this.blendSeconds;
            this.stoodSeconds = 0;
        } else {
            this.timelineTime = 0;
        }
        this.fadedPart = 0;
        this.animationPoint =
                this.timeline.createAnimationPoint(this.timelineTime, null, this.easingOverride);
    }

    private static AnimationTimeline timelineOf(Animation pose, double blendSeconds) {
        LoopType loop = pose.loopType();
        return new AnimationTimeline(
                new AnimationTimeline.Stage[] {
                    new AnimationTimeline.Stage(0, blendSeconds, true, pose, loop),
                    new AnimationTimeline.Stage(blendSeconds, ENDLESS, false, pose, loop),
                    new AnimationTimeline.Stage(ENDLESS, ENDLESS, true, pose, loop)
                });
    }

    /**
     * Returns the clip of the stance: from the pose of the walk to the legs with each foot put
     * down, and later one step of each leg to its default pose, in which its bones are not turned
     * at all. It has no motion of its own: it goes from one point of a clip of the species to the
     * next.
     */
    private Animation stanceClip(
            Function<String, @Nullable Animation> clips, GeoRenderState renderState) {
        // A reload of the resources can take the clip away.
        Animation walkClip = clips.apply(this.walk);
        double walkSeconds = walkClip == null ? 0 : walkClip.length();
        Pose walks = Pose.of(walkClip, this.phase, 1, false, renderState);
        List<BoneAnimation> bones = new ArrayList<>();
        for (String name : this.legs.bodyBones()) {
            bones.add(
                    boneClip(
                            name,
                            (transform, axis) ->
                                    new Way(
                                            walks.value(name, transform, axis),
                                            0,
                                            0,
                                            left(name, transform, axis),
                                            null)));
        }
        boolean isBiped = this.legs.steps().size() == 2;
        double swings = isBiped ? BIPED_STEP_SWINGS : QUADRUPED_STEP_SWINGS;
        double nextStep = isBiped ? BIPED_NEXT_STEP : QUADRUPED_NEXT_STEP;
        double start = this.standsSeconds;
        for (Map.Entry<WalkLegs.Leg, WalkLegs.Step> entry : this.legs.steps().entrySet()) {
            WalkLegs.Leg leg = entry.getKey();
            WalkLegs.Step step = entry.getValue();
            Pose stands = Pose.of(walkClip, step.standingPhase(this.phase), 1, false, renderState);
            Pose lifted = liftedLeg(clips, step.lift(), renderState);
            double seconds = Math.max(LEAST_STEP_SECONDS, swings * step.inTheAir() * walkSeconds);
            StepTime ofLeg = new StepTime(start, seconds, 0);
            StepTime ofFoot = new StepTime(start, seconds, FOOT_FOLLOWS);
            Set<String> names = new LinkedHashSet<>(stands.bones());
            names.addAll(lifted.bones());
            names.removeIf(name -> WalkLegs.Leg.ofBone(name) != leg);
            for (String name : names) {
                String carrier = this.legs.hips().get(name);
                StepTime time = WalkLegs.Leg.isFoot(name) ? ofFoot : ofLeg;
                bones.add(
                        boneClip(
                                name,
                                (transform, axis) -> {
                                    double place = stands.value(name, transform, axis);
                                    if (carrier != null
                                            && transform == AnimationPoint.Transform.TRANSLATION) {
                                        place += walks.value(carrier, transform, axis);
                                    }
                                    return new Way(
                                            walks.value(name, transform, axis),
                                            place,
                                            lifted.value(name, transform, axis),
                                            left(name, transform, axis),
                                            time);
                                }));
            }
            this.returnEnd = start + seconds;
            start += nextStep * seconds;
        }
        return Animation.create(
                this.walk,
                ENDLESS,
                LoopType.HOLD_ON_LAST_FRAME,
                bones.toArray(BoneAnimation[]::new),
                Animation.KeyframeMarkers.EMPTY);
    }

    /** Returns the clip of a start: the bend of each leg that the walk has in the air then. */
    private Animation startClip(
            Function<String, @Nullable Animation> clips, GeoRenderState renderState) {
        List<BoneAnimation> bones = new ArrayList<>();
        for (Map.Entry<WalkLegs.Leg, WalkLegs.Step> entry : this.legs.steps().entrySet()) {
            WalkLegs.Step step = entry.getValue();
            if (step.isOnGround(this.legs.startPhase())) {
                continue;
            }
            Pose lifted = liftedLeg(clips, step.lift(), renderState);
            for (String name : lifted.bones()) {
                if (WalkLegs.Leg.ofBone(name) == entry.getKey()) {
                    bones.add(startOf(name, lifted));
                }
            }
        }
        return Animation.create(
                "start",
                ENDLESS,
                LoopType.HOLD_ON_LAST_FRAME,
                bones.toArray(BoneAnimation[]::new),
                Animation.KeyframeMarkers.EMPTY);
    }

    private BoneAnimation startOf(String name, Pose lifted) {
        return new BoneAnimation(
                name,
                startKeys(name, lifted, AnimationPoint.Transform.ROTATION),
                startKeys(name, lifted, AnimationPoint.Transform.TRANSLATION),
                KeyframeStack.EMPTY);
    }

    private KeyframeStack startKeys(String name, Pose lifted, AnimationPoint.Transform transform) {
        double share = this.legs.startLift();
        double x = share * lifted.value(name, transform, AnimationPoint.Axis.X);
        double y = share * lifted.value(name, transform, AnimationPoint.Axis.Y);
        double z = share * lifted.value(name, transform, AnimationPoint.Axis.Z);
        return new KeyframeStack(
                key(() -> bendInStart(x)), key(() -> bendInStart(y)), key(() -> bendInStart(z)));
    }

    /** Returns what of a bend shows now in a start. */
    private double bendInStart(double bend) {
        double part = this.stoodSeconds / START_SECONDS;
        double lift = smooth(part / START_RISE) * smooth((1 - part) / (1 - START_RISE));
        return bend * lift * fadeOut();
    }

    private static Pose liftedLeg(
            Function<String, @Nullable Animation> clips,
            WalkLegs.Lift lift,
            GeoRenderState renderState) {
        return Pose.of(
                clips.apply(lift.clip()),
                lift.phase(),
                lift.share(),
                lift.isMirrored(),
                renderState);
    }

    /**
     * When a bone makes its step.
     *
     * @param start the start of the step, in seconds from the stop
     * @param seconds its length
     * @param delay the part of the step by which this bone follows the others
     */
    private record StepTime(double start, double seconds, double delay) {
        private double part(double stoodSeconds) {
            double part = (stoodSeconds - this.start) / this.seconds;
            return Math.clamp((part - this.delay) / (1 - this.delay), 0, 1);
        }

        /** How much of the old place is left, 1 to 0. */
        double place(double stoodSeconds) {
            return 1 - smooth((part(stoodSeconds) - WAY_MARGIN) / (1 - 2 * WAY_MARGIN));
        }

        /** How much of the bend shows: from 0 to 1 and back to 0. */
        double lift(double stoodSeconds) {
            double part = part(stoodSeconds);
            return smooth(part / LIFT_RISE) * smooth((1 - part) / LIFT_RISE);
        }
    }

    /** From 0 to 1 with no speed and no change of speed at both ends. */
    private static double smooth(double part) {
        return Mth.smoothstep(Math.clamp(part, 0, 1));
    }

    /**
     * The way of one axis of a bone while the animal stands.
     *
     * @param walks its value in the walk that stopped
     * @param stands its value when the foot is put down
     * @param bend its value in the pose that lifts the foot
     * @param left what this controller added to it when the animal stopped
     * @param step when it goes to the default pose, or {@code null} for a bone that is in it as
     *     soon as the animal has settled
     */
    private record Way(
            double walks, double stands, double bend, double left, @Nullable StepTime step) {
        boolean isStill() {
            return this.walks == 0 && this.stands == 0 && this.bend == 0 && this.left == 0;
        }
    }

    /** The way of each axis of a bone. */
    @FunctionalInterface
    private interface Track {
        Way way(AnimationPoint.Transform transform, AnimationPoint.Axis axis);
    }

    private BoneAnimation boneClip(String name, Track track) {
        return new BoneAnimation(
                name,
                keys(track, AnimationPoint.Transform.ROTATION),
                keys(track, AnimationPoint.Transform.TRANSLATION),
                KeyframeStack.EMPTY);
    }

    private KeyframeStack keys(Track track, AnimationPoint.Transform transform) {
        Way x = track.way(transform, AnimationPoint.Axis.X);
        Way y = track.way(transform, AnimationPoint.Axis.Y);
        Way z = track.way(transform, AnimationPoint.Axis.Z);
        if (x.isStill() && y.isStill() && z.isStill()) {
            return KeyframeStack.EMPTY;
        }
        return new KeyframeStack(
                key(() -> valueNow(x)), key(() -> valueNow(y)), key(() -> valueNow(z)));
    }

    /** One key whose value is where the bone is now. */
    private static Keyframe[] key(DoubleSupplier now) {
        MathValue value = state -> now.getAsDouble();
        return new Keyframe[] {new Keyframe(0, 0, value, value, EasingType.LINEAR)};
    }

    /**
     * Returns what makes the right motion together with the movement controller. While that blends
     * the walk out evenly, this gives back what is missing of it, so only the soft way from the
     * walk to the stance shows. In the blend out the pose shall go as an eased blend.
     */
    private double valueNow(Way way) {
        double blended = Math.min(1, this.stoodSeconds / this.walkFadeSeconds);
        double settled = smooth(this.stoodSeconds / SETTLE_SECONDS);
        double walks = this.walkShare * way.walks;
        double value = walks * blended + (way.stands - walks) * settled + way.left * (1 - settled);
        if (way.step != null) {
            value =
                    value * way.step.place(this.stoodSeconds)
                            + way.bend * way.step.lift(this.stoodSeconds);
        }
        return value * fadeOut();
    }

    /** Makes GeckoLib's even blend out an eased one. */
    private double fadeOut() {
        boolean fades = this.fadedPart > 0 && this.fadedPart < 1;
        return fades ? easedOut(this.fadedPart) / (1 - this.fadedPart) : 1;
    }

    /**
     * One point of a clip.
     *
     * @param share how much of it is taken, 0 to 1
     * @param isMirrored whether each bone has the pose of the one on the other side, mirrored
     * @param boneIndex the place of each bone in the clip, by the name of the bone that has the
     *     pose
     */
    private record Pose(
            ControllerState state,
            double share,
            boolean isMirrored,
            Map<String, Integer> boneIndex) {
        /**
         * @param clip the clip, or {@code null} when the file of the animal has none: no bone is
         *     turned then
         */
        static Pose of(
                @Nullable Animation clip,
                double phase,
                double share,
                boolean isMirrored,
                GeoRenderState renderState) {
            if (clip == null) {
                return new Pose(null, 0, false, Map.of());
            }
            AnimationPoint point =
                    AnimationPoint.createFor(clip, null, LoopType.LOOP, phase * clip.length());
            // A transition time below 0 is no blend.
            ControllerState state =
                    new ControllerState(
                            point,
                            null,
                            -1,
                            0,
                            false,
                            null,
                            renderState,
                            new Reference2DoubleOpenHashMap<>());
            Map<String, Integer> boneIndex = new LinkedHashMap<>();
            for (int i = 0; i < clip.boneAnimations().length; i++) {
                String name = clip.boneAnimations()[i].boneName();
                boneIndex.put(isMirrored ? WalkLegs.Leg.otherSide(name) : name, i);
            }
            return new Pose(state, share, isMirrored, boneIndex);
        }

        Set<String> bones() {
            return this.boneIndex.keySet();
        }

        double value(String bone, AnimationPoint.Transform transform, AnimationPoint.Axis axis) {
            Integer index = this.boneIndex.get(bone);
            if (index == null) {
                return 0;
            }
            // The mirror stands between left and right, which is the x axis.
            boolean isTurned = transform == AnimationPoint.Transform.ROTATION;
            boolean isOpposite = this.isMirrored && isTurned != (axis == AnimationPoint.Axis.X);
            return (isOpposite ? -this.share : this.share)
                    * AnimationProcessor.findAnimationPointValue(
                            null,
                            this.state,
                            this.state.animationPoint(),
                            null,
                            index,
                            transform,
                            axis,
                            null);
        }
    }
}
