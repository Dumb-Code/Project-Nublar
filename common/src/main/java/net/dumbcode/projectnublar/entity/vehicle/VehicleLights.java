package net.dumbcode.projectnublar.entity.vehicle;

/** Switches the lights of a vehicle: by themselves in the dark, or by the driver's key. */
public final class VehicleLights {
    private VehicleLights() {
        throw new AssertionError("No instances");
    }

    /**
     * Switches the lights when it gets dark or light. Server side, once per tick.
     *
     * @param vehicle the vehicle
     */
    public static void tick(VehicleEntity vehicle) {}

    /**
     * Switches the lights by hand.
     *
     * @param vehicle the vehicle, on the server
     */
    public static void toggle(VehicleEntity vehicle) {}

    /** What this class keeps for one vehicle, in the field {@code lights} of the vehicle. */
    static final class State {}
}
