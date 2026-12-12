package net.dumbcode.projectnublar.api.dinosaur;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import io.netty.handler.codec.DecoderException;
import java.util.ArrayList;
import java.util.HashMap;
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
 * them. Immutable.
 *
 * @param presets the presets, oldest first; each holds at most {@link DinoData#MAX_LAYER_COLOURS}
 *     colours and no unset one
 */
public record ColourPresets(List<Map<VariantLayer, LayerColour>> presets) {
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

    /**
     * One set of layer colours on the wire, as a colour try, a preset to save and each saved preset
     * travel: at most {@link DinoData#MAX_LAYER_COLOURS} entries. More, a value out of range or an
     * empty layer name fails the decode; a key that comes twice keeps the last colour.
     */
    public static final StreamCodec<ByteBuf, Map<VariantLayer, LayerColour>>
            LAYER_COLOURS_STREAM_CODEC =
                    ByteBufCodecs.map(
                            HashMap::new, LAYER_STREAM, COLOUR_STREAM, DinoData.MAX_LAYER_COLOURS);

    /** The saved form: a list of presets, each saved as the genome saves its layer colours. */
    static final Codec<ColourPresets> CODEC =
            LayerColours.CODEC.listOf().xmap(ColourPresets::new, ColourPresets::presets);

    /** The synced form: a list of presets with no cap (D584). */
    static final StreamCodec<ByteBuf, ColourPresets> STREAM_CODEC =
            LAYER_COLOURS_STREAM_CODEC
                    .apply(ByteBufCodecs.list())
                    .map(ColourPresets::new, ColourPresets::presets);

    /**
     * Copies the presets and leaves out their unset colours: an unset colour is the same as no
     * entry.
     *
     * @throws NullPointerException if the list, a preset, a key or a colour is null
     * @throws IllegalArgumentException if a preset has more than {@link DinoData#MAX_LAYER_COLOURS}
     *     colours that are not unset
     */
    public ColourPresets {
        List<Map<VariantLayer, LayerColour>> checked = new ArrayList<>(presets.size());
        for (Map<VariantLayer, LayerColour> preset : presets) {
            checked.add(LayerColours.checked(preset));
        }
        presets = List.copyOf(checked);
    }

    /**
     * Returns these presets with {@code colours} as the newest one.
     *
     * @param colours the layer colours of the new preset
     * @return the new value; this one does not change
     * @throws IllegalArgumentException if there are more than {@link DinoData#MAX_LAYER_COLOURS}
     *     colours that are not unset
     */
    public ColourPresets with(Map<VariantLayer, LayerColour> colours) {
        List<Map<VariantLayer, LayerColour>> added = new ArrayList<>(this.presets.size() + 1);
        added.addAll(this.presets);
        added.add(colours);
        return new ColourPresets(added);
    }

    /** Returns true when there is no preset. */
    public boolean isEmpty() {
        return this.presets.isEmpty();
    }

    /**
     * Checks a preset that a player asks to save: the server's check of the "Save preset" packet.
     * It refuses, in this order, a base that is not a dinosaur of the mod ({@link
     * EditVerdict#BASE_NOT_DINOSAUR}), a drive that has not isolated the colour gene ({@link
     * EditVerdict#COLOUR_LOCKED}) and a colour on a layer that the species has for neither sex
     * ({@link EditVerdict#COLOUR_LAYER_UNKNOWN}, which also bounds the count), the lock before the
     * layer as in {@link EditRules#check}. A layer percent outside 0 to 100 never gets here: {@link
     * LayerColour} refuses it.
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
