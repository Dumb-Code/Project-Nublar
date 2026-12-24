package net.dumbcode.projectnublar.gametest.vehicle;

import com.mojang.serialization.MapCodec;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The GameTest environment of a test whose vehicles must fit into the test arena ({@code
 * projectnublar:slow_vehicles}): the Jeep drives at most 12 blocks per second and the truck 10. The
 * setup sets the two values of the server config in memory and keeps the ones it found; the
 * teardown puts them back when the batch ends, whether its test passed, failed or timed out. Both
 * drop the cached handling values, so every vehicle follows at once.
 */
public record SlowVehiclesEnvironment()
        implements TestEnvironmentDefinition<SlowVehiclesEnvironment.TopSpeeds> {
    /** The top speed of the Jeep in the batch, in blocks per second. */
    public static final double JEEP_TOP_SPEED = 12.0;

    /** The top speed of the truck in the batch, in blocks per second. */
    public static final double TRUCK_TOP_SPEED = 10.0;

    /**
     * The codec of the type; it has no value to choose. Each test has an environment of its own,
     * and a registry refuses one object under two keys, so each file read makes a new one.
     */
    static final MapCodec<SlowVehiclesEnvironment> CODEC =
            MapCodec.unit(SlowVehiclesEnvironment::new);

    /**
     * The top speeds of both vehicles.
     *
     * @param jeep of the Jeep, in blocks per second
     * @param truck of the truck, in blocks per second
     */
    public record TopSpeeds(double jeep, double truck) {}

    /**
     * Sets the slow top speeds.
     *
     * @return the top speeds that were set before, for the teardown
     */
    @Override
    public TopSpeeds setup(ServerLevel level) {
        TopSpeeds before =
                new TopSpeeds(topSpeed(VehicleKind.JEEP).get(), topSpeed(VehicleKind.TRUCK).get());
        write(new TopSpeeds(JEEP_TOP_SPEED, TRUCK_TOP_SPEED));
        return before;
    }

    /** Puts back the top speeds that were set when the batch started. */
    @Override
    public void teardown(ServerLevel level, TopSpeeds before) {
        write(before);
    }

    @Override
    public MapCodec<SlowVehiclesEnvironment> codec() {
        return CODEC;
    }

    private static void write(TopSpeeds speeds) {
        topSpeed(VehicleKind.JEEP).set(speeds.jeep());
        topSpeed(VehicleKind.TRUCK).set(speeds.truck());
        VehicleKind.JEEP.dropHandlingCache();
        VehicleKind.TRUCK.dropHandlingCache();
    }

    /** Returns the config value with the top speed of a vehicle. */
    static ModConfigSpec.ConfigValue<Double> topSpeed(VehicleKind kind) {
        return decimal(kind, "top_speed");
    }

    /**
     * Returns a config value of a vehicle that is a decimal number, so the cast is safe; a wrong
     * path fails here.
     *
     * @param key the name of the value in the section of the vehicle
     */
    @SuppressWarnings("unchecked")
    static ModConfigSpec.ConfigValue<Double> decimal(VehicleKind kind, String key) {
        String path = "vehicles." + kind.configName() + "." + key;
        Object entry = NublarConfig.SERVER_SPEC.getValues().get(path);
        if (!(entry instanceof ModConfigSpec.ConfigValue<?> value)
                || !(value.getDefault() instanceof Double)) {
            throw new IllegalStateException(
                    "The server config has no decimal number " + path + ", found " + entry);
        }
        return (ModConfigSpec.ConfigValue<Double>) value;
    }
}
