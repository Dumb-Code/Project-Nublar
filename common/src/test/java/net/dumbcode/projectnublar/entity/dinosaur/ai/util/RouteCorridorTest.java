package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/**
 * Tests which changed blocks mark a path. The path leads from block x 0 to block x 40 at z 0, on a
 * floor at height 64. The feet are at x 12, and the animal walks to the place at x 13.
 */
class RouteCorridorTest {
    private static final double RANGE = 8;
    private static final int LAST_X = 40;
    private static final int FLOOR = 64;
    private static final int NEXT = 13;
    private static final Vec3 FEET = new Vec3(12.5, FLOOR, 0.5);

    @Test
    void aBlockSevenBlocksBesideTheRouteMarksItAndOneNineBlocksAwayDoesNot() {
        assertTrue(isMarkedBy(new BlockPos(20, FLOOR, 7)));
        assertTrue(isMarkedBy(new BlockPos(20, FLOOR, -7)));
        assertFalse(isMarkedBy(new BlockPos(20, FLOOR, 9)));
        assertFalse(isMarkedBy(new BlockPos(20, FLOOR, -9)));
    }

    @Test
    void aBlockTenBlocksBehindTheFeetDoesNotMarkIt() {
        assertFalse(isMarkedBy(new BlockPos(2, FLOOR, 0)));
        assertTrue(isMarkedBy(new BlockPos(5, FLOOR, 0)));
    }

    /** The box of the next place begins at x 8, but the animal has walked past that place. */
    @Test
    void aBlockBesideAPlaceThatTheAnimalWalkedPastDoesNotMarkIt() {
        RouteCorridor route = straightRoute(0.5);
        route.noteChange(new BlockPos(4, FLOOR, 0), new Vec3(14.5, FLOOR, 0.5), 15);
        assertFalse(route.isMarked());
    }

    @Test
    void exactlyEightBlocksMarksItAndALittleMoreDoesNot() {
        BlockPos block = new BlockPos(20, FLOOR, 8);
        RouteCorridor route = straightRoute(0.5);
        route.noteChange(block, FEET, NEXT);
        assertTrue(route.isMarked());

        RouteCorridor aside = straightRoute(0.49);
        aside.noteChange(block, FEET, NEXT);
        assertFalse(aside.isMarked());
    }

    @Test
    void aBlockAboveOrBelowTheRouteCountsByItsHeight() {
        assertTrue(isMarkedBy(new BlockPos(20, FLOOR + 8, 0)));
        assertFalse(isMarkedBy(new BlockPos(20, FLOOR + 9, 0)));
        assertFalse(isMarkedBy(new BlockPos(20, FLOOR - 9, 0)));
    }

    /** The two places are 20 blocks apart, so the block is more than 8 from both. */
    @Test
    void theWayBetweenTwoPlacesCountsAndNotOnlyThePlaces() {
        RouteCorridor route =
                new RouteCorridor(new double[] {0.5, FLOOR, 0.5, 20.5, FLOOR, 0.5}, RANGE);
        // The feet are at the first place, so only the second segment test can see the block.
        route.noteChange(new BlockPos(10, FLOOR, 8), new Vec3(0.5, FLOOR, 0.5), 0);
        assertTrue(route.isMarked());
    }

    @Test
    void theWayFromTheFeetToTheLastPlaceCounts() {
        double[] end = {30.5, FLOOR, 0.5};
        RouteCorridor route = new RouteCorridor(end, RANGE);
        route.noteChange(new BlockPos(20, FLOOR, 7), FEET, 0);
        assertTrue(route.isMarked());

        RouteCorridor free = new RouteCorridor(end, RANGE);
        free.noteChange(new BlockPos(20, FLOOR, 9), FEET, 0);
        assertFalse(free.isMarked());
    }

    /** Each segment lies in one box, also the first and the last one of a box. */
    @Test
    void aBlockBesideEachPlaceBeforeTheAnimalMarksIt() {
        for (int x = NEXT; x <= LAST_X; x++) {
            assertTrue(isMarkedBy(new BlockPos(x, FLOOR, 8)), "x " + x);
            assertFalse(isMarkedBy(new BlockPos(x, FLOOR, 9)), "x " + x);
        }
        assertTrue(isMarkedBy(new BlockPos(LAST_X + 8, FLOOR, 0)));
        assertFalse(isMarkedBy(new BlockPos(LAST_X + 9, FLOOR, 0)));
    }

    /** Many changes are tested together first, so this may not say no to a block that marks. */
    @Test
    void theTestOfManyBlocksSaysYesToEachBlockThatMarksAndNoToFarOnes() {
        RouteCorridor route = straightRoute(0.5);
        for (BlockPos pos : BlockPos.betweenClosed(-3, FLOOR - 10, -10, 52, FLOOR + 10, 10)) {
            if (isMarkedBy(pos)) {
                assertTrue(route.mayPass(new BoundingBox(pos), FEET), "at " + pos);
            }
        }
        assertFalse(route.mayPass(new BoundingBox(new BlockPos(20, FLOOR, 9)), FEET));
        assertFalse(route.mayPass(new BoundingBox(new BlockPos(20, FLOOR + 9, 0)), FEET));
        assertFalse(route.mayPass(new BoundingBox(49, FLOOR, -5, 90, FLOOR + 2, 5), FEET));
        assertTrue(route.mayPass(new BoundingBox(48, FLOOR, -5, 90, FLOOR + 2, 5), FEET));
        // An animal that was pushed off its way is on its way from there.
        Vec3 aside = new Vec3(12.5, FLOOR, 20.5);
        assertTrue(route.mayPass(new BoundingBox(new BlockPos(12, FLOOR, 28)), aside));
    }

    @Test
    void aMarkedRouteRunsNoTest() {
        RouteCorridor route = straightRoute(0.5);
        CountingPos near = new CountingPos(20, FLOOR, 0);
        route.noteChange(near, FEET, NEXT);
        assertTrue(route.isMarked());
        assertTrue(near.reads > 0);

        CountingPos later = new CountingPos(20, FLOOR, 0);
        route.noteChange(later, FEET, NEXT);
        assertEquals(0, later.reads);
        assertTrue(route.isMarked());
    }

    @Test
    void twoChangesAreAnsweredByOneNewPath() {
        RouteCorridor route = straightRoute(0.5);
        route.noteChange(new BlockPos(20, FLOOR, 0), FEET, NEXT);
        route.noteChange(new BlockPos(30, FLOOR, 0), FEET, NEXT);
        route.clearMark();
        assertFalse(route.isMarked());

        route.noteChange(new BlockPos(30, FLOOR, 0), FEET, NEXT);
        assertTrue(route.isMarked());
    }

    private static boolean isMarkedBy(BlockPos changed) {
        RouteCorridor route = straightRoute(0.5);
        route.noteChange(changed, FEET, NEXT);
        return route.isMarked();
    }

    /** The path to the east, at one z. */
    private static RouteCorridor straightRoute(double z) {
        double[] places = new double[(LAST_X + 1) * 3];
        for (int x = 0; x <= LAST_X; x++) {
            places[3 * x] = x + 0.5;
            places[3 * x + 1] = FLOOR;
            places[3 * x + 2] = z;
        }
        return new RouteCorridor(places, RANGE);
    }

    /** A block that counts how often somebody reads its x. */
    private static final class CountingPos extends BlockPos {
        private int reads;

        CountingPos(int x, int y, int z) {
            super(x, y, z);
        }

        @Override
        public int getX() {
            this.reads++;
            return super.getX();
        }
    }
}
