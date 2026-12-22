package net.dumbcode.projectnublar.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/** File and pixel checks for the Egg Printer screen. */
final class EggPrinterSpriteFilesTest {
    private static final String GUI = "/assets/projectnublar/textures/gui/";
    private static final String SPRITES = GUI + "sprites/egg_printer/";
    private static final int PAPER = 0xFFD8D8CE;
    private static final int RECESS_X = 145;
    private static final int RECESS_Y = 57;
    private static final int ITEM_INSET = 3;
    private static final List<String> NAMES =
            List.of(
                    "chip_ok",
                    "chip_warn",
                    "chip_run",
                    "chip_fault",
                    "chip_edge",
                    "icon_ok",
                    "icon_warn",
                    "icon_run_ring",
                    "icon_fault",
                    "glow_slot_warn",
                    "glow_slot_ok",
                    "message",
                    "message_bar_ok",
                    "slot_chip",
                    "slot_sensor",
                    "egg_lines");

    @Test
    void everyListedSpriteHasItsFile() {
        for (String name : NAMES) {
            String path = SPRITES + name + ".png";
            assertNotNull(getClass().getResource(path), path);
        }
    }

    @Test
    void spritesHaveTheirSizes() throws IOException {
        checkSizes(9, 11, "chip_ok", "chip_warn", "chip_run", "chip_fault", "chip_edge");
        checkSizes(7, 7, "icon_ok", "icon_warn", "icon_fault");
        checkSizes(7, 112, "icon_run_ring");
        checkSizes(44, 44, "glow_slot_warn", "glow_slot_ok");
        checkSizes(29, 26, "message");
        checkSizes(2, 8, "message_bar_ok");
        checkSizes(22, 27, "slot_chip", "slot_sensor");
        checkSizes(43, 66, "egg_lines");
    }

    private static void checkSizes(int width, int height, String... names) throws IOException {
        for (String name : names) {
            BufferedImage image = sprite(name);
            assertEquals(width, image.getWidth(), name);
            assertEquals(height, image.getHeight(), name);
        }
    }

    @Test
    void everyNineSliceHasMetadataThatFitsItsImage() throws IOException {
        for (String name :
                List.of("chip_ok", "chip_warn", "chip_run", "chip_fault", "chip_edge", "message")) {
            try (var in = resource(SPRITES + name + ".png.mcmeta");
                    var reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                JsonObject scaling =
                        JsonParser.parseReader(reader)
                                .getAsJsonObject()
                                .getAsJsonObject("gui")
                                .getAsJsonObject("scaling");
                BufferedImage image = sprite(name);
                assertEquals("nine_slice", scaling.get("type").getAsString(), name);
                assertEquals(image.getWidth(), scaling.get("width").getAsInt(), name);
                assertEquals(image.getHeight(), scaling.get("height").getAsInt(), name);
                assertTrue(scaling.get("stretch_inner").getAsBoolean(), name);
                if (name.equals("message")) {
                    JsonObject border = scaling.getAsJsonObject("border");
                    int left = border.get("left").getAsInt();
                    int top = border.get("top").getAsInt();
                    assertEquals(14, left);
                    assertEquals(12, top);
                    assertEquals(left, border.get("right").getAsInt());
                    assertEquals(top, border.get("bottom").getAsInt());
                    assertEquals(1, image.getWidth() - 2 * left, name);
                    assertTrue(image.getHeight() > 2 * top, name);
                } else {
                    int border = scaling.get("border").getAsInt();
                    assertEquals(4, border, name);
                    assertEquals(1, image.getWidth() - 2 * border, name);
                    assertTrue(image.getHeight() > 2 * border, name);
                }
            }
        }
    }

    @Test
    void noSpriteHasAnOpaqueMagentaPixel() throws IOException {
        for (String name : NAMES) {
            BufferedImage image = sprite(name);
            for (int y = 0; y < image.getHeight(); y++) {
                for (int x = 0; x < image.getWidth(); x++) {
                    assertNotEquals(0xFFFF00FF, image.getRGB(x, y), name + " at " + x + ", " + y);
                }
            }
        }
    }

    @Test
    void eachChipHasTheFaceColourOfItsState() throws IOException {
        checkFace("chip_ok", 0xFF314540);
        checkFace("chip_warn", 0xFF4B3C36);
        checkFace("chip_run", 0xFF2E425B);
        checkFace("chip_fault", 0xFF472032);
    }

    private static void checkFace(String name, int colour) throws IOException {
        BufferedImage chip = sprite(name);
        for (int y = 0; y < 11; y++) {
            int inset = Math.max(0, 2 - Math.min(y, 10 - y));
            for (int x = 0; x < 9; x++) {
                int pixel = chip.getRGB(x, y);
                String where = name + " at " + x + ", " + y;
                if (x < inset || x >= 9 - inset) {
                    assertEquals(0, pixel >>> 24, where);
                } else {
                    assertEquals(colour, pixel, where);
                }
            }
        }
    }

    @Test
    void theChipEdgeIsOnlyAnOutline() throws IOException {
        BufferedImage edge = sprite("chip_edge");
        List<String> rows =
                List.of(
                        "..#####..",
                        ".#.....#.",
                        "#.......#",
                        "#.......#",
                        "#.......#",
                        "#.......#",
                        "#.......#",
                        "#.......#",
                        "#.......#",
                        ".#.....#.",
                        "..#####..");
        for (int y = 0; y < rows.size(); y++) {
            for (int x = 0; x < rows.get(y).length(); x++) {
                int pixel = edge.getRGB(x, y);
                String where = "chip_edge at " + x + ", " + y;
                if (rows.get(y).charAt(x) == '#') {
                    assertEquals(PAPER, pixel, where);
                } else {
                    assertEquals(0, pixel >>> 24, where);
                }
            }
        }
    }

    @Test
    void theEggLinesHaveTheAlphaOfTheEggPicture() throws IOException {
        BufferedImage egg = image(GUI + "egg.png");
        BufferedImage lines = sprite("egg_lines");
        assertEquals(egg.getWidth(), lines.getWidth());
        assertEquals(egg.getHeight(), lines.getHeight());
        for (int y = 0; y < egg.getHeight(); y++) {
            for (int x = 0; x < egg.getWidth(); x++) {
                int alpha = egg.getRGB(x, y) >>> 24;
                assertEquals(alpha, lines.getRGB(x, y) >>> 24, "alpha at " + x + ", " + y);
                if (alpha > 0) {
                    assertEquals(0xD8D8CE, lines.getRGB(x, y) & 0xFFFFFF);
                }
            }
        }
    }

    @Test
    void theSlotFramesHaveTheRecessOfTheScreenArt() throws IOException {
        // The two imprints in the idle panel of egg-printer-states.png. Dots show the recess.
        checkRecess(
                "slot_chip",
                """
                ................
                ................
                ....oooooooo....
                ...o........o...
                ..o##......##o..
                .o###......###o.
                .o##........##o.
                .o.##......##.o.
                .o###......###o.
                .o##........##o.
                .o.##......##.o.
                .o###......###o.
                .o##........##o.
                .ooo........ooo.
                ....oooooooo....
                ................
                """);
        checkRecess(
                "slot_sensor",
                """
                ................
                .....ooo........
                ....o...ooo.....
                ...o.......ooo..
                ..o..........o..
                .o............o.
                .o.............o
                ..o...o........o
                ..o..o.o......o.
                ..o...o......o..
                ...o........o...
                ....o.......o...
                .....o......o...
                ......oo...o....
                ........ooo.....
                ................
                """);
    }

    private static void checkRecess(String name, String imprint) throws IOException {
        BufferedImage screen = image(GUI + "egg_printer.png");
        BufferedImage slot = sprite(name);
        List<String> rows = imprint.lines().toList();
        for (int y = 0; y < 27; y++) {
            for (int x = 0; x < 22; x++) {
                int u = x - ITEM_INSET;
                int v = y - ITEM_INSET;
                char mark = u >= 0 && u < 16 && v >= 0 && v < 16 ? rows.get(v).charAt(u) : '.';
                int expected =
                        switch (mark) {
                            case 'o' -> 0xFF262F42;
                            case '#' -> 0xFF221E35;
                            default -> screen.getRGB(RECESS_X + x, RECESS_Y + y);
                        };
                assertEquals(expected, slot.getRGB(x, y), name + " at " + x + ", " + y);
            }
        }
    }

    private static BufferedImage sprite(String name) throws IOException {
        return image(SPRITES + name + ".png");
    }

    private static BufferedImage image(String path) throws IOException {
        try (var in = resource(path)) {
            BufferedImage image = ImageIO.read(in);
            assertNotNull(image, path);
            return image;
        }
    }

    private static InputStream resource(String path) {
        InputStream in = EggPrinterSpriteFilesTest.class.getResourceAsStream(path);
        assertNotNull(in, path);
        return in;
    }
}
