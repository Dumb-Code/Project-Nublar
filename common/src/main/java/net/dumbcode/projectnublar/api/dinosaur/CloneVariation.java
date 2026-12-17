package net.dumbcode.projectnublar.api.dinosaur;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import net.dumbcode.projectnublar.api.gene.Genes;

/**
 * What the hatch rolled for one animal: an egg carries none ({@link #EMPTY}), and the roll runs
 * once per animal at hatch. The stat factors multiply the animal's effective stats only; they never
 * change a gene value, so gene effects and breeding read the unvaried genes (BD-4, BD-5).
 * Immutable.
 *
 * @param statFactors the factor of each stat gene, near 1; a gene with no factor has 1
 * @param sizeFactor the factor of the animal's size
 * @param morph the colour morph
 * @param gender the rolled gender; empty before the hatch
 * @param riskBehaviour the odd behaviour of a risky genome, or {@link RiskBehaviour#NONE}
 * @param randomGenePercents the percent that a random-gene donor gave each number gene (D578)
 * @param layerColours the natural colour that the palette roll gave each layer that the player did
 *     not colour, by its variant and name (D811); the player's colours lie over them, and they use
 *     no edit slot
 */
public record CloneVariation(
        Map<Genes.Gene, Double> statFactors,
        double sizeFactor,
        Morph morph,
        Optional<Gender> gender,
        RiskBehaviour riskBehaviour,
        Map<Genes.Gene, Double> randomGenePercents,
        Map<VariantLayer, LayerColour> layerColours) {
    /** Nothing rolled: the value of an egg's genome, and of an animal saved before F1.5. */
    public static final CloneVariation EMPTY =
            new CloneVariation(
                    Map.of(),
                    1,
                    Morph.NONE,
                    Optional.empty(),
                    RiskBehaviour.NONE,
                    Map.of(),
                    Map.of());

    /**
     * Gene name to value. A name passes through {@link IdRedirects#gene}, then resolves through
     * {@link Genes#byName}; an unknown name is dropped and two old names of one gene are joined, as
     * in the genome's {@code genes} key.
     */
    private static final Codec<Map<Genes.Gene, Double>> GENE_VALUES =
            Codec.unboundedMap(Codec.STRING, Codec.DOUBLE)
                    .xmap(CloneVariation::byGene, CloneVariation::byName);

    /**
     * The saved form; every key is optional and a missing key reads as the value of {@link #EMPTY}.
     * An unknown morph, gender or risk behaviour name reads as its default. More than {@link
     * DinoData#MAX_LAYER_COLOURS} layer colours, or a layer twice, fails the decode.
     */
    public static final Codec<CloneVariation> CODEC =
            RecordCodecBuilder.create(instance ->
                    instance.group(
                                    GENE_VALUES
                                            .optionalFieldOf("statFactors", Map.of())
                                            .forGetter(CloneVariation::statFactors),
                                    Codec.DOUBLE
                                            .optionalFieldOf("sizeFactor", 1.0)
                                            .forGetter(CloneVariation::sizeFactor),
                                    Morph.CODEC
                                            .lenientOptionalFieldOf("morph", Morph.NONE)
                                            .forGetter(CloneVariation::morph),
                                    Gender.CODEC
                                            .lenientOptionalFieldOf("gender")
                                            .forGetter(CloneVariation::gender),
                                    RiskBehaviour.CODEC
                                            .lenientOptionalFieldOf(
                                                    "riskBehaviour", RiskBehaviour.NONE)
                                            .forGetter(CloneVariation::riskBehaviour),
                                    GENE_VALUES
                                            .optionalFieldOf("randomGenePercents", Map.of())
                                            .forGetter(CloneVariation::randomGenePercents),
                                    LayerColours.CODEC
                                            .optionalFieldOf("layerColours", Map.of())
                                            .forGetter(CloneVariation::layerColours))
                            .apply(instance, CloneVariation::new));

    /**
     * Checks the components and copies the maps, leaving out unset layer colours.
     *
     * @throws IllegalArgumentException if there are more than {@link DinoData#MAX_LAYER_COLOURS}
     *     layer colours
     * @throws NullPointerException if a component, a map key or a map value is null
     */
    public CloneVariation {
        statFactors = Map.copyOf(statFactors);
        Objects.requireNonNull(morph, "morph");
        Objects.requireNonNull(gender, "gender");
        Objects.requireNonNull(riskBehaviour, "riskBehaviour");
        randomGenePercents = Map.copyOf(randomGenePercents);
        layerColours = LayerColours.checked(layerColours);
    }

    /** Returns true when nothing was rolled: the genome has not hatched. */
    public boolean isEmpty() {
        return equals(EMPTY);
    }

    private static Map<Genes.Gene, Double> byGene(Map<String, Double> names) {
        Map<Genes.Gene, Double> genes = new HashMap<>();
        for (Map.Entry<String, Double> entry : names.entrySet()) {
            Genes.Gene gene = Genes.byName(IdRedirects.gene(entry.getKey()));
            if (gene != null) {
                IdRedirects.putMerged(genes, gene, entry.getValue());
            }
        }
        return genes;
    }

    private static Map<String, Double> byName(Map<Genes.Gene, Double> genes) {
        Map<String, Double> names = new HashMap<>();
        genes.forEach((gene, value) -> names.put(gene.name(), value));
        return names;
    }
}
