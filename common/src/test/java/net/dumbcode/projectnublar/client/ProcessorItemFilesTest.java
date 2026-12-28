package net.dumbcode.projectnublar.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.imageio.ImageIO;
import org.joml.Vector3d;
import org.junit.jupiter.api.Test;

final class ProcessorItemFilesTest {
    private static final String PROCESSOR = "projectnublar:block/processor";
    private static final int BLOCK_PIXELS = 16;
    private static final String TANKS_SPRITE = "projectnublar:item/processor_tanks";
    private static final String TANKS_ICON_MODEL = "projectnublar:item/processor_tanks_gui";
    // The colours of the lead's pick A (D550), all taken from the Processor's block texture.
    private static final int TANKS_SPRITE_COLOURS = 9;
    // SHA-256 of the ARGB pixels, row by row, of pick A as
    // tools/concept-render/f14b_part_sprites.py makes it.
    private static final String TANKS_SPRITE_PIXELS =
            "29f544b39fb29c9b3cafd030fbf87a3261993e7db057be654c0b9177e5611643";
    private static final Map<String, Integer> CUBES =
            Map.of(
                    "base",
                    9,
                    "body",
                    12,
                    "lid",
                    1,
                    "tanks",
                    4,
                    "assembled",
                    26,
                    "max_upgraded",
                    38);

    @Test
    void eachItemHasItsModel() throws IOException {
        for (String part : CUBES.keySet()) {
            JsonObject item = read("items/processor_" + part).getAsJsonObject("model");
            // The cases are the 16 dyes, and the sprite of the tanks in the inventory.
            if (item.get("type").getAsString().equals("minecraft:select")) {
                item = item.getAsJsonObject("fallback");
            }
            assertEquals("minecraft:model", item.get("type").getAsString(), part);
            assertEquals("projectnublar:item/processor_" + part, item.get("model").getAsString());
            JsonObject model = model(part);
            String parent =
                    part.equals("lid") ? "minecraft:block/thin_block" : "minecraft:block/block";
            assertEquals(parent, model.get("parent").getAsString(), part);
            assertFalse(model.get("ambientocclusion").getAsBoolean());
        }
    }

    @Test
    void theTanksShowTheirSpriteOnlyInTheInventory() throws IOException {
        JsonObject item = read("items/processor_tanks").getAsJsonObject("model");
        assertEquals("minecraft:select", item.get("type").getAsString());
        assertEquals("minecraft:display_context", item.get("property").getAsString());
        JsonArray cases = item.getAsJsonArray("cases");
        assertEquals(1, cases.size());
        JsonObject gui = cases.get(0).getAsJsonObject();
        assertEquals("gui", gui.get("when").getAsString());
        assertEquals(TANKS_ICON_MODEL, gui.getAsJsonObject("model").get("model").getAsString());
        assertEquals(
                "projectnublar:item/processor_tanks",
                item.getAsJsonObject("fallback").get("model").getAsString());

        JsonObject icon = read("models/item/processor_tanks_gui");
        assertEquals("minecraft:item/generated", icon.get("parent").getAsString());
        assertEquals(TANKS_SPRITE, icon.getAsJsonObject("textures").get("layer0").getAsString());
    }

    @Test
    void theTanksSpriteIsThePickedSprite() throws IOException, NoSuchAlgorithmException {
        BufferedImage sprite = image("textures/item/processor_tanks.png");
        assertEquals(BLOCK_PIXELS, sprite.getWidth());
        assertEquals(BLOCK_PIXELS, sprite.getHeight());

        Set<Integer> textureColours = opaqueColours(image("textures/block/processor.png"));
        Set<Integer> spriteColours = opaqueColours(sprite);
        assertEquals(TANKS_SPRITE_COLOURS, spriteColours.size());
        assertTrue(textureColours.containsAll(spriteColours), "a colour not in processor.png");

        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        for (int y = 0; y < sprite.getHeight(); y++) {
            for (int x = 0; x < sprite.getWidth(); x++) {
                int argb = sprite.getRGB(x, y);
                int alpha = argb >>> 24;
                assertTrue(alpha == 0 || alpha == 0xFF, "soft alpha at " + x + ", " + y);
                digest.update(
                        new byte[] {
                            (byte) alpha, (byte) (argb >> 16), (byte) (argb >> 8), (byte) argb
                        });
            }
        }
        assertEquals(TANKS_SPRITE_PIXELS, HexFormat.of().formatHex(digest.digest()));
    }

    private static Set<Integer> opaqueColours(BufferedImage image) {
        Set<Integer> colours = new HashSet<>();
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int argb = image.getRGB(x, y);
                if (argb >>> 24 == 0xFF) {
                    colours.add(argb & 0xFFFFFF);
                }
            }
        }
        return colours;
    }

    @Test
    void everyElementStaysInsideTheLimits() throws IOException {
        for (String part : CUBES.keySet()) {
            Vector3d min = new Vector3d(Double.POSITIVE_INFINITY);
            Vector3d max = new Vector3d(Double.NEGATIVE_INFINITY);
            for (JsonElement element : model(part).getAsJsonArray("elements")) {
                JsonObject cube = element.getAsJsonObject();
                Vector3d from = vector(cube.getAsJsonArray("from"));
                Vector3d to = vector(cube.getAsJsonArray("to"));
                inRange(from, 0, BLOCK_PIXELS, part);
                inRange(to, 0, BLOCK_PIXELS, part);
                min.min(from);
                max.max(to);
                if (cube.has("rotation")) {
                    checkTurnedCorners(from, to, cube.getAsJsonObject("rotation"), part);
                }
            }
            assertEquals(0, min.y, 1e-6, part);
            assertEquals(BLOCK_PIXELS, min.x + max.x, 1e-6, part);
            assertEquals(BLOCK_PIXELS, min.z + max.z, 1e-6, part);
            Vector3d size = max.sub(min);
            assertEquals(BLOCK_PIXELS, size.get(size.maxComponent()), 1e-6, part);
        }
    }

    private static void checkTurnedCorners(
            Vector3d from, Vector3d to, JsonObject rotation, String part) {
        Vector3d pivot = vector(rotation.getAsJsonArray("origin"));
        double radians = Math.toRadians(rotation.get("angle").getAsDouble());
        String axis = rotation.get("axis").getAsString();
        for (double x : new double[] {from.x, to.x}) {
            for (double y : new double[] {from.y, to.y}) {
                for (double z : new double[] {from.z, to.z}) {
                    Vector3d corner = new Vector3d(x, y, z).sub(pivot);
                    switch (axis) {
                        case "x" -> corner.rotateX(radians);
                        case "y" -> corner.rotateY(radians);
                        case "z" -> corner.rotateZ(radians);
                        default -> throw new AssertionError(axis);
                    }
                    inRange(corner.add(pivot), -BLOCK_PIXELS, 2 * BLOCK_PIXELS, part);
                }
            }
        }
    }

    private static Vector3d vector(JsonArray array) {
        assertEquals(3, array.size());
        return new Vector3d(
                array.get(0).getAsDouble(), array.get(1).getAsDouble(), array.get(2).getAsDouble());
    }

    private static void inRange(Vector3d point, int low, int high, String part) {
        for (int axis = 0; axis < 3; axis++) {
            assertTrue(point.get(axis) >= low && point.get(axis) <= high, part + " " + point);
        }
    }

    @Test
    void theElementCountsMatchTheBones() throws IOException {
        for (var entry : CUBES.entrySet()) {
            assertEquals(
                    entry.getValue(),
                    model(entry.getKey()).getAsJsonArray("elements").size(),
                    entry.getKey());
        }
        var spout = JsonParser.parseString("[3.125,12.75,3.875,13.25]");
        for (String part : List.of("base", "assembled")) {
            for (var element : model(part).getAsJsonArray("elements")) {
                var faces = element.getAsJsonObject().getAsJsonObject("faces");
                assertFalse(spout.equals(faces.getAsJsonObject("north").get("uv")), part);
            }
        }
    }

    @Test
    void everyFaceUsesTheProcessorTexture() throws IOException {
        for (String part : CUBES.keySet()) {
            JsonObject model = model(part);
            JsonObject textures = model.getAsJsonObject("textures");
            for (JsonElement element : model.getAsJsonArray("elements")) {
                JsonObject faces = element.getAsJsonObject().getAsJsonObject("faces");
                assertFalse(faces.isEmpty(), part);
                for (var face : faces.entrySet()) {
                    JsonObject definition = face.getValue().getAsJsonObject();
                    String slot = definition.get("texture").getAsString();
                    assertTrue(slot.startsWith("#"), slot);
                    assertEquals(PROCESSOR, textures.get(slot.substring(1)).getAsString());
                    JsonArray uv = definition.getAsJsonArray("uv");
                    assertEquals(4, uv.size());
                    for (JsonElement coordinate : uv) {
                        assertTrue(
                                coordinate.getAsDouble() >= 0
                                        && coordinate.getAsDouble() <= BLOCK_PIXELS,
                                part + " " + uv);
                    }
                }
            }
        }
    }

    @Test
    void bothBlockStatesExist() throws IOException {
        for (String block : List.of("processor", "processor_part")) {
            JsonObject variants = read("blockstates/" + block).getAsJsonObject("variants");
            assertEquals(Set.of(""), variants.keySet(), block);
            assertEquals(PROCESSOR, variants.getAsJsonObject("").get("model").getAsString());
        }
        JsonObject particleModel = read("models/block/processor");
        assertFalse(particleModel.has("elements"));
        assertEquals(
                "minecraft:block/iron_block",
                particleModel.getAsJsonObject("textures").get("particle").getAsString());
    }

    private static JsonObject model(String part) throws IOException {
        return read("models/item/processor_" + part);
    }

    private static BufferedImage image(String name) throws IOException {
        String path = "/assets/projectnublar/" + name;
        try (InputStream input = ProcessorItemFilesTest.class.getResourceAsStream(path)) {
            assertNotNull(input, path);
            BufferedImage image = ImageIO.read(input);
            assertNotNull(image, path);
            return image;
        }
    }

    private static JsonObject read(String name) throws IOException {
        String path = "/assets/projectnublar/" + name + ".json";
        try (var input = ProcessorItemFilesTest.class.getResourceAsStream(path)) {
            assertNotNull(input, path);
            return JsonParser.parseReader(new InputStreamReader(input, StandardCharsets.UTF_8))
                    .getAsJsonObject();
        }
    }
}
