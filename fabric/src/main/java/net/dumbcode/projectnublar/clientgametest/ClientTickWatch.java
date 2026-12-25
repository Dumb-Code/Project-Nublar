package net.dumbcode.projectnublar.clientgametest;

import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import org.jetbrains.annotations.Nullable;

/**
 * The one check that a client scene runs at the end of each client tick, also while a picture is
 * taken. Fabric keeps a listener for the whole run, so there is one listener here, and a scene that
 * ends takes its check away. Client thread only.
 */
final class ClientTickWatch {
    private static @Nullable Consumer<Minecraft> check;

    static {
        ClientTickEvents.END_CLIENT_TICK.register(ClientTickWatch::tick);
    }

    private ClientTickWatch() {
        throw new AssertionError("no instances");
    }

    /**
     * Sets the check; it takes the place of the one before.
     *
     * @param newCheck the check, or null for none
     */
    static void set(@Nullable Consumer<Minecraft> newCheck) {
        check = newCheck;
    }

    private static void tick(Minecraft client) {
        if (check != null) {
            check.accept(client);
        }
    }
}
