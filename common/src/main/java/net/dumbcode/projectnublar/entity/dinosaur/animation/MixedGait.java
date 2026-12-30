package net.dumbcode.projectnublar.entity.dinosaur.animation;

import com.geckolib.animation.AnimationProcessor;
import com.geckolib.animation.object.EasingType;
import com.geckolib.animation.object.LoopType;
import com.geckolib.animation.state.AnimationPoint;
import com.geckolib.animation.state.ControllerState;
import com.geckolib.cache.animation.Animation;
import com.geckolib.cache.animation.BoneAnimation;
import com.geckolib.cache.animation.Keyframe;
import com.geckolib.cache.animation.KeyframeStack;
import com.geckolib.loading.math.MathValue;
import com.geckolib.loading.math.value.Variable;
import it.unimi.dsi.fastutil.objects.Reference2DoubleMap;
import it.unimi.dsi.fastutil.objects.Reference2DoubleMaps;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.dumbcode.projectnublar.entity.dinosaur.GaitMix;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The walk clip and the run clip of an animal, mixed into one pose by the point of its step and the
 * share of its run clip ({@link GaitMix.Phase}). GeckoLib plays the mix as one made clip ({@link
 * #clip}), whose time means nothing: each key reads the pose of the frame.
 *
 * <p>The bones of the body and of each leg are at times of their own in both clips ({@link
 * GaitMix#walkSample}, {@link GaitMix#runSample}). GeckoLib samples each clip at each of these
 * times, and the two values of a bone are mixed: its turns as quaternions, normalised, the short
 * way, and its place and size in a straight line. A bone that a clip lacks is at rest in it.
 *
 * <p>One object belongs to one animal and one loaded animation file. Make a new one when the animal
 * draws another model or the resources are loaded again; the phase goes on. Render thread only.
 */
final class MixedGait {
    /** The name of the made clip. No animation file has it. */
    static final String CLIP = "move.gait";

    private static final AnimationPoint.Transform[] TRANSFORMS = AnimationPoint.Transform.values();
    private static final AnimationPoint.Axis[] AXES = AnimationPoint.Axis.values();

    /**
     * The point and the share of a frame, among its query values from its first look at the mix on.
     * So a frame keeps its pose when something asks for it after the phase has moved on.
     */
    private static final Variable POINT = new Variable("projectnublar_gait_point", 0);

    private static final Variable SHARE = new Variable("projectnublar_gait_share", 0);

    /** The names of the bones of either clip. A pose has nine values for each, in this order. */
    private final List<String> bones;

    private final Animation walk;
    private final @Nullable Animation run;

    /** The bones of the walk clip by their shifts ({@link #takeShifts}). */
    private Part[] walkParts;

    /** The same for the run clip. Empty for a model with none. */
    private Part[] runParts;

    /** Where the shifts come from ({@link #follow}). */
    private GaitMix.Numbers numbers;

    private double runShift;
    private double[] legShifts;
    private final GaitMix.Phase phase;
    private final Animation clip;

    private final float[] walkPose;
    private final float[] runPose;
    private final float[] mixedPose;

    /** One of the three poses: the one of {@link #point} and {@link #share}. */
    private float[] pose;

    /** What the pose was worked out for; NaN before the first one. */
    private double point = Double.NaN;

    private double share = Double.NaN;

    /**
     * The query values of the frame that the pose belongs to; null when it belongs to none.
     * GeckoLib makes them anew for each frame, and each state that it makes in a frame has them.
     */
    private @Nullable Reference2DoubleMap<Variable> frame;

    private final Quaternionf walkTurn = new Quaternionf();
    private final Quaternionf runTurn = new Quaternionf();
    private final Vector3f mixedTurn = new Vector3f();

    /**
     * Makes the mix of one animal.
     *
     * @param walk the walk clip of its model
     * @param run the run clip of its model, or null for a model with none, which shows its walk
     * @param numbers the gait numbers of its model. Only the shifts count here ({@link #follow})
     * @param phase the phase of the animal, which its owner moves on in each tick
     */
    MixedGait(
            Animation walk, @Nullable Animation run, GaitMix.Numbers numbers, GaitMix.Phase phase) {
        this(CLIP, walk, run, numbers, phase);
    }

    /**
     * Makes the mix of one animal with a name of its own, for an animal with more than one.
     *
     * @param name the name of the made clip
     * @param walk the walk clip
     * @param run the run clip, or null for none
     * @param numbers the gait numbers of its model in this gait
     * @param phase the phase of the animal
     */
    MixedGait(
            String name,
            Animation walk,
            @Nullable Animation run,
            GaitMix.Numbers numbers,
            GaitMix.Phase phase) {
        Set<String> names = new LinkedHashSet<>();
        addNames(walk, names);
        if (run != null) {
            addNames(run, names);
        }
        this.bones = List.copyOf(names);
        this.walkPose = restPose();
        this.runPose = restPose();
        this.mixedPose = restPose();
        this.pose = this.walkPose;
        this.walk = walk;
        this.run = run;
        takeShifts(numbers);
        this.phase = phase;
        this.clip = makeClip(name, walk.length());
    }

    /**
     * Returns a gait that shows one clip of one step cycle in place of the mix, at every pace.
     *
     * @param name the name of the made clip
     * @param step the clip
     * @param numbers the gait numbers of the model
     * @param phase the phase of the animal
     */
    static MixedGait of(String name, Animation step, GaitMix.Numbers numbers, GaitMix.Phase phase) {
        return new MixedGait(name, step, null, numbers, phase);
    }

    /**
     * Takes the gait numbers of the animal in this frame. A reload of the species files can change
     * the shifts, and the made clip then goes on with the new ones. Growth changes the numbers but
     * no shift. Cheap when no shift changed, so frame code may call it.
     */
    void follow(GaitMix.Numbers now) {
        if (now == this.numbers) {
            return;
        }
        if (now.runShift() == this.runShift && Arrays.equals(now.legShifts(), this.legShifts)) {
            this.numbers = now;
            return;
        }
        takeShifts(now);
        // The pose was worked out with the old shifts.
        this.point = Double.NaN;
        this.frame = null;
    }

    private void takeShifts(GaitMix.Numbers now) {
        this.numbers = now;
        this.runShift = now.runShift();
        this.legShifts = now.legShifts();
        this.walkParts = partsOf(this.walk, this.walkPose);
        this.runParts = this.run == null ? new Part[0] : partsOf(this.run, this.runPose);
    }

    private static void addNames(Animation clip, Set<String> names) {
        for (BoneAnimation bone : clip.boneAnimations()) {
            names.add(bone.boneName());
        }
    }

    /** Returns the bones of a clip in parts: those with one shift are at one time of it. */
    private Part[] partsOf(Animation clip, float[] pose) {
        Map<Double, List<BoneAnimation>> bonesByShift = new LinkedHashMap<>();
        for (BoneAnimation bone : clip.boneAnimations()) {
            double shift = legShift(WalkLegs.Leg.ofBone(bone.boneName()));
            bonesByShift.computeIfAbsent(shift, _ -> new ArrayList<>()).add(bone);
        }
        return bonesByShift.entrySet().stream()
                .map(part -> partOf(clip, part.getValue(), part.getKey(), pose))
                .toArray(Part[]::new);
    }

    /** Returns the shift of a leg, in cycles; 0 for the bones of no leg, {@code null}. */
    double legShift(WalkLegs.@Nullable Leg leg) {
        // The shifts have the order of the legs. A biped has two: its arms count as front legs.
        return leg == null || leg.ordinal() >= this.legShifts.length
                ? 0
                : this.legShifts[leg.ordinal()];
    }

    private Part partOf(Animation clip, List<BoneAnimation> bones, double legShift, float[] pose) {
        Animation part =
                new Animation(
                        clip.name(),
                        clip.length(),
                        clip.loopType(),
                        bones.toArray(BoneAnimation[]::new),
                        clip.usedVariables(),
                        Animation.KeyframeMarkers.EMPTY);
        int[] places =
                bones.stream().mapToInt(bone -> this.bones.indexOf(bone.boneName())).toArray();
        return new Part(part, places, legShift, pose);
    }

    private float[] restPose() {
        float[] rest = new float[this.bones.size() * TRANSFORMS.length * AXES.length];
        for (int bone = 0; bone < this.bones.size(); bone++) {
            for (AnimationPoint.Transform transform : TRANSFORMS) {
                int first = firstValue(bone, transform);
                Arrays.fill(rest, first, first + AXES.length, transform.defaultValue);
            }
        }
        return rest;
    }

    /** Returns where the x value of a transform of a bone is in a pose; y and z follow it. */
    private static int firstValue(int bone, AnimationPoint.Transform transform) {
        return (bone * TRANSFORMS.length + transform.index) * AXES.length;
    }

    /** Returns a clip with one key on each axis of each bone, which reads the pose of the frame. */
    private Animation makeClip(String name, double length) {
        BoneAnimation[] made = new BoneAnimation[this.bones.size()];
        for (int bone = 0; bone < made.length; bone++) {
            made[bone] =
                    new BoneAnimation(
                            this.bones.get(bone),
                            keys(firstValue(bone, AnimationPoint.Transform.ROTATION)),
                            keys(firstValue(bone, AnimationPoint.Transform.TRANSLATION)),
                            keys(firstValue(bone, AnimationPoint.Transform.SCALE)));
        }
        return Animation.create(name, length, LoopType.LOOP, made, Animation.KeyframeMarkers.EMPTY);
    }

    private KeyframeStack keys(int firstValue) {
        return new KeyframeStack(key(firstValue), key(firstValue + 1), key(firstValue + 2));
    }

    private Keyframe[] key(int value) {
        MathValue now = state -> valueIn(state, value);
        return new Keyframe[] {new Keyframe(0, 0, now, now, EasingType.LINEAR)};
    }

    /**
     * Returns the made clip, which loops: the mix for the point and the share of the phase on the
     * frame that reads it. It has every bone of either clip, and no keyframe markers.
     */
    public Animation clip() {
        return this.clip;
    }

    /**
     * Gives the pose of the mix outside a frame. The phase of the animal does not count.
     *
     * @param point the point of the step; a clip reads its fraction
     * @param share the share of the run clip, 0 to 1; a model with no run clip shows its walk
     * @param sink takes the pose, bone by bone
     */
    public void poseAt(double point, double share, PoseSink sink) {
        workOut(point, share);
        // The next key of a frame needs the pose of that frame again.
        this.frame = null;
        for (int bone = 0; bone < this.bones.size(); bone++) {
            for (AnimationPoint.Transform transform : TRANSFORMS) {
                int x = firstValue(bone, transform);
                sink.take(
                        this.bones.get(bone),
                        transform,
                        this.pose[x],
                        this.pose[x + 1],
                        this.pose[x + 2]);
            }
        }
    }

    private float valueIn(ControllerState state, int value) {
        Reference2DoubleMap<Variable> values = state.queryValues();
        if (this.frame != values) {
            this.frame = values;
            if (!values.containsKey(POINT)) {
                float partialTick = state.partialTick();
                values.put(POINT, this.phase.pointAt(partialTick));
                values.put(SHARE, this.phase.shareAt(partialTick));
            }
            workOut(values.getDouble(POINT), values.getDouble(SHARE));
        }
        return this.pose[value];
    }

    /** Makes {@link #pose} the one of a point and a share. A clip with no share is not sampled. */
    private void workOut(double point, double share) {
        double shareOfRun = this.runParts.length == 0 ? 0 : share;
        if (point == this.point && shareOfRun == this.share) {
            return;
        }
        this.point = point;
        this.share = shareOfRun;
        if (shareOfRun < 1) {
            for (Part part : this.walkParts) {
                part.sample(GaitMix.walkSample(point, shareOfRun, part.legShift));
            }
        }
        if (shareOfRun > 0) {
            for (Part part : this.runParts) {
                part.sample(GaitMix.runSample(point, shareOfRun, this.runShift, part.legShift));
            }
        }
        if (shareOfRun == 0) {
            this.pose = this.walkPose;
        } else if (shareOfRun == 1) {
            this.pose = this.runPose;
        } else {
            mix((float) shareOfRun);
            this.pose = this.mixedPose;
        }
    }

    private void mix(float share) {
        for (int bone = 0; bone < this.bones.size(); bone++) {
            mixTurn(firstValue(bone, AnimationPoint.Transform.ROTATION), share);
            mixStraight(firstValue(bone, AnimationPoint.Transform.TRANSLATION), share);
            mixStraight(firstValue(bone, AnimationPoint.Transform.SCALE), share);
        }
    }

    /**
     * Mixes two turns, built in the order in which GeckoLib turns a bone. GeckoLib adds the angles
     * that the bone has in the model afterwards. With them in the mix a bone would be 0.3 degrees
     * off at most.
     */
    private void mixTurn(int x, float share) {
        int y = x + 1;
        int z = x + 2;
        // The bones that never move. This saves a seventh of the time of a mix in the large files.
        if (this.walkPose[x] == this.runPose[x]
                && this.walkPose[y] == this.runPose[y]
                && this.walkPose[z] == this.runPose[z]) {
            System.arraycopy(this.walkPose, x, this.mixedPose, x, AXES.length);
            return;
        }
        this.walkTurn.rotationZYX(this.walkPose[z], this.walkPose[y], this.walkPose[x]);
        this.runTurn.rotationZYX(this.runPose[z], this.runPose[y], this.runPose[x]);
        // JOML goes the short way and normalises.
        this.walkTurn.nlerp(this.runTurn, share).getEulerAnglesZYX(this.mixedTurn);
        this.mixedPose[x] = this.mixedTurn.x;
        this.mixedPose[y] = this.mixedTurn.y;
        this.mixedPose[z] = this.mixedTurn.z;
    }

    private void mixStraight(int x, float share) {
        for (int value = x; value < x + AXES.length; value++) {
            this.mixedPose[value] = Mth.lerp(share, this.walkPose[value], this.runPose[value]);
        }
    }

    /** Takes a pose, one transform of one bone after the other. */
    @FunctionalInterface
    interface PoseSink {
        /**
         * Takes one transform of a bone, as a clip has it: the change from the model's own pose.
         *
         * @param bone the name of the bone
         * @param transform which transform it is
         * @param x the x value: radians for a turn, pixels for a place, a factor for a size
         * @param y the y value
         * @param z the z value
         */
        void take(String bone, AnimationPoint.Transform transform, float x, float y, float z);
    }

    /**
     * The bones of one clip that are always at the same time of it: those of the body or of one
     * leg. GeckoLib finds the keys of a point from those of the point before, in arrays that the
     * two share. So each time needs a point of its own.
     */
    private static final class Part {
        /**
         * GeckoLib puts a first key that is written as {@code post} at this time, in seconds, and
         * not at 0. Before it a Catmull-Rom curve is wrong: at 0 a knee of the Gallimimus is 32
         * degrees off.
         */
        private static final double FIRST_KEY_SECONDS = 1.0E-5F;

        /** A time before the start of a clip: the next search for its keys goes forward. */
        private static final double BEFORE_START = -1;

        /** A transition time below 0 is no blend. */
        private static final double NO_BLEND = -1;

        /** The clips read no query value but their own time, which is that of the point. */
        private static final Reference2DoubleMap<Variable> NO_QUERY_VALUES =
                Reference2DoubleMaps.emptyMap();

        private final double legShift;

        /** Where the values of the part go: the pose of its clip. */
        private final float[] pose;

        /**
         * The tracks that move. The others got their values once: in a file with keys for every
         * bone that is more than eight of ten.
         */
        private final Track[] tracks;

        private AnimationPoint point;

        /**
         * @param clip the clip with the bones of the part only
         * @param places the place of each of these bones in the pose
         */
        Part(Animation clip, int[] places, double legShift, float[] pose) {
            this.legShift = legShift;
            this.pose = pose;
            this.point = AnimationPoint.createFor(clip, null, LoopType.LOOP, FIRST_KEY_SECONDS);
            ControllerState state = stateNow();
            List<Track> moving = new ArrayList<>();
            for (int bone = 0; bone < places.length; bone++) {
                for (AnimationPoint.Transform transform : TRANSFORMS) {
                    Track track = new Track(bone, transform, firstValue(places[bone], transform));
                    if (moves(transform.keyframeStack(clip.boneAnimations()[bone]))) {
                        moving.add(track);
                    } else {
                        sample(track, state);
                    }
                }
            }
            this.tracks = moving.toArray(Track[]::new);
        }

        private static boolean moves(KeyframeStack keys) {
            return moves(keys.xKeyframes()) || moves(keys.yKeyframes()) || moves(keys.zKeyframes());
        }

        /** Returns whether an axis has two values, or a formula of the time. */
        private static boolean moves(Keyframe[] keys) {
            for (Keyframe key : keys) {
                MathValue value = key.endValue();
                if (value.isMutable() || value.get(null) != keys[0].endValue().get(null)) {
                    return true;
                }
            }
            return false;
        }

        /** Puts the values of the bones at a phase of the clip, 0 to 1, into the pose. */
        void sample(double phase) {
            moveTo(Math.max(phase * this.point.animation().length(), FIRST_KEY_SECONDS));
            ControllerState state = stateNow();
            for (Track track : this.tracks) {
                sample(track, state);
            }
        }

        private ControllerState stateNow() {
            return new ControllerState(
                    this.point, null, NO_BLEND, 0, false, null, null, NO_QUERY_VALUES);
        }

        private void sample(Track track, ControllerState state) {
            for (AnimationPoint.Axis axis : AXES) {
                this.pose[track.x + axis.index] =
                        AnimationProcessor.findAnimationPointValue(
                                null,
                                state,
                                this.point,
                                null,
                                track.bone,
                                track.transform,
                                axis,
                                null);
            }
        }

        private void moveTo(double seconds) {
            if (seconds < this.point.animTime()) {
                startAgain();
            }
            this.point = this.point.createNext(seconds);
        }

        /**
         * Goes to the start of the clip, so that the next search for keys goes forward. The one
         * back is wrong in GeckoLib 5.5.8: it goes to the key before also when the time is still
         * behind the same key.
         */
        private void startAgain() {
            for (int[][] transforms : this.point.keyFramePoints()) {
                for (int[] axes : transforms) {
                    Arrays.fill(axes, 0);
                }
            }
            this.point =
                    new AnimationPoint(
                            this.point.animation(),
                            null,
                            LoopType.LOOP,
                            BEFORE_START,
                            this.point.keyFramePoints());
        }
    }

    /**
     * One transform of a bone of a part.
     *
     * @param bone the place of the bone in the clip of the part
     * @param transform which transform it is
     * @param x where its x value is in the pose; y and z follow it
     */
    private record Track(int bone, AnimationPoint.Transform transform, int x) {}
}
