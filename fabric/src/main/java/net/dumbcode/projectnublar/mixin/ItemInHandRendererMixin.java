package net.dumbcode.projectnublar.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.blaze3d.vertex.PoseStack;
import net.dumbcode.projectnublar.client.vehicle.VehicleView;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Leaves out the empty hand in front of the view while the driver of a park vehicle has it on the
 * steering wheel, and in the look back. Only the call for an empty hand is changed: the arm that
 * holds a map comes from another call and stays.
 */
@Mixin(ItemInHandRenderer.class)
abstract class ItemInHandRendererMixin {
    @WrapWithCondition(
            method =
                    "submitArmWithItem(Lnet/minecraft/client/player/AbstractClientPlayer;FF"
                            + "Lnet/minecraft/world/InteractionHand;F"
                            + "Lnet/minecraft/world/item/ItemStack;F"
                            + "Lcom/mojang/blaze3d/vertex/PoseStack;"
                            + "Lnet/minecraft/client/renderer/SubmitNodeCollector;I)V",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/client/renderer/ItemInHandRenderer;"
                                            + "renderPlayerArm("
                                            + "Lcom/mojang/blaze3d/vertex/PoseStack;"
                                            + "Lnet/minecraft/client/renderer/SubmitNodeCollector;"
                                            + "IFFLnet/minecraft/world/entity/HumanoidArm;)V"))
    private boolean projectnublar$showsEmptyHand(
            ItemInHandRenderer renderer,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            int lightCoords,
            float inverseArmHeight,
            float attackValue,
            HumanoidArm arm) {
        return !VehicleView.hidesEmptyHand();
    }
}
