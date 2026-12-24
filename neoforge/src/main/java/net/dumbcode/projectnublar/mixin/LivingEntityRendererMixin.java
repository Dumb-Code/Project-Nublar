package net.dumbcode.projectnublar.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.dumbcode.projectnublar.client.vehicle.RiderPose;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A rider of a park vehicle tilts with its body. */
@Mixin(LivingEntityRenderer.class)
abstract class LivingEntityRendererMixin {
    @Inject(
            method =
                    "setupRotations(Lnet/minecraft/client/renderer/entity/state/"
                            + "LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;FF)V",
            at = @At("TAIL"))
    private void projectnublar$tiltWithVehicle(
            LivingEntityRenderState state,
            PoseStack poseStack,
            float bodyRot,
            float entityScale,
            CallbackInfo callback) {
        RiderPose.tilt(state, poseStack);
    }
}
