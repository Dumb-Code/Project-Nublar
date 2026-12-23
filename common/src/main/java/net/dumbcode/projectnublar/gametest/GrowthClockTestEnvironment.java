package net.dumbcode.projectnublar.gametest;

import com.mojang.serialization.MapCodec;
import net.dumbcode.projectnublar.api.dinosaur.GrowthClock;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.server.level.ServerLevel;

/**
 * The GameTest environment of a test that changes the day time or the {@link GrowthClock} ({@code
 * projectnublar:growth_clock}). Its setup keeps the day time, the skipped ticks and the ticks with
 * growth off; its teardown puts them back when the batch ends, whether the batch's test passed,
 * failed, timed out or was stopped. So a moved clock never reaches another batch.
 *
 * <p>{@code ModGameTestProvider} gives each such test an environment of this type under its own
 * key, so no other test runs beside it. Each environment needs its own instance, because a registry
 * refuses one value under two keys; so this is a class and no record, whose instances would be
 * equal. {@link GameTestInit} registers its type.
 */
public final class GrowthClockTestEnvironment
        implements TestEnvironmentDefinition<GrowthClockTestEnvironment.Start> {
    /** The codec of the type {@code projectnublar:growth_clock}; it has no settings. */
    static final MapCodec<GrowthClockTestEnvironment> CODEC =
            MapCodec.unit(GrowthClockTestEnvironment::new);

    /** Makes a growth clock environment definition; it has no settings. */
    public GrowthClockTestEnvironment() {}

    /** Returns the values at the start of the batch; it moves no clock. */
    @Override
    public Start setup(ServerLevel level) {
        return new Start(
                level.getOverworldClockTime(),
                GrowthClock.get(level.getServer()).skippedTicks(),
                GrowthClock.now(level) - GrowthClock.growingTime(level));
    }

    /**
     * Puts the day time back, then the growth clock. In this order the clock keeps the day time of
     * the start as its last look, so the way back is no jump.
     */
    @Override
    public void teardown(ServerLevel level, Start start) {
        level.getServer()
                .clockManager()
                .setTotalTicks(GrowthClockGameTests.overworldClock(level), start.dayTime());
        GrowthClock.get(level.getServer()).restoreForTest(start.skippedTicks(), start.offTicks());
    }

    @Override
    public MapCodec<GrowthClockTestEnvironment> codec() {
        return CODEC;
    }

    /**
     * The values at the start of a batch.
     *
     * @param dayTime the total ticks of the overworld's clock
     * @param skippedTicks the skipped ticks of the growth clock
     * @param offTicks the ticks of the growth clock with growth off
     */
    public record Start(long dayTime, long skippedTicks, long offTicks) {}
}
