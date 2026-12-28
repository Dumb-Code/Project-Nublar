package net.dumbcode.projectnublar.entity.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.dumbcode.projectnublar.entity.dinosaur.RoomRecord.Result;
import net.dumbcode.projectnublar.entity.dinosaur.RoomRules.Fill;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

/**
 * Tests how the ground of an animal is measured. The land is a fake one: a height for each column,
 * with walls, fences and water.
 */
class RoomRulesTest {
    private static final int GROUND = 64;
    private static final int WHOLE = Integer.MAX_VALUE;

    /** The deepest drop of a calm animal. */
    private static final double DROP = 3;

    // The fill.

    @Test
    void aTwoBlockStepIsNotEnteredWithAStepOfOne() {
        Land land = Land.pen(10, 5);
        land.raise(5, 9, 0, 4, 2);

        assertEquals(25, land.measure(1).cells());
        assertEquals(50, land.measure(2.5).cells());
        // Two steps of one block each are a way.
        land.raise(5, 5, 0, 4, 1);
        assertEquals(50, land.measure(1).cells());
    }

    @Test
    void aThreeBlockDropIsEnteredAndAFourBlockDropIsNot() {
        Land land = Land.pen(10, 5);
        land.raise(5, 9, 0, 4, -3);
        assertEquals(50, land.measure(1).cells());

        land.raise(5, 9, 0, 4, -4);
        Fill fill = land.measure(1);
        assertEquals(25, fill.cells());
        assertEquals(Result.COMPLETE, fill.result());
    }

    @Test
    void aFordIsFloorAndDeepWaterIsCrossedButNoFloor() {
        Land land = Land.pen(10, 1);
        land.water(3, 3, Water.FORD);
        land.water(5, 6, Water.DEEP);

        Fill fill = land.measure(1);

        assertEquals(10, fill.cells());
        assertEquals(8, fill.floorCells());
        assertTrue(fill.contains(BlockPos.asLong(3, GROUND - 1, 0)), "the bottom of the ford");
        assertTrue(fill.contains(BlockPos.asLong(5, GROUND, 0)), "deep water is a part of it");
        assertTrue(fill.contains(BlockPos.asLong(9, GROUND, 0)), "the far bank");
    }

    @Test
    void aFenceThatTheBodyCouldJumpIsAnEdge() {
        Land land = Land.pen(10, 5);
        land.fence(5, 0, 4);

        Fill fill = land.measure(1);

        assertEquals(25, fill.cells());
        assertEquals(Result.COMPLETE, fill.result());
    }

    @Test
    void aColumnThatDoesNotTickGivesUnknownAndLoadsNoChunk() {
        // The land ends at x 16, and there is more pen on both sides of the start.
        Land land = Land.pen(40, 5);
        land.lastLoadedX = 15;

        Fill fill = land.measure(1);

        assertEquals(Result.UNKNOWN, fill.result());
        assertEquals(16 * 5, fill.cells());
        assertEquals(Set.of(1L), fill.closedChunks());
        assertEquals(0, land.loads, "columns that were read and do not tick");
    }

    /** An animal far from the player: the fill goes on in the land that ticks. */
    @Test
    void aFillGoesOnPastLandThatDoesNotTickAndStillReadsOpen() {
        Land land = Land.pen(400, 400);
        land.lastLoadedX = 159;
        assertEquals(Result.OPEN, land.measure(1).result());
    }

    @Test
    void atTheCapTheResultIsOpen() {
        // 128 times 128 is 16,384.
        assertEquals(Result.COMPLETE, Land.pen(129, 127).measure(1).result());
        assertEquals(Result.OPEN, Land.pen(128, 128).measure(1).result());
        assertEquals(16_383, Land.pen(129, 127).measure(1).cells());
    }

    @Test
    void aFillInPartsTakesNoMoreThanItsBudgetAndFindsTheSame() {
        Land land = Land.pen(60, 60);
        Fill fill = land.begin(1);
        int parts = 0;
        while (fill.result() == null) {
            int before = fill.cells();
            int count = fill.advance(land, 100);
            assertTrue(count <= 100, "a part is too large");
            assertTrue(fill.cells() - before <= count, "it added more cells than it counted");
            parts++;
        }
        assertEquals(3_600, fill.cells());
        assertTrue(parts >= 36, "only " + parts + " parts");
    }

    @Test
    void aCellOnFreeGroundCountsAsOneAndEachFullStandTestAsEight() {
        // A lane of 10 cells: 9 are new, and 22 sides are closed.
        Land flat = Land.pen(10, 1);
        assertEquals(9 + 8 * 22, flat.begin(1).advance(flat, WHOLE));
        // Now one cell is a step higher. Its 2 new cells are tested in full, and also the ways
        // back.
        Land uneven = Land.pen(10, 1);
        uneven.raise(5, 5, 0, 0, 1);
        assertEquals(7 + 8 * (22 + 4), uneven.begin(1).advance(uneven, WHOLE));
    }

    @Test
    void theBoundaryHoldsTheCellsWithAClosedSide() {
        Fill fill = Land.pen(5, 4).measure(1);
        assertEquals(20 - 3 * 2, fill.boundary().size());
        assertFalse(fill.boundary().contains(BlockPos.asLong(2, GROUND, 1)));
        assertTrue(fill.boundary().contains(BlockPos.asLong(0, GROUND, 1)));
    }

    @Test
    void aBlockAtABodyUnderItOrBesideItTouchesTheGround() {
        Fill fill = Land.pen(5, 5).measure(1);
        double height = 2.39;
        assertTrue(fill.isTouchedBy(new BlockPos(2, GROUND, 2), height), "at the feet");
        assertTrue(fill.isTouchedBy(new BlockPos(2, GROUND + 2, 2), height), "at the head");
        assertTrue(fill.isTouchedBy(new BlockPos(2, GROUND - 1, 2), height), "the ground");
        assertTrue(fill.isTouchedBy(new BlockPos(5, GROUND, 2), height), "in the wall");
        assertTrue(fill.isTouchedBy(new BlockPos(5, GROUND - 4, 2), height), "foot of a drop");
        assertFalse(fill.isTouchedBy(new BlockPos(2, GROUND + 4, 2), height), "far above");
        assertFalse(fill.isTouchedBy(new BlockPos(2, GROUND - 2, 2), height), "below the ground");
        assertFalse(fill.isTouchedBy(new BlockPos(6, GROUND, 2), height), "behind the wall");
    }

    /** A block of stone on the bottom of a pool makes a ford of one of its columns. */
    @Test
    void aBlockOnTheBottomOfAPoolTouchesTheGround() {
        Land land = Land.pen(11, 11);
        for (int z = 2; z <= 8; z++) {
            for (int x = 2; x <= 8; x++) {
                land.waters.put(Land.key(x, z), Water.DEEP);
            }
        }
        Fill fill = land.measure(1);
        assertFalse(fill.boundary().contains(BlockPos.asLong(5, GROUND, 5)));
        double height = 2.39;
        assertTrue(fill.isTouchedBy(new BlockPos(5, GROUND - 2, 5), height), "a ford");
        assertFalse(fill.isTouchedBy(new BlockPos(5, GROUND - 5, 5), height), "far below");
    }

    // The places.

    /** A Triceratops of 1.45 blocks stands with its middle on a corner of four blocks. */
    @Test
    void aBodyOfTwoColumnsHasItsCellAtTheCornerWhereItsMiddleIs() {
        assertEquals(1, RoomRules.columnsOf(0.8));
        assertEquals(2, RoomRules.columnsOf(1.45));
        assertEquals(3, RoomRules.columnsOf(2.37));
        assertEquals(2, RoomRules.columnsOf(2), "a body of exactly two blocks");
        assertEquals(7.5, RoomRules.middleOf(7, 1));
        assertEquals(7, RoomRules.middleOf(7, 2));
        assertEquals(7, RoomRules.cellOf(6.6, 2));
        assertEquals(7, RoomRules.cellOf(7.4, 2));
        assertEquals(6, RoomRules.firstColumn(7, 2));
        assertEquals(6, RoomRules.firstColumn(7, 3));
        assertEquals(7, RoomRules.firstColumn(7, 1));
    }

    @Test
    void bodiesOfOneHalfBlockOfWidthAndOneBlockOfHeightShareARecord() {
        assertEquals(RoomRules.bodyKey(0.8, 2.39), RoomRules.bodyKey(0.6, 2.1));
        assertFalse(RoomRules.bodyKey(0.8, 2.39) == RoomRules.bodyKey(0.5, 2.39));
        assertFalse(RoomRules.bodyKey(0.8, 2.39) == RoomRules.bodyKey(0.8, 2));
    }

    /** A fence stands in column 10. A Velociraptor of 0.67 blocks leans on it from both sides. */
    @Test
    void aSmallBodyThatLeansOnAFenceIsOnlyInTheGroundOnItsOwnSide() {
        Land land = Land.pen(20, 20);
        land.fence(10, 0, 19);
        Fill ground = land.measure(1);
        assertTrue(ground.holdsBody(10.04, GROUND, 5.5, 1), "from inside");
        assertFalse(ground.holdsBody(10.96, GROUND, 5.5, 1), "from outside");

        Fill inside = new Fill(1, 1, DROP);
        assertTrue(inside.begin(land, 10.04, GROUND, 5.5));
        assertTrue(inside.contains(BlockPos.asLong(9, GROUND, 5)));
        Fill outside = new Fill(1, 1, DROP);
        assertTrue(outside.begin(land, 10.96, GROUND, 5.5));
        assertTrue(outside.contains(BlockPos.asLong(11, GROUND, 5)));
    }

    /**
     * An oak fence stands in the columns 0 of both axes. A Triceratops leans on it in the corner
     * with its middle at 1.4, and its first cell without a fence is the one at 2 and 2.
     */
    @Test
    void aWideBodyInTheCornerOfAFenceIsInItsGround() {
        Land land = Land.pen(12, 12);
        land.fence(0, 0, 11);
        land.fence(1, 0, 11);
        for (int x = 2; x < 12; x++) {
            land.fence(x, 0, 1);
        }
        Fill fill = new Fill(2, 1, DROP);
        assertTrue(fill.begin(land, 1.4, GROUND, 1.4), "it finds no ground");
        fill.advance(land, WHOLE);
        assertEquals(100, fill.cells());
        assertTrue(fill.holdsBody(1.4, GROUND, 1.4, 1), "it is outside of its pen");
        assertFalse(fill.holdsBody(-0.4, GROUND, -0.4, 1), "a body behind the corner");
    }

    private enum Water {
        /** The body stands on the bottom, one block down. */
        FORD,
        /** The body swims at the height of the bank. */
        DEEP
    }

    /** A flat pen with walls round it; the body starts in its corner at (0, 0). */
    private static final class Land implements RoomRules.Ground {
        private final int sizeX;
        private final int sizeZ;
        private final Map<Long, Integer> heights = new HashMap<>();
        private final Map<Long, Water> waters = new HashMap<>();
        private final Set<Long> fences = new HashSet<>();
        private int lastLoadedX = Integer.MAX_VALUE;
        private int loads;

        private Land(int sizeX, int sizeZ) {
            this.sizeX = sizeX;
            this.sizeZ = sizeZ;
        }

        static Land pen(int sizeX, int sizeZ) {
            return new Land(sizeX, sizeZ);
        }

        void raise(int firstX, int lastX, int firstZ, int lastZ, int blocks) {
            for (int x = firstX; x <= lastX; x++) {
                for (int z = firstZ; z <= lastZ; z++) {
                    this.heights.put(key(x, z), GROUND + blocks);
                }
            }
        }

        void water(int firstX, int lastX, Water water) {
            for (int x = firstX; x <= lastX; x++) {
                this.waters.put(key(x, 0), water);
            }
        }

        void fence(int x, int firstZ, int lastZ) {
            for (int z = firstZ; z <= lastZ; z++) {
                this.fences.add(key(x, z));
            }
        }

        Fill begin(double step) {
            Fill fill = new Fill(1, step, DROP);
            assertTrue(fill.begin(this, 0.5, GROUND, 0.5), "no place to begin at");
            assertNull(fill.result());
            return fill;
        }

        Fill measure(double step) {
            Fill fill = this.begin(step);
            fill.advance(this, WHOLE);
            return fill;
        }

        private static long key(int x, int z) {
            return BlockPos.asLong(x, 0, z);
        }

        private boolean isClosed(int x, int z) {
            if (!this.ticks(x, z)) {
                this.loads++;
            }
            return x < 0
                    || z < 0
                    || x >= this.sizeX
                    || z >= this.sizeZ
                    || this.fences.contains(key(x, z));
        }

        @Override
        public boolean ticks(int x, int z) {
            return x <= this.lastLoadedX;
        }

        @Override
        public boolean isFree(int x, double feet, int z) {
            return !this.isClosed(x, z)
                    && !this.waters.containsKey(key(x, z))
                    && this.heights.getOrDefault(key(x, z), GROUND) == feet;
        }

        @Override
        public double standAt(int x, double feet, int z, boolean swims) {
            Water water = this.waters.get(key(x, z));
            if (this.isClosed(x, z) || water == Water.DEEP) {
                return Double.NaN;
            }
            return water == Water.FORD ? GROUND - 1 : this.heights.getOrDefault(key(x, z), GROUND);
        }

        @Override
        public double swimAt(int x, double feet, int z) {
            boolean isDeep = this.waters.get(key(x, z)) == Water.DEEP;
            return !this.isClosed(x, z) && isDeep ? GROUND : Double.NaN;
        }
    }
}
