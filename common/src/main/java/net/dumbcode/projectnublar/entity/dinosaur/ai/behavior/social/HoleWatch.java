package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

/**
 * Tells when a follower on the way stays far from its slot, because mates walk in between. It then
 * changes its slot with one of them ({@link TravelOrder#closesHole}), or the herd would walk with a
 * hole to the end of its journey.
 */
final class HoleWatch {
    /** So far from its slot a follower leaves a hole, in blocks (start value). */
    static final double FAR_BLOCKS = 2;

    /** So long it may come no nearer, in ticks (start value). */
    static final int PATIENCE_TICKS = 100;

    /** So much nearer is a step to its slot, in blocks. */
    private static final double STEP_BLOCKS = 0.5;

    private double nearest = Double.NaN;
    private int ticks;

    /** Its place in the travel order: another place is another slot. */
    private int rank;

    /**
     * Notes one tick of the walk.
     *
     * @param away from the follower to its slot, in blocks; NaN when that is not on the trail
     * @param rank its place in the travel order
     * @return whether it has come no nearer for {@link #PATIENCE_TICKS}
     */
    boolean update(double away, int rank) {
        if (!(away > FAR_BLOCKS)) {
            this.reset();
            return false;
        }
        boolean isNew = Double.isNaN(this.nearest) || rank != this.rank;
        if (isNew || away < this.nearest - STEP_BLOCKS) {
            this.nearest = away;
            this.rank = rank;
            this.ticks = 0;
        }
        return ++this.ticks > PATIENCE_TICKS;
    }

    /** Starts again: the follower waits on purpose, or it is on another way. */
    void reset() {
        this.nearest = Double.NaN;
        this.ticks = 0;
    }
}
