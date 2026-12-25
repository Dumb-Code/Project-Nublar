package net.dumbcode.projectnublar.mixin;

import net.dumbcode.projectnublar.entity.vehicle.VehicleRiders;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A rider picks up what lies at his seat only. Vanilla lets him reach every item near the box that
 * holds him and his vehicle, which is as far as the nose of a truck that stands at a slant.
 */
@Mixin(ItemEntity.class)
abstract class VehicleItemPickupMixin {
    @Inject(method = "playerTouch", at = @At("HEAD"), cancellable = true)
    private void projectnublar$keepOutOfReach(Player player, CallbackInfo callback) {
        if (!VehicleRiders.mayPickUp(player, (ItemEntity) (Object) this)) {
            callback.cancel();
        }
    }
}
