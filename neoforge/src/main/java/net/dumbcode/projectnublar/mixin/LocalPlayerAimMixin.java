package net.dumbcode.projectnublar.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.dumbcode.projectnublar.client.vehicle.AimPick;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The crosshair finds a park vehicle where it is drawn, also on a slope and on a wheel. */
@Mixin(LocalPlayer.class)
abstract class LocalPlayerAimMixin {
    @ModifyReturnValue(
            method =
                    "raycastHitResult(FLnet/minecraft/world/entity/Entity;)"
                            + "Lnet/minecraft/world/phys/HitResult;",
            at = @At("RETURN"))
    private HitResult projectnublar$aimAtTheDrawnVehicle(
            HitResult found, float partialTick, Entity camera) {
        return AimPick.correct(found, camera, partialTick);
    }
}
