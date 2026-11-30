package net.dumbcode.projectnublar.gametest;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.server.MinecraftServer;

/**
 * The guard of the GameTests that replace the species records ({@code SpeciesRegistry.replace}).
 * The records are static, so a replace reaches every loaded animal of the server, not only the
 * test's own. Run with {@code /test run} in a normal world, such a test would change the living
 * animals there; these tests therefore run only on the GameTest server.
 */
final class SpeciesRecordSwap {
    private static final String REFUSAL = "This test replaces the species records of every loaded"
            + " animal. It runs only on the GameTest server.";

    private SpeciesRecordSwap() {
        throw new AssertionError("no instances");
    }

    /**
     * Returns true only for the GameTest server ({@link GameTestServer}) and its subclasses: both
     * loaders' GameTest runs use that class, and a world that players use never does.
     */
    static boolean allowedOn(Class<? extends MinecraftServer> serverClass) {
        return GameTestServer.class.isAssignableFrom(serverClass);
    }

    /**
     * Fails the test at once, before it changes anything, when its server is not allowed
     * ({@link #allowedOn}). Call it as the first statement of a test that replaces the records.
     */
    static void require(GameTestHelper helper) {
        if (!allowedOn(helper.getLevel().getServer().getClass())) {
            helper.fail(REFUSAL);
        }
    }
}
