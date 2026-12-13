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
     * its rated output.
     */
    int energyOnOfferFe();

    /**
     * Takes energy out of the source's buffer for deliveries and line loss this tick.
     *
     * @param amountFe the energy in FE, 0 to what {@link #energyOnOfferFe()} returned this tick
     * @throws IllegalArgumentException if {@code amountFe} is below 0 or above the buffer
     */
    void sendFe(int amountFe);

    /**
     * Takes what the network left of the source's offer this tick, after its endpoints took their
     * share ({@link #sendFe}): until the network's next feed, blocks that are on no network (other
     * mods' cables) may take at most this much from the source, and the energy that the source
     * makes meanwhile waits for that feed. So the network's endpoints come before other mods'
     * cables (plan decision 7). The network calls it once per feed on each loaded source, also when
     * the endpoints took nothing.
     *
     * @param amountFe the energy in FE, 0 to what {@link #energyOnOfferFe()} returned this tick; 0
     *     for a tripped source
     */
    void leaveForOutside(int amountFe);

    /** Returns true while an overload has tripped the source. */
    boolean isTripped();

    /**
     * Trips the source or starts it again; its network calls it after it computed its sums. A
     * tripped source burns nothing and sends no energy, and keeps its fuel and its burn time. A
     * source that never trips (the Creative Generator) ignores {@code true}.
     *
     * @param tripped true when an overload trips the source
     */
    void setTripped(boolean tripped);

    /**
     * Takes the load of the source's network for its hover box, including line loss, and the rated
     * output of the generators that are switched on and have fuel. The network calls it once every
     * 20 ticks, with the same numbers while nothing changed.
     *
     * @param demandFePerTick the network's source load in FE per tick, at least 0
     * @param supplyFePerTick the network's supply in FE per tick, at least 0
     */
    void showLoad(int demandFePerTick, int supplyFePerTick);

    /**
     * Takes the line loss for the generator's hover box.
     *
     * @param percent the whole percent of the load lost in transit, zero to hide the line
     */
    void showLineLoss(int percent);

    /** Returns true while the player has the source switched on. */
    boolean isSwitchedOn();

    /** Returns true while the source burns fuel or has fuel to burn. */
    boolean hasFuel();

    /**
     * Returns the game time of the source's last tick. The network runs after the level's block
     * entities ticked, so a source whose last tick is older than the level's game time does not
     * tick now: its chunk is not block-ticking, and the network counts it as away (grid memory).
     */
    long lastTickGameTime();
}
