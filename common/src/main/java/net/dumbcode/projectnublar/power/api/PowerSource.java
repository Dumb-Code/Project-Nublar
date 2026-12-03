package net.dumbcode.projectnublar.power.api;

/**
 * A generator as its power network sees it. Only a source that is switched on and has fuel counts
 * as supply; a switched-off source still gives what its buffer holds. A source tells the networks
 * when its supply changes ({@link PowerHooks#demandChanged}).
 *
 * <p>Game-thread only, as the block entity that implements it.
 */
public interface PowerSource {
    /** Returns the energy that the source makes per tick while it burns, in FE. */
    int ratedOutputFePerTick();

    /**
     * Returns the energy that the source can give this tick, in FE: what its buffer holds, at most
     * its rated output less what it gave this tick to blocks that are on no network.
     */
    int energyOnOfferFe();

    /**
     * Takes energy out of the source's buffer: what the network's endpoints took this tick.
     *
     * @param amountFe the energy in FE, 0 to what {@link #energyOnOfferFe()} returned this tick
     * @throws IllegalArgumentException if {@code amountFe} is below 0 or above the buffer
     */
    void sendFe(int amountFe);

    /** Returns true while an overload has tripped the source. */
    boolean isTripped();

    /** Returns true while the player has the source switched on. */
    boolean isSwitchedOn();

    /** Returns true while the source burns fuel or has fuel to burn. */
    boolean hasFuel();
}
