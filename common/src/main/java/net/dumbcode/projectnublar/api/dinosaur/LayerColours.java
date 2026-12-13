package net.dumbcode.projectnublar.api.dinosaur;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A map of layer colours by variant and layer name (D811), as the player's colours ({@link
 * DinoData#layerColours()}) and the hatch's rolled colours ({@link CloneVariation#layerColours()})
 * save it: its check and its saved form.
 */
final class LayerColours {
    /** The saved order of the entries, so a save does not depend on the map's order. */
    private static final Comparator<Map.Entry<VariantLayer, LayerColour>> ENTRY_ORDER =
            Map.Entry.comparingByKey(
                    Comparator.comparing(VariantLayer::variant).thenComparing(VariantLayer::layer));

    /** One entry: the keys of {@link VariantLayer} and {@link LayerColour} together. */
    private static final Codec<Map.Entry<VariantLayer, LayerColour>> ENTRY =
            RecordCodecBuilder.create(instance ->
                    instance.group(
                                    VariantLayer.MAP_CODEC.forGetter(Map.Entry::getKey),
                                    LayerColour.MAP_CODEC.forGetter(Map.Entry::getValue))
                            .apply(instance, Map::entry));

    /**
     * The colours as a list of entries; more than {@link DinoData#MAX_LAYER_COLOURS} or a key twice
     * fails the decode.
     */
    static final Codec<Map<VariantLayer, LayerColour>> CODEC =
            ENTRY.sizeLimitedListOf(DinoData.MAX_LAYER_COLOURS)
                    .flatXmap(
                            LayerColours::toColourMap,
                            colours -> DataResult.success(toSavedEntries(colours)));

    private LayerColours() {
        throw new AssertionError("No LayerColours instances");
    }

    /**
     * Returns an immutable copy of {@code colours} without the unset ones: an unset colour is the
     * same as no entry.
     *
     * @param colours the colours to check
     * @return the copy
     * @throws IllegalArgumentException if there are more than {@link DinoData#MAX_LAYER_COLOURS}
     *     colours that are not unset
     * @throws NullPointerException if {@code colours}, a key or a colour is null
     */
    static Map<VariantLayer, LayerColour> checked(Map<VariantLayer, LayerColour> colours) {
        Map<VariantLayer, LayerColour> kept = new HashMap<>();
        for (Map.Entry<VariantLayer, LayerColour> entry : colours.entrySet()) {
            if (!entry.getValue().isUnset()) {
                kept.put(entry.getKey(), entry.getValue());
            }
        }
        if (kept.size() > DinoData.MAX_LAYER_COLOURS) {
            throw new IllegalArgumentException(
                    "At most " + DinoData.MAX_LAYER_COLOURS + " layer colours: " + kept.size());
        }
        return Map.copyOf(kept);
    }

    /**
     * Returns the colours of {@code entries} as a map: the save's and the wire's decode of a set of
     * layer colours ({@link ColourPresets#LAYER_COLOURS_STREAM_CODEC}). A layer twice is an error.
     */
    static DataResult<Map<VariantLayer, LayerColour>> toColourMap(
            List<Map.Entry<VariantLayer, LayerColour>> entries) {
        Map<VariantLayer, LayerColour> colours = new HashMap<>();
        for (Map.Entry<VariantLayer, LayerColour> entry : entries) {
            if (colours.put(entry.getKey(), entry.getValue()) != null) {
                return DataResult.error(() -> "A layer colour comes twice: " + entry.getKey());
            }
        }
        return DataResult.success(colours);
    }

    private static List<Map.Entry<VariantLayer, LayerColour>> toSavedEntries(
            Map<VariantLayer, LayerColour> colours) {
        List<Map.Entry<VariantLayer, LayerColour>> entries = new ArrayList<>(colours.entrySet());
        entries.sort(ENTRY_ORDER);
        return entries;
    }
}
