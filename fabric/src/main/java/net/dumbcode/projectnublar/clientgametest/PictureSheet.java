package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import javax.imageio.ImageIO;
import net.minecraft.world.item.DyeColor;
import org.jetbrains.annotations.Nullable;

/**
 * Puts pictures of the game beside the approved mock-ups in {@code templates/approved} of the
 * Fabric resources, as real pixels, so that a person compares both in one file. A sheet lies in the
 * folder of its first picture, under its own name with no number, and a new run writes it again.
 */
final class PictureSheet {
    /** The places of a dye sheet, in the order of the approved sheets; null is no dye. */
    static final List<DyeColor> DYE_ORDER =
            Collections.unmodifiableList(
                    Arrays.asList(
                            null,
                            DyeColor.WHITE,
                            DyeColor.LIGHT_GRAY,
                            DyeColor.GRAY,
                            DyeColor.BLACK,
                            DyeColor.BROWN,
                            DyeColor.RED,
                            DyeColor.ORANGE,
                            DyeColor.YELLOW,
                            DyeColor.LIME,
                            DyeColor.GREEN,
                            DyeColor.CYAN,
                            DyeColor.LIGHT_BLUE,
                            DyeColor.BLUE,
                            DyeColor.PURPLE,
                            DyeColor.MAGENTA,
                            DyeColor.PINK));

    /** The width of one place of an approved dye sheet, in pixels. */
    static final int TILE_WIDTH = 330;

    /** The height of the picture in one place of an approved dye sheet, under its label. */
    static final int TILE_HEIGHT = 310;

    private static final int TILES_PER_ROW = 6;
    private static final int FIRST_TILE_TOP = 68;
    private static final int ROW_STEP = 338;
    private static final int GAP = 12;
    private static final int GAP_COLOUR = 0xFF_FF_FF;

    /** The approved pictures, below the project folder. They are in git, but not in the jar. */
    private static final String MOCK_UPS = "fabric/src/main/resources/templates/approved";

    private PictureSheet() {
        throw new AssertionError("No instances");
    }

    /** Returns the colour's name, or "undyed" for none. */
    static String dyeName(@Nullable DyeColor colour) {
        return colour == null ? "undyed" : colour.getName();
    }

    /**
     * Reads an approved mock-up.
     *
     * @param picture a saved picture of this run; the project folder is above it
     * @param file the mock-up's path below the folder of the approved pictures
     */
    static BufferedImage mockUp(Path picture, String file) {
        for (Path folder = picture.toAbsolutePath().normalize().getParent();
                folder != null;
                folder = folder.getParent()) {
            if (Files.isDirectory(folder.resolve(MOCK_UPS))) {
                return Pictures.read(folder.resolve(MOCK_UPS).resolve(file));
            }
        }
        throw new IllegalStateException("No folder " + MOCK_UPS + " above " + picture);
    }

    /** Saves the images side by side, the approved one first, and returns the file. */
    static Path beside(Path picture, String name, BufferedImage... images) {
        int width = GAP * (images.length - 1);
        int height = 0;
        for (BufferedImage image : images) {
            width += image.getWidth();
            height = Math.max(height, image.getHeight());
        }
        BufferedImage sheet = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                sheet.setRGB(x, y, GAP_COLOUR);
            }
        }
        int left = 0;
        for (BufferedImage image : images) {
            draw(sheet, image, left, 0);
            left += image.getWidth() + GAP;
        }
        Path file = picture.resolveSibling(name + ".png");
        try {
            require(ImageIO.write(sheet, "png", file.toFile()), "No PNG writer for " + file);
        } catch (IOException exception) {
            throw new UncheckedIOException("Cannot write " + file, exception);
        }
        return file;
    }

    /**
     * Saves an approved dye sheet and, right of it, the same sheet with the game's pictures in the
     * places of its own.
     *
     * @param mockUpFile the approved sheet's file name
     * @param name the name of the new file
     * @param pictures one picture for each of {@link #DYE_ORDER}, each a whole number of times
     *     {@value #TILE_WIDTH} by {@value #TILE_HEIGHT} pixels
     */
    static Path dyes(String mockUpFile, String name, List<Path> pictures) {
        require(
                pictures.size() == DYE_ORDER.size(),
                name + " has " + pictures.size() + " pictures, not " + DYE_ORDER.size());
        Path first = pictures.getFirst();
        BufferedImage approved = mockUp(first, mockUpFile);
        BufferedImage game =
                new BufferedImage(
                        approved.getWidth(), approved.getHeight(), BufferedImage.TYPE_INT_RGB);
        draw(game, approved, 0, 0);
        for (int place = 0; place < pictures.size(); place++) {
            draw(
                    game,
                    tile(Pictures.read(pictures.get(place))),
                    place % TILES_PER_ROW * TILE_WIDTH,
                    FIRST_TILE_TOP + place / TILES_PER_ROW * ROW_STEP);
        }
        return beside(first, name, approved, game);
    }

    /** Saves lines of text beside a picture. */
    static void notes(Path picture, String name, List<String> lines) {
        Path file = picture.resolveSibling(name + ".txt");
        try {
            Files.write(file, lines);
        } catch (IOException exception) {
            throw new UncheckedIOException("Cannot write " + file, exception);
        }
    }

    /** Shrinks a picture to one place: each new pixel is the mean of a square of the old ones. */
    private static BufferedImage tile(BufferedImage image) {
        int factor = image.getWidth() / TILE_WIDTH;
        require(
                image.getWidth() == factor * TILE_WIDTH
                        && image.getHeight() == factor * TILE_HEIGHT,
                "A picture of " + image.getWidth() + " x " + image.getHeight() + " fits no tile");
        BufferedImage tile = new BufferedImage(TILE_WIDTH, TILE_HEIGHT, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < TILE_HEIGHT; y++) {
            for (int x = 0; x < TILE_WIDTH; x++) {
                tile.setRGB(x, y, mean(image, x * factor, y * factor, factor));
            }
        }
        return tile;
    }

    /** Returns the mean colour, as {@code 0xRRGGBB}, of a square of a picture's pixels. */
    static int mean(BufferedImage image, int left, int top, int side) {
        int red = 0;
        int green = 0;
        int blue = 0;
        for (int y = top; y < top + side; y++) {
            for (int x = left; x < left + side; x++) {
                int rgb = image.getRGB(x, y);
                red += (rgb >> 16) & 0xFF;
                green += (rgb >> 8) & 0xFF;
                blue += rgb & 0xFF;
            }
        }
        int count = side * side;
        return (red / count << 16) | (green / count << 8) | blue / count;
    }

    private static void draw(BufferedImage sheet, BufferedImage image, int left, int top) {
        int width = image.getWidth();
        int height = image.getHeight();
        int[] pixels = image.getRGB(0, 0, width, height, null, 0, width);
        sheet.setRGB(left, top, width, height, pixels, 0, width);
    }
}
