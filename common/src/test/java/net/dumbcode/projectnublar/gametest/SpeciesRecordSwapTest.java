package net.dumbcode.projectnublar.gametest;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.dedicated.DedicatedServer;
import org.junit.jupiter.api.Test;

/**
 * The servers on which a GameTest may replace the species records ({@link SpeciesRecordSwap}):
 * only the GameTest server, never a server that players use.
 */
class SpeciesRecordSwapTest {

    @Test
    void theGameTestServerIsAllowed() {
        assertTrue(SpeciesRecordSwap.allowedOn(GameTestServer.class));
    }

    @Test
    void aDedicatedServerIsRefused() {
        assertFalse(SpeciesRecordSwap.allowedOn(DedicatedServer.class));
    }

    @Test
    void theBaseServerClassIsRefused() {
        assertFalse(SpeciesRecordSwap.allowedOn(MinecraftServer.class));
    }
}
