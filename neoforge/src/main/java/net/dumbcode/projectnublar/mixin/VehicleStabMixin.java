package net.dumbcode.projectnublar.mixin;

import net.dumbcode.projectnublar.entity.vehicle.VehicleHooks;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A closed roof stops a spear. The damage event of the loader stops the damage only, and vanilla
 * would still push the rider and throw him off his seat. {@code Player} has a stab of its own, so
 * the hook is in both classes.
 */
@Mixin({LivingEntity.class, Player.class})
abstract class VehicleStabMixin {
    @Inject(method = "stabAttack", at = @At("HEAD"), cancellable = true)
    private void projectnublar$stopAtTheRoof(
            EquipmentSlot weaponSlot,
            Entity target,
            float baseDamage,
            boolean dealsDamage,
            boolean dealsKnockback,
            boolean dismounts,
            CallbackInfoReturnable<Boolean> callback) {
        if (!VehicleHooks.allowStab((LivingEntity) (Object) this, weaponSlot, target)) {
            callback.setReturnValue(false);
        }
    }
}
