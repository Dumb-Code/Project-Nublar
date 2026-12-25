package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.entity.dinosaur.ai.util.StraightWay.Column;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** The way of a box along a line, and how long the columns under it are known. */
class StraightWayTest {
    /** A Triceratops: 1.45 wide, with its middle at 0, 0. */
    private static final double HALF = 0.725;

    private static final AABB BODY = new AABB(-HALF, 0, -HALF, HALF, 2.81, HALF);

    /** A trunk beside a way to the east, behind the first step. */
    @Test
    void aWayNeedsRoomToSpareOnEachSide() {
        Vec3 way = new Vec3(10, 0, 0);
        AABB near = new AABB(4, 0, HALF + 0.1, 5, 3, HALF + 1.1);
        AABB far = near.move(0, 0, 0.1);
        assertFalse(isFree(way, 0.15, near));
        assertTrue(isFree(way, 0.15, far));
        assertTrue(isFree(way, 0, near), "a way in use needs its exact box only");
        assertFalse(isFree(way, 0, near.move(0, 0, -0.11)));
    }

    /** The body touches a wall at its side. */
    @Test
    void aBodyAtAWallCanWalkAwayFromIt() {
        AABB wall = new AABB(-3, 0, HALF, 20, 3, HALF + 1);
        assertTrue(isFree(new Vec3(6, 0, -6), 0.15, wall));
        assertFalse(isFree(new Vec3(6, 0, 0), 0.15, wall), "along the wall");
    }

    /**
     * Posts a quarter of a block wide, on a fine grid beside ways at many angles. A body that is
     * moved by a hundredth of a block at a time shows which of them it hits.
     */
    @Test
    void noPostIsMissedBetweenTwoSteps() {
        int hits = 0;
        for (int angle = 0; angle < 90; angle += 15) {
            double radians = Math.toRadians(angle);
            Vec3 way = new Vec3(5 * Math.cos(radians), 0, 5 * Math.sin(radians));
            for (double x = 1; x < 6; x += 0.2) {
                for (double z = -1; z < 6; z += 0.2) {
                    AABB post = new AABB(x, 0, z, x + 0.25, 1.5, z + 0.25);
                    if (isHit(way, post)) {
                        hits++;
                        assertFalse(isFree(way, 0, post), angle + " degrees, post " + post);
                    }
                }
            }
        }
        assertTrue(hits > 100, "only " + hits + " posts are in a way");
    }

    private static boolean isHit(Vec3 way, AABB post) {
        for (int i = 0; i <= 500; i++) {
            if (BODY.move(way.scale(i / 500.0)).intersects(post)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isFree(Vec3 way, double spare, AABB block) {
        return StraightWay.isFree(BODY, way, spare, 16, box -> !box.intersects(block));
    }

    /**
     * The places of a Triceratops in two ticks, on its slant way past the end of a wall. The box of
     * its first step meets the corner of the wall in the second one, but its body passes with a
     * quarter of a block to spare. It dropped the way there and planned a new path.
     */
    @Test
    void aWayInUseStaysFreeWhereOnlyTheBoxOfAWholeStepMeetsACorner() {
        AABB wall = new AABB(12, 0, 12, 13, 4, 22);
        Vec3 goal = new Vec3(18, 0, 15);
        Vec3 before = new Vec3(13.369, 0, 10.776);
        Vec3 now = new Vec3(13.514, 0, 10.827);
        AABB body = new AABB(-0.725, 0, -0.725, 0.725, 3, 0.725);
        Vec3 way = goal.subtract(now);
        assertTrue(
                StraightWay.isFree(
                        body.move(before),
                        goal.subtract(before),
                        0.15,
                        16,
                        box -> !box.intersects(wall)),
                "the choice of the way");
        assertFalse(StraightWay.isFree(body.move(now), way, 0, 16, box -> !box.intersects(wall)));
        assertTrue(StraightWay.isFreeInUse(body.move(now), way, 16, box -> !box.intersects(wall)));
        AABB nearer = wall.expandTowards(0.4, 0, 0);
        assertFalse(
                StraightWay.isFreeInUse(body.move(now), way, 16, box -> !box.intersects(nearer)),
                "the body itself meets this one");
    }

    /** Else an animal that turns on the spot beside a post drops its way in each look. */
    @Test
    void theNearPartOfAFreeWayIsFree() {
        int posts = 0;
        for (int angle = 0; angle < 90; angle += 10) {
            double radians = Math.toRadians(angle);
            Vec3 way = new Vec3(5 * Math.cos(radians), 0, 5 * Math.sin(radians));
            for (double x = -1; x < 6; x += 0.1) {
                for (double z = -1; z < 6; z += 0.1) {
                    AABB post = new AABB(x, 0, z, x + 0.25, 1.5, z + 0.25);
                    if (!isFree(way, 0, post)) {
                        continue;
                    }
                    posts++;
                    for (double near = 0.5; near < 5; near += 0.25) {
                        assertTrue(
                                StraightWay.isFree(
                                        BODY, way, 0, near, box -> !box.intersects(post)),
                                near + " blocks at " + angle + " degrees, post " + post);
                    }
                }
            }
        }
        assertTrue(posts > 1000, "only " + posts + " posts are beside a way");
    }

    /** The part right before the body reaches at least as far as it is asked to. */
    @Test
    void theNearPartReachesTheBlockThatStopsTheBody() {
        AABB wall = new AABB(HALF + 1.9, 0, -5, HALF + 2.9, 3, 5);
        Vec3 way = new Vec3(10, 0, 0);
        assertFalse(StraightWay.isFree(BODY, way, 0, 2, box -> !box.intersects(wall)));
        assertTrue(StraightWay.isFree(BODY, way, 0, 1, box -> !box.intersects(wall)));
    }

    @Test
    void aBodyBesideItsLaneGoesStraightBackToIt() {
        Vec3 from = new Vec3(10.5, 1, 5.5);
        Vec3 to = new Vec3(12.5, 2, 5.5);
        Vec3 aside = PathFollow.blocksToLane(from, to, new Vec3(11.5, 1, 5.506));
        assertEquals(0, aside.distanceTo(new Vec3(0, 0, -0.006)), 1e-9);
        // A wide body reaches a place more than a block before it.
        Vec3 behind = PathFollow.blocksToLane(from, to, new Vec3(9.5, 1, 5.4));
        assertEquals(0, behind.distanceTo(new Vec3(0, 0, 0.1)), 1e-9);
        assertEquals(0, PathFollow.blocksToLane(from, from, from).length());
    }

    @Test
    void aColumnFarAheadIsReadOnceInTwentyTicks() {
        int[] reads = {0};
        Column[] real = {Column.FREE};
        StraightWay.Columns columns =
                new StraightWay.Columns((x, z) -> {
                    reads[0]++;
                    return real[0];
                });
        for (int tick = 100; tick < 120; tick++) {
            assertEquals(Column.FREE, columns.at(-3, 7, tick));
            real[0] = Column.CLOSED;
        }
        assertEquals(1, reads[0]);
        assertEquals(Column.CLOSED, columns.at(-3, 7, 120), "a wall was set there at tick 101");
        assertEquals(2, reads[0]);
        columns.at(7, -3, 120);
        assertEquals(3, reads[0], "another column");
        columns.clear();
        columns.at(-3, 7, 121);
        assertEquals(4, reads[0], "after the body went up a step");
    }
}
