package net.dumbcode.projectnublar.machine;

import java.util.Objects;
import net.minecraft.world.item.ItemStack;

/**
 * One upgrade slot of a machine.
 *
 * @param name the slot's name
 * @param slot the index of the layout entry that holds the upgrade; that entry has the role
 *             {@code ENVIRONMENT}
 * @param kind the kind of upgrade that the slot takes
 */
public record UpgradeSlot(String name, int slot, UpgradeKind kind) {
    /** Checks that no value is null. The definition checks the slot index against the layout. */
    public UpgradeSlot {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(kind, "kind");
    }

    /**
     * Returns true when the stack's item is a {@link MachineUpgrade} of this slot's kind. An
     * empty stack is never accepted.
     *
     * @param stack the stack to test
     * @return true when the stack fits this slot
     */
    public boolean accepts(ItemStack stack) {
        return stack.getItem() instanceof MachineUpgrade upgrade && upgrade.kind() == this.kind;
    }
}
