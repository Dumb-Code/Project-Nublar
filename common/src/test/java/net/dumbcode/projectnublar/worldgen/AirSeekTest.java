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
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.junit.jupiter.api.Test;

class AirSeekTest {
    @Test
    void aSiteIsHostStoneInsideTheAreaThatTouchesAir() {
        var cave = new Cave(box(3, 18, 3, 9, 24, 9), pos -> true);
        var origin = new BlockPos(2, 21, 2);
        var area = AirSeek.area(origin, 15, 30);
        var site = AirSeek.find(cave, area, origin);
        assertNotNull(site);
        assertTrue(area.isInside(site));
        assertTrue(cave.isSite(site));
        assertTrue(touchesCaveAir(cave, site));
    }

    @Test
    void solidStoneHasNoSite() {
        var stone = new Cave(Set.of(), pos -> true);
        var origin = new BlockPos(8, 40, 8);
        assertNull(AirSeek.find(stone, AirSeek.area(origin, 30, 50), origin));
    }

    @Test
    void airWithNoSiteBesideItHasNoSite() {
        var dirt = new Cave(box(5, 20, 5, 7, 22, 7), pos -> false);
        var origin = new BlockPos(6, 21, 6);
        assertNull(AirSeek.find(dirt, AirSeek.area(origin, 15, 30), origin));
    }

    @Test
    void onlySitesOfTheGroundAreReturned() {
        // The vein's biome group ends at the cave floor.
        var cave = new Cave(box(5, 21, 5, 7, 23, 7), pos -> pos.getY() <= 20);
        var origin = new BlockPos(6, 22, 6);
        assertEquals(origin.below(2), AirSeek.find(cave, AirSeek.area(origin, 15, 30), origin));
    }

    @Test
    void airOutsideTheLayersCountsOnlyThroughASiteInside() {
        var cave = new Cave(box(0, 31, 0, 15, 33, 15), pos -> true);
        var origin = new BlockPos(8, 28, 8);
        var area = AirSeek.area(origin, 27, 30);
        assertEquals(origin.atY(30), AirSeek.find(cave, area, origin));
        var far = new Cave(box(0, 32, 0, 15, 33, 15), pos -> true);
        assertNull(AirSeek.find(far, area, origin));
    }

    @Test
    void airInTheNextChunkGivesASiteOnThisSideOfTheBorder() {
        var cave = new Cave(box(16, 20, 0, 18, 22, 15), pos -> true);
        var origin = new BlockPos(12, 21, 8);
        assertEquals(origin.east(3), AirSeek.find(cave, AirSeek.area(origin, 15, 30), origin));
    }

    @Test
    void theSameGroundGivesTheSameSite() {
        var origin = new BlockPos(6, 20, 6);
        var cave = new Cave(Set.of(origin.west(3), origin.east(3)), pos -> true);
        var area = AirSeek.area(origin, 10, 30);
        var first = AirSeek.find(cave, area, origin);
        assertEquals(origin.west(2), first, "The first equally near site wins");
        assertEquals(first, AirSeek.find(cave, area, origin));
    }

    @Test
    void theAreaIsTheWholeChunkOfTheOrigin() {
        assertBox(AirSeek.area(new BlockPos(3, 40, 30), 10, 20), 0, 10, 16, 15, 20, 31);
        assertBox(AirSeek.area(new BlockPos(8, 0, 8), -5, 5), 0, -5, 0, 15, 5, 15);
        assertBox(AirSeek.area(new BlockPos(-1, 0, -17), 2, 2), -16, 2, -32, -1, 2, -17);
        assertBox(AirSeek.area(new BlockPos(-16, 0, 31), 0, 0), -16, 0, 16, -1, 0, 31);
    }

    @Test
    void aSiteAtTheFarCornerOfTheChunkIsFound() {
        var origin = new BlockPos(0, 20, 0);
        var corner = origin.east(15);
        var cave = new Cave(Set.of(corner.above()), corner::equals);
        assertEquals(corner, AirSeek.find(cave, AirSeek.area(origin, 20, 20), origin));
    }

    @Test
    void theNearestSiteWins() {
        var origin = new BlockPos(8, 20, 8);
        // The nearer air has only a far wall. The second cave has a closer floor.
        var floor = origin.above(3);
        var farWall = origin.west(4);
        var cave =
                new Cave(Set.of(origin.west(3), floor.above()), Set.of(floor, farWall)::contains);
        assertEquals(floor, AirSeek.find(cave, AirSeek.area(origin, 15, 30), origin));
    }

    @Test
    void aChunkWithNoCaveAirGivesNoSite() {
        var origin = new BlockPos(14, 20, 8);
        var cave = new Cave(box(18, 18, 5, 20, 23, 9), pos -> true);
        assertNull(AirSeek.find(cave, AirSeek.area(origin, 15, 30), origin));
    }

    @Test
    void openSkyBesideHostStoneGivesNoSite() {
        var origin = new BlockPos(2, 20, 8);
        var sky = box(4, 21, 8, 4, 31, 8);
        var ground = new Cave(Set.of(), sky, pos -> true);
        assertNull(AirSeek.find(ground, AirSeek.area(origin, 15, 30), origin));
    }

    @Test
    void aCaveWinsOverNearerOpenSky() {
        var origin = new BlockPos(2, 20, 8);
        var sky = box(4, 21, 8, 4, 31, 8);
        var cave = new Cave(Set.of(origin.east(12)), sky, pos -> true);
        assertEquals(origin.east(11), AirSeek.find(cave, AirSeek.area(origin, 15, 30), origin));
    }

    @Test
    void theSearchReadsEachPositionOnce() {
        var origin = new BlockPos(-1, 20, 8);
        var area = AirSeek.area(origin, 15, 30);
        var shell = area.inflatedBy(1);
        var read = new HashSet<BlockPos>();
        var ground =
                new AirSeek.Ground() {
                    @Override
                    public boolean isCaveAir(BlockPos pos) {
                        assertTrue(shell.isInside(pos), () -> "Outside search at " + pos);
                        assertTrue(read.add(pos.immutable()), () -> "Repeated read at " + pos);
                        return pos.getY() > origin.getY();
                    }

                    @Override
                    public boolean isSite(BlockPos pos) {
                        assertTrue(area.isInside(pos), () -> "Outside area at " + pos);
                        return pos.getY() <= origin.getY();
                    }
                };
        assertEquals(origin, AirSeek.find(ground, area, origin));
        assertEquals(18 * 18 * (area.getYSpan() + 2), read.size());
    }

    @Test
    void anAreaWithNoLayerIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> AirSeek.area(BlockPos.ZERO, 5, 4));
    }

    private static void assertBox(
            BoundingBox box, int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        assertEquals(new BoundingBox(minX, minY, minZ, maxX, maxY, maxZ), box);
    }

    private static boolean touchesCaveAir(AirSeek.Ground ground, BlockPos pos) {
        for (Direction face : Direction.values()) {
            if (ground.isCaveAir(pos.relative(face))) {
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

    /** Both kinds of air displace stone, but only the roofed air exposes a site. */
    private record Cave(Set<BlockPos> air, Set<BlockPos> sky, Predicate<BlockPos> site)
            implements AirSeek.Ground {
        Cave(Set<BlockPos> air, Predicate<BlockPos> site) {
            this(air, Set.of(), site);
        }

        @Override
        public boolean isCaveAir(BlockPos pos) {
            return air.contains(pos);
        }

        @Override
        public boolean isSite(BlockPos pos) {
            return !air.contains(pos) && !sky.contains(pos) && site.test(pos);
        }
    }
}
