package net.dumbcode.projectnublar.power.rule;

/** The overload, reserve and restart rules for a power network. */
public final class OverloadRule {

    private OverloadRule() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns whether a network would trip without a reserve. A network with no burning supply
     * cannot overload. A demand equal to the supply does not trip.
     *
     * @param demandFePerTick the source load including line loss, at least 0
     * @param burningSupplyFePerTick the rated output of the network's generators that are switched
     *     on and burn, at least 0
     * @param overloadTrips the value of {@code power.overload_trips}; {@code false} never trips
     * @return {@code true} when the network needs a ride to avoid a trip
     * @throws IllegalArgumentException if a value is below 0
     */
    public static boolean trips(
            long demandFePerTick, long burningSupplyFePerTick, boolean overloadTrips) {
        checkNotNegative(demandFePerTick, burningSupplyFePerTick);
        return overloadTrips
                && burningSupplyFePerTick > 0
                && demandFePerTick > burningSupplyFePerTick;
    }

    /**
     * Returns the FE a ride must add to the normal offers to cover the load, including line loss.
     *
     * @throws IllegalArgumentException if either value is negative
     */
    public static long rideNeedFe(long loadFePerTick, long offeredFe) {
        checkNotNegative(loadFePerTick, offeredFe);
        return Math.max(0L, loadFePerTick - offeredFe);
    }

    /**
     * Returns whether a tripped network's generators may start again: the supply covers the demand,
     * because the player removed load or added a generator.
     *
     * @param demandFePerTick the source load including line loss, at least 0
     * @param fuelledSupplyFePerTick the rated output of the network's generators that are switched
     *     on and have fuel, at least 0
     * @return {@code true} when the supply is at or above the demand
     * @throws IllegalArgumentException if a value is below 0
     */
    public static boolean canRestart(long demandFePerTick, long fuelledSupplyFePerTick) {
        checkNotNegative(demandFePerTick, fuelledSupplyFePerTick);
        return fuelledSupplyFePerTick >= demandFePerTick;
    }

    private static void checkNotNegative(long demandFePerTick, long supplyFePerTick) {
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
