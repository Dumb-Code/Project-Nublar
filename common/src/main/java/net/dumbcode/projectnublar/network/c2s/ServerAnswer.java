package net.dumbcode.projectnublar.network.c2s;

import net.dumbcode.projectnublar.api.dinosaur.EditVerdict;
import net.minecraft.server.level.ServerPlayer;

/**
 * What the server does with its verdict on a packet of the Edit tab (F1.5b Task 16): each loader's
 * common set-up sets it on {@link UpdateEditInfoPacket#setServerAnswer} and {@link
 * SaveColourPresetPacket#setServerAnswer}, to answer the player who sent the packet. A hook, so
 * this package names neither the answer payload nor the platform service, which would close a
 * package cycle.
 */
@FunctionalInterface
public interface ServerAnswer {
    /** Does nothing: the answer until the loader's set-up sets one. */
    ServerAnswer NONE = (player, containerId, number, verdict, detail) -> {};

    /**
     * Takes the verdict on one request that reached its Sequencer.
     *
     * @param player the player who sent the packet
     * @param containerId the id of the player's open menu
     * @param number the client's number of the request
     * @param verdict {@link EditVerdict#OK}, or why the server refused the request
     * @param detail a short text for the reason; empty for none
     */
    void answered(
            ServerPlayer player, int containerId, int number, EditVerdict verdict, String detail);
}
