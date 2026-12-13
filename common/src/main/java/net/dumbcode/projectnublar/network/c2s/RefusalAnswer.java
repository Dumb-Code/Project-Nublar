package net.dumbcode.projectnublar.network.c2s;

import net.dumbcode.projectnublar.api.dinosaur.EditVerdict;
import net.minecraft.server.level.ServerPlayer;

/**
 * What the server does after its check refused a packet of the Edit tab (F1.5 Task 20): each
 * loader's common set-up sets it on {@link UpdateEditInfoPacket#setRefusalAnswer} and {@link
 * SaveColourPresetPacket#setRefusalAnswer}, to tell the player why. A hook, so this package names
 * neither the refusal payload nor the platform service, which would close a package cycle.
 */
@FunctionalInterface
public interface RefusalAnswer {
    /** Does nothing: the answer until the loader's set-up sets one. */
    RefusalAnswer NONE = (player, containerId, verdict) -> {};

    /**
     * Takes a refusal.
     *
     * @param player the player who sent the packet
     * @param containerId the id of the player's open menu
     * @param verdict why; never OK
     */
    void refused(ServerPlayer player, int containerId, EditVerdict verdict);
}
