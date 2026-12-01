package net.dumbcode.projectnublar.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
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
    private static final List<Integer> LEVELS = List.of(15, 43, 72, 100);

    @Test
    void everyCaseHasFourLevelsAndEightRotationsWithEqualWeights() throws IOException {
        int blocks = 0;
        for (var species : SpeciesPieces.species()) {
            for (String host : HOSTS) {
                JsonObject cases = cases(host, species.getPath());
                assertEquals(SpeciesPieces.of(species).size() * 4, cases.size());
                for (FossilPiece piece : SpeciesPieces.of(species)) {
                    for (Quality quality : Quality.values()) {
                        assertVariants(cases, host, piece, quality);
                    }
                }
                blocks++;
            }
        }
        assertEquals(18, blocks);
    }

    private static void assertVariants(JsonObject cases, String host, FossilPiece piece,
                                       Quality quality) throws IOException {
        String key = "piece=" + piece.getSerializedName() + ",quality=" + quality.getName();
        assertTrue(cases.get(key).isJsonArray(), key);
        var variants = cases.getAsJsonArray(key);
        assertEquals(32, variants.size(), key);
        Set<String> expected = expectedVariants(piece, quality);
        for (var entry : variants) {
            var variant = entry.getAsJsonObject();
            assertEquals(1, integer(variant, "weight", 1));
            var model = model(variant);
            assertEquals("projectnublar:block/fossil_base", model.get("parent").getAsString());
            var textures = model.getAsJsonObject("textures");
            assertEquals("minecraft:block/" + host, textures.get("0").getAsString());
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
    void noCaseNamesTheBiomeGroup() throws IOException {
        for (var species : SpeciesPieces.species()) {
            for (String host : HOSTS) {
                for (String key : cases(host, species.getPath()).keySet()) {
                    assertFalse(key.contains("biome_group"), key);
                }
            }
        }
    }

    @Test
    void theFourQualitiesUseFourLooks() throws IOException {
        var cases = cases("stone", "tyrannosaurus_rex");
        var looks = Map.of("pristine", "fresh", "common", "fossilized",
                "poor", "poor", "fragmented", "fragmented");
        for (var look : looks.entrySet()) {
            String key = "piece=tyrannosaurus_skull,quality=" + look.getKey();
            var variants = cases.getAsJsonArray(key);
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
        for (int level : List.of(15, 43, 72)) {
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
                for (int level : List.of(15, 43, 72)) {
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

    private static JsonObject cases(String host, String species) throws IOException {
        return read("blockstates/" + host + "_" + species + "_fossil.json")
                .getAsJsonObject("variants");
    }

    private static JsonObject model(JsonObject variant) throws IOException {
        String id = variant.get("model").getAsString();
        return read("models/" + id.substring("projectnublar:".length()) + ".json");
    }

    private static JsonObject read(String path) throws IOException {
        return JsonParser.parseString(Files.readString(GENERATED.resolve(path))).getAsJsonObject();
    }
}
