package net.dumbcode.projectnublar.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.io.Reader;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.util.GsonHelper;
import org.junit.jupiter.api.Test;

/** Checks the generated fossil and amber registry names, switches and modifier order. */
class PlacedFeatureFilesTest {
    private static final String FOLDER = "/data/projectnublar/worldgen/placed_feature";
    private static final String SWITCH_TYPE = "projectnublar:config_switch";

    private static final List<String> NAMES =
            List.of("amber_ore", "single_ore", "skeleton_cluster", "small_cluster");

    @Test
    void fourPlacedFeatures() throws IOException {
        assertEquals(NAMES.stream().map(name -> name + "_placed.json").toList(),
                files(FOLDER).stream().map(path -> path.getFileName().toString()).toList());
    }

    @Test
    void fourConfiguredFeatures() throws IOException {
        assertEquals(NAMES.stream().map(name -> name + ".json").toList(),
                files("/data/projectnublar/worldgen/configured_feature").stream()
                        .map(path -> path.getFileName().toString()).toList());
    }

    @Test
    void everyNublarPlacedFeatureStartsWithItsSwitch() throws IOException {
        for (Path file : files(FOLDER)) {
            String name = file.getFileName().toString().replace("_placed.json", "");
            boolean amber = name.equals("amber_ore");
            JsonObject placed = read(file);
            assertEquals("projectnublar:" + name, placed.get("feature").getAsString());
            JsonArray modifiers = placed.getAsJsonArray("placement");
            var types = modifiers.asList().stream()
                    .map(entry -> entry.getAsJsonObject().get("type").getAsString()).toList();
            assertEquals(List.of(SWITCH_TYPE, "projectnublar:fossil_count", "minecraft:in_square",
                    "projectnublar:fossil_column", "minecraft:biome"), types);
            assertEquals(amber ? "amber_ore" : "fossil_ore",
                    modifiers.get(0).getAsJsonObject().get("switch").getAsString());
            JsonObject count = modifiers.get(1).getAsJsonObject();
            assertEquals(amber ? "amber" : name, count.get("key").getAsString());
            assertEquals(!amber, count.get("scaled_by_period_rarity").getAsBoolean());
        }
    }

    private static List<Path> files(String directory) throws IOException {
        URL folder = PlacedFeatureFilesTest.class.getResource(directory);
        assertNotNull(folder, directory + " is not on the test class path");
        List<Path> files;
        try (Stream<Path> list = Files.list(Path.of(folder.toURI()))) {
            files = list.filter(path -> path.toString().endsWith(".json")).sorted().toList();
        } catch (URISyntaxException e) {
            throw new IllegalStateException(e);
        }
        assertFalse(files.isEmpty(), "no feature in " + directory);
        return files;
    }

    private static JsonObject read(Path file) throws IOException {
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            return GsonHelper.parse(reader);
        }
    }
}
