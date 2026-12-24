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

    /** The speeds of a walking body and of a running one, in blocks per tick. */
    private static final double WALK = 0.1;

    private static final double RUN = 0.4;

    /** Wider than one door, narrower than the free part of two. */
    private static final float WIDE = 1.2F;

    private static final DoorAim.Gates DOORS = DoorAim.Gates.NONE;

    /** The fence gates, known 4 places ahead, from 3 blocks before and 1 block beside. */
    private static final DoorAim.Gates FENCE_GATES = fenceGates(3, 1);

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
                assertNull(DoorAim.steer(blocks, path, atDoor(x, 0.5), NARROW, WALK, DOORS));
            }
        }
        assertEquals(0, blocks.reads());

        // The same way with the mark of the search reads the door.
        assertNotNull(
                DoorAim.steer(
                        blocks, pathThroughTheDoor(true), atDoor(-1, 0.5), NARROW, WALK, DOORS));
        assertTrue(blocks.reads() > 0);
    }

    /** The door faces east with its panel on the north side: the line lies at 0.59375 in z. */
    @Test
    void theBodyKeepsToTheLineFromThreeBlocksBeforeToOneBlockPastTheDoor() {
        BlockMap blocks = new BlockMap();
        blocks.set(DOOR, door(Direction.EAST, DoorHingeSide.LEFT, true));
        Path path = pathThroughTheDoor(true);

        assertNull(DoorAim.steer(blocks, path, atDoor(-3.2, 0.5), NARROW, WALK, DOORS));
        for (double x = -2.9; x <= 0.9; x += 0.1) {
            Vec3 aim = DoorAim.steer(blocks, path, atDoor(x, 0.5), NARROW, WALK, DOORS);
            assertNotNull(aim, "at " + x);
            assertEquals(DOOR.getZ() + 0.59375, aim.z, TOLERANCE, "z at " + x);
            double ahead = aim.x - atDoor(x, 0.5).x;
            assertTrue(ahead > 0 && ahead <= 1 + TOLERANCE, ahead + " ahead at " + x);
        }
        assertNull(DoorAim.steer(blocks, path, atDoor(1.1, 0.5), NARROW, WALK, DOORS));
    }

    @Test
    void aDoorThatClosesDropsTheAimAtTheNextCall() {
        BlockMap blocks = new BlockMap();
        blocks.set(DOOR, door(Direction.EAST, DoorHingeSide.LEFT, true));
        Path path = pathThroughTheDoor(true);
        assertNotNull(DoorAim.steer(blocks, path, atDoor(-2, 0.5), NARROW, WALK, DOORS));

        blocks.set(DOOR, door(Direction.EAST, DoorHingeSide.LEFT, false));
        assertNull(DoorAim.steer(blocks, path, atDoor(-2, 0.5), NARROW, WALK, DOORS));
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
    void theLineUpWithAGateBeginsAndEndsWhereTheKeysSay() {
        BlockMap blocks = new BlockMap();
        blocks.set(DOOR, gate(Direction.EAST, true));
        blocks.set(DOOR.south(), gate(Direction.EAST, true));
        DoorAim.Gates near = fenceGates(2, 0.4);

        Path path = pathThrough(DoorAim.GateNode::new);
        Vec3 aim = DoorAim.steer(blocks, path, atDoor(-2.9, 0.5), NARROW, WALK, FENCE_GATES);
        assertNotNull(aim);
        assertEquals(DOOR.getZ() + 1, aim.z, TOLERANCE);
        assertNull(DoorAim.steer(blocks, path, atDoor(-2.9, 0.7), NARROW, WALK, near));
        assertNotNull(DoorAim.steer(blocks, path, atDoor(-1.9, 0.7), NARROW, WALK, near));
        assertNull(DoorAim.steer(blocks, path, atDoor(-1.9, 0.5), NARROW, WALK, near));

        // One block past the middle of the gate.
        assertNotNull(DoorAim.steer(blocks, path, atDoor(0.9, 0.7), NARROW, WALK, near));
        assertNull(DoorAim.steer(blocks, path, atDoor(1.1, 0.7), NARROW, WALK, near));
        // The same places at a gate without the mark of the walk.
        assertNull(
                DoorAim.steer(
                        blocks,
                        pathThroughTheDoor(false),
                        atDoor(-1, 0.5),
                        NARROW,
                        WALK,
                        FENCE_GATES));
    }

    /**
     * On a straight way the next place is the last one before the gate. A body that walked there at
     * a slant would come to the line only at the gate.
     */
    @Test
    void theBodyComesToTheLineBeforeItsNextPlace() {
        BlockMap blocks = new BlockMap();
        blocks.set(DOOR, gate(Direction.EAST, true));
        Path path = pathThrough(DoorAim.GateNode::new);
        path.setNextNodeIndex(4);

        // Less than a block ahead.
        Vec3 early = DoorAim.steer(blocks, path, atDoor(-2.9, 1.2), NARROW, WALK, FENCE_GATES);
        assertNotNull(early);
        assertEquals(atDoor(-2.2, 0).x, early.x, 1.0E-5);
        assertEquals(DOOR.getZ() + 0.5, early.z, TOLERANCE);
        Vec3 later = DoorAim.steer(blocks, path, atDoor(-2, 0.8), NARROW, WALK, FENCE_GATES);
        assertNotNull(later);
        assertEquals(atDoor(-1.3, 0).x, later.x, 1.0E-5);
    }

    /**
     * On its way from place to place the body looks past the next one as long as the path goes
     * straight on. At a place right before it, it would come to the line at a slant and swing past.
     */
    @Test
    void theAimLiesAsFarAheadRightBeforeAPlaceAndFartherForARunner() {
        BlockMap blocks = new BlockMap();
        blocks.set(DOOR, gate(Direction.EAST, true));
        Path path = pathThrough(DoorAim.GateNode::new);
        path.setNextNodeIndex(3);

        Vec3 aim = DoorAim.steer(blocks, path, atDoor(-2.2, 0.5), NARROW, WALK, FENCE_GATES);
        assertNotNull(aim);
        assertEquals(atDoor(-1.5, 0).x, aim.x, 1.0E-5);
        aim = DoorAim.steer(blocks, path, atDoor(-2.2, 0.5), NARROW, RUN, FENCE_GATES);
        assertNotNull(aim);
        assertEquals(atDoor(-1.2, 0).x, aim.x, 1.0E-5);
    }

    /** The gate is the third of the next places of the path. */
    @Test
    void aGateCountsOnlyAmongTheNextPlacesThatTheKeyNames() {
        BlockMap blocks = new BlockMap();
        blocks.set(DOOR, gate(Direction.EAST, true));
        Vec3 feet = atDoor(-2.5, 0.8);
        for (int places = 0; places <= 4; places++) {
            Path path = pathThrough(DoorAim.GateNode::new);
            Vec3 aim = DoorAim.steer(blocks, path, feet, NARROW, WALK, fenceGates(places, 3, 1));
            assertEquals(places >= 3, aim != null, places + " places");
        }
    }

    private static DoorAim.Gates fenceGates(double alignBlocks, double sideBlocks) {
        return fenceGates(4, alignBlocks, sideBlocks);
    }

    private static DoorAim.Gates fenceGates(
            int placesAhead, double alignBlocks, double sideBlocks) {
        return new DoorAim.Gates(
                state -> state.getBlock() instanceof FenceGateBlock,
                BlockFilter.VANILLA,
                placesAhead,
                alignBlocks,
                sideBlocks);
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
