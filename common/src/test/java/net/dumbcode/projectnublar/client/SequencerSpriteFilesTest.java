package net.dumbcode.projectnublar.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/**
 * The agent-made sprites of the Sequencer frame and the Sequence tab (F1.4 Task 14, D310): every
 * file of the task list is in the mod, every nine-slice has a {@code .png.mcmeta} that fits its
 * image, the glows are soft, the sizes are the ones the approved mock-ups set, and no sprite keeps
 * a magenta stand-in pixel. A missing GUI sprite draws the purple-black "missing" texture without a
 * crash, so only this test catches it.
 */
class SequencerSpriteFilesTest {

    private static final String SPRITE_FOLDER =
            "/assets/projectnublar/textures/gui/sprites/sequencer/";

    private static final String DNA_SPIRAL = "/assets/projectnublar/textures/gui/dna_spiral.png";

    /** The smallest repeated tile of a nine-slice that tiles its inner part (D309). */
    private static final int MIN_TILE = 16;

    private static final int OPAQUE_MAGENTA = 0xFFFF00FF;

    /** Sprites drawn at their own size, in slices or stretched as one flat colour. */
    private static final List<String> WHOLE_SPRITES =
            List.of(
                    "slot_drive",
                    "slot_sample",
                    "slot_leftover",
                    "slot_well",
                    "glow_slot",
                    "chip_alert",
                    "chip_alert_fault",
                    "chip_tick",
                    "chip_dot",
                    "message_accent",
                    "helix_light",
                    "helix_read_head",
                    "run_square",
                    "run_circle",
                    "run_diamond",
                    "tab_selected",
                    "tab_hover",
                    "marker_line",
                    "row_hover",
                    "row_bar_fill",
                    "row_bar_fill_done",
                    "row_bar_wave",
                    "gene_square",
                    "gene_square_medium",
                    "gene_square_high",
                    "gene_square_filled",
                    "gene_square_isolated",
                    "gene_mark",
                    "icon_lock",
                    "row_selected_isolated",
                    "row_selected_gene",
                    "message_accent_isolated",
                    "card_panel",
                    "card_panel_medium",
                    "card_panel_high",
                    "animal_tick",
                    "back_arrow");

    /** Sprites that the game stretches to a size: each has a nine-slice {@code .mcmeta}. */
    private static final List<String> NINE_SLICES =
            List.of(
                    "glow_button",
                    "glow_panel",
                    "chip_frame",
                    "badge_isolated",
                    "badge_locked",
                    "badge_locked_medium",
                    "badge_locked_high",
                    "message_frame",
                    "message_frame_medium",
                    "message_frame_high",
                    "popup_outline",
                    "row_selected",
                    "row_bar_track",
                    "row_bar_track_medium",
                    "row_bar_track_high",
                    "row_bar_track_selected",
                    "card_bracket",
                    "list_panel",
                    "list_panel_medium",
                    "list_panel_high");

    /** The glows of the next input (L3): one peak frame each, which the screen pulses. */
    private static final List<String> GLOWS = List.of("glow_slot", "glow_button", "glow_panel");

    /** The alpha of the strongest pixel of {@code glow_slot.png} at 24bf637a. */
    private static final int OLD_SLOT_GLOW_PEAK_ALPHA = 166;

    /** The share of its opacity that the slot glow keeps (D540). */
    private static final double SLOT_GLOW_SHARE = 0.65;

    /** The SHA-256 of the button and list glows at 24bf637a: D540 changes only the slot glow. */
    private static final Map<String, String> UNCHANGED_GLOW_SHA256 =
            Map.of(
                    "glow_button",
                    "46d201564f362e48812eaae8a30a0cc80bf277c9e707cd81f4baf1b943c145d1",
                    "glow_panel",
                    "6a2577c5405c3e621831d7626da9880e7af26025b19702aacbbbf768ec1e0474");

    /** A width of {@link #ANY} marks a sprite that the game stretches across its width. */
    private static final int ANY = 0;

    /**
     * The sizes that the approved mock-ups set (m3e mock-up, line numbers in brackets): the item
     * cell of the empty-slot icons, an 8 px glow room around the slot (21 px, D540), the add-donor
     * button (88 x 16) and the picker panel (109 x 100), the 7 px icons of IC and MS, the 11 px
     * chip, the 14 px message with its shadow room, the 15 px list row, the 3 px bar, the 4 px gene
     * square, the tab trapezoid and the font glyphs with their shadow.
     */
    private static final List<SpriteSize> SIZES =
            List.of(
                    new SpriteSize("slot_drive", 16, 16),
                    new SpriteSize("slot_sample", 16, 16),
                    new SpriteSize("slot_leftover", 16, 16),
                    new SpriteSize("slot_well", 18, 18),
                    new SpriteSize("glow_slot", 37, 37),
                    new SpriteSize("glow_button", 112, 40),
                    new SpriteSize("glow_panel", 133, 124),
                    new SpriteSize("chip_alert", 7, 7),
                    new SpriteSize("chip_alert_fault", 7, 7),
                    new SpriteSize("chip_tick", 7, 7),
                    new SpriteSize("chip_dot", 7, 7),
                    new SpriteSize("gene_mark", 7, 7),
                    new SpriteSize("icon_lock", 5, 5),
                    new SpriteSize("run_square", 7, 7),
                    new SpriteSize("run_circle", 7, 7),
                    new SpriteSize("run_diamond", 7, 7),
                    new SpriteSize("chip_frame", ANY, 11),
                    new SpriteSize("badge_isolated", ANY, 11),
                    new SpriteSize("badge_locked", ANY, 11),
                    new SpriteSize("badge_locked_medium", ANY, 11),
                    new SpriteSize("badge_locked_high", ANY, 11),
                    new SpriteSize("message_frame", ANY, 34),
                    new SpriteSize("message_frame_medium", ANY, 34),
                    new SpriteSize("message_frame_high", ANY, 34),
                    new SpriteSize("message_accent", 2, 8),
                    new SpriteSize("message_accent_isolated", 2, 8),
                    new SpriteSize("helix_read_head", 15, 33),
                    new SpriteSize("tab_selected", 79, 10),
                    new SpriteSize("tab_hover", 79, 10),
                    new SpriteSize("marker_line", ANY, 2),
                    new SpriteSize("row_hover", ANY, 15),
                    new SpriteSize("row_selected", ANY, 15),
                    new SpriteSize("row_selected_isolated", ANY, 15),
                    new SpriteSize("row_selected_gene", ANY, 15),
                    new SpriteSize("row_bar_track", ANY, 3),
                    new SpriteSize("row_bar_track_medium", ANY, 3),
                    new SpriteSize("row_bar_track_high", ANY, 3),
                    new SpriteSize("row_bar_track_selected", ANY, 3),
                    new SpriteSize("row_bar_fill", ANY, 3),
                    new SpriteSize("row_bar_fill_done", ANY, 3),
                    new SpriteSize("row_bar_wave", ANY, 5),
                    new SpriteSize("gene_square", 4, 4),
                    new SpriteSize("gene_square_medium", 4, 4),
                    new SpriteSize("gene_square_high", 4, 4),
                    new SpriteSize("gene_square_filled", 4, 4),
                    new SpriteSize("gene_square_isolated", 4, 4),
                    new SpriteSize("animal_tick", 6, 7),
                    new SpriteSize("back_arrow", 3, 6));

    @Test
    void everyListedSpriteHasItsFile() throws IOException {
        assertEquals(57, WHOLE_SPRITES.size() + NINE_SLICES.size());
        List<String> problems = new ArrayList<>();
        for (String name : WHOLE_SPRITES) {
            readImage(SPRITE_FOLDER + name + ".png", problems);
        }
        for (String name : NINE_SLICES) {
            readImage(SPRITE_FOLDER + name + ".png", problems);
        }
        assertEquals(List.of(), problems);
    }

    @Test
    void everyNineSliceHasMetadataThatFitsItsImage() throws IOException {
        List<String> problems = new ArrayList<>();
        for (String name : NINE_SLICES) {
            BufferedImage image = readImage(SPRITE_FOLDER + name + ".png", problems);
            if (image != null) {
                checkNineSlice(name, image, problems);
            }
        }
        assertEquals(List.of(), problems);
    }

    @Test
    void noSpriteHasAnOpaqueMagentaPixel() throws IOException {
        List<String> problems = new ArrayList<>();
        List<String> names = new ArrayList<>(WHOLE_SPRITES);
        names.addAll(NINE_SLICES);
        for (String name : names) {
            BufferedImage image = readImage(SPRITE_FOLDER + name + ".png", problems);
            if (image != null && hasOpaqueMagenta(image)) {
                problems.add(name + ": has a fully opaque magenta pixel");
            }
        }
        assertEquals(List.of(), problems);
    }

    @Test
    void helixLightHasTheSizeOfTheDnaSpiral() throws IOException {
        List<String> problems = new ArrayList<>();
        BufferedImage light = readImage(SPRITE_FOLDER + "helix_light.png", problems);
        BufferedImage spiral = readImage(DNA_SPIRAL, problems);
        assertEquals(List.of(), problems);
        assertEquals(
                spiral.getWidth() + "x" + spiral.getHeight(),
                light.getWidth() + "x" + light.getHeight());
    }

    @Test
    void glowsHavePartialAlpha() throws IOException {
        List<String> problems = new ArrayList<>();
        for (String name : GLOWS) {
            BufferedImage image = readImage(SPRITE_FOLDER + name + ".png", problems);
            if (image == null) {
                continue;
            }
            int partial = 0;
            int opaque = 0;
            for (int y = 0; y < image.getHeight(); y++) {
                for (int x = 0; x < image.getWidth(); x++) {
                    int alpha = image.getRGB(x, y) >>> 24;
                    if (alpha == 255) {
                        opaque++;
                    } else if (alpha > 0) {
                        partial++;
                    }
                }
            }
            if (partial == 0 || opaque > 0) {
                problems.add(name + ": " + partial + " soft and " + opaque + " opaque pixels");
            }
        }
        assertEquals(List.of(), problems);
    }

    @Test
    void theSlotGlowPeakIsSixtyFivePercentOfTheOldPeak() throws IOException {
        List<String> problems = new ArrayList<>();
        BufferedImage image = readImage(SPRITE_FOLDER + "glow_slot.png", problems);
        assertEquals(List.of(), problems);
        int peak = 0;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                peak = Math.max(peak, image.getRGB(x, y) >>> 24);
            }
        }
        assertEquals(SLOT_GLOW_SHARE * OLD_SLOT_GLOW_PEAK_ALPHA, peak, 1.0);
    }

    @Test
    void theButtonAndListGlowsKeepTheirBytes() throws IOException, NoSuchAlgorithmException {
        for (Map.Entry<String, String> glow : UNCHANGED_GLOW_SHA256.entrySet()) {
            String path = SPRITE_FOLDER + glow.getKey() + ".png";
            try (InputStream in = SequencerSpriteFilesTest.class.getResourceAsStream(path)) {
                assertNotNull(in, path);
                byte[] hash = MessageDigest.getInstance("SHA-256").digest(in.readAllBytes());
                assertEquals(glow.getValue(), HexFormat.of().formatHex(hash), glow.getKey());
            }
        }
    }

    @Test
    void spritesHaveTheSizesOfTheMockUps() throws IOException {
        List<String> problems = new ArrayList<>();
        for (SpriteSize size : SIZES) {
            BufferedImage image = readImage(SPRITE_FOLDER + size.name() + ".png", problems);
            if (image == null) {
                continue;
            }
            boolean widthFits = size.width() == ANY || image.getWidth() == size.width();
            if (!widthFits || image.getHeight() != size.height()) {
                problems.add(
                        size.name()
                                + ": "
                                + image.getWidth()
                                + "x"
                                + image.getHeight()
                                + ", the mock-up gives "
                                + (size.width() == ANY ? "any" : size.width())
                                + "x"
                                + size.height());
            }
        }
        assertEquals(List.of(), problems);
    }

    /** The red "!" of a fault is the amber "!" pixel for pixel, in the red of D533. */
    @Test
    void theFaultAlertIsTheAmberAlertInRed() throws IOException {
        List<String> problems = new ArrayList<>();
        BufferedImage amber = readImage(SPRITE_FOLDER + "chip_alert.png", problems);
        BufferedImage red = readImage(SPRITE_FOLDER + "chip_alert_fault.png", problems);
        assertEquals(List.of(), problems);
        assertEquals(amber.getWidth(), red.getWidth());
        assertEquals(amber.getHeight(), red.getHeight());
        for (int y = 0; y < amber.getHeight(); y++) {
            for (int x = 0; x < amber.getWidth(); x++) {
                int expected = amber.getRGB(x, y) >>> 24 == 0 ? 0 : 0xFFDC2828;
                int pixel = red.getRGB(x, y);
                assertEquals(expected, pixel >>> 24 == 0 ? 0 : pixel, "pixel at " + x + ", " + y);
            }
        }
    }

    private static boolean hasOpaqueMagenta(BufferedImage image) {
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                if (image.getRGB(x, y) == OPAQUE_MAGENTA) {
                    return true;
                }
            }
        }
        return false;
    }

    private static BufferedImage readImage(String path, List<String> problems) throws IOException {
        try (InputStream in = SequencerSpriteFilesTest.class.getResourceAsStream(path)) {
            if (in == null) {
                problems.add("no file " + path);
                return null;
            }
            BufferedImage image = ImageIO.read(in);
            if (image == null) {
                problems.add(path + " is not an image");
            }
            return image;
        }
    }

    /**
     * Checks one nine-slice: its {@code gui.scaling} names the image size, leaves a centre slice
     * and either stretches its inner part or repeats a tile of {@link #MIN_TILE} px or more.
     */
    private static void checkNineSlice(String name, BufferedImage image, List<String> problems)
            throws IOException {
        String path = SPRITE_FOLDER + name + ".png.mcmeta";
        try (InputStream in = SequencerSpriteFilesTest.class.getResourceAsStream(path)) {
            if (in == null) {
                problems.add(name + ": no file " + path);
                return;
            }
            JsonObject meta =
                    JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8))
                            .getAsJsonObject();
            JsonObject gui = meta.getAsJsonObject("gui");
            JsonObject scaling = gui == null ? null : gui.getAsJsonObject("scaling");
            if (scaling == null || !"nine_slice".equals(scaling.get("type").getAsString())) {
                problems.add(name + ": " + path + " has no nine_slice gui.scaling");
                return;
            }
            int width = scaling.get("width").getAsInt();
            int height = scaling.get("height").getAsInt();
            if (width != image.getWidth() || height != image.getHeight()) {
                problems.add(
                        name
                                + ": .mcmeta says "
                                + width
                                + "x"
                                + height
                                + ", the image is "
                                + image.getWidth()
                                + "x"
                                + image.getHeight());
            }
            int[] border = border(scaling);
            int centreWidth = width - border[0] - border[2];
            int centreHeight = height - border[1] - border[3];
            if (centreWidth <= 0 || centreHeight <= 0) {
                problems.add(name + ": the border leaves no centre slice");
                return;
            }
            JsonElement stretchInner = scaling.get("stretch_inner");
            boolean stretches = stretchInner != null && stretchInner.getAsBoolean();
            if (!stretches && (centreWidth < MIN_TILE || centreHeight < MIN_TILE)) {
                problems.add(
                        name
                                + ": repeats a "
                                + centreWidth
                                + "x"
                                + centreHeight
                                + " tile, smaller than "
                                + MIN_TILE
                                + " px");
            }
        }
    }

    /** The border as left, top, right, bottom; the file holds one number or four named sides. */
    private static int[] border(JsonObject scaling) {
        if (scaling.get("border").isJsonPrimitive()) {
            int size = scaling.get("border").getAsInt();
            return new int[] {size, size, size, size};
        }
        JsonObject sides = scaling.getAsJsonObject("border");
        return new int[] {
            sides.get("left").getAsInt(),
            sides.get("top").getAsInt(),
            sides.get("right").getAsInt(),
            sides.get("bottom").getAsInt()
        };
    }

    /** One row of the size table. */
    private record SpriteSize(String name, int width, int height) {}
}
