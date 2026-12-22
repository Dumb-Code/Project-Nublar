package net.dumbcode.projectnublar.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.imageio.ImageIO;
import net.dumbcode.projectnublar.RepositoryFiles;
import org.junit.jupiter.api.Test;

final class EggPrinterLookFilesTest {
    private static final Path BLOCK =
            RepositoryFiles.resolve(
                    Path.of("common/src/main/resources/assets/projectnublar/textures/block"));

    private record Pixel(int x, int y) {
        int in(BufferedImage image) {
            return image.getRGB(x, y);
        }
    }

    private record Shade(String name, int target, Set<Pixel> pixels) {
        BufferedImage overlay(String suffix) throws IOException {
            return read("_shade_" + name + suffix);
        }
    }

    private static final List<Shade> SHADES =
            List.of(
                    new Shade("light_orange", 0xff9357, region(61, 55, 63, 58, 61, 43, 63, 39)),
                    new Shade("dark_amber", 0xb34b09, region(63, 41, 63, 41, 63, 43)),
                    new Shade(
                            "bright_green",
                            0x40ff6a,
                            region(63, 62, 63, 63, 61, 63, 81, 9, 83, 9, 61, 41)),
                    new Shade(
                            "royal_blue",
                            0x10449e,
                            region(
                                    60, 35, 64, 37, 32, 39, 32, 40, 32, 41, 49, 29, 49, 30, 49, 31,
                                    61, 39)));

    private static Set<Pixel> region(int x, int y, int right, int bottom, int... points) {
        Set<Pixel> pixels = new HashSet<>();
        for (int v = y; v <= bottom; v++) {
            for (int u = x; u <= right; u++) {
                pixels.add(new Pixel(u, v));
            }
        }
        for (int i = 0; i < points.length; i += 2) {
            pixels.add(new Pixel(points[i], points[i + 1]));
        }
        return Set.copyOf(pixels);
    }

    private static BufferedImage read(String suffix) throws IOException {
        return ImageIO.read(BLOCK.resolve("egg_printer" + suffix + ".png").toFile());
    }

    private static Set<Pixel> lights() {
        Set<Pixel> points = new HashSet<>();
        for (Shade shade : SHADES) {
            points.addAll(shade.pixels());
        }
        return Set.copyOf(points);
    }

    private static Set<Pixel> visible(BufferedImage image) {
        Set<Pixel> points = new HashSet<>();
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                if (image.getRGB(x, y) >>> 24 != 0) {
                    points.add(new Pixel(x, y));
                }
            }
        }
        return Set.copyOf(points);
    }

    @Test
    void everyTextureIs128Square() throws IOException {
        for (String suffix :
                List.of(
                        "",
                        "_dark",
                        "_glow",
                        "_lights_off",
                        "_dye_mask",
                        "_glass_mask",
                        "_ghost")) {
            checkSize(read(suffix));
        }
        for (Shade shade : SHADES) {
            checkSize(shade.overlay(""));
            checkSize(shade.overlay("_dark"));
            checkSize(read("_glow_" + shade.name()));
        }
    }

    private static void checkSize(BufferedImage image) {
        assertEquals(128, image.getWidth());
        assertEquals(128, image.getHeight());
    }

    @Test
    void theBlockTextureFileIsUnchanged() throws IOException, NoSuchAlgorithmException {
        byte[] file = Files.readAllBytes(BLOCK.resolve("egg_printer.png"));
        assertEquals(
                "7e9df67dd902fcb60173f14d96e9af31b7eafe01ae45266285ce80180cb7380b",
                HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(file)));
    }

    @Test
    void theGlowMaskHoldsOnlyMapPixels() throws IOException {
        BufferedImage source = read("");
        BufferedImage glow = read("_glow");
        assertEquals(lights(), visible(glow));
        for (Pixel pixel : lights()) {
            assertEquals(pixel.in(source), pixel.in(glow), pixel::toString);
        }
    }

    @Test
    void theMapIsThePixelsOfThePlan() throws IOException {
        BufferedImage source = read("");
        BufferedImage off = read("_lights_off");
        Set<Pixel> changed = new HashSet<>();
        for (Pixel pixel : region(0, 0, 127, 127)) {
            if (pixel.in(source) != pixel.in(off)) {
                changed.add(pixel);
            }
        }
        assertEquals(44, changed.size());
        assertEquals(lights(), changed);
    }

    @Test
    void theDarkTextureIsDarkerEverywhereAndTheHousingKeeps84Percent() throws IOException {
        BufferedImage source = read("");
        BufferedImage dark = read("_dark");
        assertEquals(visible(source), visible(dark));
        Set<Pixel> map = lights();
        for (Pixel pixel : visible(source)) {
            int before = pixel.in(source);
            int after = pixel.in(dark);
            assertTrue(value(after) < value(before), pixel::toString);
            if (!map.contains(pixel)) {
                assertEquals(255, after >>> 24);
                for (int shift : List.of(0, 8, 16)) {
                    assertEquals(
                            Math.round(0.835 * ((before >>> shift) & 255)),
                            (after >>> shift) & 255,
                            pixel::toString);
                }
            }
        }
    }

    private static int value(int colour) {
        return Math.max(colour & 255, Math.max((colour >>> 8) & 255, (colour >>> 16) & 255));
    }

    private static int unlit(int colour) {
        return 0xff000000 | (int) Math.round(value(colour) * 0.25) * 0x010101;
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

    private static Set<Pixel> uv(JsonObject face) {
        var start = face.getAsJsonArray("uv");
        var size = face.getAsJsonArray("uv_size");
        int x = start.get(0).getAsInt();
        int y = start.get(1).getAsInt();
        int u = x + size.get(0).getAsInt();
        int v = y + size.get(1).getAsInt();
        return region(Math.min(x, u), Math.min(y, v), Math.max(x, u) - 1, Math.max(y, v) - 1);
    }

    @Test
    void theDyeMaskHasNoPixelOnDoorPanelRailNeedleEggOrPort() throws IOException {
        Set<Pixel> shell = new HashSet<>();
        Set<Pixel> excluded = new HashSet<>();
        BufferedImage source = read("");
        Set<Integer> paint =
                Set.of(
                        0x808795, 0x9098a5, 0x949ca8, 0xa3acb9, 0xafbac5, 0xc0cdd5, 0xd0dee4,
                        0xdee8ed, 0xecf4f8);
        for (var bone : EggPrinterIdleModelTest.bones().entrySet()) {
            boolean housing = Set.of("base", "Body").contains(bone.getKey());
            for (JsonObject cube : bone.getValue()) {
                for (var face : cube.getAsJsonObject("uv").entrySet()) {
                    for (Pixel point : uv(face.getValue().getAsJsonObject())) {
                        if (housing && paint.contains(point.in(source) & 0xffffff)) {
                            shell.add(point);
                        } else {
                            excluded.add(point);
                        }
                    }
                }
            }
        }
        Set<Pixel> dyed = visible(read("_dye_mask"));
        assertEquals(shell, dyed);
        assertTrue(java.util.Collections.disjoint(dyed, excluded));
    }

    @Test
    void theDyeMaskHasNoMapPixel() throws IOException {
        assertTrue(java.util.Collections.disjoint(visible(read("_dye_mask")), lights()));
    }

    @Test
    void theDyeMaskIsGreyAndItsBrightestPixelIsWhite() throws IOException {
        BufferedImage mask = read("_dye_mask");
        int brightest = 0;
        for (Pixel pixel : visible(mask)) {
            int grey = pixel.in(mask) & 255;
            assertEquals(0xff000000 | grey * 0x010101, pixel.in(mask));
            brightest = Math.max(brightest, grey);
        }
        assertEquals(255, brightest);
    }

    @Test
    void theGlassMaskLiesOnlyOnTheTwoBigFacesOfEachPane() throws IOException {
        BufferedImage source = read("");
        List<JsonObject> door = EggPrinterIdleModelTest.bones().get("Door");
        Set<Pixel> clear = new HashSet<>();
        for (int index : List.of(4, 6, 8)) {
            JsonObject faces = door.get(index).getAsJsonObject("uv");
            for (String side : index == 4 ? List.of("north", "south") : List.of("up", "down")) {
                for (Pixel pixel : uv(faces.getAsJsonObject(side))) {
                    if (pixel.in(source) >>> 24 == 0) {
                        clear.add(pixel);
                    }
                }
            }
        }
        BufferedImage mask = read("_glass_mask");
        assertEquals(420, clear.size());
        assertEquals(clear, visible(mask));
        for (Pixel pixel : clear) {
            assertEquals(0xffffffff, pixel.in(mask), pixel::toString);
        }
    }

    @Test
    void everyGlassMaskPixelIsOpaque() throws IOException {
        BufferedImage mask = read("_glass_mask");
        for (Pixel pixel : visible(mask)) {
            assertEquals(255, pixel.in(mask) >>> 24);
        }
    }

    @Test
    void eachShadeFileHoldsExactlyTheMapPixelsOfItsGroup() throws IOException {
        for (Shade shade : SHADES) {
            assertEquals(shade.pixels(), visible(shade.overlay("")));
            assertEquals(shade.pixels(), visible(shade.overlay("_dark")));
        }
    }

    @Test
    void eachLitShadeHasTheMeanColourOfTheTable() throws IOException {
        for (Shade shade : SHADES) {
            BufferedImage image = shade.overlay("");
            for (int shift : List.of(0, 8, 16)) {
                double sum = 0;
                for (Pixel pixel : shade.pixels()) {
                    sum += (pixel.in(image) >>> shift) & 255;
                }
                assertEquals(
                        (shade.target() >>> shift) & 255,
                        sum / shade.pixels().size(),
                        2.0,
                        shade.name());
            }
        }
    }

    @Test
    void aLitShadeKeepsEachPixelsOffsetFromTheMean() throws IOException {
        // Each distinct painted colour after the common OKLab shift and sRGB clipping.
        List<Map<Integer, Integer>> expected =
                List.of(
                        Map.of(
                                0x932032, 0xf1825d, 0xa82929, 0xff8c51, 0xad233d, 0xff8a69,
                                0xb13f2d, 0xff9f55, 0xb65231, 0xffb05a, 0xbf2d2d, 0xff9455),
                        Map.of(0xcbaf1b, 0xb55b08, 0xcc921b, 0xb03809),
                        Map.of(0x1ea152, 0x3bff84, 0x1f7b3d, 0x3efb6d, 0x248a2c, 0x44ff56),
                        Map.of(
                                0x1b719e, 0x080b7a, 0x347cb0, 0x16188b, 0x3f95bc, 0x143999,
                                0x44a5c3, 0x104ba1, 0x4ab5cb, 0x0f5bab));
        BufferedImage source = read("");
        for (int i = 0; i < SHADES.size(); i++) {
            Shade shade = SHADES.get(i);
            BufferedImage lit = shade.overlay("");
            for (Pixel point : shade.pixels()) {
                int colour = expected.get(i).get(point.in(source) & 0xffffff);
                assertEquals(0xff000000 | colour, point.in(lit), point::toString);
            }
        }
    }

    @Test
    void eachDarkShadeIsTheUnlitGreyOfItsLitShade() throws IOException {
        for (Shade shade : SHADES) {
            BufferedImage lit = shade.overlay("");
            BufferedImage dark = shade.overlay("_dark");
            for (Pixel point : shade.pixels()) {
                assertEquals(unlit(point.in(lit)), point.in(dark), point::toString);
            }
        }
    }

    @Test
    void eachShadeGlowMaskIsTheGlowMaskWithItsGroupFromTheLitShade() throws IOException {
        BufferedImage glow = read("_glow");
        for (Shade shade : SHADES) {
            BufferedImage lit = shade.overlay("");
            BufferedImage changed = read("_glow_" + shade.name());
            assertEquals(lights(), visible(changed));
            for (Pixel point : lights()) {
                assertEquals(
                        point.in(shade.pixels().contains(point) ? lit : glow), point.in(changed));
            }
        }
    }

    @Test
    void theGlowMaskHoldsOnlyTheLitCellsOfAMeterTrack() throws IOException {
        BufferedImage glow = read("_glow");
        for (int row = 60; row <= 63; row++) {
            assertEquals(row == 63, glow.getRGB(61, row) != 0);
            assertEquals(row >= 62, glow.getRGB(63, row) != 0);
        }
    }

    @Test
    void theGhostTextureHoldsOnlyTheOuterEggFacesAt35Percent() throws IOException {
        BufferedImage source = read("");
        BufferedImage ghost = read("_ghost");
        Set<Pixel> skin = new HashSet<>();
        var egg = EggPrinterIdleModelTest.bones().get("Egg");
        for (int i = 0; i < egg.size(); i++) {
            var faces = egg.get(i).getAsJsonObject("uv");
            for (String side : List.of("north", "east", "south", "west")) {
                skin.addAll(uv(faces.getAsJsonObject(side)));
            }
            if (i == 0) {
                skin.addAll(uv(faces.getAsJsonObject("up")));
            }
            if (i == 1) {
                for (String side : List.of("up", "down")) {
                    var ring = new HashSet<>(uv(faces.getAsJsonObject(side)));
                    int x = ring.stream().mapToInt(Pixel::x).min().orElseThrow();
                    int y = ring.stream().mapToInt(Pixel::y).min().orElseThrow();
                    ring.removeAll(region(x + 1, y + 1, x + 4, y + 4));
                    skin.addAll(ring);
                }
            }
        }
        assertEquals(289, skin.size());
        assertEquals(skin, visible(ghost));
        for (Pixel pixel : skin) {
            assertEquals((89 << 24) | (pixel.in(source) & 0xffffff), pixel.in(ghost));
        }
    }
}
