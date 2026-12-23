package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.netty.buffer.Unpooled;
import java.util.Set;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.network.s2c.GrowthClockPayload;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * {@link GrowthClock}: which part of a day-time change is a jump, the growing time, what the save
 * holds, and the 8-byte packet that carries the skipped ticks to a client.
 */
class GrowthClockTest {
    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void aNormalTickIsNoJump() {
        assertEquals(0, GrowthClock.jump(101, 100, 501, 500));
    }

    /** A night's sleep comes with the tick that the game time counts, or without one. */
    @Test
    void aSleepOfTwelveThousandTicksIsAJumpOfTwelveThousand() {
        assertEquals(11_999, GrowthClock.jump(12_100, 100, 501, 500));
        assertEquals(12_000, GrowthClock.jump(12_100, 100, 500, 500));
    }

    @Test
    void aBackwardJumpAddsNothing() {
        assertEquals(0, GrowthClock.jump(50, 100, 501, 500));
    }

    @Test
    void aStoppedDaylightCycleAddsNothing() {
        assertEquals(0, GrowthClock.jump(100, 100, 501, 500));
    }

    /**
     * A world whose day time is 12,000 ticks ahead of its game time loads with those ticks in the
     * save. The first tick must not add them again; it keeps the times that the next jump counts
     * from.
     */
    @Test
    void theFirstTickAfterALoadOnlyStoresTheTwoTimes() {
        GrowthClock loaded = new GrowthClock(12_000);

        assertFalse(loaded.addJump(36_000, 24_000));
        assertEquals(12_000, loaded.skippedTicks());
        assertFalse(loaded.isDirty(), "the first tick marked the clock for saving");

        assertFalse(loaded.addJump(36_001, 24_001));
        assertEquals(12_000, loaded.skippedTicks());

        assertTrue(loaded.addJump(48_002, 24_002));
        assertEquals(24_000, loaded.skippedTicks());
        assertTrue(loaded.isDirty(), "a jump did not mark the clock for saving");
    }

    @Test
    void thePayloadIsEightBytes() {
        GrowthClockPayload payload = new GrowthClockPayload(1_234_567_890_123L);
        RegistryFriendlyByteBuf buf =
                RegistryFriendlyByteBuf.decorator(RegistryAccess.EMPTY)
                        .apply(new FriendlyByteBuf(Unpooled.buffer()));

        GrowthClockPayload.STREAM_CODEC.encode(buf, payload);

        assertEquals(8, buf.readableBytes());
        assertEquals(payload, GrowthClockPayload.STREAM_CODEC.decode(buf));
    }

    /** The ages of the animals count in the growing time, so none gets older while it stands. */
    @Test
    void theGrowingTimeStandsStillWhileGrowthIsOff() {
        GrowthClock clock = new GrowthClock(0);

        assertEquals(1_000, clock.growingTime(1_000, true));
        assertEquals(1_200, clock.growingTime(1_200, false));
        assertEquals(1_200, clock.growingTime(6_200, false));
        assertEquals(1_200, clock.growingTime(6_200, true));
        assertEquals(1_700, clock.growingTime(6_700, true));

        assertEquals(1_800, clock.growingTime(6_800, false));
        assertEquals(1_800, clock.growingTime(9_900, true));
        assertEquals(1_900, clock.growingTime(10_000, true));
    }

    /** Saved with growth off, and loaded much later: with growth still off, and with it on. */
    @Test
    void theGrowingTimeStandsStillOverARestartWithGrowthOff() {
        GrowthClock clock = new GrowthClock(0);
        clock.growingTime(1_000, false);
        assertTrue(clock.isDirty(), "a change of the switch did not mark the clock for saving");
        CompoundTag saved = save(clock);

        assertEquals(Set.of("skipped_ticks", "off_since"), saved.keySet());
        assertEquals(1_000, load(saved).growingTime(50_000, false));
        assertEquals(1_000, load(saved).growingTime(50_000, true));
    }

    /** A restart with growth on again: the ticks with growth off stay out of the growing time. */
    @Test
    void theTicksWithGrowthOffComeBackAfterARestart() {
        GrowthClock clock = new GrowthClock(0);
        clock.growingTime(1_000, false);
        clock.growingTime(5_000, true);
        CompoundTag saved = save(clock);

        assertEquals(Set.of("skipped_ticks", "off_ticks"), saved.keySet());
        assertEquals(2_000, load(saved).growingTime(6_000, true));
        assertEquals(2_000, load(saved).growingTime(6_000, false));
    }

    private static CompoundTag save(GrowthClock clock) {
        return (CompoundTag)
                GrowthClock.TYPE.codec().encodeStart(NbtOps.INSTANCE, clock).getOrThrow();
    }

    private static GrowthClock load(CompoundTag saved) {
        return GrowthClock.TYPE.codec().parse(NbtOps.INSTANCE, saved).getOrThrow();
    }

    /** The save of a world in which growth was always on, and each older save. */
    @Test
    void theSaveHoldsTheSkippedTicksAndNothingElse() {
        CompoundTag saved = save(new GrowthClock(12_000));
        GrowthClock loaded = load(saved);

        assertEquals(Set.of("skipped_ticks"), saved.keySet());
        assertEquals(12_000, loaded.skippedTicks());
        assertEquals(500, loaded.growingTime(500, true));
        assertFalse(loaded.isDirty(), "a loaded clock is marked for saving");
    }

    @Test
    void aClientKeepsTheLastPayloadUntilItLeavesTheServer() {
        new GrowthClockPayload(12_000).handle();
        new GrowthClockPayload(24_000).handle();
        assertEquals(24_000, GrowthClock.syncedSkippedTicks());

        GrowthClock.clearSynced();
        assertEquals(0, GrowthClock.syncedSkippedTicks());
    }
}
