package net.dumbcode.projectnublar.item.pouch;

import net.dumbcode.projectnublar.menutypes.FossilPouchMenu;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Routes eligible ground pickups through the player's pouches in inventory order. */
public final class FossilPouchPickup {
    private FossilPouchPickup() {
        throw new AssertionError("No instances");
    }

    /** Shrinks the picked stack by the count stored, keeping an open pouch menu in sync. */
    public static int collect(Player player, ItemStack picked) {
        if (!FossilPouchItem.accepts(picked)) {
            return 0;
        }
        var inventory = player.getInventory();
        int moved = 0;
        for (int slot = 0; slot < inventory.getContainerSize() && !picked.isEmpty(); slot++) {
            var pouch = inventory.getItem(slot);
            if (pouch.is(ItemInit.FOSSIL_POUCH.get())) {
                if (player.containerMenu instanceof FossilPouchMenu menu
                        && menu.pouchSlot() == slot) {
                    moved += menu.insert(picked);
                } else {
                    moved += FossilPouchItem.insert(pouch, picked);
                }
            }
        }
        if (moved > 0) {
            inventory.setChanged();
        }
        return moved;
    }
}
