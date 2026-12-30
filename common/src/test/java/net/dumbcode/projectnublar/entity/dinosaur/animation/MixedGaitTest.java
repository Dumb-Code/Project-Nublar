package net.dumbcode.projectnublar.entity.dinosaur.animation;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.geckolib.animation.AnimationProcessor;
import com.geckolib.animation.object.LoopType;
import com.geckolib.animation.state.AnimationPoint;
import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.animation.state.ControllerState;
import com.geckolib.cache.animation.Animation;
import com.geckolib.cache.animation.BoneAnimation;
import com.geckolib.cache.animation.Keyframe;
import com.geckolib.cache.animation.KeyframeStack;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.loading.definition.animation.ActorAnimations;
import com.geckolib.loading.definition.geometry.Geometry;
import com.geckolib.loading.math.MathParser;
import com.geckolib.loading.math.MathValue;
import com.geckolib.loading.math.MolangQueries;
import com.geckolib.loading.math.value.Constant;
import com.geckolib.loading.math.value.Variable;
import com.geckolib.renderer.base.GeoRenderState;
import com.google.gson.Gson;
import it.unimi.dsi.fastutil.objects.Reference2DoubleOpenHashMap;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import net.dumbcode.projectnublar.entity.dinosaur.GaitMix;
import net.dumbcode.projectnublar.entity.dinosaur.animation.WalkLegs.Leg;
import net.minecraft.resources.Identifier;
import org.joml.Quaterniond;
import org.junit.jupiter.api.Test;

/**
 * The mix of the walk clip and the run clip of the nine models, from the real model and clip files,
 * against GeckoLib's own evaluation of each clip. The numbers are those of the F2.2 design.
 */
class MixedGaitTest {
    private static final double DEGREES = 0.05;

    /** Pixels for a place, and a part of the whole for a size. */
    private static final double PLACES = 0.001;

    private static final double TICKS_PER_SECOND = 20;

    /** The points of a cycle in which a pose is compared. */
    private static final int POINTS = 20;

    /** Any phase serves here. */
    private static final double START_PHASE = 0.1;

    private static final Model TRICERATOPS =
            new Model(
                    "triceratops",
                    "Sprint ",
                    new Gait(0.84, 3.89, 2.51, 3.56),
                    0.010,
                    -0.034,
                    0.084,
                    -0.180,
                    0.140);

    private static final Model BRACHIOSAURUS =
            new Model(
                    "brachiosaurus",
                    "run",
                    new Gait(1.17, 2.30, 4.83, 5.74),
                    0.250,
                    -0.228,
                    -0.222,
                    0.228,
                    0.223);

    private static final Model GALLIMIMUS =
            new Model("gallimimus", "run", new Gait(1.44, 7.59, 2.70, 6.01), 0.050, 0.013, -0.016);

    private static final Model REX =
            new Model(
                    "tyrannosaurus_rex",
                    "run",
                    new Gait(2.81, 6.64, 4.70, 8.30),
                    0.505,
                    0.013,
                    -0.010);

    private static final Model MALE_REX =
            new Model(
                    "tyrannosaurus_rex_male",
                    "run",
                    new Gait(2.55, 6.57, 4.25, 8.21),
                    0.505,
                    0.013,
                    -0.010);

    private static final List<Model> MODELS =
            List.of(
                    REX,
                    MALE_REX,
                    TRICERATOPS,
                    BRACHIOSAURUS,
                    new Model(
                            "brachiosaurus_sorna",
                            "run",
                            new Gait(0.95, 1.60, 3.84, 4.48),
                            0.960,
                            0.000,
                            0.036,
                            0.007,
                            -0.039),
                    GALLIMIMUS,
                    velociraptor("velociraptor"),
                    velociraptor("velociraptor_sorna"),
                    new Model(
                            "dilophosaurus",
                            "run",
                            new Gait(2.45, 5.04, 3.27, 5.04),
                            0.565,
                            0.002,
                            0.002),
                    // On four legs it never shows its run: here it is on two.
                    new Model(
                            "parasaurolophus",
                            "move.walk_upright",
                            "run",
                            new Gait(3.86, 8.59, 6.40, 10.73),
                            0.000,
                            -0.002,
                            -0.003));

    private static Model velociraptor(String name) {
        return new Model(name, "run", new Gait(1.44, 4.64, 1.92, 3.48), 0.000, 0.003, 0.002);
    }

    @Test
    void atShareZeroItIsTheWalkClip() {
        for (Model model : MODELS) {
            Animal animal = new Animal(model);
            for (int i = 0; i < POINTS; i++) {
                double phase = (i + 0.5) / POINTS;
                String when = model.name + " at " + phase;
                assertPose(model.clipAt(model.walk(), phase), animal.poseAt(phase, 0), when);
            }
        }
    }

    @Test
    void atShareOneItIsTheRunClipAtItsShift() {
        for (Model model : MODELS) {
            int[] walkReads = {0};
            Animation walk = counted(model.walk(), walkReads);
            MixedGait gait = new MixedGait(walk, model.run(), model.numbers(), new GaitMix.Phase());
            for (int i = 0; i < POINTS; i++) {
                double phase = (i + 0.5) / POINTS;
                String when = model.name + " at " + phase;
                assertPose(
                        model.clipAt(model.run(), phase),
                        poseAt(model, gait, phase + model.runShift, 1),
                        when);
            }
            assertEquals(0, walkReads[0], model.name + ": the walk clip has no share");
        }
    }

    /** Half way between the clips, each bone is the mix of the two at the times of the design. */
    @Test
    void aLegBoneIsShiftedAndABodyBoneIsNot() {
        assertShift(TRICERATOPS, "footRightFront", 0.140);
        assertShift(TRICERATOPS, "thighLeft", -0.034);
        assertShift(TRICERATOPS, "tail1", 0);
        assertShift(REX, "thighRight", -0.010);
        // The arm of a biped has the name of a front leg.
        assertShift(REX, "bicepRight", 0);
        for (Model model : MODELS) {
            Animal animal = new Animal(model);
            for (int i = 0; i < POINTS; i++) {
                double point = (i + 0.5) / POINTS;
                assertMix(model, point, 0.5, animal.poseAt(point, 0.5), model.name);
            }
        }
    }

    private static void assertShift(Model model, String bone, double shift) {
        double point = 0.3;
        double runPhase = fraction(point - model.runShift - 0.5 * shift);
        assertBone(
                model.clipAt(model.walk(), point + 0.5 * shift).get(bone),
                model.clipAt(model.run(), runPhase).get(bone),
                0.5,
                new Animal(model).poseAt(point, 0.5).get(bone),
                model.name + ", " + bone);
    }

    /**
     * An animal that goes backward. Some frames fall behind the same key as the last one, and the
     * others pass a key or the start of the clip.
     */
    @Test
    void fallingPointsGiveTheWalkClipFromItsEnd() {
        for (Model model : MODELS) {
            Animal animal = new Animal(model);
            double way = -model.gait.walkCycle / 50;
            double last = START_PHASE;
            for (int tick = 0; tick < 60; tick++) {
                animal.tick(way);
                for (float partialTick : new float[] {0.2F, 0.5F, 0.8F}) {
                    double point = animal.phase.pointAt(partialTick);
                    assertTrue(point < last, "the point falls");
                    last = point;
                    String when = model.name + " at " + point;
                    Map<String, BoneSnapshot> walk = model.clipAt(model.walk(), fraction(point));
                    assertPose(walk, animal.frame(partialTick), when);
                }
            }
            assertTrue(last < -1, "it passed the start of the clip and all of it: " + last);
        }
    }

    /**
     * The last pose before a whole number is the end of the clip, and the one at it is the first
     * key. GeckoLib puts that key a little behind 0, and is wrong before it.
     */
    @Test
    void acrossAWholeNumberItIsTheSeamOfTheClip() {
        double little = 1.0E-7;
        for (Model model : MODELS) {
            Animation walk = model.walk();
            Map<String, BoneSnapshot> end = model.clipAt(walk, 1);
            Map<String, BoneSnapshot> start = model.clipAt(walk, 2.0E-5 / walk.length());
            for (int whole : new int[] {3, 0, -2}) {
                Animal animal = new Animal(model);
                String when = model.name + " at " + whole;
                assertPose(end, animal.poseAt(whole - little, 0), "before, " + when);
                assertPose(start, animal.poseAt(whole, 0), when);
                assertPose(start, animal.poseAt(whole + little, 0), "behind, " + when);
                assertPose(end, animal.poseAt(whole - little, 0), "back again, " + when);
            }
        }
    }

    /**
     * No bone turns by more than 3 degrees when the share goes on by 0.02 at a fixed point. That
     * holds for the drawn turn, with the one of the model in it, and for each of its angles, which
     * GeckoLib adds and blends one by one. The right front foot of the Triceratops may turn by 5:
     * the shift of its leg is ten times that of a biped, and where it moves the sample the walk
     * swings that foot by 42 degrees in a twelfth of a second. The hind feet of the Brachiosaurus
     * may turn by 4: its walk and its run are two gaits, so the shifts of its legs are the largest.
     */
    @Test
    void aShareThatChangesGivesNoJump() {
        for (Model model : MODELS) {
            Animal animal = new Animal(model);
            for (int i = 0; i < 2 * POINTS; i++) {
                double point = i / (2.0 * POINTS);
                Map<String, BoneSnapshot> last = animal.poseAt(point, 0);
                for (int step = 1; step <= 50; step++) {
                    double share = step / 50.0;
                    Map<String, BoneSnapshot> now = animal.poseAt(point, share);
                    String when = model.name + " at " + point + ", share " + share + ", ";
                    for (BoneSnapshot bone : now.values()) {
                        String name = bone.getBone().name();
                        assertNoJump(last.get(name), bone, mostDegrees(model, name), when + name);
                    }
                    last = now;
                }
            }
        }
    }

    private static double mostDegrees(Model model, String bone) {
        if (model == TRICERATOPS && bone.equals("footRightFront")) {
            return 5;
        }
        boolean isHindFoot = bone.equals("footLeftRear") || bone.equals("footRightRear");
        return model == BRACHIOSAURUS && isHindFoot ? 4 : 3;
    }

    private static void assertNoJump(
            BoneSnapshot before, BoneSnapshot now, double most, String when) {
        double turned = degreesBetween(turnOnModel(before), turnOnModel(now));
        assertEquals(0, turned, most, when);
        assertArrayEquals(degrees(before), degrees(now), most, when);
    }

    /** One mix is read from its first bone to its last, and another one from the last back. */
    @Test
    void twoLegsAtTwoTimesDoNotDisturbEachOther() {
        for (Model model : MODELS) {
            Animal first = new Animal(model);
            Animal last = new Animal(model);
            Animation clip = first.gait.clip();
            int[] forward = new int[clip.boneAnimations().length];
            int[] backward = new int[forward.length];
            for (int i = 0; i < forward.length; i++) {
                forward[i] = i;
                backward[forward.length - 1 - i] = i;
            }
            double speed = (1.1 * model.gait.walkSpeed + 0.97 * model.gait.runSpeed) / 2;
            for (int tick = 0; tick < 60; tick++) {
                first.tick(speed / TICKS_PER_SECOND);
                last.tick(speed / TICKS_PER_SECOND);
                assertArrayEquals(first.read(0.5F, forward), last.read(0.5F, backward), model.name);
                double point = first.phase.pointAt(0.5F);
                double share = first.phase.shareAt(0.5F);
                assertMix(model, point, share, first.frame(0.5F), model.name);
            }
            assertEquals(0.5, first.phase.shareAt(1), 0.01, "both clips show");
        }
    }

    /**
     * The files of the female Tyrannosaurus are loaded again as those of the male, which has the
     * same bones. The step goes on at its point.
     */
    @Test
    void afterAReloadItReadsTheNewFiles() {
        Animal before = new Animal(REX);
        for (int tick = 0; tick < 30; tick++) {
            before.tick(0.23);
        }
        double point = before.phase.pointAt(0.5F);
        double share = before.phase.shareAt(0.5F);
        assertMix(REX, point, share, before.frame(0.5F), "before");

        Animal after = new Animal(MALE_REX, before.phase);

        assertTrue(share > 0.1 && share < 0.9, "both clips show: " + share);
        assertMix(MALE_REX, point, share, after.frame(0.5F), "after");
        double turned =
                degreesBetween(
                        turn(before.frame(0.5F).get("footLeft")),
                        turn(after.frame(0.5F).get("footLeft")));
        assertTrue(turned > 10 * DEGREES, "the new clips are others: " + turned);
    }

    @Test
    void aModelWithNoRunClipShowsItsWalk() {
        MixedGait gait =
                new MixedGait(MALE_REX.walk(), null, MALE_REX.numbers(), new GaitMix.Phase());
        for (double share : new double[] {0, 0.4, 1}) {
            Map<String, BoneSnapshot> shown = poseAt(MALE_REX, gait, 0.3, share);
            assertPose(MALE_REX.clipAt(MALE_REX.walk(), 0.3), shown, "share " + share);
        }
    }

    @Test
    void atShareZeroTheRunClipIsNotSampled() {
        int[] reads = {0};
        Animation run = counted(GALLIMIMUS.run(), reads);
        MixedGait gait =
                new MixedGait(GALLIMIMUS.walk(), run, GALLIMIMUS.numbers(), new GaitMix.Phase());

        poseAt(GALLIMIMUS, gait, 0.3, 0);
        poseAt(GALLIMIMUS, gait, 0.4, 0);
        assertEquals(0, reads[0]);

        poseAt(GALLIMIMUS, gait, 0.4, 0.01);
        assertTrue(reads[0] > 0, "the keys of this clip are counted");
    }

    /** Also when something asks for another pose in the middle of the frame. */
    @Test
    void aFrameShowsItsOwnPointAndIsWorkedOutOnce() {
        int[] reads = {0};
        Animal animal = new Animal(GALLIMIMUS, new GaitMix.Phase());
        animal.gait =
                new MixedGait(
                        counted(GALLIMIMUS.walk(), reads),
                        GALLIMIMUS.run(),
                        GALLIMIMUS.numbers(),
                        animal.phase);
        for (int tick = 0; tick < 30; tick++) {
            animal.tick(0.2);
        }
        ControllerState frame = state(animal.point(), 0.25F);
        double share = animal.phase.shareAt(0.25F);
        double point = animal.phase.pointAt(0.25F);

        Map<String, BoneSnapshot> shown = drawn(GALLIMIMUS, frame);
        int readsOfAFrame = reads[0];
        drawn(GALLIMIMUS, frame);
        assertEquals(readsOfAFrame, reads[0], "a second look at the same frame");

        assertTrue(share > 0 && share < 1, "both clips show");
        assertMix(GALLIMIMUS, point, share, shown, "the frame");
        animal.poseAt(0.7, 0.2);
        assertMix(GALLIMIMUS, point, share, drawn(GALLIMIMUS, frame), "after another pose");
    }

    /** From 170 to -170 degrees it is 20 degrees over the back, and not 340 over the front. */
    @Test
    void turnsAreMixedTheShortWay() {
        Animation walk = turned("walk", 170);
        Animation run = turned("run", -170);
        MixedGait gait = new MixedGait(walk, run, REX.numbers(), new GaitMix.Phase());

        BoneSnapshot shown = poseAt(REX, gait, 0.5, 0.25).get("head");

        double degrees = Math.toDegrees(shown.getRotX());
        // A quarter of the straight way between two turns is a little less than one of the angle.
        assertEquals(175, degrees, 0.1);
    }

    /** The mix gives a clip no value but its own time: no walk clip or run clip asks for more. */
    @Test
    void theClipsReadNothingButTheirOwnTime() {
        for (Model model : MODELS) {
            for (Animation clip : List.of(model.walk(), model.run())) {
                for (Variable variable : clip.usedVariables()) {
                    assertEquals(
                            MolangQueries.ANIM_TIME,
                            variable.name(),
                            model.name + ", " + clip.name());
                }
            }
        }
    }

    // What GeckoLib shows.

    /** The pose of the design for a point and a share, from GeckoLib's evaluation of each clip. */
    private static void assertMix(
            Model model,
            double point,
            double share,
            Map<String, BoneSnapshot> shown,
            String message) {
        Map<Double, Map<String, BoneSnapshot>> walks = new HashMap<>();
        Map<Double, Map<String, BoneSnapshot>> runs = new HashMap<>();
        shown.forEach((name, bone) -> {
            double shift = model.shiftOf(name);
            double walkPhase = fraction(point + share * shift);
            double runPhase = fraction(point - model.runShift - (1 - share) * shift);
            BoneSnapshot walk =
                    walks.computeIfAbsent(shift, _ -> model.clipAt(model.walk(), walkPhase))
                            .get(name);
            BoneSnapshot run =
                    runs.computeIfAbsent(shift, _ -> model.clipAt(model.run(), runPhase)).get(name);
            String where = message + ", " + name + " at " + point + ", share " + share;
            assertBone(walk, run, share, bone, where);
        });
    }

    /** One bone is the mix of its poses in the two clips. */
    private static void assertBone(
            BoneSnapshot walk, BoneSnapshot run, double share, BoneSnapshot shown, String where) {
        double turned = degreesBetween(mixed(turn(walk), turn(run), share), turn(shown));
        assertEquals(0, turned, DEGREES, where);
        double[] walkPlace = place(walk);
        double[] runPlace = place(run);
        double[] mixedPlace = new double[walkPlace.length];
        for (int i = 0; i < mixedPlace.length; i++) {
            mixedPlace[i] = walkPlace[i] + share * (runPlace[i] - walkPlace[i]);
        }
        assertArrayEquals(mixedPlace, place(shown), PLACES, where);
    }

    /** The straight mix of two turns, the short way, normalised. */
    private static Quaterniond mixed(Quaterniond walk, Quaterniond run, double share) {
        double runShare = walk.dot(run) < 0 ? -share : share;
        double walkShare = 1 - share;
        return new Quaterniond(
                        walkShare * walk.x + runShare * run.x,
                        walkShare * walk.y + runShare * run.y,
                        walkShare * walk.z + runShare * run.z,
                        walkShare * walk.w + runShare * run.w)
                .normalize();
    }

    /** Compares each axis of each bone, as GeckoLib adds it to the turn of the model. */
    private static void assertPose(
            Map<String, BoneSnapshot> expected, Map<String, BoneSnapshot> shown, String when) {
        assertEquals(expected.keySet(), shown.keySet(), when);
        expected.forEach((name, bone) -> {
            BoneSnapshot now = shown.get(name);
            String where = when + ", " + name;
            assertArrayEquals(degrees(bone), degrees(now), DEGREES, where);
            assertArrayEquals(place(bone), place(now), PLACES, where);
        });
    }

    private static double[] degrees(BoneSnapshot bone) {
        return new double[] {
            Math.toDegrees(bone.getRotX()),
            Math.toDegrees(bone.getRotY()),
            Math.toDegrees(bone.getRotZ())
        };
    }

    /** The place in pixels and the size of a bone. */
    private static double[] place(BoneSnapshot bone) {
        return new double[] {
            bone.getTranslateX(),
            bone.getTranslateY(),
            bone.getTranslateZ(),
            bone.getScaleX(),
            bone.getScaleY(),
            bone.getScaleZ()
        };
    }

    /** The turn that a clip gives a bone, in the order in which GeckoLib turns it. */
    private static Quaterniond turn(BoneSnapshot bone) {
        return new Quaterniond().rotationZYX(bone.getRotZ(), bone.getRotY(), bone.getRotX());
    }

    /** The turn that is drawn: GeckoLib adds the angles of the clip to those of the model. */
    private static Quaterniond turnOnModel(BoneSnapshot bone) {
        GeoBone model = bone.getBone();
        return new Quaterniond()
                .rotationZYX(
                        model.baseRotZ() + bone.getRotZ(),
                        model.baseRotY() + bone.getRotY(),
                        model.baseRotX() + bone.getRotX());
    }

    private static double degreesBetween(Quaterniond from, Quaterniond to) {
        return Math.toDegrees(2 * Math.acos(Math.min(1, Math.abs(from.dot(to)))));
    }

    private static double fraction(double value) {
        return value - Math.floor(value);
    }

    /**
     * The bones as GeckoLib draws them on a frame. A bone that the clip lacks is at rest, and one
     * that the model lacks is not drawn.
     */
    private static Map<String, BoneSnapshot> drawn(Model model, ControllerState frame) {
        Map<String, BoneSnapshot> pose = new HashMap<>();
        for (Animation clip : List.of(model.walk(), model.run())) {
            for (BoneAnimation bone : clip.boneAnimations()) {
                GeoBone drawn = model.bones.get(bone.boneName());
                if (drawn != null) {
                    pose.put(drawn.name(), BoneSnapshot.create(drawn));
                }
            }
        }
        AnimationProcessor.createBoneSnapshots(frame, name -> Optional.ofNullable(pose.get(name)));
        return pose;
    }

    private static ControllerState state(AnimationPoint point, float partialTick) {
        return new ControllerState(
                point,
                null,
                -1,
                0,
                false,
                null,
                new Frame(partialTick),
                new Reference2DoubleOpenHashMap<>());
    }

    private static Map<String, BoneSnapshot> poseAt(
            Model model, MixedGait gait, double point, double share) {
        Map<String, BoneSnapshot> pose = new HashMap<>();
        gait.poseAt(
                point,
                share,
                (name, transform, x, y, z) -> {
                    GeoBone drawn = model.bones.get(name);
                    if (drawn == null) {
                        return;
                    }
                    BoneSnapshot bone = pose.computeIfAbsent(name, _ -> BoneSnapshot.create(drawn));
                    switch (transform) {
                        case ROTATION -> bone.setRotation(x, y, z);
                        case TRANSLATION -> bone.setTranslation(x, y, z);
                        case SCALE -> bone.setScale(x, y, z);
                    }
                });
        return pose;
    }

    // Clips.

    /** A clip whose keys count each time that something reads them. */
    private static Animation counted(Animation clip, int[] reads) {
        BoneAnimation[] bones =
                Arrays.stream(clip.boneAnimations())
                        .map(bone ->
                                new BoneAnimation(
                                        bone.boneName(),
                                        counted(bone.rotationKeyFrames(), reads),
                                        counted(bone.positionKeyFrames(), reads),
                                        counted(bone.scaleKeyFrames(), reads)))
                        .toArray(BoneAnimation[]::new);
        return clipOf(clip.name(), clip.length(), bones);
    }

    private static KeyframeStack counted(KeyframeStack keys, int[] reads) {
        return new KeyframeStack(
                counted(keys.xKeyframes(), reads),
                counted(keys.yKeyframes(), reads),
                counted(keys.zKeyframes(), reads));
    }

    private static Keyframe[] counted(Keyframe[] keys, int[] reads) {
        return Arrays.stream(keys)
                .map(key ->
                        new Keyframe(
                                key.startTime(),
                                key.length(),
                                counted(key.startValue(), reads),
                                counted(key.endValue(), reads),
                                key.easingType(),
                                key.easingArgs()))
                .toArray(Keyframe[]::new);
    }

    private static MathValue counted(MathValue value, int[] reads) {
        return state -> {
            reads[0]++;
            return value.get(state);
        };
    }

    /** A clip that turns the head round its side axis and holds it there. */
    private static Animation turned(String name, double degrees) {
        Constant angle = new Constant(Math.toRadians(degrees));
        Keyframe[] key = {new Keyframe(0, 0, angle, angle)};
        KeyframeStack turns = new KeyframeStack(key, new Keyframe[0], new Keyframe[0]);
        return clipOf(
                name,
                1,
                new BoneAnimation("head", turns, KeyframeStack.EMPTY, KeyframeStack.EMPTY));
    }

    private static Animation clipOf(String name, double length, BoneAnimation... bones) {
        return Animation.create(
                name, length, LoopType.LOOP, bones, Animation.KeyframeMarkers.EMPTY);
    }

    /** One animal with its step. */
    private static final class Animal {
        private final Model model;
        private final GaitMix.Phase phase;
        private MixedGait gait;

        Animal(Model model) {
            this(model, new GaitMix.Phase());
        }

        Animal(Model model, GaitMix.Phase phase) {
            this.model = model;
            this.phase = phase;
            this.gait = new MixedGait(model.walk(), model.run(), model.numbers(), phase);
        }

        /** Walks for one tick: a way in blocks, below 0 backward. */
        void tick(double way) {
            this.phase.tick(way, Math.abs(way) * TICKS_PER_SECOND, this.model.numbers());
        }

        AnimationPoint point() {
            return AnimationPoint.createFor(this.gait.clip(), null, LoopType.LOOP, 0);
        }

        /** The bones on a frame, by the made clip. */
        Map<String, BoneSnapshot> frame(float partialTick) {
            return drawn(this.model, state(point(), partialTick));
        }

        Map<String, BoneSnapshot> poseAt(double point, double share) {
            return MixedGaitTest.poseAt(this.model, this.gait, point, share);
        }

        /** The turn of each bone round x on a frame, read in an order of the bones. */
        float[] read(float partialTick, int[] order) {
            ControllerState frame = state(point(), partialTick);
            float[] turns = new float[order.length];
            for (int bone : order) {
                turns[bone] =
                        AnimationProcessor.findAnimationPointValue(
                                null,
                                frame,
                                frame.animationPoint(),
                                null,
                                bone,
                                AnimationPoint.Transform.ROTATION,
                                AnimationPoint.Axis.X,
                                null);
            }
            return turns;
        }
    }

    private record Frame(float partialTick) implements GeoRenderState {
        /** In the game GeckoLib gives each state its data. */
        @Override
        public Map<DataTicket<?>, Object> getDataMap() {
            return Map.of();
        }

        @Override
        public float getPartialTick() {
            return this.partialTick;
        }
    }

    /** The paces that the two clips are made for, in blocks per second, and the ways of a cycle. */
    private record Gait(double walkSpeed, double runSpeed, double walkCycle, double runCycle) {}

    /** The files of one model, and its gait numbers. */
    private static final class Model {
        private final String name;
        private final String walkName;
        private final String runName;
        private final Gait gait;
        private final double runShift;

        /** Left hind, right hind, left front, right front. */
        private final double[] legShifts;

        private final Map<String, GeoBone> bones = new HashMap<>();
        private final Map<String, Animation> clips;

        Model(String name, String runName, Gait gait, double runShift, double... legShifts) {
            this(name, "move.walk", runName, gait, runShift, legShifts);
        }

        Model(
                String name,
                String walkName,
                String runName,
                Gait gait,
                double runShift,
                double... legShifts) {
            this.name = name;
            this.walkName = walkName;
            this.runName = runName;
            this.gait = gait;
            this.runShift = runShift;
            this.legShifts = legShifts;
            Identifier id = Identifier.fromNamespaceAndPath("projectnublar", name);
            String modelFile = "models/entity/" + name + ".geo.json";
            for (GeoBone bone :
                    read(modelFile, Geometry.GSON, Geometry.class).bake(id).topLevelBones()) {
                add(bone);
            }
            String clipFile = "animations/entity/" + name + ".animation.json";
            this.clips =
                    read(clipFile, ActorAnimations.GSON, ActorAnimations.class)
                            .bake(id, MathParser.create())
                            .animations();
        }

        private void add(GeoBone bone) {
            this.bones.put(bone.name(), bone);
            for (GeoBone child : bone.children()) {
                add(child);
            }
        }

        private static <T> T read(String file, Gson gson, Class<T> type) {
            String path = "/assets/projectnublar/geckolib/" + file;
            try (Reader reader =
                    new InputStreamReader(
                            Objects.requireNonNull(
                                    MixedGaitTest.class.getResourceAsStream(path), path),
                            StandardCharsets.UTF_8)) {
                return gson.fromJson(reader, type);
            } catch (IOException failure) {
                throw new UncheckedIOException(failure);
            }
        }

        Animation walk() {
            return this.clips.get(this.walkName);
        }

        Animation run() {
            return this.clips.get(this.runName);
        }

        GaitMix.Numbers numbers() {
            return new GaitMix.Numbers(
                    this.gait.walkSpeed,
                    this.gait.runSpeed,
                    this.gait.walkCycle,
                    this.gait.runCycle,
                    walk().length() * TICKS_PER_SECOND,
                    run().length() * TICKS_PER_SECOND,
                    this.runShift,
                    this.legShifts,
                    START_PHASE,
                    0,
                    0);
        }

        /** The shift of the leg of a bone, by its name; 0 for the body and the arms of a biped. */
        double shiftOf(String bone) {
            Leg leg = Leg.ofBone(bone);
            if (leg == null) {
                return 0;
            }
            boolean isBiped = this.legShifts.length == 2;
            return switch (leg) {
                case LEFT -> this.legShifts[0];
                case RIGHT -> this.legShifts[1];
                case FRONT_LEFT -> isBiped ? 0 : this.legShifts[2];
                case FRONT_RIGHT -> isBiped ? 0 : this.legShifts[3];
            };
        }

        /** The bones at a phase of a clip, 0 to 1, by GeckoLib alone, from a new point. */
        Map<String, BoneSnapshot> clipAt(Animation clip, double phase) {
            double time = phase * clip.length();
            return drawn(
                    this,
                    state(AnimationPoint.createFor(clip, null, LoopType.LOOP, time), Float.NaN));
        }
    }
}
