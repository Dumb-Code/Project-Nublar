package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.entity.dinosaur.ReverseLimits;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.TurnGate.Verdict;
import org.junit.jupiter.api.Test;

class TurnGateTest {
    private static final double TOLERANCE = 0.001;

    /** 0.12 is the square of 0.346 blocks. */
    @Test
    void anAnimalAtItsPointKeepsItsHeading() {
        assertTrue(TurnGate.isAtPoint(0, 0));
        assertTrue(TurnGate.isAtPoint(0.2, -0.28));
        assertFalse(TurnGate.isAtPoint(0.2, 0.29));
        assertFalse(TurnGate.isAtPoint(-0.35, 0));
    }

    @Test
    void withItsWayAheadItWalksOnEverywhere() {
        assertEquals(Verdict.WALK, TurnGate.decide(0, false, false, false));
        assertEquals(Verdict.WALK, TurnGate.decide(15, true, false, false));
        assertEquals(Verdict.WALK, TurnGate.decide(15, true, true, true));
    }

    @Test
    void inOpenGroundItWalksSlowerThroughEachTurn() {
        assertEquals(Verdict.WALK_SLOWER, TurnGate.decide(15.1, false, false, false));
        assertEquals(Verdict.WALK_SLOWER, TurnGate.decide(180, false, false, false));
    }

    @Test
    void inTightGroundWithRoomItStepsThroughTheTurn() {
        assertEquals(Verdict.STEP_TURN, TurnGate.decide(15.1, true, false, true));
        assertEquals(Verdict.STEP_TURN, TurnGate.decide(180, true, false, true));
    }

    @Test
    void withNoRoomAndItsPointBehindItBacksOut() {
        assertEquals(Verdict.REVERSE, TurnGate.decide(120.1, true, false, false));
        assertEquals(Verdict.REVERSE, TurnGate.decide(180, false, true, false));
    }

    @Test
    void withNoRoomAndItsPointAtTheSideItWalksSlowerThroughTheTurn() {
        assertEquals(Verdict.WALK_SLOWER, TurnGate.decide(120, true, false, false));
        assertEquals(Verdict.WALK_SLOWER, TurnGate.decide(16, true, false, false));
        assertEquals(Verdict.WALK_SLOWER, TurnGate.withNoReverse(false));
    }

    /** It never walks on before its turn ends, with room or without. */
    @Test
    void beforeAnEdgeItTurnsWhereItStands() {
        assertEquals(Verdict.STEP_TURN, TurnGate.decide(16, false, true, true));
        assertEquals(Verdict.STEP_TURN, TurnGate.decide(90, false, true, false));
        assertEquals(Verdict.STEP_TURN, TurnGate.decide(90, true, true, false));
        assertEquals(Verdict.STEP_TURN, TurnGate.withNoReverse(true));
    }

    /**
     * The limits of the config: 3 blocks and 60 ticks. No species gets 3 blocks far in 60 ticks.
     */
    @Test
    void aReverseThatEndsLongBeforeItsLimitsWasStopped() {
        ReverseLimits limits = new ReverseLimits(3, 60, 1);
        assertTrue(TurnGate.wasCutShort(2, 0.002, limits));
        assertTrue(TurnGate.wasCutShort(30, 0.4, limits));
        assertFalse(TurnGate.wasCutShort(60, 1.1, limits), "it took its whole time");
        assertFalse(TurnGate.wasCutShort(30, 3, limits), "it went its whole way");
    }

    /** The pause between two walks is up to 40 ticks, and the wait between two reverses 100. */
    @Test
    void theWayOutOfALaneGoesOnAfterThePauseBetweenTwoWalks() {
        assertTrue(TurnGate.isRecent(1040, 1000));
        assertTrue(TurnGate.isRecent(1099, 1000));
        assertFalse(TurnGate.isRecent(1100, 1000));
    }

    @Test
    void theSpeedFallsWithTheTurnThatIsLeftToATenth() {
        assertEquals(1, TurnGate.walkingTurnShare(0), TOLERANCE);
        assertEquals(0.985, TurnGate.walkingTurnShare(15), TOLERANCE);
        assertEquals(0.55, TurnGate.walkingTurnShare(90), TOLERANCE);
        assertEquals(0.1, TurnGate.walkingTurnShare(180), TOLERANCE);
    }

    @Test
    void aTurnTakesTheShorterWayRound() {
        assertEquals(20, TurnGate.degreesLeft(350, 10), TOLERANCE);
        assertEquals(20, TurnGate.degreesLeft(-170, 170), TOLERANCE);
        assertEquals(180, TurnGate.degreesLeft(0, 180), TOLERANCE);
    }
}
