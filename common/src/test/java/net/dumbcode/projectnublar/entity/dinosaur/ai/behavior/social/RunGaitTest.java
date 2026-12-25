package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.animation.MovementGait;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RunGaitTest {

    private static final double ATTRIBUTE = Dinosaur.BASE_MOVEMENT_SPEED;

    private static double at(double modifier) {
        return GroundSpeed.groundSpeed(modifier, ATTRIBUTE);
    }

    @Test
    void grazeAndRoamWalksNeverRun() {
        assertFalse(RunGait.running(false, at(0.6D), ATTRIBUTE));
        assertFalse(RunGait.running(false, at(JourneyPolicy.JOURNEY_SPEED), ATTRIBUTE), "roaming journey 0.8");
        assertFalse(RunGait.running(true, at(0.8D), ATTRIBUTE), "a runner that slows to 0.8 walks");
    }

    @Test
    void urgentTripsAndChasesRun() {
        assertTrue(RunGait.running(false, at(1.2D), ATTRIBUTE), "urgent trip 1.2");
        assertTrue(RunGait.running(false, at(1.5D), ATTRIBUTE), "chase 1.5");
    }

    @Test
    void thresholdHasHysteresis() {
        double middle = at(1.0D);
        assertFalse(RunGait.running(false, middle, ATTRIBUTE), "a walker at 1.0 keeps walking");
        assertTrue(RunGait.running(true, middle, ATTRIBUTE), "a runner at 1.0 keeps running");
        assertTrue(RunGait.running(false, at(RunGait.ENTER_MODIFIER) * 1.01D, ATTRIBUTE));
        assertFalse(RunGait.running(true, at(RunGait.EXIT_MODIFIER) * 0.99D, ATTRIBUTE));
    }

    @Test
    void aBurstTickDoesNotMakeAWalkAtModifierOneRun() {
        // Task 54: a walk at modifier 1.0 (to water, a feeder, food) at its real 26.2 speed, worked out from vanilla's
        // numbers and not from GroundSpeed: push s^2 per tick, 0.546 of the velocity kept. Two close position packets
        // show one tick at 4/3 of it, and the client's average (MovementGait.SMOOTHING) reads 1.1 x the walk. The
        // enter speed is 1.05^2 = 1.1025 x the walk, so the average stays under it by only 0.227 %. With GroundSpeed
        // on the 1.20.1 law (0.98) the enter speed was 2 % lower, and this walk ran.
        double speed = 1D * ATTRIBUTE;
        double walk = speed * speed / (1D - 0.6D * 0.91D);
        double smoothed = walk + MovementGait.SMOOTHING * (walk * 4D / 3D - walk);
        assertFalse(RunGait.running(false, smoothed, ATTRIBUTE),
                "average " + smoothed + " against the enter speed " + at(RunGait.ENTER_MODIFIER));
    }

    @Test
    void theWalkFloorOfAVerySlowAnimalIsNoRun() {
        // A hatchling with a low speed gene: its floor modifier is 1.41, above the enter modifier.
        double attribute = 0.08D;
        double floor = 0.0279D;
        assertFalse(RunGait.running(false, floor, attribute));
        assertFalse(RunGait.running(true, floor, attribute), "a runner that slows to its floor walks");
        assertFalse(RunGait.running(false, floor * 1.1D, attribute), "the client's average after a burst tick");
        assertTrue(RunGait.running(false, 0.035D, attribute));
    }

    @Test
    void thresholdSitsBetweenTheGroundSpeedsOf08And12() {
        assertTrue(at(RunGait.EXIT_MODIFIER) > at(0.8D));
        assertTrue(at(RunGait.ENTER_MODIFIER) < at(1.2D));
        assertTrue(RunGait.EXIT_MODIFIER < RunGait.ENTER_MODIFIER);
    }

    @Test
    void aWalkDrainsAQuarterLessStaminaAndARunAsBefore() {
        // P13b item 3 (ruling Q3): walking x0.75 of the species' drain, running unchanged (x2).
        assertEquals(1.5D, RunGait.staminaDrain(2D, false), 1.0E-9D, "Gallimimus walk: 2.0 per second before");
        assertEquals(4D, RunGait.staminaDrain(2D, true), 1.0E-9D, "Gallimimus run: unchanged");
    }

    @Test
    void aGallimimusWalksAboutEightyBlocksOfJourneyBeforeItIsTired() {
        // Gallimimus config: max 200, drain 2.0 per second, tired below 0.4 x 200 = 80; a journey starts at 150 or more.
        double perBlock = RunGait.staminaDrain(2D, false) / (at(JourneyPolicy.JOURNEY_SPEED) * 20D);
        double fromStart = (150D - 80D) / perBlock;
        double fromFull = (200D - 80D) / perBlock;
        // 26.2 ground law (GroundSpeed, Task 54): the journey walk covers 1.76 blocks per second.
        assertTrue(fromStart > 81D && fromStart < 84D, "from the start minimum: " + fromStart + " blocks (62 before)");
        assertTrue(fromFull > 139D && fromFull < 143D, "from full: " + fromFull + " blocks (106 before)");
    }

    @Test
    void belowAThirdOfStaminaThePaceIsAWalk() {
        // The catch-up of a herd and an urgent trip (1.2), and a run (Gallimimus 1.75).
        for (double wanted : new double[] {1.05D, 1.2D, 1.75D}) {
            double pace = RunGait.allowedPace(wanted, 0.33D, false);
            assertEquals(0.9D, pace, "wanted " + wanted);
            assertFalse(RunGait.running(false, at(pace), ATTRIBUTE), "it does not begin to run");
            assertFalse(RunGait.running(true, at(pace), ATTRIBUTE), "an animal that ran falls back to a walk");
            assertEquals(wanted, RunGait.allowedPace(wanted, 0.34D, false), "over a third it runs");
            assertEquals(wanted, RunGait.allowedPace(wanted, 1D, false));
        }
        for (double walk : new double[] {0D, 0.45D, 0.6D, 0.8D, 1D}) {
            assertEquals(walk, RunGait.allowedPace(walk, 0.1D, false), "a walk stays as it is");
        }
    }

    @Test
    void aStartedChaseKeepsItsRun() {
        boolean runs = RunGait.runsInChase(false, true, 0.5D);
        assertTrue(runs, "it begins with half of its stamina");
        runs = RunGait.runsInChase(runs, true, 0.2D);
        assertTrue(runs, "it goes on while the stamina falls");
        assertEquals(1.75D, RunGait.allowedPace(1.75D, 0.2D, runs));

        runs = RunGait.runsInChase(runs, false, 0.2D);
        assertFalse(runs, "the prey is lost");
        runs = RunGait.runsInChase(runs, true, 0.2D);
        assertFalse(runs, "a tired animal does not begin another one at a run");
        assertEquals(0.9D, RunGait.allowedPace(1.75D, 0.2D, runs));
    }

    @Test
    void atZeroStaminaItWalks() {
        assertEquals(0.9D, RunGait.allowedPace(1.75D, 0D, true), "also in a chase");
        assertEquals(0.9D, RunGait.allowedPace(1.2D, 0D, false));
        assertEquals(1D, RunGait.allowedPace(1D, 0D, true), "a walk goes on");
        assertEquals(1.75D, RunGait.allowedPace(1.75D, 0.01D, true));
    }
}
