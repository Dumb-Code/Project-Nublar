package net.dumbcode.projectnublar.block.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.unimi.dsi.fastutil.doubles.DoubleList;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.machine.MachineDefinition;
import net.dumbcode.projectnublar.machine.MachineShapes;
import net.dumbcode.projectnublar.machine.layout.SlotRole;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Checks the outline, the glass, the part order and the slot contract of the Incubator. */
class IncubatorMachineTest {
    private static final MachineDefinition DEFINITION = IncubatorMachine.DEFINITION;
    private static final String MODEL =
            "/assets/projectnublar/geckolib/models/block/incubator.geo.json";

    /** A tenth of a texture pixel, in blocks. */
    private static final double TENTH_PIXEL = 1.0 / 160.0;

    private static final int MAX_GRID_POINTS = 3600;
    private static final double TOLERANCE = 1.0e-6;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    private static VoxelShape wholeMachine() {
        return new MachineShapes(DEFINITION)
                .cellShape(DEFINITION.fullPartsMask(), Direction.NORTH, 0);
    }

    @Test
    void theOutlineGridStaysWithinItsBudget() {
        VoxelShape shape = wholeMachine();
        int x = shape.getCoords(Direction.Axis.X).size();
        int y = shape.getCoords(Direction.Axis.Y).size();
        int z = shape.getCoords(Direction.Axis.Z).size();
        int points = x * y * z;
        assertTrue(
                points <= MAX_GRID_POINTS,
                String.format(
                        Locale.ROOT,
                        "the outline grid is %d x %d x %d = %d points, more than %d",
                        x,
                        y,
                        z,
                        points,
                        MAX_GRID_POINTS));
    }

    @Test
    void noTwoOutlinePlanesAreCloserThanATenthOfAPixel() {
        VoxelShape shape = wholeMachine();
        for (Direction.Axis axis : Direction.Axis.values()) {
            DoubleList coords = shape.getCoords(axis);
            for (int i = 1; i < coords.size(); i++) {
                double gap = coords.getDouble(i) - coords.getDouble(i - 1);
                assertTrue(
                        gap >= TENTH_PIXEL,
                        String.format(
                                Locale.ROOT,
                                "the %s planes %s and %s are %.3f px apart",
                                axis,
                                coords.getDouble(i - 1),
                                coords.getDouble(i),
                                gap * 16.0));
            }
        }
    }

    @Test
    void eachPartShapeHasItsBoxes() {
        checkPart(
                0,
                List.of(
                        Shapes.box(-1, 0, -0.0625, 0, 0.0625, 1.0625),
                        Shapes.box(-0.9375, 0.0625, 0.0625, -0.0625, 1.0625, 0.9375)));
        checkPart(
                1,
                List.of(
                        Shapes.box(-1.125, 1.0625, -0.125, 0.125, 1.1875, 1.125),
                        Shapes.box(-1.0625, 1, -0.3125, -0.75, 1.1875, -0.125)));
        checkPart(
                2,
                List.of(
                        Shapes.box(-1.125, 1.1875, -0.125, 0.125, 1.5625, 1.125),
                        Shapes.box(-1.0625, 1.5625, -0.0625, 0.0625, 1.8125, 1.0625),
                        Shapes.box(-0.8125, 1.8125, 0.1875, -0.1875, 1.9375, 0.8125)));
        checkPart(
                3,
                List.of(
                        Shapes.box(-0.0625, 0, 0.25, 0.8125, 0.25, 0.75),
                        Shapes.box(0.4375, 0.25, 0.3125, 0.75, 1.1875, 0.6875),
                        Shapes.box(0.125, 0.25, 0.3125, 0.4375, 0.5625, 0.6875),
                        Shapes.box(0.3125, 0.5625, 0.3125, 0.4375, 1, 0.6875),
                        Shapes.box(0.4375, 0.5625, 0.0625, 0.75, 1.0625, 0.3125)));
        checkPart(
                4,
                List.of(
                        Shapes.box(0.4375, 1.1875, 0.25, 0.75, 1.4375, 0.875),
                        Shapes.box(0.5, 1.4375, 0.25, 0.6875, 2, 0.5),
                        Shapes.box(0.5, 1.875, 0, 0.6875, 2, 0.25)));
    }

    private static void checkPart(int index, List<VoxelShape> boxes) {
        // Vanilla can merge adjoining boxes. Compare the volume of the entire union.
        assertEquals(boxes.size(), IncubatorMachine.boxes(index).size());
        VoxelShape expected = boxes.stream().reduce(Shapes::or).orElseThrow();
        VoxelShape actual = DEFINITION.parts().get(index).shape();
        assertFalse(Shapes.joinIsNotEmpty(expected, actual, BooleanOp.NOT_SAME), "part " + index);
    }

    @Test
    void aPointOnACubeOfEachBoneMapsIntoItsPartsShape() throws IOException {
        JsonArray bones = bones();
        checkCubeCentre(bones, 1, "nest", 0, new Vec3(-0.5, 1.125, 0.5));
        checkCubeCentre(bones, 2, "cover", 0, new Vec3(-0.5, 1.375, 0.5));
        checkCubeCentre(bones, 3, "arm_base", 1, new Vec3(0.59375, 0.6875, 0.5));
        checkCubeCentre(bones, 4, "RoboticHand1", 0, new Vec3(0.59375, 1.3125, 0.59375));
    }

    /** The third cube of the arm base leans by 70 degrees, so its own box in the file is empty. */
    @Test
    void theBoxesOfTheBraceFollowTheTurnedCube() throws IOException {
        JsonObject brace = cube(bones(), "arm_base", 2);
        JsonArray pivot = brace.getAsJsonArray("pivot");
        double angle = Math.toRadians(brace.getAsJsonArray("rotation").get(2).getAsDouble());
        assertEquals(70, Math.toDegrees(angle), TOLERANCE);
        VoxelShape shape = DEFINITION.parts().get(3).shape();
        // Along the brace, on its middle line: 5, 7.5 and 12.5 of its 15 pixels.
        for (double along : List.of(5.0, 7.5, 12.5)) {
            double x = along * Math.cos(angle) - 2.5 * Math.sin(angle);
            double y = -along * Math.sin(angle) - 2.5 * Math.cos(angle);
            Vec3 local = local(pivot.get(0).getAsDouble() + x, pivot.get(1).getAsDouble() + y, 0);
            assertTrue(holds(shape, local), "no box at " + along + " px of the brace, " + local);
        }
    }

    @Test
    void theOutlineHoldsTheScreenPlate() throws IOException {
        JsonObject plate = cube(bones(), "arm_base", 4);
        JsonArray origin = plate.getAsJsonArray("origin");
        JsonArray size = plate.getAsJsonArray("size");
        JsonArray pivot = plate.getAsJsonArray("pivot");
        double angle = Math.toRadians(plate.getAsJsonArray("rotation").get(0).getAsDouble());
        assertEquals(-17.5, Math.toDegrees(angle), TOLERANCE);
        double pivotY = pivot.get(1).getAsDouble();
        double pivotZ = pivot.get(2).getAsDouble();
        VoxelShape shape = DEFINITION.parts().get(IncubatorMachine.ARM_BASE).shape();
        // AABB.contains excludes the high face. Sample just inside each corner.
        for (int corner = 0; corner < 8; corner++) {
            double[] point = new double[3];
            for (int axis = 0; axis < 3; axis++) {
                double width = size.get(axis).getAsDouble();
                double inset = (corner & (1 << axis)) == 0 ? TOLERANCE : width - TOLERANCE;
                point[axis] = origin.get(axis).getAsDouble() + inset;
            }
            double up = point[1] - pivotY;
            double back = point[2] - pivotZ;
            Vec3 at =
                    local(
                            point[0],
                            pivotY + up * Math.cos(angle) + back * Math.sin(angle),
                            pivotZ + back * Math.cos(angle) - up * Math.sin(angle));
            assertTrue(holds(shape, at), "screen corner " + corner + " at " + at);
        }
    }

    private static JsonArray bones() throws IOException {
        try (var stream = IncubatorMachineTest.class.getResourceAsStream(MODEL)) {
            assertNotNull(stream, MODEL);
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8))
                    .getAsJsonObject()
                    .getAsJsonArray("minecraft:geometry")
                    .get(0)
                    .getAsJsonObject()
                    .getAsJsonArray("bones");
        }
    }

    private static JsonObject cube(JsonArray bones, String bone, int index) {
        for (JsonElement element : bones) {
            JsonObject candidate = element.getAsJsonObject();
            if (candidate.get("name").getAsString().equals(bone)) {
                return candidate.getAsJsonArray("cubes").get(index).getAsJsonObject();
            }
        }
        throw new AssertionError("no bone " + bone);
    }

    private static void checkCubeCentre(
            JsonArray bones, int part, String bone, int index, Vec3 expected) {
        JsonObject cube = cube(bones, bone, index);
        JsonArray origin = cube.getAsJsonArray("origin");
        JsonArray size = cube.getAsJsonArray("size");
        double[] centre = new double[3];
        for (int i = 0; i < 3; i++) {
            centre[i] = origin.get(i).getAsDouble() + size.get(i).getAsDouble() / 2;
        }
        Vec3 local = local(centre[0], centre[1], centre[2]);
        assertTrue(local.distanceTo(expected) < TOLERANCE, bone + " is at " + local);
        assertTrue(holds(DEFINITION.parts().get(part).shape(), local), bone + " has no box");
    }

    /** Maps a model pixel into north-facing master blocks. */
    private static Vec3 local(double modelX, double modelY, double modelZ) {
        return new Vec3((8 - modelX) / 16, modelY / 16, (modelZ + 8) / 16);
    }

    private static boolean holds(VoxelShape shape, Vec3 point) {
        return shape.toAabbs().stream().anyMatch(box -> box.contains(point));
    }

    @Test
    void aRayThroughTheRestingForearmInsideTheMasterColumnHitsTheShape() {
        VoxelShape shape = wholeMachine();
        // The model point (-1.5, 31.5, -6).
        Vec3 forearm = new Vec3(0.59375, 1.96875, 0.125);
        BlockHitResult side = shape.clip(forearm.add(2, 0, 0), forearm, BlockPos.ZERO);
        assertNotNull(side, "the ray from the side misses");
        assertEquals(Direction.EAST, side.getDirection());
        assertEquals(0.6875, side.getLocation().x, TOLERANCE);
        BlockHitResult above = shape.clip(forearm.add(0, 2, 0), forearm, BlockPos.ZERO);
        assertNotNull(above, "the ray from above misses");
        assertEquals(Direction.UP, above.getDirection());
        assertEquals(2, above.getLocation().y, TOLERANCE);
    }

    @Test
    void eachPartNeedsThePartBeforeIt() {
        int[] requires = {0, 0b1, 0b10, 0b100, 0b1000};
        String[] bones = {"body", "nest", "cover", "arm_base", "RoboticHand1"};
        assertEquals(5, DEFINITION.parts().size());
        for (int i = 0; i < 5; i++) {
            assertEquals(requires[i], DEFINITION.parts().get(i).requiresMask(), "part " + i);
            assertEquals(bones[i], DEFINITION.parts().get(i).bone(), "part " + i);
        }
    }

    @Test
    void aPointOnTheDomeIsGlassAndAPointOnTheCapIsBody() {
        assertTrue(
                IncubatorMachine.isGlass(new Vec3(-0.5, 1.4, -0.125)), "front of the lower dome");
        assertTrue(IncubatorMachine.isGlass(new Vec3(-1.125, 1.4, 0.5)), "side of the lower dome");
        assertTrue(
                IncubatorMachine.isGlass(new Vec3(-0.5, 1.7, -0.0625)), "front of the upper dome");
        assertTrue(IncubatorMachine.isGlass(new Vec3(-1, 1.8125, 0)), "top of the upper dome");
        assertFalse(IncubatorMachine.isGlass(new Vec3(-0.5, 1.9375, 0.5)), "top of the cap");
        assertFalse(IncubatorMachine.isGlass(new Vec3(-0.8125, 1.9, 0.5)), "side of the cap");
        assertFalse(IncubatorMachine.isGlass(new Vec3(-0.5, 0.5, 0.0625)), "pedestal");
        assertFalse(IncubatorMachine.isGlass(new Vec3(-0.5, 1.125, -0.125)), "tray");
        assertFalse(IncubatorMachine.isGlass(new Vec3(0.75, 0.7, 0.5)), "arm base");
        assertFalse(IncubatorMachine.isGlass(new Vec3(0.6, 1.95, 0)), "arm");
    }

    @Test
    void theGlassBoxesLieOnTheOutsideOfTheLidShape() {
        VoxelShape lid = DEFINITION.parts().get(2).shape();
        checkSurface(lid, new Vec3(-0.5, 1.4, -0.125), new Vec3(0, 0, 0.001));
        checkSurface(lid, new Vec3(-0.5, 1.4, 1.125), new Vec3(0, 0, -0.001));
        checkSurface(lid, new Vec3(-1.125, 1.4, 0.5), new Vec3(0.001, 0, 0));
        checkSurface(lid, new Vec3(0.125, 1.4, 0.5), new Vec3(-0.001, 0, 0));
        checkSurface(lid, new Vec3(-0.5, 1.7, -0.0625), new Vec3(0, 0, 0.001));
        checkSurface(lid, new Vec3(0.0625, 1.7, 0.5), new Vec3(-0.001, 0, 0));
        checkSurface(lid, new Vec3(-1, 1.8125, 0), new Vec3(0, -0.001, 0));
    }

    private static void checkSurface(VoxelShape lid, Vec3 face, Vec3 inward) {
        assertTrue(IncubatorMachine.isGlass(face), "no glass at " + face);
        assertTrue(holds(lid, face.add(inward)), "no lid behind " + face);
        assertFalse(holds(lid, face.subtract(inward)), "more lid in front of " + face);
    }

    @Test
    void theLayoutHasItsTwelveSlotsAtTheirPlaces() {
        var layout = IncubatorMachine.LAYOUT;
        assertEquals(176, layout.width());
        assertEquals(222, layout.height());
        assertEquals(8, layout.inventoryX());
        assertEquals(140, layout.inventoryY());
        assertEquals(12, layout.slots().size());
        for (int i = 0; i < 9; i++) {
            var egg = layout.slots().get(i);
            assertEquals(SlotRole.STORAGE, egg.role(), "slot " + i);
            assertEquals(9, egg.x(), "slot " + i);
            assertEquals(9, egg.y(), "slot " + i);
            assertEquals(0, egg.sideMask(), "slot " + i);
        }
        int[] x = {7, 128, 148};
        int[] y = {110, 109, 109};
        SlotRole[] roles = {SlotRole.INPUT, SlotRole.ENVIRONMENT, SlotRole.ENVIRONMENT};
        for (int i = 0; i < 3; i++) {
            var slot = layout.slots().get(9 + i);
            assertEquals(x[i], slot.x(), "slot " + (9 + i));
            assertEquals(y[i], slot.y(), "slot " + (9 + i));
            assertEquals(roles[i], slot.role(), "slot " + (9 + i));
        }
        assertEquals(0b111111, layout.slots().get(9).sideMask(), "sides of the plant matter slot");
        assertEquals(0, layout.slots().get(10).sideMask(), "sides of the bulb slot");
        assertEquals(0, layout.slots().get(11).sideMask(), "sides of the container slot");
    }

    @Test
    void entryIHasIndexI() {
        var slots = IncubatorMachine.LAYOUT.slots();
        for (int i = 0; i < slots.size(); i++) {
            assertEquals(i, slots.get(i).index());
        }
    }
}
