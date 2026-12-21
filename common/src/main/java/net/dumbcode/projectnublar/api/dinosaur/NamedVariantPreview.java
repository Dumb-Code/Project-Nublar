package net.dumbcode.projectnublar.api.dinosaur;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiFunction;
import net.dumbcode.projectnublar.api.gene.Genes;

/**
 * Shows what a named variant of a species file does to each of its genes (F1.5b Task 26): the value
 * that the file has, and the value that the slider range at 100 % DNA leaves of it ({@link
 * NamedVariant#applied}). The log of a data load and {@code /projectnublar debug preset} read it.
 *
 * <p>Pure. The effect of a gene comes from the caller, because this package may not name the
 * animal's readers. A null argument throws a {@link NullPointerException}.
 */
public final class NamedVariantPreview {
    private NamedVariantPreview() {
        throw new AssertionError("No NamedVariantPreview instances");
    }

    /**
     * One gene of a named variant.
     *
     * @param gene the gene
     * @param written the percent in the species file
     * @param applied the percent that the animal gets
     */
    public record PresetGene(Genes.Gene gene, double written, double applied) {
        /** Returns whether the slider range cuts the written value. */
        public boolean isCut() {
            return written != applied;
        }
    }

    /**
     * Returns the genes that a named variant sets, in the order of {@link NamedVariant#GENES}.
     *
     * @param variant the named variant
     * @param sliderRange how far in percent a gene slider moves at 100 % DNA
     * @return the genes; an immutable list
     */
    public static List<PresetGene> resolve(NamedVariant variant, int sliderRange) {
        List<PresetGene> genes = new ArrayList<>();
        for (String name : NamedVariant.GENES) {
            Genes.Gene gene = Genes.byName(name);
            Double written = variant.genes().get(gene);
            if (written != null) {
                genes.add(new PresetGene(gene, written, variant.applied(gene, sliderRange)));
            }
        }
        return List.copyOf(genes);
    }

    /**
     * Returns the log line of a named variant with a gene that the slider range cuts, such as
     * {@code velociraptor/blue: aggression 40 -> 30 (slider range ±30); stress_tolerance -45 ->
     * -30}. It names every cut gene, with its effect at the applied value where there is one:
     * {@code social 60 -> 30, group size up to 8}.
     *
     * @param species the species' name in the line
     * @param variant the named variant
     * @param sliderRange how far in percent a gene slider moves at 100 % DNA
     * @param effectOf the effect text of a gene name at an applied percent; empty for a gene with
     *     no known effect
     * @return the line; empty when the range cuts no gene
     */
    public static Optional<String> logLine(
            String species,
            NamedVariant variant,
            int sliderRange,
            BiFunction<String, Double, Optional<String>> effectOf) {
        Objects.requireNonNull(species, "species");
        Objects.requireNonNull(effectOf, "effectOf");
        List<String> cuts = new ArrayList<>();
        for (PresetGene gene : resolve(variant, sliderRange)) {
            if (!gene.isCut()) {
                continue;
            }
            String name = gene.gene().name();
            String effect =
                    effectOf.apply(name, gene.applied()).map(text -> ", " + text).orElse("");
            String range = cuts.isEmpty() ? " (slider range ±" + sliderRange + ")" : "";
            cuts.add(
                    name
                            + " "
                            + percentText(gene.written())
                            + " -> "
                            + percentText(gene.applied())
                            + effect
                            + range);
        }
        return cuts.isEmpty()
                ? Optional.empty()
                : Optional.of(species + "/" + variant.id() + ": " + String.join("; ", cuts));
    }

    /**
     * Returns a percent as text, with no decimals when it is whole: {@code 40}, {@code -12.5}.
     *
     * @param percent the percent
     * @return the text, without a percent sign
     */
    public static String percentText(double percent) {
        return percent == Math.rint(percent)
                ? Long.toString(Math.round(percent))
                : Double.toString(percent);
    }
}
