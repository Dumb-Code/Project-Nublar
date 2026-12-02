package net.dumbcode.projectnublar.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import net.dumbcode.projectnublar.TestBootstrap;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The shape of each cell of a machine follows its placed parts and its facing. */
class MachineShapesTest {
    private static final double EPSILON = 1.0E-9;
    private static final int BASE = 0b01;
    private static final int BASE_AND_TOP = 0b11;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    /** Two rows, one column, one deep: a base at y 0..1 and a top at y 1..2 that needs it. */
    private static MachineShapes twoHighMachine() {
        return new MachineShapes(MachineDefinition.builder("two_high").rows(2)
                .part(new MachinePart("base", "base", 0, Shapes.box(0, 0, 0, 1, 1, 1)))
                .part(new MachinePart("top", "top", BASE, Shapes.box(0, 1, 0, 1, 2, 1)))
                .build());
    }

    /** One row, two columns, two deep (cells 0 to 3), with one part of the given shape. */
    private static MachineShapes wideMachine(VoxelShape partShape) {
        return new MachineShapes(MachineDefinition.builder("wide").columns(2).depth(2)
                .part(new MachinePart("base", "base", 0, partShape))
                .build());
    }

    private static void assertBounds(AABB expected, VoxelShape shape, String what) {
        AABB actual = shape.bounds();
        String message = what + ": expected " + expected + " but was " + actual;
        assertEquals(expected.minX, actual.minX, EPSILON, message);
        assertEquals(expected.minY, actual.minY, EPSILON, message);
        assertEquals(expected.minZ, actual.minZ, EPSILON, message);
        assertEquals(expected.maxX, actual.maxX, EPSILON, message);
        assertEquals(expected.maxY, actual.maxY, EPSILON, message);
        assertEquals(expected.maxZ, actual.maxZ, EPSILON, message);
    }

    @Test
    void baseOnlyIsOneBlockHigh() {
        VoxelShape shape = twoHighMachine().cellShape(BASE, Direction.NORTH, 0);
        assertEquals(1.0, shape.max(Direction.Axis.Y), EPSILON);
        assertEquals(0.0, shape.min(Direction.Axis.Y), EPSILON);
    }

    @Test
    void bothPartsAreTwoBlocksHigh() {
        VoxelShape shape = twoHighMachine().cellShape(BASE_AND_TOP, Direction.NORTH, 0);
        assertBounds(new AABB(0, 0, 0, 1, 2, 1), shape, "cell 0");
    }

    @Test
    void cellOneSeesTheSameShapeOneBlockLower() {
        MachineShapes shapes = twoHighMachine();
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            assertBounds(new AABB(0, -1, 0, 1, 1, 1),
                    shapes.cellShape(BASE_AND_TOP, facing, 1), "cell 1 facing " + facing);
        }
    }

    @Test
    void facingEastTurnsTheShape() {
        MachineShapes shapes = new MachineShapes(MachineDefinition.builder("long")
                .part(new MachinePart("base", "base", 0, Shapes.box(0, 0, 0, 2, 1, 1)))
                .build());
        assertBounds(new AABB(0, 0, 0, 2, 1, 1), shapes.cellShape(BASE, Direction.NORTH, 0),
                "north");
        assertBounds(new AABB(0, 0, 0, 1, 1, 2), shapes.cellShape(BASE, Direction.EAST, 0),
                "east");
    }

    @Test
    void theSameKeyGivesTheSameObject() {
        MachineShapes shapes = twoHighMachine();
        assertSame(shapes.cellShape(BASE_AND_TOP, Direction.EAST, 1),
                shapes.cellShape(BASE_AND_TOP, Direction.EAST, 1));
    }

    /**
     * Columns run to the counter-clockwise side of the facing and depth runs to the back, as
     * {@code MultiEntityBlock} places them. A part on the master cell only must show from each
     * other cell at the master's place, so the cell offset turns with the facing.
     */
    @Test
    void aWideMachineSeesItsMasterFromEveryCellForEveryFacing() {
        MachineShapes shapes = wideMachine(Shapes.box(0, 0, 0, 1, 1, 1));
        // The master's block, seen from cells 1 (next column), 2 (one back) and 3 (both).
        Map<Direction, int[][]> masterSeenFrom = Map.of(
                Direction.NORTH, new int[][] {{1, 0}, {0, -1}, {1, -1}},
                Direction.EAST, new int[][] {{0, 1}, {1, 0}, {1, 1}},
                Direction.SOUTH, new int[][] {{-1, 0}, {0, 1}, {-1, 1}},
                Direction.WEST, new int[][] {{0, -1}, {-1, 0}, {-1, -1}});
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            assertBounds(new AABB(0, 0, 0, 1, 1, 1), shapes.cellShape(BASE, facing, 0),
                    "cell 0 facing " + facing);
            int[][] expected = masterSeenFrom.get(facing);
            for (int cell = 1; cell <= 3; cell++) {
                int x = expected[cell - 1][0];
                int z = expected[cell - 1][1];
                assertBounds(new AABB(x, 0, z, x + 1, 1, z + 1),
                        shapes.cellShape(BASE, facing, cell), "cell " + cell + " facing " + facing);
            }
        }
    }

    /** A part that fills the whole footprint for north covers each cell's own block. */
    @Test
    void aShapeThatFillsTheFootprintCoversEveryCellForEveryFacing() {
        // For north, the second column is at x -1 and the second row back is at z 1.
        MachineShapes shapes = wideMachine(Shapes.box(-1, 0, 0, 1, 1, 2));
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            for (int cell = 0; cell < 4; cell++) {
                VoxelShape shape = shapes.cellShape(BASE, facing, cell);
                assertFalse(Shapes.joinIsNotEmpty(Shapes.block(), shape, BooleanOp.ONLY_FIRST),
                        "cell " + cell + " facing " + facing + " misses its own block: "
                                + shape.bounds());
            }
        }
    }

    /** Vanilla asks for the shape of every block state, so any parts value must work. */
    @Test
    void partsTheMachineDoesNotHaveAreIgnored() {
        MachineShapes shapes = twoHighMachine();
        assertSame(shapes.cellShape(BASE_AND_TOP, Direction.SOUTH, 0),
                shapes.cellShape(0b11111, Direction.SOUTH, 0));
        assertTrue(shapes.cellShape(0b100, Direction.EAST, 1).isEmpty());
    }

    @Test
    void aCellOutsideTheFootprintIsRefused() {
        MachineShapes shapes = twoHighMachine();
        assertThrows(IndexOutOfBoundsException.class,
                () -> shapes.cellShape(BASE, Direction.NORTH, 2));
        assertThrows(IndexOutOfBoundsException.class,
                () -> shapes.cellShape(BASE, Direction.NORTH, -1));
    }

    @Test
    void aVerticalFacingIsRefused() {
        MachineShapes shapes = twoHighMachine();
        assertThrows(IllegalArgumentException.class,
                () -> shapes.cellShape(BASE, Direction.UP, 0));
    }

    /**
     * The one turned-offset table that places, finds and removes cells. Expected values come from
     * {@code MultiBlockItem}'s placing loop, not from the code under test: facing east, the
     * columns go counter-clockwise (north, -z) and the depth goes to the back (west, -x).
     */
    @Test
    void anEastFacingSecondColumnIsOneBlockNorth() {
        MachineShapes shapes = wideMachine(Shapes.box(0, 0, 0, 1, 1, 1));
        assertEquals(Vec3i.ZERO, shapes.turnedCellOffset(Direction.EAST, 0), "master");
        assertEquals(new Vec3i(0, 0, -1), shapes.turnedCellOffset(Direction.EAST, 1),
                "column 1");
        assertEquals(new Vec3i(-1, 0, 0), shapes.turnedCellOffset(Direction.EAST, 2),
                "depth 1");
        assertEquals(new Vec3i(-1, 0, -1), shapes.turnedCellOffset(Direction.EAST, 3),
                "column 1, depth 1");
    }
}
