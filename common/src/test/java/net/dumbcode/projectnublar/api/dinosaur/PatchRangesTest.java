package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

/** {@link PatchRanges}: the ranges of the six patch patterns. */
class PatchRangesTest {
    /** Those of the approved pictures; the 5 to 20 seeds of the frosting are the design's spots. */
    @Test
    void eachPatternHasItsOwnRanges() {
        assertEquals(new PatchRanges(3, 7, 0.50, 0.75), PiebaldPattern.EXTREMITIES.ranges());
        assertEquals(new PatchRanges(12, 30, 0.12, 0.30), PiebaldPattern.SPLASHES.ranges());
        assertEquals(new PatchRanges(10, 25, 0.60, 0.80), PiebaldPattern.ROUNDED_SPOTS.ranges());
        assertEquals(new PatchRanges(40, 100, 0.45, 0.70), PiebaldPattern.MOTTLED.ranges());
        assertEquals(new PatchRanges(5, 20, 0.20, 0.45), VitiligoPattern.FROSTING.ranges());
        assertEquals(new PatchRanges(5, 12, 0.08, 0.25), VitiligoPattern.FACE_FIRST.ranges());
    }

    /** Every number that a pattern rolls must fit in the save of a {@link PigmentLook}. */
    @Test
    void aRangeOutsideWhatAnAnimalSavesIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> new PatchRanges(3, 256, 0.1, 0.2));
        assertThrows(IllegalArgumentException.class, () -> new PatchRanges(7, 3, 0.1, 0.2));
        assertThrows(IllegalArgumentException.class, () -> new PatchRanges(3, 7, 0.1, 1.1));
        assertThrows(IllegalArgumentException.class, () -> new PatchRanges(3, 7, 0.2, 0.1));
    }
}
