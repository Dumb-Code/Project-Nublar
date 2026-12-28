package net.dumbcode.projectnublar.incubator.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The constants of the egg models against their files, and the angle at which the claw closes on
 * each egg against the finger cubes of the Incubator model.
 *
 * <p>The grip is worked out in the plane in which the fingers open. A point there has its distance
 * out from the middle of the hand and its depth from the finger joints toward the tips. Each finger
 * is 3 px wide across that plane, wider than every egg, so a box that is clear in the plane is
 * clear. The claw is closed when the outer faces of the fingers touch the egg, because the texture
 * draws no other face. The fit rule closes it until the whole cubes touch.
 */
class EggShapesTest {
    private static final List<String> MODELS =
            List.of("round", "tall_3", "normal", "velociraptor", "tyrannosaurus");
    private static final double SCALE = 0.5;
    private static final double TOLERANCE = 1.0E-5;
    private static final double GRIP_DEPTH_PX = 1.5;
    private static final double ANGLE_TOLERANCE = 0.2;
    private static final double WIDEST_OPENING = 40;

    /** The part of a finger's cube that counts: its drawn outer face, or the whole of it. */
    private static final double FACE = 1.0E-6;

    private static final double WHOLE = 1;

    /** How far a finger may stay from the widest box of the egg that it holds. */
    private static final double FARTHEST_FINGER_PX = 1;

    private static JsonArray bones;

    /** The boxes of each egg model file at half size: half the width, the bottom and the top. */
    private static List<double[][]> eggFiles;

    @BeforeAll
    static void loadEggs() throws IOException {
        List<double[][]> eggs = new ArrayList<>();
        for (String model : MODELS) {
            JsonArray elements =
                    read("/assets/projectnublar/models/egg/" + model + ".json")
                            .getAsJsonArray("elements");
            double[][] boxes = new double[elements.size()][];
            for (int i = 0; i < boxes.length; i++) {
                JsonObject element = elements.get(i).getAsJsonObject();
                double width = value(element, "to", 0) - value(element, "from", 0);
                double bottom = value(element, "from", 1) * SCALE;
                double top = value(element, "to", 1) * SCALE;
                boxes[i] = new double[] {width / 2 * SCALE, bottom, top};
            }
            eggs.add(boxes);
        }
        eggFiles = List.copyOf(eggs);
    }

    @BeforeAll
    static void loadIncubator() throws IOException {
        bones =
                read("/assets/projectnublar/geckolib/models/block/incubator.geo.json")
                        .getAsJsonArray("minecraft:geometry")
                        .get(0)
                        .getAsJsonObject()
                        .getAsJsonArray("bones");
    }

    @Test
    void theBoxesAreTheShellBoxesOfTheFiveModelFilesAtHalfSize() throws IOException {
        assertEquals(MODELS.size(), EggShapes.COUNT);
        for (int shape = 0; shape < MODELS.size(); shape++) {
            String model = MODELS.get(shape);
            JsonArray elements =
                    read("/assets/projectnublar/models/egg/" + model + ".json")
                            .getAsJsonArray("elements");
            assertEquals(elements.size(), EggShapes.boxCount(shape), model);
            for (int i = 0; i < elements.size(); i++) {
                JsonObject element = elements.get(i).getAsJsonObject();
                double[] centreLine = {8, 0, 8};
                float[] box = box(shape, i);
                for (int axis = 0; axis < 3; axis++) {
                    double from = (value(element, "from", axis) - centreLine[axis]) * SCALE;
                    double to = (value(element, "to", axis) - centreLine[axis]) * SCALE;
                    String name = model + " box " + i + " axis " + axis;
                    assertEquals((from + to) / 2, box[axis], TOLERANCE, name);
                    assertEquals((to - from) / 2, box[axis + 3], TOLERANCE, name);
                }
            }
        }
    }

    @Test
    void theLengthsAndWidthsAreTheOnesOfThePlan() {
        double[] lengths = {3.2, 4.95, 5.05, 5.05, 6.3};
        double[] widths = {2.5, 2, 2.5, 2.5, 2};
        for (int shape = 0; shape < MODELS.size(); shape++) {
            assertEquals(lengths[shape], EggShapes.lengthPx(shape), TOLERANCE);
            assertEquals(widths[shape], EggShapes.widthPx(shape), TOLERANCE);
        }
    }

    @Test
    void eachModelPathHasItsIndexAndAnUnknownOneHasNone() {
        for (int shape = 0; shape < MODELS.size(); shape++) {
            assertEquals(shape, EggShapes.byModelPath(MODELS.get(shape)));
        }
        assertEquals(-1, EggShapes.byModelPath("round_stamp"));
    }

    @Test
    void eachGripAngleIsTheAngleAtWhichTheFingersTouchTheEgg() {
        double[] drawn = {-4.8, -9.6, -8.6, -8.6, -14.5};
        double[] planned = {23.3, 11.9, 15.9, 15.9, 7.9};
        for (int shape = 0; shape < MODELS.size(); shape++) {
            String model = MODELS.get(shape);
            double touch = touchDegrees(shape, FACE);
            assertEquals(drawn[shape], touch, ANGLE_TOLERANCE, model);
            assertEquals(touch, EggShapes.gripDegrees(shape), ANGLE_TOLERANCE, model);
            double wholeTouch = touchDegrees(shape, WHOLE);
            assertEquals(planned[shape], wholeTouch, ANGLE_TOLERANCE, model);
            assertEquals(wholeTouch, EggShapes.fitDegrees(shape), ANGLE_TOLERANCE, model);
        }
    }

    @Test
    void atTheGripAngleAFingerIsWithinATwentiethOfAPixelOfTheEggAndCutsNoBox() {
        for (int shape = 0; shape < MODELS.size(); shape++) {
            double drawn = fingerGap(shape, EggShapes.gripDegrees(shape), FACE);
            double whole = fingerGap(shape, EggShapes.fitDegrees(shape), WHOLE);
            for (double gap : new double[] {drawn, whole}) {
                assertTrue(gap >= 0, MODELS.get(shape) + " is cut by " + -gap + " px");
                assertTrue(gap <= 0.05, MODELS.get(shape) + " is " + gap + " px away");
            }
        }
    }

    /** The claw ends beside the widest box or, on an egg with a long top, a little above it. */
    @Test
    void theClosedClawIsAtMostOnePixelFromTheWidestBox() {
        for (int shape = 0; shape < MODELS.size(); shape++) {
            double[] widest = eggFiles.get(shape)[0];
            double length = 0;
            for (double[] box : eggFiles.get(shape)) {
                widest = box[0] > widest[0] ? box : widest;
                length = Math.max(length, box[2]);
            }
            double[][] egg = eggInHand(widest, length);
            float grip = EggShapes.gripDegrees(shape);
            for (double[][] finger :
                    List.of(
                            finger("RoboticHand5", -1, grip, FACE),
                            finger("RoboticHand6", 1, grip, FACE))) {
                double gap = gap(finger, egg);
                assertTrue(gap <= FARTHEST_FINGER_PX, MODELS.get(shape) + ": " + gap + " px");
            }
        }
    }

    /** The file mirrors x, so east is the low end of a cube on x and west is the high end. */
    @Test
    void theTextureDrawsOnlyTheOuterFaceOfEachFinger() throws IOException {
        BufferedImage texture;
        try (var stream =
                EggShapesTest.class.getResourceAsStream(
                        "/assets/projectnublar/textures/block/incubator.png")) {
            texture = ImageIO.read(Objects.requireNonNull(stream, "texture"));
        }
        assertEquals(List.of("east"), drawnFaces("RoboticHand5", texture));
        assertEquals(List.of("west"), drawnFaces("RoboticHand6", texture));
    }

    private static List<String> drawnFaces(String finger, BufferedImage texture) {
        JsonObject cube = bone(finger).getAsJsonArray("cubes").get(0).getAsJsonObject();
        List<String> drawn = new ArrayList<>();
        for (var face : cube.getAsJsonObject("uv").entrySet()) {
            if (isDrawn(face.getValue().getAsJsonObject(), texture)) {
                drawn.add(face.getKey());
            }
        }
        return drawn;
    }

    private static boolean isDrawn(JsonObject face, BufferedImage texture) {
        int width = (int) value(face, "uv_size", 0);
        int height = (int) value(face, "uv_size", 1);
        int left = (int) value(face, "uv", 0) + Math.min(0, width);
        int top = (int) value(face, "uv", 1) + Math.min(0, height);
        for (int x = left; x < left + Math.abs(width); x++) {
            for (int y = top; y < top + Math.abs(height); y++) {
                if (texture.getRGB(x, y) >>> 24 != 0) {
                    return true;
                }
            }
        }
        return false;
    }

    @Test
    void thePalmStaysOnePixelOrMoreFromTheEggsTop() {
        double fingerJoint = value(bone("RoboticHand5"), "pivot", 2);
        double palmDepth = Double.NEGATIVE_INFINITY;
        for (JsonElement cube : bone("RoboticHand4").getAsJsonArray("cubes")) {
            palmDepth =
                    Math.max(palmDepth, fingerJoint - value(cube.getAsJsonObject(), "origin", 2));
        }
        assertTrue(eggTopDepth() - palmDepth >= 1);
    }

    /** Halves the range between a cut and a clear opening. */
    private static double touchDegrees(int shape, double part) {
        double cut = -WIDEST_OPENING;
        double clear = WIDEST_OPENING;
        assertTrue(fingerGap(shape, cut, part) < 0);
        assertTrue(fingerGap(shape, clear, part) > 0);
        for (int i = 0; i < 40; i++) {
            double middle = (cut + clear) / 2;
            if (fingerGap(shape, middle, part) < 0) {
                cut = middle;
            } else {
                clear = middle;
            }
        }
        return clear;
    }

    /** Returns the smallest gap between a finger and a box of the egg; below 0 they cut. */
    private static double fingerGap(int shape, double openDegrees, double part) {
        double[][] left = finger("RoboticHand5", -1, openDegrees, part);
        double[][] right = finger("RoboticHand6", 1, openDegrees, part);
        double smallest = Double.MAX_VALUE;
        double length = 0;
        for (double[] box : eggFiles.get(shape)) {
            length = Math.max(length, box[2]);
        }
        for (double[] box : eggFiles.get(shape)) {
            double[][] egg = eggInHand(box, length);
            smallest = Math.min(smallest, Math.min(gap(left, egg), gap(right, egg)));
        }
        return smallest;
    }

    /**
     * Returns the corners of a finger that opens about its joint, in the plane of the fingers.
     *
     * @param part the part of its cube that counts, from the outer face on
     */
    private static double[][] finger(String name, int side, double openDegrees, double part) {
        JsonObject bone = bone(name);
        JsonObject cube = bone.getAsJsonArray("cubes").get(0).getAsJsonObject();
        double handMiddle = value(bone("RoboticHand4"), "pivot", 0);
        double jointOut = side * (value(bone, "pivot", 0) - handMiddle);
        double cos = Math.cos(Math.toRadians(openDegrees));
        double sin = Math.sin(Math.toRadians(openDegrees));
        int[][] ends = {{0, 0}, {1, 0}, {1, 1}, {0, 1}};
        double[][] corners = new double[ends.length][];
        for (int i = 0; i < ends.length; i++) {
            double width = value(cube, "size", 0);
            double outer = value(cube, "origin", 0) + (side > 0 ? width : 0);
            double x = outer - side * ends[i][0] * width * part;
            double z = value(cube, "origin", 2) + ends[i][1] * value(cube, "size", 2);
            double out = side * (x - handMiddle) - jointOut;
            double depth = value(bone, "pivot", 2) - z;
            corners[i] = new double[] {jointOut + out * cos + depth * sin, depth * cos - out * sin};
        }
        return corners;
    }

    /** Returns the corners of a box of the held egg, whose top end points at the palm. */
    private static double[][] eggInHand(double[] box, double eggLength) {
        double base = eggTopDepth() + eggLength;
        double near = base - box[2];
        double far = base - box[1];
        double half = box[0];
        return new double[][] {{-half, near}, {half, near}, {half, far}, {-half, far}};
    }

    /** Returns the depth of the egg's top end: 1.5 px before the tips of the closed fingers. */
    private static double eggTopDepth() {
        JsonObject finger = bone("RoboticHand5");
        JsonObject cube = finger.getAsJsonArray("cubes").get(0).getAsJsonObject();
        return value(finger, "pivot", 2) - value(cube, "origin", 2) - GRIP_DEPTH_PX;
    }

    /** Returns the widest gap between two rectangles along one of their sides (separating axes). */
    private static double gap(double[][] first, double[][] second) {
        double widest = Double.NEGATIVE_INFINITY;
        for (double[][] owner : List.of(first, second)) {
            for (int i = 0; i < 2; i++) {
                double x = owner[i + 1][0] - owner[i][0];
                double y = owner[i + 1][1] - owner[i][1];
                double length = Math.hypot(x, y);
                double[] a = reach(first, x / length, y / length);
                double[] b = reach(second, x / length, y / length);
                widest = Math.max(widest, Math.max(b[0] - a[1], a[0] - b[1]));
            }
        }
        return widest;
    }

    private static double[] reach(double[][] corners, double axisX, double axisY) {
        double low = Double.POSITIVE_INFINITY;
        double high = Double.NEGATIVE_INFINITY;
        for (double[] corner : corners) {
            double along = corner[0] * axisX + corner[1] * axisY;
            low = Math.min(low, along);
            high = Math.max(high, along);
        }
        return new double[] {low, high};
    }

    private static float[] box(int shape, int index) {
        float[] box = new float[6];
        EggShapes.box(shape, index, box);
        return box;
    }

    private static JsonObject bone(String name) {
        for (JsonElement bone : bones) {
            if (bone.getAsJsonObject().get("name").getAsString().equals(name)) {
                return bone.getAsJsonObject();
            }
        }
        throw new AssertionError("no bone " + name);
    }

    private static double value(JsonObject object, String key, int axis) {
        return object.getAsJsonArray(key).get(axis).getAsDouble();
    }

    private static JsonObject read(String path) throws IOException {
        try (var stream = EggShapesTest.class.getResourceAsStream(path)) {
            assertNotNull(stream, path);
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8))
                    .getAsJsonObject();
        }
    }
}
