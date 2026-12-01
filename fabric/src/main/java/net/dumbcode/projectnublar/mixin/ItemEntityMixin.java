package net.dumbcode.projectnublar.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.dumbcode.projectnublar.item.pouch.FossilPouchPickup;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Offers the stack to pouches after vanilla checks its pickup delay and recipient. */
@Mixin(ItemEntity.class)
abstract class ItemEntityMixin {
    @WrapOperation(method = "playerTouch", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Inventory;"
                    + "add(Lnet/minecraft/world/item/ItemStack;)Z"))
    private boolean projectnublar$collect(Inventory inventory, ItemStack picked,
            Operation<Boolean> original) {
        var player = inventory.player;
        int originalCount = picked.getCount();
        int moved = FossilPouchPickup.collect(player, picked);
        if (moved == 0) {
            return original.call(inventory, picked);
        }
        if (!picked.isEmpty()) {
            original.call(inventory, picked);
        }
        if (picked.isEmpty()) {
            return true; // Vanilla completes the pickup with its original count.
        }
        // Both stores filled up. Vanilla's success branch would credit the whole ground stack.
        var entity = (ItemEntity) (Object) this;
        player.take(entity, originalCount - picked.getCount());
        player.awardStat(Stats.ITEM_PICKED_UP.get(picked.getItem()), moved);
        player.onItemPickup(entity);
        return false;
    }
}
