package net.dumbcode.projectnublar.mixin;

import net.dumbcode.projectnublar.item.pouch.FossilPouchPickup;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Offers the stack to pouches after vanilla checks its pickup delay and recipient. */
@Mixin(ItemEntity.class)
abstract class ItemEntityMixin {
    @Redirect(method = "playerTouch", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Inventory;"
                    + "add(Lnet/minecraft/world/item/ItemStack;)Z"))
    private boolean projectnublar$collect(Inventory inventory, ItemStack picked) {
        int before = picked.getCount();
        var player = inventory.player;
        if (FossilPouchPickup.collect(player, picked) == 0) {
            return inventory.add(picked);
        }
        if (!picked.isEmpty()) {
            inventory.add(picked);
        }
        if (picked.isEmpty()) {
            return true; // Vanilla completes the pickup with its original count.
        }
        // Both stores filled up. Vanilla's success branch would credit the whole ground stack.
        int moved = before - picked.getCount();
        var entity = (ItemEntity) (Object) this;
        player.take(entity, moved);
        player.awardStat(Stats.ITEM_PICKED_UP.get(picked.getItem()), moved);
        player.onItemPickup(entity);
        return false;
    }
}
