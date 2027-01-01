package net.dumbcode.projectnublar.entity.dinosaur.ai;

/**
 * Counts what the decisions of dinosaurs cost for the cost scenes (F2.3), as {@link WalkCount} does
 * for their walks. It is off in play: each place that counts costs one flag test then.
 *
 * <p>It measures four spans of the tick of an animal, which do not overlap. Their sum is the
 * decision work:
 *
 * <ol>
 *   <li>tick: the server part of {@code Dinosaur.tick} without {@code super.tick()};
 *   <li>step: {@code customServerAiStep};
 *   <li>brain: from the end of the step to the start of the move control, where SmartBrainLib ticks
 *       the brain;
 *   <li>move: the tick of the move control.
 * </ol>
 *
 * <p>One test at a time reads it. The server thread only.
 */
public final class BrainCount {
    /** The tests that count now. A test that ended is only cleaned up when the next one runs. */
    private static int users;

    /** When the span that runs now began. No two spans run at the same time. */
    private static long begunAt;

    private static int brains;
    private static long brainNanos;
    private static long stepNanos;
    private static long tickNanos;
    private static long moveNanos;
    private static long cells;
    private static int sections;
    private static int scans;
    private static int itemQueries;

    private BrainCount() {
        throw new AssertionError("no instances");
    }

    /**
     * The decision work of all dinosaurs in one tick of the server. Each time is in nanoseconds.
     *
     * @param brains how many animals ticked their brain
     * @param brainNanos the time of the brain ticks
     * @param stepNanos the time of the steps before them
     * @param tickNanos the time of the server part of the animal ticks
     * @param moveNanos the time of the move controls
     * @param cells the blocks that {@link NearestBlock} read
     * @param sections the chunk sections that it read them from
     * @param scans the scans of the water, the feeder, the item and the nearby-entity sensor
     * @param itemQueries how often the item sensor asked the level for entities
     */
    public record Work(
            int brains,
            long brainNanos,
            long stepNanos,
            long tickNanos,
            long moveNanos,
            long cells,
            int sections,
            int scans,
            int itemQueries) {
        /** Returns the decision work: the sum of the four spans, in nanoseconds. */
        public long decisionNanos() {
            return this.brainNanos + this.stepNanos + this.tickNanos + this.moveNanos;
        }
    }

    /**
     * Turns the count on or off for one test. Each {@code enable(true)} needs one {@code
     * enable(false)}. The count is empty again when the last test ends.
     */
    public static void enable(boolean on) {
        users = Math.max(0, on ? users + 1 : users - 1);
        if (users == 0) {
            clear();
        }
    }

    // The spans.

    /** Begins a part of the animal tick that lies outside {@code super.tick()}. */
    public static void tickBegins() {
        if (users > 0) {
            begunAt = System.nanoTime();
        }
    }

    /** Ends a part of the animal tick. */
    public static void tickEnds() {
        if (users > 0) {
            tickNanos += System.nanoTime() - begunAt;
        }
    }

    /** Begins the step before the brain. */
    public static void stepBegins() {
        if (users > 0) {
            begunAt = System.nanoTime();
        }
    }

    /** Ends the step. The brain ticks next. */
    public static void stepEnds() {
        if (users > 0) {
            long now = System.nanoTime();
            stepNanos += now - begunAt;
            begunAt = now;
        }
    }

    /** Ends the brain tick of one animal. Its move control ticks next. */
    public static void brainEnds() {
        if (users > 0) {
            long now = System.nanoTime();
            brainNanos += now - begunAt;
            brains++;
            begunAt = now;
        }
    }

    /** Ends the tick of the move control. */
    public static void moveEnds() {
        if (users > 0) {
            moveNanos += System.nanoTime() - begunAt;
        }
    }

    // The searches.

    /** Counts one chunk section of which a search read so many blocks. */
    public static void addSection(int blocks) {
        if (users > 0) {
            sections++;
            cells += blocks;
        }
    }

    /** Counts one scan of a sensor. */
    public static void addScan() {
        if (users > 0) {
            scans++;
        }
    }

    /** Counts one question of the item sensor to the level for the entities in a box. */
    public static void addItemQuery() {
        if (users > 0) {
            itemQueries++;
        }
    }

    /** Returns the work since the last call. */
    public static Work takeWork() {
        Work taken =
                new Work(
                        brains,
                        brainNanos,
                        stepNanos,
                        tickNanos,
                        moveNanos,
                        cells,
                        sections,
                        scans,
                        itemQueries);
        clear();
        return taken;
    }

    private static void clear() {
        brains = 0;
        brainNanos = 0;
        stepNanos = 0;
        tickNanos = 0;
        moveNanos = 0;
        cells = 0;
        sections = 0;
        scans = 0;
        itemQueries = 0;
    }
}
