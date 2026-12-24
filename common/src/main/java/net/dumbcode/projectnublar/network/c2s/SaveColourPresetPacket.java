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
 * format: the menu id as a var-int, the shown dinosaur, the colours ({@link
 * ColourPresets#LAYER_COLOURS_STREAM_CODEC}), then the view version and the request number as
 * var-ints (F1.5b Task 16); more than {@link DinoData#MAX_LAYER_COLOURS} colours or a layer percent
 * outside 0 to 100 fails the decode, so such a packet never reaches {@link #handle}.
 *
 * <p>The server checks that the sender has this Sequencer's menu open and that the block is a
 * Sequencer, as for the edit packet ({@link SequencerPayloadChecks}), then that the save was made
 * on the Sequencer's view version now (D927), so a preset never goes on a drive that the player did
 * not see, then the shown dinosaur ({@link SequencerBlockEntity#checkShown}), then the preset
 * ({@link ColourPresets#check}). It saves a preset that passes and refuses any other.
 *
 * @param containerId the id of the menu whose colour control asked
 * @param base the dinosaur that the Edit tab shows; it counts only while the edits on the Sequencer
 *     are of another drive that cannot make their dinosaur
 * @param colours the colour of each layer of the preset
 * @param viewVersion the version of the view that the save was made on; -1 with no view
 * @param request the client's number of this save, which the server's answer carries
 */
public record SaveColourPresetPacket(
        int containerId,
        EntityType<?> base,
        Map<VariantLayer, LayerColour> colours,
        int viewVersion,
        int request)
        implements CustomPacketPayload {
    /** The payload id's path, for the log. */
    private static final String ID = "save_colour_preset";

    /** The payload id, {@code projectnublar:save_colour_preset}. */
    public static final Type<SaveColourPresetPacket> TYPE = new Type<>(Constants.modLoc(ID));

    /** What the server does with its verdict: nothing until the loader's set-up sets it. */
    private static ServerAnswer serverAnswer = ServerAnswer.NONE;

    /** The menu id, the shown dinosaur, the colours, the view version, then the request number. */
    public static final StreamCodec<RegistryFriendlyByteBuf, SaveColourPresetPacket> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT,
                    SaveColourPresetPacket::containerId,
                    EntityType.STREAM_CODEC,
                    SaveColourPresetPacket::base,
                    ColourPresets.LAYER_COLOURS_STREAM_CODEC,
                    SaveColourPresetPacket::colours,
                    ByteBufCodecs.VAR_INT,
                    SaveColourPresetPacket::viewVersion,
                    ByteBufCodecs.VAR_INT,
                    SaveColourPresetPacket::request,
                    SaveColourPresetPacket::new);

    /**
     * Keeps an unmodifiable copy of the colours.
     *
     * @throws NullPointerException if the dinosaur, the colours, a key or a colour is null
     * @throws IllegalArgumentException if there are more than {@link DinoData#MAX_LAYER_COLOURS}
     *     colours
     */
    public SaveColourPresetPacket {
        Objects.requireNonNull(base, "base");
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
     * Sets what the server does with its verdict on each save that reaches its Sequencer: each
     * loader's common set-up sets it to send the player the answer ({@code EditAnswers.preset},
     * F1.5b Task 16). Set once at set-up, read on the server thread.
     *
     * @param answer answers the player who sent the save
     */
    public static void setServerAnswer(ServerAnswer answer) {
        serverAnswer = Objects.requireNonNull(answer, "answer");
    }

    @Override
    public Type<SaveColourPresetPacket> type() {
        return TYPE;
    }

    /**
     * Saves the preset on the server thread (the loader adapter enqueues it). Does nothing and logs
     * one debug line when the sender has no Sequencer menu with this id open or the block is no
     * Sequencer. A save of another view version is refused with {@link EditVerdict#STALE_VIEW}
     * before the check, and one for a dinosaur that the drive in the slot cannot have with the
     * reason of {@link SequencerBlockEntity#checkShown}. Else the Sequencer checks the preset
     * against its base species and its drive ({@link SequencerBlockEntity#saveColourPreset}). A
     * refusal logs the player, the position and the reason ({@link SequencerPayloadChecks}); the
     * answer hook tells the sender the verdict, also {@code OK} ({@link #setServerAnswer}).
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
        EditVerdict verdict;
        if (viewVersion != sequencer.viewVersion()) {
            verdict = EditVerdict.STALE_VIEW;
        } else {
            verdict = sequencer.checkShown(base);
            if (verdict == EditVerdict.OK) {
                EntityType<?> type = sequencer.editsInSlot(base).getBaseDino();
                verdict = sequencer.saveColourPreset(colours, base, BaseSpecies.of(type, species));
            }
        }
        if (verdict != EditVerdict.OK) {
            SequencerPayloadChecks.logRefusal(ID, sender, sequencer, verdict);
        }
        serverAnswer.answered(sender, containerId, request, verdict, "");
    }
}
