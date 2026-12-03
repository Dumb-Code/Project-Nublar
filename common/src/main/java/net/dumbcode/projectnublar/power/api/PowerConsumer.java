package net.dumbcode.projectnublar.power.api;

/**
 * A block that its power network feeds by rated draw: a machine master or the GameTest consumer. A
 * conduit connects to a block whose block entity implements it, and the network counts it as an
 * endpoint.
 *
 * <p>Game-thread only, as the block entity that implements it.
 */
public interface PowerConsumer {
    /**
     * Returns the energy that the block draws per tick while it runs, in FE; 0 while it does not
     * run. A block whose draw changes tells the networks ({@link PowerHooks#demandChanged}).
     */
    int ratedDrawFePerTick();

    /** Returns the energy that the block's buffer can take now, in FE. */
    int roomFe();

    /**
     * Fills the block's buffer through its own storage, so the block's own rules (a half-built
     * machine takes nothing) apply.
     *
     * @param amountFe the energy offered, in FE; not negative
     * @return the energy that the buffer took, in FE, 0 to {@code amountFe}
     */
    int fill(int amountFe);

    /**
     * Takes the {@code powered} flag of a network that feeds the block. The network calls it on
     * every one of its consumers when its flag changes, and at its next tick after any change of
     * its members (a block joined, or the network was built again), also when the flag did not
     * change. So a consumer may get the same flag twice in a row.
     *
     * @param powered true while the network is not tripped and a generator on it has energy
     */
    void powerChanged(boolean powered);
}
