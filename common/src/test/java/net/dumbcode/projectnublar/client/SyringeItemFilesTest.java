package net.dumbcode.projectnublar.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;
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
    private static final Path MAIN = RepositoryFiles.resolve(Path.of("common/src/main/resources"));
    private static final Path ITEM = MAIN.resolve("assets/projectnublar/textures/item");
    private static final String DEFINITION = "assets/projectnublar/items/syringe.json";
    private static final String MODELS = "assets/projectnublar/models/item/";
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
    void embryoSpriteIsTheAssetRepoSprite() throws IOException, NoSuchAlgorithmException {
        Path sprite = ITEM.resolve("syringe_embryo.png");
        byte[] hash = MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(sprite));
        assertEquals(
                "5becc92ca8b44eefc75ea9a0485fa47eb598d3369323a309da0fbfd6053d58ad",
                HexFormat.of().formatHex(hash));
    }

    @Test
    void theEmbryoSpriteChangesOnlyTheFillPixels() throws IOException {
        BufferedImage blood = sprite("syringe_blood");
        BufferedImage embryo = sprite("syringe_embryo");
        Set<Pixel> changed = new HashSet<>();
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                if (blood.getRGB(x, y) != embryo.getRGB(x, y)) {
                    changed.add(new Pixel(x, y));
                }
            }
        }
        assertEquals(FILL, changed);
    }

    @Test
    void itemModelSelectsTheEmbryoDnaAndEmptyLooks() throws IOException {
        JsonObject model = read(MAIN.resolve(DEFINITION)).getAsJsonObject("model");
        assertEquals("minecraft:condition", model.get("type").getAsString());
        assertEquals("minecraft:has_component", model.get("property").getAsString());
        assertEquals("projectnublar:embryo", model.get("component").getAsString());
        assertEquals(
                "projectnublar:item/syringe_embryo", modelName(model.getAsJsonObject("on_true")));
        JsonObject dna = model.getAsJsonObject("on_false");
        assertEquals("minecraft:condition", dna.get("type").getAsString());
        assertEquals("minecraft:has_component", dna.get("property").getAsString());
        assertEquals("projectnublar:dna_data", dna.get("component").getAsString());
        assertEquals("projectnublar:item/syringe", modelName(dna.getAsJsonObject("on_false")));
        JsonObject select = dna.getAsJsonObject("on_true");
        assertEquals("minecraft:select", select.get("type").getAsString());
        assertEquals("projectnublar:syringe_donor", select.get("property").getAsString());
        assertEquals(
                "projectnublar:item/syringe_dna", modelName(select.getAsJsonObject("fallback")));
    }

    @Test
    void theDonorListIsWrittenByHandAndDatagenWritesNone() {
        assertTrue(Files.isRegularFile(MAIN.resolve(DEFINITION)));
        assertTrue(Files.notExists(GENERATED.resolve(DEFINITION)));
    }

    @Test
    void eachBlueDonorPicksTheBlueFill() throws IOException {
        Map<String, JsonObject> cases = donorCases();
        for (String donor :
                List.of(
                        "minecraft:squid",
                        "minecraft:spider",
                        "minecraft:cave_spider",
                        "minecraft:nautilus")) {
            assertEquals("projectnublar:item/syringe_dna_blue", modelName(cases.get(donor)), donor);
        }
    }

    @Test
    void beeAndSilverfishPickThePaleYellowFill() throws IOException {
        Map<String, JsonObject> cases = donorCases();
        for (String donor : List.of("minecraft:bee", "minecraft:silverfish")) {
            assertEquals(
                    "projectnublar:item/syringe_dna_yellow", modelName(cases.get(donor)), donor);
        }
    }

    @Test
    void theGlowSquidPicksTheGlowSpriteThenTheFullBrightFill() throws IOException {
        JsonObject glow = donorCases().get("minecraft:glow_squid");
        assertNotNull(glow);
        assertEquals("minecraft:composite", glow.get("type").getAsString());
        JsonArray models = glow.getAsJsonArray("models");
        assertEquals(2, models.size());
        assertEquals(
                "projectnublar:item/syringe_dna_glow", modelName(models.get(0).getAsJsonObject()));
        assertEquals(
                "projectnublar:item/syringe_fill_glow", modelName(models.get(1).getAsJsonObject()));
    }

    @Test
    void aDonorInNoListKeepsTheRedFill() throws IOException {
        assertFalse(donorCases().containsKey("minecraft:cow"));
        assertEquals(
                "projectnublar:item/syringe_dna",
                modelName(donorSelect().getAsJsonObject("fallback")));
    }

    @Test
    void theFullBrightFillIsOneElementAtLightFifteen() throws IOException {
        JsonObject model = read(MAIN.resolve(MODELS + "syringe_fill_glow.json"));
        JsonArray elements = model.getAsJsonArray("elements");
        assertEquals(1, elements.size());
        JsonObject fill = elements.get(0).getAsJsonObject();
        assertEquals(15, fill.get("light_emission").getAsInt());
        assertEquals(JsonParser.parseString("[0, 0, 7.49]"), fill.get("from"));
        assertEquals(JsonParser.parseString("[16, 16, 8.51]"), fill.get("to"));
        JsonObject faces = fill.getAsJsonObject("faces");
        assertEquals(Set.of("north", "south"), faces.keySet());
        for (String face : faces.keySet()) {
            assertEquals("#layer0", faces.getAsJsonObject(face).get("texture").getAsString());
        }
        assertEquals(
                JsonParser.parseString("[16, 0, 0, 16]"), faces.getAsJsonObject("north").get("uv"));
        assertEquals(
                JsonParser.parseString("[0, 0, 16, 16]"), faces.getAsJsonObject("south").get("uv"));
    }

    @Test
    void everyCaseModelAndItsTextureExist() throws IOException {
        JsonObject model = read(MAIN.resolve(DEFINITION)).getAsJsonObject("model");
        assertTexture(model.getAsJsonObject("on_true"));
        JsonObject dna = model.getAsJsonObject("on_false");
        assertTexture(dna.getAsJsonObject("on_false"));
        JsonObject select = dna.getAsJsonObject("on_true");
        assertTexture(select.getAsJsonObject("fallback"));
        for (JsonElement entry : select.getAsJsonArray("cases")) {
            JsonObject branch = entry.getAsJsonObject().getAsJsonObject("model");
            if ("minecraft:composite".equals(branch.get("type").getAsString())) {
                for (JsonElement layer : branch.getAsJsonArray("models")) {
                    assertTexture(layer.getAsJsonObject());
                }
            } else {
                assertTexture(branch);
            }
        }
    }

    private static void assertTexture(JsonObject reference) throws IOException {
        String id = modelName(reference);
        String prefix = "projectnublar:item/";
        assertTrue(id.startsWith(prefix), id);
        String name = id.substring(prefix.length());
        Path root = name.equals("syringe_fill_glow") ? MAIN : GENERATED;
        JsonObject model = read(root.resolve(MODELS + name + ".json"));
        assertEquals("minecraft:item/generated", model.get("parent").getAsString(), name);
        if (root.equals(GENERATED)) {
            assertFalse(model.has("elements"), name);
        }
        String texture = name.replace("syringe_dna", "syringe_blood");
        assertEquals(
                prefix + texture,
                model.getAsJsonObject("textures").get("layer0").getAsString(),
                name);
        assertTrue(Files.isRegularFile(ITEM.resolve(texture + ".png")), texture);
    }

    private static JsonObject donorSelect() throws IOException {
        return read(MAIN.resolve(DEFINITION))
                .getAsJsonObject("model")
                .getAsJsonObject("on_false")
                .getAsJsonObject("on_true");
    }

    private static Map<String, JsonObject> donorCases() throws IOException {
        Map<String, JsonObject> cases = new HashMap<>();
        for (JsonElement entry : donorSelect().getAsJsonArray("cases")) {
            JsonObject branch = entry.getAsJsonObject();
            JsonArray donors = branch.getAsJsonArray("when");
            assertFalse(donors.isEmpty(), "Empty donor list");
            for (JsonElement value : donors) {
                String donor = value.getAsString();
                JsonObject previous = cases.put(donor, branch.getAsJsonObject("model"));
                assertNull(previous, "Duplicate donor " + donor);
            }
        }
        return Map.copyOf(cases);
    }

    private static String modelName(JsonObject model) {
        assertNotNull(model);
        assertEquals("minecraft:model", model.get("type").getAsString());
        return model.get("model").getAsString();
    }

    @Test
    void onlyChickenAndTurtleGiveEmbryos() throws IOException {
        var tag = read(GENERATED.resolve("data/projectnublar/tags/entity_type/embryo_entity.json"));
        assertEquals(
                List.of("minecraft:chicken", "minecraft:turtle"),
                tag.getAsJsonArray("values").asList().stream()
                        .map(JsonElement::getAsString)
                        .sorted()
                        .toList());
    }

    private static JsonObject read(Path path) throws IOException {
        return JsonParser.parseString(Files.readString(path)).getAsJsonObject();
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
