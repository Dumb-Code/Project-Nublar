package net.dumbcode.projectnublar.entity.dinosaur.animation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationProcessor;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.animation.state.ControllerState;
import com.geckolib.cache.animation.Animation;
import com.geckolib.cache.animation.BakedAnimations;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.cache.model.GeoLocator;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.loading.loader.GeckoLibGsonLoader;
import com.geckolib.loading.math.MathParser;
import com.geckolib.loading.math.MolangQueries;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.animation.IdleHabits;
import net.dumbcode.projectnublar.entity.dinosaur.animation.RestartableAnimationController.HandOver;
import net.dumbcode.projectnublar.util.DinoAnimationAvailability;
import net.minecraft.resources.Identifier;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.Test;

/**
 * The poses of an animal whose model file lacks a clip that the other files have. The two Sorna
 * files have no clip for the rest, and the one of the Velociraptor has no main idle. The real files
 * play in a real GeckoLib controller, at 60 frames per second, as {@link DinoAnimator#main} asks
 * for them. A test looks at one bone that the clip moves far.
 */
class MissingClipPoseTest {
    private static final String RAPTOR = "velociraptor_sorna";
    private static final String BRACHIOSAURUS = "brachiosaurus_sorna";

    private static final int FRAMES_PER_TICK = 3;

    /** An animal sits for 69 ticks before it rests. */
    private static final int SIT_FRAMES = 69 * FRAMES_PER_TICK;

    /** A blend lasts 5 ticks. */
    private static final int BLEND_FRAMES = 15;

    private static final double DELTA = 1.0E-3;

    private final RandomSource random = RandomSource.create(5);

    /**
     * The hips of a raptor that lies are 19 units lower. The clip ends after 1.375 s, long before
     * the rest begins, and its last frame stays for a rest of 5 minutes.
     */
    @Test
    void aSornaVelociraptorLiesForItsWholeRest() throws IOException {
        Animal raptor = new Animal(RAPTOR, "hips");
        raptor.play(ModelClips::lieDown, SIT_FRAMES);
        assertEquals(-19, raptor.height(), DELTA, "the raptor does not lie at the end of the sit");

        for (int frame = 0; frame < 5 * 60 * 20 * FRAMES_PER_TICK; frame++) {
            raptor.frame(clips -> clips.rest(true));
            assertEquals(-19, raptor.height(), DELTA, "frame " + frame + " of the rest");
        }
    }

    /**
     * The clip of the Brachiosaurus lasts 8.25 s, longer than the sit. It goes on in the rest
     * without a new start: the belly moves on from the middle of its way to 0.9 units, and stays
     * there.
     */
    @Test
    void aSornaBrachiosaurusFinishesLyingDownInItsRest() throws IOException {
        Animal brachiosaurus = new Animal(BRACHIOSAURUS, "belly");
        brachiosaurus.play(ModelClips::lieDown, SIT_FRAMES);
        double before = brachiosaurus.height();
        assertTrue(
                before > 0.6 && before < 0.8, "the sit ends in the middle of the clip: " + before);

        for (int frame = 0; frame < 1000; frame++) {
            brachiosaurus.frame(clips -> clips.rest(true));
            double height = brachiosaurus.height();
            // The belly has moved after 89 ticks with the blend, 20 of them in the rest.
            if (frame > 20 * FRAMES_PER_TICK) {
                assertEquals(0.9, height, DELTA, "frame " + frame + " of the rest");
            } else {
                assertEquals(before, height, 0.01, "a jump in frame " + frame + " of the rest");
            }
            before = height;
        }
    }

    /** A player who comes near an animal that lies does not see it stand up and lie down again. */
    @Test
    void anAnimalThatComesIntoViewAtRestLies() throws IOException {
        Animal raptor = new Animal(RAPTOR, "hips");
        Animal brachiosaurus = new Animal(BRACHIOSAURUS, "belly");
        raptor.frame(clips -> clips.rest(false));
        brachiosaurus.frame(clips -> clips.rest(false));

        for (int frame = 1; frame < 1000; frame++) {
            raptor.frame(clips -> clips.rest(false));
            brachiosaurus.frame(clips -> clips.rest(false));
            assertEquals(-19, raptor.height(), DELTA, "the raptor in frame " + frame);
            assertEquals(0.9, brachiosaurus.height(), DELTA, "the other in frame " + frame);
        }
    }

    /** With no known start of the rest the animal lies in the first frame that shows it again. */
    @Test
    void anAnimalThatComesBackIntoViewAtRestLiesInTheFirstFrame() throws IOException {
        Animal raptor = new Animal(RAPTOR, "hips");
        raptor.play(_ -> idleNamed("sniffair"), 90);

        raptor.frameAfterAGap(
                clips -> clips.idle(raptor.ticks(), 5, IdleHabits.DEFAULT, this.random));
        raptor.frameAfterAGap(clips -> clips.rest(false));

        assertEquals(-19, raptor.height(), DELTA, "the first frame");
        for (int frame = 1; frame < 200; frame++) {
            raptor.frame(clips -> clips.rest(false));
            assertEquals(-19, raptor.height(), DELTA, "frame " + frame);
        }
    }

    /**
     * A sniffing raptor lifts its body. Where the main idle comes next, the body goes back in even
     * steps, and the raptor stands in its base pose with no clip.
     */
    @Test
    void aSornaVelociraptorStandsStillInPlaceOfTheMainIdle() throws IOException {
        Animal raptor = new Animal(RAPTOR, "hips");
        raptor.play(_ -> idleNamed("sniffair"), 90);
        double sniffing = raptor.pitch();
        assertTrue(Math.abs(sniffing) > 0.5, "the body does not move in the sniff: " + sniffing);

        for (int frame = 0; frame < BLEND_FRAMES; frame++) {
            raptor.frame(ModelClips::mainIdle);
            double expected = sniffing * (1 - frame / (double) BLEND_FRAMES);
            assertEquals(expected, raptor.pitch(), DELTA, "frame " + frame + " of the blend");
        }
        for (int frame = 0; frame < 1000; frame++) {
            raptor.frame(ModelClips::mainIdle);
            assertEquals(0, raptor.pitch(), DELTA, "frame " + frame + " of the stand");
        }
        assertFalse(raptor.controller.isAnimatingBones(), "a clip plays");
    }

    /**
     * The flinch stands a resting raptor up. After it the raptor lies down again as at the first
     * time: its hips never drop by more than 2 of the 19 units in one frame.
     */
    @Test
    void aSornaVelociraptorHitAtRestLiesDownAgainWithoutAJump() throws IOException {
        Animal raptor = new Animal(RAPTOR, "hips");
        raptor.play(clips -> clips.rest(false), 100);
        assertEquals(-19, raptor.height(), DELTA, "the raptor does not rest");
        raptor.play(clips -> clips.first(AnimationChoice.FLINCH), 28 * FRAMES_PER_TICK);
        double before = raptor.height();
        assertTrue(before > -2, "the flinch does not stand the raptor up: " + before);

        for (int frame = 0; frame < 40 * FRAMES_PER_TICK; frame++) {
            raptor.frame(clips -> clips.rest(true));
            assertEquals(before, raptor.height(), 2, "a jump in frame " + frame + " of the rest");
            before = raptor.height();
        }
        assertEquals(-19, raptor.height(), DELTA, "the raptor does not lie again");
    }

    /** The raptor has no clip to get up either: it blends from the lying pose to the stand. */
    @Test
    void aSornaVelociraptorGetsUpFromTheLyingPose() throws IOException {
        Animal raptor = new Animal(RAPTOR, "hips");
        raptor.play(ModelClips::lieDown, SIT_FRAMES);
        raptor.play(clips -> clips.rest(true), 100);

        for (int frame = 0; frame < BLEND_FRAMES; frame++) {
            raptor.frame(ModelClips::mainIdle);
            double expected = -19 * (1 - frame / (double) BLEND_FRAMES);
            assertEquals(expected, raptor.height(), DELTA, "frame " + frame + " of the rise");
        }
        raptor.play(ModelClips::mainIdle, 10);
        assertEquals(0, raptor.height(), DELTA, "the raptor does not stand");
    }

    /** This file has one attack clip. A second attack plays it from its first frame. */
    @Test
    void aSecondAttackWithTheSameClipStartsAgain() throws IOException {
        Animal brachiosaurus = new Animal(BRACHIOSAURUS, "belly");
        brachiosaurus.clips.startAttack(this.random);
        brachiosaurus.play(clips -> clips.attack(this.random), 90);
        assertTrue(brachiosaurus.controller.getCurrentAnimationTime() > 1);

        brachiosaurus.clips.startAttack(this.random);
        brachiosaurus.frame(clips -> clips.attack(this.random));

        assertEquals(0, brachiosaurus.controller.getCurrentAnimationTime(), DELTA);
    }

    /** Loads the animation file of a model of the mod, as GeckoLib does: a new object each time. */
    static BakedAnimations load(String model) throws IOException {
        String path =
                "/assets/projectnublar/geckolib/animations/entity/" + model + ".animation.json";
        InputStream stream = MissingClipPoseTest.class.getResourceAsStream(path);
        try (Reader reader =
                new InputStreamReader(
                        Objects.requireNonNull(stream, path), StandardCharsets.UTF_8)) {
            return new GeckoLibGsonLoader()
                    .bakeGeckoLibAnimationsFile(
                            Constants.modLoc("entity/" + model),
                            GsonHelper.parse(reader),
                            MathParser.createWithDeduplication());
        }
    }

    private static RawAnimation idleNamed(String name) {
        for (int index = 0; index < AnimationChoice.IDLE.size(); index++) {
            if (AnimationChoice.IDLE.name(index).equals(name)) {
                return DinoAnimationAvailability.raw(AnimationChoice.IDLE, index);
            }
        }
        throw new IllegalArgumentException(name);
    }

    /** An animal with the main controller alone, and the pose of one of its bones. */
    private static final class Animal implements GeoAnimatable {
        private final BakedAnimations file;
        private final GeoBone bone;
        private final ModelClips clips;
        private final RestartableAnimationController<Animal> controller;
        private final GeoModel<Animal> model = new FileModel();
        private final GeoRenderState renderState = new Frame();

        private Function<ModelClips, RawAnimation> state = ModelClips::lieDown;
        private double age;
        private BoneSnapshot pose;

        private Animal(String model, String bone) throws IOException {
            this.file = load(model);
            this.bone = new NamedBone(bone);
            this.pose = BoneSnapshot.create(this.bone);
            Identifier id = Constants.modLoc(model);
            this.clips = ModelClips.of(null, id, (_, choice) -> this.available(choice));
            this.controller =
                    new RestartableAnimationController<>(
                            "main",
                            DinoAnimator.MAIN_TRANSITION_TICKS,
                            test ->
                                    DinoAnimator.show(
                                            test,
                                            this.clips,
                                            this.state.apply(this.clips),
                                            null,
                                            HandOver.SHARED_BONES));
        }

        private int[] available(AnimationChoice choice) {
            return DinoAnimationAvailability.inFile(this.file, choice);
        }

        private void play(Function<ModelClips, RawAnimation> state, int frames) {
            for (int frame = 0; frame < frames; frame++) {
                this.frame(state);
            }
        }

        /** Draws the first frame after 10 seconds in which no frame drew the animal. */
        private void frameAfterAGap(Function<ModelClips, RawAnimation> state) {
            this.age += 200;
            this.renderState.addGeckolibData(RestartableAnimationController.BACK_IN_VIEW, true);
            frame(state);
            this.renderState.getDataMap().clear();
        }

        /** Draws one frame in which the animal is asked for this clip. */
        private void frame(Function<ModelClips, RawAnimation> state) {
            this.state = state;
            this.age += 1D / FRAMES_PER_TICK;
            float partialTick = this.renderState.getPartialTick();
            MolangQueries.Actor<Animal> actor =
                    new MolangQueries.Actor<>(
                            this,
                            this.renderState,
                            this.controller,
                            this.age,
                            partialTick,
                            null,
                            null,
                            null);
            ControllerState drawn =
                    this.controller.extractControllerState(
                            this, this.renderState, null, actor, this.model);
            this.pose = BoneSnapshot.create(this.bone);
            if (drawn != null) {
                AnimationProcessor.createBoneSnapshots(
                        drawn,
                        name ->
                                name.equals(this.bone.name())
                                        ? Optional.of(this.pose)
                                        : Optional.empty());
            }
        }

        private long ticks() {
            return (long) this.age;
        }

        private double height() {
            return this.pose.getTranslateY();
        }

        private double pitch() {
            return this.pose.getRotX();
        }

        @Override
        public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {}

        @Override
        public AnimatableInstanceCache getAnimatableInstanceCache() {
            return null;
        }

        /** A partial tick of 1 would ask the Minecraft client for its clock. */
        private final class Frame implements GeoRenderState {
            private final Map<DataTicket<?>, Object> data = new IdentityHashMap<>();

            /** In the game GeckoLib gives each state its data. */
            @Override
            public Map<DataTicket<?>, Object> getDataMap() {
                return this.data;
            }

            @Override
            public float getPartialTick() {
                return 0.5F;
            }

            @Override
            public double getAnimatableAge() {
                return Animal.this.age;
            }
        }

        private final class FileModel extends GeoModel<Animal> {
            @Override
            public Identifier getModelResource(GeoRenderState renderState) {
                return null;
            }

            @Override
            public Identifier getTextureResource(GeoRenderState renderState) {
                return null;
            }

            @Override
            public Identifier getAnimationResource(Animal animal) {
                return null;
            }

            @Override
            public Animation getBakedAnimation(Animal animal, String name) {
                return Objects.requireNonNull(
                        Animal.this.file.getAnimation(name), "asked for a missing clip: " + name);
            }
        }
    }

    private static final class NamedBone extends GeoBone {
        private NamedBone(String name) {
            super(null, name, new GeoBone[0], new GeoLocator[0], 0, 0, 0, 0, 0, 0);
        }

        @Override
        public <R extends GeoRenderState> void render(
                RenderPassInfo<R> renderPassInfo,
                PoseStack poseStack,
                VertexConsumer buffer,
                int packedLight,
                int packedOverlay,
                int renderColor) {}
    }
}
