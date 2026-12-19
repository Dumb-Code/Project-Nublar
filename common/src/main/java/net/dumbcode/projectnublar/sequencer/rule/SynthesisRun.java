package net.dumbcode.projectnublar.sequencer.rule;

/**
 * What one synthesis run takes from the four stores of the Sequencer (water, sugar, bone matter and
 * plant matter), and what a store takes in. Water is in millibuckets (mB); the other stores count
 * units. The run time and the time left of a run are {@link SequenceRun#runTicks} and {@link
 * SequenceRun#secondsLeft}.
 */
public final class SynthesisRun {

    /** The millibuckets of one water bucket. */
    public static final int BUCKET_MB = 1000;

    /** The least room in mB that empties a water bucket into the tank (D932). */
    public static final int HALF_BUCKET_MB = 500;

    /** The units of bone matter in one bone block; one bone meal is 1 unit. */
    public static final int BONE_BLOCK_UNITS = 9;

    private SynthesisRun() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns the share of one store's cost that a run has used so far, rounded down. A cancelled
     * run loses this share (D931), and a finished run has used exactly one cost.
     *
     * @param costPerRun what a whole run takes from the store, at least 0
     * @param progressTicks the ticks that the run has done; a value outside 0 to {@code runTicks}
     *     counts as the nearest end
     * @param runTicks the ticks of the whole run, at least 1
     * @return the used share, 0 to {@code costPerRun}
     * @throws IllegalArgumentException if {@code runTicks} is below 1
     */
    public static int used(int costPerRun, int progressTicks, int runTicks) {
        if (runTicks < 1) {
            throw new IllegalArgumentException("run time " + runTicks + " ticks is below 1 tick");
        }
        int doneTicks = Math.clamp(progressTicks, 0, runTicks);
        return (int) ((long) costPerRun * doneTicks / runTicks);
    }

    /**
     * Returns the level that the Synthesis tab shows for a store: the stored level less the share
     * that the run has used. The store itself keeps its level until the run ends or is cancelled.
     *
     * @param level the stored level
     * @param costPerRun what a whole run takes from the store, at least 0
     * @param progressTicks the ticks that the run has done
     * @param runTicks the ticks of the whole run, at least 1
     * @return the level to show, at least 0
     * @throws IllegalArgumentException if {@code runTicks} is below 1
     */
    public static int shown(int level, int costPerRun, int progressTicks, int runTicks) {
        return Math.max(0, level - used(costPerRun, progressTicks, runTicks));
    }

    /**
     * Returns what one run takes from a store. A configured cost above the base tank counts as the
     * base tank's limit, so a run is possible with no tank upgrade.
     *
     * @param configuredCost the cost from the config
     * @param baseTankLimit the most that the store holds with no tank upgrade
     * @return the cost of one run
     */
    public static int cost(int configuredCost, int baseTankLimit) {
        return Math.min(configuredCost, baseTankLimit);
    }

    /**
     * Returns how many items of a stack go into a store. Only whole items go in: a bone block waits
     * until all its {@link #BONE_BLOCK_UNITS} units fit.
     *
     * @param itemCount the items in the slot
     * @param unitsPerItem the units that one item adds, at least 1
     * @param level the stored level; it can be above {@code limit} after a tank is taken out
     * @param limit the most that the store holds
     * @return the number of items to take, 0 to {@code itemCount}
     */
    public static int intake(int itemCount, int unitsPerItem, int level, int limit) {
        int room = Math.max(0, limit - level);
        return Math.min(itemCount, room / unitsPerItem);
    }

    /**
     * Returns the water that the tank takes from one water bucket. The bucket empties when at least
     * half of it fits, and the water above the limit is lost, as with a cauldron (D932).
     *
     * @param levelMb the stored water in mB; it can be above {@code limitMb} after a tank is taken
     *     out
     * @param limitMb the most water that the tank holds in mB
     * @return the mB to add; 0 when the bucket stays full and waits
     */
    public static int bucketFill(int levelMb, int limitMb) {
        int roomMb = limitMb - levelMb;
        return roomMb < HALF_BUCKET_MB ? 0 : Math.min(BUCKET_MB, roomMb);
    }

    /**
     * Whether a store holds too little for one run.
     *
     * @param level the stored level
     * @param costPerRun what a whole run takes from the store
     * @return {@code true} when the level is below the cost
     */
    public static boolean isLow(int level, int costPerRun) {
        return level < costPerRun;
    }
}
