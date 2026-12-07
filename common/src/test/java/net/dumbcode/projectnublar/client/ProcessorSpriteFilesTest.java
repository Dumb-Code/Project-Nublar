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
import java.util.BitSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/** Resource contracts for the Fossil Processor screen and its approved pixel art. */
class ProcessorSpriteFilesTest {

    private static final String TEXTURES = "/assets/projectnublar/textures/";
    private static final String SPRITES = TEXTURES + "gui/sprites/processor/";

    @Test
    void eachSpriteExistsWithItsSize() throws IOException {
        checkSizes(9, 11, "chip_warn", "chip_run", "chip_ok");
        checkSizes(7, 7, "icon_warn", "icon_ok");
        checkSizes(7, 112, "icon_run_ring");
        checkSizes(26, 26, "glow_slot_warn", "glow_slot_ok");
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
        for (String name : List.of("chip_warn", "chip_run", "chip_ok", "message")) {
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
    void theChipIconsDifferByShape() throws IOException {
        assertNotEquals(alphaMask("icon_warn"), alphaMask("icon_ok"));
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
