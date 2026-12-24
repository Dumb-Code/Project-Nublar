package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.function.DoubleUnaryOperator;

/**
 * The animals that travel together in one formation: the travel order, the target arcs and lane
 * offsets of each tick, the cap on steering evaluations and the budget of fallback paths. A herd
 * has exactly one band, the whole herd. Part of {@link DinoGroup}, which holds the contract of each
 * call. Game thread only.
 */
final class Band {

    /**
     * Lanes per row come from the tightest side room within this many blocks of the row's arc, so
     * they do not flicker between trail points.
     */
    static final double ROW_ROOM_WINDOW = 2.0D;

    private final HerdRoster roster;
    private final LeaderTrail trail;
    private final FallbackBudget fallbacks = new FallbackBudget();

    private final List<UUID> travelOrder = new ArrayList<>();
    private final List<UUID> travelOrderView = Collections.unmodifiableList(this.travelOrder);
    private boolean orderDirty;
    private double[] targetArcs = new double[0];
    private double[] laneOffsets = new double[0];
    private long layoutTick = DinoGroup.UNSET;

    /** The trail head arc the latest layout was laid from; NaN when the layout has no slots. */
    private double layoutHeadArc = Double.NaN;

    /** {@link #roomAt}, held once so a layout refresh allocates nothing. */
    private final DoubleUnaryOperator roomAtArc = this::roomAt;

    private long evaluationTick = DinoGroup.UNSET;
    private int evaluations;

    /**
     * Makes the band of a herd.
     *
     * @param roster the herd's members and leader
     * @param trail the trail of the herd's leader, which this band walks
     */
    Band(HerdRoster roster, LeaderTrail trail) {
        this.roster = roster;
        this.trail = trail;
    }

    FallbackBudget fallbacks() {
        return this.fallbacks;
    }

    /** The followers in travel order, read-only. */
    List<UUID> travelOrder() {
        return this.travelOrderView;
    }

    boolean orderDirty() {
        return this.orderDirty;
    }

    /** The travel order must be built again: a member joined or left during travel. */
    void markOrderDirty() {
        this.orderDirty = true;
    }

    /** See {@link DinoGroup#setTravelOrder}. */
    void setTravelOrder(List<UUID> followerOrder) {
        this.travelOrder.clear();
        for (UUID member : followerOrder) {
            if (this.roster.contains(member)
                    && !this.roster.isLeader(member)
                    && !this.travelOrder.contains(member)) {
                this.travelOrder.add(member);
            }
        }
        this.orderDirty = false;
        this.layoutTick = DinoGroup.UNSET;
    }

    /** Takes a member that left out of the order. */
    void removeFromOrder(UUID member) {
        if (this.travelOrder.remove(member)) {
            this.layoutTick = DinoGroup.UNSET;
        }
    }

    /** Forgets the latest layout: no member has a slot until the next {@link #refreshLayout}. */
    void dropLayout() {
        this.layoutTick = DinoGroup.UNSET;
    }

    /** See {@link DinoGroup#rank}. */
    int rank(UUID member) {
        if (this.roster.isLeader(member)) {
            return 0;
        }
        int index = this.travelOrder.indexOf(member);
        return index < 0 ? Integer.MAX_VALUE : index + 1;
    }

    /** See {@link DinoGroup#refreshLayout}. */
    void refreshLayout(long now, double openSpacing, double tightSpacing) {
        if (this.layoutTick == now) {
            return;
        }
        this.layoutTick = now;
        int followers = this.travelOrder.size();
        if (this.targetArcs.length < followers) {
            this.targetArcs = new double[followers];
            this.laneOffsets = new double[followers];
        }
        double head = this.trail.headArc();
        this.layoutHeadArc = head;
        if (Double.isNaN(head)) {
            Arrays.fill(this.targetArcs, 0, followers, Double.NaN);
            Arrays.fill(this.laneOffsets, 0, followers, 0D);
            return;
        }
        TravelOrder.layout(
                head,
                followers,
                openSpacing,
                tightSpacing,
                this.roomAtArc,
                this.targetArcs,
                this.laneOffsets);
    }

    /** See {@link DinoGroup#targetArcOf}. */
    double targetArcOf(UUID member) {
        int index = this.travelOrder.indexOf(member);
        return index < 0 || this.layoutTick == DinoGroup.UNSET
                ? Double.NaN
                : this.targetArcs[index];
    }

    /** See {@link DinoGroup#laneOffsetOf}. */
    double laneOffsetOf(UUID member) {
        int index = this.travelOrder.indexOf(member);
        return index < 0 || this.layoutTick == DinoGroup.UNSET
                ? Double.NaN
                : this.laneOffsets[index];
    }

    /** See {@link DinoGroup#slotDistanceOf}. */
    double slotDistanceOf(UUID member) {
        int index = this.travelOrder.indexOf(member);
        if (index < 0 || this.layoutTick == DinoGroup.UNSET) {
            return Double.NaN;
        }
        double depth = this.layoutHeadArc - this.targetArcs[index];
        return Math.sqrt(depth * depth + this.laneOffsets[index] * this.laneOffsets[index]);
    }

    /**
     * Horizontal distance from (x, z), the member's place, to its slot of the latest layout ({@link
     * DinoGroup#blocksFromSlot}).
     */
    double blocksFromSlot(UUID member, double x, double z) {
        double arc = targetArcOf(member);
        // A slot behind the tail is not on the trail: the clamped tail point would be a false slot.
        if (Double.isNaN(arc) || this.trail.size() == 0 || arc < this.trail.tailArc()) {
            return Double.NaN;
        }
        TravelOrder.Target slot = TravelOrder.slot(this.trail, arc, laneOffsetOf(member));
        return slot == null ? Double.NaN : Math.hypot(slot.x() - x, slot.z() - z);
    }

    /** See {@link DinoGroup#tryEvaluate}. */
    boolean tryEvaluate(long now) {
        if (now != this.evaluationTick) {
            this.evaluationTick = now;
            this.evaluations = 0;
        }
        if (this.evaluations >= DinoGroup.MAX_EVALUATIONS_PER_TICK) {
            return false;
        }
        this.evaluations++;
        return true;
    }

    /**
     * Side room on the tighter side near an arc: the tightest point within {@link #ROW_ROOM_WINDOW}
     * either way, so lanes per row do not flicker between trail points. NaN when not measured (no
     * point, or either side unknown anywhere in the window).
     */
    private double roomAt(double arc) {
        if (this.trail.size() == 0) {
            return Double.NaN;
        }
        return Math.min(
                this.trail.minRoom(arc - ROW_ROOM_WINDOW, arc + ROW_ROOM_WINDOW, true),
                this.trail.minRoom(arc - ROW_ROOM_WINDOW, arc + ROW_ROOM_WINDOW, false));
    }
}
