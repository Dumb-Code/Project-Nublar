package net.dumbcode.projectnublar.clientgametest;

import java.util.Arrays;
import java.util.Locale;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

/**
 * What the server's ticks take over a time of any length, and what a player notices of it.
 *
 * <p>A client test lets the client wait for each tick of the server, so the real rate of the server
 * cannot be seen in it. This class writes down the length of every tick and plays them back at 20
 * ticks in a second, as the game does: a tick starts 50 ms after the start of the one before, or at
 * once when the server is late. From this come
 *
 * <ul>
 *   <li><b>ticks in a second</b>: 20 when the server keeps up;
 *   <li><b>longest wait of an action</b>: the time from the start of one tick to the end of the
 *       next. An action of a player that comes just after a tick has begun waits so long until the
 *       server has dealt with it, one that comes later waits less. It is 50 ms and one tick on a
 *       server that keeps up. It is worked out, not measured: the way over a network and the time
 *       to read the packets come on top.
 * </ul>
 */
final class ServerPace {
    private static final double TICK_MS = 50;
    private static final int FIRST_ROOM = 1024;

    private static boolean isRegistered;
    private static long startNanos;

    // Written on the server thread, read when no tick runs.
    private static double[] ticks = new double[FIRST_ROOM];
    private static volatile int count;

    private ServerPace() {
        throw new AssertionError("No ServerPace instances");
    }

    /**
     * Forgets the ticks so far. Client thread only: in a client test no tick of the server runs
     * beside the work of the client thread.
     */
    static void restart() {
        if (!isRegistered) {
            isRegistered = true;
            ServerTickEvents.START_SERVER_TICK.register(_ -> startNanos = System.nanoTime());
            ServerTickEvents.END_SERVER_TICK.register(_ -> add());
        }
        startNanos = 0;
        count = 0;
    }

    private static void add() {
        if (startNanos == 0) {
            return;
        }
        if (count == ticks.length) {
            ticks = Arrays.copyOf(ticks, 2 * count);
        }
        ticks[count] = (System.nanoTime() - startNanos) / 1.0E6;
        count++;
    }

    /** Returns how many ticks there were since {@link #restart}. */
    static int ticks() {
        return count;
    }

    /** Returns the longest tick since {@link #restart}, in milliseconds. */
    static double longest() {
        return Arrays.stream(ticks, 0, count).max().orElse(0);
    }

    /** Returns the numbers since {@link #restart} as a text for the log. */
    static String text() {
        double[] lengths = Arrays.copyOf(ticks, count);
        double[] waits = new double[Math.max(1, lengths.length - 1)];
        double start = 0;
        double end = 0;
        for (int tick = 0; tick < lengths.length; tick++) {
            double startBefore = start;
            start = Math.max(tick * TICK_MS, end);
            end = start + lengths[tick];
            if (tick > 0) {
                waits[tick - 1] = end - startBefore;
            }
        }
        long late = Arrays.stream(lengths).filter(length -> length > TICK_MS).count();
        double seconds = Math.max(end, lengths.length * TICK_MS) / 1000;
        return String.format(
                Locale.ROOT,
                "%d server ticks; ms as median / 95 %% / 99 %% / longest: tick %s, %d over 50 ms;"
                        + " at the pace of the game %.1f ticks in a second, longest wait of an action %s",
                lengths.length,
                times(lengths),
                late,
                lengths.length / seconds,
                times(waits));
    }

    private static String times(double[] values) {
        double[] sorted = values.clone();
        Arrays.sort(sorted);
        return String.format(
                Locale.ROOT,
                "%.1f / %.1f / %.1f / %.1f",
                share(sorted, 0.5),
                share(sorted, 0.95),
                share(sorted, 0.99),
                share(sorted, 1));
    }

    /** The smallest value that this share of all values does not pass. */
    private static double share(double[] sorted, double share) {
        return sorted[Math.max(0, (int) Math.ceil(sorted.length * share) - 1)];
    }
}
