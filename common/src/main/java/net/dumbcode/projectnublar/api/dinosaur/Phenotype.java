package net.dumbcode.projectnublar.api.dinosaur;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.minecraft.util.ExtraCodecs;
import org.jetbrains.annotations.Nullable;

/**
 * The picks of the Phenotype gene (D811): the variant (skin set) the animal draws, a named variant
 * (D800) and the layer picks of a mixed look. A named variant and layer picks are held together: a
 * layer change does not clear the named pick, and its genes stay set ({@link #withLayers}). The
 * Phenotype gene uses no edit slot and adds no risk. Immutable.
 *
 * <p>A named variant is picked together with the genes that it sets (D928). A load keeps a saved id
 * as it is, also one with no genes, as a save from before the genes has it: only {@link
 * NamedVariants#withoutLostPick} drops a pick, at an edit, at Begin and on the screen, and it drops
 * one with no genes. The record drops genes with no id, which no pick sets.
 *
 * @param variant the Variant row: the variant whose model the animal draws; empty for the animal's
 *     own set. With a named variant, its skin
 * @param namedVariant the id of the named variant (D800) picked in the Variant row ({@link
 *     NamedVariants})
 * @param layers the layer picks of a mixed look; empty when the variant draws whole
 * @param namedVariantGenes the percent that the named variant gives each gene that it sets, as the
 *     server applied it at the pick; only genes of {@link NamedVariant#GENES}, and never an own
 *     edit of the player
 */
public record Phenotype(
        Optional<String> variant,
        Optional<String> namedVariant,
        Optional<LayerPicks> layers,
        Map<Genes.Gene, Double> namedVariantGenes) {
    /** No pick: the animal draws its own set whole, as today. */
    public static final Phenotype NONE =
            new Phenotype(Optional.empty(), Optional.empty(), Optional.empty());

    /**
     * The saved genes by gene name. A name passes through {@link IdRedirects#gene}; one that is no
     * gene of {@link NamedVariant#GENES}, or a value that is not a number, is dropped.
     */
    private static final Codec<Map<Genes.Gene, Double>> GENES_CODEC =
            ExtraCodecs.sizeLimitedMap(
                            Codec.unboundedMap(Codec.STRING, Codec.DOUBLE), DinoData.MAX_WISH_GENES)
                    .xmap(Phenotype::genesOf, Phenotype::namesOf);

    /**
     * The saved form: {@code variant}, {@code namedVariant}, {@code layers} and {@code
     * namedVariantGenes}, each optional.
     */
    public static final Codec<Phenotype> CODEC =
            RecordCodecBuilder.create(instance ->
                    instance.group(
                                    VariantLayer.ID
                                            .optionalFieldOf("variant")
                                            .forGetter(Phenotype::variant),
                                    VariantLayer.ID
                                            .optionalFieldOf("namedVariant")
                                            .forGetter(Phenotype::namedVariant),
                                    LayerPicks.CODEC
                                            .optionalFieldOf("layers")
                                            .forGetter(Phenotype::layers),
                                    GENES_CODEC
                                            .optionalFieldOf("namedVariantGenes", Map.of())
                                            .forGetter(Phenotype::namedVariantGenes))
                            .apply(instance, Phenotype::new));

    /**
     * Checks the components as the codec does on save, so a built value always saves and syncs. The
     * own set is an empty {@code variant}, never {@link VariantLayer#OWN_SET} in it. Copies the
     * genes, and drops genes with no named variant.
     *
     * @throws NullPointerException if a component, a gene or a percent is null
     * @throws IllegalArgumentException if an id is empty or longer than {@link
     *     VariantLayer#MAX_ID_LENGTH}, a gene is none of {@link NamedVariant#GENES}, or a percent
     *     is not finite
     */
    public Phenotype {
        Objects.requireNonNull(variant, "variant");
        Objects.requireNonNull(namedVariant, "namedVariant");
        Objects.requireNonNull(layers, "layers");
        variant.ifPresent(id -> VariantLayer.checkId("variant", id));
        namedVariant.ifPresent(id -> VariantLayer.checkId("namedVariant", id));
        namedVariantGenes = Map.copyOf(namedVariantGenes);
        for (Map.Entry<Genes.Gene, Double> value : namedVariantGenes.entrySet()) {
            if (!NamedVariant.GENES.contains(value.getKey().name())
                    || !Double.isFinite(value.getValue())) {
                throw new IllegalArgumentException("not a named variant's gene value: " + value);
            }
        }
        if (namedVariant.isEmpty()) {
            namedVariantGenes = Map.of();
        }
    }

    /**
     * Makes the picks with no genes of a named variant. To change the layers of a look that can
     * have a named variant, use {@link #withLayers}.
     *
     * @param variant the variant whose model the animal draws; empty for the animal's own set
     * @param namedVariant the id of a named variant, with no genes: {@link
     *     NamedVariants#withoutLostPick} drops such a pick
     * @param layers the layer picks of a mixed look
     * @throws NullPointerException if a component is null
     * @throws IllegalArgumentException if an id is empty or longer than {@link
     *     VariantLayer#MAX_ID_LENGTH}
     */
    public Phenotype(
            Optional<String> variant, Optional<String> namedVariant, Optional<LayerPicks> layers) {
        this(variant, namedVariant, layers, Map.of());
    }

    /**
     * Returns these picks with other layer picks: the variant, the named variant and its genes
     * stay.
     *
     * @param picks the layer picks, or null for none
     * @return the new picks; these do not change
     */
    public Phenotype withLayers(@Nullable LayerPicks picks) {
        return new Phenotype(variant, namedVariant, Optional.ofNullable(picks), namedVariantGenes);
    }

    /**
     * Returns the id of the variant whose layers today's renderer draws: the Variant pick, else
     * {@link VariantLayer#OWN_SET}. Until F2.2 draws mixed looks, an animal draws this variant's
     * whole set.
     */
    public String modelVariant() {
        return variant.orElse(VariantLayer.OWN_SET);
    }

    private static Map<Genes.Gene, Double> genesOf(Map<String, Double> saved) {
        Map<Genes.Gene, Double> genes = new HashMap<>();
        saved.forEach((savedName, percent) -> {
            String name = IdRedirects.gene(savedName);
            Genes.Gene gene = Genes.byName(name);
            if (gene != null && NamedVariant.GENES.contains(name) && Double.isFinite(percent)) {
                IdRedirects.putMerged(genes, gene, percent);
            }
        });
        return genes;
    }

    private static Map<String, Double> namesOf(Map<Genes.Gene, Double> genes) {
        Map<String, Double> names = new HashMap<>();
        genes.forEach((gene, percent) -> names.put(gene.name(), percent));
        return names;
    }
}
