package net.dumbcode.projectnublar.gametest;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchCount;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HerdCounters;
import org.jetbrains.annotations.Nullable;

/**
 * The numbers of one scale scene (F2.2): it listens to {@link HerdCounters} and {@link SearchCount}
 * from {@link #start} to {@link #close}, and adds everything up per {@link Phase} over the whole
 * run. The listener and the herd timer are one per server, so a scene runs alone in its batch.
 *
 * <p>The scene calls {@link #endTick} once per game tick, after the animals ticked. The herd time
 * of a tick comes only with the first herd work of the next one, so the log keeps it for the phase
 * of the tick before. The time of the last tick never comes.
 */
final class HerdCounterLog implements HerdCounters.Sink, AutoCloseable {
    /** What the herd does, from what the scene measures itself. */
    enum Phase {
        /** On the way, with no member inside the corridor yet, or with all of them out of it. */
        JOURNEY,
        /** From the first member inside the corridor to the last member out of it. */
        CORRIDOR,
        /** From the end of the journey. */
        GRAZING
    }

    private static final String PREFIX = "[herd scale] ";
    private static final double NANOS_PER_MILLI = 1.0E6;

    private final List<Dinosaur> animals;
    private final Set<UUID> ids = new HashSet<>();

    /** Per animal, its own tick count at the end of the last tick. */
    private final int[] animalTicks;

    private final Map<Phase, Sums> sums = new EnumMap<>(Phase.class);

    /** The phase of each game tick, because the searches are read only at the end. */
    private final Long2ObjectOpenHashMap<Phase> phaseOfTick = new Long2ObjectOpenHashMap<>();

    private @Nullable Phase lastPhase;

    /** The searches of the scene's animals, in the order in which they ran, after the close. */
    private List<SearchCount.Search> searches = List.of();

    private int neverServed;

    /** What came in since the last {@link #endTick}. */
    private int evaluations;

    private long bodyTests;
    private int oldestHeading = Sums.NONE;
    private long nanos = Sums.NONE;

    private boolean open = true;

    private HerdCounterLog(List<Dinosaur> animals) {
        this.animals = List.copyOf(animals);
        this.animalTicks = new int[this.animals.size()];
        for (int i = 0; i < this.animalTicks.length; i++) {
            this.ids.add(this.animals.get(i).getUUID());
            this.animalTicks[i] = this.animals.get(i).tickCount;
        }
        for (Phase phase : Phase.values()) {
            this.sums.put(phase, new Sums());
        }
    }

    /**
     * Starts to listen. Call it in the tick in which the journey starts, after the animals ticked.
     *
     * @param animals all animals of the scene
     */
    static HerdCounterLog start(List<Dinosaur> animals) {
        HerdCounterLog log = new HerdCounterLog(animals);
        HerdCounters.listen(log);
        SearchCount.enable(true);
        return log;
    }

    @Override
    public void steered(Dinosaur member, int headingAgeTicks) {
        if (headingAgeTicks == 0) {
            this.evaluations++;
        }
        this.oldestHeading = Math.max(this.oldestHeading, headingAgeTicks);
    }

    @Override
    public void bodyTests(int count) {
        this.bodyTests += count;
    }

    @Override
    public void herdTick(long nanos) {
        this.nanos = nanos;
    }

    /**
     * Files what came in since the last call.
     *
     * @param gameTime the game time of the tick that is over
     * @param phase the phase of that tick
     * @return how many of the animals ticked in that tick
     */
    int endTick(long gameTime, Phase phase) {
        if (this.lastPhase != null && this.nanos >= 0) {
            this.sums.get(this.lastPhase).addHerdTime(this.nanos);
        }
        int ticked = this.countTicked();
        this.sums.get(phase).addTick(ticked, this.evaluations, this.bodyTests, this.oldestHeading);
        this.phaseOfTick.put(gameTime, phase);
        this.lastPhase = phase;
        this.evaluations = 0;
        this.bodyTests = 0L;
        this.oldestHeading = Sums.NONE;
        this.nanos = Sums.NONE;
        return ticked;
    }

    /** The animals that ticked since the last call. */
    private int countTicked() {
        int ticked = 0;
        for (int i = 0; i < this.animalTicks.length; i++) {
            int now = this.animals.get(i).tickCount;
            if (now != this.animalTicks[i]) {
                ticked++;
            }
            this.animalTicks[i] = now;
        }
        return ticked;
    }

    /** Reads the searches and stops listening. A second call does nothing. */
    @Override
    public void close() {
        if (!this.open) {
            return;
        }
        this.open = false;
        this.fileSearches(SearchCount.searches());
        HerdCounters.listen(null);
        SearchCount.enable(false);
    }

    /**
     * Files the searches of the scene's animals by phase. A wait goes from the first refused
     * request of an animal to its next search that ran, and belongs to the phase of that search.
     */
    private void fileSearches(List<SearchCount.Search> all) {
        List<SearchCount.Search> own = new ArrayList<>();
        Map<UUID, Long> refusedSince = new HashMap<>();
        for (SearchCount.Search search : all) {
            Phase phase = this.phaseOfTick.get(search.gameTime());
            if (phase == null || !this.ids.contains(search.animal())) {
                continue;
            }
            own.add(search);
            Sums at = this.sums.get(phase);
            at.searches.merge(search.outcome(), 1, Integer::sum);
            if (search.outcome() == SearchCount.Outcome.REFUSED) {
                refusedSince.putIfAbsent(search.animal(), search.gameTime());
                continue;
            }
            Long since = refusedSince.remove(search.animal());
            if (since != null) {
                at.longestWait = Math.max(at.longestWait, search.gameTime() - since);
            }
        }
        this.searches = List.copyOf(own);
        this.neverServed = refusedSince.size();
    }

    /**
     * Returns the most searches that these animals ran in one tick; a refused request ran none.
     * Call it after {@link #close}.
     */
    int mostSearchesInOneTick(Collection<UUID> of) {
        Set<UUID> wanted = Set.copyOf(of);
        Long2IntOpenHashMap perTick = new Long2IntOpenHashMap();
        int most = 0;
        for (SearchCount.Search search : this.searches) {
            if (search.outcome() != SearchCount.Outcome.REFUSED
                    && wanted.contains(search.animal())) {
                most = Math.max(most, perTick.addTo(search.gameTime(), 1) + 1);
            }
        }
        return most;
    }

    /** Returns the age of the oldest heading that a member steered by, in ticks; -1 with none. */
    int oldestHeading() {
        int oldest = Sums.NONE;
        for (Sums at : this.sums.values()) {
            oldest = Math.max(oldest, at.oldestHeading);
        }
        return oldest;
    }

    /**
     * Returns the read points that gave no number in the whole run. A herd that walks uses each of
     * them, so a name here means that the herd code lost its call. Call it after {@link #close}.
     */
    List<String> silentReadPoints() {
        boolean steered = false;
        boolean tested = false;
        boolean timed = false;
        for (Sums at : this.sums.values()) {
            steered |= at.evaluations > 0;
            tested |= at.bodyTests > 0;
            timed |= at.nanos > 0;
        }
        List<String> silent = new ArrayList<>();
        if (!steered) {
            silent.add("steering evaluations");
        }
        if (!tested) {
            silent.add("body tests");
        }
        if (!timed) {
            silent.add("herd time");
        }
        if (this.searches.isEmpty()) {
            silent.add("path searches");
        }
        return silent;
    }

    /** Writes the numbers of each phase, as rows of a table. Call it after {@link #close}. */
    void write(String scene) {
        writeLine(
                "| Scene | Phase | Ticks | Animals that ticked: mean, least"
                        + " | Steering evaluations per tick: mean, most | Body tests per tick: mean, most"
                        + " | Oldest heading, ticks | Searches: found, partial, unreachable, refused"
                        + " | Longest wait, ticks | Herd time, ms: sum, mean per tick, most |");
        this.sums.forEach((phase, at) -> writeLine("| " + scene + " | " + phase + at.row()));
        writeLine("Animals whose last request was refused and never served: " + this.neverServed);
    }

    /** Writes one line of the results, with the mark by which a log is searched. */
    static void writeLine(String line) {
        Constants.LOG.info("{}{}", PREFIX, line);
    }

    /** The sums of one phase. */
    private static final class Sums {
        /** No value: no member steered, no herd time came. */
        private static final int NONE = -1;

        private final Map<SearchCount.Outcome, Integer> searches =
                new EnumMap<>(SearchCount.Outcome.class);
        private long ticks;
        private long animals;
        private int fewestAnimals = Integer.MAX_VALUE;
        private long evaluations;
        private int mostEvaluations;
        private long bodyTests;
        private long mostBodyTests;
        private int oldestHeading = NONE;
        private long longestWait;
        private long timedTicks;
        private long nanos;
        private long mostNanos;

        private void addTick(int ticked, int evaluated, long tested, int oldest) {
            this.ticks++;
            this.animals += ticked;
            this.fewestAnimals = Math.min(this.fewestAnimals, ticked);
            this.evaluations += evaluated;
            this.mostEvaluations = Math.max(this.mostEvaluations, evaluated);
            this.bodyTests += tested;
            this.mostBodyTests = Math.max(this.mostBodyTests, tested);
            this.oldestHeading = Math.max(this.oldestHeading, oldest);
        }

        private void addHerdTime(long tickNanos) {
            this.timedTicks++;
            this.nanos += tickNanos;
            this.mostNanos = Math.max(this.mostNanos, tickNanos);
        }

        private int searches(SearchCount.Outcome outcome) {
            return this.searches.getOrDefault(outcome, 0);
        }

        private String row() {
            if (this.ticks == 0) {
                return " | 0 | - | - | - | - | - | - | - |";
            }
            return String.format(
                    Locale.ROOT,
                    " | %d | %.1f, %d | %.2f, %d | %.1f, %d | %s | %d, %d, %d, %d | %d"
                            + " | %.1f, %.3f, %.3f |",
                    this.ticks,
                    (double) this.animals / this.ticks,
                    this.fewestAnimals,
                    (double) this.evaluations / this.ticks,
                    this.mostEvaluations,
                    (double) this.bodyTests / this.ticks,
                    this.mostBodyTests,
                    this.oldestHeading == NONE ? "-" : String.valueOf(this.oldestHeading),
                    this.searches(SearchCount.Outcome.FOUND),
                    this.searches(SearchCount.Outcome.PARTIAL),
                    this.searches(SearchCount.Outcome.UNREACHABLE),
                    this.searches(SearchCount.Outcome.REFUSED),
                    this.longestWait,
                    this.nanos / NANOS_PER_MILLI,
                    this.timedTicks == 0 ? 0.0 : this.nanos / NANOS_PER_MILLI / this.timedTicks,
                    this.mostNanos / NANOS_PER_MILLI);
        }
    }
}
