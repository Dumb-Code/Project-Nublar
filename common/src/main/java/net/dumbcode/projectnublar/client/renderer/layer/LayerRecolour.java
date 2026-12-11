package net.dumbcode.projectnublar.client.renderer.layer;

import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;

/**
 * The recolour of a dinosaur's coloured layer (F1.5 Task 8c, lead decision D587): each texel takes
 * the rolled hue, and its saturation and lightness move by the rolled colour's minus the layer's
 * median, each clamped to 0 to 1. The texture keeps its own light and dark detail; nothing is
 * multiplied.
 *
 * <p>The renderer gives the shader {@code projectnublar:core/dino_recolour} the recolour as the
 * vertex colour, in the form that {@link #pack} makes: alpha 255; red the hue, in 256 steps of a
 * turn; green and blue the saturation and lightness shifts, each 127 plus the shift times 127.
 * Green and blue stay at 254 or less, so no packed value is {@link #NONE}. {@link #apply} is the
 * shader's maths on the CPU, kept in step with {@code dino_recolour.fsh}; the unit tests pin it.
 *
 * <p>Pure functions of their arguments; no state.
 */
public final class LayerRecolour {
    /**
     * No recolour: the layer draws as it did before Task 8c. Opaque white, which {@link #pack}
     * never returns.
     */
    public static final int NONE = 0xFFFFFFFF;

    /** The hue's steps in one turn: one byte. */
    private static final int HUE_STEPS = 256;

    /** The byte of a shift of 0. */
    private static final int ZERO_SHIFT = 127;

    /** The bytes from a shift of 0 to a shift of 1. */
    private static final int SHIFT_STEPS = 127;

    private static final float PERCENT = 100F;
    private static final float CHANNEL_MAX = 255F;
    private static final int OPAQUE = 255;

    /** The hue circle's sixths, one per pair of primary and secondary colours. */
    private static final float SECTORS = 6F;

    private static final float GREEN_SECTOR = 2F;
    private static final float BLUE_SECTOR = 4F;

    /** The hue offsets of red, green and blue in the HSL to RGB formula, in sixths of a turn. */
    private static final float RED_OFFSET = 0F;

    private static final float GREEN_OFFSET = 4F;
    private static final float BLUE_OFFSET = 2F;
    private static final float HALF_SECTORS = 3F;

    /** Below this, a texel's lightness is 0 or 1 and its saturation is 0. */
    private static final float MIN_SATURATION_BASE = 1e-6F;

    private LayerRecolour() {
        throw new AssertionError("No instances");
    }

    /**
     * Packs the recolour of a layer: the hue of {@code rgb}, and the shift of its saturation and
     * lightness from the layer's median. A shift past -1 or 1 is clamped.
     *
     * @param rgb the rolled or player colour; an alpha byte is ignored
     * @param medianSaturationPercent the median saturation of the layer's texture, 0 to 100
     * @param medianLightnessPercent the median lightness of the layer's texture, 0 to 100
     * @return the packed vertex colour; never {@link #NONE}
     */
    public static int pack(int rgb, float medianSaturationPercent, float medianLightnessPercent) {
        float red = ARGB.red(rgb) / CHANNEL_MAX;
        float green = ARGB.green(rgb) / CHANNEL_MAX;
        float blue = ARGB.blue(rgb) / CHANNEL_MAX;
        float high = Math.max(red, Math.max(green, blue));
        float low = Math.min(red, Math.min(green, blue));
        float lightness = (high + low) / 2;
        float saturation = saturationOf(high, low, lightness);
        return packed(
                rgb,
                shiftByte(saturation - medianSaturationPercent / PERCENT),
                shiftByte(lightness - medianLightnessPercent / PERCENT));
    }

    /**
     * Packs a recolour that takes the hue of {@code rgb} and keeps each texel's saturation and
     * lightness: for a layer whose median the client does not have.
     *
     * @param rgb the rolled or player colour; an alpha byte is ignored
     * @return the packed vertex colour; never {@link #NONE}
     */
    public static int packHue(int rgb) {
        return packed(rgb, ZERO_SHIFT, ZERO_SHIFT);
    }

    /**
     * Recolours one texel as the shader does: the packed hue, and the texel's saturation and
     * lightness moved by the packed shifts, each clamped to 0 to 1. The alpha is kept.
     *
     * @param texel the texel, ARGB
     * @param packed a value of {@link #pack} or {@link #packHue}
     * @return the recoloured texel, ARGB
     */
    public static int apply(int texel, int packed) {
        float red = ARGB.red(texel) / CHANNEL_MAX;
        float green = ARGB.green(texel) / CHANNEL_MAX;
        float blue = ARGB.blue(texel) / CHANNEL_MAX;
        float high = Math.max(red, Math.max(green, blue));
        float low = Math.min(red, Math.min(green, blue));
        float lightness = (high + low) / 2;
        float saturation = saturationOf(high, low, lightness);
        float hue = ARGB.red(packed) / (float) HUE_STEPS;
        float newSaturation = Mth.clamp(saturation + shiftOf(ARGB.green(packed)), 0F, 1F);
        float newLightness = Mth.clamp(lightness + shiftOf(ARGB.blue(packed)), 0F, 1F);
        float chroma = (1 - Math.abs(2 * newLightness - 1)) * newSaturation;
        return ARGB.color(
                ARGB.alpha(texel),
                channel(hue, RED_OFFSET, chroma, newLightness),
                channel(hue, GREEN_OFFSET, chroma, newLightness),
                channel(hue, BLUE_OFFSET, chroma, newLightness));
    }

    /**
     * Returns the HSL hue of a colour, in turns from 0 (red) up to 1; 0 for a grey.
     *
     * @param rgb the colour; an alpha byte is ignored
     * @return the hue, 0 inclusive to 1 exclusive
     */
    public static float hueOf(int rgb) {
        float red = ARGB.red(rgb) / CHANNEL_MAX;
        float green = ARGB.green(rgb) / CHANNEL_MAX;
        float blue = ARGB.blue(rgb) / CHANNEL_MAX;
        float high = Math.max(red, Math.max(green, blue));
        float chroma = high - Math.min(red, Math.min(green, blue));
        if (chroma == 0) {
            return 0F;
        }
        float sectors;
        if (high == red) {
            sectors = (green - blue) / chroma;
        } else if (high == green) {
            sectors = (blue - red) / chroma + GREEN_SECTOR;
        } else {
            sectors = (red - green) / chroma + BLUE_SECTOR;
        }
        float turns = sectors / SECTORS;
        return turns < 0 ? turns + 1 : turns;
    }

    private static int packed(int rgb, int saturationByte, int lightnessByte) {
        int hueByte = Math.round(hueOf(rgb) * HUE_STEPS) % HUE_STEPS;
        return ARGB.color(OPAQUE, hueByte, saturationByte, lightnessByte);
    }

    private static float saturationOf(float high, float low, float lightness) {
        return (high - low) / Math.max(MIN_SATURATION_BASE, 1 - Math.abs(2 * lightness - 1));
    }

    private static int shiftByte(float shift) {
        return ZERO_SHIFT + Math.round(Mth.clamp(shift, -1F, 1F) * SHIFT_STEPS);
    }

    private static float shiftOf(int shiftByte) {
        return (shiftByte - ZERO_SHIFT) / (float) SHIFT_STEPS;
    }

    /** One channel of the HSL to RGB formula, rounded to a byte as the GPU stores it. */
    private static int channel(float hue, float offset, float chroma, float lightness) {
        float sector = (hue * SECTORS + offset) % SECTORS;
        float weight = Mth.clamp(Math.abs(sector - HALF_SECTORS) - 1, 0F, 1F);
        float value = Mth.clamp(lightness + chroma * (weight - 0.5F), 0F, 1F);
        return Math.round(value * CHANNEL_MAX);
    }
}
