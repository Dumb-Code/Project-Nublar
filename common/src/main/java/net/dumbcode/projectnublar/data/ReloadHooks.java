package net.dumbcode.projectnublar.data;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.core.HolderLookup;

/**
 * What the mod does once after each server data load: at the start of a server and after a {@code
 * /reload}. Each loader calls {@link #afterDataLoad} from its server-side tags event, when every
 * reload listener has run and the tags are bound. It runs once per load, also on a server with no
 * player; the sync to the players is apart from it and runs per player.
 *
 * <p>Thread-safe: in single player the first load runs on the client's main thread, and a {@code
 * /reload} runs on the server thread.
 */
public final class ReloadHooks {
    private static final AtomicInteger runs = new AtomicInteger();

    private ReloadHooks() {
        throw new AssertionError("No ReloadHooks instances");
    }

    /**
     * Runs the work that follows a successful data load.
     *
     * @param registries the registries of the load, with their tags bound
     */
    public static void afterDataLoad(HolderLookup.Provider registries) {
        Objects.requireNonNull(registries, "registries");
        runs.incrementAndGet();
        ReferenceReport.afterReload();
        CladeResolution.rebuild(registries);
    }

    /** Returns how many data loads this game has finished; for tests. */
    public static int runs() {
        return runs.get();
    }
}
