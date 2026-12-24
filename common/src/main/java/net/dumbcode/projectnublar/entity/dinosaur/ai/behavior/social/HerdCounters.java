package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import java.util.Objects;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import org.jetbrains.annotations.Nullable;

/**
 * The read points of the herd code for the scale tests (F2.2). Nobody listens in play: each of the
 * three calls then tests one field and returns. The herd code calls them and knows no test class;
 * the collector of a test is the {@link Sink}. A later rewrite of a herd class keeps its calls. The
 * server thread only.
 */
public final class HerdCounters {
    private static @Nullable Sink sink;

    private HerdCounters() {
        throw new AssertionError("no instances");
    }

    /** Receives the counts of all herds of the server. */
    public interface Sink {
        /**
         * A member steers by a heading in this tick.
         *
         * @param member the member
         * @param headingAgeTicks 0 when the heading was evaluated in this tick, else the ticks
         *     since its evaluation
         */
        void steered(Dinosaur member, int headingAgeTicks);

        /**
         * A member was compared with other bodies.
         *
         * @param count the other bodies in one of the six questions of {@link HerdBodies}: crowder,
         *     blocker ahead, nearest ahead, any within, crowded by, inside
         */
        void bodyTests(int count);

        /**
         * A tick of the herd code is over. The call comes at the first herd work of a later tick.
         *
         * @param nanos the time that all herd code took in that tick
         */
        void herdTick(long nanos);
    }

    /**
     * Sets the one listener of the server.
     *
     * @param listener the listener, or null for none
     */
    public static void listen(@Nullable Sink listener) {
        sink = listener;
    }

    /**
     * Returns how many points the trail of this herd can hold. A scale test writes it into its
     * table; the game does not call it.
     *
     * @param herd the herd
     */
    public static int trailCapacity(DinoGroup herd) {
        Objects.requireNonNull(herd, "herd");
        return LeaderTrail.CAPACITY;
    }

    /** Call it once in each tick in which a member steers by a heading ({@link Sink#steered}). */
    static void steered(Dinosaur member, int headingAgeTicks) {
        if (sink != null) {
            sink.steered(member, headingAgeTicks);
        }
    }

    /** Call it once per question to the bodies of the herd ({@link Sink#bodyTests}). */
    static void bodyTests(int count) {
        if (sink != null) {
            sink.bodyTests(count);
        }
    }

    /** Call it once per tick with herd work, when the tick is over ({@link Sink#herdTick}). */
    static void herdTick(long nanos) {
        if (sink != null) {
            sink.herdTick(nanos);
        }
    }
}
