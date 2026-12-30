package net.dumbcode.projectnublar.entity.dinosaur.animation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.geckolib.animation.RawAnimation;
import com.geckolib.cache.animation.Animation;
import com.geckolib.cache.animation.BakedAnimations;
import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.animation.IdleHabits;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.util.DinoAnimationAvailability;
import net.minecraft.resources.Identifier;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.InclusiveRange;
import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * A standing animal is calm, does one act from its start to its end, and is calm again. The first
 * tests give the lengths of the clips as numbers. The others play the clips of each model of the
 * mod with the calm time and the weights of its species file.
 */
class IdleRhythmTest {
    private static final int CALM = AnimationChoice.MAIN_IDLE;
    private static final int BLEND_TICKS = 5;

    private static final int LOOK_LEFT = idle("lookleft");
    private static final int LOOK_RIGHT = idle("lookright");
    private static final int SCRATCH = idle("scratch");
    private static final int GROUND_SNIFF = idle("sniffground");

    /** The clips of the Velociraptor, in ticks: a scratch of 1.75 seconds and so on. */
    private static final Map<Integer, Integer> RAPTOR_TICKS =
            Map.of(LOOK_LEFT, 40, LOOK_RIGHT, 87, SCRATCH, 35, GROUND_SNIFF, 110);

    /** Two minutes, in which a visitor sees at least three acts. */
    private static final int TWO_MINUTES = 2_400;

    private static final int LEAST_CALM = 120;
    private static final int MOST_CALM = 240;

    /**
     * The species of each model of the mod, but the Parasaurolophus: it goes up on two legs for an
     * act and down after it, so an act follows on an act ({@link ParasaurolophusClipsTest}).
     */
    private static final Map<String, String> MODELS =
            Map.of(
                    "tyrannosaurus_rex", "tyrannosaurus_rex",
                    "tyrannosaurus_rex_male", "tyrannosaurus_rex",
                    "velociraptor", "velociraptor",
                    "velociraptor_sorna", "velociraptor",
                    "dilophosaurus", "dilophosaurus",
                    "triceratops", "triceratops",
                    "brachiosaurus", "brachiosaurus",
                    "brachiosaurus_sorna", "brachiosaurus",
                    "gallimimus", "gallimimus");

    private static final Map<String, BakedAnimations> FILES = new HashMap<>();

    private final RandomSource random = RandomSource.create(7);
    private final IdleRhythm rhythm = new IdleRhythm();

    @BeforeAll
    static void startTheRegistries() {
        TestBootstrap.ensure();
    }

    /** An animal that walked off in the middle of an act does not go on with it. */
    @Test
    void calmComesFirstAfterAStop() {
        for (int stop = 0; stop < 200; stop++) {
            long now = 10_000L * stop;
            long act = nextChange(now);
            assertNotEquals(CALM, this.rhythm.current(), "the control: it acts");

            this.rhythm.stop();
            long again = act + 60;
            assertEquals(CALM, next(again));

            long calm = nextChange(again) - again;
            assertTrue(calm >= LEAST_CALM && calm <= MOST_CALM, "calm for " + calm);
            this.rhythm.stop();
        }
    }

    @Test
    void calmComesAfterEachAct() {
        assertEquals(CALM, next(0), "the first frame");
        long now = 0;
        for (int act = 0; act < 200; act++) {
            now = nextChange(now);
            assertNotEquals(CALM, this.rhythm.current(), "tick " + now);
            now = nextChange(now);
            assertEquals(CALM, this.rhythm.current(), "tick " + now);
        }
    }

    /** With only two acts the last one never comes again. With one there is no other. */
    @Test
    void withTwoActsTheLastOneNeverFollowsItself() {
        IdleHabits calm = habits(Map.of("lookleft", 9));
        int[] two = {CALM, LOOK_LEFT, LOOK_RIGHT};
        int last = AnimationChoice.NO_ACT;
        int before = AnimationChoice.NO_ACT;
        for (int pick = 0; pick < 10_000; pick++) {
            double roll = this.random.nextDouble();
            int act = AnimationChoice.pickIdle(two, calm, last, before, roll);
            assertTrue(act == LOOK_LEFT || act == LOOK_RIGHT, "act " + act);
            assertNotEquals(last, act);
            before = last;
            last = act;
        }
        int[] one = {CALM, SCRATCH};
        assertEquals(SCRATCH, AnimationChoice.pickIdle(one, calm, SCRATCH, SCRATCH, 0.5));
    }

    /** The scratch of the Velociraptor loops after 35 ticks. */
    @Test
    void aLoopingActPlaysOneWholeCycle() {
        assertEquals(BLEND_TICKS + 35, ticksOfAct(SCRATCH, BLEND_TICKS));
        assertEquals(10 + 35, ticksOfAct(SCRATCH, 10), "a longer blend");
    }

    /** The head goes down to the ground in 10 ticks. */
    @Test
    void aSniffAtTheGroundHasALongerBlend() {
        assertEquals(10 + 110, ticksOfAct(GROUND_SNIFF, BLEND_TICKS));
    }

    /** How long an act plays that is the only one of its model. */
    private long ticksOfAct(int act, int blendTicks) {
        IdleRhythm alone = new IdleRhythm();
        int[] available = {CALM, act};
        long now = 0;
        while (alone.next(now, blendTicks, available, raptorTicks(), habits(Map.of()), this.random)
                == CALM) {
            now++;
        }
        long start = now;
        while (alone.next(now, blendTicks, available, raptorTicks(), habits(Map.of()), this.random)
                == act) {
            now++;
        }
        return now - start;
    }

    /** A time that each frame draws anew would never end, or end too late. */
    @Test
    void theCalmTimeIsDrawnOnce() {
        for (int time = 0; time < 50; time++) {
            IdleRhythm calm = new IdleRhythm();
            RandomSource dice = RandomSource.create(time);
            assertEquals(CALM, next(calm, 0, dice));
            int drawn = LEAST_CALM + RandomSource.create(time).nextInt(MOST_CALM - LEAST_CALM + 1);

            for (int frame = 0; frame < 1_000; frame++) {
                assertEquals(CALM, next(calm, frame * (drawn - 1L) / 999, dice), "frame " + frame);
            }

            assertNotEquals(CALM, next(calm, drawn, dice), "the calm time goes on");
        }
    }

    /** A calm time ran out while nobody saw the animal. It does not cut an act. */
    @Test
    void aRenewedCalmTimeIsAWholeOne() {
        next(0);
        this.rhythm.renewCalm(5_000);
        assertEquals(CALM, next(5_000), "it acts in the first frame");
        long act = nextChange(5_000);
        assertTrue(act - 5_000 >= LEAST_CALM, "calm for " + (act - 5_000));

        int playing = this.rhythm.current();
        this.rhythm.renewCalm(act + 1);
        assertEquals(playing, next(act + 1), "the act is cut");
    }

    /** A player who looks round every few seconds sees the act when it is due. */
    @Test
    void aShortLookAwayKeepsTheCalmTime() {
        for (int time = 0; time < 50; time++) {
            IdleRhythm calm = new IdleRhythm();
            RandomSource dice = RandomSource.create(time);
            assertEquals(CALM, next(calm, 0, dice));
            int drawn = LEAST_CALM + RandomSource.create(time).nextInt(MOST_CALM - LEAST_CALM + 1);

            for (int back = 10; back < drawn; back += 10) {
                calm.renewCalm(back);
                assertEquals(CALM, next(calm, back, dice), "tick " + back);
            }

            assertNotEquals(CALM, next(calm, drawn, dice), "the calm time began again");
        }
    }

    @Test
    void anActOfTheWeightZeroNeverComes() {
        Set<Integer> played = new HashSet<>();
        IdleHabits habits = habits(Map.of("scratch", 0));
        int[] all = available();
        for (int pick = 0; pick < 1_000; pick++) {
            int last = AnimationChoice.NO_ACT;
            played.add(AnimationChoice.pickIdle(all, habits, last, last, this.random.nextDouble()));
        }
        assertEquals(Set.of(LOOK_LEFT, LOOK_RIGHT, GROUND_SNIFF), played);

        int[] scratchAlone = {CALM, SCRATCH};
        int last = AnimationChoice.NO_ACT;
        assertEquals(last, AnimationChoice.pickIdle(scratchAlone, habits, last, last, 0.5));
        assertEquals(last, AnimationChoice.pickIdle(new int[0], habits, last, last, 0.5));
    }

    // Each model of the mod.

    /** The head of a Velociraptor turns in half a second, and then it stays there for a while. */
    @Test
    void aShortHoldLastsFortyTicks() throws IOException {
        IdleHabits looksLeft = onlyActs("dilophosaurus", "lookleft");
        for (Act act : actsOf("dilophosaurus", looksLeft, 5_000, this.random)) {
            assertEquals("lookleft", act.clip());
            assertEquals(BLEND_TICKS + 40, act.end() - act.start());
        }
        IdleHabits looksRight = onlyActs("tyrannosaurus_rex", "lookright");
        for (Act act : actsOf("tyrannosaurus_rex", looksRight, 5_000, this.random)) {
            assertEquals("lookright", act.clip());
            assertEquals(BLEND_TICKS + 50, act.end() - act.start(), "2.5 seconds are enough");
        }
    }

    /** Habits that leave out each act of a model but one. */
    private static IdleHabits onlyActs(String model, String only) throws IOException {
        Map<String, Integer> weights =
                actNames(model).stream()
                        .filter(name -> !name.equals(only))
                        .collect(Collectors.toMap(name -> name, _ -> 0));
        return habits(weights);
    }

    @Test
    void threeActsInARowAreDifferent() throws IOException {
        for (String model : MODELS.keySet()) {
            int[] acts = DinoAnimationAvailability.inFile(fileOf(model), AnimationChoice.IDLE);
            IdleHabits habits = habitsOf(model);
            int last = AnimationChoice.NO_ACT;
            int before = AnimationChoice.NO_ACT;
            for (int pick = 0; pick < 10_000; pick++) {
                double roll = this.random.nextDouble();
                int act = AnimationChoice.pickIdle(acts, habits, last, before, roll);
                assertTrue(act != last && act != before, model + " repeats act " + act);
                before = last;
                last = act;
            }
        }
    }

    /** The species files name only acts that a model of the species has. */
    @Test
    void theWeightsNameActsOfTheModels() throws IOException {
        for (String model :
                List.of(
                        "tyrannosaurus_rex",
                        "velociraptor",
                        "dilophosaurus",
                        "triceratops",
                        "brachiosaurus",
                        "gallimimus",
                        "parasaurolophus")) {
            Set<String> named = habitsOf(model).actWeights().keySet();
            assertTrue(named.size() >= 2, model);
            assertTrue(actNames(model).containsAll(named), model + ": " + named);
        }
    }

    /** By the longest calm time and the longest act: a rule, not a matter of luck. */
    @Test
    void threeActsFitIntoTwoMinutes() throws IOException {
        for (String model : MODELS.keySet()) {
            BakedAnimations file = fileOf(model);
            int longest = 0;
            for (String name : actNames(model)) {
                Animation clip = file.getAnimation(name);
                assertNotNull(clip, name);
                longest = Math.max(longest, AnimationChoice.ticks(clip.length()));
            }
            int ticks = 3 * (habitsOf(model).calmTicks().maxInclusive() + longest + 20);
            assertTrue(ticks <= TWO_MINUTES, model + ": " + ticks);
        }
    }

    /**
     * 100 animals of each model stand for 20 minutes. The worst windows begin when an act has just
     * begun, because that one does not count. So these are all that the test looks at, with the one
     * from the first frame on.
     */
    @Test
    void everyTwoMinutesHoldThreeDifferentActs() throws IOException {
        for (String model : MODELS.keySet()) {
            for (int run = 0; run < 100; run++) {
                List<Act> acts = actsOf(model, habitsOf(model), 24_000, RandomSource.create(run));
                assertHoldsThree(model, acts, 0);
                for (Act cut : acts) {
                    if (cut.start() + 1 + TWO_MINUTES <= 24_000) {
                        assertHoldsThree(model, acts, cut.start() + 1);
                    }
                }
            }
        }
    }

    private static void assertHoldsThree(String model, List<Act> acts, long from) {
        Set<String> whole = new HashSet<>();
        for (Act act : acts) {
            if (act.start() >= from && act.end() <= from + TWO_MINUTES) {
                whole.add(act.clip());
            }
        }
        assertTrue(whole.size() >= 3, model + " from tick " + from + ": " + whole);
    }

    /** How much of its time an animal is calm. */
    @Test
    void theCalmShare() throws IOException {
        for (String model : MODELS.keySet().stream().sorted().toList()) {
            int ticks = 400_000;
            List<Act> acts = actsOf(model, habitsOf(model), ticks, this.random);
            long acting = acts.stream().mapToLong(act -> act.end() - act.start()).sum();
            double calmShare = 1 - acting / (double) ticks;
            Constants.LOG.info(
                    "{} is calm for {} % of the time and acts {} times in 2 minutes",
                    model,
                    Math.round(100 * calmShare),
                    "%.1f".formatted(acts.size() * (double) TWO_MINUTES / ticks));
            assertTrue(calmShare >= 0.55, model + ": " + calmShare);
        }
    }

    /**
     * One act that ended.
     *
     * @param start the first tick, in which the blend into it begins
     * @param end the first tick after it
     */
    private record Act(String clip, long start, long end) {}

    /** The acts of an animal of a model that stands for some ticks. */
    private static List<Act> actsOf(String model, IdleHabits habits, int ticks, RandomSource dice)
            throws IOException {
        BakedAnimations file = fileOf(model);
        int[] available = DinoAnimationAvailability.inFile(file, AnimationChoice.IDLE);
        ModelClips.Files files =
                new ModelClips.Files() {
                    @Override
                    public int[] available(Identifier id, AnimationChoice choice) {
                        assertEquals(AnimationChoice.IDLE, choice);
                        return available;
                    }

                    @Override
                    public BakedAnimations loaded(Identifier id) {
                        return file;
                    }
                };
        Identifier id = Constants.modLoc(model);
        ModelClips clips = ModelClips.of(null, id, files);
        RawAnimation calm = clips.mainIdle();
        List<Act> acts = new ArrayList<>();
        RawAnimation playing = calm;
        long start = 0;
        for (long now = 0; now < ticks; now++) {
            RawAnimation idle = clips.idle(now, BLEND_TICKS, habits, dice);
            clips.play(idle);
            if (idle == playing) {
                continue;
            }
            if (playing != calm) {
                assertEquals(calm, idle, "no calm time after an act");
                acts.add(new Act(nameOf(playing), start, now));
            }
            playing = idle;
            start = now;
        }
        return acts;
    }

    /** The animation file of a model, read once: it takes a second or two. */
    private static BakedAnimations fileOf(String model) throws IOException {
        BakedAnimations file = FILES.get(model);
        if (file == null) {
            file = MissingClipPoseTest.load(model);
            FILES.put(model, file);
        }
        return file;
    }

    private static String nameOf(RawAnimation idle) {
        return idle.getAnimationStages().getFirst().animationName();
    }

    private static Set<String> actNames(String model) throws IOException {
        int[] idles = DinoAnimationAvailability.inFile(fileOf(model), AnimationChoice.IDLE);
        return Arrays.stream(idles)
                .filter(index -> index != CALM)
                .mapToObj(AnimationChoice.IDLE::name)
                .collect(Collectors.toSet());
    }

    /** The habits that the species file of a model gives. */
    private static IdleHabits habitsOf(String model) throws IOException {
        String path = "/data/projectnublar/species/" + MODELS.getOrDefault(model, model) + ".json";
        try (InputStream stream = IdleRhythmTest.class.getResourceAsStream(path)) {
            assertNotNull(stream, path);
            Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8);
            return SpeciesData.CODEC
                    .parse(JsonOps.INSTANCE, GsonHelper.parse(reader))
                    .getOrThrow()
                    .behaviour()
                    .idle();
        }
    }

    // An animal with four acts of the Velociraptor.

    /** Asks in each tick from {@code now} on, and returns the first one with another idle. */
    private long nextChange(long now) {
        int before = next(now);
        long tick = now;
        while (next(tick) == before) {
            tick++;
        }
        return tick;
    }

    private int next(long now) {
        return next(this.rhythm, now, this.random);
    }

    private static int next(IdleRhythm rhythm, long now, RandomSource dice) {
        return rhythm.next(now, BLEND_TICKS, available(), raptorTicks(), habits(Map.of()), dice);
    }

    private static int[] available() {
        return IntStream.concat(
                        IntStream.of(CALM),
                        RAPTOR_TICKS.keySet().stream().mapToInt(act -> act).sorted())
                .toArray();
    }

    private static int[] raptorTicks() {
        int[] ticks = new int[AnimationChoice.IDLE.size()];
        RAPTOR_TICKS.forEach((act, length) -> ticks[act] = length);
        return ticks;
    }

    private static IdleHabits habits(Map<String, Integer> weights) {
        return new IdleHabits(new InclusiveRange<>(LEAST_CALM, MOST_CALM), weights);
    }

    private static int idle(String name) {
        return IntStream.range(0, AnimationChoice.IDLE.size())
                .filter(index -> AnimationChoice.IDLE.name(index).equals(name))
                .findFirst()
                .orElseThrow();
    }
}
