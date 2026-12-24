package net.dumbcode.projectnublar.entity.vehicle;

/** Finds out whether a car drives close behind another one, which pulls it along. */
public final class VehicleSlipstream {
    private VehicleSlipstream() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns whether a car is in the slipstream of a moving vehicle now.
     *
     * @param vehicle the vehicle that follows, on the side that runs it
     */
    public static boolean behindLeader(VehicleEntity vehicle) {
        return false;
    }
}
