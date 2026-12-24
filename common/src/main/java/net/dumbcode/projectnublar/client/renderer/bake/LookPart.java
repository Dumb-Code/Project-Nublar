package net.dumbcode.projectnublar.client.renderer.bake;

import java.util.List;
import java.util.Objects;
import net.dumbcode.projectnublar.client.renderer.mask.PatchKind;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/**
 * What changes the pixels of a skin beside its layers: the pigment look of the animal and its
 * chroma factor. A value that changes no pixel is left out, so two albinos of one strength share a
 * skin whatever their patch seeds are. Immutable.
 *
 * @param chromaFactor how strong the colours are against the painted ones; 1 for no change
 * @param table the pigment table entry of the skin that the animal wears, or null when the recolour
 *     reads no table. A layer of another skin set names its own entry ({@link BakeLayer#coloursOf})
 * @param eyesClosed true for closed eyes that the bake draws: only an animal that shows a condition
 *     has them in its skin
 * @param main the pigment look of the body, or of the main half of a chimera
 * @param second the second half of a chimera, or null for any other animal
 * @param darkensWhole which rule darkens the carcass of the animal. True: every layer gets darker
 *     and duller, after its pigment look. False: only a layer with no saved colour gets darker,
 *     because the genome of the carcass has darker colours. A living animal has it only when it
 *     shows a condition. One with vitiligo and a chimera with no condition get it when their
 *     carcass starts to darken, so a vitiligo that does not show yet needs no skin of its own
 */
public record LookPart(
        double chromaFactor,
        @Nullable TableEntry table,
        boolean eyesClosed,
        HalfPart main,
        @Nullable SecondPart second,
        boolean darkensWhole) {
    /** The steps of the strength of a pigment look, from none to full. */
    public static final int STRENGTH_STEPS = 32;

    /** The part of an animal with no pigment look and the painted strength of its colours. */
    public static final LookPart PLAIN = new LookPart(1, null, false, HalfPart.NONE, null);

    /** Checks that the main half is there. */
    public LookPart {
        Objects.requireNonNull(main, "main");
    }

    /**
     * Creates the part of an animal whose carcass has darker colours in its genome.
     *
     * @param chromaFactor how strong the colours are against the painted ones
     * @param table the pigment table entry, or null
     * @param eyesClosed true for closed eyes that the bake draws
     * @param main the pigment look of the body
     * @param second the second half of a chimera, or null
     */
    public LookPart(
            double chromaFactor,
            @Nullable TableEntry table,
            boolean eyesClosed,
            HalfPart main,
            @Nullable SecondPart second) {
        this(chromaFactor, table, eyesClosed, main, second, false);
    }

    /**
     * Returns the step of a strength. The key holds the step, and the tint is built from {@link
     * #strengthOf} of it, so animals with equal keys have equal pixels.
     *
     * @param strength the rolled strength, 0 to 1
     * @return the nearest step, 0 to {@link #STRENGTH_STEPS}
     */
    public static int strengthStep(double strength) {
        return Mth.clamp((int) Math.round(strength * STRENGTH_STEPS), 0, STRENGTH_STEPS);
    }

    /**
     * Returns the strength that the tint takes for a step.
     *
     * @param step a value of {@link #strengthStep}
     * @return the strength, 0 to 1
     */
    public static double strengthOf(int step) {
        return step / (double) STRENGTH_STEPS;
    }

    /**
     * The entry of a pigment table that the recolour of the animal reads.
     *
     * @param species the species
     * @param set the id of the skin set; empty for the base set
     * @param male true for the entry of the male
     */
    public record TableEntry(Identifier species, String set, boolean male) {
        /** Checks that the names are there. */
        public TableEntry {
            Objects.requireNonNull(species, "species");
            Objects.requireNonNull(set, "set");
        }
    }

    /**
     * The pigment look of one half of a body, or of a whole one.
     *
     * @param conditions the saved names of the conditions that show, in gene order; copied
     * @param strengthStep the strength as a value of {@link #strengthStep}
     * @param patch the patches that lie on this half, or null for none
     * @param growth how far the pattern layers grow (abundant), or null when they do not
     */
    public record HalfPart(
            List<String> conditions,
            int strengthStep,
            @Nullable Patch patch,
            @Nullable Growth growth) {
        /** A half with no pigment look. */
        public static final HalfPart NONE = new HalfPart(List.of(), 0, null, null);

        /**
         * Checks the half.
         *
         * @throws IllegalArgumentException if the strength is no step
         */
        public HalfPart {
            conditions = List.copyOf(conditions);
            if (strengthStep < 0 || strengthStep > STRENGTH_STEPS) {
                throw new IllegalArgumentException("Not a step of the strength: " + strengthStep);
            }
        }
    }

    /**
     * The patches of a half: the numbers that place them, and how far they have spread.
     *
     * @param kind the pattern
     * @param seed the seed that places the patches
     * @param seeds the count of points that the pattern grows from
     * @param coverage the share of the body that the full pattern covers
     * @param step the step of a vitiligo that still spreads, or {@link #FULL} for a pattern that an
     *     animal is born with
     */
    public record Patch(PatchKind kind, long seed, int seeds, double coverage, int step) {
        /** The whole pattern shows. No spread step has this value. */
        public static final int FULL = -1;

        /** Checks that the pattern is there. */
        public Patch {
            Objects.requireNonNull(kind, "kind");
        }
    }

    /**
     * How far the pattern layers of an abundant half grow.
     *
     * @param growth the growth, 0 (as painted) to 1
     * @param seed the seed that shapes the grown edges
     */
    public record Growth(double growth, long seed) {}

    /**
     * The colour of one layer on the second half of a chimera.
     *
     * @param packedColour the packed colour, as the recolour reads it
     * @param passes how often the layer is laid, 1 or more
     */
    public record SecondLayer(int packedColour, int passes) {
        /**
         * Checks the layer.
         *
         * @throws IllegalArgumentException if {@code passes} is below 1
         */
        public SecondLayer {
            BakeLayer.checkPasses(passes);
        }
    }

    /**
     * Where the second half of a chimera lies.
     *
     * @param kind one of the split patterns
     * @param seed the seed that picks the side of the half, or the pieces of a patchwork
     * @param angleDegrees the angle of a slanted split; 0 for any other, which reads none
     */
    public record Split(PatchKind kind, long seed, double angleDegrees) {
        /** Checks that the pattern is there. */
        public Split {
            Objects.requireNonNull(kind, "kind");
        }
    }

    /**
     * The second half of a chimera.
     *
     * @param look its own pigment look
     * @param layers the colour of each layer on this half, in the order of the key's layers; copied
     * @param split where the half lies
     * @param eyeColour the colour of its eye, RGB
     * @param leftEye true when the left eye has that colour, false for the right one
     */
    public record SecondPart(
            HalfPart look, List<SecondLayer> layers, Split split, int eyeColour, boolean leftEye) {
        /** Checks that every part is there. */
        public SecondPart {
            Objects.requireNonNull(look, "look");
            layers = List.copyOf(layers);
            Objects.requireNonNull(split, "split");
        }
    }
}
