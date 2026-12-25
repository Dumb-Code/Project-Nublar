package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.api.dinosaur.MassRules;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/**
 * The ticks of an adult to its speed and to rest (D525): Gallimimus 6 and 4, Brachiosaurus 30 and
 * 20.
 */
class SpeedStepTest {
    private static final double EPSILON = 1.0E-9;

    /** The walks, in blocks per tick: 1.3 and 2.8 blocks per second. */
    private static final double BRACHIOSAURUS_WALK = 0.065;

    private static final double GALLIMIMUS_WALK = 0.14;

    @Test
    void fromRestABrachiosaurusReachesItsWalkInThirtyTicksAndAGallimimusInSix() {
        assertRises(BRACHIOSAURUS_WALK, 30, 20);
        assertRises(GALLIMIMUS_WALK, 6, 4);
        // Any other speed takes the same time: a run.
        assertRises(0.43, 6, 4);
    }

    /** The same step in each tick, and the whole speed after the last one, not before. */
    private static void assertRises(double wanted, int ticks, int brakingTicks) {
        SpeedStep step = new SpeedStep();
        assertFalse(step.isMoving());
        for (int tick = 1; tick <= ticks; tick++) {
            double speed = step.next(wanted, ticks, brakingTicks);
            assertEquals(wanted * tick / ticks, speed, EPSILON, "tick " + tick + " of " + ticks);
            assertTrue(step.isMoving());
        }
        assertEquals(wanted, step.next(wanted, ticks, brakingTicks));
    }

    @Test
    void brakingToRestTakesTwoThirdsOfThatTimeAndNotLonger() {
        SpeedStep step = walking(BRACHIOSAURUS_WALK);
        for (int tick = 1; tick <= 19; tick++) {
            assertEquals(
                    BRACHIOSAURUS_WALK * (20 - tick) / 20,
                    step.next(0, 30, 20),
                    EPSILON,
                    "" + tick);
        }
        assertTrue(step.isMoving());
        assertEquals(0, step.next(0, 30, 20), EPSILON);
        assertFalse(step.isMoving());
        assertEquals(0, step.next(0, 30, 20));

        SpeedStep light = walking(0.43);
        assertEquals(0.3225, light.next(0, 6, 4), EPSILON);
        assertEquals(0.215, light.next(0, 6, 4), EPSILON);
        assertEquals(0.1075, light.next(0, 6, 4), EPSILON);
        assertEquals(0, light.next(0, 6, 4), EPSILON);
    }

    /** From 0.4 the step is 0.4 / 20 = 0.02 to the end, also when the target falls on the way. */
    @Test
    void aLowerTargetDuringTheFallKeepsTheFirstSpeed() {
        SpeedStep step = walking(0.4);
        assertEquals(0.38, step.next(0.3, 30, 20), EPSILON);
        assertEquals(0.36, step.next(0.3, 30, 20), EPSILON);
        assertEquals(0.34, step.next(0.1, 30, 20), EPSILON);
        assertEquals(0.32, step.next(0, 30, 20), EPSILON);
        for (int tick = 0; tick < 15; tick++) {
            step.next(0, 30, 20);
        }
        assertEquals(0, step.next(0, 30, 20), EPSILON);
    }

    /** After a stay at a lower speed the next fall takes its own braking ticks. */
    @Test
    void aFallAfterASteadyWalkBeginsAtTheSpeedOfThatWalk() {
        SpeedStep step = walking(0.4);
        step.next(0.39, 30, 20);
        step.next(0.39, 30, 20);
        assertEquals(0.3705, step.next(0, 30, 20), EPSILON);
    }

    /** At 0.32 the target rises to 0.6: the step is 0.6 / 30 = 0.02, from 0.32 on. */
    @Test
    void aHigherTargetStartsARiseFromTheSpeedNow() {
        SpeedStep step = walking(0.4);
        for (int tick = 0; tick < 4; tick++) {
            step.next(0, 30, 20);
        }
        assertEquals(0.34, step.next(0.6, 30, 20), EPSILON);
        assertEquals(0.36, step.next(0.6, 30, 20), EPSILON);
        // The next fall begins at 0.36, not at 0.4.
        assertEquals(0.342, step.next(0, 30, 20), EPSILON);
    }

    /** A half-grown Brachiosaurus needs 15 and 10 ticks. */
    @Test
    void aHalfSizeAnimalUsesTheTicksOfItsSize() {
        int up = MassRules.accelerationTicks(30, 0.5);
        int down = MassRules.brakingTicks(up);
        SpeedStep step = new SpeedStep();
        for (int tick = 1; tick <= 14; tick++) {
            assertTrue(step.next(0.03, up, down) < 0.0299, "tick " + tick);
        }
        assertEquals(0.03, step.next(0.03, up, down), EPSILON);
        for (int tick = 1; tick <= 9; tick++) {
            assertTrue(step.next(0, up, down) > 0.0001, "tick " + tick);
        }
        assertEquals(0, step.next(0, up, down), EPSILON);
    }

    @Test
    void afterAGuardStopTheStepStartsFromTheRealSpeed() {
        SpeedStep step = walking(0.4);
        step.next(0.1, 30, 20);
        step.stoppedByGuard(0.05);
        assertEquals(0.05 + 0.3 / 30, step.next(0.3, 30, 20), EPSILON);

        step.stoppedByGuard(0);
        assertFalse(step.isMoving());
        assertEquals(0, step.next(0, 30, 20), "a body that stands does not roll on");

        step.stoppedByGuard(0.04);
        assertEquals(0.038, step.next(0, 30, 20), EPSILON, "the braking begins at the real speed");
    }

    @Test
    void anExemptMoveTakesEachSpeedAtOnceAndTheStepGoesOnFromIt() {
        SpeedStep step = new SpeedStep();
        step.setExempt(true);
        assertEquals(0.4, step.next(0.4, 30, 20));
        assertEquals(0.1, step.next(0.1, 30, 20));
        assertEquals(0.4, step.next(0.4, 30, 20));
        step.setExempt(false);
        assertEquals(0.38, step.next(0, 30, 20), EPSILON);
    }

    private static SpeedStep walking(double speed) {
        SpeedStep step = new SpeedStep();
        step.stoppedByGuard(speed);
        step.next(speed, 30, 20);
        return step;
    }

    /**
     * A Tyrannosaurus runs 0.325 blocks per tick, a sprinting player 0.28 and a walking one 0.216.
     */
    @Test
    void aHunterBesideItsPreyRunsOnAsFastAsThePrey() {
        Vec3 ahead = new Vec3(4, 0, 0);
        Vec3 heading = new Vec3(1, 0, 0);
        assertEquals(
                0.28, SpeedStep.speedBeside(ahead, new Vec3(0.28, 0, 0), heading, 0.325), 1e-9);
        assertEquals(
                0.216, SpeedStep.speedBeside(ahead, new Vec3(0.216, 0, 0), heading, 0.325), 1e-9);
        assertEquals(
                0.325,
                SpeedStep.speedBeside(ahead, new Vec3(0.5, 0, 0), heading, 0.325),
                1e-9,
                "no faster than its run");
        assertEquals(
                0.2,
                SpeedStep.speedBeside(ahead, new Vec3(0.2, 0.4, 0.2), heading, 0.325),
                1e-9,
                "only the part along its heading");
    }

    @Test
    void aHunterRollsOutBeforePreyThatStandsOrComesNearerOrIsBehindIt() {
        Vec3 ahead = new Vec3(4, 0, 0);
        Vec3 heading = new Vec3(1, 0, 0);
        assertEquals(0, SpeedStep.speedBeside(ahead, Vec3.ZERO, heading, 0.325));
        assertEquals(0, SpeedStep.speedBeside(ahead, new Vec3(0.02, 0, 0), heading, 0.325));
        assertEquals(0, SpeedStep.speedBeside(ahead, new Vec3(-0.28, 0, 0), heading, 0.325));
        assertEquals(0, SpeedStep.speedBeside(ahead, new Vec3(0, 0, 0.28), heading, 0.325));
        assertEquals(
                0, SpeedStep.speedBeside(new Vec3(-2, 0, 0), new Vec3(0.28, 0, 0), heading, 0.325));
    }
}
