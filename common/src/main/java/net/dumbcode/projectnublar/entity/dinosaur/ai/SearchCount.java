package net.dumbcode.projectnublar.entity.dinosaur.ai;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.world.entity.Mob;

/**
 * Counts the path searches of dinosaurs for the tests (F2.2). It is off in play: a search then
 * costs one flag test and keeps nothing.
 *
 * <p>Each run of the path finder is one search, so a walk with a second search near water counts
 * two. A request that runs no search counts nothing: the path in use given back, an animal in the
 * air, a climb or a jump. The server thread only.
 */
public final class SearchCount {
    /** The tests that count now. Tests of one environment run at the same time. */
    private static int users;

    private static final List<Search> counted = new ArrayList<>();

    private SearchCount() {
        throw new AssertionError("no instances");
    }

    /** How a search ended. */
    public enum Outcome {
        /** The path reaches the goal. */
        FOUND,
        /** The path leads on, but it does not reach the goal. */
        PARTIAL,
        /** The path does not reach the goal and holds only the place of the animal. */
        UNREACHABLE,
        /** No search ran, and the request is still open. It is never a failure. */
        REFUSED
    }

    /**
     * One counted search.
     *
     * @param animal the id of the animal that searched
     * @param gameTime the game time of the search, in ticks
     * @param outcome how it ended
     */
    public record Search(UUID animal, long gameTime, Outcome outcome) {}

    /**
     * Turns the count on or off for one test. Each {@code enable(true)} needs one {@code
     * enable(false)}: the count goes on while another test still uses it, and it is empty again
     * when the last one ends. So read {@link #searches} before you turn it off.
     *
     * <p>A test that fails leaves the count on. That costs memory only, because each test reads the
     * searches of its own animals.
     */
    public static void enable(boolean on) {
        users = Math.max(0, on ? users + 1 : users - 1);
        if (users == 0) {
            counted.clear();
        }
    }

    /**
     * Counts one search while the count is on.
     *
     * @param mob the animal that searched
     * @param gameTime the game time now
     * @param outcome how the search ended
     */
    public static void record(Mob mob, long gameTime, Outcome outcome) {
        if (users > 0) {
            add(mob.getUUID(), gameTime, outcome);
        }
    }

    /** Keeps one search. A unit test has no animal, so it calls this one. */
    static void add(UUID animal, long gameTime, Outcome outcome) {
        counted.add(new Search(animal, gameTime, outcome));
    }

    /**
     * Returns a copy of the searches of all animals since the count began, in the order in which
     * they ran. Other tests can count at the same time, so a test reads those of its own animals.
     */
    public static List<Search> searches() {
        return List.copyOf(counted);
    }
}
