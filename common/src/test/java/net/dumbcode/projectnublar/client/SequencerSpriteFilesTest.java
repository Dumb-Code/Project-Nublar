package net.dumbcode.projectnublar.client;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
 * The agent-made sprites of the Sequencer frame, the Sequence tab (F1.4 Task 14, D310) and the
 * Synthesis tab (F1.6): every file of the task lists is in the mod, every nine-slice has a {@code
 * .png.mcmeta} that fits its image, the glows are soft, the sizes are the ones the approved
 * mock-ups set, and no sprite keeps a magenta stand-in pixel. A missing GUI sprite draws the
 * purple-black "missing" texture without a crash, so only this test catches it.
 */
class SequencerSpriteFilesTest {

    private static final String SPRITE_FOLDER =
            "/assets/projectnublar/textures/gui/sprites/sequencer/";

    private static final String GUI_FOLDER = "/assets/projectnublar/textures/gui/";

    private static final String DNA_SPIRAL = GUI_FOLDER + "dna_spiral.png";

    private static final String SYNTHESIS_PAGE = GUI_FOLDER + "synth_page.png";

    private static final String RING_ART = GUI_FOLDER + "center_pieces.png";

    private static final String WHITE_RINGS = GUI_FOLDER + "center_rings_white.png";

    private static final String EMBRYO_FOLDER = GUI_FOLDER + "synthesis/";

    /** The embryo is a square of 128 px in the page art: its outline, and its cyan fill. */
    private static final int EMBRYO_SIZE = 128;

    /** The side of one cell of the ring art: three cells across, two down. */
    private static final int RING_CELL = 175;

    private static final int OPAQUE_WHITE = 0xFFFFFFFF;

    /** The unlit part of a bar in the approved picture of D915. */
    private static final int TRACK_DARK = 0xFF152A3E;

    /** The mark near the end of a bar. */
    private static final int TRACK_MARK = 0xFF5FD3F3;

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
                    "back_arrow",
                    "synthesis/fill_water",
                    "synthesis/fill_sugar",
                    "synthesis/fill_bone",
                    "synthesis/fill_plant",
                    "synthesis/tick",
                    "synthesis/begin_dim",
                    "synthesis/begin_ready",
                    "synthesis/begin_running",
                    "synthesis/begin_hover",
                    "synthesis/glow_begin",
                    "synthesis/upgrades_box",
                    "synthesis/glow_well",
                    "synthesis/glow_well_done",
                    "synthesis/slot_water",
                    "synthesis/slot_sugar",
                    "synthesis/slot_bone",
                    "synthesis/slot_plant",
                    "synthesis/slot_embryo",
                    "synthesis/slot_result",
                    "synthesis/slot_chip",
                    "synthesis/slot_tank",
                    "synthesis/start_ring",
                    "synthesis/start_glow");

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
                    "list_panel_high",
                    "synthesis/tank_track");

    /** The glows of the next input (L3): one peak frame each, which the screen pulses. */
    private static final List<String> GLOWS = List.of("glow_slot", "glow_button", "glow_panel");

    /** The glows of the Synthesis tab: the next input, the finished syringe and Begin. */
    private static final List<String> SYNTHESIS_GLOWS =
            List.of("synthesis/glow_well", "synthesis/glow_well_done", "synthesis/glow_begin");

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
     * square, the tab trapezoid and the font glyphs with their shadow. On the Synthesis tab: the
     * track of the page art and the fill inside it, the 70 x 12 Begin trapezoid, the "Upgrades" box
     * of D915, an 8 px glow room around the 18 px well and around Begin, and the light and the ring
     * of the start animation (D930).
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
                    new SpriteSize("back_arrow", 3, 6),
                    new SpriteSize("synthesis/tank_track", 98, 10),
                    new SpriteSize("synthesis/fill_water", 96, 8),
                    new SpriteSize("synthesis/fill_sugar", 96, 8),
                    new SpriteSize("synthesis/fill_bone", 96, 8),
                    new SpriteSize("synthesis/fill_plant", 96, 8),
                    new SpriteSize("synthesis/tick", 1, 12),
                    new SpriteSize("synthesis/begin_dim", 70, 12),
                    new SpriteSize("synthesis/begin_ready", 70, 12),
                    new SpriteSize("synthesis/begin_running", 70, 12),
                    new SpriteSize("synthesis/begin_hover", 70, 12),
                    new SpriteSize("synthesis/glow_begin", 86, 28),
                    new SpriteSize("synthesis/upgrades_box", 98, 24),
                    new SpriteSize("synthesis/glow_well", 34, 34),
                    new SpriteSize("synthesis/glow_well_done", 34, 34),
                    new SpriteSize("synthesis/slot_water", 16, 16),
                    new SpriteSize("synthesis/slot_sugar", 16, 16),
                    new SpriteSize("synthesis/slot_bone", 16, 16),
                    new SpriteSize("synthesis/slot_plant", 16, 16),
                    new SpriteSize("synthesis/slot_embryo", 16, 16),
                    new SpriteSize("synthesis/slot_result", 16, 16),
                    new SpriteSize("synthesis/slot_chip", 16, 16),
                    new SpriteSize("synthesis/slot_tank", 16, 16),
                    new SpriteSize("synthesis/start_ring", 256, 256),
                    new SpriteSize("synthesis/start_glow", 128, 128));

    @Test
    void everyListedSpriteHasItsFile() throws IOException {
        assertEquals(81, WHOLE_SPRITES.size() + NINE_SLICES.size());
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
        assertEquals(List.of(), glowProblems(GLOWS));
    }

    @Test
    void theWellGlowsHavePartialAlpha() throws IOException {
        assertEquals(List.of(), glowProblems(SYNTHESIS_GLOWS));
    }

    /** Names each glow that has an opaque pixel or no soft one. */
    private static List<String> glowProblems(List<String> names) throws IOException {
        List<String> problems = new ArrayList<>();
        for (String name : names) {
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
        return problems;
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

    /**
     * The track has the outline of the page art. Inside, it is dark with corners cut by 2 px, and
     * its mark is 4 px before the end, as in the approved picture.
     */
    @Test
    void theTrackIsTheTrackOfThePageArt() throws IOException {
        BufferedImage page = image(SYNTHESIS_PAGE);
        BufferedImage track = image(SPRITE_FOLDER + "synthesis/tank_track.png");
        for (int y = 0; y < 10; y++) {
            for (int x = 0; x < 98; x++) {
                int pixel = track.getRGB(x, y);
                int right = 96 - x;
                int bottom = 8 - y;
                if (x == 0 || y == 0 || x == 97 || y == 9) {
                    assertEquals(page.getRGB(8 + x, 67 + y), pixel, "outline at " + x + ", " + y);
                } else if (Math.min(x - 1, right) + Math.min(y - 1, bottom) < 2) {
                    assertEquals(0, pixel >>> 24, "corner at " + x + ", " + y);
                } else {
                    boolean mark = (x == 93 || x == 94) && (y == 4 || y == 5);
                    assertEquals(mark ? TRACK_MARK : TRACK_DARK, pixel, x + ", " + y);
                }
            }
        }
    }

    /** The wider right border keeps the end dot whole in the shorter track of the narrow frame. */
    @Test
    void theTrackKeepsItsEndDotInTheNarrowFrame() throws IOException {
        String path = SPRITE_FOLDER + "synthesis/tank_track.png.mcmeta";
        try (InputStream in = SequencerSpriteFilesTest.class.getResourceAsStream(path)) {
            assertNotNull(in, path);
            JsonObject scaling =
                    JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8))
                            .getAsJsonObject()
                            .getAsJsonObject("gui")
                            .getAsJsonObject("scaling");
            assertArrayEquals(new int[] {3, 3, 5, 3}, border(scaling));
        }
    }

    /** The screen stretches a fill to the lit width, so each end has its own end colour. */
    @Test
    void eachFillGoesFromItsFirstColourToItsLast() throws IOException {
        Map<String, int[]> ends =
                Map.of(
                        "fill_water", new int[] {0xFF9FE3FF, 0xFF2558C8},
                        "fill_sugar", new int[] {0xFFFFFFFF, 0xFFB9AECB},
                        "fill_bone", new int[] {0xFFF6F2E4, 0xFFA0927A},
                        "fill_plant", new int[] {0xFFC2F27A, 0xFF2E7A2A});
        for (Map.Entry<String, int[]> fill : ends.entrySet()) {
            BufferedImage image = image(SPRITE_FOLDER + "synthesis/" + fill.getKey() + ".png");
            for (int y = 0; y < 8; y++) {
                assertEquals(fill.getValue()[0], image.getRGB(0, y), fill.getKey());
                assertEquals(fill.getValue()[1], image.getRGB(95, y), fill.getKey());
                for (int x = 0; x < image.getWidth(); x++) {
                    assertEquals(255, image.getRGB(x, y) >>> 24, fill.getKey() + " is clear");
                }
            }
        }
    }

    /** The tab tints the white rings: each ring pixel is white, and the logo cell is clear. */
    @Test
    void theWhiteRingsHaveTheAlphaOfTheRingArt() throws IOException {
        BufferedImage art = image(RING_ART);
        BufferedImage white = image(WHITE_RINGS);
        assertEquals(525, white.getWidth());
        assertEquals(350, white.getHeight());
        int ringPixels = 0;
        for (int y = 0; y < white.getHeight(); y++) {
            for (int x = 0; x < white.getWidth(); x++) {
                boolean logo = x >= 2 * RING_CELL && y >= RING_CELL;
                int artAlpha = logo ? 0 : art.getRGB(x, y) >>> 24;
                int pixel = white.getRGB(x, y);
                assertEquals(artAlpha, pixel >>> 24, "alpha at " + x + ", " + y);
                if (artAlpha > 0) {
                    ringPixels++;
                    assertEquals(OPAQUE_WHITE, pixel, "colour at " + x + ", " + y);
                }
            }
        }
        assertTrue(ringPixels > 0, "the ring art has no ring pixel");
    }

    /** Begin is the trapezoid of the frame tabs: 70 px at its top row and 48 px at its bottom. */
    @Test
    void theBeginShapesLoseOnePixelAtEachEndPerRow() throws IOException {
        for (String state : List.of("begin_dim", "begin_ready", "begin_running", "begin_hover")) {
            BufferedImage button = image(SPRITE_FOLDER + "synthesis/" + state + ".png");
            for (int y = 0; y < 12; y++) {
                for (int x = 0; x < 70; x++) {
                    boolean inside = x >= y && x < 70 - y;
                    boolean drawn = button.getRGB(x, y) >>> 24 > 0;
                    assertEquals(inside, drawn, state + " at " + x + ", " + y);
                }
            }
        }
    }

    /**
     * The embryo floats between screen pixels with a smooth filter. It keeps its hard pixels only
     * when each art pixel is a whole block, and no edge of the texture cuts it only when one art
     * pixel on each side is clear.
     */
    @Test
    void eachEnlargedEmbryoIsTheArtInHardBlocksWithAClearMargin() throws IOException {
        BufferedImage page = image(SYNTHESIS_PAGE);
        BufferedImage outline = page.getSubimage(111, 36, EMBRYO_SIZE, EMBRYO_SIZE);
        BufferedImage fill = page.getSubimage(351, 0, EMBRYO_SIZE, EMBRYO_SIZE);
        for (int factor = 2; factor <= 4; factor++) {
            checkEnlarged(outline, "embryo_outline_" + factor + "x", factor);
            checkEnlarged(fill, "embryo_fill_" + factor + "x", factor);
        }
    }

    private static void checkEnlarged(BufferedImage art, String name, int factor)
            throws IOException {
        BufferedImage copy = image(EMBRYO_FOLDER + name + ".png");
        assertEquals((EMBRYO_SIZE + 2) * factor, copy.getWidth(), name);
        assertEquals((EMBRYO_SIZE + 2) * factor, copy.getHeight(), name);
        for (int y = 0; y < copy.getHeight(); y++) {
            for (int x = 0; x < copy.getWidth(); x++) {
                int artX = x / factor - 1;
                int artY = y / factor - 1;
                boolean margin = artX < 0 || artY < 0 || artX >= EMBRYO_SIZE || artY >= EMBRYO_SIZE;
                int pixel = copy.getRGB(x, y);
                int expected = margin ? 0 : art.getRGB(artX, artY);
                assertEquals(expected >>> 24, pixel >>> 24, name + " alpha at " + x + ", " + y);
                if (expected >>> 24 > 0) {
                    assertEquals(expected, pixel, name + " at " + x + ", " + y);
                }
            }
        }
    }

    /**
     * The smooth filter mixes the hidden colour of a clear pixel into a moving edge. Black or white
     * there would show as a dark or light line around the floating embryo.
     */
    @Test
    void noClearPixelBesideTheEmbryoHasAnotherColourThanItsNeighbour() throws IOException {
        for (String part : List.of("embryo_outline_", "embryo_fill_")) {
            for (int factor = 2; factor <= 4; factor++) {
                String name = part + factor + "x";
                BufferedImage copy = image(EMBRYO_FOLDER + name + ".png");
                int edgePixels = 0;
                for (int y = 0; y < copy.getHeight(); y++) {
                    for (int x = 0; x < copy.getWidth(); x++) {
                        if (copy.getRGB(x, y) >>> 24 > 0) {
                            continue;
                        }
                        List<Integer> neighbours = artColoursBeside(copy, x, y);
                        if (!neighbours.isEmpty()) {
                            edgePixels++;
                            int hidden = copy.getRGB(x, y) & 0xFFFFFF;
                            assertTrue(neighbours.contains(hidden), name + " at " + x + ", " + y);
                        }
                    }
                }
                assertTrue(edgePixels > 0, name + " has no edge");
            }
        }
    }

    /**
     * Returns the colours, without alpha, of the art pixels that share an edge with a pixel, or of
     * those at its corners when no art pixel shares an edge with it.
     */
    private static List<Integer> artColoursBeside(BufferedImage image, int x, int y) {
        List<Integer> sides = new ArrayList<>();
        List<Integer> corners = new ArrayList<>();
        for (int dy = -1; dy <= 1; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                int besideX = x + dx;
                int besideY = y + dy;
                if (besideX < 0
                        || besideY < 0
                        || besideX >= image.getWidth()
                        || besideY >= image.getHeight()
                        || image.getRGB(besideX, besideY) >>> 24 == 0) {
                    continue;
                }
                (dx == 0 || dy == 0 ? sides : corners)
                        .add(image.getRGB(besideX, besideY) & 0xFFFFFF);
            }
        }
        return sides.isEmpty() ? corners : sides;
    }

    /** The tab tints these lights, so each pixel is white, also where it is clear. */
    @Test
    void theSoftLightsAreWhiteAlsoWhereTheyAreClear() throws IOException {
        for (String path :
                List.of(
                        EMBRYO_FOLDER + "embryo_glow.png",
                        SPRITE_FOLDER + "synthesis/start_ring.png",
                        SPRITE_FOLDER + "synthesis/start_glow.png")) {
            BufferedImage light = image(path);
            for (int y = 0; y < light.getHeight(); y++) {
                for (int x = 0; x < light.getWidth(); x++) {
                    int colour = light.getRGB(x, y) & 0xFFFFFF;
                    assertEquals(0xFFFFFF, colour, path + " at " + x + ", " + y);
                }
            }
        }
    }

    @Test
    void everyEmbryoTextureAsksForBlurAndClamp() throws IOException {
        List<String> names =
                List.of(
                        "embryo_outline_2x",
                        "embryo_outline_3x",
                        "embryo_outline_4x",
                        "embryo_fill_2x",
                        "embryo_fill_3x",
                        "embryo_fill_4x",
                        "embryo_glow");
        for (String name : names) {
            image(EMBRYO_FOLDER + name + ".png");
            String path = EMBRYO_FOLDER + name + ".png.mcmeta";
            try (InputStream in = SequencerSpriteFilesTest.class.getResourceAsStream(path)) {
                assertNotNull(in, path);
                JsonObject texture =
                        JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8))
                                .getAsJsonObject()
                                .getAsJsonObject("texture");
                assertNotNull(texture, path + " has no texture section");
                assertTrue(texture.get("blur").getAsBoolean(), path + ": blur");
                assertTrue(texture.get("clamp").getAsBoolean(), path + ": clamp");
            }
        }
        BufferedImage glow = image(EMBRYO_FOLDER + "embryo_glow.png");
        assertEquals(144, glow.getWidth());
        assertEquals(144, glow.getHeight());
    }

    /** Every other user of the page art keeps its hard pixels. */
    @Test
    void thePageArtAsksForNoBlur() throws IOException {
        image(SYNTHESIS_PAGE);
        assertNull(
                SequencerSpriteFilesTest.class.getResource(SYNTHESIS_PAGE + ".mcmeta"),
                "synth_page.png has a .mcmeta");
    }

    /** Reads an image that must be in the mod. */
    private static BufferedImage image(String path) throws IOException {
        List<String> problems = new ArrayList<>();
        BufferedImage image = readImage(path, problems);
        assertEquals(List.of(), problems);
        return image;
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
