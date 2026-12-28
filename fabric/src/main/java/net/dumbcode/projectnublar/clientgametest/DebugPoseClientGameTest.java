package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.AnimalScene.EAST;
import static net.dumbcode.projectnublar.clientgametest.AnimalScene.FROM_NORTH;
import static net.dumbcode.projectnublar.clientgametest.AnimalScene.GROUND_Y;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * {@code /projectnublar debug pose} (F1.15) on a real client: an operator watches an adult
 * Tyrannosaurus and lets it roar, while the server lets it walk 8 blocks from right to left.
 *
 * <ul>
 *   <li>{@code f115_debug_pose_before}: it stands, with its mouth closed.
 *   <li>{@code f115_debug_pose_roar}: tick {@value #PICTURE_TICK} of the roar. Its mouth is wide
 *       open. It has moved to the left, and its legs do not walk.
 *   <li>{@code f115_debug_pose_after}: the roar is over, and it stands as before, on its new place.
 * </ul>
 *
 * <p>The test checks that the roar alone plays, for all of its {@value #ROAR_TICKS} ticks, and that
 * {@code debug pose stop} ends a second one.
 */
public final class DebugPoseClientGameTest implements FabricClientGameTest {
    private static final String ROAR = "roar";

    /** The roar lasts 12.06 seconds. */
    private static final int ROAR_TICKS = 242;

    private static final int PICTURE_TICK = 120;
    private static final int ROW = 12;

    /** It stops a little before the goal. */
    private static final int GOAL_BLOCKS = 10;

    private static final int WALK_BLOCKS = 8;
    private static final int SETTLE_TICKS = 20;

    /** The tip of the lower jaw comes away from the tip of the snout by this much at least. */
    private static final double OPEN_JAW_BLOCKS = 0.5;

    private static final String LOWER_JAW = "jawLower3";
    private static final String SNOUT = "snout3";

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(DebugPoseClientGameTest.class)) {
            return;
        }
        try (TestSingleplayerContext world =
                context.worldBuilder()
                        .setUseConsistentSettings(true)
                        .adjustSettings(ClientGameTestScreenshots::configureWorld)
                        .create()) {
            AnimalScene scene = new AnimalScene(context, world);
            try (Restore _ = scene.narrowView()) {
                roarOnTheWay(scene);
            } finally {
                context.runOnClient(_ -> ClientTickWatch.set(null));
            }
        }
    }

    private static void roarOnTheWay(AnimalScene scene) {
        EntityType<? extends Dinosaur> type = EntityInit.TYRANNOSAURUS_REX.get();
        // A path leads the middle of a wide body along the line between two blocks.
        double z = ROW + (int) (type.getWidth() + 1) * 0.5;
        // The client knows an animal only near the camera.
        scene.lookFrom(new Vec3(0.5, GROUND_Y + 5, z - 20), new Vec3(0.5, GROUND_Y + 2, z));
        UUID id = scene.spawnWithNoWill(type, 1, new Vec3(0.5, GROUND_Y, z), EAST);
        TestSpecies.keepMainIdle(scene.context);
        AABB body = scene.onClient(id, AnimalScene::modelBox);
        scene.look(body.expandTowards(GOAL_BLOCKS, 1, 0), FROM_NORTH);
        scene.context.waitTicks(SETTLE_TICKS);
        scene.capture("f115_debug_pose_before", id);
        DrawnAnimal closed = draw(scene, id);

        debug(scene, "watch " + id);
        Clips clips = new Clips(scene, id);
        debug(scene, "pose " + ROAR);
        scene.waitForClient(
                id, animal -> AnimalScene.clips(animal).contains(ROAR), 10, "the roar begins");
        scene.runOnServer(id, DebugPoseClientGameTest::walkOn);

        clips.await(PICTURE_TICK - 1);
        scene.capture("f115_debug_pose_roar", id);
        DrawnAnimal open = draw(scene, id);
        double jaw =
                scene.onClient(
                        id,
                        animal ->
                                ModelBones.of(animal)
                                        .bend(List.of(closed, open), LOWER_JAW, SNOUT));
        int shownIn = clips.roarTicks();
        scene.note("  the jaw opens by %.2f blocks, up to tick %d".formatted(jaw, shownIn));
        require(jaw > OPEN_JAW_BLOCKS, "The mouth is closed: " + jaw + " blocks");

        clips.await(ROAR_TICKS - 3);
        double way = scene.onServer(id, Dinosaur::getX) - 0.5;
        scene.note("  the server's animal walked %.2f blocks in the roar".formatted(way));
        scene.waitForClient(
                id, animal -> !AnimalScene.clips(animal).contains(ROAR), 10, "the roar ends");
        clips.judge();
        require(way >= WALK_BLOCKS, "The server's animal walked only " + way + " blocks");

        scene.context.waitTicks(SETTLE_TICKS);
        scene.capture("f115_debug_pose_after", id);
        stopEarly(scene, id);
        scene.saveNotes("f115_debug_pose_notes");
        scene.discard(id);
    }

    private static void stopEarly(AnimalScene scene, UUID id) {
        debug(scene, "pose " + ROAR);
        scene.waitForClient(
                id, animal -> AnimalScene.clips(animal).contains(ROAR), 10, "it roars again");
        scene.context.waitTicks(SETTLE_TICKS);
        require(
                scene.onClient(id, AnimalScene::clips).contains(ROAR),
                "The second roar is over before the stop");
        debug(scene, "pose stop");
        scene.waitForClient(
                id, animal -> !AnimalScene.clips(animal).contains(ROAR), 10, "the stop ends it");
    }

    /** Runs a {@code debug} command as the player, whom the command asks for its watch. */
    private static void debug(AnimalScene scene, String command) {
        scene.input.command("execute as @p run projectnublar debug " + command);
    }

    private static void walkOn(Dinosaur animal) {
        BlockPos goal = new BlockPos(GOAL_BLOCKS, GROUND_Y, ROW);
        Path path = animal.getNavigation().createPath(goal, 0);
        require(path != null && path.canReach(), "No way to " + goal + ": " + path);
        animal.getNavigation().moveTo(path, 1);
    }

    private static DrawnAnimal draw(AnimalScene scene, UUID id) {
        return GameDraws.ofAnimal(scene.context, id, 1).getFirst();
    }

    /**
     * The clips that the animal shows in each tick from now on, also while a picture is taken. The
     * end of the test takes the watch away.
     */
    private static final class Clips {
        private final AnimalScene scene;
        private final UUID id;

        // Written on the client thread; the test thread reads them there too.
        private final List<Set<String>> beside = new ArrayList<>();
        private int roarTicks;

        Clips(AnimalScene scene, UUID id) {
            this.scene = scene;
            this.id = id;
            scene.context.runOnClient(_ -> ClientTickWatch.set(this::tick));
        }

        private void tick(Minecraft client) {
            if (client.level == null
                    || !(client.level.getEntity(this.id) instanceof Dinosaur animal)) {
                return;
            }
            Set<String> clips = AnimalScene.clips(animal);
            if (clips.contains(ROAR)) {
                this.roarTicks++;
                if (clips.size() > 1) {
                    this.beside.add(clips);
                }
            }
        }

        int roarTicks() {
            return this.scene.context.computeOnClient(_ -> this.roarTicks);
        }

        /** Waits until the animal has roared for so many ticks. */
        void await(int ticks) {
            for (int tick = 0; tick < 2 * ROAR_TICKS && roarTicks() < ticks; tick++) {
                this.scene.context.waitTick();
            }
            require(roarTicks() >= ticks, "It roared for " + roarTicks() + " ticks only");
        }

        /** Checks the whole roar: its length, and that no other clip played beside it. */
        void judge() {
            int ticks = roarTicks();
            this.scene.note("  the roar shows in " + ticks + " ticks");
            // A count at the end of a tick misses the ticks before the first frame of the clip:
            // one tick, or two when each frame has a tick of its own.
            require(
                    ticks >= ROAR_TICKS - 2 && ticks <= ROAR_TICKS,
                    "It roared for " + ticks + " ticks");
            List<Set<String>> others =
                    this.scene.context.computeOnClient(_ -> List.copyOf(this.beside));
            require(others.isEmpty(), "Other clips play beside the roar: " + others);
        }
    }
}
