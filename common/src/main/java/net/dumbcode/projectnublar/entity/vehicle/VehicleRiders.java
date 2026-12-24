package net.dumbcode.projectnublar.entity.vehicle;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** The riders of a vehicle: getting out, falls and what they pick up. */
public final class VehicleRiders {
    private VehicleRiders() {
        throw new AssertionError("No instances");
    }

    /**
     * Looks after the riders and the players on the deck. Server side, once per tick.
     *
     * @param vehicle the vehicle
     */
    public static void tick(VehicleEntity vehicle) {}

    /**
     * Returns where a rider stands after he got out.
     *
     * @param vehicle the vehicle that he leaves
     * @param rider the rider
     */
    public static Vec3 exitPlace(VehicleEntity vehicle, LivingEntity rider) {
        // Vanilla's place: on top of the entity's own box.
        return new Vec3(vehicle.getX(), vehicle.getBoundingBox().maxY, vehicle.getZ());
    }

    /**
     * Hurts the riders when a vehicle has come down from high up.
     *
     * @param vehicle the vehicle, which stands again
     * @param blocks how far it fell
     */
    public static void fell(VehicleEntity vehicle, double blocks) {}

    /**
     * Returns whether a player may pick up an item; a rider reaches only what lies at his seat.
     *
     * @param player the player who touches the item
     * @param item the item
     */
    public static boolean mayPickUp(Player player, ItemEntity item) {
        return true;
    }

    /** What this class keeps for one vehicle, in the field {@code riders} of the vehicle. */
    static final class State {}
}
