package net.dumbcode.projectnublar.api.dinosaur;

import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/**
 * How the colour of a dinosaur's layer draws (D587, D920): one function packs it for the key of the
 * baked skin, and one recolours a texel when the skin is baked. Each texel takes the colour's hue,
 * and its saturation and lightness move by the colour's minus the layer's median, so the texture
 * keeps its own light and dark detail. The saturation is clamped to 0 to 1; the lightness has a
 * soft shoulder at black and at white ({@link #movedLightness}), and a black or white colour draws
 * a little inside the range ({@link #MIN_TARGET}), so a layer keeps its pattern in every colour.
 * The tint strength then mixes the painted texel with that result, and the opacity is the alpha of
 * the layer over the layers below.
 *
 * <p>A packed colour is one number, in the form that {@link #pack} makes. Two animals whose colours
 * round to the same numbers share one skin:
 *
 * <ul>
 *   <li>alpha: the tint strength in the high four bits and the opacity in the low four, each in
 *       steps of a fifteenth;
 *   <li>red: the hue, in 256 steps of a turn;
 *   <li>green and blue: the saturation and lightness shifts, each 127 plus the shift times 127. The
 *       lightness shift goes past the difference for a colour in a shoulder, and the lowest and
 *       highest 19 lightness bytes are a scale to black and to white in place of a shift.
 * </ul>
 *
 * <p>Green and blue stay at 254 or less, so no packed value is {@link #NONE}. The unit tests pin
 * the maths of {@link #apply}: a change of it changes the colours of every saved dinosaur.
 *
 * <p>Pure functions of their arguments; no state.
 */
public final class LayerTint {
    /**
     * No colour: the layer draws its texture as it is. Opaque white, which {@link #pack} never
     * returns for a colour.
     */
    public static final int NONE = 0xFFFFFFFF;

    /** The largest value of {@link #sixteenth}: 100 %. */
    private static final int MAX_SIXTEENTH = 15;

    /** The bits of the opacity, under those of the tint strength. */
    private static final int OPACITY_BITS = 4;

    /** The hue's steps in one turn: one byte. */
    private static final int HUE_STEPS = 256;

    /** The byte of a shift of 0. */
    private static final int ZERO_SHIFT = 127;

    /** The bytes from a shift of 0 to a shift of 1. */
    private static final int SHIFT_STEPS = 127;

    /** The byte of a shift of 1, the largest. */
    private static final int MAX_SHIFT_BYTE = ZERO_SHIFT + SHIFT_STEPS;

    private static final float PERCENT = 100F;
    private static final float CHANNEL_MAX = 255F;

    /** The part of the lightness range at black, and at white, that is a shoulder. */
    private static final float SHOULDER = 0.15F;

    /** The bytes at each end of the lightness byte that no shift of a median needs. */
    private static final int SCALE_STEPS = 19;

    /** The darkest lightness that a median goes to: a black layer still shows its pattern. */
    private static final float MIN_TARGET = 0.04F;

    /** The lightest lightness that a median goes to, for the same reason. */
    private static final float MAX_TARGET = 1 - MIN_TARGET;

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

    private LayerTint() {
        throw new AssertionError("No instances");
    }

    /**
     * Packs a layer's colour for the bake. The shifts are those that move the layer's median to
     * {@link LayerColour#saturatedRgb}, so a texel of the median draws the colour's lightness, but
     * from {@link #MIN_TARGET} to {@link #MAX_TARGET}: black draws the median at 4 %, about {@code
     * #0A0A0A}, and white at 96 %. The hue is the one of the colour before its saturation: they are
     * the same, but a grey has none, and the hue of a nearly grey colour is rounding.
     *
     * @param colour the rolled or player colour of the layer
     * @param median the median saturation and lightness of the layer's texture, or null when it is
     *     not known: each texel then keeps its own lightness, and its saturation moves only by what
     *     {@link LayerColour#saturationPercent} takes from the colour
     * @param basePass true for the layer {@code base}, which is always solid: nothing is under it
     * @return the packed colour; {@link #NONE} only for {@link LayerColour#UNSET}
     */
    public static int pack(LayerColour colour, Palette.@Nullable Median median, boolean basePass) {
        if (colour.isUnset()) {
            return NONE;
        }
        int tint = sixteenth(colour.tintStrengthPercent());
        int opacity = basePass ? MAX_SIXTEENTH : sixteenth(colour.opacityPercent());
        int hueByte = Math.round(hueOf(colour.rgb()) * HUE_STEPS) % HUE_STEPS;

        int rgb = colour.saturatedRgb();
        float layerSaturation =
                median == null ? saturationOf(colour.rgb()) : median.saturation() / PERCENT;
        // A saturation can be a rounding above 1, and a byte past 0 would wrap round to 255.
        float saturationShift = Mth.clamp(saturationOf(rgb) - layerSaturation, -1F, 1F);
        // Rounded down at 0 %, so that a texel of the median is an exact grey.
        int saturationByte =
                colour.saturationPercent() == 0
                        ? ZERO_SHIFT + Mth.floor(saturationShift * SHIFT_STEPS)
                        : shiftByte(saturationShift);
        int lightnessByte =
                median == null
                        ? ZERO_SHIFT
                        : lightnessByte(lightnessOf(rgb), median.lightness() / PERCENT);
        return ARGB.color(tint << OPACITY_BITS | opacity, hueByte, saturationByte, lightnessByte);
    }

    /**
     * Recolours one texel as the bake does: the packed hue, the texel's saturation moved by its
     * shift and clamped to 0 to 1, and its lightness moved by its byte ({@link #movedLightness});
     * the painted texel mixed with that by the tint strength; and the texel's alpha times the
     * opacity.
     *
     * @param texelArgb the painted texel
     * @param packed a value of {@link #pack}, not {@link #NONE}
     * @return the drawn texel, ARGB
     */
    public static int apply(int texelArgb, int packed) {
        float hue = ARGB.red(packed) / (float) HUE_STEPS;
        float newSaturation =
                Mth.clamp(saturationOf(texelArgb) + shiftOf(ARGB.green(packed)), 0F, 1F);
        float newLightness = movedLightness(lightnessOf(texelArgb), ARGB.blue(packed));
        float chroma = (1 - Math.abs(2 * newLightness - 1)) * newSaturation;

        float tint = (ARGB.alpha(packed) >> OPACITY_BITS) / (float) MAX_SIXTEENTH;
        float opacity = opacitySixteenth(packed) / (float) MAX_SIXTEENTH;
        return ARGB.color(
                Math.round(ARGB.alpha(texelArgb) * opacity),
                mixed(
                        ARGB.red(texelArgb) / CHANNEL_MAX,
                        channel(hue, RED_OFFSET, chroma, newLightness),
                        tint),
                mixed(
                        ARGB.green(texelArgb) / CHANNEL_MAX,
                        channel(hue, GREEN_OFFSET, chroma, newLightness),
                        tint),
                mixed(
                        ARGB.blue(texelArgb) / CHANNEL_MAX,
                        channel(hue, BLUE_OFFSET, chroma, newLightness),
                        tint));
    }

    /**
     * Returns the colour that a layer shows, as one colour: what {@link #apply} makes of the
     * layer's painted colour ({@link Palette.Layer#paintedRgb}). It has the steps of the packed
     * hue, the shifts and the tint strength. The opacity is not part of it: it is how much of the
     * layers below shows through. Every test of how alike two layers look measures this colour
     * (D924).
     *
     * @param colour the rolled or player colour; {@link LayerColour#UNSET} gives the painted colour
     * @param layer the palette entry of the layer
     * @param source the entry that an offset layer follows; not read for a layer with palettes
     * @return the colour, {@code 0xRRGGBB}
     * @throws IllegalArgumentException if the layer has no palettes, and no offset from a source
     *     that has palettes
     */
    public static int drawn(
            LayerColour colour, Palette.Layer layer, Palette.@Nullable Layer source) {
        int painted = layer.paintedRgb(source);
        int packed = pack(colour, layer.median().orElse(null), true);
        return packed == NONE ? painted : apply(ARGB.opaque(painted), packed) & LayerColour.MAX_RGB;
    }

    /**
     * Returns a percent in the steps of the packed alpha byte: the nearest fifteenth.
     *
     * @param percent the percent, 0 to 100
     * @return 0 to 15
     */
    public static int sixteenth(int percent) {
        return Math.round(percent * MAX_SIXTEENTH / PERCENT);
    }

    /**
     * Returns the opacity of a packed colour.
     *
     * @param packed a value of {@link #pack}
     * @return 0 (clear) to 15 (solid)
     */
    public static int opacitySixteenth(int packed) {
        return ARGB.alpha(packed) & MAX_SIXTEENTH;
    }

    /**
     * Returns true when a packed colour covers the layers below it: its opacity is the largest
     * step. True for {@link #NONE}.
     *
     * @param packed a value of {@link #pack}
     */
    public static boolean isSolid(int packed) {
        return opacitySixteenth(packed) == MAX_SIXTEENTH;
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

    private static float highest(int rgb) {
        return Math.max(ARGB.red(rgb), Math.max(ARGB.green(rgb), ARGB.blue(rgb))) / CHANNEL_MAX;
    }

    private static float lowest(int rgb) {
        return Math.min(ARGB.red(rgb), Math.min(ARGB.green(rgb), ARGB.blue(rgb))) / CHANNEL_MAX;
    }

    /** The HSL lightness of a colour, 0 to 1. */
    private static float lightnessOf(int rgb) {
        return (highest(rgb) + lowest(rgb)) / 2;
    }

    /** The HSL saturation of a colour, 0 to 1; 0 for a grey. */
    static float saturationOf(int rgb) {
        float base = Math.max(MIN_SATURATION_BASE, 1 - Math.abs(2 * lightnessOf(rgb) - 1));
        return (highest(rgb) - lowest(rgb)) / base;
    }

    /**
     * Moves a texel's lightness by the packed byte. A darker shift that would take it below {@link
     * #SHOULDER} scales it instead, so the texels under the shoulder share the room above black and
     * keep their order; a lighter shift does the same below white. The two parts meet at the
     * shoulder. The {@link #SCALE_STEPS} bytes at each end scale every texel, down to all black at
     * 0 and all white at 254; they go on from the strongest shift, which scales every texel too.
     *
     * @param lightness the texel's lightness, 0 to 1
     * @param lightnessByte the blue byte of a packed colour, 0 to 254
     * @return the new lightness, 0 to 1
     */
    static float movedLightness(float lightness, int lightnessByte) {
        int fromWhite = MAX_SHIFT_BYTE - lightnessByte;
        if (lightnessByte < SCALE_STEPS) {
            return lightness * SHOULDER * lightnessByte / SCALE_STEPS;
        }
        if (fromWhite < SCALE_STEPS) {
            return 1 - (1 - lightness) * SHOULDER * fromWhite / SCALE_STEPS;
        }
        float shift = shiftOf(lightnessByte);
        float moved = lightness + shift;
        if (shift < 0 && moved < SHOULDER) {
            return SHOULDER * lightness / (SHOULDER - shift);
        }
        if (shift > 0 && moved > 1 - SHOULDER) {
            return 1 - SHOULDER * (1 - lightness) / (SHOULDER + shift);
        }
        return moved;
    }

    /**
     * The byte that moves the median to a colour's lightness, kept from {@link #MIN_TARGET} to
     * {@link #MAX_TARGET}: {@link #movedLightness} solved for the byte. A target below {@link
     * #SHOULDER} times the median needs a scale; every other one has a shift of at most 1 - {@link
     * #SHOULDER}, whose byte is outside the scales.
     */
    private static int lightnessByte(float wanted, float median) {
        float target = Mth.clamp(wanted, MIN_TARGET, MAX_TARGET);
        if (target < SHOULDER * median) {
            return scaleSteps(target / median);
        }
        if (1 - target < SHOULDER * (1 - median)) {
            return MAX_SHIFT_BYTE - scaleSteps((1 - target) / (1 - median));
        }
        if (target < median && target < SHOULDER) {
            return shiftByte(SHOULDER - SHOULDER * median / target);
        }
        if (target > median && target > 1 - SHOULDER) {
            return shiftByte(SHOULDER * (1 - median) / (1 - target) - SHOULDER);
        }
        return shiftByte(target - median);
    }

    /** A scale of 0 to {@link #SHOULDER} in steps of the byte. */
    private static int scaleSteps(float scale) {
        return Math.round(SCALE_STEPS * scale / SHOULDER);
    }

    private static int shiftByte(float shift) {
        return ZERO_SHIFT + Math.round(Mth.clamp(shift, -1F, 1F) * SHIFT_STEPS);
    }

    private static float shiftOf(int shiftByte) {
        return (shiftByte - ZERO_SHIFT) / (float) SHIFT_STEPS;
    }

    /** One channel of the HSL to RGB formula, 0 to 1. */
    private static float channel(float hue, float offset, float chroma, float lightness) {
        float sector = (hue * SECTORS + offset) % SECTORS;
        float weight = Mth.clamp(Math.abs(sector - HALF_SECTORS) - 1, 0F, 1F);
        return Mth.clamp(lightness + chroma * (weight - 0.5F), 0F, 1F);
    }

    /**
     * GLSL's {@code mix} of a painted and a recoloured channel, rounded to a byte as the GPU stores
     * it. A tint of 0 or 1 gives exactly the painted or the recoloured channel.
     */
    private static int mixed(float painted, float recoloured, float tint) {
        return Math.round((painted * (1 - tint) + recoloured * tint) * CHANNEL_MAX);
    }
}
