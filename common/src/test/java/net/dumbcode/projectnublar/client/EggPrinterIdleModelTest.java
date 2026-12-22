package net.dumbcode.projectnublar.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.imageio.ImageIO;
import net.dumbcode.projectnublar.RepositoryFiles;
import org.junit.jupiter.api.Test;

final class EggPrinterIdleModelTest {
    private static final Path ASSETS =
            RepositoryFiles.resolve(Path.of("common/src/main/resources/assets/projectnublar"));
    private static final String ID = "projectnublar:block/egg_printer";
    private static final List<String> TINTS =
            List.of("#dye", "#glass", "#overlay0", "#overlay1", "#overlay2", "#overlay3");

    static JsonObject read(String path) throws IOException {
        return JsonParser.parseString(Files.readString(ASSETS.resolve(path + ".json")))
                .getAsJsonObject();
    }

    static Map<String, List<JsonObject>> bones() throws IOException {
        var geometry =
                read("geckolib/models/block/egg_printer.geo").getAsJsonArray("minecraft:geometry");
        Map<String, List<JsonObject>> bones = new HashMap<>();
        for (var entry : geometry.get(0).getAsJsonObject().getAsJsonArray("bones")) {
            JsonObject bone = entry.getAsJsonObject();
            if (bone.has("cubes")) {
                bones.put(bone.get("name").getAsString(), objects(bone.getAsJsonArray("cubes")));
            }
        }
        return Map.copyOf(bones);
    }

    static List<JsonObject> objects(JsonArray array) {
        List<JsonObject> entries = new ArrayList<>();
        for (var entry : array) {
            entries.add(entry.getAsJsonObject());
        }
        return List.copyOf(entries);
    }

    static List<JsonObject> models() throws IOException {
        return List.of(
                read("models/block/egg_printer_idle"), read("models/block/egg_printer_idle_unlit"));
    }

    static List<JsonObject> layer(JsonObject model, String slot) {
        List<JsonObject> entries = new ArrayList<>();
        for (var element : objects(model.getAsJsonArray("elements"))) {
            var faces = element.getAsJsonObject("faces").entrySet();
            assertFalse(faces.isEmpty());
            var first = faces.iterator().next().getValue().getAsJsonObject();
            if (slot.equals(first.get("texture").getAsString())) {
                for (var face : faces) {
                    assertEquals(
                            slot, face.getValue().getAsJsonObject().get("texture").getAsString());
                }
                entries.add(element);
            }
        }
        return List.copyOf(entries);
    }

    static double number(JsonObject object, String name, int axis) {
        return object.getAsJsonArray(name).get(axis).getAsDouble();
    }

    private static String box(double... coordinates) {
        return java.util.Arrays.toString(
                java.util.Arrays.stream(coordinates)
                        .mapToLong(value -> Math.round(value * 10_000))
                        .toArray());
    }

    private static String blockBox(JsonObject cube) {
        double x = 8 - number(cube, "origin", 0);
        double y = number(cube, "origin", 1);
        double z = 8 + number(cube, "origin", 2);
        return box(
                x - number(cube, "size", 0),
                y,
                z,
                x,
                y + number(cube, "size", 1),
                z + number(cube, "size", 2));
    }

    private static String modelBox(JsonObject element) {
        return box(
                number(element, "from", 0),
                number(element, "from", 1),
                number(element, "from", 2),
                number(element, "to", 0),
                number(element, "to", 1),
                number(element, "to", 2));
    }

    @Test
    void theIdleModelHasOneElementPerCubeWithoutTheEgg() throws IOException {
        var expected =
                bones().entrySet().stream()
                        .filter(bone -> !bone.getKey().equals("Egg"))
                        .flatMap(bone -> bone.getValue().stream())
                        .map(EggPrinterIdleModelTest::blockBox)
                        .sorted()
                        .toList();
        assertEquals(48, expected.size());
        for (JsonObject model : models()) {
            assertEquals(
                    expected,
                    layer(model, "#texture").stream()
                            .map(EggPrinterIdleModelTest::modelBox)
                            .sorted()
                            .toList());
        }
    }

    @Test
    void theIdleHandlesAndNeedleShowTheirPaintFromBothSides() throws IOException {
        for (JsonObject model : models()) {
            var elements = layer(model, "#texture");
            var image = printerTexture(model);
            checkPaintedBack(image, named(elements, "Body 2"), "west", "east", 13);
            checkPaintedBack(image, named(elements, "Body 3"), "east", "west", 13);
            checkPaintedBack(image, named(elements, "needle 0"), "north", "south", 2);
        }
    }

    static BufferedImage printerTexture(JsonObject model) throws IOException {
        String texture = model.getAsJsonObject("textures").get("texture").getAsString();
        assertTrue(texture.startsWith("projectnublar:block/egg_printer"));
        return ImageIO.read(ASSETS.resolve("textures/" + texture.split(":")[1] + ".png").toFile());
    }

    private static JsonObject named(List<JsonObject> elements, String name) {
        return elements.stream()
                .filter(element -> name.equals(element.get("name").getAsString()))
                .findFirst()
                .orElseThrow();
    }

    static void checkPaintedBack(
            BufferedImage image, JsonObject element, String front, String back, int painted) {
        var faces = element.getAsJsonObject("faces");
        var source = faces.getAsJsonObject(front);
        var opposite = faces.getAsJsonObject(back);
        for (var face : List.of(source, opposite)) {
            assertFalse(face.has("rotation"));
            assertEquals("#texture", face.get("texture").getAsString());
            int u = (int) (number(face, "uv", 0) * 8);
            int v = (int) (number(face, "uv", 1) * 8);
            int endU = (int) (number(face, "uv", 2) * 8);
            int endV = (int) (number(face, "uv", 3) * 8);
            int count = 0;
            for (int y = v; y < endV; y++) {
                for (int x = Math.min(u, endU); x < Math.max(u, endU); x++) {
                    if (image.getRGB(x, y) >>> 24 != 0) {
                        count++;
                    }
                }
            }
            assertEquals(painted, count, face::toString);
        }
        assertEquals(number(source, "uv", 0), number(opposite, "uv", 2), 0.0001);
        assertEquals(number(source, "uv", 1), number(opposite, "uv", 1), 0.0001);
        assertEquals(number(source, "uv", 2), number(opposite, "uv", 0), 0.0001);
        assertEquals(number(source, "uv", 3), number(opposite, "uv", 3), 0.0001);
    }

    @Test
    void theGhostHasItsTwentyOneOuterFaces() throws IOException {
        for (JsonObject model : models()) {
            var ghost = layer(model, "#ghost");
            assertEquals(21, ghost.size());
            Map<String, Integer> counts = new HashMap<>();
            for (JsonObject element : ghost) {
                var faces = element.getAsJsonObject("faces");
                assertEquals(1, faces.size());
                counts.merge(faces.keySet().iterator().next(), 1, Integer::sum);
            }
            assertEquals(
                    Map.of("up", 5, "down", 4, "east", 3, "west", 3, "north", 3, "south", 3),
                    counts);
        }
    }

    @Test
    void noTwoGhostFacesLieOverEachOther() throws IOException {
        for (JsonObject model : models()) {
            Set<String> horizontal = new HashSet<>();
            for (JsonObject element : layer(model, "#ghost")) {
                var faces = element.getAsJsonObject("faces");
                if (!faces.has("up") && !faces.has("down")) {
                    continue;
                }
                boolean up = faces.has("up");
                double height = number(element, up ? "to" : "from", 1);
                boolean cap = height > 11;
                assertEquals(up ? (cap ? 13.5 : 10.5) : 4.5, height, 0.0001);
                // Count half-pixel squares. Each ring has 12 x 12 less the central 10 x 10.
                for (double x = number(element, "from", 0);
                        x < number(element, "to", 0);
                        x += 0.5) {
                    for (double z = number(element, "from", 2);
                            z < number(element, "to", 2);
                            z += 0.5) {
                        assertTrue(x >= -3 && x < 3 && z >= 5 && z < 11);
                        assertEquals(cap, x >= -2.5 && x < 2.5 && z >= 5.5 && z < 10.5);
                        assertTrue(horizontal.add(box(height, x, z)));
                    }
                }
            }
            assertEquals(188, horizontal.size());
        }
    }

    @Test
    void everyElementStaysInsideTheBlockModelLimits() throws IOException {
        for (JsonObject model : models()) {
            for (var element : objects(model.getAsJsonArray("elements"))) {
                for (int axis = 0; axis < 3; axis++) {
                    double low = number(element, "from", axis);
                    double high = number(element, "to", axis);
                    assertTrue(-16 <= low && low <= high && high <= 32, element::toString);
                }
            }
        }
    }

    @Test
    void theTintIndicesAreZeroToFive() throws IOException {
        for (JsonObject model : models()) {
            Set<String> used = new HashSet<>();
            boolean shaded = false;
            boolean lit = model.getAsJsonObject("textures").has("glow");
            for (var element : objects(model.getAsJsonArray("elements"))) {
                for (var entry : element.getAsJsonObject("faces").entrySet()) {
                    var face = entry.getValue().getAsJsonObject();
                    String slot = face.get("texture").getAsString();
                    if (slot.equals("#glow")) {
                        assertFalse(shaded);
                        assertEquals(15, element.get("light_emission").getAsInt());
                    }
                    if (slot.startsWith("#overlay")) {
                        shaded = true;
                        assertEquals(lit, element.has("light_emission"));
                    }
                    if (TINTS.contains(slot)) {
                        assertEquals(TINTS.indexOf(slot), face.get("tintindex").getAsInt());
                        used.add(slot);
                    } else {
                        assertFalse(face.has("tintindex"));
                    }
                }
            }
            assertEquals(Set.copyOf(TINTS), used);
        }
    }

    @Test
    void thePortContactIsOneElementWithOneFace() throws IOException {
        for (JsonObject model : models()) {
            var contact =
                    objects(model.getAsJsonArray("elements")).stream()
                            .filter(element -> modelBox(element).equals(box(7, 7, 15, 9, 9, 15)))
                            .toList();
            assertEquals(1, contact.size());
            assertEquals(Set.of("south"), contact.getFirst().getAsJsonObject("faces").keySet());
        }
    }

    @Test
    void noDyeOrGlassFaceLiesOnThePort() throws IOException {
        var port =
                bones().get("power_port").stream().map(EggPrinterIdleModelTest::blockBox).toList();
        assertEquals(5, port.size());
        for (JsonObject model : models()) {
            for (String slot : List.of("#dye", "#glass")) {
                for (JsonObject element : layer(model, slot)) {
                    assertFalse(port.contains(modelBox(element)));
                }
            }
        }
    }

    @Test
    void theUnlitModelHasNoGlowElement() throws IOException {
        var idle = models();
        assertFalse(layer(idle.getFirst(), "#glow").isEmpty());
        assertTrue(layer(idle.getLast(), "#glow").isEmpty());
        for (var element : objects(idle.getLast().getAsJsonArray("elements"))) {
            assertFalse(element.has("light_emission"));
        }
    }

    @Test
    void theLitModelNamesTheLitFilesAndTheUnlitModelTheDarkFiles() throws IOException {
        var idle = models();
        checkTextures(
                idle.getFirst(),
                "",
                List.of(
                        "_shade_light_orange",
                        "_shade_dark_amber",
                        "_shade_bright_green",
                        "_shade_royal_blue"));
        checkTextures(
                idle.getLast(),
                "_dark",
                List.of(
                        "_shade_light_orange_dark",
                        "_shade_dark_amber_dark",
                        "_shade_bright_green_dark",
                        "_shade_royal_blue_dark"));
    }

    private static void checkTextures(JsonObject model, String base, List<String> overlays) {
        JsonObject expected = new JsonObject();
        expected.addProperty("texture", ID + base);
        expected.addProperty("particle", "minecraft:block/iron_block");
        if (base.isEmpty()) {
            expected.addProperty("glow", ID + "_glow");
        }
        expected.add("dye", sprite("_dye_mask"));
        expected.add("glass", sprite("_glass_mask"));
        expected.add("ghost", sprite("_ghost"));
        for (int i = 0; i < overlays.size(); i++) {
            expected.add("overlay" + i, sprite(overlays.get(i)));
        }
        assertEquals(expected, model.get("textures"));
    }

    private static JsonObject sprite(String suffix) {
        JsonObject texture = new JsonObject();
        texture.addProperty("sprite", ID + suffix);
        texture.addProperty("force_translucent", true);
        return texture;
    }

    @Test
    void bothBlockStatesNameFilesThatExist() throws IOException {
        var states = read("blockstates/egg_printer").getAsJsonObject("variants");
        assertEquals(12, states.size());
        var directions = List.of("north", "east", "south", "west");
        for (int i = 0; i < directions.size(); i++) {
            String facing = "facing=" + directions.get(i);
            checkVariant(states, "animated=false," + facing + ",powered=true", "_idle", i * 90);
            checkVariant(
                    states, "animated=false," + facing + ",powered=false", "_idle_unlit", i * 90);
            checkVariant(states, "animated=true," + facing, "_empty", i * 90);
        }
        var part = read("blockstates/egg_printer_part").getAsJsonObject("variants");
        assertEquals(1, part.size());
        checkVariant(part, "", "_empty", 0);
        assertFalse(read("models/block/egg_printer_empty").has("elements"));
    }

    private static void checkVariant(JsonObject states, String key, String suffix, int turn) {
        JsonObject variant = states.getAsJsonObject(key);
        assertEquals(ID + suffix, variant.get("model").getAsString());
        assertEquals(turn, variant.has("y") ? variant.get("y").getAsInt() : 0);
        assertTrue(Files.exists(ASSETS.resolve("models/block/egg_printer" + suffix + ".json")));
    }
}
