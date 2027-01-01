package net.dumbcode.projectnublar.api.dinosaur;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.jetbrains.annotations.Nullable;

/**
 * The sleep hours of one animal (F2.3): the sleep windows of its species, moved by its nocturnal
 * gene, by a flipped day and night, and by its age ({@link #of}).
 *
 * <p>All times are ticks of the day, 0 to 24,000. No window here goes past the end of the day: a
 * sleep over that time is two windows, one up to 24,000 and one from 0, and every method reads the
 * two as one sleep. The windows that {@link #of} gives are in the order of their starts, and no two
 * of them meet or overlap inside a day.
 *
 * <p>Each animal also has its own offset. It sleeps by the clock less that offset, so the methods
 * that take a clock take the offset too.
 */
public final class SleepHours {
    private static final int DAY_TICKS = SleepWindow.DAY_TICKS;

    private static final int TICKS_PER_HOUR = 1000;

    /** Midday, when the baby of a day animal is in the middle of its nap. */
    private static final int NOON = 6000;

    /** What a flipped day and night moves each window by. */
    private static final int FLIP_TICKS = DAY_TICKS / 2;

    /** From this percent of the nocturnal gene on, an animal takes other windows. */
    private static final double STEP_PERCENT = 50;

    /** What a day animal has, and what a night animal has. */
    private static final List<SleepWindow> ASLEEP_BY_NIGHT = List.of(SleepWindow.DIURNAL);

    private static final List<SleepWindow> ASLEEP_BY_DAY = List.of(SleepWindow.NOCTURNAL);

    private SleepHours() {
        throw new AssertionError("No SleepHours instances");
    }

    /** A time asleep or awake. It can go on after the end of the day that it starts in. */
    private record Span(int start, int length) {
        int end() {
            return this.start + this.length;
        }
    }

    // The windows.

    /**
     * Returns the sleep windows of a species: those of a day animal, those of a night animal or its
     * own {@code sleep_windows}.
     *
     * @param behaviour the {@code behaviour} block of its file
     */
    public static List<SleepWindow> ofSpecies(SpeciesData.Behaviour behaviour) {
        return switch (behaviour.activityWindow()) {
            case DIURNAL -> ASLEEP_BY_NIGHT;
            case NOCTURNAL -> ASLEEP_BY_DAY;
            case CATHEMERAL -> behaviour.sleepWindows();
        };
    }

    /**
     * Returns the sleep windows of an animal. The gene changes the windows of the species, a
     * flipped day and night moves what comes out, and the age comes last.
     *
     * <p>Below 50 % the gene moves every window by its share of the most hours: later for a
     * positive percent, earlier for a negative one. From 50 % on the animal takes one step: toward
     * the night from day animal to {@code shifted_sleep_windows}, or from the species' own windows
     * to those of a night animal; and the same way back toward the day. Where there is no step, the
     * windows move by the most hours.
     *
     * <p>A baby naps in the middle of its longest time awake, or round midday when it sleeps as a
     * day animal does, and its longest sleep starts earlier and ends later.
     *
     * @param behaviour the {@code behaviour} block of its species
     * @param nocturnalPercent the percent of its nocturnal gene, without the variation of the clone
     * @param maxShiftHours the most hours by which the gene moves a window
     * @param flipped whether its day and night are flipped
     * @param baby whether it is a baby
     * @param napTicks how long the nap of a baby is, at most its longest time awake
     * @param nightExtraTicks how much earlier the longest sleep of a baby starts, and how much
     *     later it ends
     * @return a new list, which cannot be changed
     */
    public static List<SleepWindow> of(
            SpeciesData.Behaviour behaviour,
            double nocturnalPercent,
            double maxShiftHours,
            boolean flipped,
            boolean baby,
            int napTicks,
            int nightExtraTicks) {
        List<SleepWindow> windows = withGene(behaviour, nocturnalPercent, maxShiftHours);
        if (flipped) {
            windows = moved(windows, FLIP_TICKS);
        }
        return List.copyOf(baby ? ofBaby(windows, napTicks, nightExtraTicks) : windows);
    }

    private static List<SleepWindow> withGene(
            SpeciesData.Behaviour behaviour, double percent, double maxShiftHours) {
        List<SleepWindow> step = List.of();
        if (percent >= STEP_PERCENT) {
            step = towardNight(behaviour);
        } else if (percent <= -STEP_PERCENT) {
            step = towardDay(behaviour);
        }
        if (!step.isEmpty()) {
            return merged(step);
        }
        double share = Math.clamp(percent / STEP_PERCENT, -1, 1);
        return moved(
                ofSpecies(behaviour), (int) Math.round(share * maxShiftHours * TICKS_PER_HOUR));
    }

    /** One step toward the life of a night animal; empty when there is none. */
    private static List<SleepWindow> towardNight(SpeciesData.Behaviour behaviour) {
        return switch (behaviour.activityWindow()) {
            case DIURNAL -> behaviour.shiftedSleepWindows();
            case CATHEMERAL -> ASLEEP_BY_DAY;
            case NOCTURNAL -> List.of();
        };
    }

    /** One step toward the life of a day animal; empty when there is none. */
    private static List<SleepWindow> towardDay(SpeciesData.Behaviour behaviour) {
        return switch (behaviour.activityWindow()) {
            case DIURNAL -> List.of();
            case CATHEMERAL -> ASLEEP_BY_NIGHT;
            case NOCTURNAL ->
                    behaviour.sleepWindows().isEmpty() ? ASLEEP_BY_NIGHT : behaviour.sleepWindows();
        };
    }

    private static List<SleepWindow> ofBaby(
            List<SleepWindow> adult, int napTicks, int nightExtraTicks) {
        List<Span> sleeps = sleepsOf(adult);
        Span night = longest(sleeps);
        Span awake = longest(timesAwake(sleeps));
        if (night == null || awake == null) {
            return adult;
        }
        int middle = adult.equals(ASLEEP_BY_NIGHT) ? NOON : awake.start + awake.length / 2;
        int nap = Math.min(napTicks, awake.length);

        List<SleepWindow> baby = new ArrayList<>(adult);
        addSleep(baby, middle - nap / 2, nap);
        addSleep(baby, night.start - nightExtraTicks, night.length + 2 * nightExtraTicks);
        return merged(baby);
    }

    private static List<SleepWindow> moved(List<SleepWindow> windows, int ticks) {
        List<SleepWindow> moved = new ArrayList<>();
        for (SleepWindow window : windows) {
            addSleep(moved, window.start() + ticks, window.end() - window.start());
        }
        return merged(moved);
    }

    /** Adds a sleep that can begin or end on another day, as one window or as two. */
    private static void addSleep(List<SleepWindow> windows, int start, int length) {
        if (length <= 0) {
            return;
        }
        int from = Math.floorMod(start, DAY_TICKS);
        int to = from + Math.min(length, DAY_TICKS);
        windows.add(new SleepWindow(from, Math.min(to, DAY_TICKS)));
        if (to > DAY_TICKS) {
            windows.add(new SleepWindow(0, to - DAY_TICKS));
        }
    }

    /** The windows in the order of their starts. Those that meet or overlap are one. */
    private static List<SleepWindow> merged(List<SleepWindow> windows) {
        List<SleepWindow> sorted = new ArrayList<>(windows);
        sorted.sort(Comparator.comparingInt(SleepWindow::start));
        List<SleepWindow> merged = new ArrayList<>(sorted.size());
        for (SleepWindow window : sorted) {
            SleepWindow last = merged.isEmpty() ? null : merged.getLast();
            if (last == null || window.start() > last.end()) {
                merged.add(window);
            } else {
                int end = Math.max(last.end(), window.end());
                merged.set(merged.size() - 1, new SleepWindow(last.start(), end));
            }
        }
        return merged;
    }

    // The times asleep and awake.

    /** Each sleep of a day, in the order of the starts. One over the end of the day is the last. */
    private static List<Span> sleepsOf(List<SleepWindow> windows) {
        List<Span> sleeps = new ArrayList<>();
        for (SleepWindow window : merged(windows)) {
            sleeps.add(new Span(window.start(), window.end() - window.start()));
        }
        if (sleeps.size() > 1
                && sleeps.getFirst().start == 0
                && sleeps.getLast().end() == DAY_TICKS) {
            Span morning = sleeps.removeFirst();
            Span evening = sleeps.removeLast();
            sleeps.add(new Span(evening.start, evening.length + morning.length));
        }
        return sleeps;
    }

    private static List<Span> timesAwake(List<Span> sleeps) {
        List<Span> awake = new ArrayList<>(sleeps.size());
        for (int i = 0; i < sleeps.size(); i++) {
            int from = sleeps.get(i).end();
            int to =
                    i + 1 < sleeps.size()
                            ? sleeps.get(i + 1).start
                            : sleeps.getFirst().start + DAY_TICKS;
            if (to > from) {
                awake.add(new Span(Math.floorMod(from, DAY_TICKS), to - from));
            }
        }
        return awake;
    }

    /**
     * The longest of them, of two as long the one that starts earlier in the day; null for none.
     */
    private static @Nullable Span longest(List<Span> spans) {
        Span longest = null;
        for (Span span : spans) {
            if (longest == null
                    || span.length > longest.length
                    || (span.length == longest.length && span.start < longest.start)) {
                longest = span;
            }
        }
        return longest;
    }

    // What a clock says. Each animal asks in many ticks, so these loops make no iterator.

    /**
     * Returns whether an animal sleeps at this time.
     *
     * @param windows its sleep windows
     * @param clock the overworld clock; any day, only the time of day counts
     * @param offsetTicks how much later than its windows it sleeps, or earlier when negative
     */
    public static boolean sleeps(List<SleepWindow> windows, long clock, int offsetTicks) {
        int dayTick = dayTick(clock, offsetTicks);
        for (int i = 0; i < windows.size(); i++) {
            if (windows.get(i).contains(dayTick)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Returns the ticks until an animal goes to sleep: 0 while it sleeps, and a whole day for one
     * with no window.
     *
     * @param windows its sleep windows
     * @param clock the overworld clock
     * @param offsetTicks how much later than its windows it sleeps, or earlier when negative
     */
    public static int ticksToBed(List<SleepWindow> windows, long clock, int offsetTicks) {
        if (sleeps(windows, clock, offsetTicks)) {
            return 0;
        }
        int dayTick = dayTick(clock, offsetTicks);
        int least = DAY_TICKS;
        for (int i = 0; i < windows.size(); i++) {
            least = Math.min(least, Math.floorMod(windows.get(i).start() - dayTick, DAY_TICKS));
        }
        return least;
    }

    /**
     * Returns the ticks since the last sleep of an animal ended: 0 while it sleeps, and a whole day
     * for one with no window.
     *
     * @param windows its sleep windows
     * @param clock the overworld clock
     * @param offsetTicks how much later than its windows it sleeps, or earlier when negative
     */
    public static int ticksAwake(List<SleepWindow> windows, long clock, int offsetTicks) {
        if (sleeps(windows, clock, offsetTicks)) {
            return 0;
        }
        int dayTick = dayTick(clock, offsetTicks);
        int least = DAY_TICKS;
        for (int i = 0; i < windows.size(); i++) {
            least = Math.min(least, Math.floorMod(dayTick - windows.get(i).end(), DAY_TICKS));
        }
        return least;
    }

    private static int dayTick(long clock, int offsetTicks) {
        return Math.floorMod(clock - offsetTicks, DAY_TICKS);
    }

    // The hours in which it eats and drinks.

    /**
     * Returns how much later than its species an animal starts its longest sleep, in ticks from 0
     * to 23,999: one that goes to bed 1,000 ticks earlier gives 23,000. 0 when one of the two has
     * no window.
     *
     * @param species the sleep windows of its species
     * @param own the sleep windows of the animal
     */
    public static int shiftOfDay(List<SleepWindow> species, List<SleepWindow> own) {
        Span usual = longest(sleepsOf(species));
        Span night = longest(sleepsOf(own));
        return usual == null || night == null
                ? 0
                : Math.floorMod(night.start - usual.start, DAY_TICKS);
    }

    /**
     * Returns when an animal gets hungry or thirsty, from such a time of its species: as much later
     * as it sleeps later. A time past the end of the day comes early in the same day.
     *
     * @param dayTick a time of day at which its species gets hungry or thirsty
     * @param shiftOfDay how much later its day is ({@link #shiftOfDay})
     * @param offsetTicks its own offset
     * @return a time of day, 0 to 23,999
     */
    public static int needTime(int dayTick, int shiftOfDay, int offsetTicks) {
        return Math.floorMod(dayTick + shiftOfDay + offsetTicks, DAY_TICKS);
    }
}
