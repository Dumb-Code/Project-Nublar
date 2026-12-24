package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import java.util.Objects;
import java.util.function.Predicate;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.NodeEvaluator;
import net.minecraft.world.level.pathfinder.PathFinder;

/**
 * Vanilla's path search with one more price: a step between land and water pays the bank toll
 * (D743), so a path goes through one long stretch of water and not through three short ones.
 *
 * <p>Vanilla knows a price for a node only, and the toll belongs to a step. So the toll goes into
 * the length of the step, which vanilla also counts against the longest path: {@link #lengthLimit}
 * makes up for it.
 */
final class TollPathFinder extends PathFinder {
    /** One stream has two banks. A guess of what is enough. */
    private static final int TOLLED_BANKS = 2;

    private final Predicate<Node> isWet;
    private float toll;

    /**
     * Makes a finder with no toll.
     *
     * @param evaluator the node evaluator of the searches
     * @param maxVisitedNodes how many nodes one search looks at
     * @param isWet whether the animal is in water at a node; water in which it wades counts
     */
    TollPathFinder(NodeEvaluator evaluator, int maxVisitedNodes, Predicate<Node> isWet) {
        super(evaluator, maxVisitedNodes);
        this.isWet = Objects.requireNonNull(isWet, "isWet");
    }

    /**
     * Sets the toll of the next searches.
     *
     * @param toll the extra price of one step between land and water; 0 for none
     */
    void setToll(double toll) {
        this.toll = (float) toll;
    }

    @Override
    protected float distance(Node from, Node to) {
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
