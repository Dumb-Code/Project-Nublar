package net.dumbcode.projectnublar.entity.dinosaur.animation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.object.LoopType;
import com.geckolib.animation.state.AnimationTest;
import com.geckolib.animation.state.ControllerState;
import com.geckolib.cache.animation.Animation;
import com.geckolib.cache.animation.BakedAnimations;
import com.geckolib.cache.animation.BoneAnimation;
import com.geckolib.cache.animation.keyframeevent.CustomInstructionKeyframeData;
import com.geckolib.cache.animation.keyframeevent.ParticleKeyframeData;
import com.geckolib.cache.animation.keyframeevent.SoundKeyframeData;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.loading.math.MolangQueries;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import com.sun.management.ThreadMXBean;
import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.client.renderer.bake.BakerRig;
import net.dumbcode.projectnublar.client.renderer.detail.RenderNotices;
import net.dumbcode.projectnublar.entity.dinosaur.BareDinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * {@link DinoAnimator#preview}: a clip that an operator plays on an animal in place of every other
 * one. A real dinosaur with its four controllers in real GeckoLib code, with the clips of the mod's
 * own files, at 60 frames per second.
 */
class ClipPreviewTest {
    private static final Identifier FEMALE = Constants.modLoc("tyrannosaurus_rex");
    private static final Identifier MALE = Constants.modLoc("tyrannosaurus_rex_male");

    private static final int FRAMES_PER_TICK = 3;

    /** The roar lasts 12.06 seconds. */
    private static final int ROAR_TICKS = 242;

    /** The blend of 5 ticks into a clip, and one more. */
    private static final int BLEND_TICKS = 6;

    private static final int CALLS = 1_000;
    private static final int ROUNDS = 5;
    private static final double FRAME_SECONDS = 1 / 60.0;
    private static final double DELTA = 1.0E-6;

    private final BareDinosaur animal = BareDinosaur.make();
    private final LoadedFiles files = new LoadedFiles();
    private final DinoAnimator animator =
            new DinoAnimator(
                    this.animal,
                    (before, model, species) -> ModelClips.of(before, model, species, this.files));
    private final GeoModel<Dinosaur> model = new FileModel();
    private final Frame frame = new Frame();
    private final AnimationController<Dinosaur> legs;
    private final AnimationController<Dinosaur> body;
    private final AnimationController<Dinosaur> turn;
    private final AnimationController<Dinosaur> stance;

    @SuppressWarnings("unchecked") // Every controller of a dinosaur is made for a dinosaur.
    ClipPreviewTest() {
        List<AnimationController<?>> controllers = new ArrayList<>();
        this.animal.useAnimator(this.animator);
        this.animal.registerControllers(new AnimatableManager.ControllerRegistrar(controllers));
        assertEquals(4, controllers.size(), "the controllers of a dinosaur");
        this.legs = (AnimationController<Dinosaur>) controllers.get(0);
        this.body = (AnimationController<Dinosaur>) controllers.get(1);
        this.turn = (AnimationController<Dinosaur>) controllers.get(2);
        this.stance = (AnimationController<Dinosaur>) controllers.get(3);
    }

    @BeforeAll
    static void startTheRegistries() {
        TestBootstrap.ensure();
    }

    @BeforeEach
    @AfterEach
    void forgetTheNotices() {
        RenderNotices.clear();
    }

    /** The common case: no operator looks at a clip. A standing animal, and one that walks. */
    @Test
    void withNoPreviewNothingIsMade() throws IOException {
        load(FEMALE);
        giveMeasuredLegs();
        for (double blocksPerTick : new double[] {0, 0.1}) {
            play(40, blocksPerTick);
            AnimationTest<Dinosaur> legsState = stateOf(this.legs);
            AnimationTest<Dinosaur> bodyState = stateOf(this.body);
            AnimationTest<Dinosaur> turnState = stateOf(this.turn);
            AnimationTest<Dinosaur> stanceState = stateOf(this.stance);
            ThreadMXBean threads = (ThreadMXBean) ManagementFactory.getThreadMXBean();
            long made = Long.MAX_VALUE;
            // The JVM makes objects of its own in some rounds, as when it loads a class. What the
            // code makes is there in each round.
            for (int round = 0; round < ROUNDS; round++) {
                long before = threads.getCurrentThreadAllocatedBytes();
                for (int call = 0; call < CALLS; call++) {
                    this.animator.movement(legsState);
                    this.animator.main(bodyState);
                    this.animator.turnPose(turnState);
                    this.animator.stance(stanceState);
                }
                made = Math.min(made, threads.getCurrentThreadAllocatedBytes() - before);
            }
            assertEquals(0, made, "bytes in " + CALLS + " calls at " + blocksPerTick);
        }
    }

    /** It walks in a turn and dies: the roar shows alone, and then the animal lies dead. */
    @Test
    void aPreviewWinsOverEveryController() throws IOException {
        load(FEMALE);
        giveMeasuredLegs();
        this.animal.setState(Dinosaur.TURNING_LEFT_STATE, true);
        play(20, 0.1);
        assertPlays(this.legs, FEMALE, "move.walk");
        // This controller plays a copy of the clip, with the bones of the body alone.
        assertEquals("turn_left", clipOf(this.turn).name());

        this.animator.preview("roar", ROAR_TICKS);
        drawFrame();

        assertPlays(this.body, FEMALE, "roar");
        assertEquals(0, this.body.getCurrentAnimationTime(), DELTA);
        assertFalse(this.body.isTransitioning(), "it blends into the roar");
        assertOnlyTheBodyMoves();

        this.animal.setState(Dinosaur.TURNING_LEFT_STATE, false);
        play(10, 0);
        assertOnlyTheBodyMoves();
        this.animal.dead = true;
        play(40, 0);
        assertPlays(this.body, FEMALE, "roar");
        assertEquals(2.5, this.body.getCurrentAnimationTime(), 2 * FRAME_SECONDS);
        assertOnlyTheBodyMoves();

        // Two seconds dead, and its death clip has only one: it does not fall now.
        this.animator.preview(null, 0);
        drawFrame();
        assertPlays(this.body, FEMALE, "dead");
        double length = clip(FEMALE, "dead").length();
        assertEquals(length, this.body.getCurrentAnimationTime(), DELTA);
    }

    /** The whole roar shows, up to its last tick. Then the animal walks on and rests on. */
    @Test
    void thePreviewEndsAfterItsTicks() throws IOException {
        load(FEMALE);
        this.animal.setState(Dinosaur.IS_RESTING_STATE, true);
        play(20, 0.1);

        this.animator.preview("roar", ROAR_TICKS);
        play(ROAR_TICKS - 1, 0.1);
        assertPlays(this.body, FEMALE, "roar");
        double shown = this.body.getCurrentAnimationTime();
        assertTrue(shown > clip(FEMALE, "roar").length() - 0.1, "it shows up to " + shown);
        assertOnlyTheBodyMoves();

        play(1, 0.1);
        assertPlays(this.legs, FEMALE, "move.walk");
        assertPlays(this.body, FEMALE, "restidle");
        assertTrue(this.legs.isTransitioning(), "the walk does not blend in");
        assertTrue(this.body.isTransitioning(), "the rest does not blend in");
        play(2 * BLEND_TICKS, 0.1);
        assertPlays(this.legs, FEMALE, "move.walk");
        assertPlays(this.body, FEMALE, "restidle");
        assertFalse(this.body.isTransitioning(), "the rest starts again");

        // The operator ends the next one early.
        this.animator.preview("roar", ROAR_TICKS);
        play(10, 0.1);
        assertPlays(this.body, FEMALE, "roar");
        this.animator.preview(null, 0);
        drawFrame();
        assertPlays(this.legs, FEMALE, "move.walk");
        assertPlays(this.body, FEMALE, "restidle");
    }

    /**
     * With more ticks than the clip has, a bite stays on its last frame and a walk goes on. The
     * bite moves no foot, and the feet do not stay where the walk before it left them.
     */
    @Test
    void aClipThatIsOverBeforeItsTicksHoldsOrLoops() throws IOException {
        load(FEMALE);
        double length = clip(FEMALE, "attack1").length();
        giveMeasuredLegs();
        play(20, 0.1);
        play(10, 0);
        assertNotNull(this.stance.getCurrentRawAnimation(), "it does not stand in its last step");

        // The clip moves no foot, so in the game the stance goes on under it.
        this.animator.preview("attack1", 200);
        for (int tick = 0; tick < 100; tick++) {
            play(1, 0);
            assertOnlyTheBodyMoves();
        }
        assertPlays(this.body, FEMALE, "attack1");
        assertEquals(length, this.body.getCurrentAnimationTime(), DELTA);
        assertTrue(this.body.isAnimatingBones(), "the animal stands in its base pose");

        this.animator.preview("move.walk", 600);
        play(100, 0);
        assertPlays(this.body, FEMALE, "move.walk");
        double before = this.body.getCurrentAnimationTime();
        drawFrame();
        assertTrue(this.body.getCurrentAnimationTime() != before, "the walk stands still");
        assertOnlyTheBodyMoves();
    }

    /** The female becomes a male, whose file has a roar too: seen in a frame, or in a tick. */
    @Test
    void aModelChangeEndsThePreview() throws IOException {
        load(FEMALE);
        load(MALE);
        this.animal.setState(Dinosaur.IS_RESTING_STATE, true);
        play(20, 0.1);
        this.animator.preview("roar", ROAR_TICKS);
        play(20, 0.1);
        assertPlays(this.body, FEMALE, "roar");

        this.animal.model = MALE;
        drawFrame();
        assertPlays(this.body, MALE, "restidle");
        assertPlays(this.legs, MALE, "move.walk");

        this.animator.preview("roar", ROAR_TICKS);
        play(20, 0.1);
        assertPlays(this.body, MALE, "roar");
        this.animal.model = FEMALE;
        play(1, 0.1);
        assertPlays(this.body, FEMALE, "restidle");
        assertPlays(this.legs, FEMALE, "move.walk");
    }

    /** The clip has a step, a puff of dust and a shake: each is named for a roar of the game. */
    @Test
    void aPreviewIsSilent() {
        Animation loud = clipWithEvents();
        this.files.put(
                FEMALE, new BakedAnimations(Map.of("roar", loud, "restidle", clipWithEvents())));

        this.animator.preview("roar", 200);
        assertEquals(List.of(), BakerRig.linesOf(() -> play(100, 0)));
        assertSame(loud, clipOf(this.body), "the preview does not play");
        this.animator.preview(null, 0);

        this.animal.setState(Dinosaur.IS_RESTING_STATE, true);
        List<String> lines = BakerRig.linesOf(() -> play(100, 0));
        assertEquals(3, lines.size(), "the control: " + lines);
    }

    private static Animation clipWithEvents() {
        return Animation.create(
                "loud",
                0.5,
                LoopType.LOOP,
                new BoneAnimation[0],
                new Animation.KeyframeMarkers(
                        new SoundKeyframeData[] {new SoundKeyframeData(0.1, "step", null)},
                        new ParticleKeyframeData[] {new ParticleKeyframeData(0.2, "dust", null)},
                        new CustomInstructionKeyframeData[] {
                            new CustomInstructionKeyframeData(0.3, "shake")
                        }));
    }

    private void assertOnlyTheBodyMoves() {
        for (AnimationController<Dinosaur> other : List.of(this.legs, this.turn, this.stance)) {
            assertNull(other.getCurrentRawAnimation(), other.getName() + " plays");
            assertFalse(this.frame.drawn.containsKey(other), other.getName() + " moves bones");
        }
        assertTrue(this.frame.drawn.containsKey(this.body), "the body does not move");
    }

    /** Checks that the controller plays the clip of this file, and not one of the same name. */
    private void assertPlays(
            AnimationController<Dinosaur> controller, Identifier file, String name) {
        assertNotNull(controller.getTimeline(), controller.getName() + " plays nothing");
        assertSame(clip(file, name), clipOf(controller), controller.getName());
    }

    private Animation clip(Identifier file, String name) {
        return Objects.requireNonNull(this.files.loaded(file).getAnimation(name), name);
    }

    private static Animation clipOf(AnimationController<Dinosaur> controller) {
        return controller
                .getTimeline()
                .getAnimationStage(controller.getCurrentTimelineTime())
                .animation();
    }

    private void load(Identifier file) throws IOException {
        this.files.put(file, MissingClipPoseTest.load(file.getPath()));
    }

    /**
     * Gives the animal the legs of a Tyrannosaurus. The type that stands for its species has none,
     * and then no stance plays. A change of the model takes them away again.
     */
    private void giveMeasuredLegs() {
        this.animator.clientTick();
        try {
            Field stance = DinoAnimator.class.getDeclaredField("stance");
            stance.setAccessible(true);
            stance.set(this.animator, new Stance(WalkLegs.of("tyrannosaurus_rex")));
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Plays some ticks in the order of the game: the age, then the tick, then its frames. */
    private void play(int ticks, double blocksPerTick) {
        for (int tick = 0; tick < ticks; tick++) {
            this.animal.standAt(this.animal.getX() + blocksPerTick, 64, 0);
            this.animal.tickCount++;
            this.animator.clientTick();
            for (int i = 0; i < FRAMES_PER_TICK; i++) {
                drawFrame();
            }
        }
    }

    /** What the renderer and then GeckoLib do with the clips of an animal in one frame. */
    private void drawFrame() {
        this.frame.age += 1D / FRAMES_PER_TICK;
        this.frame.drawn.clear();
        this.animal.restartClipsIfModelChanged();
        for (AnimationController<Dinosaur> controller :
                List.of(this.legs, this.body, this.turn, this.stance)) {
            MolangQueries.Actor<Dinosaur> actor =
                    new MolangQueries.Actor<>(
                            this.animal,
                            this.frame,
                            controller,
                            this.frame.age,
                            this.frame.getPartialTick(),
                            null,
                            null,
                            null);
            ControllerState drawn =
                    controller.extractControllerState(
                            this.animal, this.frame, null, actor, this.model);
            if (drawn != null) {
                this.frame.drawn.put(controller, drawn);
            }
        }
    }

    /** What GeckoLib hands to the callback of a controller. */
    private AnimationTest<Dinosaur> stateOf(AnimationController<Dinosaur> controller) {
        return new AnimationTest<>(this.animal, this.frame, null, controller);
    }

    /** The files that a test loaded. It keeps the names that it found, as the game does. */
    private static final class LoadedFiles implements ModelClips.Files {
        private final Map<Identifier, BakedAnimations> files = new HashMap<>();
        private final Map<Identifier, Map<AnimationChoice, int[]>> found = new HashMap<>();

        void put(Identifier model, BakedAnimations file) {
            this.files.put(model, file);
            Map<AnimationChoice, int[]> choices = new EnumMap<>(AnimationChoice.class);
            for (AnimationChoice choice : AnimationChoice.values()) {
                choices.put(
                        choice, choice.availableIndices(name -> file.getAnimation(name) != null));
            }
            this.found.put(model, choices);
        }

        @Override
        public int[] available(Identifier model, AnimationChoice choice) {
            return this.found.get(model).get(choice);
        }

        @Override
        public BakedAnimations loaded(Identifier model) {
            return this.files.get(model);
        }
    }

    /**
     * One frame after the other. A partial tick of 1 would ask the Minecraft client for a clock.
     */
    private static final class Frame implements GeoRenderState {
        private final Map<DataTicket<?>, Object> data = new IdentityHashMap<>();

        /** What each controller that moves bones gave for this frame. */
        private final Map<AnimationController<?>, ControllerState> drawn = new IdentityHashMap<>();

        private double age;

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
            return this.age;
        }
    }

    /** Finds a clip in the file of the model that the animal draws. */
    private final class FileModel extends GeoModel<Dinosaur> {
        @Override
        public Identifier getModelResource(GeoRenderState renderState) {
            return FEMALE;
        }

        @Override
        public Identifier getTextureResource(GeoRenderState renderState) {
            return FEMALE;
        }

        @Override
        public Identifier getAnimationResource(Dinosaur animatable) {
            return animatable.drawnModel();
        }

        @Override
        public Animation getBakedAnimation(Dinosaur animatable, String name) {
            return clip(animatable.drawnModel(), name);
        }
    }
}
