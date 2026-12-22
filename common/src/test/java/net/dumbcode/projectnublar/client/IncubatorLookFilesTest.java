package net.dumbcode.projectnublar.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.imageio.ImageIO;
import net.dumbcode.projectnublar.RepositoryFiles;
import net.dumbcode.projectnublar.TestBootstrap;
import net.minecraft.world.item.DyeColor;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The look textures of the Incubator: glass, no power, lamp glows, dye masks and light shade. */
final class IncubatorLookFilesTest {
    private static final Path ASSETS =
            RepositoryFiles.resolve(Path.of("common/src/main/resources/assets/projectnublar"));
    private static final int SIZE = 128;
    private static final int LOWER_DOME = 0;
    private static final int UPPER_DOME = 1;
    private static final int CAP = 2;
    private static final int PLAIN_GLASS_ALPHA = 103;
    // The tint alpha that the Incubator's renderer needs; the other machines use 77.
    private static final int DYED_GLASS_ALPHA = 115;
    // The glints are tinted with the dye mixed with this share of white, at this alpha.
    private static final double GLINT_WHITE = 0.94;
    private static final int GLINT_ALPHA = 105;

    // The lightest colour behind a glint in each area of the check sheets, per pane shade.
    private static final List<Backdrop> BACKDROPS =
            List.of(
                    new Backdrop("background", 0x969ea6, 0.6),
                    new Backdrop("background", 0x969ea6, 0.8),
                    new Backdrop("nest", 0x5c784b, 0.6),
                    new Backdrop("nest", 0x5c784b, 0.8),
                    new Backdrop("housing", 0x323940, 0.6),
                    new Backdrop("housing", 0x3b444a, 0.8),
                    new Backdrop("arm", 0x677076, 0.8),
                    new Backdrop("egg", 0xfffae6, 0.8));

    // The grey of the dye mask for each painted housing colour.
    private static final Map<Integer, Integer> HOUSING_GREYS =
            Map.of(
                    0x3c424a, 0xa7a7a7,
                    0x495158, 0xb6b6b6,
                    0x576071, 0xc6c6c6,
                    0x59636a, 0xc7c7c7,
                    0x626e74, 0xd1d1d1,
                    0x647281, 0xd6d6d6,
                    0x717f84, 0xe2e2e2,
                    0x768895, 0xeaeaea,
                    0x899ea7, 0xffffff);
    // Each painted screen colour after the shift to royal blue.
    private static final Map<Integer, Integer> SCREEN_ROYAL_BLUES =
            Map.of(
                    0x234b9e, 0x140078,
                    0x2c64b2, 0x14208c,
                    0x3780c5, 0x1541a0,
                    0x3c9bcf, 0x0c5dab,
                    0x46b8da, 0x0b7ab7);
    private static final int ROYAL_BLUE = 0x10449e;
    private static final Set<Integer> VENT_SLOTS = Set.of(0x181a1c, 0x262a2c);
    private static final Set<Pixel> SCREEN = region(5, 81, 9, 86);
    private static final Set<Pixel> LAMP = region(70, 71, 79, 80);

    // Each painted colour of the lamp after the shift to the colour of the tier.
    private static final List<Lamp> LAMPS =
            List.of(
                    new Lamp("base", 0xfff4d6, 0xf6e0c4, 0xfff4d5, 0xffffeb),
                    new Lamp("warm", 0xffd84a, 0xf6c333, 0xffd749, 0xfff062),
                    new Lamp("warmer", 0xff9a2e, 0xf68510, 0xff992e, 0xffb248),
                    new Lamp("hot", 0xff5a1f, 0xf64000, 0xff591f, 0xff743a));

    private record Pixel(int x, int y) {
        int in(BufferedImage image) {
            return image.getRGB(x, y);
        }
    }

    /** A colour as it shows behind a pane, and the face shade of that pane. */
    private record Backdrop(String name, int colour, double paneShade) {
        double[] under(double[] glass, double solid) {
            return blend(rgb(colour), glass, paneShade, solid);
        }
    }

    private record Lamp(String name, int target, int dim, int middle, int bright) {
        BufferedImage glow(String suffix) throws IOException {
            return read("_glow_" + name + suffix);
        }

        int colourOf(int painted) {
            return switch (painted & 0xffffff) {
                case 0x576071 -> dim;
                case 0x647281 -> middle;
                case 0x768895 -> bright;
                default -> throw new AssertionError(Integer.toHexString(painted));
            };
        }
    }

    private static Set<Pixel> region(int x, int y, int right, int bottom) {
        Set<Pixel> pixels = new HashSet<>();
        for (int v = y; v <= bottom; v++) {
            for (int u = x; u <= right; u++) {
                pixels.add(new Pixel(u, v));
            }
        }
        return Set.copyOf(pixels);
    }

    private static Set<Pixel> wholeTexture() {
        return region(0, 0, SIZE - 1, SIZE - 1);
    }

    private static Set<Pixel> lights() {
        Set<Pixel> pixels = new HashSet<>(SCREEN);
        pixels.addAll(LAMP);
        return pixels;
    }

    private static BufferedImage read(String suffix) throws IOException {
        return ImageIO.read(ASSETS.resolve("textures/block/incubator" + suffix + ".png").toFile());
    }

    private static Set<Pixel> visible(BufferedImage image) {
        Set<Pixel> pixels = new HashSet<>();
        for (Pixel pixel : wholeTexture()) {
            if (alpha(pixel.in(image)) != 0) {
                pixels.add(pixel);
            }
        }
        return pixels;
    }

    private static int alpha(int colour) {
        return colour >>> 24;
    }

    private static int unlit(int colour) {
        int value = Math.max(colour & 255, Math.max((colour >>> 8) & 255, (colour >>> 16) & 255));
        return 0xff000000 | (int) Math.round(value * 0.25) * 0x010101;
    }

    private static void checkMean(int target, Set<Pixel> pixels, BufferedImage image) {
        for (int shift : List.of(0, 8, 16)) {
            double sum = 0;
            for (Pixel pixel : pixels) {
                sum += (pixel.in(image) >>> shift) & 255;
            }
            assertEquals((target >>> shift) & 255, sum / pixels.size(), 2.0);
        }
    }

    private static Map<String, List<JsonObject>> bones() throws IOException {
        JsonObject file =
                JsonParser.parseString(
                                Files.readString(
                                        ASSETS.resolve("geckolib/models/block/incubator.geo.json")))
                        .getAsJsonObject();
        JsonObject model = file.getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
        Map<String, List<JsonObject>> bones = new HashMap<>();
        for (JsonElement bone : model.getAsJsonArray("bones")) {
            List<JsonObject> faces = new ArrayList<>();
            JsonArray cubes = bone.getAsJsonObject().getAsJsonArray("cubes");
            if (cubes != null) {
                cubes.forEach(cube -> faces.add(cube.getAsJsonObject().getAsJsonObject("uv")));
            }
            bones.put(bone.getAsJsonObject().get("name").getAsString(), faces);
        }
        return bones;
    }

    private static Set<Pixel> uv(JsonObject faces, String side) {
        JsonObject face = faces.getAsJsonObject(side);
        int x = face.getAsJsonArray("uv").get(0).getAsInt();
        int y = face.getAsJsonArray("uv").get(1).getAsInt();
        int u = x + face.getAsJsonArray("uv_size").get(0).getAsInt();
        int v = y + face.getAsJsonArray("uv_size").get(1).getAsInt();
        return region(Math.min(x, u), Math.min(y, v), Math.max(x, u) - 1, Math.max(y, v) - 1);
    }

    private static Set<Pixel> allFaces(List<JsonObject> cubes) {
        Set<Pixel> pixels = new HashSet<>();
        for (JsonObject faces : cubes) {
            for (String side : faces.keySet()) {
                pixels.addAll(uv(faces, side));
            }
        }
        return pixels;
    }

    /** The glass faces that would put a second layer on one line of sight. */
    private static Set<Pixel> leftOutGlass() throws IOException {
        List<JsonObject> cover = bones().get("cover");
        Set<Pixel> pixels = new HashSet<>(uv(cover.get(LOWER_DOME), "down"));
        pixels.addAll(uv(cover.get(UPPER_DOME), "down"));

        Set<Pixel> top = uv(cover.get(LOWER_DOME), "up");
        int x = top.stream().mapToInt(Pixel::x).min().orElseThrow();
        int y = top.stream().mapToInt(Pixel::y).min().orElseThrow();
        int right = top.stream().mapToInt(Pixel::x).max().orElseThrow();
        int bottom = top.stream().mapToInt(Pixel::y).max().orElseThrow();
        pixels.addAll(region(x + 1, y + 1, right - 1, bottom - 1));
        return pixels;
    }

    @BeforeAll
    static void loadTheGame() {
        TestBootstrap.ensure();
    }

    @Test
    void everyTextureIs128Square() throws IOException {
        List<String> suffixes =
                new ArrayList<>(
                        List.of(
                                "",
                                "_opaque",
                                "_glass",
                                "_dark",
                                "_lights_off",
                                "_dye_mask",
                                "_glass_mask",
                                "_glass_glint",
                                "_shade_royal_blue",
                                "_shade_royal_blue_dark"));
        for (Lamp lamp : LAMPS) {
            suffixes.add("_glow_" + lamp.name());
            suffixes.add("_glow_" + lamp.name() + "_royal_blue");
        }
        for (String suffix : suffixes) {
            BufferedImage image = read(suffix);
            assertEquals(SIZE, image.getWidth(), suffix);
            assertEquals(SIZE, image.getHeight(), suffix);
        }
    }

    @Test
    void theBlockTextureFileIsAsTask2LeftIt() throws IOException, NoSuchAlgorithmException {
        byte[] file = Files.readAllBytes(ASSETS.resolve("textures/block/incubator.png"));
        assertEquals(
                "bd94980184a15d1279663f96db81052688d3e1680065ea29e916afacfe9b8b65",
                HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(file)));
    }

    @Test
    void theOpaqueTextureHasNoSeeThroughPixel() throws IOException {
        BufferedImage opaque = read("_opaque");
        for (Pixel pixel : visible(opaque)) {
            assertEquals(255, alpha(pixel.in(opaque)), pixel::toString);
        }
    }

    @Test
    void eachPixelOfTheBlockTextureIsInTheOpaqueOrTheGlassTextureOrOnALeftOutGlassFace()
            throws IOException {
        BufferedImage source = read("");
        BufferedImage opaque = read("_opaque");
        BufferedImage glass = read("_glass");
        Set<Pixel> leftOut = leftOutGlass();
        for (Pixel pixel : wholeTexture()) {
            int painted = pixel.in(source);
            boolean solid = alpha(painted) == 255;
            boolean pane = !solid && alpha(painted) != 0 && !leftOut.contains(pixel);
            assertEquals(solid ? painted : 0, pixel.in(opaque), pixel::toString);
            assertEquals(pane ? painted : 0, pixel.in(glass), pixel::toString);
        }
    }

    @Test
    void theGlassTextureAndTheGlassMaskLieOnTheSamePixels() throws IOException {
        Set<Pixel> glass = visible(read("_glass"));
        assertFalse(glass.isEmpty());
        assertEquals(glass, visible(read("_glass_mask")));
    }

    @Test
    void noGlassPixelLiesOnADownFaceOrUnderTheUpperDome() throws IOException {
        Set<Pixel> leftOut = leftOutGlass();
        assertTrue(Collections.disjoint(visible(read("_glass")), leftOut));
        assertTrue(Collections.disjoint(visible(read("_glass_mask")), leftOut));
    }

    @Test
    void theGlassMaskIsWhiteSoADyeShowsAtItsFullBrightness() throws IOException {
        BufferedImage mask = read("_glass_mask");
        for (Pixel pixel : visible(mask)) {
            assertEquals(0xffffff, pixel.in(mask) & 0xffffff, pixel::toString);
        }
    }

    @Test
    void theGlintTextureIsWhiteOnExactlyTheGlintsWithTheirPaintedAlpha() throws IOException {
        BufferedImage glass = read("_glass");
        BufferedImage glint = read("_glass_glint");
        assertFalse(visible(glint).isEmpty());
        for (Pixel pixel : wholeTexture()) {
            int alpha = alpha(pixel.in(glass));
            int expected = alpha > PLAIN_GLASS_ALPHA ? (alpha << 24) | 0xffffff : 0;
            assertEquals(expected, pixel.in(glint), pixel::toString);
        }
    }

    @Test
    void whiteGlassIsLighterThanUndyedGlass() throws IOException {
        int undyed = read("_glass").getRGB(0, 0);
        assertEquals(PLAIN_GLASS_ALPHA, alpha(undyed));
        double[] white = rgb(DyeColor.WHITE.getTextureDiffuseColor());
        for (Backdrop behind : BACKDROPS) {
            double[] dyed = behind.under(white, DYED_GLASS_ALPHA / 255.0);
            double[] plain = behind.under(rgb(undyed), PLAIN_GLASS_ALPHA / 255.0);
            assertTrue(lightness(dyed) > lightness(plain), behind::name);
        }
    }

    @Test
    void aGlintIsLighterThanTheDyedGlassAroundItOnEachDye() throws IOException {
        BufferedImage glint = read("_glass_glint");
        Set<Integer> alphas = new HashSet<>();
        for (Pixel pixel : visible(glint)) {
            alphas.add(alpha(pixel.in(glint)));
        }
        for (DyeColor dye : DyeColor.values()) {
            double[] tint = rgb(dye.getTextureDiffuseColor());
            double[] shine = glintColour(tint);
            for (Backdrop behind : BACKDROPS) {
                double[] glass = behind.under(tint, DYED_GLASS_ALPHA / 255.0);
                for (int alpha : alphas) {
                    double solid = alpha / 255.0 * GLINT_ALPHA / 255.0;
                    double[] lit = blend(glass, shine, behind.paneShade(), solid);
                    double gain = lightness(lit) - lightness(glass);
                    assertTrue(gain > -allowedLoss(dye, behind), dye + ", " + behind + ": " + gain);
                }
            }
        }
    }

    private static double[] glintColour(double[] dye) {
        double[] colour = new double[3];
        for (int i = 0; i < colour.length; i++) {
            colour[i] = Math.floor(dye[i] + (255 - dye[i]) * GLINT_WHITE + 0.5);
        }
        return colour;
    }

    /**
     * The face shade of a pane keeps even a white glint darker than the lightest face of a white
     * egg, so no mix can pass there on white and yellow. On white, a glint in a side pane is also
     * level with the pale background.
     */
    private static double allowedLoss(DyeColor dye, Backdrop behind) {
        boolean white = dye == DyeColor.WHITE;
        return switch (behind.name()) {
            case "egg" -> white || dye == DyeColor.YELLOW ? 0.03 : 0;
            case "background" -> white ? 0.0025 : 0;
            default -> 0;
        };
    }

    private static double[] rgb(int colour) {
        return new double[] {(colour >>> 16) & 255, (colour >>> 8) & 255, colour & 255};
    }

    private static double[] blend(double[] below, double[] colour, double shade, double solid) {
        double[] result = new double[3];
        for (int i = 0; i < result.length; i++) {
            result[i] = below[i] + (colour[i] * shade - below[i]) * solid;
        }
        return result;
    }

    /** The lightness of OKLab, from 0 to 1. */
    private static double lightness(double[] colour) {
        double red = linear(colour[0]);
        double green = linear(colour[1]);
        double blue = linear(colour[2]);
        double l = Math.cbrt(0.4122214708 * red + 0.5363325363 * green + 0.0514459929 * blue);
        double m = Math.cbrt(0.2119034982 * red + 0.6806995451 * green + 0.1073969566 * blue);
        double s = Math.cbrt(0.0883024619 * red + 0.2817188376 * green + 0.6299787005 * blue);
        return 0.2104542553 * l + 0.7936177850 * m - 0.0040720468 * s;
    }

    private static double linear(double channel) {
        double value = channel / 255;
        return value <= 0.04045 ? value / 12.92 : Math.pow((value + 0.055) / 1.055, 2.4);
    }

    @Test
    void everyGlassMaskPixelIsOpaque() throws IOException {
        BufferedImage mask = read("_glass_mask");
        for (Pixel pixel : visible(mask)) {
            assertEquals(255, alpha(pixel.in(mask)), pixel::toString);
        }
    }

    @Test
    void theMapIsTheTwoRectanglesOfThePlan() throws IOException {
        BufferedImage opaque = read("_opaque");
        BufferedImage off = read("_lights_off");
        Set<Pixel> changed = new HashSet<>();
        for (Pixel pixel : wholeTexture()) {
            if (pixel.in(opaque) != pixel.in(off)) {
                changed.add(pixel);
            }
        }
        assertEquals(lights(), changed);

        Map<String, List<JsonObject>> bones = bones();
        assertEquals(SCREEN, uv(bones.get("arm_base").get(4), "north"));
        assertEquals(LAMP, uv(bones.get("cover").get(CAP), "down"));
    }

    @Test
    void eachGlowMaskHoldsOnlyMapPixels() throws IOException {
        for (Lamp lamp : LAMPS) {
            assertEquals(lights(), visible(lamp.glow("")), lamp.name());
            assertEquals(lights(), visible(lamp.glow("_royal_blue")), lamp.name());
        }
    }

    @Test
    void eachLampHasTheMeanColourOfItsTier() throws IOException {
        for (Lamp lamp : LAMPS) {
            checkMean(lamp.target(), LAMP, lamp.glow(""));
        }
    }

    @Test
    void aLampKeepsEachPixelsOffsetFromTheMean() throws IOException {
        BufferedImage source = read("");
        for (Lamp lamp : LAMPS) {
            BufferedImage glow = lamp.glow("");
            for (Pixel pixel : LAMP) {
                int expected = 0xff000000 | lamp.colourOf(pixel.in(source));
                assertEquals(expected, pixel.in(glow), pixel::toString);
            }
        }
    }

    @Test
    void theFourGlowMasksDifferOnlyInTheLamp() throws IOException {
        BufferedImage source = read("");
        Set<Integer> lampColours = new HashSet<>();
        for (Lamp lamp : LAMPS) {
            BufferedImage glow = lamp.glow("");
            for (Pixel pixel : SCREEN) {
                assertEquals(pixel.in(source), pixel.in(glow), pixel::toString);
            }
            lampColours.add(glow.getRGB(70, 71));
        }
        assertEquals(LAMPS.size(), lampColours.size());
    }

    @Test
    void theDarkTextureKeeps84PercentOfTheHousing() throws IOException {
        BufferedImage opaque = read("_opaque");
        BufferedImage dark = read("_dark");
        assertEquals(visible(opaque), visible(dark));

        Set<Pixel> housing = visible(opaque);
        housing.removeAll(lights());
        for (Pixel pixel : housing) {
            assertEquals(255, alpha(pixel.in(dark)));
            for (int shift : List.of(0, 8, 16)) {
                assertEquals(
                        Math.round(0.835 * ((pixel.in(opaque) >>> shift) & 255)),
                        (pixel.in(dark) >>> shift) & 255,
                        pixel::toString);
            }
        }
    }

    @Test
    void aMapPixelIsGreyOnTheDarkTexture() throws IOException {
        BufferedImage source = read("");
        for (BufferedImage image : List.of(read("_dark"), read("_lights_off"))) {
            for (Pixel pixel : lights()) {
                assertEquals(unlit(pixel.in(source)), pixel.in(image), pixel::toString);
            }
        }
    }

    @Test
    void theDyeMaskHasNoPixelOnVentScreenNestBeddingArmTabDomeOrPort() throws IOException {
        BufferedImage source = read("");
        Map<String, List<JsonObject>> bones = bones();
        List<JsonObject> cover = bones.remove("cover");

        Set<Pixel> shell = allFaces(bones.remove("body"));
        shell.addAll(allFaces(bones.remove("arm_base")));
        shell.addAll(allFaces(List.of(cover.get(CAP))));
        shell.removeAll(lights());
        shell.removeIf(pixel ->
                alpha(pixel.in(source)) != 255 || VENT_SLOTS.contains(pixel.in(source) & 0xffffff));

        Set<Pixel> undyed = allFaces(cover.subList(LOWER_DOME, CAP));
        undyed.addAll(allFaces(cover.subList(CAP + 1, cover.size())));
        bones.values().forEach(cubes -> undyed.addAll(allFaces(cubes)));

        Set<Pixel> dyed = visible(read("_dye_mask"));
        assertEquals(shell, dyed);
        assertTrue(Collections.disjoint(dyed, undyed));
    }

    @Test
    void theDyeMaskKeepsTheShadingOfEachHousingColour() throws IOException {
        checkColours(HOUSING_GREYS, read("_dye_mask"));
    }

    /** Each painted colour has its own expected colour, and each one of the table is in use. */
    private static void checkColours(Map<Integer, Integer> expected, BufferedImage image)
            throws IOException {
        BufferedImage source = read("");
        Set<Integer> found = new HashSet<>();
        for (Pixel pixel : visible(image)) {
            int painted = pixel.in(source) & 0xffffff;
            assertEquals(expected.get(painted), pixel.in(image) & 0xffffff, pixel::toString);
            found.add(painted);
        }
        assertEquals(expected.keySet(), found);
    }

    @Test
    void theDyeMaskIsGreyAndItsBrightestPixelIsWhite() throws IOException {
        BufferedImage mask = read("_dye_mask");
        int brightest = 0;
        for (Pixel pixel : visible(mask)) {
            int grey = pixel.in(mask) & 255;
            assertEquals(0xff000000 | grey * 0x010101, pixel.in(mask), pixel::toString);
            brightest = Math.max(brightest, grey);
        }
        assertEquals(255, brightest);
    }

    @Test
    void theShadeFilesHoldExactlyTheScreenPixels() throws IOException {
        BufferedImage lit = read("_shade_royal_blue");
        BufferedImage dark = read("_shade_royal_blue_dark");
        assertEquals(SCREEN, visible(lit));
        assertEquals(SCREEN, visible(dark));
        for (Pixel pixel : SCREEN) {
            assertEquals(unlit(pixel.in(lit)), pixel.in(dark), pixel::toString);
        }
    }

    @Test
    void theLitShadeKeepsEachScreenColourApart() throws IOException {
        checkColours(SCREEN_ROYAL_BLUES, read("_shade_royal_blue"));
    }

    @Test
    void theLitShadeHasTheMeanColourRoyalBlue() throws IOException {
        checkMean(ROYAL_BLUE, SCREEN, read("_shade_royal_blue"));
    }

    @Test
    void eachRoyalBlueGlowIsItsLampGlowWithTheScreenFromTheShade() throws IOException {
        BufferedImage shade = read("_shade_royal_blue");
        for (Lamp lamp : LAMPS) {
            BufferedImage glow = lamp.glow("");
            BufferedImage royalBlue = lamp.glow("_royal_blue");
            for (Pixel pixel : wholeTexture()) {
                BufferedImage expected = SCREEN.contains(pixel) ? shade : glow;
                assertEquals(pixel.in(expected), pixel.in(royalBlue), pixel::toString);
            }
        }
    }
}
