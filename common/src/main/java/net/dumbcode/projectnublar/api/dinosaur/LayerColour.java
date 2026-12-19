package net.dumbcode.projectnublar.api.dinosaur;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Objects;
import java.util.Optional;
import net.minecraft.util.ARGB;

/**
 * The colour of one colour layer of a genome: the colour, and the saturation, opacity and tint
 * strength of the layer (D583: each editable layer has its own colour). The genome keeps it under
 * the layer's {@link VariantLayer} (D811). Immutable.
 *
 * <p>The three percents each do one thing on the animal (D920): the saturation makes the colour
 * more grey, the tint strength mixes the painted texture with the coloured one, and the opacity
 * lets the layers below show. {@link LayerTint} packs them for the mod's own shader. While a shader
 * pack draws, the layer is a grey mask times the one tint {@link #argb(int)}.
 *
 * @param rgb the colour, {@code 0xRRGGBB}, from 0 to {@link #MAX_RGB}
 * @param saturationPercent how much of the colour's own saturation the layer keeps: 0 is its grey,
 *     100 the colour itself
 * @param opacityPercent how opaque the layer is, 0 to 100; the base layer always draws opaque
 * @param tintStrengthPercent how strongly the colour tints the layer: 0 is no tint, 100 the full
 *     colour
 * @param swatch the donor swatch, {@code 0xRRGGBB}, that the server made this colour from when it
 *     moved the swatch away from a layer of the same shade ({@link ApplyColours#resolved}, D925);
 *     empty for every other colour. It draws nothing: only the swatch rule reads it
 */
public record LayerColour(
        int rgb,
        int saturationPercent,
        int opacityPercent,
        int tintStrengthPercent,
        Optional<Integer> swatch) {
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
     * The saved keys: {@code rgb}, {@code saturation}, {@code opacity}, {@code tintStrength}, and
     * {@code swatch}, which is left out for a colour with none. A value out of range fails the
     * decode.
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
                                            .forGetter(LayerColour::tintStrengthPercent),
                                    Codec.intRange(0, MAX_RGB)
                                            .optionalFieldOf("swatch")
                                            .forGetter(LayerColour::swatch))
                            .apply(instance, LayerColour::new));

    /** The saved form: the keys of {@link #MAP_CODEC} in one compound. */
    public static final Codec<LayerColour> CODEC = MAP_CODEC.codec();

    /**
     * Checks the ranges.
     *
     * @throws NullPointerException if {@code swatch} is null
     * @throws IllegalArgumentException if {@code rgb} or the swatch is outside 0 to {@link
     *     #MAX_RGB} or a percent is outside 0 to {@link #MAX_PERCENT}
     */
    public LayerColour {
        Objects.requireNonNull(swatch, "swatch");
        checkRange("rgb", rgb, MAX_RGB);
        checkRange("saturationPercent", saturationPercent, MAX_PERCENT);
        checkRange("opacityPercent", opacityPercent, MAX_PERCENT);
        checkRange("tintStrengthPercent", tintStrengthPercent, MAX_PERCENT);
        if (swatch.isPresent()) {
            checkRange("swatch", swatch.get(), MAX_RGB);
        }
    }

    /**
     * Makes a colour that comes from no donor swatch.
     *
     * @param rgb the colour, {@code 0xRRGGBB}
     * @param saturationPercent the saturation, 0 to 100
     * @param opacityPercent the opacity, 0 to 100
     * @param tintStrengthPercent the tint strength, 0 to 100
     * @throws IllegalArgumentException if {@code rgb} is outside 0 to {@link #MAX_RGB} or a percent
     *     is outside 0 to {@link #MAX_PERCENT}
     */
    public LayerColour(
            int rgb, int saturationPercent, int opacityPercent, int tintStrengthPercent) {
        this(rgb, saturationPercent, opacityPercent, tintStrengthPercent, Optional.empty());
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

    /**
     * Returns the colour that the player picked: the donor swatch ({@link #swatch}) that the server
     * moved, else this colour. The swatch rule of the Edit tab tests it.
     */
    public LayerColour picked() {
        return swatch.map(picked ->
                        new LayerColour(
                                picked, saturationPercent, opacityPercent, tintStrengthPercent))
                .orElse(this);
    }

    /**
     * Returns this colour with the donor swatch that it came from.
     *
     * @param picked the swatch, {@code 0xRRGGBB}
     * @return the colour; it draws as this one
     * @throws IllegalArgumentException if the swatch is outside 0 to {@link #MAX_RGB}
     */
    LayerColour withSwatch(int picked) {
        return new LayerColour(
                rgb, saturationPercent, opacityPercent, tintStrengthPercent, Optional.of(picked));
    }

    /** Returns this colour as one that came from no donor swatch; it draws as this one. */
    LayerColour withoutSwatch() {
        return swatch.isEmpty()
                ? this
                : new LayerColour(rgb, saturationPercent, opacityPercent, tintStrengthPercent);
    }

    /** Returns true for {@link #UNSET}: the player did not colour the layer. */
    public boolean isUnset() {
        return equals(UNSET);
    }

    /**
     * Returns the colour after its saturation only: 0 % is its grey, 100 % the colour itself. The
     * first step of {@link #argb()} and the colour that {@link LayerTint#pack} shifts a layer to.
     *
     * @return the colour, {@code 0xRRGGBB}
     */
    public int saturatedRgb() {
        float saturation = saturationPercent / (float) MAX_PERCENT;
        return ARGB.srgbLerp(saturation, ARGB.greyscale(rgb), rgb);
    }

    /**
     * Returns the layer as one ARGB tint, for a render path that multiplies the painted texture by
     * it: {@link #argb(int)} with white, so a tint strength of 0 % leaves the texture as it is.
     * {@link #UNSET} gives {@code 0x00FFFFFF}.
     */
    public int argb() {
        return argb(MAX_RGB);
    }

    /**
     * Returns the layer as one ARGB tint, for a render path that multiplies a grey mask by it. The
     * saturation pulls the colour toward its grey ({@link #saturatedRgb()}), the tint strength
     * pulls the result toward the painted colour, which the mask has lost, and the opacity is the
     * alpha.
     *
     * @param paintedRgb the colour at a tint strength of 0 %, {@code 0xRRGGBB}: the one that the
     *     layer is painted in ({@link SpeciesProjection#paintedOf})
     */
    public int argb(int paintedRgb) {
        int tinted =
                ARGB.srgbLerp(
                        tintStrengthPercent / (float) MAX_PERCENT, paintedRgb, saturatedRgb());
        return ARGB.color(opacityPercent / (float) MAX_PERCENT, tinted);
    }
}
