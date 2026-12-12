package net.dumbcode.projectnublar.network.s2c;

import java.util.Map;
import java.util.Objects;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.ColourPresets;
import net.dumbcode.projectnublar.api.dinosaur.ColourTrialResult;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server-to-client: the colour try that a press of Natural, Random or Reset in the Edit tab made
 * (F1.5 Task 11). The server sends it to the player who pressed, and stores nothing: the try stays
 * on the client until Apply sends it in the checked edit packet. Wire format: the menu id as a
 * var-int, the result by its id, then the colours ({@link
 * ColourPresets#LAYER_COLOURS_STREAM_CODEC}).
 *
 * <p>Immutable. The decode refuses more than {@link DinoData#MAX_LAYER_COLOURS} colours before it
 * reads one.
 *
 * @param containerId the id of the menu whose button was pressed
 * @param result which button made the try, or {@link ColourTrialResult#LOCKED}
 * @param colours the colour of each layer of the try; a layer with no entry is unset, so Reset and
 *     a locked roll carry none
 */
public record ColourTrialPayload(
        int containerId, ColourTrialResult result, Map<VariantLayer, LayerColour> colours)
        implements CustomPacketPayload {
    /** The payload id, {@code projectnublar:colour_trial}. */
    public static final Type<ColourTrialPayload> TYPE =
            new Type<>(Constants.modLoc("colour_trial"));

    /** The menu id, the result, then the colours. */
    public static final StreamCodec<RegistryFriendlyByteBuf, ColourTrialPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT,
                    ColourTrialPayload::containerId,
                    ColourTrialResult.STREAM_CODEC,
                    ColourTrialPayload::result,
                    ColourPresets.LAYER_COLOURS_STREAM_CODEC,
                    ColourTrialPayload::colours,
                    ColourTrialPayload::new);

    /**
     * Keeps an unmodifiable copy of the colours.
     *
     * @throws NullPointerException if the result, the colours, a key or a colour is null
     * @throws IllegalArgumentException if there are more than {@link DinoData#MAX_LAYER_COLOURS}
     *     colours
     */
    public ColourTrialPayload {
        Objects.requireNonNull(result, "result");
        colours = Map.copyOf(colours);
        if (colours.size() > DinoData.MAX_LAYER_COLOURS) {
            throw new IllegalArgumentException(
                    "A colour try carries at most "
                            + DinoData.MAX_LAYER_COLOURS
                            + " colours, not "
                            + colours.size());
        }
    }

    @Override
    public Type<ColourTrialPayload> type() {
        return TYPE;
    }
}
