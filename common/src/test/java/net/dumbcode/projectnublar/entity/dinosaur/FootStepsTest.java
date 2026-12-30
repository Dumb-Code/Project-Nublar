package net.dumbcode.projectnublar.entity.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.MassRules;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** From which speed on a Parasaurolophus runs, and so goes on two legs (D1238). */
class FootStepsTest {
    private static final double AMBLE = 2.0;
    private static final double RUN = 6.0;
    private static final double ATTRIBUTE = 0.2;
    private static final double TOLERANCE = 1.0E-9;

    @BeforeAll
    static void startTheRegistries() {
        TestBootstrap.ensure();
    }

    /** Its own walk speed, one near its run speed, and one that is its run speed. */
    @Test
    void aRunIsAlwaysFasterThanTheLimit() {
        for (double walk : new double[] {1.8, 5.5, 6.0}) {
            double run = GroundSpeed.groundSpeed(MassRules.runModifier(walk, RUN), ATTRIBUTE);
            assertTrue(limit(walk) < run, "a walk of " + walk);
        }
    }

    @Test
    void theFastestStrollIsNoRun() {
        for (double walk : new double[] {1.8, 5.5}) {
            double stroll = GroundSpeed.groundSpeed(strollModifier(walk), ATTRIBUTE);
            assertTrue(stroll < limit(walk), "a walk of " + walk);
        }
    }

    /** The margin over the fastest stroll sets the limit of the species as it is. */
    @Test
    void aWalkFarBelowTheRunKeepsItsMargin() {
        double margin = GroundSpeed.groundSpeed(1.05 * strollModifier(1.8), ATTRIBUTE);
        assertEquals(margin, limit(1.8), TOLERANCE);
    }

    /** No stroll of it counts as a run, and its run does: the margin does not fit between them. */
    @Test
    void aWalkCloseToTheRunHasItsLimitInTheMiddle() {
        double walk = 3.95;
        double run = 4.0;
        double strollSpeed = GroundSpeed.groundSpeed(strollModifier(walk, run), ATTRIBUTE);
        double runSpeed = GroundSpeed.groundSpeed(MassRules.runModifier(walk, run), ATTRIBUTE);

        double limit = limit(walk, run);

        assertTrue(strollSpeed < limit, "a stroll is a run");
        assertTrue(limit < runSpeed, "the run is no run");
        assertEquals((strollSpeed + runSpeed) / 2, limit, TOLERANCE);
    }

    private static double limit(double walk) {
        return limit(walk, RUN);
    }

    private static double limit(double walk, double run) {
        return FootSteps.leastRunBlocksPerTick(
                strollModifier(walk, run), MassRules.runModifier(walk, run), ATTRIBUTE);
    }

    private static double strollModifier(double walk) {
        return strollModifier(walk, RUN);
    }

    /** As {@link Dinosaur#fastestStrollModifier} works it out. */
    private static double strollModifier(double walk, double run) {
        double wish = Dinosaur.strollWish(Math.max(0.35, MassRules.paceWish(AMBLE, run, walk)), 1);
        return MassRules.attributeFactor(MassRules.paceSpeed(AMBLE, run, wish) / walk);
    }
}
