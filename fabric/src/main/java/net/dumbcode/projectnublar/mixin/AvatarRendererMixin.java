package net.dumbcode.projectnublar.mixin;

import net.dumbcode.projectnublar.client.vehicle.RiderPose;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A rider of a park vehicle takes the pose of its body and of his seat into his picture. */
@Mixin(AvatarRenderer.class)
abstract class AvatarRendererMixin {
    @Inject(
            method =
                    "extractRenderState(Lnet/minecraft/world/entity/Avatar;"
                            + "Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
            at = @At("TAIL"))
    private void projectnublar$sitInVehicle(
            Avatar entity, AvatarRenderState state, float partialTicks, CallbackInfo callback) {
        RiderPose.extract(entity, state, partialTicks);
    }
}
