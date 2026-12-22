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
 * The GameTest environment of a test that needs one value of the server config set for its batch
 * ({@code projectnublar:server_config}), such as {@code growth.enabled} at false. It works as
 * {@link CommonConfigTestEnvironment} does for the common config: its setup sets the value in
 * memory, with no save to the file, and keeps the value it found; its teardown puts that value back
 * when the batch ends, whether the batch's test passed, failed, timed out or was stopped. So each
 * such test has a batch of its own, and an environment of this type under a key of its own. {@link
 * TestMachineInit#ENVIRONMENT_TYPES} registers its type.
 *
 * <p>The value is text, so that one type serves whole numbers, decimal numbers and switches: the
 * default of the key gives the type of the value. The setup does not test the range of the key.
 *
 * @param path the value's path in the server config, such as {@code growth.enabled}
 * @param value the value for the batch as text, such as {@code 20}, {@code 0.5} or {@code false}
 */
public record ServerConfigTestEnvironment(String path, String value)
        implements TestEnvironmentDefinition<Object> {
    /** The codec of the type: the value's path and the value for the batch. */
    static final MapCodec<ServerConfigTestEnvironment> CODEC =
            RecordCodecBuilder.mapCodec(instance ->
                    instance.group(
                                    Codec.STRING
                                            .fieldOf("path")
                                            .forGetter(ServerConfigTestEnvironment::path),
                                    Codec.STRING
                                            .fieldOf("value")
                                            .forGetter(ServerConfigTestEnvironment::value))
                            .apply(instance, ServerConfigTestEnvironment::new));

    /**
     * Makes the environment definition.
     *
     * @throws NullPointerException if {@code path} or {@code value} is null
     */
    public ServerConfigTestEnvironment {
        Objects.requireNonNull(path, "path");
        Objects.requireNonNull(value, "value");
    }

    /**
     * Sets the value for the batch.
     *
     * @return the value that was set before, for the teardown
     * @throws IllegalStateException if the server config has no number or switch at the path
     * @throws IllegalArgumentException if the text is not a value of the key's type
     */
    @Override
    public Object setup(ServerLevel level) {
        ModConfigSpec.ConfigValue<Object> config = configValue();
        Object batchValue = parse(config.getDefault());
        Object before = config.get();
        config.set(batchValue);
        return before;
    }

    /** Puts back the value that was set when the batch started. */
    @Override
    public void teardown(ServerLevel level, Object valueAtStart) {
        configValue().set(valueAtStart);
    }

    @Override
    public MapCodec<ServerConfigTestEnvironment> codec() {
        return CODEC;
    }

    private Object parse(Object defaultValue) {
        return switch (defaultValue) {
            case Integer _ -> Integer.valueOf(this.value);
            case Double _ -> Double.valueOf(this.value);
            case Boolean _ -> parseSwitch();
            default ->
                    throw new IllegalStateException(
                            "The server config value "
                                    + this.path
                                    + " is no number and no switch; its default is "
                                    + defaultValue);
        };
    }

    /** {@code Boolean.parseBoolean} reads a typing error as false, so this names it instead. */
    private Boolean parseSwitch() {
        return switch (this.value) {
            case "true" -> Boolean.TRUE;
            case "false" -> Boolean.FALSE;
            default ->
                    throw new IllegalArgumentException(
                            "The switch " + this.path + " is true or false, not " + this.value);
        };
    }

    // The value that goes in has the type of the key's default (parse) or came out of the key.
    @SuppressWarnings("unchecked")
    private ModConfigSpec.ConfigValue<Object> configValue() {
        Object entry = NublarConfig.SERVER_SPEC.getValues().get(this.path);
        if (!(entry instanceof ModConfigSpec.ConfigValue<?> config)) {
            throw new IllegalStateException(
                    "The server config has no value " + this.path + ", found " + entry);
        }
        return (ModConfigSpec.ConfigValue<Object>) config;
    }
}
