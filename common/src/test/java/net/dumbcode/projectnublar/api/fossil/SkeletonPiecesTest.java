package net.dumbcode.projectnublar.api.fossil;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.Collections;
import java.util.List;
import net.dumbcode.projectnublar.Constants;
import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class SkeletonPiecesTest {
    private static FossilSet rex;
    private final RandomSource random = RandomSource.create(6);

    @BeforeAll
    static void loadSet() throws IOException {
        rex = ShippedFossilSetsTest.set(Constants.modLoc("tyrannosaurus_rex"));
    }

    @Test
    void neverOutsideTheSet() {
        for (int blocks = 0; blocks <= 13; blocks++) {
            var pieces = SkeletonPieces.plan(rex, blocks, 0.05, random);
            assertEquals(blocks, pieces.size());
            assertTrue(rex.pieces().containsAll(pieces));
        }
    }

    private static int overMaxEntries(List<FossilSet.Entry> pieces) {
        int overMax = 0;
        for (var entry : rex.pieces()) {
            int count = Collections.frequency(pieces, entry);
            assertTrue(count <= entry.quantityMax() + 1);
            if (count > entry.quantityMax()) {
                overMax++;
            }
        }
        return overMax;
    }

    @Test
    void neverAboveTheMaximumWithoutTheChance() {
        for (int i = 0; i < 1_000; i++) {
            assertEquals(0, overMaxEntries(SkeletonPieces.plan(rex, 30, 0, random)));
        }
    }

    @Test
    void oneEntryExceedsItsMaximumWithTheChance() {
        assertEquals(1, overMaxEntries(SkeletonPieces.plan(rex, 30, 1, random)));
    }

    @Test
    void overMaxChanceIsAbout1In20() {
        int overMax = 0;
        for (int i = 0; i < 4_000; i++) {
            int entries = overMaxEntries(SkeletonPieces.plan(rex, 30, 0.05, random));
            assertTrue(entries <= 1);
            overMax += entries;
        }
        assertEquals(0.05, overMax / 4_000.0, 0.015);
    }

    @Test
    void stopsWhenEveryEntryIsFull() {
        assertEquals(13, SkeletonPieces.plan(rex, 30, 0, random).size());
    }

    @Test
    void aMissingBlockKeepsItsWeightAndZeroWeightNeverAppears() {
        var gap = new FossilSet.Entry("missing_block", 3, 1);
        var neck = new FossilSet.Entry("neck", 1, 1);
        var skipped = new FossilSet.Entry("tail", 0, 1);
        var set = new FossilSet(List.of(skipped, gap, neck));
        int firstGaps = 0;
        int extraGaps = 0;
        for (int i = 0; i < 4_000; i++) {
            var plan = SkeletonPieces.plan(set, 4, 1, random);
            assertEquals(3, plan.size());
            assertFalse(plan.contains(skipped));
            if (plan.getFirst().equals(gap)) {
                firstGaps++;
            }
            if (Collections.frequency(plan, gap) == 2) {
                extraGaps++;
            }
        }
        assertEquals(3_000, firstGaps, 100);
        assertEquals(3_000, extraGaps, 100);
    }
}
