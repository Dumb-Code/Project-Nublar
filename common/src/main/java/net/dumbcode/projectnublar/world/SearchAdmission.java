package net.dumbcode.projectnublar.world;

import it.unimi.dsi.fastutil.objects.Object2LongLinkedOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2LongMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerLevel;
import org.jetbrains.annotations.Nullable;

/**
 * The gate for the path searches of the animals of one level (F2.2): it lets so many searches run
 * in one tick, and who asked first is served first. In game an animal that is refused keeps its
 * goal and gets its path some ticks later, and the game does not hitch when many animals want a
 * path at once.
 *
 * <p>An asker that is refused waits in the line. Its place belongs to it while it asks again: it is
 * lost when the last ask is more than {@value #SILENT_TICKS} ticks old.
 *
 * <p>Cost: an ask looks at no more askers than the gate has places in a tick, and each silent asker
 * leaves the line once. The server thread only.
 */
public final class SearchAdmission {
    /** An asker that says nothing for longer than this leaves the line. In ticks. */
    private static final int SILENT_TICKS = 20;

    /** The gates of the levels. A gate holds nothing of its level, so a closed level goes. */
    private static final Map<ServerLevel, SearchAdmission> OF_LEVELS = new WeakHashMap<>();

    /** The askers that wait, the first one first, each with the time of its last ask. */
    private final Object2LongLinkedOpenHashMap<UUID> line = new Object2LongLinkedOpenHashMap<>();

    private int perTick;
    private long tick = Long.MIN_VALUE;
    private int spent;

    /**
     * Makes a gate.
     *
     * @param perTick how many searches it lets run in one tick
     */
    public SearchAdmission(int perTick) {
        this.perTick = perTick;
    }

    /**
     * Returns the gate that each search of a level passes.
     *
     * @param level the level
     * @param perTick how many searches it lets run in this tick
     */
    public static SearchAdmission of(ServerLevel level, int perTick) {
        SearchAdmission gate =
                OF_LEVELS.computeIfAbsent(level, key -> new SearchAdmission(perTick));
        gate.perTick = perTick;
        return gate;
    }

    /**
     * Asks for one search. When there is a place for the asker, it is spent, and the search must
     * run in this tick. Else the asker waits in the line, from its first refusal on.
     *
     * @param asker the id of the animal
     * @param gameTime the game time now
     * @return whether the search may run now
     */
    public boolean admit(UUID asker, long gameTime) {
        this.beginTick(gameTime);
        if (this.line.containsKey(asker) && isSilent(this.line.getLong(asker), gameTime)) {
            this.line.removeLong(asker);
        }
        if (!this.hasPlace(asker, gameTime)) {
            // One that waits already keeps its place.
            this.line.put(asker, gameTime);
            return false;
        }
        this.line.removeLong(asker);
        this.spent++;
        return true;
    }

    /**
     * Asks for one search as {@link #admit} does, but a refused asker is not put into the line, so
     * it delays nobody. It comes after all that wait. A place that the same asker has in the line
     * for another search stays as it is.
     *
     * @return whether the search may run now
     */
    public boolean admitNoQueue(UUID asker, long gameTime) {
        this.beginTick(gameTime);
        if (!this.hasPlace(null, gameTime)) {
            return false;
        }
        this.spent++;
        return true;
    }

    /** Takes an asker out of the line: it gave its search up. No other asker moves. */
    public void withdraw(UUID asker) {
        this.line.removeLong(asker);
    }

    /** Begins a tick at the first ask in it: all places are free. */
    private void beginTick(long gameTime) {
        if (gameTime != this.tick) {
            this.tick = gameTime;
            this.spent = 0;
        }
    }

    private static boolean isSilent(long lastAsk, long gameTime) {
        return gameTime - lastAsk > SILENT_TICKS;
    }

    /**
     * Whether a place is left for an asker when each one before it in the line gets its own. An
     * asker that is null, or not in the line, comes after all of them.
     */
    private boolean hasPlace(@Nullable UUID asker, long gameTime) {
        int left = this.perTick - this.spent;
        Iterator<Object2LongMap.Entry<UUID>> waiting =
                this.line.object2LongEntrySet().fastIterator();
        while (left > 0 && waiting.hasNext()) {
            Object2LongMap.Entry<UUID> next = waiting.next();
            if (next.getKey().equals(asker)) {
                return true;
            }
            if (isSilent(next.getLongValue(), gameTime)) {
                waiting.remove();
            } else {
                left--;
            }
        }
        return left > 0;
    }
}
