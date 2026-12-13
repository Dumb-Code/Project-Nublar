package net.dumbcode.projectnublar.client;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import javax.imageio.ImageIO;
import net.dumbcode.projectnublar.TooltipFamily;
import org.junit.jupiter.api.Test;

/** Set B tooltip sprites and their vanilla 26.2 nine-slice geometry (D592). */
final class TooltipSpriteFilesTest {
    private static final String VANILLA = "/assets/minecraft/textures/gui/sprites/tooltip/";
    private static final String SPRITES = "/assets/projectnublar/textures/gui/sprites/tooltip/";
    private static final int SIZE = 100;
    private static final int BACKGROUND_ALPHA = 240;
    private static final double BACKGROUND_SHARE = 0.11;
    private static final int CHANNEL_TOLERANCE = 2;
    private static final Map<String, Color> NAME_COLOURS =
            Map.of(
                    "fossils", new Color(0xBF_A2_7A),
                    "amber", new Color(0xFF_96_3A),
                    "dna", new Color(0x4C_D9_8E),
                    "syringes", new Color(0xF0_5A_3C),
                    "eggs", new Color(0xA9_D3_8A),
                    "machines", new Color(0x8C_9D_B5),
                    "upgrades", new Color(0xE0_50_7C),
                    "power", new Color(0x4F_86_FF));

    @Test
    void everyFamilyHasItsPairAndVanillasScaling() throws IOException {
        for (String id : NAME_COLOURS.keySet()) {
            checkSprite(id, "background.png", 9);
            checkSprite(id, "frame.png", 10);
        }
    }

    private static void checkSprite(String id, String file, int border) throws IOException {
        String path = SPRITES + id + "_" + file;
        BufferedImage sprite = image(path);
        assertEquals(SIZE, sprite.getWidth(), path);
        assertEquals(SIZE, sprite.getHeight(), path);

        try (InputStream actual = resource(path + ".mcmeta");
                InputStream vanilla = resource(VANILLA + file + ".mcmeta")) {
            byte[] metadata = actual.readAllBytes();
            assertArrayEquals(vanilla.readAllBytes(), metadata, path);
            JsonObject scaling =
                    JsonParser.parseString(new String(metadata, StandardCharsets.UTF_8))
                            .getAsJsonObject()
                            .getAsJsonObject("gui")
                            .getAsJsonObject("scaling");
            assertEquals("nine_slice", scaling.get("type").getAsString(), path);
            assertEquals(SIZE, scaling.get("width").getAsInt(), path);
            assertEquals(SIZE, scaling.get("height").getAsInt(), path);
            assertEquals(border, scaling.get("border").getAsInt(), path);
            assertEquals(
                    file.equals("frame.png"),
                    scaling.has("stretch_inner") && scaling.get("stretch_inner").getAsBoolean(),
                    path);
        }
    }

    @Test
    void theBackgroundIsADarkShadeOfTheFamilyColour() throws IOException {
        BufferedImage vanilla = image(VANILLA + "background.png");
        for (var family : NAME_COLOURS.entrySet()) {
            BufferedImage background = image(SPRITES + family.getKey() + "_background.png");
            Color name = family.getValue();
            int shade =
                    new Color(
                                    (int) (BACKGROUND_SHARE * name.getRed()),
                                    (int) (BACKGROUND_SHARE * name.getGreen()),
                                    (int) (BACKGROUND_SHARE * name.getBlue()),
                                    BACKGROUND_ALPHA)
                            .getRGB();
            for (int y = 0; y < SIZE; y++) {
                for (int x = 0; x < SIZE; x++) {
                    int pixel = background.getRGB(x, y);
                    String where = family.getKey() + " at " + x + "," + y;
                    if (vanilla.getRGB(x, y) >>> 24 == 0) {
                        assertEquals(0, pixel >>> 24, where);
                    } else {
                        assertEquals(shade, pixel, where);
                    }
                }
            }
        }
    }

    @Test
    void theFrameKeepsTheFamilyHue() throws IOException {
        BufferedImage vanilla = image(VANILLA + "frame.png");
        for (var family : NAME_COLOURS.entrySet()) {
            BufferedImage frame = image(SPRITES + family.getKey() + "_frame.png");
            Color name = family.getValue();
            for (int y = 0; y < SIZE; y++) {
                for (int x = 0; x < SIZE; x++) {
                    String where = family.getKey() + " at " + x + "," + y;
                    Color original = new Color(vanilla.getRGB(x, y), true);
                    Color actual = new Color(frame.getRGB(x, y), true);
                    assertEquals(original.getAlpha(), actual.getAlpha(), where);
                    if (original.getAlpha() == 0) {
                        continue;
                    }
                    double brightness =
                            Math.max(
                                            original.getRed(),
                                            Math.max(original.getGreen(), original.getBlue()))
                                    / 255.0;
                    assertEquals(
                            name.getRed() * brightness, actual.getRed(), CHANNEL_TOLERANCE, where);
                    assertEquals(
                            name.getGreen() * brightness,
                            actual.getGreen(),
                            CHANNEL_TOLERANCE,
                            where);
                    assertEquals(
                            name.getBlue() * brightness,
                            actual.getBlue(),
                            CHANNEL_TOLERANCE,
                            where);
                }
            }
        }
    }

    @Test
    void everyFamilyOfTheEnumHasItsSpritePair() {
        for (TooltipFamily family : TooltipFamily.values()) {
            String path = SPRITES + family.styleId().getPath();
            assertNotNull(getClass().getResource(path + "_background.png"), path);
            assertNotNull(getClass().getResource(path + "_frame.png"), path);
        }
    }

    private static BufferedImage image(String path) throws IOException {
        try (InputStream input = resource(path)) {
            BufferedImage image = ImageIO.read(input);
            assertNotNull(image, path);
            return image;
        }
    }

    private static InputStream resource(String path) {
        InputStream input = TooltipSpriteFilesTest.class.getResourceAsStream(path);
        assertNotNull(input, path);
        return input;
    }
}
