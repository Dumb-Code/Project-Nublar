package net.dumbcode.projectnublar.item.pouch;

import java.util.List;
import net.dumbcode.projectnublar.menutypes.FossilPouchMenu;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;

/** Portable fossil and amber storage backed by the vanilla container component. */
public final class FossilPouchItem extends Item {
    public static final int SLOTS = 27;

    /** Creates a single pouch with an empty container. */
    public FossilPouchItem(Properties properties) {
        super(properties.stacksTo(1)
                .component(DataComponents.CONTAINER, ItemContainerContents.EMPTY));
    }

    /** Returns whether the pouch accepts this stack. */
    public static boolean accepts(ItemStack stack) {
        return stack.getItem() == ItemInit.FOSSIL_ITEM.get()
                || stack.getItem() == ItemInit.AMBER_ITEM.get();
    }

    /** Moves accepted items into the pouch, shrinking the input by the count returned. */
    public static int insert(ItemStack pouch, ItemStack stack) {
        if (!accepts(stack) || pouch.getItem() != ItemInit.FOSSIL_POUCH.get()) {
            return 0;
        }
        List<ItemStack> slots = contents(pouch);
        int moved = PouchContents.insert(slots, stack);
        if (moved > 0) {
            pouch.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(slots));
        }
        return moved;
    }

    /** Returns independent copies of all 27 slots, preserving empty positions. */
    public static List<ItemStack> contents(ItemStack pouch) {
        var slots = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
        pouch.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(slots);
        return slots;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide()) {
            int slot = hand == InteractionHand.MAIN_HAND
                    ? player.getInventory().getSelectedSlot() : Inventory.SLOT_OFFHAND;
            player.openMenu(new SimpleMenuProvider(
                    (id, inventory, owner) -> new FossilPouchMenu(id, inventory, slot),
                    getName(player.getItemInHand(hand))));
        }
        return InteractionResult.SUCCESS;
    }
}
