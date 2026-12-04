package net.dumbcode.projectnublar.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/**
 * The agent-made sprites of the Sequencer frame and the Sequence tab (F1.4 Task 14, D310): every
 * file of the task list is in the mod, every nine-slice has a {@code .png.mcmeta} that fits its
 * image, and no sprite keeps a magenta stand-in pixel. A missing GUI sprite draws the purple-black
 * "missing" texture without a crash, so only this test catches it.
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
                    "glow_slot",
                    "chip_alert",
                    "chip_tick",
                    "chip_ring",
                    "chip_dot",
                    "message_accent",
                    "helix_light",
                    "helix_read_head",
                    "helix_rung_flash",
                    "run_square",
                    "run_circle",
                    "run_diamond",
                    "tab_selected",
                    "marker_line",
                    "row_hover",
                    "row_bar_fill",
                    "row_bar_fill_done",
                    "row_bar_wave",
                    "gene_square",
                    "gene_square_filled",
                    "gene_mark",
                    "animal_tick",
                    "back_arrow");

    /** Sprites that the game stretches to a size: each has a nine-slice {@code .mcmeta}. */
    private static final List<String> NINE_SLICES =
            List.of(
                    "glow_button",
                    "glow_panel",
                    "chip_frame",
                    "message_frame",
                    "popup_outline",
                    "row_selected",
                    "row_bar_track",
                    "card_bracket");

    @Test
    void everyListedSpriteHasItsFile() throws IOException {
        assertEquals(34, WHOLE_SPRITES.size() + NINE_SLICES.size());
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
}
