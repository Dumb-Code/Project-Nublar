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
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.BitSet;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/** Resource contracts for the Fossil Processor screen and its approved pixel art. */
class ProcessorSpriteFilesTest {

    private static final String TEXTURES = "/assets/projectnublar/textures/";
    private static final String SPRITES = TEXTURES + "gui/sprites/processor/";

    /** The alpha of the slot glow's line and its 2 px halo, from the slot out (D540). */
    private static final int[] SLOT_GLOW_ALPHAS = {166, 87, 36};

    /** The first and last pixel of the slot glow's line box, the 20 px box around the slot. */
    private static final int LINE_FIRST = 2;

    private static final int LINE_LAST = 21;

    /** The red of a fault chip and its icon (D533). */
    private static final int FAULT_RED = 0xDC2828;

    /** The SHA-256 of the arrow glow at 24bf637a: D540 changes only the slot glows. */
    private static final String ARROW_GLOW_SHA256 =
            "a5d51f30dd2fd042747861607294feb2d202d2403f0a5e22e82b66846c14d981";

    @Test
    void eachSpriteExistsWithItsSize() throws IOException {
        checkSizes(9, 11, "chip_warn", "chip_run", "chip_ok", "chip_fault");
        checkSizes(7, 7, "icon_warn", "icon_ok", "icon_fault");
        checkSizes(7, 112, "icon_run_ring");
        checkSizes(24, 24, "glow_slot_warn", "glow_slot_ok");
        checkSizes(17, 25, "glow_arrow");
        checkSizes(9, 14, "message");
        checkSizes(2, 8, "message_bar_water", "message_bar_ok");
        checkSizes(4, 1, "gauge_notch", "gauge_notch_low");
        checkSizes(18, 1, "gauge_surface");
        checkSizes(3, 1, "gauge_fleck");
        checkSizes(16, 16, "slot_fossil");
    }

    @Test
    void eachStretchedSpriteHasItsNineSlice() throws IOException {
        for (String name : List.of("chip_warn", "chip_run", "chip_ok", "chip_fault", "message")) {
            try (var in = resource(SPRITES + name + ".png.mcmeta");
                    var reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                JsonObject scaling =
                        JsonParser.parseReader(reader)
                                .getAsJsonObject()
                                .getAsJsonObject("gui")
                                .getAsJsonObject("scaling");
                BufferedImage sprite = image(SPRITES + name + ".png");
                assertEquals("nine_slice", scaling.get("type").getAsString(), name);
                assertEquals(sprite.getWidth(), scaling.get("width").getAsInt(), name);
                assertEquals(sprite.getHeight(), scaling.get("height").getAsInt(), name);
                assertEquals(
                        name.equals("message") ? 4 : 3, scaling.get("border").getAsInt(), name);
                assertTrue(scaling.get("stretch_inner").getAsBoolean(), name);
            }
        }
    }

    @Test
    void theRingHasSixteenFrames() throws IOException {
        BufferedImage strip = image(SPRITES + "icon_run_ring.png");
        assertEquals(7, strip.getWidth());
        assertEquals(16 * 7, strip.getHeight());
        Set<BitSet> frames = new HashSet<>();
        for (int frame = 0; frame < 16; frame++) {
            BitSet bright = new BitSet();
            int dim = 0;
            for (int y = 0; y < 7; y++) {
                for (int x = 0; x < 7; x++) {
                    int pixel = strip.getRGB(x, frame * 7 + y);
                    if (pixel == 0xFF5FD3F3) {
                        bright.set(y * 7 + x);
                    } else if (pixel == 0x26FFFFFF) {
                        dim++;
                    } else {
                        assertEquals(0, pixel >>> 24);
                    }
                }
            }
            assertEquals(6, bright.cardinality());
            assertEquals(10, dim);
            frames.add(bright);
        }
        assertEquals(16, frames.size());
    }

    @Test
    void theSlotGlowsHaveTheirLineAndTwoHaloBands() throws IOException {
        checkSlotGlow("glow_slot_warn", 0xF0B43C);
        checkSlotGlow("glow_slot_ok", 0x6EE36E);
    }

    @Test
    void theArrowGlowKeepsItsBytes() throws IOException, NoSuchAlgorithmException {
        try (InputStream in = resource(SPRITES + "glow_arrow.png")) {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(in.readAllBytes());
            assertEquals(ARROW_GLOW_SHA256, HexFormat.of().formatHex(hash));
        }
    }

    @Test
    void theChipIconsDifferByShape() throws IOException {
        assertNotEquals(alphaMask("icon_warn"), alphaMask("icon_ok"));
    }

    @Test
    void theFaultChipIsTheAmberChipInRed() throws IOException {
        assertEquals(alphaMask("chip_warn"), alphaMask("chip_fault"));
        BufferedImage frame = image(SPRITES + "chip_fault.png");
        int middle = frame.getRGB(frame.getWidth() / 2, frame.getHeight() / 2);
        int red = (middle >> 16) & 0xFF;
        assertTrue(red > ((middle >> 8) & 0xFF) && red > (middle & 0xFF), "not red: " + middle);
        assertEquals(alphaMask("icon_warn"), alphaMask("icon_fault"));
        BufferedImage icon = image(SPRITES + "icon_fault.png");
        for (int y = 0; y < icon.getHeight(); y++) {
            for (int x = 0; x < icon.getWidth(); x++) {
                int pixel = icon.getRGB(x, y);
                if (pixel >>> 24 != 0) {
                    assertEquals(0xFF000000 | FAULT_RED, pixel, "icon pixel at " + x + ", " + y);
                }
            }
        }
    }

    @Test
    void theFossilIconKeepsTheRibcagePixels() throws IOException {
        BufferedImage original = image(TEXTURES + "block/fossil_overlay/common/ribcage.png");
        BufferedImage slot = image(SPRITES + "slot_fossil.png");
        for (int y = 0; y < original.getHeight(); y++) {
            for (int x = 0; x < original.getWidth(); x++) {
                int pixel = original.getRGB(x, y);
                int alpha = (int) Math.round((pixel >>> 24) * 0.28);
                assertEquals(
                        (alpha << 24) | (pixel & 0xFFFFFF),
                        slot.getRGB(x, y),
                        "ribcage pixel at " + x + ", " + y);
            }
        }
    }

    private static void checkSizes(int width, int height, String... names) throws IOException {
        for (String name : names) {
            BufferedImage sprite = image(SPRITES + name + ".png");
            assertEquals(width, sprite.getWidth(), name);
            assertEquals(height, sprite.getHeight(), name);
        }
    }

    /**
     * Checks one slot glow pixel by pixel: the line on the edge of the 20 px box, then one band per
     * pixel outward, all in the glow's colour; the inside of the box is clear.
     */
    private static void checkSlotGlow(String name, int rgb) throws IOException {
        BufferedImage sprite = image(SPRITES + name + ".png");
        for (int y = 0; y < sprite.getHeight(); y++) {
            for (int x = 0; x < sprite.getWidth(); x++) {
                int outside =
                        Math.max(
                                Math.max(LINE_FIRST - x, x - LINE_LAST),
                                Math.max(LINE_FIRST - y, y - LINE_LAST));
                int pixel = sprite.getRGB(x, y);
                String where = name + " pixel at " + x + ", " + y;
                if (outside < 0) {
                    assertEquals(0, pixel >>> 24, where);
                } else {
                    assertEquals(SLOT_GLOW_ALPHAS[outside], pixel >>> 24, where);
                    assertEquals(rgb, pixel & 0xFFFFFF, where);
                }
            }
        }
    }

    private static BitSet alphaMask(String name) throws IOException {
        BufferedImage sprite = image(SPRITES + name + ".png");
        BitSet mask = new BitSet();
        for (int y = 0; y < sprite.getHeight(); y++) {
            for (int x = 0; x < sprite.getWidth(); x++) {
                mask.set(y * sprite.getWidth() + x, (sprite.getRGB(x, y) >>> 24) > 0);
            }
        }
        return mask;
    }

    private static BufferedImage image(String path) throws IOException {
        try (InputStream in = resource(path)) {
            BufferedImage result = ImageIO.read(in);
            assertNotNull(result, path);
            return result;
        }
    }

    private static InputStream resource(String path) {
        InputStream in = ProcessorSpriteFilesTest.class.getResourceAsStream(path);
        assertNotNull(in, path);
        return in;
    }
}
