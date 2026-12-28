package net.dumbcode.projectnublar.gametest;

import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.EntityType;

import java.util.HashMap;
import java.util.Map;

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

    /**
     * Wraps a step of a test that replaces the species records: when it throws (a failed assertion
     * ends the test), the loaded records go back first, so a failed run does not leave changed
     * records for the tests after it.
     */
    static Runnable restoringSpecies(Map<EntityType<?>, SpeciesData> loaded, Runnable step) {
        return () -> {
            try {
                step.run();
            } catch (RuntimeException e) {
                // An Error skips this restore (runBeforeTestEnd still runs at the limit). A test
                // stopped from outside (/test stop, a server stop) runs neither restore: the
                // records stay changed until the next data pack reload.
                SpeciesRegistry.replace(loaded);
                throw e;
            }
        };
    }

    /** The loaded records with {@code type}'s record replaced by {@code record}. */
    static Map<EntityType<?>, SpeciesData> withRecord(
            Map<EntityType<?>, SpeciesData> loaded, EntityType<?> type, SpeciesData record) {
        Map<EntityType<?>, SpeciesData> changed = new HashMap<>(loaded);
        changed.put(type, record);
        return changed;
    }
}
