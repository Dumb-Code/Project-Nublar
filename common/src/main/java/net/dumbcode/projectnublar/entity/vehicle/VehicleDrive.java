package net.dumbcode.projectnublar.entity.vehicle;

import net.dumbcode.projectnublar.entity.vehicle.rule.CarInput;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarState;

/** Drives a vehicle on the side that runs it: keys in, one tick of the car model, the move. */
public final class VehicleDrive {
    private VehicleDrive() {
        throw new AssertionError("No instances");
    }

    /**
     * Runs one tick of the car. Called on the side that runs it only: the client of the driver, or
     * the server when no client drives.
     *
     * @param vehicle the vehicle
     */
    public static void tick(VehicleEntity vehicle) {}

    /**
     * Drives a vehicle by one whole tick: {@link #stepPose}, the mover and what the car does after
     * the move (the landing, the downhill hold, the winch). It tells nobody: it sends no packet,
     * writes no synced value and reports no fall and no contact. {@link #tick} does that. The
     * GameTest rig plays an honest client with it.
     *
     * @param vehicle the vehicle to move
     * @param car the state of the car; it changes
     * @param input the keys that are held
     */
    public static void moveCar(VehicleEntity vehicle, CarState car, CarInput input) {}

    /**
     * Works out where a car wants to be after one tick, before any wall is asked.
     *
     * @param vehicle the vehicle, for its measures and the ground under it; it does not move
     * @param car the state of the car; it changes
     * @param input the keys that are held
     * @param pose the pose now; takes the wanted one
     */
    public static void stepPose(VehicleEntity vehicle, CarState car, CarInput input, Pose pose) {}

    /**
     * Hands a car to the server when its driver leaves the wheel, so that it rolls on and stops.
     *
     * @param vehicle the vehicle, on the server
     */
    public static void takeOver(VehicleEntity vehicle) {}

    /**
     * Stops the car on the driver's client after the server has set the vehicle back.
     *
     * @param vehicle the vehicle, already at its corrected place
     */
    public static void corrected(VehicleEntity vehicle) {}

    /** Where a car is and how it stands. One object is reused, so a tick makes no new one. */
    public static final class Pose {
        /** The place. */
        public double x;

        /** The place. */
        public double y;

        /** The place. */
        public double z;

        /** The yaw of the body in degrees. */
        public float yaw;

        /** The pitch in the air in degrees, as the entity has it: above 0 the nose is down. */
        public float pitch;

        /** Whether the car stands on something. */
        public boolean stands;

        /**
         * Takes the pose of a vehicle.
         *
         * @param vehicle the vehicle
         */
        public void copyFrom(VehicleEntity vehicle) {
            x = vehicle.getX();
            y = vehicle.getY();
            z = vehicle.getZ();
            yaw = vehicle.getYRot();
            pitch = vehicle.getXRot();
            stands = vehicle.onGround();
        }
    }

    /** What this class keeps for one vehicle, in the field {@code drive} of the vehicle. */
    static final class State {}
}
