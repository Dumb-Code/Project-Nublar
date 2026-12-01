package net.dumbcode.projectnublar.clientgametest;

import java.util.List;
import java.util.UUID;
import net.dumbcode.projectnublar.entity.dinosaur.carnivore.VelociraptorEntity;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

/**
 * Observes a Velociraptor for five seconds, then freezes its movement with {@code NoAI} and
 * moves it to a fixed spot. In {@code velociraptor_after_5s.png}, one living raptor stands
 * side-on in the centre of the frame on flat grass, five blocks from the player.
 */
public final class VelociraptorClientGameTest implements FabricClientGameTest {
    /** Ticks the raptor gets to run its AI and animations before the screenshot (5 seconds). */
    private static final int OBSERVE_TICKS = 100;
    private static final int CAMERA_SETTLE_TICKS = 5;
    private static final float SIDE_ON_YAW = 90.0F;
    private static final float YAW_TOLERANCE = 1.0F;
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
            frameRaptor(context, world, raptor);
            ClientGameTestScreenshots.requireEntityInView(context, raptor, SCREENSHOT);
            ClientGameTestScreenshots.capture(context, SCREENSHOT);
            requireLivingRaptor(world);
        }
    }

    private static void frameRaptor(ClientGameTestContext context, TestSingleplayerContext world,
                                    UUID id) {
        // Stop movement after the observation period and place the animal across the camera.
        world.getServer().runCommand(
                "data merge entity " + id + " {NoAI:1b,Motion:[0.0d,0.0d,0.0d]}");
        world.getServer().runCommand("tp @p 0.5 -60 -4.5 0 12");
        world.getConnection().waitForChunksDownload();
        world.getServer().runCommand("tp " + id + " 0.5 -60 0.5 " + SIDE_ON_YAW + " 0");
        // Dinosaur.setYRot eases the turn over several server ticks, even after teleporting.
        world.getServer().waitFor(server -> faceSideOn(server.overworld(), id));
        world.getConnection().waitForClientboundEntityUpdates(EntityInit.VELOCIRAPTOR.get());
        world.getConnection().waitForChunksRender();
        context.waitTicks(CAMERA_SETTLE_TICKS);
        // The client computes body yaw locally. Settle both ends of the render interpolation.
        context.runOnClient(client -> faceSideOn(client.level, id));
        context.waitFor(client -> client.level.getEntity(id) instanceof VelociraptorEntity raptor
                && isSideOn(raptor.yBodyRotO) && isSideOn(raptor.yBodyRot)
                && isSideOn(raptor.yHeadRotO) && isSideOn(raptor.getYHeadRot()));
    }

    private static boolean faceSideOn(Level level, UUID id) {
        if (!(level.getEntity(id) instanceof VelociraptorEntity raptor)) {
            throw new IllegalStateException("Missing velociraptor " + id + " for " + SCREENSHOT);
        }
        raptor.setYRot(SIDE_ON_YAW);
        raptor.setYBodyRot(SIDE_ON_YAW);
        raptor.setYHeadRot(SIDE_ON_YAW);
        return Mth.degreesDifferenceAbs(raptor.getYRot(), SIDE_ON_YAW) == 0.0F;
    }

    private static boolean isSideOn(float yaw) {
        return Mth.degreesDifferenceAbs(yaw, SIDE_ON_YAW) <= YAW_TOLERANCE;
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
