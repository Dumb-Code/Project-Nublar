package net.dumbcode.projectnublar.api.dinosaur;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import net.dumbcode.projectnublar.api.util.WholeNumber;
import net.minecraft.util.ARGB;
import net.minecraft.util.InclusiveRange;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.jetbrains.annotations.Nullable;

/**
 * One natural colour range of a colour layer: a hue range in degrees (0 to 359), a saturation and a
 * lightness range in percent (0 to 100), all HSL, and a weight. The hatch roll ({@link CloneRoll})
 * picks one palette of a layer by weight, then a hue, a saturation and a lightness inside its
 * ranges. A species lists its palettes under {@code look.palettes}, one {@link Layer} entry per
 * colour layer. Immutable.
 *
 * <p>A species' {@code look.colour_range} then moves the rolled colour toward or away from its
 * layer's centre ({@link Layer#centre}).
 *
 * <p>A range is a vanilla {@link InclusiveRange}: {@code [20, 40]} in a file, or one number for a
 * range of one value. A hue range does not wrap past 359: a red that crosses 0 is two palettes.
 *
 * @param hue the hue range, degrees, 0 to {@link #MAX_HUE}
 * @param saturation the HSL saturation range, percent, 0 to {@link #MAX_PERCENT}
 * @param lightness the HSL lightness range, percent, 0 to {@link #MAX_PERCENT}
 * @param weight how often the palette is picked against the layer's other palettes; 0 is never, and
 *     a species file with it fails ({@link SpeciesValidation})
 */
public record Palette(
        InclusiveRange<Integer> hue,
        InclusiveRange<Integer> saturation,
        InclusiveRange<Integer> lightness,
        int weight) {
    /** The largest hue, in degrees. */
    public static final int MAX_HUE = 359;

    /** The largest saturation or lightness, in percent. */
    public static final int MAX_PERCENT = 100;

    /** The weight of a palette whose entry names none (backlog F1.5: default 10). */
    public static final int DEFAULT_WEIGHT = 10;

    /**
     * The ranges of the Edit tab's Random colour button: any hue, saturation 20 to 35 and lightness
     * 26 to 38 (backlog F1.5), so a random roll never gives neon. Task 8b keeps every species
     * palette inside these ranges too.
     */
    public static final Palette NO_NEON =
            new Palette(
                    new InclusiveRange<>(0, MAX_HUE),
                    new InclusiveRange<>(20, 35),
                    new InclusiveRange<>(26, 38),
                    DEFAULT_WEIGHT);

    private static final int HUE_TURN = 360;

    /** The hue between two neighbouring primary and secondary colours. */
    private static final float DEGREES_PER_SECTOR = 60F;

    private static final float PERCENT = 100F;

    private static final Codec<InclusiveRange<Integer>> HUE_RANGE =
            InclusiveRange.codec(WholeNumber.CODEC, 0, MAX_HUE);
    private static final Codec<InclusiveRange<Integer>> PERCENT_RANGE =
            InclusiveRange.codec(WholeNumber.CODEC, 0, MAX_PERCENT);

    /**
     * The keys of one palette: {@code hue}, {@code saturation}, {@code lightness} and the optional
     * {@code weight}. A value out of range, a range whose start is above its end, a fraction or a
     * negative weight fails the decode.
     */
    public static final MapCodec<Palette> MAP_CODEC =
            RecordCodecBuilder.mapCodec(instance ->
                    instance.group(
                                    HUE_RANGE.fieldOf("hue").forGetter(Palette::hue),
                                    PERCENT_RANGE
                                            .fieldOf("saturation")
                                            .forGetter(Palette::saturation),
                                    PERCENT_RANGE
                                            .fieldOf("lightness")
                                            .forGetter(Palette::lightness),
                                    wholeNumberIn(0, Integer.MAX_VALUE)
                                            .optionalFieldOf("weight", DEFAULT_WEIGHT)
                                            .forGetter(Palette::weight))
                            .apply(instance, Palette::new));

    /** One palette as a JSON object. */
    public static final Codec<Palette> CODEC = MAP_CODEC.codec();

    /**
     * Checks the ranges and the weight.
     *
     * @throws NullPointerException if a range is null
     * @throws IllegalArgumentException if the hue is outside 0 to {@link #MAX_HUE}, a percent is
     *     outside 0 to {@link #MAX_PERCENT}, or the weight is below 0
     */
    public Palette {
        checkRange("hue", hue, MAX_HUE);
        checkRange("saturation", saturation, MAX_PERCENT);
        checkRange("lightness", lightness, MAX_PERCENT);
        if (weight < 0) {
            throw new IllegalArgumentException("weight must be 0 or more: " + weight);
        }
    }

    private static void checkRange(String name, InclusiveRange<Integer> range, int max) {
        Objects.requireNonNull(range, name);
        if (range.minInclusive() < 0 || range.maxInclusive() > max) {
            throw new IllegalArgumentException(name + " must be inside 0 to " + max + ": " + range);
        }
    }

    /** A whole number of a species file from {@code min} to {@code max}; else a decode error. */
    private static Codec<Integer> wholeNumberIn(int min, int max) {
        return WholeNumber.CODEC.validate(value ->
                value >= min && value <= max
                        ? DataResult.success(value)
                        : DataResult.error(
                                () -> "Not inside " + min + " to " + max + ": " + value));
    }

    /**
     * Rolls one colour inside this palette: a whole hue, saturation and lightness, each inside its
     * range.
     *
     * @param random the random source
     * @return the colour, at full saturation, opacity and tint strength ({@link LayerColour#of})
     */
    public LayerColour roll(RandomSource random) {
        return rollHsl(random).toColour();
    }

    /**
     * Rolls one colour as {@link #roll(RandomSource)} does, with the same draws, then scales its
     * distance from the layer's centre. The scaling runs on the rolled HSL values, so no step is
     * lost to the 8 bits of an RGB channel.
     *
     * @param random the random source
     * @param centre the centre of the palette's layer
     * @param colourRange the species' factor: 0 gives the centre, 1 the rolled colour itself
     * @return the colour, at full saturation, opacity and tint strength ({@link LayerColour#of})
     */
    LayerColour roll(RandomSource random, HslPoint centre, double colourRange) {
        return scaled(rollHsl(random), centre, colourRange).toColour();
    }

    private HslPoint rollHsl(RandomSource random) {
        int rolledHue = random.nextIntBetweenInclusive(hue.minInclusive(), hue.maxInclusive());
        int rolledSaturation =
                random.nextIntBetweenInclusive(
                        saturation.minInclusive(), saturation.maxInclusive());
        int rolledLightness =
                random.nextIntBetweenInclusive(lightness.minInclusive(), lightness.maxInclusive());
        return new HslPoint(rolledHue, rolledSaturation, rolledLightness);
    }

    /**
     * Moves a rolled colour toward or away from a centre: {@code centre + (rolled − centre) ×
     * colourRange} for each part. The hue goes the short way round the colour wheel; the saturation
     * and lightness stop at 0 and 100.
     *
     * @param rolled the rolled colour
     * @param centre the colour that a factor of 0 gives
     * @param colourRange the factor, 0 or more; 1 keeps the rolled colour
     * @return the moved colour
     */
    static HslPoint scaled(HslPoint rolled, HslPoint centre, double colourRange) {
        // Cast before the modulo: a double just below 360 would round up to a hue of 360.
        float hue = (float) Mth.rotLerp(colourRange, (double) centre.hue(), (double) rolled.hue());
        return new HslPoint(
                Mth.positiveModulo(hue, HUE_TURN),
                scaledPercent(rolled.saturation(), centre.saturation(), colourRange),
                scaledPercent(rolled.lightness(), centre.lightness(), colourRange));
    }

    /** Doubles, so that a factor of 1 gives back the rolled whole number exactly. */
    private static float scaledPercent(double rolled, double centre, double colourRange) {
        return (float) Math.clamp(Mth.lerp(colourRange, centre, rolled), 0.0, MAX_PERCENT);
    }

    /**
     * Picks one palette by weight: a palette of weight 0 is never picked.
     *
     * @param palettes the layer's palettes
     * @param random the random source
     * @return the palette; empty when the palettes weigh 0 in all
     */
    public static Optional<Palette> pick(List<Palette> palettes, RandomSource random) {
        long total = 0;
        for (Palette palette : palettes) {
            total += palette.weight();
        }
        if (total <= 0) {
            return Optional.empty();
        }
        // The total of int weights fits a long but not always an int, so draw in a double. The
        // target is below the total, so the loop always returns.
        long target = (long) (random.nextDouble() * total);
        for (Palette palette : palettes) {
            target -= palette.weight();
            if (target < 0) {
                return Optional.of(palette);
            }
        }
        throw new IllegalStateException("No palette picked of " + palettes);
    }

    /**
     * The RGB colour of an HSL one, through vanilla's HSV conversion ({@link Mth#hsvToRgb}): HSL
     * becomes HSV by value = L + S × min(L, 1 − L) and HSV saturation = 2 × (1 − L ÷ value).
     */
    static int rgbOf(float hueDegrees, float saturationPercent, float lightnessPercent) {
        float saturationFraction = saturationPercent / PERCENT;
        float lightnessFraction = lightnessPercent / PERCENT;
        float value =
                lightnessFraction
                        + saturationFraction * Math.min(lightnessFraction, 1 - lightnessFraction);
        float valueSaturation = value == 0 ? 0 : 2 * (1 - lightnessFraction / value);
        return Mth.hsvToRgb(hueDegrees / HUE_TURN, valueSaturation, value) & LayerColour.MAX_RGB;
    }

    /** The HSL form of an RGB colour, each part rounded to a whole degree or percent. */
    static Hsl hslOf(int rgb) {
        float red = ARGB.redFloat(rgb);
        float green = ARGB.greenFloat(rgb);
        float blue = ARGB.blueFloat(rgb);
        float max = Math.max(red, Math.max(green, blue));
        float min = Math.min(red, Math.min(green, blue));
        float chroma = max - min;
        float lightnessFraction = (max + min) / 2;
        float saturationFraction =
                chroma == 0 ? 0 : chroma / (1 - Math.abs(2 * lightnessFraction - 1));
        return new Hsl(
                Math.floorMod(Math.round(hueOf(red, green, blue, max, chroma)), HUE_TURN),
                Math.round(saturationFraction * PERCENT),
                Math.round(lightnessFraction * PERCENT));
    }

    /** The hue of a colour from its largest channel, before it is turned into 0 to 359. */
    private static float hueOf(float red, float green, float blue, float max, float chroma) {
        if (chroma == 0) {
            return 0;
        }
        if (max == red) {
            return DEGREES_PER_SECTOR * ((green - blue) / chroma);
        }
        if (max == green) {
            return DEGREES_PER_SECTOR * ((blue - red) / chroma + 2);
        }
        return DEGREES_PER_SECTOR * ((red - green) / chroma + 4);
    }

    /**
     * An HSL colour in whole numbers.
     *
     * @param hue degrees, 0 to 359
     * @param saturation percent
     * @param lightness percent
     */
    record Hsl(int hue, int saturation, int lightness) {}

    /**
     * An HSL colour with fractions: a roll, a scaled roll, or the centre of a layer.
     *
     * @param hue degrees, 0 to below 360
     * @param saturation percent, 0 to 100
     * @param lightness percent, 0 to 100
     */
    record HslPoint(float hue, float saturation, float lightness) {
        /** The colour at full saturation, opacity and tint strength. */
        LayerColour toColour() {
            return LayerColour.of(rgbOf(hue, saturation, lightness));
        }
    }

    /**
     * One entry of a species' {@code look.palettes} list: a colour layer of one variant, and either
     * its palettes or its HSL offset from another layer of the same variant (an outline layer). A
     * layer with no entry keeps the artist's colour. Immutable.
     *
     * <p>Each sex has its own art, so an entry can be for one sex only (D587): {@code sex} is
     * {@code male} or {@code female}, and an entry with no {@code sex} is for both. The hatch rolls
     * the entries of the rolled gender.
     *
     * <p>A species file gives one of {@code palettes} and {@code offset}, and an offset names a
     * layer of the same sex that has palettes. {@link SpeciesValidation} checks both rules. The
     * hatch roll does not fail on an entry that breaks them: it rolls an entry's palettes first,
     * and gives an offset layer a colour only when that layer has none yet and its source has one.
     *
     * <p>The optional {@code median} is the median saturation and lightness of the layer's texture
     * for the entry's sex (F1.5 Task 8c, D587): the recolour moves each texel of the layer by the
     * rolled colour minus this median, so the layer keeps its own light and dark detail. {@code
     * tools/palettes/draft_palettes.py} measures it with the palettes.
     *
     * @param key the variant and layer ({@code variant} left out for the animal's own set)
     * @param sex the sex whose animals use this entry; empty for both
     * @param palettes the layer's palettes; empty for an offset layer
     * @param offset the layer's offset from another layer; empty for a layer with palettes
     * @param median the median saturation and lightness of the layer's texture; empty in an entry
     *     that names none
     */
    public record Layer(
            VariantLayer key,
            Optional<Gender> sex,
            List<Palette> palettes,
            Optional<Offset> offset,
            Optional<Median> median) {
        /**
         * The keys of one entry: {@code variant}, {@code layer}, {@code sex}, {@code palettes},
         * {@code offset}, {@code median}.
         */
        public static final MapCodec<Layer> MAP_CODEC =
                RecordCodecBuilder.mapCodec(instance ->
                        instance.group(
                                        VariantLayer.MAP_CODEC.forGetter(Layer::key),
                                        Gender.CODEC.optionalFieldOf("sex").forGetter(Layer::sex),
                                        Palette.CODEC
                                                .listOf()
                                                .optionalFieldOf("palettes", List.of())
                                                .forGetter(Layer::palettes),
                                        Offset.CODEC
                                                .optionalFieldOf("offset")
                                                .forGetter(Layer::offset),
                                        Median.CODEC
                                                .optionalFieldOf("median")
                                                .forGetter(Layer::median))
                                .apply(instance, Layer::new));

        /** One entry as a JSON object. */
        public static final Codec<Layer> CODEC = MAP_CODEC.codec();

        /**
         * Checks the components and copies the palettes.
         *
         * @throws NullPointerException if a component or a palette is null
         */
        public Layer {
            Objects.requireNonNull(key, "key");
            Objects.requireNonNull(sex, "sex");
            palettes = List.copyOf(palettes);
            Objects.requireNonNull(offset, "offset");
            Objects.requireNonNull(median, "median");
        }

        /**
         * An entry of one sex, or of both, that names no median.
         *
         * @throws NullPointerException if a component or a palette is null
         */
        public Layer(
                VariantLayer key,
                Optional<Gender> sex,
                List<Palette> palettes,
                Optional<Offset> offset) {
            this(key, sex, palettes, offset, Optional.empty());
        }

        /**
         * An entry for both sexes that names no median.
         *
         * @throws NullPointerException if a component or a palette is null
         */
        public Layer(VariantLayer key, List<Palette> palettes, Optional<Offset> offset) {
            this(key, Optional.empty(), palettes, offset);
        }

        /**
         * Whether the animals of one sex use this entry.
         *
         * @param gender the animal's gender
         * @return true for an entry of that sex or of both
         */
        public boolean isFor(Gender gender) {
            return sex.orElse(gender) == gender;
        }

        /**
         * Returns this entry with each palette one time: of the palettes with equal hue, saturation
         * and lightness ranges, the first stays with its own weight. The species load calls it, so
         * a loaded layer has no repeat.
         *
         * @return the entry without the repeats; this entry itself when it has none
         */
        public Layer withoutRepeats() {
            Set<List<InclusiveRange<Integer>>> seen = new HashSet<>();
            List<Palette> first = new ArrayList<>(palettes.size());
            for (Palette palette : palettes) {
                if (seen.add(List.of(palette.hue(), palette.saturation(), palette.lightness()))) {
                    first.add(palette);
                }
            }
            return first.size() == palettes.size()
                    ? this
                    : new Layer(key, sex, first, offset, median);
        }

        /**
         * The colour that the species' {@code colour_range} scales this layer's rolls from. Its hue
         * is the middle of the hue ranges of the layer's heaviest palettes, also when those ranges
         * meet across 0 (a technical default: a median has no hue). Its saturation and lightness
         * are the layer's {@link #median()}; without one, the middle of the same palettes' ranges.
         *
         * @return the centre
         * @throws IllegalStateException if the layer has no palettes
         */
        HslPoint centre() {
            List<Palette> heaviest = heaviest();
            Median middle =
                    median.orElseGet(() ->
                            new Median(
                                    middleOf(heaviest, Palette::saturation),
                                    middleOf(heaviest, Palette::lightness)));
            return new HslPoint(middleHue(heaviest), middle.saturation(), middle.lightness());
        }

        /**
         * The colour that this layer is painted in, as one colour (D924): its centre, and for an
         * offset layer, which has no palettes, its offset on the centre of the layer that it
         * follows. A layer that nobody coloured shows it. The species sync sends it to the clients
         * ({@link SpeciesProjection#paintedOf}).
         *
         * @param source the entry that an offset layer follows ({@link Offset#source}); not read
         *     for a layer with palettes
         * @return the colour, {@code 0xRRGGBB}
         * @throws IllegalArgumentException if the layer has no palettes, and no offset from a
         *     source that has palettes
         */
        public int paintedRgb(@Nullable Layer source) {
            if (!palettes.isEmpty()) {
                return centre().toColour().rgb();
            }
            if (offset.isEmpty() || source == null || source.palettes.isEmpty()) {
                throw new IllegalArgumentException("No palettes and no source with them: " + key);
            }
            return offset.orElseThrow().apply(source.centre().toColour()).rgb();
        }

        /** The palettes of the largest weight: at least one. */
        private List<Palette> heaviest() {
            int largest =
                    palettes.stream()
                            .mapToInt(Palette::weight)
                            .max()
                            .orElseThrow(() -> new IllegalStateException("No palettes: " + key));
            return palettes.stream().filter(palette -> palette.weight() == largest).toList();
        }

        /** The middle between the lowest and the highest value of one percent range. */
        private static float middleOf(
                List<Palette> palettes, Function<Palette, InclusiveRange<Integer>> part) {
            int low = MAX_PERCENT;
            int high = 0;
            for (Palette palette : palettes) {
                InclusiveRange<Integer> range = part.apply(palette);
                low = Math.min(low, range.minInclusive());
                high = Math.max(high, range.maxInclusive());
            }
            return (low + high) / 2F;
        }

        /**
         * The middle of the hue ranges, whatever their order: opposite the middle of the widest arc
         * of the colour wheel that no range covers. So 350 to 359 and 0 to 10 have their middle at
         * 0, not at 180.
         */
        private static float middleHue(List<Palette> palettes) {
            List<Palette> byStart = new ArrayList<>(palettes);
            byStart.sort(Comparator.comparingInt(palette -> palette.hue().minInclusive()));

            // The highest covered hue, one turn back: the first gap is the one across 0.
            int covered = -HUE_TURN;
            for (Palette palette : byStart) {
                covered = Math.max(covered, palette.hue().maxInclusive() - HUE_TURN);
            }
            int widestGap = 0;
            float gapMiddle = 0;
            for (Palette palette : byStart) {
                int start = palette.hue().minInclusive();
                if (start - covered > widestGap) {
                    widestGap = start - covered;
                    gapMiddle = (start + covered) / 2F;
                }
                covered = Math.max(covered, palette.hue().maxInclusive());
            }
            return Mth.positiveModulo(gapMiddle + HUE_TURN / 2F, HUE_TURN);
        }
    }

    /**
     * An HSL offset from another layer of the same variant: the outline of a layer follows that
     * layer's colour. The hue turns round the colour wheel; the saturation and lightness stop at 0
     * and 100. Immutable.
     *
     * @param from the name of the layer that this one follows
     * @param hue the hue offset, degrees, −{@link #MAX_HUE_OFFSET} to {@link #MAX_HUE_OFFSET}
     * @param saturation the saturation offset, percent points, −100 to 100
     * @param lightness the lightness offset, percent points, −100 to 100
     */
    public record Offset(String from, int hue, int saturation, int lightness) {
        /** The largest hue offset either way: half a turn reaches every hue. */
        public static final int MAX_HUE_OFFSET = 180;

        /**
         * The keys of an offset: {@code from}, {@code hue}, {@code saturation}, {@code lightness}.
         */
        public static final MapCodec<Offset> MAP_CODEC =
                RecordCodecBuilder.mapCodec(instance ->
                        instance.group(
                                        VariantLayer.ID.fieldOf("from").forGetter(Offset::from),
                                        wholeNumberIn(-MAX_HUE_OFFSET, MAX_HUE_OFFSET)
                                                .fieldOf("hue")
                                                .forGetter(Offset::hue),
                                        wholeNumberIn(-MAX_PERCENT, MAX_PERCENT)
                                                .fieldOf("saturation")
                                                .forGetter(Offset::saturation),
                                        wholeNumberIn(-MAX_PERCENT, MAX_PERCENT)
                                                .fieldOf("lightness")
                                                .forGetter(Offset::lightness))
                                .apply(instance, Offset::new));

        /** An offset as a JSON object. */
        public static final Codec<Offset> CODEC = MAP_CODEC.codec();

        /**
         * Checks the layer name and the offsets.
         *
         * @throws NullPointerException if {@code from} is null
         * @throws IllegalArgumentException if {@code from} is empty or too long, or an offset is
         *     out of range
         */
        public Offset {
            VariantLayer.checkId("from", from);
            checkOffset("hue", hue, MAX_HUE_OFFSET);
            checkOffset("saturation", saturation, MAX_PERCENT);
            checkOffset("lightness", lightness, MAX_PERCENT);
        }

        private static void checkOffset(String name, int value, int max) {
            if (value < -max || value > max) {
                throw new IllegalArgumentException(
                        name + " offset must be −" + max + " to " + max + ": " + value);
            }
        }

        /**
         * Returns the layer that an offset layer follows: the layer {@link #from()} of the offset
         * layer's own variant.
         *
         * @param layer the offset layer's key
         * @return the source layer's key
         */
        public VariantLayer source(VariantLayer layer) {
            return new VariantLayer(layer.variant(), from);
        }

        /**
         * Returns the colour of the offset layer: the source colour moved by this offset in HSL. It
         * keeps the source's saturation, opacity and tint strength.
         *
         * @param source the source layer's colour
         * @return the offset layer's colour
         */
        public LayerColour apply(LayerColour source) {
            Hsl hsl = hslOf(source.rgb());
            int rgb =
                    rgbOf(
                            Math.floorMod(hsl.hue() + hue, HUE_TURN),
                            Math.clamp(hsl.saturation() + saturation, 0, MAX_PERCENT),
                            Math.clamp(hsl.lightness() + lightness, 0, MAX_PERCENT));
            return new LayerColour(
                    rgb,
                    source.saturationPercent(),
                    source.opacityPercent(),
                    source.tintStrengthPercent());
        }
    }

    /**
     * The median HSL saturation and lightness of a layer's texture, in percent: the texels that
     * draw (alpha 0.1 and up, on a face of the sex's model), measured without rounding each texel.
     * Immutable.
     *
     * @param saturation the median saturation, percent, 0 to {@link #MAX_PERCENT}
     * @param lightness the median lightness, percent, 0 to {@link #MAX_PERCENT}
     */
    public record Median(float saturation, float lightness) {
        private static final Codec<Float> PERCENT_VALUE = Codec.floatRange(0F, MAX_PERCENT);

        /** The keys of a median: {@code saturation} and {@code lightness}. */
        public static final MapCodec<Median> MAP_CODEC =
                RecordCodecBuilder.mapCodec(instance ->
                        instance.group(
                                        PERCENT_VALUE
                                                .fieldOf("saturation")
                                                .forGetter(Median::saturation),
                                        PERCENT_VALUE
                                                .fieldOf("lightness")
                                                .forGetter(Median::lightness))
                                .apply(instance, Median::new));

        /** A median as a JSON object. */
        public static final Codec<Median> CODEC = MAP_CODEC.codec();

        /**
         * Checks the ranges.
         *
         * @throws IllegalArgumentException if a value is outside 0 to {@link #MAX_PERCENT} or is
         *     not a number
         */
        public Median {
            checkPercent("saturation", saturation);
            checkPercent("lightness", lightness);
        }

        private static void checkPercent(String name, float value) {
            if (!(value >= 0 && value <= MAX_PERCENT)) {
                throw new IllegalArgumentException(
                        name + " must be 0 to " + MAX_PERCENT + ": " + value);
            }
        }
    }
}
