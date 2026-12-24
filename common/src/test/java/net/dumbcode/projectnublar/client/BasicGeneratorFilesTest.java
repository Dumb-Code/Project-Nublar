package net.dumbcode.projectnublar.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.dumbcode.projectnublar.RepositoryFiles;
import org.junit.jupiter.api.Test;

final class BasicGeneratorFilesTest {
    private static final Path ASSETS =
            RepositoryFiles.resolve(Path.of("common/src/main/resources/assets/projectnublar"));
    private static final Path GENERATED =
            RepositoryFiles.resolve(Path.of("common/src/generated/resources/assets/projectnublar"));
    private static final String MODEL = "projectnublar:block/basic_generator";
    private static final String BLOCK_MODEL = "projectnublar:block/basic_generator_dyeable";
    private static final String TEXTURE = "projectnublar:block/basic_generator";

    /** The cubes of the artist's Tabula model. */
    private static final int CUBES = 10;

    /** The size of a block, and of the UV space of a face, in model pixels. */
    private static final double BLOCK_PIXELS = 16.0;

    /** The y rotation of the model for each facing; north is the model as drawn. */
    private static final Map<String, Integer> Y_ROTATION =
            Map.of("north", 0, "east", 90, "south", 180, "west", 270);

    @Test
    void theFourFilesExist() {
        for (Path file :
                new Path[] {
                    GENERATED.resolve("blockstates/basic_generator.json"),
                    GENERATED.resolve("items/basic_generator.json"),
                    ASSETS.resolve("models/block/basic_generator.json"),
                    ASSETS.resolve("textures/block/basic_generator.png")
                }) {
            assertTrue(Files.isRegularFile(file), file.toString());
        }
    }

    @Test
    void everyFacingAndLitValueTurnsTheModelForItsDye() throws IOException {
        JsonObject variants =
                read(GENERATED.resolve("blockstates/basic_generator.json"))
                        .getAsJsonObject("variants");
        Set<String> expected = new HashSet<>();
        for (var facing : Y_ROTATION.entrySet()) {
            for (String lit : new String[] {"false", "true"}) {
                for (boolean dyed : new boolean[] {false, true}) {
                    String key = "dyed=" + dyed + ",facing=" + facing.getKey() + ",lit=" + lit;
                    expected.add(key);
                    JsonObject variant = variants.getAsJsonObject(key);
                    assertEquals(
                            dyed ? BLOCK_MODEL : MODEL, variant.get("model").getAsString(), key);
                    JsonElement y = variant.get("y");
                    assertEquals(facing.getValue(), y == null ? 0 : y.getAsInt(), key);
                }
            }
        }
        assertEquals(expected, variants.keySet());
    }

    @Test
    void theItemShowsTheBlockModel() throws IOException {
        JsonObject item =
                read(GENERATED.resolve("items/basic_generator.json"))
                        .getAsJsonObject("model")
                        .getAsJsonObject("fallback");
        assertEquals("minecraft:model", item.get("type").getAsString());
        assertEquals(MODEL, item.get("model").getAsString());
    }

    @Test
    void theModelHasTheTenCubesOnTheTextureWithUvsInRange() throws IOException {
        JsonObject model = read(ASSETS.resolve("models/block/basic_generator.json"));
        JsonObject textures = model.getAsJsonObject("textures");
        assertEquals("minecraft:block/iron_block", textures.get("particle").getAsString());
        var elements = model.getAsJsonArray("elements");
        assertEquals(CUBES, elements.size());
        for (JsonElement element : elements) {
            JsonObject faces = element.getAsJsonObject().getAsJsonObject("faces");
            for (var face : faces.entrySet()) {
                JsonObject body = face.getValue().getAsJsonObject();
                String slot = body.get("texture").getAsString();
                assertTrue(slot.startsWith("#"), slot);
                assertEquals(TEXTURE, textures.get(slot.substring(1)).getAsString(), slot);
                var uv = body.getAsJsonArray("uv");
                assertEquals(4, uv.size(), face.getKey());
                for (JsonElement value : uv) {
                    double number = value.getAsDouble();
                    assertTrue(
                            number >= 0.0 && number <= BLOCK_PIXELS, face.getKey() + " uv " + uv);
                }
            }
        }
    }

    private static JsonObject read(Path file) throws IOException {
        return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
    }
}
