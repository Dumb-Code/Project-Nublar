package net.dumbcode.projectnublar.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import net.dumbcode.projectnublar.RepositoryFiles;
import org.junit.jupiter.api.Test;

/** The item sprites for the Leveling Sensor and the eggs. */
final class LevelingSensorFilesTest {
    private static final Path ITEMS =
            RepositoryFiles.resolve(
                    Path.of("common/src/main/resources/assets/projectnublar/textures/item"));

    @Test
    void theSensorSpriteIsSixteenSquareWithArt() throws IOException {
        Path file = ITEMS.resolve("leveling_sensor.png");
        BufferedImage sprite = ImageIO.read(file.toFile());
        assertNotNull(sprite, file.toString());
        assertEquals(16, sprite.getWidth());
        assertEquals(16, sprite.getHeight());

        int opaque = 0;
        for (int y = 0; y < sprite.getHeight(); y++) {
            for (int x = 0; x < sprite.getWidth(); x++) {
                if ((sprite.getRGB(x, y) >>> 24) == 255) {
                    opaque++;
                }
            }
        }
        assertTrue(opaque > 20, "Leveling Sensor has only " + opaque + " opaque pixels");
    }

    @Test
    void theArtificialEggSpriteIsGone() {
        assertTrue(Files.notExists(ITEMS.resolve("artificial_egg.png")));
    }

    @Test
    void theEggSpritesOfTheOtherItemsAreStillThere() {
        assertTrue(Files.isRegularFile(ITEMS.resolve("cracked_artificial_egg.png")));
        assertTrue(Files.isRegularFile(ITEMS.resolve("unincubated_egg.png")));
        assertTrue(Files.isRegularFile(ITEMS.resolve("incubated_egg.png")));
    }
}
