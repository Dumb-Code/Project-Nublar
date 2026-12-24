package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
import net.dumbcode.projectnublar.clientgametest.Pictures.PixelBox;
import org.jetbrains.annotations.Nullable;

/**
 * Puts the frames of one move into one file as real pixels, for a person's eye: the first frame is
 * at the top left, then the frames run to the right, row by row, with a white line between them.
 */
final class FrameStrip {
    private static final int GAP = 6;
    private static final int WHITE = 0xFF_FF_FF;

    private final int columns;
    private final List<BufferedImage> frames = new ArrayList<>();
    private @Nullable Path first;

    /**
     * Makes an empty strip.
     *
     * @param columns the frames in one row
     */
    FrameStrip(int columns) {
        this.columns = columns;
    }

    /** Adds a part of a saved picture. */
    void add(Path picture, PixelBox part) {
        if (this.first == null) {
            this.first = picture;
        }
        BufferedImage image = Pictures.read(picture);
        int left = Math.max(0, part.left());
        int top = Math.max(0, part.top());
        int right = Math.min(image.getWidth(), part.right());
        int bottom = Math.min(image.getHeight(), part.bottom());
        require(right > left && bottom > top, picture + " has no part " + part);
        this.frames.add(image.getSubimage(left, top, right - left, bottom - top));
    }

    /** Adds the middle of a saved picture, this share of its width and of its height. */
    void add(Path picture, double share) {
        add(picture, Pictures.middle(Pictures.read(picture), share));
    }

    /** Returns the count of the frames so far. */
    int size() {
        return this.frames.size();
    }

    /** Saves the strip in the folder of its first picture and returns the file. */
    Path save(String name) {
        require(this.first != null, "No frame for " + name);
        int width = 0;
        int height = 0;
        for (BufferedImage frame : this.frames) {
            width = Math.max(width, frame.getWidth());
            height = Math.max(height, frame.getHeight());
        }
        int rows = Math.ceilDiv(this.frames.size(), this.columns);
        int across = Math.min(this.columns, this.frames.size());
        BufferedImage strip =
                new BufferedImage(
                        across * (width + GAP) - GAP,
                        rows * (height + GAP) - GAP,
                        BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < strip.getHeight(); y++) {
            for (int x = 0; x < strip.getWidth(); x++) {
                strip.setRGB(x, y, WHITE);
            }
        }
        for (int i = 0; i < this.frames.size(); i++) {
            BufferedImage frame = this.frames.get(i);
            int[] pixels =
                    frame.getRGB(
                            0, 0, frame.getWidth(), frame.getHeight(), null, 0, frame.getWidth());
            strip.setRGB(
                    i % this.columns * (width + GAP),
                    i / this.columns * (height + GAP),
                    frame.getWidth(),
                    frame.getHeight(),
                    pixels,
                    0,
                    frame.getWidth());
        }
        Path file = this.first.resolveSibling(name + ".png");
        try {
            require(ImageIO.write(strip, "png", file.toFile()), "No PNG writer for " + file);
        } catch (IOException exception) {
            throw new UncheckedIOException("Cannot write " + file, exception);
        }
        return file;
    }
}
