package net.dumbcode.projectnublar.machine;

import net.dumbcode.projectnublar.machine.layout.SlotEntry;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * One machine slot of a {@link MachineMenu}, made from one layout entry: container index, place
 * and the rule for what a player may put in. The entry's {@code x} and {@code y} are the slot's
 * {@code Slot.x} and {@code Slot.y}: the item's top-left corner, 1 pixel inside the 18 × 18 slot
 * frame.
 */
public final class MachineSlot extends Slot {
    /** The most items that an upgrade slot holds. */
    public static final int UPGRADE_STACK_LIMIT = 1;

    private final SlotEntry entry;
    private final int stackLimit;

    /**
     * Makes the slot of one layout entry.
     *
     * @param container  the machine's container
     * @param entry      the layout entry; its index is the container index
     * @param stackLimit the most items that the slot holds, 1 or more; the container's own limit
     *                   applies too, so {@code Item.ABSOLUTE_MAX_STACK_SIZE} adds no limit
     * @throws IllegalArgumentException if the stack limit is below 1
     */
    public MachineSlot(Container container, SlotEntry entry, int stackLimit) {
        super(container, entry.index(), entry.x(), entry.y());
        this.entry = entry;
        if (stackLimit < 1) {
            throw new IllegalArgumentException("slot " + entry.index() + ": stack limit "
                    + stackLimit + " is below 1");
        }
        this.stackLimit = stackLimit;
    }

    /** Returns the container's limit, cut to this slot's stack limit. */
    @Override
    public int getMaxStackSize() {
        return Math.min(super.getMaxStackSize(), this.stackLimit);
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
}
