package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.AnimalScene.EAST;
import static net.dumbcode.projectnublar.clientgametest.AnimalScene.GROUND_Y;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Dinosaurs and leaves on the client (F2.2). A dinosaur walks through leaves; a large one that runs
 * breaks those that its body touches.
 *
 * <ul>
 *   <li>{@code f22_leaves_wall}: an adult Gallimimus walks from right to left through a wall of oak
 *       leaves. It is half inside: its front is out on the left, its back is still in the leaves.
 *       Its feet are on the grass.
 *   <li>{@code f22_leaves_floor}: the same animal wades through leaves that are one block high. Its
 *       feet are on the grass and not on top of the leaves.
 *   <li>{@code f22_wood_run}: an adult Tyrannosaurus runs away from the camera through a wood of
 *       leaves. Behind it is a lane as wide as its body, and chips of leaves fly.
 *   <li>{@code f22_wood_lane}: the lane from above when the animal is gone. The leaves on both
 *       sides stand. The game draws no drops from so far away.
 *   <li>{@code f22_wood_drop}: inside the lane, from near by: a sapling, a stick or an apple lies
 *       on the grass in the middle of the picture.
 *   <li>{@code f22_wood_whole}: the same kind of wood after a Tyrannosaurus walked through it: no
 *       leaf is missing.
 * </ul>
 */
public final class LeavesClientGameTest implements FabricClientGameTest {
    private static final double HEIGHT_TOLERANCE = 0.05;
    private static final int SETTLE_TICKS = 20;
    private static final int WALK_TICKS = 600;

    private static final int ROW = 12;
    private static final int WALL_FIRST = 8;
    private static final int WALL_LAST = 10;
    private static final int LOW_FIRST = 18;
    private static final int LOW_LAST = 26;
    private static final int GOAL = 32;

    /** The woods are 15 blocks wide and 12 long. */
    private static final int WOOD_FIRST = 16;

    private static final int WOOD_LAST = 27;
    private static final int WOOD_HALF_WIDTH = 7;

    /** The body of an adult Tyrannosaurus is in 4 rows of blocks. */
    private static final int WOOD_TOP = GROUND_Y + 3;

    private static final int RUN_ROW = 100;
    private static final int WALK_ROW = 200;
    private static final int END = WOOD_LAST + 8;
    private static final double AHEAD_BLOCKS = 5;

    /** A whole block that breaks makes 4 x 4 x 4 chips. */
    private static final int CHIPS_OF_A_BLOCK = 64;

    /** The leaves of a tree fall when their log is gone; these stay. */
    private static final BlockState LEAVES =
            Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(LeavesClientGameTest.class)) {
            return;
        }
        try (TestSingleplayerContext world =
                context.worldBuilder()
                        .setUseConsistentSettings(true)
                        .adjustSettings(ClientGameTestScreenshots::configureWorld)
                        .create()) {
            AnimalScene scene = new AnimalScene(context, world);
            try (Restore _ = scene.narrowView()) {
                aGallimimusWalksThroughLeaves(scene);
                aRunningTyrannosaurusBreaksALane(scene);
                aWalkingTyrannosaurusLeavesEachLeaf(scene);
            }
            scene.saveNotes("f22_leaves_notes");
        }
    }

    private static void aGallimimusWalksThroughLeaves(AnimalScene scene) {
        fillLeaves(scene, WALL_FIRST, WALL_LAST, ROW, 8, GROUND_Y + 3);
        fillLeaves(scene, LOW_FIRST, LOW_LAST, ROW, 8, GROUND_Y);
        // The near half of the leaves would hide the animal.
        scene.fill(
                new BlockPos(WALL_FIRST, GROUND_Y, ROW - 8),
                new BlockPos(LOW_LAST, GROUND_Y + 3, ROW - 1),
                Blocks.AIR);
        UUID id =
                scene.spawnWithNoWill(
                        EntityInit.GALLIMIMUS.get(), 1, new Vec3(2.5, GROUND_Y, ROW + 0.5), EAST);
        lookAcross(scene, WALL_LAST + 1);
        scene.context.waitTicks(SETTLE_TICKS);
        double highest = GROUND_Y;
        boolean isWallTaken = false;
        boolean isFloorTaken = false;
        for (int tick = 0; tick < WALK_TICKS; tick++) {
            goEast(scene, id, 1);
            scene.context.waitTick();
            Vec3 place = scene.onClient(id, Dinosaur::position);
            require(
                    Math.abs(place.y - GROUND_Y) < HEIGHT_TOLERANCE,
                    "Its height jumps in the leaves, at " + place);
            highest = Math.max(highest, place.y);
            if (!isWallTaken && place.x > WALL_LAST + 1) {
                scene.capture("f22_leaves_wall", id);
                isWallTaken = true;
                lookAcross(scene, (LOW_FIRST + LOW_LAST) / 2.0);
            }
            if (!isFloorTaken && place.x > (LOW_FIRST + LOW_LAST) / 2.0) {
                scene.capture("f22_leaves_floor", id);
                isFloorTaken = true;
            }
            require(Math.abs(place.z - ROW - 0.5) < 0.3, "It walks beside the leaves, at " + place);
            if (place.x > GOAL) {
                break;
            }
        }
        require(
                isWallTaken && isFloorTaken && scene.onClient(id, Dinosaur::getX) > GOAL,
                "It did not come through the leaves");
        scene.note(
                "  the Gallimimus was at most %.3f above the grass".formatted(highest - GROUND_Y));
        scene.discard(id);
    }

    private static void lookAcross(AnimalScene scene, double x) {
        scene.look(
                new AABB(x - 4, GROUND_Y, ROW + 0.5, x + 4, GROUND_Y + 4, ROW + 0.5),
                new Vec3(0.25, 0.15, -1));
    }

    private static void aRunningTyrannosaurusBreaksALane(AnimalScene scene) {
        lookAlong(scene, RUN_ROW);
        Set<BlockPos> wood = buildWood(scene, RUN_ROW);
        UUID id = spawnTyrannosaurus(scene, RUN_ROW);
        scene.context.waitTicks(SETTLE_TICKS);
        double run = scene.onServer(id, Dinosaur::runModifier);
        // Leaves let single ones fall all the time, so some particles are there before.
        int before = particles(scene);
        int mostParticles = 0;
        boolean isTaken = false;
        for (int tick = 0; tick < WALK_TICKS; tick++) {
            goEast(scene, id, run);
            scene.context.waitTick();
            mostParticles = Math.max(mostParticles, particles(scene));
            double x = scene.onClient(id, Dinosaur::getX);
            if (!isTaken && x > (WOOD_FIRST + WOOD_LAST) / 2.0) {
                scene.capture("f22_wood_run", id);
                isTaken = true;
            }
            if (x > END) {
                break;
            }
        }
        require(isTaken, "It did not come through the wood");
        double width = scene.onClient(id, animal -> (double) animal.getBbWidth());
        scene.discard(id);
        scene.context.waitTicks(SETTLE_TICKS);
        Set<BlockPos> gone = goneOnClient(scene, wood);
        List<Vec3> drops = dropsInWood(scene, RUN_ROW);
        lookDown(scene, RUN_ROW);
        scene.capture("f22_wood_lane");
        scene.note(
                "  the run broke %d of %d leaves, %d particles before it and at most %d, %d drops"
                        .formatted(gone.size(), wood.size(), before, mostParticles, drops.size()));
        double middle = RUN_ROW + 0.5;
        for (BlockPos leaf : wood) {
            double side = Math.abs(leaf.getZ() + 0.5 - middle);
            // A row that the body covers by less than 0.1 blocks can be on either side.
            if (side < width / 2 + 0.5 - 0.1) {
                require(gone.contains(leaf), "A leaf stands in the lane on the client: " + leaf);
            } else if (side > width / 2 + 1) {
                require(!gone.contains(leaf), "A leaf beside the lane is gone: " + leaf);
            }
        }
        require(
                mostParticles >= before + CHIPS_OF_A_BLOCK,
                "No chips of leaves on the client: " + before + ", then " + mostParticles);
        require(!drops.isEmpty(), "The leaves dropped nothing");
        Vec3 drop = drops.getFirst();
        scene.lookFrom(new Vec3(drop.x - 3, GROUND_Y + 2.5, middle), drop);
        scene.capture("f22_wood_drop");
    }

    private static void aWalkingTyrannosaurusLeavesEachLeaf(AnimalScene scene) {
        lookAlong(scene, WALK_ROW);
        Set<BlockPos> wood = buildWood(scene, WALK_ROW);
        UUID id = spawnTyrannosaurus(scene, WALK_ROW);
        scene.context.waitTicks(SETTLE_TICKS);
        int tick = 0;
        while (scene.onClient(id, Dinosaur::getX) < END) {
            require(tick++ < 2 * WALK_TICKS, "It did not come through the wood at a walk");
            goEast(scene, id, 1);
            scene.context.waitTick();
        }
        scene.discard(id);
        lookDown(scene, WALK_ROW);
        scene.capture("f22_wood_whole");
        require(goneOnClient(scene, wood).isEmpty(), "A walking Tyrannosaurus broke leaves");
    }

    private static UUID spawnTyrannosaurus(AnimalScene scene, int row) {
        return scene.spawnWithNoWill(
                EntityInit.TYRANNOSAURUS_REX.get(), 1, new Vec3(2.5, GROUND_Y, row + 0.5), EAST);
    }

    /** From behind and above, so the lane shows behind the animal. */
    private static void lookAlong(AnimalScene scene, int row) {
        scene.look(
                new AABB(WOOD_FIRST, GROUND_Y, row - 4, WOOD_LAST, GROUND_Y + 6, row + 5),
                new Vec3(-1, 0.8, -0.2));
    }

    private static void lookDown(AnimalScene scene, int row) {
        scene.look(
                new AABB(
                        WOOD_FIRST - 1,
                        GROUND_Y,
                        row - WOOD_HALF_WIDTH,
                        WOOD_LAST + 2,
                        GROUND_Y + 1,
                        row + WOOD_HALF_WIDTH + 1),
                new Vec3(-0.35, 1, 0));
    }

    private static Set<BlockPos> buildWood(AnimalScene scene, int row) {
        return fillLeaves(scene, WOOD_FIRST, WOOD_LAST, row, WOOD_HALF_WIDTH, WOOD_TOP);
    }

    private static Set<BlockPos> fillLeaves(
            AnimalScene scene, int firstX, int lastX, int row, int halfWidth, int topY) {
        Set<BlockPos> places = new HashSet<>();
        for (BlockPos pos :
                BlockPos.betweenClosed(
                        firstX, GROUND_Y, row - halfWidth, lastX, topY, row + halfWidth)) {
            places.add(pos.immutable());
        }
        scene.world
                .getServer()
                .runOnServer(server ->
                        places.forEach(pos -> server.overworld().setBlockAndUpdate(pos, LEAVES)));
        scene.world.getConnection().waitForClientboundPackets();
        return places;
    }

    private static Set<BlockPos> goneOnClient(AnimalScene scene, Set<BlockPos> leaves) {
        return scene.context.computeOnClient(client -> {
            Set<BlockPos> gone = new HashSet<>();
            for (BlockPos pos : leaves) {
                if (!client.level.getBlockState(pos).is(LEAVES.getBlock())) {
                    gone.add(pos);
                }
            }
            return gone;
        });
    }

    /** Returns how many particles the client has. The game tells it at the end of a debug line. */
    private static int particles(AnimalScene scene) {
        String count =
                scene.context.computeOnClient(client -> client.particleEngine.countParticles());
        return Integer.parseInt(count.substring(count.lastIndexOf(' ') + 1));
    }

    /** Returns the places of the items in a wood and up to 2 blocks round it. */
    private static List<Vec3> dropsInWood(AnimalScene scene, int row) {
        AABB wood =
                new AABB(
                                WOOD_FIRST,
                                GROUND_Y,
                                row - WOOD_HALF_WIDTH,
                                WOOD_LAST + 1,
                                WOOD_TOP + 1,
                                row + WOOD_HALF_WIDTH + 1)
                        .inflate(2);
        return scene.context.computeOnClient(client -> {
            List<Vec3> places = new ArrayList<>();
            for (var entity : client.level.entitiesForRendering()) {
                if (entity instanceof ItemEntity && wood.contains(entity.position())) {
                    places.add(entity.position());
                }
            }
            return places;
        });
    }

    private static void goEast(AnimalScene scene, UUID id, double speed) {
        scene.runOnServer(
                id,
                animal ->
                        animal.getMoveControl()
                                .setWantedPosition(
                                        animal.getX() + AHEAD_BLOCKS,
                                        animal.getY(),
                                        Math.floor(animal.getZ()) + 0.5,
                                        speed));
    }
}
