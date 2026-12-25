package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;

/**
 * One band of a travelling herd: the unit that moves (F2.2, point 2 of the herd model). It has one
 * lead animal and one wedge behind it. In game a large herd walks as several groups on one route,
 * with free ground between them; in a gap they close up, and behind it they open again.
 *
 * <p>The lead animal of the first band is the herd leader, and that of each other band is the first
 * of its members in the travel order. A band keeps its wedge behind the real place of its lead
 * animal, so a late band catches up as one body.
 *
 * <p>It names its members by their places in the {@link TravelOrder}, which holds all bands of the
 * herd one behind the other and lays them out. Game thread only.
 */
final class Band {
    /**
     * Ticks in which a band that closed up in a narrow place goes back to its open form. A band
     * lead then walks at half the pace of the leader while a gap of 12 blocks opens, and does not
     * stand. A start value for the playtest.
     */
    static final int OPENING_TICKS = 270;

    /**
     * Ticks in which a band closes at the least, so that no slot jumps: 13.4 blocks for a
     * Gallimimus, at the 0.110 blocks per tick that the catch-up pace is faster than the leader.
     * Before a narrow place it closes with the way that it has left ({@link TravelOrder}), which is
     * slower.
     */
    static final int CLOSING_TICKS = 122;

    /**
     * Which herds make bands.
     *
     * @param limit the largest herd that is one band, the leader counted
     * @param size the most animals of one band in a larger herd
     * @param gapBlocks the free ground between two bands, in blocks
     */
    record Rule(int limit, int size, double gapBlocks) {
        /** The rule of a species that never makes bands. */
        static final Rule ONE_BAND = new Rule(Integer.MAX_VALUE, Integer.MAX_VALUE, 0);

        /** The rule of a species record. */
        static Rule of(SpeciesData.Group group) {
            return group.bandLimit()
                    .map(limit -> new Rule(limit, group.bandSize(), group.bandGapBlocks()))
                    .orElse(ONE_BAND);
        }

        /** Returns how many bands a herd makes. */
        int bandsOf(int herdSize) {
            return herdSize <= this.limit ? 1 : Math.ceilDiv(herdSize, this.size);
        }
    }

    /** The first place of the band in the travel order, and the first one behind the band. */
    private int first;

    private int end;

    /** How open the band is: 0 closed up, 1 open. NaN before its first layout. */
    private double openness = Double.NaN;

    /** The tick in which that was settled last. */
    private long settledTick = DinoGroup.UNSET;

    /** The last known place of its lead animal on the trail; NaN with none. */
    private double leadArc = Double.NaN;

    /** The place that its lead animal had in the latest layout; NaN before the first one. */
    private double slotArc = Double.NaN;

    /** How far the last row of the latest layout lies behind its lead animal, in blocks. */
    private double depth;

    Band(int first, int end) {
        this.first = first;
        this.end = end;
    }

    int first() {
        return this.first;
    }

    int end() {
        return this.end;
    }

    /** How many members of the travel order it has; the herd leader is none of them. */
    int count() {
        return this.end - this.first;
    }

    /** Takes in the member that has just got the first place behind the band. */
    void addLast() {
        this.end++;
    }

    /** A member at a place of the travel order left the herd: all later places move up by one. */
    void removePlace(int place) {
        if (place == this.first) {
            // Another animal leads the band now.
            this.leadArc = Double.NaN;
        }
        if (place < this.first) {
            this.first--;
        }
        if (place < this.end) {
            this.end--;
        }
    }

    double leadArc() {
        return this.leadArc;
    }

    void setLeadArc(double arc) {
        this.leadArc = arc;
    }

    double slotArc() {
        return this.slotArc;
    }

    double depth() {
        return this.depth;
    }

    /**
     * Notes the layout of this tick: the slot of the lead animal, and how far the last row is
     * behind it.
     */
    void laidOut(double leadSlotArc, double blocksToLastRow) {
        this.slotArc = leadSlotArc;
        this.depth = blocksToLastRow;
    }

    double openness() {
        return this.openness;
    }

    /**
     * Settles how open the band is, once per tick. It closes and opens by and by, so no slot jumps.
     *
     * @param now the game time
     * @param most how open the ground and the trip let it be, 0 to 1
     * @param hasSetOff whether its place is on the trail; before that it takes its form at once,
     *     because nobody walks yet
     */
    void settleOpenness(long now, double most, boolean hasSetOff) {
        if (now == this.settledTick) {
            return;
        }
        this.settledTick = now;
        if (Double.isNaN(this.openness) || !hasSetOff) {
            this.openness = most;
        } else if (most < this.openness) {
            this.openness = Math.max(most, this.openness - 1.0 / CLOSING_TICKS);
        } else {
            this.openness = Math.min(most, this.openness + 1.0 / OPENING_TICKS);
        }
    }
}
