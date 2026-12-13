package net.dumbcode.projectnublar.network.colour;

import net.dumbcode.projectnublar.api.dinosaur.EditVerdict;
import net.dumbcode.projectnublar.network.s2c.EditRefusalPayload;
import net.dumbcode.projectnublar.platform.Services;
import net.minecraft.server.level.ServerPlayer;

/**
 * The server's answer to a refused packet of the Edit tab (F1.5 Task 20): it sends the player the
 * reason ({@link EditRefusalPayload}), so the Edit tab shows it and ends the wait of its Apply or
 * its save. Each loader's common set-up hands {@link #edit} to {@code
 * UpdateEditInfoPacket.setRefusalAnswer} and {@link #preset} to {@code
 * SaveColourPresetPacket.setRefusalAnswer}. The server thread only.
 */
public final class EditRefusals {
    private EditRefusals() {
        throw new AssertionError("No instances");
    }

    /**
     * Sends the player why the server's check refused their edit packet.
     *
     * @param player the player who sent the packet
     * @param containerId the id of the player's open menu
     * @param verdict why; never OK
     */
    public static void edit(ServerPlayer player, int containerId, EditVerdict verdict) {
        send(player, containerId, EditRefusalPayload.Request.EDIT, verdict);
    }

    /**
     * Sends the player why the server's check refused their "Save preset".
     *
     * @param player the player who sent the packet
     * @param containerId the id of the menu in the packet
     * @param verdict why; never OK
     */
    public static void preset(ServerPlayer player, int containerId, EditVerdict verdict) {
        send(player, containerId, EditRefusalPayload.Request.PRESET, verdict);
    }

    private static void send(
            ServerPlayer player,
            int containerId,
            EditRefusalPayload.Request request,
            EditVerdict verdict) {
        Services.NETWORK.sendToPlayer(
                player, new EditRefusalPayload(containerId, request, verdict));
    }
}
