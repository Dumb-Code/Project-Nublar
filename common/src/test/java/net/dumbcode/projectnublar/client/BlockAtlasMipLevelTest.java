package net.dumbcode.projectnublar.client;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
import net.dumbcode.projectnublar.RepositoryFiles;
import org.junit.jupiter.api.Test;

/** Every block sprite must support vanilla's mip level 4 on the shared atlas. */
class BlockAtlasMipLevelTest {
    private static final int MIP_LEVEL = 4;
    private static final int ALIGNMENT = 1 << MIP_LEVEL;

    @Test
    void everyBlockTextureSupportsMipLevelFour() throws IOException {
        Path root =
                RepositoryFiles.resolve(
                        Path.of("common/src/main/resources/assets/projectnublar/textures/block"));
        List<Path> files;
        try (var paths = Files.walk(root)) {
            files = paths.filter(path -> path.toString().endsWith(".png")).sorted().toList();
        }
        assertFalse(files.isEmpty(), "No block textures in " + root);
        List<String> failures = new ArrayList<>();
        for (Path file : files) {
            var image = ImageIO.read(file.toFile());
            int width = image.getWidth();
            int height = image.getHeight();
            if (width % ALIGNMENT != 0 || height % ALIGNMENT != 0) {
                failures.add(root.relativize(file) + " " + width + "x" + height);
            }
        }
        assertTrue(
                failures.isEmpty(),
                () -> "Below mip level " + MIP_LEVEL + "\n" + String.join("\n", failures));
    }
}
