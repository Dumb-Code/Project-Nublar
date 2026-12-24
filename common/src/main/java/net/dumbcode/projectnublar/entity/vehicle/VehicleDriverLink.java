package net.dumbcode.projectnublar.entity.vehicle;

import net.minecraft.server.level.ServerPlayer;

/** Carries the state of a car from the side that runs it to everyone who sees the car. */
public final class VehicleDriverLink {
    private VehicleDriverLink() {
        throw new AssertionError("No instances");
    }

    /**
     * Takes the state that a driver's client sent.
     *
     * @param vehicle the vehicle that the sender rides
     * @param sender the player who sent it; not yet known to sit behind the wheel
     * @param bits the driver bits ({@link VehicleEntity#DRIVER_BITS})
     * @param roll the roll in the air in degrees; the payload keeps it inside its limits
     * @param landing 0 none, 1 a good landing, 2 a bad one
     */
    public static void state(
            VehicleEntity vehicle, ServerPlayer sender, int bits, float roll, int landing) {}

    /**
     * Writes the state of a car for everyone who sees it. The server's own bits stay as they are.
     *
     * @param vehicle the vehicle, on the server
     * @param bits the driver bits ({@link VehicleEntity#DRIVER_BITS})
     * @param roll the roll in the air in degrees
     * @param landing 0 none, 1 a good landing, 2 a bad one
     */
    public static void publish(VehicleEntity vehicle, int bits, float roll, int landing) {}
}
