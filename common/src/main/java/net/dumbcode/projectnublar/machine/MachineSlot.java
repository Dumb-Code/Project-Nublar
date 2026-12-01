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
    private final SlotEntry entry;

    /**
     * Makes the slot of one layout entry.
     *
     * @param container the machine's container
     * @param entry     the layout entry; its index is the container index
     */
    public MachineSlot(Container container, SlotEntry entry) {
        super(container, entry.index(), entry.x(), entry.y());
        this.entry = entry;
    }

    /**
     * Returns false for an extract-only role (output, result); else the entry's item test. It
     * reads only the entry, not the definition's upgrade slots, so the entry of an upgrade slot
     * must repeat the upgrade kind test.
     */
    @Override
    public boolean mayPlace(ItemStack stack) {
        return !this.entry.role().extractOnly() && this.entry.accepts().test(stack);
    }
}
