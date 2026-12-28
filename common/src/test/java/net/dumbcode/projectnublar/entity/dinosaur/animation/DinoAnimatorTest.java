package net.dumbcode.projectnublar.entity.dinosaur.animation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.AnimationProcessor;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.LoopType;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.state.AnimationPoint;
import com.geckolib.animation.state.AnimationTest;
import com.geckolib.animation.state.AnimationTimeline;
import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.animation.state.ControllerState;
import com.geckolib.cache.animation.Animation;
import com.geckolib.cache.animation.BakedAnimations;
import com.geckolib.cache.animation.BoneAnimation;
import com.geckolib.cache.animation.Keyframe;
import com.geckolib.cache.animation.KeyframeStack;
import com.geckolib.cache.animation.keyframeevent.CustomInstructionKeyframeData;
import com.geckolib.cache.animation.keyframeevent.ParticleKeyframeData;
import com.geckolib.cache.animation.keyframeevent.SoundKeyframeData;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.cache.model.GeoLocator;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.loading.loader.GeckoLibGsonLoader;
import com.geckolib.loading.math.MathParser;
import com.geckolib.loading.math.MolangQueries;
import com.geckolib.loading.math.value.Constant;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.animation.IdleHabits;
import net.dumbcode.projectnublar.client.renderer.bake.BakeCache;
import net.dumbcode.projectnublar.client.renderer.bake.BakerRig;
import net.dumbcode.projectnublar.client.renderer.detail.RenderNotices;
import net.dumbcode.projectnublar.entity.dinosaur.BareDinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.util.ActionClips;
import net.dumbcode.projectnublar.util.DinoAnimationAvailability;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.resources.Identifier;
import net.minecraft.util.GsonHelper;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * The two controllers in real GeckoLib code, with the clips of the mod's own files. The first tests
 * draw a real dinosaur at 60 frames per second. It walks and has the flag of a rest, so each
 * controller plays a clip that loops: the walk and the rest. The tests at 20, 60 and 144 frames per
 * second play a {@link Scene}, whose ticks come before or after the frames.
 */
class DinoAnimatorTest {
    private static final Identifier FEMALE = Constants.modLoc("tyrannosaurus_rex");
    private static final Identifier MALE = Constants.modLoc("tyrannosaurus_rex_male");
    private static final Identifier BRACHIOSAURUS = Constants.modLoc("brachiosaurus");
    private static final Identifier SORNA = Constants.modLoc("brachiosaurus_sorna");

    private static final int FRAMES_PER_TICK = 3;
    private static final double BLEND_SECONDS = 0.25;
    private static final double DELTA = 1.0E-6;

    /** A third of the walk of a Tyrannosaurus, in blocks per tick. */
    private static final double BACK_PACE = 0.037;

    private final BareDinosaur animal = BareDinosaur.make();
    private final DinoAnimator animator =
            new DinoAnimator(
                    this.animal,
                    (before, model, species) ->
                            ModelClips.of(before, model, species, new LoadedFiles()));
    private final Map<Identifier, BakedAnimations> files = new HashMap<>();
    private final GeoModel<Dinosaur> model = new FileModel();
    private final GeoRenderState frame = new Frame();
    private final AnimationController<Dinosaur> legs;
    private final AnimationController<Dinosaur> body;
    private @Nullable ControllerState legsState;
    private @Nullable ControllerState bodyState;
    private double age;

    @SuppressWarnings("unchecked") // Every controller of a dinosaur is made for a dinosaur.
    DinoAnimatorTest() {
        List<AnimationController<?>> controllers = new ArrayList<>();
        this.animal.useAnimator(this.animator);
        this.animal.registerControllers(new AnimatableManager.ControllerRegistrar(controllers));
        this.legs = (AnimationController<Dinosaur>) controllers.get(0);
        this.body = (AnimationController<Dinosaur>) controllers.get(1);
        this.animal.setState(Dinosaur.IS_RESTING_STATE, true);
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

    /** A female becomes a male with another model: both files have a walk and a rest. */
    @Test
    void aWorldAnimalWhoseModelChangedRestartsItsClipFromTheNewFileInTheSameFrame()
            throws IOException {
        load(FEMALE);
        load(MALE);
        this.animal.model = FEMALE;
        play(40);
        assertPlays(this.legs, FEMALE, "move.walk");
        assertPlays(this.body, FEMALE, "restidle");
        assertTrue(this.legs.getCurrentAnimationTime() > 0.5, "the walk has not begun");
        assertTrue(this.body.getCurrentAnimationTime() > 0.5, "the rest has not begun");

        this.animal.model = MALE;
        drawFrame();

        assertPlays(this.legs, MALE, "move.walk");
        assertPlays(this.body, MALE, "restidle");
        assertEquals(0, this.legs.getCurrentTimelineTime(), DELTA);
        assertEquals(0, this.body.getCurrentTimelineTime(), DELTA);

        // It restarts once: after 8 ticks each is past a quarter of a second.
        play(8);
        assertPlays(this.legs, MALE, "move.walk");
        assertPlays(this.body, MALE, "restidle");
        assertTrue(this.legs.getCurrentTimelineTime() > BLEND_SECONDS, "the walk starts again");
        assertTrue(this.body.getCurrentTimelineTime() > BLEND_SECONDS, "the rest starts again");
    }

    /** Only the Tyrannosaurus has a second bite: the attack goes on with a clip of the new file. */
    @Test
    void anAttackGoesOnWithAClipOfTheNewFile() throws IOException {
        load(FEMALE);
        load(BRACHIOSAURUS);
        this.animal.model = FEMALE;
        this.animal.setState(Dinosaur.IS_RESTING_STATE, false);
        int attacks = 0;
        do {
            this.animal.setState(Dinosaur.IS_ATTACKING_STATE, false);
            stand(1);
            this.animal.setState(Dinosaur.IS_ATTACKING_STATE, true);
            stand(1);
            attacks++;
        } while (!nameOfClip(this.body).equals("attack2") && attacks < 100);
        assertEquals("attack2", nameOfClip(this.body));

        this.animal.model = BRACHIOSAURUS;
        drawFrame();

        assertPlays(this.body, BRACHIOSAURUS, "attack1");
        assertEquals(0, this.body.getCurrentTimelineTime(), DELTA);
    }

    /**
     * Each clip lasts half a second and has five events: two steps, one of them twice, a puff of
     * dust and a shake. The mod knows none of them.
     */
    @Test
    void aKeyframeNameWithNoHandlerLogsOneNoticePerClipAndName() {
        this.animal.model = FEMALE;
        this.files.put(
                FEMALE,
                new BakedAnimations(
                        Map.of(
                                "move.walk",
                                clipWithEvents("move.walk"),
                                "restidle",
                                clipWithEvents("restidle"))));

        List<String> lines = BakerRig.linesOf(() -> play(200));

        List<String> expected = new ArrayList<>();
        for (String clip : new String[] {"move.walk", "restidle"}) {
            for (String event : new String[] {"left step", "right step", "dust", "shake"}) {
                expected.add(
                        "Unknown keyframe event name: "
                                + event
                                + " in "
                                + clip
                                + " of projectnublar:entity/tyrannosaurus_rex");
            }
        }
        assertEquals(
                expected.stream().sorted().toList(),
                lines.stream()
                        .map(line -> line.substring(line.indexOf("Unknown")))
                        .sorted()
                        .toList(),
                "each clip ran several times");

        // A second animal of the species has nothing new to tell.
        assertEquals(List.of(), BakerRig.linesOf(() -> another().play(200)));
    }

    /** The other idles raise the head out of the frame of the screen: it sniffs, or it sneezes. */
    @Test
    void anAnimalOnAScreenPlaysItsMainIdleAlone() throws IOException {
        load(FEMALE);
        DinoAnimatorTest ofTheWorld = another();
        ofTheWorld.animal.model = FEMALE;
        assertTrue(ofTheWorld.standFor(3_600).size() > 1, "the control: it changes its idle");

        this.animal.model = FEMALE;
        this.animal.drawnSkin().showInScreen(BakeCache.Room.PRIORITY);
        assertEquals(Set.of("misc.idle"), standFor(3_600));
    }

    /** The Sorna Velociraptor has idles to look round and to sniff, but no main one. */
    @Test
    void anAnimalOnAScreenWithNoMainIdleStandsStill() throws IOException {
        Identifier sorna = Constants.modLoc("velociraptor_sorna");
        load(sorna);
        this.animal.model = sorna;
        this.animal.drawnSkin().showInScreen(BakeCache.Room.PREVIEW);

        assertEquals(Set.of(), standFor(3_600));
    }

    /**
     * Stands awake for some ticks, as an animal that no tick of the game reaches, and returns the
     * names of the clips that the body played.
     */
    private Set<String> standFor(int ticks) {
        this.animal.setState(Dinosaur.IS_RESTING_STATE, false);
        Set<String> played = new HashSet<>();
        for (int tick = 0; tick < ticks; tick++) {
            this.animal.tickCount++;
            drawFrame();
            if (this.body.getCurrentAnimationPoint() != null) {
                played.add(this.body.getCurrentAnimationPoint().animation().name());
            }
        }
        return played;
    }

    private DinoAnimatorTest another() {
        DinoAnimatorTest other = new DinoAnimatorTest();
        other.animal.model = this.animal.model;
        other.files.putAll(this.files);
        return other;
    }

    private static Animation clipWithEvents(String name) {
        BoneAnimation bone =
                new BoneAnimation(
                        "hips", KeyframeStack.EMPTY, KeyframeStack.EMPTY, KeyframeStack.EMPTY);
        return Animation.create(
                name,
                0.5,
                LoopType.LOOP,
                new BoneAnimation[] {bone},
                new Animation.KeyframeMarkers(
                        new SoundKeyframeData[] {
                            new SoundKeyframeData(0.1, "left step", null),
                            new SoundKeyframeData(0.2, "right step", null),
                            new SoundKeyframeData(0.3, "left step", null)
                        },
                        new ParticleKeyframeData[] {new ParticleKeyframeData(0.1, "dust", null)},
                        new CustomInstructionKeyframeData[] {
                            new CustomInstructionKeyframeData(0.2, "shake")
                        }));
    }

    /** The head goes down to the water in half a second, and it comes up in the same time. */
    @Test
    void aFarPoseBlendsInAndOutOverTenTicks() throws IOException {
        load(FEMALE);
        load(MALE);
        this.animal.model = FEMALE;
        this.animal.setState(Dinosaur.IS_RESTING_STATE, false);
        stand(20);
        for (EntityDataAccessor<Boolean> far :
                List.of(
                        Dinosaur.IS_DRINKING_STATE,
                        Dinosaur.IS_EATING_STATE,
                        Dinosaur.IS_SITTING_STATE,
                        Dinosaur.IS_RESTING_STATE,
                        Dinosaur.IS_RISING_STATE)) {
            assertEquals(10, blendTicksInto(far, true), DELTA, "into state " + far.id());
            stand(20);
            assertEquals(10, blendTicksInto(far, false), DELTA, "out of state " + far.id());
            stand(20);
        }
        assertEquals(2, blendTicksInto(Dinosaur.IS_FLINCHING_STATE, true), DELTA);
        stand(20);
        assertEquals(5, blendTicksInto(Dinosaur.IS_FLINCHING_STATE, false), DELTA);
        stand(20);
        assertEquals(5, blendTicksInto(Dinosaur.IS_ROARING_STATE, true), DELTA);
    }

    /** Turns a state on or off and returns the blend into the clip that this starts. */
    private double blendTicksInto(EntityDataAccessor<Boolean> state, boolean isOn) {
        AnimationTimeline before = this.body.getTimeline();
        this.animal.setState(state, isOn);
        stand(1);
        assertNotSame(before, this.body.getTimeline(), "no clip starts");
        return ticksOfBlend();
    }

    private double ticksOfBlend() {
        return 20 * Objects.requireNonNull(this.body.getTimeline()).stages()[0].endTime();
    }

    /** After the walk nothing plays, and the drink has its own blend. */
    @Test
    void aDrinkOutOfAWalkBlendsInOverTenTicks() throws IOException {
        walkInView();
        assertNull(this.body.getTimeline(), "it stands");
        assertEquals(10, blendTicksInto(Dinosaur.IS_DRINKING_STATE, true), DELTA);
    }

    /**
     * The first calm time after a drink still has the blend of the drink. Then the animal blends
     * into and out of a sniff at the ground over 10 ticks, and into and out of each other act over
     * 5.
     */
    @Test
    void eachActHasTheBlendOfItsPose() throws IOException {
        load(FEMALE);
        this.animal.model = FEMALE;
        this.animal.setState(Dinosaur.IS_RESTING_STATE, false);
        this.animal.setState(Dinosaur.IS_DRINKING_STATE, true);
        stand(20);
        blendTicksInto(Dinosaur.IS_DRINKING_STATE, false);

        Set<String> acts = new HashSet<>();
        String before = nameOfClip(this.body);
        assertEquals("misc.idle", before);
        AnimationTimeline clip = this.body.getTimeline();
        for (int tick = 0; tick < 20_000; tick++) {
            this.animal.tickCount++;
            this.age += 2D / 3;
            drawFrame();
            if (this.body.getTimeline() == clip) {
                continue;
            }
            clip = this.body.getTimeline();
            String now = nameOfClip(this.body);
            assertTrue(before.equals("misc.idle") != now.equals("misc.idle"), before + " " + now);
            boolean isFar = before.equals("sniffground") || now.equals("sniffground");
            assertEquals(isFar ? 10 : 5, ticksOfBlend(), DELTA, before + " to " + now);
            acts.add(now);
            before = now;
        }
        assertTrue(acts.contains("sniffground"), "the control: " + acts);
        assertTrue(acts.size() > 5, acts.toString());
    }

    /** A call that comes while the head is on the ground has 10 ticks, as after a drink. */
    @Test
    void aStateAfterASniffAtTheGroundHasTheLongerBlend() throws IOException {
        load(FEMALE);
        this.animal.model = FEMALE;
        this.animal.setState(Dinosaur.IS_RESTING_STATE, false);
        stand(1);
        for (int tick = 0; !nameOfClip(this.body).equals("sniffground"); tick++) {
            assertTrue(tick < 50_000, "it never sniffs at the ground");
            stand(1);
        }
        stand(30);
        assertEquals("sniffground", nameOfClip(this.body));
        assertEquals(10, blendTicksInto(Dinosaur.IS_ROARING_STATE, true), DELTA);
    }

    /** Each animal in view would act in the frame in which the player looks at them again. */
    @Test
    void anAnimalThatComesBackIntoViewIsCalmFirst() throws IOException {
        load(FEMALE);
        this.animal.model = FEMALE;
        this.animal.setState(Dinosaur.IS_RESTING_STATE, false);
        stand(20);
        assertEquals("misc.idle", nameOfClip(this.body));
        tickOutOfView(2_000);

        drawFrameAfterAGap();
        for (int tick = 0; tick < IdleHabits.DEFAULT.calmTicks().minInclusive(); tick++) {
            assertEquals("misc.idle", nameOfClip(this.body), "tick " + tick);
            stand(1);
        }
    }

    /** The next act comes in the same tick, whether the player looks away for a moment or not. */
    @Test
    void aShortLookAwayDoesNotPutOffTheNextAct() throws IOException {
        BakedAnimations file = MissingClipPoseTest.load(FEMALE.getPath());
        for (int seed = 0; seed < 10; seed++) {
            int inView = ticksUntilAnAct(file, seed, false);
            assertEquals(inView, ticksUntilAnAct(file, seed, true), "seed " + seed);
        }
    }

    /** All looks away are over before the shortest calm time is. */
    private static int ticksUntilAnAct(BakedAnimations file, int seed, boolean looksAway) {
        DinoAnimatorTest scene = awake(FEMALE.getPath(), file);
        scene.animal.getRandom().setSeed(seed);
        for (int look = 0; look < 4; look++) {
            scene.stand(40);
            if (looksAway) {
                scene.tickOutOfView(10);
                scene.drawFrameAfterAGap();
            } else {
                scene.stand(10);
            }
        }
        while (nameOfClip(scene.body).equals("misc.idle")) {
            scene.stand(1);
        }
        return scene.animal.tickCount;
    }

    /** The server lets the body lie as long as the death clip and 5 ticks for its blend. */
    @Test
    void aDeathAtTheWaterBlendsInOverFiveTicks() throws IOException {
        load(FEMALE);
        this.animal.model = FEMALE;
        this.animal.setState(Dinosaur.IS_RESTING_STATE, false);
        this.animal.setState(Dinosaur.IS_DRINKING_STATE, true);
        stand(20);

        this.animal.dead = true;
        stand(1);

        assertEquals("dead", nameOfClip(this.body));
        assertEquals(5, ticksOfBlend(), DELTA);
    }

    /**
     * The server picks one of the two clips to eat. The client plays that one, and its blend is the
     * one that the server counts in the first round.
     */
    @Test
    void theServerAndTheClientUseOneClipAndOneEntry() throws IOException {
        load(FEMALE);
        this.animal.model = FEMALE;
        this.animal.setState(Dinosaur.IS_RESTING_STATE, false);
        Set<String> played = new HashSet<>();
        for (int meal = 0; meal < 20; meal++) {
            stand(2);
            ActionClips.Round round = ActionClips.startMeal(this.animal, 60);
            this.animal.setState(Dinosaur.IS_EATING_STATE, true);
            stand(1);

            String name = AnimationChoice.EAT.name(round.variant());
            assertEquals(name, nameOfClip(this.body), "meal " + meal);
            assertEquals(round.firstTicks() - round.clipTicks(), ticksOfBlend(), DELTA);
            played.add(name);
            this.animal.setState(Dinosaur.IS_EATING_STATE, false);
        }
        assertEquals(Set.of("eat1", "eat2"), played);
    }

    /** A bone turns by less than this between two frames that show one pose, in degrees. */
    private static final double SAME_DEGREES = 1;

    /** The same for the place of a bone, in pixels of the model, and for its size. */
    private static final double SAME_PIXELS = 0.1;

    /** The most that a bone may turn in a tick: a frame of a game at 20 frames per second. */
    private static final double MOST_DEGREES_IN_A_TICK = 15;

    /**
     * A hit, a bite, a drink and a walk cut the 10 ticks in which the head goes down to the water
     * or comes up again. The first frame of the new clip shows the pose of the last one drawn.
     */
    @ParameterizedTest
    @ValueSource(
            strings = {
                "tyrannosaurus_rex",
                "tyrannosaurus_rex_male",
                "brachiosaurus",
                "brachiosaurus_sorna",
                "dilophosaurus",
                "velociraptor",
                "velociraptor_sorna",
                "gallimimus",
                "triceratops"
            })
    void aClipThatCutsABlendGoesOnFromThePoseThatShows(String name) throws IOException {
        BakedAnimations file = MissingClipPoseTest.load(name);
        boolean flinches = file.getAnimation("flinch") != null;
        for (int tick = 1; tick < 10; tick++) {
            for (boolean isGoingDown : new boolean[] {true, false}) {
                if (flinches) {
                    assertGoesOn(name, file, tick, isGoingDown, Dinosaur.IS_FLINCHING_STATE);
                }
                assertGoesOn(name, file, tick, isGoingDown, Dinosaur.IS_ATTACKING_STATE);
                assertGoesOn(name, file, tick, isGoingDown, Dinosaur.IS_DRINKING_STATE);
            }
            assertGoesOn(name, file, tick, false, null);
        }
    }

    /**
     * Cuts a blend and checks the frame of the cut.
     *
     * @param tick the tick of the blend in which the cut comes
     * @param isGoingDown whether the blend is the one into a drink, or the one out of it
     * @param cut the state that changes, or null for a walk
     */
    private static void assertGoesOn(
            String name,
            BakedAnimations file,
            int tick,
            boolean isGoingDown,
            @Nullable EntityDataAccessor<Boolean> cut) {
        DinoAnimatorTest scene = awake(name, file);
        scene.animal.setState(Dinosaur.IS_DRINKING_STATE, !isGoingDown);
        scene.stand(30);
        scene.animal.setState(Dinosaur.IS_DRINKING_STATE, isGoingDown);
        scene.stand(tick);
        String what =
                "%s, tick %d %s a drink, %s"
                        .formatted(name, tick, isGoingDown ? "into" : "out of", cut);
        assertTrue(scene.body.isTransitioning(), what);

        Map<String, BoneSnapshot> last = scene.shown();
        if (cut == null) {
            // The gait begins some ticks after the animal does.
            while (scene.legsState == null) {
                last = scene.shown();
                scene.firstFrameOfATick(0.1);
            }
        } else {
            scene.animal.setState(cut, !scene.animal.getEntityData().get(cut));
            scene.firstFrameOfATick(0);
        }

        assertSamePose(last, scene.shown(), what);
    }

    /** The Triceratops has no clip for a hit: it goes on with its drink as if nobody had hit it. */
    @Test
    void aHitOnAModelWithNoClipForItChangesNothing() throws IOException {
        String name = "triceratops";
        BakedAnimations file = MissingClipPoseTest.load(name);
        assertNull(file.getAnimation("flinch"));
        DinoAnimatorTest isHit = awake(name, file);
        DinoAnimatorTest isLeftAlone = awake(name, file);
        for (DinoAnimatorTest scene : List.of(isHit, isLeftAlone)) {
            scene.stand(30);
            scene.animal.setState(Dinosaur.IS_DRINKING_STATE, true);
            scene.stand(20);
        }
        isHit.animal.setState(Dinosaur.IS_FLINCHING_STATE, true);
        for (int tick = 0; tick < 10; tick++) {
            isHit.stand(1);
            isLeftAlone.stand(1);
            assertSamePose(isLeftAlone.shown(), isHit.shown(), "tick " + tick + " after the hit");
        }
    }

    /** An animal that is awake and has not been drawn yet. */
    private static DinoAnimatorTest awake(String name, BakedAnimations file) {
        DinoAnimatorTest scene = new DinoAnimatorTest();
        scene.animal.model = Constants.modLoc(name);
        scene.files.put(scene.animal.model, file);
        scene.animal.setState(Dinosaur.IS_RESTING_STATE, false);
        return scene;
    }

    private void firstFrameOfATick(double blocksPerTick) {
        this.animal.standAt(this.animal.getX() + blocksPerTick, 64, 0);
        this.animator.clientTick();
        this.animal.tickCount++;
        drawFrame();
    }

    /** The bones as the legs and then the body wrote them in the last frame. */
    private Map<String, BoneSnapshot> shown() {
        Map<String, BoneSnapshot> bones = new HashMap<>();
        Scene.apply(this.legsState, bones);
        Scene.apply(this.bodyState, bones);
        return bones;
    }

    private static void assertSamePose(
            Map<String, BoneSnapshot> expected, Map<String, BoneSnapshot> actual, String what) {
        for (String name : bonesOf(expected, actual)) {
            BoneSnapshot before = bone(expected, name);
            BoneSnapshot after = bone(actual, name);
            String bone = what + ": " + name;
            assertEquals(0, Scene.degreesBetween(before, after), SAME_DEGREES, bone);
            assertEquals(0, pixelsBetween(before, after), SAME_PIXELS, bone);
            assertEquals(before.getScaleX(), after.getScaleX(), SAME_PIXELS, bone);
        }
    }

    private static Set<String> bonesOf(
            Map<String, BoneSnapshot> one, Map<String, BoneSnapshot> other) {
        Set<String> names = new HashSet<>(one.keySet());
        names.addAll(other.keySet());
        return names;
    }

    /** A bone that no clip moves is at rest. */
    private static BoneSnapshot bone(Map<String, BoneSnapshot> bones, String name) {
        BoneSnapshot moved = bones.get(name);
        return moved == null ? Scene.snapshot(name) : moved;
    }

    private static double pixelsBetween(BoneSnapshot one, BoneSnapshot other) {
        return Vector3f.distance(
                one.getTranslateX(),
                one.getTranslateY(),
                one.getTranslateZ(),
                other.getTranslateX(),
                other.getTranslateY(),
                other.getTranslateZ());
    }

    /**
     * An animal that drinks and stops again on every tick cuts one cut after the other. The old
     * pose stays plain numbers, one per axis: a pose that asked the one before it would cost more
     * with each cut.
     */
    @Test
    void manyCutsKeepTheOldPoseAsNumbers() throws IOException {
        DinoAnimatorTest scene =
                awake("tyrannosaurus_rex", MissingClipPoseTest.load("tyrannosaurus_rex"));
        scene.stand(30);
        for (int cut = 1; cut <= 20; cut++) {
            Map<String, BoneSnapshot> last = scene.shown();
            scene.animal.setState(Dinosaur.IS_DRINKING_STATE, cut % 2 == 1);
            scene.firstFrameOfATick(0);
            assertSamePose(last, scene.shown(), "cut " + cut);
            if (cut > 1) {
                assertPlainNumbers(Objects.requireNonNull(scene.bodyState).prevAnimationPoint());
            }
            scene.drawFrame();
            scene.drawFrame();
        }
    }

    private static void assertPlainNumbers(@Nullable AnimationPoint pose) {
        assertNotNull(pose);
        for (BoneAnimation bone : pose.animation().boneAnimations()) {
            for (KeyframeStack keys :
                    List.of(
                            bone.rotationKeyFrames(),
                            bone.positionKeyFrames(),
                            bone.scaleKeyFrames())) {
                for (Keyframe[] axis :
                        List.of(keys.xKeyframes(), keys.yKeyframes(), keys.zKeyframes())) {
                    assertEquals(1, axis.length, bone.boneName());
                    assertSame(Constant.class, axis[0].startValue().getClass(), bone.boneName());
                }
            }
        }
    }

    /**
     * After a walk the legs blend to rest while the body goes into its idle. A drink that begins in
     * these ticks also moves bones that the idle does not, such as the feet. Those go on from the
     * legs.
     */
    @ParameterizedTest
    @ValueSource(
            strings = {
                "tyrannosaurus_rex",
                "tyrannosaurus_rex_male",
                "brachiosaurus",
                "brachiosaurus_sorna",
                "dilophosaurus",
                "velociraptor",
                "velociraptor_sorna",
                "gallimimus",
                "triceratops"
            })
    void aDrinkSoonAfterAWalkTakesThePoseThatShows(String name) throws IOException {
        BakedAnimations file = MissingClipPoseTest.load(name);
        for (int tick = 1; tick < DinoAnimator.MOVEMENT_TRANSITION_TICKS; tick++) {
            for (boolean isOnJourney : new boolean[] {false, true}) {
                String what = "%s, tick %d, on a journey %s".formatted(name, tick, isOnJourney);
                DinoAnimatorTest drinks = soonAfterAWalk(name, file, tick, isOnJourney);
                DinoAnimatorTest stands = soonAfterAWalk(name, file, tick, isOnJourney);
                assertTakesOver(drinks, stands, Dinosaur.IS_DRINKING_STATE, 0, what);
            }
        }
    }

    /**
     * An animal some ticks after the first frame in which its walk no longer plays.
     *
     * @param isOnJourney whether it plays its main idle alone. The Triceratops and the Sorna
     *     Velociraptor have none
     */
    private static DinoAnimatorTest soonAfterAWalk(
            String name, BakedAnimations file, int ticks, boolean isOnJourney) {
        DinoAnimatorTest scene = awake(name, file);
        scene.animal.getEntityData().set(Dinosaur.HERD_TRAVELS, isOnJourney);
        scene.play(40);
        while (nameOfClip(scene.legs).equals("move.walk")) {
            scene.firstFrameOfATick(0);
        }
        scene.drawFrame();
        scene.drawFrame();
        scene.stand(ticks - 1);
        return scene;
    }

    /**
     * A walk that stops is no cut: the idle after it blends from the walk clip itself, and not from
     * a copy of its pose in numbers, which costs 3 to 15 times as much.
     */
    @Test
    void theIdleAfterAWalkBlendsFromTheWalkItself() throws IOException {
        DinoAnimatorTest scene =
                awake("tyrannosaurus_rex", MissingClipPoseTest.load("tyrannosaurus_rex"));
        scene.walkAndStop(40);

        AnimationPoint from = Objects.requireNonNull(scene.bodyState).prevAnimationPoint();
        assertNotNull(from);
        assertEquals("move.walk", from.animation().name());
    }

    /** The most that a bone turns in a frame when a walk stops: a foot of a Dilophosaurus. */
    private static final double MOST_DEGREES_IN_A_STOP = 12;

    /**
     * An animal does an act that plays once, and it is calm again. GeckoLib would draw the pose
     * from which the act blended in once more in the frame after its end.
     */
    @ParameterizedTest
    @ValueSource(
            strings = {
                "dilophosaurus",
                "velociraptor",
                "tyrannosaurus_rex",
                "gallimimus",
                "brachiosaurus"
            })
    void anIdleThatPlaysOnceEndsWithoutATwitch(String name) throws IOException {
        BakedAnimations file = MissingClipPoseTest.load(name);
        Set<String> notSeen = new HashSet<>();
        for (int i = 0; i < AnimationChoice.IDLE.size(); i++) {
            Animation idle = file.getAnimation(AnimationChoice.IDLE.name(i));
            if (idle != null && idle.loopType() != LoopType.LOOP) {
                notSeen.add(idle.name());
            }
        }
        assertFalse(notSeen.isEmpty(), name);
        DinoAnimatorTest scene = awake(name, file);
        scene.firstFrameOfATick(0);
        for (int idles = 0; !notSeen.isEmpty(); idles++) {
            assertTrue(idles < 1_000, name + " never plays " + notSeen);
            scene.standUntilTheNextIdle();
            String idle = nameOfClip(scene.body);
            if (notSeen.remove(idle)) {
                scene.assertNoTwitchUntilTheNextIdle(name + ", " + idle);
            }
        }
    }

    /** Draws the frames up to the first one of another idle. */
    private void standUntilTheNextIdle() {
        AnimationTimeline idle = this.body.getTimeline();
        do {
            for (int frame = 1; frame < FRAMES_PER_TICK; frame++) {
                drawFrame();
            }
            firstFrameOfATick(0);
        } while (this.body.getTimeline() == idle);
    }

    /** Walks for some ticks, and draws the first frame in which the walk no longer plays. */
    private void walkAndStop(int ticks) {
        play(ticks);
        while (nameOfClip(this.legs).equals("move.walk")) {
            firstFrameOfATick(0);
        }
    }

    /** Checks each frame until the next idle is blended in. */
    private void assertNoTwitchUntilTheNextIdle(String what) {
        AnimationTimeline idle = Objects.requireNonNull(this.body.getTimeline());
        Map<String, BoneSnapshot> last = shown();
        for (int frame = 1;
                this.body.getTimeline() == idle || this.body.isTransitioning();
                frame++) {
            assertTrue(frame < 2_000, what + " never ends");
            if (frame % FRAMES_PER_TICK == 0) {
                firstFrameOfATick(0);
            } else {
                drawFrame();
            }
            Map<String, BoneSnapshot> now = shown();
            boolean isOver =
                    this.body.getTimeline() == idle
                            && idle.hasFinishedAnimations(this.body.getCurrentTimelineTime());
            double most = isOver ? SAME_DEGREES : MOST_DEGREES_IN_A_STOP;
            for (String bone : bonesOf(last, now)) {
                double degrees = Scene.degreesBetween(bone(last, bone), bone(now, bone));
                assertTrue(
                        degrees <= most,
                        what + ", frame " + frame + ": " + bone + " turns " + degrees);
            }
            last = now;
        }
    }

    /** A bite of a walking animal can leave the legs alone, and a hit moves them. */
    @ParameterizedTest
    @ValueSource(
            strings = {
                "tyrannosaurus_rex",
                "brachiosaurus",
                "dilophosaurus",
                "velociraptor",
                "gallimimus"
            })
    void aHitInABiteTakesTheStrideOfTheLegs(String name) throws IOException {
        BakedAnimations file = MissingClipPoseTest.load(name);
        for (int tick = 6; tick < 16; tick++) {
            DinoAnimatorTest[] pair = new DinoAnimatorTest[2];
            for (int i = 0; i < 2; i++) {
                pair[i] = awake(name, file);
                pair[i].play(40);
                pair[i].animal.setState(Dinosaur.IS_ATTACKING_STATE, true);
                pair[i].play(tick);
            }
            String what = name + ", tick " + tick;
            assertTakesOver(pair[0], pair[1], Dinosaur.IS_FLINCHING_STATE, 0.1, what);
        }
    }

    /**
     * Turns a state on and checks the first frame of its clip. A bone that the body moved is where
     * it was. Every other one is where the legs have it in this frame, and those that the body
     * takes from a blend of the legs are where that blend had them.
     *
     * @param control the same animal, for which nothing changes
     */
    private static void assertTakesOver(
            DinoAnimatorTest scene,
            DinoAnimatorTest control,
            EntityDataAccessor<Boolean> state,
            double blocksPerTick,
            String what) {
        Map<String, BoneSnapshot> last = scene.shown();
        Map<String, BoneSnapshot> body = new HashMap<>();
        Scene.apply(scene.bodyState, body);
        AnimationTimeline before = scene.body.getTimeline();
        scene.animal.setState(state, true);
        scene.firstFrameOfATick(blocksPerTick);
        control.firstFrameOfATick(blocksPerTick);
        assertNotSame(before, scene.body.getTimeline(), what);
        assertNotNull(control.legsState, what);

        Map<String, BoneSnapshot> expected = new HashMap<>();
        Scene.apply(control.legsState, expected);
        if (control.legs.isTransitioning()) {
            Map<String, BoneSnapshot> taken = new HashMap<>();
            Scene.apply(scene.bodyState, taken);
            taken.keySet().forEach(name -> expected.put(name, bone(last, name)));
        }
        expected.putAll(body);
        assertSamePose(expected, scene.shown(), what);
    }

    /**
     * The server ends the rest one tick before the animal gets up, so an idle begins for that tick.
     * The body goes up by the frames of that tick, and the clip to get up takes it from there: the
     * animal does not stand first and lie down once more.
     */
    @ParameterizedTest
    @ValueSource(
            strings = {
                "tyrannosaurus_rex",
                "tyrannosaurus_rex_male",
                "brachiosaurus",
                "brachiosaurus_sorna",
                "dilophosaurus"
            })
    void anAnimalThatGetsUpFromItsRestDoesNotStandFirst(String name) throws IOException {
        DinoAnimatorTest scene = awake(name, MissingClipPoseTest.load(name));
        scene.stand(30);
        Map<String, BoneSnapshot> stands = scene.shown();
        Map<String, BoneSnapshot> lies = scene.lieDown();
        String body = farthestBone(lies, stands);
        assertTrue(pixelsBetween(bone(lies, body), bone(stands, body)) > 15, "it lies on its feet");

        scene.animal.setState(Dinosaur.IS_RESTING_STATE, false);
        scene.stand(1);
        double inTheGap = wayUp(body, lies, scene.shown(), stands);
        // Two of the 30 frames of the blend into the idle: the first one shows the rest.
        assertEquals(2 / 30D, inTheGap, 0.001);

        scene.animal.setState(Dinosaur.IS_RISING_STATE, true);
        for (int frame = 0; frame < 10 * FRAMES_PER_TICK; frame++) {
            if (frame % FRAMES_PER_TICK == 0) {
                scene.firstFrameOfATick(0);
            } else {
                scene.drawFrame();
            }
            double way = wayUp(body, lies, scene.shown(), stands);
            assertTrue(way <= inTheGap + 0.001, name + " is up in frame " + frame + ": " + way);
        }
        assertEquals("getup", nameOfClip(scene.body));
    }

    /**
     * An animal with no clip to get up goes into its main idle. That one began in the tick before,
     * when the rest ended, and goes on.
     */
    @ParameterizedTest
    @ValueSource(strings = {"velociraptor", "velociraptor_sorna", "gallimimus", "triceratops"})
    void anAnimalWithNoClipToGetUpRisesInOneSmoothBlend(String name) throws IOException {
        DinoAnimatorTest scene = awake(name, MissingClipPoseTest.load(name));
        Map<String, BoneSnapshot> last = scene.lieDown();
        scene.animal.setState(Dinosaur.IS_RESTING_STATE, false);
        scene.firstFrameOfATick(0);
        assertSamePose(last, scene.shown(), name);
        assertTrue(scene.playsNothing() || nameOfClip(scene.body).equals("misc.idle"), name);
        assertEquals(10, scene.ticksOfBlend(), DELTA);
        AnimationTimeline rise = scene.body.getTimeline();

        scene.animal.setState(Dinosaur.IS_RISING_STATE, true);
        for (int tick = 1; tick <= 12; tick++) {
            scene.drawFrame();
            scene.drawFrame();
            scene.firstFrameOfATick(0);
            Map<String, BoneSnapshot> now = scene.shown();
            for (String bone : bonesOf(last, now)) {
                double degrees = Scene.degreesBetween(bone(last, bone), bone(now, bone));
                assertTrue(
                        degrees <= MOST_DEGREES_IN_A_TICK,
                        name + " tick " + tick + ": " + bone + " turns " + degrees);
            }
            last = now;
            if (tick < 10) {
                assertSame(rise, scene.body.getTimeline(), name + " starts again in tick " + tick);
            }
        }
    }

    /** Whether the model stands still in place of a main idle that it does not have. */
    private boolean playsNothing() {
        return nameOfClip(this.body).equals("internal.wait");
    }

    /** Rests until the clip of the rest plays alone, and returns that pose. */
    private Map<String, BoneSnapshot> lieDown() {
        this.animal.setState(Dinosaur.IS_RESTING_STATE, true);
        stand(200);
        return shown();
    }

    /** The bone that has the longest way between two poses. */
    private static String farthestBone(
            Map<String, BoneSnapshot> from, Map<String, BoneSnapshot> to) {
        return bonesOf(from, to).stream()
                .max(
                        Comparator.comparingDouble(
                                name -> pixelsBetween(bone(from, name), bone(to, name))))
                .orElseThrow();
    }

    /** How far a bone is on its way from one pose to another one, 0 to 1. */
    private static double wayUp(
            String name,
            Map<String, BoneSnapshot> lies,
            Map<String, BoneSnapshot> now,
            Map<String, BoneSnapshot> stands) {
        double whole = pixelsBetween(bone(lies, name), bone(stands, name));
        return 1 - pixelsBetween(bone(now, name), bone(stands, name)) / whole;
    }

    /** Loads the file of a model; a second call is a resource reload. */
    private void load(Identifier model) throws IOException {
        this.files.put(model, MissingClipPoseTest.load(model.getPath()));
    }

    /** The files that this test loaded. */
    private final class LoadedFiles implements ModelClips.Files {
        @Override
        public int[] available(Identifier model, AnimationChoice choice) {
            BakedAnimations file = loaded(model);
            return DinoAnimationAvailability.inFile(file, choice);
        }

        @Override
        public BakedAnimations loaded(Identifier model) {
            return DinoAnimatorTest.this.files.get(model);
        }
    }

    /**
     * An artist makes the walk half as long and reloads the resources. The file has the same name.
     */
    @Test
    void aReloadStartsTheWalkOfAnAnimalInViewFromTheNewFile() throws IOException {
        load(FEMALE);
        load(MALE);
        this.animal.model = FEMALE;
        play(60);
        double rate = this.legs.getAnimationSpeed();

        Map<String, Animation> changed = new HashMap<>(this.files.get(FEMALE).animations());
        Animation walk = changed.get("move.walk");
        changed.put(
                "move.walk",
                Animation.create(
                        walk.name(),
                        walk.length() / 2,
                        walk.loopType(),
                        walk.boneAnimations(),
                        walk.keyframeMarkers()));
        this.files.put(FEMALE, new BakedAnimations(changed));
        drawFrame();

        assertPlays(this.legs, FEMALE, "move.walk");
        assertEquals(0, this.legs.getCurrentTimelineTime(), DELTA);
        play(60);
        assertPlays(this.legs, FEMALE, "move.walk");
        assertEquals(rate / 2, this.legs.getAnimationSpeed(), 0.01, "the feet slide");
        assertTrue(this.legs.getCurrentTimelineTime() > BLEND_SECONDS, "the walk starts again");
    }

    @Test
    void aReloadStartsTheIdleOfAStandingAnimalFromTheNewFile() throws IOException {
        load(FEMALE);
        load(MALE);
        this.animal.model = FEMALE;
        this.animal.setState(Dinosaur.IS_RESTING_STATE, false);
        stand(40);
        assertTrue(this.body.getCurrentAnimationTime() > 0.5, "the idle has not begun");

        load(FEMALE);
        drawFrame();

        assertPlays(this.body, FEMALE, nameOfClip(this.body));
        assertEquals(0, this.body.getCurrentTimelineTime(), DELTA);
    }

    /**
     * The animal of a carcass, as its renderer lays it down: the second frame comes ten minutes
     * after the first, and then the time of the animal stands still.
     */
    @Test
    void theAnimalOfACarcassKeepsItsLastFrameInAReload() throws IOException {
        load(FEMALE);
        load(MALE);
        this.animal.model = FEMALE;
        this.animal.setState(Dinosaur.IS_RESTING_STATE, false);
        this.animal.dead = true;
        drawAgain();
        this.animal.tickCount = 12_000;
        this.age = 12_000;
        drawAgain();
        assertLiesDead();

        load(FEMALE);

        for (int frame = 0; frame < 5; frame++) {
            drawAgain();
            assertLiesDead();
        }
    }

    private void assertLiesDead() {
        assertPlays(this.body, FEMALE, "dead");
        double length = this.files.get(FEMALE).getAnimation("dead").length();
        assertEquals(length, this.body.getCurrentAnimationTime(), DELTA);
    }

    /** One that fell in view goes on falling: it does not stand up to fall again. */
    @Test
    void anAnimalInItsFallFallsOnInAReload() throws IOException {
        load(BRACHIOSAURUS);
        this.animal.model = BRACHIOSAURUS;
        this.animal.setState(Dinosaur.IS_RESTING_STATE, false);
        stand(20);
        this.animal.dead = true;
        stand(80);

        load(BRACHIOSAURUS);
        drawFrame();

        assertEquals("dead", nameOfClip(this.body));
        assertEquals(4, this.body.getCurrentAnimationTime(), 0.05);
    }

    /**
     * A Tyrannosaurus lies down behind the player: its clip lasts 3.96 seconds. When he looks again
     * after 2 seconds the animal is in the middle of it, and not at its start.
     */
    @Test
    void anAnimalThatLiesDownOutOfViewIsOnItsWayWhenItComesBack() throws IOException {
        load(FEMALE);
        load(MALE);
        this.animal.model = FEMALE;
        play(40);
        this.animal.setState(Dinosaur.IS_RESTING_STATE, false);
        this.animal.setState(Dinosaur.IS_SITTING_STATE, true);
        tickOutOfView(40);

        drawFrameAfterAGap();

        assertPlays(this.body, FEMALE, "rest");
        assertEquals(2, this.body.getCurrentAnimationTime(), 0.05);

        // Then it rests: that clip loops, so it starts at its first frame.
        this.animal.setState(Dinosaur.IS_SITTING_STATE, false);
        this.animal.setState(Dinosaur.IS_RESTING_STATE, true);
        tickOutOfView(33);
        drawFrameAfterAGap();
        assertPlays(this.body, FEMALE, "restidle");
        assertEquals(0, this.body.getCurrentAnimationTime(), DELTA);
        assertFalse(this.body.isTransitioning());
    }

    /** The death clip lasts 0.96 seconds: after 15 ticks the animal is three quarters down. */
    @Test
    void anAnimalThatDiedOutOfViewIsOnItsWayDownWhenItComesBack() throws IOException {
        walkInView();
        this.animal.dead = true;
        assertInTheMiddleAfterFifteenTicks("dead");
    }

    @Test
    void anAnimalThatGetsUpOutOfViewIsOnItsWayWhenItComesBack() throws IOException {
        walkInView();
        this.animal.setState(Dinosaur.IS_RISING_STATE, true);
        assertInTheMiddleAfterFifteenTicks("getup");
    }

    @Test
    void aCallThatBeganOutOfViewIsInItsMiddleWhenTheAnimalComesBack() throws IOException {
        walkInView();
        this.animal.getEntityData().set(Dinosaur.ONE_SHOT, OneShotAction.CALLING.id());
        assertInTheMiddleAfterFifteenTicks("call");
    }

    /** The legs stand between two turns, and the second turn is over after 5 ticks. */
    @Test
    void theLegsStepInAShortTurnSoonAfterAnotherOne() throws IOException {
        load(FEMALE);
        load(MALE);
        this.animal.model = FEMALE;
        this.animal.setState(Dinosaur.IS_RESTING_STATE, false);
        stand(40);
        this.animal.setState(Dinosaur.TURNING_LEFT_STATE, true);
        stand(10);
        assertPlays(this.legs, FEMALE, "move.walk");
        this.animal.setState(Dinosaur.TURNING_LEFT_STATE, false);
        stand(2);

        this.animal.setState(Dinosaur.TURNING_RIGHT_STATE, true);
        stand(1);
        assertPlays(this.legs, FEMALE, "move.walk");
        stand(4);
        this.animal.setState(Dinosaur.TURNING_RIGHT_STATE, false);
        stand(1);
        assertPlays(this.legs, FEMALE, "move.walk");
    }

    /** The body goes to higher x and looks to lower x, as in a lane too narrow for a turn. */
    @Test
    void aBodyThatBacksUpPlaysItsWalkFromTheEnd() throws IOException {
        lookBackward();
        stand(20);
        this.animal.setState(Dinosaur.REVERSING, true);
        play(4, 0.01);
        assertNotEquals("move.walk", clipOfLegs(), "it sets off");
        play(20, BACK_PACE);
        assertEquals(ReversedClip.WALK_BACK, clipOfLegs());
        double before = this.legs.getCurrentAnimationTime();
        play(4, BACK_PACE);
        assertTrue(this.legs.getCurrentAnimationTime() > before, "it plays forward");
        for (int tick = 0; tick < 6; tick++) {
            play(1, 0.01);
            assertNotEquals("move.walk", clipOfLegs(), "it brakes");
        }
        assertNull(this.legs.getCurrentRawAnimation(), "its legs stand");
    }

    /** A push with no reverse shows the walk, as a push to any other side. */
    @Test
    void aBodyThatIsPushedBackwardPlaysItsWalk() throws IOException {
        lookBackward();
        stand(20);
        play(5, BACK_PACE);
        assertEquals("move.walk", clipOfLegs());
    }

    /** The walk of a turn on the spot lasts on until the body is slow. A reverse ends it. */
    @Test
    void theWalkOfATurnDoesNotLastIntoAReverse() throws IOException {
        lookBackward();
        stand(20);
        this.animal.setState(Dinosaur.TURNING_LEFT_STATE, true);
        play(10, 0.005);
        assertEquals("move.walk", clipOfLegs());
        this.animal.setState(Dinosaur.TURNING_LEFT_STATE, false);
        this.animal.setState(Dinosaur.REVERSING, true);
        for (int tick = 0; tick < 10; tick++) {
            play(1, 0.005);
            assertNotEquals("move.walk", clipOfLegs());
        }
    }

    /** A Tyrannosaurus that is awake and looks to lower x: each test moves it to higher x. */
    private void lookBackward() throws IOException {
        load(FEMALE);
        this.animal.model = FEMALE;
        this.animal.setState(Dinosaur.IS_RESTING_STATE, false);
        this.animal.yBodyRot = 90;
    }

    private @Nullable String clipOfLegs() {
        AnimationPoint shown = this.legs.getCurrentAnimationPoint();
        return shown == null ? null : shown.animation().name();
    }

    /** A Tyrannosaurus that walks, awake, before the player looks away. */
    private void walkInView() throws IOException {
        load(FEMALE);
        load(MALE);
        this.animal.model = FEMALE;
        this.animal.setState(Dinosaur.IS_RESTING_STATE, false);
        play(40);
    }

    /** The state begins as the player looks away, and he looks back 15 ticks later. */
    private void assertInTheMiddleAfterFifteenTicks(String clip) {
        tickOutOfView(15);
        drawFrameAfterAGap();
        assertPlays(this.body, FEMALE, clip);
        assertEquals(0.75, this.body.getCurrentAnimationTime(), 0.05);
    }

    /** A flinch in between starts the lie-down again, as it does in view. */
    @Test
    void aStateThatAnotherOneInterruptedBeginsAgain() throws IOException {
        load(FEMALE);
        load(MALE);
        this.animal.model = FEMALE;
        play(40);
        this.animal.setState(Dinosaur.IS_RESTING_STATE, false);
        this.animal.setState(Dinosaur.IS_SITTING_STATE, true);
        tickOutOfView(30);
        this.animal.setState(Dinosaur.IS_FLINCHING_STATE, true);
        tickOutOfView(10);
        drawFrameAfterAGap();
        assertPlays(this.body, FEMALE, "flinch");
        assertEquals(0.5, this.body.getCurrentAnimationTime(), 0.05);

        this.animal.setState(Dinosaur.IS_FLINCHING_STATE, false);
        tickOutOfView(20);
        drawFrameAfterAGap();
        assertPlays(this.body, FEMALE, "rest");
        assertEquals(1, this.body.getCurrentAnimationTime(), 0.05);
    }

    /**
     * The Sorna Brachiosaurus has no clip for the rest: its lie-down of 8.25 seconds goes on in it.
     * It ate when the player looked away, and lay down for 3.45 seconds and rested for 1.
     */
    @Test
    void aRestWithNoClipCountsFromTheLieDown() throws IOException {
        load(FEMALE);
        load(SORNA);
        this.animal.model = SORNA;
        this.animal.setState(Dinosaur.IS_RESTING_STATE, false);
        this.animal.setState(Dinosaur.IS_EATING_STATE, true);
        play(40);
        this.animal.setState(Dinosaur.IS_EATING_STATE, false);
        lieDownOutOfView();

        drawFrameAfterAGap();

        assertPlays(this.body, SORNA, "rest");
        assertEquals(4.45, this.body.getCurrentAnimationTime(), 0.05);
    }

    /** It stood in its idle when the player looked away. In the next frames it lies down on. */
    @Test
    void aRestWithNoClipCountsFromTheLieDownAfterAnIdle() throws IOException {
        load(FEMALE);
        load(SORNA);
        this.animal.model = SORNA;
        this.animal.setState(Dinosaur.IS_RESTING_STATE, false);
        stand(20);
        assertTrue(this.body.getCurrentAnimationTime() > 0.5, "the idle has not begun");
        lieDownOutOfView();

        drawFrameAfterAGap();

        assertPlays(this.body, SORNA, "rest");
        assertEquals(4.45, this.body.getCurrentAnimationTime(), 0.05);
        stand(20);
        assertPlays(this.body, SORNA, "rest");
        assertEquals(5.45, this.body.getCurrentAnimationTime(), 0.05);
    }

    /** No frame drew it before, but the client had it when it lay down. */
    @Test
    void aRestWithNoClipCountsFromTheLieDownInTheFirstFrameOfAll() throws IOException {
        load(FEMALE);
        load(SORNA);
        this.animal.model = SORNA;
        this.animal.setState(Dinosaur.IS_RESTING_STATE, false);
        tickOutOfView(10);
        lieDownOutOfView();

        drawFrame();

        assertPlays(this.body, SORNA, "rest");
        assertEquals(4.45, this.body.getCurrentAnimationTime(), 0.05);
    }

    /** One that lay when the client got it shows the last frame, from the second frame on. */
    @Test
    void anAnimalThatAlreadyLayWhenItWasFirstSeenLies() throws IOException {
        load(FEMALE);
        load(SORNA);
        this.animal.model = SORNA;
        tickOutOfView(20);

        drawFrame();
        drawFrame();

        assertPlays(this.body, SORNA, "rest");
        assertEquals(8.25, this.body.getCurrentAnimationTime(), DELTA);
    }

    /** One that the client got in the middle of its lie-down goes on with it in the rest. */
    @Test
    void anAnimalThatLayDownWhenItWasFirstSeenGoesOn() throws IOException {
        load(FEMALE);
        load(SORNA);
        this.animal.model = SORNA;
        this.animal.setState(Dinosaur.IS_RESTING_STATE, false);
        this.animal.setState(Dinosaur.IS_SITTING_STATE, true);
        stand(40);
        // 40 ticks, of which the blend takes 10.
        double before = this.body.getCurrentAnimationTime();
        assertEquals(1.5, before, 0.05);

        this.animal.setState(Dinosaur.IS_SITTING_STATE, false);
        this.animal.setState(Dinosaur.IS_RESTING_STATE, true);
        stand(20);

        assertPlays(this.body, SORNA, "rest");
        assertEquals(before + 1, this.body.getCurrentAnimationTime(), 0.05);
    }

    /**
     * A Brachiosaurus dies behind the player, who never saw it before. Its death clip lasts 8.25
     * seconds. He turns round after 4 seconds.
     */
    @Test
    void anAnimalThatDiedBeforeItsFirstFrameIsOnItsWayDown() throws IOException {
        load(BRACHIOSAURUS);
        this.animal.model = BRACHIOSAURUS;
        this.animal.setState(Dinosaur.IS_RESTING_STATE, false);
        tickOutOfView(10);
        this.animal.dead = true;
        tickOutOfView(80);

        drawFrame();

        assertEquals("dead", nameOfClip(this.body));
        double first = this.body.getCurrentAnimationTime();
        assertEquals(4, first, 0.05);
        assertFalse(this.body.isTransitioning(), "it blends from its stand");
        drawFrame();
        assertEquals(first + 1 / 60D, this.body.getCurrentAnimationTime(), DELTA);
    }

    /** One that was dying when the client got it has no known start: its fall begins. */
    @Test
    void anAnimalThatWasDyingWhenItWasFirstSeenStartsToFall() throws IOException {
        load(BRACHIOSAURUS);
        this.animal.model = BRACHIOSAURUS;
        this.animal.setState(Dinosaur.IS_RESTING_STATE, false);
        this.animal.dead = true;
        tickOutOfView(80);

        drawFrame();

        assertEquals("dead", nameOfClip(this.body));
        assertEquals(0, this.body.getCurrentTimelineTime(), DELTA);
    }

    /** The animal lies down for 69 ticks and rests for 20. */
    private void lieDownOutOfView() {
        this.animal.setState(Dinosaur.IS_SITTING_STATE, true);
        tickOutOfView(69);
        this.animal.setState(Dinosaur.IS_SITTING_STATE, false);
        this.animal.setState(Dinosaur.IS_RESTING_STATE, true);
        tickOutOfView(20);
    }

    /** Some ticks in which the animal stands still and no frame draws it. */
    private void tickOutOfView(int ticks) {
        this.animal.standAt(this.animal.getX(), 64, 0);
        for (int tick = 0; tick < ticks; tick++) {
            this.animator.clientTick();
            this.animal.tickCount++;
            this.age++;
        }
    }

    private void drawFrameAfterAGap() {
        this.frame.addGeckolibData(RestartableAnimationController.BACK_IN_VIEW, true);
        drawFrame();
        this.frame.getDataMap().clear();
    }

    /** Plays some ticks in which the animal walks 0.1 blocks each. */
    private void play(int ticks) {
        play(ticks, 0.1);
    }

    /** Plays some ticks in which the animal does not move. */
    private void stand(int ticks) {
        play(ticks, 0);
    }

    private void play(int ticks, double blocksPerTick) {
        for (int tick = 0; tick < ticks; tick++) {
            this.animal.standAt(this.animal.getX() + blocksPerTick, 64, 0);
            this.animator.clientTick();
            this.animal.tickCount++;
            for (int i = 0; i < FRAMES_PER_TICK; i++) {
                drawFrame();
            }
        }
    }

    /** What the renderer and then GeckoLib do with the clips of an animal in one frame. */
    private void drawFrame() {
        this.age += 1D / FRAMES_PER_TICK;
        drawAgain();
    }

    /** Draws a frame in which the animal is as old as in the one before. */
    private void drawAgain() {
        this.animal.restartClipsIfModelChanged();
        this.legsState = extract(this.legs);
        this.bodyState = extract(this.body);
    }

    private @Nullable ControllerState extract(AnimationController<Dinosaur> controller) {
        MolangQueries.Actor<Dinosaur> actor =
                new MolangQueries.Actor<>(
                        this.animal, this.frame, controller, this.age, 0.5F, null, null, null);
        return controller.extractControllerState(this.animal, this.frame, null, actor, this.model);
    }

    /** Checks that the controller plays the clip of this file, and not one of the same name. */
    private void assertPlays(
            AnimationController<Dinosaur> controller, Identifier file, String name) {
        Animation expected = this.files.get(file).getAnimation(name);
        Identifier other = file.equals(FEMALE) ? MALE : FEMALE;
        assertNotNull(expected, name);
        assertNotSame(expected, this.files.get(other).getAnimation(name));
        assertSame(expected, clipOf(controller), name);
    }

    private static Animation clipOf(AnimationController<Dinosaur> controller) {
        return Objects.requireNonNull(controller.getTimeline())
                .getAnimationStage(controller.getCurrentTimelineTime())
                .animation();
    }

    private static String nameOfClip(AnimationController<Dinosaur> controller) {
        return clipOf(controller).name();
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
            return DinoAnimatorTest.this.age;
        }
    }

    /**
     * Finds a clip in the file of the model that the animal draws, as the model of the mod does.
     */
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
            if (name.equals(ReversedClip.WALK_BACK)) {
                return ReversedClip.of(getBakedAnimation(animatable, "move.walk"), name);
            }
            return Objects.requireNonNull(
                    DinoAnimatorTest.this
                            .files
                            .get(getAnimationResource(animatable))
                            .getAnimation(name),
                    name);
        }
    }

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

    /**
     * From rest into a drink. GeckoLib counts some lengths a tick longer than they are, and such a
     * blend ends on the way: the last frame of this one shows the clip alone.
     */
    @ParameterizedTest
    @ValueSource(ints = {20, 60, 144})
    void aBlendOfTenTicksReachesItsFullWeightInItsLastTick(int fps) {
        int blendFrames = fps / 2;
        for (Species species : Species.values()) {
            Scene scene = new Scene(species, fps, Order.TICK_FIRST);
            scene.play(fps);
            scene.drinking = true;
            for (int frame = 0; frame <= blendFrames; frame++) {
                scene.frame();
                assertNotNull(scene.body, scene.toString());
                double seconds = scene.body.transitionTime();
                // At exactly ten ticks, the sum can round just above the end of the blend.
                double weight = seconds < 0 ? 1 : seconds * 20 / scene.body.transitionTicks();
                assertEquals(frame / (double) blendFrames, weight, TOLERANCE, scene.toString());
            }
            scene.frame();
            assertFalse(scene.main.isTransitioning(), scene.toString());
            assertEquals("drink", scene.body.animationPoint().animation().name());
        }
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
                double degrees = Scene.degreesBetween(before, entry.getValue());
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

    @Test
    void cuttingAWalkDuringEaseInKeepsItsFirstPostKey() {
        Scene scene = new Scene(Species.GALLIMIMUS, 20, Order.TICK_FIRST);
        scene.gait = MovementGait.Gait.WALK;
        scene.play(2);
        assertTrue(scene.movement.isTransitioning());
        Map<String, BoneSnapshot> last = new HashMap<>();
        Scene.apply(scene.legs, last);
        scene.switchGait(MovementGait.Gait.RUN, 1);
        scene.frame();
        Map<String, BoneSnapshot> first = new HashMap<>();
        Scene.apply(scene.legs, first);
        assertSamePose(last, first, scene.toString());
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
                    : action.play(state, movement, gait, 0);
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
            bones.forEach((name, bone) -> result.put(name, rotationOf(bone)));
            return result;
        }

        private static Quaternionf rotationOf(BoneSnapshot bone) {
            return new Quaternionf().rotationZYX(bone.getRotZ(), bone.getRotY(), bone.getRotX());
        }

        private static double degreesBetween(BoneSnapshot one, BoneSnapshot other) {
            return degreesBetween(rotationOf(one), rotationOf(other));
        }

        private static double degreesBetween(Quaternionf one, Quaternionf other) {
            return Math.toDegrees(2 * Math.acos(Math.min(1, Math.abs(one.dot(other)))));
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

        /** In the game GeckoLib gives each state its data. No frame here comes after a gap. */
        @Override
        public Map<DataTicket<?>, Object> getDataMap() {
            return Map.of();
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
