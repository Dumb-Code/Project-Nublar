package net.dumbcode.projectnublar.machine.rule;

/**
 * The sync rule of a stored energy value that a client shows, such as a generator's "Energy: N FE"
 * hover line: a block update goes out only when the value changed enough. A value that reaches or
 * leaves 0 or the capacity syncs at once, so the client never shows an empty or a full store
 * wrongly. Any other change syncs only when it is at least 1 % of the capacity and at least
 * {@link #INTERVAL_TICKS} ticks have passed since the last sync.
 */
public final class EnergySync {
    /** The fewest ticks between two syncs of a change that does not reach or leave 0 or full. */
    public static final int INTERVAL_TICKS = 20;
    /** The smallest change that syncs, in percent of the capacity. */
    private static final int MIN_CHANGE_PERCENT = 1;
    /** One hundred percent. */
    private static final int ALL_PERCENT = 100;

    private EnergySync() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns true when the stored energy must be synced now.
     *
     * @param syncedFe       the energy that the last sync sent, in FE
     * @param storedFe       the energy stored now, in FE
     * @param capacityFe     the store's capacity, in FE, at least 1
     * @param intervalPassed true when at least {@link #INTERVAL_TICKS} ticks have passed since
     *                       the last sync
     * @return true when the value reached or left 0 or the capacity, or changed by at least 1 %
     *         of the capacity after the interval
     * @throws IllegalArgumentException if the capacity is below 1
     */
    public static boolean isDue(int syncedFe, int storedFe, int capacityFe,
            boolean intervalPassed) {
        if (capacityFe < 1) {
            throw new IllegalArgumentException("energy sync of capacity " + capacityFe
                    + " FE: the capacity is below 1");
        }
        if (storedFe == syncedFe) {
            return false;
        }
        if ((storedFe == 0) != (syncedFe == 0)
                || (storedFe == capacityFe) != (syncedFe == capacityFe)) {
            return true;
        }
        // In whole numbers: |change| / capacity >= 1 % reads |change| * 100 >= capacity * 1.
        long change = Math.abs((long) storedFe - syncedFe);
        return intervalPassed
                && change * ALL_PERCENT >= (long) capacityFe * MIN_CHANGE_PERCENT;
    }
}
