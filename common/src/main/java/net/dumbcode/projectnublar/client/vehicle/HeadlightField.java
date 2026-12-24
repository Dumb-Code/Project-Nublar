package net.dumbcode.projectnublar.client.vehicle;

import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;

/** The light that the headlights throw on the road. Client thread only. */
public final class HeadlightField {
    private HeadlightField() {
        throw new AssertionError("No instances");
    }

    /**
     * Notes a vehicle that this client has ticked, so that its lights count in {@link #tick}.
     *
     * @param vehicle the vehicle
     */
    public static void seen(VehicleEntity vehicle) {}

    /** Runs at the end of each client tick, after every vehicle was {@link #seen}. */
    public static void tick() {}
}
