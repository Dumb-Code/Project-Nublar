package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.floats.FloatList;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.PathNavigationRegion;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.NodeEvaluator;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathFinder;
import org.jetbrains.annotations.Nullable;

/**
 * Vanilla's path search with prices for a step. Vanilla knows a price for a node only.
 *
 * <ul>
 *   <li><b>The bank toll</b> (D743): a step between land and water, so a path goes through one long
 *       stretch of water and not through three short ones. It goes into the length of the step,
 *       which vanilla also counts against the longest path: {@link #lengthLimit} makes up for it.
 *   <li><b>The price of a step</b> (F2.2, {@link StepPrices}): a tight corner, or a cell that the
 *       path avoids. It goes into the score alone. In the length, three tight corners could make
 *       the only way too long.
 * </ul>
 *
 * <p>It is also the one place where a search begins ({@link #setEntry}): vanilla's navigation comes
 * here right after its own tests whether it needs a search at all.
 */
final class TollPathFinder extends PathFinder {
    /** One stream has two banks. A guess of what is enough. */
    private static final int TOLLED_BANKS = 2;

    private final Predicate<Node> isWet;
    private final StepPrices prices;
    private @Nullable Entry entry;
    private float toll;

    /** Vanilla keeps the same number in a private field. */
    private int maxVisitedNodes;

    /** What a step costs in the score besides its length, for one search at a time. */
    interface StepPrices {
        /** The prices of a search in which no step costs more. */
        StepPrices NONE =
                new StepPrices() {
                    @Override
                    public void charge(Node from, Node to) {}

                    @Override
                    public void endSearch() {}
                };

        /**
         * Puts the price of a step on the node to which it goes, for the one time that vanilla
         * reads the price of the node after this. The price of the node itself comes back before
         * the next neighbours are read.
         */
        void charge(Node from, Node to);

        /** Gives each node its own price back: the search ended, with a path or without one. */
        void endSearch();
    }

    /** What runs when vanilla's navigation wants a search. */
    @FunctionalInterface
    interface Entry {
        /**
         * Searches a path, or refuses to.
         *
         * @param region the blocks of the search
         * @param targets the goals
         * @param maxPathLength the longest path, in blocks, with the tolls
         * @param reachRange how near a goal the path ends, in blocks
         * @param visitedShare the part of the nodes that the search may look at
         * @return the path, or null for none
         */
        @Nullable
        Path search(
                PathNavigationRegion region,
                Set<BlockPos> targets,
                float maxPathLength,
                int reachRange,
                float visitedShare);
    }

    /**
     * The prices of steps that lie on nodes now. Vanilla and the node evaluator read the price of a
     * node as its own: a node with a price is no side of a corner for a wide body, and the landing
     * of a jump keeps the highest price it had. So each price stays on its node only until the next
     * neighbours are read.
     */
    static final class Charges {
        private final List<Node> nodes = new ArrayList<>();
        private final FloatList ownPrices = new FloatArrayList();

        /** Puts the price of one step on a node; it takes the place of that of the step before. */
        void put(Node node, float price) {
            int known = this.indexOf(node);
            if (known >= 0) {
                node.costMalus = this.ownPrices.getFloat(known) + price;
            } else if (price != 0) {
                this.nodes.add(node);
                this.ownPrices.add(node.costMalus);
                node.costMalus += price;
            }
        }

        /** Gives each node its own price back. */
        void takeBack() {
            for (int i = 0; i < this.nodes.size(); i++) {
                this.nodes.get(i).costMalus = this.ownPrices.getFloat(i);
            }
            this.nodes.clear();
            this.ownPrices.clear();
        }

        /** Two nodes can have one place: a swim node and one on the ground. */
        private int indexOf(Node node) {
            for (int i = 0; i < this.nodes.size(); i++) {
                if (this.nodes.get(i) == node) {
                    return i;
                }
            }
            return -1;
        }
    }

    /**
     * Makes a finder with no toll and no price of a step.
     *
     * @param evaluator the node evaluator of the searches
     * @param maxVisitedNodes how many nodes one search looks at
     * @param isWet whether the animal is in water at a node; water in which it wades counts
     */
    TollPathFinder(NodeEvaluator evaluator, int maxVisitedNodes, Predicate<Node> isWet) {
        this(evaluator, maxVisitedNodes, isWet, StepPrices.NONE);
    }

    /**
     * Makes a finder with no toll.
     *
     * @param evaluator the node evaluator of the searches
     * @param maxVisitedNodes how many nodes one search looks at
     * @param isWet whether the animal is in water at a node; water in which it wades counts
     * @param prices what a step costs besides its length. The evaluator takes the prices of the
     *     steps back at the start of each {@code getNeighbors}
     */
    TollPathFinder(
            NodeEvaluator evaluator,
            int maxVisitedNodes,
            Predicate<Node> isWet,
            StepPrices prices) {
        super(evaluator, maxVisitedNodes);
        this.maxVisitedNodes = maxVisitedNodes;
        this.isWet = Objects.requireNonNull(isWet, "isWet");
        this.prices = Objects.requireNonNull(prices, "prices");
    }

    /** Vanilla sets the number again when the animal sees farther or less far. */
    @Override
    public void setMaxVisitedNodes(int maxVisitedNodes) {
        super.setMaxVisitedNodes(maxVisitedNodes);
        this.maxVisitedNodes = maxVisitedNodes;
    }

    /** Returns how many nodes a search looks at with a part of vanilla's number. */
    int nodesOf(float visitedShare) {
        return (int) (this.maxVisitedNodes * visitedShare);
    }

    /** Returns the part of vanilla's number that a count of nodes is; it can be above 1. */
    float shareOf(int nodes) {
        return nodes / (float) this.maxVisitedNodes;
    }

    /**
     * Sets the toll of the next searches.
     *
     * @param toll the extra price of one step between land and water; 0 for none
     */
    void setToll(double toll) {
        this.toll = (float) toll;
    }

    /** Sets what runs when vanilla's navigation wants a search. Without it the search runs. */
    void setEntry(Entry entry) {
        this.entry = Objects.requireNonNull(entry, "entry");
    }

    @Override
    public @Nullable Path findPath(
            PathNavigationRegion region,
            Mob mob,
            Set<BlockPos> targets,
            float maxPathLength,
            int reachRange,
            float visitedShare) {
        return this.entry == null
                ? this.run(region, mob, targets, maxPathLength, reachRange, visitedShare)
                : this.entry.search(region, targets, maxPathLength, reachRange, visitedShare);
    }

    /** Runs one search now. The parameters are those of vanilla's {@code findPath}. */
    @Nullable
    Path run(
            PathNavigationRegion region,
            Mob mob,
            Set<BlockPos> targets,
            float maxPathLength,
            int reachRange,
            float visitedShare) {
        try {
            return super.findPath(region, mob, targets, maxPathLength, reachRange, visitedShare);
        } finally {
            this.prices.endSearch();
        }
    }

    /**
     * Vanilla asks this once for each step, right before it reads the price of the node to which
     * the step goes.
     */
    @Override
    protected float distance(Node from, Node to) {
        this.prices.charge(from, to);
        float distance = super.distance(from, to);
        return this.toll > 0 && this.isWet.test(from) != this.isWet.test(to)
                ? distance + this.toll
                : distance;
    }

    /**
     * Returns the length limit of a search with a toll: a path over one stream may be as long as
     * without one.
     *
     * @param given the length limit with no toll, in blocks
     * @param bankToll the toll
     */
    static float lengthLimit(float given, double bankToll) {
        return (float) (given + TOLLED_BANKS * bankToll);
    }
}
