package net.dumbcode.projectnublar.entity.vehicle.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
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

    /**
     * The load is 2 long and stands in the rear half: its nose is 0.5 behind the place of the car.
     * The first row of boxes that it covers reaches 0.125 behind that place.
     */
    @Test
    void aLoadStopsAtABeamUnderWhichTheEmptyCarPasses() {
        CarSpace.Outline small = CarSpace.Outline.of(2.0, 1.5, 1.0, ahead -> 1.0);
        LashRule.Place place = new LashRule.Place(-1.5F, 0.0F, 2.0F, 0.0F);
        ground();
        space.addSolid(-5.0, 3.0, 1.0, 5.0, 3.4, 1.5);
        drive(CAR, 0.0F, 0.0, 0.0, 2.0);
        assertEquals(2.0, way.z, EXACT);
        drive(CAR.withLoad(small, place, 3.5), 0.0F, 0.0, 0.0, 2.0);
        assertEquals(1.125, way.z, EXACT);
        drive(CAR.withLoad(small, place, 3.0), 0.0F, 0.0, 0.0, 2.0);
        assertEquals(2.0, way.z, EXACT, "a load no higher than the beam");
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
        space.addSolid(-5.0, -0.2, 3.5, 5.0, 0.8, 9.0);
        drive(CAR, 0.0F, 0.0, -0.04, 1.0);
        assertEquals(0.5, way.z, EXACT);
        assertEquals(-0.04, way.y, EXACT);

        space.addSolid(-20.0, -1.2, -20.0, 20.0, -0.2, 20.0);
        drive(CAR, 0.0F, 0.0, -0.5, 1.0);
        assertEquals(1.0, way.z, EXACT);
        assertEquals(0.8, way.y, EXACT);
        assertTrue(way.cutY, "the ground ended the fall");
    }

    /** The car starts 0.6 above the ground and comes down in this step. A fence is 1.5 high. */
    @Test
    void aCarThatComesDownClimbsFromTheGroundAndNotFromTheAir() {
        space.addSolid(-20.0, -1.6, -20.0, 20.0, -0.6, 20.0);
        space.addSolid(-5.0, -0.6, 3.5, 5.0, 0.9, 3.75);
        drive(CAR, 0.0F, 0.0, -0.8, 1.2);
        assertEquals(0.5, way.z, EXACT);
        assertEquals(-0.6, way.y, EXACT);
        assertFalse(way.stepped);
    }

    /** From a dirt path onto stone is 1/16, and the beam of the door begins at the same place. */
    @Test
    void aCarGoesThroughALowDoorOverASillOfASixteenth() {
        ground();
        space.addSolid(-5.0, 0.0, 3.5, 5.0, 0.0625, 20.0);
        space.addSolid(-5.0, 2.5, 3.5, 5.0, 3.5, 4.5);
        drive(CAR, 0.0F, 0.0, 0.0, 1.2);
        assertEquals(1.2, way.z, EXACT);
        assertEquals(0.0625, way.y, EXACT);
        assertTrue(way.stepped && !way.cutZ);
    }

    /** Behind the first tread is a second one: each is climbed from the height before it. */
    @Test
    void twoTreadsInOneStepAreClimbedAsHighAsTheClimbAllows() {
        ground();
        space.addSolid(-5.0, 0.0, 3.5, 5.0, 0.5, 9.0);
        space.addSolid(-5.0, 0.0, 4.0, 5.0, 1.0, 9.0);
        drive(CAR, 0.0F, 0.0, 0.0, 1.2);
        assertEquals(1.2, way.z, EXACT);
        assertEquals(1.0, way.y, EXACT);
        space.addSolid(-5.0, 0.0, 4.1, 5.0, 1.5, 9.0);
        drive(CAR, 0.0F, 0.0, 0.0, 1.2);
        assertEquals(1.1, way.z, EXACT);
        assertEquals(1.0, way.y, EXACT);
        assertTrue(way.cutZ);
    }

    /**
     * One corner is on a tread and the car turns, so nothing is under it for a moment. It climbs
     * the next tread all the same, and does not stop dead at it.
     */
    @Test
    void aCarThatStoodBeforeItTurnedStillClimbs() {
        space.addSolid(-5.0, -0.5, 3.5, 5.0, 0.5, 9.0);
        space.at(0.0, 0.0, 0.0).move(boxesOf(CAR, 0.0F), true, 0.0, 0.0, 1.2, CLIMB, way);
        assertEquals(1.2, way.z, EXACT);
        assertEquals(0.5, way.y, EXACT);
        space.at(0.0, 0.0, 0.0).move(boxes, false, 0.0, 0.0, 1.2, CLIMB, way);
        assertEquals(0.5, way.z, EXACT);
    }

    // ---- The sides of ramps ----

    /**
     * The car drives over the side of a ledge at a slant. Its corner is now under a box and now
     * between two. It never goes up again by more than it has just fallen.
     */
    @Test
    void overTheSideOfALedgeACarAtASlantComesDownOnce() {
        int between = 0;
        for (float yaw = 10.0F; yaw < 90.0F; yaw += 5.0F) {
            for (double step = 0.11; step < 1.5; step += 0.1) {
                between += leavesTheLedge(yaw, step);
            }
        }
        assertTrue(between > 100, "the ledge was between two boxes in " + between + " ticks only");
    }

    /** Returns in how many ticks the car was at the edge and did not stand. */
    private int leavesTheLedge(float yaw, double step) {
        String where = "yaw " + yaw + ", " + step + " per tick, at ";
        space.clear();
        space.addSolid(-90.0, -2.0, -90.0, 90.0, -1.0, 90.0);
        space.addSolid(-9.0, -1.0, -9.0, 0.0, 0.0, 0.0);
        boxesOf(CAR, yaw);
        double angle = Math.toRadians(yaw);
        // Along the nose, so that the corner of the ledge goes along the side of the car.
        double stepX = -step * Math.sin(angle);
        double stepZ = step * Math.cos(angle);
        double fromX = 1.45 * Math.cos(angle) + 2.6 * Math.sin(angle);
        double fromZ = 1.45 * Math.sin(angle) - 2.6 * Math.cos(angle);
        space.at(fromX, 0.0, fromZ);
        assertTrue(space.isAtEdge(boxes), where + space.z());
        double fall = 0.0;
        int between = 0;
        while (space.y() > -0.5) {
            double before = space.y();
            boolean stands = space.stands(boxes);
            boolean atEdge = space.isAtEdge(boxes);
            between += atEdge && !stands ? 1 : 0;
            fall = stands ? 0.0 : atEdge ? fall - 0.04 : -1.0;
            space.move(boxes, space.canClimb(boxes, fall), stepX, fall, stepZ, CLIMB, way);
            assertEquals(stepX, way.x, EXACT, where + space.z());
            assertEquals(stepZ, way.z, EXACT, where + space.z());
            assertTrue(space.y() <= 0.0 && space.y() - before < 0.25, where + space.z());
            assertTrue(space.z() < 40.0, where + space.z() + " it never comes down");
        }

        // It did not come down between two boxes: no box of it comes over the ledge after this.
        double x = space.x();
        double z = space.z();
        for (double way = 0.0; way < 3.0 && step > 0.35; way += 0.05) {
            space.at(x - way * Math.sin(angle), 0.0, z + way * Math.cos(angle));
            assertFalse(space.stands(boxes), where + z + " it came down too early");
        }
        return between;
    }

    /** It drives along a ledge that is 0.1 block beside it. Nothing is under it, so it falls. */
    @Test
    void aLedgeBesideACarIsNoEdgeUnderIt() {
        for (float yaw = 0.0F; yaw < 360.0F; yaw += 90.0F) {
            space.clear();
            space.addSolid(-9.0, -1.0, -90.0, -1.6, 0.0, 90.0);
            space.addSolid(-90.0, -1.0, 3.1, 90.0, 0.0, 9.0);
            assertFalse(
                    space.at(yaw % 180.0F == 0.0F ? 0.0 : 1.5, 0.0, 0.0)
                            .isAtEdge(boxesOf(CAR, yaw)));
        }
        // At 45 degrees the corners of its boxes are 1.71 to the side of its middle line.
        space.clear();
        space.addSolid(-1.0, -1.0, -1.0, 0.0, 0.0, 0.0);
        double side = Math.sqrt(0.5);
        boxesOf(CAR, 45.0F);
        assertTrue(space.at(1.66 * side, 0.0, 1.66 * side).isAtEdge(boxes));
        assertFalse(space.at(1.75 * side, 0.0, 1.75 * side).isAtEdge(boxes));
    }

    /**
     * The corner of the ledge is between two boxes and the car hardly moves. It may touch the ledge
     * in each tick, but it must not hang there: the server would set it back for that.
     */
    @Test
    void aCarThatCreepsAtAnEdgeComesDown() {
        space.addSolid(-90.0, -2.0, -90.0, 90.0, -1.0, 90.0);
        space.addSolid(-9.0, -1.0, -9.0, 0.0, 0.0, 0.0);
        boxesOf(CAR, 45.0F);
        double step = Math.sqrt(0.5);
        double place = 1.1 * step;
        while (space.at(3.0 * step - place, 0.0, place).stands(boxes)) {
            place += 0.02;
            assertTrue(place < 9.0, "it is always over the ledge");
        }
        // The next box is 0.015 block from standing on the ledge: 30 ticks of this creeping.
        double next = 0.015;
        while (!space.at(3.0 * step - place - next, 0.0, place + next).stands(boxes)) {
            place += 0.001;
            assertTrue(place < 9.0, "there is no next box");
        }
        assertTrue(space.at(3.0 * step - place, 0.0, place).isAtEdge(boxes));
        double fall = 0.0;
        int ticks = 0;
        while (space.y() > -0.9) {
            fall = Math.max(-1.0, fall - 0.04);
            boolean climbs = space.canClimb(boxes, fall);
            space.move(boxes, climbs, -0.0005, fall, 0.0005, CLIMB, way);
            ticks++;
            assertTrue(ticks < 25, "it hangs at " + space.y());
        }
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
        assertTrue(space.at(0.030, 0.0, 0.0).isFree(boxes, GUARD));
        assertFalse(space.at(0.032, 0.0, 0.0).isFree(boxes, GUARD));
    }

    /**
     * A wall of single blocks. If a box could be so deep in its side that the block below carries
     * it, a changed client could climb every wall.
     */
    @Test
    void theSideOfAWallNeverCarriesACarThatTheGuardAllowsThere() {
        for (int height = 0; height < 12; height++) {
            space.addSolid(1.5, height, -5.0, 2.5, height + 1.0, 5.0);
        }
        boxesOf(CAR, 0.0F);
        int allowed = 0;
        for (int depth = 0; depth < 200; depth++) {
            space.at(depth / 1000.0 + 0.0005, 5.0, 0.0);
            boolean free = space.isFree(boxes, GUARD);
            allowed += free ? 1 : 0;
            assertFalse(free && space.stands(boxes), "it stands with a depth of " + space.x());
        }
        assertEquals(31, allowed);
        // The top of the wall carries it.
        assertTrue(space.at(0.045, 12.0, 0.0).stands(boxes));
    }

    /**
     * The corner of a tower is between two boxes of a car at a slant, where no box is in it. The
     * blocks of the tower carry nobody there, but its top does.
     */
    @Test
    void theCornerOfATowerHoldsACarOnlyAtItsTop() {
        for (int height = 0; height < 12; height++) {
            space.addSolid(-1.0, height, -1.0, 0.0, height + 1.0, 0.0);
        }
        boxesOf(CAR, 45.0F);
        double side = Math.sqrt(0.5);
        double along = 0.0;
        // Looks for the place between two boxes, along the side of the car.
        while (!space.at((1.45 + along) * side, 5.0, (1.45 - along) * side).isFree(boxes, GUARD)) {
            along += 0.05;
            assertTrue(along < 1.0, "no box is beside the corner");
        }
        assertTrue(space.isAtEdge(boxes));
        assertFalse(space.isHeld(boxes));
        assertTrue(space.at(space.x(), 12.0, space.z()).isHeld(boxes));
        assertFalse(space.stands(boxes));
    }

    /** With a gap of 0.005 between the two rules an honest car would hang there or be set back. */
    @Test
    void aCarOnAnEdgeStandsForItselfAndForTheGuardOrFallsPast() {
        for (int over = 0; over < 80; over++) {
            space.clear();
            space.addSolid(1.5, -1.0, -5.0, 2.5, 0.0, 5.0);
            boxesOf(CAR, 0.0F);
            double place = over / 1000.0 + 0.0005;
            space.at(place, 0.02, 0.0).move(boxes, 0.0, -0.3, 0.0, CLIMB, way);
            assertEquals(over > 30 ? -0.02 : -0.3, way.y, EXACT, "over the edge by " + place);
            assertEquals(over > 30, space.stands(boxes));
            assertTrue(space.isFree(boxes, GUARD), "too deep in the edge by " + place);
        }
    }

    @Test
    void aWayThroughAWallIsNotFreeAlthoughBothEndsAre() {
        ground();
        wall(-5.0, 5.0, 5.0, 5.2);
        boxesOf(CAR, 0.0F);
        space.at(0.0, 0.0, 9.0);
        assertTrue(space.isFree(boxes, GUARD));
        assertFalse(MoveGuard.couldArrive(space, boxes, boxes, 0.0, 0.0, 9.0, CLIMB));
        assertEquals(9.0, space.z(), EXACT);

        // The floor of a storey is a wall too.
        space.clear();
        space.addSolid(-9.0, -1.0, -9.0, 9.0, -0.9, 9.0);
        space.at(0.0, -4.0, 0.0);
        assertTrue(space.isFree(boxes, GUARD));
        assertFalse(MoveGuard.couldArrive(space, boxes, boxes, 0.0, -4.0, 0.0, CLIMB));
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
                        && MoveGuard.couldArrive(space, boxes, boxes, 0.9, 0.0, 1.0, CLIMB));
    }

    @Test
    void aStepUpAndAStepDownAreWaysThatAreFree() {
        ground();
        space.addSolid(-5.0, 0.0, 3.5, 5.0, 1.0, 20.0);
        boxesOf(CAR, 0.0F);
        space.at(0.0, 1.0, 1.0);
        assertTrue(MoveGuard.couldArrive(space, boxes, boxes, 0.0, 1.0, 1.0, CLIMB));
        space.at(0.0, 0.0, -1.0);
        assertTrue(MoveGuard.couldArrive(space, boxes, boxes, 0.0, -1.0, -2.0, CLIMB));
    }

    /** The mover takes the lowest climb that helps, so the guard must know that way as well. */
    @Test
    void aLowClimbUnderALowBeamIsAWayThatIsFree() {
        ground();
        space.addSolid(-5.0, 0.0, 3.5, 5.0, 0.25, 3.75);
        space.addSolid(-5.0, 2.5, 3.5, 5.0, 3.5, 3.75);
        drive(CAR, 0.0F, 0.0, 0.0, 7.5);
        assertEquals(7.5, way.z, EXACT);
        assertEquals(0.0, way.y, EXACT);
        assertTrue(way.stepped);
        assertTrue(MoveGuard.couldArrive(space, boxes, boxes, 0.0, 0.0, 7.5, CLIMB));
        // The same with a sill that is higher than the climb.
        space.addSolid(-5.0, 0.0, 3.5, 5.0, 1.25, 3.75);
        assertFalse(MoveGuard.couldArrive(space, boxes, boxes, 0.0, 0.0, 7.5, CLIMB));
    }

    // ---- Two cars ----

    /**
     * Two cars drive on at each other from any side, in turns, 60 times. If they counted each
     * other's hit boxes, which do not turn, they would end a whole box deep in each other.
     */
    @Test
    void twoCarsThatMeetAtAnySlantNeverEndDeeperInEachOtherThanAnEdge() {
        Random random = new Random(7);
        CarSpace.Outline[] kinds = {CAR, CAB};
        CarSpace.Boxes[] car = {new CarSpace.Boxes(), new CarSpace.Boxes()};
        double[][] at = new double[2][2];
        double[] angle = new double[2];
        int met = 0;
        for (int pair = 0; pair < 300; pair++) {
            for (int i = 0; i < 2; i++) {
                float yaw = random.nextFloat() * 360.0F;
                angle[i] = Math.toRadians(yaw);
                car[i].set(kinds[random.nextInt(2)], yaw);
                double aside = random.nextDouble() * 4.0 - 2.0;
                at[i][0] = 9.0 * Math.sin(angle[i]) + aside * Math.cos(angle[i]);
                at[i][1] = -9.0 * Math.cos(angle[i]) + aside * Math.sin(angle[i]);
            }
            if (!meetsNothing(car, at)) {
                continue;
            }
            boolean cut = false;
            for (int turn = 0; turn < 120; turn++) {
                int i = turn % 2;
                atTheOther(car, at, i).dropOverlapping(car[i], GUARD);
                space.move(
                        car[i],
                        -0.7 * Math.sin(angle[i]),
                        0.0,
                        0.7 * Math.cos(angle[i]),
                        CLIMB,
                        way);
                at[i][0] = space.x();
                at[i][1] = space.z();
                cut |= way.cutX || way.cutZ;
                assertTrue(meetsNothing(car, at), "pair " + pair + ", turn " + turn);
            }
            met += cut ? 1 : 0;

            // It touches the other one, and drives away from it.
            atTheOther(car, at, 0)
                    .move(
                            car[0],
                            4.0 * Math.sin(angle[0]),
                            0.0,
                            -4.0 * Math.cos(angle[0]),
                            1.0,
                            way);
            assertFalse(cut && way.cutX && way.cutZ, "pair " + pair + " cannot part");
        }
        assertTrue(met > 100, "only " + met + " pairs met");
    }

    private CarSpace atTheOther(CarSpace.Boxes[] car, double[][] at, int own) {
        int other = 1 - own;
        space.clear();
        space.addCar(car[other], at[other][0], 0.0, at[other][1]);
        return space.at(at[own][0], 0.0, at[own][1]);
    }

    private boolean meetsNothing(CarSpace.Boxes[] car, double[][] at) {
        return atTheOther(car, at, 0).isFree(car[0], GUARD);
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
