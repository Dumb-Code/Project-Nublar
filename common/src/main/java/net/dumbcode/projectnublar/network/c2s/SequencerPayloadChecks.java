package net.dumbcode.projectnublar.network.c2s;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.EditVerdict;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.jetbrains.annotations.Nullable;

/**
 * The server's checks that the Sequencer's Edit-tab payloads share ({@link UpdateEditInfoPacket},
 * {@link SaveColourPresetPacket}): the sender has the Sequencer's screen open and the block is a
 * Sequencer, and the log rule of a refusal (decision 28). The server thread only.
 */
final class SequencerPayloadChecks {
    /**
     * The refusal reasons that each open menu has logged at warn level (decision 28): the first
     * refusal of a reason per open menu warns, later ones go to the debug level, so a hostile
     * client cannot flood the log. A closed menu's entry goes with the menu.
     */
    private static final Map<AbstractContainerMenu, Set<EditVerdict>> warnedReasons =
            new WeakHashMap<>();

    private SequencerPayloadChecks() {
        throw new AssertionError("No SequencerPayloadChecks instances");
    }

    /**
     * Returns the Sequencer whose screen the sender has open, when the open menu is a Sequencer
     * menu that {@code isNamed} accepts and the block at its position is a Sequencer. Else it
     * returns null and logs one debug line.
     *
     * @param sender the player who sent the payload
     * @param payload the payload's id, for the log
     * @param named what the payload names (a position or a menu id), for the log
     * @param isNamed whether the open menu is the one that the payload names
     * @return the Sequencer, or null
     */
    static @Nullable SequencerBlockEntity openSequencer(
            ServerPlayer sender, String payload, Object named, Predicate<SequencerMenu> isNamed) {
        String player = sender.getName().getString();
        SequencerMenu menu = OpenMenus.usable(sender, SequencerMenu.class);
        if (menu == null || !isNamed.test(menu)) {
            Constants.LOG.debug(
                    "Ignored {} from {}: no sequencer menu open for {}", payload, player, named);
            return null;
        }
        if (!(sender.level().getBlockEntity(menu.pos())
                instanceof SequencerBlockEntity sequencer)) {
            Constants.LOG.debug(
                    "Ignored {} from {}: no sequencer at {}", payload, player, menu.pos());
            return null;
        }
        return sequencer;
    }

    /**
     * Logs a refusal with the player, the Sequencer's position and the reason: at warn level the
     * first time the sender's open menu has this reason, else at debug.
     *
     * @param payload the payload's id
     * @param sender the player who sent the payload; its open menu is the Sequencer's
     * @param sequencer the Sequencer that refused
     * @param reason the reason of the refusal
     */
    static void logRefusal(
            String payload,
            ServerPlayer sender,
            SequencerBlockEntity sequencer,
            EditVerdict reason) {
        String player = sender.getName().getString();
        BlockPos pos = sequencer.getBlockPos();
        if (isFirstRefusal(sender.containerMenu, reason)) {
            Constants.LOG.warn("Refused {} from {} at {}: {}", payload, player, pos, reason);
        } else {
            Constants.LOG.debug("Refused {} from {} at {}: {}", payload, player, pos, reason);
        }
    }

    /** Returns true the first time an open menu has this refusal reason, and records it. */
    private static boolean isFirstRefusal(AbstractContainerMenu menu, EditVerdict reason) {
        Set<EditVerdict> warned =
                warnedReasons.computeIfAbsent(menu, key -> EnumSet.noneOf(EditVerdict.class));
        return warned.add(reason);
    }
}
