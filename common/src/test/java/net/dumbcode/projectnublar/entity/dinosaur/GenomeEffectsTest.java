package net.dumbcode.projectnublar.entity.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * {@link GenomeEffects#effective}: a stat's effective value is the species base times {@code (1 +
 * gene % ÷ 100)} times the growth factor times the clone variation.
 */
class GenomeEffectsTest {
    private static final double TOLERANCE = 1e-9;

    @Test
    void effectiveValueIsBaseTimesGeneTimesGrowthTimesVariation() {
        assertEquals(35 * 1.2 * 0.5 * 1.05, GenomeEffects.effective(35, 20, 0.5, 1.05), TOLERANCE);
        assertEquals(0.25 * 0.7, GenomeEffects.effective(0.25, -30, 1, 1), TOLERANCE);
    }

    @Test
    void aGeneOfZeroKeepsTheSpeciesBase() {
        assertEquals(155, GenomeEffects.effective(155, 0, 1, 1), TOLERANCE);
    }
}
