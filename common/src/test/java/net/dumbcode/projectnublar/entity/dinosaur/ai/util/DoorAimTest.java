package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.StepRuleTest.BlockMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The line of a body through an open door, on small worlds of blocks. */
class DoorAimTest {
    private static final double TOLERANCE = 1.0E-6;

    /** Away from 0 on both sides, so that a lost offset or sign shows. */
    private static final BlockPos DOOR = new BlockPos(-7, 64, 20);

    /** Narrower than the free part of one door, which is 13/16 of a block. */
    private static final float NARROW = 0.6F;

    /** The Gallimimus: wider than one door, narrower than the free part of two. */
    private static final float WIDE = 1.2F;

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
            DoorAim aim = DoorAim.of(blocks, DOOR, way.getUnitVec3i().multiply(2), NARROW);
            assertNotNull(aim, what);
            assertEquals(way, aim.way(), what);
            Vec3 passage = aim.at(0, 64);
            assertEquals(expectedX, passage.x, TOLERANCE, what + ", x");
            assertEquals(expectedZ, passage.z, TOLERANCE, what + ", z");
            // One block on, in the direction of the way.
            Vec3 past = aim.at(1, 64);
            assertEquals(1, aim.along(past), TOLERANCE, what + ", past the door");
            assertEquals(0, aim.beside(past), TOLERANCE, what + ", beside the line");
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
            DoorAim aim = DoorAim.of(blocks, node, north, WIDE);
            assertNotNull(aim);
            assertEquals(-6, aim.line(), TOLERANCE);
            assertEquals(node.getZ() + 1, aim.doorCentre(), TOLERANCE);
        }
        // A narrow body has its path node in one of the two doors.
        for (BlockPos node : new BlockPos[] {DOOR, DOOR.east()}) {
            DoorAim aim = DoorAim.of(blocks, node, north, NARROW);
            assertNotNull(aim);
            assertEquals(-6, aim.line(), TOLERANCE);
        }
    }

    @Test
    void aBodyWiderThanTheOpeningGetsNoAim() {
        BlockMap blocks = new BlockMap();
        blocks.set(DOOR, door(Direction.NORTH, DoorHingeSide.LEFT, true));
        Vec3i north = new Vec3i(0, 0, -2);
        assertNotNull(DoorAim.of(blocks, DOOR, north, 0.81F));
        assertNull(DoorAim.of(blocks, DOOR, north, 0.82F));

        // Two doors with both panels in the middle leave 13/16 on each side of them.
        blocks.set(DOOR, door(Direction.NORTH, DoorHingeSide.RIGHT, true));
        blocks.set(DOOR.east(), door(Direction.NORTH, DoorHingeSide.LEFT, true));
        assertNull(DoorAim.of(blocks, DOOR, north, WIDE));
    }

    @Test
    void aClosedDoorOrAWayAcrossTheDoorGivesNoAim() {
        BlockMap blocks = new BlockMap();
        blocks.set(DOOR, door(Direction.NORTH, DoorHingeSide.LEFT, false));
        assertNull(DoorAim.of(blocks, DOOR, new Vec3i(0, 0, -2), NARROW));

        blocks.set(DOOR, door(Direction.NORTH, DoorHingeSide.LEFT, true));
        assertNull(DoorAim.of(blocks, DOOR, new Vec3i(2, 0, 0), NARROW));

        // One of two doors is closed: the wide body does not fit, the narrow one uses the open
        // door.
        blocks.set(DOOR.east(), door(Direction.NORTH, DoorHingeSide.RIGHT, false));
        assertNull(DoorAim.of(blocks, DOOR, new Vec3i(0, 0, -2), WIDE));
        DoorAim narrow = DoorAim.of(blocks, DOOR, new Vec3i(0, 0, -2), NARROW);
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
                assertNull(DoorAim.steer(blocks, path, atDoor(x, 0.5), NARROW));
            }
        }
        assertEquals(0, blocks.reads());

        // The same way with the mark of the search reads the door.
        assertNotNull(DoorAim.steer(blocks, pathThroughTheDoor(true), atDoor(-1, 0.5), NARROW));
        assertTrue(blocks.reads() > 0);
    }

    /** The door faces east with its panel on the north side: the line lies at 0.59375 in z. */
    @Test
    void theBodyKeepsToTheLineFromThreeBlocksBeforeToOneBlockPastTheDoor() {
        BlockMap blocks = new BlockMap();
        blocks.set(DOOR, door(Direction.EAST, DoorHingeSide.LEFT, true));
        Path path = pathThroughTheDoor(true);

        assertNull(DoorAim.steer(blocks, path, atDoor(-3.2, 0.5), NARROW));
        for (double x = -2.9; x <= 0.9; x += 0.1) {
            Vec3 aim = DoorAim.steer(blocks, path, atDoor(x, 0.5), NARROW);
            assertNotNull(aim, "at " + x);
            assertEquals(DOOR.getZ() + 0.59375, aim.z, TOLERANCE, "z at " + x);
            double ahead = aim.x - atDoor(x, 0.5).x;
            assertTrue(ahead > 0 && ahead <= 1 + TOLERANCE, ahead + " ahead at " + x);
        }
        assertNull(DoorAim.steer(blocks, path, atDoor(1.1, 0.5), NARROW));
    }

    @Test
    void aDoorThatClosesDropsTheAimAtTheNextCall() {
        BlockMap blocks = new BlockMap();
        blocks.set(DOOR, door(Direction.EAST, DoorHingeSide.LEFT, true));
        Path path = pathThroughTheDoor(true);
        assertNotNull(DoorAim.steer(blocks, path, atDoor(-2, 0.5), NARROW));

        blocks.set(DOOR, door(Direction.EAST, DoorHingeSide.LEFT, false));
        assertNull(DoorAim.steer(blocks, path, atDoor(-2, 0.5), NARROW));
    }

    /** A straight path to the east, from 5 blocks before the door to 5 past it. */
    private static Path pathThroughTheDoor(boolean isMarked) {
        List<Node> nodes = new ArrayList<>();
        for (int x = -5; x <= 5; x++) {
            Node node = new Node(DOOR.getX() + x, DOOR.getY(), DOOR.getZ());
            nodes.add(isMarked && x == 0 ? new DoorAim.DoorNode(node) : node);
        }
        Path path = new Path(nodes, DOOR.east(5), true);
        // The next node is the one 2 blocks before the door, so the door is within reach.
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
