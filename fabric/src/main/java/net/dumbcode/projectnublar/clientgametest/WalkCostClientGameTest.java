package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.AnimalScene.EAST;
import static net.dumbcode.projectnublar.clientgametest.AnimalScene.GROUND_Y;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.clientgametest.GaitMixClientGameTest.Model;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.entity.dinosaur.BlockReads;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.client.GraphicsPreset;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.phys.Vec3;

/**
 * Opt-in frame and server timings for the two journey grids of WalkCostGameTests.
 *
 * <p>{@code f22_cost_five_species} shows twenty of each of five species walking across the field,
 * with three rows of stone walls, alternating lanes and gates, and a shallow pond. {@code
 * f22_cost_gallimimus} shows the same field with a hundred Gallimimus. In both views all four
 * corners of the grid should be visible from above.
 */
public final class WalkCostClientGameTest implements FabricClientGameTest {
    private static final int SIDE = 10;
    private static final int COUNT = SIDE * SIDE;
    private static final int MIN_MOVED = 90;
    private static final int INTERVAL = 2_400;
    private static final int FRAMES = 1_000;
    private static final List<Integer> PARTNER = List.of(2, 3, 0, 1, 6, 7, 4, 5, 9, 8);
    private static final List<Model> MIXED =
            List.of(Model.FEMALE, Model.TRIKE, Model.BRACHIO, Model.RAPTOR, Model.DILO);
    private static final Vec3 CENTRE = new Vec3(55, GROUND_Y, 55);

    // Fabric keeps the listener. Only UUIDs and grid coordinates survive between server ticks.
    private static boolean registered;
    private static List<Walker> active = List.of();

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRunOptIn(getClass())) {
            return;
        }
        try (Restore _ = FramePerformance.fixedSettings(context);
                TestSingleplayerContext world = CrowdCostClientGameTest.createWorld(context)) {
            AnimalScene scene = new AnimalScene(context, world);
            StillAnimalScene still = new StillAnimalScene(context, world);
            try (Restore _ = still.eggs.processor.window(CrowdCostClientGameTest.LARGE_WINDOW);
                    Restore _ =
                            FramePerformance.graphics(
                                    context,
                                    GraphicsPreset.FANCY,
                                    CrowdCostClientGameTest.FANCY_CHUNKS);
                    Restore _ = scene.hiddenHudView(105)) {
                scene.lookFrom(CENTRE.add(0, 55, -1), CENTRE);
                FramePerformance.awaitChunks(context, world, 24_000);
                build(scene);
                measure(scene, MIXED, "five_species");
                measure(scene, List.of(Model.GALLI), "gallimimus");
            }
        }
    }

    private static void build(AnimalScene scene) {
        for (int x : List.of(22, 66, 99)) {
            scene.fill(
                    new BlockPos(x, GROUND_Y, 0), new BlockPos(x, GROUND_Y + 3, 111), Blocks.STONE);
            for (int row = 0; row < SIDE; row++) {
                int z = 4 + 11 * row;
                scene.fill(
                        new BlockPos(x, GROUND_Y, z),
                        new BlockPos(x, GROUND_Y + 3, z + 3),
                        Blocks.AIR);
                if (row % 2 == 0) {
                    for (int wall : List.of(z - 1, z + 4)) {
                        scene.fill(
                                new BlockPos(x - 3, GROUND_Y, wall),
                                new BlockPos(x + 3, GROUND_Y + 3, wall),
                                Blocks.STONE);
                    }
                } else {
                    scene.world
                            .getServer()
                            .runOnServer(server -> {
                                var gate =
                                        Blocks.OAK_FENCE_GATE
                                                .defaultBlockState()
                                                .setValue(FenceGateBlock.FACING, Direction.EAST)
                                                .setValue(FenceGateBlock.OPEN, true);
                                for (int i = 0; i < 4; i++) {
                                    server.overworld()
                                            .setBlock(
                                                    new BlockPos(x, GROUND_Y, z + i),
                                                    gate,
                                                    Block.UPDATE_CLIENTS);
                                }
                            });
                }
            }
        }
        scene.fill(
                new BlockPos(46, GROUND_Y - 2, 65),
                new BlockPos(53, GROUND_Y - 2, 68),
                Blocks.STONE);
        scene.fill(
                new BlockPos(46, GROUND_Y - 1, 65),
                new BlockPos(53, GROUND_Y - 1, 68),
                Blocks.WATER);
    }

    private static void measure(AnimalScene scene, List<Model> models, String name) {
        var context = scene.context;
        List<EntityType<?>> types = new ArrayList<>();
        for (Model model : models) {
            types.add(model.body.type());
        }
        FramePerformance.logSettings(context, "flat walk " + name + ", FANCY");
        List<Walker> walkers =
                scene.world
                        .getServer()
                        .computeOnServer(server -> {
                            if (!registered) {
                                ServerTickEvents.END_SERVER_TICK.register(game -> {
                                    for (Walker walker : active) {
                                        walker.step(game.overworld());
                                    }
                                });
                                registered = true;
                            }
                            List<Walker> grid = new ArrayList<>(COUNT);
                            for (int row = 0; row < SIDE; row++) {
                                for (int column = 0; column < SIDE; column++) {
                                    Model model = models.get((column + 2 * row) % models.size());
                                    grid.add(new Walker(server.overworld(), model, column, row));
                                }
                            }
                            return grid;
                        });
        try (FramePerformance frames = FramePerformance.start(context, types)) {
            context.waitFor(client ->
                    walkers.stream()
                            .allMatch(walker ->
                                    client.level.getEntity(walker.id) instanceof Dinosaur));
            context.waitTicks(40);
            context.runOnClient(_ -> ServerPace.restart());
            scene.world.getServer().runOnServer(_ -> active = walkers);
            frames.moving(
                    "100 walking adults " + name,
                    (_, count) -> count >= FRAMES && ServerPace.ticks() >= INTERVAL,
                    COUNT,
                    ServerPace::text);
            int moved = scene.world.getServer().computeOnServer(_ -> report(name, walkers));
            ClientGameTestScreenshots.capture(context, "f22_cost_" + name);
            require(moved >= MIN_MOVED, name + " only " + moved + " walked");
        } finally {
            scene.world
                    .getServer()
                    .runOnServer(server -> {
                        active = List.of();
                        for (Walker walker : walkers) {
                            if (server.overworld().getEntity(walker.id)
                                    instanceof Dinosaur animal) {
                                animal.discard();
                            }
                        }
                    });
            context.waitFor(client ->
                    walkers.stream()
                            .noneMatch(walker -> client.level.getEntity(walker.id) != null));
        }
    }

    private static int report(String name, List<Walker> walkers) {
        int moved = 0;
        int issued = 0;
        int arrived = 0;
        for (Walker walker : walkers) {
            if (walker.moved) {
                moved++;
            }
            issued += walker.issued;
            arrived += walker.arrived;
        }
        Constants.LOG.info(
                "Walk cost {} moved={} issued={} arrived={}", name, moved, issued, arrived);
        return moved;
    }

    private static BlockPos place(int column, int row) {
        return new BlockPos(5 + 11 * column, GROUND_Y, 5 + 11 * row);
    }

    /** One order at a time, retrying a request deferred by the normal path budget. */
    private static final class Walker {
        private final UUID id;
        private final Vec3 start;
        private final List<BlockPos> goals;
        private final double half;
        private final double pace;
        private int leg;
        private int ticks;
        private int idle;
        private int issued;
        private int arrived;
        private boolean ordered;
        private boolean moved;

        Walker(ServerLevel level, Model model, int column, int row) {
            int otherX = PARTNER.get(column);
            int otherZ = PARTNER.get(row);
            this.goals =
                    List.of(
                            place(otherX, row),
                            place(otherX, otherZ),
                            place(column, otherZ),
                            place(column, row));
            Dinosaur animal = model.create(level, CENTRE, EAST);
            this.half = BlockReads.cells(animal.getBbWidth()) / 2.0;
            this.start = middle(this.goals.getLast());
            animal.snapTo(this.start.x, GROUND_Y, this.start.z, EAST, 0);
            require(level.addFreshEntity(animal), "Cannot add " + model);
            this.id = animal.getUUID();
            this.pace = animal.getSpeciesData().movement().walkSpeed().orElseThrow() / 20;
        }

        private Vec3 middle(BlockPos goal) {
            return new Vec3(goal.getX() + this.half, GROUND_Y, goal.getZ() + this.half);
        }

        void step(ServerLevel level) {
            Dinosaur animal = (Dinosaur) level.getEntity(this.id);
            this.moved |= animal.position().distanceTo(this.start) > 1;
            var navigation = animal.getNavigation();
            BlockPos goal = this.goals.get(this.leg);
            BlockPos from = this.goals.get((this.leg + 3) % 4);
            double deadline = Math.ceil(Math.sqrt(from.distSqr(goal)) * 1.5 / this.pace) + 200;
            // A deferred path request retries the same order.
            if (this.ticks == 0) {
                this.issued++;
            }
            if (this.ticks++ < deadline) {
                if (!this.ordered) {
                    var path = navigation.createPath(goal, 0);
                    if (path == null) {
                        return;
                    }
                    if (path.canReach()) {
                        navigation.moveTo(path, 1);
                        this.ordered = true;
                        return;
                    }
                } else if (!navigation.isDone()) {
                    this.idle = 0;
                    return;
                } else if (animal.position().distanceTo(middle(goal)) <= this.half + 0.5) {
                    this.arrived++;
                } else if (++this.idle < 20) {
                    return;
                }
            }
            navigation.stop();
            this.leg = (this.leg + 1) % 4;
            this.ticks = 0;
            this.idle = 0;
            this.ordered = false;
        }
    }
}
