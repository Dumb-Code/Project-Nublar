package net.dumbcode.projectnublar.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.imageio.ImageIO;
import net.dumbcode.projectnublar.RepositoryFiles;
import net.dumbcode.projectnublar.api.fossil.FossilPiece;
import net.dumbcode.projectnublar.api.fossil.Quality;
import net.dumbcode.projectnublar.api.fossil.SpeciesPieces;
import org.junit.jupiter.api.Test;

class OreLookFilesTest {
    private static final Path GENERATED = RepositoryFiles.resolve(
            Path.of("common/src/generated/resources/assets/projectnublar"));
    private static final Path COPIES = GENERATED.resolve("textures/block/fossil_overlay_opacity");
    private static final List<String> HOSTS = List.of("stone", "deepslate", "sandstone");
    private static final List<Integer> LEVELS = List.of(25, 43, 72, 100);

    @Test
    void everyCaseHasFourLevelsAndEightRotationsWithEqualWeights() throws IOException {
        int blocks = 0;
        for (var species : SpeciesPieces.species()) {
            for (String host : HOSTS) {
                var cases = overlayCases(host, species.getPath());
                assertEquals(SpeciesPieces.of(species).size() * 4, cases.size());
                for (FossilPiece piece : SpeciesPieces.of(species)) {
                    for (Quality quality : Quality.values()) {
                        var condition = new JsonObject();
                        condition.addProperty("piece", piece.getSerializedName());
                        condition.addProperty("quality", quality.getName());
                        var variants = cases.get(condition);
                        assertNotNull(variants, condition.toString());
                        assertVariants(variants, piece, quality);
                    }
                }
                blocks++;
            }
        }
        assertEquals(18, blocks);
    }

    private static void assertVariants(JsonArray variants, FossilPiece piece,
                                       Quality quality) throws IOException {
        String key = piece.getSerializedName() + "/" + quality.getName();
        assertEquals(32, variants.size(), key);
        Set<String> expected = expectedVariants(piece, quality);
        for (var entry : variants) {
            var variant = entry.getAsJsonObject();
            assertTrue(Set.of("model", "weight", "x", "y").containsAll(variant.keySet()), key);
            assertEquals(1, integer(variant, "weight", 1));
            var model = model(variant);
            assertEquals(Set.of("parent", "textures"), model.keySet());
            assertEquals("projectnublar:block/fossil_overlay", model.get("parent").getAsString());
            var textures = model.getAsJsonObject("textures");
            assertEquals(Set.of("1"), textures.keySet());
            String look = textures.get("1").getAsString() + ":"
                    + integer(variant, "x", 0) + ":" + integer(variant, "y", 0);
            assertTrue(expected.remove(look), key + " unexpected " + look);
        }
        assertTrue(expected.isEmpty(), key);
    }

    private static Set<String> expectedVariants(FossilPiece piece, Quality quality) {
        Set<String> expected = new HashSet<>();
        String suffix = piece.folder() + "/" + quality.artFolder()
                + "/" + piece.getSerializedName();
        for (int level : LEVELS) {
            String root = level == 100 ? "fossil_overlay/"
                    : "fossil_overlay_opacity/" + level + "/";
            for (int x : List.of(0, 90)) {
                for (int y : List.of(0, 90, 180, 270)) {
                    expected.add("projectnublar:block/" + root + suffix + ":" + x + ":" + y);
                }
            }
        }
        return expected;
    }

    @Test
    void onlyTheOverlayFacesHaveTheTintIndex() throws IOException {
        Path models = RepositoryFiles.resolve(
                Path.of("common/src/main/resources/assets/projectnublar/models/block"));
        for (String part : List.of("fossil_host", "fossil_overlay")) {
            var elements = JsonParser.parseString(Files.readString(models.resolve(part + ".json")))
                    .getAsJsonObject().getAsJsonArray("elements");
            assertEquals(1, elements.size());
            var faces = elements.get(0).getAsJsonObject().getAsJsonObject("faces");
            assertEquals(Set.of("up", "down", "north", "south", "east", "west"), faces.keySet());
            for (var face : faces.entrySet()) {
                var fields = face.getValue().getAsJsonObject();
                if (part.equals("fossil_host")) {
                    assertEquals("#0", fields.get("texture").getAsString());
                    assertFalse(fields.has("tintindex"));
                } else {
                    assertEquals("#1", fields.get("texture").getAsString());
                    assertEquals(0, fields.get("tintindex").getAsInt());
                }
            }
        }
    }

    @Test
    void theFourQualitiesUseFourLooks() throws IOException {
        var cases = overlayCases("stone", "tyrannosaurus_rex");
        var looks = Map.of("pristine", "fresh", "common", "fossilized",
                "poor", "poor", "fragmented", "fragmented");
        for (var look : looks.entrySet()) {
            var condition = new JsonObject();
            condition.addProperty("piece", "tyrannosaurus_skull");
            condition.addProperty("quality", look.getKey());
            var variants = cases.get(condition);
            assertNotNull(variants, condition.toString());
            for (var variant : variants) {
                var textures = model(variant.getAsJsonObject()).getAsJsonObject("textures");
                assertTrue(textures.get("1").getAsString().endsWith(
                        "/tyrannosaurus_rex/" + look.getValue() + "/tyrannosaurus_skull"));
            }
        }
    }

    @Test
    void opacityCopiesHaveTheirAlpha() throws IOException {
        Path skull = Path.of("tyrannosaurus_rex/fresh/tyrannosaurus_skull.png");
        Path source = RepositoryFiles.resolve(Path.of("common/src/main/resources/assets/"
                + "projectnublar/textures/block/fossil_overlay").resolve(skull));
        var original = ImageIO.read(source.toFile());
        for (int level : List.of(25, 43, 72)) {
            Path file = COPIES.resolve(Integer.toString(level)).resolve(skull);
            var copy = ImageIO.read(file.toFile());
            int highest = 0;
            boolean transparent = false;
            for (int y = 0; y < original.getHeight(); y++) {
                for (int x = 0; x < original.getWidth(); x++) {
                    int pixel = original.getRGB(x, y);
                    int alpha = pixel >>> 24;
                    highest = Math.max(highest, alpha);
                    transparent |= alpha == 0;
                    int scaled = (alpha * level + 50) / 100;
                    assertEquals((scaled << 24) | (pixel & 0xFFFFFF), copy.getRGB(x, y));
                }
            }
            assertEquals(255, highest);
            assertTrue(transparent);
        }
    }

    @Test
    void everyPieceHasItsTwelveCopies() throws IOException {
        for (FossilPiece piece : FossilPiece.values()) {
            for (Quality quality : Quality.values()) {
                for (int level : List.of(25, 43, 72)) {
                    Path file = COPIES.resolve(Integer.toString(level)).resolve(piece.folder())
                            .resolve(quality.artFolder())
                            .resolve(piece.getSerializedName() + ".png");
                    assertTrue(Files.isRegularFile(file), file.toString());
                }
            }
        }
        try (var files = Files.walk(COPIES)) {
            assertEquals(216, files.filter(Files::isRegularFile).count());
        }
    }

    private static int integer(JsonObject json, String key, int fallback) {
        return json.has(key) ? json.get(key).getAsInt() : fallback;
    }

    private static Map<JsonObject, JsonArray> overlayCases(String host, String species)
            throws IOException {
        var state = read("blockstates/" + host + "_" + species + "_fossil.json");
        assertEquals(Set.of("multipart"), state.keySet());
        var parts = state.getAsJsonArray("multipart");
        var hostPart = parts.get(0).getAsJsonObject();
        assertEquals(Set.of("apply"), hostPart.keySet());
        var hostVariant = hostPart.getAsJsonObject("apply");
        assertEquals(Set.of("model"), hostVariant.keySet());
        var hostModel = model(hostVariant);
        assertEquals(Set.of("parent", "textures"), hostModel.keySet());
        assertEquals("projectnublar:block/fossil_host", hostModel.get("parent").getAsString());
        assertEquals("minecraft:block/" + host,
                hostModel.getAsJsonObject("textures").get("0").getAsString());

        Map<JsonObject, JsonArray> cases = new HashMap<>();
        for (int i = 1; i < parts.size(); i++) {
            var part = parts.get(i).getAsJsonObject();
            assertEquals(Set.of("when", "apply"), part.keySet());
            var when = part.getAsJsonObject("when");
            assertEquals(Set.of("piece", "quality"), when.keySet());
            assertFalse(cases.containsKey(when), when.toString());
            cases.put(when, part.getAsJsonArray("apply"));
        }
        return cases;
    }

    private static JsonObject model(JsonObject variant) throws IOException {
        String id = variant.get("model").getAsString();
        return read("models/" + id.substring("projectnublar:".length()) + ".json");
    }

    private static JsonObject read(String path) throws IOException {
        return JsonParser.parseString(Files.readString(GENERATED.resolve(path))).getAsJsonObject();
    }
}
