package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import com.mojang.blaze3d.platform.NativeImage;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import javax.imageio.ImageIO;

/**
 * Puts several pictures of the game into one file, so that a judge sees them side by side. They
 * stand in lines from left to right, the first line at the top, with a white gap between them. Each
 * one is cut to the part that matters and keeps its real pixels. Client thread only, but for {@link
 * #save}.
 */
final class FrameSheet {
    private static final int GAP = 12;
    private static final int GAP_COLOUR = 0xFFFFFF;

    private final int columns;
    private final int width;
    private final int height;
    private final List<int[]> cuts = new ArrayList<>();
    private int left;
    private int top;

    /**
     * Makes an empty sheet that cuts the middle out of each picture.
     *
     * @param columns the pictures in one line
     * @param width the width that is kept of each picture, in pixels
     * @param height the height that is kept
     */
    FrameSheet(int columns, int width, int height) {
        this.columns = columns;
        this.width = width;
        this.height = height;
        aim(VehicleScene.PICTURE_WIDTH / 2, VehicleScene.PICTURE_HEIGHT / 2);
    }

    /** Moves the cut of all pictures so that this pixel is as near to its middle as can be. */
    void aim(int x, int y) {
        this.left = Math.clamp(x - this.width / 2, 0, VehicleScene.PICTURE_WIDTH - this.width);
        this.top = Math.clamp(y - this.height / 2, 0, VehicleScene.PICTURE_HEIGHT - this.height);
    }

    /** Returns the reader of the next picture. The order of these calls is the order here. */
    Consumer<NativeImage> next() {
        int place = this.cuts.size();
        this.cuts.add(null);
        return image -> this.cuts.set(place, cut(image.getPixels()));
    }

    /** Adds the next picture from its pixels, line by line, as {@link NativeImage#getPixels}. */
    void add(int[] pixels) {
        this.cuts.add(cut(pixels));
    }

    private int[] cut(int[] pixels) {
        int[] cut = new int[this.width * this.height];
        for (int y = 0; y < this.height; y++) {
            int from = (this.top + y) * VehicleScene.PICTURE_WIDTH + this.left;
            System.arraycopy(pixels, from, cut, y * this.width, this.width);
        }
        return cut;
    }

    /** Writes the file beside the other pictures. Every picture must be read by now. */
    void save(String name) {
        require(!this.cuts.isEmpty() && !this.cuts.contains(null), name + " lacks a picture");
        int lines = (this.cuts.size() + this.columns - 1) / this.columns;
        BufferedImage sheet =
                new BufferedImage(
                        this.columns * (this.width + GAP) - GAP,
                        lines * (this.height + GAP) - GAP,
                        BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < sheet.getHeight(); y++) {
            for (int x = 0; x < sheet.getWidth(); x++) {
                sheet.setRGB(x, y, GAP_COLOUR);
            }
        }
        for (int i = 0; i < this.cuts.size(); i++) {
            sheet.setRGB(
                    i % this.columns * (this.width + GAP),
                    i / this.columns * (this.height + GAP),
                    this.width,
                    this.height,
                    this.cuts.get(i),
                    0,
                    this.width);
        }
        Path file = VehicleScene.pictureFile(name + ".png");
        try {
            require(ImageIO.write(sheet, "png", file.toFile()), "No PNG writer for " + file);
        } catch (IOException failure) {
            throw new UncheckedIOException("Could not save " + file, failure);
        }
    }
}
