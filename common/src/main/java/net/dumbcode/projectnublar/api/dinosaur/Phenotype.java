package net.dumbcode.projectnublar.api.dinosaur;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Objects;
import java.util.Optional;

/**
 * The picks of the Phenotype gene (D811): the variant (skin set) the animal draws, a named variant
 * (D800) and the layer picks of a mixed look. A named variant and layer picks are held together: a
 * layer change does not clear the named pick, and its genes stay set. The Phenotype gene uses no
 * edit slot and adds no risk. Immutable.
 *
 * @param variant the Variant row: the variant whose model the animal draws; empty for the animal's
 *     own set
 * @param namedVariant the named variant (D800) picked in the Variant row; its genes are read from
 *     the species file, never stored as gene overrides
 * @param layers the layer picks of a mixed look; empty when the variant draws whole
 */
public record Phenotype(
        Optional<String> variant, Optional<String> namedVariant, Optional<LayerPicks> layers) {
    /** No pick: the animal draws its own set whole, as today. */
    public static final Phenotype NONE =
            new Phenotype(Optional.empty(), Optional.empty(), Optional.empty());

    /** The saved form: {@code variant}, {@code namedVariant} and {@code layers}, each optional. */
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
                                            .forGetter(Phenotype::layers))
                            .apply(instance, Phenotype::new));

    /**
     * Checks the components as the codec does on save, so a built value always saves and syncs. The
     * own set is an empty {@code variant}, never {@link VariantLayer#OWN_SET} in it.
     *
     * @throws NullPointerException if a component is null
     * @throws IllegalArgumentException if an id is empty or longer than {@link
     *     VariantLayer#MAX_ID_LENGTH}
     */
    public Phenotype {
        Objects.requireNonNull(variant, "variant");
        Objects.requireNonNull(namedVariant, "namedVariant");
        Objects.requireNonNull(layers, "layers");
        variant.ifPresent(id -> VariantLayer.checkId("variant", id));
        namedVariant.ifPresent(id -> VariantLayer.checkId("namedVariant", id));
    }

    /**
     * Returns the id of the variant whose layers today's renderer draws: the Variant pick, else
     * {@link VariantLayer#OWN_SET}. Until F2.2 draws mixed looks, an animal draws this variant's
     * whole set.
     */
    public String modelVariant() {
        return variant.orElse(VariantLayer.OWN_SET);
    }
}
