package net.dumbcode.projectnublar.time;

/** Keeps poses moving forward between server time packets. Game-thread only. */
final class CatchUpClock {
    private static final int MAX_AHEAD_TICKS = 10;
    private static final int PACKET_TICKS = 20;
    private static final int MAX_STEP = 2;

    /** Start value for the fewest normal client ticks needed to measure the server rate. */
    private static final int MIN_MEASURE_TICKS = 10;

    private long lastServerTime;
    private long ticksSinceLastPacket;
    private double rate;
    private double shown;
    private double step;
    private double lastReturned;

    CatchUpClock() {
        restart(0);
    }

    void restart(long gameTime) {
        lastServerTime = gameTime;
        ticksSinceLastPacket = 0;
        rate = 1;
        shown = gameTime;
        step = 1;
        lastReturned = Double.NEGATIVE_INFINITY;
    }

    void serverTime(long gameTime) {
        // The extra packet after a pause can repeat the time just one client tick later.
        if (ticksSinceLastPacket >= MIN_MEASURE_TICKS) {
            double elapsed = (double) gameTime - lastServerTime;
            rate = Math.clamp(elapsed / ticksSinceLastPacket, 0, 1);
        }
        lastServerTime = gameTime;
        ticksSinceLastPacket = 0;
    }

    void tick() {
        // Compare both clocks at the start of the tick. Equal clocks then advance by exactly one.
        double estimate = lastServerTime + Math.min(ticksSinceLastPacket * rate, PACKET_TICKS);
        double ahead = shown - estimate;
        step = Math.clamp(1 - ahead / MAX_AHEAD_TICKS, 0, MAX_STEP);
        if (ahead < -MAX_AHEAD_TICKS) {
            shown = estimate;
        }
        shown = Math.min(shown + step, limit());
        ticksSinceLastPacket++;
    }

    double at(float partialTick) {
        // A frozen frame can finish the tick. The first frame after it can have a smaller part.
        double frame = Math.min(shown + step * partialTick, limit());
        lastReturned = Math.max(lastReturned, frame);
        return lastReturned;
    }

    private double limit() {
        return (double) lastServerTime + PACKET_TICKS;
    }
}
