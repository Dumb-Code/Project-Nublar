package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.entity.dinosaur.BlockFilter;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.StepRuleTest.BlockMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The line of a body through an open door or an open gate, on small worlds of blocks. */
class DoorAimTest {
    private static final double TOLERANCE = 1.0E-6;

    /** Away from 0 on both sides, so that a lost offset or sign shows. */
    private static final BlockPos DOOR = new BlockPos(-7, 64, 20);

    /** Narrower than the free part of one door, which is 13/16 of a block. */
    private static final float NARROW = 0.6F;

    /** How far the trunk of the body reaches from its middle, in blocks. */
    private static final double TRUNK = 1.5;

    /**
     * Where a narrow body lines up: half of the door lies before its middle, and the look tests its
     * ways with 0.2 blocks to spare.
     */
    private static final double LINE_UP = -0.5 - TRUNK - CurveLook.ROOM;

    /** Wider than one door, narrower than the free part of two. */
    private static final float WIDE = 1.2F;

    private static final DoorAim.Gates DOORS = DoorAim.Gates.NONE;

    /** A body that stands and faces along the path. */
    private static final CurveStep.Pose EASTWARD =
            new CurveStep.Pose(0, 0, Math.toRadians(Direction.EAST.toYRot()), 0, 0);

    /** The place in the door on {@link #pathThrough}. */
    private static final int IN_DOOR = 5;

    /** The last place of that path. */
    private static final int IN_SIGHT = 10;

    /** The fence gates, from 3 blocks before. */
    private static final DoorAim.Gates FENCE_GATES = fenceGates(3);

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    /** The panel of an open door lies on the side of its hinge: 3/16 of the block. */
    @Test
    void thePassageForFourFacingsAndBothHingeSides() {
        // Seen along the way that the door faces, the left hinge is on the left.
        checkPassage(Direction.NORTH, DoorHingeSide.LEFT, -6.40625, 20.5);
        checkPassage(Direction.NORTH, DoorHingeSide.RIGHT, -6.59375, 20.5);
        checkPassage(Direction.SOUTH, DoorHingeSide.LEFT, -6.59375, 20.5);
        checkPassage(Direction.SOUTH, DoorHingeSide.RIGHT, -6.40625, 20.5);
        checkPassage(Direction.EAST, DoorHingeSide.LEFT, -6.5, 20.59375);
        checkPassage(Direction.EAST, DoorHingeSide.RIGHT, -6.5, 20.40625);
        checkPassage(Direction.WEST, DoorHingeSide.LEFT, -6.5, 20.40625);
        checkPassage(Direction.WEST, DoorHingeSide.RIGHT, -6.5, 20.59375);
    }

    private static void checkPassage(
            Direction facing, DoorHingeSide hinge, double expectedX, double expectedZ) {
        BlockMap blocks = new BlockMap();
        blocks.set(DOOR, door(facing, hinge, true));
        // A body goes through the same place in both directions.
        for (Direction way : new Direction[] {facing, facing.getOpposite()}) {
            String what = facing + ", hinge " + hinge + ", way " + way;
            DoorAim aim = DoorAim.of(blocks, DOOR, way.getUnitVec3i().multiply(2), NARROW, DOORS);
            assertNotNull(aim, what);
            assertEquals(way, aim.way(), what);
            Vec3 passage = aim.at(0, 64);
            assertEquals(expectedX, passage.x, TOLERANCE, what + ", x");
            assertEquals(expectedZ, passage.z, TOLERANCE, what + ", z");
            // One block on, in the direction of the way.
            Vec3 past = aim.at(1, 64);
            assertEquals(1, aim.along(past), TOLERANCE, what + ", past the door");
            assertEquals(aim.line(), past.get(way.getClockWise().getAxis()), TOLERANCE, what);
            assertEquals(
                    way.getStepX() + way.getStepZ(),
                    past.x - passage.x + past.z - passage.z,
                    TOLERANCE,
                    what + ", the step");
        }
    }

    /** Hinged on their outer sides, so the two panels lie at the two ends of the opening. */
    @Test
    void twoOpenDoorsSideBySideGiveTheCentreOfThePair() {
        BlockMap blocks = new BlockMap();
        // Facing north, the left side is west: the lower x.
        blocks.set(DOOR, door(Direction.NORTH, DoorHingeSide.LEFT, true));
        blocks.set(DOOR.east(), door(Direction.NORTH, DoorHingeSide.RIGHT, true));
        Vec3i north = new Vec3i(0, 0, -2);

        // The footprint of 2 x 2 blocks holds the doors in its front row or in its back row.
        for (BlockPos node : new BlockPos[] {DOOR, DOOR.north()}) {
            DoorAim aim = DoorAim.of(blocks, node, north, WIDE, DOORS);
            assertNotNull(aim);
            assertEquals(-6, aim.line(), TOLERANCE);
            assertEquals(node.getZ() + 1, aim.doorCentre(), TOLERANCE);
        }
        // A narrow body has its path node in one of the two doors.
        for (BlockPos node : new BlockPos[] {DOOR, DOOR.east()}) {
            DoorAim aim = DoorAim.of(blocks, node, north, NARROW, DOORS);
            assertNotNull(aim);
            assertEquals(-6, aim.line(), TOLERANCE);
        }
    }

    @Test
    void aBodyWiderThanTheOpeningGetsNoAim() {
        BlockMap blocks = new BlockMap();
        blocks.set(DOOR, door(Direction.NORTH, DoorHingeSide.LEFT, true));
        Vec3i north = new Vec3i(0, 0, -2);
        assertNotNull(DoorAim.of(blocks, DOOR, north, 0.81F, DOORS));
        assertNull(DoorAim.of(blocks, DOOR, north, 0.82F, DOORS));

        // Two doors with both panels in the middle leave 13/16 on each side of them.
        blocks.set(DOOR, door(Direction.NORTH, DoorHingeSide.RIGHT, true));
        blocks.set(DOOR.east(), door(Direction.NORTH, DoorHingeSide.LEFT, true));
        assertNull(DoorAim.of(blocks, DOOR, north, WIDE, DOORS));
    }

    @Test
    void aClosedDoorOrAWayAcrossTheDoorGivesNoAim() {
        BlockMap blocks = new BlockMap();
        blocks.set(DOOR, door(Direction.NORTH, DoorHingeSide.LEFT, false));
        assertNull(DoorAim.of(blocks, DOOR, new Vec3i(0, 0, -2), NARROW, DOORS));

        blocks.set(DOOR, door(Direction.NORTH, DoorHingeSide.LEFT, true));
        assertNull(DoorAim.of(blocks, DOOR, new Vec3i(2, 0, 0), NARROW, DOORS));

        // One of two doors is closed: the wide body does not fit, the narrow one uses the open
        // door.
        blocks.set(DOOR.east(), door(Direction.NORTH, DoorHingeSide.RIGHT, false));
        assertNull(DoorAim.of(blocks, DOOR, new Vec3i(0, 0, -2), WIDE, DOORS));
        DoorAim narrow = DoorAim.of(blocks, DOOR, new Vec3i(0, 0, -2), NARROW, DOORS);
        assertNotNull(narrow);
        assertEquals(-6.40625, narrow.line(), TOLERANCE);
    }

    /** 100 followers, each at each place of a straight path of 10 blocks. */
    @Test
    void aPathWithNoDoorReadsNoDoorBlock() {
        BlockMap blocks = new BlockMap();
        blocks.set(DOOR, door(Direction.EAST, DoorHingeSide.LEFT, true));
        for (int follower = 0; follower < 100; follower++) {
            Path path = pathThroughTheDoor(false);
            for (double x = -5; x < 5; x += 0.25) {
                read(blocks, path, atDoor(x, 0.5), DOORS);
            }
        }
        assertEquals(0, blocks.reads());

        // The same way with the mark of the search reads the door.
        read(blocks, pathThroughTheDoor(true), atDoor(-1, 0.5), DOORS);
        assertTrue(blocks.reads() > 0);
    }

    /** The door faces east with its panel on the north side: the line lies at 0.59375 in z. */
    @Test
    void theBodyLinesUpSoFarBeforeTheDoorThatItsTrunkComesInStraight() {
        BlockMap blocks = new BlockMap();
        blocks.set(DOOR, door(Direction.EAST, DoorHingeSide.LEFT, true));
        Path path = pathThroughTheDoor(true);
        DoorAim.Passages passages = read(blocks, path, atDoor(-5, 0.5), DOORS);

        assertPlace(atDoor(LINE_UP, 0.59375), passages.placeOf(path, IN_DOOR));
        assertEquals(
                Math.toRadians(Direction.EAST.toYRot()),
                passages.lineYaw(path, IN_DOOR),
                TOLERANCE);
        for (int index = 0; index < path.getNodeCount(); index++) {
            if (index != IN_DOOR) {
                assertTrue(Double.isNaN(passages.lineYaw(path, index)), "a line at " + index);
            }
        }

        // The longest species does not line up from farther away than 3 blocks.
        DoorAim.Passages longBody = new DoorAim.Passages();
        PassPoints.Walker body = new PassPoints.Walker(atDoor(-5, 0.5), EASTWARD, NARROW, 4);
        longBody.read(blocks, path, IN_SIGHT, body, DOORS);
        assertPlace(atDoor(-3, 0.59375), longBody.placeOf(path, IN_DOOR));
    }

    /** The places before the door are those of the path. */
    @Test
    void pastTheDoorTheBodyStaysOnTheLineUntilItsTrunkIsOut() {
        BlockMap blocks = new BlockMap();
        blocks.set(DOOR, door(Direction.EAST, DoorHingeSide.LEFT, true));
        Path path = pathThroughTheDoor(true);
        DoorAim.Passages passages = read(blocks, path, atDoor(-5, 0.5), DOORS);

        assertNull(passages.placeOf(path, IN_DOOR - 1));
        assertPlace(atDoor(1, 0.59375), passages.placeOf(path, IN_DOOR + 1));
        assertPlace(atDoor(2, 0.59375), passages.placeOf(path, IN_DOOR + 2));
        assertNull(passages.placeOf(path, IN_DOOR + 3));

        // The same with the door behind it.
        path.setNextNodeIndex(IN_DOOR + 1);
        passages = read(blocks, path, atDoor(0.4, 0.5), DOORS);
        assertPlace(atDoor(1, 0.59375), passages.placeOf(path, IN_DOOR + 1));
        assertNull(passages.placeOf(pathThroughTheDoor(true), IN_DOOR + 1), "another path");
    }

    @Test
    void aBodyThatIsNearerThanItsLineUpGoesStraightInOnlyOnItsLine() {
        BlockMap blocks = new BlockMap();
        blocks.set(DOOR, door(Direction.EAST, DoorHingeSide.LEFT, true));
        Path path = pathThroughTheDoor(true);

        DoorAim.Passages passages = read(blocks, path, atDoor(-1.4, 0.5), DOORS);
        assertPlace(atDoor(0, 0.59375), passages.placeOf(path, IN_DOOR));
        assertTrue(Double.isNaN(passages.lineYaw(path, IN_DOOR)));

        // Beside the line, or with a turn off it, it still has to line up.
        passages = read(blocks, path, atDoor(-1.4, 0.9), DOORS);
        assertPlace(atDoor(LINE_UP, 0.59375), passages.placeOf(path, IN_DOOR));
        passages = new DoorAim.Passages();
        Vec3 feet = atDoor(-1.4, 0.5);
        double turned = EASTWARD.yaw() + Math.toRadians(4);
        CurveStep.Pose slant = new CurveStep.Pose(feet.x, feet.z, turned, 0, 0);
        PassPoints.Walker body = new PassPoints.Walker(feet, slant, NARROW, TRUNK);
        passages.read(blocks, path, IN_SIGHT, body, DOORS);
        assertPlace(atDoor(LINE_UP, 0.59375), passages.placeOf(path, IN_DOOR));
    }

    /** It has the doors in the front row of its footprint first, and then in the back row. */
    @Test
    void aWideBodyLinesUpOnceForBothRowsOfItsFootprint() {
        BlockMap blocks = new BlockMap();
        blocks.set(DOOR, door(Direction.EAST, DoorHingeSide.LEFT, true));
        blocks.set(DOOR.south(), door(Direction.EAST, DoorHingeSide.RIGHT, true));
        Path path = pathThroughTheDoor(true);
        path.replaceNode(IN_DOOR - 1, new DoorAim.DoorNode(path.getNode(IN_DOOR - 1)));
        DoorAim.Passages passages = new DoorAim.Passages();
        passages.read(blocks, path, IN_SIGHT, body(atDoor(-5, 1), WIDE), DOORS);

        // Its middle at the first place is the edge of the block with the doors.
        assertPlace(atDoor(LINE_UP, 1), passages.placeOf(path, IN_DOOR - 1));
        assertTrue(Double.isNaN(passages.lineYaw(path, IN_DOOR)));
        assertPlace(atDoor(0.5, 1), passages.placeOf(path, IN_DOOR));
        assertPlace(atDoor(1.5, 1), passages.placeOf(path, IN_DOOR + 1));
        assertNull(passages.placeOf(path, IN_DOOR + 2));
    }

    @Test
    void aDoorThatClosesIsNoPassPointAtTheNextCall() {
        BlockMap blocks = new BlockMap();
        blocks.set(DOOR, door(Direction.EAST, DoorHingeSide.LEFT, true));
        Path path = pathThroughTheDoor(true);
        DoorAim.Passages passages = read(blocks, path, atDoor(-5, 0.5), DOORS);
        assertNotNull(passages.placeOf(path, IN_DOOR));

        blocks.set(DOOR, door(Direction.EAST, DoorHingeSide.LEFT, false));
        passages.read(blocks, path, IN_SIGHT, body(atDoor(-5, 0.5), NARROW), DOORS);
        assertNull(passages.placeOf(path, IN_DOOR));
        assertTrue(Double.isNaN(passages.lineYaw(path, IN_DOOR)));
    }

    private static DoorAim.Passages read(
            BlockMap blocks, Path path, Vec3 feet, DoorAim.Gates gates) {
        DoorAim.Passages passages = new DoorAim.Passages();
        passages.read(blocks, path, IN_SIGHT, body(feet, NARROW), gates);
        return passages;
    }

    private static PassPoints.Walker body(Vec3 feet, float width) {
        CurveStep.Pose pose = new CurveStep.Pose(feet.x, feet.z, EASTWARD.yaw(), 0, 0);
        return new PassPoints.Walker(feet, pose, width, TRUNK);
    }

    private static void assertPlace(Vec3 expected, Vec3 place) {
        assertNotNull(place);
        assertEquals(expected.x, place.x, TOLERANCE, "x");
        assertEquals(expected.z, place.z, TOLERANCE, "z");
    }

    // Gates.

    /** An open gate has no collision shape: its whole block is free, whichever way it faces. */
    @Test
    void anOpenGateOfEachFacingGivesItsPassage() {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            BlockMap blocks = new BlockMap();
            blocks.set(DOOR, gate(facing, true));
            for (Direction way : new Direction[] {facing, facing.getOpposite()}) {
                String what = facing + ", way " + way;
                DoorAim aim = DoorAim.of(blocks, DOOR, way.getUnitVec3i(), NARROW, FENCE_GATES);
                assertNotNull(aim, what);
                assertEquals(way, aim.way(), what);
                Vec3 passage = aim.at(0, 64);
                assertEquals(-6.5, passage.x, TOLERANCE, what + ", x");
                assertEquals(20.5, passage.z, TOLERANCE, what + ", z");
            }
            assertNull(
                    DoorAim.of(
                            blocks,
                            DOOR,
                            facing.getClockWise().getUnitVec3i(),
                            NARROW,
                            FENCE_GATES),
                    "a way along the fence, " + facing);
            assertNull(
                    DoorAim.of(blocks, DOOR, facing.getUnitVec3i(), NARROW, DOORS),
                    "a block without the tag, " + facing);

            blocks.set(DOOR, gate(facing, false));
            assertNull(
                    DoorAim.of(blocks, DOOR, facing.getUnitVec3i(), NARROW, FENCE_GATES),
                    "a closed gate, " + facing);
        }
    }

    /** The places of a swimmer lie in the water, one block under the gate. */
    @Test
    void aSwimmerFindsTheGateOverTheWater() {
        BlockMap blocks = new BlockMap();
        blocks.set(DOOR.above(), gate(Direction.EAST, true));
        Path path = pathThrough(DoorAim.GateNode::new);
        assertNull(read(blocks, path, atDoor(-5, 0.5), FENCE_GATES).placeOf(path, IN_DOOR));
        path.getNode(IN_DOOR).type = PathType.WATER;
        assertPlace(
                atDoor(LINE_UP, 0.5),
                read(blocks, path, atDoor(-5, 0.5), FENCE_GATES).placeOf(path, IN_DOOR));
    }

    @Test
    void aDoubleGateGivesTheCentreOfThePair() {
        BlockMap blocks = new BlockMap();
        blocks.set(DOOR, gate(Direction.NORTH, true));
        blocks.set(DOOR.east(), gate(Direction.SOUTH, true));
        Vec3i north = new Vec3i(0, 0, -2);

        // A wide body has the gates in the front row or in the back row of its footprint.
        for (BlockPos node : new BlockPos[] {DOOR, DOOR.north()}) {
            DoorAim aim = DoorAim.of(blocks, node, north, WIDE, FENCE_GATES);
            assertNotNull(aim);
            assertEquals(-6, aim.line(), TOLERANCE);
        }
        // A narrow body has its path node in one of the two.
        for (BlockPos node : new BlockPos[] {DOOR, DOOR.east()}) {
            DoorAim aim = DoorAim.of(blocks, node, north, NARROW, FENCE_GATES);
            assertNotNull(aim);
            assertEquals(-6, aim.line(), TOLERANCE);
        }
    }

    /**
     * A post beside the gate stands in the middle 4/16 of its block, so it leaves 1.375 blocks. A
     * post in the row behind the gate is not in the gap.
     */
    @Test
    void aGapNarrowerThanTheBodyGivesNoAim() {
        BlockMap blocks = new BlockMap();
        blocks.set(DOOR, gate(Direction.NORTH, true));
        blocks.set(DOOR.east(), Blocks.OAK_FENCE);
        Vec3i north = new Vec3i(0, 0, -2);
        DoorAim aim = DoorAim.of(blocks, DOOR, north, 1.37F, FENCE_GATES);
        assertNotNull(aim);
        assertEquals(-7 + 1.375 / 2, aim.line(), TOLERANCE);
        assertNull(DoorAim.of(blocks, DOOR, north, 1.38F, FENCE_GATES));

        blocks.set(DOOR.east(), Blocks.STONE);
        assertNull(DoorAim.of(blocks, DOOR, north, WIDE, FENCE_GATES));

        blocks.set(DOOR.east(), Blocks.AIR);
        blocks.set(DOOR.east().south(), Blocks.STONE);
        DoorAim free = DoorAim.of(blocks, DOOR, north, WIDE, FENCE_GATES);
        assertNotNull(free);
        assertEquals(-6, free.line(), TOLERANCE);
    }

    /** The double gate makes the line lie half a block beside the path. */
    @Test
    void theLineUpWithAGateBeginsWhereTheKeySays() {
        BlockMap blocks = new BlockMap();
        blocks.set(DOOR, gate(Direction.EAST, true));
        blocks.set(DOOR.south(), gate(Direction.EAST, true));
        Path path = pathThrough(DoorAim.GateNode::new);

        DoorAim.Passages passages = read(blocks, path, atDoor(-5, 0.5), FENCE_GATES);
        assertPlace(atDoor(LINE_UP, 1), passages.placeOf(path, IN_DOOR));
        passages = read(blocks, path, atDoor(-5, 0.5), fenceGates(1.5));
        assertPlace(atDoor(-1.5, 1), passages.placeOf(path, IN_DOOR));

        // Nearer than that it goes straight in when it is on the line, else it lines up.
        passages = read(blocks, path, atDoor(-1, 1), FENCE_GATES);
        assertPlace(atDoor(0, 1), passages.placeOf(path, IN_DOOR));
        passages = read(blocks, path, atDoor(-1, 0.5), FENCE_GATES);
        assertPlace(atDoor(LINE_UP, 1), passages.placeOf(path, IN_DOOR));

        // The same places at a gate without the mark of the walk.
        path = pathThroughTheDoor(false);
        assertNull(read(blocks, path, atDoor(-5, 0.5), FENCE_GATES).placeOf(path, IN_DOOR));
    }

    private static DoorAim.Gates fenceGates(double alignBlocks) {
        return new DoorAim.Gates(
                state -> state.getBlock() instanceof FenceGateBlock,
                BlockFilter.VANILLA,
                alignBlocks);
    }

    private static BlockState gate(Direction facing, boolean isOpen) {
        return Blocks.OAK_FENCE_GATE
                .defaultBlockState()
                .setValue(FenceGateBlock.FACING, facing)
                .setValue(FenceGateBlock.OPEN, isOpen);
    }

    private static Path pathThroughTheDoor(boolean isMarked) {
        return pathThrough(isMarked ? DoorAim.DoorNode::new : UnaryOperator.identity());
    }

    /**
     * A straight path to the east, from 5 blocks before the door to 5 past it.
     *
     * @param mark what the search or the walk makes of the node in the door
     */
    private static Path pathThrough(UnaryOperator<Node> mark) {
        List<Node> nodes = new ArrayList<>();
        for (int x = -5; x <= 5; x++) {
            Node node = new Node(DOOR.getX() + x, DOOR.getY(), DOOR.getZ());
            nodes.add(x == 0 ? mark.apply(node) : node);
        }
        Path path = new Path(nodes, DOOR.east(5), true);
        // The next node is the one 2 blocks before the door.
        path.setNextNodeIndex(3);
        return path;
    }

    /** A place in the row of the door: {@code x} from the middle of the door, {@code z} in it. */
    private static Vec3 atDoor(double x, double z) {
        return new Vec3(DOOR.getX() + 0.5 + x, DOOR.getY(), DOOR.getZ() + z);
    }

    private static BlockState door(Direction facing, DoorHingeSide hinge, boolean isOpen) {
        return Blocks.OAK_DOOR
                .defaultBlockState()
                .setValue(DoorBlock.FACING, facing)
                .setValue(DoorBlock.HINGE, hinge)
                .setValue(DoorBlock.OPEN, isOpen);
    }
}
