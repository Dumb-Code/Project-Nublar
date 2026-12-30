package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.pathfinder.Node;
import org.jetbrains.annotations.Nullable;

/**
 * The closed ways of an order in one path search (F2.2, rule 2). In game an animal that did not get
 * round a corner takes another way, and it still comes through the same corner from another side.
 *
 * <p>Vanilla's search keeps one node for a cell, whatever side it comes from. A way that is closed
 * from A through C to X needs more: who comes to C from A may not go on to X, and all others may.
 * So the search gets a node of its own for C from A ({@link #arriving}), beside the ordinary one.
 * The two have one place and nothing else in common: each has its own costs, and the search can
 * close one and go on with the other.
 *
 * <p>The node evaluator asks for that node before it reads anything of the ordinary one, and it
 * leaves out each step that is closed ({@link #isOpen}). With no closed way nothing changes.
 *
 * <p>One per evaluator. For the game thread only.
 */
final class ClosedWays {
    /** The order of the search; null when it has no closed way. */
    private @Nullable OrderProgress order;

    /** The heading of the body at the start, by {@link OrderProgress#headingOf}. */
    private int heading;

    /** The nodes of the corners that someone came to from a cell with a closed way. */
    private final List<Arrival> arrivals = new ArrayList<>();

    /** A corner, for those who come to it from one cell. */
    private static final class Arrival extends Node {
        private final Node corner;
        private final BlockPos from;

        private Arrival(Node corner, BlockPos from) {
            super(corner.x, corner.y, corner.z);
            this.corner = corner;
            this.from = from;
        }
    }

    /**
     * Begins a search.
     *
     * @param order the order of the animal
     * @param heading the heading of its body, by {@link OrderProgress#headingOf}
     */
    void begin(OrderProgress order, int heading) {
        this.end();
        this.order = order.hasClosures() ? order : null;
        this.heading = heading;
    }

    /** Forgets the nodes of the search. */
    void end() {
        this.order = null;
        this.arrivals.clear();
    }

    /**
     * Returns the node to which a step goes: a node of its own for a corner with a way that is
     * closed from here, else the ordinary one. It has the type and the price that the ordinary one
     * has now, and its own state of the search.
     *
     * @param from the node of the step
     * @param to the ordinary node to which it goes, or null for none
     */
    @Nullable
    Node arriving(Node from, @Nullable Node to) {
        if (this.order == null || to == null) {
            return to;
        }
        BlockPos before = from.asBlockPos();
        if (!this.order.isRestricted(before, to.asBlockPos())) {
            return to;
        }
        Arrival arrival = this.find(to, before);
        if (arrival == null) {
            arrival = new Arrival(to, before);
            this.arrivals.add(arrival);
        }
        arrival.type = to.type;
        arrival.costMalus = to.costMalus;
        return arrival;
    }

    /** Two ordinary nodes can have one place: a swim node and one on the ground. */
    private @Nullable Arrival find(Node corner, BlockPos from) {
        for (Arrival arrival : this.arrivals) {
            if (arrival.corner == corner && arrival.from.equals(from)) {
                return arrival;
            }
        }
        return null;
    }

    /**
     * Returns whether a step is open: no way through its first node is closed for those who came as
     * the search did, it is no closed first step of the body, and no closed last step.
     *
     * @param from the node of the step
     * @param to the node to which it goes
     */
    boolean isOpen(Node from, Node to) {
        if (this.order == null) {
            return true;
        }
        BlockPos corner = from.asBlockPos();
        BlockPos next = to.asBlockPos();
        boolean isStart = from.cameFrom == null;
        BlockPos before = from instanceof Arrival arrival ? arrival.from : null;
        return !(isStart && this.order.isClosed(null, this.heading, corner, next))
                && !(before != null && this.order.isClosed(before, this.heading, corner, next))
                && !this.order.isClosed(corner, this.heading, next, null);
    }

    /**
     * Puts the nodes of {@link #arriving} into a list of neighbours.
     *
     * @param neighbors the list
     * @param count how many of it count
     * @param from the node whose neighbours they are
     */
    void putArrivals(Node[] neighbors, int count, Node from) {
        if (this.order == null) {
            return;
        }
        for (int i = 0; i < count; i++) {
            neighbors[i] = this.arriving(from, neighbors[i]);
        }
    }
}
