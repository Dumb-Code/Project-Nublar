package net.dumbcode.projectnublar.network.c2s;

import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.BaseSpecies;
import net.dumbcode.projectnublar.api.dinosaur.ColourPresets;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.EditVerdict;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;

/**
 * Client-to-server: "Save preset" in the colour control of the Edit tab (F1.5 Task 11, D584). It
 * asks the server to save the layer colours of the player's colour try as a preset of the
 * Sequencer's base species on the drive in the slot. A preset never changes the genome. Wire
 * format: the menu id as a var-int, then the colours ({@link
 * ColourPresets#LAYER_COLOURS_STREAM_CODEC}); more than {@link DinoData#MAX_LAYER_COLOURS} colours
 * or a layer percent outside 0 to 100 fails the decode, so such a packet never reaches {@link
 * #handle}.
 *
 * <p>The server checks that the sender has this Sequencer's menu open and that the block is a
 * Sequencer, as for the edit packet ({@link SequencerPayloadChecks}), then the preset ({@link
 * ColourPresets#check}). It saves a preset that passes and refuses any other.
 *
 * @param containerId the id of the menu whose colour control asked
 * @param colours the colour of each layer of the preset
 */
public record SaveColourPresetPacket(int containerId, Map<VariantLayer, LayerColour> colours)
        implements CustomPacketPayload {
    /** The payload id's path, for the log. */
    private static final String ID = "save_colour_preset";

    /** The payload id, {@code projectnublar:save_colour_preset}. */
    public static final Type<SaveColourPresetPacket> TYPE = new Type<>(Constants.modLoc(ID));

    /** What the server does after a refusal: nothing until the loader's set-up sets it. */
    private static RefusalAnswer refusalAnswer = RefusalAnswer.NONE;

    /** The menu id, then the colours. */
    public static final StreamCodec<RegistryFriendlyByteBuf, SaveColourPresetPacket> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT,
                    SaveColourPresetPacket::containerId,
                    ColourPresets.LAYER_COLOURS_STREAM_CODEC,
                    SaveColourPresetPacket::colours,
                    SaveColourPresetPacket::new);

    /**
     * Keeps an unmodifiable copy of the colours.
     *
     * @throws NullPointerException if the colours, a key or a colour is null
     * @throws IllegalArgumentException if there are more than {@link DinoData#MAX_LAYER_COLOURS}
     *     colours
     */
    public SaveColourPresetPacket {
        colours = Map.copyOf(colours);
        if (colours.size() > DinoData.MAX_LAYER_COLOURS) {
            throw new IllegalArgumentException(
                    "A preset carries at most "
                            + DinoData.MAX_LAYER_COLOURS
                            + " colours, not "
                            + colours.size());
        }
    }

    /**
     * Sets what the server does after its check refused a save: each loader's common set-up sets it
     * to send the player the reason ({@code EditRefusals.preset}, F1.5 Task 20). Set once at
     * set-up, read on the server thread.
     *
     * @param answer tells the player who sent a refused save why
     */
    public static void setRefusalAnswer(RefusalAnswer answer) {
        refusalAnswer = Objects.requireNonNull(answer, "answer");
    }

    @Override
    public Type<SaveColourPresetPacket> type() {
        return TYPE;
    }

    /**
     * Saves the preset on the server thread (the loader adapter enqueues it). Does nothing and logs
     * one debug line when the sender has no Sequencer menu with this id open or the block is no
     * Sequencer. Else the Sequencer checks the preset against its base species and its drive
     * ({@link SequencerBlockEntity#saveColourPreset}); a refusal logs the player, the position and
     * the reason ({@link SequencerPayloadChecks}), and the refusal hook tells the player why
     * ({@link #setRefusalAnswer}).
     *
     * @param sender the player who sent the packet
     * @param species the species record of a dinosaur, as the server holds it
     */
    public void handle(ServerPlayer sender, Function<EntityType<?>, SpeciesData> species) {
        SequencerBlockEntity sequencer =
                SequencerPayloadChecks.openSequencer(
                        sender, ID, containerId, menu -> menu.containerId == containerId);
        if (sequencer == null) {
            return;
        }
        BaseSpecies base = BaseSpecies.of(sequencer.getDinoData().getBaseDino(), species);
        EditVerdict verdict = sequencer.saveColourPreset(colours, base);
        if (verdict != EditVerdict.OK) {
            SequencerPayloadChecks.logRefusal(ID, sender, sequencer, verdict);
            refusalAnswer.refused(sender, containerId, verdict);
        }
    }
}
