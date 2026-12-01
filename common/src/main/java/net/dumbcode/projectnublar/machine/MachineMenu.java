package net.dumbcode.projectnublar.machine;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.dumbcode.projectnublar.machine.layout.MachineLayout;
import net.dumbcode.projectnublar.machine.layout.SlotEntry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * The menu of a framework machine, built from its layout record. Its slots are, in this order:
 * one {@link MachineSlot} per layout entry (menu index = layout index), the 27 slots of the
 * player's main inventory and the 9 hotbar slots, placed from the layout's {@code inventoryX} and
 * {@code inventoryY}. Its data slots are the machine's {@link MachineBlockEntity#menuData()}, at
 * the {@code DATA_} indices of this class; their count comes from the machine's definition
 * ({@link #dataSlotCount}), so the client menu and the server menu have the same count.
 * <p>
 * The menu stays valid only while its block entity still stands at its position and the player
 * is within the vanilla container distance of it (D434). Shift-click moves a machine slot's stack
 * into the player inventory, and a player stack into the machine slots that take it.
 * <p>
 * A machine package subclasses it with its menu type. Its client constructor finds the machine
 * with {@link #machineAt}, from the position that {@code IPlatformHelper.openMenu} sends.
 * Game-thread only.
 */
public abstract class MachineMenu extends AbstractContainerMenu {
    /** The data slot of the machine's issue bits, one bit per {@code MachineIssue}. */
    public static final int DATA_ISSUES = 0;
    /**
     * The data slot of the machine's state flags: {@link MachineBlockEntity#FLAG_ACTIVE} and
     * {@link MachineBlockEntity#FLAG_POWERED}.
     */
    public static final int DATA_FLAGS = 1;
    /** The data slot of the energy buffer's fill, in per-mille of its capacity. */
    public static final int DATA_ENERGY_PER_MILLE = 2;
    /** The data slot of the first task's progress in per-mille; the next tasks follow it. */
    public static final int DATA_FIRST_TASK = 3;

    private final MachineBlockEntity machine;
    private final int machineSlotCount;
    /** On the server the machine's live values; on the client the values the server sent. */
    private final ContainerData data;

    /**
     * Adds the machine slots, the player inventory and the data slots.
     *
     * @param type        the machine's menu type
     * @param containerId the menu id
     * @param inventory   the inventory of the player who opens the menu
     * @param machine     the machine's master block entity; on the client, the one at the
     *                    position the server sent
     * @throws IllegalArgumentException when the machine has fewer slots than its layout
     */
    protected MachineMenu(MenuType<?> type, int containerId, Inventory inventory,
            MachineBlockEntity machine) {
        super(type, containerId);
        this.machine = Objects.requireNonNull(machine, "machine");
        MachineLayout layout = machine.definition().layout();
        checkContainerSize(machine, layout.slots().size());
        for (Slot slot : machineSlots(machine.definition(), machine)) {
            addSlot(slot);
        }
        this.machineSlotCount = layout.slots().size();
        addStandardInventorySlots(inventory, layout.inventoryX(), layout.inventoryY());
        // The client keeps what the server sends; only the server reads the machine itself.
        this.data = inventory.player.level().isClientSide()
                ? new SimpleContainerData(dataSlotCount(machine.definition()))
                : machine.menuData();
        addDataSlots(this.data);
    }

    /**
     * Returns the number of data slots of a machine's menu: the three fixed slots, then one per
     * task of the definition.
     *
     * @param definition the machine's definition
     * @return {@code DATA_FIRST_TASK + definition.taskCount()}
     */
    static int dataSlotCount(MachineDefinition definition) {
        return DATA_FIRST_TASK + definition.taskCount();
    }

    /**
     * Returns the value of a data slot: on the server the machine's value now, on the client the
     * last value that the server sent.
     *
     * @param index a {@code DATA_} index of this class; {@code DATA_FIRST_TASK + t} for task t
     * @return the value
     * @throws IndexOutOfBoundsException if the menu has no data slot at that index
     */
    public int data(int index) {
        Objects.checkIndex(index, this.data.getCount());
        return this.data.get(index);
    }

    /**
     * Makes one {@link MachineSlot} per entry of the definition's layout, in index order. The slot
     * of an upgrade ({@code definition.upgrades()}) holds at most
     * {@link MachineSlot#UPGRADE_STACK_LIMIT} item; the other slots have the container's limit.
     *
     * @param definition the machine's definition
     * @param container  the machine's container, with at least one slot per layout entry
     * @return the slots; slot i reads container index i
     */
    static List<Slot> machineSlots(MachineDefinition definition, Container container) {
        List<SlotEntry> entries = definition.layout().slots();
        List<Slot> slots = new ArrayList<>(entries.size());
        for (SlotEntry entry : entries) {
            int stackLimit = isUpgradeSlot(definition, entry.index())
                    ? MachineSlot.UPGRADE_STACK_LIMIT
                    : Item.ABSOLUTE_MAX_STACK_SIZE;
            slots.add(new MachineSlot(container, entry, stackLimit));
        }
        return slots;
    }

    /** Returns true when an upgrade slot of the definition uses the layout slot. */
    private static boolean isUpgradeSlot(MachineDefinition definition, int layoutSlot) {
        for (UpgradeSlot upgrade : definition.upgrades()) {
            if (upgrade.slot() == layoutSlot) {
                return true;
            }
        }
        return false;
    }

    /**
     * Returns the machine block entity at the position that the server sent, for a client menu.
     *
     * @param inventory the client player's inventory
     * @param pos       the machine's master cell
     * @return the machine
     * @throws IllegalStateException when the client level holds no machine there; the server
     *                               opens a menu only on a standing machine near the player, and
     *                               the client gets the block before the menu
     */
    protected static MachineBlockEntity machineAt(Inventory inventory, BlockPos pos) {
        if (inventory.player.level().getBlockEntity(pos) instanceof MachineBlockEntity machine) {
            return machine;
        }
        throw new IllegalStateException("No machine block entity at " + pos + " for its menu");
    }

    /** Returns the machine's master block entity. */
    public MachineBlockEntity machine() {
        return this.machine;
    }

    /**
     * Returns true while the block entity at the machine's position is this menu's machine and
     * the player is within the vanilla container distance of it.
     */
    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(this.machine, player);
    }

    /**
     * Moves the stack of a machine slot into the player inventory, or a player stack into the
     * machine slots that take it, in layout order: the first one that takes it gets as much as
     * fits, the next ones the rest. A stack that no slot takes stays where it is.
     *
     * @return a copy of the stack as it was before the move, or an empty stack when nothing moved,
     *         so the caller's repeat loop ends
     */
    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        Slot slot = this.slots.get(slotIndex);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        boolean moved = slotIndex < this.machineSlotCount
                ? moveItemStackTo(stack, this.machineSlotCount, this.slots.size(), true)
                : moveIntoMachine(stack);
        if (!moved) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        slot.onTake(player, stack);
        return before;
    }

    /** Moves the stack into each machine slot that takes it, in layout order, until it is gone. */
    private boolean moveIntoMachine(ItemStack stack) {
        boolean moved = false;
        for (int index = 0; index < this.machineSlotCount && !stack.isEmpty(); index++) {
            if (this.slots.get(index).mayPlace(stack)) {
                moved |= moveItemStackTo(stack, index, index + 1, false);
            }
        }
        return moved;
    }
}
