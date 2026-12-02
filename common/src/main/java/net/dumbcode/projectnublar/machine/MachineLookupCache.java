package net.dumbcode.projectnublar.machine;

import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.Nullable;

/**
 * Remembers the result of a recipe lookup per input item, so that a machine looks a recipe up
 * once per item and data load. A null result, an item with no recipe, is remembered too.
 * <p>
 * {@link #clearAll} empties every cache at once. The server data reload listener
 * {@code projectnublar:machine_lookup_cache} ({@link #reloadListener}) calls it on each data pack
 * load and each {@code /reload}. A cache empties itself at its next {@link #get} after that, so
 * nothing keeps a list of the caches.
 * <p>
 * A machine package keeps one cache per lookup in a static field, so that all its machines share
 * the results. A result may depend on the item and the data packs only.
 * <p>
 * Not thread-safe: {@link #get} is game-thread only. {@link #clearAll} may run on any thread.
 *
 * @param <R> the result of the lookup
 */
public final class MachineLookupCache<R> {
    /** Counts the calls of {@link #clearAll}; a cache filled at an older count is stale. */
    private static final AtomicInteger dataLoads = new AtomicInteger();
    /** The listener that clears every cache on a data pack load; it keeps no state. */
    private static final PreparableReloadListener RELOAD_LISTENER = new ClearOnReload();

    private final Reference2ObjectOpenHashMap<Item, R> results =
            new Reference2ObjectOpenHashMap<>();
    private int filledAtDataLoad = dataLoads.get();

    /**
     * Returns the lookup's result for the item. The first call for an item after a data load runs
     * the lookup and keeps its result, null included; later calls return the kept result. In
     * steady state it allocates nothing, so a work loop may call it, given a lookup function that
     * is made once and not at each call.
     *
     * @param input  the input item
     * @param lookup finds the result for an item; null when the item has none
     * @return the result, null when the item has none
     */
    public @Nullable R get(Item input, Function<Item, R> lookup) {
        Objects.requireNonNull(input, "input");
        Objects.requireNonNull(lookup, "lookup");
        int loads = dataLoads.get();
        if (this.filledAtDataLoad != loads) {
            this.results.clear();
            this.filledAtDataLoad = loads;
        }
        R result = this.results.get(input);
        if (result == null && !this.results.containsKey(input)) {
            result = lookup.apply(input);
            this.results.put(input, result);
        }
        return result;
    }

    /** Empties every lookup cache: each one runs its lookups again. Safe from any thread. */
    public static void clearAll() {
        dataLoads.incrementAndGet();
    }

    /**
     * Returns the count of {@link #clearAll} calls: it changes at each data pack load and each
     * {@code /reload}. A machine compares it with the count at its last rules check, so that an
     * idle machine checks its rules once after a reload. Safe from any thread.
     */
    static int dataLoadCount() {
        return dataLoads.get();
    }

    /**
     * Returns the server data reload listener that calls {@link #clearAll} on each data pack load
     * and each {@code /reload}. One instance serves every reload.
     */
    public static PreparableReloadListener reloadListener() {
        return RELOAD_LISTENER;
    }

    /** Clears every cache when the data packs load; a named class names it in the reload log. */
    private static final class ClearOnReload implements ResourceManagerReloadListener {
        @Override
        public void onResourceManagerReload(ResourceManager resourceManager) {
            clearAll();
        }
    }
}
