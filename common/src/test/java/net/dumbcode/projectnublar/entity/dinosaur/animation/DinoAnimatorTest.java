package net.dumbcode.projectnublar.entity.dinosaur.animation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationProcessor;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.state.AnimationTest;
import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.animation.state.ControllerState;
import com.geckolib.cache.animation.Animation;
import com.geckolib.cache.animation.BakedAnimations;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.cache.model.GeoLocator;
import com.geckolib.loading.loader.GeckoLibGsonLoader;
import com.geckolib.loading.math.MathParser;
import com.geckolib.loading.math.MolangQueries;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.dumbcode.projectnublar.util.DinoAnimationAvailability;
import net.minecraft.resources.Identifier;
import net.minecraft.util.GsonHelper;

import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** The two controllers in render order, with the clips from each species file. */
class DinoAnimatorTest {
    private static final double TOLERANCE = 1.0E-8;

    private enum Order {
        FRAME_FIRST,
        TICK_FIRST
    }

    private enum Clock {
        EXACT,
        MILLISECONDS
    }

    private enum Species {
        VELOCIRAPTOR("velociraptor"),
        TYRANNOSAURUS("tyrannosaurus_rex"),
        BRACHIOSAURUS("brachiosaurus"),
        DILOPHOSAURUS("dilophosaurus"),
        GALLIMIMUS("gallimimus"),
        TRICERATOPS("triceratops");

        final BakedAnimations clips;

        Species(String name) {
            String file = "entity/" + name + ".animation.json";
            var input =
                    DinoAnimatorTest.class.getResourceAsStream(
                            "/assets/projectnublar/geckolib/animations/" + file);
            assertNotNull(input, file);
            try (Reader reader = new InputStreamReader(input, StandardCharsets.UTF_8)) {
                clips =
                        new GeckoLibGsonLoader()
                                .bakeGeckoLibAnimationsFile(
                                        Identifier.fromNamespaceAndPath("projectnublar", file),
                                        GsonHelper.parse(reader),
                                        MathParser.createWithDeduplication());
            } catch (IOException e) {
                throw new UncheckedIOException(file, e);
            }
        }

        RawAnimation clip(AnimationChoice choice, int variant) {
            int[] available = choice.availableIndices(name -> clips.getAnimation(name) != null);
            assertTrue(variant < available.length, this + " " + choice);
            return DinoAnimationAvailability.raw(choice, available[variant]);
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {20, 60, 144})
    void anActionThatStartsBetweenTwoTicksStartsOneClip(int fps) {
        for (Order order : Order.values()) {
            checkAction(fps, order, Species.TYRANNOSAURUS, AnimationChoice.ATTACK, "attack2");
            checkAction(fps, order, Species.TYRANNOSAURUS, AnimationChoice.EAT, "eat2");
            checkAction(fps, order, Species.BRACHIOSAURUS, AnimationChoice.DRINK, "Drinking2");
            checkAction(fps, order, Species.GALLIMIMUS, AnimationChoice.CALL, "calling");
            checkAction(fps, order, Species.GALLIMIMUS, AnimationChoice.SENTRY, "sentry");
            checkAction(fps, order, Species.GALLIMIMUS, AnimationChoice.STARTLED, "startled");
        }
    }

    private static void checkAction(
            int fps, Order order, Species species, AnimationChoice choice, String expected) {
        Scene scene = new Scene(species, fps, order);
        scene.play(fps);
        scene.attacking = choice == AnimationChoice.ATTACK;
        scene.eating = choice == AnimationChoice.EAT;
        scene.drinking = choice == AnimationChoice.DRINK;
        scene.shot =
                switch (choice) {
                    case CALL -> OneShotAction.CALLING;
                    case SENTRY -> OneShotAction.SENTRY;
                    case STARTLED -> OneShotAction.STARTLED;
                    default -> OneShotAction.NONE;
                };
        scene.variant = scene.shot == OneShotAction.NONE ? 1 : 0;
        if (order == Order.TICK_FIRST) {
            scene.tick();
            assertEquals(List.of(choice), scene.picks, scene.toString());
        }
        scene.render();
        assertEquals(List.of(expected), scene.starts, scene.toString());
        if (order == Order.FRAME_FIRST) {
            scene.tick();
        }
        scene.play(fps / 4);
        if (choice == AnimationChoice.CALL) {
            assertFirstPostKeyReached(scene.body, "hips");
        } else if (choice == AnimationChoice.DRINK) {
            assertFirstPostKeyReached(scene.body, "ChestCubee");
        }
        scene.play(fps - 1 - fps / 4);
        assertEquals(List.of(choice), scene.picks, scene.toString());
        assertEquals(List.of(expected), scene.starts, scene.toString());
    }

    @ParameterizedTest
    @ValueSource(ints = {20, 60, 144})
    void twoAttacksInARowMakeTwoPicksAndTwoStarts(int fps) {
        for (Order order : Order.values()) {
            for (int second : List.of(0, 1)) {
                Scene scene = new Scene(Species.VELOCIRAPTOR, fps, order);
                scene.attacking = true;
                scene.play(fps);
                // Only one path sees the end. A tick alone leaves the first timeline in place.
                scene.attacking = false;
                if (order == Order.FRAME_FIRST) {
                    scene.tick();
                } else {
                    scene.render();
                }
                scene.variant = second;
                scene.attacking = true;
                if (order == Order.TICK_FIRST) {
                    scene.tick();
                }
                scene.render();
                if (second == 0) {
                    assertFirstPostKeyReached(scene.body, "forearmRight");
                }
                if (order == Order.FRAME_FIRST) {
                    scene.tick();
                }
                scene.play(fps - 1);
                assertEquals(List.of(AnimationChoice.ATTACK, AnimationChoice.ATTACK), scene.picks);
                assertEquals(List.of("attack1", second == 0 ? "attack1" : "attack2"), scene.starts);
            }
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {20, 60, 144})
    void anActionThatAHigherActionCutsStartsOnceMore(int fps) {
        for (Order order : Order.values()) {
            Scene scene = new Scene(Species.TYRANNOSAURUS, fps, order);
            scene.eating = true;
            scene.variant = 1;
            scene.play(fps);
            scene.attacking = true;
            scene.variant = 0;
            scene.play(fps);
            scene.attacking = false;
            scene.play(fps);
            assertEquals(List.of(AnimationChoice.EAT, AnimationChoice.ATTACK), scene.picks);
            assertEquals(List.of("eat2", "attack1", "eat2"), scene.starts);
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {20, 60, 144})
    void noBoneTurnsMoreThan25DegreesInAFrameWhenAnAttackStartsOutOfARun(int fps) {
        for (Species species : List.of(Species.VELOCIRAPTOR, Species.TYRANNOSAURUS)) {
            for (Order order : Order.values()) {
                for (Clock clock : Clock.values()) {
                    for (int variant : List.of(0, 1)) {
                        checkRunAttack(new Scene(species, fps, order, clock), variant, 0.5);
                        checkRunAttack(new Scene(species, fps, order, clock), variant, 1);
                        checkRunAttack(new Scene(species, fps, order, clock), variant, 1.25);
                    }
                }
            }
        }
    }

    private static void checkRunAttack(Scene scene, int variant, double rate) {
        scene.startRun(rate);
        Map<String, Quaternionf> previous = scene.rotations();
        assertFalse(previous.isEmpty());

        // attack1 leaves the feet running. At 20 fps the uninterrupted run alone can turn
        // a foot 51 degrees. At those speeds check every run-only bone against a second run.
        Scene run = null;
        if (variant == 0 && scene.fps == 20 && rate >= 1) {
            run = new Scene(scene.species, scene.fps, scene.order, scene.clock);
            run.startRun(rate);
            assertEquals(previous, run.rotations());
        }

        scene.variant = variant;
        scene.attacking = true;
        for (int frame = 0; frame < scene.fps / 2; frame++) {
            scene.frame();
            if (variant == 0) {
                assertFirstPostKeyReached(
                        scene.body,
                        scene.species == Species.VELOCIRAPTOR ? "forearmRight" : "jawLower1");
            }
            Map<String, Quaternionf> next = scene.rotations();
            assertTrue(next.keySet().containsAll(previous.keySet()), scene.toString());
            Map<String, Quaternionf> stride = runOnlyBones(run);
            String pose = scene + " " + scene.starts + " at " + rate;
            for (var entry : next.entrySet()) {
                String name = entry.getKey();
                if (stride.containsKey(name)) {
                    assertEquals(stride.get(name), entry.getValue(), () -> pose + " " + name);
                    continue;
                }
                Quaternionf before = previous.getOrDefault(name, new Quaternionf());
                double dot = Math.abs(before.dot(entry.getValue()));
                double degrees = Math.toDegrees(2 * Math.acos(Math.min(1, dot)));
                assertTrue(degrees <= 25, () -> pose + " " + name + " turned " + degrees);
            }
            previous = next;
        }
        assertEquals(List.of(variant == 0 ? "attack1" : "attack2"), scene.starts);
        assertFalse(scene.main.isTransitioning());
    }

    private static Map<String, Quaternionf> runOnlyBones(@Nullable Scene run) {
        if (run == null) {
            return Map.of();
        }
        run.frame();
        Map<String, Quaternionf> stride = run.rotations();
        for (var bone : run.species.clips.getAnimation("attack1").boneAnimations()) {
            stride.remove(bone.boneName());
        }
        return stride;
    }

    /** These clips start with a rotation post key baked just after zero. */
    private static void assertFirstPostKeyReached(ControllerState state, String name) {
        var point = state.animationPoint();
        var bone =
                Arrays.stream(point.animation().boneAnimations())
                        .filter(candidate -> candidate.boneName().equals(name))
                        .findFirst()
                        .orElseThrow();
        double first = bone.rotationKeyFrames().xKeyframes()[0].startTime();
        assertTrue(first > 0, name);
        assertTrue(point.animTime() >= first, name + " sampled at " + point.animTime());
    }

    @ParameterizedTest
    @ValueSource(ints = {20, 60, 144})
    void theBlendFromRunToWalkLastsFiveTicks(int fps) {
        checkBlend(fps, MovementGait.Gait.RUN, MovementGait.Gait.WALK, 2.2);
        for (Order order : Order.values()) {
            for (Clock clock : Clock.values()) {
                checkBlend(
                        new Scene(Species.GALLIMIMUS, fps, order, clock),
                        MovementGait.Gait.IDLE,
                        MovementGait.Gait.WALK,
                        0.75);
            }
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {20, 60, 144})
    void theBlendFromWalkToRunLastsFiveTicks(int fps) {
        checkBlend(fps, MovementGait.Gait.WALK, MovementGait.Gait.RUN, 0.6);
    }

    private static void checkBlend(
            int fps, MovementGait.Gait from, MovementGait.Gait to, double rate) {
        for (Species species : Species.values()) {
            for (Order order : Order.values()) {
                for (Clock clock : Clock.values()) {
                    checkBlend(new Scene(species, fps, order, clock), from, to, rate);
                }
            }
        }
    }

    private static void checkBlend(
            Scene scene, MovementGait.Gait from, MovementGait.Gait to, double rate) {
        scene.gait = from;
        scene.rate = from == MovementGait.Gait.RUN ? 1.6 : 0.4;
        scene.play(scene.fps);
        assertFalse(scene.movement.isTransitioning());
        scene.switchGait(to, rate);
        double start = scene.getAnimatableAge();
        for (int frame = 0; frame <= scene.fps / 4; frame++) {
            double elapsed = (scene.getAnimatableAge() - start) / 20;
            scene.frame();
            assertEquals(
                    elapsed, scene.movement.getCurrentTimelineTime(), TOLERANCE, scene.toString());
            if (frame < scene.fps / 4) {
                assertTrue(scene.movement.isTransitioning(), scene.toString());
                assertEquals(1, scene.movement.getAnimationSpeed(), TOLERANCE);
            }
        }
        // At exactly five ticks, the sum can round just below the stage boundary.
        assertEquals(0.25, scene.movement.getTimeline().stages()[0].endTime(), TOLERANCE);
        if (scene.species == Species.GALLIMIMUS && to == MovementGait.Gait.WALK) {
            assertFirstPostKeyReached(scene.legs, "legMiddleRight");
            // move.walk starts at -7.75 degrees on X. GeckoLib reverses that axis when baking.
            Map<String, BoneSnapshot> bones = new HashMap<>();
            Scene.apply(scene.legs, bones);
            assertEquals(
                    7.75,
                    Math.toDegrees(bones.get("legMiddleRight").getRotX()),
                    0.001,
                    scene.toString());
        }
        scene.frame();
        assertFalse(scene.movement.isTransitioning(), scene.toString());
    }

    @ParameterizedTest
    @ValueSource(ints = {20, 60, 144})
    void theLegsHaveTheGaitsRateAfterTheBlend(int fps) {
        for (Species species : Species.values()) {
            for (Order order : Order.values()) {
                for (Clock clock : Clock.values()) {
                    checkStride(
                            new Scene(species, fps, order, clock), MovementGait.Gait.WALK, 1.95);
                    checkStride(
                            new Scene(species, fps, order, clock), MovementGait.Gait.WALK, 0.75);
                    checkStride(new Scene(species, fps, order, clock), MovementGait.Gait.RUN, 2);
                }
            }
        }
    }

    private static void checkStride(Scene scene, MovementGait.Gait gait, double rate) {
        scene.gait =
                gait == MovementGait.Gait.WALK ? MovementGait.Gait.RUN : MovementGait.Gait.WALK;
        scene.rate = 0.6;
        scene.play(scene.fps / 2);
        scene.switchGait(gait, 2.2);
        scene.play(scene.fps / 4);
        assertEquals(1, scene.movement.getAnimationSpeed(), TOLERANCE);
        scene.rate = rate;
        scene.frame();
        if (scene.movement.isTransitioning()) {
            scene.frame();
        }
        double length = scene.legs.animationPoint().animation().length();
        double blend = scene.movement.getTimeline().stages()[0].endTime();
        boolean wrapped = false;
        int frames = (int) Math.ceil(length * scene.fps / rate) + 2;
        for (int i = 0; i < frames; i++) {
            assertEquals(rate, scene.movement.getAnimationSpeed(), TOLERANCE, scene.toString());
            double time = scene.movement.getCurrentTimelineTime();
            double elapsed = (scene.age(scene.frame) - scene.age(scene.frame - 1)) / 20;
            scene.frame();
            double step = scene.movement.getCurrentTimelineTime() - time;
            if (step < 0) {
                wrapped = true;
                step += length;
            }
            assertEquals(rate * elapsed, step, TOLERANCE, scene.toString());
            // The displayed sample may be one post-key offset ahead at the start of a loop.
            assertEquals(
                    scene.movement.getCurrentTimelineTime() - blend,
                    scene.movement.getCurrentAnimationTime(),
                    1.0E-5,
                    scene.toString());
        }
        assertTrue(wrapped, scene.toString());
    }

    /** The tick and the frame read the same flags. Only a frame can load a GeckoLib timeline. */
    private static final class Scene extends GeoModel<Scene>
            implements GeoAnimatable, GeoRenderState {
        private final Species species;
        private final int fps;
        private final Order order;
        private final Clock clock;
        private final List<AnimationChoice> picks = new ArrayList<>();
        private final List<String> starts = new ArrayList<>();
        private final DinoAnimator.Actions actions = new DinoAnimator.Actions(this::pick);
        private final RestartableAnimationController<Scene> movement =
                new RestartableAnimationController<>(
                        "movement", DinoAnimator.MOVEMENT_TRANSITION_TICKS, this::move);
        private final RestartableAnimationController<Scene> main =
                new RestartableAnimationController<>(
                        "dino_controller", DinoAnimator.MAIN_TRANSITION_TICKS, this::act);

        private MovementGait.Gait gait = MovementGait.Gait.IDLE;
        private @Nullable MovementGait.Gait nextGait;
        private double nextRate;
        private double rate = 1;
        private boolean attacking;
        private boolean drinking;
        private boolean eating;
        private OneShotAction shot = OneShotAction.NONE;
        private int variant;
        private int frame;
        private @Nullable ControllerState legs;
        private @Nullable ControllerState body;

        Scene(Species species, int fps, Order order) {
            this(species, fps, order, Clock.EXACT);
        }

        Scene(Species species, int fps, Order order, Clock clock) {
            this.species = species;
            this.fps = fps;
            this.order = order;
            this.clock = clock;
            movement.setSoundKeyframeHandler(event -> {});
            main.setSoundKeyframeHandler(event -> {});
        }

        private RawAnimation pick(AnimationChoice choice) {
            picks.add(choice);
            return species.clip(choice, variant);
        }

        private void startRun(double speed) {
            gait = MovementGait.Gait.RUN;
            rate = speed;
            play(fps / 2);
        }

        /** Schedule a gait change at a tick boundary. Leave the first new frame for the test. */
        private void switchGait(MovementGait.Gait next, double rate) {
            nextGait = next;
            nextRate = rate;
            if (order == Order.FRAME_FIRST) {
                frame();
            }
        }

        private void tick() {
            if (nextGait != null) {
                gait = nextGait;
                rate = nextRate;
                nextGait = null;
            }
            observeActions();
        }

        private @Nullable DinoAnimator.Action observeActions() {
            return actions.observe(attacking, shot, drinking, eating);
        }

        private PlayState act(AnimationTest<Scene> state) {
            DinoAnimator.Action action = observeActions();
            return action == null
                    ? DinoAnimator.stopController(state)
                    : action.play(state, movement, gait);
        }

        private PlayState move(AnimationTest<Scene> state) {
            if (gait == MovementGait.Gait.IDLE) {
                return DinoAnimator.blendToRest(state);
            }
            AnimationChoice choice =
                    gait == MovementGait.Gait.RUN ? AnimationChoice.RUN : AnimationChoice.WALK;
            return DinoAnimator.playGait(state, species.clip(choice, 0), rate, main);
        }

        private void play(int frames) {
            for (int i = 0; i < frames; i++) {
                frame();
            }
        }

        private void frame() {
            boolean tickDue = frame == 0 || frame * 20 / fps != (frame - 1) * 20 / fps;
            if (tickDue && order == Order.TICK_FIRST) {
                tick();
            }
            render();
            if (tickDue && order == Order.FRAME_FIRST) {
                tick();
            }
        }

        private void render() {
            legs = extract(movement);
            var previous = main.getTimeline();
            body = extract(main);
            if (body != null && previous != main.getTimeline()) {
                starts.add(body.animationPoint().animation().name());
            }
            frame++;
        }

        private @Nullable ControllerState extract(
                RestartableAnimationController<Scene> controller) {
            var actor =
                    new MolangQueries.Actor<>(
                            this,
                            this,
                            controller,
                            getAnimatableAge(),
                            getPartialTick(),
                            null,
                            null,
                            null);
            return controller.extractControllerState(this, this, null, actor, this);
        }

        private Map<String, Quaternionf> rotations() {
            Map<String, BoneSnapshot> bones = new HashMap<>();
            apply(legs, bones);
            apply(body, bones);
            Map<String, Quaternionf> result = new HashMap<>();
            bones.forEach((name, bone) ->
                    result.put(
                            name,
                            new Quaternionf()
                                    .rotationZYX(bone.getRotZ(), bone.getRotY(), bone.getRotX())));
            return result;
        }

        private static void apply(
                @Nullable ControllerState state, Map<String, BoneSnapshot> bones) {
            if (state != null) {
                AnimationProcessor.createBoneSnapshots(
                        state, name -> Optional.of(bones.computeIfAbsent(name, Scene::snapshot)));
            }
        }

        private static BoneSnapshot snapshot(String name) {
            return BoneSnapshot.create(
                    new GeoBone(null, name, new GeoBone[0], new GeoLocator[0], 0, 0, 0, 0, 0, 0) {
                        @Override
                        public <R extends GeoRenderState> void render(
                                RenderPassInfo<R> pass,
                                PoseStack poses,
                                VertexConsumer buffer,
                                int light,
                                int overlay,
                                int color) {}
                    });
        }

        @Override
        public double getAnimatableAge() {
            return age(frame);
        }

        private double age(int index) {
            return clock == Clock.MILLISECONDS
                    ? Math.round(1000.0 * index / fps) / 50.0
                    : 20.0 * index / fps;
        }

        @Override
        public float getPartialTick() {
            double age = getAnimatableAge();
            return (float) (age - Math.floor(age));
        }

        @Override
        public Animation getBakedAnimation(Scene animatable, String name) {
            Animation clip = species.clips.getAnimation(name);
            assertNotNull(clip, species + " " + name);
            return clip;
        }

        @Override
        public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {}

        @Override
        public AnimatableInstanceCache getAnimatableInstanceCache() {
            return null;
        }

        @Override
        public Identifier getModelResource(GeoRenderState state) {
            return null;
        }

        @Override
        public Identifier getTextureResource(GeoRenderState state) {
            return null;
        }

        @Override
        public Identifier getAnimationResource(Scene animatable) {
            return null;
        }

        @Override
        public String toString() {
            return species + " " + fps + " fps " + clock + " " + order + " frame " + frame;
        }
    }
}
