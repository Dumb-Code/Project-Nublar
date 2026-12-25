package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import javax.imageio.ImageIO;
import org.jetbrains.annotations.Nullable;

/**
 * Puts pictures of one size into rows, as real pixels, so that a person compares all in one file.
 */
final class TileSheet {
    private static final int GAP = 12;
    private static final int GAP_COLOUR = 0xFF_FF_FF;

    private TileSheet() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns a sheet of pictures, row by row from the top left.
     *
     * @param columns how many pictures a row has
     * @param tiles the pictures, all of one size; null leaves a place white
     */
    static BufferedImage of(int columns, List<@Nullable BufferedImage> tiles) {
        BufferedImage any = tiles.stream().filter(Objects::nonNull).findFirst().orElseThrow();
        int width = any.getWidth();
        int height = any.getHeight();
        int rows = (tiles.size() + columns - 1) / columns;
        BufferedImage sheet =
                new BufferedImage(
                        columns * (width + GAP) - GAP,
                        rows * (height + GAP) - GAP,
                        BufferedImage.TYPE_INT_RGB);
        int[] white = new int[sheet.getWidth()];
        Arrays.fill(white, GAP_COLOUR);
        for (int y = 0; y < sheet.getHeight(); y++) {
            sheet.setRGB(0, y, white.length, 1, white, 0, white.length);
        }
        for (int place = 0; place < tiles.size(); place++) {
            BufferedImage tile = tiles.get(place);
            if (tile == null) {
                continue;
            }
            require(
                    tile.getWidth() == width && tile.getHeight() == height,
                    "The pictures of a sheet have more than one size");
            sheet.setRGB(
                    place % columns * (width + GAP),
                    place / columns * (height + GAP),
                    width,
                    height,
                    tile.getRGB(0, 0, width, height, null, 0, width),
                    0,
                    width);
        }
        return sheet;
    }

    /**
     * Saves a sheet in the folder of the pictures of this run.
     *
     * @param picture a saved picture of this run
     * @param name the name of the new file
     */
    static Path save(Path picture, String name, BufferedImage sheet) {
        Path file = picture.resolveSibling(name + ".png");
        try {
            require(ImageIO.write(sheet, "png", file.toFile()), "No PNG writer for " + file);
        } catch (IOException exception) {
            throw new UncheckedIOException("Cannot write " + file, exception);
        }
        return file;
    }
}
