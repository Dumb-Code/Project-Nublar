package net.dumbcode.projectnublar.machine.rule;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.ExtraCodecs;

/**
 * The clock of one machine run, as the server syncs it. An edge is a moment when the run starts,
 * stops or goes on again; the clock holds the game time of the last edge, the progress at that
 * edge, the run time and whether the progress advances after the edge. The client works out the
 * progress at any game time from these values, so the server sends a new clock only on an edge,
 * never on each tick.
 * <p>
 * Code-driven machine animation (the F1.4 door, the F1.7 print, the F1.8 arm and lid) uses the
 * same clock: the server sends a start time and flags, never an angle, and the client computes
 * the pose from the game time plus the partial tick.
 * <p>
 * The progress never passes the run time, also when {@code ticksAtEdge} is larger.
 *
 * @param edgeGameTime the game time of the last edge
 * @param ticksAtEdge  the progress at that edge in ticks, at least 0
 * @param runTimeTicks the ticks of the whole run, at least 0; 0 when no run is set
 * @param running      whether the progress advances with the game time after the edge
 */
public record RunClock(long edgeGameTime, int ticksAtEdge, int runTimeTicks, boolean running) {
    /** A clock with no run: no progress, a run time of 0, not running. */
    public static final RunClock STOPPED = new RunClock(0L, 0, 0, false);

    /** The save and sync form; a negative tick count is a decode error. */
    public static final Codec<RunClock> CODEC = RecordCodecBuilder.create(
            instance -> instance.group(
                    Codec.LONG.fieldOf("edge_game_time").forGetter(RunClock::edgeGameTime),
                    ExtraCodecs.NON_NEGATIVE_INT.fieldOf("ticks_at_edge")
                            .forGetter(RunClock::ticksAtEdge),
                    ExtraCodecs.NON_NEGATIVE_INT.fieldOf("run_time_ticks")
                            .forGetter(RunClock::runTimeTicks),
                    Codec.BOOL.fieldOf("running").forGetter(RunClock::running)
            ).apply(instance, RunClock::new));

    /**
     * Checks the tick counts.
     *
     * @throws IllegalArgumentException if {@code ticksAtEdge} or {@code runTimeTicks} is below 0
     */
    public RunClock {
        if (ticksAtEdge < 0 || runTimeTicks < 0) {
            throw new IllegalArgumentException("run clock with " + ticksAtEdge + " ticks at the"
                    + " edge and a run time of " + runTimeTicks + " ticks: a count is below 0");
        }
    }

    /**
     * Returns the progress at a game time. A running clock adds the game time since the edge; a
     * game time before the edge, as on a client that is a tick behind, gives the progress at the
     * edge. A clock that is not running stays at the progress of its edge.
     *
     * @param gameTime the level's game time
     * @return the progress in ticks, 0 to {@link #runTimeTicks}
     */
    public int ticksAt(long gameTime) {
        if (this.ticksAtEdge >= this.runTimeTicks) {
            return this.runTimeTicks;
        }
        long elapsed = gameTime - this.edgeGameTime;
        if (!this.running || elapsed <= 0) {
            return this.ticksAtEdge;
        }
        int remaining = this.runTimeTicks - this.ticksAtEdge;
        return elapsed >= remaining ? this.runTimeTicks : this.ticksAtEdge + (int) elapsed;
    }

    /**
     * Returns the share of the run that is done at a game time, as {@link #ticksAt} counts it,
     * plus the partial tick while the clock runs, for smooth bars and poses between ticks.
     *
     * @param gameTime    the level's game time
     * @param partialTick the part of the next tick that has passed, 0 to 1
     * @return the fraction, 0 to 1; 0 when the run time is 0
     */
    public float fractionAt(long gameTime, float partialTick) {
        if (this.runTimeTicks == 0) {
            return 0.0F;
        }
        double ticks = this.ticksAtEdge;
        if (this.running) {
            ticks += Math.max(0.0, (gameTime - this.edgeGameTime) + (double) partialTick);
        }
        return (float) (Math.min(ticks, this.runTimeTicks) / this.runTimeTicks);
    }
}
