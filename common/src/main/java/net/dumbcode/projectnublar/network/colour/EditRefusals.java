package net.dumbcode.projectnublar.network.colour;

import net.dumbcode.projectnublar.api.dinosaur.EditVerdict;
import net.dumbcode.projectnublar.network.s2c.EditRefusalPayload;
import net.dumbcode.projectnublar.platform.Services;
import net.minecraft.server.level.ServerPlayer;

/**
 * The server's answer to a refused edit packet (F1.5 Task 20): it sends the player the reason
 * ({@link EditRefusalPayload}), so the Edit tab shows it and keeps a colour try that Apply sent.
 * Each loader's common set-up hands {@link #answer} to {@code
 * UpdateEditInfoPacket.setRefusalAnswer}. The server thread only.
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
    public static void answer(ServerPlayer player, int containerId, EditVerdict verdict) {
        Services.NETWORK.sendToPlayer(player, new EditRefusalPayload(containerId, verdict));
    }
}
