package net.dumbcode.projectnublar.api.dinosaur;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.util.ARGB;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.Nullable;

/**
 * The pigment looks of one species: how an albino, a dark or any other rare animal is coloured. The
 * file is {@code assets/projectnublar/pigment/<species>.json}. A species with no file, or a skin or
 * a layer with no entry, has no pigment look. {@link PigmentTint} applies the table. Immutable.
 *
 * <p>A colour of the table is a list of three OKLab numbers, {@code [lightness, a, b]}.
 *
 * @param skins one entry per skin set and sex
 */
// A record in here reads no field but a constant and calls no method of the table itself: the first
// use of such a record would else load the table's codec before the codec of the record.
public record PigmentTable(List<Skin> skins) {
    /** The key of {@link Skin#looks} for an animal with vitiligo, which is no condition. */
    public static final String VITILIGO = "vitiligo";

    /** The most skins of a table, and the most layers of a skin. */
    public static final int MAX_ENTRIES = 64;

    /** The most parts of one layer. */
    public static final int MAX_PARTS = 32;

    /** The most roles of one skin. */
    public static final int MAX_ROLES = 512;

    private static final int MAX_CHANNEL = 255;
    private static final double FULL_TURN = 360;

    /** The file: the key {@code skins}. Every list, map and text has a limit. */
    public static final Codec<PigmentTable> CODEC =
            RecordCodecBuilder.<PigmentTable>create(instance ->
                            instance.group(
                                            Skin.CODEC
                                                    .sizeLimitedListOf(MAX_ENTRIES)
                                                    .fieldOf("skins")
                                                    .forGetter(PigmentTable::skins))
                                    .apply(instance, PigmentTable::new))
                    .validate(PigmentTable::withNoSkinTwice);

    /** Copies the list. */
    public PigmentTable {
        skins = List.copyOf(skins);
    }

    /**
     * Returns the entry of one skin.
     *
     * @param set the skin set id; {@link VariantLayer#OWN_SET} for the base set
     * @param sex the sex of the animal
     * @return the entry; empty when the table has none
     */
    public Optional<Skin> skin(String set, Gender sex) {
        for (Skin skin : skins) {
            if (skin.sex() == sex && skin.set().equals(set)) {
                return Optional.of(skin);
            }
        }
        return Optional.empty();
    }

    private DataResult<PigmentTable> withNoSkinTwice() {
        Set<String> seen = new HashSet<>();
        for (Skin skin : skins) {
            String name = skin.sex().getSerializedName() + " of the set \"" + skin.set() + "\"";
            if (!seen.add(name)) {
                return DataResult.error(() -> "Two entries for the " + name);
            }
        }
        return DataResult.success(this);
    }

    /**
     * The pigment looks of one skin.
     *
     * @param set the skin set id; {@link VariantLayer#OWN_SET} for the base set
     * @param sex the sex that the entry is for
     * @param layers the paints of each layer that takes a pigment look, by layer name
     * @param looks by the saved name of a {@link PigmentCondition}, or {@link #VITILIGO}: the
     *     middle colour that each role moves to; a role with no entry does not change
     * @param abundantLayers the pattern layers whose paint grows on an abundant animal
     * @param noPatch the layers that a white patch leaves alone, such as the eyes
     * @param limits what happens near white and black and outside sRGB
     */
    public record Skin(
            String set,
            Gender sex,
            Map<String, Layer> layers,
            Map<String, Map<String, OkLab>> looks,
            List<String> abundantLayers,
            List<String> noPatch,
            Limits limits) {
        /**
         * The colour that a role moves to. A look with a curve names the lightness before the
         * curve, which can lie past white or black.
         */
        private static final Codec<OkLab> LOOK_COLOUR = OkLab.codec(-1, 2);

        private static final Codec<List<String>> LAYER_NAMES =
                VariantLayer.ID.sizeLimitedListOf(MAX_ENTRIES);

        /**
         * The keys {@code set}, {@code sex}, {@code layers}, the optional {@code looks}, {@code
         * abundant_layers} and {@code no_patch}, and the keys of {@link Limits}.
         */
        public static final Codec<Skin> CODEC =
                RecordCodecBuilder.<Skin>create(instance ->
                                instance.group(
                                                VariantLayer.VARIANT_ID
                                                        .fieldOf("set")
                                                        .forGetter(Skin::set),
                                                Gender.CODEC.fieldOf("sex").forGetter(Skin::sex),
                                                ExtraCodecs.sizeLimitedMap(
                                                                Codec.unboundedMap(
                                                                        VariantLayer.ID,
                                                                        Layer.CODEC),
                                                                MAX_ENTRIES)
                                                        .fieldOf("layers")
                                                        .forGetter(Skin::layers),
                                                Codec.unboundedMap(
                                                                Limits.LOOK_ID,
                                                                ExtraCodecs.sizeLimitedMap(
                                                                        Codec.unboundedMap(
                                                                                VariantLayer.ID,
                                                                                LOOK_COLOUR),
                                                                        MAX_ROLES))
                                                        .optionalFieldOf("looks", Map.of())
                                                        .forGetter(Skin::looks),
                                                LAYER_NAMES
                                                        .optionalFieldOf(
                                                                "abundant_layers", List.of())
                                                        .forGetter(Skin::abundantLayers),
                                                LAYER_NAMES
                                                        .optionalFieldOf("no_patch", List.of())
                                                        .forGetter(Skin::noPatch),
                                                Limits.MAP_CODEC.forGetter(Skin::limits))
                                        .apply(instance, Skin::new))
                        .validate(Skin::withRoleLimit);

        /** Copies the maps and the lists. */
        public Skin {
            layers = Map.copyOf(layers);
            looks = Map.copyOf(looks);
            abundantLayers = List.copyOf(abundantLayers);
            noPatch = List.copyOf(noPatch);
        }

        /**
         * Returns the middle colour that a role moves to in a look.
         *
         * @param lookId the saved name of a condition, or {@link #VITILIGO}
         * @param role the role of a paint
         * @return the colour; null when the look does not change the role
         */
        public @Nullable OkLab colourOf(String lookId, String role) {
            Map<String, OkLab> look = looks.get(lookId);
            return look == null ? null : look.get(role);
        }

        private DataResult<Skin> withRoleLimit() {
            Set<String> roles = new HashSet<>();
            for (Layer layer : layers.values()) {
                roles.add(layer.own().role());
                for (Part part : layer.parts()) {
                    roles.add(part.paint().role());
                }
            }
            looks.values().forEach(look -> roles.addAll(look.keySet()));
            return roles.size() <= MAX_ROLES
                    ? DataResult.success(this)
                    : DataResult.error(
                            () -> "More than " + MAX_ROLES + " roles in a skin: " + roles.size());
        }
    }

    /**
     * One paint of a layer: texels that take one role, such as the black beside the orange of a
     * frill.
     *
     * @param role the name by which the looks of the skin move the paint
     * @param middle the middle colour of the painted texels
     */
    public record Paint(String role, OkLab middle) {
        /** The keys {@code role} and {@code middle}. */
        public static final MapCodec<Paint> MAP_CODEC =
                RecordCodecBuilder.mapCodec(instance ->
                        instance.group(
                                        VariantLayer.ID.fieldOf("role").forGetter(Paint::role),
                                        OkLab.codec(0, 1)
                                                .fieldOf("middle")
                                                .forGetter(Paint::middle))
                                .apply(instance, Paint::new));
    }

    /**
     * The paints of one layer.
     *
     * @param own the paint of every texel that no part takes
     * @param parts the further paints; the first one that fits a texel takes it
     */
    public record Layer(Paint own, List<Part> parts) {
        /** The keys of {@link Paint}, and the optional list {@code parts}. */
        public static final Codec<Layer> CODEC =
                RecordCodecBuilder.create(instance ->
                        instance.group(
                                        Paint.MAP_CODEC.forGetter(Layer::own),
                                        Part.CODEC
                                                .sizeLimitedListOf(MAX_PARTS)
                                                .optionalFieldOf("parts", List.of())
                                                .forGetter(Layer::parts))
                                .apply(instance, Layer::new));

        /** Copies the list. */
        public Layer {
            parts = List.copyOf(parts);
        }

        /** Returns every paint of the layer: its own at 0, then the parts in their order. */
        public List<Paint> paints() {
            List<Paint> paints = new ArrayList<>(parts.size() + 1);
            paints.add(own);
            for (Part part : parts) {
                paints.add(part.paint);
            }
            return List.copyOf(paints);
        }

        /**
         * Returns the place in {@link #paints} of the paint that a texel has.
         *
         * @param paintedArgb the texel as the artist painted it, before any recolour
         */
        public int paintOf(int paintedArgb) {
            if (parts.isEmpty()) {
                return 0;
            }
            OkLab colour = OkLab.of(paintedArgb);
            int nearest = nearest(colour);
            for (int part = 0; part < parts.size(); part++) {
                PaintTest test = parts.get(part).test;
                boolean fits =
                        switch (test) {
                            case Darkest(int channel) -> largestChannel(paintedArgb) <= channel;
                            case Lightest(int channel) -> smallestChannel(paintedArgb) >= channel;
                            case Hue hue -> hue.holds(colour.hueDegrees());
                            case Lightness(double from, double to) ->
                                    colour.lightness() >= from && colour.lightness() <= to;
                            case Nearest() -> nearest == part + 1;
                        };
                if (fits) {
                    return part + 1;
                }
            }
            return 0;
        }

        /** The closest of the own paint and the {@link Nearest} parts; the first one at a draw. */
        private int nearest(OkLab colour) {
            int closest = 0;
            double shortest = colour.distanceSquared(own.middle);
            for (int part = 0; part < parts.size(); part++) {
                if (parts.get(part).test instanceof Nearest) {
                    double distance = colour.distanceSquared(parts.get(part).paint.middle);
                    if (distance < shortest) {
                        shortest = distance;
                        closest = part + 1;
                    }
                }
            }
            return closest;
        }

        private static int largestChannel(int argb) {
            return Math.max(ARGB.red(argb), Math.max(ARGB.green(argb), ARGB.blue(argb)));
        }

        private static int smallestChannel(int argb) {
            return Math.min(ARGB.red(argb), Math.min(ARGB.green(argb), ARGB.blue(argb)));
        }
    }

    /**
     * One more paint of a layer.
     *
     * @param paint the role and the middle colour
     * @param test which painted texels it takes
     */
    public record Part(Paint paint, PaintTest test) {
        /** The keys of {@link Paint} and of one {@link PaintTest}. */
        public static final Codec<Part> CODEC =
                RecordCodecBuilder.create(instance ->
                        instance.group(
                                        Paint.MAP_CODEC.forGetter(Part::paint),
                                        TestKeys.MAP_CODEC.forGetter(Part::test))
                                .apply(instance, Part::new));
    }

    /** Which painted texels a part takes. */
    public sealed interface PaintTest {}

    /**
     * The dark texels, such as a pupil.
     *
     * @param channel the highest value of the red, green and blue of a texel, 0 to 255
     */
    public record Darkest(int channel) implements PaintTest {}

    /**
     * The light texels, such as the highlight of an eye.
     *
     * @param channel the lowest value of the red, green and blue of a texel, 0 to 255
     */
    public record Lightest(int channel) implements PaintTest {}

    /**
     * The texels of a range of OKLab hues. A range whose end is below its start goes through 0.
     *
     * @param from the first hue in degrees, inclusive
     * @param to the last hue in degrees, exclusive
     */
    public record Hue(double from, double to) implements PaintTest {
        private static final Codec<Hue> CODEC =
                Codec.doubleRange(0, FULL_TURN)
                        .listOf(2, 2)
                        .xmap(
                                ends -> new Hue(ends.get(0), ends.get(1)),
                                range -> List.of(range.from, range.to))
                        .validate(range ->
                                range.from == range.to
                                        ? DataResult.error(() -> "An empty range: " + range)
                                        : DataResult.success(range));

        private boolean holds(double degrees) {
            return from < to ? degrees >= from && degrees < to : degrees >= from || degrees < to;
        }
    }

    /**
     * The texels of a range of OKLab lightness.
     *
     * @param from the darkest, 0 to 1, inclusive
     * @param to the lightest, 0 to 1, inclusive
     */
    public record Lightness(double from, double to) implements PaintTest {
        private static final Codec<Lightness> CODEC =
                Codec.doubleRange(0, 1)
                        .listOf(2, 2)
                        .xmap(
                                ends -> new Lightness(ends.get(0), ends.get(1)),
                                range -> List.of(range.from, range.to))
                        .validate(range ->
                                range.from <= range.to
                                        ? DataResult.success(range)
                                        : DataResult.error(() -> "An empty range: " + range));
    }

    /**
     * The texels whose colour is closer to the middle colour of the part than to that of the layer
     * itself and of every other part with this test.
     */
    public record Nearest() implements PaintTest {}

    /** The five keys of a part's test in the file; exactly one of them stands there. */
    private record TestKeys(
            Optional<Integer> darkest,
            Optional<Integer> lightest,
            Optional<Hue> hue,
            Optional<Lightness> lightness,
            boolean nearest) {
        private static final Codec<Integer> CHANNEL = Codec.intRange(0, MAX_CHANNEL);

        private static final MapCodec<PaintTest> MAP_CODEC =
                RecordCodecBuilder.<TestKeys>mapCodec(instance ->
                                instance.group(
                                                CHANNEL.optionalFieldOf("darkest")
                                                        .forGetter(TestKeys::darkest),
                                                CHANNEL.optionalFieldOf("lightest")
                                                        .forGetter(TestKeys::lightest),
                                                Hue.CODEC
                                                        .optionalFieldOf("hue")
                                                        .forGetter(TestKeys::hue),
                                                Lightness.CODEC
                                                        .optionalFieldOf("lightness")
                                                        .forGetter(TestKeys::lightness),
                                                Codec.BOOL
                                                        .optionalFieldOf("nearest", false)
                                                        .forGetter(TestKeys::nearest))
                                        .apply(instance, TestKeys::new))
                        .flatXmap(TestKeys::test, test -> DataResult.success(of(test)));

        private DataResult<PaintTest> test() {
            List<PaintTest> tests = new ArrayList<>();
            darkest.ifPresent(channel -> tests.add(new Darkest(channel)));
            lightest.ifPresent(channel -> tests.add(new Lightest(channel)));
            hue.ifPresent(tests::add);
            lightness.ifPresent(tests::add);
            if (nearest) {
                tests.add(new Nearest());
            }
            return tests.size() == 1
                    ? DataResult.success(tests.getFirst())
                    : DataResult.error(() ->
                            "A part needs one test of darkest, lightest, hue, lightness and"
                                    + " nearest, but has "
                                    + tests.size());
        }

        private static TestKeys of(PaintTest test) {
            return new TestKeys(
                    test instanceof Darkest(int channel) ? Optional.of(channel) : Optional.empty(),
                    test instanceof Lightest(int channel) ? Optional.of(channel) : Optional.empty(),
                    test instanceof Hue hue ? Optional.of(hue) : Optional.empty(),
                    test instanceof Lightness range ? Optional.of(range) : Optional.empty(),
                    test instanceof Nearest);
        }
    }

    /** What a colour outside sRGB loses, so that a screen can show it. */
    public enum Gamut implements StringRepresentable {
        /** The lightness moves to the nearest that exists ({@link OkLab#fittedLightness}). */
        LIGHTNESS,
        /** The chroma shrinks ({@link OkLab#fittedChroma}). */
        CHROMA;

        /** The saved form: the lower-case name. */
        public static final EnumCodec<Gamut> CODEC = StringRepresentable.fromEnum(Gamut::values);

        private final String serializedName = name().toLowerCase(Locale.ROOT);

        @Override
        public String getSerializedName() {
            return serializedName;
        }
    }

    /**
     * What a skin does near white and black and outside sRGB.
     *
     * @param gamut the rule for a colour outside sRGB
     * @param curves the soft bends of the lightness, by the name of the look
     * @param straight the roles that no curve bends
     */
    public record Limits(Gamut gamut, Map<String, Curve> curves, List<String> straight) {
        /** The names of the looks: the conditions and {@link #VITILIGO}. */
        private static final Codec<String> LOOK_ID =
                VariantLayer.ID.validate(id ->
                        isLookId(id)
                                ? DataResult.success(id)
                                : DataResult.error(() -> "Not a pigment condition: " + id));

        /** The keys {@code gamut}, and the optional {@code curves} and {@code straight}. */
        public static final MapCodec<Limits> MAP_CODEC =
                RecordCodecBuilder.mapCodec(instance ->
                        instance.group(
                                        Gamut.CODEC.fieldOf("gamut").forGetter(Limits::gamut),
                                        Codec.unboundedMap(LOOK_ID, Curve.CODEC)
                                                .optionalFieldOf("curves", Map.of())
                                                .forGetter(Limits::curves),
                                        VariantLayer.ID
                                                .sizeLimitedListOf(MAX_ROLES)
                                                .optionalFieldOf("straight", List.of())
                                                .forGetter(Limits::straight))
                                .apply(instance, Limits::new));

        /** Copies the map and the list. */
        public Limits {
            curves = Map.copyOf(curves);
            straight = List.copyOf(straight);
        }

        /**
         * Returns the curve that bends a role in a look; {@link Curve#NONE} for a straight role.
         *
         * @param lookId the saved name of a condition, or {@link #VITILIGO}
         * @param role the role of a paint
         */
        public Curve curveOf(String lookId, String role) {
            return straight.contains(role) ? Curve.NONE : curves.getOrDefault(lookId, Curve.NONE);
        }

        private static boolean isLookId(String id) {
            if (id.equals(VITILIGO)) {
                return true;
            }
            for (PigmentCondition condition : PigmentCondition.values()) {
                if (condition != PigmentCondition.NORMAL
                        && condition.getSerializedName().equals(id)) {
                    return true;
                }
            }
            return false;
        }
    }

    /**
     * The soft bends of one look. They keep the shading of a white belly or a black back, which a
     * hard limit would make flat.
     *
     * @param white the bend near white; empty for none
     * @param black the bend near black; empty for none
     */
    public record Curve(Optional<Bend> white, Optional<Bend> black) {
        /** No bend. */
        public static final Curve NONE = new Curve(Optional.empty(), Optional.empty());

        /** The optional keys {@code white} and {@code black}. */
        public static final Codec<Curve> CODEC =
                RecordCodecBuilder.create(instance ->
                        instance.group(
                                        Bend.CODEC.optionalFieldOf("white").forGetter(Curve::white),
                                        Bend.CODEC.optionalFieldOf("black").forGetter(Curve::black))
                                .apply(instance, Curve::new));

        /**
         * Returns a lightness after the bends.
         *
         * @param lightness the lightness; it can lie past white or black
         * @param strength how much of the bend acts, 0 to 1
         */
        double bent(double lightness, double strength) {
            double result = lightness;
            if (white.isPresent()) {
                result -= strength * white.get().back(1 - result);
            }
            if (black.isPresent()) {
                result += strength * black.get().back(result);
            }
            return result;
        }
    }

    /**
     * One soft bend of the lightness near white or black.
     *
     * @param knee the distance from the end at which the bend starts
     * @param width how far a lightness still goes toward the end behind the knee
     */
    public record Bend(double knee, double width) {
        /** The list {@code [knee, width]}, each 0 to 1; the width is above 0. */
        public static final Codec<Bend> CODEC =
                Codec.doubleRange(0, 1)
                        .listOf(2, 2)
                        .xmap(
                                numbers -> new Bend(numbers.get(0), numbers.get(1)),
                                bend -> List.of(bend.knee, bend.width))
                        .validate(bend ->
                                bend.width > 0
                                        ? DataResult.success(bend)
                                        : DataResult.error(() -> "The width must be above 0"));

        /** How far a lightness moves back from the end at a distance from it. */
        private double back(double distance) {
            double over = Math.max(0, knee - distance);
            double widths = over / width;
            return over - over / Math.sqrt(1 + widths * widths);
        }
    }
}
