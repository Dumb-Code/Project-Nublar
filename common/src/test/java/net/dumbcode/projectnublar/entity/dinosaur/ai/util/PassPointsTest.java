package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep.Pose;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Tests the lines at the edge of deep water and in gaps. The path leads east along z 0.5. */
class PassPointsTest {
    private static final double TOLERANCE = 1.0E-6;
    private static final double EAST = -Math.PI / 2;
    private static final double RADIUS = 2;

    /** A body 1 block wide has its line-up so far before the middle of the last place. */
    private static final double TRUNK = 0.7;

    private static final double BEFORE = TRUNK + CurveLook.ROOM - 0.5;

    /** The first and the last place in deep water. */
    private static final int FIRST_DEEP = 10;

    private static final int LAST_DEEP = 15;

    /** So many places are in the path. */
    private static final int PLACES = 25;

    private final PassPoints points = new PassPoints();
    private final Path path = path();

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void thePathGoesIntoDeepWaterAndOutOfItOnItsLine() {
        this.takeUpFrom(0.5, 0.5);

        assertEquals(EAST, this.points.lineYaw(this.path, FIRST_DEEP - 1), TOLERANCE);
        assertEquals(EAST, this.points.lineYaw(this.path, LAST_DEEP), TOLERANCE);
        Vec3 lineUp = this.points.placeOf(this.path, FIRST_DEEP - 1);
        assertEquals(FIRST_DEEP - 0.5 - BEFORE, lineUp.x, TOLERANCE);
        assertEquals(0.5, lineUp.z, TOLERANCE);
        assertTrue(Double.isNaN(this.points.lineYaw(this.path, FIRST_DEEP)));
    }

    @Test
    void anAnimalRightBeforeTheEdgeGoesOverItOnItsHeading() {
        this.takeUpFrom(FIRST_DEEP - 2.5, 1.2);
        assertTrue(Double.isNaN(this.points.lineYaw(this.path, FIRST_DEEP - 1)));

        // Farther beside it, it would miss the place.
        this.takeUpFrom(FIRST_DEEP - 2.5, 2);
        assertEquals(EAST, this.points.lineYaw(this.path, FIRST_DEEP - 1), TOLERANCE);
    }

    /** It cannot go straight on into the water: that lies behind it. */
    @Test
    void anAnimalRightBeforeTheEdgeThatFacesAwayHasToLineUp() {
        double x = FIRST_DEEP - 2.5;
        Pose away = new Pose(x, 0.5, -EAST, 0, 0);
        Vec3 feet = new Vec3(x, 0, 0.5);
        PassPoints.Walker body = new PassPoints.Walker(feet, away, 1, TRUNK);
        this.points.findEdges(this.path, body, RADIUS);
        this.points.read(EmptyBlockGetter.INSTANCE, this.path, PLACES, body, DoorAim.Gates.NONE);
        assertEquals(EAST, this.points.lineYaw(this.path, FIRST_DEEP - 1), TOLERANCE);
    }

    @Test
    void aStepThatTurnsTheBodyOffItsLineIsRefusedUntilTheTrunkIsOut() {
        this.takeUpFrom(0.5, 0.5);
        Pose onLine = new Pose(FIRST_DEEP, 0.5, EAST, 0.1, 0);
        Pose turned = new Pose(FIRST_DEEP + 0.1, 0.5, EAST + Math.toRadians(4), 0.1, 0);
        assertTrue(this.points.isLineLeftBy(onLine, turned));
        assertFalse(this.points.isLineLeftBy(turned, onLine), "back to the line");

        double out = FIRST_DEEP - 0.5 + 2 * TRUNK;
        Pose behind = new Pose(out + 0.1, 0.5, turned.yaw(), 0.1, 0);
        assertFalse(this.points.isLineLeftBy(new Pose(out, 0.5, EAST, 0.1, 0), behind));
    }

    /** The bend grows at first with hardly any yaw, and past the edge it is too late to stop. */
    @Test
    void behindTheLineUpNoTurnBeginsButOneMayEnd() {
        this.takeUpFrom(0.5, 0.5);
        double x = FIRST_DEEP - 0.5 - BEFORE + 0.1;
        double small = EAST + Math.toRadians(1);
        Pose straight = new Pose(x, 0.5, EAST, 0.1, 0);
        Pose bent = new Pose(x + 0.1, 0.5, small, 0.1, 0.1);
        assertTrue(this.points.isLineLeftBy(straight, bent), "a turn begins");

        Pose moreBent = new Pose(x, 0.5, EAST, 0.1, 0.2);
        assertFalse(this.points.isLineLeftBy(moreBent, bent), "a turn ends");
        Pose before = new Pose(x - 1, 0.5, EAST, 0.1, 0);
        Pose stillBefore = new Pose(x - 0.9, 0.5, small, 0.1, 0.1);
        assertFalse(this.points.isLineLeftBy(before, stillBefore), "before the line-up");
    }

    /** The trunk is on the line of the door there, and a second line would pull it off that. */
    @Test
    void anEdgeRightBehindADoorHasNoLineOfItsOwn() {
        this.path.replaceNode(
                FIRST_DEEP - 3, new DoorAim.DoorNode(this.path.getNode(FIRST_DEEP - 3)));
        this.takeUpFrom(0.5, 0.5);
        assertTrue(Double.isNaN(this.points.lineYaw(this.path, FIRST_DEEP - 1)));
        assertEquals(EAST, this.points.lineYaw(this.path, LAST_DEEP), TOLERANCE, "far from it");
    }

    /** It climbs out where it is, if it is before the ledge. */
    @Test
    void aSwimmerWithNoRoomGivesUpTheLineOfItsWayOut() {
        this.takeUpFrom(LAST_DEEP - 5, 0.5);
        this.path.setNextNodeIndex(LAST_DEEP);
        this.readAt(LAST_DEEP - 0.5, 2);
        assertFalse(this.points.releaseWayOut(LAST_DEEP), "it is not before the ledge");

        this.readAt(LAST_DEEP - 0.5, 1.4);
        assertTrue(this.points.releaseWayOut(LAST_DEEP));
        assertTrue(Double.isNaN(this.points.lineYaw(this.path, LAST_DEEP)));
        assertFalse(this.points.releaseWayOut(LAST_DEEP), "there is no other");
    }

    @Test
    void aSwimmerGoesBackwardOnceForTheLineOfItsWayOut() {
        this.takeUpFrom(0.5, 0.5);
        this.points.noteWay(true);
        this.points.noteWay(true);
        this.points.noteWay(false);
        assertEquals(EAST, this.points.lineYaw(this.path, LAST_DEEP), TOLERANCE);

        this.points.noteWay(true);
        assertTrue(Double.isNaN(this.points.lineYaw(this.path, LAST_DEEP)));
        assertEquals(EAST, this.points.lineYaw(this.path, FIRST_DEEP - 1), TOLERANCE);
    }

    /** The wall stands at x 5, and the gap is one block wide. */
    @Test
    void aGapIsGivenUpWhenNoWayLinesUpWithIt() {
        this.takeUpFrom(0.5, 4.5);
        assertTrue(this.findGapsFrom(0.5, 4.5), "a line comes into sight");
        assertFalse(this.findGapsFrom(0.5, 4.5), "it was there before");
        this.readAt(0.5, 4.5);
        double east = Math.toRadians(Direction.EAST.toYRot());
        assertEquals(east, this.points.lineYaw(this.path, 5), TOLERANCE);
        assertEquals(5 - TRUNK - CurveLook.ROOM, this.points.placeOf(this.path, 5).x, TOLERANCE);

        assertTrue(this.points.releaseGap(8));
        assertTrue(Double.isNaN(this.points.lineYaw(this.path, 5)));
        assertFalse(this.points.releaseGap(8), "there is no other");
    }

    @Test
    void aGapThatWasGivenUpComesBackOnceWhenTheBodyHasMovedByItsRadius() {
        this.takeUpFrom(0.5, 4.5);
        this.findGapsFrom(0.5, 4.5);
        assertTrue(this.points.releaseGap(8));
        assertFalse(this.takeUpGapAgainFrom(0.5, 6.4));
        assertTrue(this.takeUpGapAgainFrom(0.5, 6.6));
        assertFalse(Double.isNaN(this.points.lineYaw(this.path, 5)));

        assertTrue(this.points.releaseGap(8));
        assertFalse(this.takeUpGapAgainFrom(0.5, 12), "a second time");
        assertTrue(Double.isNaN(this.points.lineYaw(this.path, 5)));
    }

    /** The line can lie beside the way in use, and the body would have to come back to it. */
    @Test
    void aGapThatWasGivenUpStaysSoWhileAWayLeadsThroughIt() {
        this.takeUpFrom(0.5, 4.5);
        this.findGapsFrom(0.5, 4.5);
        assertTrue(this.points.releaseGap(8));
        assertFalse(this.takeUpGapAgainFrom(0.5, 6.6, 5));
        assertTrue(Double.isNaN(this.points.lineYaw(this.path, 5)));
        assertTrue(this.takeUpGapAgainFrom(0.5, 6.6, 4), "the way ends before the gap");
    }

    /** A swing of its bend would turn it off the line, and there it may not turn back. */
    @Test
    void aBodyIsOnItsLineFromTheLineUpUntilItsTrunkIsOut() {
        this.takeUpFrom(0.5, 0.5);
        double lineUp = FIRST_DEEP - 0.5 - BEFORE;
        assertFalse(this.points.isOnLine(new Pose(lineUp - 1, 0.5, EAST, 0, 0)));
        assertTrue(this.points.isOnLine(new Pose(lineUp, 0.5, EAST, 0, 0)));
        assertTrue(this.points.isOnLine(new Pose(FIRST_DEEP, 0.5, EAST, 0, 0)));
        assertFalse(this.points.isOnLine(new Pose(FIRST_DEEP, 0.9, EAST, 0, 0)), "beside it");
        double out = FIRST_DEEP - 0.5 + 2 * TRUNK;
        assertFalse(this.points.isOnLine(new Pose(out + 0.1, 0.5, EAST, 0, 0)));
    }

    private boolean findGapsFrom(double x, double z) {
        return this.points.findGaps(
                (wallX, feet, wallZ) -> wallX == 5 && wallZ != 0, this.path, 8, body(x, z), RADIUS);
    }

    private boolean takeUpGapAgainFrom(double x, double z) {
        return this.takeUpGapAgainFrom(x, z, -1);
    }

    private boolean takeUpGapAgainFrom(double x, double z, int planned) {
        return this.points.takeUpGapAgain(this.path, body(x, z), RADIUS, planned);
    }

    private void takeUpFrom(double x, double z) {
        this.points.findEdges(this.path, body(x, z), RADIUS);
        this.readAt(x, z);
    }

    private void readAt(double x, double z) {
        this.points.read(
                EmptyBlockGetter.INSTANCE, this.path, PLACES, body(x, z), DoorAim.Gates.NONE);
    }

    private static PassPoints.Walker body(double x, double z) {
        return new PassPoints.Walker(new Vec3(x, 0, z), new Pose(x, z, EAST, 0, 0), 1, TRUNK);
    }

    private static Path path() {
        List<Node> nodes = new ArrayList<>();
        for (int x = 0; x < PLACES; x++) {
            Node node = new Node(x, 0, 0);
            boolean isDeep = x >= FIRST_DEEP && x <= LAST_DEEP;
            node.type = isDeep ? PathType.WATER : PathType.WALKABLE;
            nodes.add(node);
        }
        return new Path(nodes, new BlockPos(PLACES, 0, 0), true);
    }
}
