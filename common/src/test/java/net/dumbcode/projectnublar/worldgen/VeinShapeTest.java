package net.dumbcode.projectnublar.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.Test;

class VeinShapeTest {
    private static final int[] SIZES = {1, 3, 4, 15, 40, 64};

    @Test
    void everyPositionIsWithin16BlocksOfTheOrigin() {
        for (int size : SIZES) {
            for (int seed = 0; seed < 1000; seed++) {
                // Exercise all four edges, including floor division at negative chunk coordinates.
                BlockPos origin = new BlockPos((seed & 1) == 0 ? -16 : -1, -64,
                        (seed & 2) == 0 ? 15 : 16);
                for (BlockPos pos : VeinShape.positions(origin, size, RandomSource.create(seed))) {
                    assertTrue(Math.abs(pos.getX() - origin.getX()) <= 16);
                    assertTrue(Math.abs(pos.getZ() - origin.getZ()) <= 16);
                    assertTrue(Math.abs((pos.getX() >> 4) - (origin.getX() >> 4)) <= 1);
                    assertTrue(Math.abs((pos.getZ() >> 4) - (origin.getZ() >> 4)) <= 1);
                }
            }
        }
    }

    @Test
    void aSizeOf1IsTheOriginOnly() {
        var origin = new BlockPos(11, -7, 3);
        assertEquals(List.of(origin), VeinShape.positions(origin, 1, RandomSource.create(1)));
    }

    @Test
    void aSizeOf0IsEmpty() {
        assertTrue(VeinShape.positions(BlockPos.ZERO, 0, RandomSource.create(1)).isEmpty());
    }

    @Test
    void eachVeinGrowsToItsExactSizeFromTheOrigin() {
        for (int size : SIZES) {
            for (int seed = 0; seed < 1000; seed++) {
                var positions = VeinShape.positions(BlockPos.ZERO, size, RandomSource.create(seed));
                assertEquals(size, positions.size());
                assertEquals(BlockPos.ZERO, positions.getFirst());
                var connected = new HashSet<BlockPos>();
                for (var pos : positions) {
                    assertTrue(connected.isEmpty() || connected.stream()
                            .anyMatch(previous -> previous.distManhattan(pos) == 1));
                    assertTrue(connected.add(pos), "Repeated vein position");
                }
            }
        }
    }
}
