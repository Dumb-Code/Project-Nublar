package net.dumbcode.projectnublar.gametest;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.dedicated.DedicatedServer;
import org.junit.jupiter.api.Test;

/**
 * The servers on which a herd GameTest may remove the dinosaurs near its arena
 * ({@link LeftoverDinosaurCleanup}): only the GameTest server, never a server that players use.
 */
class LeftoverDinosaurCleanupTest {

    @Test
    void theGameTestServerIsAllowed() {
        assertTrue(LeftoverDinosaurCleanup.allowedOn(GameTestServer.class));
    }

    @Test
    void aDedicatedServerIsRefused() {
        assertFalse(LeftoverDinosaurCleanup.allowedOn(DedicatedServer.class));
    }

    @Test
    void theBaseServerClassIsRefused() {
        assertFalse(LeftoverDinosaurCleanup.allowedOn(MinecraftServer.class));
    }
}
