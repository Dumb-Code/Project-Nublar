package net.dumbcode.projectnublar.network.colour;

import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMenu;
import net.dumbcode.projectnublar.network.s2c.EditViewPayload;
import net.dumbcode.projectnublar.platform.Services;
import net.minecraft.server.level.ServerPlayer;

/**
 * The Edit tab's view of a Sequencer for the player of one open menu (F1.5b Task 16, D927): it
 * makes the {@link EditViewPayload} from the Sequencer and sends it. Each loader's common set-up
 * hands {@link #send} to {@link SequencerMenu#setViewSender}, as it hands the colour buttons'
 * answer to {@code SequencerMenu.setColourButtons}. The server thread only.
 */
public final class EditViews {
    private EditViews() {
        throw new AssertionError("No EditViews instances");
    }

    /**
     * Returns the view of a Sequencer for one menu.
     *
     * @param containerId the id of the menu
     * @param sequencer the Sequencer of the menu
     * @return the view: the menu id and the Sequencer's view version now
     */
    public static EditViewPayload of(int containerId, SequencerBlockEntity sequencer) {
        return new EditViewPayload(containerId, sequencer.viewVersion());
    }

    /**
     * Sends the player of one menu the view of its Sequencer.
     *
     * @param player the player of the menu
     * @param containerId the id of the menu
     * @param sequencer the Sequencer of the menu
     */
    public static void send(ServerPlayer player, int containerId, SequencerBlockEntity sequencer) {
        Services.NETWORK.sendToPlayer(player, of(containerId, sequencer));
    }
}
