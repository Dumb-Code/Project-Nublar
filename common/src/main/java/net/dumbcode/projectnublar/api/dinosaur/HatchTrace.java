package net.dumbcode.projectnublar.api.dinosaur;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.StringJoiner;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.Supplier;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.minecraft.resources.Identifier;

/**
 * A snapshot of one successful hatch. All arguments must be non-null.
 *
 * @param species the added animal's entity type id
 * @param eggId the removed egg's UUID
 * @param babyId the added baby's UUID
 * @param animal the genome read back from the baby
 * @param colours the source of every set and rolled colour, keyed by variant and layer
 */
public record HatchTrace(
        Identifier species,
        UUID eggId,
        UUID babyId,
        DinoData animal,
        Map<VariantLayer, ColourSource> colours) {
    /** Where a layer's colour came from, regardless of whether two colours happen to match. */
    public enum ColourSource {
        /** The hatch supplied this colour. */
        ROLLED,
        /** The egg already carried this colour. */
        FROM_DRIVE
    }

    /** Copies the mutable genome and freezes the layer sources at hatch time. */
    public HatchTrace {
        Objects.requireNonNull(species, "species");
        Objects.requireNonNull(eggId, "eggId");
        Objects.requireNonNull(babyId, "babyId");
        animal = animal.copy();
        colours = Map.copyOf(colours);
    }

    /** Returns an independent copy of the genome as it was at the hatch. */
    @Override
    public DinoData animal() {
        return animal.copy();
    }

    /** Reads the baby's colours and uses the pre-roll genome only to identify their sources. */
    public static HatchTrace from(
            Identifier species, UUID eggId, DinoData egg, UUID babyId, DinoData animal) {
        Objects.requireNonNull(egg, "egg");
        Map<VariantLayer, ColourSource> sources = new HashMap<>();
        for (var colours : List.of(animal.layerColours(), animal.variation().layerColours())) {
            for (VariantLayer key : colours.keySet()) {
                sources.put(
                        key,
                        egg.layerColours().containsKey(key)
                                ? ColourSource.FROM_DRIVE
                                : ColourSource.ROLLED);
            }
        }
        return new HatchTrace(species, eggId, babyId, animal, sources);
    }

    /** Builds and delivers one trace on the server thread only when the sink requests it. */
    public static void emit(HatchTraceSink sink, Supplier<HatchTrace> build) {
        Objects.requireNonNull(build, "build");
        if (sink.enabled()) {
            sink.accept(Objects.requireNonNull(build.get(), "trace"));
        }
    }

    /** Returns one log line with genes and variant layers in stable name order. */
    public String line() {
        CloneVariation roll = animal.variation();
        return "Hatch species="
                + species
                + " egg="
                + eggId
                + " baby="
                + babyId
                + " variation="
                + namedGenes(roll.statFactors())
                + " randomGenePercents="
                + namedGenes(roll.randomGenePercents())
                + " sizeFactor="
                + roll.sizeFactor()
                + " gender="
                + animal.gender()
                + " morph="
                + roll.morph()
                + " colours="
                + colourLine()
                + " riskBehaviour="
                + roll.riskBehaviour();
    }

    private static Map<String, Double> namedGenes(Map<Genes.Gene, Double> values) {
        Map<String, Double> names = new TreeMap<>();
        values.forEach((gene, value) -> names.put(gene.name(), value));
        return names;
    }

    private String colourLine() {
        Map<VariantLayer, LayerColour> layers =
                new TreeMap<>(
                        Comparator.comparing(VariantLayer::variant)
                                .thenComparing(VariantLayer::layer));
        layers.putAll(animal.variation().layerColours());
        layers.putAll(animal.layerColours());
        StringJoiner result = new StringJoiner(", ", "{", "}");
        for (var entry : layers.entrySet()) {
            VariantLayer key = entry.getKey();
            LayerColour colour = entry.getValue();
            result.add(
                    String.format(
                            Locale.ROOT,
                            "%s/%s=#%06X saturation=%d opacity=%d tint=%d %s",
                            key.variant().isEmpty() ? "<own>" : key.variant(),
                            key.layer(),
                            colour.rgb(),
                            colour.saturationPercent(),
                            colour.opacityPercent(),
                            colour.tintStrengthPercent(),
                            colours.get(key)));
        }
        // A saved variant or layer name can contain a line break.
        return result.toString().replace("\r", "\\r").replace("\n", "\\n");
    }
}
