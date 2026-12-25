package net.dumbcode.projectnublar.world;

import it.unimi.dsi.fastutil.longs.Long2ObjectRBTreeMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectSortedMap;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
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
 * <p>An asker that is refused gets a number and waits in the line of the gate that had no place. It
 * keeps its number for the lines of its other gates, and each line goes by the numbers. So two
 * askers stand in the same order in each line, and none waits for one that waits for it. A place in
 * the line belongs to an asker that asks again: it is lost when the last ask is more than {@value
 * #SILENT_TICKS} ticks old.
 *
 * <p>Cost: an ask looks at no more askers than the gate has places in a tick, and each silent asker
 * leaves the line once. The server thread only.
 */
public final class SearchAdmission {
    /** An asker that says nothing for longer than this leaves the line. In ticks. */
    private static final int SILENT_TICKS = 20;

    /** The gates of the levels. A gate holds nothing of its level, so a closed level goes. */
    private static final Map<ServerLevel, SearchAdmission> OF_LEVELS = new WeakHashMap<>();

    /** The number of the next asker that is refused, for the gates of all levels. */
    private static long nextNumber;

    private final int ticksBetweenGrants;

    /** The askers that wait. */
    private final Map<UUID, Place> places = new HashMap<>();

    /** The places that count in this tick, by their numbers: the first one first. */
    private final Long2ObjectSortedMap<Place> line = new Long2ObjectRBTreeMap<>();

    /** The places that count again in the next tick: another gate held their askers back. */
    private final List<Place> heldBack = new ArrayList<>();

    /** The time from which each asker waits for its next grant; empty for a gate with no wait. */
    private final Map<UUID, Long> waitStarts = new HashMap<>();

    private int perTick;
    private long tick = Long.MIN_VALUE;
    private int spent;

    /** A place in the line. */
    private static final class Place {
        private final UUID asker;
        private final long number;
        private long lastAsk;

        private Place(UUID asker, long number, long gameTime) {
            this.asker = asker;
            this.number = number;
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
     * of the first gate that had none, by the number of its first refusal.
     *
     * @param asker the id of the animal
     * @param gameTime the game time now
     * @param gates the gates of the search, in the order of asking
     * @return whether the search may run now
     */
    public static boolean admitAll(UUID asker, long gameTime, SearchAdmission... gates) {
        for (SearchAdmission gate : gates) {
            gate.beginTick(gameTime);
            gate.noteAsk(asker, gameTime);
        }
        for (SearchAdmission gate : gates) {
            if (!gate.hasPlaceInTurn(asker, gameTime)) {
                gate.waitInLine(asker, numberOf(asker, gates), gameTime);
                holdBack(asker, gate, gates);
                return false;
            }
        }
        for (SearchAdmission gate : gates) {
            gate.leaveLine(asker);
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
            gate.beginTick(gameTime);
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
            gate.leaveLine(asker);
        }
    }

    /**
     * Starts the wait of an asker for its next grant again, with or without a grant before. Until
     * the wait is over it has no place in the line.
     */
    public void restartWait(UUID asker, long gameTime) {
        this.leaveLine(asker);
        if (this.ticksBetweenGrants > 0) {
            this.waitStarts.put(Objects.requireNonNull(asker, "asker"), gameTime);
        }
    }

    /** Drops an asker that is gone: its place in the line and the time of its last grant. */
    public void forget(UUID asker) {
        this.leaveLine(asker);
        this.waitStarts.remove(asker);
    }

    /**
     * Begins a tick at the first ask in it: all places are free, and each one in the line counts.
     */
    private void beginTick(long gameTime) {
        if (gameTime == this.tick) {
            return;
        }
        this.tick = gameTime;
        this.spent = 0;
        for (Place place : this.heldBack) {
            if (this.places.get(place.asker) == place) {
                this.line.put(place.number, place);
            }
        }
        this.heldBack.clear();
    }

    /** An asker keeps its places while it asks, also where another gate holds it back. */
    private void noteAsk(UUID asker, long gameTime) {
        Place place = this.places.get(asker);
        if (place == null) {
            return;
        }
        if (place.isSilent(gameTime)) {
            this.leaveLine(asker);
        } else {
            place.lastAsk = gameTime;
        }
    }

    private void leaveLine(UUID asker) {
        Place place = this.places.remove(asker);
        if (place != null) {
            this.line.remove(place.number);
        }
    }

    /** Frees for this tick the places that an asker has in the lines of the other gates. */
    private static void holdBack(UUID asker, SearchAdmission refusing, SearchAdmission... gates) {
        for (SearchAdmission gate : gates) {
            Place place = gate == refusing ? null : gate.places.get(asker);
            if (place != null && gate.line.remove(place.number) != null) {
                gate.heldBack.add(place);
            }
        }
    }

    /** The number that an asker has in the line of one of the gates, or a new one. */
    private static long numberOf(UUID asker, SearchAdmission... gates) {
        for (SearchAdmission gate : gates) {
            Place place = gate.places.get(asker);
            if (place != null) {
                return place.number;
            }
        }
        return nextNumber++;
    }

    private void waitInLine(UUID asker, long number, long gameTime) {
        if (!this.waitsForNextGrant(asker, gameTime) && !this.places.containsKey(asker)) {
            Place place = new Place(asker, number, gameTime);
            this.places.put(asker, place);
            this.line.put(number, place);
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
        Place own = asker == null ? null : this.places.get(asker);
        int left = this.perTick - this.spent;
        Iterator<Place> waiting = this.line.values().iterator();
        while (left > 0 && waiting.hasNext()) {
            Place next = waiting.next();
            if (own != null && next.number >= own.number) {
                return true;
            }
            if (next.isSilent(gameTime)) {
                waiting.remove();
                this.places.remove(next.asker);
            } else {
                left--;
            }
        }
        return left > 0;
    }

    private void spend(UUID asker, long gameTime) {
        this.spent++;
        if (this.ticksBetweenGrants > 0) {
            this.waitStarts.put(asker, gameTime);
        }
    }
}
