package net.dumbcode.projectnublar.clientgametest;

import java.awt.image.BufferedImage;
import java.util.Locale;
import net.dumbcode.projectnublar.clientgametest.EggPrinterScene.Difference;
import net.dumbcode.projectnublar.clientgametest.Pictures.PixelBox;
import org.jetbrains.annotations.Nullable;

/**
 * Finds a flash in a series of pictures, one for each tick: it measures how far each picture stands
 * out from the two beside it. A part that is missing, drawn twice or lit wrongly for one frame
 * differs from both. A part that moves does not. The limit is a guess, so a flash fails at the end
 * of the run ({@link EggPrinterScene#checkGuessedLimit}). Keeps two pictures. One thread only.
 */
final class FlashMeter {
    private final String scene;
    private final PixelBox box;
    private final double most;
    private @Nullable BufferedImage beforeLast;
    private @Nullable BufferedImage last;
    private String lastName = "";

    /**
     * Starts a series.
     *
     * @param scene the name of the scene for the failure
     * @param box the part of each picture to measure
     * @param most the largest mean difference, of 255, by which one picture may stand out
     */
    FlashMeter(String scene, PixelBox box, double most) {
        this.scene = scene;
        this.box = box;
        this.most = most;
    }

    /** Adds the next picture and measures the one before it. */
    void add(String name, BufferedImage picture) {
        if (this.beforeLast != null && this.last != null) {
            double toBefore = Difference.of(this.beforeLast, this.last, this.box).mean();
            double toAfter = Difference.of(this.last, picture, this.box).mean();
            double around = Difference.of(this.beforeLast, picture, this.box).mean();
            double flash = (toBefore + toAfter - around) / 2;
            EggPrinterScene.checkGuessedLimit(
                    this.scene,
                    flash <= this.most,
                    String.format(
                            Locale.ROOT,
                            "%s stands out from the pictures beside it by %.2f of 255, at most"
                                    + " %.0f",
                            this.lastName,
                            flash,
                            this.most));
        }
        this.beforeLast = this.last;
        this.last = picture;
        this.lastName = name;
    }
}
