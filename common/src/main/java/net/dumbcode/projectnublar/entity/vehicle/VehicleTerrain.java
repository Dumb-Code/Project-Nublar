package net.dumbcode.projectnublar.entity.vehicle;

import net.dumbcode.projectnublar.entity.vehicle.rule.GroundPose;

/** Reads the ground under a vehicle: what it is made of and how it slopes. */
public final class VehicleTerrain {
    private VehicleTerrain() {
        throw new AssertionError("No instances");
    }

    /**
     * Writes how the ground under the rear point changes the speed and the grip.
     *
     * @param vehicle the vehicle
     * @param out takes the two factors
     */
    public static void ground(VehicleEntity vehicle, GroundKind.Factors out) {
        out.set(1.0, 1.0);
    }

    /**
     * Sets a pose on the ground under the wheels.
     *
     * @param vehicle the vehicle
     * @param out the pose of this vehicle, made for its number of wheels
     */
    public static void groundPose(VehicleEntity vehicle, GroundPose out) {}

    /** What this class keeps for one vehicle, in the field {@code terrain} of the vehicle. */
    static final class State {}
}
