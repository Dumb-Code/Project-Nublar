package net.dumbcode.projectnublar.clientgametest;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Counts how often the game builds a chunk section for drawing. The night scene of the vehicles
 * reads from it what the real light of the headlights costs: the same drive with the light and
 * without it, and the difference is the light's own share. {@code SectionCompileCountMixin} counts;
 * outside that scene it only asks {@link #on}.
 *
 * <p>Thread-safe: the game builds sections on several threads at once.
 */
public final class CompileCount {
    /** Whether builds are counted. A build that has started before this is on does not count. */
    public static volatile boolean on;

    /** The counted builds that are finished. */
    public static final AtomicInteger done = new AtomicInteger();

    /** The counted builds that have started and are not finished. */
    public static final AtomicInteger running = new AtomicInteger();

    private CompileCount() {
        throw new AssertionError("No instances");
    }
}
