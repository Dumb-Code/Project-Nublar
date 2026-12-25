package net.dumbcode.projectnublar.time;

import java.lang.ref.WeakReference;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Display time for the current client level. Client state is game-thread-only. Server reads use the
 * level's own time and never access the client state, also on an integrated server.
 */
public final class ClientClock {
    private static final CatchUpClock clock = new CatchUpClock();
    private static WeakReference<Level> current = new WeakReference<>(null);

    private ClientClock() {
        throw new AssertionError("No ClientClock instances");
    }

    /** Returns the time in ticks, including the part of the tick for this frame. */
    public static double now(Level level, float partialTick) {
        if (!level.isClientSide()) {
            return (double) level.getGameTime() + partialTick;
        }
        if (!current.refersTo(level)) {
            restart(level);
        }
        return clock.at(partialTick);
    }

    /** Returns the whole ticks of the displayed time. */
    public static long ticks(Level level, float partialTick) {
        return (long) now(level, partialTick);
    }

    /** Returns the fraction of the displayed tick. */
    public static float part(Level level, float partialTick) {
        return part(now(level, partialTick));
    }

    /** Returns the fraction from the same time sample as a pose's whole ticks. */
    public static float part(double now) {
        return (float) (now - (long) now);
    }

    /** Records the time packet on the client game thread before the level applies it. */
    public static void serverTime(Level level, long gameTime) {
        if (!current.refersTo(level)) {
            // The first packet can arrive before the first tick, while the level still reads zero.
            restart(level, gameTime);
            return;
        }
        clock.serverTime(gameTime);
    }

    /** Advances once at the end of a normal client tick. A null level means the world closed. */
    public static void clientTick(@Nullable Level level, boolean paused) {
        if (level == null) {
            current.clear();
            return;
        }
        if (paused || !level.tickRateManager().runsNormally()) {
            return;
        }
        if (!current.refersTo(level)) {
            restart(level);
        }
        clock.tick();
    }

    /** Starts at the client level's time after a world change or a GameTest time change. */
    public static void restart(Level level) {
        restart(level, level.getGameTime());
    }

    private static void restart(Level level, long gameTime) {
        current = new WeakReference<>(level);
        clock.restart(gameTime);
    }
}
