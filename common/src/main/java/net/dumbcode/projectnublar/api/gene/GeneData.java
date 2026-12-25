package net.dumbcode.projectnublar.api.gene;

import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Maps;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.api.util.WholeNumber;
import net.dumbcode.projectnublar.registry.GeneInit;

/**
 * The gene data of one animal, as its {@code gene_data} file gives it. {@link GeneTable} holds the
 * gene data of every animal. Immutable; both maps keep the order of the file, because the first
 * coat gives an animal with no base colour its colour on the Sequencer screen.
 *
 * @param genes  the value of each gene that the animal gives
 * @param colors the colours of each coat, by the coat's name; {@code base} for the only coat
 */
public record GeneData(Map<Genes.Gene, Double> genes, Map<String, List<Integer>> colors) {
    public static Codec<GeneData> CODEC = RecordCodecBuilder.create(
            instance -> instance.group(
                    GeneInit.geneValuesCodec()
                            .fieldOf("genes")
                            .forGetter(GeneData::genes),
                    Codec.unboundedMap(Codec.STRING, WholeNumber.CODEC.listOf())
                            .fieldOf("colors")
                            .forGetter(GeneData::colors)
            ).apply(instance, GeneData::new)
    );

    /**
     * Keeps immutable copies of the maps and the lists, in their order.
     *
     * @throws NullPointerException if a map, or a key or value in one, is null
     */
    public GeneData {
        genes = ImmutableMap.copyOf(genes);
        colors = ImmutableMap.copyOf(Maps.transformValues(colors, List::copyOf));
    }
}
