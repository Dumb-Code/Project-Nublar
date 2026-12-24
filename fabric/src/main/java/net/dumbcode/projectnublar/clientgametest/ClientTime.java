package net.dumbcode.projectnublar.clientgametest;

import net.dumbcode.projectnublar.time.ClientClock;
import net.minecraft.client.multiplayer.ClientLevel;

/** Sets the frame of a client GameTest even when the test moves a frozen world back in time. */
final class ClientTime {
    private ClientTime() {
        throw new AssertionError("No ClientTime instances");
    }

    static void set(ClientLevel level, long gameTime) {
        level.setTimeFromServer(gameTime);
        ClientClock.restart(level);
    }
}
