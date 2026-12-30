package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.UUID;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The run clip of a Gallimimus, as the camera behind it sees it (F1.14 P46).
 *
 * <ul>
 *   <li>{@code f114_p46_run_0.png} to {@code _3.png}: the tail and the hips of one Gallimimus that
 *       runs away from the camera, seen from behind and a little from above, three ticks apart. The
 *       top of the tail is one clean surface: no corner of the part below it comes through.
 * </ul>
 */
public final class GallimimusRunClientGameTest implements FabricClientGameTest {
    private static final int SETTLE_TICKS = 5;
    private static final int RUN_Z = 12;
    private static final int RUN_BLOCKS = 30;
    private static final int RUN_START_TICKS = 60;
    private static final int RUN_PICTURES = 4;
    private static final int RUN_STEP_TICKS = 3;

    /** From the end of the tail to the hips. */
    private static final double REAR_BLOCKS = 3;

    private static final double MIN_POSE_CHANGE = 0.05;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(GallimimusRunClientGameTest.class)) {
            return;
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            AnimalScene scene = new AnimalScene(context, world);
            try (Restore _ = scene.narrowView()) {
                UUID id =
                        scene.spawnWithNoWill(
                                EntityInit.GALLIMIMUS.get(),
                                1,
                                new Vec3(0.5, AnimalScene.GROUND_Y, RUN_Z + 0.5),
                                AnimalScene.EAST);
                BakedSkins.await(context, id);
                context.waitTicks(SETTLE_TICKS);
                scene.runOnServer(
                        id,
                        animal -> {
                            var way =
                                    animal.getNavigation()
                                            .createPath(
                                                    new BlockPos(
                                                            RUN_BLOCKS,
                                                            AnimalScene.GROUND_Y,
                                                            RUN_Z),
                                                    0);
                            require(way != null && way.canReach(), "No way for the run: " + way);
                            animal.getNavigation().moveTo(way, animal.runModifier());
                        });
                scene.waitForClient(
                        id,
                        animal -> GaitMixClientGameTest.phase(animal).shareAt(1) >= 0.99,
                        RUN_START_TICKS,
                        "the run fills the mix");
                // The run clip needs some ticks to come in.
                context.waitTicks(SETTLE_TICKS);
                scene.input.command("tick freeze");
                context.waitFor(client -> client.level.tickRateManager().isFrozen());
                DrawnAnimal before = null;
                for (int picture = 0; picture < RUN_PICTURES; picture++) {
                    before = photographRun(scene, id, picture, before);
                    stepRun(scene, id);
                }
            }
        }
    }

    /** Requires the legs in a new pose, and pictures the rear half of the animal. */
    private static DrawnAnimal photographRun(
            AnimalScene scene, UUID id, int picture, @Nullable DrawnAnimal before) {
        String name = "f114_p46_run_" + picture;
        require(
                scene.onClient(
                        id, animal -> GaitMixClientGameTest.phase(animal).shareAt(1) >= 0.99),
                name + " is below the run pace");
        require(
                scene.onClient(id, AnimalScene::clips).contains(AnimalScene.GAIT),
                name + ": the legs stand");
        DrawnAnimal drawn =
                scene.onClient(id, animal -> DrawnAnimal.of(Minecraft.getInstance(), animal, 1));
        require(
                before == null || drawn.farthest(before) > MIN_POSE_CHANGE,
                name + ": the legs do not move");
        AABB rear = scene.onClient(id, animal -> drawn.westEnd(animal.position(), REAR_BLOCKS));
        scene.look(rear, new Vec3(-1, 0.6, 0.3));
        scene.capture(name, id);
        return drawn;
    }

    private static void stepRun(AnimalScene scene, UUID id) {
        int age = scene.onClient(id, animal -> animal.tickCount);
        scene.input.command("tick step " + RUN_STEP_TICKS);
        scene.waitForClient(
                id,
                animal -> animal.tickCount >= age + RUN_STEP_TICKS,
                RUN_START_TICKS,
                "the frozen world makes its steps");
    }
}
