package net.dumbcode.projectnublar.power.rule;

/**
 * The overload rule of a power network: a demand above the supply of its burning generators trips
 * every generator on it, and they start again when the supply covers the demand.
 */
public final class OverloadRule {

    private OverloadRule() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns whether a network trips its generators. A network with no burning supply is not
     * overloaded: it has no power. A demand equal to the supply does not trip.
     *
     * @param demandFePerTick the rated draw of the network's running consumers, at least 0
     * @param burningSupplyFePerTick the rated output of the network's generators that are switched
     *     on and burn, at least 0
     * @param overloadTrips the value of {@code power.overload_trips}; {@code false} never trips
     * @return {@code true} when the generators trip
     * @throws IllegalArgumentException if a value is below 0
     */
    public static boolean trips(
            int demandFePerTick, int burningSupplyFePerTick, boolean overloadTrips) {
        checkNotNegative(demandFePerTick, burningSupplyFePerTick);
        return overloadTrips
                && burningSupplyFePerTick > 0
                && demandFePerTick > burningSupplyFePerTick;
    }

    /**
     * Returns whether a tripped network's generators may start again: the supply covers the demand,
     * because the player removed load or added a generator.
     *
     * @param demandFePerTick the rated draw of the network's running consumers, at least 0
     * @param fuelledSupplyFePerTick the rated output of the network's generators that are switched
     *     on and have fuel, at least 0
     * @return {@code true} when the supply is at or above the demand
     * @throws IllegalArgumentException if a value is below 0
     */
    public static boolean canRestart(int demandFePerTick, int fuelledSupplyFePerTick) {
        checkNotNegative(demandFePerTick, fuelledSupplyFePerTick);
        return fuelledSupplyFePerTick >= demandFePerTick;
    }

    private static void checkNotNegative(int demandFePerTick, int supplyFePerTick) {
        if (demandFePerTick < 0 || supplyFePerTick < 0) {
            throw new IllegalArgumentException(
                    "demand "
                            + demandFePerTick
                            + " FE per tick, supply "
                            + supplyFePerTick
                            + " FE per tick: a value is below 0");
        }
    }
}
