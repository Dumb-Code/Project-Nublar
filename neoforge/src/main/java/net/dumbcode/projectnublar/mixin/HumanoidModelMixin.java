package net.dumbcode.projectnublar.mixin;

import net.dumbcode.projectnublar.client.vehicle.RiderPose;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The outer arm and leg of a rider of a park vehicle stay inside the door. */
@Mixin(HumanoidModel.class)
abstract class HumanoidModelMixin {
    @Inject(
            method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V",
            at = @At("TAIL"))
    private void projectnublar$keepLimbsInside(HumanoidRenderState state, CallbackInfo callback) {
        RiderPose.poseLimbs((HumanoidModel<?>) (Object) this, state);
    }
}
