package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.CornerCost;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.PathNavigationRegion;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.NodeEvaluator;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import net.minecraft.world.level.pathfinder.Target;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.Test;

/** What a step costs besides its length, and that vanilla's own search reads it that way. */
class CornerCostTest {
    private static final double EXACT = 1.0E-4;
    private static final float CORNER = 4;
    private static final float AVOIDED = 16;

    /** A Tyrannosaurus: nose 4.09, tail 6.71, two block columns. Both ends lie in the third row. */
    private static final CornerCost.Ends LONG = new CornerCost.Ends(4.09, 6.71, 2.8, 2.8, 2);

    /** An animal that reaches 2 blocks to both sides. */
    private static final CornerCost.Ends SHORT = new CornerCost.Ends(2, 2, 2.8, 2.8, 2);

    // The price of a step.

    @Test
    void aTurnWithASolidNoseCellCostsFourAndWithBothEightAndAStraightStepNothing() {
        Node before = node(0, 0);
        Node corner = node(5, 0);
        Node side = node(5, 1);
        Node straight = node(6, 0);
        Node slant = node(6, 1);
        // The middle of the body at the corner is (6, 1). After the turn to the south its nose is
        // at z 5.09 and its tail at z -5.71.
        Set<BlockPos> nose = Set.of(new BlockPos(6, 2, 5));
        Set<BlockPos> both = Set.of(new BlockPos(6, 2, 5), new BlockPos(6, 2, -6));

        assertEquals(0, price(LONG, Set.of(), before, corner, side));
        assertEquals(4, price(LONG, nose, before, corner, side));
        assertEquals(8, price(LONG, both, before, corner, side));
        assertEquals(0, price(SHORT, both, before, corner, side), "a short body");
        assertEquals(0, price(LONG, both, null, corner, side), "the first step");

        // Straight on, and a turn by 45 degrees: with a wall round everything they are free.
        assertEquals(0, stepInRock(before, corner, straight));
        assertEquals(0, stepInRock(before, corner, slant));
        assertEquals(8, stepInRock(before, corner, side));
        assertEquals(8, stepInRock(before, corner, node(4, 0)), "a turn right round");
        // From a slant, a turn by 90 degrees.
        assertEquals(8, stepInRock(node(4, -1), corner, node(4, 1)));
    }

    private static float price(
            CornerCost.Ends ends, Set<BlockPos> solid, @Nullable Node before, Node from, Node to) {
        return CornerCost.stepCost(
                ends, (x, y, z) -> solid.contains(new BlockPos(x, y, z)), before, from, to);
    }

    private static float stepInRock(Node before, Node from, Node to) {
        return CornerCost.stepCost(LONG, (x, y, z) -> true, before, from, to);
    }

    // The search. A step from x 1 to x 2 has the price of the test.

    @Test
    void theCornerCostIsInTheScoreAndNotInTheWalkedLength() {
        assertStepIsInTheScoreOnly(CORNER);
    }

    @Test
    void aWayThroughTheAvoidedCellsPaysOnce() {
        BlockPos cell = new BlockPos(5, 0, 5);
        Node[] way = new Node[6];
        for (int i = 0; i < way.length; i++) {
            way[i] = new Node(2 + i, 0, 5);
            way[i].cameFrom = i == 0 ? null : way[i - 1];
        }
        List<Integer> paid = new ArrayList<>();
        for (int i = 1; i < way.length; i++) {
            if (FenceAwareNodeEvaluator.entersAvoided(way[i - 1], way[i], cell)) {
                paid.add(way[i].x);
            }
        }
        assertEquals(List.of(4), paid);
    }

    @Test
    void anAnimalThatIsHeldBesideTheAvoidedCellPaysToGoOverIt() {
        BlockPos cell = new BlockPos(5, 0, 5);
        Node start = new Node(4, 0, 5);
        assertTrue(FenceAwareNodeEvaluator.entersAvoided(start, new Node(5, 0, 5), cell));
        assertFalse(FenceAwareNodeEvaluator.entersAvoided(start, new Node(3, 0, 6), cell));
    }

    @Test
    void theAvoidanceTollIsInTheScoreAndNotInTheWalkedLength() {
        assertStepIsInTheScoreOnly(AVOIDED);
    }

    private static void assertStepIsInTheScoreOnly(float price) {
        Maze maze = new Maze("....");
        maze.price(1, 0, 2, 0, price);
        Path path = maze.search(3, 0, 3.5F);
        assertNotNull(path);
        assertTrue(path.canReach(), "the price made the only way too long");
        assertEquals(3, path.getEndNode().walkedDistance, EXACT);
        assertEquals(3 + price, path.getEndNode().g, EXACT);
    }

    /**
     * Two ways of one length lead to the goal at the corner: over x 1 and over z 1. The search
     * comes to the goal by both.
     */
    @Test
    void twoStepsIntoOneNodePayEachItsOwnCost() {
        for (float overX : new float[] {CORNER, 1}) {
            Maze maze = new Maze("..", "..");
            maze.price(1, 0, 1, 1, overX);
            maze.price(0, 1, 1, 1, 1 + CORNER - overX);
            Path path = maze.search(1, 1, 100);
            assertNotNull(path);
            assertEquals(2 + 1, path.getEndNode().g, EXACT, "the step over x costs " + overX);
        }
    }

    @Test
    void aNodeThatPaidACornerCostHasItsOwnCostAgainWhenTheNextNeighboursAreRead() {
        Maze maze = new Maze("....");
        maze.price(1, 0, 2, 0, CORNER);
        maze.ownPrice(2, 0, 1);
        Path path = maze.search(3, 0, 100);
        assertNotNull(path);
        // Three steps, the own price of the place and the price of the step.
        assertEquals(3 + 1 + CORNER, path.getEndNode().g, EXACT);
        assertEquals(3, maze.reads, "the test looked at no neighbours");
        assertEquals(0, maze.wrongPrices, "nodes with the price of a step on them");
    }

    @Test
    void afterASearchNoNodeHoldsAChangedCost() {
        Maze maze = new Maze("....", "....");
        maze.price(1, 0, 2, 0, CORNER);
        maze.price(2, 0, 3, 0, CORNER);
        maze.price(3, 1, 3, 0, CORNER);
        assertNotNull(maze.search(3, 0, 100));
        assertEquals(0, maze.countWrongPrices());

        // Also when the search finds no way, or ends with an error.
        Maze wall = new Maze("..#.");
        wall.price(0, 0, 1, 0, CORNER);
        Path path = wall.search(3, 0, 100);
        assertNotNull(path);
        assertFalse(path.canReach());
        assertEquals(0, wall.countWrongPrices());

        Maze broken = new Maze("....");
        broken.price(0, 0, 1, 0, CORNER);
        broken.price(1, 0, 2, 0, Float.NaN);
        assertThrows(IllegalStateException.class, () -> broken.search(3, 0, 100));
        assertEquals(0, broken.countWrongPrices());
    }

    @Test
    void aNodeThatPaidACornerCostStillServesAsTheSideOfADiagonalStepOfAWideBodyAndAsAJumpLanding() {
        TollPathFinder.Charges charges = new TollPathFinder.Charges();
        Node side = node(1, 0);
        Node landing = node(3, 0);
        landing.costMalus = 1;
        charges.put(side, CORNER);
        charges.put(landing, CORNER);
        charges.put(landing, 2 * CORNER);
        assertEquals(CORNER, side.costMalus);
        assertEquals(1 + 2 * CORNER, landing.costMalus);

        charges.takeBack();
        // Vanilla takes no corner beside a place with a price, for a body wider than a block.
        assertEquals(0, side.costMalus, "it is no side of a corner any more");
        // The mod gives a landing the highest price that it ever had.
        assertEquals(1, Math.max(landing.costMalus, 1), "the landing keeps the price of a step");
    }

    private static Node node(int x, int z) {
        return new Node(x, 0, z);
    }

    /**
     * A flat world of rows of places: {@code .} is free and {@code #} is a wall. The search starts
     * in the corner and goes to the four sides.
     */
    private static final class Maze extends NodeEvaluator implements TollPathFinder.StepPrices {
        private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

        private final String[] rows;
        private final Map<BlockPos, Float> ownPrices = new HashMap<>();
        private final Map<BlockPos, Map<BlockPos, Float>> stepPrices = new HashMap<>();
        private final TollPathFinder.Charges charges = new TollPathFinder.Charges();
        private int reads;
        private int wrongPrices;

        Maze(String... rows) {
            this.rows = rows;
        }

        /** Sets the price of one step. A price that is no number ends the search with an error. */
        void price(int fromX, int fromZ, int toX, int toZ, float price) {
            this.stepPrices
                    .computeIfAbsent(new BlockPos(fromX, 0, fromZ), from -> new HashMap<>())
                    .put(new BlockPos(toX, 0, toZ), price);
        }

        void ownPrice(int x, int z, float price) {
            this.ownPrices.put(new BlockPos(x, 0, z), price);
        }

        @Nullable
        Path search(int x, int z, float maxLength) {
            TollPathFinder finder = new TollPathFinder(this, 1_000, node -> false, this);
            return finder.findPath(null, null, Set.of(new BlockPos(x, 0, z)), maxLength, 0, 1);
        }

        /** Counts the nodes whose price is not their own. */
        int countWrongPrices() {
            int count = 0;
            for (Node node : this.nodes.values()) {
                count += node.costMalus == this.ownPriceOf(node) ? 0 : 1;
            }
            return count;
        }

        private float ownPriceOf(Node node) {
            return this.ownPrices.getOrDefault(node.asBlockPos(), 0F);
        }

        @Override
        public void charge(Node from, Node to) {
            float price =
                    this.stepPrices
                            .getOrDefault(from.asBlockPos(), Map.of())
                            .getOrDefault(to.asBlockPos(), 0F);
            if (Float.isNaN(price)) {
                throw new IllegalStateException("no price");
            }
            this.charges.put(to, price);
        }

        @Override
        public void endSearch() {
            this.charges.takeBack();
        }

        @Override
        public void prepare(PathNavigationRegion level, Mob entity) {
            this.nodes.clear();
        }

        /** The search is over, and the test looks at its nodes. */
        @Override
        public void done() {}

        @Override
        public Node getStart() {
            return this.nodeAt(0, 0);
        }

        @Override
        public Target getTarget(double x, double y, double z) {
            return new Target(this.nodeAt((int) x, (int) z));
        }

        private Node nodeAt(int x, int z) {
            Node node = this.getNode(x, 0, z);
            if (!node.inOpenSet() && !node.closed) {
                node.costMalus = this.ownPriceOf(node);
            }
            return node;
        }

        @Override
        public int getNeighbors(Node[] neighbors, Node from) {
            this.charges.takeBack();
            this.reads++;
            this.wrongPrices += this.countWrongPrices();
            int count = 0;
            for (int[] side : SIDES) {
                int x = from.x + side[0];
                int z = from.z + side[1];
                if (z < 0 || z >= this.rows.length || x < 0 || x >= this.rows[z].length()) {
                    continue;
                }
                if (this.rows[z].charAt(x) == '.' && !this.nodeAt(x, z).closed) {
                    neighbors[count++] = this.nodeAt(x, z);
                }
            }
            return count;
        }

        @Override
        public PathType getPathTypeOfMob(PathfindingContext context, int x, int y, int z, Mob mob) {
            return PathType.WALKABLE;
        }

        @Override
        public PathType getPathType(PathfindingContext context, int x, int y, int z) {
            return PathType.WALKABLE;
        }
    }
}
