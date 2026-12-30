package net.dumbcode.projectnublar.entity.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.MassRules;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The pace of a stroll (F2.2, W14): never slower than the walk of the species. */
class StrollPaceTest {
    private static final double TOLERANCE = 1.0E-9;

    @BeforeAll
    static void startTheRegistries() {
        TestBootstrap.ensure();
    }

    @Test
    void aStrollLiesRoundTheMiddle() {
        assertEquals(0.44, Dinosaur.strollWish(0.44, 0), TOLERANCE);
        assertEquals(0.5, Dinosaur.strollWish(0.44, 0.5), TOLERANCE);
        assertEquals(0.65, Dinosaur.strollWish(0.44, 1), TOLERANCE);
    }

    /** Walks above the middle and above the end of the strolls, up to the run itself. */
    @Test
    void noStrollIsSlowerThanTheWalkOfAnyValidSpeciesFile() {
        double amble = 1.15;
        double run = 8.6;
        for (double walk : new double[] {2.8, 4.0, 6.0, 8.6}) {
            double slowest = Math.max(0.35, MassRules.paceWish(amble, run, walk));
            for (int draw = 0; draw < 100; draw++) {
                double wish = Dinosaur.strollWish(slowest, draw / 100.0);
                double speed = MassRules.paceSpeed(amble, run, wish);
                assertTrue(speed >= walk - TOLERANCE, "a walk of " + walk + ": " + speed);
                assertTrue(wish <= Math.max(0.65, slowest) + TOLERANCE, "too fast: " + wish);
            }
        }
    }
}
