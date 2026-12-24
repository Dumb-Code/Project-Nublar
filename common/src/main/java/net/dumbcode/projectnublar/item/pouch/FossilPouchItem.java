package net.dumbcode.projectnublar.item.pouch;

import java.util.List;
import net.blay09.mods.balm.world.BalmContainerProvider;
import net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity;
import net.dumbcode.projectnublar.menutypes.FossilPouchMenu;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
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

    @Override
    public void onDestroyed(ItemEntity entity) {
        ItemContainerContents contents =
                entity.getItem().set(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
        if (contents != null) {
            ItemUtils.onContainerDestroyed(entity, contents.nonEmptyItemCopyStream());
        }
    }

    /** Returns whether the pouch accepts this stack. */
    public static boolean accepts(ItemStack stack) {
        return stack.getItem() == ItemInit.FOSSIL_ITEM.get()
                || stack.getItem() == ItemInit.AMBER_ITEM.get();
    }

    /**
     * Transfers compatible fossils on the server. Returns true on either side when a
     * non-spectator uses a pouch on any Processor part, even when no fossil fits.
     */
    public static boolean tryEmptyInto(Level level, Player player, InteractionHand hand,
            BlockPos pos) {
        var pouch = player.getItemInHand(hand);
        if (player.isSpectator() || !pouch.is(ItemInit.FOSSIL_POUCH.get())) {
            return false;
        }
        var cell = level.getBlockEntity(pos);
        Container container = cell instanceof ProcessorBlockEntity master ? master
                : cell instanceof BalmContainerProvider part ? part.getContainer() : null;
        if (!(container instanceof ProcessorBlockEntity processor)) {
            return false;
        }
        if (!level.isClientSide()) {
            if (player.containerMenu instanceof FossilPouchMenu
                    && player instanceof ServerPlayer serverPlayer) {
                serverPlayer.closeContainer();
            }
            fillProcessor(pouch, processor);
        }
        return true;
    }

    private static void fillProcessor(ItemStack pouch, Container processor) {
        int slot = ProcessorBlockEntity.SLOT_INPUT;
        var input = processor.getItem(slot);
        int count = input.getCount();
        var slots = contents(pouch);
        for (var stack : slots) {
            if (!stack.is(ItemInit.FOSSIL_ITEM.get()) || !processor.canPlaceItem(slot, stack)
                    || (!input.isEmpty() && !ItemStack.isSameItemSameComponents(input, stack))) {
                continue;
            }
            int limit = processor.getMaxStackSize(stack);
            int moved = Math.min(stack.getCount(), limit - count);
            if (moved <= 0) {
                break;
            }
            count += moved;
            input = stack.copyWithCount(count);
            stack.shrink(moved);
            if (count == limit) {
                break;
            }
        }
        if (count != processor.getItem(slot).getCount()) {
            processor.setItem(slot, input);
            pouch.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(slots));
        }
    }

    /**
     * Moves accepted items into the pouch, shrinking the input by the count returned.
     * For an open pouch, use {@link FossilPouchMenu#insert} so its next write keeps the pickup.
     */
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

    /** Removes the whole stack in the last occupied slot, or returns empty. */
    public static ItemStack takeLast(ItemStack pouch) {
        if (pouch.getItem() != ItemInit.FOSSIL_POUCH.get()) {
            return ItemStack.EMPTY;
        }
        List<ItemStack> slots = contents(pouch);
        ItemStack removed = PouchContents.takeLast(slots);
        if (!removed.isEmpty()) {
            pouch.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(slots));
        }
        return removed;
    }

    /** Returns independent copies of all 27 slots, preserving empty positions. */
    public static List<ItemStack> contents(ItemStack pouch) {
        var slots = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
        pouch.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(slots);
        return slots;
    }

    @Override
    public boolean overrideOtherStackedOnMe(ItemStack pouch, ItemStack other, Slot slot,
            ClickAction action, Player player, SlotAccess carriedItem) {
        if (action == ClickAction.PRIMARY && !other.isEmpty() && accepts(other)) {
            if (slot.allowModification(player)) {
                insert(pouch, other);
            }
            return true;
        }
        if (action == ClickAction.SECONDARY && other.isEmpty()) {
            if (slot.allowModification(player)) {
                ItemStack removed = takeLast(pouch);
                if (!removed.isEmpty()) {
                    carriedItem.set(removed);
                }
            }
            return true;
        }
        return false;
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
