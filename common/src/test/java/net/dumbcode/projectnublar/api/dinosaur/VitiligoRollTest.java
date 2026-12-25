package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.Codec;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.PigmentLook.Chimera;
import net.dumbcode.projectnublar.api.dinosaur.PigmentLook.HalfLook;
import net.dumbcode.projectnublar.api.dinosaur.PigmentLook.Vitiligo;
import net.dumbcode.projectnublar.api.dinosaur.VitiligoRoll.AdultAge;
import net.dumbcode.projectnublar.config.EditGates;
import net.dumbcode.projectnublar.config.PigmentRates;
import net.dumbcode.projectnublar.entity.dinosaur.GrowthPass;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** {@link VitiligoRoll}: which grown animals get vitiligo, on which day, and how it spreads. */
class VitiligoRollTest {
    private static final long DAY = 24_000;

    /** The growth time of the Velociraptor, 29 days. */
    private static final long GROWTH_TICKS = 29 * DAY;

    /** The growth clock when a test looks at its animals. */
    private static final long NOW = 5_000_000;

    private static final int WINDOW_DAYS = 10;
    private static final int ANIMALS = 100_000;

    private static DinoData normal;

    /** An animal that gets vitiligo on its fourth day as an adult, day 3. */
    private static UUID hitsOnDayThree;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
        normal = DefaultBase.cleanGenome(EntityTypes.PIG);
        hitsOnDayThree = animalWithHitOn(3);
    }

    // How many animals get it

    @Test
    void overTheWindowOneAdultInFiftyGetsIt() {
        int[] perDay = new int[WINDOW_DAYS];
        int hits = 0;
        for (UUID animal : ids(1)) {
            int day = hitDay(animal, WINDOW_DAYS - 1);
            if (day != VitiligoRoll.NO_DAY) {
                hits++;
                perDay[day]++;
            }
        }

        assertTrue(hits >= 1_600 && hits <= 2_400, hits + " of 100,000");
        // Each day has the same chance, about 200 of the 100,000.
        for (int day = 0; day < WINDOW_DAYS; day++) {
            assertEquals(200, perDay[day], 60, "the hits of day " + day);
        }
    }

    @Test
    void aFullHorseShareRaisesTheWindowChanceToSevenPercent() {
        DinoData horse = DonorShareTest.mix(EntityTypes.HORSE, "white", 50);
        DinoData half = DonorShareTest.mix(EntityTypes.HORSE, "brown", 25);
        DinoData donkey = DonorShareTest.mix(EntityTypes.DONKEY, null, 50);

        assertEquals(0.07, windowChance(horse), 1e-12);
        assertEquals(0.045, windowChance(half), 1e-12);
        assertEquals(0.02, windowChance(donkey), 1e-12);
        int hits = 0;
        for (UUID animal : ids(2)) {
            hits += hitDay(horse, animal, WINDOW_DAYS - 1) == VitiligoRoll.NO_DAY ? 0 : 1;
        }
        assertEquals(7_000, hits, 300, "of 100,000 animals with a full horse share");
    }

    private static double windowChance(DinoData genome) {
        return VitiligoRoll.windowChance(genome, EditGates.DEFAULTS, PigmentRates.DEFAULTS);
    }

    /** Horse DNA for more than the whole chance: each animal gets it on its first day. */
    @Test
    void aChanceAboveOneIsAHitOnTheFirstDay() {
        PigmentRates sure = rates(1, 10, 10, 40, 0.333);
        DinoData horse = DonorShareTest.mix(EntityTypes.HORSE, null, 50);
        for (int i = 0; i < 100; i++) {
            UUID animal = new UUID(i, 7);
            assertEquals(
                    0, VitiligoRoll.hitDay(horse, animal, 9, 1, EditGates.DEFAULTS, sure), "" + i);
        }
    }

    /** The factor of stress counts for the present day alone. */
    @Test
    void stressRaisesTheChanceOfThePresentDayOnly() {
        Map<Long, Integer> hits = new HashMap<>();
        for (UUID animal : ids(3)) {
            for (long present : new long[] {0, 5}) {
                int day =
                        VitiligoRoll.hitDay(
                                normal,
                                animal,
                                present,
                                10,
                                EditGates.DEFAULTS,
                                PigmentRates.DEFAULTS);
                hits.merge(present, day == present ? 1 : 0, Integer::sum);
                if (day != VitiligoRoll.NO_DAY && day < present) {
                    assertEquals(day, hitDay(animal, present), "a past day has no factor");
                }
            }
        }
        // 0.0020182 of a day × 10; on day 5 for the 99 % that had no hit before.
        assertEquals(2_018, hits.get(0L), 150);
        assertEquals(1_998, hits.get(5L), 150);
    }

    // The window

    /** An animal that missed its whole window never gets vitiligo, however old it is. */
    @Test
    void afterTheWindowNoAnimalGetsIt() {
        int missed = 0;
        for (UUID animal : ids(4)) {
            if (hitDay(animal, WINDOW_DAYS - 1) == VitiligoRoll.NO_DAY) {
                missed++;
                for (long day : new long[] {WINDOW_DAYS, 11, 30, 5_000}) {
                    assertEquals(VitiligoRoll.NO_DAY, hitDay(animal, day), animal + " on " + day);
                }
            }
        }
        assertTrue(missed > 97_000, missed + " animals missed the window");
    }

    /** Its hits are those of ten days: not of one day, and not of the 31 that it has lived. */
    @Test
    void anAnimalFirstLoadedOnAdultDayThirtyGetsExactlyTheTenAttemptsOfItsWindow() {
        int hits = 0;
        Set<Integer> days = new HashSet<>();
        for (UUID animal : ids(5)) {
            int onDayThirty = hitDay(animal, 30);
            assertEquals(hitDay(animal, WINDOW_DAYS - 1), onDayThirty, "" + animal);
            if (onDayThirty != VitiligoRoll.NO_DAY) {
                hits++;
                days.add(onDayThirty);
            }
        }
        assertEquals(2_000, hits, 300, "the hits of 100,000 animals");
        assertEquals(Set.of(0, 1, 2, 3, 4, 5, 6, 7, 8, 9), days);
    }

    /**
     * An animal whose ten days all missed. Its species then grows for 58 days in place of 29, or
     * for 10, and a load reads the age again: it has the same day as before, so no day comes back.
     */
    @Test
    void aMissedWindowThenAChangedGrowthTimeAndALoadGivesNoNewAttempt() {
        long age = GROWTH_TICKS + 30 * DAY + 5_000;
        for (long newGrowthTicks : new long[] {2 * GROWTH_TICKS, 10 * DAY, 0}) {
            long changed = GrowthPass.ageForGrowthTime(age, GROWTH_TICKS, newGrowthTicks);
            assertEquals(newGrowthTicks + 30 * DAY + 5_000, changed, "for " + newGrowthTicks);
            // The day of a hit does not come back either: it is still a past day.
            AdultAge after = adultAge(changed - newGrowthTicks);
            assertEquals(30, after.day());
            for (int i = 0; i < 2_000; i++) {
                UUID animal = new UUID(6, i);
                Vitiligo before = start(animal, adultAge(30 * DAY + 5_000));
                assertEquals(before, start(animal, after), "" + animal);
                assertEquals(before, start(animal, after), "after a load: " + animal);
            }
        }
        // A half grown animal keeps its fraction, so it has no day as an adult yet.
        assertEquals(
                GROWTH_TICKS,
                GrowthPass.ageForGrowthTime(GROWTH_TICKS / 2, GROWTH_TICKS, 2 * GROWTH_TICKS));
    }

    // One day, one answer

    @Test
    void theSameDayAskedTwiceGivesTheSameAnswer() {
        for (int i = 0; i < 20_000; i++) {
            UUID animal = new UUID(i, 8);
            AdultAge morning = adultAge(6 * DAY + 1);
            AdultAge evening = new AdultAge(7 * DAY - 1, NOW + DAY - 2);
            assertEquals(6, evening.day());
            assertEquals(start(animal, morning), start(animal, evening), "" + animal);
        }
    }

    /** The genome goes through its save form, and the roll still knows the animal by its id. */
    @Test
    void anAnimalThatMissedOnADayStillMissesAfterALoad() {
        DinoData loaded = reloaded(normal);
        int missed = 0;
        for (int i = 0; i < 20_000; i++) {
            UUID animal = new UUID(9, i);
            for (int day = 0; day < WINDOW_DAYS; day++) {
                if (hitDay(animal, day) == VitiligoRoll.NO_DAY) {
                    missed++;
                    assertEquals(
                            VitiligoRoll.NO_DAY,
                            hitDay(loaded, UUID.fromString(animal.toString()), day),
                            animal + " on day " + day);
                }
            }
        }
        assertTrue(missed > 195_000, missed + " missed days");
    }

    /** An animal that hits on day 3 is away from day 2 to day 5. */
    @Test
    void aDayThatPassedUnloadedIsRolledWhenTheAnimalLoads() {
        assertNull(start(hitsOnDayThree, adultAge(2 * DAY + 20_000)), "before it is away");

        Vitiligo started = start(hitsOnDayThree, adultAge(5 * DAY + 100));

        assertNotNull(started, "after the load");
        assertEquals(NOW - 2 * DAY - 100, started.startTick(), "the start of day 3");
        // The spread shows what it did in the days between: 2 of at most 40 days are 0 or more.
        assertEquals(
                started,
                start(hitsOnDayThree, new AdultAge(3 * DAY, NOW - 2 * DAY - 100)),
                "what it gets with no time away");
    }

    @Test
    void anAnimalThatLoadsAfterItsWindowGetsWhatItsDaysGave() {
        Vitiligo inTime = start(hitsOnDayThree, new AdultAge(3 * DAY + 8, NOW));

        Vitiligo late = start(hitsOnDayThree, new AdultAge(60 * DAY + 8, NOW + 57 * DAY));

        assertNotNull(inTime);
        assertEquals(inTime, late);
        // A spread takes 40 days at most, so it is done at the load.
        PigmentLook look = VitiligoRoll.with(normal, late).variation().pigmentLook();
        assertEquals((int) (late.stopPoint() * 16), look.vitiligoStep(NOW + 57 * DAY));
    }

    // The age

    /** The clock runs for 50 days with a frozen age: the animal stays on day 2. */
    @Test
    void aFrozenAgeAddsNoDay() {
        long frozen = 2 * DAY + 600;
        for (long passed = 0; passed <= 50 * DAY; passed += DAY / 2) {
            AdultAge age = new AdultAge(frozen, NOW + passed);
            assertEquals(2, age.day());
            assertNull(start(hitsOnDayThree, age), passed + " ticks later");
        }
        // A frozen animal on its day: the start stands that far back from now, whenever that is.
        Vitiligo started = start(hitsOnDayThree, new AdultAge(3 * DAY + 600, NOW + 50 * DAY));
        assertNotNull(started);
        assertEquals(NOW + 50 * DAY - 600, started.startTick());
    }

    /**
     * The growth clock with growth on for 2 days, off for 40 days and on again. The age that the
     * growth pass reads stands still between. An animal that is held under a roof has the size of a
     * young one, but its age goes on, so it counts its days as every adult.
     */
    @Test
    void theDaysFollowTheAgeThatTheGrowthPassReads() {
        GrowthClock clock = new GrowthClock(0);
        long birth = clock.growingTime(1_000, true);
        long adult = 1_000 + GROWTH_TICKS;

        long twoDays = adult + 2 * DAY + 10;
        assertEquals(2, dayOf(clock.growingTime(twoDays, true) - birth));
        assertEquals(2, dayOf(clock.growingTime(twoDays, false) - birth), "growth goes off");
        long later = twoDays + 40 * DAY;
        assertEquals(2, dayOf(clock.growingTime(later, false) - birth), "40 days with growth off");
        assertNull(start(hitsOnDayThree, new AdultAge(2 * DAY + 10, later)));

        assertEquals(2, dayOf(clock.growingTime(later, true) - birth), "growth is on again");
        long nextDay = clock.growingTime(later + DAY, true) - birth;
        assertEquals(3, dayOf(nextDay), "one day later");
        Vitiligo started = start(hitsOnDayThree, new AdultAge(nextDay - GROWTH_TICKS, later + DAY));
        assertNotNull(started);
        assertEquals(later + DAY - 10, started.startTick());
    }

    private static long dayOf(long ageTicks) {
        return adultAge(ageTicks - GROWTH_TICKS).day();
    }

    @Test
    void aGrowingAnimalNeverGetsIt() {
        PigmentRates sure = rates(1, 10, 10, 40, 0.333);
        for (long ticks : new long[] {-1, -DAY, -GROWTH_TICKS}) {
            for (int i = 0; i < 1_000; i++) {
                UUID animal = new UUID(i, 10);
                AdultAge age = adultAge(ticks);
                assertNull(start(normal, animal, age, sure), animal + " at " + ticks);
            }
        }
        assertNotNull(start(normal, new UUID(0, 10), adultAge(0), sure), "fully grown");
    }

    // Who never gets it

    @Test
    void anAnimalThatShowsAConditionNeverGetsIt() {
        for (PigmentCondition condition : PigmentCondition.values()) {
            if (condition == PigmentCondition.NORMAL) {
                continue;
            }
            DinoData shows = normal.withPigment(copies(condition, condition));
            DinoData carries = normal.withPigment(copies(condition, PigmentCondition.NORMAL));

            assertNull(start(shows, hitsOnDayThree, adultAge(4 * DAY)), "shows " + condition);
            assertNotNull(
                    start(carries, hitsOnDayThree, adultAge(4 * DAY)), "carries " + condition);
        }
    }

    @Test
    void aChimeraWhoseSecondHalfShowsAConditionNeverGetsIt() {
        PigmentCondition cyan = PigmentCondition.CYAN;
        DinoData shows = chimera(copies(cyan, cyan));
        DinoData carries = chimera(copies(cyan, PigmentCondition.NORMAL));

        assertNull(start(shows, hitsOnDayThree, adultAge(4 * DAY)));

        Vitiligo started = start(carries, hitsOnDayThree, adultAge(4 * DAY));
        assertNotNull(started);
        PigmentLook before = carries.variation().pigmentLook();
        PigmentLook after = VitiligoRoll.with(carries, started).variation().pigmentLook();
        assertEquals(before.chimera(), after.chimera(), "the second half stays");
        assertEquals(before.main(), after.main());
    }

    private static DinoData chimera(PigmentGenes secondHalf) {
        Chimera second =
                new Chimera(
                        Map.of(),
                        secondHalf,
                        new HalfLook(0.8, 5, Optional.empty(), 0),
                        ChimeraSplit.ACROSS,
                        0,
                        0x8EDBEE,
                        EyeSide.LEFT);
        return withLook(
                new PigmentLook(
                        new HalfLook(0.7, 4, Optional.empty(), 0),
                        Optional.empty(),
                        Optional.of(second)));
    }

    private static DinoData withLook(PigmentLook look) {
        CloneVariation none = CloneVariation.EMPTY;
        return normal.withVariation(
                new CloneVariation(
                        none.statFactors(),
                        1.1,
                        Optional.of(Gender.MALE),
                        RiskBehaviour.LONER,
                        none.randomGenePercents(),
                        Map.of(VariantLayer.ownSet("base"), LayerColour.of(0x336699)),
                        Optional.of(new CloneVariation.RolledHorns("horn2", "grey")),
                        true,
                        true,
                        look));
    }

    /** Also not on a second day that hits. The start changes no other value of the genome. */
    @Test
    void itStartsAtMostOnce() {
        DinoData animal = withLook(PigmentLook.NONE);
        Vitiligo first =
                Objects.requireNonNull(start(animal, hitsOnDayThree, adultAge(3 * DAY)), "first");

        DinoData started = VitiligoRoll.with(animal, first);

        PigmentRates sure = rates(1, 10, 10, 40, 0.333);
        for (int day = 0; day < WINDOW_DAYS; day++) {
            assertNull(start(started, hitsOnDayThree, adultAge(day * DAY), sure), "day " + day);
        }
        assertEquals(first, started.variation().pigmentLook().vitiligo().orElseThrow());
        assertEquals(
                withLook(new PigmentLook(HalfLook.NONE, Optional.of(first), Optional.empty())),
                started);
    }

    // The rolled values

    @Test
    void aboutAThirdStopPartWay() {
        int stopped = 0;
        double least = 1;
        double most = 0;
        for (int i = 0; i < 30_000; i++) {
            Vitiligo vitiligo = sure(i);
            if (vitiligo.stopPoint() < 1) {
                stopped++;
                least = Math.min(least, vitiligo.stopPoint());
                most = Math.max(most, vitiligo.stopPoint());
            }
            PigmentLook look = VitiligoRoll.with(normal, vitiligo).variation().pigmentLook();
            assertTrue(look.vitiligoStep(NOW + 41 * DAY) >= 1, "animal " + i + " shows nothing");
        }
        assertEquals(9_990, stopped, 300, "of 30,000");
        assertEquals(0.0625, least, 0.001, "the first stop point");
        assertEquals(1, most, 0.001, "the last stop point");
    }

    @Test
    void theSpreadTimeLiesInItsRange() {
        int least = Integer.MAX_VALUE;
        int most = 0;
        for (int i = 0; i < 30_000; i++) {
            int spread = sure(i).spreadTicks();
            least = Math.min(least, spread);
            most = Math.max(most, spread);
        }
        assertTrue(least >= 240_000 && least < 242_000, "the shortest spread: " + least);
        assertTrue(most <= 960_000 && most > 958_000, "the longest spread: " + most);

        PigmentRates threeDays = rates(1, 10, 3, 3, 0);
        Vitiligo fixed = start(normal, hitsOnDayThree, adultAge(0), threeDays);
        assertEquals(72_000, Objects.requireNonNull(fixed).spreadTicks());
        assertEquals(1, fixed.stopPoint(), "with a stop chance of 0");
    }

    /** The two patterns come equally often, each inside the ranges of its approved picture. */
    @Test
    void theTwoPatternsComeAtEvenOddsInsideTheirRanges() {
        int faceFirst = 0;
        Set<Integer> faceSeeds = new HashSet<>();
        for (int i = 0; i < 30_000; i++) {
            Vitiligo vitiligo = sure(i);
            boolean isFace = vitiligo.pattern() == VitiligoPattern.FACE_FIRST;
            String what = "animal " + i + ": " + vitiligo;
            assertTrue(vitiligo.seeds() >= (isFace ? 5 : 100), what);
            assertTrue(vitiligo.seeds() <= (isFace ? 12 : 255), what);
            assertTrue(vitiligo.coverage() >= (isFace ? 0.08 : 0.20), what);
            assertTrue(vitiligo.coverage() <= (isFace ? 0.25 : 0.45), what);
            if (isFace) {
                faceFirst++;
                faceSeeds.add(vitiligo.seeds());
            }
        }
        assertEquals(15_000, faceFirst, 400);
        assertEquals(Set.of(5, 6, 7, 8, 9, 10, 11, 12), faceSeeds);
    }

    /**
     * An animal of a spawn egg or of an older world has no roll of its hatch. Its eyes change as
     * those of every other animal, and no two such animals have the same flecks.
     */
    @Test
    void anAnimalWithNoHatchRollGetsAStrengthAndAPatchSeedOfItsOwn() {
        PigmentRates sure = rates(1, 10, 10, 40, 0.333);
        Set<Long> seeds = new HashSet<>();
        double least = 1;
        double most = 0;
        for (int i = 0; i < 2_000; i++) {
            UUID animal = new UUID(11, i);
            DinoData started = ofNow(normal, animal, adultAge(0), sure);
            HalfLook main = started.variation().pigmentLook().main();
            least = Math.min(least, main.strength());
            most = Math.max(most, main.strength());
            seeds.add(main.patchSeed());
            assertEquals(Optional.empty(), main.piebald(), "animal " + i);
            assertEquals(0, main.abundantGrowth(), "animal " + i);

            // The same day gives the same values, whenever the animal is asked for it.
            assertEquals(started, ofNow(normal, animal, adultAge(0), sure), "animal " + i);
            AdultAge late = new AdultAge(9 * DAY + 77, NOW + 9 * DAY + 77);
            assertEquals(started, ofNow(normal, animal, late, sure), "animal " + i);
        }
        assertEquals(2_000, seeds.size(), "the layouts of 2,000 animals");
        assertTrue(least >= 0.6 && least < 0.61, "the least strength: " + least);
        assertTrue(most <= 1 && most > 0.99, "the most strength: " + most);
    }

    /** The values were read from the game before an animal with no hatch roll had its own look. */
    @Test
    void anAnimalWithAHatchRollKeepsEachOfItsValues() {
        PigmentRates sure = rates(1, 10, 10, 40, 0.333);
        Vitiligo frosting =
                new Vitiligo(
                        VitiligoPattern.FROSTING,
                        NOW,
                        131,
                        0.3579643338918686,
                        596_579,
                        0.21708027366548777);
        Vitiligo faceFirst =
                new Vitiligo(VitiligoPattern.FACE_FIRST, NOW, 10, 0.17622796177864075, 479_105, 1);
        HalfLook hatched = new HalfLook(0.7, 4, Optional.empty(), 0);
        DinoData animal = withLook(new PigmentLook(hatched, Optional.empty(), Optional.empty()));

        assertEquals(
                withLook(new PigmentLook(hatched, Optional.of(frosting), Optional.empty())),
                ofNow(animal, new UUID(11, 0), adultAge(0), sure));
        assertEquals(
                withLook(new PigmentLook(hatched, Optional.of(faceFirst), Optional.empty())),
                ofNow(animal, new UUID(11, 2), adultAge(0), sure));
        // An animal with no hatch roll gets the same vitiligo.
        assertEquals(frosting, start(normal, new UUID(11, 0), adultAge(0), sure));
        assertEquals(faceFirst, start(normal, new UUID(11, 2), adultAge(0), sure));
    }

    /** Test worlds hold such animals: nothing rolls for them again, in life or at the death. */
    @Test
    void aSavedVitiligoWithNoStrengthStaysAsItIs() {
        PigmentRates sure = rates(1, 10, 10, 40, 0.333);
        Vitiligo saved = new Vitiligo(VitiligoPattern.FACE_FIRST, NOW, 9, 0.2, 240_000, 1);
        PigmentLook look = new PigmentLook(HalfLook.NONE, Optional.of(saved), Optional.empty());
        DinoData animal = withLook(look);

        for (int day = 0; day < WINDOW_DAYS; day++) {
            assertSame(animal, ofNow(animal, new UUID(11, 0), adultAge(day * DAY), sure));
        }
        DinoData dead = VitiligoRoll.stopped(animal, NOW + 120_000);
        assertEquals(HalfLook.NONE, dead.variation().pigmentLook().main());
    }

    /** The vitiligo of an animal that surely gets it on day 0. */
    private static Vitiligo sure(int number) {
        PigmentRates rates = rates(1, 10, 10, 40, 0.333);
        Vitiligo vitiligo = start(normal, new UUID(11, number), adultAge(0), rates);
        return Objects.requireNonNull(vitiligo, "animal " + number);
    }

    // The death

    /** The body of a dead animal keeps the step of the death, also after a load and years later. */
    @Test
    void theBodyKeepsTheStepOfTheDeath() {
        long spread = 240_000;
        for (double stopPoint : new double[] {1, 0.5}) {
            Vitiligo vitiligo =
                    new Vitiligo(VitiligoPattern.FACE_FIRST, NOW, 9, 0.2, (int) spread, stopPoint);
            DinoData animal = VitiligoRoll.with(normal, vitiligo);
            for (int step = 0; step <= 16; step++) {
                long death = NOW + step * spread / 16 + 7;
                int atDeath = Math.min(step, (int) (16 * stopPoint));

                DinoData dead = reloaded(VitiligoRoll.stopped(animal, death));
                PigmentLook body = dead.variation().pigmentLook();
                // The body is made after the death clip, and stops it once more.
                assertEquals(
                        body.vitiligo(),
                        VitiligoRoll.stopped(dead, death + 1_000 * DAY)
                                .variation()
                                .pigmentLook()
                                .vitiligo());

                for (long later : new long[] {0, 1, spread / 16, spread, 1_000 * DAY}) {
                    assertEquals(atDeath, body.vitiligoStep(death + later), step + ", " + later);
                }
                Vitiligo kept = body.vitiligo().orElseThrow();
                assertEquals(vitiligo.pattern(), kept.pattern());
                assertEquals(vitiligo.seeds(), kept.seeds());
                assertEquals(vitiligo.coverage(), kept.coverage());
            }
        }
        assertSame(normal, VitiligoRoll.stopped(normal, NOW), "an animal with none");
    }

    // Set-up

    private static UUID[] ids(long seed) {
        RandomSource random = RandomSource.create(seed);
        UUID[] ids = new UUID[ANIMALS];
        for (int i = 0; i < ids.length; i++) {
            ids[i] = new UUID(random.nextLong(), random.nextLong());
        }
        return ids;
    }

    private static UUID animalWithHitOn(int day) {
        for (int i = 0; i < ANIMALS; i++) {
            UUID animal = new UUID(12, i);
            if (hitDay(animal, WINDOW_DAYS - 1) == day) {
                return animal;
            }
        }
        throw new AssertionError("no animal with a hit on day " + day);
    }

    private static int hitDay(UUID animal, long presentDay) {
        return hitDay(normal, animal, presentDay);
    }

    private static int hitDay(DinoData genome, UUID animal, long presentDay) {
        return VitiligoRoll.hitDay(
                genome, animal, presentDay, 1, EditGates.DEFAULTS, PigmentRates.DEFAULTS);
    }

    private static Vitiligo start(UUID animal, AdultAge age) {
        return start(normal, animal, age);
    }

    private static Vitiligo start(DinoData genome, UUID animal, AdultAge age) {
        return start(genome, animal, age, PigmentRates.DEFAULTS);
    }

    /** The vitiligo that an animal has got by now, or null when its genome stays as it is. */
    private static Vitiligo start(DinoData genome, UUID animal, AdultAge age, PigmentRates rates) {
        DinoData now = ofNow(genome, animal, age, rates);
        return now == genome ? null : now.variation().pigmentLook().vitiligo().orElseThrow();
    }

    private static DinoData ofNow(DinoData genome, UUID animal, AdultAge age, PigmentRates rates) {
        return VitiligoRoll.ofNow(genome, animal, age, 1, EditGates.DEFAULTS, rates);
    }

    private static AdultAge adultAge(long ticks) {
        return new AdultAge(ticks, NOW);
    }

    private static PigmentGenes copies(PigmentCondition first, PigmentCondition second) {
        PigmentCondition condition = first == PigmentCondition.NORMAL ? second : first;
        return PigmentGenes.NORMAL.with(condition.gene(), first, second);
    }

    private static DinoData reloaded(DinoData genome) {
        Codec<DinoData> codec = DinoData.CODEC;
        Tag saved = codec.encodeStart(NbtOps.INSTANCE, genome).getOrThrow();
        DinoData loaded = codec.parse(NbtOps.INSTANCE, saved).getOrThrow();
        assertEquals(genome, loaded);
        return loaded;
    }

    /** The default rates with other values of vitiligo. */
    private static PigmentRates rates(
            double adultChance, int windowDays, int spreadMin, int spreadMax, double stopChance) {
        return new PigmentRates(
                0.01,
                0.125,
                0.003_03,
                0.05,
                0.001_25,
                0.025,
                0.001,
                0.01,
                0.5,
                0.002,
                0.6,
                1,
                0.2,
                1,
                adultChance,
                windowDays,
                2,
                spreadMin,
                spreadMax,
                stopChance,
                0.002,
                0.2,
                0.05,
                0.05,
                0.05,
                0.05,
                0.05);
    }

    /** Each value of an animal differs from that of its neighbour, and from day to day. */
    @Test
    void twoAnimalsAndTwoDaysHaveOtherValues() {
        PigmentRates sure = rates(1, 10, 10, 40, 0.333);
        Vitiligo first = start(normal, new UUID(0, 0), adultAge(0), sure);
        assertNotEquals(first, start(normal, new UUID(0, 1), adultAge(0), sure));
        assertNotEquals(first, start(normal, new UUID(1, 0), adultAge(0), sure));
    }
}
