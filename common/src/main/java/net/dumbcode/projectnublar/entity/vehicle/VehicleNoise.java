package net.dumbcode.projectnublar.entity.vehicle;

/** The sounds of a vehicle that the server plays for everyone near: the horn and the crashes. */
public final class VehicleNoise {
    private VehicleNoise() {
        throw new AssertionError("No instances");
    }

    /**
     * Listens for a crash. Server side, once per tick.
     *
     * @param vehicle the vehicle
     */
    public static void tick(VehicleEntity vehicle) {}

    /**
     * Sounds the horn.
     *
     * @param vehicle the vehicle, on the server
     */
    public static void horn(VehicleEntity vehicle) {}

    /** What this class keeps for one vehicle, in the field {@code noise} of the vehicle. */
    static final class State {}
}
