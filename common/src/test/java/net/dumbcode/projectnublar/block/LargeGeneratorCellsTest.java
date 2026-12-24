package net.dumbcode.projectnublar.block;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.power.rule.LargeGeneratorDisplay.Vent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The Large Generator's footprint, sockets, pump and smoke outlets in all four facings. */
class LargeGeneratorCellsTest {
    private static final double EPSILON = 1.0E-9;
    private static final int MAX_GRID_POINTS = 3_600;
    private static final List<Integer> SETS = List.of(1, 3, 7, 11, 15, 19, 23, 27, 31);
    private final BlockPos core = new BlockPos(10, 64, -20);

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void mirroredCellIsItsOwnInverse() {
        for (int cell = 0; cell < 16; cell++) {
            int other = LargeGeneratorCells.mirroredCell(cell);
            assertEquals(cell % 2 == 0 ? cell + 1 : cell - 1, other);
            assertEquals(cell, LargeGeneratorCells.mirroredCell(other));
        }
    }

    private static BlockState generator() {
        return new StateDefinition.Builder<Block, BlockState>(Blocks.STONE)
                .add(LargeGeneratorBlock.FACING, LargeGeneratorBlock.CELL)
                .create(Block::defaultBlockState, BlockState::new)
                .any();
    }

    @Test
    void mirrorNoneReturnsTheSameStateForEveryCell() {
        BlockState base = generator();
        for (int cell = 0; cell < 16; cell++) {
            var state = base.setValue(LargeGeneratorBlock.CELL, cell);
            assertSame(state, LargeGeneratorBlock.mirrorCell(state, Mirror.NONE));
        }
    }

    @Test
    void everyCellOfEachMachineLandsOnItsOwnPlaceInAll4RotationsWithEachOfThe3MirrorValues() {
        BlockState base = generator();
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            var state = base.setValue(LargeGeneratorBlock.FACING, facing);
            for (Mirror mirror : Mirror.values()) {
                for (Rotation rotation : Rotation.values()) {
                    checkCells(state, facing, mirror, rotation);
                }
            }
        }
    }

    private void checkCells(BlockState state, Direction facing, Mirror mirror, Rotation rotation) {
        BlockPos origin = mirror == Mirror.NONE ? core : core.relative(facing.getClockWise());
        BlockPos turnedCore = StructureTemplate.transform(origin, mirror, rotation, BlockPos.ZERO);
        for (int cell = 0; cell < 16; cell++) {
            BlockPos pos = LargeGeneratorCells.cellPos(core, facing, cell);
            var reflected =
                    LargeGeneratorBlock.mirrorCell(
                            state.setValue(LargeGeneratorBlock.CELL, cell), mirror);
            Direction front = rotation.rotate(reflected.getValue(LargeGeneratorBlock.FACING));
            assertEquals(rotation.rotate(mirror.mirror(facing)), front);
            assertEquals(
                    StructureTemplate.transform(pos, mirror, rotation, BlockPos.ZERO),
                    LargeGeneratorCells.cellPos(
                            turnedCore, front, reflected.getValue(LargeGeneratorBlock.CELL)));
        }
    }

    @Test
    void aConduitTurnsItsArmsAndItsGeneratorSides() {
        var builder = new StateDefinition.Builder<Block, BlockState>(Blocks.STONE);
        var arms = PipeBlock.PROPERTY_BY_DIRECTION;
        var sockets = ConduitBlock.GENERATOR_BY_DIRECTION;
        for (Direction side : Direction.values()) {
            builder.add(arms.get(side), sockets.get(side));
        }
        BlockState state = builder.create(Block::defaultBlockState, BlockState::new).any();
        for (Direction side : Direction.values()) {
            state = state.setValue(arms.get(side), false).setValue(sockets.get(side), false);
        }
        for (Direction side : Direction.values()) {
            var cable =
                    state.setValue(arms.get(side), true)
                            .setValue(sockets.get(side.getOpposite()), true);
            for (Mirror mirror : Mirror.values()) {
                for (Rotation rotation : Rotation.values()) {
                    Direction arm = rotation.rotate(mirror.mirror(side));
                    var reflected = ConduitBlock.turn(cable, mirror, Rotation.NONE);
                    assertSame(
                            state.setValue(arms.get(arm), true)
                                    .setValue(sockets.get(arm.getOpposite()), true),
                            ConduitBlock.turn(reflected, Mirror.NONE, rotation));
                }
            }
        }
    }

    @Test
    void cellZeroIsTheCore() {
        assertEquals(0, LargeGeneratorCells.cell(0, 0, 0));
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            assertEquals(core, LargeGeneratorCells.cellPos(core, facing, 0));
            assertPoint(10.5, 64, -19.5, LargeGeneratorCells.toWorld(core, facing, -8, 0, 24));
        }
    }

    @Test
    void sixteenCellsFillTwoByTwoByFour() {
        assertEquals(16, LargeGeneratorCells.CELLS);
        int index = 0;
        for (int up = 0; up < 2; up++) {
            for (int forward = 0; forward < 4; forward++) {
                for (int right = 0; right < 2; right++) {
                    assertEquals(index, LargeGeneratorCells.cell(right, forward, up));
                    assertCell(index, Direction.NORTH, right, up, -forward);
                    assertCell(index, Direction.SOUTH, -right, up, forward);
                    assertCell(index, Direction.EAST, forward, up, right);
                    assertCell(index, Direction.WEST, -forward, up, -right);
                    index++;
                }
            }
        }
        assertBox(
                new AABB(10, 64, -23, 12, 66, -19),
                LargeGeneratorCells.footprint(core, Direction.NORTH));
        assertBox(
                new AABB(9, 64, -20, 11, 66, -16),
                LargeGeneratorCells.footprint(core, Direction.SOUTH));
        assertBox(
                new AABB(10, 64, -20, 14, 66, -18),
                LargeGeneratorCells.footprint(core, Direction.EAST));
        assertBox(
                new AABB(7, 64, -21, 11, 66, -19),
                LargeGeneratorCells.footprint(core, Direction.WEST));
    }

    private void assertCell(int index, Direction facing, int x, int y, int z) {
        assertEquals(core.offset(x, y, z), LargeGeneratorCells.cellPos(core, facing, index));
    }

    @Test
    void corePosUndoesCellPos() {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            for (int cell = 0; cell < 16; cell++) {
                BlockPos pos = LargeGeneratorCells.cellPos(core, facing, cell);
                assertEquals(core, LargeGeneratorCells.corePos(pos, facing, cell));
            }
        }
    }

    @Test
    void thePumpTableHoldsInFourFacings() {
        assertEquals(11, LargeGeneratorCells.PUMP_CELL);
        assertEquals(11, LargeGeneratorCells.cell(1, 1, 1));
        // Both corners of the face in cell 11, then a hit just inside the narrow edge.
        assertPump(Direction.NORTH, 12, -20.71875, 12, -20.4375, 11.90625, -20.5);
        assertPump(Direction.SOUTH, 9, -18.5625, 9, -18.28125, 9.09375, -18.5);
        assertPump(Direction.EAST, 11.4375, -18, 11.71875, -18, 11.5, -18.09375);
        assertPump(Direction.WEST, 9.28125, -21, 9.5625, -21, 9.5, -20.90625);
    }

    private void assertPump(
            Direction facing,
            double x1,
            double z1,
            double x2,
            double z2,
            double innerX,
            double innerZ) {
        assertTrue(LargeGeneratorCells.isPumpHit(core, facing, new Vec3(x1, 65.15625, z1)));
        assertTrue(LargeGeneratorCells.isPumpHit(core, facing, new Vec3(x2, 65.65625, z2)));
        assertTrue(LargeGeneratorCells.isPumpHit(core, facing, new Vec3(innerX, 65.5, innerZ)));
    }

    @Test
    void aHitBesideThePumpBoxIsNoPumpHit() {
        // A 1/64 block margin applies along all three axes.
        assertTrue(pumpHit(12.015, 65.145, -20.73));
        assertTrue(pumpHit(11.891, 65.67, -20.422));
        assertFalse(pumpHit(12.016, 65.5, -20.5));
        assertFalse(pumpHit(11.89, 65.5, -20.5));
        assertFalse(pumpHit(12, 65.14, -20.5));
        assertFalse(pumpHit(12, 65.673, -20.5));
        assertFalse(pumpHit(12, 65.5, -20.735));
        assertFalse(pumpHit(12, 65.5, -20.42));
    }

    private boolean pumpHit(double x, double y, double z) {
        return LargeGeneratorCells.isPumpHit(core, Direction.NORTH, new Vec3(x, y, z));
    }

    @Test
    void eachPortIsTheCentreOfAnOuterBottomFace() {
        assertEquals(2, LargeGeneratorCells.PORT_LEFT_CELL);
        assertEquals(3, LargeGeneratorCells.PORT_RIGHT_CELL);
        assertPoint(-16, 8, 8, LargeGeneratorCells.PORT_LEFT);
        assertPoint(16, 8, 8, LargeGeneratorCells.PORT_RIGHT);
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            assertPort(facing, 2, facing.getCounterClockWise(), LargeGeneratorCells.PORT_LEFT);
            assertPort(facing, 3, facing.getClockWise(), LargeGeneratorCells.PORT_RIGHT);
        }
    }

    private void assertPort(Direction facing, int cell, Direction side, Vec3 port) {
        Vec3 center = Vec3.atCenterOf(LargeGeneratorCells.cellPos(core, facing, cell));
        Vec3 face = center.relative(side, 0.5);
        assertPoint(
                face.x,
                face.y,
                face.z,
                LargeGeneratorCells.toWorld(core, facing, port.x, port.y, port.z));
    }

    @Test
    void theEndCellsAreFivePixelsShort() {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            for (int cell : List.of(0, 1, 6, 7, 8, 9, 14, 15)) {
                var box = LargeGeneratorCells.collision(31, facing, cell).bounds();
                var axis = facing.getAxis();
                assertEquals(11, (box.max(axis) - box.min(axis)) * 16, 1);
            }
        }
    }

    @Test
    void theSocketFaceIsTheOuterFaceOfCells2And3() {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            for (int cell = 0; cell < 16; cell++) {
                Direction expected =
                        switch (cell) {
                            case 2 -> facing.getCounterClockWise();
                            case 3 -> facing.getClockWise();
                            default -> null;
                        };
                assertEquals(expected, LargeGeneratorCells.socketFace(facing, cell));
            }
        }
    }

    @Test
    void theOutlineIsTheSameFromEachOfThe16Cells() {
        for (int parts : SETS) {
            for (Direction facing : Direction.Plane.HORIZONTAL) {
                var whole = LargeGeneratorCells.outline(parts, facing, 0).move(core);
                for (int cell = 0; cell < 16; cell++) {
                    var local = LargeGeneratorCells.outline(parts, facing, cell);
                    assertSame(local, LargeGeneratorCells.outline(parts, facing, cell));
                    var world = local.move(LargeGeneratorCells.cellPos(core, facing, cell));
                    assertFalse(Shapes.joinIsNotEmpty(whole, world, BooleanOp.NOT_SAME));
                }
            }
        }
    }

    @Test
    void theCollisionOfACellLiesInItsCell() {
        for (int parts : SETS) {
            for (Direction facing : Direction.Plane.HORIZONTAL) {
                for (int cell = 0; cell < 16; cell++) {
                    var shape = LargeGeneratorCells.collision(parts, facing, cell);
                    assertSame(shape, LargeGeneratorCells.collision(parts, facing, cell));
                    assertEquals(parts == 1 && cell >= 8, shape.isEmpty());
                    var outline = LargeGeneratorCells.outline(parts, facing, cell);
                    var clipped = Shapes.join(outline, Shapes.block(), BooleanOp.AND);
                    assertFalse(Shapes.joinIsNotEmpty(clipped, shape, BooleanOp.NOT_SAME));
                }
            }
        }
    }

    @Test
    void theBasicGeneratorsOutlineFitsItsModel() {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            double x = facing.getStepX() == 0 ? 1 : 3.5;
            double z = facing.getStepX() == 0 ? 3.5 : 1;
            var box = new AABB(x / 16, 0, z / 16, 1 - x / 16, 10.7 / 16, 1 - z / 16);
            var shape = GeneratorBlock.basicShape(facing);
            assertEquals(1, shape.toAabbs().size());
            assertBox(box, shape.bounds());
        }
    }

    @Test
    void theOutlineFitsTheModelWithinOnePixelInAllNineSets() throws IOException {
        var bones = LargeGeneratorAssetsTest.bones();
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            for (int parts : SETS) {
                var outline = LargeGeneratorCells.outline(parts, facing, 0);
                int points =
                        outline.getCoords(Direction.Axis.X).size()
                                * outline.getCoords(Direction.Axis.Y).size()
                                * outline.getCoords(Direction.Axis.Z).size();
                assertTrue(points <= MAX_GRID_POINTS, "outline grid points " + points);
                checkModel(bones, outline, facing, parts);
            }
        }
    }

    // Check both directions. An outline around the full footprint would also contain every cube.
    private static void checkModel(
            JsonArray bones, VoxelShape outline, Direction facing, int parts) {
        Map<String, Integer> owners = new HashMap<>();
        VoxelShape outside = outline;
        VoxelShape nearOutline = Shapes.empty();
        for (AABB box : outline.toAabbs()) {
            nearOutline = Shapes.or(nearOutline, Shapes.create(box.inflate(1.0 / 16)));
        }
        for (var element : bones) {
            JsonObject bone = element.getAsJsonObject();
            String name = bone.get("name").getAsString();
            int bit =
                    switch (name) {
                        case "root", "chassis" -> 1;
                        case "body",
                                "housing_skirt",
                                "power_port_left",
                                "power_port_right",
                                "light_marker_left",
                                "light_marker_right" ->
                                2;
                        case "door_left_front", "door_right_front" -> 4;
                        case "door_left_rear", "door_right_rear" -> 8;
                        case "door_rear" -> 16;
                        default -> owners.get(bone.get("parent").getAsString());
                    };
            owners.put(name, bit);
            if ((parts & bit) == 0 || !bone.has("cubes")) {
                continue;
            }
            boolean lit =
                    name.startsWith("light_")
                            || name.startsWith("sector_")
                            || (bit == 16 && !name.equals("door_rear"));
            if (parts != 31 && (lit || name.startsWith("flag_"))) {
                continue;
            }
            for (var cube : bone.getAsJsonArray("cubes")) {
                AABB box = modelBox(cube.getAsJsonObject(), facing);
                // Give only the flat axis a thickness. A lamp can end on the port's top plane.
                AABB solid =
                        box.inflate(
                                box.getXsize() < EPSILON ? 1.0e-6 : 0,
                                box.getYsize() < EPSILON ? 1.0e-6 : 0,
                                box.getZsize() < EPSILON ? 1.0e-6 : 0);
                var limit = lit ? outline : nearOutline;
                assertFalse(
                        Shapes.joinIsNotEmpty(Shapes.create(solid), limit, BooleanOp.ONLY_FIRST),
                        name);
                VoxelShape near = Shapes.create(box.inflate(1.0 / 16));
                if (Shapes.joinIsNotEmpty(outside, near, BooleanOp.AND)) {
                    outside = Shapes.join(outside, near, BooleanOp.ONLY_FIRST);
                }
            }
        }
        assertTrue(outside.isEmpty(), facing + " parts " + parts);
    }

    private static AABB modelBox(JsonObject cube, Direction facing) {
        var origin = cube.getAsJsonArray("origin");
        var size = cube.getAsJsonArray("size");
        double x = -origin.get(0).getAsDouble();
        double y = origin.get(1).getAsDouble();
        double z = origin.get(2).getAsDouble();
        double width = size.get(0).getAsDouble();
        double height = size.get(1).getAsDouble();
        double depth = size.get(2).getAsDouble();
        if (cube.has("rotation")) {
            // The wire segments turn about X through their centres.
            var rotation = cube.getAsJsonArray("rotation");
            assertEquals(0, rotation.get(1).getAsDouble(), EPSILON);
            assertEquals(0, rotation.get(2).getAsDouble(), EPSILON);
            double angle = Math.toRadians(rotation.get(0).getAsDouble());
            double sin = Math.abs(Math.sin(angle));
            double cos = Math.abs(Math.cos(angle));
            double turnedHeight = height * cos + depth * sin;
            double turnedDepth = depth * cos + height * sin;
            y += (height - turnedHeight) / 2;
            z += (depth - turnedDepth) / 2;
            height = turnedHeight;
            depth = turnedDepth;
        }
        return new AABB(
                LargeGeneratorCells.toWorld(BlockPos.ZERO, facing, x, y, z),
                LargeGeneratorCells.toWorld(
                        BlockPos.ZERO, facing, x - width, y + height, z + depth));
    }

    @Test
    void theVentsLieOnTheRoofAndTheSides() {
        var roof = LargeGeneratorCells.vent(Vent.ROOF);
        assertPoint(0, 32.1, 18.5, roof.center());
        assertPoint(9, 0, 3.5, roof.halfSize());
        assertPoint(0, 1, 0, roof.direction());
        var left = LargeGeneratorCells.vent(Vent.LEFT);
        var right = LargeGeneratorCells.vent(Vent.RIGHT);
        assertPoint(-14.1, 20.5, -23.5, left.center());
        assertPoint(14.1, 20.5, -23.5, right.center());
        assertPoint(0, 7, 1.5, left.halfSize());
        assertPoint(0, 7, 1.5, right.halfSize());
        assertPoint(-1, 0.35, 0, left.direction());
        assertPoint(1, 0.35, 0, right.direction());
        assertPoint(
                11,
                66.00625,
                -19.84375,
                LargeGeneratorCells.toWorld(core, Direction.NORTH, 0, 32.1, 18.5));
    }

    @Test
    void fortyOutsideNeighboursAndNoneIsACell() {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            Set<BlockPos> cells = new HashSet<>();
            for (int cell = 0; cell < 16; cell++) {
                cells.add(LargeGeneratorCells.cellPos(core, facing, cell));
            }
            Set<BlockPos> outside = new HashSet<>();
            LargeGeneratorCells.forEachOutsideNeighbour(
                    core,
                    facing,
                    (pos, face) -> {
                        assertTrue(outside.add(pos), "Duplicate neighbour " + pos);
                        assertFalse(cells.contains(pos));
                        assertTrue(
                                cells.contains(pos.relative(face)),
                                "Wrong receiving face at " + pos);
                    });
            assertEquals(40, outside.size());
        }
    }

    private static void assertPoint(double x, double y, double z, Vec3 actual) {
        assertEquals(x, actual.x, EPSILON);
        assertEquals(y, actual.y, EPSILON);
        assertEquals(z, actual.z, EPSILON);
    }

    private static void assertBox(AABB expected, AABB actual) {
        assertEquals(expected.minX, actual.minX, EPSILON);
        assertEquals(expected.minY, actual.minY, EPSILON);
        assertEquals(expected.minZ, actual.minZ, EPSILON);
        assertEquals(expected.maxX, actual.maxX, EPSILON);
        assertEquals(expected.maxY, actual.maxY, EPSILON);
        assertEquals(expected.maxZ, actual.maxZ, EPSILON);
    }
}
