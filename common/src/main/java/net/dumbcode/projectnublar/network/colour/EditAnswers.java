package net.dumbcode.projectnublar.network.colour;

import net.dumbcode.projectnublar.api.dinosaur.EditVerdict;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMenu;
import net.dumbcode.projectnublar.network.s2c.EditAnswerPayload;
import net.dumbcode.projectnublar.platform.Services;
import net.minecraft.server.level.ServerPlayer;

/**
 * The server's answer to each packet of the Edit tab that reaches its Sequencer (F1.5b Task 16): it
 * sends the player who sent the packet the verdict with the number of the request ({@link
 * EditAnswerPayload}), and no other player, so the Edit tab ends the wait of that very Apply or
 * save. After a stale request ({@link EditVerdict#STALE_VIEW}) it first sends the player the menu's
 * changed slots and then the Sequencer's view ({@link EditViews}), and the answer last: the view
 * never arrives before the drive that it stands for, as packets keep their order. Each loader's
 * common set-up hands {@link #edit} to {@code UpdateEditInfoPacket.setServerAnswer} and {@link
 * #preset} to {@code SaveColourPresetPacket.setServerAnswer}. The server thread only.
 */
public final class EditAnswers {
    private EditAnswers() {
        throw new AssertionError("No EditAnswers instances");
    }

    /**
     * Answers an edit packet.
     *
     * @param player the player who sent the packet
     * @param containerId the id of the player's open menu
     * @param number the client's number of the request
     * @param verdict {@link EditVerdict#OK}, or why the server refused it
     * @param detail a short text for the reason; empty for none
     */
    public static void edit(
            ServerPlayer player, int containerId, int number, EditVerdict verdict, String detail) {
        send(
                player,
                new EditAnswerPayload(
                        containerId, EditAnswerPayload.Request.EDIT, number, verdict, detail));
    }

    /**
     * Answers a "Save preset".
     *
     * @param player the player who sent the packet
     * @param containerId the id of the menu in the packet
     * @param number the client's number of the save
     * @param verdict {@link EditVerdict#OK}, or why the server refused it
     * @param detail a short text for the reason; empty for none
     */
    public static void preset(
            ServerPlayer player, int containerId, int number, EditVerdict verdict, String detail) {
        send(
                player,
                new EditAnswerPayload(
                        containerId, EditAnswerPayload.Request.PRESET, number, verdict, detail));
    }

    private static void send(ServerPlayer player, EditAnswerPayload answer) {
        if (answer.verdict() == EditVerdict.STALE_VIEW
                && player.containerMenu instanceof SequencerMenu menu
                && menu.containerId == answer.containerId()
                && menu.machine() instanceof SequencerBlockEntity sequencer) {
            // A drive swapped in this tick is not on the client yet: its slot goes first.
            menu.broadcastChanges();
            EditViews.send(player, menu.containerId, sequencer);
        }
        Services.NETWORK.sendToPlayer(player, answer);
    }
}
