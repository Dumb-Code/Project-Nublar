package net.dumbcode.projectnublar.entity.vehicle;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;

/** What a click on a vehicle does, by the item in the hand. */
public final class VehicleInteract {
    private VehicleInteract() {
        throw new AssertionError("No instances");
    }

    /**
     * Acts on a click on a vehicle, on both sides.
     *
     * @param vehicle the vehicle
     * @param player the player who clicks; he does not ride this vehicle
     * @param hand the hand that he uses
     * @param hitForward the clicked place, in blocks ahead of the vehicle's place
     * @param hitLeft the clicked place, in blocks to the left of it
     * @return PASS when the click does nothing
     */
    public static InteractionResult interact(
            VehicleEntity vehicle,
            Player player,
            InteractionHand hand,
            double hitForward,
            double hitLeft) {
        return InteractionResult.PASS;
    }
}
