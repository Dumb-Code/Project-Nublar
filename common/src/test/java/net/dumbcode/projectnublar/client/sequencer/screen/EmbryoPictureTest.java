package net.dumbcode.projectnublar.client.sequencer.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The cut in the cyan fill follows the outline between screen pixels. */
class EmbryoPictureTest {
    private static final float TOLERANCE = 0.0001F;

    @Test
    void theCopyIsTheGuiScaleHeldInTwoToFour() {
        assertEquals(2, EmbryoPicture.copyFactor(1));
        assertEquals(2, EmbryoPicture.copyFactor(2));
        assertEquals(3, EmbryoPicture.copyFactor(3));
        assertEquals(4, EmbryoPicture.copyFactor(4));
        assertEquals(4, EmbryoPicture.copyFactor(6));
    }

    @Test
    void theCutRowOfAnEmptyAndAFullEmbryo() {
        assertEquals(258, EmbryoPicture.cutTexel(0, 2), TOLERANCE);
        assertEquals(2, EmbryoPicture.cutTexel(1, 2), TOLERANCE);
        assertEquals(195, EmbryoPicture.cutTexel(0.5F, 3), TOLERANCE);
    }

    @Test
    void theCutLineIsAtItsExactScreenPlace() {
        assertEquals(10.7F, EmbryoPicture.edgeRow(10, 1, 0.3F), TOLERANCE);
        assertEquals(0.7F, EmbryoPicture.cover(10, 1, 0.3F), TOLERANCE);
        checkPieces(1);
    }

    @Test
    void theSameHoldsForAScaledEmbryo() {
        checkPieces(0.5F);
        checkPieces(0.8F);
        checkPieces(1.25F);
    }

    private static void checkPieces(float a) {
        for (int step = 0; step <= 20; step++) {
            float b = step / 20F;
            float cut = 10;
            float row = EmbryoPicture.edgeRow(cut, a, b);
            float cover = EmbryoPicture.cover(cut, a, b);
            double edge = Math.ceil(a * cut + b);
            assertEquals(edge, a * row + b, TOLERANCE);
            assertEquals(a * cut + b, a * row + b - cover, TOLERANCE);
            assertTrue(cover >= 0 && cover < 1);
            float v = EmbryoPicture.boundarySource(row, a);
            assertEquals(edge - 0.5, a * (v + 0.5F) + b, TOLERANCE);
            float top = EmbryoPicture.boundaryTop(row, a);
            assertEquals(edge - 1, a * top + b, TOLERANCE);
            assertEquals(edge, a * (top + 1 / a) + b, TOLERANCE);
        }
    }

    @Test
    void aLargerShareNeverLowersTheCut() {
        for (int factor = 2; factor <= 4; factor++) {
            float last = EmbryoPicture.cutTexel(0, factor);
            for (int percent = 1; percent <= 100; percent++) {
                float cut = EmbryoPicture.cutTexel(percent / 100F, factor);
                assertTrue(cut < last);
                last = cut;
            }
        }
    }
}
