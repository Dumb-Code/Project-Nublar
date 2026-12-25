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
import java.nio.ByteBuffer;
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
import java.util.stream.Collectors;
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
    private static final Path APPROVED_DINO_EMBRYO =
            RepositoryFiles.resolve(
                    Path.of("common/src/test/resources/item-art/dino-embryo-syringe-approved.png"));
    private static final int SIZE = 16;

    /** The whole syringes; {@code syringe_fill_glow} is a fill without a needle. */
    private static final List<String> SYRINGES =
            List.of(
                    "syringe",
                    "syringe_blood",
                    "syringe_blood_blue",
                    "syringe_blood_glow",
                    "syringe_blood_yellow",
                    "syringe_embryo",
                    "syringe_dino_embryo");

    private static final Set<Pixel> FILL =
            Set.of(
                    new Pixel(5, 5),
                    new Pixel(6, 5),
                    new Pixel(5, 6),
                    new Pixel(6, 6),
                    new Pixel(7, 6),
                    new Pixel(6, 7),
                    new Pixel(7, 7),
                    new Pixel(8, 7),
                    new Pixel(7, 8),
                    new Pixel(8, 8),
                    new Pixel(9, 8),
                    new Pixel(8, 9));
    private static final Map<Integer, Shades> SHADES =
            Map.of(
                    0xFF96_2C1C, new Shades(0xFF4A_90B8, 0xFF6E_C8F0, 0xFFDE_CE78),
                    0xFF75_140B, new Shades(0xFF39_708F, 0xFF55_9CBB, 0xFFAD_A05D),
                    0xFF53_0001, new Shades(0xFF28_4F65, 0xFF3C_6E84, 0xFF7A_7142),
                    0xFF3E_0812, new Shades(0xFF1E_3B4C, 0xFF2D_5263, 0xFF5B_5531));

    /** The columns that the test tube icon of each species moves left on the syringe. */
    private static final Map<String, Integer> ICON_SHIFTS =
            Map.of(
                    "tyrannosaurus_rex", 7,
                    "triceratops", 8,
                    "brachiosaurus", 9,
                    "dilophosaurus", 6);

    @Test
    void embryoSpriteIsTheAssetRepoSpriteTurnedClockwise()
            throws IOException, NoSuchAlgorithmException {
        BufferedImage embryo = sprite("syringe_embryo");
        ByteBuffer turnedBack = ByteBuffer.allocate(SIZE * SIZE * Integer.BYTES);
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                turnedBack.putInt(embryo.getRGB(SIZE - 1 - y, x));
            }
        }
        byte[] hash = MessageDigest.getInstance("SHA-256").digest(turnedBack.array());
        assertEquals(
                "627d264c400def0fd0b0fc642ea16ce1f46c4a7711ca9369bfe94f9826758fe1",
                HexFormat.of().formatHex(hash));
    }

    @Test
    void theNeedleTipIsAtTheTopLeftOfEverySyringeSprite() throws IOException {
        int far = SIZE - 1;
        for (String name : SYRINGES) {
            BufferedImage syringe = sprite(name);
            int tip = cornerDistance(syringe, 0, 0);
            assertTrue(tip < cornerDistance(syringe, far, 0), name);
            assertTrue(tip < cornerDistance(syringe, 0, far), name);
            assertTrue(tip < cornerDistance(syringe, far, far), name);
        }
    }

    /** Returns the steps from a corner to the nearest opaque pixel. */
    private static int cornerDistance(BufferedImage image, int cornerX, int cornerY) {
        int nearest = Integer.MAX_VALUE;
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                if (image.getRGB(x, y) >>> 24 == 255) {
                    nearest = Math.min(nearest, Math.abs(x - cornerX) + Math.abs(y - cornerY));
                }
            }
        }
        return nearest;
    }

    @Test
    void theEmbryoSpriteChangesOnlyTheFillPixels() throws IOException {
        assertEquals(FILL, changedPixels(sprite("syringe_blood"), sprite("syringe_embryo")));
    }

    @Test
    void theDinoEmbryoSpriteChangesOnlyTheTwelveFillPixels() throws IOException {
        assertEquals(FILL, changedPixels(sprite("syringe_embryo"), sprite("syringe_dino_embryo")));
    }

    @Test
    void theDinoEmbryoSpriteIsTheApprovedSprite() throws IOException {
        BufferedImage approved = ImageIO.read(APPROVED_DINO_EMBRYO.toFile());
        assertEquals(SIZE, approved.getWidth());
        assertEquals(SIZE, approved.getHeight());
        assertEquals(Set.of(), changedPixels(approved, sprite("syringe_dino_embryo")));
    }

    private static Set<Pixel> changedPixels(BufferedImage before, BufferedImage after) {
        Set<Pixel> changed = new HashSet<>();
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                if (before.getRGB(x, y) != after.getRGB(x, y)) {
                    changed.add(new Pixel(x, y));
                }
            }
        }
        return changed;
    }

    @Test
    void eachSpeciesIconStartsAtTheLeftEdgeAndKeepsItsPixels() throws IOException {
        for (var entry : ICON_SHIFTS.entrySet()) {
            String species = entry.getKey();
            int shift = entry.getValue();
            BufferedImage icon = sprite("dino_overlay/" + species);
            BufferedImage moved = sprite("syringe_dino_overlay/" + species);
            boolean touchesLeftEdge = false;
            for (int y = 0; y < SIZE; y++) {
                touchesLeftEdge |= moved.getRGB(0, y) >>> 24 == 255;
                for (int x = 0; x < SIZE; x++) {
                    String at = species + " " + new Pixel(x, y);
                    if (x < shift) {
                        assertEquals(0, icon.getRGB(x, y) >>> 24, "cut off: " + at);
                    }
                    int expected = x + shift < SIZE ? icon.getRGB(x + shift, y) : 0;
                    assertEquals(expected, moved.getRGB(x, y), at);
                }
            }
            assertTrue(touchesLeftEdge, species);
        }
    }

    @Test
    void itemModelSelectsTheEmbryoDnaAndEmptyLooks() throws IOException {
        JsonObject root = definition();
        assertEquals("minecraft:condition", root.get("type").getAsString());
        assertEquals("minecraft:has_component", root.get("property").getAsString());
        assertEquals("projectnublar:dino_data", root.get("component").getAsString());
        JsonObject model = birdAndDnaLooks();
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
    void everyIconSpeciesHasItsCase() throws IOException {
        JsonObject select = speciesSelect();
        assertEquals("minecraft:select", select.get("type").getAsString());
        assertEquals("projectnublar:test_tube_overlay", select.get("property").getAsString());
        Map<String, JsonObject> cases = casesOf(select);
        assertEquals(iconSpecies("dino_overlay"), cases.keySet());
        assertEquals(iconSpecies("syringe_dino_overlay"), cases.keySet());
        cases.forEach((species, model) ->
                assertEquals(
                        "projectnublar:item/syringe_dino_embryo/" + species, modelName(model)));
    }

    private static Set<String> iconSpecies(String folder) throws IOException {
        try (var files = Files.list(ITEM.resolve(folder))) {
            return files.map(file -> file.getFileName().toString().replace(".png", ""))
                    .collect(Collectors.toUnmodifiableSet());
        }
    }

    @Test
    void aSpeciesWithNoIconShowsThePlainDinoEmbryoSyringe() throws IOException {
        JsonObject select = speciesSelect();
        Map<String, JsonObject> cases = casesOf(select);
        assertFalse(cases.containsKey("velociraptor"));
        assertFalse(cases.containsKey("gallimimus"));
        JsonObject fallback = select.getAsJsonObject("fallback");
        assertEquals("projectnublar:item/syringe_dino_embryo", modelName(fallback));
        assertTexture(fallback);
    }

    @Test
    void eachDinoEmbryoModelHasTheFillThenTheIcon() throws IOException {
        for (String species : ICON_SHIFTS.keySet()) {
            JsonObject model =
                    read(GENERATED.resolve(MODELS + "syringe_dino_embryo/" + species + ".json"));
            JsonObject layers = model.getAsJsonObject("textures");
            assertEquals(Set.of("layer0", "layer1"), layers.keySet(), species);
            assertEquals(
                    "projectnublar:item/syringe_dino_embryo",
                    layers.get("layer0").getAsString(),
                    species);
            assertEquals(
                    "projectnublar:item/syringe_dino_overlay/" + species,
                    layers.get("layer1").getAsString());
            assertTrue(Files.isRegularFile(ITEM.resolve("syringe_dino_embryo.png")));
            assertTrue(
                    Files.isRegularFile(ITEM.resolve("syringe_dino_overlay/" + species + ".png")),
                    species);
        }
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
    void everyGlowElementHasSixFacesAndFullEmission() throws IOException {
        for (JsonObject element : glowElements()) {
            assertEquals(15, element.get("light_emission").getAsInt());
            JsonObject faces = element.getAsJsonObject("faces");
            assertEquals(Set.of("north", "south", "west", "east", "up", "down"), faces.keySet());
            for (String face : faces.keySet()) {
                assertEquals("#layer0", faces.getAsJsonObject(face).get("texture").getAsString());
            }
        }
    }

    @Test
    void theGlowElementsCoverEveryFillPixelAndNoOther() throws IOException {
        Set<Pixel> covered = new HashSet<>();
        for (JsonObject element : glowElements()) {
            GlowRow row = GlowRow.of(element);
            for (int x = row.left(); x < row.right(); x++) {
                assertTrue(covered.add(new Pixel(x, row.y())), "Two elements at " + x + " " + row);
            }
            JsonObject faces = element.getAsJsonObject("faces");
            assertUv(faces, "north", row.right(), row.y(), row.left());
            assertUv(faces, "up", row.left(), row.y(), row.right());
            assertUv(faces, "down", row.left(), row.y(), row.right());
            assertUv(faces, "west", row.left(), row.y(), row.left() + 1);
            assertUv(faces, "east", row.right() - 1, row.y(), row.right());
        }
        assertEquals(FILL, covered);
    }

    /** The unlit fill of the sprite below ends on whole pixels and at depths 7.5 and 8.5. */
    @Test
    void theGlowLiesOutsideTheUnlitFillOnEverySide() throws IOException {
        for (JsonObject element : glowElements()) {
            GlowRow row = GlowRow.of(element);
            double[] from = corner(element, "from");
            double[] to = corner(element, "to");
            double[] unlitFrom = {row.left(), SIZE - 1 - row.y(), 7.5};
            double[] unlitTo = {row.right(), SIZE - row.y(), 8.5};
            for (int axis = 0; axis < from.length; axis++) {
                assertGap(unlitFrom[axis] - from[axis], row);
                assertGap(to[axis] - unlitTo[axis], row);
            }
        }
    }

    @Test
    void noTwoGlowElementsOfAdjacentRowsShareAPlane() throws IOException {
        List<JsonObject> elements = glowElements();
        assertEquals(
                List.of(
                        new GlowRow(5, 7, 5),
                        new GlowRow(5, 8, 6),
                        new GlowRow(6, 9, 7),
                        new GlowRow(7, 10, 8),
                        new GlowRow(8, 9, 9)),
                elements.stream().map(GlowRow::of).toList());
        for (int i = 1; i < elements.size(); i++) {
            for (String end : List.of("from", "to")) {
                double[] above = corner(elements.get(i - 1), end);
                double[] below = corner(elements.get(i), end);
                for (int axis = 0; axis < above.length; axis++) {
                    assertTrue(Math.abs(above[axis] - below[axis]) > 0.005, end + " of row " + i);
                }
            }
        }
    }

    /** Requires a gap that separates two faces and stays too small to see. */
    private static void assertGap(double gap, GlowRow row) {
        assertTrue(gap > 0.005 && gap < 0.025, "Gap " + gap + " at " + row);
    }

    private static void assertUv(JsonObject faces, String face, int startU, int y, int endU) {
        JsonArray expected = new JsonArray();
        List.of(startU, y, endU, y + 1).forEach(expected::add);
        assertEquals(expected, faces.getAsJsonObject(face).get("uv"), face);
    }

    private static List<JsonObject> glowElements() throws IOException {
        JsonObject model = read(MAIN.resolve(MODELS + "syringe_fill_glow.json"));
        return model.getAsJsonArray("elements").asList().stream()
                .map(JsonElement::getAsJsonObject)
                .toList();
    }

    private static double[] corner(JsonObject element, String end) {
        return element.getAsJsonArray(end).asList().stream()
                .mapToDouble(JsonElement::getAsDouble)
                .toArray();
    }

    @Test
    void everyCaseModelAndItsTextureExist() throws IOException {
        assertTexture(speciesSelect().getAsJsonObject("fallback"));
        for (JsonObject species : casesOf(speciesSelect()).values()) {
            assertTexture(species);
        }
        JsonObject model = birdAndDnaLooks();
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
        List<String> textures = layerTextures(name);
        JsonObject layers = model.getAsJsonObject("textures");
        assertEquals(textures.size(), layers.size(), name);
        for (int layer = 0; layer < textures.size(); layer++) {
            String texture = textures.get(layer);
            assertEquals(prefix + texture, layers.get("layer" + layer).getAsString(), name);
            assertTrue(Files.isRegularFile(ITEM.resolve(texture + ".png")), texture);
        }
    }

    /** Returns the textures of a syringe model, the lowest layer first. */
    private static List<String> layerTextures(String model) {
        String dinoEmbryo = "syringe_dino_embryo";
        if (model.startsWith(dinoEmbryo + "/")) {
            String species = model.substring(dinoEmbryo.length() + 1);
            return List.of(dinoEmbryo, "syringe_dino_overlay/" + species);
        }
        return List.of(model.replace("syringe_dna", "syringe_blood"));
    }

    private static JsonObject definition() throws IOException {
        return read(MAIN.resolve(DEFINITION)).getAsJsonObject("model");
    }

    /** Returns the looks of a syringe with a genome, by species. */
    private static JsonObject speciesSelect() throws IOException {
        return definition().getAsJsonObject("on_true");
    }

    /** Returns the looks of a syringe with no genome: bird embryo, DNA sample or empty. */
    private static JsonObject birdAndDnaLooks() throws IOException {
        return definition().getAsJsonObject("on_false");
    }

    private static JsonObject donorSelect() throws IOException {
        return birdAndDnaLooks().getAsJsonObject("on_false").getAsJsonObject("on_true");
    }

    private static Map<String, JsonObject> donorCases() throws IOException {
        return casesOf(donorSelect());
    }

    private static Map<String, JsonObject> casesOf(JsonObject select) {
        Map<String, JsonObject> cases = new HashMap<>();
        for (JsonElement entry : select.getAsJsonArray("cases")) {
            JsonObject branch = entry.getAsJsonObject();
            JsonArray values = branch.getAsJsonArray("when");
            assertFalse(values.isEmpty(), "Empty case");
            for (JsonElement element : values) {
                String value = element.getAsString();
                JsonObject previous = cases.put(value, branch.getAsJsonObject("model"));
                assertNull(previous, "Duplicate case " + value);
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

    @Test
    void theDinoEmbryoSyringeHasTheNameOfItsSpecies() throws IOException {
        JsonObject lang = read(GENERATED.resolve("assets/projectnublar/lang/en_us.json"));
        assertEquals(
                "%s Embryo Syringe",
                lang.get("item.projectnublar.syringe.dino_embryo").getAsString());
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

    /** The run of sprite pixels that one glow element shows on its south face. */
    private record GlowRow(int left, int right, int y) {
        static GlowRow of(JsonObject element) {
            JsonArray uv =
                    element.getAsJsonObject("faces").getAsJsonObject("south").getAsJsonArray("uv");
            int y = uv.get(1).getAsInt();
            assertEquals(y + 1, uv.get(3).getAsInt(), "An element shows one row");
            return new GlowRow(uv.get(0).getAsInt(), uv.get(2).getAsInt(), y);
        }
    }

    private record Shades(int blue, int glow, int yellow) {}
}
