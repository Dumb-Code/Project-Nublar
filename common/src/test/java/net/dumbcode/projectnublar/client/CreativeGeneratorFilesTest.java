package net.dumbcode.projectnublar.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.dumbcode.projectnublar.RepositoryFiles;
import org.junit.jupiter.api.Test;

final class CreativeGeneratorFilesTest {
    private static final Path GENERATED =
            RepositoryFiles.resolve(Path.of("common/src/generated/resources/assets/projectnublar"));
    private static final String MODEL = "projectnublar:block/creative_generator";

    @Test
    void placedBlockAndItemUseTheSameUnrotatedCube() throws IOException {
        var variants = read("blockstates").getAsJsonObject("variants");
        assertEquals(Set.of(""), variants.keySet());
        var variant = variants.getAsJsonObject("");
        assertEquals(Set.of("model"), variant.keySet());
        assertEquals(MODEL, variant.get("model").getAsString());

        var item = read("items").getAsJsonObject("model");
        assertEquals("minecraft:model", item.get("type").getAsString());
        assertEquals(MODEL, item.get("model").getAsString());
    }

    @Test
    void cubeUsesTheOriginalFaceAndParticleTextures() throws IOException {
        var model = read("models/block");
        assertEquals("minecraft:block/cube", model.get("parent").getAsString());
        var textures = model.getAsJsonObject("textures");
        var expected =
                Map.of(
                        "down", "bottom",
                        "up", "top",
                        "north", "front",
                        "east", "left",
                        "south", "bottom",
                        "west", "right",
                        "particle", "front");
        for (var slot : expected.entrySet()) {
            var texture =
                    new JsonPrimitive("projectnublar:block/coal_generator_" + slot.getValue());
            assertEquals(texture, textures.get(slot.getKey()), slot.getKey());
        }
    }

    @Test
    void allFiveGeneratorTexturesExist() {
        Path folder =
                RepositoryFiles.resolve(
                        Path.of("common/src/main/resources/assets/projectnublar/textures/block"));
        for (String name : List.of("bottom", "top", "front", "left", "right")) {
            Path file = folder.resolve("coal_generator_" + name + ".png");
            assertTrue(Files.isRegularFile(file), file.toString());
        }
    }

    private static JsonObject read(String folder) throws IOException {
        Path file = GENERATED.resolve(folder).resolve("creative_generator.json");
        return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
    }
}
