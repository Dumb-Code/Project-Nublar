package net.dumbcode.projectnublar.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import net.dumbcode.projectnublar.RepositoryFiles;
import org.junit.jupiter.api.Test;

class OreSeamFilesTest {
    private static final Path MODELS = RepositoryFiles.resolve(
            Path.of("common/src/main/resources/assets/projectnublar/models/block"));
    private static final Set<String> SIDES = Set.of("up", "down", "north", "south", "east", "west");

    @Test
    void fossilHostFillsTheBlockAndCullsEachFace() throws IOException {
        assertFullCubes("fossil_host", 1);
    }

    @Test
    void fossilOverlayCullsEachFace() throws IOException {
        assertFullCubes("fossil_overlay", 1);
    }

    @Test
    void bothAmberLayersFillTheBlockAndCullEachFace() throws IOException {
        assertFullCubes("fossil_base", 2);
    }

    private static void assertFullCubes(String model, int count) throws IOException {
        String json = Files.readString(MODELS.resolve(model + ".json"));
        JsonArray elements = JsonParser.parseString(json)
                .getAsJsonObject().getAsJsonArray("elements");
        assertEquals(count, elements.size(), model);
        for (var element : elements) {
            var cube = element.getAsJsonObject();
            assertEquals(JsonParser.parseString("[0,0,0]"), cube.get("from"), model + " from");
            assertEquals(JsonParser.parseString("[16,16,16]"), cube.get("to"), model + " to");
            var faces = cube.getAsJsonObject("faces");
            assertEquals(SIDES, faces.keySet(), model);
            for (String side : SIDES) {
                var face = faces.getAsJsonObject(side);
                assertEquals(JsonParser.parseString("[0,0,16,16]"), face.get("uv"),
                        model + " " + side + " UV");
                assertEquals(new JsonPrimitive(side), face.get("cullface"), model + " " + side);
            }
        }
    }
}
