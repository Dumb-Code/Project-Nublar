package net.dumbcode.projectnublar.world;

import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerLevel;
import org.jetbrains.annotations.Nullable;

/**
 * One gate for the path searches of animals (F2.2): it lets so many searches run in one tick, and
 * who asked first is served first. In game an animal that is refused keeps its goal and gets its
 * path some ticks later, and the game does not hitch when many animals want a path at once.
 *
 * <p>A search can have more than one gate, such as the one of its herd and the one of its level.
 * {@link #admitAll} asks them together, and a place of each is spent only when every gate has one.
 *
 * <p>An asker that is refused waits in the line of the gate that had no place, and there it comes
 * before each later asker. A place in the line belongs to an asker that asks again: it is lost when
 * the last ask is more than {@value #SILENT_TICKS} ticks old.
 *
 * <p>Cost: an ask looks at no more askers than the gate has places in a tick, and each silent asker
 * leaves the line once. The server thread only.
 */
public final class SearchAdmission {
    /** An asker that says nothing for longer than this leaves the line. In ticks. */
    private static final int SILENT_TICKS = 20;

    /** The gates of the levels. A gate holds nothing of its level, so a closed level goes. */
    private static final Map<ServerLevel, SearchAdmission> OF_LEVELS = new WeakHashMap<>();

    private final int ticksBetweenGrants;

    /** The askers that wait, the first one first. */
    private final Map<UUID, Place> line = new LinkedHashMap<>();

    /** The time from which each asker waits for its next grant; empty for a gate with no wait. */
    private final Map<UUID, Long> waitStarts = new HashMap<>();

    private int perTick;
    private long tick = Long.MIN_VALUE;
    private int spent;

    /** A place in the line. */
    private static final class Place {
        private long lastAsk;

        /** The last tick in which another gate held the asker back: then the place counts not. */
        private long heldBackAt = Long.MIN_VALUE;

        private Place(long gameTime) {
            this.lastAsk = gameTime;
        }

        private boolean isSilent(long gameTime) {
            return gameTime - this.lastAsk > SILENT_TICKS;
        }
    }

    /**
     * Makes a gate.
     *
     * @param perTick how many searches it lets run in one tick
     * @param ticksBetweenGrantsOfOneAsker how long an asker waits after a grant for its next one; 0
     *     for no wait
     */
    public SearchAdmission(int perTick, int ticksBetweenGrantsOfOneAsker) {
        this.perTick = perTick;
        this.ticksBetweenGrants = ticksBetweenGrantsOfOneAsker;
    }

    /**
     * Returns the gate that each search of a level passes.
     *
     * @param level the level
     * @param perTick how many searches it lets run in this tick
     */
    public static SearchAdmission of(ServerLevel level, int perTick) {
        SearchAdmission gate =
                OF_LEVELS.computeIfAbsent(level, key -> new SearchAdmission(perTick, 0));
        gate.perTick = perTick;
        return gate;
    }

    /**
     * Asks for one search. When each gate has a place for the asker, one place of each is spent,
     * and the search must run in this tick. Else no place is spent, and the asker waits in the line
     * of the first gate that had none.
     *
     * @param asker the id of the animal
     * @param gameTime the game time now
     * @param gates the gates of the search, in the order of asking
     * @return whether the search may run now
     */
    public static boolean admitAll(UUID asker, long gameTime, SearchAdmission... gates) {
        for (SearchAdmission gate : gates) {
            gate.noteAsk(asker, gameTime);
        }
        for (SearchAdmission gate : gates) {
            if (!gate.hasPlaceInTurn(asker, gameTime)) {
                holdBack(asker, gameTime, gate, gates);
                gate.waitInLine(asker, gameTime);
                return false;
            }
        }
        for (SearchAdmission gate : gates) {
            gate.line.remove(asker);
            gate.spend(asker, gameTime);
        }
        return true;
    }

    /**
     * Asks for one search as {@link #admitAll} does, but a refused asker is put into no line, so it
     * delays nobody. It comes after all that wait. A place that the same asker has in a line for
     * another search stays as it is.
     *
     * @return whether the search may run now
     */
    public static boolean admitNoQueue(UUID asker, long gameTime, SearchAdmission... gates) {
        for (SearchAdmission gate : gates) {
            if (!gate.hasPlaceForNewcomer(asker, gameTime)) {
                return false;
            }
        }
        for (SearchAdmission gate : gates) {
            gate.spend(asker, gameTime);
        }
        return true;
    }

    /**
     * Takes an asker out of each line: it gave its search up. The time of its last grant stays, and
     * no other asker moves.
     */
    public static void withdraw(UUID asker, SearchAdmission... gates) {
        for (SearchAdmission gate : gates) {
            gate.line.remove(asker);
        }
    }

    /**
     * Starts the wait of an asker for its next grant again, with or without a grant before. Until
     * the wait is over it has no place in the line.
     */
    public void restartWait(UUID asker, long gameTime) {
        this.line.remove(asker);
        if (this.ticksBetweenGrants > 0) {
            this.waitStarts.put(Objects.requireNonNull(asker, "asker"), gameTime);
        }
    }

    /** Drops an asker that is gone: its place in the line and the time of its last grant. */
    public void forget(UUID asker) {
        this.line.remove(asker);
        this.waitStarts.remove(asker);
    }

    /** An asker keeps its places while it asks, also where another gate holds it back. */
    private void noteAsk(UUID asker, long gameTime) {
        Place place = this.line.get(asker);
        if (place == null) {
            return;
        }
        if (place.isSilent(gameTime)) {
            this.line.remove(asker);
        } else {
            place.lastAsk = gameTime;
        }
    }

    /** Frees for this tick the places that an asker has in the lines of the other gates. */
    private static void holdBack(
            UUID asker, long gameTime, SearchAdmission refusing, SearchAdmission... gates) {
        for (SearchAdmission gate : gates) {
            Place place = gate == refusing ? null : gate.line.get(asker);
            if (place != null) {
                place.heldBackAt = gameTime;
            }
        }
    }

    private void waitInLine(UUID asker, long gameTime) {
        if (!this.waitsForNextGrant(asker, gameTime)) {
            this.line.computeIfAbsent(asker, key -> new Place(gameTime));
        }
    }

    private boolean waitsForNextGrant(UUID asker, long gameTime) {
        Long start = this.waitStarts.get(asker);
        return start != null && gameTime - start < this.ticksBetweenGrants;
    }

    private boolean hasPlaceInTurn(UUID asker, long gameTime) {
        return !this.waitsForNextGrant(asker, gameTime) && this.hasPlace(asker, gameTime);
    }

    private boolean hasPlaceForNewcomer(UUID asker, long gameTime) {
        return !this.waitsForNextGrant(asker, gameTime) && this.hasPlace(null, gameTime);
    }

    /**
     * Whether a place is left for an asker when each one before it in the line gets its own. An
     * asker that is null, or not in the line, comes after all of them.
     */
    private boolean hasPlace(@Nullable UUID asker, long gameTime) {
        int left = this.perTick - this.spentIn(gameTime);
        Iterator<Map.Entry<UUID, Place>> waiting = this.line.entrySet().iterator();
        while (left > 0 && waiting.hasNext()) {
            Map.Entry<UUID, Place> next = waiting.next();
            Place place = next.getValue();
            if (place.isSilent(gameTime)) {
                waiting.remove();
            } else if (next.getKey().equals(asker)) {
                return true;
            } else if (place.heldBackAt != gameTime) {
                left--;
            }
        }
        return left > 0;
    }

    private int spentIn(long gameTime) {
        if (gameTime != this.tick) {
            this.tick = gameTime;
            this.spent = 0;
        }
        return this.spent;
    }

    private void spend(UUID asker, long gameTime) {
        this.spent = this.spentIn(gameTime) + 1;
        if (this.ticksBetweenGrants > 0) {
            this.waitStarts.put(asker, gameTime);
        }
    }
}
