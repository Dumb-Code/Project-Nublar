package net.dumbcode.projectnublar.machine;

import java.util.function.IntPredicate;
import net.dumbcode.projectnublar.machine.layout.SlotEntry;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * One machine slot of a {@link MachineMenu}, made from one layout entry: container index, place
 * and the rule for what a player may put in. The entry's {@code x} and {@code y} are the slot's
 * {@code Slot.x} and {@code Slot.y}: the item's top-left corner, 1 pixel inside the 18 × 18 slot
 * frame. The slot is on ({@link #isActive}) while its menu's hook says so.
 */
public final class MachineSlot extends Slot {
    /** The most items that an upgrade slot holds. */
    public static final int UPGRADE_STACK_LIMIT = 1;

    private final SlotEntry entry;
    private final int stackLimit;
    private final IntPredicate active;

    /**
     * Makes the slot of one layout entry that is always on.
     *
     * @param container  the machine's container
     * @param entry      the layout entry; its index is the container index
     * @param stackLimit the most items that the slot holds, 1 or more; the container's own limit
     *                   applies too, so {@code Item.ABSOLUTE_MAX_STACK_SIZE} adds no limit
     * @throws IllegalArgumentException if the stack limit is below 1
     */
    public MachineSlot(Container container, SlotEntry entry, int stackLimit) {
        this(container, entry, stackLimit, index -> true);
    }

    /**
     * Makes the slot of one layout entry that is on while {@code active} says so.
     *
     * @param container  the machine's container
     * @param entry      the layout entry; its index is the container index
     * @param stackLimit the most items that the slot holds, 1 or more; the container's own limit
     *                   applies too, so {@code Item.ABSOLUTE_MAX_STACK_SIZE} adds no limit
     * @param active     gets the entry's index and returns true while the slot is on
     * @throws IllegalArgumentException if the stack limit is below 1
     */
    public MachineSlot(Container container, SlotEntry entry, int stackLimit,
            IntPredicate active) {
        super(container, entry.index(), entry.x(), entry.y());
        this.entry = entry;
        if (stackLimit < 1) {
            throw new IllegalArgumentException("slot " + entry.index() + ": stack limit "
                    + stackLimit + " is below 1");
        }
        this.stackLimit = stackLimit;
        this.active = active;
    }

    /**
     * Returns true while the slot is on: the screen draws it and lets the player click it.
     * Vanilla reads it on the client only. It asks the hook with the entry's index, which is
     * also the slot's menu index, because a {@link MachineMenu} adds its machine slots first.
     */
    @Override
    public boolean isActive() {
        return this.active.test(getContainerSlot());
    }

    /** Returns the container's limit, cut to this slot's stack limit. */
    @Override
    public int getMaxStackSize() {
        return Math.min(super.getMaxStackSize(), this.stackLimit);
    }

    /**
     * Returns the vanilla limit for the item, cut to the container's limit for that item
     * ({@code Container.getMaxStackSize(ItemStack)}), so a click or a shift-click keeps a machine's
     * own per-item limit, such as the Sequencer's one drive. A machine that keeps the container's
     * default gets the vanilla limit.
     */
    @Override
    public int getMaxStackSize(ItemStack stack) {
        return Math.min(super.getMaxStackSize(stack), this.container.getMaxStackSize(stack));
    }

    /**
     * Returns the entry's insert rule ({@link SlotEntry#canInsert}): false for an extract-only
     * role (output, result); else the entry's item test. It reads only the entry, not the
     * definition's upgrade slots, so the entry of an upgrade slot must repeat the upgrade kind
     * test.
     */
    @Override
    public boolean mayPlace(ItemStack stack) {
        return this.entry.canInsert(stack);
    }

    /**
     * Sets the stack as vanilla does after a player's click. An upgrade that goes in plays the
     * machine's place sound, as one that goes in by a use on the machine
     * ({@link MachineBlockEntity#playPlaceSound}). Vanilla also calls this with an empty stack
     * when the player takes the last item out, and with an equal stack when a swap or a drag
     * changes nothing. Both are silent.
     */
    @Override
    public void setByPlayer(ItemStack stack, ItemStack previous) {
        super.setByPlayer(stack, previous);
        if (!stack.isEmpty() && !ItemStack.matches(stack, previous)
                && this.container instanceof MachineBlockEntity machine
                && MachineMenu.isUpgradeSlot(machine.definition(), getContainerSlot())) {
            machine.playPlaceSound();
        }
    }
}
