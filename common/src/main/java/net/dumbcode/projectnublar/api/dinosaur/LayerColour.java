package net.dumbcode.projectnublar.api.dinosaur;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.ARGB;

/**
 * The colour of one colour layer of a genome: the colour, and the saturation, opacity and tint
 * strength of the layer (D583: each editable layer has its own colour). The genome keeps it under
 * the layer's {@link VariantLayer} (D811). Immutable.
 *
 * <p>Today's renderer draws one ARGB tint per layer ({@link #argb()}, decision 20). It draws each
 * tint opaque ({@code DinoColourLayer}), so the opacity is saved but not drawn yet; skin rendering
 * (F2.2) draws it.
 *
 * @param rgb the colour, {@code 0xRRGGBB}, from 0 to {@link #MAX_RGB}
 * @param saturationPercent how much of the colour's own saturation the layer keeps: 0 is its grey,
 *     100 the colour itself
 * @param opacityPercent how opaque the layer is, 0 to 100
 * @param tintStrengthPercent how strongly the colour tints the layer: 0 is no tint, 100 the full
 *     colour
 */
public record LayerColour(
        int rgb, int saturationPercent, int opacityPercent, int tintStrengthPercent) {
    /** The largest colour value: white. */
    public static final int MAX_RGB = 0xFFFFFF;

    /** The largest value of each percent. */
    public static final int MAX_PERCENT = 100;

    /**
     * A layer that the player did not colour: white, fully clear, no tint. Its {@link #argb()} is
     * {@code 0x00FFFFFF}, the value that the 1.20.1 list held for a layer with no colour, so an
     * animal with no colour draws as before. A pick of exactly this value is no colour.
     */
    public static final LayerColour UNSET = new LayerColour(MAX_RGB, MAX_PERCENT, 0, 0);

    private static final Codec<Integer> PERCENT = Codec.intRange(0, MAX_PERCENT);

    /**
     * The saved keys: {@code rgb}, {@code saturation}, {@code opacity}, {@code tintStrength}. A
     * value out of range fails the decode.
     */
    public static final MapCodec<LayerColour> MAP_CODEC =
            RecordCodecBuilder.mapCodec(instance ->
                    instance.group(
                                    Codec.intRange(0, MAX_RGB)
                                            .fieldOf("rgb")
                                            .forGetter(LayerColour::rgb),
                                    PERCENT.fieldOf("saturation")
                                            .forGetter(LayerColour::saturationPercent),
                                    PERCENT.fieldOf("opacity")
                                            .forGetter(LayerColour::opacityPercent),
                                    PERCENT.fieldOf("tintStrength")
                                            .forGetter(LayerColour::tintStrengthPercent))
                            .apply(instance, LayerColour::new));

    /** The saved form: the keys of {@link #MAP_CODEC} in one compound. */
    public static final Codec<LayerColour> CODEC = MAP_CODEC.codec();

    /**
     * Checks the ranges.
     *
     * @throws IllegalArgumentException if {@code rgb} is outside 0 to {@link #MAX_RGB} or a percent
     *     is outside 0 to {@link #MAX_PERCENT}
     */
    public LayerColour {
        checkRange("rgb", rgb, MAX_RGB);
        checkRange("saturationPercent", saturationPercent, MAX_PERCENT);
        checkRange("opacityPercent", opacityPercent, MAX_PERCENT);
        checkRange("tintStrengthPercent", tintStrengthPercent, MAX_PERCENT);
    }

    private static void checkRange(String name, int value, int max) {
        if (value < 0 || value > max) {
            throw new IllegalArgumentException(name + " must be 0 to " + max + ": " + value);
        }
    }

    /**
     * Returns the plain colour: full saturation, opacity and tint strength. Its {@link #argb()} is
     * the opaque colour, as the colour pickers of the Edit tab send it.
     *
     * @param rgb the colour; an alpha byte in it is dropped
     * @return the layer colour
     */
    public static LayerColour of(int rgb) {
        return new LayerColour(rgb & MAX_RGB, MAX_PERCENT, MAX_PERCENT, MAX_PERCENT);
    }

    /** Returns true for {@link #UNSET}: the player did not colour the layer. */
    public boolean isUnset() {
        return equals(UNSET);
    }

    /**
     * Returns the one ARGB tint that today's renderer draws for the layer. The saturation pulls the
     * colour toward its grey, the tint strength pulls the result toward white, and the opacity is
     * the alpha. {@link #UNSET} gives {@code 0x00FFFFFF}.
     */
    public int argb() {
        int colour = ARGB.opaque(rgb);
        int saturated =
                ARGB.srgbLerp(
                        saturationPercent / (float) MAX_PERCENT, ARGB.greyscale(colour), colour);
        int tinted =
                ARGB.srgbLerp(
                        tintStrengthPercent / (float) MAX_PERCENT, ARGB.opaque(MAX_RGB), saturated);
        return ARGB.color(opacityPercent / (float) MAX_PERCENT, tinted);
    }
}
