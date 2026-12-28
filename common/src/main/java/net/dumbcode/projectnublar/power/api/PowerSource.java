package net.dumbcode.projectnublar.power.api;

/**
 * A generator as its power network sees it. Supply counts a source that is switched on, has fuel
 * and keeps no trip. A switched-off source can still offer stored energy unless the network holds
 * it back. A source reports supply changes through {@link PowerHooks#demandChanged}.
 *
 * <p>During an overload the network can ride on the sources' reserves. It adds just enough to the
 * normal offers to cover the load, then charges for actual deliveries and loss. Outside cables can
 * use only what remains of the normal offer. If the reserves fall short, the network can trip
 * during the feed. A source that keeps its trip waits for the player while the others can restart.
 *
 * <p>Game-thread only, as the block entity that implements it.
 */
public interface PowerSource {
    /** Returns the energy that the source makes per tick while it burns, in FE. */
    int ratedOutputFePerTick();

    /** Returns the normal offer in FE, limited by stored energy and rated output. */
    int energyOnOfferFe();

    /**
     * Returns the extra FE available for a ride above the normal offer. Together they must fit in
     * the buffer. A source that cannot ride returns zero.
     */
    default int rideReserveFe() {
        return 0;
    }

    /**
     * Receives the network's ride flag after each sums pass and when reserves run short.
     *
     * @param riding true while the network rides an overload
     */
    default void setRiding(boolean riding) {}

    /**
     * Shows the time to the first unpaid feed at the current load. The network gives the same time
     * to all sources on a riding line.
     *
     * @param ticks ticks from this paid feed to the trip
     */
    default void showTripIn(int ticks) {}

    /**
     * Takes energy out of the source's buffer for deliveries and line loss this tick.
     *
     * @param amountFe the FE to send, up to the normal offer plus this source's share of the ride
     * @throws IllegalArgumentException if {@code amountFe} is below 0 or above the buffer
     */
    void sendFe(int amountFe);

    /**
     * Takes what remains of the normal offer this tick, after the endpoints took their share
     * ({@link #sendFe}): until the network's next feed, blocks that are on no network (other mods'
     * cables) may take at most this much from the source, and the energy that the source makes
     * meanwhile waits for that feed. So the network's endpoints come before other mods' cables
     * (plan decision 7). The network calls it once per feed on each loaded source, also when the
     * endpoints took nothing.
     *
     * @param amountFe the energy in FE, 0 to what {@link #energyOnOfferFe()} returned this tick; 0
     *     for a tripped source
     */
    void leaveForOutside(int amountFe);

    /** Returns true while an overload has tripped the source. */
    boolean isTripped();

    /**
     * Returns true while only the player can clear this trip. The source gives no supply or energy.
     * It prices lines only when no other source can start one.
     */
    default boolean staysTripped() {
        return false;
    }

    /**
     * Applies the network's trip decision. A tripped source keeps its fuel and burn time and sends
     * nothing. A kept trip survives {@code false}, which also releases any hold on a buffer. A
     * Creative Generator ignores {@code true}.
     *
     * @param tripped true when an overload trips the source
     */
    void setTripped(boolean tripped);

    /**
     * Takes the load of the source's network for its hover box, including line loss, and the rated
     * output of the generators that are switched on, have fuel and keep no trip. The network calls
     * it once every 20 ticks, with the same numbers while nothing changed.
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
     * Returns the game time of the source's last tick, live or replayed. The network runs after the
     * level's block entities ticked, so a source whose last tick is older than the tick of the
     * network does not tick now: its chunk is not block-ticking, and the network counts it as away
     * (grid memory).
     */
    long lastTickGameTime();
}
