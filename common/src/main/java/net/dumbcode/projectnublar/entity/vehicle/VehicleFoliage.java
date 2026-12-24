package net.dumbcode.projectnublar.entity.vehicle;

/** A fast vehicle breaks the leaves and vines in its way. */
public final class VehicleFoliage {
    private VehicleFoliage() {
        throw new AssertionError("No instances");
    }

    /**
     * Breaks the leaves ahead of a driven vehicle. Server side, once per tick.
     *
     * @param vehicle the vehicle
     */
    public static void tick(VehicleEntity vehicle) {}
}
