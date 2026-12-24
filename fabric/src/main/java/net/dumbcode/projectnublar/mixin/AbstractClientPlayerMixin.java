package net.dumbcode.projectnublar.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.dumbcode.projectnublar.client.vehicle.VehicleView;
import net.minecraft.client.player.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * A boost opens the view of a rider of a park vehicle. Only the last of the two answers of the
 * method changes: the first one is the view through a spyglass, which stays as it is.
 */
@Mixin(AbstractClientPlayer.class)
abstract class AbstractClientPlayerMixin {
    @ModifyReturnValue(method = "getFieldOfViewModifier(ZF)F", at = @At("TAIL"))
    private float projectnublar$openViewWithBoost(
            float modifier, boolean firstPerson, float effectScale) {
        return VehicleView.fieldOfView((AbstractClientPlayer) (Object) this, modifier, effectScale);
    }
}
