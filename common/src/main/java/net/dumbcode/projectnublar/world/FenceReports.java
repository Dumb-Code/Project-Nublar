package net.dumbcode.projectnublar.world;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/**
 * The changes of a level that no block update tells (F2.2): a wire that is strung, cut or repaired,
 * and the power of a fence. The block stays the same then, so the game notices nothing. In game an
 * animal that walks round a fence comes through the gap when a wire is cut in front of it.
 *
 * <p>A block class reports the places of such a change ({@link #report}). Once per tick, at the end
 * of the level's tick, each listener gets all places since the last time, each of them once. A
 * change that comes after that, such as the one of a player, is told one tick later.
 *
 * <p>A load of a chunk is no change: nobody reports it. The server thread only, but {@link #listen}
 * may run on any thread.
 */
public final class FenceReports {
    /** The places of each level that wait. A closed level goes with its places. */
    private static final Map<ServerLevel, Set<BlockPos>> WAITING = new WeakHashMap<>();

    private static final List<BiConsumer<ServerLevel, Collection<BlockPos>>> LISTENERS =
            new CopyOnWriteArrayList<>();

    static {
        LevelWork.everyTick(FenceReports::handOut);
    }

    private FenceReports() {
        throw new AssertionError("no instances");
    }

    /**
     * Reports a place where a wire, a post or its power changed.
     *
     * @param level the level
     * @param pos the block; it needs not be loaded
     */
    public static void report(ServerLevel level, BlockPos pos) {
        WAITING.computeIfAbsent(level, key -> new LinkedHashSet<>()).add(pos.immutable());
    }

    /** Returns whether places of a level wait: the listeners get them at the end of its tick. */
    public static boolean areWaiting(ServerLevel level) {
        return WAITING.containsKey(level);
    }

    /**
     * Adds a listener. It gets a level and the places that changed there, in the order of the
     * reports; it cannot change them. It is called at most once per tick and level, and never with
     * no place. It is never taken away, so a class calls this once, in its static initialiser.
     */
    public static void listen(BiConsumer<ServerLevel, Collection<BlockPos>> listener) {
        LISTENERS.add(Objects.requireNonNull(listener, "listener"));
    }

    private static void handOut(ServerLevel level) {
        // The places go first: what a listener reports itself is told in the next tick.
        Set<BlockPos> places = WAITING.remove(level);
        if (places == null) {
            return;
        }
        Collection<BlockPos> told = Collections.unmodifiableSet(places);
        for (BiConsumer<ServerLevel, Collection<BlockPos>> listener : LISTENERS) {
            listener.accept(level, told);
        }
    }
}
