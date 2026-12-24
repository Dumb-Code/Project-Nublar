package net.dumbcode.projectnublar.entity.vehicle;

import net.dumbcode.projectnublar.config.NublarConfig;
import net.minecraft.core.BlockPos;

/**
 * Switches the lights of a vehicle: by themselves when it gets dark around it, or by the key of a
 * rider, until the driver gets out. With nobody behind the wheel the lights are off.
 *
 * <p>Server thread only. What the lights look like is the client's part.
 */
public final class VehicleLights {
    /** A vehicle looks once in this many ticks how dark it is. */
    private static final int LOOK_TICKS = 20;

    /** The lights go off at this many levels above the one at which they go on, not in between. */
    private static final int LEVELS_BRIGHTER = 2;

    /** The place that has to be dark, in blocks above the vehicle's place. */
    private static final double LOOK_BLOCKS_UP = 2.0;

    private VehicleLights() {
        throw new AssertionError("No instances");
    }

    /**
     * Switches the lights when it gets dark or light. Server side, once per tick.
     *
     * @param vehicle the vehicle
     */
    public static void tick(VehicleEntity vehicle) {
        State state = vehicle.lights;
        if (vehicle.driver() == null) {
            vehicle.manualLights = false;
            vehicle.setFlag(VehicleEntity.LIGHTS, false);
            state.ticksToLook = 0;
            return;
        }
        if (vehicle.manualLights) {
            return;
        }
        if (state.ticksToLook > 0) {
            state.ticksToLook--;
            return;
        }
        state.ticksToLook = LOOK_TICKS - 1;

        BlockPos place =
                BlockPos.containing(
                        vehicle.getX(), vehicle.getY() + LOOK_BLOCKS_UP, vehicle.getZ());
        int brightness = vehicle.level().getMaxLocalRawBrightness(place);
        int dark = NublarConfig.vehicles().headlightDarkLevel();
        if (brightness < dark) {
            vehicle.setFlag(VehicleEntity.LIGHTS, true);
        } else if (brightness >= dark + LEVELS_BRIGHTER) {
            vehicle.setFlag(VehicleEntity.LIGHTS, false);
        }
    }

    /**
     * Switches the lights by hand. They stay so until the driver gets out. Nothing happens while
     * nobody sits behind the wheel.
     *
     * @param vehicle the vehicle, on the server
     */
    public static void toggle(VehicleEntity vehicle) {
        if (vehicle.driver() != null) {
            vehicle.setFlag(VehicleEntity.LIGHTS, !vehicle.flag(VehicleEntity.LIGHTS));
            vehicle.manualLights = true;
        }
    }

    /** What this class keeps for one vehicle, in the field {@code lights} of the vehicle. */
    static final class State {
        /** The ticks until the vehicle looks again how dark it is. */
        private int ticksToLook;
    }
}
