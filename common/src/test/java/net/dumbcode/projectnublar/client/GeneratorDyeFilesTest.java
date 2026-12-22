package net.dumbcode.projectnublar.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import javax.imageio.ImageIO;
import net.dumbcode.projectnublar.RepositoryFiles;
import org.junit.jupiter.api.Test;

/** The Basic Generator's frame mask and the extra faces on the placed block. */
final class GeneratorDyeFilesTest {
    private static final Path ASSETS =
            RepositoryFiles.resolve(Path.of("common/src/main/resources/assets/projectnublar"));
    private static final Path ORIGINAL = ASSETS.resolve("models/block/basic_generator.json");
    private static final Path DYEABLE = ASSETS.resolve("models/block/basic_generator_dyeable.json");
    private static final Path TEXTURE = ASSETS.resolve("textures/block/basic_generator.png");
    private static final Path MASK = ASSETS.resolve("textures/block/basic_generator_dye_mask.png");
    private static final int UV_SIZE = 16;
    private static final double NORTH_SHOULDER_Z = 3.49;
    private static final double SOUTH_SHOULDER_Z = 12.51;

    @Test
    void theMaskHasTheSizeOfTheTexture() throws IOException {
        BufferedImage texture = ImageIO.read(TEXTURE.toFile());
        BufferedImage mask = ImageIO.read(MASK.toFile());
        assertEquals(texture.getWidth(), mask.getWidth());
        assertEquals(texture.getHeight(), mask.getHeight());

        // The panels on both sides, the vents and the dark seam share this strip.
        assertClear(mask, 0, 36, 184, 68);
        assertClear(mask, 324, 0, 452, 12); // Handle, including its screws.
        assertEquals(0, mask.getRGB(224, 4) >>> 24, "top screw");
        assertEquals(0xfff1f1f1, mask.getRGB(36, 0), "top plate");
        assertEquals(0xffffffff, mask.getRGB(36, 68), "lower frame");
    }

    @Test
    void theGeneratorTextureIsUnchanged() throws IOException, NoSuchAlgorithmException {
        assertEquals(
                "71e10eeb3512c5df975125cae2eb4c37de2bdd500094fd4b576c6efa6b00973d",
                sha256(TEXTURE));
    }

    @Test
    void theOldModelFileIsUnchanged() throws IOException, NoSuchAlgorithmException {
        assertEquals(
                "2b6ef6da236efdfd33c56d371cf96bcf271417fa759863a991df55dc3f75dca2",
                sha256(ORIGINAL));
    }

    @Test
    void theDyeableModelStartsWithTheOldElements() throws IOException {
        JsonObject original = read(ORIGINAL);
        JsonObject dyeable = read(DYEABLE);
        JsonArray elements = original.getAsJsonArray("elements");
        JsonArray combined = dyeable.getAsJsonArray("elements");
        assertEquals(elements.asList(), combined.asList().subList(0, elements.size()));
        assertEquals(original.get("parent"), dyeable.get("parent"));
        for (var slot : original.getAsJsonObject("textures").entrySet()) {
            assertEquals(slot.getValue(), dyeable.getAsJsonObject("textures").get(slot.getKey()));
        }
    }

    @Test
    void eachDyeElementSitsOnAFaceWithMaskPixels() throws IOException {
        BufferedImage mask = ImageIO.read(MASK.toFile());
        JsonArray original = read(ORIGINAL).getAsJsonArray("elements");
        JsonArray dyeable = read(DYEABLE).getAsJsonArray("elements");
        List<JsonElement> overlays =
                new ArrayList<>(dyeable.asList().subList(original.size(), dyeable.size()));
        assertEquals(54, overlays.size(), "Six faces on each of the nine boxes with frame paint");
        for (JsonElement element : original) {
            JsonObject box = element.getAsJsonObject();
            for (var entry : box.getAsJsonObject("faces").entrySet()) {
                JsonObject face = entry.getValue().getAsJsonObject();
                if (!hasMaskPixel(mask, face.getAsJsonArray("uv"))) {
                    continue;
                }
                JsonObject tinted = face.deepCopy();
                tinted.addProperty("texture", "#dye");
                tinted.addProperty("tintindex", 0);
                JsonObject faces = new JsonObject();
                faces.add(entry.getKey(), tinted);
                JsonObject expected = box.deepCopy();
                expected.add("faces", faces);
                expectShoulderOffset(expected, entry.getKey());
                assertTrue(overlays.remove(expected), () -> "Missing dye face " + expected);
            }
        }
        assertTrue(overlays.isEmpty(), () -> "Extra dye faces " + overlays);
    }

    @Test
    void theDyeTextureIsForcedTranslucent() throws IOException {
        JsonObject dye = read(DYEABLE).getAsJsonObject("textures").getAsJsonObject("dye");
        assertEquals(
                "projectnublar:block/basic_generator_dye_mask", dye.get("sprite").getAsString());
        assertTrue(dye.get("force_translucent").getAsBoolean());
    }

    // Only the four sloped shoulder faces over the seam sit 0.01 px outside the wall.
    private static void expectShoulderOffset(JsonObject box, String side) {
        String name = box.get("name").getAsString();
        if (!name.equals("GTR LeftSide1B") && !name.equals("GTR RightSide1B")) {
            return;
        }
        if (side.equals("north")) {
            box.getAsJsonArray("from").set(2, new JsonPrimitive(NORTH_SHOULDER_Z));
        } else if (side.equals("south")) {
            box.getAsJsonArray("to").set(2, new JsonPrimitive(SOUTH_SHOULDER_Z));
        }
    }

    private static boolean hasMaskPixel(BufferedImage mask, JsonArray uv) {
        int u = pixel(uv.get(0), mask.getWidth());
        int v = pixel(uv.get(1), mask.getHeight());
        int endU = pixel(uv.get(2), mask.getWidth());
        int endV = pixel(uv.get(3), mask.getHeight());
        for (int y = Math.min(v, endV); y < Math.max(v, endV); y++) {
            for (int x = Math.min(u, endU); x < Math.max(u, endU); x++) {
                if ((mask.getRGB(x, y) >>> 24) != 0) {
                    return true;
                }
            }
        }
        return false;
    }

    private static int pixel(JsonElement uv, int size) {
        return Math.round(uv.getAsFloat() * size / UV_SIZE);
    }

    private static void assertClear(BufferedImage mask, int left, int top, int right, int bottom) {
        for (int y = top; y < bottom; y++) {
            for (int x = left; x < right; x++) {
                assertEquals(0, mask.getRGB(x, y) >>> 24, "Dye at " + x + ", " + y);
            }
        }
    }

    private static JsonObject read(Path file) throws IOException {
        return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
    }

    private static String sha256(Path file) throws IOException, NoSuchAlgorithmException {
        byte[] hash = MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(file));
        return HexFormat.of().formatHex(hash);
    }
}
