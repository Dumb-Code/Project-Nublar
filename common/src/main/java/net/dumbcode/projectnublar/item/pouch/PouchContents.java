package net.dumbcode.projectnublar.item.pouch;

import java.util.List;
import net.minecraft.world.item.ItemStack;

/** Merges stack contents into fixed slots in inventory order. */
public final class PouchContents {
    private PouchContents() {
        throw new AssertionError("No instances");
    }

    /** Fills matching stacks before empty slots, shrinking the input by the count returned. */
    public static int insert(List<ItemStack> slots, ItemStack stack) {
        int initial = stack.getCount();
        for (ItemStack existing : slots) {
            if (stack.isEmpty()) {
                break;
            }
            if (ItemStack.isSameItemSameComponents(existing, stack)) {
                int space = existing.getMaxStackSize() - existing.getCount();
                int moved = Math.min(space, stack.getCount());
                if (moved > 0) {
                    existing.grow(moved);
                    stack.shrink(moved);
                }
            }
        }
        for (int slot = 0; slot < slots.size() && !stack.isEmpty(); slot++) {
            if (slots.get(slot).isEmpty()) {
                slots.set(slot, stack.split(stack.getMaxStackSize()));
            }
        }
        return initial - stack.getCount();
    }
}
