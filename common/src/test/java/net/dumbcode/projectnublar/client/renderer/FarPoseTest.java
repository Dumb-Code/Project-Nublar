package net.dumbcode.projectnublar.client.renderer;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.EasingType;
import com.geckolib.animation.object.LoopType;
import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.animation.state.ControllerState;
import com.geckolib.cache.animation.Animation;
import com.geckolib.cache.animation.BoneAnimation;
import com.geckolib.cache.animation.Keyframe;
import com.geckolib.cache.animation.KeyframeStack;
import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.constant.DataTickets;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.loading.math.value.Constant;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.client.model.GlowRig;
import net.dumbcode.projectnublar.client.renderer.bake.DrawnSkin;
import net.dumbcode.projectnublar.client.renderer.bake.DrawnSkin.View;
import net.dumbcode.projectnublar.entity.dinosaur.animation.RestartableAnimationController;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityDimensions;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.Test;

/**
 * Which pose a far animal shows in each frame. Real GeckoLib controllers play a clip that turns the
 * head by 1 radian per second, 60 frames per second, and GeckoLib's own render pass poses the
 * bones. So the turn of a drawn head tells the time of its pose.
 */
class FarPoseTest {
    private static final Identifier ANY = GlowRig.id("test");
    private static final float DELTA = 1.0E-4F;

    /** The largest side of a small body: it skips one frame more for each 20 blocks. */
    private static final double SMALL = 1;

    /** The largest side of a Tyrannosaurus: one frame more for each 40 blocks. */
    private static final double TYRANNOSAURUS = 4;

    private static final float NORMAL_FOV = 70;
    private static final float SPYGLASS_FOV = 7;

    private static final int FRAMES_PER_SECOND = 60;
    private static final int FRAMES_PER_TICK = 3;

    private static final RawAnimation TURN = RawAnimation.begin().thenLoop("turn");
    private static final RawAnimation JAW = RawAnimation.begin().thenLoop("jaw");
    private static final Map<String, Animation> CLIPS =
            Map.of("turn", clip("turn", "head"), "jaw", clip("jaw", "jaw"));

    private final BakedGeoModel shared = model();

    @Test
    void aKeptFrameShowsTheAnimalsOwnLastPoseNotTheBindPose() {
        Animal animal = new Animal(0, SMALL);
        animal.distance = 70;
        // Frames 1 and 2 are the first ones in view. Of the others it samples 4, 8, 12.
        List<Float> turns = animal.draw(1, 12);

        float[] expected = {0, 1, 1, 3, 3, 3, 3, 7, 7, 7, 7, 11};
        for (int i = 0; i < expected.length; i++) {
            assertEquals(expected[i] / FRAMES_PER_SECOND, turns.get(i), DELTA, "frame " + (i + 1));
        }

        // The clip also moves the head and makes it larger, and no clip touches the tail.
        animal.drawFrame(13);
        assertArrayEquals(
                new float[] {1 + 11F / 60, 1, 1, 0, 11F / 60, 0, 11F / 60, 0, 0},
                valuesOf(animal.pose.get("head")),
                DELTA);
        assertNull(animal.pose.get("tail"));
    }

    @Test
    void twoAnimalsOfOneModelNeverShowEachOthersPose() {
        Animal first = new Animal(0, SMALL);
        Animal second = new Animal(1, SMALL);
        first.distance = 30;
        second.distance = 30;
        first.draw(1, 61);
        second.draw(60, 61);

        // Each skips every second frame, the first one the odd frames and the second one the even.
        for (int frame = 62; frame < 82; frame++) {
            boolean isEven = frame % 2 == 0;
            float ofFirst = first.drawFrame(frame);
            float ofSecond = second.drawFrame(frame);
            int posedFirst = isEven ? frame - 1 : frame - 2;
            int posedSecond = isEven ? frame - 61 : frame - 60;
            assertEquals(posedFirst / 60F, ofFirst, DELTA, "the first in frame " + frame);
            assertEquals(posedSecond / 60F, ofSecond, DELTA, "the second in frame " + frame);
        }
    }

    /**
     * The first two frames: GeckoLib starts a clip at its first frame, whatever the animal asks
     * for.
     */
    @Test
    void theFirstFrameAlwaysSamples() {
        for (int id = 0; id < 4; id++) {
            Animal animal = new Animal(id, SMALL);
            animal.distance = 70;
            animal.age = 100;

            animal.drawFrame(41);
            assertEquals(View.FIRST, animal.drawn.view());
            assertEquals(1, animal.sampled, "the first frame of animal " + id);
            animal.drawFrame(42);
            assertEquals(2, animal.sampled, "the second frame of animal " + id);

            animal.draw(43, 46);
            assertEquals(3, animal.sampled, "one of the next four frames of animal " + id);
        }
    }

    @Test
    void aFrameAfterAGapAlwaysSamples() {
        for (int gap = 1; gap < 6; gap++) {
            Animal animal = new Animal(2, SMALL);
            animal.distance = 70;
            // It samples in the frames 2, 6, 10.
            float before = animal.draw(1, 7).getLast();
            assertEquals(5F / 60, before, DELTA);
            assertEquals(View.GOES_ON, animal.drawn.view());

            int back = 8 + gap;
            animal.age += gap / (double) FRAMES_PER_TICK;
            float shown = animal.drawFrame(back);
            assertEquals(View.BACK, animal.drawn.view(), "after " + gap + " frames");
            assertEquals((7F + gap) / 60, shown, DELTA, "after " + gap + " frames");

            assertEquals((8F + gap) / 60, animal.drawFrame(back + 1), DELTA, "the frame after it");
            assertEquals(View.GOES_ON, animal.drawn.view());
            int sampled = animal.sampled;
            animal.draw(back + 2, back + 5);
            assertEquals(sampled + 1, animal.sampled, "one of the next four frames");
        }
    }

    /** The previews of the Sequencer and the animal of a carcass have a negative entity id. */
    @Test
    void aDisplayAnimalAlwaysSamples() {
        Animal animal = new Animal(-1, SMALL);
        animal.distance = 1000;
        for (int frame = 1; frame <= 20; frame++) {
            assertEquals((frame - 1) / 60F, animal.drawFrame(frame), DELTA, "frame " + frame);
            assertEquals(1, animal.drawn.swayStrength());
            assertEquals(0, animal.drawn.seenDistance());
        }
        // Its clips never hear that it was away: its owner sets their time.
        animal.drawFrame(50);
        assertNotEquals(View.BACK, animal.drawn.view());
        // A carcass takes the state of its animal more than once in its first frame.
        int sampled = animal.sampled;
        animal.drawFrame(50);
        animal.drawFrame(50);
        assertEquals(sampled + 2, animal.sampled);
    }

    /** A Tyrannosaurus at 100 blocks skips two frames, and through a spyglass none. */
    @Test
    void throughASpyglassTheSkipIsThatOfTheSeenDistance() {
        Animal animal = new Animal(0, TYRANNOSAURUS);
        animal.distance = 100;
        animal.fov = 90;
        animal.draw(1, 2);
        assertEquals(20, animal.sampledIn(3, 62));

        animal.fov = NORMAL_FOV;
        assertEquals(20, animal.sampledIn(63, 122));

        animal.fov = SPYGLASS_FOV;
        assertEquals(60, animal.sampledIn(123, 182));

        animal.fov = NORMAL_FOV;
        assertEquals(20, animal.sampledIn(183, 242));
    }

    /**
     * The first line of a Tyrannosaurus is at 40 blocks. One that walks over it changes only 4
     * blocks past it, in each direction.
     */
    @Test
    void theSkipChangesFourBlocksPastItsLine() {
        Animal animal = new Animal(0, TYRANNOSAURUS);
        animal.distance = 39;
        animal.draw(1, 2);
        assertEquals(60, animal.sampledIn(3, 62));
        animal.distance = 43.9;
        assertEquals(60, animal.sampledIn(63, 122), "past the line, inside the margin");
        animal.distance = 44;
        assertEquals(30, animal.sampledIn(123, 182));

        animal.distance = 36.1;
        assertEquals(30, animal.sampledIn(183, 242), "back over the line, inside the margin");
        animal.distance = 36;
        assertEquals(60, animal.sampledIn(243, 302));
    }

    /** The line is at 32 blocks, with 4 blocks on each side in which nothing changes. */
    @Test
    void theSwayRunsAtTwentyEightBlocksAndNotAtThirtySix() {
        assertEquals(1, swayOfNewAnimalAt(28));
        assertEquals(1, swayOfNewAnimalAt(31.9));
        assertEquals(0, swayOfNewAnimalAt(32));
        assertEquals(0, swayOfNewAnimalAt(36));

        Animal animal = new Animal(0, TYRANNOSAURUS);
        animal.distance = 28;
        animal.draw(1, 30);
        animal.distance = 35.9;
        animal.draw(31, 60);
        assertEquals(1, animal.drawn.swayStrength(), "between the line and the margin");

        // It fades out over 5 ticks, which are 15 frames, and does not jump.
        animal.distance = 36;
        for (int i = 1; i <= 15; i++) {
            animal.drawFrame(60 + i);
            assertEquals(1 - i / 15F, animal.drawn.swayStrength(), DELTA, "frame " + i);
        }
        animal.draw(76, 90);
        assertEquals(0, animal.drawn.swayStrength());

        animal.distance = 28.1;
        animal.draw(91, 120);
        assertEquals(0, animal.drawn.swayStrength(), "between the line and the margin");
        animal.distance = 28;
        animal.drawFrame(121);
        assertEquals(1 / 15F, animal.drawn.swayStrength(), DELTA);
        animal.draw(122, 140);
        assertEquals(1, animal.drawn.swayStrength());

        // Nobody saw the way, so nothing fades. Through a spyglass 100 blocks are 10.
        animal.distance = 100;
        animal.drawFrame(150);
        assertEquals(0, animal.drawn.swayStrength());
        animal.fov = SPYGLASS_FOV;
        animal.drawFrame(160);
        assertEquals(1, animal.drawn.swayStrength());
    }

    /** The fade lasts 5 ticks: 7.5 frames at 30 frames per second, and 60 frames at 240. */
    @Test
    void theSwayFadesInTheSameTimeAtEveryFrameRate() {
        assertFadeLasts(7.5, 1.5);
        assertFadeLasts(60, 12);
    }

    private void assertFadeLasts(double frames, double framesPerTick) {
        Animal animal = new Animal(0, TYRANNOSAURUS);
        animal.framesPerTick = framesPerTick;
        animal.distance = 28;
        animal.draw(1, 10);
        animal.distance = 36;
        for (int i = 1; i <= 70; i++) {
            animal.drawFrame(10 + i);
            float expected = (float) Math.max(0, 1 - i / frames);
            assertEquals(
                    expected,
                    animal.drawn.swayStrength(),
                    DELTA,
                    "frame " + i + " at " + framesPerTick + " frames per tick");
        }
    }

    private float swayOfNewAnimalAt(double distance) {
        Animal animal = new Animal(0, TYRANNOSAURUS);
        animal.distance = distance;
        animal.drawFrame(1);
        return animal.drawn.swayStrength();
    }

    /** A pose after three held frames is that of its time, not the next one of the clip. */
    @Test
    void theClipClockGoesOnInAKeptFrame() {
        Animal far = new Animal(0, SMALL);
        Animal near = new Animal(0, SMALL);
        far.distance = 70;
        near.distance = 5;

        for (int frame = 1; frame <= 120; frame++) {
            float ofNear = near.drawFrame(frame);
            float ofFar = far.drawFrame(frame);
            assertEquals((frame - 1) / 60F, ofNear, DELTA, "the near one in frame " + frame);
            assertEquals(
                    (frame - 1) / 60D,
                    far.controller.getCurrentAnimationTime(),
                    DELTA,
                    "the clip of the far one in frame " + frame);
            if (frame % 4 == 0) {
                assertEquals(ofNear, ofFar, DELTA, "the far one in frame " + frame);
            }
        }
        assertEquals(120, near.sampled);
        assertEquals(2 + 30, far.sampled);
    }

    /** With shaders a shadow draws the animal a second time in the same frame. */
    @Test
    void aSecondExtractionOfAFrameReusesTheDecision() {
        Animal animal = new Animal(0, SMALL);
        animal.distance = 30;
        animal.draw(1, 9);

        // Frame 10 samples. The camera of the shadow is somewhere else.
        float body = animal.drawFrame(10);
        animal.distance = 500;
        animal.age -= 1D / FRAMES_PER_TICK;
        assertEquals(body, animal.drawFrame(10));
        assertEquals(30, animal.drawn.seenDistance());
        assertEquals(View.GOES_ON, animal.drawn.view());

        animal.distance = 30;
        assertEquals(body, animal.drawFrame(11), "the held pose of frame 10");
        assertEquals(11F / 60, animal.drawFrame(12), DELTA);
    }

    /** An invisible animal is in view, and no pass poses it. */
    @Test
    void aNewPoseThatNoPassTookStaysDue() {
        Animal animal = new Animal(0, SMALL);
        animal.distance = 70;
        animal.draw(1, 10);
        animal.extract(11);
        animal.extract(12);
        animal.extract(13);

        assertEquals(13F / 60, animal.drawFrame(14), DELTA);
    }

    @Test
    void anotherModelInViewTakesTwoNewPoses() {
        Animal animal = new Animal(0, SMALL);
        animal.distance = 70;
        animal.draw(1, 12);

        animal.model = model();
        assertEquals(12F / 60, animal.drawFrame(13), DELTA);
        assertEquals(13F / 60, animal.drawFrame(14), DELTA);
        assertEquals(13F / 60, animal.drawFrame(15), DELTA);
        assertEquals(View.GOES_ON, animal.drawn.view());
    }

    /** A jaw that an attack opened closes with the next pose, also in the held frames after it. */
    @Test
    void aBoneThatOnlyAnOlderClipMovedGoesBack() {
        Animal animal = new Animal(0, SMALL);
        animal.distance = 30;
        animal.clip = JAW;
        animal.draw(1, 20);
        assertNotNull(animal.pose.get("jaw"));

        animal.clip = TURN;
        animal.drawFrame(22);
        assertNotNull(animal.pose.get("head"));
        assertNull(animal.pose.get("jaw"));
        animal.drawFrame(23);
        animal.drawFrame(24);
        animal.drawFrame(25);
        assertNotNull(animal.pose.get("head"));
        assertNull(animal.pose.get("jaw"));
    }

    /** The box of the species, not the live one; an animal with no size yet counts as an adult. */
    @Test
    void theSizeForTheSkipIsTheLargestSideTimesTheSizeRatio() {
        EntityDimensions tall = EntityDimensions.scalable(2, 5);
        EntityDimensions wide = EntityDimensions.scalable(4, 3);

        assertEquals(5, FarPose.largestSide(tall, 1));
        assertEquals(1, FarPose.largestSide(tall, 0.2), DELTA);
        assertEquals(6, FarPose.largestSide(wide, 1.5));
        assertEquals(4, FarPose.largestSide(wide, Double.NaN));
    }

    /** Four bones: a body, and on it a head with a jaw, and a tail. */
    private static BakedGeoModel model() {
        BakedGeoModel model =
                new GlowRig()
                        .model("test", "body - 0 0", "head body 4 0", "jaw head 8 0", "tail body");
        // The model that stands in for a missing one needs a loader.
        return new BakedGeoModel(model.topLevelBones(), model.locators(), model.properties()) {
            @Override
            public boolean isMissingno() {
                return false;
            }
        };
    }

    /** A clip of 100 seconds that turns, lifts and widens one bone, by 1 per second. */
    private static Animation clip(String name, String bone) {
        KeyframeStack turn = new KeyframeStack(ramp(0), still(0), still(0));
        KeyframeStack lift = new KeyframeStack(still(0), ramp(0), still(0));
        KeyframeStack widen = new KeyframeStack(ramp(1), still(1), still(1));
        return Animation.create(
                name,
                100,
                LoopType.LOOP,
                new BoneAnimation[] {new BoneAnimation(bone, turn, lift, widen)},
                Animation.KeyframeMarkers.EMPTY);
    }

    private static Keyframe[] ramp(double start) {
        return keys(start, start + 100);
    }

    private static Keyframe[] still(double value) {
        return keys(value, value);
    }

    private static Keyframe[] keys(double start, double end) {
        return new Keyframe[] {
            new Keyframe(0, 0, new Constant(start), new Constant(start), EasingType.LINEAR),
            new Keyframe(100, 100, new Constant(start), new Constant(end), EasingType.LINEAR)
        };
    }

    private static float[] valuesOf(BoneSnapshot pose) {
        return new float[] {
            pose.getScaleX(), pose.getScaleY(), pose.getScaleZ(),
            pose.getTranslateX(), pose.getTranslateY(), pose.getTranslateZ(),
            pose.getRotX(), pose.getRotY(), pose.getRotZ()
        };
    }

    /** An animal of the shared model, with one controller, and the pose of its last pass. */
    private final class Animal implements GeoAnimatable {
        private final int id;
        private final double largestSide;
        private final DrawnSkin drawn = new DrawnSkin();
        private final AnimationController<Animal> controller =
                new RestartableAnimationController<>(
                        "clips", 0, test -> test.setAndContinue(this.clip));
        private final Renderer renderer = new Renderer(this);

        private BakedGeoModel model = FarPoseTest.this.shared;
        private RawAnimation clip = TURN;
        private double distance;
        private float fov = NORMAL_FOV;
        private double age;
        private double framesPerTick = FRAMES_PER_TICK;

        /** How often the clips posed the bones. */
        private int sampled;

        /** The bones that the last pass moved, and only those. */
        private final Map<String, BoneSnapshot> pose = new HashMap<>();

        private Animal(int id, double largestSide) {
            this.id = id;
            this.largestSide = largestSide;
        }

        /** Draws the frames of this range and returns the turn of the head in each. */
        private List<Float> draw(int from, int to) {
            List<Float> turns = new ArrayList<>();
            for (int frame = from; frame <= to; frame++) {
                turns.add(drawFrame(frame));
            }
            return turns;
        }

        /** Draws the frames of this range and returns how many of them have a new pose. */
        private int sampledIn(int from, int to) {
            int before = this.sampled;
            draw(from, to);
            return this.sampled - before;
        }

        /** Draws one frame, and returns the turn of the head; 0 when nothing moves it. */
        private float drawFrame(int frame) {
            RenderPassInfo<LivingEntityRenderState> pass =
                    RenderPassInfo.create(
                            this.renderer, extract(frame), new PoseStack(), null, true);
            this.pose.clear();
            pass.renderPosed(() -> {
                for (GeoBone bone : this.model.boneLookup().get().values()) {
                    if (bone.frameSnapshot != null) {
                        this.pose.put(bone.name(), bone.frameSnapshot);
                    }
                }
            });
            BoneSnapshot head = this.pose.get("head");
            return head == null ? 0 : head.getRotX();
        }

        /** What the renderer and then GeckoLib take from the animal for a frame. */
        private State extract(int frame) {
            this.age += 1 / this.framesPerTick;
            State state = new State(this.age);
            FarPose.decide(
                    this.drawn,
                    this.id,
                    this.distance,
                    this.fov,
                    this.largestSide,
                    this.age,
                    frame);
            state.addGeckolibData(FarPose.DRAWN, this.drawn);
            ControllerState clips =
                    this.controller.extractControllerState(
                            this, state, null, null, this.renderer.model);
            state.addGeckolibData(
                    DataTickets.ANIMATION_CONTROLLER_STATES, new ControllerState[] {clips});
            return state;
        }

        @Override
        public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {}

        @Override
        public AnimatableInstanceCache getAnimatableInstanceCache() {
            return null;
        }
    }

    /** The render state of an animal. In the game GeckoLib adds the data to vanilla's class. */
    private static final class State extends LivingEntityRenderState {
        private final Map<DataTicket<?>, Object> data = new IdentityHashMap<>();
        private final double age;

        private State(double age) {
            this.age = age;
        }

        @Override
        public Map<DataTicket<?>, Object> getDataMap() {
            return this.data;
        }

        @Override
        public double getAnimatableAge() {
            return this.age;
        }

        /** A partial tick of 1 would ask the Minecraft client for its clock. */
        @Override
        public float getPartialTick() {
            return 0.5F;
        }
    }

    /** A renderer that poses its animal as the one of the mod does, and draws nothing. */
    private static final class Renderer
            implements GeoRenderer<GeoAnimatable, Void, LivingEntityRenderState> {
        private final GeoModel<Animal> model;
        private final FarPose poses;

        private Renderer(Animal animal) {
            this.poses =
                    new FarPose((pass, snapshots) -> {
                        animal.sampled++;
                        GeoRenderer.super.applyAnimationControllers(pass, snapshots);
                    });
            this.model =
                    new GeoModel<>() {
                        @Override
                        public Identifier getModelResource(GeoRenderState renderState) {
                            return ANY;
                        }

                        @Override
                        public Identifier getTextureResource(GeoRenderState renderState) {
                            return ANY;
                        }

                        @Override
                        public Identifier getAnimationResource(Animal animatable) {
                            return ANY;
                        }

                        @Override
                        public BakedGeoModel getBakedModel(Identifier location) {
                            return animal.model;
                        }

                        @Override
                        public Animation getBakedAnimation(Animal animatable, String name) {
                            return CLIPS.get(name);
                        }
                    };
        }

        @Override
        public void applyAnimationControllers(
                RenderPassInfo<LivingEntityRenderState> pass, BoneSnapshots snapshots) {
            this.poses.pose(pass, List.copyOf(pass.model().boneLookup().get().values()), snapshots);
        }

        @Override
        public GeoModel<GeoAnimatable> getGeoModel() {
            return cast(this.model);
        }

        @SuppressWarnings("unchecked") // The only animal of this renderer is the one of its model.
        private static GeoModel<GeoAnimatable> cast(GeoModel<?> model) {
            return (GeoModel<GeoAnimatable>) model;
        }

        @Override
        public LivingEntityRenderState createRenderState(
                GeoAnimatable animatable, @Nullable Void relatedObject) {
            return new State(0);
        }

        @Override
        public void fireCompileRenderLayersEvent() {}

        @Override
        public void fireCompileRenderStateEvent(
                GeoAnimatable animatable,
                @Nullable Void relatedObject,
                LivingEntityRenderState renderState,
                float partialTick) {}

        @Override
        public boolean firePreRenderEvent(
                RenderPassInfo<LivingEntityRenderState> renderPassInfo,
                SubmitNodeCollector renderTasks) {
            return true;
        }
    }
}
