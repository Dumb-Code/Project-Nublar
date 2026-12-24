package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.awt.image.BufferedImage;
import net.dumbcode.projectnublar.clientgametest.Pictures.PixelBox;

/** The mean colour of a part of a picture. */
final class PictureMeans {
    private PictureMeans() {
        throw new AssertionError("No instances");
    }

    /** Returns the mean colour of the pixels in the box, as {@code 0xRRGGBB}. */
    static int colour(BufferedImage image, PixelBox box) {
        require(box.area() > 0, "No pixel in " + box);
        long red = 0;
        long green = 0;
        long blue = 0;
        for (int y = box.top(); y < box.bottom(); y++) {
            for (int x = box.left(); x < box.right(); x++) {
                int rgb = image.getRGB(x, y);
                red += (rgb >> 16) & 0xFF;
                green += (rgb >> 8) & 0xFF;
                blue += rgb & 0xFF;
            }
        }
        long area = box.area();
        return (int) (red / area << 16 | green / area << 8 | blue / area);
    }

    /** Returns the brightness of a colour, 0 to 255: the mean of its red, green and blue. */
    static double brightness(int rgb) {
        return (((rgb >> 16) & 0xFF) + ((rgb >> 8) & 0xFF) + (rgb & 0xFF)) / 3.0;
    }
}
