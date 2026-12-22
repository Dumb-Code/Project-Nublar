package net.dumbcode.projectnublar.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.RepositoryFiles;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.client.processor.ProcessorRenderer;
import org.junit.jupiter.api.Test;

class ProcessorLookFilesTest {
    private static final int SIZE = 128;
    private static final int TRACK = 0xFF383A51;
    private static final Rect FOSSIL = new Rect(83, 76, 92, 83);
    private static final Rect PROGRESS_FILL = new Rect(58, 109, 59, 111);
    private static final Rect WATER_FILL = new Rect(45, 110, 46, 113);
    private static final List<Rect> GLASS =
            List.of(
                    new Rect(84, 8, 93, 15), new Rect(88, 56, 93, 63),
                    new Rect(84, 34, 91, 39), new Rect(94, 77, 98, 80));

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
                // The layer owns both moving fills. The mask underneath shows empty track.
                int lit = drumFill(x, y) ? TRACK : pixel;
                assertEquals(light ? lit : 0, glow.getRGB(x, y), x + "," + y);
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
                    // The closing pictures leave black glass, including the fossil plane.
                    int grey =
                            glass(x, y) || FOSSIL.contains(x, y)
                                    ? 0
                                    : Math.round(value(pixel) * LIGHT_OFF_FACTOR);
                    int expected = new Color(grey, grey, grey, color.getAlpha()).getRGB();
                    assertEquals(expected, dark.getRGB(x, y), x + "," + y);
                }
            }
        }
    }

    @Test
    void theScreenGlassIsBlackInTheDarkTexture() throws IOException {
        BufferedImage source = read("processor");
        BufferedImage dark = read("processor_dark");
        int painted = 0;
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                boolean fossil = FOSSIL.contains(x, y) && source.getRGB(x, y) >>> 24 != 0;
                if (fossil) {
                    painted++;
                }
                if (glass(x, y) || fossil) {
                    assertEquals(0xFF000000, dark.getRGB(x, y), x + "," + y);
                }
            }
        }
        assertEquals(47, painted);
    }

    @Test
    void theIdleDrumMetersAreEmptyInTheGlowMask() throws IOException {
        BufferedImage mask = read("processor_glow");
        for (Rect fill : List.of(PROGRESS_FILL, WATER_FILL)) {
            for (int y = fill.top; y <= fill.bottom; y++) {
                for (int x = fill.left; x <= fill.right; x++) {
                    assertEquals(TRACK, mask.getRGB(x, y), x + "," + y);
                }
            }
        }
    }

    @Test
    void theLightsOffTextureIsTheTextureWithItsLightsOff() throws IOException {
        BufferedImage source = read("processor");
        BufferedImage dark = read("processor_dark");
        BufferedImage off = read("processor_lights_off");
        assertEquals(SIZE, off.getWidth());
        assertEquals(SIZE, off.getHeight());
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                int pixel = source.getRGB(x, y);
                int expected = isMapPixel(pixel, x, y) ? dark.getRGB(x, y) : pixel;
                assertEquals(drumFill(x, y) ? TRACK : expected, off.getRGB(x, y), x + "," + y);
            }
        }
    }

    @Test
    void theThreeProcessorTexturesAreUnchanged() throws IOException, NoSuchAlgorithmException {
        assertEquals(
                "d4fb787fa77669cfde79e1d54d96139c28897d648030a026dcf763525566f0ef",
                sha256("processor"));
        assertEquals(
                "0857e5e031564f4f145e043376be1946975042314b353bc1576902acd5c2f2fc",
                sha256("processor_dark"));
        assertEquals(
                "ab330ff5793ea063db7aded57da2e9301002d6ef31ca79b221b4815dd6189a8c",
                sha256("processor_glow"));
    }

    private static String sha256(String name) throws IOException, NoSuchAlgorithmException {
        byte[] bytes = Files.readAllBytes(BLOCK.resolve(name + ".png"));
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    }

    @Test
    void theDyeMaskIs128Square() throws IOException {
        BufferedImage mask = read("processor_dye_mask");
        assertEquals(SIZE, mask.getWidth());
        assertEquals(SIZE, mask.getHeight());
    }

    @Test
    void theCapBandFootAndTrimKeepTheirShading() throws IOException {
        BufferedImage mask = read("processor_dye_mask");
        // The foot highlight is the brightest paint. The other three shades keep
        // their brightness gaps of 11, 23 and 32 from that highlight.
        assertEquals(0xFFFFFFFF, mask.getRGB(64, 60), "foot highlight");
        assertEquals(0xFFF4F4F4, mask.getRGB(40, 0), "cap rim");
        assertEquals(0xFFE8E8E8, mask.getRGB(45, 5), "cap inset");
        assertEquals(0xFFDFDFDF, mask.getRGB(0, 0), "band under the cap");
        assertEquals(0xFFE8E8E8, mask.getRGB(64, 48), "foot");
        assertEquals(0xFFE8E8E8, mask.getRGB(19, 82), "side foot");
        assertEquals(0xFFE8E8E8, mask.getRGB(5, 90), "console foot");
        assertEquals(0xFFE8E8E8, mask.getRGB(64, 42), "base trim");
        assertEquals(0xFFE8E8E8, mask.getRGB(24, 62), "console trim");
    }

    @Test
    void theDyeMaskHasNoMapPixel() throws IOException {
        BufferedImage source = read("processor");
        BufferedImage mask = read("processor_dye_mask");
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                if (isMapPixel(source.getRGB(x, y), x, y)) {
                    assertEquals(0, mask.getRGB(x, y), x + "," + y);
                }
            }
        }
    }

    @Test
    void theDyeMaskHasNoPixelInTheLogoTheScreensOrTheMeters() throws IOException {
        BufferedImage mask = read("processor_dye_mask");
        LOGO.assertClear(mask);
        // The hazard stripes cross all four walls of the first body cube.
        new Rect(0, 6, 39, 7).assertClear(mask);
        new Rect(0, 35, 39, 36).assertClear(mask);
        // All other body cubes carry the screens, their frames and the two meters.
        JsonArray body = bones().get("body").getAsJsonArray("cubes");
        for (int i = 1; i < body.size(); i++) {
            assertCubeClear(mask, body.get(i).getAsJsonObject());
        }
        for (Rect edge : CASING_AND_PORTS) {
            edge.assertClear(mask);
        }
    }

    @Test
    void theDyeMaskHasNoPixelOfATankOrPortBone() throws IOException {
        BufferedImage mask = read("processor_dye_mask");
        var bones = bones();
        for (String name :
                List.of(
                        "base_tanks",
                        "iron_tanks",
                        "gold_tanks",
                        "diamond_tanks",
                        "water_port",
                        "power_port")) {
            for (JsonElement cube : bones.get(name).getAsJsonArray("cubes")) {
                assertCubeClear(mask, cube.getAsJsonObject());
            }
        }
    }

    private static Map<String, JsonObject> bones() throws IOException {
        Path model = BLOCK.resolve("../../geckolib/models/block/processor.geo.json");
        JsonObject geometry =
                JsonParser.parseString(Files.readString(model))
                        .getAsJsonObject()
                        .getAsJsonArray("minecraft:geometry")
                        .get(0)
                        .getAsJsonObject();
        Map<String, JsonObject> result = new HashMap<>();
        for (JsonElement element : geometry.getAsJsonArray("bones")) {
            JsonObject bone = element.getAsJsonObject();
            result.put(bone.get("name").getAsString(), bone);
        }
        return result;
    }

    private static void assertCubeClear(BufferedImage mask, JsonObject cube) {
        for (JsonElement element : cube.getAsJsonObject("uv").asMap().values()) {
            JsonObject face = element.getAsJsonObject();
            JsonArray uv = face.getAsJsonArray("uv");
            JsonArray size = face.getAsJsonArray("uv_size");
            int u = uv.get(0).getAsInt();
            int v = uv.get(1).getAsInt();
            int endU = u + size.get(0).getAsInt();
            int endV = v + size.get(1).getAsInt();
            // A flipped face has a negative size. The far edge is exclusive.
            new Rect(
                            Math.min(u, endU),
                            Math.min(v, endV),
                            Math.max(u, endU) - 1,
                            Math.max(v, endV) - 1)
                    .assertClear(mask);
        }
    }

    private static boolean drumFill(int x, int y) {
        return PROGRESS_FILL.contains(x, y) || WATER_FILL.contains(x, y);
    }

    private static boolean glass(int x, int y) {
        for (Rect box : GLASS) {
            if (box.contains(x, y)) {
                return true;
            }
        }
        return false;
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
        void assertClear(BufferedImage mask) {
            for (int y = top; y <= bottom; y++) {
                for (int x = left; x <= right; x++) {
                    assertEquals(0, mask.getRGB(x, y), x + "," + y);
                }
            }
        }

        boolean contains(int x, int y) {
            return x >= left && x <= right && y >= top && y <= bottom;
        }
    }

    private static BufferedImage read(String name) throws IOException {
        return ImageIO.read(BLOCK.resolve(name + ".png").toFile());
    }
}
