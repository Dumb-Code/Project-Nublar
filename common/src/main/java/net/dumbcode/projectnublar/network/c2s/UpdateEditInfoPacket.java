package net.dumbcode.projectnublar.network.c2s;

import java.util.Objects;
import java.util.function.Function;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.BaseSpecies;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.EditRules;
import net.dumbcode.projectnublar.api.dinosaur.EditVerdict;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;

/**
 * Client-to-server: the Edit tab's wish for the Sequencer's genome. Field order on the wire: the
 * DinoData ({@link DinoData#STREAM_CODEC}), then the BlockPos (as on 1.20.1). The layer colours
 * travel in the codec since F1.5; a layer percent outside 0 to 100 fails the decode ({@link
 * LayerColour}), so such a packet never reaches {@link #handle}.
 *
 * <p>The server checks that the sender has this Sequencer's menu open and that the block is a
 * Sequencer, then checks the wish against the drive in the slot ({@link EditRules#check}, F1.5
 * Task 10). It stores its own copy of a wish that passes and refuses any other.
 *
 * @param info the wish for the Sequencer's genome
 * @param pos the Sequencer's master position
 */
public record UpdateEditInfoPacket(DinoData info, BlockPos pos) implements CustomPacketPayload {
    /** The payload id's path, for the log. */
    private static final String ID = "update_edit_info";

    /** The payload id; the same id as on 1.20.1. */
    public static final Type<UpdateEditInfoPacket> TYPE = new Type<>(Constants.modLoc(ID));

    /** What the server does after a refusal: nothing until the loader's set-up sets it. */
    private static RefusalAnswer refusalAnswer = (player, containerId, verdict) -> {};

    /** The DinoData, then the position. */
    public static final StreamCodec<RegistryFriendlyByteBuf, UpdateEditInfoPacket> STREAM_CODEC = StreamCodec.composite(
            DinoData.STREAM_CODEC, UpdateEditInfoPacket::info,
            BlockPos.STREAM_CODEC, UpdateEditInfoPacket::pos,
            UpdateEditInfoPacket::new);

    /**
     * Sets what the server does after its check refused a packet: each loader's common set-up
     * sets it to send the player the reason ({@code EditRefusals.answer}, F1.5 Task 20). A hook,
     * so this package names neither the payload nor the platform service, which would close a
     * package cycle. Set once at set-up, read on the server thread.
     *
     * @param answer tells the player who sent a refused packet why
     */
    public static void setRefusalAnswer(RefusalAnswer answer) {
        refusalAnswer = Objects.requireNonNull(answer, "answer");
    }

    @Override
    public Type<UpdateEditInfoPacket> type() {
        return TYPE;
    }

    /**
     * Applies the wish on the server thread (the loader adapter enqueues it). Does nothing and logs
     * one debug line when the sender has no menu of this Sequencer open or the block is no
     * Sequencer. Else the Sequencer checks the wish against its drive ({@link
     * SequencerBlockEntity#applyEdit}); a refusal logs the player, the position and the reason
     * ({@link SequencerPayloadChecks}), and the refusal hook tells the player why ({@link
     * #setRefusalAnswer}).
     *
     * @param sender the player who sent the packet
     * @param species the species record of a dinosaur, as the server holds it
     */
    public void handle(ServerPlayer sender, Function<EntityType<?>, SpeciesData> species) {
        SequencerBlockEntity sequencer =
                SequencerPayloadChecks.openSequencer(
                        sender, ID, pos, menu -> pos.equals(menu.pos()));
        if (sequencer == null) {
            return;
        }
        BaseSpecies base = BaseSpecies.of(info.getBaseDino(), species);
        EditVerdict verdict = sequencer.applyEdit(info, base);
        if (verdict != EditVerdict.OK) {
            SequencerPayloadChecks.logRefusal(ID, sender, sequencer, verdict);
            refusalAnswer.refused(sender, sender.containerMenu.containerId, verdict);
        }
    }

    /** What the server does after its check refused an edit packet. */
    @FunctionalInterface
    public interface RefusalAnswer {
        /**
         * Takes a refusal.
         *
         * @param player the player who sent the packet
         * @param containerId the id of the player's open menu
         * @param verdict why; never OK
         */
        void refused(ServerPlayer player, int containerId, EditVerdict verdict);
    }
}
