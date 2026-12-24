package net.dumbcode.projectnublar.entity.vehicle.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.entity.vehicle.rule.DeckCarry.Pose;
import net.dumbcode.projectnublar.entity.vehicle.rule.DeckCarry.Step;
import org.junit.jupiter.api.Test;

/** How a player on a deck moves with the vehicle under him. */
class DeckCarryTest {
    private static final double TOLERANCE = 1.0E-4;

    @Test
    void aPointOnTheDeckMovesWithAStraightStep() {
        Step step = DeckCarry.of(new Pose(10.0, 20.0, 45.0), new Pose(10.7, 19.3, 45.0), 6.0, 24.0);

        assertEquals(0.7, step.x(), TOLERANCE);
        assertEquals(-0.7, step.z(), TOLERANCE);
    }

    @Test
    void aPointAtTheTailSwingsOutInATurn() {
        // Ten blocks behind a vehicle that looks to the south and turns by 10 degrees to the west:
        // its tail goes to the east.
        Step step = DeckCarry.of(new Pose(0.0, 0.0, 0.0), new Pose(0.0, 0.0, 10.0), 0.0, -10.0);

        assertEquals(1.7365, step.x(), TOLERANCE);
        assertEquals(0.1519, step.z(), TOLERANCE);
    }

    @Test
    void aPointKeepsItsPlaceOnTheVehicleThroughATurnWithAStep() {
        // Two blocks ahead of a vehicle that looks to the south; after a quarter turn to the west
        // and three blocks to the south, "ahead" is the west.
        Step step = DeckCarry.of(new Pose(5.0, 5.0, 0.0), new Pose(5.0, 8.0, 90.0), 5.0, 7.0);

        assertEquals(-2.0, step.x(), TOLERANCE);
        assertEquals(1.0, step.z(), TOLERANCE);
    }

    @Test
    void aTurnPastTheFullCircleIsTheShortOne() {
        Step step = DeckCarry.of(new Pose(0.0, 0.0, 355.0), new Pose(0.0, 0.0, -5.0), 3.0, 4.0);

        assertEquals(0.0, step.x(), TOLERANCE);
        assertEquals(0.0, step.z(), TOLERANCE);
    }

    @Test
    void whoIsThrownOffWithTheCarsMotionIsNotCarriedToo() {
        Step truckAtTopSpeed = new Step(0.0, 1.0);

        assertTrue(DeckCarry.fliesAlong(0.45, 1.0, truckAtTopSpeed));
    }

    @Test
    void aSprintJumpOnTheDeckIsCarried() {
        assertFalse(DeckCarry.fliesAlong(0.0, 0.36, new Step(0.0, 0.3)));
        assertFalse(DeckCarry.fliesAlong(0.0, 0.36, new Step(0.0, 1.0)));
        assertFalse(DeckCarry.fliesAlong(0.0, 0.0, new Step(0.0, 1.0)));
    }

    @Test
    void aBlowFromTheSideOnAFastTruckIsCarried() {
        assertFalse(DeckCarry.fliesAlong(0.6, 0.0, new Step(0.0, 1.0)));
    }
}
