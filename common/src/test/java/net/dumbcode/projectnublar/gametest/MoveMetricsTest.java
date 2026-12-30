package net.dumbcode.projectnublar.gametest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.gametest.MoveMetrics.Walk;
import org.junit.jupiter.api.Test;

/** Checks what {@link MoveMetrics.Walk} calls a turn on the spot. */
class MoveMetricsTest {
    private static final int TICKS = 40;

    /** The smallest circle of an adult Tyrannosaurus, in blocks. */
    private static final double RADIUS = 5;

    /** Its walk, in blocks per tick. */
    private static final double STEP = 0.11;

    @Test
    void aBodyTurnedByHandCountsAsAStandingTurn() {
        Walk yawTurned = new Walk(0, 0, 0, 0);
        Walk bodyTurned = new Walk(0, 0, 0, 0);
        for (int tick = 1; tick <= TICKS; tick++) {
            yawTurned.tick(0, 0, 2 * tick, 0, 0, RADIUS);
            // A push moves it, and that is no walk.
            bodyTurned.tick(0, STEP * tick, 0, 2 * tick, 0, RADIUS);
        }

        assertEquals(TICKS, yawTurned.standingTurnTicks(), "the yaw");
        assertEquals(0, yawTurned.standingBodyTurnTicks(), "a body that did not turn");
        assertEquals(TICKS, bodyTurned.standingBodyTurnTicks(), "the drawn body");
        assertEquals(0, bodyTurned.standingTurnTicks(), "a yaw that did not turn");
    }

    @Test
    void aWalkOnACircleCountsNone() {
        double turn = STEP / RADIUS;
        Walk walk = new Walk(RADIUS, 0, 0, 0);
        for (int tick = 1; tick <= TICKS; tick++) {
            double angle = turn * tick;
            float yaw = (float) Math.toDegrees(angle);
            walk.tick(RADIUS * Math.cos(angle), RADIUS * Math.sin(angle), yaw, yaw, STEP, RADIUS);
        }

        assertEquals(0, walk.standingTurnTicks(), "the yaw");
        assertEquals(0, walk.standingBodyTurnTicks(), "the drawn body");
    }

    /**
     * It stands for 5 ticks at a start of 3, walks, stands for 4 ticks and stands at the goal for
     * the 6 ticks of its braking. After an arrival those 6 are no stops.
     */
    @Test
    void aStopCountsAfterTheStartAndBeforeTheBrakingOfAnArrival() {
        assertEquals(2 + 4, walkWithAStop(true).stopTicks());
        assertEquals(2 + 4 + 6, walkWithAStop(false).stopTicks());
    }

    private static Walk walkWithAStop(boolean hasArrived) {
        Walk walk = new Walk(0, 0, 0, 0);
        walk.order(0, 10, STEP, 3, 6);
        double z = 0;
        for (int tick = 1; tick <= 100; tick++) {
            boolean stands = tick <= 5 || tick > 50 && tick <= 54 || tick > 94;
            double step = stands ? 0 : STEP;
            z += step;
            walk.tick(0, z, 0, 0, step, RADIUS);
        }
        walk.endOrder(hasArrived);
        return walk;
    }

    @Test
    void aBodyThatNeverStartsStopsFromTheEndOfItsStart() {
        Walk walk = new Walk(0, 0, 0, 0);
        walk.order(0, 1.5, STEP, 15, 30);
        for (int tick = 1; tick <= TICKS; tick++) {
            walk.tick(0, 0, 0, 0, 0, RADIUS);
        }
        walk.endOrder(false);

        assertEquals(TICKS - 15, walk.stopTicks());
    }

    /** It may look for 8 ticks. Its start of 3 ticks begins when it sets off. */
    @Test
    void theLookBeforeItSetsOffIsNoStopButALongerOneIs() {
        assertEquals(0, stopsAfterStanding(8, 0));
        assertEquals(2, stopsAfterStanding(13, 0), "it stood after the look and the start");
        assertEquals(1, stopsAfterStanding(4, 3), "a stop right after it set off");
    }

    /** Returns the stops of a body that stands, makes one step, stands again and walks on. */
    private static int stopsAfterStanding(int first, int second) {
        Walk walk = new Walk(0, 0, 0, 0);
        walk.order(0, 10, STEP, 3, 0);
        walk.mayLookFirst(8);
        double z = 0;
        for (int tick = 1; tick <= 60; tick++) {
            boolean stands = tick <= first || tick > first + 1 && tick <= first + 1 + second;
            double step = stands ? 0 : STEP;
            z += step;
            walk.tick(0, z, 0, 0, step, RADIUS);
        }
        walk.endOrder(false);
        return walk.stopTicks();
    }

    /** The braking way of a run is longer than that, and it hides no stop. */
    @Test
    void aBodyThatStandsNearTheGoalAndThenArrivesHasStopped() {
        Walk walk = new Walk(0, 0, 0, 0);
        walk.order(0, 10, STEP, 0, 30);
        double z = 0;
        for (int tick = 1; tick <= 200; tick++) {
            boolean stands = z >= 4.2 && tick <= 139;
            double step = stands ? 0 : STEP;
            z = Math.min(10, z + step);
            walk.tick(0, z, 0, 0, step, RADIUS);
        }
        walk.endOrder(true);

        // The 39th step brings it to 4.29 blocks, 5.71 before the goal.
        assertEquals(100, walk.stopTicks());
    }

    /** It stands for 20 ticks inside the time of its braking, walks on and arrives. */
    @Test
    void aShortStopRightBeforeTheArrivalCounts() {
        Walk walk = new Walk(0, 0, 0, 0);
        walk.order(0, 10, STEP, 0, 32);
        double z = 0;
        for (int tick = 1; tick <= 100; tick++) {
            double step = tick > 75 && tick <= 95 ? 0 : STEP;
            z += step;
            walk.tick(0, z, 0, 0, step, RADIUS);
        }
        walk.endOrder(true);

        assertEquals(20, walk.stopTicks());
    }

    @Test
    void aBodyThatStoodBesideItsGoalHasArrivedOnlyWhenItMovedTowardIt() {
        Walk walk = new Walk(0, 0, 0, 0);
        walk.order(1.5, 0, STEP, 0, 0);
        walk.tick(0, 0.05, 0, 0, 0.05, RADIUS);
        assertFalse(walk.isAtGoal(2), "it stands where it stood");

        walk.tick(0.3, 0.05, 0, 0, 0.3, RADIUS);
        assertTrue(walk.isAtGoal(2), "it came nearer");
        assertFalse(walk.isAtGoal(1), "it is not so near");
    }

    /** A straight walk past a goal beside it. */
    @Test
    void aWalkPastTheGoalCountsOnePass() {
        Walk walk = new Walk(0, 0, 0, 0);
        walk.order(1, 5, STEP, 0, 0);
        for (int tick = 1; tick <= 91; tick++) {
            walk.tick(0, STEP * tick, 0, 0, STEP, RADIUS);
        }

        assertEquals(1, walk.passes());
        assertEquals(0, walk.sideChanges());
    }

    /** A swing of half a degree is the rounding of a straight way; one of three is a change. */
    @Test
    void aSwingOfMoreThanADegreeChangesTheSide() {
        Walk small = new Walk(0, 0, 0, 0);
        Walk large = new Walk(0, 0, 0, 0);
        small.order(0, 50, STEP, 0, 0);
        large.order(0, 50, STEP, 0, 0);
        double[] swing = {1, -1, 1, -1};
        for (int tick = 0; tick < swing.length; tick++) {
            small.tick(0, STEP * tick, swing[tick] / 4, 0, STEP, RADIUS);
            large.tick(0, STEP * tick, swing[tick] * 1.5, 0, STEP, RADIUS);
        }

        assertEquals(0, small.sideChanges());
        assertEquals(3, large.sideChanges());
    }
}
