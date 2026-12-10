package net.dumbcode.projectnublar.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.imageio.ImageIO;
import net.dumbcode.projectnublar.client.widget.BorderedButton;
import net.dumbcode.projectnublar.gui.widget.DropdownSprites;
import net.dumbcode.projectnublar.gui.widget.EditBox;
import net.dumbcode.projectnublar.gui.widget.FilteredSelectionWidget;
import net.dumbcode.projectnublar.gui.widget.ScrollingButtonListWidget;
import net.dumbcode.projectnublar.gui.widget.SliderSprites;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

/**
 * The Nublar widget sprites of F1.10 (D289, D310): each sprite id that a widget draws has its PNG
 * in the mod, and each sprite that the game stretches has a nine-slice {@code .png.mcmeta} that
 * fits the image. A missing GUI sprite draws the purple-black "missing" texture without a crash,
 * so only this test catches it.
 */
class WidgetSpriteFilesTest {

    private static final String SPRITE_FOLDER = "/assets/projectnublar/textures/gui/sprites/";

    /** Ids drawn whole at their own size: no {@code .mcmeta}. */
    private static final List<Identifier> WHOLE_SPRITES = List.of(
            DropdownSprites.NUBLAR.up(),
            DropdownSprites.NUBLAR.down());

    /** Ids that the game stretches: each has a nine-slice {@code .mcmeta}. */
    private static final List<Identifier> FRAME_SPRITES = List.of(
            SliderSprites.NUBLAR.track(),
            SliderSprites.NUBLAR.trackHighlighted(),
            SliderSprites.NUBLAR.handle(),
            SliderSprites.NUBLAR.handleHighlighted(),
            BorderedButton.SPRITE,
            BorderedButton.HIGHLIGHTED_SPRITE,
            BorderedButton.DISABLED_SPRITE,
            ScrollingButtonListWidget.SCROLL_TRACK_SPRITE,
            ScrollingButtonListWidget.SCROLL_THUMB_SPRITE,
            ScrollingButtonListWidget.SCROLL_THUMB_HIGHLIGHTED_SPRITE,
            EditBox.FRAME_SPRITE,
            EditBox.FRAME_FOCUSED_SPRITE,
            // No class draws this one yet: F1.4 writes the dialog widget.
            Identifier.fromNamespaceAndPath("projectnublar", "machine/slot_dialog"));

    @Test
    void dropdownRowUnderTheMouseUsesTheHighlightedButtonFrame() {
        assertEquals(BorderedButton.HIGHLIGHTED_SPRITE, FilteredSelectionWidget.HOVERED_ROW_SPRITE);
    }

    @Test
    void everySpriteIdHasItsFile() throws IOException {
        assertEquals(15, WHOLE_SPRITES.size() + FRAME_SPRITES.size());
        List<String> problems = new ArrayList<>();
        for (Identifier id : WHOLE_SPRITES) {
            BufferedImage image = readImage(id, problems);
            if (image != null && (image.getWidth() != 11 || image.getHeight() != 7)) {
                problems.add(id + ": " + image.getWidth() + "x" + image.getHeight() + ", not 11x7");
            }
        }
        for (Identifier id : FRAME_SPRITES) {
            BufferedImage image = readImage(id, problems);
            if (image != null) {
                checkNineSlice(id, image, problems);
            }
        }
        assertEquals(List.of(), problems);
    }

    /** No machine screen has a warning tab (D531), so its sprite is gone from the mod. */
    @Test
    void theWarningTabSpriteIsGone() throws IOException {
        for (String suffix : List.of(".png", ".png.mcmeta")) {
            String path = SPRITE_FOLDER + "machine/warning_tab" + suffix;
            try (InputStream in = WidgetSpriteFilesTest.class.getResourceAsStream(path)) {
                assertNull(in, path + " is still in the mod");
            }
        }
    }

    @Test
    void sliderSetsNameFourDifferentSprites() {
        for (SliderSprites set : List.of(SliderSprites.NUBLAR, SliderSprites.VANILLA)) {
            Set<Identifier> ids = new HashSet<>(List.of(
                    set.track(), set.trackHighlighted(), set.handle(), set.handleHighlighted()));
            assertEquals(4, ids.size(), set + " repeats a sprite");
        }
        assertEquals("projectnublar", SliderSprites.NUBLAR.track().getNamespace());
        assertEquals("minecraft", SliderSprites.VANILLA.track().getNamespace());
    }

    private static BufferedImage readImage(Identifier id, List<String> problems)
            throws IOException {
        String path = SPRITE_FOLDER + id.getPath() + ".png";
        if (!"projectnublar".equals(id.getNamespace())) {
            problems.add(id + ": not a Nublar sprite");
            return null;
        }
        try (InputStream in = WidgetSpriteFilesTest.class.getResourceAsStream(path)) {
            if (in == null) {
                problems.add(id + ": no file " + path);
                return null;
            }
            BufferedImage image = ImageIO.read(in);
            if (image == null) {
                problems.add(id + ": " + path + " is not an image");
            }
            return image;
        }
    }

    private static void checkNineSlice(Identifier id, BufferedImage image, List<String> problems)
            throws IOException {
        String path = SPRITE_FOLDER + id.getPath() + ".png.mcmeta";
        try (InputStream in = WidgetSpriteFilesTest.class.getResourceAsStream(path)) {
            if (in == null) {
                problems.add(id + ": no file " + path);
                return;
            }
            JsonObject meta = JsonParser
                    .parseReader(new InputStreamReader(in, StandardCharsets.UTF_8))
                    .getAsJsonObject();
            JsonObject gui = meta.getAsJsonObject("gui");
            JsonObject scaling = gui == null ? null : gui.getAsJsonObject("scaling");
            if (scaling == null) {
                problems.add(id + ": " + path + " has no gui.scaling");
                return;
            }
            if (!"nine_slice".equals(scaling.get("type").getAsString())) {
                problems.add(id + ": scaling is " + scaling.get("type") + ", not nine_slice");
                return;
            }
            int width = scaling.get("width").getAsInt();
            int height = scaling.get("height").getAsInt();
            if (width != image.getWidth() || height != image.getHeight()) {
                problems.add(id + ": .mcmeta says " + width + "x" + height + ", the image is "
                        + image.getWidth() + "x" + image.getHeight());
            }
            int[] border = border(scaling);
            if (border[0] + border[2] >= width || border[1] + border[3] >= height) {
                problems.add(id + ": the border leaves no centre slice");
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
        return new int[] {sides.get("left").getAsInt(), sides.get("top").getAsInt(),
                sides.get("right").getAsInt(), sides.get("bottom").getAsInt()};
    }
}
