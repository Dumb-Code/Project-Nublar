package net.dumbcode.projectnublar.client.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.imageio.ImageIO;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

/**
 * The status sprites of F1.10 (G1, G4, G6, G7; D310): each sprite id in {@link MachineSprites}
 * has its PNG, each sprite that the game stretches has the right {@code gui.scaling}, and the
 * size constants that the screen, the hover box and the status display use equal the files. A
 * missing GUI sprite draws the purple-black "missing" texture without a crash, so only this test
 * catches it.
 */
class MachineSpriteFilesTest {

    private static final String SPRITE_FOLDER = "/assets/projectnublar/textures/gui/sprites/";
    /** The path start of a texture file id, which a sprite id does not have. */
    private static final String TEXTURE_PREFIX = "textures/";

    /** Sprites that the game nine-slices to any size. */
    private static final List<Identifier> NINE_SLICE_SPRITES = List.of(
            MachineSprites.STATUS_BAR,
            MachineSprites.STATUS_PANEL,
            MachineSprites.PANEL_BAR_TRACK,
            MachineSprites.HOVER_BOX);

    /** Sprites that the game repeats to fill an area. */
    private static final List<Identifier> TILE_SPRITES = List.of(
            MachineSprites.STATUS_BAR_FILL,
            MachineSprites.PANEL_BAR_FILL);

    /** Sprites drawn whole at their own size. */
    private static final List<Identifier> WHOLE_SPRITES = List.of(
            MachineSprites.STATUS_BAR_TICK,
            MachineSprites.POWER_ON,
            MachineSprites.POWER_OFF);

    @Test
    void everySpriteIdIsInOneList() throws IllegalAccessException {
        List<Identifier> listed = new ArrayList<>(NINE_SLICE_SPRITES);
        listed.addAll(TILE_SPRITES);
        listed.addAll(WHOLE_SPRITES);
        Set<Identifier> declared = new HashSet<>();
        for (Field field : MachineSprites.class.getFields()) {
            if (field.getType() == Identifier.class && Modifier.isStatic(field.getModifiers())) {
                Identifier id = (Identifier) field.get(null);
                // The world textures (the *_TEXTURE ids) are files, not sprite ids.
                if (!id.getPath().startsWith(TEXTURE_PREFIX)) {
                    declared.add(id);
                }
            }
        }

        assertEquals(declared.size(), listed.size(), "a sprite id is listed twice: " + listed);
        assertEquals(declared, new HashSet<>(listed));
    }

    @Test
    void everySpriteIdHasItsFile() throws IOException {
        List<String> problems = new ArrayList<>();
        for (Identifier id : NINE_SLICE_SPRITES) {
            checkScaling(id, "nine_slice", problems);
        }
        for (Identifier id : TILE_SPRITES) {
            checkScaling(id, "tile", problems);
        }
        for (Identifier id : WHOLE_SPRITES) {
            readImage(id, problems);
            if (MachineSpriteFilesTest.class.getResource(metaPath(id)) != null) {
                problems.add(id + ": drawn whole, but has a .mcmeta");
            }
        }
        assertEquals(List.of(), problems);
    }

    @Test
    void theWorldTexturesAreTheSpriteFiles() {
        assertEquals(textureOf(MachineSprites.STATUS_PANEL), MachineSprites.STATUS_PANEL_TEXTURE);
        assertEquals(textureOf(MachineSprites.PANEL_BAR_TRACK),
                MachineSprites.PANEL_BAR_TRACK_TEXTURE);
        assertEquals(textureOf(MachineSprites.PANEL_BAR_FILL),
                MachineSprites.PANEL_BAR_FILL_TEXTURE);
        assertEquals(textureOf(MachineSprites.POWER_ON), MachineSprites.POWER_ON_TEXTURE);
        assertEquals(textureOf(MachineSprites.POWER_OFF), MachineSprites.POWER_OFF_TEXTURE);
    }

    @Test
    void theBordersMatchTheConstants() throws IOException {
        int[] statusBar = border(readScaling(MachineSprites.STATUS_BAR));
        assertEquals(0, statusBar[0], "status_bar left border");
        assertEquals(MachineSprites.STATUS_BAR_TRACK_INSET, statusBar[1], "status_bar top border");
        assertEquals(0, statusBar[2], "status_bar right border");
        assertEquals(MachineSprites.STATUS_BAR_TRACK_INSET, statusBar[3],
                "status_bar bottom border");

        JsonObject panel = readScaling(MachineSprites.STATUS_PANEL);
        for (int side : border(panel)) {
            assertEquals(MachineSprites.PANEL_BORDER, side, "status_panel border");
        }
        assertEquals(MachineSprites.PANEL_SOURCE_SIZE, panel.get("width").getAsInt());
        assertEquals(MachineSprites.PANEL_SOURCE_SIZE, panel.get("height").getAsInt());

        JsonObject track = readScaling(MachineSprites.PANEL_BAR_TRACK);
        for (int side : border(track)) {
            assertEquals(MachineSprites.PANEL_BAR_TRACK_BORDER, side, "panel_bar_track border");
        }
        assertEquals(MachineSprites.PANEL_BAR_TRACK_SOURCE_WIDTH, track.get("width").getAsInt());
        assertEquals(MachineSprites.PANEL_BAR_HEIGHT, track.get("height").getAsInt());
        assertEquals(MachineSprites.PANEL_BAR_HEIGHT,
                readScaling(MachineSprites.PANEL_BAR_FILL).get("height").getAsInt());

        for (int side : border(readScaling(MachineSprites.HOVER_BOX))) {
            assertEquals(MachineSprites.HOVER_BORDER, side, "hover_box border");
        }
    }

    @Test
    void theStatusBarIsEightPixelsWide() throws IOException {
        BufferedImage bar = readImage(MachineSprites.STATUS_BAR, new ArrayList<>());
        assertNotNull(bar);
        assertEquals(8, MachineSprites.STATUS_BAR_WIDTH);
        assertEquals(MachineSprites.STATUS_BAR_WIDTH, bar.getWidth());
    }

    @Test
    void poweredAndUnpoweredDifferInShape() throws IOException {
        List<String> problems = new ArrayList<>();
        BufferedImage powered = readImage(MachineSprites.POWER_ON, problems);
        BufferedImage unpowered = readImage(MachineSprites.POWER_OFF, problems);
        assertEquals(List.of(), problems);
        for (BufferedImage icon : List.of(powered, unpowered)) {
            assertEquals(MachineSprites.POWER_ICON_SIZE, icon.getWidth());
            assertEquals(MachineSprites.POWER_ICON_SIZE, icon.getHeight());
        }
        assertNotEquals(opaquePixels(powered), opaquePixels(unpowered));
    }

    private static Identifier textureOf(Identifier sprite) {
        return sprite.withPath("textures/gui/sprites/" + sprite.getPath() + ".png");
    }

    private static Set<Integer> opaquePixels(BufferedImage image) {
        Set<Integer> pixels = new HashSet<>();
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                if ((image.getRGB(x, y) >>> 24) != 0) {
                    pixels.add(y * image.getWidth() + x);
                }
            }
        }
        return pixels;
    }

    private static String metaPath(Identifier id) {
        return SPRITE_FOLDER + id.getPath() + ".png.mcmeta";
    }

    private static BufferedImage readImage(Identifier id, List<String> problems)
            throws IOException {
        String path = SPRITE_FOLDER + id.getPath() + ".png";
        if (!"projectnublar".equals(id.getNamespace())) {
            problems.add(id + ": not a Nublar sprite");
            return null;
        }
        try (InputStream in = MachineSpriteFilesTest.class.getResourceAsStream(path)) {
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

    private static void checkScaling(Identifier id, String type, List<String> problems)
            throws IOException {
        BufferedImage image = readImage(id, problems);
        if (image == null) {
            return;
        }
        JsonObject scaling = readScaling(id);
        if (scaling == null) {
            problems.add(id + ": no gui.scaling in " + metaPath(id));
            return;
        }
        if (!type.equals(scaling.get("type").getAsString())) {
            problems.add(id + ": scaling is " + scaling.get("type") + ", not " + type);
            return;
        }
        int width = scaling.get("width").getAsInt();
        int height = scaling.get("height").getAsInt();
        if (width != image.getWidth() || height != image.getHeight()) {
            problems.add(id + ": .mcmeta says " + width + "x" + height + ", the image is "
                    + image.getWidth() + "x" + image.getHeight());
        }
        if ("nine_slice".equals(type)) {
            int[] border = border(scaling);
            if (border[0] + border[2] >= width || border[1] + border[3] >= height) {
                problems.add(id + ": the border leaves no centre slice");
            }
        }
    }

    /** The {@code gui.scaling} object of the sprite's {@code .mcmeta}, or null if it has none. */
    private static JsonObject readScaling(Identifier id) throws IOException {
        try (InputStream in = MachineSpriteFilesTest.class.getResourceAsStream(metaPath(id))) {
            if (in == null) {
                return null;
            }
            JsonObject gui = JsonParser
                    .parseReader(new InputStreamReader(in, StandardCharsets.UTF_8))
                    .getAsJsonObject()
                    .getAsJsonObject("gui");
            return gui == null ? null : gui.getAsJsonObject("scaling");
        }
    }

    /** The border as left, top, right, bottom; the file holds one number or four named sides. */
    private static int[] border(JsonObject scaling) {
        assertNotNull(scaling, "no gui.scaling");
        if (scaling.get("border").isJsonPrimitive()) {
            int size = scaling.get("border").getAsInt();
            return new int[] {size, size, size, size};
        }
        JsonObject sides = scaling.getAsJsonObject("border");
        return new int[] {sides.get("left").getAsInt(), sides.get("top").getAsInt(),
                sides.get("right").getAsInt(), sides.get("bottom").getAsInt()};
    }
}
