package net.dumbcode.projectnublar.menutypes;

import net.dumbcode.projectnublar.item.pouch.FossilPouchItem;
import net.dumbcode.projectnublar.item.pouch.PouchContents;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.dumbcode.projectnublar.registry.MenuTypeInit;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

/** Three rows of fossil storage bound to the pouch in the hand that opened the menu. */
public final class FossilPouchMenu extends AbstractContainerMenu {
    // Design 1 tray borders. Item pixels start one pixel inside the cream grid lines.
    private static final int GRID_LEFT = 13 + 1;
    private static final int POUCH_TOP = 20 + 1;
    private static final int INVENTORY_TOP = 95 + 1;
    private static final int HOTBAR_TOP = 153 + 1;

    private final DataSlot heldSlot = DataSlot.standalone();
    private final ItemStack pouch;
    private final SimpleContainer storage;
    private final Inventory inventory;

    /** Creates the client mirror. Vanilla synchronizes its contents and the locked slot index. */
    public FossilPouchMenu(int id, Inventory inventory) {
        this(id, inventory, Inventory.NOT_FOUND_INDEX);
    }

    /** Binds the server menu to the original stack in the given hand's inventory slot. */
    public FossilPouchMenu(int id, Inventory inventory, int pouchSlot) {
        super(MenuTypeInit.FOSSIL_POUCH.get(), id);
        this.inventory = inventory;
        heldSlot.set(pouchSlot);
        addDataSlot(heldSlot);
        pouch = pouchSlot == Inventory.NOT_FOUND_INDEX ? ItemStack.EMPTY
                : inventory.getItem(pouchSlot);
        storage = new SimpleContainer(FossilPouchItem.SLOTS) {
            @Override
            public void setChanged() {
                if (!pouch.isEmpty() && stillHoldsPouch()) {
                    var contents = ItemContainerContents.fromItems(getItems());
                    pouch.set(DataComponents.CONTAINER, contents);
                    inventory.setChanged();
                }
            }
        };
        pouch.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY)
                .copyInto(storage.getItems());
        for (int i = 0; i < FossilPouchItem.SLOTS; i++) {
            int x = GRID_LEFT + (i % SLOTS_PER_ROW) * SLOT_SIZE;
            int y = POUCH_TOP + (i / SLOTS_PER_ROW) * SLOT_SIZE;
            addSlot(new Slot(storage, i, x, y) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return FossilPouchItem.accepts(stack);
                }
            });
        }
        addInventoryExtendedSlots(inventory, GRID_LEFT, INVENTORY_TOP);
        for (int i = 0; i < SLOTS_PER_ROW; i++) {
            addSlot(new Slot(inventory, i, GRID_LEFT + i * SLOT_SIZE, HOTBAR_TOP) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return getContainerSlot() != pouchSlot();
                }

                @Override
                public boolean mayPickup(Player player) {
                    return getContainerSlot() != pouchSlot();
                }
            });
        }
    }

    /** Returns the inventory index of the hand that opened this pouch. */
    public int pouchSlot() {
        return heldSlot.get();
    }

    private boolean stillHoldsPouch() {
        return pouch.getItem() == ItemInit.FOSSIL_POUCH.get()
                && inventory.getItem(pouchSlot()) == pouch;
    }

    @Override
    public boolean stillValid(Player player) {
        return player == inventory.player && (player.level().isClientSide() || stillHoldsPouch());
    }

    /** Inserts into the live menu, immediately saving the moved count to its pouch. */
    public int insert(ItemStack stack) {
        if (!FossilPouchItem.accepts(stack) || !stillValid(inventory.player)) {
            return 0;
        }
        int moved = PouchContents.insert(storage.getItems(), stack);
        if (moved > 0) {
            storage.setChanged();
        }
        return moved;
    }

    @Override
    public void clicked(int slotIndex, int button, ContainerInput input, Player player) {
        if (!stillValid(player) || (input == ContainerInput.SWAP && button == pouchSlot())) {
            return;
        }
        if (slotIndex >= 0 && slotIndex < slots.size() && isPouchSlot(getSlot(slotIndex))) {
            return;
        }
        super.clicked(slotIndex, button, input, player);
    }

    private boolean isPouchSlot(Slot slot) {
        return slot.container == inventory && slot.getContainerSlot() == pouchSlot();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = getSlot(index);
        if (!stillValid(player) || isPouchSlot(slot) || !slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        boolean moved = index < FossilPouchItem.SLOTS
                ? moveItemStackTo(stack, FossilPouchItem.SLOTS, slots.size(), true)
                : insert(stack) > 0;
        if (!moved) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return before;
    }
}
