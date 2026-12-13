package net.dumbcode.projectnublar.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.imageio.ImageIO;
import net.dumbcode.projectnublar.RepositoryFiles;
import org.junit.jupiter.api.Test;

/** Shipped syringe art, model branches and embryo donors. */
final class SyringeItemFilesTest {
    private static final Path GENERATED =
            RepositoryFiles.resolve(Path.of("common/src/generated/resources"));
    private static final Path ITEM =
            RepositoryFiles.resolve(
                    Path.of("common/src/main/resources/assets/projectnublar/textures/item"));
    private static final int SIZE = 16;
    private static final Set<Pixel> FILL =
            Set.of(
                    new Pixel(8, 6),
                    new Pixel(7, 7),
                    new Pixel(8, 7),
                    new Pixel(9, 7),
                    new Pixel(6, 8),
                    new Pixel(7, 8),
                    new Pixel(8, 8),
                    new Pixel(5, 9),
                    new Pixel(6, 9),
                    new Pixel(7, 9),
                    new Pixel(5, 10),
                    new Pixel(6, 10));
    private static final Map<Integer, Shades> SHADES =
            Map.of(
                    0xFF96_2C1C, new Shades(0xFF4A_90B8, 0xFF6E_C8F0, 0xFFDE_CE78),
                    0xFF75_140B, new Shades(0xFF39_708F, 0xFF55_9CBB, 0xFFAD_A05D),
                    0xFF53_0001, new Shades(0xFF28_4F65, 0xFF3C_6E84, 0xFF7A_7142),
                    0xFF3E_0812, new Shades(0xFF1E_3B4C, 0xFF2D_5263, 0xFF5B_5531));

    @Test
    void embryoSpriteMatchesTheOriginal() throws IOException, NoSuchAlgorithmException {
        Path sprite =
                RepositoryFiles.resolve(
                        Path.of(
                                "common/src/main/resources/assets/projectnublar/textures/item/syringe_embryo.png"));
        byte[] hash = MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(sprite));
        assertEquals(
                "78040db5d98e592e88ac9689120af7d2f39934303481611d9e831f5d5f1df745",
                HexFormat.of().formatHex(hash));
    }

    @Test
    void itemModelSelectsTheEmbryoDnaAndEmptyLooks() throws IOException {
        JsonObject model = read("assets/projectnublar/items/syringe.json").getAsJsonObject("model");
        assertEquals("projectnublar:embryo", model.get("component").getAsString());
        assertEquals("projectnublar:item/syringe_embryo", modelName(model, "on_true"));
        JsonObject dna = model.getAsJsonObject("on_false");
        assertEquals("projectnublar:dna_data", dna.get("component").getAsString());
        assertEquals("projectnublar:item/syringe_dna", modelName(dna, "on_true"));
        assertEquals("projectnublar:item/syringe", modelName(dna, "on_false"));
    }

    private static String modelName(JsonObject condition, String branch) {
        return condition.getAsJsonObject(branch).get("model").getAsString();
    }

    @Test
    void onlyChickenAndTurtleGiveEmbryos() throws IOException {
        var tag = read("data/projectnublar/tags/entity_type/embryo_entity.json");
        assertEquals(
                List.of("minecraft:chicken", "minecraft:turtle"),
                tag.getAsJsonArray("values").asList().stream()
                        .map(JsonElement::getAsString)
                        .sorted()
                        .toList());
    }

    private static JsonObject read(String path) throws IOException {
        return JsonParser.parseString(Files.readString(GENERATED.resolve(path))).getAsJsonObject();
    }

    @Test
    void theBlueYellowAndGlowFillsChangeOnlyTheFillPixels() throws IOException {
        BufferedImage red = sprite("syringe_blood");
        BufferedImage blue = sprite("syringe_blood_blue");
        BufferedImage glow = sprite("syringe_blood_glow");
        BufferedImage yellow = sprite("syringe_blood_yellow");
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                Pixel pixel = new Pixel(x, y);
                int original = red.getRGB(x, y);
                Shades expected =
                        FILL.contains(pixel)
                                ? SHADES.get(original)
                                : new Shades(original, original, original);
                assertNotNull(
                        expected,
                        () -> "Unknown fill colour 0x%08X at %s".formatted(original, pixel));
                assertEquals(expected.blue(), blue.getRGB(x, y), "blue " + pixel);
                assertEquals(expected.glow(), glow.getRGB(x, y), "glow " + pixel);
                assertEquals(expected.yellow(), yellow.getRGB(x, y), "yellow " + pixel);
            }
        }
    }

    @Test
    void theGlowLayerHoldsOnlyTheTwelveFillPixels() throws IOException {
        BufferedImage layer = sprite("syringe_fill_glow");
        BufferedImage glow = sprite("syringe_blood_glow");
        int opaque = 0;
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                Pixel pixel = new Pixel(x, y);
                int colour = layer.getRGB(x, y);
                if (FILL.contains(pixel)) {
                    assertEquals(255, colour >>> 24, pixel.toString());
                    assertEquals(glow.getRGB(x, y), colour, pixel.toString());
                    opaque++;
                } else {
                    assertEquals(0, colour >>> 24, pixel.toString());
                }
            }
        }
        assertEquals(12, opaque);
    }

    @Test
    void theRedFillKeepsItsFourReds() throws IOException {
        BufferedImage empty = sprite("syringe");
        BufferedImage red = sprite("syringe_blood");
        Set<Integer> reds = new HashSet<>();
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                Pixel pixel = new Pixel(x, y);
                int colour = red.getRGB(x, y);
                boolean filled = (empty.getRGB(x, y) >>> 24) == 0 && (colour >>> 24) == 255;
                assertEquals(FILL.contains(pixel), filled, pixel.toString());
                if (filled) {
                    reds.add(colour);
                }
            }
        }
        assertEquals(SHADES.keySet(), reds);
    }

    private static BufferedImage sprite(String name) throws IOException {
        BufferedImage image = ImageIO.read(ITEM.resolve(name + ".png").toFile());
        assertEquals(SIZE, image.getWidth(), name);
        assertEquals(SIZE, image.getHeight(), name);
        return image;
    }

    private record Pixel(int x, int y) {}

    private record Shades(int blue, int glow, int yellow) {}
}
