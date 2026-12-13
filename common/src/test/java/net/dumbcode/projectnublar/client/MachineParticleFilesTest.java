package net.dumbcode.projectnublar.client;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
import net.dumbcode.projectnublar.RepositoryFiles;
import org.junit.jupiter.api.Test;

/** A chip shows a quarter of its sprite, so a machine texture sheet would show whole parts. */
final class MachineParticleFilesTest {
    private static final int SPRITE_PIXELS = 16;
    private static final String MOD_PREFIX = "projectnublar:";

    @Test
    void everyParticleTextureOfABlockModelIsSixteenPixels() throws IOException {
        List<String> failures = new ArrayList<>();
        for (String source : List.of("main", "generated")) {
            Path root =
                    RepositoryFiles.resolve(
                            Path.of(
                                    "common/src",
                                    source,
                                    "resources/assets/projectnublar/models/block"));
            List<Path> models;
            try (var files = Files.walk(root)) {
                models = files.filter(path -> path.toString().endsWith(".json")).sorted().toList();
            }
            assertFalse(models.isEmpty(), "No block models in " + root);
            for (Path model : models) {
                checkParticle(model, failures);
            }
        }
        assertTrue(
                failures.isEmpty(),
                () -> "Expected 16x16 particles:\n" + String.join("\n", failures));
    }

    private static void checkParticle(Path model, List<String> failures) throws IOException {
        var textures =
                JsonParser.parseString(Files.readString(model))
                        .getAsJsonObject()
                        .getAsJsonObject("textures");
        if (textures == null || !textures.has("particle")) {
            return;
        }
        var particle = textures.get("particle");
        String id =
                particle.isJsonObject()
                        ? particle.getAsJsonObject().get("sprite").getAsString()
                        : particle.getAsString();
        if (!id.startsWith(MOD_PREFIX)) {
            return;
        }

        String path =
                "/assets/projectnublar/textures/" + id.substring(MOD_PREFIX.length()) + ".png";
        try (var input = MachineParticleFilesTest.class.getResourceAsStream(path)) {
            assertNotNull(input, model + " missing " + path);
            var image = ImageIO.read(input);
            assertNotNull(image, "Unreadable particle texture " + path);
            int width = image.getWidth();
            int height = image.getHeight();
            if (width != SPRITE_PIXELS || height != SPRITE_PIXELS) {
                failures.add(model.getFileName() + " " + id + " " + width + "x" + height);
            }
        }
    }
}
