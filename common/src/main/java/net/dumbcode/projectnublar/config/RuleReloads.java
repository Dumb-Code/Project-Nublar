package net.dumbcode.projectnublar.config;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Counts each load and reload of the server and common config files, species data and gene data.
 * Both loaders call {@link #changed} once per file event, even when the values stay the same. The
 * common file can load before the server file and the species data.
 *
 * <p>Each machine compares this count with its last rules check. A sleeping machine can then start
 * as soon as it has enough supplies under a new rule. The Sequencer also adds the count to its Edit
 * view version (D927).
 *
 * <p>Thread-safe: a config reload can come from the file watcher's thread, and the server thread
 * reads the count. The listeners run on the thread that calls {@link #changed}, after the count has
 * grown, in the order in which they were added.
 */
public final class RuleReloads {
    private static final AtomicInteger count = new AtomicInteger();
    private static final List<Runnable> listeners = new CopyOnWriteArrayList<>();

    private RuleReloads() {
        throw new AssertionError("No RuleReloads instances");
    }

    /** Returns the number of loads and reloads so far: 0 before the first one. */
    public static int count() {
        return count.get();
    }

    /** Counts one load or reload of the rules, then calls each listener ({@link #onChange}). */
    public static void changed() {
        count.incrementAndGet();
        for (Runnable listener : listeners) {
            listener.run();
        }
    }

    /**
     * Adds a listener that runs after each load or reload ({@link #changed}). Add it once, at
     * set-up: a listener stays for the whole game.
     *
     * @param listener runs on the thread that calls {@link #changed}
     * @throws NullPointerException if {@code listener} is null
     */
    public static void onChange(Runnable listener) {
        listeners.add(Objects.requireNonNull(listener, "listener"));
    }
}
