package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** The current health when the maximum health changes: a wound keeps its size. */
class HealthRulesTest {
    private static final float TOLERANCE = 1e-6F;

    @Test
    void aWoundKeepsItsSizeWhenTheMaximumRises() {
        assertEquals(45F, HealthRules.keepMissing(30, 35, 50), TOLERANCE);
    }

    @Test
    void andWhenItFalls() {
        assertEquals(15F, HealthRules.keepMissing(30, 35, 20), TOLERANCE);
    }

    @Test
    void healthNeverDropsBelowOne() {
        assertEquals(1F, HealthRules.keepMissing(3, 35, 1), TOLERANCE);
        assertEquals(1F, HealthRules.keepMissing(3, 40, 20), TOLERANCE);
    }

    @Test
    void aDeadAnimalStaysDead() {
        assertEquals(0F, HealthRules.keepMissing(0, 35, 50), TOLERANCE);
    }

    @Test
    void fullHealthStaysFull() {
        assertEquals(50F, HealthRules.keepMissing(35, 35, 50), TOLERANCE);
    }

    @Test
    void healthAboveTheOldMaximumStopsAtTheNewOne() {
        assertEquals(50F, HealthRules.keepMissing(40, 35, 50), TOLERANCE);
    }
}
