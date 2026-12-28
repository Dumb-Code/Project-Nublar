package net.dumbcode.projectnublar.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.dumbcode.projectnublar.client.vehicle.BodyLight;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A park vehicle and its riders keep one brightness while its headlights light the road. */
@Mixin(EntityRenderer.class)
abstract class EntityRendererLightMixin {
    @ModifyReturnValue(
            method =
                    "getBlockLightLevel(Lnet/minecraft/world/entity/Entity;"
                            + "Lnet/minecraft/core/BlockPos;)I",
            at = @At("RETURN"))
    private int projectnublar$keepOneBlockLight(int found, Entity entity, BlockPos probe) {
        return BodyLight.drawn(entity, probe, found);
    }
}
