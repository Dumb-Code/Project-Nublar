package net.dumbcode.projectnublar.entity.vehicle;

import java.util.UUID;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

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
        Player driver = vehicle.driver();
        if (state.isDriverGone(driver)) {
            vehicle.manualLights = false;
            vehicle.setFlag(VehicleEntity.LIGHTS, false);
            state.lookNext();
        }
        if (driver == null) {
            return;
        }
        if (vehicle.manualLights) {
            return;
        }
        if (!state.looksNow()) {
            return;
        }
        BlockPos place =
                BlockPos.containing(
                        vehicle.getX(), vehicle.getY() + LOOK_BLOCKS_UP, vehicle.getZ());
        int brightness = vehicle.level().getMaxLocalRawBrightness(place);
        int dark = NublarConfig.vehicles().headlightDarkLevel();
        boolean on = vehicle.flag(VehicleEntity.LIGHTS);
        vehicle.setFlag(VehicleEntity.LIGHTS, areOn(on, brightness, dark));
    }

    /**
     * Returns whether the lights are on after a look. Between the two levels they stay as they are,
     * so that they do not blink at dusk.
     *
     * @param on whether they are on now
     * @param brightness the light level around the vehicle, 0 to 15
     * @param dark they go on below this level ({@code headlight_dark_level})
     */
    static boolean areOn(boolean on, int brightness, int dark) {
        return brightness < dark || on && brightness < dark + LEVELS_BRIGHTER;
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

        /**
         * Who drove in the last tick, or null. A vehicle that comes from the save file or out of a
         * portal has seen nobody yet, so its first driver finds the lights as they were.
         */
        private @Nullable UUID lastDriver;

        /**
         * Notes who drives now. Two players can change places between two ticks, so an empty
         * driver's seat alone does not tell it.
         *
         * @param driver who drives now, or null
         * @return whether nobody drives, or another one than in the last tick
         */
        private boolean isDriverGone(@Nullable Player driver) {
            UUID before = lastDriver;
            lastDriver = driver == null ? null : driver.getUUID();
            return lastDriver == null || (before != null && !before.equals(lastDriver));
        }

        /** Lets the vehicle look in the next tick. */
        void lookNext() {
            ticksToLook = 0;
        }

        /** Counts one tick, and returns whether the vehicle looks in it. */
        boolean looksNow() {
            if (ticksToLook > 0) {
                ticksToLook--;
                return false;
            }
            ticksToLook = LOOK_TICKS - 1;
            return true;
        }
    }
}
