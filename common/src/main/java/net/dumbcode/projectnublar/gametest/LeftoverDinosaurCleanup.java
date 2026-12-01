package net.dumbcode.projectnublar.gametest;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.server.MinecraftServer;

/**
 * The guard of the herd GameTests' clean-up of leftover dinosaurs
 * ({@code HerdGameTests.removeLeftoverDinosaurs}). The clean-up discards every dinosaur near a
 * test's arena. On the GameTest server those are the animals that earlier tests left; in a world
 * that players use, they would be the players' animals. The clean-up therefore runs only on the
 * GameTest server, and the tests that need it refuse to run anywhere else.
 */
final class LeftoverDinosaurCleanup {
    private static final String REFUSAL = "This test leaves a herd beside its arena for the"
            + " clean-up of leftover dinosaurs, which runs only on the GameTest server.";

    private LeftoverDinosaurCleanup() {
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
     * ({@link #allowedOn}). Call it as the first statement of a test that needs the clean-up.
     */
    static void require(GameTestHelper helper) {
        if (!allowedOn(helper.getLevel().getServer().getClass())) {
            helper.fail(REFUSAL);
        }
    }
}
