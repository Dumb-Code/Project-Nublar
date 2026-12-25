package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchCount;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.pathfinder.PathType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * The answers that one search keeps. The "blocks" are numbers in an array that the test changes.
 */
class SearchCacheTest {
    private static final int SIZE = 4;

    private final double[] heights = new double[SIZE * SIZE * SIZE];

    private final SearchCache cache = new SearchCache();
    private int reads;

    @AfterEach
    void turnTheSwitchesOff() {
        SearchCount.compareCache(false);
        SearchCount.bypassCache(false);
    }

    @Test
    void theCacheGivesTheAnswerOfTheUncachedTest() {
        for (int i = 0; i < this.heights.length; i++) {
            this.heights[i] = i % 3 == 0 ? Double.NaN : i / 7.0;
        }
        this.cache.begin(null);
        for (int round = 0; round < 2; round++) {
            for (BlockPos pos : cube()) {
                int x = pos.getX();
                int y = pos.getY();
                int z = pos.getZ();
                double kept = this.cache.floors.at(x, y, z, this::read);
                assertEquals(this.heights[index(x, y, z)], kept, "the height at " + pos);
                boolean isHigh = this.cache.fences.at(x, y, z, (bx, by, bz) -> bx > by);
                assertEquals(x > y, isHigh, "the answer at " + pos);
            }
        }
        assertEquals(this.heights.length, this.reads, "each place is read once");
    }

    /** The height of the feet and the rise belong to the question, not only the place. */
    @Test
    void theRoomForAStepIsKeptForItsPlaceItsFeetAndItsRise() {
        this.cache.begin(null);
        long node = new BlockPos(1, 1, 1).asLong();
        assertTrue(this.cache.hasRoom(node, 1, 2, () -> true));
        assertTrue(this.cache.hasRoom(node, 1, 2, () -> false), "it is not kept");
        assertFalse(this.cache.hasRoom(node, 1, 2.5, () -> false), "another rise");
        assertFalse(this.cache.hasRoom(node, 1.5, 2, () -> false), "other feet");
    }

    @Test
    void theCacheIsEmptyAfterTheSearch() {
        this.cache.begin(null);
        for (BlockPos pos : cube()) {
            this.cache.floors.at(pos.getX(), pos.getY(), pos.getZ(), this::read);
        }
        this.cache.blockTypes.at(0, 0, 0, (x, y, z) -> PathType.WALKABLE);
        this.cache.hasRoom(0, 0, 0, () -> true);
        assertEquals(this.heights.length + 2, this.cache.size());

        this.cache.end();
        assertEquals(0, this.cache.size());

        // A block that changed between two searches is read again, also with no end between them.
        this.cache.begin(null);
        assertEquals(0, this.cache.floors.at(1, 1, 1, this::read));
        this.heights[index(1, 1, 1)] = 3;
        this.cache.begin(null);
        assertEquals(3, this.cache.floors.at(1, 1, 1, this::read));
    }

    @Test
    void withTheCompareSwitchAWrongAnswerFails() {
        SearchCount.compareCache(true);
        this.cache.begin(null);
        this.cache.floors.at(1, 1, 1, this::read);
        this.cache.floors.at(1, 1, 1, this::read);
        this.heights[index(1, 1, 1)] = 3;
        assertThrows(IllegalStateException.class, () -> this.cache.floors.at(1, 1, 1, this::read));
    }

    @Test
    void withTheBypassSwitchNothingIsKept() {
        SearchCount.bypassCache(true);
        this.cache.begin(null);
        assertEquals(0, this.cache.floors.at(1, 1, 1, this::read));
        this.heights[index(1, 1, 1)] = 3;
        assertEquals(3, this.cache.floors.at(1, 1, 1, this::read));
        assertEquals(0, this.cache.size());
    }

    private double read(int x, int y, int z) {
        this.reads++;
        return this.heights[index(x, y, z)];
    }

    private static int index(int x, int y, int z) {
        return (x * SIZE + y) * SIZE + z;
    }

    private static Iterable<BlockPos> cube() {
        return BlockPos.betweenClosed(0, 0, 0, SIZE - 1, SIZE - 1, SIZE - 1);
    }
}
