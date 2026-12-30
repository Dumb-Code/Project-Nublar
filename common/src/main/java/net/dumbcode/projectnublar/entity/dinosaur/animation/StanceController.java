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
import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.cache.model.GeoBone;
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
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Keeps the feet of a standing animal where its walk put them, so that no foot slides when it stops
 * or starts. {@link Stance} says when.
 *
 * <p>When a walk ends, the movement controller blends the legs to rest, side by side. The feet are
 * on the ground then, and the blend would pull them over it. This controller adds what is missing
 * to the motion that the animal shall have: a foot on the ground stays there, and one in the air is
 * put down softly below its place ({@link WalkLegs.Step}). The body settles into its default pose
 * in the same time, and the uppermost bone of each leg makes up for that. At the next walk the pose
 * blends out as the walk blends in, and the walk goes on from the same step.
 *
 * <p>After the time that its species gives, a standing animal takes its legs back to their default
 * pose in the order of its walk; each leg starts before the last one is down. All bones of a leg
 * move together from the first frame of the step to the last one, and their speed has no corner.
 * The foot follows a little later, so it rolls off the ground and onto it. The bend that lifts it
 * is a point of a clip that the species has ({@link WalkLegs.Lift}).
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

    /** The time in which a foot is put down and the body settles after a walk. A guess. */
    private static final double SETTLE_SECONDS = 0.45;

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

    private WalkLegs legs;
    private MixedGait gait;
    private Stance.Stop stop;

    /** The point of the step in which a start begins. */
    private double startPoint;

    /** What this controller showed when the stance began, by bone: x, y and z of a transform. */
    private Map<String, Map<AnimationPoint.Transform, double[]>> left = Map.of();

    /** The time from the stop until the legs begin to go back, in seconds; infinite for never. */
    private double settleSeconds;

    /** The time from the stop until all legs are back in their default pose, in seconds. */
    private double returnEnd;

    /** The length of the blend of the clip that plays, in seconds. */
    private double blendSeconds;

    /** The length of the blend in which the walk fades from the start of the stance on. */
    private double walkFadeSeconds;

    /**
     * How long the animal stands, or its start lasts. It does not go on while the pose blends out.
     */
    private double stoodSeconds;

    /** The part of the blend out that is over, or 0 while the stance plays. */
    private double fadedPart;

    /** Same as the constructor of {@link RestartableAnimationController}. */
    StanceController(String name, int transitionTicks, AnimationStateHandler<T> handler) {
        super(name, transitionTicks, handler);
        additiveAnimations();
    }

    /**
     * Keeps the feet where the last step put them, and takes the legs back to their default pose
     * later. The state handler calls it on every frame on which the animal stands, and {@link
     * #blendToRest} on every other one.
     *
     * @param gait the mix of the walk and the run
     * @param legs the legs of the species
     * @param stop the step in which the walk ended; it counts when a stance starts
     * @param settleSeconds the time from the start of the stance until the legs begin to go back;
     *     infinite for legs that stay
     */
    PlayState hold(MixedGait gait, WalkLegs legs, Stance.Stop stop, double settleSeconds) {
        if (getCurrentRawAnimation() != STANCE) {
            this.left = shownNow();
            this.gait = gait;
            this.legs = legs;
            this.stop = stop;
            this.settleSeconds = settleSeconds;
            // The clip of the stance, which comes next, tells it.
            this.returnEnd = Double.POSITIVE_INFINITY;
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
     * @param point the point of the step in which the walk starts
     */
    PlayState liftForStart(WalkLegs legs, double point) {
        if (getCurrentRawAnimation() != START) {
            if (getCurrentRawAnimation() != null) {
                // The rest of a stance still blends out.
                return PlayState.STOP;
            }
            this.legs = legs;
            this.startPoint = point;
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
     * The movement controller has ended its blend at once, as in the first frame back in view
     * ({@link RestartableAnimationController#BACK_IN_VIEW}): nothing of the walk shows any more.
     */
    void endWalkFade() {
        this.walkFadeSeconds = Double.MIN_VALUE;
    }

    /** Returns whether all legs of a standing animal are back in their default pose. */
    boolean areLegsBack() {
        return getCurrentRawAnimation() == STANCE && poseSeconds() >= this.returnEnd;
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
                            valuesNow(bone.positionKeyFrames(), share),
                            AnimationPoint.Transform.SCALE,
                            sizesNow(bone.scaleKeyFrames(), share)));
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

    /** How far the size of a bone is from 1. A bone that keeps its size has no keys. */
    private static double[] sizesNow(KeyframeStack keys, double share) {
        double[] sizes = valuesNow(keys, share);
        if (keys.xKeyframes().length > 0) {
            for (int axis = 0; axis < sizes.length; axis++) {
                sizes[axis] -= share;
            }
        }
        return sizes;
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
                            : stanceClip(
                                    clips,
                                    model.getBakedModel(model.getModelResource(renderState)),
                                    renderState);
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
            Function<String, @Nullable Animation> clips,
            BakedGeoModel model,
            GeoRenderState renderState) {
        double point = this.stop.point();
        double share = this.stop.share();
        Pose walks = GaitPose.of(this.gait, point, share);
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
        double walkSeconds = this.gait.clip().length();
        double start = this.settleSeconds;
        for (Map.Entry<WalkLegs.Leg, WalkLegs.Step> entry : this.legs.steps().entrySet()) {
            WalkLegs.Step step = entry.getValue();
            // The leg has a phase of its own: it is ahead of the common point by this.
            double ahead = share * this.gait.legShift(entry.getKey());
            Pose onBody = GaitPose.of(this.gait, step.standingPhase(point + ahead) - ahead, share);
            Pose stands = HipPose.of(onBody, entry.getKey(), model);
            Pose lifted = liftedLeg(clips, step.lift(), renderState);
            double seconds = this.legs.returnStepSeconds(step, walkSeconds);
            addLeg(bones, entry.getKey(), walks, stands, lifted, new StepTime(start, seconds, 0));
            this.returnEnd = start + seconds;
            start += this.legs.nextReturnStep(seconds);
        }
        return Animation.create(
                "stance",
                ENDLESS,
                LoopType.HOLD_ON_LAST_FRAME,
                bones.toArray(BoneAnimation[]::new),
                Animation.KeyframeMarkers.EMPTY);
    }

    /**
     * Adds the bones of one leg to the clip of the stance.
     *
     * @param walks the pose of the walk that stopped
     * @param stands the pose in which the foot of this leg is put down
     * @param lifted the pose that lifts it
     * @param step when the leg goes to its default pose
     */
    private void addLeg(
            List<BoneAnimation> bones,
            WalkLegs.Leg leg,
            Pose walks,
            Pose stands,
            Pose lifted,
            StepTime step) {
        StepTime ofFoot = new StepTime(step.start(), step.seconds(), FOOT_FOLLOWS);
        Set<String> names = new LinkedHashSet<>(stands.bones());
        names.addAll(lifted.bones());
        names.removeIf(name -> WalkLegs.Leg.ofBone(name) != leg);
        for (String name : names) {
            StepTime time = WalkLegs.Leg.isFoot(name) ? ofFoot : step;
            bones.add(
                    boneClip(
                            name,
                            (transform, axis) ->
                                    new Way(
                                            walks.value(name, transform, axis),
                                            stands.value(name, transform, axis),
                                            lifted.value(name, transform, axis),
                                            left(name, transform, axis),
                                            time)));
        }
    }

    /** Returns the clip of a start: the bend of each leg that the walk has in the air then. */
    private Animation startClip(
            Function<String, @Nullable Animation> clips, GeoRenderState renderState) {
        List<BoneAnimation> bones = new ArrayList<>();
        for (Map.Entry<WalkLegs.Leg, WalkLegs.Step> entry : this.legs.steps().entrySet()) {
            WalkLegs.Step step = entry.getValue();
            if (step.isOnGround(this.startPoint)) {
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
        return ClipPose.of(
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
                keys(track, AnimationPoint.Transform.SCALE));
    }

    private KeyframeStack keys(Track track, AnimationPoint.Transform transform) {
        Way x = track.way(transform, AnimationPoint.Axis.X);
        Way y = track.way(transform, AnimationPoint.Axis.Y);
        Way z = track.way(transform, AnimationPoint.Axis.Z);
        if (x.isStill() && y.isStill() && z.isStill()) {
            return KeyframeStack.EMPTY;
        }
        // GeckoLib multiplies the sizes of two controllers. They are so near 1 that what each adds
        // to it adds up.
        float rest = transform.defaultValue;
        return new KeyframeStack(
                key(() -> rest + valueNow(x)),
                key(() -> rest + valueNow(y)),
                key(() -> rest + valueNow(z)));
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
        double walks = this.stop.shown() * way.walks;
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

    /** How far a pose has each bone from the model's own pose. */
    private interface Pose {
        /** Returns the names of the bones that it moves. */
        Set<String> bones();

        /**
         * Returns the turn or the way of a bone on one axis, or how much its size is more than 1; 0
         * for a bone that it does not move.
         */
        double value(String bone, AnimationPoint.Transform transform, AnimationPoint.Axis axis);
    }

    /**
     * One step of the mix of the walk and the run.
     *
     * @param values the nine values of each bone, by its name
     */
    private record GaitPose(Map<String, float[]> values) implements Pose {
        private static final int AXES = AnimationPoint.Axis.values().length;

        static GaitPose of(MixedGait gait, double point, double share) {
            Map<String, float[]> values = new LinkedHashMap<>();
            gait.poseAt(
                    point,
                    share,
                    (bone, transform, x, y, z) -> {
                        float[] ofBone = values.computeIfAbsent(bone, _ -> new float[3 * AXES]);
                        int first = transform.index * AXES;
                        ofBone[first] = x - transform.defaultValue;
                        ofBone[first + 1] = y - transform.defaultValue;
                        ofBone[first + 2] = z - transform.defaultValue;
                    });
            return new GaitPose(values);
        }

        @Override
        public Set<String> bones() {
            return this.values.keySet();
        }

        @Override
        public double value(
                String bone, AnimationPoint.Transform transform, AnimationPoint.Axis axis) {
            float[] ofBone = this.values.get(bone);
            return ofBone == null ? 0 : ofBone[transform.index * AXES + axis.index];
        }
    }

    /**
     * The pose of a leg on a body in the model's own pose. The uppermost bone of the leg takes the
     * way and the turn of the body bones that carried it, so the rest of the leg is where it was.
     *
     * @param leg the pose of the leg and of the body that carries it
     * @param hip the name of the uppermost bone
     * @param turn its turn, in radians
     * @param place its way, in pixels
     */
    private record HipPose(Pose leg, String hip, Vector3f turn, Vector3f place) implements Pose {
        /**
         * @param leg the pose of the leg and of the body
         * @return {@code leg} itself when the model has no body bone that carries the leg
         */
        static Pose of(Pose leg, WalkLegs.Leg which, BakedGeoModel model) {
            for (String name : leg.bones()) {
                if (WalkLegs.Leg.ofBone(name) != which) {
                    continue;
                }
                GeoBone bone = model.getBone(name).orElse(null);
                GeoBone carrier = bone == null ? null : bone.parent();
                if (carrier != null && WalkLegs.Leg.ofBone(carrier.name()) != which) {
                    return of(leg, bone);
                }
            }
            return leg;
        }

        private static HipPose of(Pose leg, GeoBone hip) {
            Matrix4f atRest = new Matrix4f();
            Matrix4f carried = new Matrix4f();
            for (GeoBone body = hip.parent(); body != null; body = body.parent()) {
                atRest.mulLocal(
                        new Matrix4f()
                                .translation(body.pivotX(), body.pivotY(), body.pivotZ())
                                .rotateZYX(body.baseRotZ(), body.baseRotY(), body.baseRotX())
                                .translate(-body.pivotX(), -body.pivotY(), -body.pivotZ()));
                carried.mulLocal(
                        atPivot(body, leg)
                                .translate(-body.pivotX(), -body.pivotY(), -body.pivotZ()));
            }
            Matrix4f onBody = atRest.invert().mul(carried).mul(atPivot(hip, leg));
            Vector3f turn =
                    onBody.getEulerAnglesZYX(new Vector3f())
                            .sub(hip.baseRotX(), hip.baseRotY(), hip.baseRotZ());
            Vector3f place =
                    onBody.getTranslation(new Vector3f())
                            .sub(hip.pivotX(), hip.pivotY(), hip.pivotZ());
            // GeckoLib counts the way of a bone to the other side.
            place.x = -place.x;
            return new HipPose(leg, hip.name(), turn, place);
        }

        /** Returns where a pose has the pivot of a bone, and how it turns the bone there. */
        private static Matrix4f atPivot(GeoBone bone, Pose pose) {
            Vector3f way = values(pose, bone, AnimationPoint.Transform.TRANSLATION);
            Vector3f turn = values(pose, bone, AnimationPoint.Transform.ROTATION);
            return new Matrix4f()
                    .translation(
                            bone.pivotX() - way.x, bone.pivotY() + way.y, bone.pivotZ() + way.z)
                    .rotateZYX(
                            bone.baseRotZ() + turn.z,
                            bone.baseRotY() + turn.y,
                            bone.baseRotX() + turn.x);
        }

        private static Vector3f values(
                Pose pose, GeoBone bone, AnimationPoint.Transform transform) {
            return new Vector3f(
                    (float) pose.value(bone.name(), transform, AnimationPoint.Axis.X),
                    (float) pose.value(bone.name(), transform, AnimationPoint.Axis.Y),
                    (float) pose.value(bone.name(), transform, AnimationPoint.Axis.Z));
        }

        @Override
        public Set<String> bones() {
            return this.leg.bones();
        }

        @Override
        public double value(
                String bone, AnimationPoint.Transform transform, AnimationPoint.Axis axis) {
            if (transform == AnimationPoint.Transform.SCALE || !bone.equals(this.hip)) {
                return this.leg.value(bone, transform, axis);
            }
            boolean isTurn = transform == AnimationPoint.Transform.ROTATION;
            return (isTurn ? this.turn : this.place).get(axis.index);
        }
    }

    /**
     * One point of a clip. The size of a bone does not count.
     *
     * @param share how much of it is taken, 0 to 1
     * @param isMirrored whether each bone has the pose of the one on the other side, mirrored
     * @param boneIndex the place of each bone in the clip, by the name of the bone that has the
     *     pose
     */
    private record ClipPose(
            ControllerState state, double share, boolean isMirrored, Map<String, Integer> boneIndex)
            implements Pose {
        /**
         * @param clip the clip, or {@code null} when the file of the animal has none: no bone is
         *     turned then
         */
        static ClipPose of(
                @Nullable Animation clip,
                double phase,
                double share,
                boolean isMirrored,
                GeoRenderState renderState) {
            if (clip == null) {
                return new ClipPose(null, 0, false, Map.of());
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
            return new ClipPose(state, share, isMirrored, boneIndex);
        }

        @Override
        public Set<String> bones() {
            return this.boneIndex.keySet();
        }

        @Override
        public double value(
                String bone, AnimationPoint.Transform transform, AnimationPoint.Axis axis) {
            Integer index = this.boneIndex.get(bone);
            if (index == null || transform == AnimationPoint.Transform.SCALE) {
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
