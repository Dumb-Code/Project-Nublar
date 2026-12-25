package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

class CutCornerTest {
    /** An adult Gallimimus. It stands in the middle of a block and comes to a place at 0.4. */
    private static final float WIDTH = 0.8F;

    private static final double REACH = 0.4;

    /** A detour round a corner 3 blocks beside the straight way from block 0 to block 6. */
    private static final BlockPos CORNER = new BlockPos(3, 64, -3);

    private final CutCorner cut = new CutCorner();

    @Test
    void aCornerCountsFromTheTickInWhichTheBodyIsLevelWithIt() {
        Path path = detour();
        this.walkStraight(path, 0, 2, 3.4, 100);
        assertNull(this.cut.place(100));

        this.walkStraight(path, 0, 2, 3.5, 120);
        assertEquals(CORNER, this.cut.place(120));
        assertEquals(0, this.cut.age(120));
        assertEquals(200, this.cut.age(320));
        assertEquals(CORNER, this.cut.place(320));
        assertEquals(-1, this.cut.age(321));
        assertNull(this.cut.place(321));
    }

    @Test
    void aWayThatEndsBeforeItsCornerCutsNone() {
        Path path = detour();
        this.walkStraight(path, 0, 2, 2, 100);
        path.setNextNodeIndex(1);
        this.cut.walkOn(path, at(9), WIDTH, null, REACH, 101);
        assertNull(this.cut.place(101));

        // Another path from there on, whose straight way passes no corner.
        Path straight = path(new BlockPos(9, 64, 0), new BlockPos(10, 64, 0), at(6, 0));
        this.walkStraight(straight, 0, 2, 9.9, 102);
        assertNull(this.cut.place(102));
    }

    @Test
    void aCornerStaysWhenALaterWayIsGivenUp() {
        Path path = detour();
        this.walkStraight(path, 0, 2, 4, 100);
        path.setNextNodeIndex(1);
        this.cut.walkOn(path, at(4), WIDTH, null, REACH, 150);
        assertEquals(CORNER, this.cut.place(150));
        assertEquals(50, this.cut.age(150));
    }

    @Test
    void thePlacesOfAStraightLineAndABendWithinReachAreNoCorners() {
        this.walkStraight(path(at(0, 0), at(1, 0), at(2, 0), at(6, 0)), 0, 3, 5, 100);
        assertNull(this.cut.place(100));

        // The bend lies 0.95 beside the slant way for a body in the middle of its block, and the
        // straight way begins 0.6 nearer to it.
        Path slant = path(at(0, 0), at(1, 0), at(2, 1));
        this.cut.walkOn(slant, at(0.5), WIDTH, null, REACH, 100);
        slant.setNextNodeIndex(2);
        this.cut.walkOn(slant, new Vec3(2, 64, 1), WIDTH, new Vec3(1, 64, 0.2), REACH, 101);
        assertNull(this.cut.place(101));
    }

    @Test
    void ofTwoCornersTheOneThatThePassedLastIsShown() {
        BlockPos second = at(8, 3);
        Path path = path(at(0, 0), CORNER, second, at(12, 0));
        this.walkStraight(path, 0, 3, 4, 100);
        assertEquals(CORNER, this.cut.place(100));
        this.walkStraight(path, 0, 3, 9, 130);
        assertEquals(second, this.cut.place(130));
    }

    @Test
    void aPlaceThatTheBodyGoesPastIsCutAndTheLandingOfAJumpNever() {
        Path path = detour();
        path.setNextNodeIndex(1);
        this.cut.goOn(path, true, 100);
        assertNull(this.cut.place(100));

        path.replaceNode(1, new JumpEdge.Landing(path.getNode(1)));
        this.cut.goOn(path, false, 101);
        assertNull(this.cut.place(101));

        path.replaceNode(1, new Node(CORNER.getX(), CORNER.getY(), CORNER.getZ()));
        this.cut.goOn(path, false, 102);
        assertEquals(CORNER, this.cut.place(102));
    }

    /**
     * Walks along a straight way that leads from the middle of block 0 to a later place.
     *
     * @param before the next place before the way was chosen
     * @param next the end of the way
     * @param x where the body stands now
     */
    private void walkStraight(Path path, int before, int next, double x, long now) {
        if (path.getNextNodeIndex() != next) {
            path.setNextNodeIndex(before);
            this.cut.walkOn(path, at(0.5), WIDTH, null, REACH, now);
            path.setNextNodeIndex(next);
        }
        this.cut.walkOn(path, at(x), WIDTH, at(0.5), REACH, now);
    }

    private static Path detour() {
        return path(at(0, 0), CORNER, at(6, 0));
    }

    private static Path path(BlockPos... places) {
        List<Node> nodes = new ArrayList<>();
        for (BlockPos place : places) {
            nodes.add(new Node(place.getX(), place.getY(), place.getZ()));
        }
        return new Path(nodes, places[places.length - 1], true);
    }

    private static BlockPos at(int x, int z) {
        return new BlockPos(x, 64, z);
    }

    private static Vec3 at(double x) {
        return new Vec3(x, 64, 0.5);
    }
}
