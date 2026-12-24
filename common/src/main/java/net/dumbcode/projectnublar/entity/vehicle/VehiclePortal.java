package net.dumbcode.projectnublar.entity.vehicle;

/** Takes a vehicle through a portal with its riders and goods. */
public final class VehiclePortal {
    private VehiclePortal() {
        throw new AssertionError("No instances");
    }

    /**
     * Sends a vehicle that stands in a portal through it. Server side, once per tick. After it the
     * vehicle may be removed: another one stands in the other dimension.
     *
     * @param vehicle the vehicle
     */
    public static void tick(VehicleEntity vehicle) {}

    /** What this class keeps for one vehicle, in the field {@code portal} of the vehicle. */
    static final class State {}
}
