package net.dumbcode.projectnublar.entity.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class RunGaitTest {

    /** A walk drains 0.75 of the drain of the species and a sprint twice it (ruling Q3). */
    @Test
    void aWalkDrainsAQuarterLessStaminaAndARunAsBefore() {
        assertEquals(1.5D, RunGait.staminaDrain(2D, false), 1.0E-9D, "the Gallimimus walks");
        assertEquals(4D, RunGait.staminaDrain(2D, true), 1.0E-9D, "the Gallimimus sprints");
    }

    @Test
    void aTiredAnimalDoesNotBeginASprint() {
        assertFalse(RunGait.maySprint(0.33D, false), "below a third");
        assertTrue(RunGait.maySprint(0.34D, false), "over a third");
        assertTrue(RunGait.maySprint(1D, false));
        boolean runs = RunGait.runsInChase(false, true, 0.2D);
        assertFalse(RunGait.maySprint(0.2D, runs), "a chase that begins now");
    }

    @Test
    void aChaseThatBeganGoesOn() {
        boolean runs = RunGait.runsInChase(false, true, 0.5D);
        assertTrue(runs, "it begins with half of its stamina");
        runs = RunGait.runsInChase(runs, true, 0.2D);
        assertTrue(RunGait.maySprint(0.2D, runs), "it goes on while the stamina falls");

        runs = RunGait.runsInChase(runs, false, 0.2D);
        assertFalse(RunGait.maySprint(0.2D, runs), "the prey is lost");
        runs = RunGait.runsInChase(runs, true, 0.2D);
        assertFalse(RunGait.maySprint(0.2D, runs), "a tired animal begins no other one");
    }

    @Test
    void atZeroStaminaItEnds() {
        assertTrue(RunGait.maySprint(0.01D, true));
        assertFalse(RunGait.maySprint(0D, true));
    }
}
