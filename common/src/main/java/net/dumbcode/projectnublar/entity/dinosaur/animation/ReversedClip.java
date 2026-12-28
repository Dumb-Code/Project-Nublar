package net.dumbcode.projectnublar.entity.dinosaur.animation;

import com.geckolib.animation.object.EasingType;
import com.geckolib.animation.state.AnimationPoint;
import com.geckolib.animation.state.ControllerState;
import com.geckolib.animation.state.EasingState;
import com.geckolib.cache.animation.Animation;
import com.geckolib.cache.animation.BoneAnimation;
import com.geckolib.cache.animation.Keyframe;
import com.geckolib.cache.animation.KeyframeStack;
import com.geckolib.cache.animation.keyframeevent.CustomInstructionKeyframeData;
import com.geckolib.cache.animation.keyframeevent.ParticleKeyframeData;
import com.geckolib.cache.animation.keyframeevent.SoundKeyframeData;
import com.geckolib.loading.math.MathValue;
import com.geckolib.loading.math.value.Variable;
import it.unimi.dsi.fastutil.doubles.Double2DoubleFunction;
import java.util.Arrays;
import java.util.Set;
import org.jetbrains.annotations.Nullable;

/**
 * A copy of a clip that is mirrored in time: at a time it shows what the clip shows as long before
 * its end. The legs of an animal that walks backward play the copy of its walk ({@link
 * #WALK_BACK}). GeckoLib plays it as every other clip, forward, so no controller counts down. The
 * motion is the one of the artist; nothing new is made.
 *
 * <p>The keys of the clip are there in the reverse order, with the way between two keys from its
 * end ({@link MirroredEasing}). A key that reads the time of the clip reads the time that is left
 * ({@link MirroredValue}). Each keyframe event is in the copy once.
 */
public final class ReversedClip {
    /**
     * The name of the walk clip that is mirrored in time. No file has it: the model of the animal
     * makes it from {@code move.walk} ({@code DinoAnimationAvailability}).
     */
    public static final String WALK_BACK = "move.walk.back";

    private ReversedClip() {
        throw new AssertionError("no instances");
    }

    /**
     * Returns the copy of a clip that is mirrored in time.
     *
     * @param clip a loaded clip, which does not change
     * @param name the name of the copy
     */
    public static Animation of(Animation clip, String name) {
        double length = clip.length();
        BoneAnimation[] bones =
                Arrays.stream(clip.boneAnimations())
                        .map(bone ->
                                new BoneAnimation(
                                        bone.boneName(),
                                        mirrored(bone.rotationKeyFrames(), length),
                                        mirrored(bone.positionKeyFrames(), length),
                                        mirrored(bone.scaleKeyFrames(), length)))
                        .toArray(BoneAnimation[]::new);
        return new Animation(
                name,
                length,
                clip.loopType(),
                bones,
                clip.usedVariables(),
                mirrored(clip.keyframeMarkers(), length));
    }

    private static KeyframeStack mirrored(KeyframeStack stack, double length) {
        return new KeyframeStack(
                mirrored(stack.xKeyframes(), length),
                mirrored(stack.yKeyframes(), length),
                mirrored(stack.zKeyframes(), length));
    }

    /** GeckoLib keeps the way to a key, its length and its easing, in the key at its end. */
    private static Keyframe[] mirrored(Keyframe[] keys, double length) {
        Keyframe[] copy = new Keyframe[keys.length];
        if (keys.length == 0) {
            return copy;
        }
        Keyframe later = keys[keys.length - 1];
        MathValue from = mirrored(later.endValue(), length);
        double start = length - later.startTime();
        copy[0] = new Keyframe(start, start, from, from);
        for (int i = 1; i < keys.length; i++) {
            Keyframe key = keys[keys.length - 1 - i];
            MathValue to = mirrored(key.endValue(), length);
            MathValue[] easingArgs =
                    Arrays.stream(later.easingArgs())
                            .map(argument -> mirrored(argument, length))
                            .toArray(MathValue[]::new);
            copy[i] =
                    new Keyframe(
                            length - key.startTime(),
                            later.length(),
                            from,
                            to,
                            mirrored(later.easingType()),
                            easingArgs);
            later = key;
            from = to;
        }
        return copy;
    }

    private static MathValue mirrored(MathValue value, double length) {
        return value.isMutable() ? new MirroredValue(value, length) : value;
    }

    private static EasingType mirrored(EasingType easing) {
        return easing == EasingType.LINEAR ? easing : new MirroredEasing(easing);
    }

    /** GeckoLib needs the events of a clip in the order of their times. */
    private static Animation.KeyframeMarkers mirrored(
            Animation.KeyframeMarkers markers, double length) {
        return new Animation.KeyframeMarkers(
                Arrays.stream(markers.sounds())
                        .map(event ->
                                new SoundKeyframeData(
                                        length - event.getTime(),
                                        event.getSound(),
                                        event.getLocatorName()))
                        .toList()
                        .reversed()
                        .toArray(SoundKeyframeData[]::new),
                Arrays.stream(markers.particles())
                        .map(event ->
                                new ParticleKeyframeData(
                                        length - event.getTime(),
                                        event.getEffect(),
                                        event.getLocatorName()))
                        .toList()
                        .reversed()
                        .toArray(ParticleKeyframeData[]::new),
                Arrays.stream(markers.customInstructions())
                        .map(event ->
                                new CustomInstructionKeyframeData(
                                        length - event.getTime(), event.getInstructions()))
                        .toList()
                        .reversed()
                        .toArray(CustomInstructionKeyframeData[]::new));
    }

    /**
     * The way between two keys from its end to its start.
     *
     * @param source the easing of the way in the clip
     */
    private record MirroredEasing(EasingType source) implements EasingType {
        @Override
        public Double2DoubleFunction buildTransformer(@Nullable Double argument) {
            return EasingType.easeOut(this.source.buildTransformer(argument));
        }

        @Override
        public double apply(EasingState way, ControllerState frame) {
            // Behind the last key GeckoLib goes on with a part above 1.
            double partLeft = 1 - Math.min(1, way.delta());
            return this.source.apply(
                    new EasingState(
                            this.source,
                            way.easingArgs(),
                            partLeft,
                            way.toValue(),
                            way.fromValue()),
                    frame);
        }
    }

    /**
     * A value that is not a plain number, as the clip has it as long before its end: the tail of a
     * Brachiosaurus swings by the time of the clip.
     *
     * @param source the value in the clip
     * @param length the length of the clip, in seconds
     */
    private record MirroredValue(MathValue source, double length) implements MathValue {
        @Override
        public double get(@Nullable ControllerState frame) {
            return this.source.get(frame == null ? null : inTheClip(frame));
        }

        private ControllerState inTheClip(ControllerState frame) {
            AnimationPoint shown = frame.animationPoint();
            AnimationPoint point =
                    new AnimationPoint(
                            shown.animation(),
                            shown.easingOverride(),
                            shown.loopType(),
                            this.length - shown.animTime(),
                            shown.keyFramePoints());
            return new ControllerState(
                    point,
                    frame.prevAnimationPoint(),
                    frame.transitionTime(),
                    frame.transitionTicks(),
                    frame.additive(),
                    frame.easingOverride(),
                    frame.renderState(),
                    frame.queryValues());
        }

        @Override
        public Set<Variable> getUsedVariables() {
            return this.source.getUsedVariables();
        }
    }
}
