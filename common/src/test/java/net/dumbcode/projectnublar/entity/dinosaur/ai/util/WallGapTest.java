package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep.Pose;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** Tests which gaps in walls an animal enters lined up. The wall stands at x 10. */
class WallGapTest {
    private static final int WALL_X = 10;

    /** The place of the path at which the front row of a body 2 blocks wide is in the wall. */
    private static final int IN_GAP = 9;

    /** The body of an adult Tyrannosaurus. */
    private static final PassPoints.Walker BODY =
            new PassPoints.Walker(Vec3.ZERO, new Pose(0, 0, 0, 0, 0), 1.56F, 2);

    @Test
    void aGapInALongWallHasItsLineInTheMiddle() {
        WallGap.Walls walls = (x, feet, z) -> x == WALL_X && (z < 0 || z > 2);

        WallGap gap = WallGap.at(walls, pathEast(), IN_GAP, BODY);

        assertEquals(new WallGap(Direction.EAST, WALL_X, 1, 1.5), gap);
    }

    /** On the way back the body comes to the other side of the wall. */
    @Test
    void theLineLeadsInTheDirectionOfThePath() {
        WallGap.Walls walls = (x, feet, z) -> x == WALL_X && (z < 0 || z > 2);
        List<Node> nodes = new ArrayList<>();
        for (int x = 15; x >= 5; x--) {
            nodes.add(new Node(x, 0, 0));
        }

        WallGap gap = WallGap.at(walls, new Path(nodes, BlockPos.ZERO, true), 5, BODY);

        assertEquals(new WallGap(Direction.WEST, WALL_X + 1, 1, 1.5), gap);
    }

    @Test
    void onlyTheFirstPlaceInTheWallIsThePassPoint() {
        WallGap.Walls walls = (x, feet, z) -> x == WALL_X && (z < 0 || z > 2);

        assertNull(WallGap.at(walls, pathEast(), IN_GAP - 1, BODY));
        assertNull(WallGap.at(walls, pathEast(), IN_GAP + 1, BODY));
    }

    /** With 2 blocks to its middle and 0.2 to spare, the trunk turns in a gap of 5 blocks. */
    @Test
    void aGapInWhichTheTrunkCanTurnNeedsNoLine() {
        WallGap.Walls walls = (x, feet, z) -> x == WALL_X && (z < -1 || z > 3);

        assertNull(WallGap.at(walls, pathEast(), IN_GAP, BODY));
    }

    @Test
    void theWayBetweenTwoTreesNeedsNoLine() {
        WallGap.Walls walls = (x, feet, z) -> x == WALL_X && (z == -1 || z == 3);

        assertNull(WallGap.at(walls, pathEast(), IN_GAP, BODY));
    }

    /** So has a thick tree 2 blocks, and a pillar 3. */
    @Test
    void aPieceOfWallOf4BlocksOnEachSideMakesAGap() {
        WallGap.Walls pillars =
                (x, feet, z) -> x == WALL_X && (z >= -3 && z < 0 || z > 2 && z <= 6);
        WallGap.Walls walls = (x, feet, z) -> x == WALL_X && (z >= -4 && z < 0 || z > 2 && z <= 6);

        assertNull(WallGap.at(pillars, pathEast(), IN_GAP, BODY));
        assertEquals(
                new WallGap(Direction.EAST, WALL_X, 1, 1.5),
                WallGap.at(walls, pathEast(), IN_GAP, BODY));
    }

    @Test
    void aWallDeeperThanTheTrunkIsLongMakesALane() {
        WallGap.Walls deep = (x, feet, z) -> x >= WALL_X && x < WALL_X + 4 && (z < 0 || z > 2);
        WallGap.Walls lane = (x, feet, z) -> x >= WALL_X && x < WALL_X + 5 && (z < 0 || z > 2);

        assertEquals(4, WallGap.at(deep, pathEast(), IN_GAP, BODY).depth());
        assertNull(WallGap.at(lane, pathEast(), IN_GAP, BODY));
    }

    /** {@link DoorAim} knows the line through a door. */
    @Test
    void aDoorIsNoPlainGap() {
        WallGap.Walls walls = (x, feet, z) -> x == WALL_X && (z < 0 || z > 2);
        Path path = pathEast();
        path.replaceNode(IN_GAP, new DoorAim.DoorNode(path.getNode(IN_GAP)));

        assertNull(WallGap.at(walls, path, IN_GAP, BODY));
    }

    private static Path pathEast() {
        List<Node> nodes = new ArrayList<>();
        for (int x = 0; x <= 20; x++) {
            nodes.add(new Node(x, 0, 0));
        }
        return new Path(nodes, BlockPos.ZERO, true);
    }
}
