package net.dumbcode.projectnublar.api.dinosaur;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import io.netty.handler.codec.DecoderException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * The colour presets of one species on a drive (D584): each preset is the layer colours that a
 * player saved with "Save preset" in the colour control, oldest first, with no cap on the count. A
 * click on a preset loads it as a colour try; only Apply changes the genome. The drive keeps them
 * in its record of the species ({@link DriveData#colourPresets}), so every copy of the drive has
 * them. Each preset holds at most {@link DinoData#MAX_LAYER_COLOURS} colours and no unset one.
 * Immutable.
 */
public final class ColourPresets {
    /** No preset. */
    public static final ColourPresets NONE = new ColourPresets(List.of());

    /** The colour gene: the drive must have isolated it before a preset is saved. */
    private static final Genes.Gene COLOUR = Objects.requireNonNull(Genes.byName("color"), "color");

    /** A variant and layer on the wire: its two ids. An empty layer name fails the decode. */
    private static final StreamCodec<ByteBuf, VariantLayer> LAYER_STREAM =
            StreamCodec.composite(
                    ByteBufCodecs.stringUtf8(VariantLayer.MAX_ID_LENGTH),
                    VariantLayer::variant,
                    ByteBufCodecs.stringUtf8(VariantLayer.MAX_ID_LENGTH),
                    VariantLayer::layer,
                    ColourPresets::decodedLayer);

    /** A layer colour on the wire: four var-ints. A value out of range fails the decode. */
    private static final StreamCodec<ByteBuf, LayerColour> COLOUR_STREAM =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT,
                    LayerColour::rgb,
                    ByteBufCodecs.VAR_INT,
                    LayerColour::saturationPercent,
                    ByteBufCodecs.VAR_INT,
                    LayerColour::opacityPercent,
                    ByteBufCodecs.VAR_INT,
                    LayerColour::tintStrengthPercent,
                    ColourPresets::decodedColour);

    /** One layer and its colour on the wire. */
    private static final StreamCodec<ByteBuf, Map.Entry<VariantLayer, LayerColour>> ENTRY_STREAM =
            StreamCodec.composite(
                    LAYER_STREAM,
                    Map.Entry::getKey,
                    COLOUR_STREAM,
                    Map.Entry::getValue,
                    Map::entry);

    /**
     * One set of layer colours on the wire, as a colour try, a preset to save and each saved preset
     * travel: the count, then each layer and its colour. More than {@link
     * DinoData#MAX_LAYER_COLOURS} entries, a layer twice (as in a save, D811), a value out of range
     * or an empty layer name fails the decode.
     */
    public static final StreamCodec<ByteBuf, Map<VariantLayer, LayerColour>>
            LAYER_COLOURS_STREAM_CODEC =
                    ENTRY_STREAM
                            .apply(ByteBufCodecs.list(DinoData.MAX_LAYER_COLOURS))
                            .map(
                                    ColourPresets::decodedColours,
                                    colours -> List.copyOf(colours.entrySet()));

    /** The saved form: a list of presets, each saved as the genome saves its layer colours. */
    static final Codec<ColourPresets> CODEC =
            LayerColours.CODEC.listOf().xmap(ColourPresets::of, ColourPresets::presets);

    /** Immutable, and each preset passed {@link LayerColours#checked}. */
    private final List<Map<VariantLayer, LayerColour>> presets;

    private ColourPresets(List<Map<VariantLayer, LayerColour>> checkedPresets) {
        this.presets = checkedPresets;
    }

    /**
     * Returns presets of copies of {@code presets} without their unset colours: an unset colour is
     * the same as no entry.
     *
     * @param presets the presets, oldest first
     * @return the presets
     * @throws NullPointerException if the list, a preset, a key or a colour is null
     * @throws IllegalArgumentException if a preset has more than {@link DinoData#MAX_LAYER_COLOURS}
     *     colours that are not unset
     */
    static ColourPresets of(List<Map<VariantLayer, LayerColour>> presets) {
        List<Map<VariantLayer, LayerColour>> checked = new ArrayList<>(presets.size());
        for (Map<VariantLayer, LayerColour> preset : presets) {
            checked.add(LayerColours.checked(preset));
        }
        return new ColourPresets(Collections.unmodifiableList(checked));
    }

    /**
     * Returns these presets with {@code colours} as the newest one, without its unset colours. Only
     * the new preset is checked and copied; the others are kept as they are.
     *
     * @param colours the layer colours of the new preset
     * @return the new value; this one does not change
     * @throws NullPointerException if the colours, a key or a colour is null
     * @throws IllegalArgumentException if there are more than {@link DinoData#MAX_LAYER_COLOURS}
     *     colours that are not unset
     */
    public ColourPresets with(Map<VariantLayer, LayerColour> colours) {
        Map<VariantLayer, LayerColour> checked = LayerColours.checked(colours);
        List<Map<VariantLayer, LayerColour>> added = new ArrayList<>(this.presets.size() + 1);
        added.addAll(this.presets);
        added.add(checked);
        return new ColourPresets(Collections.unmodifiableList(added));
    }

    /**
     * Returns the presets, oldest first.
     *
     * @return an immutable list; each preset an immutable map
     */
    public List<Map<VariantLayer, LayerColour>> presets() {
        return this.presets;
    }

    /** Returns true when there is no preset. */
    public boolean isEmpty() {
        return this.presets.isEmpty();
    }

    /**
     * Checks a preset that a player asks to save: the server's check of the "Save preset" packet,
     * which the screen calls too. It refuses, in this order, a base that is not a dinosaur of the
     * mod ({@link EditVerdict#BASE_NOT_DINOSAUR}), a preset with no colour ({@link
     * EditVerdict#PRESET_EMPTY}; D584 sets no cap on the count, only this floor), a drive that has
     * not isolated the colour gene ({@link EditVerdict#COLOUR_LOCKED}) and a colour on a layer that
     * the species has for neither sex ({@link EditVerdict#COLOUR_LAYER_UNKNOWN}, which also bounds
     * the count), the lock before the layer as in {@link EditRules#check}. A layer percent outside
     * 0 to 100 never gets here: {@link LayerColour} refuses it.
     *
     * @param colours the layer colours of the preset
     * @param context the drive in the slot, the gene table and the facts of the Sequencer's base
     *     species
     * @return {@link EditVerdict#OK}, or the first reason of the refusal
     */
    public static EditVerdict check(Map<VariantLayer, LayerColour> colours, EditContext context) {
        BaseSpecies species = context.base();
        if (!species.dinosaur()) {
            return EditVerdict.BASE_NOT_DINOSAUR;
        }
        if (!hasColour(colours)) {
            return EditVerdict.PRESET_EMPTY;
        }
        if (!EditRules.isIsolated(context.drive(), COLOUR, context.table())) {
            return EditVerdict.COLOUR_LOCKED;
        }
        for (VariantLayer layer : colours.keySet()) {
            if (!species.isColourLayer(layer, GenderChoice.RANDOM)) {
                return EditVerdict.COLOUR_LAYER_UNKNOWN;
            }
        }
        return EditVerdict.OK;
    }

    /** True when a colour of the preset is set: an unset colour is the same as no entry. */
    private static boolean hasColour(Map<VariantLayer, LayerColour> colours) {
        for (LayerColour colour : colours.values()) {
            if (!colour.isUnset()) {
                return true;
            }
        }
        return false;
    }

    /** Equal when both hold equal presets in the same order. */
    @Override
    public boolean equals(Object o) {
        return this == o || o instanceof ColourPresets other && this.presets.equals(other.presets);
    }

    @Override
    public int hashCode() {
        return this.presets.hashCode();
    }

    @Override
    public String toString() {
        return "ColourPresets[presets=" + this.presets + "]";
    }

    private static Map<VariantLayer, LayerColour> decodedColours(
            List<Map.Entry<VariantLayer, LayerColour>> entries) {
        return LayerColours.toColourMap(entries).getOrThrow(DecoderException::new);
    }

    private static VariantLayer decodedLayer(String variant, String layer) {
        try {
            return new VariantLayer(variant, layer);
        } catch (IllegalArgumentException e) {
            throw new DecoderException("a colour layer key is not valid", e);
        }
    }

    private static LayerColour decodedColour(
            int rgb, int saturationPercent, int opacityPercent, int tintStrengthPercent) {
        try {
            return new LayerColour(rgb, saturationPercent, opacityPercent, tintStrengthPercent);
        } catch (IllegalArgumentException e) {
            throw new DecoderException("a layer colour is out of range", e);
        }
    }
}
