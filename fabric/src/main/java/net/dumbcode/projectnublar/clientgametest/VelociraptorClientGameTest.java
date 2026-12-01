package net.dumbcode.projectnublar.clientgametest;

import java.util.List;
import java.util.UUID;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.world.entity.Entity;

/**
 * Observes a Velociraptor for five seconds, then freezes its movement with {@code NoAI} and
 * moves it to a fixed spot. In {@code velociraptor_after_5s.png}, one living raptor stands
 * side-on in the centre of the frame on flat grass, five blocks from the player.
 */
public final class VelociraptorClientGameTest implements FabricClientGameTest {
    /** Ticks the raptor gets to run its AI and animations before the screenshot (5 seconds). */
    private static final int OBSERVE_TICKS = 100;
    private static final int CAMERA_SETTLE_TICKS = 5;
    private static final String RAPTOR = "@e[type=projectnublar:velociraptor,limit=1]";
    private static final String SCREENSHOT = "velociraptor_after_5s";

    /** Captures the raptor after it has run its AI for five seconds. */
    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(VelociraptorClientGameTest.class)) {
            return;
        }
        // Creative, so a raptor that attacks cannot kill the player and end the scene early.
        try (TestSingleplayerContext world = context.worldBuilder()
                .adjustSettings(ClientGameTestScreenshots::configureWorld)
                .create()) {
            world.getConnection().waitForChunksRender();
            world.getServer().runCommand(
                    "execute as @p at @s run summon projectnublar:velociraptor ^ ^ ^5");
            world.getConnection().waitForClientboundEntityUpdates(EntityInit.VELOCIRAPTOR.get());

            context.waitTicks(OBSERVE_TICKS);
            UUID raptor = requireLivingRaptor(world);
            frameRaptor(context, world);
            ClientGameTestScreenshots.requireEntityInView(context, raptor, SCREENSHOT);
            ClientGameTestScreenshots.capture(context, SCREENSHOT);
            requireLivingRaptor(world);
        }
    }

    private static void frameRaptor(ClientGameTestContext context, TestSingleplayerContext world) {
        // Stop movement after the observation period and place the animal across the camera.
        world.getServer().runCommand(
                "data merge entity " + RAPTOR + " {NoAI:1b,Motion:[0.0d,0.0d,0.0d]}");
        world.getServer().runCommand("tp @p 0.5 -60 -4.5 0 12");
        world.getConnection().waitForChunksDownload();
        world.getServer().runCommand("tp " + RAPTOR + " 0.5 -60 0.5 90 0");
        world.getConnection().waitForClientboundEntityUpdates(EntityInit.VELOCIRAPTOR.get());
        world.getConnection().waitForChunksRender();
        context.waitTicks(CAMERA_SETTLE_TICKS);
    }

    private static UUID requireLivingRaptor(TestSingleplayerContext world) {
        return world.getServer().computeOnServer(server -> {
            List<? extends Entity> living = server.overworld()
                    .getEntities(EntityInit.VELOCIRAPTOR.get(), Entity::isAlive);
            if (living.size() != 1) {
                throw new IllegalStateException("Expected 1 live velociraptor after "
                        + OBSERVE_TICKS + " ticks, found " + living.size());
            }
            return living.getFirst().getUUID();
        });
    }
}
