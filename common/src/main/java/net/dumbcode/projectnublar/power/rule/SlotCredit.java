package net.dumbcode.projectnublar.power.rule;

/**
 * Says what a slot or a store may show to a replay of the time away, so that an item or a fluid
 * that came later gets no work for the time before it came.
 *
 * <p>The first count is what the slot held when its block began to wait. Counts and amounts are at
 * least 0.
 */
public final class SlotCredit {

    private SlotCredit() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns the items of a slot that were there from the start: the smaller of the two counts for
     * the same item, else 0.
     *
     * @param sameItem whether the slot still holds its first item
     * @param firstCount the count when the wait began
     * @param countNow the count now
     */
    public static int kept(boolean sameItem, int firstCount, int countNow) {
        return sameItem ? Math.min(firstCount, countNow) : 0;
    }

    /**
     * Returns the items that leave a slot that tasks take from for the time of the replay. Of
     * another item than the first, all leave.
     *
     * @param sameItem whether the slot still holds its first item
     * @param countNow the count now
     * @param kept the result of {@link #kept} for the slot
     */
    public static int parked(boolean sameItem, int countNow, int kept) {
        return sameItem ? countNow - kept : countNow;
    }

    /**
     * Returns the items that a slot that tasks only put into shows above what is really there:
     * those that were taken out in the wait. So the replay has the room of that time.
     *
     * @param firstCount the count when the wait began
     * @param kept the result of {@link #kept} for the slot
     */
    public static int shownAbove(int firstCount, int kept) {
        return firstCount - kept;
    }

    /** Returns the amount of a store that a replay may see: the smaller of the two. */
    public static int amount(int firstAmount, int amountNow) {
        return Math.min(firstAmount, amountNow);
    }
}
