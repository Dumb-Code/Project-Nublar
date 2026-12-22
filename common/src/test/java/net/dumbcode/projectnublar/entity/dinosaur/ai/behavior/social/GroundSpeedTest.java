package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import net.dumbcode.projectnublar.api.dinosaur.MassRules;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GroundSpeedTest {

    private static final double EPSILON = 1.0E-9D;
    /** The attribute of a species with no walk speed in its file. */
    private static final double ATTRIBUTE = Dinosaur.BASE_MOVEMENT_SPEED;
    /** The floor must clear the animation threshold by this much (velocity sync, a step up, a turn). */
    private static final double MARGIN = 1.4D;
    /** The attributes of the adult species; the Velociraptor has that of the Tyrannosaurus. */
    private static final double TYRANNOSAURUS = 0.223473D;
    private static final double DILOPHOSAURUS = 0.228495D;
    private static final double GALLIMIMUS = 0.252111D;
    private static final double TRICERATOPS = 0.178269D;
    private static final double BRACHIOSAURUS = 0.171785D;

    @Test
    void groundSpeedIsQuadraticInTheModifier() {
        // 26.2 vanilla: push s^2 per tick (aiStep damps the input before the move control sets it, Task 54), 0.546 of
        // the velocity kept: d = s^2 / 0.454 = 2.2026 s^2 (1.20.1: 0.98 s^2 / 0.454 = 2.1586 s^2).
        assertEquals(1D / (1D - 0.6D * 0.91D), GroundSpeed.BLOCKS_PER_SPEED_SQUARED, EPSILON);
        assertEquals(0.1377D, GroundSpeed.groundSpeed(1D, ATTRIBUTE), 0.0005D);
        assertEquals(GroundSpeed.groundSpeed(1D, ATTRIBUTE) / 4D, GroundSpeed.groundSpeed(0.5D, ATTRIBUTE), EPSILON);
        assertEquals(0D, GroundSpeed.groundSpeed(0D, ATTRIBUTE), EPSILON);
    }

    @Test
    void modifierForInvertsGroundSpeed() {
        assertEquals(0.8D, GroundSpeed.modifierFor(GroundSpeed.groundSpeed(0.8D, ATTRIBUTE), ATTRIBUTE), EPSILON);
        assertEquals(0D, GroundSpeed.modifierFor(0D, ATTRIBUTE), EPSILON);
    }

    @Test
    void modifierFactorScalesTheGroundSpeedByTheGivenFraction() {
        // A slow-down factor is meant for the ground speed: the modifier takes its square root.
        assertEquals(0.5D, GroundSpeed.modifierFactor(0.25D), EPSILON);
        double slowed = GroundSpeed.groundSpeed(0.8D * GroundSpeed.modifierFactor(0.4D), ATTRIBUTE);
        assertEquals(0.4D * GroundSpeed.groundSpeed(0.8D, ATTRIBUTE), slowed, EPSILON);
    }

    @Test
    void storedVelocityIsTheMoveAfterFriction() {
        assertEquals(0.546D * 0.1D, GroundSpeed.storedVelocity(0.1D), EPSILON);
    }

    @Test
    void minWalkModifierKeepsTheWalkAnimationOnEveryHeading() {
        // The client plays the walk animation while (|vx| + |vz|) / 2 of the synced velocity is at least
        // 0.005. An axis heading is the tightest case (|vx| + |vz| = v); a diagonal gives sqrt(2) more.
        // 0.3647 on the 26.2 law; the tolerance rejects the 1.20.1 law's 0.3685.
        double threshold = GroundSpeed.modifierFor(GroundSpeed.WALK_ANIMATION_BLOCKS_PER_TICK, ATTRIBUTE);
        assertEquals(0.365D, threshold, 0.001D, "sqrt(0.0183 / 2.2026) / 0.25 on the 26.2 law");
        assertTrue(GroundSpeed.MIN_WALK_MODIFIER > threshold);
        double perTick = GroundSpeed.groundSpeed(GroundSpeed.MIN_WALK_MODIFIER, ATTRIBUTE);
        double axis = GroundSpeed.storedVelocity(perTick) / 2D;
        double diagonal = GroundSpeed.storedVelocity(perTick) * (Math.sin(Math.PI / 4D) + Math.cos(Math.PI / 4D)) / 2D;
        assertTrue(axis >= GroundSpeed.WALK_ANIMATION_VELOCITY * MARGIN, "axis heading, was " + axis);
        assertTrue(diagonal >= GroundSpeed.WALK_ANIMATION_VELOCITY * MARGIN, "diagonal heading, was " + diagonal);
    }

    @Test
    void movingIsAStoredVelocityAboveTheWalkingThreshold() {
        // Playtest 2 fix P8a: a body held by the guard (velocity cut to a fifth each tick) stops counting as
        // moving within a tick; the slowest herd walk (graze, 0.050 blocks per tick, 0.027 stored) is well above.
        assertEquals(GroundSpeed.storedVelocity(HerdBodies.WALKING_SPEED), GroundSpeed.MOVING_STORED_SPEED, EPSILON);
        double graze = GroundSpeed.storedVelocity(GroundSpeed.groundSpeed(FollowFormation.GRAZE_SPEED, ATTRIBUTE));
        assertTrue(GroundSpeed.moving(graze, 0D));
        assertTrue(GroundSpeed.moving(graze * 0.7D, graze * 0.7D));
        assertFalse(GroundSpeed.moving(graze * HerdMoveControl.GUARD_VELOCITY_FACTOR, 0D));
        assertFalse(GroundSpeed.moving(0D, 0D));
        assertFalse(GroundSpeed.moving(GroundSpeed.MOVING_STORED_SPEED, 0D), "the threshold itself is not moving");
    }

    @Test
    void walkModifierStandsBelowTheStopThresholdAndFloorsAboveIt() {
        assertEquals(0D, GroundSpeed.walkModifier(0D, ATTRIBUTE), EPSILON);
        assertEquals(0D, GroundSpeed.walkModifier(GroundSpeed.WALK_STOP_MODIFIER - 0.01D, ATTRIBUTE), EPSILON);
        assertEquals(GroundSpeed.MIN_WALK_MODIFIER, GroundSpeed.walkModifier(GroundSpeed.WALK_STOP_MODIFIER, ATTRIBUTE), EPSILON);
        assertEquals(GroundSpeed.MIN_WALK_MODIFIER, GroundSpeed.walkModifier(GroundSpeed.MIN_WALK_MODIFIER - 0.1D, ATTRIBUTE), EPSILON);
        assertEquals(0.8D, GroundSpeed.walkModifier(0.8D, ATTRIBUTE), EPSILON);
    }

    @Test
    void theWalkFloorOfEachSpecies() {
        assertEquals(0.5034D, GroundSpeed.minWalkModifier(TYRANNOSAURUS), 0.001D);
        assertEquals(0.4924D, GroundSpeed.minWalkModifier(DILOPHOSAURUS), 0.001D);
        assertEquals(0.45D, GroundSpeed.minWalkModifier(GALLIMIMUS), 0.001D);
        assertEquals(0.6311D, GroundSpeed.minWalkModifier(TRICERATOPS), 0.001D);
        assertEquals(0.6549D, GroundSpeed.minWalkModifier(BRACHIOSAURUS), 0.001D);
        assertEquals(0.45D, GroundSpeed.minWalkModifier(0.25D), 0.001D);
        assertEquals(0.45D, GroundSpeed.minWalkModifier(0.3D), 0.001D);
        assertEquals(0.8455D, GroundSpeed.minWalkModifier(0.133064D), 0.001D, "a Brachiosaurus hatchling");
    }

    @Test
    void everyFloorMovesAtLeast0Point0278BlocksPerTick() {
        for (double attribute : new double[] {TYRANNOSAURUS, DILOPHOSAURUS, GALLIMIMUS, TRICERATOPS, BRACHIOSAURUS}) {
            double floor = GroundSpeed.groundSpeed(GroundSpeed.minWalkModifier(attribute), attribute);
            assertTrue(floor >= 0.0278D, "the attribute " + attribute + " moves " + floor);
        }
    }

    @Test
    void aWantedPaceUnderTheStopShareStands() {
        assertEquals(0D, GroundSpeed.walkModifier(0.25D, BRACHIOSAURUS), EPSILON);
        assertEquals(0.6549D, GroundSpeed.walkModifier(0.4D, BRACHIOSAURUS), 0.001D);
        assertEquals(1D, GroundSpeed.walkModifier(1D, BRACHIOSAURUS), EPSILON);
    }

    @Test
    void aStopOnAPathStaysAStopAndASlowWalkGetsTheFloor() {
        assertEquals(0D, GroundSpeed.pathModifier(0D, BRACHIOSAURUS), 0D, "a turn on the spot at an edge");
        assertEquals(0D, GroundSpeed.pathModifier(-1D, BRACHIOSAURUS), 0D);
        assertEquals(0.6549D, GroundSpeed.pathModifier(0.1D, BRACHIOSAURUS), 0.001D);
        assertEquals(1D, GroundSpeed.pathModifier(1D, BRACHIOSAURUS), EPSILON);
    }

    @Test
    void anAttributeOf0Point25KeepsTheOldValues() {
        assertEquals(0D, GroundSpeed.walkModifier(0.1D, 0.25D), EPSILON);
        assertEquals(0.45D, GroundSpeed.walkModifier(0.3D, 0.25D), EPSILON);
        assertEquals(0.6D, GroundSpeed.walkModifier(0.6D, 0.25D), EPSILON);
    }

    @Test
    void anAnimalThatCannotMoveGetsAFiniteFloor() {
        assertEquals(0.45D, GroundSpeed.minWalkModifier(0D), EPSILON);
    }

    @Test
    void theSpeedAttributeIsTheInverseOfTheGroundSpeedLaw() {
        assertEquals(GroundSpeed.BLOCKS_PER_SPEED_SQUARED, MassRules.GROUND_BLOCKS_PER_SPEED_SQUARED, EPSILON);
        for (double walk : new double[] {2.2D, 2.8D, 1.3D}) {
            assertEquals(walk, GroundSpeed.groundSpeed(1D, MassRules.speedAttribute(walk)) * 20D, EPSILON);
        }
        double run = GroundSpeed.groundSpeed(MassRules.runModifier(2.2D, 7D), MassRules.speedAttribute(2.2D)) * 20D;
        assertEquals(7D, run, EPSILON);
    }
}
