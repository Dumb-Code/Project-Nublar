package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LeaderTrailTest {

    private static final double EPSILON = 1.0E-9D;

    @Test
    void emptyTrailHasNoPoint() {
        LeaderTrail trail = new LeaderTrail();
        assertNull(trail.pointAt(0D));
        assertTrue(Double.isNaN(trail.project(0D, 0D, Double.NaN, 5D)));
        assertTrue(Double.isNaN(trail.headArc()));
    }

    @Test
    void recordsOnlyEveryBlockWalked() {
        LeaderTrail trail = new LeaderTrail();
        assertTrue(trail.record(0D, 64D, 0D) >= 0);
        assertEquals(-1, trail.record(0.5D, 64D, 0D));
        assertTrue(trail.record(1D, 64D, 0D) >= 0);
        assertEquals(2, trail.size());
    }

    @Test
    void arcGrowsWithTheDistanceWalked() {
        LeaderTrail trail = new LeaderTrail();
        trail.record(0D, 64D, 0D);
        trail.record(3D, 64D, 0D);
        trail.record(3D, 64D, 4D);
        assertEquals(7D, trail.headArc(), EPSILON);
        assertEquals(0D, trail.tailArc(), EPSILON);
    }

    @Test
    void pointAtInterpolatesAndGivesTheDirection() {
        LeaderTrail trail = new LeaderTrail();
        trail.record(0D, 64D, 0D);
        trail.record(3D, 64D, 0D);
        trail.record(3D, 66D, 4D);
        LeaderTrail.TrailPoint point = trail.pointAt(5D);
        assertEquals(3D, point.x(), EPSILON);
        assertEquals(2D, point.z(), EPSILON);
        assertEquals(65D, point.y(), EPSILON);
        assertEquals(0D, point.dirX(), EPSILON);
        assertEquals(1D, point.dirZ(), EPSILON);
        assertEquals(5D, point.arc(), EPSILON);
    }

    @Test
    void pointAtClampsToTheTrail() {
        LeaderTrail trail = new LeaderTrail();
        trail.record(0D, 64D, 0D);
        trail.record(3D, 64D, 0D);
        assertEquals(3D, trail.pointAt(100D).x(), EPSILON);
        assertEquals(0D, trail.pointAt(-5D).x(), EPSILON);
    }

    @Test
    void projectFindsTheNearestArc() {
        LeaderTrail trail = new LeaderTrail();
        trail.record(0D, 64D, 0D);
        trail.record(3D, 64D, 0D);
        trail.record(3D, 64D, 4D);
        assertEquals(4D, trail.project(4D, 1D, Double.NaN, 5D), EPSILON);
    }

    @Test
    void projectWithAHintIgnoresFarSegments() {
        // A U-turn: the return leg passes close to the first one.
        LeaderTrail trail = new LeaderTrail();
        trail.record(0D, 64D, 0D);
        trail.record(10D, 64D, 0D);
        trail.record(10D, 64D, 2D);
        trail.record(0D, 64D, 2D);
        assertEquals(20D, trail.project(2D, 1.1D, Double.NaN, 5D), EPSILON);
        assertEquals(2D, trail.project(2D, 1.1D, 2D, 5D), EPSILON);
    }

    @Test
    void theTrailKeepsTheColumnLengthPlusSixteenAndAtLeast128() {
        LeaderTrail trail = new LeaderTrail();
        // 12 Gallimimus in single file: 11 x 2.8 + 16 is less than 128.
        trail.holdColumn(30.8D);
        for (int x = 0; x < 200; x++) {
            trail.setRoom(trail.record(x, 64D, 0D), x, 0F);
        }
        assertEquals(128, trail.size());
        assertEquals(199D, trail.headArc(), EPSILON);
        assertEquals(72D, trail.tailArc(), EPSILON);
        assertEquals(72D, trail.pointAt(0D).x(), EPSILON);
        // 100 of them: 99 x 2.8 = 277.2 blocks, and 16 more.
        trail.holdColumn(277.2D);
        assertEquals(294, trail.capacity());
        assertEquals(72D, trail.tailArc(), EPSILON, "the points of before stay");
        assertEquals(199D, trail.newest().x(), EPSILON);
        assertEquals(100F, trail.minRoom(100D, 199D, true), 0F, "each point keeps its own room");
        for (int x = 200; x < 400; x++) {
            trail.record(x, 64D, 0D);
        }
        assertEquals(294, trail.size());
        assertEquals(106D, trail.tailArc(), EPSILON);
        trail.holdColumn(30.8D);
        assertEquals(294, trail.capacity(), "a herd that gets smaller keeps its trail");
    }

    @Test
    void aMarkBetweenTwoPointsGoesToTheNextPoint() {
        LeaderTrail trail = new LeaderTrail();
        trail.record(0D, 64D, 0D);
        trail.record(1D, 64D, 0D);
        // A jump of 1.5 that ends before the next point is recorded.
        assertEquals(-1, trail.record(1.6D, 65D, 0D, LeaderTrail.Mark.JUMP, 1.5D));
        trail.record(2.1D, 65D, 0D);
        trail.record(3.2D, 64D, 0D, LeaderTrail.Mark.SWIM, 0D);
        trail.record(4.2D, 64D, 0D);
        assertEquals(0D, trail.highestJump(1D, 1D), EPSILON);
        assertEquals(1.5D, trail.highestJump(1.5D, 1.5D), EPSILON, "on the way to the point behind the jump");
        assertEquals(1.5D, trail.highestJump(2.1D, 2.1D), EPSILON);
        assertFalse(trail.hasSwim(2.1D, 2.1D));
        assertTrue(trail.hasSwim(3D, 3D));
        assertFalse(trail.hasSwim(4D, 4D));
        assertEquals(1.5D, trail.highestJump(0D, 4.2D), EPSILON);
        assertEquals(0D, trail.highestJump(2.5D, 4.2D), EPSILON);
        assertTrue(trail.hasSwim(0D, 4.2D));
        assertFalse(trail.hasSwim(0D, 2.1D));
        trail.clear();
        trail.record(0D, 64D, 0D);
        assertEquals(0D, trail.highestJump(0D, 0D), EPSILON, "a new journey knows nothing of the old one");
        assertFalse(trail.hasSwim(0D, 0D), "a new journey knows nothing of the old one");
    }

    /** The herd gets no slot on the way between, and a search along the trail stays short. */
    @Test
    void aLeaderThatIsPutFarAwayBeginsItsTrailAnewThere() {
        LeaderTrail trail = new LeaderTrail();
        for (int x = 0; x <= 20; x++) {
            trail.setRoom(trail.record(x, 64D, 0D), 0.6F, 0.6F);
        }
        trail.record(1_000_020D, 70D, 0D, LeaderTrail.Mark.SWIM, 0D);
        assertEquals(1, trail.size());
        assertTrue(trail.headArc() > 20D && trail.headArc() < 22D, "the arc goes on: " + trail.headArc());
        assertEquals(1_000_020D, trail.pointAt(trail.headArc() - 5D).x(), EPSILON, "no slot on the way there");
        assertTrue(trail.hasSwim(trail.headArc(), trail.headArc()), "it was put into water");
        trail.record(1_000_021D, 70D, 0D);
        assertEquals(1D, trail.headArc() - trail.tailArc(), EPSILON);
        // A step to the side before a gap, a jump or a stream is no such move.
        trail.record(1_000_033D, 70D, 0D);
        assertEquals(3, trail.size());
        assertEquals(13D, trail.headArc() - trail.tailArc(), EPSILON);
    }

    /** The leader steps up at 3.4, and the edge of the bank lies up to 1.5 blocks ahead of it. */
    @Test
    void aHighStepMarksTheTrailUpToBehindItsEdge() {
        LeaderTrail trail = new LeaderTrail();
        for (int x = 0; x <= 3; x++) {
            trail.record(x, 64D, 0D);
        }
        trail.markStep(3.4D, 0D, 2D, 1.5D);
        for (int x = 4; x <= 8; x++) {
            trail.record(x, 66D, 0D);
        }
        assertEquals(2D, trail.highestStep(0D, 8D), EPSILON);
        assertEquals(2D, trail.highestStep(4.8D, 8D), EPSILON, "right before the edge");
        assertEquals(0D, trail.highestStep(5.1D, 8D), EPSILON, "on the bank");
        assertEquals(0D, trail.highestStep(0D, 3D), EPSILON, "the way there");
        assertEquals(0D, trail.highestJump(0D, 8D), EPSILON, "a step is no jump");
        trail.holdColumn(200D);
        assertEquals(2D, trail.highestStep(4.8D, 8D), EPSILON, "in a larger ring");
        trail.clear();
        trail.record(0D, 64D, 0D);
        trail.record(1D, 64D, 0D);
        assertEquals(0D, trail.highestStep(0D, 1D), EPSILON, "a new journey");
    }

    @Test
    void thePointBeforeTheFirstPlaceOfTheRingIsItsLastPlace() {
        LeaderTrail trail = new LeaderTrail();
        for (int x = 0; x < 128; x++) {
            trail.record(x, 64D, 0D);
        }
        int index = trail.record(128D, 64D, 0D);
        trail.setRoom(trail.before(index), 3F, 3F);
        trail.setRoom(index, 5F, 5F);
        assertEquals(3F, trail.pointAt(127.5D).roomPos(), 0F);
    }

    @Test
    void aPlaceBehindTheTrailLiesBelowItsTail() {
        LeaderTrail trail = new LeaderTrail();
        trail.record(10D, 64D, 0D);
        trail.record(20D, 64D, 0D);
        assertEquals(-4D, trail.placeOf(6D, 3D, Double.NaN, 12D), EPSILON);
        assertEquals(0D, trail.placeOf(10D, 7D, Double.NaN, 12D), EPSILON, "beside the first point");
        assertEquals(5D, trail.placeOf(15D, 3D, Double.NaN, 12D), EPSILON);
    }

    @Test
    void sideRoomIsUnknownUntilMeasuredAndUsesTheTighterEnd() {
        LeaderTrail trail = new LeaderTrail();
        int first = trail.record(0D, 64D, 0D);
        int second = trail.record(2D, 64D, 0D);
        trail.setRoom(first, 3F, 1F);
        assertTrue(Float.isNaN(trail.pointAt(1D).roomPos()));
        trail.setRoom(second, 2F, 4F);
        assertEquals(2F, trail.pointAt(1D).roomPos(), 0F);
        assertEquals(1F, trail.pointAt(1D).roomNeg(), 0F);
    }

    @Test
    void minRoomTakesTheTightestPointInTheRange() {
        LeaderTrail trail = new LeaderTrail();
        for (int x = 0; x <= 10; x++) {
            trail.setRoom(trail.record(x, 64D, 0D), x == 7 ? 1F : 5F, 5F);
        }
        assertEquals(5F, trail.minRoom(2D, 5D, true), 0F);
        assertEquals(1F, trail.minRoom(2D, 6.5D, true), 0F, "the range touches the segment that ends at the tight point");
        assertEquals(5F, trail.minRoom(8D, 10D, true), 0F);
        assertEquals(5F, trail.minRoom(2D, 6.5D, false), 0F);
        assertEquals(5F, trail.minRoom(-3D, 1D, true), 0F, "clamped to the trail");
        trail.setRoom(trail.record(11D, 64D, 0D), 5F, Float.NaN);
        assertTrue(Float.isNaN(trail.minRoom(9D, 11D, false)), "an unmeasured point makes the range unknown");
    }

    @Test
    void clearEmptiesTheTrail() {
        LeaderTrail trail = new LeaderTrail();
        trail.record(0D, 64D, 0D);
        trail.record(2D, 64D, 0D);
        trail.clear();
        assertEquals(0, trail.size());
        assertNull(trail.newest());
    }
}
