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
import net.dumbcode.projectnublar.power.rule.AdvancedGeneratorDisplay.Vent;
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

/** The Advanced Generator's footprint, sockets, pump and smoke outlets in all four facings. */
class AdvancedGeneratorCellsTest {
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
            int other = AdvancedGeneratorCells.mirroredCell(cell);
            assertEquals(cell % 2 == 0 ? cell + 1 : cell - 1, other);
            assertEquals(cell, AdvancedGeneratorCells.mirroredCell(other));
        }
    }

    private static BlockState generator() {
        return new StateDefinition.Builder<Block, BlockState>(Blocks.STONE)
                .add(AdvancedGeneratorBlock.FACING, AdvancedGeneratorBlock.CELL)
                .create(Block::defaultBlockState, BlockState::new)
                .any();
    }

    @Test
    void mirrorNoneReturnsTheSameStateForEveryCell() {
        BlockState base = generator();
        for (int cell = 0; cell < 16; cell++) {
            var state = base.setValue(AdvancedGeneratorBlock.CELL, cell);
            assertSame(state, AdvancedGeneratorBlock.mirrorCell(state, Mirror.NONE));
        }
    }

    @Test
    void everyCellOfEachMachineLandsOnItsOwnPlaceInAll4RotationsWithEachOfThe3MirrorValues() {
        BlockState base = generator();
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            var state = base.setValue(AdvancedGeneratorBlock.FACING, facing);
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
            BlockPos pos = AdvancedGeneratorCells.cellPos(core, facing, cell);
            var reflected =
                    AdvancedGeneratorBlock.mirrorCell(
                            state.setValue(AdvancedGeneratorBlock.CELL, cell), mirror);
            Direction front = rotation.rotate(reflected.getValue(AdvancedGeneratorBlock.FACING));
            assertEquals(rotation.rotate(mirror.mirror(facing)), front);
            assertEquals(
                    StructureTemplate.transform(pos, mirror, rotation, BlockPos.ZERO),
                    AdvancedGeneratorCells.cellPos(
                            turnedCore, front, reflected.getValue(AdvancedGeneratorBlock.CELL)));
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
        assertEquals(0, AdvancedGeneratorCells.cell(0, 0, 0));
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            assertEquals(core, AdvancedGeneratorCells.cellPos(core, facing, 0));
            assertPoint(10.5, 64, -19.5, AdvancedGeneratorCells.toWorld(core, facing, -8, 0, 24));
        }
    }

    @Test
    void sixteenCellsFillTwoByTwoByFour() {
        assertEquals(16, AdvancedGeneratorCells.CELLS);
        int index = 0;
        for (int up = 0; up < 2; up++) {
            for (int forward = 0; forward < 4; forward++) {
                for (int right = 0; right < 2; right++) {
                    assertEquals(index, AdvancedGeneratorCells.cell(right, forward, up));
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
                AdvancedGeneratorCells.footprint(core, Direction.NORTH));
        assertBox(
                new AABB(9, 64, -20, 11, 66, -16),
                AdvancedGeneratorCells.footprint(core, Direction.SOUTH));
        assertBox(
                new AABB(10, 64, -20, 14, 66, -18),
                AdvancedGeneratorCells.footprint(core, Direction.EAST));
        assertBox(
                new AABB(7, 64, -21, 11, 66, -19),
                AdvancedGeneratorCells.footprint(core, Direction.WEST));
    }

    private void assertCell(int index, Direction facing, int x, int y, int z) {
        assertEquals(core.offset(x, y, z), AdvancedGeneratorCells.cellPos(core, facing, index));
    }

    @Test
    void corePosUndoesCellPos() {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            for (int cell = 0; cell < 16; cell++) {
                BlockPos pos = AdvancedGeneratorCells.cellPos(core, facing, cell);
                assertEquals(core, AdvancedGeneratorCells.corePos(pos, facing, cell));
            }
        }
    }

    @Test
    void thePumpTableHoldsInFourFacings() {
        assertEquals(11, AdvancedGeneratorCells.PUMP_CELL);
        assertEquals(11, AdvancedGeneratorCells.cell(1, 1, 1));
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
        assertTrue(AdvancedGeneratorCells.isPumpHit(core, facing, new Vec3(x1, 65.15625, z1)));
        assertTrue(AdvancedGeneratorCells.isPumpHit(core, facing, new Vec3(x2, 65.65625, z2)));
        assertTrue(AdvancedGeneratorCells.isPumpHit(core, facing, new Vec3(innerX, 65.5, innerZ)));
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
        return AdvancedGeneratorCells.isPumpHit(core, Direction.NORTH, new Vec3(x, y, z));
    }

    @Test
    void eachPortIsTheCentreOfAnOuterBottomFace() {
        assertEquals(2, AdvancedGeneratorCells.PORT_LEFT_CELL);
        assertEquals(3, AdvancedGeneratorCells.PORT_RIGHT_CELL);
        assertPoint(-16, 8, 8, AdvancedGeneratorCells.PORT_LEFT);
        assertPoint(16, 8, 8, AdvancedGeneratorCells.PORT_RIGHT);
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            assertPort(facing, 2, facing.getCounterClockWise(), AdvancedGeneratorCells.PORT_LEFT);
            assertPort(facing, 3, facing.getClockWise(), AdvancedGeneratorCells.PORT_RIGHT);
        }
    }

    private void assertPort(Direction facing, int cell, Direction side, Vec3 port) {
        Vec3 center = Vec3.atCenterOf(AdvancedGeneratorCells.cellPos(core, facing, cell));
        Vec3 face = center.relative(side, 0.5);
        assertPoint(
                face.x,
                face.y,
                face.z,
                AdvancedGeneratorCells.toWorld(core, facing, port.x, port.y, port.z));
    }

    @Test
    void theEndCellsAreFivePixelsShort() {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            for (int cell : List.of(0, 1, 6, 7, 8, 9, 14, 15)) {
                var box = AdvancedGeneratorCells.collision(31, facing, cell).bounds();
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
                assertEquals(expected, AdvancedGeneratorCells.socketFace(facing, cell));
            }
        }
    }

    @Test
    void theOutlineIsTheSameFromEachOfThe16Cells() {
        for (int parts : SETS) {
            for (Direction facing : Direction.Plane.HORIZONTAL) {
                var whole = AdvancedGeneratorCells.outline(parts, facing, 0).move(core);
                for (int cell = 0; cell < 16; cell++) {
                    var local = AdvancedGeneratorCells.outline(parts, facing, cell);
                    assertSame(local, AdvancedGeneratorCells.outline(parts, facing, cell));
                    var world = local.move(AdvancedGeneratorCells.cellPos(core, facing, cell));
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
                    var shape = AdvancedGeneratorCells.collision(parts, facing, cell);
                    assertSame(shape, AdvancedGeneratorCells.collision(parts, facing, cell));
                    assertEquals(parts == 1 && cell >= 8, shape.isEmpty());
                    var outline = AdvancedGeneratorCells.outline(parts, facing, cell);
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
        var bones = AdvancedGeneratorAssetsTest.bones();
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            for (int parts : SETS) {
                var outline = AdvancedGeneratorCells.outline(parts, facing, 0);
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
                AdvancedGeneratorCells.toWorld(BlockPos.ZERO, facing, x, y, z),
                AdvancedGeneratorCells.toWorld(
                        BlockPos.ZERO, facing, x - width, y + height, z + depth));
    }

    @Test
    void theVentsLieOnTheRoofAndTheSides() {
        var roof = AdvancedGeneratorCells.vent(Vent.ROOF);
        assertPoint(0, 32.1, 18.5, roof.center());
        assertPoint(9, 0, 3.5, roof.halfSize());
        assertPoint(0, 1, 0, roof.direction());
        var left = AdvancedGeneratorCells.vent(Vent.LEFT);
        var right = AdvancedGeneratorCells.vent(Vent.RIGHT);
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
                AdvancedGeneratorCells.toWorld(core, Direction.NORTH, 0, 32.1, 18.5));
    }

    @Test
    void fortyOutsideNeighboursAndNoneIsACell() {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            Set<BlockPos> cells = new HashSet<>();
            for (int cell = 0; cell < 16; cell++) {
                cells.add(AdvancedGeneratorCells.cellPos(core, facing, cell));
            }
            Set<BlockPos> outside = new HashSet<>();
            AdvancedGeneratorCells.forEachOutsideNeighbour(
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
