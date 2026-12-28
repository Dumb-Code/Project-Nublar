package net.dumbcode.projectnublar.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.dumbcode.projectnublar.client.vehicle.AimPick;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Sends a click on the drawn body of a park vehicle also when the level box of the clicked section
 * is out of reach. The game drops such a click before it tells the server of it.
 */
@Mixin(Minecraft.class)
abstract class MinecraftAimMixin {
    @WrapOperation(
            method = "startUseItem()V",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/client/player/LocalPlayer;"
                                            + "isWithinEntityInteractionRange("
                                            + "Lnet/minecraft/world/entity/Entity;D)Z"))
    private boolean projectnublar$clickTheDrawnVehicle(
            LocalPlayer player, Entity aimed, double buffer, Operation<Boolean> original) {
        return original.call(player, aimed, buffer) || AimPick.isInReach(aimed);
    }
}
