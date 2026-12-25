package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.entity.dinosaur.ReverseLimits;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.TurnGate.Verdict;
import net.minecraft.world.phys.Vec3;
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
    void inOpenGroundItWalksThroughEachTurn() {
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

    /** Walk 0.11 and run 0.325 blocks per tick. */
    @Test
    void aRunnerComesDownToItsWalkForAPointBesideOrBehindIt() {
        assertEquals(0.325, TurnGate.curveSpeed(0.325, 0.11, 0), TOLERANCE);
        assertEquals(0.318, TurnGate.curveSpeed(0.325, 0.11, 15), TOLERANCE);
        assertEquals(0.11, TurnGate.curveSpeed(0.325, 0.11, 90), TOLERANCE);
        assertEquals(0.11, TurnGate.curveSpeed(0.325, 0.11, 180), TOLERANCE);
    }

    /** An animal that brakes for a turn spins on the spot. */
    @Test
    void aWalkerKeepsItsPaceOnTheCurve() {
        assertEquals(0.05, TurnGate.curveSpeed(0.05, 0.11, 180), TOLERANCE);
        assertEquals(0.11, TurnGate.curveSpeed(0.11, 0.11, 180), TOLERANCE);
    }

    @Test
    void aSwimmerSlowsDownWithTheTurnThatIsLeftToATenth() {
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

    /**
     * The point moves from 179 to -177 degrees. That is 4 degrees, but the shorter way to it leads
     * round the other side, where a post can stand ({@code
     * TurnRoomTest.aPostInsideTheSweepHasNone}).
     */
    @Test
    void theRoomOnOneSideSaysNothingOfTheTurnToTheOtherSide() {
        assertTrue(holds(179, 175), "the same side");
        assertFalse(holds(179, -177), "over the back to the other side");
        assertTrue(holds(-179, -170), "the same side");
        assertFalse(holds(-179, 177), "over the back to the other side");
        assertFalse(holds(179, 160), "far from the last yaw");
    }

    /** Whether an answer for a turn from 0 to one yaw holds for a turn to another one. */
    private static boolean holds(float asked, float wanted) {
        return new TurnGate.RoomAnswer(100, Vec3.ZERO, 0, asked, true)
                .holdsFor(101, Vec3.ZERO, 0, wanted);
    }

    @Test
    void theRoomIsAskedAgainAfterAWhileInAnotherPlaceAndAtAnotherHeight() {
        TurnGate.RoomAnswer answer = new TurnGate.RoomAnswer(100, Vec3.ZERO, 0, 90, true);
        assertTrue(answer.holdsFor(119, new Vec3(0.2, 0, 0.1), 30, 90));
        assertFalse(answer.holdsFor(120, Vec3.ZERO, 30, 90), "a block can be there now");
        assertFalse(answer.holdsFor(101, new Vec3(0.2, 0, 0.2), 30, 90), "another place");
        assertFalse(answer.holdsFor(101, new Vec3(0, 0.5, 0), 30, 90), "a slab higher");
    }

    /** Beside a long wall each walk backward would lead along the wall, and to no room. */
    @Test
    void aCurveIntoAWallBecomesATurnOnTheSpotAndNoReverse() {
        Verdict inTheOpen = TurnGate.decide(180, false, false, false);
        assertEquals(Verdict.STEP_TURN, TurnGate.onClosedCurve(inTheOpen, true));
        assertEquals(Verdict.WALK_SLOWER, TurnGate.onClosedCurve(inTheOpen, false));
        assertEquals(Verdict.REVERSE, TurnGate.onClosedCurve(Verdict.REVERSE, true), "in a lane");
        assertEquals(Verdict.WALK, TurnGate.onClosedCurve(Verdict.WALK, true));
    }
}
