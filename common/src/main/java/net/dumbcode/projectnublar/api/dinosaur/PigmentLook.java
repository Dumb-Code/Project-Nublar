package net.dumbcode.projectnublar.api.dinosaur;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import net.minecraft.util.ExtraCodecs;

/**
 * The rolled part of an animal's pigment look: how strong its conditions are and where its patches
 * lie, so two albinos and two piebald animals differ. The genes ({@link PigmentGenes}) say which
 * conditions show. The hatch rolls these values once, and vitiligo comes later at most once. A
 * young never inherits them. Immutable.
 *
 * @param main what the conditions of the genome need; of a chimera those of its main half
 * @param vitiligo the white that spreads over a grown animal; empty for none
 * @param chimera the second half of a chimera; empty for every other animal
 */
public record PigmentLook(HalfLook main, Optional<Vitiligo> vitiligo, Optional<Chimera> chimera) {
    /** The most seeds of a patch pattern. */
    public static final int MAX_SEEDS = 255;

    /** The steps in which vitiligo spreads; each one makes a new skin. */
    public static final int VITILIGO_STEPS = 16;

    /** The largest angle of a chimera's slanted split: a full turn. */
    public static final double MAX_ANGLE_DEGREES = 360;

    /** Nothing rolled: an animal that has not hatched, or one with an older save. */
    public static final PigmentLook NONE =
            new PigmentLook(HalfLook.NONE, Optional.empty(), Optional.empty());

    /**
     * The saved form; a missing key reads as the value of {@link #NONE}, which is not written. A
     * number outside its bound fails the decode. A piebald, vitiligo or chimera record with a
     * pattern, split or eye name that is not known reads as none.
     */
    public static final Codec<PigmentLook> CODEC =
            RecordCodecBuilder.create(instance ->
                    instance.group(
                                    HalfLook.CODEC
                                            .optionalFieldOf("main", HalfLook.NONE)
                                            .forGetter(PigmentLook::main),
                                    Vitiligo.CODEC
                                            .optionalFieldOf("vitiligo", Optional.empty())
                                            .forGetter(PigmentLook::vitiligo),
                                    Chimera.CODEC
                                            .optionalFieldOf("chimera", Optional.empty())
                                            .forGetter(PigmentLook::chimera))
                            .apply(instance, PigmentLook::new));

    /**
     * Checks the components.
     *
     * @throws NullPointerException if a component is null
     */
    public PigmentLook {
        Objects.requireNonNull(main, "main");
        Objects.requireNonNull(vitiligo, "vitiligo");
        Objects.requireNonNull(chimera, "chimera");
    }

    /**
     * Returns how far the vitiligo of the animal has spread: the share of its spread time that has
     * passed, cut at its stop point, in {@link #VITILIGO_STEPS} steps. Both sides get the same step
     * from the same clock. It allocates nothing: a client asks it in each frame.
     *
     * @param growthClockNow the growth clock now ({@link GrowthClock#now})
     * @return 0 before the start and for an animal with no vitiligo, up to {@link #VITILIGO_STEPS}
     *     for a full spread
     */
    public int vitiligoStep(long growthClockNow) {
        // No map(): its lambda and its boxed result would be new objects in each frame.
        if (vitiligo.isEmpty()) {
            return 0;
        }
        Vitiligo spread = vitiligo.get();
        if (growthClockNow <= spread.startTick()) {
            return 0;
        }
        double passed = ((double) growthClockNow - spread.startTick()) / spread.spreadTicks();
        return (int) (Math.min(passed, spread.stopPoint()) * VITILIGO_STEPS);
    }

    /**
     * What one half of a body needs for its own conditions. An animal has one for its main half,
     * and a chimera a second one. Immutable.
     *
     * @param strength how far a condition moves the colours toward its own, 0 to 1
     * @param patchSeed places the patches: another seed gives another layout
     * @param piebald the white patches; empty for a half that shows no piebald
     * @param abundantGrowth how far the dark patterns spread in a half that shows abundant, 0 to 1
     */
    public record HalfLook(
            double strength, long patchSeed, Optional<Piebald> piebald, double abundantGrowth) {
        /** Nothing rolled. */
        public static final HalfLook NONE = new HalfLook(0, 0, Optional.empty(), 0);

        /** The saved form; a missing key reads as the value of {@link #NONE}. */
        static final Codec<HalfLook> CODEC =
                RecordCodecBuilder.create(instance ->
                        instance.group(
                                        Bounds.SHARE
                                                .optionalFieldOf("strength", 0.0)
                                                .forGetter(HalfLook::strength),
                                        Codec.LONG
                                                .optionalFieldOf("patchSeed", 0L)
                                                .forGetter(HalfLook::patchSeed),
                                        Piebald.CODEC
                                                .optionalFieldOf("piebald", Optional.empty())
                                                .forGetter(HalfLook::piebald),
                                        Bounds.SHARE
                                                .optionalFieldOf("abundantGrowth", 0.0)
                                                .forGetter(HalfLook::abundantGrowth))
                                .apply(instance, HalfLook::new));

        /**
         * Checks the components.
         *
         * @throws NullPointerException if {@code piebald} is null
         * @throws IllegalArgumentException if the strength or the growth is outside 0 to 1
         */
        public HalfLook {
            Bounds.checkShare("strength", strength);
            Objects.requireNonNull(piebald, "piebald");
            Bounds.checkShare("abundantGrowth", abundantGrowth);
        }
    }

    /**
     * The white patches of a piebald half. Immutable.
     *
     * @param pattern the shape of the patches
     * @param seeds how many points the pattern grows from, 0 to {@link #MAX_SEEDS}
     * @param coverage the share of the body that is white, 0 to 1
     */
    public record Piebald(PiebaldPattern pattern, int seeds, double coverage) {
        /**
         * The saved form; a pattern name that is not known reads as empty. Only a value that is
         * there can be written: {@link HalfLook} leaves the key out for an empty one.
         */
        private static final Codec<Optional<Piebald>> CODEC =
                RecordCodecBuilder.create(instance ->
                        instance.group(
                                        PiebaldPattern.CODEC
                                                .lenientOptionalFieldOf("pattern")
                                                .forGetter(saved -> saved.map(Piebald::pattern)),
                                        Bounds.SEEDS
                                                .fieldOf("seeds")
                                                .forGetter(saved -> saved.orElseThrow().seeds()),
                                        Bounds.SHARE
                                                .fieldOf("coverage")
                                                .forGetter(saved -> saved.orElseThrow().coverage()))
                                .apply(
                                        instance,
                                        (pattern, seeds, coverage) ->
                                                pattern.map(known ->
                                                        new Piebald(known, seeds, coverage))));

        /**
         * Checks the components.
         *
         * @throws NullPointerException if {@code pattern} is null
         * @throws IllegalArgumentException if a number is outside its bound
         */
        public Piebald {
            Objects.requireNonNull(pattern, "pattern");
            Bounds.checkSeeds(seeds);
            Bounds.checkShare("coverage", coverage);
        }
    }

    /**
     * The vitiligo of a grown animal: white that spreads over it in some days. Immutable.
     *
     * @param pattern the shape of the white
     * @param startTick the value of the growth clock ({@link GrowthClock#now}) at which it started
     * @param seeds how many points the pattern grows from, 0 to {@link #MAX_SEEDS}
     * @param coverage the share of the body that is white after a full spread, 0 to 1
     * @param spreadTicks how long a full spread takes, in ticks of the growth clock; 1 or more
     * @param stopPoint the share of the full spread at which it stops, 0 to 1; 1 never stops early
     */
    public record Vitiligo(
            VitiligoPattern pattern,
            long startTick,
            int seeds,
            double coverage,
            int spreadTicks,
            double stopPoint) {
        /** The saved form, by the rules of {@link Piebald#CODEC}. */
        private static final Codec<Optional<Vitiligo>> CODEC =
                RecordCodecBuilder.create(instance ->
                        instance.group(
                                        VitiligoPattern.CODEC
                                                .lenientOptionalFieldOf("pattern")
                                                .forGetter(saved -> saved.map(Vitiligo::pattern)),
                                        Codec.LONG
                                                .fieldOf("startTick")
                                                .forGetter(
                                                        saved -> saved.orElseThrow().startTick()),
                                        Bounds.SEEDS
                                                .fieldOf("seeds")
                                                .forGetter(saved -> saved.orElseThrow().seeds()),
                                        Bounds.SHARE
                                                .fieldOf("coverage")
                                                .forGetter(saved -> saved.orElseThrow().coverage()),
                                        ExtraCodecs.POSITIVE_INT
                                                .fieldOf("spreadTicks")
                                                .forGetter(
                                                        saved -> saved.orElseThrow().spreadTicks()),
                                        Bounds.SHARE
                                                .fieldOf("stopPoint")
                                                .forGetter(
                                                        saved -> saved.orElseThrow().stopPoint()))
                                .apply(
                                        instance,
                                        (pattern,
                                                startTick,
                                                seeds,
                                                coverage,
                                                spreadTicks,
                                                stopPoint) ->
                                                pattern.map(known ->
                                                        new Vitiligo(
                                                                known,
                                                                startTick,
                                                                seeds,
                                                                coverage,
                                                                spreadTicks,
                                                                stopPoint))));

        /**
         * Checks the components.
         *
         * @throws NullPointerException if {@code pattern} is null
         * @throws IllegalArgumentException if a number is outside its bound
         */
        public Vitiligo {
            Objects.requireNonNull(pattern, "pattern");
            Bounds.checkSeeds(seeds);
            Bounds.checkShare("coverage", coverage);
            if (spreadTicks < 1) {
                throw new IllegalArgumentException("spreadTicks must be 1 or more: " + spreadTicks);
            }
            Bounds.checkShare("stopPoint", stopPoint);
        }
    }

    /**
     * The second half of a chimera: its own colours, its own pigment genes and its own rolled look.
     * It changes only how the animal looks: a chimera passes on the genes of its main half.
     * Immutable.
     *
     * @param colours the colour of each layer of the second half, by variant and name; at most
     *     {@link DinoData#MAX_LAYER_COLOURS}, never an unset colour
     * @param genes the pigment genes of the second half
     * @param look what the conditions of the second half need
     * @param split how the two halves divide the body
     * @param angleDegrees the angle of a slanted split, 0 to {@link #MAX_ANGLE_DEGREES}
     * @param eyeColour the eye colour of the second half, {@code 0xRRGGBB}
     * @param eye which eye has that colour
     */
    public record Chimera(
            Map<VariantLayer, LayerColour> colours,
            PigmentGenes genes,
            HalfLook look,
            ChimeraSplit split,
            double angleDegrees,
            int eyeColour,
            EyeSide eye) {
        /**
         * The saved form, by the rules of {@link Piebald#CODEC}; a split or an eye that is not
         * known reads as empty.
         */
        private static final Codec<Optional<Chimera>> CODEC =
                RecordCodecBuilder.create(instance ->
                        instance.group(
                                        LayerColours.CODEC
                                                .optionalFieldOf("colours", Map.of())
                                                .forGetter(saved -> saved.orElseThrow().colours()),
                                        PigmentGenes.CODEC
                                                .optionalFieldOf("genes", PigmentGenes.NORMAL)
                                                .forGetter(saved -> saved.orElseThrow().genes()),
                                        HalfLook.CODEC
                                                .optionalFieldOf("look", HalfLook.NONE)
                                                .forGetter(saved -> saved.orElseThrow().look()),
                                        ChimeraSplit.CODEC
                                                .lenientOptionalFieldOf("split")
                                                .forGetter(saved -> saved.map(Chimera::split)),
                                        Codec.doubleRange(0, MAX_ANGLE_DEGREES)
                                                .optionalFieldOf("angleDegrees", 0.0)
                                                .forGetter(saved ->
                                                        saved.orElseThrow().angleDegrees()),
                                        Codec.intRange(0, LayerColour.MAX_RGB)
                                                .fieldOf("eyeColour")
                                                .forGetter(
                                                        saved -> saved.orElseThrow().eyeColour()),
                                        EyeSide.CODEC
                                                .lenientOptionalFieldOf("eye")
                                                .forGetter(saved -> saved.map(Chimera::eye)))
                                .apply(instance, Chimera::ofSaved));

        /**
         * Copies the colours without the unset ones and checks the components.
         *
         * @throws NullPointerException if a component, a key or a colour is null
         * @throws IllegalArgumentException if there are too many colours or a number is outside its
         *     bound
         */
        public Chimera {
            colours = LayerColours.checked(colours);
            Objects.requireNonNull(genes, "genes");
            Objects.requireNonNull(look, "look");
            Objects.requireNonNull(split, "split");
            Bounds.checkRange("angleDegrees", angleDegrees, MAX_ANGLE_DEGREES);
            Bounds.checkRange("eyeColour", eyeColour, LayerColour.MAX_RGB);
            Objects.requireNonNull(eye, "eye");
        }

        private static Optional<Chimera> ofSaved(
                Map<VariantLayer, LayerColour> colours,
                PigmentGenes genes,
                HalfLook look,
                Optional<ChimeraSplit> split,
                double angleDegrees,
                int eyeColour,
                Optional<EyeSide> eye) {
            if (split.isEmpty() || eye.isEmpty()) {
                return Optional.empty();
            }
            return Optional.of(
                    new Chimera(
                            colours, genes, look, split.get(), angleDegrees, eyeColour, eye.get()));
        }
    }

    /**
     * The bounds of the saved numbers. They have a class of their own, and it names no other class
     * of the mod: {@link PigmentLook} and its records are loaded in any order, and each needs these
     * while it loads.
     */
    static final class Bounds {
        /** A number of 0 to 1. */
        static final Codec<Double> SHARE = Codec.doubleRange(0, 1);

        /** A seed count. */
        static final Codec<Integer> SEEDS = Codec.intRange(0, MAX_SEEDS);

        private Bounds() {
            throw new AssertionError("No Bounds instances");
        }

        /**
         * Checks a number of 0 to 1 as {@link #SHARE} does on save.
         *
         * @param what the number's name, for the message
         * @param value the number
         * @throws IllegalArgumentException if {@code value} is outside 0 to 1 or not a number
         */
        static void checkShare(String what, double value) {
            checkRange(what, value, 1);
        }

        /**
         * Checks a seed count as {@link #SEEDS} does on save.
         *
         * @param seeds the count
         * @throws IllegalArgumentException if {@code seeds} is outside 0 to {@link #MAX_SEEDS}
         */
        static void checkSeeds(int seeds) {
            checkRange("seeds", seeds, MAX_SEEDS);
        }

        private static void checkRange(String what, double value, double max) {
            // Double.compare, as the range codecs do: it also refuses a value that is not a number.
            if (Double.compare(value, 0) < 0 || Double.compare(value, max) > 0) {
                throw new IllegalArgumentException(what + " must be 0 to " + max + ": " + value);
            }
        }
    }
}
