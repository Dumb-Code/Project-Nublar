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
 * The GameTest environment of a test that needs one whole-number value of the common config set for
 * its batch ({@code projectnublar:common_config}), such as {@code power.unpowered_run_ticks} at 0.
 * Its setup sets the value in memory, with no save to the file, and keeps the value it found; its
 * teardown puts that value back when the batch ends, whether the batch's test passed, failed, timed
 * out or was stopped. So the value never reaches another batch. Every machine reads these values,
 * so each such test has a batch of its own. {@code ModGameTestProvider} gives each such test an
 * environment of this type, one instance each, because a registry refuses one value under two keys.
 * {@link TestMachineInit#ENVIRONMENT_TYPES} registers its type.
 *
 * @param path the value's path in the common config, such as {@code power.unpowered_run_ticks}
 * @param value the value for the batch
 */
public record CommonConfigTestEnvironment(String path, int value)
        implements TestEnvironmentDefinition<Integer> {
    /** The codec of the type: the value's path and the value for the batch. */
    static final MapCodec<CommonConfigTestEnvironment> CODEC =
            RecordCodecBuilder.mapCodec(instance ->
                    instance.group(
                                    Codec.STRING
                                            .fieldOf("path")
                                            .forGetter(CommonConfigTestEnvironment::path),
                                    Codec.INT
                                            .fieldOf("value")
                                            .forGetter(CommonConfigTestEnvironment::value))
                            .apply(instance, CommonConfigTestEnvironment::new));

    /**
     * Makes the environment definition.
     *
     * @throws NullPointerException if {@code path} is null
     */
    public CommonConfigTestEnvironment {
        Objects.requireNonNull(path, "path");
    }

    /**
     * Sets the value for the batch.
     *
     * @return the value that was set before, for the teardown
     * @throws IllegalStateException if the common config has no whole-number value at the path
     */
    @Override
    public Integer setup(ServerLevel level) {
        ModConfigSpec.IntValue config = configValue();
        int before = config.getAsInt();
        config.set(this.value);
        return before;
    }

    /** Puts back the value that was set when the batch started. */
    @Override
    public void teardown(ServerLevel level, Integer valueAtStart) {
        configValue().set(valueAtStart);
    }

    @Override
    public MapCodec<CommonConfigTestEnvironment> codec() {
        return CODEC;
    }

    private ModConfigSpec.IntValue configValue() {
        Object entry = NublarConfig.COMMON_SPEC.getValues().get(this.path);
        if (!(entry instanceof ModConfigSpec.IntValue config)) {
            throw new IllegalStateException(
                    "The common config has no whole-number value "
                            + this.path
                            + ", found "
                            + entry);
        }
        return config;
    }
}
