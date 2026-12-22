package net.dumbcode.projectnublar.client.printer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import javax.imageio.ImageIO;
import net.dumbcode.projectnublar.RepositoryFiles;
import org.junit.jupiter.api.Test;

/** The printer needs one untinted top face and straight edges on the shell and stamp. */
final class EggPrintFilesTest {
    private static final Path ASSETS =
            RepositoryFiles.resolve(Path.of("common/src/main/resources/assets/projectnublar"));
    static final List<String> EGGS =
            List.of("round", "tall_3", "normal", "velociraptor", "tyrannosaurus");

    @Test
    void theCapModelHasOneUpFaceWithNoTint() throws IOException {
        JsonObject definition = read("items/egg_print_cap.json").getAsJsonObject("model");
        assertEquals("minecraft:model", definition.get("type").getAsString());
        assertEquals("projectnublar:item/egg_print_cap", definition.get("model").getAsString());
        assertFalse(definition.has("tints"));

        JsonObject model = read("models/item/egg_print_cap.json");
        JsonArray elements = model.getAsJsonArray("elements");
        assertEquals(1, elements.size());
        JsonObject box = elements.get(0).getAsJsonObject();
        assertFalse(box.has("rotation"));
        JsonObject faces = box.getAsJsonObject("faces");
        assertEquals(Set.of("up"), faces.keySet());
        JsonObject top = faces.getAsJsonObject("up");
        assertFalse(top.has("tintindex"));
        assertEquals("#texture", top.get("texture").getAsString());
        assertEquals(
                "projectnublar:item/egg/print_cap",
                model.getAsJsonObject("textures").get("texture").getAsString());
    }

    @Test
    void theCapTextureIsSolidCream() throws IOException {
        BufferedImage image =
                ImageIO.read(ASSETS.resolve("textures/item/egg/print_cap.png").toFile());
        assertNotNull(image);
        assertEquals(16, image.getWidth());
        assertEquals(16, image.getHeight());
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                assertEquals(0xFFF7_F1DD, image.getRGB(x, y), "pixel " + x + ", " + y);
            }
        }
    }

    @Test
    void noBoxOfTheFiveEggModelsHasARotation() throws IOException {
        for (String egg : EGGS) {
            for (String name : List.of(egg, egg + "_stamp")) {
                JsonArray boxes = elements(name);
                assertFalse(boxes.isEmpty(), name);
                for (JsonElement box : boxes) {
                    assertFalse(box.getAsJsonObject().has("rotation"), name);
                }
            }
        }
    }

    static JsonArray elements(String name) throws IOException {
        return read("models/egg/" + name + ".json").getAsJsonArray("elements");
    }

    private static JsonObject read(String file) throws IOException {
        return JsonParser.parseString(Files.readString(ASSETS.resolve(file))).getAsJsonObject();
    }
}
