package net.dumbcode.projectnublar.client;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/** Checks that imported DNA tube overlays are packaged and selected by their species. */
class TubeIconFilesTest {

    private static final String ASSETS = "/assets/projectnublar/";
    private static final String OVERLAYS = "item/dino_overlay/";
    private static final String TUBE_MODELS = "item/test_tube/";

    @Test
    void dilophosaurusHasATubeIcon() {
        checkTubeIcon("dilophosaurus");
    }

    @Test
    void brachiosaurusHasATubeIcon() {
        checkTubeIcon("brachiosaurus");
    }

    private static void checkTubeIcon(String species) {
        assertAll(
                species,
                () -> {
                    BufferedImage reference = readOverlay("tyrannosaurus_rex");
                    BufferedImage overlay = readOverlay(species);
                    assertEquals(reference.getWidth(), overlay.getWidth(), "Overlay width");
                    assertEquals(reference.getHeight(), overlay.getHeight(), "Overlay height");
                },
                () -> {
                    JsonObject model = readJson("models/" + TUBE_MODELS + species + ".json");
                    assertEquals(
                            "projectnublar:" + OVERLAYS + species,
                            model.getAsJsonObject("textures").get("layer1").getAsString());
                },
                () -> checkSelectionCase(species));
    }

    private static void checkSelectionCase(String species) throws IOException {
        JsonObject model = readJson("items/test_tube.json").getAsJsonObject("model");
        String expectedModel = "projectnublar:" + TUBE_MODELS + species;
        assertTrue(
                model.getAsJsonArray("cases").asList().stream()
                        .map(JsonElement::getAsJsonObject)
                        .filter(entry -> species.equals(entry.get("when").getAsString()))
                        .map(entry -> entry.getAsJsonObject("model").get("model").getAsString())
                        .anyMatch(expectedModel::equals),
                "Missing test tube model case for " + species);
    }

    private static BufferedImage readOverlay(String species) throws IOException {
        String path = "textures/" + OVERLAYS + species + ".png";
        try (InputStream input = openResource(path)) {
            BufferedImage image = ImageIO.read(input);
            assertNotNull(image, "Unreadable image " + path);
            return image;
        }
    }

    private static JsonObject readJson(String path) throws IOException {
        try (var reader = new InputStreamReader(openResource(path), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }

    private static InputStream openResource(String path) {
        InputStream input = TubeIconFilesTest.class.getResourceAsStream(ASSETS + path);
        assertNotNull(input, "Missing resource " + path);
        return input;
    }
}
