package net.dumbcode.projectnublar.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import net.dumbcode.projectnublar.RepositoryFiles;
import org.junit.jupiter.api.Test;

/**
 * Checks the Sequencer's glow mask and dark texture against the one pixel map that makes both
 * (D474, D483).
 */
class SequencerLookFilesTest {
    private static final Path BLOCK =
            RepositoryFiles.resolve(
                    Path.of("common/src/main/resources/assets/projectnublar/textures/block"));
    private static final Path MAP =
            RepositoryFiles.resolve(Path.of("tools/machine-looks/sequencer_lit_map.png"));
    private static final int SIZE = 128;

    @Test
    void bothLooksAndTheMapAreTheSizeOfTheTexture() throws IOException {
        for (Path file :
                new Path[] {texturePath("sequencer_glow"), texturePath("sequencer_dark"), MAP}) {
            assertTrue(Files.isRegularFile(file), file.toString());
            BufferedImage image = ImageIO.read(file.toFile());
            assertEquals(SIZE, image.getWidth(), file.toString());
            assertEquals(SIZE, image.getHeight(), file.toString());
        }
    }

    @Test
    void theGlowMaskIsTheTextureOnTheMapAndTransparentElsewhere() throws IOException {
        BufferedImage texture = read("sequencer");
        BufferedImage glow = read("sequencer_glow");
        BufferedImage map = ImageIO.read(MAP.toFile());
        int lights = 0;
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                String at = x + "," + y;
                if (isOpaque(map, x, y)) {
                    assertTrue(isOpaque(texture, x, y), "map pixel on a hole at " + at);
                    assertEquals(texture.getRGB(x, y), glow.getRGB(x, y), at);
                    lights++;
                } else {
                    assertEquals(0, alpha(glow, x, y), "glow outside the map at " + at);
                }
            }
        }
        assertTrue(lights > 0, "the map has no light");
    }

    @Test
    void everyLightIsDarkerInTheDarkTexture() throws IOException {
        BufferedImage texture = read("sequencer");
        BufferedImage dark = read("sequencer_dark");
        BufferedImage map = ImageIO.read(MAP.toFile());
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                if (isOpaque(map, x, y)) {
                    assertTrue(
                            luma(dark.getRGB(x, y)) < luma(texture.getRGB(x, y)),
                            "light not darker at " + x + "," + y);
                }
            }
        }
    }

    @Test
    void everyHousingPixelAboveTheDarkestColourIsDarker() throws IOException {
        BufferedImage texture = read("sequencer");
        BufferedImage dark = read("sequencer_dark");
        BufferedImage map = ImageIO.read(MAP.toFile());
        int darkest = Integer.MAX_VALUE;
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                if (isOpaque(texture, x, y)) {
                    darkest = Math.min(darkest, luma(texture.getRGB(x, y)));
                }
            }
        }

        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                int source = luma(texture.getRGB(x, y));
                if (isOpaque(texture, x, y) && !isOpaque(map, x, y) && source > darkest) {
                    assertTrue(
                            luma(dark.getRGB(x, y)) < source,
                            "housing not darker at " + x + "," + y);
                }
            }
        }
    }

    @Test
    void theDarkTextureKeepsTheAlphaOfTheTexture() throws IOException {
        BufferedImage texture = read("sequencer");
        BufferedImage dark = read("sequencer_dark");
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                assertEquals(alpha(texture, x, y), alpha(dark, x, y), x + "," + y);
            }
        }
    }

    private static Path texturePath(String name) {
        return BLOCK.resolve(name + ".png");
    }

    private static BufferedImage read(String name) throws IOException {
        return ImageIO.read(texturePath(name).toFile());
    }

    private static int alpha(BufferedImage image, int x, int y) {
        return image.getRGB(x, y) >>> 24;
    }

    private static boolean isOpaque(BufferedImage image, int x, int y) {
        return alpha(image, x, y) > 0;
    }

    /** Rec. 601 brightness, times 1000 to stay in whole numbers. */
    private static int luma(int argb) {
        int red = (argb >> 16) & 0xFF;
        int green = (argb >> 8) & 0xFF;
        int blue = argb & 0xFF;
        return 299 * red + 587 * green + 114 * blue;
    }
}
