package net.dumbcode.projectnublar.config;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Counts the loads and reloads of the rules that a Sequencer's Edit tab reads (F1.5b Task 16,
 * D927): the server config file, the species data and the gene data. Each loader calls {@link
 * #changed} at each load and reload of the server file; {@code SpeciesRegistry.replace} and the
 * gene data load call it too. No value is compared: a reload is rare, and each one counts. The
 * count only grows, so a Sequencer adds it to its view version and keeps no "last seen" value. Each
 * machine compares it with the count at its last rules check, so that a changed server file also
 * reaches a machine that sleeps.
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
