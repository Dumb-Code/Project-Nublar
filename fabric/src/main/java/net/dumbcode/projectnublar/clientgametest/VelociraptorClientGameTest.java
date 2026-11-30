package net.dumbcode.projectnublar.clientgametest;

import net.dumbcode.projectnublar.registry.EntityInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState.SelectedGameMode;
import net.minecraft.world.entity.Entity;

/**
 * Spawns a velociraptor in front of the player in a new flat world, lets it live for a few
 * seconds, and saves a screenshot. The test fails if the raptor does not reach the client or is
 * gone after the wait.
 */
public final class VelociraptorClientGameTest implements FabricClientGameTest {
    /** Ticks the raptor gets to run its AI and animations before the screenshot (5 seconds). */
    private static final int OBSERVE_TICKS = 100;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(VelociraptorClientGameTest.class)) {
            return;
        }
        // Creative, so a raptor that attacks cannot kill the player and end the scene early.
        try (TestSingleplayerContext world = context.worldBuilder()
                .adjustSettings(settings -> settings.setGameMode(SelectedGameMode.CREATIVE))
                .create()) {
            world.getConnection().waitForChunksRender();
            world.getServer().runCommand(
                    "execute as @p at @s run summon projectnublar:velociraptor ^ ^ ^5");
            world.getConnection().waitForClientboundEntityUpdates(EntityInit.VELOCIRAPTOR.get());

            context.waitTicks(OBSERVE_TICKS);
            // The raptor walks around while it waits: turn the camera to it for the screenshot.
            world.getServer().runCommand("execute as @p at @s facing entity"
                    + " @e[type=projectnublar:velociraptor,limit=1,sort=nearest] eyes"
                    + " run tp @s ~ ~ ~ ~ ~");
            world.getConnection().waitForClientboundPackets();
            context.waitTicks(2);
            context.takeScreenshot("velociraptor_after_5s");
            checkRaptorAlive(world);
        }
    }

    private static void checkRaptorAlive(TestSingleplayerContext world) {
        int alive = world.getServer().computeOnServer(server -> server.overworld()
                .getEntities(EntityInit.VELOCIRAPTOR.get(), Entity::isAlive)
                .size());
        if (alive != 1) {
            throw new IllegalStateException(
                    "Expected 1 live velociraptor after " + OBSERVE_TICKS + " ticks, found " + alive);
        }
    }
}
