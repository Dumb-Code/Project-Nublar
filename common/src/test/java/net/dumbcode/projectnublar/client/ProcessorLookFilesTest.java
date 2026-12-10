package net.dumbcode.projectnublar.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import javax.imageio.ImageIO;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.RepositoryFiles;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.client.processor.ProcessorRenderer;
import org.junit.jupiter.api.Test;

class ProcessorLookFilesTest {
    private static final int SIZE = 128;

    /**
     * A housing pixel of the dark texture, times its lit colour (D540): 30 % of the step to the old
     * 0.45, so 1 - 0.3 * 0.55.
     */
    private static final double BODY_FACTOR = 0.835;

    private static final float LIGHT_OFF_FACTOR = 0.25F;
    private static final float MIN_SATURATION = 0.5F;
    private static final float MIN_VALUE = 0.3F;
    private static final HueBand BLUE = new HueBand(190, 250);
    private static final HueBand GREEN = new HueBand(90, 150);
    private static final HueBand RED_LOW = new HueBand(0, 15);
    private static final HueBand RED_HIGH = new HueBand(345, 360);
    private static final Rect LOGO = new Rect(22, 10, 38, 21);
    private static final List<Rect> CASING_AND_PORTS =
            List.of(
                    new Rect(93, 76, 99, 76), new Rect(93, 81, 99, 81),
                    new Rect(93, 77, 93, 80), new Rect(99, 77, 99, 80),
                    new Rect(5, 107, 6, 112), new Rect(93, 83, 99, 83),
                    new Rect(104, 71, 110, 71), new Rect(5, 82, 11, 82),
                    new Rect(88, 84, 88, 84), new Rect(19, 87, 19, 87),
                    new Rect(65, 1, 70, 6), new Rect(73, 1, 78, 6));
    private static final List<Rect> SCREENS =
            List.of(new Rect(83, 76, 92, 82), new Rect(84, 34, 91, 39), new Rect(94, 77, 98, 80));
    private static final Path BLOCK =
            RepositoryFiles.resolve(
                    Path.of("common/src/main/resources/assets/projectnublar/textures/block"));

    @Test
    void bothTexturesAre128Square() throws IOException {
        for (String name : new String[] {"processor_dark", "processor_glow"}) {
            BufferedImage image = read(name);
            assertEquals(SIZE, image.getWidth(), name);
            assertEquals(SIZE, image.getHeight(), name);
        }
    }

    @Test
    void theGlowMaskHoldsOnlyMapPixels() throws IOException {
        BufferedImage source = read("processor");
        BufferedImage glow = read("processor_glow");
        int lights = 0;
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                int pixel = source.getRGB(x, y);
                boolean light = isMapPixel(pixel, x, y);
                assertEquals(light ? pixel : 0, glow.getRGB(x, y), x + "," + y);
                if (light) {
                    lights++;
                }
            }
        }
        assertTrue(lights > 0 && lights < SIZE * SIZE / 4, "mapped pixels: " + lights);
    }

    @Test
    void theDarkTextureIsDarkerEverywhere() throws IOException {
        BufferedImage source = read("processor");
        BufferedImage dark = read("processor_dark");
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                int pixel = source.getRGB(x, y);
                int unlit = dark.getRGB(x, y);
                String at = x + "," + y;
                assertEquals(pixel >>> 24, unlit >>> 24, at);
                if (isMapPixel(pixel, x, y)) {
                    // An even grey can raise a lamp's weakest channel. Its HSV value must fall
                    // or stay level, even when an individual channel rises.
                    assertTrue(value(unlit) <= value(pixel), at);
                } else {
                    for (int shift : new int[] {16, 8, 0}) {
                        int channel = (pixel >> shift) & 255;
                        assertEquals(Math.round(channel * BODY_FACTOR), (unlit >> shift) & 255, at);
                    }
                }
            }
        }
    }

    @Test
    void aMapPixelIsGreyOnTheDarkTexture() throws IOException {
        BufferedImage source = read("processor");
        BufferedImage dark = read("processor_dark");
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                int pixel = source.getRGB(x, y);
                if (isMapPixel(pixel, x, y)) {
                    Color color = new Color(pixel, true);
                    int grey = Math.round(value(pixel) * LIGHT_OFF_FACTOR);
                    int expected = new Color(grey, grey, grey, color.getAlpha()).getRGB();
                    assertEquals(expected, dark.getRGB(x, y), x + "," + y);
                }
            }
        }
    }

    @Test
    void theProcessorLookNamesBothFiles() {
        TestBootstrap.ensure();
        assertEquals(
                Constants.modLoc("textures/block/processor_dark.png"),
                ProcessorRenderer.LOOK.darkTexture());
        assertEquals(
                Constants.modLoc("textures/block/processor_glow.png"),
                ProcessorRenderer.LOOK.glowMask());
    }

    private static boolean isMapPixel(int pixel, int x, int y) {
        if (pixel >>> 24 == 0 || LOGO.contains(x, y)) {
            return false;
        }
        for (Rect face : CASING_AND_PORTS) {
            if (face.contains(x, y)) {
                return false;
            }
        }
        for (Rect face : SCREENS) {
            if (face.contains(x, y)) {
                return true;
            }
        }
        Color color = new Color(pixel);
        float[] hsv = Color.RGBtoHSB(color.getRed(), color.getGreen(), color.getBlue(), null);
        float hue = hsv[0] * 360;
        return hsv[1] >= MIN_SATURATION
                && hsv[2] >= MIN_VALUE
                && (BLUE.contains(hue)
                        || GREEN.contains(hue)
                        || RED_LOW.contains(hue)
                        || RED_HIGH.contains(hue));
    }

    private static int value(int argb) {
        Color color = new Color(argb);
        return Math.max(color.getRed(), Math.max(color.getGreen(), color.getBlue()));
    }

    private record HueBand(int start, int end) {
        boolean contains(float hue) {
            return hue >= start && hue <= end;
        }
    }

    private record Rect(int left, int top, int right, int bottom) {
        boolean contains(int x, int y) {
            return x >= left && x <= right && y >= top && y <= bottom;
        }
    }

    private static BufferedImage read(String name) throws IOException {
        return ImageIO.read(BLOCK.resolve(name + ".png").toFile());
    }
}
