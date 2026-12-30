package net.dumbcode.projectnublar.entity.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.api.dinosaur.MassRules;
import org.junit.jupiter.api.Test;

class GroundSpeedTest {

    private static final double EPSILON = 1.0E-9D;

    /** The attribute of a species with no walk speed in its file. */
    private static final double ATTRIBUTE = Dinosaur.BASE_MOVEMENT_SPEED;

    /**
     * The floor must clear the animation threshold by this much (velocity sync, a step up, a turn).
     */
    private static final double MARGIN = 1.4D;

    /** The attributes of the adult species; the Velociraptor has that of the Tyrannosaurus. */
    private static final double TYRANNOSAURUS = 0.223473D;

    private static final double DILOPHOSAURUS = 0.228495D;
    private static final double GALLIMIMUS = 0.252111D;
    private static final double TRICERATOPS = 0.178269D;
    private static final double BRACHIOSAURUS = 0.171785D;
    private static final double PARASAUROLOPHUS = 0.202140D;

    @Test
    void groundSpeedIsQuadraticInTheModifier() {
        // 26.2 vanilla: push s^2 per tick (aiStep damps the input before the move control sets it,
        // Task 54), 0.546 of
        // the velocity kept: d = s^2 / 0.454 = 2.2026 s^2 (1.20.1: 0.98 s^2 / 0.454 = 2.1586 s^2).
        assertEquals(1D / (1D - 0.6D * 0.91D), GroundSpeed.BLOCKS_PER_SPEED_SQUARED, EPSILON);
        assertEquals(0.1377D, GroundSpeed.groundSpeed(1D, ATTRIBUTE), 0.0005D);
        assertEquals(
                GroundSpeed.groundSpeed(1D, ATTRIBUTE) / 4D,
                GroundSpeed.groundSpeed(0.5D, ATTRIBUTE),
                EPSILON);
        assertEquals(0D, GroundSpeed.groundSpeed(0D, ATTRIBUTE), EPSILON);
    }

    @Test
    void modifierForInvertsGroundSpeed() {
        assertEquals(
                0.8D,
                GroundSpeed.modifierFor(GroundSpeed.groundSpeed(0.8D, ATTRIBUTE), ATTRIBUTE),
                EPSILON);
        assertEquals(0D, GroundSpeed.modifierFor(0D, ATTRIBUTE), EPSILON);
    }

    @Test
    void storedVelocityIsTheMoveAfterFriction() {
        assertEquals(0.546D * 0.1D, GroundSpeed.storedVelocity(0.1D), EPSILON);
    }

    @Test
    void minWalkModifierKeepsTheWalkAnimationOnEveryHeading() {
        // The client plays the walk animation while (|vx| + |vz|) / 2 of the synced velocity is at
        // least
        // 0.005. An axis heading is the tightest case (|vx| + |vz| = v); a diagonal gives sqrt(2)
        // more.
        // 0.3647 on the 26.2 law; the tolerance rejects the 1.20.1 law's 0.3685.
        double threshold =
                GroundSpeed.modifierFor(GroundSpeed.WALK_ANIMATION_BLOCKS_PER_TICK, ATTRIBUTE);
        assertEquals(0.365D, threshold, 0.001D, "sqrt(0.0183 / 2.2026) / 0.25 on the 26.2 law");
        assertTrue(GroundSpeed.MIN_WALK_MODIFIER > threshold);
        double perTick = GroundSpeed.groundSpeed(GroundSpeed.MIN_WALK_MODIFIER, ATTRIBUTE);
        double axis = GroundSpeed.storedVelocity(perTick) / 2D;
        double diagonal =
                GroundSpeed.storedVelocity(perTick)
                        * (Math.sin(Math.PI / 4D) + Math.cos(Math.PI / 4D))
                        / 2D;
        assertTrue(
                axis >= GroundSpeed.WALK_ANIMATION_VELOCITY * MARGIN, "axis heading, was " + axis);
        assertTrue(
                diagonal >= GroundSpeed.WALK_ANIMATION_VELOCITY * MARGIN,
                "diagonal heading, was " + diagonal);
    }

    @Test
    void movingIsAStoredVelocityAboveTheWalkingThreshold() {
        // Playtest 2 fix P8a: the slowest walk (0.028 blocks per tick, 0.015 stored) is well above,
        // a fifth of it
        // is not.
        assertEquals(
                GroundSpeed.storedVelocity(GroundSpeed.WALKING_SPEED),
                GroundSpeed.MOVING_STORED_SPEED,
                EPSILON);
        double walk = GroundSpeed.storedVelocity(GroundSpeed.MIN_WALK_BLOCKS_PER_TICK);
        assertTrue(GroundSpeed.moving(walk, 0D));
        assertTrue(GroundSpeed.moving(walk * 0.7D, walk * 0.7D));
        assertFalse(GroundSpeed.moving(walk * 0.2D, 0D));
        assertFalse(GroundSpeed.moving(0D, 0D));
        assertFalse(
                GroundSpeed.moving(GroundSpeed.MOVING_STORED_SPEED, 0D),
                "the threshold itself is not moving");
    }

    @Test
    void theWalkFloorOfEachSpecies() {
        assertEquals(0.5034D, GroundSpeed.minWalkModifier(TYRANNOSAURUS), 0.001D);
        assertEquals(0.4924D, GroundSpeed.minWalkModifier(DILOPHOSAURUS), 0.001D);
        assertEquals(0.45D, GroundSpeed.minWalkModifier(GALLIMIMUS), 0.001D);
        assertEquals(0.6311D, GroundSpeed.minWalkModifier(TRICERATOPS), 0.001D);
        assertEquals(0.6549D, GroundSpeed.minWalkModifier(BRACHIOSAURUS), 0.001D);
        assertEquals(0.5566D, GroundSpeed.minWalkModifier(PARASAUROLOPHUS), 0.001D);
        assertEquals(0.45D, GroundSpeed.minWalkModifier(0.25D), 0.001D);
        assertEquals(0.45D, GroundSpeed.minWalkModifier(0.3D), 0.001D);
        assertEquals(
                0.8455D,
                GroundSpeed.minWalkModifier(0.133064D),
                0.001D,
                "a Brachiosaurus hatchling");
    }

    @Test
    void everyFloorMovesAtLeast0Point0278BlocksPerTick() {
        for (double attribute :
                new double[] {
                    TYRANNOSAURUS,
                    DILOPHOSAURUS,
                    GALLIMIMUS,
                    TRICERATOPS,
                    BRACHIOSAURUS,
                    PARASAUROLOPHUS
                }) {
            double floor =
                    GroundSpeed.groundSpeed(GroundSpeed.minWalkModifier(attribute), attribute);
            assertTrue(floor >= 0.0278D, "the attribute " + attribute + " moves " + floor);
        }
    }

    @Test
    void aStopOnAPathStaysAStopAndASlowWalkGetsTheFloor() {
        assertEquals(
                0D,
                GroundSpeed.pathModifier(0D, BRACHIOSAURUS),
                0D,
                "a turn on the spot at an edge");
        assertEquals(0D, GroundSpeed.pathModifier(-1D, BRACHIOSAURUS), 0D);
        assertEquals(0.6549D, GroundSpeed.pathModifier(0.1D, BRACHIOSAURUS), 0.001D);
        assertEquals(1D, GroundSpeed.pathModifier(1D, BRACHIOSAURUS), EPSILON);
    }

    @Test
    void anAnimalThatCannotMoveGetsAFiniteFloor() {
        assertEquals(0.45D, GroundSpeed.minWalkModifier(0D), EPSILON);
    }

    @Test
    void theSpeedAttributeIsTheInverseOfTheGroundSpeedLaw() {
        assertEquals(
                GroundSpeed.BLOCKS_PER_SPEED_SQUARED,
                MassRules.GROUND_BLOCKS_PER_SPEED_SQUARED,
                EPSILON);
        for (double walk : new double[] {2.2D, 2.8D, 1.3D}) {
            assertEquals(
                    walk,
                    GroundSpeed.groundSpeed(1D, MassRules.speedAttribute(walk)) * 20D,
                    EPSILON);
        }
        double run =
                GroundSpeed.groundSpeed(
                                MassRules.runModifier(2.2D, 7D), MassRules.speedAttribute(2.2D))
                        * 20D;
        assertEquals(7D, run, EPSILON);
    }
}
