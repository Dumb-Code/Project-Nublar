package net.dumbcode.projectnublar.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.dumbcode.projectnublar.client.vehicle.RiderPose;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Keeps the figure of a player upright in the frame of his inventory while his vehicle stands on a
 * slope. Only this method makes the state for the figure, also for the creative inventory.
 */
@Mixin(InventoryScreen.class)
abstract class InventoryScreenMixin {
    @ModifyReturnValue(
            method =
                    "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;)"
                            + "Lnet/minecraft/client/renderer/entity/state/EntityRenderState;",
            at = @At("RETURN"))
    private static EntityRenderState projectnublar$standUpright(EntityRenderState state) {
        RiderPose.leaveSlope(state);
        return state;
    }
}
