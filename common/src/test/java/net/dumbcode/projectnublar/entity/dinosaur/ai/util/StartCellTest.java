package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

/**
 * Where the path search of a wide body starts. A place of a path is the lowest corner of the block
 * columns under the body.
 */
class StartCellTest {
    private static final int ROW = 5;

    @Test
    void aWideBodyStartsAtTheCellItCovers() {
        // Three columns: a Brachiosaurus in the middle of block 10 covers the blocks 9 to 11.
        assertEquals(cell(9, 9), start(10.5, 10.5, 3, Set.of()));
        // Near the edge of block 10 it covers more of the block beside it.
        assertEquals(cell(10, 8), start(11.1, 9.9, 3, Set.of()));
        // Two columns: a Tyrannosaurus between the blocks 9 and 10.
        assertEquals(cell(9, 9), start(10, 10, 2, Set.of()));
        assertEquals(cell(9, 10), start(10.4, 10.6, 2, Set.of()));
        assertEquals(cell(-11, -11), start(-10, -10, 2, Set.of()));
    }

    @Test
    void aBlockedStartCellGivesTheNearestOfTheNine() {
        // The middle of the body is 0.3 to the east and 0.1 to the north of that of its cell.
        assertEquals(cell(10, 9), start(10.8, 10.4, 3, Set.of(cell(9, 9))));
        assertEquals(cell(9, 8), start(10.8, 10.4, 3, Set.of(cell(9, 9), cell(10, 9))));
        assertEquals(
                cell(10, 8),
                start(10.8, 10.4, 3, Set.of(cell(9, 9), cell(10, 9), cell(9, 8), cell(9, 10))));

        Set<BlockPos> allNine = new HashSet<>();
        for (int x = 8; x <= 10; x++) {
            for (int z = 8; z <= 10; z++) {
                allNine.add(cell(x, z));
            }
        }
        assertNull(start(10.8, 10.4, 3, allNine), "it looks farther than one block");
    }

    private static BlockPos start(double x, double z, int columns, Set<BlockPos> blocked) {
        return FenceAwareNodeEvaluator.startCell(x, z, ROW, columns, pos -> !blocked.contains(pos));
    }

    private static BlockPos cell(int x, int z) {
        return new BlockPos(x, ROW, z);
    }
}
