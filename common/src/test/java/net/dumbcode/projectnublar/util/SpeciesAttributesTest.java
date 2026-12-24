package net.dumbcode.projectnublar.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.dumbcode.projectnublar.api.dinosaur.HealthRules;
import org.junit.jupiter.api.Test;

/**
 * {@link HealthRules#keepMissing}, as {@code Dinosaur.withHealthKept} uses it when a species record,
 * a gene or a growth step changes the maximum health of a living animal: the animal keeps its
 * missing health points, lives, and is never above the new maximum.
 */
class SpeciesAttributesTest {
    private static final float TOLERANCE = 1.0E-4F;

    @Test
    void aHealthyAnimalIsAtTheNewMaximum() {
        assertEquals(35F, HealthRules.keepMissing(150F, 150F, 35F), TOLERANCE);
        assertEquals(150F, HealthRules.keepMissing(35F, 35F, 150F), TOLERANCE);
    }

    @Test
    void aWoundKeepsItsPoints() {
        assertEquals(15F, HealthRules.keepMissing(30F, 35F, 20F), TOLERANCE);
        assertEquals(45F, HealthRules.keepMissing(30F, 35F, 50F), TOLERANCE);
    }

    @Test
    void aLowerMaximumNeverKillsAndADeadAnimalStaysDead() {
        assertEquals(1F, HealthRules.keepMissing(3F, 35F, 20F), TOLERANCE);
        assertEquals(0F, HealthRules.keepMissing(0F, 35F, 50F), TOLERANCE);
    }
}
