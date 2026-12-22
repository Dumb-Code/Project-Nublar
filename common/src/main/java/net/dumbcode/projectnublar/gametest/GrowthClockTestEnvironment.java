package net.dumbcode.projectnublar.gametest;

import com.mojang.serialization.MapCodec;
import net.dumbcode.projectnublar.api.dinosaur.GrowthClock;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.server.level.ServerLevel;

/**
 * The GameTest environment of a test that changes the day time or the skipped ticks of the {@link
 * GrowthClock} ({@code projectnublar:growth_clock}). Its setup keeps both values; its teardown puts
 * both back when the batch ends, whether the batch's test passed, failed, timed out or was stopped.
 * So a moved clock never reaches another batch.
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

    /** Returns the day time and the skipped ticks at the start of the batch; it changes nothing. */
    @Override
    public Start setup(ServerLevel level) {
        return new Start(
                level.getOverworldClockTime(), GrowthClock.get(level.getServer()).skippedTicks());
    }

    /**
     * Puts the day time back, then the skipped ticks. In this order the clock keeps the day time of
     * the start as its last look, so the way back is no jump.
     */
    @Override
    public void teardown(ServerLevel level, Start start) {
        level.getServer()
                .clockManager()
                .setTotalTicks(GrowthClockGameTests.overworldClock(level), start.dayTime());
        GrowthClock.get(level.getServer()).restoreForTest(start.skippedTicks());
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
     */
    public record Start(long dayTime, long skippedTicks) {}
}
