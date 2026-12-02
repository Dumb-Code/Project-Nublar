package net.dumbcode.projectnublar.machine.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import net.dumbcode.projectnublar.TestBootstrap;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The run clock: progress from game time, synced as an edge time and flags. */
class RunClockTest {
    private static final float TOLERANCE = 1.0E-6F;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void aStoppedClockDoesNotAdvance() {
        RunClock paused = new RunClock(100L, 40, 200, false);

        assertEquals(40, paused.ticksAt(100L));
        assertEquals(40, paused.ticksAt(10_000L));
        assertEquals(0.2F, paused.fractionAt(10_000L, 0.5F), TOLERANCE);

        assertEquals(0, RunClock.STOPPED.ticksAt(5000L));
        assertEquals(0.0F, RunClock.STOPPED.fractionAt(5000L, 0.5F));
    }

    @Test
    void aRunningClockAddsGameTime() {
        RunClock running = new RunClock(100L, 40, 200, true);

        assertEquals(100, running.ticksAt(160L));
        assertEquals(100.5F / 200, running.fractionAt(160L, 0.5F), TOLERANCE);
    }

    /** A client whose game time is still behind the server's edge shows the edge. */
    @Test
    void aClockBeforeItsEdgeShowsTheEdge() {
        RunClock running = new RunClock(100L, 40, 200, true);

        assertEquals(40, running.ticksAt(90L));
        assertEquals(0.2F, running.fractionAt(90L, 0.5F), TOLERANCE);
    }

    @Test
    void itNeverPassesTheRunTime() {
        RunClock running = new RunClock(100L, 40, 200, true);

        assertEquals(200, running.ticksAt(260L));
        assertEquals(200, running.ticksAt(1_000_000L));
        assertEquals(200, running.ticksAt(Long.MAX_VALUE));
        assertEquals(1.0F, running.fractionAt(260L, 0.9F));
        assertEquals(1.0F, running.fractionAt(1_000_000L, 0.9F));
        assertEquals(200, new RunClock(100L, 300, 200, false).ticksAt(100L));
    }

    @Test
    void codecRoundTrip() {
        RunClock clock = new RunClock(123_456_789_012L, 40, 36_000, true);

        Tag saved = RunClock.CODEC.encodeStart(NbtOps.INSTANCE, clock).getOrThrow();
        assertEquals(clock, RunClock.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow());
        assertEquals(RunClock.STOPPED, RunClock.CODEC.parse(NbtOps.INSTANCE,
                RunClock.CODEC.encodeStart(NbtOps.INSTANCE, RunClock.STOPPED).getOrThrow())
                .getOrThrow());
    }

    /** A broken save is a codec error, not an exception, so the block entity can recover. */
    @Test
    void aNegativeTickCountIsRefused() {
        DataResult<RunClock> result = RunClock.CODEC.parse(JsonOps.INSTANCE,
                JsonParser.parseString("{\"edge_game_time\": 0, \"ticks_at_edge\": -1,"
                        + " \"run_time_ticks\": 10, \"running\": false}"));
        assertTrue(result.error().isPresent(), "a negative tick count must not load");

        assertThrows(IllegalArgumentException.class, () -> new RunClock(0L, -1, 10, false));
        assertThrows(IllegalArgumentException.class, () -> new RunClock(0L, 0, -10, false));
    }
}
