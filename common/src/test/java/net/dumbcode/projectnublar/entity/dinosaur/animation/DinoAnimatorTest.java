package net.dumbcode.projectnublar.entity.dinosaur.animation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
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
import net.dumbcode.projectnublar.api.animation.Act;
import net.dumbcode.projectnublar.api.animation.IdleHabits;
import net.dumbcode.projectnublar.api.dinosaur.MassRules;
import net.dumbcode.projectnublar.api.dinosaur.SkinNumbers;
import net.dumbcode.projectnublar.api.dinosaur.SkinSet;
import net.dumbcode.projectnublar.api.dinosaur.SkinSets;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesGait;
import net.dumbcode.projectnublar.client.renderer.bake.BakeCache;
import net.dumbcode.projectnublar.client.renderer.bake.BakerRig;
import net.dumbcode.projectnublar.client.renderer.detail.RenderNotices;
import net.dumbcode.projectnublar.entity.dinosaur.BareDinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.GaitMix;
import net.dumbcode.projectnublar.entity.dinosaur.GaitNumbers;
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
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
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
    private static final Identifier VELOCIRAPTOR = Constants.modLoc("velociraptor");
    private static final Identifier BRACHIOSAURUS = Constants.modLoc("brachiosaurus");
    private static final Identifier SORNA = Constants.modLoc("brachiosaurus_sorna");

    private static final int FRAMES_PER_TICK = 3;
    private static final double BLEND_SECONDS = 0.25;
    private static final double DELTA = 1.0E-6;

    private final BareDinosaur animal = BareDinosaur.make();
    private final DinoAnimator animator =
            new DinoAnimator(
                    this.animal,
                    (before, model) -> ModelClips.of(before, model, new LoadedFiles()));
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
        Animation ofTheFemale = assertWalks();
        assertPlays(this.body, FEMALE, "restidle");
        assertTrue(this.legs.getCurrentAnimationTime() > 0.5, "the walk has not begun");
        assertTrue(this.body.getCurrentAnimationTime() > 0.5, "the rest has not begun");

        this.animal.model = MALE;
        drawFrame();

        Animation ofTheMale = assertWalks();
        assertNotSame(ofTheFemale, ofTheMale);
        assertPlays(this.body, MALE, "restidle");
        assertEquals(0, this.legs.getCurrentTimelineTime(), DELTA);
        assertEquals(0, this.body.getCurrentTimelineTime(), DELTA);

        // It restarts once: after 8 ticks each is past a quarter of a second.
        play(8);
        assertSame(ofTheMale, assertWalks());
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
     * dust and a shake. The mod knows none of them. The legs show a mix of the walk and the run, so
     * the events of the walk do not come.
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
        for (String event : new String[] {"left step", "right step", "dust", "shake"}) {
            expected.add(
                    "Unknown keyframe event name: "
                            + event
                            + " in restidle of projectnublar:entity/tyrannosaurus_rex");
        }
        assertEquals(
                expected.stream().sorted().toList(),
                lines.stream()
                        .map(line -> line.substring(line.indexOf("Unknown")))
                        .sorted()
                        .toList(),
                "the clip ran several times");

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
            scene.firstFrameOfATick(0.1);
            assertNotNull(scene.legsState, what);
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
        tick(blocksPerTick);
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
        assertSamePose(expected, actual, SAME_DEGREES, SAME_PIXELS, what);
    }

    private static void assertSamePose(
            Map<String, BoneSnapshot> expected,
            Map<String, BoneSnapshot> actual,
            double sameDegrees,
            double samePixels,
            String what) {
        for (String name : bonesOf(expected, actual)) {
            BoneSnapshot before = bone(expected, name);
            BoneSnapshot after = bone(actual, name);
            String bone = what + ": " + name;
            assertEquals(0, Scene.degreesBetween(before, after), sameDegrees, bone);
            assertEquals(0, pixelsBetween(before, after), samePixels, bone);
            assertEquals(before.getScaleX(), after.getScaleX(), samePixels, bone);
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
            DinoAnimatorTest drinks = soonAfterAWalk(name, file, tick);
            DinoAnimatorTest stands = soonAfterAWalk(name, file, tick);
            String what = "%s, tick %d".formatted(name, tick);
            assertTakesOver(drinks, stands, Dinosaur.IS_DRINKING_STATE, 0, what);
        }
    }

    /** An animal some ticks after the first frame in which its walk no longer plays. */
    private static DinoAnimatorTest soonAfterAWalk(String name, BakedAnimations file, int ticks) {
        DinoAnimatorTest scene = awake(name, file);
        scene.play(40);
        while (nameOfClip(scene.legs).equals("move.gait")) {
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
        assertEquals("move.gait", from.animation().name());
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
            // The client never picks a call to its own kind.
            boolean isPicked = idle != null && !Act.GREET.clips().contains(idle.name());
            if (isPicked && idle.loopType() != LoopType.LOOP) {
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
        while (nameOfClip(this.legs).equals("move.gait")) {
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
     * it was. Every other one is where the legs have it in this frame. Those that a hit takes, or
     * another clip takes from a blend of the legs, are where they were.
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
        if (control.legs.isTransitioning() || state == Dinosaur.IS_FLINCHING_STATE) {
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
        Animation before = assertWalks();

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

        Animation after = assertWalks();
        assertEquals(before.length() / 2, after.length(), DELTA);
        assertEquals(0, this.legs.getCurrentTimelineTime(), DELTA);
        play(60);
        assertSame(after, assertWalks());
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
    void aFrightThatBeganOutOfViewIsInItsMiddleWhenTheAnimalComesBack() throws IOException {
        // The Tyrannosaurus has no clip for it.
        walkInView(VELOCIRAPTOR);
        this.animal.getEntityData().set(Dinosaur.ONE_SHOT, OneShotAction.STARTLED.id());
        assertInTheMiddleAfterFifteenTicks(VELOCIRAPTOR, "startled");
    }

    /** From a stand to the top pace and back: one clip, which starts once and never changes. */
    @ParameterizedTest
    @MethodSource("modelsThatRunOnTheirWalkingLegs")
    void oneClipPlaysAtEveryPace(String model) throws IOException {
        DinoAnimatorTest scene = walker(model);
        ExpectedLegs expected = new ExpectedLegs(model);
        Set<AnimationTimeline> started = Collections.newSetFromMap(new IdentityHashMap<>());
        double least = 0.004;
        double top = 1.1 * expected.numbers.runClipSpeed() / 20;
        double runs = 0;
        int mixedTicks = 0;
        for (int tick = 1; tick <= 200; tick++) {
            double blocks = least + (top - least) * Math.min(tick, 200 - tick) / 100;
            expected.step.tick(blocks, 20 * blocks, expected.numbers);
            scene.play(1, blocks);
            scene.assertWalks();
            started.add(scene.legs.getTimeline());
            double share = expected.step.shareAt(0.5F);
            scene.assertLegs(expected, expected.step.pointAt(0.5F), share, "tick " + tick);
            runs = Math.max(runs, share);
            mixedTicks += share > 0.05 && share < 0.95 ? 1 : 0;
        }
        assertEquals(1, started.size(), "it starts again at another pace");
        assertEquals(1, runs, DELTA, "it never runs");
        assertTrue(mixedTicks > 10, "both clips show in only " + mixedTicks + " ticks");
    }

    /**
     * A slow start with a late position packet in it, and then a creep at a tenth of the walk: the
     * legs go as far as the body in each tick.
     */
    @ParameterizedTest
    @MethodSource("models")
    void theLegsStepInEveryTickInWhichTheBodyMoves(String model) throws IOException {
        DinoAnimatorTest scene = walker(model);
        ExpectedLegs expected = new ExpectedLegs(model);
        double[] start = {0.0035, 0.0035, 0.0035, 0, 0.0078, 0.0098, 0.0098};
        double creep = 0.1 * expected.numbers.walkClipSpeed() / 20;
        double way = 0;
        int judged = 0;
        for (int tick = 0; tick < 60; tick++) {
            double blocks = tick < start.length ? start[tick] : creep;
            scene.play(1, blocks);
            scene.assertWalks();
            // The last frame of the tick is drawn in its middle.
            double point = (way + blocks / 2) / expected.numbers.walkCycle();
            judged += scene.assertLegs(expected, point, 0, "tick " + tick) ? 1 : 0;
            way += blocks;
        }
        assertTrue(judged > 40, "only " + judged + " ticks");
    }

    /**
     * A body that creeps for some ticks and stands again. The legs wait two ticks for a late
     * packet, and then they go to rest from the part of the walk that shows.
     */
    @ParameterizedTest
    @MethodSource("models")
    void aStopInsideTheEaseInBlendsFromThePoseThatShows(String model) throws IOException {
        for (int ticks = 2; ticks <= 10; ticks++) {
            DinoAnimatorTest scene = walker(model);
            scene.stand(10);
            scene.play(ticks, 0.0035);
            scene.stand(2);
            assertTrue(scene.legs.isTransitioning(), "the walk is in after " + ticks);
            Map<String, BoneSnapshot> last = scene.legBones();
            double shown = farthestTurn(last, Map.of());
            assertTrue(shown > 0.5, "the legs are at rest: " + shown);

            scene.firstFrameOfATick(0);

            assertEquals("internal.wait", nameOfClip(scene.legs));
            String what = model + " after " + ticks;
            assertSamePose(last, scene.legBones(), EXACT_DEGREES, EXACT_PIXELS, what);
            scene.stand(2);
            assertTrue(farthestTurn(scene.legBones(), Map.of()) < 0.8 * shown, "it stays there");
        }
    }

    /** On its way back the animal is at the top of its backward pace, where a way ahead mixes. */
    @ParameterizedTest
    @MethodSource("models")
    void backwardShowsTheWalkClipWithAFallingPoint(String model) throws IOException {
        DinoAnimatorTest scene = walker(model);
        ExpectedLegs expected = new ExpectedLegs(model);
        double top = MassRules.backSpeed(expected.numbers.walkClipSpeed()) / 20;
        scene.stand(10);
        scene.animal.setState(Dinosaur.REVERSING, true);
        double point = 0;
        for (int tick = 1; tick <= 60; tick++) {
            double blocks = top * Math.min(tick, 20) / 20;
            scene.play(1, -blocks);
            scene.assertWalks();
            double cycles = blocks / expected.numbers.walkCycle();
            boolean isIn = scene.assertLegs(expected, point - cycles / 2, 0, "tick " + tick);
            assertEquals(tick > DinoAnimator.WALK_START_TICKS, isIn, "tick " + tick);
            point -= cycles;
        }
        assertTrue(point < -1, "less than a cycle: " + point);
    }

    /** The control goes the same way with the flag set: its feet land. */
    @ParameterizedTest
    @MethodSource("models")
    void aPushBackwardWithTheFlagClearShowsForwardLegsAndCountsNoLanding(String model)
            throws IOException {
        ExpectedLegs expected = new ExpectedLegs(model);
        double blocks = expected.numbers.walkClipSpeed() / 20;
        for (boolean isReversing : new boolean[] {false, true}) {
            DinoAnimatorTest scene = walker(model);
            scene.stand(10);
            scene.animal.setState(Dinosaur.REVERSING, isReversing);
            double point = 0;
            int landings = 0;
            for (int tick = 1; tick <= 100; tick++) {
                scene.play(1, -blocks);
                scene.assertWalks();
                double cycles = (isReversing ? -blocks : blocks) / expected.numbers.walkCycle();
                scene.assertLegs(expected, point + cycles / 2, 0, "tick " + tick);
                point += cycles;
                for (int leg = 0; leg < expected.numbers.legShifts().length; leg++) {
                    landings += scene.step().landings(leg, 0.3);
                }
            }
            assertEquals(isReversing, landings > 0, landings + " landings");
        }
    }

    /**
     * The body stops at once, out of a walk and out of a run. The legs wait two ticks for a late
     * packet. In the third one the animal stands, without a new start later.
     */
    @ParameterizedTest
    @MethodSource("modelsThatRunOnTheirWalkingLegs")
    void theIdleEdgeFiresOnceInTheThirdTickOfAStand(String model) throws IOException {
        GaitMix.Numbers numbers = new ExpectedLegs(model).numbers;
        for (double pace : new double[] {numbers.walkClipSpeed(), numbers.runClipSpeed()}) {
            DinoAnimatorTest scene = walker(model);
            scene.play(40, pace / 20);
            for (int tick = 0; tick < 2; tick++) {
                scene.stand(1);
                scene.assertWalks();
                assertNull(scene.body.getTimeline(), "it stands already after " + tick);
            }
            scene.assertStandsFromNowOn();
        }
    }

    private void assertStandsFromNowOn() {
        firstFrameOfATick(0);
        AnimationTimeline legsToRest = this.legs.getTimeline();
        AnimationTimeline idle = this.body.getTimeline();
        assertEquals("internal.wait", nameOfClip(this.legs));
        // The idle of the Triceratops moves no bone, and the Sorna Velociraptor has none.
        Animation clip = this.files.get(this.animal.model).getAnimation("misc.idle");
        boolean hasIdle = clip != null && clip.boneAnimations().length > 0;
        assertEquals(hasIdle ? "misc.idle" : null, idle == null ? null : nameOfClip(this.body));
        for (int tick = 0; tick < 40; tick++) {
            stand(1);
            assertSame(idle, this.body.getTimeline(), "tick " + tick);
            boolean isOver = this.legs.getCurrentRawAnimation() == null;
            assertTrue(isOver || this.legs.getTimeline() == legsToRest, "tick " + tick);
        }
    }

    /**
     * The slowest strokes of a swimmer, 0.0113 blocks in a tick, go on through a tick with no
     * position packet. Vanilla takes a motion of 0.003 blocks for none.
     */
    @Test
    void aSwimmerSwimsThroughAMissedStrokeAndRestsWhenItOnlyFloats() throws IOException {
        DinoAnimatorTest scene = walker("tyrannosaurus_rex");
        scene.animal.setState(Dinosaur.IS_SWIMMING_STATE, true);
        scene.play(20, 0.0113);
        for (int stroke = 0; stroke < 5; stroke++) {
            scene.play(4, 0.0113);
            assertEquals("swim", nameOfClip(scene.body));
            scene.stand(1);
            assertEquals("swim", nameOfClip(scene.body));
        }
        scene.play(40, 0.003);
        assertNull(scene.legs.getTimeline(), "the legs still move");
        assertEquals("misc.idle", nameOfClip(scene.body));
    }

    /**
     * An attack and a hit cut into a pace between walk and run, once with the walk in and once in
     * its ease-in. The bones that they move start where the player saw them last, while the legs
     * have gone on.
     */
    @ParameterizedTest
    @ValueSource(
            strings = {
                "tyrannosaurus_rex",
                "gallimimus",
                "brachiosaurus",
                "velociraptor",
                "dilophosaurus"
            })
    void anAttackTakesThePoseOfTheLastFrameAtAShareOfAThirdAndInsideABlend(String model)
            throws IOException {
        ExpectedLegs expected = new ExpectedLegs(model);
        double blocks = expected.speedAtShare(1 / 3.0) / 20;
        for (int seed = 0; seed < 4; seed++) {
            for (int ticks : new int[] {5, 60}) {
                for (EntityDataAccessor<Boolean> action :
                        List.of(Dinosaur.IS_ATTACKING_STATE, Dinosaur.IS_FLINCHING_STATE)) {
                    String what = "%s, seed %d, %d, %d".formatted(model, seed, ticks, action.id());
                    DinoAnimatorTest scene = walker(model);
                    scene.animal.getRandom().setSeed(seed);
                    scene.play(ticks, blocks);
                    assertEquals(ticks == 5, scene.legs.isTransitioning(), what);
                    Map<String, BoneSnapshot> last = scene.shown();

                    scene.animal.setState(action, true);
                    scene.firstFrameOfATick(blocks);

                    assertPlainNumbers(scene.bodyState.prevAnimationPoint());
                    Map<String, BoneSnapshot> first = new HashMap<>();
                    Scene.apply(scene.bodyState, first);
                    Map<String, BoneSnapshot> before = new HashMap<>();
                    first.keySet().forEach(name -> before.put(name, bone(last, name)));
                    assertSamePose(before, first, EXACT_DEGREES, EXACT_PIXELS, what);
                    assertTrue(farthestTurn(last, scene.legBones()) > 0.5, what + ": they stand");
                    if (ticks == 60) {
                        boolean isAttack = action == Dinosaur.IS_ATTACKING_STATE;
                        assertEquals(isAttack ? 7 : 2, scene.ticksOfBlend(), DELTA, what);
                    }
                }
            }
        }
    }

    /** The models of the mod, each with files of its own. */
    static Set<String> models() {
        return GaitNumbersTest.gaitsByModel().keySet();
    }

    /** The models whose walk goes over into their run: not the one that walks on four legs. */
    static Set<String> modelsThatRunOnTheirWalkingLegs() {
        Set<String> models = new HashSet<>(models());
        assertTrue(models.remove("parasaurolophus"));
        return models;
    }

    /** An awake animal that has the gait numbers of its species, before its first frame. */
    private static DinoAnimatorTest walker(String model) throws IOException {
        DinoAnimatorTest scene = awake(model, MissingClipPoseTest.load(model));
        String species = model.replace("_male", "").replace("_sorna", "");
        scene.animal.skins = SkinSets.of(GaitNumbersTest.species(species)).getFirst();
        return scene;
    }

    /**
     * The server says on how many legs a Parasaurolophus goes (D1238). On four it shows its walk,
     * also at a run, and on two its walk on two and its run. A change on its way blends over half a
     * second, and after a stop it stands on four again.
     */
    @Test
    void aParasaurolophusGoesOnAsManyLegsAsTheServerSays() throws IOException {
        DinoAnimatorTest scene = walker("parasaurolophus");
        scene.animal.putOnClient(null);
        scene.play(40, 0.3);
        scene.assertWalks();

        GaitMix.Phase server = new GaitMix.Phase();
        server.tick(0.3, 6, new GaitNumbers().of(scene.animal, true));
        int onTwoLegs = 1 << 17;
        assertTrue(GaitMix.isOnTwoLegs(server.state() | onTwoLegs));
        scene.animator.takeStepState(server.state() | onTwoLegs);
        scene.play(1, 0.3);
        assertEquals("move.gait_on_two_legs", nameOfClip(scene.legs));
        assertEquals(10, 20 * scene.legs.getTimeline().stages()[0].endTime(), DELTA);
        scene.play(40, 0.3);
        assertEquals("move.gait_on_two_legs", nameOfClip(scene.legs));

        scene.animator.takeStepState(server.state());
        scene.play(20, 0.1);
        scene.assertWalks();
        scene.stand(60);
        assertEquals("misc.idle", nameOfClip(scene.body));
    }

    /**
     * Each client picks the idles by itself, so the server does not know that the animal stands on
     * two legs to look around. The walk that the server begins then is on four: the animal comes
     * down in the blend into it.
     */
    @Test
    void aWalkThatBeginsWhileItLooksAroundOnTwoLegsShowsOnFour() throws IOException {
        DinoAnimatorTest scene = walker("parasaurolophus");
        scene.stand(1);
        for (int tick = 0; !nameOfClip(scene.body).equals("stood_idle"); tick++) {
            assertTrue(tick < 50_000, "it never looks around");
            scene.stand(1);
        }
        scene.stand(20);
        assertEquals("stood_idle", nameOfClip(scene.body));
        Map<String, BoneSnapshot> looks = scene.shown();

        scene.firstFrameOfATick(0.1);

        scene.assertWalks();
        assertSamePose(looks, scene.shown(), "the walk begins in the pose that shows");
        double blendTicks = 20 * scene.legs.getTimeline().stages()[0].endTime();
        assertEquals(DinoAnimator.WALK_START_TICKS, blendTicks, DELTA);
        scene.play(40, 0.1);
        scene.assertWalks();
    }

    /** The lead tunes a shift in the species file and reloads while the animal runs. */
    @Test
    void aReloadOfTheSpeciesFilesGivesARunItsNewShift() throws IOException {
        DinoAnimatorTest scene = walker("parasaurolophus");
        scene.animal.putOnClient(null);
        scene.animator.takeStepState(1 << 17 | 1);
        double blocks = 0.5;
        scene.play(40, blocks);
        AnimationTimeline run = scene.legs.getTimeline();
        assertEquals("move.gait_on_two_legs", nameOfClip(scene.legs));

        scene.animal.skins = withRunShift(scene.animal.skins, 0.25);
        scene.play(1, blocks);

        assertSame(run, scene.legs.getTimeline(), "the run starts again");
        GaitMix.Numbers numbers = new GaitNumbers().of(scene.animal, true);
        assertEquals(0.25, numbers.runShift(), "the control");
        BakedAnimations file = scene.files.get(scene.animal.model);
        MixedGait tuned =
                new MixedGait(
                        file.getAnimation("move.walk_upright"),
                        file.getAnimation("run"),
                        numbers,
                        new GaitMix.Phase());
        double point = scene.step().pointAt(0.5F);
        double share = scene.step().shareAt(0.5F);
        assertTrue(share > 0.5, "it does not run: " + share);
        assertTrue(scene.assertLegs(new ExpectedLegs(numbers, tuned), point, share, "tuned"));
    }

    private static SkinSet withRunShift(SkinSet set, double runShift) {
        SkinNumbers skin = set.numbers();
        SpeciesGait gait = skin.gait().orElseThrow();
        SpeciesGait tuned =
                new SpeciesGait(
                        gait.feetSettleSeconds(),
                        gait.walkClipSpeed(),
                        gait.runClipSpeed(),
                        gait.walkCycleBlocks(),
                        gait.runCycleBlocks(),
                        runShift,
                        gait.legShifts(),
                        gait.stalkCycleBlocks(),
                        gait.uprightWalk());
        SkinNumbers numbers =
                new SkinNumbers(
                        skin.adultHeightBlocks(),
                        skin.walkSpeed(),
                        skin.runSpeed(),
                        skin.ambleSpeed(),
                        skin.turnRateDegrees(),
                        skin.hatchlingTurnRateDegrees(),
                        Optional.of(tuned),
                        skin.gaitByModel());
        return new SkinSet(
                set.id(),
                set.textureSet(),
                set.biomeGroups(),
                set.model(),
                numbers,
                set.maleColourStrength());
    }

    /** The gait numbers of a model in the low pose, and its stalk clip for them. */
    private static ExpectedLegs stalkOf(DinoAnimatorTest scene) {
        scene.animal.isLow = true;
        GaitMix.Numbers numbers = new GaitNumbers().of(scene.animal);
        scene.animal.isLow = false;
        Animation stalk = scene.files.get(scene.animal.model).getAnimation("stalk");
        return new ExpectedLegs(
                numbers, MixedGait.of("stalk", stalk, numbers, new GaitMix.Phase()));
    }

    /**
     * A standing animal gets low: it shows the first frame of the stalk clip, and its walk begins
     * there. The step has the way per cycle of that clip. When the animal stops, it stays in its
     * step, and the body plays no idle. When it stands up on its way, the mix goes on.
     */
    @ParameterizedTest
    @CsvSource({"tyrannosaurus_rex, 5.95", "tyrannosaurus_rex_male, 5.85"})
    void theLowPoseShowsTheStalkClip(String model, double cycle) throws IOException {
        DinoAnimatorTest scene = walker(model);
        ExpectedLegs expected = stalkOf(scene);
        scene.play(20, 0.1);
        scene.stand(80);
        scene.animal.isLow = true;
        scene.stand(15);
        assertEquals("move.stalk", nameOfClip(scene.legs));
        assertTrue(scene.body.getCurrentRawAnimation() == null, "an idle plays");
        scene.assertShows(expected.at(0, 0), "a stand");

        double blocks = 0.1;
        scene.play(50, blocks);
        // The last frame of a tick is drawn in its middle.
        scene.assertShows(expected.at(49.5 * blocks / cycle, 0), "a walk");
        scene.stand(40);
        scene.assertShows(expected.at(50 * blocks / cycle, 0), "a stop");
        assertEquals("move.stalk", nameOfClip(scene.legs));

        scene.play(5, blocks);
        scene.animal.isLow = false;
        scene.play(5, blocks);
        scene.assertWalks();
        scene.stand(20);
        assertEquals("misc.idle", nameOfClip(scene.body));
    }

    /** A rest, getting up and a meal show as in an upright animal: the low hips push them down. */
    @ParameterizedTest
    @ValueSource(strings = {"tyrannosaurus_rex", "tyrannosaurus_rex_male"})
    void aClipThatMovesTheLegsTakesThemFromTheLowPose(String model) throws IOException {
        for (EntityDataAccessor<Boolean> state :
                List.of(
                        Dinosaur.IS_RESTING_STATE,
                        Dinosaur.IS_RISING_STATE,
                        Dinosaur.IS_EATING_STATE)) {
            DinoAnimatorTest upright = walker(model);
            DinoAnimatorTest low = walker(model);
            low.animal.isLow = true;
            for (DinoAnimatorTest scene : List.of(upright, low)) {
                scene.stand(30);
                scene.animal.setState(state, true);
                scene.stand(30);
            }
            String clip = nameOfClip(upright.body);
            assertEquals(clip, nameOfClip(low.body));
            assertSamePose(upright.shown(), low.shown(), clip);

            low.animal.setState(state, false);
            low.stand(20);
            assertEquals("move.stalk", nameOfClip(low.legs), "after " + clip);
        }
    }

    private void assertShows(Map<String, BoneSnapshot> expected, String what) {
        assertSamePose(expected, shown(), EXACT_DEGREES, EXACT_PIXELS, what);
    }

    /** What the legs of an animal shall show, worked out beside it. */
    private static final class ExpectedLegs {
        private final GaitMix.Phase step = new GaitMix.Phase();
        private final GaitMix.Numbers numbers;
        private final MixedGait gait;

        ExpectedLegs(String model) throws IOException {
            this.numbers = new GaitNumbers().of(walker(model).animal);
            BakedAnimations file = MissingClipPoseTest.load(model);
            Animation walk = file.getAnimation("move.walk");
            int run = DinoAnimationAvailability.inFile(file, AnimationChoice.RUN)[0];
            boolean isOnFourLegs = Double.isInfinite(this.numbers.runClipSpeed());
            Animation runs = isOnFourLegs ? null : file.getAnimation(AnimationChoice.RUN.name(run));
            this.gait = new MixedGait(walk, runs, this.numbers, this.step);
        }

        ExpectedLegs(GaitMix.Numbers numbers, MixedGait gait) {
            this.numbers = numbers;
            this.gait = gait;
        }

        /** The speed at which the run clip has a share, in blocks per second. */
        double speedAtShare(double share) {
            double from = this.numbers.walkClipSpeed();
            double to = this.numbers.runClipSpeed();
            for (int half = 0; half < 50; half++) {
                double middle = (from + to) / 2;
                boolean isBelow =
                        MassRules.runClipShare(
                                        middle,
                                        this.numbers.walkClipSpeed(),
                                        this.numbers.runClipSpeed())
                                < share;
                from = isBelow ? middle : from;
                to = isBelow ? to : middle;
            }
            return from;
        }

        Map<String, BoneSnapshot> at(double point, double share) {
            Map<String, BoneSnapshot> bones = new HashMap<>();
            this.gait.poseAt(
                    point,
                    share,
                    (name, transform, x, y, z) -> {
                        BoneSnapshot bone = bones.computeIfAbsent(name, Scene::snapshot);
                        switch (transform) {
                            case ROTATION -> bone.setRotation(x, y, z);
                            case TRANSLATION -> bone.setTranslation(x, y, z);
                            case SCALE -> bone.setScale(x, y, z);
                        }
                    });
            return bones;
        }
    }

    /**
     * The largest error of a bone that shows one pose, in degrees and in pixels. One step of a
     * float next to 1, the cosine of no turn, is 0.056 degrees.
     */
    private static final double EXACT_DEGREES = 0.15;

    private static final double EXACT_PIXELS = 0.01;

    /**
     * Checks that the legs show a step of the mix alone, when no blend plays.
     *
     * @return whether no blend plays
     */
    private boolean assertLegs(ExpectedLegs expected, double point, double share, String what) {
        if (this.legs.isTransitioning()) {
            return false;
        }
        Map<String, BoneSnapshot> pose = expected.at(point, share);
        assertSamePose(pose, legBones(), EXACT_DEGREES, EXACT_PIXELS, what);
        return true;
    }

    /** The bones as the legs alone wrote them in the last frame. */
    private Map<String, BoneSnapshot> legBones() {
        Map<String, BoneSnapshot> bones = new HashMap<>();
        Scene.apply(this.legsState, bones);
        return bones;
    }

    /** The farthest that a bone turns between two poses, in degrees. */
    private static double farthestTurn(
            Map<String, BoneSnapshot> one, Map<String, BoneSnapshot> other) {
        return bonesOf(one, other).stream()
                .mapToDouble(name -> Scene.degreesBetween(bone(one, name), bone(other, name)))
                .max()
                .orElse(0);
    }

    /** The step that the animator keeps. */
    private GaitMix.Phase step() {
        try {
            Field phase = DinoAnimator.class.getDeclaredField("phase");
            phase.setAccessible(true);
            return (GaitMix.Phase) phase.get(this.animator);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** A Tyrannosaurus that walks, awake, before the player looks away. */
    private void walkInView() throws IOException {
        walkInView(FEMALE);
    }

    private void walkInView(Identifier model) throws IOException {
        load(FEMALE);
        load(MALE);
        load(model);
        this.animal.model = model;
        this.animal.setState(Dinosaur.IS_RESTING_STATE, false);
        play(40);
    }

    /** The state begins as the player looks away, and he looks back 15 ticks later. */
    private void assertInTheMiddleAfterFifteenTicks(String clip) {
        assertInTheMiddleAfterFifteenTicks(FEMALE, clip);
    }

    private void assertInTheMiddleAfterFifteenTicks(Identifier model, String clip) {
        tickOutOfView(15);
        drawFrameAfterAGap();
        assertPlays(this.body, model, clip);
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
        for (int tick = 0; tick < ticks; tick++) {
            tick(0);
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
            tick(blocksPerTick);
            for (int i = 0; i < FRAMES_PER_TICK; i++) {
                drawFrame();
            }
        }
    }

    /** One tick in which the body goes ahead, or back for a way below 0: it looks to higher z. */
    private void tick(double blocks) {
        this.animal.standAt(0, 64, this.animal.getZ() + blocks);
        this.animator.clientTick();
        this.animal.tickCount++;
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

    /** Checks that the legs show the mix of the model that the animal draws, and returns it. */
    private Animation assertWalks() {
        Animation shown = clipOf(this.legs);
        assertEquals("move.gait", shown.name());
        assertSame(this.animal.madeClip("move.gait"), shown);
        return shown;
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
            Animation made = animatable.madeClip(name);
            if (made != null) {
                return made;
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

    private static final RawAnimation GAIT = RawAnimation.begin().thenLoop(MixedGait.CLIP);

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
        final GaitMix.Numbers numbers;

        Species(String name) {
            numbers = GaitNumbers.of(GaitNumbersTest.gaitsByModel().get(name), 1, null);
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
                choice == AnimationChoice.STARTLED ? OneShotAction.STARTLED : OneShotAction.NONE;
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
        if (choice == AnimationChoice.STARTLED) {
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

    /**
     * The slowest pace has about half of the run clip in it. Below it the blend is shorter, and an
     * attack that moves the feet turns one by up to 43 degrees, as out of a walk.
     */
    @ParameterizedTest
    @ValueSource(ints = {20, 60, 144})
    void noBoneTurnsMoreThan25DegreesInAFrameWhenAnAttackStartsOutOfARun(int fps) {
        for (Species species : List.of(Species.VELOCIRAPTOR, Species.TYRANNOSAURUS)) {
            for (Order order : Order.values()) {
                for (Clock clock : Clock.values()) {
                    for (int variant : List.of(0, 1)) {
                        for (double pace : new double[] {0.7, 0.85, 1, 1.25}) {
                            checkRunAttack(new Scene(species, fps, order, clock), variant, pace);
                        }
                    }
                }
            }
        }
    }

    /**
     * @param pace the speed of the animal as a share of the one that its run clip is made for
     */
    private static void checkRunAttack(Scene scene, int variant, double pace) {
        scene.startRun(pace);
        Map<String, Quaternionf> previous = scene.rotations();
        assertFalse(previous.isEmpty());

        // attack1 leaves the feet running. At 20 fps the uninterrupted run alone can turn
        // a foot 51 degrees. At those speeds check every run-only bone against a second run.
        Scene run = null;
        if (variant == 0 && scene.fps == 20) {
            run = new Scene(scene.species, scene.fps, scene.order, scene.clock);
            run.startRun(pace);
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
            String pose = scene + " " + scene.starts + " at " + pace;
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
                        "movement", DinoAnimator.MOVEMENT_TRANSITION_TICKS, this::move, true);
        private final RestartableAnimationController<Scene> main =
                new RestartableAnimationController<>(
                        "dino_controller", DinoAnimator.MAIN_TRANSITION_TICKS, this::act);

        private final GaitMix.Phase phase = new GaitMix.Phase();
        private final MixedGait gait;

        /** In blocks per second. */
        private double speed;

        private boolean attacking;
        private boolean drinking;
        private boolean eating;
        private OneShotAction shot = OneShotAction.NONE;
        private int variant;
        private int frame;

        /** The frame that shows: its bones are read after the counter has gone on. */
        private int drawnFrame;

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
            RawAnimation runs = species.clip(AnimationChoice.RUN, 0);
            this.gait =
                    new MixedGait(
                            species.clips.getAnimation("move.walk"),
                            species.clips.getAnimation(
                                    runs.getAnimationStages().getFirst().animationName()),
                            species.numbers,
                            phase);
            main.setSoundKeyframeHandler(event -> {});
        }

        private RawAnimation pick(AnimationChoice choice) {
            picks.add(choice);
            return species.clip(choice, variant);
        }

        private void startRun(double pace) {
            speed = pace * species.numbers.runClipSpeed();
            play(fps);
        }

        private void tick() {
            observeActions();
        }

        private @Nullable DinoAnimator.Action observeActions() {
            return actions.observe(attacking, shot, drinking, eating);
        }

        private PlayState act(AnimationTest<Scene> state) {
            DinoAnimator.Action action = observeActions();
            return action == null
                    ? DinoAnimator.stopController(state)
                    : action.play(state, movement, speed > 0, 0);
        }

        private PlayState move(AnimationTest<Scene> state) {
            return speed == 0
                    ? DinoAnimator.blendToRest(state)
                    : DinoAnimator.playGait(state, GAIT, main);
        }

        private void play(int frames) {
            for (int i = 0; i < frames; i++) {
                frame();
            }
        }

        private void frame() {
            boolean tickDue = frame == 0 || frame * 20 / fps != (frame - 1) * 20 / fps;
            if (tickDue) {
                // The partial tick begins again on this frame, in both orders of the actions.
                phase.tick(speed / 20, speed, species.numbers);
            }
            if (tickDue && order == Order.TICK_FIRST) {
                tick();
            }
            render();
            if (tickDue && order == Order.FRAME_FIRST) {
                tick();
            }
        }

        private void render() {
            drawnFrame = frame;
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
            return age(drawnFrame);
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
            Animation clip =
                    name.equals(MixedGait.CLIP) ? gait.clip() : species.clips.getAnimation(name);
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
