package net.dumbcode.projectnublar.gametest.machine;

import com.mojang.serialization.MapCodec;
import net.dumbcode.projectnublar.machine.MachineTurbo;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Unit;

/**
 * The GameTest environment of the tests that use the machine turbo
 * ({@code projectnublar:machine_turbo}). Its setup turns {@link MachineTurbo} on when its batch
 * starts; its teardown turns it off when the batch ends, whether the batch's test passed, failed
 * or timed out. So turbo, one static switch, never reaches another batch.
 * {@code ModGameTestProvider} gives each turbo test an environment of this type. Each environment
 * needs its own instance, because a registry refuses one value under two keys.
 * {@link TestMachineInit#ENVIRONMENT_TYPES} registers its type.
 */
public final class TurboTestEnvironment implements TestEnvironmentDefinition<Unit> {
    /** The codec of the type {@code projectnublar:machine_turbo}; it has no settings. */
    static final MapCodec<TurboTestEnvironment> CODEC = MapCodec.unit(TurboTestEnvironment::new);

    /** Makes a turbo environment definition; it has no settings. */
    public TurboTestEnvironment() {
    }

    /** Turns turbo on for the batch. */
    @Override
    public Unit setup(ServerLevel level) {
        MachineTurbo.set(true);
        return Unit.INSTANCE;
    }

    /** Turns turbo off at the end of the batch. */
    @Override
    public void teardown(ServerLevel level, Unit saveData) {
        MachineTurbo.set(false);
    }

    @Override
    public MapCodec<TurboTestEnvironment> codec() {
        return CODEC;
    }
}
