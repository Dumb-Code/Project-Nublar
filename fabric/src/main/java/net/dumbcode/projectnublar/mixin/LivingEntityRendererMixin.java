package net.dumbcode.projectnublar.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.blaze3d.vertex.PoseStack;
import net.dumbcode.projectnublar.client.renderer.detail.CarriedAnimals;
import net.dumbcode.projectnublar.client.vehicle.RiderPose;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A rider of a park vehicle tilts with its body, and only the vehicle casts a shadow. An animal on
 * top of one is drawn at its place there. A dinosaur has a renderer of its own, which asks itself.
 */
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

    @ModifyReturnValue(
            method =
                    "getShadowRadius(Lnet/minecraft/client/renderer/entity/state/"
                            + "LivingEntityRenderState;)F",
            at = @At("RETURN"))
    private float projectnublar$castNoShadowInVehicle(float radius, LivingEntityRenderState state) {
        return RiderPose.sitsInVehicle(state) ? 0.0F : radius;
    }

    @Inject(
            method =
                    "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;"
                            + "Lnet/minecraft/client/renderer/entity/state/"
                            + "LivingEntityRenderState;F)V",
            at = @At("TAIL"))
    private void projectnublar$standOnVehicle(
            LivingEntity entity,
            LivingEntityRenderState state,
            float partialTicks,
            CallbackInfo callback) {
        if (entity instanceof Animal) {
            CarriedAnimals.draw(entity, state, partialTicks);
        }
    }

    @ModifyReturnValue(
            method =
                    "getBoundingBoxForCulling(Lnet/minecraft/world/entity/LivingEntity;)"
                            + "Lnet/minecraft/world/phys/AABB;",
            at = @At("RETURN"))
    private AABB projectnublar$seeOnVehicle(AABB box, LivingEntity entity) {
        return entity instanceof Animal ? CarriedAnimals.viewBox(entity, box) : box;
    }
}
