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
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/**
 * The agent-made sprites of the Sequencer's Edit tab (F1.5 Tasks 13 and 20, D310, D811): every file
 * of the task lists is in the mod, every nine-slice has a {@code .png.mcmeta} that fits its image,
 * the sizes are the ones the approved mock-ups set, no sprite keeps a magenta stand-in pixel, the
 * page without its trapezoid equals the Edit page everywhere else, and the censor static holds four
 * frames. A missing GUI sprite draws the purple-black "missing" texture without a crash, so only
 * this test catches it.
 */
class EditSpriteFilesTest {

    private static final String SPRITE_FOLDER =
            "/assets/projectnublar/textures/gui/sprites/sequencer/edit/";

    private static final String EDIT_PAGE = "/assets/projectnublar/textures/gui/edit_page.png";

    private static final String EDIT_PAGE_PLAIN =
            "/assets/projectnublar/textures/gui/edit_page_plain.png";

    /**
     * The box of the Basic and Advanced trapezoid on {@code edit_page.png}: x 14 to 82, y 8 to 17.
     */
    private static final int TRAPEZOID_X = 14;

    private static final int TRAPEZOID_Y = 8;

    private static final int TRAPEZOID_WIDTH = 69;

    private static final int TRAPEZOID_HEIGHT = 10;

    /** The smallest repeated tile of a nine-slice that tiles its inner part (D309). */
    private static final int MIN_TILE = 16;

    private static final int OPAQUE_MAGENTA = 0xFFFF00FF;

    private static final int STATIC_FRAMES = 4;

    /**
     * The open gene bar (the lead's pick C, D354): 18 x 3 px with a notch in the middle of each
     * end, inside 2 px of glow room.
     */
    private static final int OPEN_BAR_WIDTH = 18;

    private static final int OPEN_BAR_HEIGHT = 3;

    private static final int OPEN_BAR_ROOM = 2;

    /** The hue disc holds every full hue, magenta too, so the stand-in check skips it. */
    private static final String COLOUR_WHEEL = "colour_wheel";

    /** Sprites drawn at their own size, in slices, as frames or stretched as one flat colour. */
    private static final List<String> WHOLE_SPRITES =
            List.of(
                    "icon_plus",
                    "row_locked",
                    "share_handle",
                    "share_end_dot",
                    "swatch_band",
                    "icon_close",
                    "effect_track",
                    "effect_track_medium",
                    "effect_track_high",
                    "effect_fill",
                    "risk_track",
                    "risk_track_medium",
                    "risk_track_high",
                    "risk_fill",
                    "gene_bar",
                    "gene_bar_open",
                    "gene_bar_selected",
                    "gene_bar_hover",
                    "group_strip",
                    "edit_pip",
                    "edit_pip_medium",
                    "edit_pip_high",
                    "edit_pip_filled",
                    "centre_mark",
                    "centre_fill",
                    "colour_wheel",
                    "colour_wheel_shade",
                    "colour_wheel_blip",
                    "colour_wheel_blip_highlighted",
                    "brightness_strip",
                    "brightness_marker",
                    "brightness_marker_highlighted",
                    "censor_static",
                    "row_grip",
                    "tick_box_on",
                    "tick_box_off",
                    "variant_dot",
                    "icon_inspect");

    /** Sprites that the game stretches to a size: each has a nine-slice {@code .mcmeta}. */
    private static final List<String> NINE_SLICES =
            List.of(
                    "view_trapezoid",
                    "row_add",
                    "row_add_edge",
                    "share_track",
                    "share_track_medium",
                    "share_track_high",
                    "share_fill",
                    "mix_part",
                    "panel_raised",
                    "panel_raised_medium",
                    "panel_raised_high",
                    "panel_shadow",
                    "effect_highlight",
                    "chip_button",
                    "chip_button_medium",
                    "chip_button_high",
                    "value_box",
                    "value_box_medium",
                    "value_box_high",
                    "value_box_dragging",
                    "centre_track",
                    "centre_track_medium",
                    "centre_track_high",
                    "row_lift_shadow",
                    "inspect_frame",
                    "inspect_frame_medium",
                    "inspect_frame_high",
                    "colour_frame",
                    "colour_frame_medium",
                    "colour_frame_high");

    /** A width of {@link #ANY} marks a sprite that the game stretches across its width. */
    private static final int ANY = 0;

    /**
     * The sizes that the approved looks set: the m3e mock-up (the 4 px share slider with its 2 x 10
     * handle, the 6 x 6 swatch of three bands, the 5 px mix bar, the 16 px add row, the 24 px
     * locked row, the 5 x 5 icons, the 2 px effect bar and 13 px highlight, the 3 px risk meter of
     * 28 px, the 18 x 3 gene bar on its 21 x 6 pitch, the 21 px group strip, the 6 x 5 edit pip,
     * the 11 px chip, the 13 px value box, the 4 px centred track and its 8 px centre mark),
     * picture C5 B (the 82 px wheel and the 3 x 82 strip), the D811 hand-over (the 7 x 7 blip and
     * 10 x 5 marker) and the D811 mock-up (the 3 x 5 grip, the 6 x 6 tick box, the 4 x 4 variant
     * dot, the 10 px lifted row and the 8 x 7 Inspect icon).
     */
    private static final List<SpriteSize> SIZES =
            List.of(
                    new SpriteSize("view_trapezoid", TRAPEZOID_WIDTH, TRAPEZOID_HEIGHT),
                    new SpriteSize("row_add", ANY, 16),
                    new SpriteSize("row_add_edge", ANY, 16),
                    new SpriteSize("icon_plus", 5, 5),
                    new SpriteSize("row_locked", ANY, 24),
                    new SpriteSize("share_track", ANY, 4),
                    new SpriteSize("share_fill", ANY, 4),
                    new SpriteSize("share_handle", 2, 10),
                    new SpriteSize("share_end_dot", 2, 2),
                    new SpriteSize("swatch_band", 6, 2),
                    new SpriteSize("mix_part", ANY, 5),
                    new SpriteSize("icon_close", 5, 5),
                    new SpriteSize("effect_track", ANY, 2),
                    new SpriteSize("effect_fill", ANY, 2),
                    new SpriteSize("effect_highlight", ANY, 13),
                    new SpriteSize("risk_track", ANY, 3),
                    new SpriteSize("risk_fill", 28, 3),
                    new SpriteSize("gene_bar", 18, 3),
                    new SpriteSize("gene_bar_open", 22, 7),
                    new SpriteSize("gene_bar_selected", 20, 5),
                    new SpriteSize("gene_bar_hover", 20, 5),
                    new SpriteSize("group_strip", 1, 21),
                    new SpriteSize("edit_pip", 6, 5),
                    new SpriteSize("edit_pip_filled", 6, 5),
                    new SpriteSize("chip_button", ANY, 11),
                    new SpriteSize("value_box", ANY, 13),
                    new SpriteSize("value_box_dragging", ANY, 13),
                    new SpriteSize("centre_track", ANY, 4),
                    new SpriteSize("centre_mark", 1, 8),
                    new SpriteSize("centre_fill", ANY, 4),
                    new SpriteSize("colour_wheel", 82, 82),
                    new SpriteSize("colour_wheel_shade", 82, 82),
                    new SpriteSize("colour_wheel_blip", 7, 7),
                    new SpriteSize("colour_wheel_blip_highlighted", 7, 7),
                    new SpriteSize("brightness_strip", 3, 82),
                    new SpriteSize("brightness_marker", 10, 5),
                    new SpriteSize("brightness_marker_highlighted", 10, 5),
                    new SpriteSize("row_grip", 3, 5),
                    new SpriteSize("tick_box_on", 6, 6),
                    new SpriteSize("tick_box_off", 6, 6),
                    new SpriteSize("row_lift_shadow", ANY, 10),
                    new SpriteSize("variant_dot", 4, 4),
                    new SpriteSize("icon_inspect", 8, 7));

    @Test
    void everyListedSpriteHasItsFile() throws IOException {
        assertEquals(68, WHOLE_SPRITES.size() + NINE_SLICES.size());
        List<String> problems = new ArrayList<>();
        for (String name : allSprites()) {
            readImage(SPRITE_FOLDER + name + ".png", problems);
        }
        readImage(EDIT_PAGE_PLAIN, problems);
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
        for (String name : allSprites()) {
            BufferedImage image = readImage(SPRITE_FOLDER + name + ".png", problems);
            if (image != null && !COLOUR_WHEEL.equals(name) && hasOpaqueMagenta(image)) {
                problems.add(name + ": has a fully opaque magenta pixel");
            }
        }
        assertEquals(List.of(), problems);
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

    @Test
    void plainEditPageEqualsTheEditPageOutsideTheTrapezoid() throws IOException {
        List<String> problems = new ArrayList<>();
        BufferedImage page = readImage(EDIT_PAGE, problems);
        BufferedImage plain = readImage(EDIT_PAGE_PLAIN, problems);
        assertEquals(List.of(), problems);
        assertEquals(
                page.getWidth() + "x" + page.getHeight(),
                plain.getWidth() + "x" + plain.getHeight());
        int differing = 0;
        for (int y = 0; y < page.getHeight(); y++) {
            for (int x = 0; x < page.getWidth(); x++) {
                if (!insideTrapezoidBox(x, y) && page.getRGB(x, y) != plain.getRGB(x, y)) {
                    differing++;
                }
            }
        }
        assertEquals(0, differing, "pixels outside the trapezoid's box that differ");
    }

    @Test
    void viewTrapezoidIsTheCropOfTheEditPage() throws IOException {
        List<String> problems = new ArrayList<>();
        BufferedImage page = readImage(EDIT_PAGE, problems);
        BufferedImage trapezoid = readImage(SPRITE_FOLDER + "view_trapezoid.png", problems);
        assertEquals(List.of(), problems);
        int differing = 0;
        for (int y = 0; y < TRAPEZOID_HEIGHT; y++) {
            for (int x = 0; x < TRAPEZOID_WIDTH; x++) {
                int pagePixel = page.getRGB(TRAPEZOID_X + x, TRAPEZOID_Y + y);
                if (pagePixel != trapezoid.getRGB(x, y)) {
                    differing++;
                }
            }
        }
        assertEquals(0, differing, "pixels of view_trapezoid that differ from edit_page.png");
    }

    @Test
    void censorStaticHasFourDifferentFramesOfOneSize() throws IOException {
        List<String> problems = new ArrayList<>();
        BufferedImage strip = readImage(SPRITE_FOLDER + "censor_static.png", problems);
        assertEquals(List.of(), problems);
        assertEquals(0, strip.getWidth() % STATIC_FRAMES, "strip width " + strip.getWidth());
        int frameWidth = strip.getWidth() / STATIC_FRAMES;
        assertEquals(strip.getHeight(), frameWidth, "frame width against the strip height");
        for (int a = 0; a < STATIC_FRAMES; a++) {
            for (int b = a + 1; b < STATIC_FRAMES; b++) {
                if (sameFrame(strip, frameWidth, a, b)) {
                    problems.add("frames " + a + " and " + b + " are equal");
                }
            }
        }
        assertEquals(List.of(), problems);
    }

    @Test
    void colourWheelShadeCoversTheWheelDiscWithHardEdges() throws IOException {
        List<String> problems = new ArrayList<>();
        BufferedImage wheel = readImage(SPRITE_FOLDER + "colour_wheel.png", problems);
        BufferedImage shade = readImage(SPRITE_FOLDER + "colour_wheel_shade.png", problems);
        assertEquals(List.of(), problems);
        for (int y = 0; y < wheel.getHeight(); y++) {
            for (int x = 0; x < wheel.getWidth(); x++) {
                int wheelAlpha = wheel.getRGB(x, y) >>> 24;
                int shadeAlpha = shade.getRGB(x, y) >>> 24;
                if (wheelAlpha != shadeAlpha || (wheelAlpha != 0 && wheelAlpha != 255)) {
                    problems.add("(" + x + ", " + y + "): " + wheelAlpha + " / " + shadeAlpha);
                }
            }
        }
        assertEquals(List.of(), problems);
        int centre = wheel.getWidth() / 2;
        assertEquals(0xFFFFFFFF, wheel.getRGB(centre, centre) | 0x0F0F0F, "centre near white");
    }

    @Test
    void openGeneBarIsTheFullBarWithANotchInEachEnd() throws IOException {
        List<String> problems = new ArrayList<>();
        BufferedImage bar = readImage(SPRITE_FOLDER + "gene_bar_open.png", problems);
        assertEquals(List.of(), problems);
        for (int y = 0; y < OPEN_BAR_HEIGHT; y++) {
            for (int x = 0; x < OPEN_BAR_WIDTH; x++) {
                boolean notch = y == 1 && (x == 0 || x == OPEN_BAR_WIDTH - 1);
                int alpha = bar.getRGB(OPEN_BAR_ROOM + x, OPEN_BAR_ROOM + y) >>> 24;
                if (alpha != (notch ? 0 : 255)) {
                    problems.add("(" + x + ", " + y + ") alpha " + alpha);
                }
            }
        }
        assertEquals(List.of(), problems);
    }

    private static List<String> allSprites() {
        List<String> names = new ArrayList<>(WHOLE_SPRITES);
        names.addAll(NINE_SLICES);
        return List.copyOf(names);
    }

    private static boolean insideTrapezoidBox(int x, int y) {
        return x >= TRAPEZOID_X
                && x < TRAPEZOID_X + TRAPEZOID_WIDTH
                && y >= TRAPEZOID_Y
                && y < TRAPEZOID_Y + TRAPEZOID_HEIGHT;
    }

    private static boolean sameFrame(BufferedImage strip, int frameWidth, int a, int b) {
        for (int y = 0; y < strip.getHeight(); y++) {
            for (int x = 0; x < frameWidth; x++) {
                if (strip.getRGB(a * frameWidth + x, y) != strip.getRGB(b * frameWidth + x, y)) {
                    return false;
                }
            }
        }
        return true;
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
        try (InputStream in = EditSpriteFilesTest.class.getResourceAsStream(path)) {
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
        JsonObject scaling = readScaling(name, problems);
        if (scaling == null) {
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
            problems.add(name + ": repeats a " + centreWidth + "x" + centreHeight + " tile");
        }
    }

    /** The {@code gui.scaling} object of a nine-slice, or {@code null} after noting a problem. */
    private static JsonObject readScaling(String name, List<String> problems) throws IOException {
        String path = SPRITE_FOLDER + name + ".png.mcmeta";
        try (InputStream in = EditSpriteFilesTest.class.getResourceAsStream(path)) {
            if (in == null) {
                problems.add(name + ": no file " + path);
                return null;
            }
            JsonObject meta =
                    JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8))
                            .getAsJsonObject();
            JsonObject gui = meta.getAsJsonObject("gui");
            JsonObject scaling = gui == null ? null : gui.getAsJsonObject("scaling");
            if (scaling == null || !"nine_slice".equals(scaling.get("type").getAsString())) {
                problems.add(name + ": " + path + " has no nine_slice gui.scaling");
                return null;
            }
            assertNotNull(scaling.get("border"), name + ": no border");
            return scaling;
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
