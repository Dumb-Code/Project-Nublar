package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.PathNavigationRegion;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.NodeEvaluator;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import net.minecraft.world.level.pathfinder.Target;
import org.junit.jupiter.api.Test;

/**
 * The bank toll, with vanilla's own search over one row of places: {@code .} is land, {@code w} is
 * water in which the animal wades, {@code s} is water in which it swims. A step is one block long.
 */
class TollPathFinderTest {
    private static final double EXACT = 1.0E-4;
    private static final double TOLL = 4;
    private static final float WADE_PRICE = 1;
    private static final float SWIM_PRICE = 8;

    /** Longer than each row of these tests, with four tolls. */
    private static final float MAX_LENGTH = 100;

    @Test
    void eachChangeBetweenLandAndWaterCostsTheToll() {
        // 2 steps and 2 places of swim water, for the first place of a path has no price.
        assertEquals(18, cost("sss", TOLL), EXACT);
        // Each of these rows has 8 steps and 2 places of swim water, so its base is 24.
        assertEquals(28, cost(".......ss", TOLL), EXACT);
        assertEquals(32, cost("...ss....", TOLL), EXACT);
        assertEquals(40, cost("..s..s...", TOLL), EXACT);
    }

    @Test
    void aTenCellSwimAfterOneEntryCostsOneToll() {
        // 10 steps, 10 places of swim water, one toll.
        assertEquals(94, cost(".ssssssssss", TOLL), EXACT);
    }

    @Test
    void aFordPaysItsWadePriceAndTwoTolls() {
        // 5 steps, 2 places to wade, two tolls.
        assertEquals(15, cost(".ww...", TOLL), EXACT);
    }

    @Test
    void aTollOfZeroIsTheBaseCost() {
        for (String row : new String[] {".......ss", "...ss....", "..s..s..."}) {
            assertEquals(24, cost(row, 0), EXACT, row);
        }
    }

    @Test
    void theLengthLimitGrowsByTwoTolls() {
        assertEquals(43, TollPathFinder.lengthLimit(35, 4), EXACT);
        assertEquals(35, TollPathFinder.lengthLimit(35, 0), EXACT);
        assertEquals(99, TollPathFinder.lengthLimit(35, 32), EXACT);
    }

    /** The cost of the way from the first place of a row to the last one. */
    private static double cost(String row, double toll) {
        TollPathFinder finder =
                new TollPathFinder(new Row(row), 1_000, node -> row.charAt(node.x) != '.');
        finder.setToll(toll);
        BlockPos goal = new BlockPos(row.length() - 1, 0, 0);
        Path path = finder.findPath(null, null, Set.of(goal), MAX_LENGTH, 0, 1);
        assertNotNull(path);
        assertTrue(path.canReach());
        return path.getEndNode().g;
    }

    /** A world of one row of places. */
    private static final class Row extends NodeEvaluator {
        private final String places;

        Row(String places) {
            this.places = places;
        }

        @Override
        public void prepare(PathNavigationRegion level, Mob entity) {
            this.nodes.clear();
        }

        @Override
        public Node getStart() {
            return this.getNode(0, 0, 0);
        }

        @Override
        public Target getTarget(double x, double y, double z) {
            return this.getTargetNodeAt(x, y, z);
        }

        @Override
        public int getNeighbors(Node[] neighbors, Node from) {
            int count = 0;
            for (int x = from.x - 1; x <= from.x + 1; x += 2) {
                if (x < 0 || x >= this.places.length()) {
                    continue;
                }
                Node node = this.getNode(x, 0, 0);
                node.costMalus =
                        switch (this.places.charAt(x)) {
                            case 'w' -> WADE_PRICE;
                            case 's' -> SWIM_PRICE;
                            default -> 0;
                        };
                if (!node.closed) {
                    neighbors[count++] = node;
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
