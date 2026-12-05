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
 * (D474, D483), and its dye mask against the black pixels of the texture (F1.4 Task 9).
 */
class SequencerLookFilesTest {
    private static final Path BLOCK =
            RepositoryFiles.resolve(
                    Path.of("common/src/main/resources/assets/projectnublar/textures/block"));
    private static final Path MAP =
            RepositoryFiles.resolve(Path.of("tools/machine-looks/sequencer_lit_map.png"));
    private static final int SIZE = 128;

    /**
     * A texture pixel is black when its brightest channel is at most this: {@code BLACK_LIMIT} of
     * {@code tools/machine-looks/sequencer_looks.py}, a guess until the lead's check in game.
     */
    private static final int BLACK_LIMIT = 100;

    /** The grey of the brightest black pixel in the dye mask: white, the full dye colour. */
    private static final int FULL_GREY = 255;

    /** {@link #luma} counts in thousandths of a step, so one step of grey is this much luma. */
    private static final int LUMA_PER_STEP = 1000;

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

    /**
     * Every black section of the texture takes the dye (backlog F1.4, "Dye"), and nothing else
     * does: the dye mask is opaque exactly on the opaque pixels whose brightest channel is at most
     * {@link #BLACK_LIMIT}, less the lights of the map (a lamp or a screen is not paint), and every
     * mask pixel is a grey with hard alpha, which the game multiplies by the dye colour.
     */
    @Test
    void theDyeMaskIsEveryBlackPixelThatIsNotALight() throws IOException {
        Path file = texturePath("sequencer_dye_mask");
        assertTrue(Files.isRegularFile(file), file.toString());
        BufferedImage texture = read("sequencer");
        BufferedImage mask = ImageIO.read(file.toFile());
        assertEquals(SIZE, mask.getWidth(), "dye mask width");
        assertEquals(SIZE, mask.getHeight(), "dye mask height");
        BufferedImage map = ImageIO.read(MAP.toFile());
        int dyed = 0;
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                String at = x + "," + y;
                boolean black = isBlack(texture, x, y) && !isOpaque(map, x, y);
                assertEquals(black, isOpaque(mask, x, y), "dye mask pixel at " + at);
                if (black) {
                    int argb = mask.getRGB(x, y);
                    assertEquals(0xFF, argb >>> 24, "half alpha at " + at);
                    assertEquals(red(argb), green(argb), "not grey at " + at);
                    assertEquals(red(argb), blue(argb), "not grey at " + at);
                    dyed++;
                }
            }
        }
        assertTrue(dyed > 0, "the dye mask is empty");
    }

    /**
     * The dyed part keeps its shape: the brightest black pixel is white in the mask, and each other
     * one is as many steps darker as it is in the texture (to the nearest step), so the steps
     * between the black shades stay as the artist drew them.
     */
    @Test
    void theDyeMaskKeepsTheShadingStepsOfTheBlackPixels() throws IOException {
        BufferedImage texture = read("sequencer");
        BufferedImage mask = read("sequencer_dye_mask");
        int brightest = Integer.MIN_VALUE;
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                if (isOpaque(mask, x, y)) {
                    brightest = Math.max(brightest, luma(texture.getRGB(x, y)));
                }
            }
        }

        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                if (isOpaque(mask, x, y)) {
                    double gap = (brightest - luma(texture.getRGB(x, y))) / (double) LUMA_PER_STEP;
                    assertEquals(
                            FULL_GREY - gap,
                            red(mask.getRGB(x, y)),
                            0.5 + 1.0E-9,
                            "grey at " + x + "," + y);
                }
            }
        }
    }

    private static boolean isBlack(BufferedImage image, int x, int y) {
        int argb = image.getRGB(x, y);
        return isOpaque(image, x, y)
                && Math.max(red(argb), Math.max(green(argb), blue(argb))) <= BLACK_LIMIT;
    }

    private static int red(int argb) {
        return (argb >> 16) & 0xFF;
    }

    private static int green(int argb) {
        return (argb >> 8) & 0xFF;
    }

    private static int blue(int argb) {
        return argb & 0xFF;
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
