package net.dumbcode.projectnublar.api.dinosaur;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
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
 * (D800), the layer picks of a mixed look and a pigment condition, such as albino. A named variant
 * and layer picks are held together: a layer change does not clear the named pick, and its genes
 * stay set ({@link #withLayers}). The pigment pick stays when any other pick changes. It uses an
 * edit slot, as an edited gene does ({@link DinoData#editCount}); the other picks use none and add
 * no risk. Immutable.
 *
 * <p>A named variant is picked together with the genes that it sets (D928). A load keeps a saved id
 * as it is, also one with no genes, as a save from before the genes has it: only {@link
 * NamedVariants#withoutLostPick} drops a pick, at an edit, at Begin and on the screen, and it drops
 * one with no genes. The record drops genes with no id, which no pick sets.
 *
 * <p>"No pick" and "the base set picked" are two values. With no pick the biome of the fossils
 * decides the skin set when the Sequencer prints ({@link NamedVariants#printedGenome}); a pick of
 * the base set, {@link VariantLayer#OWN_SET} in {@code variant}, wins over the biome. An animal
 * with no pick draws the base set.
 *
 * @param variant the Variant row: the skin set whose model the animal draws, {@link
 *     VariantLayer#OWN_SET} for the base set; empty for no pick. With a named variant, its skin
 * @param namedVariant the id of the named variant (D800) picked in the Variant row ({@link
 *     NamedVariants})
 * @param layers the layer picks of a mixed look; empty when the variant draws whole
 * @param namedVariantGenes the percent that the named variant gives each gene that it sets, as the
 *     server applied it at the pick; only genes of {@link NamedVariant#GENES}, and never an own
 *     edit of the player
 * @param pigment the condition that the clone hatches with ({@link PigmentRoll}): one that the
 *     drive has unlocked ({@link EditRules#pigmentEntries}); empty for no pick. The copies of the
 *     gene are not in it: only the hatch makes them
 */
public record Phenotype(
        Optional<String> variant,
        Optional<String> namedVariant,
        Optional<LayerPicks> layers,
        Map<Genes.Gene, Double> namedVariantGenes,
        Optional<PigmentCondition> pigment) {
    /** No pick: the biome decides the skin set, and an animal that has this draws the base set. */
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

    /** The saved condition: {@link PigmentCondition#NORMAL} is none, so no save holds it. */
    private static final Codec<PigmentCondition> PIGMENT_CODEC =
            PigmentCondition.CODEC.validate(condition ->
                    condition == PigmentCondition.NORMAL
                            ? DataResult.error(() -> "a normal copy is no pigment pick")
                            : DataResult.success(condition));

    /**
     * The saved form: {@code variant}, {@code namedVariant}, {@code layers}, {@code
     * namedVariantGenes} and {@code pigment}, each optional. An absent {@code variant} is no pick,
     * and an empty text is the base set. A {@code pigment} that is no condition of this version
     * reads as no pick.
     */
    public static final Codec<Phenotype> CODEC =
            RecordCodecBuilder.create(instance ->
                    instance.group(
                                    VariantLayer.VARIANT_ID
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
                                            .forGetter(Phenotype::namedVariantGenes),
                                    PIGMENT_CODEC
                                            .lenientOptionalFieldOf("pigment")
                                            .forGetter(Phenotype::pigment))
                            .apply(instance, Phenotype::new));

    /**
     * Checks the components as the codec does on save, so a built value always saves and syncs.
     * Copies the genes, and drops genes with no named variant.
     *
     * @throws NullPointerException if a component, a gene or a percent is null
     * @throws IllegalArgumentException if the id of the named variant is empty, an id is longer
     *     than {@link VariantLayer#MAX_ID_LENGTH}, a gene is none of {@link NamedVariant#GENES}, a
     *     percent is not finite, or the pigment pick is {@link PigmentCondition#NORMAL}
     */
    public Phenotype {
        Objects.requireNonNull(variant, "variant");
        Objects.requireNonNull(namedVariant, "namedVariant");
        Objects.requireNonNull(layers, "layers");
        Objects.requireNonNull(pigment, "pigment");
        variant.ifPresent(id -> VariantLayer.checkVariantId("variant", id));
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
        if (pigment.filter(PigmentCondition.NORMAL::equals).isPresent()) {
            throw new IllegalArgumentException("a normal copy is no pigment pick");
        }
    }

    /**
     * Makes the picks with no pigment pick. The record names the components. To change the look of
     * a genome that can have a pigment pick, add the pick again with {@link #withPigment}.
     *
     * @throws NullPointerException if a component, a gene or a percent is null
     * @throws IllegalArgumentException if an id, a gene or a percent is one that the record refuses
     */
    public Phenotype(
            Optional<String> variant,
            Optional<String> namedVariant,
            Optional<LayerPicks> layers,
            Map<Genes.Gene, Double> namedVariantGenes) {
        this(variant, namedVariant, layers, namedVariantGenes, Optional.empty());
    }

    /**
     * Makes the picks with no genes of a named variant and no pigment pick. To change the layers of
     * a look that can have either, use {@link #withLayers}.
     *
     * @param variant the skin set whose model the animal draws, {@link VariantLayer#OWN_SET} for
     *     the base set; empty for no pick
     * @param namedVariant the id of a named variant, with no genes: {@link
     *     NamedVariants#withoutLostPick} drops such a pick
     * @param layers the layer picks of a mixed look
     * @throws NullPointerException if a component is null
     * @throws IllegalArgumentException if the id of the named variant is empty, or an id is longer
     *     than {@link VariantLayer#MAX_ID_LENGTH}
     */
    public Phenotype(
            Optional<String> variant, Optional<String> namedVariant, Optional<LayerPicks> layers) {
        this(variant, namedVariant, layers, Map.of());
    }

    /**
     * Returns these picks with other layer picks: the variant, the named variant with its genes and
     * the pigment pick stay.
     *
     * @param picks the layer picks, or null for none
     * @return the new picks; these do not change
     */
    public Phenotype withLayers(@Nullable LayerPicks picks) {
        return new Phenotype(
                variant, namedVariant, Optional.ofNullable(picks), namedVariantGenes, pigment);
    }

    /**
     * Returns these picks with another pigment pick; every other pick stays.
     *
     * @param condition the condition, or null for none
     * @return the new picks; these do not change
     * @throws IllegalArgumentException if the condition is {@link PigmentCondition#NORMAL}
     */
    public Phenotype withPigment(@Nullable PigmentCondition condition) {
        return new Phenotype(
                variant, namedVariant, layers, namedVariantGenes, Optional.ofNullable(condition));
    }

    /**
     * Returns true when the player picked the skin set: a set in the Variant row, the base set too,
     * or a named variant, whose skin is the base set when {@link #variant} is empty. The biome of
     * the fossils decides nothing then.
     */
    public boolean picksSkinSet() {
        return variant.isPresent() || namedVariant.isPresent();
    }

    /**
     * Returns the id of the skin set whose model the animal draws: the Variant pick, else {@link
     * VariantLayer#OWN_SET}.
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
