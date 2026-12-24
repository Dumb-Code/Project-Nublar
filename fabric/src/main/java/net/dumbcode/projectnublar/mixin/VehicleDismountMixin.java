package net.dumbcode.projectnublar.mixin;

import net.dumbcode.projectnublar.entity.vehicle.VehicleRiders;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A rider who gets out of a park vehicle in a portal stands beside it, as he does everywhere else.
 * Vanilla does not ask a vehicle in a portal for a place, and he would stand inside the vehicle.
 */
@Mixin(LivingEntity.class)
abstract class VehicleDismountMixin {
    @Inject(method = "dismountVehicle", at = @At("HEAD"), cancellable = true)
    private void projectnublar$standBesideTheVehicle(Entity vehicle, CallbackInfo callback) {
        if (VehicleRiders.standBeside(vehicle, (LivingEntity) (Object) this)) {
            callback.cancel();
        }
    }
}
