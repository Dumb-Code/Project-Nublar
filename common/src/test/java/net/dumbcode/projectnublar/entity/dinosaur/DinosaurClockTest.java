package net.dumbcode.projectnublar.entity.dinosaur;

import net.dumbcode.projectnublar.TestBootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The world day and the night of a world clock ({@link Dinosaur#dayOf(long)} and
 * {@link Dinosaur#isNightAt(long)}): an animal runs a new day when the day changes, and tells
 * night from day. The clock is a {@code long}. From 2^31 ticks on (about 3.4 years of server time,
 * or one {@code /time set}) it does not fit an {@code int}; the day and the night must still be
 * right there.
 */
class DinosaurClockTest {

    /** Ticks in a Minecraft day ({@code Dinosaur.DAY_LENGTH}). */
    private static final long DAY_LENGTH_TICKS = 24_000L;
    /** The first clock that does not fit an {@code int}: 2^31 ticks, time of day 11 648. */
    private static final long CLOCK_PAST_INT = 1L << 31;
    /** The world day of {@link #CLOCK_PAST_INT}. */
    private static final int DAY_PAST_INT = 89_478;
    /** The dawn after {@link #CLOCK_PAST_INT}. */
    private static final long NEXT_DAWN = (DAY_PAST_INT + 1L) * DAY_LENGTH_TICKS;
    /** One thousand ticks after {@link #CLOCK_PAST_INT}: time of day 12 648, a night. */
    private static final long EVENING_PAST_INT = CLOCK_PAST_INT + 1_000L;
    /** The dawn of world day 2^31, the first day whose number does not fit an {@code int}. */
    private static final long WRAP_DAWN = (1L << 31) * DAY_LENGTH_TICKS;
    /** The morning of world day 3, a clock that fits an {@code int}. */
    private static final long DAY_THREE_MORNING = 3 * DAY_LENGTH_TICKS + 1_000L;
    /** The last time of day that is not night, on day 3. */
    private static final long DAY_THREE_LAST_DAY_TICK = 3 * DAY_LENGTH_TICKS + 12_000L;

    /** The static calls load {@link Dinosaur}, which needs vanilla's registries. */
    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void aClockPastTheIntRangeGivesItsWorldDay() {
        assertEquals(DAY_PAST_INT, Dinosaur.dayOf(CLOCK_PAST_INT));
    }

    /** Before the fix a clock past the int range gave a new day on every tick. */
    @Test
    void theDayPastTheIntRangeChangesOnlyAtDawn() {
        assertEquals(DAY_PAST_INT, Dinosaur.dayOf(CLOCK_PAST_INT + 1));
        assertEquals(DAY_PAST_INT, Dinosaur.dayOf(NEXT_DAWN - 1));
        assertEquals(DAY_PAST_INT + 1, Dinosaur.dayOf(NEXT_DAWN));
    }

    @Test
    void aClockInTheIntRangeGivesItsWorldDay() {
        assertEquals(3, Dinosaur.dayOf(DAY_THREE_MORNING));
    }

    /**
     * The saved day count is an {@code int}: it wraps at the dawn of day 2^31, about 81 700 years
     * of server time. The day still changes at that dawn, so the wrap gives one new day, the
     * right one.
     */
    @Test
    void theDayCountWrapsAtDayTwoToTheThirtyOneAndStillChangesAtThatDawn() {
        assertEquals(Integer.MAX_VALUE, Dinosaur.dayOf(WRAP_DAWN - 1));
        assertEquals(Integer.MIN_VALUE, Dinosaur.dayOf(WRAP_DAWN));
    }

    @Test
    void anEveningPastTheIntRangeIsNight() {
        assertTrue(Dinosaur.isNightAt(EVENING_PAST_INT));
    }

    @Test
    void anAfternoonPastTheIntRangeIsNotNight() {
        assertFalse(Dinosaur.isNightAt(CLOCK_PAST_INT));
    }

    @Test
    void nightStartsAfterTimeOfDayTwelveThousand() {
        assertFalse(Dinosaur.isNightAt(DAY_THREE_LAST_DAY_TICK));
        assertTrue(Dinosaur.isNightAt(DAY_THREE_LAST_DAY_TICK + 1));
    }
}
