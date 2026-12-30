package net.dumbcode.projectnublar.power.api;

/**
 * A generator or a lab machine that gets the work of the time in which its chunk was away. The
 * block remembers the last tick that it did ({@link #awayClock}). When its power line is whole
 * again, the network replays the ticks that the block owes, one after the other, by the rules of a
 * live tick and with no sound, smoke or sync. Until then the block waits: it stands still and keeps
 * its look.
 *
 * <p>A replay is {@link #prepareReplay}, {@link #beginReplay}, one {@link #replayTick} for each
 * tick or {@link #passRest} over many equal ones, then {@link #endReplay}. All of it happens inside
 * one level tick.
 *
 * <p>Game-thread only, as the block entity that implements it.
 */
public interface AwayMember {
    /**
     * The {@link #awayClock} of a block that has none: a new block, or one whose save holds none.
     * It owes no time. The first tick sets the clock; a line that sees the block before that sets
     * it with {@link #skipAway}.
     */
    long NO_CLOCK = Long.MIN_VALUE;

    /** Whether the block is whole and may be replayed. */
    enum Readiness {
        /** Every cell of the block is there. */
        READY,
        /** A chunk that the block needs is not loaded. */
        WAIT,
        /** The check removed the block, because one of its cells is gone. */
        GONE
    }

    /**
     * Returns the game time of the last tick that this block did, live or replayed, or {@link
     * #NO_CLOCK}. The save keeps it.
     */
    long awayClock();

    /**
     * Moves the clock forward and keeps the credit: the line ran without the block. Does nothing
     * for a clock at or after {@code gameTime}, nor for {@link #NO_CLOCK}: a block with no clock
     * owes no time, and a raise would make it owe the time from {@code gameTime} on.
     */
    void raiseAwayClock(long gameTime);

    /**
     * Gives up the time before {@code gameTime}: sets the clock, also to an earlier time, and drops
     * the credit.
     */
    void skipAway(long gameTime);

    /**
     * Allows the block's own tick of {@code gameTime}. While {@link PowerHooks#awaitsVerdict}, a
     * block does no other tick.
     */
    void allowTick(long gameTime);

    /**
     * Returns true when {@code gameTime} is the last tick that the block did to its end, live or
     * replayed. Only a tick sets it: a clock that was set does not, nor does {@link #passRest}.
     */
    boolean didTick(long gameTime);

    /** Keeps a copy of what the block holds as its credit, unless it has one. */
    void keepBaseline();

    /**
     * Returns false for a block that takes no part in a replayed step: a machine that another mod's
     * cable feeds. In a live step such a machine is still a receiver and a listener.
     */
    boolean takesPart();

    /** Returns true while a GameTest holds the block: the manager gives it no verdict. */
    boolean isHeldForTests();

    /** GameTest switch: a held block waits, as for its line. */
    void setHeldForTests(boolean held);

    /**
     * Takes an open hand-over, then does the part cell check with no hatch news and drops lost
     * stacks, in the order of a live tick. A take that succeeds gives up the owed time, because the
     * block got the contents of another block.
     *
     * @return {@link Readiness#WAIT} when the source chunk of the hand-over or the chunk of a cell
     *     is not loaded; {@link Readiness#GONE} when the check removed the block
     */
    Readiness prepareReplay();

    /**
     * Starts a replay: the block makes no effects from now on, and what has no credit is parked.
     */
    void beginReplay();

    /**
     * Does one tick of the past by the live rules.
     *
     * @param gameTime the clock plus 1
     */
    void replayTick(long gameTime);

    /** Returns the energy that the block holds, in FE. */
    int storedFe();

    /**
     * Returns how many ticks from now on can change nothing in this block but its burning fuel.
     *
     * @return 0 when the next tick can change more, or when the last tick changed the supply;
     *     {@link Long#MAX_VALUE} when nothing burns
     */
    long restTicks();

    /**
     * Passes ticks in which only fuel burns: burns the fuel with no energy made and moves the
     * clock. The fuel of a generator that is off or tripped stays.
     *
     * @param ticks at most {@link #restTicks}
     */
    void passRest(long ticks);

    /**
     * Ends a replay: the parked things come back, the block takes its look of now with no sound,
     * asks for one sync and marks its chunk for saving.
     */
    void endReplay();
}
