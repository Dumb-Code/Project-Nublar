package net.dumbcode.projectnublar.block;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.imageio.ImageIO;
import net.dumbcode.projectnublar.RepositoryFiles;
import org.junit.jupiter.api.Test;

class AdvancedGeneratorAssetsTest {
    private static final Path ASSETS =
            RepositoryFiles.resolve(Path.of("common/src/main/resources/assets/projectnublar"));
    private static final int SIZE = 256;
    private static final int BLOCK = 16;
    private static final String DARK = "projectnublar:block/advanced_generator_dark";

    @Test
    void theGeoFileHasEveryBoneOfThePose() throws IOException {
        Set<String> names = new HashSet<>();
        for (JsonElement bone : bones()) {
            String name = bone.getAsJsonObject().get("name").getAsString();
            assertTrue(names.add(name), name);
        }
        for (String name :
                List.of(
                        "body",
                        "screen_content",
                        "screen_bolt_on",
                        "screen_bolt_pulse",
                        "screen_bolt_off",
                        "screen_bolt_overload",
                        "meter_output_overload",
                        "flag_charged",
                        "flag_closed",
                        "button_charge",
                        "button_close",
                        "button_open",
                        "breaker_pump",
                        "light_status_rear",
                        "light_status_roof",
                        "light_harness")) {
            assertTrue(names.contains(name), name);
        }
        for (String side : List.of("left", "right")) {
            for (String pattern :
                    List.of(
                            "door_%s_front",
                            "door_%s_rear",
                            "light_marker_%s",
                            "light_head_%s",
                            "light_port_%s",
                            "light_tail_%s_bottom",
                            "light_tail_%s_top",
                            "light_status_%s_front",
                            "light_status_%s_rear")) {
                String name = pattern.formatted(side);
                assertTrue(names.contains(name), name);
            }
        }
        for (int drawer = 1; drawer <= 7; drawer++) {
            assertTrue(names.contains("sector_" + drawer), "sector_" + drawer);
        }
        for (String kind : List.of("stored", "output", "fuel")) {
            assertTrue(names.contains("display_" + kind), kind);
            assertTrue(names.contains("digits_" + kind), kind);
            assertTrue(names.contains("meter_" + kind), kind);
            for (String place : List.of("tens", "ones")) {
                for (char segment = 'a'; segment <= 'g'; segment++) {
                    String name = "digit_" + kind + "_" + place + "_" + segment;
                    assertTrue(names.contains(name), name);
                }
            }
        }
    }

    @Test
    void theLocatorsHaveMirroredX() throws IOException {
        JsonObject locators = new JsonObject();
        for (JsonElement element : bones()) {
            JsonObject bone = element.getAsJsonObject();
            if (bone.has("locators")) {
                bone.getAsJsonObject("locators").asMap().forEach(locators::add);
            }
        }
        assertLocator(locators, "power_port_left", 16, 8, 8);
        assertLocator(locators, "power_port_right", -16, 8, 8);
        assertLocator(locators, "smoke_roof", 0, 32.1, 18.5);
        assertLocator(locators, "smoke_left", 14.1, 20.5, -23.5);
        assertLocator(locators, "smoke_right", -14.1, 20.5, -23.5);
    }

    private static void assertLocator(
            JsonObject locators, String name, double x, double y, double z) {
        JsonArray point = locators.getAsJsonArray(name);
        assertNotNull(point, name);
        assertEquals(3, point.size(), name);
        assertEquals(x, point.get(0).getAsDouble(), 0.0001, name);
        assertEquals(y, point.get(1).getAsDouble(), 0.0001, name);
        assertEquals(z, point.get(2).getAsDouble(), 0.0001, name);
    }

    @Test
    void theTexturesAndMasksAre256Square() throws IOException {
        for (String suffix :
                List.of("", "_dark", "_glow", "_dye_mask", "_shade_lime", "_shade_lime_glow")) {
            BufferedImage texture = texture(suffix);
            assertEquals(SIZE, texture.getWidth(), suffix);
            assertEquals(SIZE, texture.getHeight(), suffix);
        }
    }

    @Test
    void theDyeMaskIsClearWhereTheGlowMaskIsOpaque() throws IOException {
        BufferedImage dye = texture("_dye_mask");
        BufferedImage glow = texture("_glow");
        int lights = 0;
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                if ((glow.getRGB(x, y) >>> 24) != 0) {
                    assertEquals(0, dye.getRGB(x, y) >>> 24, x + "," + y);
                    lights++;
                }
            }
        }
        assertEquals(388, lights);
    }

    @Test
    void theLimeShadeHoldsOnlyThePortLamps() throws IOException {
        boolean[][] lamps = portLampTexels();
        for (String suffix : List.of("_shade_lime", "_shade_lime_glow")) {
            BufferedImage shade = texture(suffix);
            for (int y = 0; y < SIZE; y++) {
                for (int x = 0; x < SIZE; x++) {
                    assertEquals(
                            lamps[y][x] ? 0xFF40FF6A : 0, shade.getRGB(x, y), suffix + x + "," + y);
                }
            }
        }
    }

    private static boolean[][] portLampTexels() throws IOException {
        // Geo UVs are in texels. The two lamps can share some or all of their faces' texels.
        boolean[][] lamps = new boolean[SIZE][SIZE];
        Set<String> found = new HashSet<>();
        for (JsonElement element : bones()) {
            JsonObject bone = element.getAsJsonObject();
            String name = bone.get("name").getAsString();
            if (!name.startsWith("light_port_")) {
                continue;
            }
            for (JsonElement cube : bone.getAsJsonArray("cubes")) {
                JsonObject faces = cube.getAsJsonObject().getAsJsonObject("uv");
                for (JsonElement face : faces.asMap().values()) {
                    markLampFace(lamps, face.getAsJsonObject());
                    found.add(name);
                }
            }
        }
        assertEquals(Set.of("light_port_left", "light_port_right"), found);
        return lamps;
    }

    private static void markLampFace(boolean[][] lamps, JsonObject face) {
        JsonArray uv = face.getAsJsonArray("uv");
        JsonArray size = face.getAsJsonArray("uv_size");
        int u = uv.get(0).getAsInt();
        int v = uv.get(1).getAsInt();
        int endU = u + size.get(0).getAsInt();
        int endV = v + size.get(1).getAsInt();
        assertTrue(u != endU && v != endV, face::toString);
        for (int y = Math.min(v, endV); y < Math.max(v, endV); y++) {
            for (int x = Math.min(u, endU); x < Math.max(u, endU); x++) {
                lamps[y][x] = true;
            }
        }
    }

    @Test
    void onlyTheFlatBaseStaysOnTheChassis() throws IOException {
        var byName = new JsonObject();
        for (var entry : bones()) {
            var bone = entry.getAsJsonObject();
            byName.add(bone.get("name").getAsString(), bone);
        }
        var chassis = byName.getAsJsonObject("chassis");
        var skirt = byName.getAsJsonObject("housing_skirt");
        assertEquals("chassis", skirt.get("parent").getAsString());
        assertEquals(chassis.get("pivot"), skirt.get("pivot"));
        assertEquals(6, skirt.getAsJsonArray("cubes").size());
        assertEquals(4, chassis.getAsJsonArray("cubes").size());
        for (var element : chassis.getAsJsonArray("cubes")) {
            var cube = element.getAsJsonObject();
            assertEquals(0, cube.getAsJsonArray("origin").get(1).getAsDouble(), 0.0001);
            assertEquals(4, cube.getAsJsonArray("size").get(1).getAsDouble(), 0.0001);
        }
    }

    @Test
    void theFiveItemPicturesUseTheUnpoweredCubesAndTheSameDisplay() throws IOException {
        var assembled = json("models/item/advanced_generator.json");
        var names = List.of("chassis", "housing", "power_rack", "breaker_unit", "control_console");
        var counts = List.of(4, 24, 39, 61, 24);
        var glow = texture("_glow");
        List<JsonObject> remaining = new ArrayList<>();
        for (var cube : assembled.getAsJsonArray("elements")) {
            remaining.add(cube.getAsJsonObject().getAsJsonObject("faces"));
        }
        for (int part = 0; part < names.size(); part++) {
            String name = names.get(part);
            var item = json("models/item/advanced_generator_" + name + ".json");
            assertEquals(assembled.get("parent"), item.get("parent"), name);
            assertEquals(assembled.get("display"), item.get("display"), name);
            assertEquals(assembled.get("textures"), item.get("textures"), name);
            assertEquals(assembled.get("ambientocclusion"), item.get("ambientocclusion"), name);
            checkUnlitItem(item, counts.get(part), glow);
            for (var cube : item.getAsJsonArray("elements")) {
                var element = cube.getAsJsonObject();
                assertTrue(remaining.remove(element.getAsJsonObject("faces")), name);
                if (name.equals("control_console")) {
                    var turn = element.getAsJsonObject("rotation");
                    assertEquals("y", turn.get("axis").getAsString());
                    assertEquals(180, turn.get("angle").getAsInt());
                }
            }
        }
        assertTrue(remaining.isEmpty());
    }

    @Test
    void theItemModelHasNoLitBoneAndFitsOneBlock() throws IOException {
        JsonObject item = json("models/item/advanced_generator.json");
        JsonObject textures = item.getAsJsonObject("textures");
        assertEquals(DARK, textures.get("texture").getAsString());
        assertEquals(DARK, textures.get("particle").getAsString());
        checkUnlitItem(item, 152, texture("_glow"));
    }

    private static void checkUnlitItem(JsonObject item, int count, BufferedImage glow) {
        JsonArray elements = item.getAsJsonArray("elements");
        assertEquals(count, elements.size());
        for (JsonElement element : elements) {
            JsonObject cube = element.getAsJsonObject();
            for (int axis = 0; axis < 3; axis++) {
                double low = cube.getAsJsonArray("from").get(axis).getAsDouble();
                double high = cube.getAsJsonArray("to").get(axis).getAsDouble();
                assertTrue(0 <= low && low <= high && high <= BLOCK, cube::toString);
            }
            for (JsonElement face : cube.getAsJsonObject("faces").asMap().values()) {
                assertDarkFace(face.getAsJsonObject(), glow);
            }
        }
    }

    private static void assertDarkFace(JsonObject face, BufferedImage glow) {
        assertEquals("#texture", face.get("texture").getAsString());
        JsonArray uv = face.getAsJsonArray("uv");
        int u = texel(uv, 0);
        int v = texel(uv, 1);
        int endU = texel(uv, 2);
        int endV = texel(uv, 3);
        for (int y = Math.min(v, endV); y < Math.max(v, endV); y++) {
            for (int x = Math.min(u, endU); x < Math.max(u, endU); x++) {
                assertEquals(0, glow.getRGB(x, y) >>> 24, face::toString);
            }
        }
    }

    private static int texel(JsonArray uv, int index) {
        return Math.round(uv.get(index).getAsFloat() * SIZE / BLOCK);
    }

    static JsonArray bones() throws IOException {
        return json("geckolib/models/block/advanced_generator.geo.json")
                .getAsJsonArray("minecraft:geometry")
                .get(0)
                .getAsJsonObject()
                .getAsJsonArray("bones");
    }

    private static JsonObject json(String path) throws IOException {
        return JsonParser.parseString(Files.readString(ASSETS.resolve(path))).getAsJsonObject();
    }

    private static BufferedImage texture(String suffix) throws IOException {
        Path file = ASSETS.resolve("textures/block/advanced_generator" + suffix + ".png");
        BufferedImage image = ImageIO.read(file.toFile());
        assertNotNull(image, file.toString());
        return image;
    }
}
