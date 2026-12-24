package net.dumbcode.projectnublar.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.client.processor.ProcessorScreens;
import org.joml.Matrix4d;
import org.joml.Matrix4f;
import org.joml.Vector3d;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

/** Checks the model faces in pixels, before the renderer divides lengths by sixteen. */
class ModelFaultsTest {
    private static final double EPSILON = 1e-6;
    private static final String PROCESSOR = "block/processor";
    private static final String INCUBATOR = "block/incubator";
    private static final String GENERATOR = "block/large_generator";
    private static final String RAPTOR = "entity/velociraptor";
    private static final String TRICERATOPS = "entity/triceratops";
    private static final String GALLIMIMUS = "entity/gallimimus";

    @Test
    void theLooseSpoutBelongsToTheDiamondTanks() throws IOException {
        var model = bones(PROCESSOR);
        var spout = JsonParser.parseString("[6,4,0.025]");
        var origin = JsonParser.parseString("[17.5,10,12.975]");
        int found = 0;
        for (var bone : model.entrySet()) {
            for (var cube : cubes(bone.getValue())) {
                if (spout.equals(cube.get("size"))) {
                    assertFalse(bone.getKey().equals("base"), cube::toString);
                    if (origin.equals(cube.get("origin"))) {
                        assertEquals("diamond_tanks", bone.getKey());
                        found++;
                    }
                }
            }
        }
        assertEquals(1, found);
    }

    @Test
    void theLeftPaperCoversTheFossilAndClearsTheFrame() throws IOException {
        var model = bones(PROCESSOR);
        var body = cubes(model.get("body"));
        var fossil = body.get(5);
        Box face = box(fossil);
        var north = fossil.getAsJsonObject("uv").getAsJsonObject("north");
        assertEquals(JsonParser.parseString("[83,76]"), north.get("uv"));
        assertEquals(JsonParser.parseString("[10,8]"), north.get("uv_size"));
        assertEquals(JsonParser.parseString("[10,0,0]"), fossil.get("rotation"));
        var pose = new Matrix4f();
        ProcessorScreens.fitLeftPaper(pose);
        var start = pose.transformPosition(new Vector3f());
        var end = pose.transformPosition(new Vector3f(10, 8, 0));
        double front = face.z - 0.01;
        Box paper =
                new Box(
                        face.x + start.x,
                        face.top - end.y,
                        front,
                        face.x + end.x,
                        face.top - start.y,
                        front);
        assertTrue(paper.covers(face, 0.04));
        assertEquals(10.08, paper.right - paper.x, EPSILON);
        assertEquals(8.08, paper.top - paper.y, EPSILON);

        // The frame is part of the hull. Check the tilted paper against its outer edges.
        Box hull = box(body.getFirst());
        double angle = Math.toRadians(10);
        double pivot = value(fossil, "pivot", 1);
        double depth = value(fossil, "pivot", 2);
        double offset = pivot + (front - depth) * Math.sin(angle);
        double bottom = offset + (paper.y - pivot) * Math.cos(angle);
        double top = offset + (paper.top - pivot) * Math.cos(angle);
        double far = depth + (front - depth) * Math.cos(angle) - (paper.y - pivot) * Math.sin(angle);
        Box projected = new Box(paper.x, bottom, front, paper.right, top, far);
        assertTrue(hull.covers(projected, 0));
        for (var bone : model.values()) {
            for (var cube : cubes(bone)) {
                Box part = box(cube);
                if (part.overlaps(projected)) {
                    if (cube.has("rotation")) {
                        assertEquals(fossil.get("rotation"), cube.get("rotation"));
                        assertEquals(fossil.get("pivot"), cube.get("pivot"));
                        assertTrue(part.z > front, cube::toString);
                    } else {
                        assertTrue(part.z > far, cube::toString);
                    }
                }
            }
        }
    }

    @Test
    void bothSidesOfTheForearmClearTheUpperArm() throws IOException {
        var model = bones(INCUBATOR);
        Box upper = first(model, "RoboticHand2");
        Box shaft = box(cubes(model.get("RoboticHand3")).get(3));
        // The elbow turns only around X. Both distances stay constant as it bends.
        assertEquals(0.02, shaft.x - upper.x, EPSILON);
        assertEquals(0.02, upper.right - shaft.right, EPSILON);
    }

    @Test
    void noCubeCoversTheRearStatusLight() throws IOException {
        var model = bones(GENERATOR);
        var lamp = cubes(model.get("light_status_rear")).getFirst();
        assertTrue(lamp.getAsJsonObject("uv").has("south"));
        Box light = box(lamp);
        assertEquals(-6, light.x, EPSILON);
        assertEquals(-5, light.right, EPSILON);
        assertEquals(14, light.y, EPSILON);
        assertEquals(15, light.top, EPSILON);
        for (var bone : model.values()) {
            for (var cube : cubes(bone)) {
                Box part = box(cube);
                if (cube == lamp || part.right <= light.x || part.x >= light.right) {
                    continue;
                }
                // All tilted parts turn about X and lie outside the light's X interval.
                assertFalse(cube.has("rotation"), cube::toString);
                if (part.overlaps(light)) {
                    assertTrue(part.rear < light.z - EPSILON, cube::toString);
                }
            }
        }
    }

    @Test
    void allThreeBarsHaveBackingEvenWhenEmpty() throws IOException {
        var model = bones(GENERATOR);
        var door = cubes(model.get("door_rear"));
        var names = List.of("stored", "output", "fuel");
        for (int i = 0; i < names.size(); i++) {
            Box panel = box(door.get(5 + 6 * i));
            var backing = door.get(6 + 6 * i);
            Box plate = box(backing);
            assertTrue(backing.getAsJsonObject("uv").has("south"));
            assertEquals(plate.z, plate.rear, EPSILON);
            Box bar = first(model, "meter_" + names.get(i));
            // The clear texels are the rightmost model pixel, from 0.5 to 4 px up.
            Box slot =
                    new Box(
                            panel.right - 1,
                            panel.y + 0.5,
                            panel.z,
                            panel.right,
                            panel.y + 4,
                            panel.z);
            assertTrue(bar.covers(slot, 0), names.get(i));
            assertTrue(plate.z > box(door.getFirst()).rear);
            assertTrue(plate.z < bar.z && bar.z < panel.z);
            // The frame hides the extra width at the open ends of the slots.
            Box rim = box(door.get(1 + 6 * i));
            assertTrue(plate.covers(panel, 0), names.get(i));
            assertEquals(panel.x, plate.x, EPSILON);
            assertEquals(panel.right + 0.3, plate.right, EPSILON);
            assertEquals(panel.y, plate.y, EPSILON);
            assertEquals(panel.top, plate.top, EPSILON);
            assertEquals(panel.right, rim.x, EPSILON);
            assertTrue(plate.right < rim.right && rim.z < plate.z && plate.z < rim.rear);
            for (var bone : model.values()) {
                for (var cube : cubes(bone)) {
                    Box part = box(cube);
                    if (cube != backing && part.overlaps(plate)) {
                        assertTrue(Math.abs(part.z - plate.z) > EPSILON, cube::toString);
                        assertTrue(Math.abs(part.rear - plate.z) > EPSILON, cube::toString);
                    }
                }
            }
            if (i == 1) {
                Box overload = first(model, "meter_output_overload");
                assertTrue(overload.covers(slot, 0));
                assertEquals(bar.z, overload.z + 0.28, EPSILON);
            }
        }
    }

    @Test
    void theCheeksAndLowerTeethHaveSeparateInnerFaces() throws IOException {
        var model = bones(RAPTOR);
        for (String side : List.of("Left", "Right")) {
            Box cheek = first(model, "cheek" + side);
            assertEquals(0.02, cheek.right - cheek.x, EPSILON, side);
            Box teeth = first(model, "teethLower" + side + "1");
            assertEquals(0.02, first(model, "jawLower2").top - teeth.y, EPSILON, side);
            assertEquals(0.02, teeth.z - first(model, "jawLower2").z, EPSILON, side);
            assertEquals(31.172_97, teeth.top, EPSILON, side);
        }
        assertEquals(2.601_97, first(model, "cheekLeft").right, EPSILON);
        assertEquals(-2.598_07, first(model, "cheekRight").x, EPSILON);
    }

    @Test
    void theFrillSheetsStartInsideTheFrill() throws IOException {
        var model = bones(TRICERATOPS);
        checkJoin(model, "frillSheet1", "frillMiddleBack", 46.331_08);
        checkJoin(model, "frillSpikeSheetLeft1", "frillLeft1", 45.531_08);
        checkJoin(model, "frillSpikeSheetLeft2", "frillLeft2", 44.931_08);
        checkJoin(model, "frillSpikeSheetRight2", "frillRight2", 44.931_08);
    }

    private static void checkJoin(
            Map<String, JsonObject> model, String sheet, String base, double tip) {
        assertEquals(base, model.get(sheet).get("parent").getAsString());
        assertFalse(model.get(sheet).has("rotation"));
        Box edge = first(model, sheet);
        Box support = first(model, base);
        assertEquals(0.02, support.top - edge.y, EPSILON, sheet);
        assertTrue(Math.abs(support.x - edge.x) >= 0.02 - EPSILON, sheet);
        assertTrue(Math.abs(support.right - edge.right) >= 0.02 - EPSILON, sheet);
        assertEquals(tip, edge.top, EPSILON, sheet);
    }

    @Test
    void theUndertailStaysBelowTheTailTopAtEveryRunKey() throws IOException {
        var model = bones(GALLIMIMUS);
        var run =
                read("animations/entity/gallimimus.animation.json")
                        .getAsJsonObject("animations")
                        .getAsJsonObject("run")
                        .getAsJsonObject("bones");
        var times = run.getAsJsonObject("hips").getAsJsonObject("rotation").keySet();
        assertEquals(20, times.size());
        for (var bone : run.entrySet()) {
            for (var channel : bone.getValue().getAsJsonObject().entrySet()) {
                assertTrue(times.containsAll(channel.getValue().getAsJsonObject().keySet()));
            }
        }
        double top = first(model, "tail1").top;
        List<String> above = new ArrayList<>();
        for (String time : times) {
            Matrix4d relative =
                    pose(model, run, "tail1", time).invert().mul(pose(model, run, "undertail", time));
            for (var cube : cubes(model.get("undertail"))) {
                Box part = box(cube);
                for (double x : new double[] {part.x, part.right}) {
                    var corner = new Vector3d(x, part.top, part.rear);
                    if (relative.transformPosition(corner).y >= top) {
                        above.add(time + " s at " + corner);
                    }
                }
            }
        }
        assertTrue(above.isEmpty(), above::toString);
    }

    // In file coordinates GeckoLib's X mirror reverses the Y and Z turns.
    private static Matrix4d pose(
            Map<String, JsonObject> model, JsonObject run, String name, String time) {
        JsonObject bone = model.get(name);
        Matrix4d parent =
                bone.has("parent")
                        ? pose(model, run, bone.get("parent").getAsString(), time)
                        : new Matrix4d();
        JsonObject keys = run.getAsJsonObject(name);
        Vector3d pivot = vector(bone, "pivot");
        Vector3d angles = key(keys, "rotation", time);
        if (bone.has("rotation")) {
            angles.add(vector(bone, "rotation"));
        }
        return parent.translate(key(keys, "position", time))
                .translate(pivot)
                .rotateZYX(
                        Math.toRadians(-angles.z),
                        Math.toRadians(angles.y),
                        Math.toRadians(-angles.x))
                .scale(key(keys, "scale", time))
                .translate(-pivot.x, -pivot.y, -pivot.z);
    }

    private static Vector3d key(JsonObject keys, String channel, String time) {
        JsonObject track = keys.getAsJsonObject(channel);
        if (!track.has(time)) {
            // Only constant tracks omit intermediate keys in this clip.
            assertEquals(2, track.size(), channel);
            assertEquals(track.get("0.0"), track.get("0.79"), channel);
            return vector(track.getAsJsonObject("0.0"), "vector");
        }
        JsonObject frame = track.getAsJsonObject(time);
        if (frame.has("pre")) {
            assertEquals(frame.get("pre"), frame.get("post"), time);
        }
        return vector(frame.has("post") ? frame.getAsJsonObject("post") : frame, "vector");
    }

    private static Vector3d vector(JsonObject object, String field) {
        return new Vector3d(
                value(object, field, 0), value(object, field, 1), value(object, field, 2));
    }

    @Test
    void noPivotOfADinosaurChanged() throws IOException, NoSuchAlgorithmException {
        checkRig(RAPTOR, "bac871ef30b96a6483fd31fbd612cda607e2109711b2d2f3eca542ebf568dfcd");
        checkRig(TRICERATOPS, "bda93c6060f51ca176c50050516098724b255a1ee8acabc614d5b9ebf6ab3a62");
        checkRig(GALLIMIMUS, "181e2745b91cfd1c27fe0872d8cfeb060880e3ba9c37d496154ea93f1ed304a7");
    }

    private static void checkRig(String name, String expected)
            throws IOException, NoSuchAlgorithmException {
        List<String> rows = new ArrayList<>();
        for (var entry : bones(name).entrySet()) {
            JsonObject bone = entry.getValue();
            String parent = bone.has("parent") ? bone.get("parent").getAsString() : "";
            String angles = bone.get("pivot") + ":" + bone.get("rotation");
            rows.add(entry.getKey() + ":" + parent + ":" + angles);
            for (var cube : cubes(bone)) {
                assertFalse(cube.has("pivot") || cube.has("rotation"), entry.getKey());
            }
        }
        assertEquals(expected, digest(rows), name);
    }

    @Test
    void noTextureAreaChanged() throws IOException, NoSuchAlgorithmException {
        checkTexture(
                PROCESSOR,
                128,
                "0817d7b8c59dc12aea8431a38ddc188af127c7b0daeefbaf9e3afa5c222349ce");
        checkTexture(
                INCUBATOR,
                128,
                "0fd03f2ca3d60d5240a6c73502ccee7d5b2f115f9f1997e2c0afedd9340b5bf9");
        checkTexture(
                GENERATOR,
                256,
                "093773dc08564482a4995fe84be3c7350505a38dee0fb3828688c7eb632aa8fe");
        checkTexture(
                RAPTOR,
                256,
                "f20fb34ae81ba7111258827ed4c0fdcf09e934549a929fec238d3438279c405f");
        checkTexture(
                TRICERATOPS,
                256,
                "3466e1838e6162eff28eafbc4e0d1874af19e081c34689e8b0dd162b1f8c9ed5");
        checkTexture(
                GALLIMIMUS,
                256,
                "3f513d79fc999a6191e5094125fbcac59958995481457578fa5e3aafbdd20796");
        var parts = cubes(bones(GALLIMIMUS).get("undertail"));
        assertEquals(2, parts.size());
        checkTailSkin(parts.getFirst(), 28.88, 30.98, 10.05);
        checkTailSkin(parts.getLast(), 30.98, 32.88, 9.2);
        checkFace(parts.getFirst().getAsJsonObject("uv"), "down", 78, 212, 4, -9);
        // The lower cube closes the step. A second face here would share its plane.
        assertFalse(parts.getLast().getAsJsonObject("uv").has("down"));
    }

    // The original 8.8 px depth takes nine texture units. Each face maps linearly, so
    // matching both ends of each axis keeps every surviving texel in its old position.
    private static void checkTailSkin(JsonObject cube, double bottom, double top, double rear) {
        Box part = box(cube);
        assertEquals(-2, part.x, EPSILON);
        assertEquals(2, part.right, EPSILON);
        assertEquals(1.25, part.z, EPSILON);
        assertEquals(bottom, part.y, EPSILON);
        assertEquals(top, part.top, EPSILON);
        assertEquals(rear, part.rear, EPSILON);
        double v = 212 + (32.88 - top);
        double height = top - bottom;
        double crop = (10.05 - rear) * 9 / 8.8;
        var uv = cube.getAsJsonObject("uv");
        checkFace(uv, "north", 74, v, 4, height);
        checkFace(uv, "south", 87, v, 4, height);
        checkFace(uv, "east", 65 + crop, v, 9 - crop, height);
        checkFace(uv, "west", 78, v, 9 - crop, height);
        checkFace(uv, "up", 74, 203 + crop, 4, 9 - crop);
    }

    private static void checkFace(
            JsonObject uv, String name, double u, double v, double width, double height) {
        JsonObject face = uv.getAsJsonObject(name);
        assertNotNull(face, name);
        assertEquals(u, value(face, "uv", 0), EPSILON, name);
        assertEquals(v, value(face, "uv", 1), EPSILON, name);
        assertEquals(width, value(face, "uv_size", 0), EPSILON, name);
        assertEquals(height, value(face, "uv_size", 1), EPSILON, name);
    }

    // The original face rectangles in file order, with the spout next to its Diamond tank.
    private static void checkTexture(String name, int size, String expected)
            throws IOException, NoSuchAlgorithmException {
        var description = geometry(name).getAsJsonObject("description");
        assertEquals(size, description.get("texture_width").getAsInt());
        assertEquals(size, description.get("texture_height").getAsInt());
        List<String> rows = new ArrayList<>();
        for (var entry : bones(name).entrySet()) {
            assertFalse(entry.getValue().has("mirror"));
            for (var cube : cubes(entry.getValue())) {
                JsonElement uv = cube.get("uv");
                String dimensions = "";
                if (uv.isJsonArray()) {
                    // GeckoLib floors each box dimension to lay out its texture rectangles.
                    Vector3d sides = vector(cube, "size").floor();
                    dimensions = (int) sides.x + "," + (int) sides.y + "," + (int) sides.z;
                }
                rows.add(entry.getKey() + ":" + uv + ":" + dimensions + ":" + cube.get("mirror"));
            }
        }
        assertEquals(expected, digest(rows), name);
    }

    private static String digest(List<String> rows) throws NoSuchAlgorithmException {
        byte[] bytes = String.join("\n", rows).getBytes(StandardCharsets.UTF_8);
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    }

    private static JsonObject read(String path) throws IOException {
        String resource = "/assets/projectnublar/geckolib/" + path;
        var file = ModelFaultsTest.class.getResourceAsStream(resource);
        assertNotNull(file, path);
        try (var reader = new InputStreamReader(file, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }

    private static JsonObject geometry(String name) throws IOException {
        return read("models/" + name + ".geo.json")
                .getAsJsonArray("minecraft:geometry")
                .get(0)
                .getAsJsonObject();
    }

    private static Map<String, JsonObject> bones(String name) throws IOException {
        Map<String, JsonObject> bones = new LinkedHashMap<>();
        for (var element : geometry(name).getAsJsonArray("bones")) {
            var bone = element.getAsJsonObject();
            bones.put(bone.get("name").getAsString(), bone);
        }
        return bones;
    }

    private static List<JsonObject> cubes(JsonObject bone) {
        if (!bone.has("cubes")) {
            return List.of();
        }
        return bone.getAsJsonArray("cubes").asList().stream()
                .map(JsonElement::getAsJsonObject)
                .toList();
    }

    private static double value(JsonObject object, String key, int axis) {
        return object.getAsJsonArray(key).get(axis).getAsDouble();
    }

    private static Box first(Map<String, JsonObject> model, String name) {
        return box(cubes(model.get(name)).getFirst());
    }

    private static Box box(JsonObject cube) {
        double grow = cube.has("inflate") ? cube.get("inflate").getAsDouble() : 0;
        Vector3d start = vector(cube, "origin");
        Vector3d end = vector(cube, "size").add(start);
        return new Box(
                start.x - grow,
                start.y - grow,
                start.z - grow,
                end.x + grow,
                end.y + grow,
                end.z + grow);
    }

    private record Box(double x, double y, double z, double right, double top, double rear) {
        private boolean overlaps(Box other) {
            return x < other.right && right > other.x && y < other.top && top > other.y;
        }

        private boolean covers(Box other, double margin) {
            return x <= other.x - margin + EPSILON
                    && right >= other.right + margin - EPSILON
                    && y <= other.y - margin + EPSILON
                    && top >= other.top + margin - EPSILON;
        }
    }
}
