package net.dumbcode.projectnublar.incubator.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The numbers of the arm and of the parts around it against the Incubator's model file. */
class ArmGeometryTest {
    private static final String MODEL =
            "/assets/projectnublar/geckolib/models/block/incubator.geo.json";
    private static final double TOLERANCE = 0.001;
    private static final int CORNERS = 8;

    private static JsonArray bones;

    @BeforeAll
    static void loadModel() throws IOException {
        try (var stream = ArmGeometryTest.class.getResourceAsStream(MODEL)) {
            assertNotNull(stream, MODEL);
            bones =
                    JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8))
                            .getAsJsonObject()
                            .getAsJsonArray("minecraft:geometry")
                            .get(0)
                            .getAsJsonObject()
                            .getAsJsonArray("bones");
        }
    }

    @Test
    void theConstantsAreThePivotsOfTheModelFile() {
        JsonObject turntable = bone("RoboticHand1");
        JsonObject upperArm = bone("RoboticHand2");
        JsonObject forearm = bone("RoboticHand3");
        JsonObject hand = bone("RoboticHand4");
        double axisZ = value(turntable, "pivot", 2);
        double wristZ = value(hand, "pivot", 2);

        assertEquals(value(turntable, "pivot", 0), ArmGeometry.AXIS_X, TOLERANCE);
        assertEquals(axisZ, ArmGeometry.AXIS_Z, TOLERANCE);
        assertEquals(axisZ - value(upperArm, "pivot", 2), ArmGeometry.SHOULDER_OUT, TOLERANCE);
        assertEquals(value(upperArm, "pivot", 1), ArmGeometry.SHOULDER_Y, TOLERANCE);
        assertEquals(
                value(forearm, "pivot", 1) - value(upperArm, "pivot", 1),
                ArmGeometry.UPPER_PX,
                TOLERANCE);
        assertEquals(value(forearm, "pivot", 2) - wristZ, ArmGeometry.FORE_PX, TOLERANCE);
        for (String finger : List.of("RoboticHand5", "RoboticHand6")) {
            double tipZ = value(cubes(finger).getFirst(), "origin", 2);
            assertEquals(wristZ - tipZ, ArmGeometry.HAND_PX, TOLERANCE, finger);
        }

        assertEquals(value(hand, "pivot", 0), HandPose.REST.x(), TOLERANCE);
        assertEquals(value(hand, "pivot", 1), HandPose.REST.y(), TOLERANCE);
        assertEquals(wristZ, HandPose.REST.z(), TOLERANCE);
    }

    @Test
    void theArmBoxesAreTheCubesOfTheModelFile() {
        List<Integer> cubeCounts = List.of(1, 4, 2, 1, 1);
        assertEquals(cubeCounts.size(), ArmGeometry.ARM.size());
        for (int i = 0; i < cubeCounts.size(); i++) {
            ArmGeometry.Bone bone = ArmGeometry.ARM.get(i);
            assertEquals("RoboticHand" + (i + 2), bone.name());
            JsonObject file = bone(bone.name());
            assertEquals(value(file, "pivot", 0), bone.pivotX(), TOLERANCE, bone.name());
            assertEquals(value(file, "pivot", 1), bone.pivotY(), TOLERANCE, bone.name());
            assertEquals(value(file, "pivot", 2), bone.pivotZ(), TOLERANCE, bone.name());
            assertEquals(cubeCounts.get(i), bone.cubes().size(), bone.name());
            assertCubes(cubes(bone.name()), bone.cubes(), bone.name());
        }
    }

    @Test
    void theStaticBoxesAreTheTrayTheBeddingTheButtonAndTheLid() {
        // The leaf strips of the bedding are no obstacle, so the nest gives three cubes only.
        List<JsonObject> nest = cubes("nest");
        assertCubes(nest.subList(0, 1), List.of(ArmGeometry.TRAY), "tray");
        assertCubes(nest.subList(1, nest.size()), ArmGeometry.BUTTON, "button");
        assertCubes(cubes("arm_base"), ArmGeometry.ARM_BASE, "arm_base");
        assertCubes(cubes("cover"), ArmGeometry.LID, "cover");
        assertEquals(10, ArmClearance.obstacles.size());
    }

    /** A turn with the wrong sign would turn the button to the back and the brace up. */
    @Test
    void aTurnedCubeTurnsTheWayTheModelShowsIt() {
        ArmClearance.Boxes button = ArmClearance.Boxes.of(ArmGeometry.BUTTON);
        double back = button.corner(0, 0, 2);
        double front = button.corner(0, 2, 2);
        assertTrue(front < back, "The top of the button faces the front of the machine.");

        ArmClearance.Boxes base = ArmClearance.Boxes.of(ArmGeometry.ARM_BASE);
        for (int corner = 0; corner < CORNERS; corner++) {
            assertTrue(base.corner(2, corner, 1) <= 18 + TOLERANCE, "The brace goes down.");
        }
    }

    @Test
    void theEggBoxesAreTheOnesOfTheEggShapes() {
        assertEquals(EggShapes.COUNT, ArmGeometry.EGGS.size());
        for (int shape = 0; shape < EggShapes.COUNT; shape++) {
            List<ArmGeometry.Cube> cubes = ArmGeometry.EGGS.get(shape);
            assertEquals(4, cubes.size());
            double top = 0;
            for (ArmGeometry.Cube cube : cubes) {
                top = Math.max(top, cube.y() + cube.halfY());
            }
            assertEquals(EggShapes.lengthPx(shape), top, TOLERANCE);
        }
    }

    private static void assertCubes(
            List<JsonObject> file, List<ArmGeometry.Cube> cubes, String name) {
        assertEquals(file.size(), cubes.size(), name);
        ArmClearance.Boxes boxes = ArmClearance.Boxes.of(cubes);
        for (int i = 0; i < cubes.size(); i++) {
            for (int corner = 0; corner < CORNERS; corner++) {
                double[] expected = corner(file.get(i), corner);
                String place = name + " cube " + i + " corner " + corner;
                for (int axis = 0; axis < 3; axis++) {
                    assertEquals(expected[axis], boxes.corner(i, corner, axis), TOLERANCE, place);
                }
            }
        }
    }

    /** Returns a corner of a file cube: bit 0 is the far end on x, bit 1 on y, bit 2 on z. */
    private static double[] corner(JsonObject cube, int corner) {
        double[] point = new double[3];
        for (int axis = 0; axis < 3; axis++) {
            boolean far = ((corner >> axis) & 1) == 1;
            point[axis] = value(cube, "origin", axis) + (far ? value(cube, "size", axis) : 0);
        }
        if (cube.has("rotation")) {
            assertEquals(0, value(cube, "rotation", 1), "a turn about y");
            turn(point, cube, 0, 2, 1);
            turn(point, cube, 2, 1, 0);
        }
        return point;
    }

    /** Turns a point about one axis. A positive angle moves it from one axis to the other. */
    private static void turn(double[] point, JsonObject cube, int axis, int from, int to) {
        double angle = Math.toRadians(value(cube, "rotation", axis));
        double first = point[from] - value(cube, "pivot", from);
        double second = point[to] - value(cube, "pivot", to);
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        point[from] = value(cube, "pivot", from) + first * cos - second * sin;
        point[to] = value(cube, "pivot", to) + second * cos + first * sin;
    }

    private static JsonObject bone(String name) {
        for (JsonElement bone : bones) {
            if (bone.getAsJsonObject().get("name").getAsString().equals(name)) {
                return bone.getAsJsonObject();
            }
        }
        throw new AssertionError("no bone " + name);
    }

    private static List<JsonObject> cubes(String bone) {
        return bone(bone).getAsJsonArray("cubes").asList().stream()
                .map(JsonElement::getAsJsonObject)
                .toList();
    }

    private static double value(JsonObject object, String key, int axis) {
        return object.getAsJsonArray(key).get(axis).getAsDouble();
    }
}
