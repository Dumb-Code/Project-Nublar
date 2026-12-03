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
     * run.
     */
    int ratedDrawFePerTick();

    /** Returns the energy that the block's buffer can take now, in FE. */
    int roomFe();

    /**
     * Fills the block's buffer through its own storage, so the block's own rules (a half-built
     * machine takes nothing) apply.
     *
     * @param amountFe the energy offered, in FE; not negative
     * @return the energy that the buffer took, in FE
     */
    int fill(int amountFe);
}
