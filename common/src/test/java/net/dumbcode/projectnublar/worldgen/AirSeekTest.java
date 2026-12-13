package net.dumbcode.projectnublar.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.junit.jupiter.api.Test;

class AirSeekTest {
    private static final int SEEDS = 500;

    @Test
    void aSiteIsHostStoneInsideTheAreaThatTouchesAir() {
        var cave = new Cave(box(3, 18, 3, 9, 24, 9), pos -> true);
        var area = AirSeek.area(new BlockPos(2, 21, 2), 15, 30);
        for (int seed = 0; seed < SEEDS; seed++) {
            var site = AirSeek.find(cave, area, RandomSource.create(seed));
            assertNotNull(site, "No site for seed " + seed);
            assertTrue(area.isInside(site), "Site outside the area: " + site);
            assertTrue(cave.isSite(site), "Not a site: " + site);
            assertTrue(touchesAir(cave, site), "Site touches no air: " + site);
        }
    }

    @Test
    void solidStoneHasNoSite() {
        var stone = new Cave(Set.of(), pos -> true);
        var area = AirSeek.area(new BlockPos(8, 40, 8), 30, 50);
        for (int seed = 0; seed < SEEDS; seed++) {
            assertNull(AirSeek.find(stone, area, RandomSource.create(seed)));
        }
    }

    @Test
    void airWithNoSiteBesideItHasNoSite() {
        // Dirt around the cave: air, but nothing a fossil may replace.
        var dirt = new Cave(box(5, 20, 5, 7, 22, 7), pos -> false);
        var area = AirSeek.area(new BlockPos(6, 21, 6), 15, 30);
        for (int seed = 0; seed < SEEDS; seed++) {
            assertNull(AirSeek.find(dirt, area, RandomSource.create(seed)));
        }
    }

    @Test
    void onlySitesOfTheGroundAreReturned() {
        // Only the cave's floor layer and below are sites, as for a vein whose biome group
        // ends under the cave.
        var cave = new Cave(box(5, 21, 5, 7, 23, 7), pos -> pos.getY() <= 20);
        var area = AirSeek.area(new BlockPos(6, 22, 6), 15, 30);
        for (int seed = 0; seed < SEEDS; seed++) {
            var site = AirSeek.find(cave, area, RandomSource.create(seed));
            if (site != null) {
                assertEquals(20, site.getY(), "Expected the cave floor, got " + site);
            }
        }
    }

    @Test
    void airOutsideTheLayersCountsOnlyThroughASiteInside() {
        // The cave starts one layer above the area: only the area's top layer touches it.
        var cave = new Cave(box(0, 31, 0, 15, 33, 15), pos -> true);
        var area = AirSeek.area(new BlockPos(8, 28, 8), 27, 30);
        for (int seed = 0; seed < SEEDS; seed++) {
            var site = AirSeek.find(cave, area, RandomSource.create(seed));
            assertNotNull(site, "No site for seed " + seed);
            assertEquals(30, site.getY(), "Expected the area's top layer, got " + site);
        }
        var far = new Cave(box(0, 32, 0, 15, 33, 15), pos -> true);
        for (int seed = 0; seed < SEEDS; seed++) {
            assertNull(AirSeek.find(far, area, RandomSource.create(seed)));
        }
    }

    @Test
    void airInTheNextChunkGivesASiteOnThisSideOfTheBorder() {
        var cave = new Cave(box(16, 20, 0, 18, 22, 15), pos -> true);
        var area = AirSeek.area(new BlockPos(12, 21, 8), 15, 30);
        for (int seed = 0; seed < SEEDS; seed++) {
            var site = AirSeek.find(cave, area, RandomSource.create(seed));
            if (site != null) {
                assertEquals(15, site.getX(), "Expected the chunk's last column, got " + site);
            }
        }
    }

    @Test
    void theSameSeedGivesTheSameSite() {
        var cave = new Cave(box(1, 18, 9, 4, 19, 14), pos -> true);
        var area = AirSeek.area(new BlockPos(6, 20, 6), 10, 30);
        for (int seed = 0; seed < 50; seed++) {
            assertEquals(
                    AirSeek.find(cave, area, RandomSource.create(seed)),
                    AirSeek.find(cave, area, RandomSource.create(seed)));
        }
    }

    @Test
    void theAreaIsTheRadiusAroundTheOriginCutToItsChunk() {
        assertBox(AirSeek.area(new BlockPos(3, 40, 30), 10, 20), 0, 10, 22, 11, 20, 31);
        assertBox(AirSeek.area(new BlockPos(8, 0, 8), -5, 5), 0, -5, 0, 15, 5, 15);
        assertBox(AirSeek.area(new BlockPos(-1, 0, -17), 2, 2), -9, 2, -25, -1, 2, -17);
        assertBox(AirSeek.area(new BlockPos(-16, 0, 31), 0, 0), -16, 0, 23, -8, 0, 31);
    }

    @Test
    void anAreaWithNoLayerIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> AirSeek.area(BlockPos.ZERO, 5, 4));
    }

    private static void assertBox(
            BoundingBox box, int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        assertEquals(new BoundingBox(minX, minY, minZ, maxX, maxY, maxZ), box);
    }

    private static boolean touchesAir(AirSeek.Ground ground, BlockPos pos) {
        for (Direction face : Direction.values()) {
            if (ground.isAir(pos.relative(face))) {
                return true;
            }
        }
        return false;
    }

    private static Set<BlockPos> box(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        var air = new HashSet<BlockPos>();
        for (var pos : BlockPos.betweenClosed(minX, minY, minZ, maxX, maxY, maxZ)) {
            air.add(pos.immutable());
        }
        return air;
    }

    /**
     * Air at the given positions; every other block is a site when {@code site} accepts it, and
     * otherwise a block that a fossil may not replace.
     */
    private record Cave(Set<BlockPos> air, Predicate<BlockPos> site) implements AirSeek.Ground {
        @Override
        public boolean isAir(BlockPos pos) {
            return air.contains(pos);
        }

        @Override
        public boolean isSite(BlockPos pos) {
            return !air.contains(pos) && site.test(pos);
        }
    }
}
