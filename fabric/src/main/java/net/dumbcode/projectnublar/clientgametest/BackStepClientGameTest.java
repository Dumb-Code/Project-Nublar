package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.AnimalScene.FROM_NORTH;
import static net.dumbcode.projectnublar.clientgametest.AnimalScene.GROUND_Y;
import static net.dumbcode.projectnublar.clientgametest.AnimalScene.WEST;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.UUID;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.clientgametest.DrawnPoses.Frame;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.animation.MovementGait;
import net.dumbcode.projectnublar.entity.dinosaur.animation.ReversedClip;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The legs of an animal that steps back (F1.15). An adult Tyrannosaurus and an adult Gallimimus
 * stand in a dead end that is too narrow for a turn, with the way out behind them. Each backs up
 * from right to left with its nose to the right. While its body goes back the legs play the walk
 * from its end, and in no frame of the reverse the walk that goes ahead.
 *
 * <p>{@code f115_back_step_<species>_0} and {@code _1} are {@value #PICTURE_GAP_TICKS} ticks apart:
 * a foot that is on the ground in both stands at the same place, and one in the air goes back. What
 * the animal does after the reverse is no part of the test.
 */
public final class BackStepClientGameTest implements FabricClientGameTest {
    private static final String WALK = "move.walk";

    private static final int ROW = 12;

    /** The trunk of a Tyrannosaurus needs 2 blocks on each side for a turn. */
    private static final int TYRANNOSAURUS_LANE_BLOCKS = 3;

    /** The one of a Gallimimus needs 1.2. */
    private static final int GALLIMIMUS_LANE_BLOCKS = 1;

    private static final int WALL_BLOCKS = 5;

    /** The head of a Tyrannosaurus is far ahead of its feet. */
    private static final int END_TO_FEET_BLOCKS = 8;

    private static final int LANE_BLOCKS = 20;
    private static final int GOAL_BLOCKS = 28;

    /** The pictures show the animal and this much of its way back. */
    private static final double WAY_BLOCKS = 3;

    private static final int SETTLE_TICKS = 20;
    private static final int START_TICKS = 200;
    private static final int REVERSE_TICKS = 80;
    private static final int AFTER_TICKS = 5;
    private static final int PICTURE_AFTER_TICKS = 8;
    private static final int PICTURE_GAP_TICKS = 10;

    /** A reverse of up to 60 ticks has at least so many with a back step. */
    private static final int LEAST_BACK_STEP_TICKS = 15;

    private final List<IllegalStateException> failures = new ArrayList<>();

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(BackStepClientGameTest.class)) {
            return;
        }
        try (TestSingleplayerContext world =
                context.worldBuilder()
                        .setUseConsistentSettings(true)
                        .adjustSettings(ClientGameTestScreenshots::configureWorld)
                        .create()) {
            AnimalScene scene = new AnimalScene(context, world);
            try (Restore _ = scene.narrowView()) {
                play(scene, EntityInit.TYRANNOSAURUS_REX.get(), 0, TYRANNOSAURUS_LANE_BLOCKS);
                play(scene, EntityInit.GALLIMIMUS.get(), 60, GALLIMIMUS_LANE_BLOCKS);
            } finally {
                context.runOnClient(_ -> ClientTickWatch.set(null));
            }
            scene.saveNotes("f115_back_step_notes");
        }
        if (!this.failures.isEmpty()) {
            IllegalStateException all =
                    new IllegalStateException(this.failures.size() + " of the animals failed");
            this.failures.forEach(all::addSuppressed);
            throw all;
        }
    }

    /** Plays one animal. The other still runs when it fails, and the test fails at its end. */
    private void play(
            AnimalScene scene, EntityType<? extends Dinosaur> type, int x, int laneBlocks) {
        String species = EntityType.getKey(type).getPath();
        try {
            backOut(scene, type, x, laneBlocks);
        } catch (IllegalStateException | AssertionError failure) {
            Constants.LOG.error("Failed with {}", species, failure);
            this.failures.add(new IllegalStateException("With " + species, failure));
        }
    }

    private static void backOut(
            AnimalScene scene, EntityType<? extends Dinosaur> type, int x, int laneBlocks) {
        buildLane(scene, x, laneBlocks);
        Vec3 feet = new Vec3(x + END_TO_FEET_BLOCKS + 0.5, GROUND_Y, ROW + laneBlocks / 2.0);
        // The client knows an animal only near the camera.
        scene.lookFrom(feet.add(0, 5, -20), feet);
        UUID id = scene.spawnWithNoWill(type, 1, feet, WEST);
        AABB body = scene.onClient(id, AnimalScene::modelBox);
        scene.look(body.expandTowards(WAY_BLOCKS, 0, 0), FROM_NORTH);
        scene.context.waitTicks(SETTLE_TICKS);

        String picture = "f115_back_step_" + EntityType.getKey(type).getPath() + "_";
        Reverse reverse = new Reverse(scene, id);
        scene.runOnServer(
                id, animal -> walkTo(animal, BlockPos.containing(feet.add(GOAL_BLOCKS, 0, 0))));
        scene.waitForClient(
                id,
                animal -> AnimalScene.clips(animal).contains(ReversedClip.WALK_BACK),
                START_TICKS,
                "it steps back");
        scene.context.waitTicks(PICTURE_AFTER_TICKS);
        scene.capture(picture + 0, id);
        scene.context.waitTicks(PICTURE_GAP_TICKS);
        scene.capture(picture + 1, id);
        require(scene.onClient(id, BackStepClientGameTest::isReversing), "The reverse is short");
        // In a lane the next reverse begins a tick after the last one, and a client can miss that.
        scene.waitForClient(
                id,
                animal -> !AnimalScene.clips(animal).contains(ReversedClip.WALK_BACK),
                REVERSE_TICKS,
                "the body slows down");
        scene.context.waitTicks(AFTER_TICKS);
        reverse.judge();
        scene.discard(id);
    }

    /** Builds a dead end along x. The camera sees through its wall in the north. */
    private static void buildLane(AnimalScene scene, int x, int laneBlocks) {
        int afterLane = ROW + laneBlocks;
        fillWall(scene, x, x + LANE_BLOCKS, ROW - 1, ROW - 1, Blocks.BARRIER);
        fillWall(scene, x, x + LANE_BLOCKS, afterLane, afterLane, Blocks.SMOOTH_STONE);
        fillWall(scene, x, x, ROW, afterLane - 1, Blocks.SMOOTH_STONE);
    }

    private static void fillWall(
            AnimalScene scene, int firstX, int lastX, int firstZ, int lastZ, Block block) {
        scene.fill(
                new BlockPos(firstX, GROUND_Y, firstZ),
                new BlockPos(lastX, GROUND_Y + WALL_BLOCKS - 1, lastZ),
                block);
    }

    private static void walkTo(Dinosaur animal, BlockPos goal) {
        Path path = animal.getNavigation().createPath(goal, 0);
        require(path != null && path.canReach(), "No way to " + goal + ": " + path);
        animal.getNavigation().moveTo(path, 1);
    }

    private static boolean isReversing(Dinosaur animal) {
        return animal.getEntityData().get(Dinosaur.REVERSING);
    }

    /**
     * What the body did in each client tick of a reverse, and what its legs played in each frame.
     */
    private static final class Reverse {
        private final AnimalScene scene;
        private final UUID id;
        private final DrawnPoses poses;

        /** How far the body went back in each tick of the reverse, by the age of the animal. */
        private final Map<Integer, Double> backwardByTick = new HashMap<>();

        Reverse(AnimalScene scene, UUID id) {
            this.scene = scene;
            this.id = id;
            this.poses =
                    scene.onClient(id, animal -> DrawnPoses.start(Minecraft.getInstance(), animal));
            scene.context.runOnClient(_ -> ClientTickWatch.set(this::tick));
        }

        private void tick(Minecraft client) {
            if (client.level != null
                    && client.level.getEntity(this.id) instanceof Dinosaur animal
                    && isReversing(animal)) {
                Vec3 facing = Vec3.directionFromRotation(0, animal.yBodyRot);
                Vec3 move = animal.position().subtract(animal.xo, animal.yo, animal.zo);
                this.backwardByTick.put(animal.tickCount, -move.dot(facing));
            }
        }

        /** Ends the watch and checks each frame of the reverse. */
        void judge() {
            this.scene.context.runOnClient(_ -> {
                ClientTickWatch.set(null);
                judge(this.poses.stop());
            });
        }

        private void judge(List<Frame> frames) {
            TreeSet<Integer> backStepTicks = new TreeSet<>();
            int judged = 0;
            for (Frame frame : frames) {
                int tick = (int) Math.floor(frame.age());
                Double backward = this.backwardByTick.get(tick);
                // The frame of a picture has the age of the tick after it.
                if (backward == null || frame.age() == tick) {
                    continue;
                }
                judged++;
                String what =
                        "The legs play %s at age %.2f, where the body goes back by %.4f blocks"
                                .formatted(frame.gaitClip(), frame.age(), backward);
                require(!WALK.equals(frame.gaitClip()), what);
                boolean stepsBack = ReversedClip.WALK_BACK.equals(frame.gaitClip());
                require(stepsBack == backward > MovementGait.MOVING_SPEED, what);
                if (stepsBack) {
                    backStepTicks.add(tick);
                }
            }
            this.scene.note(
                    "  %d ticks of a reverse, %d of them with a back step, in %d frames"
                            .formatted(this.backwardByTick.size(), backStepTicks.size(), judged));
            require(
                    backStepTicks.size() >= LEAST_BACK_STEP_TICKS,
                    "Only " + backStepTicks.size() + " ticks have a back step");
        }
    }
}
