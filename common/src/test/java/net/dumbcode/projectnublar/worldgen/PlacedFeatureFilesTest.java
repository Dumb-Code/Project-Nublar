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
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.minecraft.util.GsonHelper;
import org.junit.jupiter.api.Test;

/**
 * The generated placed features, {@code data/projectnublar/worldgen/placed_feature/*.json}
 * (engineering backlog M0.B00 "Worldgen switches"): the fossil ore switch goes first in each, so
 * with the switch off a new chunk gets none of them.
 */
class PlacedFeatureFilesTest {
    private static final String FOLDER = "/data/projectnublar/worldgen/placed_feature";
    private static final String SWITCH_TYPE = "projectnublar:config_switch";

    @Test
    void everyNublarPlacedFeatureStartsWithTheSwitch() throws IOException {
        List<String> problems = new ArrayList<>();
        for (Path file : placedFeatureFiles()) {
            String name = file.getFileName().toString();
            JsonArray placement = read(file).getAsJsonArray("placement");
            if (placement == null || placement.isEmpty()) {
                problems.add(name + ": no placement entry");
                continue;
            }
            JsonObject first = placement.get(0).getAsJsonObject();
            String type = GsonHelper.getAsString(first, "type", "");
            String switchName = GsonHelper.getAsString(first, "switch", "");
            if (!SWITCH_TYPE.equals(type) || !NublarConfig.FOSSIL_ORE_SWITCH.equals(switchName)) {
                problems.add(name + ": the first placement entry is " + first);
            }
        }
        assertEquals(List.of(), problems);
    }

    private static List<Path> placedFeatureFiles() throws IOException {
        URL folder = PlacedFeatureFilesTest.class.getResource(FOLDER);
        assertNotNull(folder, FOLDER + " is not on the test class path");
        List<Path> files;
        try (Stream<Path> list = Files.list(Path.of(folder.toURI()))) {
            files = list.filter(path -> path.toString().endsWith(".json")).sorted().toList();
        } catch (URISyntaxException e) {
            throw new IllegalStateException(e);
        }
        assertFalse(files.isEmpty(), "no placed feature in " + FOLDER);
        return files;
    }

    private static JsonObject read(Path file) throws IOException {
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            return GsonHelper.parse(reader);
        }
    }
}
