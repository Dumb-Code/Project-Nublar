package net.dumbcode.projectnublar.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.zip.CRC32;
import javax.imageio.ImageIO;
import net.dumbcode.projectnublar.RepositoryFiles;
import org.junit.jupiter.api.Test;

/**
 * Checks the Sequencer's glow mask and dark texture against the one pixel map that makes both
 * (D474, D483), the glow's deeper tube liquid and brighter monitor (D551), the dark texture's
 * lighter housing (D540), and its dye mask against the blue paint of the texture (D539).
 */
class SequencerLookFilesTest {
    private static final Path BLOCK =
            RepositoryFiles.resolve(
                    Path.of("common/src/main/resources/assets/projectnublar/textures/block"));
    private static final Path MAP =
            RepositoryFiles.resolve(Path.of("tools/machine-looks/sequencer_lit_map.png"));
    private static final Path GEO =
            RepositoryFiles.resolve(
                    Path.of(
                            "common/src/main/resources/assets/projectnublar/geckolib/models/block/"
                                    + "sequencer.geo.json"));
    private static final int SIZE = 128;

    /** The colour that marks either screen's glass in the map. */
    private static final int SCREEN_MARK = 0x00FFFF;

    /** Monitor glass at the maker's SX, SY, with size SW by SH + 1 (including the meter row). */
    private static final Rect MONITOR = new Rect(78, 79, 90, 86);

    /** Small-screen glass at the maker's PX, PY, with size PW by PH. */
    private static final Rect SMALL_SCREEN = new Rect(33, 55, 39, 57);

    /** Empty meter track in the maker's TRACK colour. */
    private static final int TRACK = 0xFF667685;

    /** Monitor stop mark in the maker's HIGH colour. */
    private static final int STOP_MARK = 0xFF47C234;

    /** Small-screen sequencing meter at the maker's PX + 4. */
    private static final int SEQUENCING_METER_X = SMALL_SCREEN.left() + 4;

    /** Small-screen synthesis meter at the maker's PX + 6. */
    private static final int SYNTHESIS_METER_X = SMALL_SCREEN.left() + 6;

    /** Length of the artist's green fill that the maker clears in {@code MONITOR_TRACK[:4]}. */
    private static final int GREEN_BAR_LENGTH = 4;

    /** The size of the 16 test tube cubes of the model: {@code TUBE_SIZE} of the script. */
    private static final List<Integer> TUBE_SIZE = List.of(1, 4, 1);

    /**
     * The tube liquid colours of the texture and the deeper colours that the glow shows for them
     * (D551, candidate B of the F1.4b look page): one step deeper in the tube's own colours.
     */
    private static final Map<Integer, Integer> DEEPER_LIQUID =
            Map.of(0xFFBBDAE2, 0xFFA9C7D2, 0xFFA9C7D2, 0xFF95B0C2);

    /** The lit liquid pixels of the tubes on the look page (D551). */
    private static final int TUBE_LIGHTS = 8;

    /**
     * The monitor face of the glow is the texture times this, cut at 255 per channel (D551: 30 %
     * brighter): {@code MONITOR_GAIN} of the script.
     */
    private static final double MONITOR_GAIN = 1.3;

    /** The monitor face pixels of the map, as the look page counted them (D551). */
    private static final int MONITOR_PIXELS = 104;

    /**
     * The hue range of the blue paint, in degrees: {@code PAINT_HUE} of {@code
     * tools/machine-looks/sequencer_looks.py} (guess G7 of the F1.4b plan).
     */
    private static final float PAINT_HUE_MIN = 190;

    private static final float PAINT_HUE_MAX = 230;

    /** The least saturation of the blue paint: {@code PAINT_MIN_SATURATION} of the script. */
    private static final float PAINT_MIN_SATURATION = 0.5F;

    /** The "PN" logo, painted in the paint's blue; it takes no dye. */
    private static final Rect LOGO = new Rect(23, 29, 38, 38);

    /** The frames around the monitor glass and the small screen glass. */
    private static final List<Rect> SCREEN_FRAMES =
            List.of(new Rect(77, 78, 91, 87), new Rect(32, 54, 41, 58));

    /** The vent slits and the grille under the computer screen. */
    private static final List<Rect> VENTS =
            List.of(
                    new Rect(0, 42, 41, 43),
                    new Rect(85, 7, 98, 9),
                    new Rect(64, 36, 77, 36),
                    new Rect(90, 34, 91, 36),
                    new Rect(13, 78, 26, 82));

    /** The yellow and black hazard stripes. */
    private static final List<Rect> HAZARD_STRIPES =
            List.of(new Rect(84, 2, 98, 3), new Rect(76, 43, 92, 44), new Rect(28, 82, 47, 83));

    /**
     * The share of the full no-power step that a housing pixel takes (D540: the darkening falls by
     * 70 %): {@code NO_POWER_STEP} of the script.
     */
    private static final double NO_POWER_STEP = 0.3;

    /** The brightness that the housing keeps without power (D540; 76 % before). */
    private static final double HOUSING_KEEPS = 0.93;

    /** The tolerance of {@link #HOUSING_KEEPS}: one percentage point. */
    private static final double ONE_POINT = 0.01;

    /**
     * The largest gap of one channel between the full dark colour that a housing pixel implies and
     * a texture colour: the dark texture rounds each channel to a whole step, so by half a step,
     * and the implied colour scales that by {@code 1 / NO_POWER_STEP}.
     */
    private static final double IMPLIED_TOLERANCE = 0.5 / NO_POWER_STEP + 1.0E-9;

    /**
     * CRC-32 of F1.4b's dark lamp pixels and D518's opaque black screen glass, in map order (row by
     * row, ARGB high byte first).
     */
    private static final long LIGHTS_CRC = 0x66378451L;

    /** The grey of the brightest paint pixel in the dye mask: white, the full dye colour. */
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

    /**
     * The glow mask is the texture on the lights of the map, except the tube liquid and the monitor
     * face (D551) and the small screen's empty meters (D518), and transparent elsewhere.
     */
    @Test
    void theGlowMaskIsTheTextureOnTheOtherLightsAndTransparentElsewhere() throws IOException {
        BufferedImage texture = read("sequencer");
        BufferedImage glow = read("sequencer_glow");
        BufferedImage map = ImageIO.read(MAP.toFile());
        boolean[][] tubes = tubeFaces();
        int lights = 0;
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                String at = x + "," + y;
                if (isOpaque(map, x, y)) {
                    assertTrue(isOpaque(texture, x, y), "map pixel on a hole at " + at);
                    boolean smallMeter =
                            SMALL_SCREEN.contains(x, y)
                                    && (x == SEQUENCING_METER_X || x == SYNTHESIS_METER_X);
                    if (!tubes[y][x] && !MONITOR.contains(x, y) && !smallMeter) {
                        assertEquals(texture.getRGB(x, y), glow.getRGB(x, y), at);
                    }
                    lights++;
                } else {
                    assertEquals(0, alpha(glow, x, y), "glow outside the map at " + at);
                }
            }
        }
        assertTrue(lights > 0, "the map has no light");
    }

    /**
     * Each lit liquid pixel of the tubes glows one step deeper in the tube's own colours (D551,
     * candidate B), so the tubes look less like pale blocks.
     */
    @Test
    void theTubeLiquidGlowsOneStepDeeper() throws IOException {
        BufferedImage texture = read("sequencer");
        BufferedImage glow = read("sequencer_glow");
        BufferedImage map = ImageIO.read(MAP.toFile());
        boolean[][] tubes = tubeFaces();
        int liquid = 0;
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                if (!tubes[y][x] || !isOpaque(map, x, y)) {
                    continue;
                }
                String at = x + "," + y;
                Integer deeper = DEEPER_LIQUID.get(texture.getRGB(x, y));
                assertNotNull(deeper, "no picked colour for the tube pixel at " + at);
                assertEquals(deeper.intValue(), glow.getRGB(x, y), "tube liquid at " + at);
                liquid++;
            }
        }
        assertEquals(TUBE_LIGHTS, liquid, "lit tube pixels");
    }

    /**
     * The monitor face of the glow is the texture times {@link #MONITOR_GAIN}, cut at 255 per
     * channel (D551). Halves round to even, as on the look page.
     */
    @Test
    void theMonitorFaceGlowsThirtyPercentBrighter() throws IOException {
        BufferedImage texture = read("sequencer");
        BufferedImage glow = read("sequencer_glow");
        BufferedImage map = ImageIO.read(MAP.toFile());
        int face = 0;
        for (int y = MONITOR.top(); y <= MONITOR.bottom(); y++) {
            for (int x = MONITOR.left(); x <= MONITOR.right(); x++) {
                if (!isScreen(map, x, y)) {
                    continue;
                }
                int source =
                        y == MONITOR.bottom() ? emptyMonitorBar(texture, x) : texture.getRGB(x, y);
                assertEquals(gained(source), glow.getRGB(x, y), "monitor at " + x + "," + y);
                face++;
            }
        }
        assertEquals(MONITOR_PIXELS, face, "monitor face pixels");
        assertEquals(
                texture.getRGB(SMALL_SCREEN.left(), SMALL_SCREEN.top()),
                glow.getRGB(SMALL_SCREEN.left(), SMALL_SCREEN.top()),
                "small-screen blue mark");
    }

    @Test
    void theGlassOfBothScreensIsBlackInTheDarkTexture() throws IOException {
        BufferedImage dark = read("sequencer_dark");
        for (Rect glass : List.of(MONITOR, SMALL_SCREEN)) {
            for (int y = glass.top(); y <= glass.bottom(); y++) {
                for (int x = glass.left(); x <= glass.right(); x++) {
                    assertEquals(0xFF000000, dark.getRGB(x, y), x + "," + y);
                }
            }
        }
    }

    @Test
    void theWholeSmallScreenGlassIsInTheMapAndTheMask() throws IOException {
        BufferedImage map = ImageIO.read(MAP.toFile());
        BufferedImage glow = read("sequencer_glow");
        for (int y = SMALL_SCREEN.top(); y <= SMALL_SCREEN.bottom(); y++) {
            for (int x = SMALL_SCREEN.left(); x <= SMALL_SCREEN.right(); x++) {
                assertEquals(0xFF00FFFF, map.getRGB(x, y), "screen map at " + x + "," + y);
                assertEquals(255, alpha(glow, x, y), "glow at " + x + "," + y);
            }
        }
    }

    @Test
    void theIdleMetersAreEmptyInTheGlowMask() throws IOException {
        BufferedImage glow = read("sequencer_glow");
        BufferedImage texture = read("sequencer");
        for (int x = MONITOR.left(); x <= MONITOR.right(); x++) {
            assertEquals(
                    gained(emptyMonitorBar(texture, x)),
                    glow.getRGB(x, MONITOR.bottom()),
                    "monitor bar at " + x);
        }
        for (int y = SMALL_SCREEN.top(); y <= SMALL_SCREEN.bottom(); y++) {
            assertEquals(TRACK, glow.getRGB(SEQUENCING_METER_X, y), "sequencing meter at " + y);
            assertEquals(TRACK, glow.getRGB(SYNTHESIS_METER_X, y), "synthesis meter at " + y);
        }
    }

    @Test
    void theLightsOffTextureIsTheTextureWithItsLightsOff() throws IOException {
        BufferedImage texture = read("sequencer");
        BufferedImage dark = read("sequencer_dark");
        BufferedImage map = ImageIO.read(MAP.toFile());
        BufferedImage off = read("sequencer_lights_off");
        assertEquals(SIZE, off.getWidth());
        assertEquals(SIZE, off.getHeight());
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                BufferedImage source = isOpaque(map, x, y) ? dark : texture;
                assertEquals(source.getRGB(x, y), off.getRGB(x, y), x + "," + y);
            }
        }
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

    /** The dark texture keeps F1.4b's unlit lamp colours and D518's black glass. */
    @Test
    void theLightsOfTheDarkTextureStayAsTheyWereBeforeTheLighterHousing() throws IOException {
        BufferedImage dark = read("sequencer_dark");
        BufferedImage map = ImageIO.read(MAP.toFile());
        CRC32 crc = new CRC32();
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                if (isOpaque(map, x, y)) {
                    int argb = dark.getRGB(x, y);
                    crc.update(argb >>> 24);
                    crc.update(argb >>> 16);
                    crc.update(argb >>> 8);
                    crc.update(argb);
                }
            }
        }
        assertEquals(LIGHTS_CRC, crc.getValue(), "the lights of the dark texture changed");
    }

    /**
     * Each housing pixel is its lit colour plus {@link #NO_POWER_STEP} of its full step to a darker
     * colour of the texture itself (D540), so the step that it implies ends on such a colour. The
     * darkest colour of the texture has no darker colour, so it stays as it is.
     */
    @Test
    void eachHousingPixelTakesThirtyPercentOfItsStepToADarkerTextureColour() throws IOException {
        BufferedImage texture = read("sequencer");
        BufferedImage dark = read("sequencer_dark");
        BufferedImage map = ImageIO.read(MAP.toFile());
        List<Integer> palette = palette(texture);
        int darkest = Integer.MAX_VALUE;
        for (int colour : palette) {
            darkest = Math.min(darkest, luma(colour));
        }

        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                if (!isOpaque(texture, x, y) || isOpaque(map, x, y)) {
                    continue;
                }
                int lit = texture.getRGB(x, y);
                int unlit = dark.getRGB(x, y);
                String at = x + "," + y;
                if (luma(lit) == darkest) {
                    assertEquals(lit, unlit, "the darkest colour changed at " + at);
                } else {
                    assertTrue(endsOnADarkerColour(lit, unlit, palette), "housing step at " + at);
                }
            }
        }
    }

    /** Without power the housing keeps {@link #HOUSING_KEEPS} of its brightness (D540). */
    @Test
    void theHousingKeepsNinetyThreePercentOfItsBrightness() throws IOException {
        BufferedImage texture = read("sequencer");
        BufferedImage dark = read("sequencer_dark");
        BufferedImage map = ImageIO.read(MAP.toFile());
        long lit = 0;
        long unlit = 0;
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                if (isOpaque(texture, x, y) && !isOpaque(map, x, y)) {
                    lit += luma(texture.getRGB(x, y));
                    unlit += luma(dark.getRGB(x, y));
                }
            }
        }
        assertEquals(HOUSING_KEEPS, unlit / (double) lit, ONE_POINT, "housing brightness kept");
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
     * The blue paint takes the dye (D539), and nothing else does: the dye mask is opaque exactly on
     * the opaque pixels of the blue paint ({@link #PAINT_HUE_MIN} to {@link #PAINT_HUE_MAX},
     * saturation at least {@link #PAINT_MIN_SATURATION}), less the lights of the map (a lamp or a
     * screen is not paint) and the logo, and every mask pixel is a grey with hard alpha, which the
     * game multiplies by the dye colour.
     */
    @Test
    void theDyeMaskIsTheBluePaintLessTheLightsAndTheLogo() throws IOException {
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
                boolean paint =
                        isPaint(texture, x, y) && !isOpaque(map, x, y) && !LOGO.contains(x, y);
                assertEquals(paint, isOpaque(mask, x, y), "dye mask pixel at " + at);
                if (paint) {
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
     * No dye falls on a light of the map (lamps and the screen faces), the logo, a screen frame, a
     * vent or a hazard stripe (D539).
     */
    @Test
    void noDyeFallsOnALightTheLogoAScreenFrameAVentOrAHazardStripe() throws IOException {
        BufferedImage mask = read("sequencer_dye_mask");
        BufferedImage map = ImageIO.read(MAP.toFile());
        List<Rect> undyed = new ArrayList<>(SCREEN_FRAMES);
        undyed.addAll(VENTS);
        undyed.addAll(HAZARD_STRIPES);
        undyed.add(LOGO);
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                if (!isOpaque(mask, x, y)) {
                    continue;
                }
                String at = x + "," + y;
                assertFalse(isOpaque(map, x, y), "dye on a light at " + at);
                for (Rect part : undyed) {
                    assertFalse(part.contains(x, y), "dye on " + part + " at " + at);
                }
            }
        }
    }

    /**
     * The dyed part keeps its shape: the brightest paint pixel is white in the mask, and each other
     * one is as many steps darker as it is in the texture (to the nearest step), so the steps
     * between the paint shades stay as the artist drew them.
     */
    @Test
    void theDyeMaskKeepsTheShadingStepsOfThePaint() throws IOException {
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

    private static int emptyMonitorBar(BufferedImage texture, int x) {
        if (x < MONITOR.left() + GREEN_BAR_LENGTH) {
            return TRACK;
        }
        return x == MONITOR.right() ? STOP_MARK : texture.getRGB(x, MONITOR.bottom());
    }

    private static int gained(int source) {
        return (source & 0xFF00_0000)
                | (brighter(red(source)) << 16)
                | (brighter(green(source)) << 8)
                | brighter(blue(source));
    }

    private static int brighter(int channel) {
        return (int) Math.min(255, Math.rint(channel * MONITOR_GAIN));
    }

    private static boolean isScreen(BufferedImage map, int x, int y) {
        return isOpaque(map, x, y) && (map.getRGB(x, y) & 0xFF_FFFF) == SCREEN_MARK;
    }

    /**
     * Returns the texture pixels on a face of a test tube: every face of every cube of the model of
     * size {@link #TUBE_SIZE}, indexed {@code [y][x]}.
     */
    private static boolean[][] tubeFaces() throws IOException {
        JsonObject geometry;
        try (Reader reader = Files.newBufferedReader(GEO)) {
            geometry =
                    JsonParser.parseReader(reader)
                            .getAsJsonObject()
                            .getAsJsonArray("minecraft:geometry")
                            .get(0)
                            .getAsJsonObject();
        }
        boolean[][] faces = new boolean[SIZE][SIZE];
        for (JsonElement bone : geometry.getAsJsonArray("bones")) {
            JsonArray cubes = bone.getAsJsonObject().getAsJsonArray("cubes");
            if (cubes == null) {
                continue;
            }
            for (JsonElement element : cubes) {
                JsonObject cube = element.getAsJsonObject();
                if (isTube(cube.getAsJsonArray("size"))) {
                    for (Map.Entry<String, JsonElement> face :
                            cube.getAsJsonObject("uv").entrySet()) {
                        markFace(faces, face.getValue().getAsJsonObject());
                    }
                }
            }
        }
        return faces;
    }

    private static boolean isTube(JsonArray size) {
        List<Integer> sides = new ArrayList<>();
        for (JsonElement side : size) {
            sides.add(side.getAsInt());
        }
        return sides.equals(TUBE_SIZE);
    }

    /** Marks the texture area of one face; a negative size runs from the corner the other way. */
    private static void markFace(boolean[][] faces, JsonObject face) {
        JsonArray corner = face.getAsJsonArray("uv");
        JsonArray size = face.getAsJsonArray("uv_size");
        int u = corner.get(0).getAsInt();
        int v = corner.get(1).getAsInt();
        int width = size.get(0).getAsInt();
        int height = size.get(1).getAsInt();
        for (int y = Math.min(v, v + height); y < Math.max(v, v + height); y++) {
            for (int x = Math.min(u, u + width); x < Math.max(u, u + width); x++) {
                faces[y][x] = true;
            }
        }
    }

    private static boolean isPaint(BufferedImage image, int x, int y) {
        int argb = image.getRGB(x, y);
        float[] hsb = Color.RGBtoHSB(red(argb), green(argb), blue(argb), null);
        float hue = hsb[0] * 360;
        return isOpaque(image, x, y)
                && hsb[1] >= PAINT_MIN_SATURATION
                && hue >= PAINT_HUE_MIN
                && hue <= PAINT_HUE_MAX;
    }

    /**
     * Whether the dark pixel is the lit one plus {@link #NO_POWER_STEP} of a step to a texture
     * colour darker than the lit one, to the nearest whole step of each channel.
     */
    private static boolean endsOnADarkerColour(int lit, int unlit, List<Integer> palette) {
        int[] shifts = {16, 8, 0};
        double[] implied = new double[shifts.length];
        for (int channel = 0; channel < shifts.length; channel++) {
            int from = (lit >> shifts[channel]) & 0xFF;
            int to = (unlit >> shifts[channel]) & 0xFF;
            implied[channel] = from + (to - from) / NO_POWER_STEP;
        }
        for (int colour : palette) {
            if (luma(colour) < luma(lit) && isNear(colour, implied, shifts)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isNear(int colour, double[] implied, int[] shifts) {
        for (int channel = 0; channel < shifts.length; channel++) {
            int value = (colour >> shifts[channel]) & 0xFF;
            if (Math.abs(value - implied[channel]) > IMPLIED_TOLERANCE) {
                return false;
            }
        }
        return true;
    }

    /** Returns the colours of the fully opaque pixels of the image, each once, as ARGB. */
    private static List<Integer> palette(BufferedImage image) {
        List<Integer> colours = new ArrayList<>();
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                int argb = image.getRGB(x, y);
                if (argb >>> 24 == 0xFF && !colours.contains(argb)) {
                    colours.add(argb);
                }
            }
        }
        return colours;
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

    /** Inclusive texture coordinates of one part of the texture. */
    private record Rect(int left, int top, int right, int bottom) {
        boolean contains(int x, int y) {
            return x >= left && x <= right && y >= top && y <= bottom;
        }
    }
}
