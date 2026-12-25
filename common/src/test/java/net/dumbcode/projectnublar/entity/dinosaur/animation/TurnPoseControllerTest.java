package net.dumbcode.projectnublar.entity.dinosaur.animation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationProcessor;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.EasingType;
import com.geckolib.animation.object.LoopType;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.state.AnimationTest;
import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.animation.state.ControllerState;
import com.geckolib.cache.animation.Animation;
import com.geckolib.cache.animation.BoneAnimation;
import com.geckolib.cache.animation.Keyframe;
import com.geckolib.cache.animation.KeyframeStack;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.cache.model.GeoLocator;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.loading.math.value.Constant;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import net.dumbcode.projectnublar.entity.dinosaur.animation.DinoAnimator.TurnPoseController;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.Test;

/**
 * The turn pose over the steps of a turn (D1115), with the real GeckoLib classes: the walk bends
 * the hips and a thigh, and the pose bends both too. A frame's pose is the two angles, in radians.
 */
class TurnPoseControllerTest {
    private static final String HIPS = "hips";
    private static final String THIGH = "thighLeft";
    private static final double WALK_HIPS = 0.1;
    private static final double WALK_THIGH = 0.5;
    private static final double LEFT = -0.2;
    private static final double RIGHT = 0.2;
    private static final double TOLERANCE = 1.0E-5;

    /** Three render frames per tick, for a blend of 5 ticks. */
    private static final int BLEND_FRAMES = 15;

    private static final Animation WALK_CLIP =
            held("move.walk", 1, LoopType.LOOP, WALK_HIPS, WALK_THIGH);

    /** GeckoLib gives a clip that is one pose, with no length in its file, this length. */
    private static final Animation LEFT_CLIP =
            held("turn_left", Double.MAX_VALUE, LoopType.HOLD_ON_LAST_FRAME, LEFT, 0.9);

    private static final Animation RIGHT_CLIP =
            held("turn_right", Double.MAX_VALUE, LoopType.HOLD_ON_LAST_FRAME, RIGHT, 0.9);

    private @Nullable RawAnimation pose;
    private double age;
    private final Animatable animatable = new Animatable();
    private final RestartableAnimationController<Animatable> walk =
            new RestartableAnimationController<>(
                    "movement",
                    0,
                    test -> {
                        test.controller().setAnimation(RawAnimation.begin().thenLoop("move.walk"));
                        return PlayState.CONTINUE;
                    });
    private final TurnPoseController<Animatable> turn =
            new TurnPoseController<>(
                    "turn_pose", DinoAnimator.MOVEMENT_TRANSITION_TICKS, this::turnHandler);
    private final Map<String, GeoBone> bones = Map.of(HIPS, bone(HIPS), THIGH, bone(THIGH));

    private final GeoModel<Animatable> model =
            new GeoModel<>() {
                @Override
                public Identifier getModelResource(GeoRenderState renderState) {
                    return null;
                }

                @Override
                public Identifier getTextureResource(GeoRenderState renderState) {
                    return null;
                }

                @Override
                public Identifier getAnimationResource(Animatable animatable) {
                    return null;
                }

                @Override
                public Animation getBakedAnimation(Animatable animatable, String name) {
                    return switch (name) {
                        case "turn_left" -> LEFT_CLIP;
                        case "turn_right" -> RIGHT_CLIP;
                        default -> WALK_CLIP;
                    };
                }
            };

    /** Partial tick 0.5: at 1.0 GeckoLib asks the Minecraft client for its delta tracker. */
    private final GeoRenderState renderState =
            new GeoRenderState() {
                /** In the game GeckoLib gives each state its data. */
                @Override
                public Map<DataTicket<?>, Object> getDataMap() {
                    return Map.of();
                }

                @Override
                public float getPartialTick() {
                    return 0.5F;
                }

                @Override
                public double getAnimatableAge() {
                    return TurnPoseControllerTest.this.age;
                }
            };

    /** The hips get the walk and the pose, and the thigh keeps the walk alone: it steps on. */
    @Test
    void thePoseBendsTheBodyAndLeavesTheLegsToTheWalk() {
        this.pose = RawAnimation.begin().thenPlayAndHold("turn_left");
        play(BLEND_FRAMES + 5);
        assertPose(WALK_HIPS + LEFT, play(1));
        assertPose(WALK_HIPS + LEFT, play(200));
    }

    @Test
    void thePoseBlendsInAndOutOverTheTransitionTicks() {
        this.pose = RawAnimation.begin().thenPlayAndHold("turn_right");
        for (int i = 0; i < BLEND_FRAMES; i++) {
            assertPose(WALK_HIPS + RIGHT * i / BLEND_FRAMES, play(1));
        }
        play(10);
        this.pose = null;
        for (int i = 0; i < BLEND_FRAMES; i++) {
            assertPose(WALK_HIPS + RIGHT * (BLEND_FRAMES - i) / BLEND_FRAMES, play(1));
        }
        assertPose(WALK_HIPS, play(5));
        assertNull(this.turn.getCurrentRawAnimation(), "nothing plays after the blend");
    }

    /** A turn that changes its side goes from one pose straight to the other. */
    @Test
    void aTurnToTheOtherSideBlendsFromPoseToPose() {
        this.pose = RawAnimation.begin().thenPlayAndHold("turn_left");
        play(BLEND_FRAMES + 10);
        this.pose = RawAnimation.begin().thenPlayAndHold("turn_right");
        for (int i = 0; i < BLEND_FRAMES; i++) {
            assertPose(WALK_HIPS + LEFT + (RIGHT - LEFT) * i / BLEND_FRAMES, play(1));
        }
        play(5);
        assertPose(WALK_HIPS + RIGHT, play(1));
    }

    /** The real clips: what the pose keeps of them, with no leg, no foot and no arm. */
    @Test
    void ofTheRealClipsOnlyTheBonesOfTheBodyAreKept() throws IOException {
        Set<String> bodyOfRaptor =
                Set.of(
                        "hips",
                        "shoulders",
                        "belly1",
                        "neck1",
                        "head",
                        "tail1",
                        "tail2",
                        "tail3",
                        "tail4");
        assertEquals(bodyOfRaptor, bodyBones("velociraptor", "turn_left"));
        assertEquals(with(bodyOfRaptor, "tailLower"), bodyBones("velociraptor", "turn_right"));
        // The model has no bone "neck": GeckoLib skips it.
        Set<String> bodyOfRex = with(with(bodyOfRaptor, "tailLower"), "neck");
        for (String file : Set.of("tyrannosaurus_rex", "tyrannosaurus_rex_male")) {
            assertEquals(bodyOfRex, bodyBones(file, "turn_left"), file);
            assertEquals(bodyOfRex, bodyBones(file, "turn_right"), file);
        }
    }

    private static Set<String> with(Set<String> names, String name) {
        Set<String> more = new HashSet<>(names);
        more.add(name);
        return more;
    }

    private static Set<String> bodyBones(String file, String clip) throws IOException {
        String path =
                "/assets/projectnublar/geckolib/animations/entity/" + file + ".animation.json";
        try (Reader reader =
                new InputStreamReader(
                        Objects.requireNonNull(
                                TurnPoseControllerTest.class.getResourceAsStream(path), path),
                        StandardCharsets.UTF_8)) {
            JsonObject clips =
                    JsonParser.parseReader(reader).getAsJsonObject().getAsJsonObject("animations");
            return clips.getAsJsonObject(clip).getAsJsonObject("bones").keySet().stream()
                    .filter(TurnPoseController::isBodyBone)
                    .collect(Collectors.toSet());
        }
    }

    /** The handler, as {@link DinoAnimator} has it: the pose while there is one, else the blend. */
    private PlayState turnHandler(AnimationTest<Animatable> test) {
        if (this.pose == null) {
            return DinoAnimator.blendToRest(test);
        }
        test.controller().setAnimation(this.pose);
        return PlayState.CONTINUE;
    }

    /** Plays some render frames and returns the angles of the hips and the thigh on the last. */
    private double[] play(int frames) {
        Map<String, BoneSnapshot> snapshots = new HashMap<>();
        for (int i = 0; i < frames; i++) {
            this.age += 1.0 / 3;
            this.bones.forEach((name, bone) -> snapshots.put(name, BoneSnapshot.create(bone)));
            apply(this.walk, snapshots);
            apply(this.turn, snapshots);
        }
        return new double[] {snapshots.get(HIPS).getRotX(), snapshots.get(THIGH).getRotX()};
    }

    private void apply(
            RestartableAnimationController<Animatable> controller,
            Map<String, BoneSnapshot> snapshots) {
        ControllerState state =
                controller.extractControllerState(
                        this.animatable, this.renderState, null, null, this.model);
        if (state != null) {
            AnimationProcessor.createBoneSnapshots(
                    state, name -> Optional.ofNullable(snapshots.get(name)));
        }
    }

    private static void assertPose(double hips, double[] pose) {
        assertEquals(hips, pose[0], TOLERANCE, "the hips");
        assertEquals(WALK_THIGH, pose[1], TOLERANCE, "the thigh");
    }

    /** A clip that holds the hips and the left thigh at one angle each. */
    private static Animation held(
            String name, double length, LoopType loop, double hips, double thigh) {
        return Animation.create(
                name,
                length,
                loop,
                new BoneAnimation[] {rotated(HIPS, hips), rotated(THIGH, thigh)},
                Animation.KeyframeMarkers.EMPTY);
    }

    private static BoneAnimation rotated(String bone, double angle) {
        return new BoneAnimation(
                bone,
                new KeyframeStack(key(angle), key(0), key(0)),
                KeyframeStack.EMPTY,
                KeyframeStack.EMPTY);
    }

    private static Keyframe[] key(double value) {
        Constant constant = new Constant(value);
        return new Keyframe[] {new Keyframe(0, 0, constant, constant, EasingType.LINEAR)};
    }

    private static GeoBone bone(String name) {
        return new GeoBone(null, name, new GeoBone[0], new GeoLocator[0], 0, 0, 0, 0, 0, 0) {
            @Override
            public <R extends GeoRenderState> void render(
                    RenderPassInfo<R> renderPassInfo,
                    PoseStack poseStack,
                    VertexConsumer buffer,
                    int packedLight,
                    int packedOverlay,
                    int renderColor) {}
        };
    }

    private static final class Animatable implements GeoAnimatable {
        @Override
        public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {}

        @Override
        public AnimatableInstanceCache getAnimatableInstanceCache() {
            return null;
        }
    }
}
