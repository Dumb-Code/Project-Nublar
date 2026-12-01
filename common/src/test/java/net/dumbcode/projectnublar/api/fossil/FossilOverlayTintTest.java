package net.dumbcode.projectnublar.api.fossil;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class FossilOverlayTintTest {
    private static final int DEEPSLATE = 0xFF4F4F56;

    @Test
    void strengthStaysBetween0And90Percent() {
        for (long seed = -5_000; seed < 5_000; seed++) {
            double strength = FossilOverlayTint.strength(seed);
            assertTrue(strength >= 0 && strength <= 0.90);
            assertEquals(Math.rint(strength * 100), strength * 100, 1e-10);
        }
    }

    @Test
    void strengthUsesTheWholeRange() {
        Set<Integer> steps = new HashSet<>();
        for (long seed = 0; seed < 10_000; seed++) {
            steps.add((int) Math.round(FossilOverlayTint.strength(seed << 32) * 100));
        }
        assertEquals(91, steps.size());
    }

    @Test
    void theSameSeedGivesTheSameTint() {
        long seed = -123_456_789L;
        int tint = FossilOverlayTint.tint(DEEPSLATE, seed);
        FossilOverlayTint.tint(DEEPSLATE, ~seed);
        assertEquals(tint, FossilOverlayTint.tint(DEEPSLATE, seed));
    }

    @Test
    void aWhiteHostNeverTints() {
        for (long seed = 0; seed < 10_000; seed++) {
            assertEquals(0xFFFFFFFF, FossilOverlayTint.tint(0xFFFFFFFF, seed));
        }
    }

    @Test
    void fullStrengthBoundary() {
        for (long seed = 0; seed < 10_000; seed++) {
            if (FossilOverlayTint.strength(seed) == 0.9) {
                int red = 255 - (int) Math.round(0.9 * (255 - 0x4F));
                int blue = 255 - (int) Math.round(0.9 * (255 - 0x56));
                int expected = 0xFF000000 | (red << 16) | (red << 8) | blue;
                assertEquals(expected, FossilOverlayTint.tint(DEEPSLATE, seed));
                return;
            }
        }
        throw new AssertionError("Expected a seed with 90% host tint");
    }
}
