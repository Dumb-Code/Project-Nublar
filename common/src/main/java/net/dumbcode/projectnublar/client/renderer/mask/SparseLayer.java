package net.dumbcode.projectnublar.client.renderer.mask;

import java.util.Arrays;

/**
 * The texels of one layer file that show on the animal: those that a cutout pass and the baked skin
 * draw. A fainter texel never shows, so it is not kept.
 *
 * <p>The texels are in the order of the file, row by row. Immutable.
 */
public final class SparseLayer {
    /** The lowest alpha that shows: a cutout pass drops a texel below a tenth of full. */
    public static final int MIN_ALPHA = 26;

    private final int width;
    private final int height;
    private final int[] indices;
    private final int[] colours;

    private SparseLayer(int width, int height, int[] indices, int[] colours) {
        this.width = width;
        this.height = height;
        this.indices = indices;
        this.colours = colours;
    }

    /**
     * Returns the texels of a layer file that show.
     *
     * @param argb the texels of the file as ARGB, row by row; it is not kept
     * @param width the width of the file in texels
     * @param height the height of the file in texels
     * @return the texels with an alpha of {@link #MIN_ALPHA} or more
     * @throws IllegalArgumentException if the array does not hold width × height texels
     */
    public static SparseLayer of(int[] argb, int width, int height) {
        Occupancy.checkSize(argb.length, width, height);
        int[] indices = new int[argb.length];
        int[] colours = new int[argb.length];
        int kept = 0;
        for (int index = 0; index < argb.length; index++) {
            if (argb[index] >>> 24 >= MIN_ALPHA) {
                indices[kept] = index;
                colours[kept] = argb[index];
                kept++;
            }
        }
        return new SparseLayer(
                width, height, Arrays.copyOf(indices, kept), Arrays.copyOf(colours, kept));
    }

    /**
     * Returns a copy with some texels left out: a crest of another skin set hides the crest of the
     * body with it.
     *
     * @param hidden the texels to leave out, of a file of the same size
     * @return the texels of this layer that are not in {@code hidden}
     * @throws IllegalArgumentException if {@code hidden} has another size
     */
    public SparseLayer without(Occupancy hidden) {
        if (hidden.width() != width || hidden.height() != height) {
            throw new IllegalArgumentException(
                    "A layer of %d x %d texels cannot leave out texels of a file of %d x %d"
                            .formatted(width, height, hidden.width(), hidden.height()));
        }
        int[] keptIndices = new int[indices.length];
        int[] keptColours = new int[indices.length];
        int kept = 0;
        for (int i = 0; i < indices.length; i++) {
            if (!hidden.contains(indices[i])) {
                keptIndices[kept] = indices[i];
                keptColours[kept] = colours[i];
                kept++;
            }
        }
        return new SparseLayer(
                width, height, Arrays.copyOf(keptIndices, kept), Arrays.copyOf(keptColours, kept));
    }

    /**
     * Returns how many texels show.
     *
     * @return the count of texels in this layer
     */
    public int size() {
        return indices.length;
    }

    /**
     * Returns the place of one texel in the file.
     *
     * @param i the number of the texel in this layer, from 0 to {@link #size()} - 1
     * @return its index in the file: y × width + x; it rises with {@code i}
     */
    public int index(int i) {
        return indices[i];
    }

    /**
     * Returns the painted colour of one texel.
     *
     * @param i the number of the texel in this layer, from 0 to {@link #size()} - 1
     * @return its colour as ARGB, as the file has it
     */
    public int argb(int i) {
        return colours[i];
    }

    /**
     * Returns the width of the file.
     *
     * @return the width in texels
     */
    public int width() {
        return width;
    }

    /**
     * Returns the height of the file.
     *
     * @return the height in texels
     */
    public int height() {
        return height;
    }
}
