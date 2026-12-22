package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.Codec;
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
 * {@link GrowthClock}: which part of a day-time change is a jump, what the save holds, and the
 * 8-byte packet that carries the skipped ticks to a client.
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

    @Test
    void theSaveHoldsTheSkippedTicksAndNothingElse() {
        Codec<GrowthClock> codec = GrowthClock.TYPE.codec();

        CompoundTag saved =
                (CompoundTag)
                        codec.encodeStart(NbtOps.INSTANCE, new GrowthClock(12_000)).getOrThrow();
        GrowthClock loaded = codec.parse(NbtOps.INSTANCE, saved).getOrThrow();

        assertEquals(Set.of("skipped_ticks"), saved.keySet());
        assertEquals(12_000, loaded.skippedTicks());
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
