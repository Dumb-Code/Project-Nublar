package net.dumbcode.projectnublar.power.rule;

/**
 * Says when a power line runs, waits for its missing parts or gets the work of the time away, and
 * how much of that work it gets in one level tick.
 *
 * <p>The replay budget counts member ticks: one generator or lab machine that does one replayed
 * tick is 1. So a line with ten members uses the budget ten times as fast as a line with one.
 */
public final class LineWait {

    /** How long a lab with a working generator waits for the rest of its line: 20 seconds. */
    public static final int SETTLE_WAIT_TICKS = 400;

    /**
     * The member ticks that each turn gets while the budget allows it. A guess, to be checked when
     * the replay is measured.
     */
    public static final int SLICE_MIN_MEMBER_TICKS = 200;

    private LineWait() {
        throw new AssertionError("No instances");
    }

    /** What a line does in the tick that comes. */
    public enum Verdict {
        /** Nobody is away and nobody owes time: the members tick and the line feeds. */
        RUN,
        /** The line stands still. */
        WAIT,
        /** Every member is here: the line gets the work of the time away. */
        SETTLE,
        /** The wait ran out: the members that are here get their work, the others stay behind. */
        SETTLE_WITHOUT_ABSENT,
        /** The line is not the one that was recorded: its members give up the time they owe. */
        DROP
    }

    /**
     * What the manager counted for one line before a tick.
     *
     * @param membersChanged whether a member is gone, the line is split for certain, or the line
     *     has a member that its record does not have
     * @param absent the members that are away; a member that is marked behind does not count
     * @param owed the members that owe time
     * @param generatorTicks whether a generator of the line ticks
     * @param userNear whether a lab machine is here or another user of the line is loaded
     * @param waitedTicks the ticks in a row that the line has waited with a limit
     */
    public record LineState(
            boolean membersChanged,
            int absent,
            int owed,
            boolean generatorTicks,
            boolean userNear,
            int waitedTicks) {
        /**
         * Returns true when the line does not wait longer than {@link #SETTLE_WAIT_TICKS}: a lab
         * stands still beside a generator that works. A generator alone harms nobody.
         */
        public boolean waitHasLimit() {
            return this.generatorTicks && this.userNear;
        }
    }

    /** Returns what a line in this state does in the tick that comes. */
    public static Verdict verdict(LineState state) {
        if (state.membersChanged()) {
            return Verdict.DROP;
        }
        if (state.absent() == 0) {
            return state.owed() == 0 ? Verdict.RUN : Verdict.SETTLE;
        }
        return state.waitHasLimit() && state.waitedTicks() >= SETTLE_WAIT_TICKS
                ? Verdict.SETTLE_WITHOUT_ABSENT
                : Verdict.WAIT;
    }

    /**
     * Returns how many of {@code lines} lines get a turn in one level tick: all of them while each
     * can have {@link #SLICE_MIN_MEMBER_TICKS}, at least 1.
     *
     * @param budgetMemberTicks the budget of the level tick in member ticks, at least 0
     * @param lines the lines that owe time, at least 1
     * @throws IllegalArgumentException if a value is too small
     */
    public static int turns(int budgetMemberTicks, int lines) {
        if (budgetMemberTicks < 0 || lines < 1) {
            throw new IllegalArgumentException(
                    "budget " + budgetMemberTicks + " member ticks, lines " + lines);
        }
        return Math.clamp(budgetMemberTicks / SLICE_MIN_MEMBER_TICKS, 1, lines);
    }

    /**
     * Returns the replayed ticks of one turn of a line with {@code members} members: its equal part
     * of the budget, divided by its members, at least 1. A waiting line owes one more tick in each
     * level tick, so a slice of 1 only keeps its debt: a line with more members than half the
     * budget comes to its end when it has no more work.
     *
     * @param budgetMemberTicks the budget of the level tick in member ticks, at least 0
     * @param lines the lines that owe time, at least 1, also those that get no turn in this tick
     * @param members the members of the line, at least 1
     * @throws IllegalArgumentException if a value is too small
     */
    public static int sliceTicks(int budgetMemberTicks, int lines, int members) {
        if (members < 1) {
            throw new IllegalArgumentException("A line with " + members + " members");
        }
        int partMemberTicks = budgetMemberTicks / turns(budgetMemberTicks, lines);
        return Math.max(1, partMemberTicks / members);
    }
}
