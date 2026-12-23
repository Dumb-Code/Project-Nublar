package net.dumbcode.projectnublar.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/** File and pixel checks for the Incubator screen and its bed pictures. */
final class IncubatorSpriteFilesTest {
    private static final String GUI = "/assets/projectnublar/textures/gui/";
    private static final String SPRITES = GUI + "sprites/incubator/";
    private static final String SCREEN = GUI + "incubator.png";
    private static final String BED_SHEET = GUI + "incubator_bed.png";
    private static final int CLEAR = 0;
    private static final int MAGENTA = 0xFF_FF_00_FF;
    private static final int OUTLINE = 0xFF_C6_C6_C6;
    private static final int SPROUT_INK = 0xFF_5A_54_55;
    private static final int WELL = 0xFF_2B_21_26;
    private static final int BED_DARK = 0xFF_18_10_16;
    private static final int BED_EDGE = 0xFF_5A_54_55;
    private static final int PLANT_SLOT_X = 7;
    private static final int PLANT_SLOT_Y = 110;
    private static final int BED_X = 176;
    private static final int BED_WIDTH = 158;
    private static final int BED_HEIGHT = 115;
    private static final int BED_BORDER = 4;
    private static final int BED_COLUMNS = 11;
    private static final int BED_PICTURES = 101;
    private static final List<String> NINE_SLICES =
            List.of("chip_ok", "chip_warn", "chip_run", "chip_fault", "message");
    private static final List<String> NAMES =
            List.of(
                    "chip_ok",
                    "chip_warn",
                    "chip_run",
                    "chip_fault",
                    "icon_ok",
                    "icon_warn",
                    "icon_run_ring",
                    "icon_fault",
                    "glow_slot_warn",
                    "message",
                    "message_bar_ok",
                    "message_bar_fault",
                    "slot_bulb",
                    "slot_container",
                    "cue_ok",
                    "cue_full",
                    "cue_check",
                    "cue_cross");

    @Test
    void everyListedSpriteHasItsFile() {
        for (String name : NAMES) {
            String path = SPRITES + name + ".png";
            assertNotNull(getClass().getResource(path), path);
        }
    }

    @Test
    void spritesHaveTheirSizes() throws IOException {
        checkSizes(9, 11, "chip_ok", "chip_warn", "chip_run", "chip_fault");
        checkSizes(7, 7, "icon_ok", "icon_warn", "icon_fault", "cue_check", "cue_cross");
        checkSizes(7, 112, "icon_run_ring");
        checkSizes(44, 44, "glow_slot_warn");
        checkSizes(29, 26, "message");
        checkSizes(2, 8, "message_bar_ok", "message_bar_fault");
        checkSizes(16, 16, "slot_bulb", "slot_container", "cue_ok", "cue_full");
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
        for (String name : NINE_SLICES) {
            JsonObject scaling = scaling(name);
            BufferedImage image = sprite(name);
            assertEquals("nine_slice", scaling.get("type").getAsString(), name);
            assertEquals(image.getWidth(), wholeNumber(scaling, "width"), name);
            assertEquals(image.getHeight(), wholeNumber(scaling, "height"), name);
            JsonPrimitive stretchInner = scaling.getAsJsonPrimitive("stretch_inner");
            assertTrue(stretchInner.isBoolean() && stretchInner.getAsBoolean(), name);
            if (name.equals("message")) {
                JsonObject border = scaling.getAsJsonObject("border");
                assertEquals(14, wholeNumber(border, "left"));
                assertEquals(14, wholeNumber(border, "right"));
                assertEquals(12, wholeNumber(border, "top"));
                assertEquals(12, wholeNumber(border, "bottom"));
            } else {
                assertEquals(4, wholeNumber(scaling, "border"), name);
            }
        }
    }

    /** The game's codec refuses a number in quotes, but Gson reads it. */
    private static int wholeNumber(JsonObject json, String key) {
        JsonPrimitive value = json.getAsJsonPrimitive(key);
        assertTrue(value.isNumber(), key);
        return value.getAsInt();
    }

    private static JsonObject scaling(String name) throws IOException {
        try (var in = resource(SPRITES + name + ".png.mcmeta");
                var reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader)
                    .getAsJsonObject()
                    .getAsJsonObject("gui")
                    .getAsJsonObject("scaling");
        }
    }

    @Test
    void noSpriteHasAnOpaqueMagentaPixel() throws IOException {
        for (String name : NAMES) {
            BufferedImage image = sprite(name);
            for (int y = 0; y < image.getHeight(); y++) {
                for (int x = 0; x < image.getWidth(); x++) {
                    assertNotEquals(MAGENTA, image.getRGB(x, y), name + " at " + x + ", " + y);
                }
            }
        }
    }

    @Test
    void eachChipHasTheFaceColourOfItsState() throws IOException {
        checkChip("chip_ok", 0xFF_29_3A_28);
        checkChip("chip_warn", 0xFF_43_31_1E);
        checkChip("chip_run", 0xFF_26_37_42);
        checkChip("chip_fault", 0xFF_3F_15_1A);
    }

    private static void checkChip(String name, int face) throws IOException {
        List<String> rows =
                List.of(
                        "..#####..",
                        ".#ooooo#.",
                        "#ooooooo#",
                        "#ooooooo#",
                        "#ooooooo#",
                        "#ooooooo#",
                        "#ooooooo#",
                        "#ooooooo#",
                        "#ooooooo#",
                        ".#ooooo#.",
                        "..#####..");
        BufferedImage chip = sprite(name);
        for (int y = 0; y < rows.size(); y++) {
            for (int x = 0; x < rows.get(y).length(); x++) {
                int expected =
                        switch (rows.get(y).charAt(x)) {
                            case '#' -> OUTLINE;
                            case 'o' -> face;
                            default -> CLEAR;
                        };
                assertEquals(expected, chip.getRGB(x, y), name + " at " + x + ", " + y);
            }
        }
    }

    @Test
    void theSlotFramesHaveTheWellOfThePlantSlot() throws IOException {
        checkSlot(
                "slot_bulb",
                """
                ................
                ................
                ......oooo......
                .....o....o.....
                .....o....o.....
                .....o....o.....
                ......oo.o......
                ......oooo......
                ......o..o......
                .....oooooo.....
                .....oooo.o.....
                .....oooo.o.....
                ......o..o......
                .......oo.......
                ................
                ................
                """);
        checkSlot(
                "slot_container",
                """
                ................
                ................
                ................
                ......oooo......
                ....oooo..oo....
                ...oo.......o...
                ...ooo......o...
                ...o..ooo...o...
                ...o........o...
                ...o........o...
                ...o........o...
                ....oo....oo....
                ......oooo......
                ................
                ................
                ................
                """);
    }

    private static void checkSlot(String name, String imprint) throws IOException {
        BufferedImage screen = image(SCREEN);
        BufferedImage slot = sprite(name);
        List<String> rows = imprint.lines().toList();
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int expected = screen.getRGB(PLANT_SLOT_X + x, PLANT_SLOT_Y + y);
                boolean inside = x > 0 && x < 15 && y > 0 && y < 15;
                if (rows.get(y).charAt(x) == 'o') {
                    expected = SPROUT_INK;
                } else if (inside && expected == SPROUT_INK) {
                    // The plant slot's own sprout is not in the frame of another slot.
                    expected = WELL;
                }
                assertEquals(expected, slot.getRGB(x, y), name + " at " + x + ", " + y);
            }
        }
    }

    @Test
    void theCueSquaresAreOneColourAtFortyPercent() throws IOException {
        checkCue("cue_ok", 0x66_55_80_30);
        checkCue("cue_full", 0x66_96_38_3A);
    }

    private static void checkCue(String name, int colour) throws IOException {
        BufferedImage cue = sprite(name);
        for (int y = 0; y < cue.getHeight(); y++) {
            for (int x = 0; x < cue.getWidth(); x++) {
                assertEquals(colour, cue.getRGB(x, y), name + " at " + x + ", " + y);
            }
        }
    }

    @Test
    void theBedSheetHasTwentyOnePictures() throws IOException {
        BufferedImage sheet = image(BED_SHEET);
        assertEquals(1_738, sheet.getWidth());
        assertEquals(1_150, sheet.getHeight());
    }

    @Test
    void bedPictureZeroIsTheBedOfTheScreenArt() throws IOException {
        BufferedImage screen = image(SCREEN);
        BufferedImage picture = bedPicture(image(BED_SHEET), 0);
        for (int y = 0; y < BED_HEIGHT; y++) {
            for (int x = 0; x < BED_WIDTH; x++) {
                assertEquals(screen.getRGB(BED_X + x, y), picture.getRGB(x, y), x + ", " + y);
            }
        }
    }

    @Test
    void noBedPictureChangesAFramePixelOfTheBed() throws IOException {
        BufferedImage sheet = image(BED_SHEET);
        BufferedImage bare = bedPicture(sheet, 0);
        for (int i = 1; i < BED_PICTURES; i++) {
            BufferedImage picture = bedPicture(sheet, i);
            for (int y = 0; y < BED_HEIGHT; y++) {
                for (int x = 0; x < BED_WIDTH; x++) {
                    if (isFrame(bare, x, y)) {
                        String where = "picture " + i + " at " + x + ", " + y;
                        assertEquals(bare.getRGB(x, y), picture.getRGB(x, y), where);
                    }
                }
            }
        }
    }

    /** The outline of the bed, and the clear notch with its edge for the plant controls. */
    private static boolean isFrame(BufferedImage bare, int x, int y) {
        int pixel = bare.getRGB(x, y);
        return x < BED_BORDER
                || x >= BED_WIDTH - BED_BORDER
                || y < BED_BORDER
                || y >= BED_HEIGHT - BED_BORDER
                || pixel >>> 24 == 0
                || pixel == BED_DARK
                || pixel == BED_EDGE;
    }

    @Test
    void eachBedPictureHasAtLeastThePlantPixelsOfTheOneBefore() throws IOException {
        BufferedImage sheet = image(BED_SHEET);
        BufferedImage bare = bedPicture(sheet, 0);
        int before = 0;
        for (int i = 1; i < BED_PICTURES; i++) {
            int plants = changedPixels(bare, bedPicture(sheet, i));
            assertTrue(plants >= before, "picture " + i + ": " + plants + " after " + before);
            before = plants;
        }
        assertEquals(15_486, before, "plant pixels of the full bed");
    }

    private static int changedPixels(BufferedImage bare, BufferedImage picture) {
        int changed = 0;
        for (int y = 0; y < BED_HEIGHT; y++) {
            for (int x = 0; x < BED_WIDTH; x++) {
                if (bare.getRGB(x, y) != picture.getRGB(x, y)) {
                    changed++;
                }
            }
        }
        return changed;
    }

    @Test
    void theBedArtOfTheScreenIsUnchanged() throws IOException, NoSuchAlgorithmException {
        try (var in = resource(SCREEN)) {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(in.readAllBytes());
            assertEquals(
                    "361a5ab1161461f5adf5bfad7e5b1c28867b18286054870bdf09a8c35760e04f",
                    HexFormat.of().formatHex(hash));
        }
    }

    private static BufferedImage bedPicture(BufferedImage sheet, int index) {
        return sheet.getSubimage(
                index % BED_COLUMNS * BED_WIDTH,
                index / BED_COLUMNS * BED_HEIGHT,
                BED_WIDTH,
                BED_HEIGHT);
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
        InputStream in = IncubatorSpriteFilesTest.class.getResourceAsStream(path);
        assertNotNull(in, path);
        return in;
    }
}
