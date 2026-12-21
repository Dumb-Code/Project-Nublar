package net.dumbcode.projectnublar.network.c2s;

import java.util.Objects;
import java.util.function.Function;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.BaseSpecies;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.EditContext;
import net.dumbcode.projectnublar.api.dinosaur.EditRules;
import net.dumbcode.projectnublar.api.dinosaur.EditVerdict;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.NamedVariants;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;

/**
 * Client-to-server: the Edit tab's wish for the Sequencer's genome. Field order on the wire: the
 * DinoData ({@link DinoData#WISH_STREAM_CODEC}), the BlockPos (as on 1.20.1), then the view version
 * and the request number as var-ints (F1.5b Task 16). The layer colours travel in the codec since
 * F1.5; a layer percent outside 0 to 100, or more donors or gene values than the wish holds, fails
 * the decode ({@link LayerColour}, {@link DinoData#MAX_WISH_DONORS}), so such a packet never
 * reaches {@link #handle}.
 *
 * <p>The server checks that the sender has this Sequencer's menu open and that the block is a
 * Sequencer, then that the wish was made on the Sequencer's view version now (D927), then checks
 * the wish against the drive in the slot ({@link EditRules#check}, F1.5 Task 10). It stores its own
 * copy of a wish that passes and refuses any other.
 *
 * @param info the wish for the Sequencer's genome
 * @param pos the Sequencer's master position
 * @param viewVersion the version of the view that the edit began on; -1 with no view
 * @param request the client's number of this send, which the server's answer carries
 */
public record UpdateEditInfoPacket(DinoData info, BlockPos pos, int viewVersion, int request)
        implements CustomPacketPayload {
    /** The payload id's path, for the log. */
    private static final String ID = "update_edit_info";

    /** The payload id; the same id as on 1.20.1. */
    public static final Type<UpdateEditInfoPacket> TYPE = new Type<>(Constants.modLoc(ID));

    /** What the server does with its verdict: nothing until the loader's set-up sets it. */
    private static ServerAnswer serverAnswer = ServerAnswer.NONE;

    /** The DinoData, the position, the view version, then the request number. */
    public static final StreamCodec<RegistryFriendlyByteBuf, UpdateEditInfoPacket> STREAM_CODEC =
            StreamCodec.composite(
                    DinoData.WISH_STREAM_CODEC,
                    UpdateEditInfoPacket::info,
                    BlockPos.STREAM_CODEC,
                    UpdateEditInfoPacket::pos,
                    ByteBufCodecs.VAR_INT,
                    UpdateEditInfoPacket::viewVersion,
                    ByteBufCodecs.VAR_INT,
                    UpdateEditInfoPacket::request,
                    UpdateEditInfoPacket::new);

    /**
     * Sets what the server does with its verdict on each wish that reaches its Sequencer: each
     * loader's common set-up sets it to send the player the answer ({@code EditAnswers.edit}, F1.5b
     * Task 16). Set once at set-up, read on the server thread.
     *
     * @param answer answers the player who sent the packet
     */
    public static void setServerAnswer(ServerAnswer answer) {
        serverAnswer = Objects.requireNonNull(answer, "answer");
    }

    @Override
    public Type<UpdateEditInfoPacket> type() {
        return TYPE;
    }

    /**
     * Applies the wish on the server thread (the loader adapter enqueues it). Does nothing and logs
     * one debug line when the sender has no menu of this Sequencer open or the block is no
     * Sequencer. A wish of another view version is refused with {@link EditVerdict#STALE_VIEW}
     * before the check, and the Sequencer sends its genome again, so the screen that waits for its
     * sent candidate lets go. Else the Sequencer checks the wish against its drive ({@link
     * SequencerBlockEntity#applyEdit}). A refusal logs the player, the position and the reason
     * ({@link SequencerPayloadChecks}); the answer hook tells the sender the verdict, also {@code
     * OK} ({@link #setServerAnswer}). The detail of {@link EditVerdict#COLOUR_LINKED_FOLLOWER} is
     * the layer name of the follower's lead.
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
        EditVerdict verdict;
        String detail = "";
        if (viewVersion != sequencer.viewVersion()) {
            verdict = EditVerdict.STALE_VIEW;
            sequencer.resyncGenome();
        } else {
            BaseSpecies base = BaseSpecies.of(info.getBaseDino(), species);
            verdict = sequencer.applyEdit(info, base);
            if (verdict == EditVerdict.COLOUR_LINKED_FOLLOWER) {
                DriveData drive =
                        DriveData.fromStack(sequencer.getItem(SequencerMachine.SLOT_STORAGE));
                detail =
                        NamedVariants.leadOfFollowerEditedAlone(
                                        info, sequencer.getDinoData(), EditContext.of(drive, base))
                                .map(VariantLayer::layer)
                                .orElse("");
            }
        }
        if (verdict != EditVerdict.OK) {
            SequencerPayloadChecks.logRefusal(ID, sender, sequencer, verdict);
        }
        serverAnswer.answered(sender, sender.containerMenu.containerId, request, verdict, detail);
    }
}
