package net.dumbcode.projectnublar.client.renderer.layer;

import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;

/**
 * The recolour of a coloured layer while a shader pack draws (F1.5 Task 8c, lead 2026-12-11). A
 * pack's entity program multiplies the texture by the vertex colour, so it cannot run the recolour
 * shader. The layer then draws a grey mask of its texture times one tint:
 *
 * <ul>
 *   <li>the mask holds each texel's value (its brightest channel) over the texture's median value,
 *       times {@link #MASK_MEDIAN}, clamped to 1, with the texel's alpha;
 *   <li>the tint is the layer's colour over {@link #MASK_MEDIAN}, scaled down as a whole when a
 *       channel passes 1, with the colour's alpha: the opacity of the layer.
 * </ul>
 *
 * <p>So the texture's median texel draws the layer's colour, as in the recolour; every texel takes
 * that hue, and the texture keeps its light and dark detail. Against the recolour as it was before
 * its soft shoulder at black and white ({@code LayerTint}), over the 56 palette entries of the six
 * species and eight natural rolls each, the lightness is 1.2 points off on average and the
 * saturation 2.9 points; the hue is exact. 6 % of the texels (the brightest) reach a mask of 1, and
 * 27 of the 448 rolls (the lightest) draw a little darker.
 *
 * <p>Pure functions of their arguments; no state.
 */
public final class RecolourMask {
    /** The mask of the texture's median texel; the measured best of 0.6 to 1.0. */
    public static final float MASK_MEDIAN = 0.9F;

    /** A texel with less alpha than this (0.1 of 255) does not draw: the median leaves it out. */
    public static final int MIN_ALPHA = 26;

    /** The bins of a value histogram: one per byte. */
    public static final int HISTOGRAM_BINS = 256;

    private static final float CHANNEL_MAX = 255F;

    private RecolourMask() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns a texel's value, its brightest channel.
     *
     * @param argb the texel
     * @return 0 to 255
     */
    public static int valueOf(int argb) {
        return Math.max(ARGB.red(argb), Math.max(ARGB.green(argb), ARGB.blue(argb)));
    }

    /**
     * Returns the median of a value histogram (the lower middle bin for an even count).
     *
     * @param histogram the count of drawn texels of each value, {@link #HISTOGRAM_BINS} bins
     * @return the median value, 0 to 255; 0 for an empty histogram
     */
    public static int medianOf(int[] histogram) {
        long total = 0;
        for (int count : histogram) {
            total += count;
        }
        long middle = (total + 1) / 2;
        long seen = 0;
        for (int value = 0; value < histogram.length; value++) {
            seen += histogram[value];
            if (seen >= middle && seen > 0) {
                return value;
            }
        }
        return 0;
    }

    /**
     * Returns the mask texel of a texture texel: grey, its value over the median value times {@link
     * #MASK_MEDIAN}, clamped to 1; the texel's alpha is kept.
     *
     * @param argb the texture texel
     * @param medianValue the texture's median value, 0 to 255; 0 makes every drawn texel white
     * @return the mask texel, ARGB
     */
    public static int maskTexel(int argb, int medianValue) {
        float mask =
                medianValue == 0
                        ? 1F
                        : Mth.clamp(MASK_MEDIAN * valueOf(argb) / medianValue, 0F, 1F);
        int grey = Math.round(mask * CHANNEL_MAX);
        return ARGB.color(ARGB.alpha(argb), grey, grey, grey);
    }

    /**
     * Returns the tint that the mask is multiplied by: the colour over {@link #MASK_MEDIAN}, scaled
     * down as a whole (hue kept) when a channel passes 255. The alpha is kept.
     *
     * @param colour the layer's colour, ARGB; its alpha is the opacity of the layer
     * @return the tint, ARGB
     */
    public static int tint(int colour) {
        float red = ARGB.red(colour) / MASK_MEDIAN;
        float green = ARGB.green(colour) / MASK_MEDIAN;
        float blue = ARGB.blue(colour) / MASK_MEDIAN;
        float high = Math.max(red, Math.max(green, blue));
        float scale = high > CHANNEL_MAX ? CHANNEL_MAX / high : 1F;
        return ARGB.color(
                ARGB.alpha(colour),
                Math.round(red * scale),
                Math.round(green * scale),
                Math.round(blue * scale));
    }
}
