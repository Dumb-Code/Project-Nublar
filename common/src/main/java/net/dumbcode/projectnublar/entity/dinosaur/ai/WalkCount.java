package net.dumbcode.projectnublar.entity.dinosaur.ai;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/**
 * Counts the work of the walks of dinosaurs for the cost scene (F2.2), as {@link SearchCount} does
 * for the path searches. It is off in play: each place that counts costs one flag test then.
 *
 * <p>One test at a time reads it. The server thread only.
 */
public final class WalkCount {
    private static final List<Look> looks = new ArrayList<>();

    /** The tests that count now. A test that ended is only cleaned up when the next one runs. */
    private static int users;

    private static Work work = Work.NONE;
    private static int otherEntitySearches;

    /** The animal whose walk ticks now, and the work of this tick of it. */
    private static @Nullable EntityType<?> walker;

    private static long begunAt;
    private static int intervals;
    private static int playedTicks;
    private static int entitySearches;

    private WalkCount() {
        throw new AssertionError("no instances");
    }

    /**
     * The work of the walks of all animals in one tick of the server.
     *
     * @param walks how many animals ticked their walk
     * @param nanos the time of those walks, in nanoseconds
     * @param intervals the interval tests of their looks
     * @param mostIntervals the most interval tests of one animal
     * @param playedTicks the ticks of the curves that their looks played
     * @param boxes the movement boxes that they tested
     * @param entitySearches how often they asked the level for the entities in a box
     */
    public record Work(
            int walks,
            long nanos,
            int intervals,
            int mostIntervals,
            int playedTicks,
            long boxes,
            int entitySearches) {
        private static final Work NONE = new Work(0, 0, 0, 0, 0, 0, 0);
    }

    /**
     * A look that is over.
     *
     * @param species the type of the animal
     * @param ticks the ticks that it took
     * @param intervals its interval tests
     * @param boxes the movement boxes that it tested
     */
    public record Look(EntityType<?> species, int ticks, int intervals, long boxes) {}

    /**
     * Turns the count on or off for one test. Each {@code enable(true)} needs one {@code
     * enable(false)}. The count is empty again when the last test ends.
     */
    public static void enable(boolean on) {
        users = Math.max(0, on ? users + 1 : users - 1);
        if (users == 0) {
            walker = null;
            work = Work.NONE;
            otherEntitySearches = 0;
            looks.clear();
        }
    }

    /** Returns whether a test counts now. */
    public static boolean isOn() {
        return users > 0;
    }

    /** Begins the walk of one animal in this tick. Call it only while the count is on. */
    public static void begin(EntityType<?> species) {
        walker = species;
        intervals = 0;
        playedTicks = 0;
        entitySearches = 0;
        begunAt = System.nanoTime();
    }

    /**
     * Ends the walk of one animal in this tick.
     *
     * @param boxes how many movement boxes it tested
     */
    public static void end(long boxes) {
        long nanos = System.nanoTime() - begunAt;
        walker = null;
        work =
                new Work(
                        work.walks + 1,
                        work.nanos + nanos,
                        work.intervals + intervals,
                        Math.max(work.mostIntervals, intervals),
                        work.playedTicks + playedTicks,
                        work.boxes + boxes,
                        work.entitySearches + entitySearches);
    }

    /** Counts interval tests of a look. */
    public static void addIntervals(int count) {
        intervals += count;
    }

    /** Counts the ticks of a curve that a look played. */
    public static void addPlayedTicks(int count) {
        playedTicks += count;
    }

    /** Counts one search of the level for the entities in a box, while the count is on. */
    public static void addEntitySearch() {
        if (walker != null) {
            entitySearches++;
        } else if (users > 0) {
            otherEntitySearches++;
        }
    }

    /** Keeps the numbers of a look that is over, while the count is on. */
    public static void addLook(int ticks, int tests, long boxes) {
        if (walker != null) {
            looks.add(new Look(walker, ticks, tests, boxes));
        }
    }

    /** Returns the work since the last call. */
    public static Work takeWork() {
        Work taken = work;
        work = Work.NONE;
        return taken;
    }

    /**
     * Returns the entity searches since the last call that dinosaurs made outside their walks: the
     * steps of the move control, the path searches and the help for a stuck animal.
     */
    public static int takeOtherEntitySearches() {
        int taken = otherEntitySearches;
        otherEntitySearches = 0;
        return taken;
    }

    /** Returns the looks that ended since the last call. */
    public static List<Look> takeLooks() {
        List<Look> taken = List.copyOf(looks);
        looks.clear();
        return taken;
    }
}
