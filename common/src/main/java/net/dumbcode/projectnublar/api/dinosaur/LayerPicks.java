package net.dumbcode.projectnublar.api.dinosaur;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Map;
import net.minecraft.util.ExtraCodecs;

/**
 * The layer picks of a mixed look (Phenotype gene, D811): which variant each layer comes from and
 * which pattern layers are on, in which order. The picks belong to the sex of the genome's gender
 * choice; the server refuses them while that choice is Random (Task 10). Immutable.
 *
 * @param fixedLayers Base and each detail layer (eyes, mouth, nostrils, teeth, claws or toes): the
 *     layer name to the variant that it comes from; at most {@link #MAX_FIXED_LAYERS}
 * @param order Belly and each pattern layer that is on, in draw order: each draws over the ones
 *     before it. Base draws first and the detail layers last, so they are not in it. At most {@link
 *     #MAX_ORDER}
 */
public record LayerPicks(Map<String, String> fixedLayers, List<VariantLayer> order) {
    /**
     * The most entries of {@link #fixedLayers}: Base and the detail layers. Today's largest list
     * has Base and 9 fixed layers (Dilophosaurus); 32 leaves room for new art.
     */
    public static final int MAX_FIXED_LAYERS = 32;

    /**
     * The most entries of {@link #order}: Belly and the pattern layers of one sex over every
     * variant. Today's art has at most 8 such layers per set, and the largest species gets four
     * sets (Parasaurolophus, D809): 32; 64 leaves room.
     */
    public static final int MAX_ORDER = 64;

    /**
     * The saved form: {@code fixedLayers} and {@code order}; a list over its bound fails the
     * decode.
     */
    public static final Codec<LayerPicks> CODEC =
            RecordCodecBuilder.create(instance ->
                    instance.group(
                                    ExtraCodecs.sizeLimitedMap(
                                                    Codec.unboundedMap(
                                                            VariantLayer.ID,
                                                            VariantLayer.VARIANT_ID),
                                                    MAX_FIXED_LAYERS)
                                            .optionalFieldOf("fixedLayers", Map.of())
                                            .forGetter(LayerPicks::fixedLayers),
                                    VariantLayer.CODEC
                                            .sizeLimitedListOf(MAX_ORDER)
                                            .optionalFieldOf("order", List.of())
                                            .forGetter(LayerPicks::order))
                            .apply(instance, LayerPicks::new));

    /**
     * Copies the map and the list, then checks them as the codec does on save, so a built value
     * always saves and syncs.
     *
     * @throws NullPointerException if a component, a name, a variant or an entry is null
     * @throws IllegalArgumentException if a component is over its bound, or a layer name or variant
     *     id in {@link #fixedLayers} is one the codec would refuse to save
     */
    public LayerPicks {
        fixedLayers = Map.copyOf(fixedLayers);
        order = List.copyOf(order);
        if (fixedLayers.size() > MAX_FIXED_LAYERS || order.size() > MAX_ORDER) {
            throw new IllegalArgumentException(
                    "At most "
                            + MAX_FIXED_LAYERS
                            + " fixed layers and "
                            + MAX_ORDER
                            + " ordered layers: "
                            + fixedLayers.size()
                            + ", "
                            + order.size());
        }
        for (Map.Entry<String, String> pick : fixedLayers.entrySet()) {
            VariantLayer.checkId("fixed layer", pick.getKey());
            VariantLayer.checkVariantId("fixed layer variant", pick.getValue());
        }
    }
}
