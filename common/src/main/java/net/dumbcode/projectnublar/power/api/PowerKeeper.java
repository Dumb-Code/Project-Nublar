package net.dumbcode.projectnublar.power.api;

/**
 * A user of a power line that spends its charge by itself: a fence post. A network that holds its
 * last state feeds nobody. The user then spends nothing, so a fence keeps its last power state
 * while its line waits or its generator is away.
 *
 * <p>Game-thread only, as the block entity that implements it.
 */
public interface PowerKeeper {
    /**
     * Tells the user to spend nothing up to the tick of {@code gameTime} and in it. A network that
     * still holds its state by then has called again.
     */
    void keepChargeUntil(long gameTime);
}
