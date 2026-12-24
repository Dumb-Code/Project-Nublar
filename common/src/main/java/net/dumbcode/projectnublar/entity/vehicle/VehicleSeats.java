package net.dumbcode.projectnublar.entity.vehicle;

import net.minecraft.world.entity.player.Player;

/** Who sits where: getting in and changing the seat. Server side. */
public final class VehicleSeats {
    private VehicleSeats() {
        throw new AssertionError("No instances");
    }

    /**
     * Seats a player on the first free seat, the driver's seat first.
     *
     * @param vehicle the vehicle
     * @param player the player who gets in
     */
    public static void board(VehicleEntity vehicle, Player player) {}

    /**
     * Moves a rider to the next free seat after his own.
     *
     * @param vehicle the vehicle
     * @param player the rider
     */
    public static void next(VehicleEntity vehicle, Player player) {}
}
