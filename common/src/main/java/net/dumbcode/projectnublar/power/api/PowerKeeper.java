package net.dumbcode.projectnublar.power.api;

import it.unimi.dsi.fastutil.longs.LongList;
import it.unimi.dsi.fastutil.longs.LongSet;

/**
 * A user of a power line that spends its charge by itself: a fence post. A network that holds its
 * last state feeds nobody. The user then spends nothing, so a fence keeps its last power state
 * while its line waits or its generator is away. A line that replays its time away pays for that
 * time what the user and those that it feeds spend in a loaded lab.
 *
 * <p>Game-thread only, as the block entity that implements it.
 */
public interface PowerKeeper {
    /**
     * Tells the user to spend nothing up to the tick of {@code gameTime} and in it. A network that
     * still holds its state by then has called again.
     */
    void keepChargeUntil(long gameTime);

    /** Returns the FE that each user of {@link #findFed} spends per tick while it has charge. */
    int drainFePerTick();

    /**
     * Finds the users that get their charge through this one, itself included. It walks over the
     * wires of a fence, so a network asks only when it reads its loads, not in each tick. A user
     * whose chunk does not tick is left out: it spends nothing now.
     *
     * @param counted the packed positions of the users that are found already; the walk goes on
     *     through them and does not count them again; each new one joins them
     * @return the packed positions of the new ones
     */
    LongList findFed(LongSet counted);
}
