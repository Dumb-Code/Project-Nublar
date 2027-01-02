package net.dumbcode.projectnublar.entity.dinosaur.animation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.LoopType;
import com.geckolib.cache.animation.Animation;
import com.geckolib.cache.animation.BakedAnimations;
import com.geckolib.cache.animation.BoneAnimation;
import com.geckolib.cache.animation.KeyframeStack;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.animation.Act;
import net.dumbcode.projectnublar.api.animation.IdleHabits;
import net.dumbcode.projectnublar.entity.dinosaur.GaitMix;
import net.dumbcode.projectnublar.entity.dinosaur.animation.ModelClips.Files;
import net.dumbcode.projectnublar.util.DinoAnimationAvailability;
import net.dumbcode.projectnublar.util.DinoAnimationLengths;
import net.minecraft.resources.Identifier;
import net.minecraft.util.InclusiveRange;
import net.minecraft.util.RandomSource;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.Test;

/**
 * The clips of an animal are those of the model that it draws. The animal is a Velociraptor, and
 * its skin set gives it the model of the male Tyrannosaurus, because the two files have other clips
 * and other lengths. The numbers come from the two animation files.
 */
class ModelClipsTest {
    private static final Identifier RAPTOR = Constants.modLoc("velociraptor");
    private static final Identifier BIG_MODEL = Constants.modLoc("tyrannosaurus_rex_male");
    private static final Identifier SORNA_RAPTOR = Constants.modLoc("velociraptor_sorna");
    private static final Identifier DILOPHOSAURUS = Constants.modLoc("dilophosaurus");
    private static final Identifier SORNA_BRACHIOSAURUS = Constants.modLoc("brachiosaurus_sorna");
    private static final RawAnimation MAIN_IDLE = idleNamed("misc.idle");

    /** The models of the mod, each with an animation file of its own. */
    private static final List<String> MODELS =
            List.of(
                    "brachiosaurus",
                    "brachiosaurus_sorna",
                    "dilophosaurus",
                    "gallimimus",
                    "parasaurolophus",
                    "triceratops",
                    "tyrannosaurus_rex",
                    "tyrannosaurus_rex_male",
                    "velociraptor",
                    "velociraptor_sorna");

    /**
     * The idles of each file that the client can pick, as {@link AnimationChoice#IDLE} names them.
     */
    private static final Map<Identifier, Set<String>> IDLES =
            Map.of(
                    RAPTOR,
                    Set.of(
                            "misc.idle",
                            "sniffair",
                            "sniffground",
                            "lookleft",
                            "lookright",
                            "lookaround",
                            "shakehead",
                            "headshake",
                            "shakebody",
                            "scratch",
                            "sneeze",
                            "yawn",
                            "sniffair_2",
                            "idle2",
                            "head_tilt",
                            "peek_left",
                            "peek_right",
                            "claw_tap"),
                    SORNA_RAPTOR,
                    Set.of(
                            "sniffair",
                            "sniffground",
                            "lookleft",
                            "lookright",
                            "lookaround",
                            "shakehead",
                            "headshake",
                            "shakebody",
                            "scratch",
                            "sneeze"),
                    BIG_MODEL,
                    Set.of(
                            "misc.idle",
                            "sniffair",
                            "sniffground",
                            "lookleft",
                            "lookright",
                            "shakehead",
                            "shakebody",
                            "scratch",
                            "scratch_2",
                            "sneeze",
                            "yawn",
                            "snort"));

    private static final double DELTA = 1.0E-6;

    /** The run clips that are not named {@code run}. */
    private static final Map<String, String> RUNS = Map.of("triceratops", "Sprint ");

    private static final GaitMix.Numbers NUMBERS =
            new GaitMix.Numbers(1, 3, 2, 4, 40, 27, 0.1, new double[] {0.1, 0.2}, 0, 0, 0);

    /** The blend between two idles. */
    private static final int BLEND_TICKS = 5;

    private static final int LEAST_CALM = 100;

    /** More ticks than each calm time and each act last. */
    private static final long STEP_TICKS = 400;

    private static final IdleHabits HABITS =
            new IdleHabits(new InclusiveRange<>(LEAST_CALM, 200), Map.of());

    private static final BakedAnimations TWO_IDLES =
            new BakedAnimations(
                    Map.of(
                            "misc.idle", clipOf("misc.idle", 10),
                            "sniffair", clipOf("sniffair", 10)));

    private final RandomSource random = RandomSource.create(11);

    /**
     * Each model has a walk and a run, and every animal has a mix of its own. The Parasaurolophus
     * runs on two legs (D1238): on four its walk shows alone, and on two its walk on two with the
     * run.
     */
    @Test
    void theMixIsMadeOnceOfTheWalkAndTheRunOfTheFile() throws IOException {
        for (String name : MODELS) {
            BakedAnimations file = MissingClipPoseTest.load(name);
            Animation walk = file.getAnimation("move.walk");
            Animation run = file.getAnimation(RUNS.getOrDefault(name, "run"));
            Animation onTwoLegs = file.getAnimation("move.walk_upright");
            ModelClips clips = ModelClips.of(null, Constants.modLoc(name), new Loaded(file));
            GaitMix.Phase phase = new GaitMix.Phase();

            MixedGait gait = clips.gait(NUMBERS, phase);

            assertNotNull(gait, name);
            assertSame(gait, clips.gait(NUMBERS, phase), name + " gets a new one in each frame");
            assertEquals(onTwoLegs != null, clips.hasTwoGaits(), name);
            if (onTwoLegs == null) {
                assertMix(new MixedGait(walk, run, NUMBERS, phase), gait, name);
                assertNull(clips.gaitOnTwoLegs(NUMBERS, phase), name);
            } else {
                assertMix(new MixedGait(walk, null, NUMBERS, phase), gait, name);
                MixedGait upright = clips.gaitOnTwoLegs(NUMBERS, phase);
                assertSame(upright, clips.gaitOnTwoLegs(NUMBERS, phase), name);
                assertMix(new MixedGait(onTwoLegs, run, NUMBERS, phase), upright, name);
            }
        }
    }

    /** A reload of the species files can give the same animal other shifts. */
    @Test
    void theMixGoesOnWithNewShifts() throws IOException {
        GaitMix.Numbers tuned =
                new GaitMix.Numbers(1, 3, 2, 4, 40, 27, 0.4, new double[] {0.3, 0.1}, 0, 0, 0);
        GaitMix.Phase phase = new GaitMix.Phase();
        BakedAnimations raptorFile = MissingClipPoseTest.load("velociraptor");
        ModelClips raptor = ModelClips.of(null, RAPTOR, new Loaded(raptorFile));
        MixedGait gait = raptor.gait(NUMBERS, phase);
        Animation clip = gait.clip();
        poseOf(gait, 0.5);

        assertSame(gait, raptor.gait(tuned, phase));

        assertSame(clip, gait.clip(), "the clip that plays");
        Animation walk = raptorFile.getAnimation("move.walk");
        assertMix(new MixedGait(walk, raptorFile.getAnimation("run"), tuned, phase), gait, "one");

        BakedAnimations file = MissingClipPoseTest.load("parasaurolophus");
        ModelClips clips =
                ModelClips.of(null, Constants.modLoc("parasaurolophus"), new Loaded(file));
        MixedGait upright = clips.gaitOnTwoLegs(NUMBERS, phase);
        poseOf(upright, 0.5);
        assertSame(upright, clips.gaitOnTwoLegs(tuned, phase));
        Animation onTwoLegs = file.getAnimation("move.walk_upright");
        assertMix(new MixedGait(onTwoLegs, file.getAnimation("run"), tuned, phase), upright, "two");
    }

    private static void assertMix(MixedGait expected, MixedGait gait, String name) {
        for (double share : new double[] {0, 0.5, 1}) {
            assertEquals(poseOf(expected, share), poseOf(gait, share), name);
        }
    }

    /** All values of a mix at one point of the step. */
    private static List<Float> poseOf(MixedGait gait, double share) {
        List<Float> values = new ArrayList<>();
        gait.poseAt(0.3, share, (_, _, x, y, z) -> values.addAll(List.of(x, y, z)));
        return values;
    }

    @Test
    void aFileWithNoWalkGivesNoMix() {
        Files file = new Loaded(fileWith("run", 1));

        assertNull(ModelClips.of(null, RAPTOR, file).gait(NUMBERS, new GaitMix.Phase()));
        assertNull(
                ModelClips.of(null, RAPTOR, ModelClipsTest::available)
                        .gait(NUMBERS, new GaitMix.Phase()),
                "no file is loaded");
    }

    @Test
    void aChangeOfModelDropsThePicks() {
        ModelClips own = clipsOf(null, RAPTOR);
        own.startAttack(this.random);
        own.startEating(0);
        own.startDrinking(0);
        RawAnimation idle = own.idle(0, BLEND_TICKS, HABITS, this.random);
        assertTrue(own.play(idle));
        assertFalse(own.play(idle), "the idle starts again in each frame");

        assertSame(own, clipsOf(own, RAPTOR), "the same model lost its picks");
        ModelClips big = clipsOf(own, BIG_MODEL);

        assertNotSame(own, big);
        assertTrue(big.play(idle), "a clip of both files goes on in the middle");
    }

    /**
     * An artist makes the walk slower and reloads the resources. The model has the same name, but
     * its legs show the new file, and a pick from the old one is gone.
     */
    @Test
    void aReloadedFileOfTheSameModelDropsThePicksAndGivesItsOwnMix() {
        BakedAnimations file = fileWith("move.walk", 1.35);
        ModelClips before = ModelClips.of(null, RAPTOR, new Loaded(file));
        GaitMix.Phase phase = new GaitMix.Phase();
        assertEquals(1.35, before.gait(NUMBERS, phase).clip().length(), DELTA);
        assertTrue(before.play(before.mainIdle()));
        assertSame(before, ModelClips.of(before, RAPTOR, new Loaded(file)), "each frame");

        BakedAnimations slower = fileWith("move.walk", 2.7);
        ModelClips after = ModelClips.of(before, RAPTOR, new Loaded(slower));

        assertNotSame(before, after);
        assertEquals(2.7, after.gait(NUMBERS, phase).clip().length(), DELTA);
        assertTrue(after.play(after.mainIdle()), "the idle goes on in the middle");
    }

    private static BakedAnimations fileWith(String clip, double seconds) {
        return new BakedAnimations(Map.of(clip, clipOf(clip, seconds)));
    }

    private static Animation clipOf(String name, double seconds) {
        BoneAnimation bone =
                new BoneAnimation(
                        "hips", KeyframeStack.EMPTY, KeyframeStack.EMPTY, KeyframeStack.EMPTY);
        return Animation.create(
                name,
                // GeckoLib reads the lengths of a file as floats.
                (float) seconds,
                LoopType.LOOP,
                new BoneAnimation[] {bone},
                Animation.KeyframeMarkers.EMPTY);
    }

    /**
     * An act of 10 seconds that cuts the blend out of a drink begins 10 ticks later. Only its first
     * frame knows that blend.
     */
    @Test
    void anActPlaysItsWholeCycleAfterItsBlend() {
        ModelClips clips = ModelClips.of(null, RAPTOR, new Loaded(TWO_IDLES));
        long now = 0;
        RawAnimation act = clips.idle(now, 10, HABITS, this.random);
        while (act == MAIN_IDLE) {
            clips.play(act);
            act = clips.idle(++now, 10, HABITS, this.random);
        }
        clips.play(act);
        assertSame(idleNamed("sniffair"), act);

        for (long tick = now + 1; tick < now + 210; tick++) {
            assertSame(act, clips.idle(tick, BLEND_TICKS, HABITS, this.random), "tick " + tick);
        }
        assertSame(MAIN_IDLE, clips.idle(now + 210, BLEND_TICKS, HABITS, this.random));
    }

    /** The blend into the sniff at the ground is that of a drink, and so is the one out of it. */
    @Test
    void theEntryOfAnIdleIsThatOfTheClipThatPlays() {
        ModelClips clips = clipsOfFile(RAPTOR);
        Set<Integer> entries = new HashSet<>();
        for (long now = 0; now < 20_000; now++) {
            RawAnimation idle = clips.idle(now, BLEND_TICKS, HABITS, this.random);
            clips.play(idle);
            int expected = idle == idleNamed("sniffground") ? 10 : 5;
            assertEquals(expected, clips.idleEntryTicks(), "tick " + now);
            entries.add(expected);
        }
        assertEquals(Set.of(5, 10), entries, "the control: it never sniffs at the ground");
        clips.mainIdle();
        assertEquals(5, clips.idleEntryTicks());
    }

    /** One loaded file, for every model. */
    private record Loaded(BakedAnimations file) implements ModelClips.Files {
        @Override
        public int[] available(Identifier model, AnimationChoice choice) {
            return DinoAnimationAvailability.inFile(this.file, choice);
        }

        @Override
        public BakedAnimations loaded(Identifier model) {
            return this.file;
        }
    }

    /**
     * Only the Velociraptor looks around, and only the Tyrannosaurus has a second scratch. After
     * the change the animal never plays the first, and it comes to the second.
     */
    @Test
    void aChangeToAModelThatLacksThePresentIdlePicksAnIdleOfTheNewFile() {
        RawAnimation lookAround = idleNamed("lookaround");
        Set<RawAnimation> idlesOfTheNewFile =
                IDLES.get(BIG_MODEL).stream()
                        .map(ModelClipsTest::idleNamed)
                        .collect(Collectors.toSet());
        ModelClips own = clipsOf(null, RAPTOR);
        long now = 0;
        RawAnimation present = own.idle(now, BLEND_TICKS, HABITS, this.random);
        while (present != lookAround) {
            assertTrue(now < 1_000_000, "the Velociraptor never looks around");
            own.play(present);
            now += STEP_TICKS;
            present = own.idle(now, BLEND_TICKS, HABITS, this.random);
        }
        own.play(present);

        ModelClips big = clipsOf(own, BIG_MODEL);

        assertSame(MAIN_IDLE, big.idle(now, BLEND_TICKS, HABITS, this.random), "it acts at once");
        Set<RawAnimation> played = new HashSet<>();
        for (int step = 0; step < 1_000; step++) {
            RawAnimation idle = big.idle(now, BLEND_TICKS, HABITS, this.random);
            assertTrue(idlesOfTheNewFile.contains(idle), "an idle that the new file lacks");
            played.add(idle);
            big.play(idle);
            now += STEP_TICKS;
        }
        assertEquals(idlesOfTheNewFile, played);
    }

    /** The Tyrannosaurus has two clips to eat, and the Brachiosaurus two to drink. */
    @Test
    void theSyncedVariantPlays() {
        ModelClips rex = clipsOfFile(BIG_MODEL);
        ModelClips brachiosaurus = clipsOfFile(SORNA_BRACHIOSAURUS);

        rex.startEating(1);
        assertSame(clipNamed(AnimationChoice.EAT, "eat2"), rex.eat());
        rex.startEating(0);
        assertSame(clipNamed(AnimationChoice.EAT, "eat1"), rex.eat());
        brachiosaurus.startDrinking(2);
        assertSame(clipNamed(AnimationChoice.DRINK, "Drinking2"), brachiosaurus.drink());
        brachiosaurus.startDrinking(0);
        assertSame(clipNamed(AnimationChoice.DRINK, "drink"), brachiosaurus.drink());
    }

    /** The server picked none, or one that the file of a resource pack lacks. */
    @Test
    void anUnknownVariantFallsBackToTheFirst() {
        ModelClips rex = clipsOfFile(BIG_MODEL);
        ModelClips raptor = clipsOfFile(RAPTOR);
        ModelClips gallimimus = clipsOfFile(Constants.modLoc("gallimimus"));

        for (int variant : new int[] {-1, 2, 100}) {
            rex.startEating(1);
            rex.startEating(variant);
            assertSame(clipNamed(AnimationChoice.EAT, "eat1"), rex.eat(), "variant " + variant);
            rex.startDrinking(variant);
            assertSame(clipNamed(AnimationChoice.DRINK, "drink"), rex.drink(), "" + variant);
        }
        raptor.startEating(1);
        assertSame(clipNamed(AnimationChoice.EAT, "eat1"), raptor.eat(), "it has no eat2");
        gallimimus.startEating(1);
        assertNull(gallimimus.eat(), "a clip that the file lacks");
    }

    private static RawAnimation clipNamed(AnimationChoice choice, String name) {
        int candidate =
                IntStream.range(0, choice.size())
                        .filter(index -> choice.name(index).equals(name))
                        .findFirst()
                        .orElseThrow();
        return DinoAnimationAvailability.raw(choice, candidate);
    }

    /** An attack in the frame of the change goes on with a clip of the new file. */
    @Test
    void aNewModelPicksAnAttackOfItsOwnFile() {
        ModelClips none = ModelClips.of(null, RAPTOR, (_, _) -> new int[0]);
        none.startAttack(this.random);
        assertNull(none.attack(this.random), "a clip that the file lacks");
        assertSame(ModelClips.STAND_STILL, none.idle(0, BLEND_TICKS, HABITS, this.random));
        assertSame(ModelClips.STAND_STILL, none.mainIdle());
        assertNull(none.lieDown(), "a clip that the file lacks");
        assertNull(none.rest(true), "a clip that the file lacks");
        assertNull(none.rest(false), "a clip that the file lacks");

        ModelClips withOne = ModelClips.of(none, BIG_MODEL, (_, _) -> new int[] {1});

        assertSame(
                DinoAnimationAvailability.raw(AnimationChoice.ATTACK, 1),
                withOne.attack(this.random));
    }

    /**
     * The Sorna raptor has the idles of the Nublar one but no {@code misc.idle}. It stands still
     * for each calm time, and between two of them it does one act.
     */
    @Test
    void aModelWithNoMainIdleStandsStillWhileItIsCalm() {
        ModelClips sorna = clipsOfFile(SORNA_RAPTOR);
        Set<RawAnimation> played = new HashSet<>();
        RawAnimation before = ModelClips.STAND_STILL;
        long changedAt = 0;
        for (long now = 0; now < 100_000; now++) {
            RawAnimation idle = sorna.idle(now, BLEND_TICKS, HABITS, this.random);
            assertEquals(now == 0 || idle != before, sorna.play(idle), "tick " + now);
            played.add(idle);
            if (idle != before) {
                assertTrue(
                        idle == ModelClips.STAND_STILL || before == ModelClips.STAND_STILL,
                        "two acts in a row at tick " + now);
                if (before == ModelClips.STAND_STILL) {
                    assertTrue(now - changedAt >= LEAST_CALM, "calm for " + (now - changedAt));
                }
                changedAt = now;
                before = idle;
            }
        }

        Set<RawAnimation> expected =
                IDLES.get(SORNA_RAPTOR).stream()
                        .map(ModelClipsTest::idleNamed)
                        .collect(Collectors.toSet());
        expected.add(ModelClips.STAND_STILL);
        assertEquals(expected, played);
    }

    /** Sniffing goes on while the raptor sniffs, but not when the herd pauses or it floats. */
    @Test
    void aModelWithNoMainIdleNeverLoopsAnotherIdleInItsPlace() {
        ModelClips sorna = clipsOfFile(SORNA_RAPTOR);
        long now = firstAct(sorna, 0);

        for (int tick = 0; tick < 2000; tick++) {
            now++;
            RawAnimation main = sorna.mainIdle();
            assertSame(ModelClips.STAND_STILL, main, "tick " + tick);
            assertEquals(tick == 0, sorna.play(main));
        }

        assertTrue(firstAct(sorna, now) - now >= LEAST_CALM, "it acts at once after the pause");
    }

    /**
     * A walk ends a calm time or an act. The one that comes after it is a whole one, and the animal
     * does not go on with its act.
     */
    @Test
    void aCalmTimeAfterAWalkIsAWholeOne() {
        for (Identifier model : List.of(RAPTOR, SORNA_RAPTOR)) {
            ModelClips clips = clipsOfFile(model);
            clips.play(clips.idle(0, BLEND_TICKS, HABITS, this.random));
            clips.stop();
            long calm = firstAct(clips, LEAST_CALM - 1) - (LEAST_CALM - 1);
            assertTrue(calm >= LEAST_CALM, model + " was calm for " + calm);

            clips.stop();
            long now = 10_000;
            long again = firstAct(clips, now) - now;
            assertTrue(again >= LEAST_CALM, model + " was calm for " + again);
        }
    }

    /** Plays from a tick on until an act begins, and returns that tick. */
    private long firstAct(ModelClips clips, long from) {
        RawAnimation calm = clips.idle(from, BLEND_TICKS, HABITS, this.random);
        assertTrue(calm == MAIN_IDLE || calm == ModelClips.STAND_STILL, "it acts at once");
        long now = from;
        RawAnimation idle = calm;
        while (idle == calm) {
            clips.play(idle);
            idle = clips.idle(++now, BLEND_TICKS, HABITS, this.random);
        }
        clips.play(idle);
        return now;
    }

    /**
     * The file has a clip for the rest with no bone. The animal stood up in it: the pose of the
     * lie-down stays now, also for a player who comes later.
     */
    @Test
    void aRestingTriceratopsHoldsItsLieDown() throws IOException {
        Files file = new Loaded(MissingClipPoseTest.load("triceratops"));
        ModelClips clips = ModelClips.of(null, Constants.modLoc("triceratops"), file);

        assertSame(ModelClips.LIE_DOWN, clips.lieDown());
        assertSame(ModelClips.LIE_DOWN, clips.rest(true));
        assertSame(ModelClips.LYING, clips.rest(false));
        assertTrue(clips.holds(AnimationChoice.REST));
        assertNull(clips.first(AnimationChoice.GET_UP), "its clip to get up is empty too");
        assertSame(ModelClips.STAND_STILL, clips.mainIdle());
    }

    /** After the lie-down the same clip goes on, without a new start. */
    @Test
    void aModelWithNoRestClipKeepsItsLieDownClipForTheRest() {
        for (Identifier model :
                List.of(
                        SORNA_RAPTOR,
                        SORNA_BRACHIOSAURUS,
                        Constants.modLoc("brachiosaurus"),
                        DILOPHOSAURUS)) {
            ModelClips clips = clipsOfFile(model);
            RawAnimation down = clips.lieDown();
            assertNotNull(down, model + " does not lie down");
            assertTrue(clips.play(down));

            RawAnimation rest = clips.rest(true);

            assertSame(down, rest, model + " plays another clip for the rest");
            assertFalse(clips.play(rest), model + " lies down a second time");
        }
    }

    /** One that lay when the client first saw it does not lie down before the player. */
    @Test
    void aRestWhoseBeginNobodySawShowsItsLastFrame() {
        ModelClips sorna = clipsOfFile(SORNA_RAPTOR);

        assertSame(ModelClips.LYING, sorna.rest(false));
        assertTrue(sorna.play(sorna.rest(false)));
        assertSame(ModelClips.LYING, sorna.rest(false));
        assertFalse(sorna.play(sorna.rest(false)), "it starts again in each frame");
    }

    /** One that stood or walked in its last frame lay down since: the clip goes on. */
    @Test
    void aRestThatBeganOutOfViewPlaysTheLieDown() {
        ModelClips stood = clipsOfFile(SORNA_BRACHIOSAURUS);
        stood.play(stood.idle(0, BLEND_TICKS, HABITS, this.random));
        ModelClips walked = clipsOfFile(SORNA_BRACHIOSAURUS);
        walked.stop();

        for (ModelClips sorna : List.of(stood, walked)) {
            assertSame(ModelClips.LIE_DOWN, sorna.rest(true));
            assertTrue(sorna.play(sorna.rest(true)));
            assertFalse(sorna.play(sorna.rest(true)), "it starts again in each frame");
        }
    }

    /** The flinch stands the animal up, so it lies down again, from the first frame of the clip. */
    @Test
    void anAnimalHitAtRestLiesDownAgain() {
        for (RawAnimation restBefore : List.of(ModelClips.LIE_DOWN, ModelClips.LYING)) {
            ModelClips sorna = clipsOfFile(SORNA_RAPTOR);
            sorna.play(restBefore);
            sorna.play(sorna.first(AnimationChoice.FLINCH));

            assertSame(ModelClips.LIE_DOWN, sorna.rest(true));
            assertTrue(sorna.play(sorna.rest(true)), "the clip does not start");
            assertSame(ModelClips.LIE_DOWN, sorna.rest(true));
            assertFalse(sorna.play(sorna.rest(true)), "it starts again in each frame");
        }
    }

    /** The files that have the clips play them, each with the loop that it had before. */
    @Test
    void aModelWithTheClipsPlaysItsOwn() {
        for (String name :
                List.of(
                        "gallimimus",
                        "tyrannosaurus_rex",
                        "tyrannosaurus_rex_male",
                        "velociraptor")) {
            ModelClips clips = clipsOfFile(Constants.modLoc(name));

            assertSame(MAIN_IDLE, clips.mainIdle(), name);
            assertSame(raw(AnimationChoice.SIT), clips.lieDown(), name);
            clips.play(clips.lieDown());
            assertSame(raw(AnimationChoice.REST), clips.rest(true), name);
            assertSame(raw(AnimationChoice.REST), clips.rest(false), name);
            for (int step = 0; step < 200; step++) {
                RawAnimation idle = clips.idle(step * STEP_TICKS, BLEND_TICKS, HABITS, this.random);
                assertNotSame(ModelClips.STAND_STILL, idle, name);
                clips.play(idle);
            }
        }
        assertSame(MAIN_IDLE, clipsOfFile(SORNA_BRACHIOSAURUS).mainIdle(), "its own");
    }

    /** The lists above are those of the files. */
    @Test
    void theIdlesOfThisTestAreThoseOfTheFiles() {
        IDLES.forEach((model, idles) -> {
            for (int index = 0; index < AnimationChoice.IDLE.size(); index++) {
                int ticks = DinoAnimationLengths.lengthTicks(model, AnimationChoice.IDLE, index);
                String name = AnimationChoice.IDLE.name(index);
                // The client never picks a call to its own kind.
                if (Act.GREET.clips().contains(name)) {
                    assertFalse(idles.contains(name), model + " " + name);
                    continue;
                }
                assertEquals(
                        idles.contains(name),
                        ticks != AnimationChoice.LENGTH_NOT_DEFINED,
                        model + " " + name);
            }
        });
    }

    /** The clips of a model, with those that its file in the mod has. */
    private static ModelClips clipsOfFile(Identifier model) {
        return ModelClips.of(null, model, ModelClipsTest::availableInFile);
    }

    private static int[] availableInFile(Identifier model, AnimationChoice choice) {
        return IntStream.range(0, choice.size())
                .filter(index ->
                        DinoAnimationLengths.lengthTicks(model, choice, index)
                                != AnimationChoice.LENGTH_NOT_DEFINED)
                .toArray();
    }

    private static RawAnimation raw(AnimationChoice choice) {
        return DinoAnimationAvailability.raw(choice, 0);
    }

    private static ModelClips clipsOf(@Nullable ModelClips before, Identifier model) {
        return ModelClips.of(before, model, ModelClipsTest::available);
    }

    /** The idles as the lists above give them; of every other choice the first name. */
    private static int[] available(Identifier model, AnimationChoice choice) {
        return choice == AnimationChoice.IDLE
                ? choice.availableIndices(IDLES.get(model)::contains)
                : new int[] {0};
    }

    private static RawAnimation idleNamed(String name) {
        List<Integer> places =
                IntStream.range(0, AnimationChoice.IDLE.size())
                        .filter(index -> AnimationChoice.IDLE.name(index).equals(name))
                        .boxed()
                        .toList();
        return DinoAnimationAvailability.raw(AnimationChoice.IDLE, places.getFirst());
    }
}
