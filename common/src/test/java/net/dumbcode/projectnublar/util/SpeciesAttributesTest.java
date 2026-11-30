package net.dumbcode.projectnublar.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * {@link DinoNeedsUtils#clampedHealth}: when a species record changes the maximum health of a
 * living animal, its health stays at most the new maximum (engineering backlog M0.B00 "Species
 * data").
 */
class SpeciesAttributesTest {
    private static final double TOLERANCE = 1.0E-9D;

    @Test
    void healthAboveTheNewMaximumClamps() {
        assertEquals(35D, DinoNeedsUtils.clampedHealth(150D, 35D), TOLERANCE);
    }

    @Test
    void healthBelowStays() {
        assertEquals(20D, DinoNeedsUtils.clampedHealth(20D, 35D), TOLERANCE);
    }
}
