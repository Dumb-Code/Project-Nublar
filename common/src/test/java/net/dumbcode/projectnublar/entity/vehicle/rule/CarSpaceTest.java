package net.dumbcode.projectnublar.entity.vehicle.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * How far a car gets between solid things. The car here is 6 blocks long, 3 wide and 2 high, its
 * nose is 3 blocks ahead of its place, and it looks to the south (+z). The ground is at height 0.
 */
class CarSpaceTest {
    private static final double EXACT = 1.0E-9;
    private static final double CLIMB = 1.0;
    private static final double GUARD = MoveGuard.MARGIN;
    private static final CarSpace.Outline CAR = CarSpace.Outline.of(6.0, 3.0, 3.0, ahead -> 2.0);

    /** The front 3 blocks are 4 high, the rest is 2 high. */
    private static final CarSpace.Outline CAB =
            CarSpace.Outline.of(6.0, 3.0, 3.0, ahead -> ahead > 0.0 ? 4.0 : 2.0);

    private final CarSpace space = new CarSpace();
    private final CarSpace.Boxes boxes = new CarSpace.Boxes();
    private final CarSpace.Way way = new CarSpace.Way();

    // ---- Walls ----

    @Test
    void aWholeStepOnFlatGroundIsNotCut() {
        ground();
        drive(CAR, 0.0F, 0.3, 0.0, 1.2);
        assertEquals(0.3, way.x, EXACT);
        assertEquals(1.2, way.z, EXACT);
        assertFalse(way.cutX || way.cutY || way.cutZ || way.stepped);
        assertTrue(space.stands(boxes));
    }

    @Test
    void aWallAheadStopsTheNoseAndAWallBehindStopsTheTail() {
        ground();
        wall(-5.0, 4.0, 5.0, 5.0);
        wall(-5.0, -5.0, 5.0, -4.0);
        drive(CAR, 0.0F, 0.0, 0.0, 1.5);
        assertEquals(1.0, way.z, EXACT);
        assertTrue(way.cutZ);
        assertFalse(way.cutX);
        drive(CAR, 0.0F, 0.0, 0.0, -1.5);
        assertEquals(-1.0, way.z, EXACT);
    }

    /** The post is 0.25 wide and thinner than the gap between the middles of two boxes. */
    @Test
    void aThinPostStopsACarAtEveryPlaceOfItsFront() {
        for (double side = -1.4; side <= 1.4; side += 0.05) {
            space.clear();
            ground();
            wall(side - 0.125, 3.5, side + 0.125, 3.75);
            drive(CAR, 0.0F, 0.0, 0.0, 1.2);
            assertEquals(0.5, way.z, EXACT, "post at " + side);
        }
    }

    @Test
    void aWallBesideTheMiddleStopsTheWayToTheSideOnly() {
        ground();
        wall(1.7, -0.1, 1.9, 0.1);
        drive(CAR, 0.0F, 0.6, 0.0, 0.8);
        assertEquals(0.2, way.x, EXACT);
        assertEquals(0.8, way.z, EXACT);
        assertTrue(way.cutX);
        assertFalse(way.cutZ);
    }

    /** At 45 degrees no box is outside the turned outline by more than a quarter of a block. */
    @Test
    void aCarAtASlantStopsWhereItsCornerMeetsTheWall() {
        ground();
        wall(-20.0, 4.0, 20.0, 5.0);
        drive(CAR, 45.0F, 0.0, 0.0, 2.0);
        double corner = (3.0 + 1.5) * Math.sqrt(0.5);
        assertTrue(way.z > 4.0 - corner - 0.25 && way.z < 4.0 - corner + 0.25, "way " + way.z);
        assertTrue(way.cutZ);
    }

    @Test
    void aLowBeamStopsTheHighFrontAndLetsTheRearPass() {
        ground();
        space.addSolid(-5.0, 2.5, 3.5, 5.0, 3.0, 4.0);
        drive(CAB, 0.0F, 0.0, 0.0, 1.0);
        assertEquals(0.5, way.z, EXACT);
        drive(CAR, 0.0F, 0.0, 0.0, 1.0);
        assertEquals(1.0, way.z, EXACT);
        // The high front has passed the beam already.
        space.at(0.0, 0.0, 5.0).move(boxesOf(CAB, 0.0F), 0.0, 0.0, 1.0, CLIMB, way);
        assertEquals(1.0, way.z, EXACT);
    }

    /** Walls stand on whole blocks: the seams between them are no edges. */
    @Test
    void aCarThatTouchesAWallSlidesAlongItsSeams() {
        ground();
        for (int block = -8; block < 20; block++) {
            wall(1.5, block, 2.5, block + 1.0);
        }
        drive(CAR, 0.0F, 0.4, 0.0, 1.2);
        assertEquals(0.0, way.x, EXACT);
        assertEquals(1.2, way.z, EXACT);

        // A hair inside the wall is still beside it, for the way along it and for a turn.
        space.at(0.025, 0.0, 0.0).move(boxesOf(CAR, 0.0F), 0.4, 0.0, 1.2, CLIMB, way);
        assertEquals(0.0, way.x, EXACT);
        assertEquals(1.2, way.z, EXACT);
        assertTrue(space.isFree(boxes, 0.03));
    }

    /** A block has closed in on the car: it drives out, and stops at the next one. */
    @Test
    void aCarInsideABlockDrivesOutOnceTheBlockIsForgotten() {
        ground();
        wall(-0.5, 2.0, 0.5, 3.0);
        wall(-0.5, 4.0, 0.5, 5.0);
        boxesOf(CAR, 0.0F);
        assertTrue(space.at(0.0, 0.0, 0.0).dropOverlapping(boxes, GUARD));
        assertEquals(2, space.solids());
        assertTrue(space.isFree(boxes, GUARD));
        assertFalse(space.dropOverlapping(boxes, GUARD));

        drive(CAR, 0.0F, 0.0, 0.0, 1.5);
        assertEquals(1.0, way.z, EXACT);
        assertTrue(space.stands(boxes));
        drive(CAR, 0.0F, 0.0, 0.0, -1.5);
        assertEquals(-1.5, way.z, EXACT);
    }

    // ---- Up and down ----

    @Test
    void aLedgeUnderOnlyTheFrontLiftsTheWholeCar() {
        ground();
        space.addSolid(-5.0, 0.0, 3.5, 5.0, 1.0, 9.0);
        drive(CAR, 0.0F, 0.0, 0.0, 1.0);
        assertEquals(1.0, way.z, EXACT);
        assertEquals(1.0, way.y, EXACT);
        assertTrue(way.stepped);
        assertFalse(way.cutX || way.cutY || way.cutZ);
        assertTrue(space.stands(boxes));
    }

    @Test
    void aHalfBlockLiftsTheCarByHalfABlock() {
        ground();
        space.addSolid(-5.0, 0.0, 3.5, 5.0, 0.5, 9.0);
        drive(CAR, 0.0F, 0.0, 0.0, 1.0);
        assertEquals(0.5, way.y, EXACT);
    }

    @Test
    void aWallHigherThanTheClimbIsNotClimbed() {
        ground();
        space.addSolid(-5.0, 0.0, 3.5, 5.0, 1.5, 9.0);
        drive(CAR, 0.0F, 0.0, 0.0, 1.0);
        assertEquals(0.5, way.z, EXACT);
        assertEquals(0.0, way.y, EXACT);
        assertFalse(way.stepped);
        assertTrue(way.cutZ);
    }

    @Test
    void aCeilingOverOnlyTheRearStopsTheClimb() {
        ground();
        space.addSolid(-5.0, 0.0, 3.5, 5.0, 1.0, 9.0);
        space.addSolid(-5.0, 2.5, -3.0, 5.0, 3.0, -2.0);
        drive(CAR, 0.0F, 0.0, 0.0, 1.0);
        assertEquals(0.5, way.z, EXACT);
        assertEquals(0.0, way.y, EXACT);
        assertFalse(way.stepped);
    }

    @Test
    void aCarInTheAirClimbsNothingButOneThatLandsDoes() {
        space.addSolid(-5.0, 0.0, 3.5, 5.0, 1.0, 9.0);
        drive(CAR, 0.0F, 0.0, -0.04, 1.0);
        assertEquals(0.5, way.z, EXACT);
        assertEquals(-0.04, way.y, EXACT);

        space.addSolid(-20.0, -1.2, -20.0, 20.0, -0.2, 20.0);
        drive(CAR, 0.0F, 0.0, -0.5, 1.0);
        assertEquals(1.0, way.z, EXACT);
        assertEquals(1.0, way.y, EXACT);
        assertTrue(way.cutY, "the ground ended the fall");
    }

    @Test
    void aCarStandsOnAnythingUnderOneOfItsBoxes() {
        space.addSolid(-0.2, -3.0, -0.2, 0.2, 0.0, 0.2);
        space.at(0.0, 0.7, 0.0).move(boxesOf(CAR, 30.0F), 0.0, -0.9, 0.0, CLIMB, way);
        assertEquals(-0.7, way.y, EXACT);
        assertTrue(way.cutY);
        assertTrue(space.stands(boxes));

        assertTrue(space.at(0.0, 0.05, 0.0).stands(boxes));
        assertFalse(space.at(0.0, 0.06, 0.0).stands(boxes));
        assertFalse(space.at(9.0, 0.0, 0.0).stands(boxes));
    }

    // ---- The guard's questions ----

    @Test
    void aBoxMayStandAsDeepInAWallAsTheMarginSays() {
        wall(1.5, -5.0, 2.5, 5.0);
        boxesOf(CAR, 0.0F);
        assertTrue(space.at(0.04, 0.0, 0.0).isFree(boxes, GUARD));
        assertFalse(space.at(0.06, 0.0, 0.0).isFree(boxes, GUARD));
    }

    @Test
    void aWayThroughAWallIsNotFreeAlthoughBothEndsAre() {
        ground();
        wall(-5.0, 5.0, 5.0, 5.2);
        boxesOf(CAR, 0.0F);
        space.at(0.0, 0.0, 9.0);
        assertTrue(space.isFree(boxes, GUARD));
        assertFalse(MoveGuard.couldArrive(space, boxes, 0.0, 0.0, 9.0, CLIMB));
        assertEquals(9.0, space.z(), EXACT);

        // The floor of a storey is a wall too.
        space.clear();
        space.addSolid(-9.0, -1.0, -9.0, 9.0, -0.9, 9.0);
        space.at(0.0, -4.0, 0.0);
        assertTrue(space.isFree(boxes, GUARD));
        assertFalse(MoveGuard.couldArrive(space, boxes, 0.0, -4.0, 0.0, CLIMB));
    }

    /** The mover goes along the longer axis first, so it passes a post that the slant would hit. */
    @Test
    void aWayRoundAPostIsFreeWhenTheMoverCanTakeIt() {
        ground();
        wall(1.6, -3.4, 1.8, -3.2);
        wall(1.6, -2.9, 1.8, -2.7);
        boxesOf(CAR, 0.0F);
        space.at(0.9, 0.0, 1.0);
        assertTrue(
                space.isFree(boxes, GUARD)
                        && MoveGuard.couldArrive(space, boxes, 0.9, 0.0, 1.0, CLIMB));
    }

    @Test
    void aStepUpAndAStepDownAreWaysThatAreFree() {
        ground();
        space.addSolid(-5.0, 0.0, 3.5, 5.0, 1.0, 20.0);
        boxesOf(CAR, 0.0F);
        space.at(0.0, 1.0, 1.0);
        assertTrue(MoveGuard.couldArrive(space, boxes, 0.0, 1.0, 1.0, CLIMB));
        space.at(0.0, 0.0, -1.0);
        assertTrue(MoveGuard.couldArrive(space, boxes, 0.0, -1.0, -2.0, CLIMB));
    }

    /** More solid things than the first arrays hold: 20 by 20 blocks of ground. */
    @Test
    void theSpaceGrowsWithTheThingsInIt() {
        for (int x = -10; x < 10; x++) {
            for (int z = -10; z < 10; z++) {
                space.addSolid(x, -1.0, z, x + 1.0, 0.0, z + 1.0);
            }
        }
        wall(-5.0, 4.0, 5.0, 5.0);
        assertEquals(401, space.solids());
        drive(CAR, 0.0F, 0.0, -0.5, 1.5);
        assertEquals(1.0, way.z, EXACT);
        assertEquals(0.0, way.y, EXACT);
    }

    private void ground() {
        space.addSolid(-50.0, -1.0, -50.0, 50.0, 0.0, 50.0);
    }

    private void wall(double minX, double minZ, double maxX, double maxZ) {
        space.addSolid(minX, 0.0, minZ, maxX, 3.0, maxZ);
    }

    private CarSpace.Boxes boxesOf(CarSpace.Outline outline, float yaw) {
        boxes.set(outline, yaw);
        return boxes;
    }

    private void drive(CarSpace.Outline outline, float yaw, double x, double y, double z) {
        space.at(0.0, 0.0, 0.0).move(boxesOf(outline, yaw), x, y, z, CLIMB, way);
    }
}
