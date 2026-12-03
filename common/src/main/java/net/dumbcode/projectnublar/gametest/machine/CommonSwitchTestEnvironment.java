package net.dumbcode.projectnublar.gametest.machine;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Objects;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The GameTest environment of a test that needs one switch (a true or false value) of the common
 * config set for its batch ({@code projectnublar:common_config_switch}), such as {@code
 * power.overload_trips} at false. It works as {@link CommonConfigTestEnvironment} does for a
 * whole-number value: its setup sets the value in memory, with no save to the file, and keeps the
 * value it found; its teardown puts that value back when the batch ends, whether the batch's test
 * passed, failed, timed out or was stopped. So each such test has a batch of its own. {@link
 * TestMachineInit#ENVIRONMENT_TYPES} registers its type.
 *
 * @param path the switch's path in the common config, such as {@code power.overload_trips}
 * @param value the value for the batch
 */
public record CommonSwitchTestEnvironment(String path, boolean value)
        implements TestEnvironmentDefinition<Boolean> {
    /** The codec of the type: the switch's path and the value for the batch. */
    static final MapCodec<CommonSwitchTestEnvironment> CODEC =
            RecordCodecBuilder.mapCodec(instance ->
                    instance.group(
                                    Codec.STRING
                                            .fieldOf("path")
                                            .forGetter(CommonSwitchTestEnvironment::path),
                                    Codec.BOOL
                                            .fieldOf("value")
                                            .forGetter(CommonSwitchTestEnvironment::value))
                            .apply(instance, CommonSwitchTestEnvironment::new));

    /**
     * Makes the environment definition.
     *
     * @throws NullPointerException if {@code path} is null
     */
    public CommonSwitchTestEnvironment {
        Objects.requireNonNull(path, "path");
    }

    /**
     * Sets the value for the batch.
     *
     * @return the value that was set before, for the teardown
     * @throws IllegalStateException if the common config has no switch at the path
     */
    @Override
    public Boolean setup(ServerLevel level) {
        ModConfigSpec.BooleanValue config = configValue();
        boolean before = config.getAsBoolean();
        config.set(this.value);
        return before;
    }

    /** Puts back the value that was set when the batch started. */
    @Override
    public void teardown(ServerLevel level, Boolean valueAtStart) {
        configValue().set(valueAtStart);
    }

    @Override
    public MapCodec<CommonSwitchTestEnvironment> codec() {
        return CODEC;
    }

    private ModConfigSpec.BooleanValue configValue() {
        Object entry = NublarConfig.COMMON_SPEC.getValues().get(this.path);
        if (!(entry instanceof ModConfigSpec.BooleanValue config)) {
            throw new IllegalStateException(
                    "The common config has no switch " + this.path + ", found " + entry);
        }
        return config;
    }
}
