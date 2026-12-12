package net.dumbcode.projectnublar.network.c2s;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.Function;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.BaseSpecies;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.EditRules;
import net.dumbcode.projectnublar.api.dinosaur.EditVerdict;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.inventory.AbstractContainerMenu;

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
    /** The payload id; the same id as on 1.20.1. */
    public static final Type<UpdateEditInfoPacket> TYPE = new Type<>(Constants.modLoc("update_edit_info"));

    /** The DinoData, then the position. */
    public static final StreamCodec<RegistryFriendlyByteBuf, UpdateEditInfoPacket> STREAM_CODEC = StreamCodec.composite(
            DinoData.STREAM_CODEC, UpdateEditInfoPacket::info,
            BlockPos.STREAM_CODEC, UpdateEditInfoPacket::pos,
            UpdateEditInfoPacket::new);

    /**
     * The refusal reasons that each open menu has logged at warn level (decision 28): the first
     * refusal of a reason per open menu warns, later ones go to the debug level, so a hostile
     * client cannot flood the log. A closed menu's entry goes with the menu. The server thread
     * only.
     */
    private static final Map<AbstractContainerMenu, Set<EditVerdict>> warnedReasons =
            new WeakHashMap<>();

    @Override
    public Type<UpdateEditInfoPacket> type() {
        return TYPE;
    }

    /**
     * Applies the wish on the server thread (the loader adapter enqueues it). Does nothing and logs
     * one debug line when the sender has no menu of this Sequencer open or the block is no
     * Sequencer. Else the Sequencer checks the wish against its drive ({@link
     * SequencerBlockEntity#applyEdit}); a refusal logs the player, the position and the reason.
     *
     * @param sender the player who sent the packet
     * @param species the species record of a dinosaur, as the server holds it
     */
    public void handle(ServerPlayer sender, Function<EntityType<?>, SpeciesData> species) {
        if (!(sender.containerMenu instanceof SequencerMenu menu) || !pos.equals(menu.pos())) {
            Constants.LOG.debug("Ignored update_edit_info from {}: no sequencer menu open at {}", sender.getName().getString(), pos);
            return;
        }
        if (!(sender.level().getBlockEntity(pos) instanceof SequencerBlockEntity sequencer)) {
            Constants.LOG.debug("Ignored update_edit_info from {}: no sequencer at {}", sender.getName().getString(), pos);
            return;
        }
        BaseSpecies base = BaseSpecies.of(info.getBaseDino(), species);
        EditVerdict verdict = sequencer.applyEdit(info, base);
        if (verdict != EditVerdict.OK) {
            logRefusal(sender, menu, verdict);
        }
    }

    /** Logs a refusal: at warn level the first time the menu has this reason, else at debug. */
    private void logRefusal(ServerPlayer sender, AbstractContainerMenu menu, EditVerdict reason) {
        String player = sender.getName().getString();
        if (isFirstRefusal(menu, reason)) {
            Constants.LOG.warn("Refused update_edit_info from {} at {}: {}", player, pos, reason);
        } else {
            Constants.LOG.debug("Refused update_edit_info from {} at {}: {}", player, pos, reason);
        }
    }

    /**
     * Returns true the first time an open menu has this refusal reason, and records it.
     *
     * @param menu the sender's open menu
     * @param reason the reason of the refusal
     */
    private static boolean isFirstRefusal(AbstractContainerMenu menu, EditVerdict reason) {
        Set<EditVerdict> warned =
                warnedReasons.computeIfAbsent(menu, key -> EnumSet.noneOf(EditVerdict.class));
        return warned.add(reason);
    }
}
