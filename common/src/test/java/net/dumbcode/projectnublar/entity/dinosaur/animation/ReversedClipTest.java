package net.dumbcode.projectnublar.entity.dinosaur.animation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.geckolib.animation.AnimationProcessor;
import com.geckolib.animation.object.LoopType;
import com.geckolib.animation.state.AnimationPoint;
import com.geckolib.animation.state.AnimationPoint.Axis;
import com.geckolib.animation.state.AnimationPoint.Transform;
import com.geckolib.animation.state.ControllerState;
import com.geckolib.cache.animation.Animation;
import com.geckolib.cache.animation.BoneAnimation;
import com.geckolib.cache.animation.Keyframe;
import com.geckolib.cache.animation.keyframeevent.CustomInstructionKeyframeData;
import com.geckolib.cache.animation.keyframeevent.KeyFrameData;
import com.geckolib.cache.animation.keyframeevent.ParticleKeyframeData;
import com.geckolib.cache.animation.keyframeevent.SoundKeyframeData;
import com.geckolib.loading.loader.GeckoLibGsonLoader;
import com.geckolib.loading.math.MathParser;
import com.google.gson.JsonObject;
import it.unimi.dsi.fastutil.objects.Reference2DoubleOpenHashMap;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeSet;
import java.util.stream.Stream;
import net.minecraft.resources.Identifier;
import net.minecraft.util.GsonHelper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** The back step of each model file of the mod, read with GeckoLib's own evaluation of a clip. */
class ReversedClipTest {
    private static final double DEGREES = 0.05;
    private static final double PIXELS = 0.01;
    private static final double SCALE = 0.001;

    /** Two times at which a clip is the same. */
    private static final double SECONDS = 1.0E-9;

    /** GeckoLib bakes a post key at time 0 this much later. The game shows that key at time 0. */
    private static final double FIRST_POST_TIME = 1.0E-5F;

    private static final int TIMES_BETWEEN_KEYS = 4;

    static List<String> models() {
        return List.of(
                "brachiosaurus",
                "brachiosaurus_sorna",
                "dilophosaurus",
                "gallimimus",
                "triceratops",
                "tyrannosaurus_rex",
                "tyrannosaurus_rex_male",
                "velociraptor",
                "velociraptor_sorna");
    }

    /**
     * The times are the keys of all bones and four between each two of them, so a way between two
     * keys that is wrong shows too.
     */
    @ParameterizedTest
    @MethodSource("models")
    void theCopyAtTIsTheClipAtLengthMinusT(String model) {
        Animation walk = walkOf(model);
        Animation back = ReversedClip.of(walk, ReversedClip.WALK_BACK);

        assertEquals(ReversedClip.WALK_BACK, back.name());
        assertEquals(walk.length(), back.length());
        assertEquals(LoopType.LOOP, back.loopType());
        assertEquals(walk.usedVariables(), back.usedVariables());
        List<Double> times = times(walk);
        assertTrue(times.size() > 50, "only " + times.size() + " times");
        for (double time : times) {
            assertSamePose(walk, time, back, walk.length() - time);
        }
    }

    /**
     * The loop of the copy jumps no farther than the one of the clip, and in the same two poses.
     */
    @ParameterizedTest
    @MethodSource("models")
    void theSeamIsTheSeamOfTheSource(String model) {
        Animation walk = walkOf(model);
        Animation back = ReversedClip.of(walk, ReversedClip.WALK_BACK);

        assertSamePose(walk, walk.length(), back, 0);
        assertSamePose(walk, FIRST_POST_TIME, back, walk.length());
    }

    @Test
    void mirroredTwiceIsTheClip() {
        // Plain keys with a formula, a post key at time 0, and an easing by its name.
        for (String model : List.of("brachiosaurus", "gallimimus", "triceratops")) {
            Animation walk = walkOf(model);
            Animation twice = ReversedClip.of(ReversedClip.of(walk, "once"), "twice");
            for (double time : times(walk)) {
                assertSamePose(walk, time, twice, time);
            }
        }
    }

    /** An easing with no mirror of its own: the ways go up soon and late, in steps and beyond. */
    @Test
    void aWayWithAnyEasingIsMirrored() {
        Animation clip =
                clipOf(
                        """
                        {"loop": true, "animation_length": 1, "bones": {"leg": {"rotation": {
                            "0.0": {"vector": [0, 0, 0]},
                            "0.3": {"vector": [40, -20, 5], "easing": "easeinquad"},
                            "0.6": {"vector": [10, 30, 0], "easing": "easeoutelastic"},
                            "1.0": {"vector": [0, 0, 0], "easing": "easeinoutback",
                                    "easingArgs": [2]}}}}}
                        """);
        Animation back = ReversedClip.of(clip, "back");
        for (double time : times(clip)) {
            assertSamePose(clip, time, back, 1 - time);
        }
    }

    @Test
    void eachMarkerIsMirroredOnce() {
        SoundKeyframeData[] steps = {
            new SoundKeyframeData(0.25, "left", null),
            new SoundKeyframeData(1.1667, "right", null),
            new SoundKeyframeData(2.2083, "left", null),
            new SoundKeyframeData(3.25, "right", null)
        };
        Animation walk =
                Animation.create(
                        "walk",
                        4,
                        LoopType.LOOP,
                        new BoneAnimation[0],
                        new Animation.KeyframeMarkers(
                                steps,
                                new ParticleKeyframeData[0],
                                new CustomInstructionKeyframeData[0]));
        SoundKeyframeData[] back =
                ReversedClip.of(walk, ReversedClip.WALK_BACK).keyframeMarkers().sounds();

        assertMirrored(walk.length(), steps, back);
        assertEquals(
                Arrays.stream(steps).map(SoundKeyframeData::getSound).toList().reversed(),
                Arrays.stream(back).map(SoundKeyframeData::getSound).toList());
    }

    @Test
    void theOtherKeyframeEventsAreMirroredToo() {
        Animation clip =
                Animation.create(
                        "clip",
                        2,
                        LoopType.LOOP,
                        new BoneAnimation[0],
                        new Animation.KeyframeMarkers(
                                new SoundKeyframeData[0],
                                new ParticleKeyframeData[] {
                                    new ParticleKeyframeData(0.25, "dust", "foot"),
                                    new ParticleKeyframeData(1.5, "mud", null)
                                },
                                new CustomInstructionKeyframeData[] {
                                    new CustomInstructionKeyframeData(0.5, "print"),
                                    new CustomInstructionKeyframeData(0.75, "shake")
                                }));
        Animation.KeyframeMarkers from = clip.keyframeMarkers();
        Animation.KeyframeMarkers back = ReversedClip.of(clip, "back").keyframeMarkers();

        assertMirrored(2, from.particles(), back.particles());
        assertEquals("mud", back.particles()[0].getEffect());
        assertEquals("foot", back.particles()[1].getLocatorName());
        assertMirrored(2, from.customInstructions(), back.customInstructions());
        assertEquals("shake", back.customInstructions()[0].getInstructions());
    }

    private static void assertMirrored(double length, KeyFrameData[] from, KeyFrameData[] back) {
        assertEquals(from.length, back.length);
        for (int i = 0; i < from.length; i++) {
            assertEquals(length - from[from.length - 1 - i].getTime(), back[i].getTime(), SECONDS);
        }
    }

    private static void assertSamePose(
            Animation clip, double time, Animation other, double otherTime) {
        ControllerState state = stateAt(clip, time);
        ControllerState otherState = stateAt(other, otherTime);
        for (int bone = 0; bone < clip.boneAnimations().length; bone++) {
            String name = clip.boneAnimations()[bone].boneName();
            assertEquals(name, other.boneAnimations()[bone].boneName());
            for (Transform transform : Transform.values()) {
                for (Axis axis : Axis.values()) {
                    double expected = valueOf(state, bone, transform, axis);
                    double value = valueOf(otherState, bone, transform, axis);
                    double difference = Math.abs(expected - value);
                    double most =
                            switch (transform) {
                                case ROTATION -> Math.toRadians(DEGREES);
                                case TRANSLATION -> PIXELS;
                                case SCALE -> SCALE;
                            };
                    assertTrue(
                            difference <= most,
                            () ->
                                    "%s %s %s at %s: %s, in the copy %s"
                                            .formatted(
                                                    name, transform, axis, time, expected, value));
                }
            }
        }
    }

    private static ControllerState stateAt(Animation clip, double time) {
        AnimationPoint point = AnimationPoint.createFor(clip, null, LoopType.LOOP, time);
        // A transition time below 0 is no blend.
        return new ControllerState(
                point, null, -1, 0, false, null, null, new Reference2DoubleOpenHashMap<>());
    }

    private static double valueOf(ControllerState state, int bone, Transform transform, Axis axis) {
        return AnimationProcessor.findAnimationPointValue(
                null, state, state.animationPoint(), null, bone, transform, axis, null);
    }

    /** Returns the time of each key of a clip and four between each two of them. */
    private static List<Double> times(Animation clip) {
        TreeSet<Double> keys = new TreeSet<>(List.of(FIRST_POST_TIME, clip.length()));
        Arrays.stream(clip.boneAnimations())
                .flatMap(bone ->
                        Stream.of(
                                bone.rotationKeyFrames(),
                                bone.positionKeyFrames(),
                                bone.scaleKeyFrames()))
                .flatMap(stack -> Arrays.stream(stack.xKeyframes()))
                .map(Keyframe::startTime)
                .filter(time -> time > FIRST_POST_TIME && time < clip.length())
                .forEach(keys::add);
        List<Double> times = new ArrayList<>();
        double before = keys.first();
        for (double key : keys) {
            for (int i = 1; i <= TIMES_BETWEEN_KEYS && key > before; i++) {
                times.add(before + (key - before) * i / (TIMES_BETWEEN_KEYS + 1));
            }
            times.add(key);
            before = key;
        }
        return times;
    }

    private static Animation walkOf(String model) {
        String path =
                "/assets/projectnublar/geckolib/animations/entity/" + model + ".animation.json";
        try (Reader reader =
                new InputStreamReader(
                        Objects.requireNonNull(
                                ReversedClipTest.class.getResourceAsStream(path), path),
                        StandardCharsets.UTF_8)) {
            return bake(GsonHelper.parse(reader)).get("move.walk");
        } catch (IOException failure) {
            throw new UncheckedIOException(path, failure);
        }
    }

    private static Animation clipOf(String json) {
        return bake(GsonHelper.parse(
                        "{\"format_version\": \"1.8.0\", \"animations\": {\"clip\": "
                                + json
                                + "}}"))
                .get("clip");
    }

    private static Map<String, Animation> bake(JsonObject file) {
        return new GeckoLibGsonLoader()
                .bakeGeckoLibAnimationsFile(
                        Identifier.fromNamespaceAndPath("projectnublar", "clips"),
                        file,
                        MathParser.createWithDeduplication())
                .animations();
    }
}
