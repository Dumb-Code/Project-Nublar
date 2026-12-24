package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

/**
 * The one herd timer per server JVM, read by the debug stick. It also gives the herd time of each
 * finished tick to {@link HerdCounters}. Server thread only.
 */
public final class HerdTimings {

    private static final TickTimer TIMER = new TickTimer();
    /** The game tick of {@link #tickNanos}; {@link Long#MIN_VALUE} before the first record. */
    private static long currentTick = Long.MIN_VALUE;
    private static long tickNanos;

    private HerdTimings() {
    }

    /**
     * Adds the time of one piece of herd work. A tick has many of them (the move control, the
     * leading and the following of each animal), so the sum of a tick goes to {@link HerdCounters}
     * at the first call of a later one.
     */
    static void record(long gameTime, long nanos) {
        TIMER.add(gameTime, nanos);
        if (gameTime != currentTick) {
            if (currentTick != Long.MIN_VALUE) {
                HerdCounters.herdTick(tickNanos);
            }
            currentTick = gameTime;
            tickNanos = 0L;
        }
        tickNanos += nanos;
    }

    public static double averageMillis() {
        return TIMER.averageMillis();
    }

    public static double worstMillis() {
        return TIMER.worstMillis();
    }
}
