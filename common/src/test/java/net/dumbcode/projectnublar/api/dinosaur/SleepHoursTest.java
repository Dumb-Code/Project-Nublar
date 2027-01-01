package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/** {@link SleepHours}: the sleep hours of one animal, with the numbers of the species files. */
class SleepHoursTest {
    private static final SpeciesData.Behaviour DAY_ANIMAL =
            behaviour(ActivityWindow.DIURNAL, List.of(), List.of());
    private static final SpeciesData.Behaviour NIGHT_ANIMAL =
            behaviour(ActivityWindow.NOCTURNAL, List.of(), List.of());
    private static final SpeciesData.Behaviour TRICERATOPS =
            behaviour(
                    ActivityWindow.DIURNAL,
                    List.of(),
                    List.of(window(18_000, 22_000), window(5000, 7000)));
    private static final SpeciesData.Behaviour TYRANNOSAURUS =
            behaviour(
                    ActivityWindow.CATHEMERAL,
                    List.of(window(16_000, 21_000), window(7000, 9000)),
                    List.of());

    /** The defaults of the server file. */
    private static final double MAX_SHIFT_HOURS = 2;

    private static final int NAP_TICKS = 3000;
    private static final int NIGHT_EXTRA_TICKS = 1500;

    // The genes.

    @Test
    void aDayAnimalSleepsFrom16000To24000() {
        List<SleepWindow> windows = adult(DAY_ANIMAL, 0);

        assertEquals(List.of(window(16_000, 24_000)), windows);
        assertEquals(List.of(window(4000, 12_000)), adult(NIGHT_ANIMAL, 0), "a night animal");
        assertEquals(
                List.of(window(7000, 9000), window(16_000, 21_000)),
                adult(TYRANNOSAURUS, 0),
                "one with windows of its own");
    }

    @Test
    void plus25PercentMovesBothEdgesBy1000TicksAndGivesTwoWindows() {
        assertEquals(List.of(window(0, 1000), window(17_000, 24_000)), adult(DAY_ANIMAL, 25));
        assertEquals(
                List.of(window(8000, 10_000), window(17_000, 22_000)), adult(TYRANNOSAURUS, 25));
    }

    @Test
    void minus25PercentMovesThemEarlier() {
        assertEquals(List.of(window(15_000, 23_000)), adult(DAY_ANIMAL, -25));
    }

    @Test
    void at49PercentTheShiftIs1960Ticks() {
        assertEquals(List.of(window(0, 1960), window(17_960, 24_000)), adult(TRICERATOPS, 49));
        assertEquals(List.of(window(14_040, 22_040)), adult(TRICERATOPS, -49));
    }

    @Test
    void theMostHoursOfTheShiftComeFromTheConfig() {
        assertEquals(
                List.of(window(0, 1500), window(17_500, 24_000)),
                SleepHours.of(DAY_ANIMAL, 25, 3, false, false, NAP_TICKS, NIGHT_EXTRA_TICKS));
    }

    @Test
    void atPlus50ATriceratopsTakes18000To22000And5000To7000() {
        List<SleepWindow> shifted = List.of(window(5000, 7000), window(18_000, 22_000));

        assertEquals(shifted, adult(TRICERATOPS, 50));
        assertEquals(shifted, adult(TRICERATOPS, 100), "one step at most");
    }

    @Test
    void atPlus50ADayAnimalWithNoShiftedWindowsGoesToBedTwoHoursLater() {
        assertEquals(List.of(window(0, 2000), window(18_000, 24_000)), adult(DAY_ANIMAL, 50));
        assertEquals(List.of(window(0, 2000), window(18_000, 24_000)), adult(DAY_ANIMAL, 100));
    }

    @Test
    void atPlus50ACathemeralSpeciesTakesTheNocturnalWindow() {
        assertEquals(List.of(window(4000, 12_000)), adult(TYRANNOSAURUS, 50));
    }

    @Test
    void atMinus50ANocturnalSpeciesGoesOneStepTowardTheDay() {
        SpeciesData.Behaviour withOwnWindows =
                behaviour(
                        ActivityWindow.NOCTURNAL,
                        List.of(window(20_000, 23_000), window(6000, 8500)),
                        List.of());

        assertEquals(List.of(window(16_000, 24_000)), adult(NIGHT_ANIMAL, -50));
        assertEquals(
                List.of(window(6000, 8500), window(20_000, 23_000)), adult(withOwnWindows, -50));
        assertEquals(
                List.of(window(16_000, 24_000)),
                adult(TYRANNOSAURUS, -50),
                "a cathemeral species lives by day then");
    }

    @Test
    void whereNoStepIsLeftTheWindowMovesByTwoHours() {
        assertEquals(List.of(window(6000, 14_000)), adult(NIGHT_ANIMAL, 75));
        assertEquals(List.of(window(14_000, 22_000)), adult(TRICERATOPS, -75));
    }

    @Test
    void flippedMovesEveryWindowBy12000AfterTheGene() {
        assertEquals(List.of(window(4000, 12_000)), flipped(DAY_ANIMAL, 0));
        assertEquals(List.of(window(5000, 13_000)), flipped(DAY_ANIMAL, 25));
        assertEquals(
                List.of(window(6000, 10_000), window(17_000, 19_000)),
                flipped(TRICERATOPS, 50),
                "the shifted windows");
        assertEquals(
                List.of(window(4000, 9000), window(19_000, 21_000)), flipped(TYRANNOSAURUS, 0));
    }

    // The baby.

    @Test
    void aBabyDayAnimalNaps4500To7500AndSleeps14500To1500() {
        assertEquals(
                List.of(window(0, 1500), window(4500, 7500), window(14_500, 24_000)),
                baby(DAY_ANIMAL, 0));
    }

    @Test
    void aBabyRexNaps500To3500AndSleeps14500To22500() {
        assertEquals(
                List.of(window(500, 3500), window(7000, 9000), window(14_500, 22_500)),
                baby(TYRANNOSAURUS, 0));
    }

    @Test
    void aBabyDayAnimalWithPlus25PercentNapsInTheMiddleOfItsTimeAwake() {
        assertEquals(
                List.of(window(0, 2500), window(7500, 10_500), window(15_500, 24_000)),
                baby(DAY_ANIMAL, 25));
    }

    @Test
    void aFlippedBabyDayAnimalNapsInTheMiddleOfItsNight() {
        List<SleepWindow> windows =
                SleepHours.of(
                        DAY_ANIMAL, 0, MAX_SHIFT_HOURS, true, true, NAP_TICKS, NIGHT_EXTRA_TICKS);

        assertEquals(List.of(window(2500, 13_500), window(18_500, 21_500)), windows);
    }

    @Test
    void aNapOf2000TicksOfABabyDayAnimalIs5000To7000() {
        assertEquals(
                List.of(window(0, 1500), window(5000, 7000), window(14_500, 24_000)),
                SleepHours.of(
                        DAY_ANIMAL, 0, MAX_SHIFT_HOURS, false, true, 2000, NIGHT_EXTRA_TICKS));
    }

    @Test
    void aBabyTriceratopsAtPlus50NapsInTheGapOfItsShiftedWindowsAndGrowsTheLongestOfThem() {
        assertEquals(
                List.of(window(5000, 7000), window(11_000, 14_000), window(16_500, 23_500)),
                baby(TRICERATOPS, 50));
    }

    @Test
    void theNightGrowsTheLongestAdultWindowAlsoWhenTheNapIsLongerThanIt() {
        SpeciesData.Behaviour shortSleeper =
                behaviour(
                        ActivityWindow.CATHEMERAL,
                        List.of(window(20_000, 22_500), window(6000, 8000)),
                        List.of());

        // Awake from 8,000 to 20,000, so the nap is round 14,000.
        assertEquals(
                List.of(window(6000, 8000), window(12_500, 15_500), window(18_500, 24_000)),
                baby(shortSleeper, 0));
    }

    @Test
    void ofTwoWindowsOfEqualLengthTheEarlierIsTheLongest() {
        SpeciesData.Behaviour evenSleeper =
                behaviour(
                        ActivityWindow.CATHEMERAL,
                        List.of(window(15_000, 18_000), window(3000, 6000)),
                        List.of());

        // Both times awake are 9,000 ticks long too: the one from 6,000 on has the nap.
        assertEquals(
                List.of(window(1500, 7500), window(9000, 12_000), window(15_000, 18_000)),
                baby(evenSleeper, 0));
    }

    @Test
    void aNapIsNoLongerThanTheTimeAwake() {
        SpeciesData.Behaviour longSleeper =
                behaviour(ActivityWindow.CATHEMERAL, List.of(window(1000, 23_000)), List.of());
        SpeciesData.Behaviour sleeper =
                behaviour(ActivityWindow.CATHEMERAL, List.of(window(0, 24_000)), List.of());

        assertEquals(
                List.of(window(0, 24_000)),
                SleepHours.of(longSleeper, 0, MAX_SHIFT_HOURS, false, true, NAP_TICKS, 0));
        assertEquals(List.of(window(0, 24_000)), baby(sleeper, 0), "it is never awake");
        assertEquals(List.of(), baby(neverSleeps(), 0), "it never sleeps");
    }

    // The clock.

    @Test
    void twoWindowsThatMeetAt24000AreOneSleep() {
        List<SleepWindow> windows = adult(DAY_ANIMAL, 25);

        assertEquals(100, SleepHours.ticksToBed(windows, 16_900, 0));
        assertEquals(0, SleepHours.ticksToBed(windows, 23_999, 0));
        assertEquals(0, SleepHours.ticksAwake(windows, 500, 0));
        assertEquals(1000, SleepHours.ticksAwake(windows, 2000, 0), "it got up at 1,000");
        // Its longest sleep starts at 17,000, and not at 0.
        assertEquals(
                List.of(window(0, 2500), window(7500, 10_500), window(15_500, 24_000)),
                baby(DAY_ANIMAL, 25));
    }

    @Test
    void anOffsetOf300MovesBedtimeBy300() {
        List<SleepWindow> windows = adult(DAY_ANIMAL, 0);

        assertFalse(SleepHours.sleeps(windows, 16_299, 300));
        assertTrue(SleepHours.sleeps(windows, 16_300, 300));
        assertTrue(SleepHours.sleeps(windows, 24_299, 300), "the next morning");
        assertFalse(SleepHours.sleeps(windows, 24_300, 300));
        assertTrue(SleepHours.sleeps(windows, 15_700, -300));
        assertFalse(SleepHours.sleeps(windows, 15_699, -300));
        assertEquals(300, SleepHours.ticksToBed(windows, 16_000, 300));
        assertEquals(700, SleepHours.ticksAwake(windows, 1000, 300));
    }

    @Test
    void aStartIsInsideAndAnEndIsOutside() {
        List<SleepWindow> windows = adult(TYRANNOSAURUS, 0);

        assertFalse(SleepHours.sleeps(windows, 6999, 0));
        assertTrue(SleepHours.sleeps(windows, 7000, 0));
        assertTrue(SleepHours.sleeps(windows, 8999, 0));
        assertFalse(SleepHours.sleeps(windows, 9000, 0));
        assertTrue(SleepHours.sleeps(windows, 10L * SleepWindow.DAY_TICKS + 16_000, 0));
        assertEquals(0, SleepHours.ticksAwake(windows, 9000, 0), "it gets up in this tick");
        assertEquals(1, SleepHours.ticksAwake(windows, 9001, 0));
    }

    @Test
    void ticksToBedIs2400AtTwoMinutesBeforeTheWindow() {
        assertEquals(2400, SleepHours.ticksToBed(adult(DAY_ANIMAL, 0), 13_600, 0));
        assertEquals(2400, SleepHours.ticksToBed(adult(TYRANNOSAURUS, 0), 4600, 0));
        assertEquals(SleepWindow.DAY_TICKS, SleepHours.ticksToBed(List.of(), 4600, 0));
        assertEquals(SleepWindow.DAY_TICKS, SleepHours.ticksAwake(List.of(), 4600, 0));
    }

    // The hours in which it eats and drinks.

    @Test
    void theNeedHoursMoveWithAFlippedAnimalAndWithAnOffsetAndNotWithAnUnchangedOne() {
        assertEquals(0, shiftOfDay(DAY_ANIMAL, adult(DAY_ANIMAL, 0)));
        assertEquals(0, shiftOfDay(TYRANNOSAURUS, adult(TYRANNOSAURUS, 0)));
        assertEquals(12_000, shiftOfDay(DAY_ANIMAL, flipped(DAY_ANIMAL, 0)));
        assertEquals(12_000, shiftOfDay(TYRANNOSAURUS, flipped(TYRANNOSAURUS, 0)));
        assertEquals(1000, shiftOfDay(DAY_ANIMAL, adult(DAY_ANIMAL, 25)));
        assertEquals(23_000, shiftOfDay(DAY_ANIMAL, adult(DAY_ANIMAL, -25)), "1,000 earlier");
        assertEquals(2000, shiftOfDay(TRICERATOPS, adult(TRICERATOPS, 50)));
        assertEquals(22_500, shiftOfDay(DAY_ANIMAL, baby(DAY_ANIMAL, 0)), "1,500 earlier");
        assertEquals(0, shiftOfDay(neverSleeps(), adult(DAY_ANIMAL, 0)));

        assertEquals(6000, SleepHours.needTime(6000, 0, 0));
        assertEquals(18_000, SleepHours.needTime(6000, 12_000, 0));
        assertEquals(6300, SleepHours.needTime(6000, 0, 300));
        assertEquals(23_900, SleepHours.needTime(200, 0, -300), "late in the same day");
        assertEquals(500, SleepHours.needTime(11_500, 12_000, 1000), "early in the same day");
    }

    private static int shiftOfDay(SpeciesData.Behaviour species, List<SleepWindow> own) {
        return SleepHours.shiftOfDay(SleepHours.ofSpecies(species), own);
    }

    private static List<SleepWindow> adult(SpeciesData.Behaviour species, double percent) {
        return SleepHours.of(
                species, percent, MAX_SHIFT_HOURS, false, false, NAP_TICKS, NIGHT_EXTRA_TICKS);
    }

    private static List<SleepWindow> flipped(SpeciesData.Behaviour species, double percent) {
        return SleepHours.of(
                species, percent, MAX_SHIFT_HOURS, true, false, NAP_TICKS, NIGHT_EXTRA_TICKS);
    }

    private static List<SleepWindow> baby(SpeciesData.Behaviour species, double percent) {
        return SleepHours.of(
                species, percent, MAX_SHIFT_HOURS, false, true, NAP_TICKS, NIGHT_EXTRA_TICKS);
    }

    private static SleepWindow window(int start, int end) {
        return new SleepWindow(start, end);
    }

    private static SpeciesData.Behaviour neverSleeps() {
        return behaviour(ActivityWindow.CATHEMERAL, List.of(), List.of());
    }

    /** The behaviour of a species with these windows; no other value counts here. */
    private static SpeciesData.Behaviour behaviour(
            ActivityWindow activity, List<SleepWindow> sleep, List<SleepWindow> shifted) {
        SpeciesData.Behaviour any = SpeciesData.FALLBACK.behaviour();
        return new SpeciesData.Behaviour(
                activity,
                sleep,
                shifted,
                any.callIntervalTicks(),
                any.stressThreshold(),
                any.fleeOrStand(),
                any.personalSpaceRadius(),
                any.intelligenceRatingMin(),
                any.intelligenceRatingMax(),
                any.defaultSpecialGene(),
                any.trackingRangeChunks(),
                any.followRange(),
                any.viewConeDegrees(),
                any.attackReach(),
                any.senses(),
                any.idle());
    }
}
