package net.dumbcode.projectnublar.sequencer.rule;

/**
 * Whether the leftover slot can take the empty tube or syringe of a finished run. A run ends only
 * when it can, so it never replaces another item and never grows a stack of another item.
 */
public final class LeftoverRule {

    private LeftoverRule() {
        throw new AssertionError("No instances");
    }

    /**
     * Whether the leftover slot has room for one more leftover item.
     *
     * @param slotEmpty whether the leftover slot is empty
     * @param sameItem whether the slot holds the same item, with the same components, as the
     *     leftover; ignored for an empty slot
     * @param count the count of the stack in the slot
     * @param maxStack the stack limit of the stack in the slot
     * @return {@code true} for an empty slot, or for the same item below its stack limit
     */
    public static boolean hasRoom(boolean slotEmpty, boolean sameItem, int count, int maxStack) {
        return slotEmpty || (sameItem && count < maxStack);
    }
}
