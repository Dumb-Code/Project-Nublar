package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.DinoGroup;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.GroupManager;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HerdState;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.LeaderJourney;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector4f;

/**
 * Five Gallimimus forming a herd and crossing a flat field. The initial animals and one eastward
 * destination are staged on the server thread. The test starts the journey with
 * {@link LeaderJourney#beginRoam} and observes herd formation, routing and movement in game.
 * Autonomous journey start is not played by this test.
 *
 * <ul>
 * <li>{@code m0_herd_formed.png} shows five Gallimimus viewed from above near the white start
 * stripe, with their feet on the grass. A crown above one animal identifies the herd's leader.</li>
 * <li>{@code m0_herd_part_way.png} shows five separate Gallimimus viewed from above around
 * the orange halfway stripe.</li>
 * <li>{@code m0_herd_arrived.png} shows five countable Gallimimus within
 * {@value #MEMBER_GOAL_RADIUS} blocks of the midpoint of the yellow finish stripe, with the
 * orange stripe farther west toward the start.</li>
 * <li>{@code f114_p46_run_0.png} to {@code _3.png}: the tail and the hips of one Gallimimus that
 * runs away from the camera, seen from behind and a little from above, three ticks apart. The top
 * of the tail is one clean surface: no corner of the part below it comes through (F1.14 P46).</li>
 * </ul>
 *
 * <p>Budget at 20 ticks per second: 600 ticks to form and 1,100 ticks to travel and regroup
 * (85 seconds total), plus brief waits for the client to show each checkpoint. Each screenshot
 * requires five live Gallimimus within {@value #CAMERA_RADIUS} blocks and in the camera's view.
 */
public final class GallimimusHerdClientGameTest implements FabricClientGameTest {
    private static final List<BlockPos> STARTS = List.of(
            new BlockPos(7, -60, 6), new BlockPos(3, -60, 4), new BlockPos(3, -60, 8),
            new BlockPos(7, -60, 2), new BlockPos(7, -60, 10));
    private static final Vec3 GOAL = new Vec3(36.5, -60, 6.5);
    private static final int FORMATION_TICKS = 600;
    // The server test's travel estimate gives about 840 ticks over 31 blocks. Allow 31% more.
    private static final int TRAVEL_TICKS = 1100;
    private static final int SAMPLE_TICKS = 5;
    // The server refreshes the client's leader crown every 20 ticks.
    private static final int LEADER_CROWN_SETTLE_TICKS = 22;
    private static final double HALFWAY_X = 20.5D;
    private static final double MIN_CENTRE_TRAVEL_BLOCKS = 22D;
    private static final double CENTRE_GOAL_RADIUS = 6D;
    private static final double MEMBER_GOAL_RADIUS = 12D;
    private static final double CAMERA_RADIUS = 32D;
    private static final double CAMERA_HEIGHT = 12D;
    private static final double CAMERA_BACK = 6D;
    private static final double CAMERA_SIDE_OFFSET = 2D;
    private static final double CROWN_TOP_OFFSET = 1.1D;
    private static final float FRAME_EDGE = 0.95F;
    private static final double ORIGIN_TOLERANCE = 1E-6D;
    private static final int RUN_Z = 12;
    private static final int RUN_BLOCKS = 15;
    private static final int RUN_START_TICKS = 60;
    private static final int RUN_PICTURES = 4;
    private static final int RUN_STEP_TICKS = 3;
    /** From the end of the tail to the hips. */
    private static final double REAR_BLOCKS = 3;
    private static final double MIN_POSE_CHANGE = 0.05;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(GallimimusHerdClientGameTest.class)) {
            return;
        }
        try (TestSingleplayerContext world = context.worldBuilder()
                .setUseConsistentSettings(true)
                .adjustSettings(ClientGameTestScreenshots::configureWorld)
                .create()) {
            buildField(world);
            long formationStart = world.getServer().computeOnServer(
                    server -> spawnHerd(server.overworld()));
            Observation formed = await(context, world, new Checkpoint(
                    formationStart + FORMATION_TICKS,
                    observation -> hasHerdCentre(observation.herdCentre()),
                    "Five live Gallimimus never formed one herd with a single leader and centre"));
            Vec3 startingCentre = requireHerdCentre(formed);
            context.waitTicks(LEADER_CROWN_SETTLE_TICKS);
            Observation formedPicture = world.getServer().computeOnServer(
                    server -> observe(server.overworld()));
            capture(context, world, formedPicture, View.FORMED);
            long journeyStart = world.getServer().computeOnServer(
                    server -> startJourney(server.overworld()));

            long travelDeadline = journeyStart + TRAVEL_TICKS;
            Observation halfway = await(context, world, new Checkpoint(travelDeadline,
                    observation -> observation.state() == HerdState.TRAVEL
                            && observation.memberCentre().x >= HALFWAY_X,
                    "The herd never crossed the halfway stripe in TRAVEL"));
            capture(context, world, halfway, View.PART_WAY);
            Observation arrived = await(context, world, new Checkpoint(travelDeadline,
                    observation -> hasArrived(formed, startingCentre, observation),
                    "The herd did not travel 22 blocks and regroup at the yellow finish stripe"));
            capture(context, world, arrived, View.ARRIVED);
        }
        runFromBehind(context);
    }

    /** F1.14 P46: the run clip of one animal, as the camera behind it sees it. */
    private static void runFromBehind(ClientGameTestContext context) {
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            AnimalScene scene = new AnimalScene(context, world);
            try (Restore _ = scene.narrowView()) {
                UUID id = scene.spawnWithNoWill(EntityInit.GALLIMIMUS.get(), 1,
                        new Vec3(0.5, AnimalScene.GROUND_Y, RUN_Z + 0.5), AnimalScene.EAST);
                BakedSkins.await(context, id);
                context.waitTicks(SAMPLE_TICKS);
                scene.runOnServer(id, animal -> {
                    var way = animal.getNavigation().createPath(
                            new BlockPos(RUN_BLOCKS, AnimalScene.GROUND_Y, RUN_Z), 0);
                    require(way != null && way.canReach(), "No way for the run: " + way);
                    animal.getNavigation().moveTo(way, animal.runModifier());
                });
                scene.waitForClient(id, animal -> AnimalScene.clips(animal).contains("run"),
                        RUN_START_TICKS, "it runs");
                // The legs need some ticks to blend from the walk.
                context.waitTicks(SAMPLE_TICKS);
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

    /** Requires the run clip in a new pose, and pictures the rear half of the animal. */
    private static DrawnAnimal photographRun(AnimalScene scene, UUID id, int picture,
                                             @Nullable DrawnAnimal before) {
        String name = "f114_p46_run_" + picture;
        require(scene.onClient(id, AnimalScene::clips).contains("run"), name + ": no run clip");
        DrawnAnimal drawn = scene.onClient(id,
                animal -> DrawnAnimal.of(Minecraft.getInstance(), animal, 1));
        require(before == null || drawn.farthest(before) > MIN_POSE_CHANGE,
                name + ": the legs do not move");
        AABB rear = scene.onClient(id, animal -> drawn.westEnd(animal.position(), REAR_BLOCKS));
        scene.look(rear, new Vec3(-1, 0.6, 0.3));
        scene.capture(name, id);
        return drawn;
    }

    private static void stepRun(AnimalScene scene, UUID id) {
        int age = scene.onClient(id, animal -> animal.tickCount);
        scene.input.command("tick step " + RUN_STEP_TICKS);
        scene.waitForClient(id, animal -> animal.tickCount >= age + RUN_STEP_TICKS,
                RUN_START_TICKS, "the frozen world makes its steps");
    }

    private static void buildField(TestSingleplayerContext world) {
        world.getServer().runCommand("tp @p 5.5 -60 -12.5");
        world.getConnection().waitForChunksDownload();
        world.getServer().runCommand("time set noon");
        world.getServer().runCommand("fill 5 -61 0 5 -61 12 white_concrete");
        world.getServer().runCommand("fill 20 -61 0 20 -61 12 orange_concrete");
        world.getServer().runCommand("fill 36 -61 0 36 -61 12 yellow_concrete");
    }

    private static void enableCameraFlight(ServerPlayer player) {
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
    }

    private static long spawnHerd(ServerLevel level) {
        for (BlockPos start : STARTS) {
            Dinosaur animal = EntityInit.GALLIMIMUS.get().spawn(
                    level, start, EntitySpawnReason.COMMAND);
            if (animal == null) {
                throw new IllegalStateException("Gallimimus failed to spawn at " + start);
            }
            DinoData data = new DinoData();
            data.setBaseDino(EntityInit.GALLIMIMUS.get());
            data.setBasePercentage(100D);
            data.setGeneValue(GeneInit.GENDER.get(), 1D);
            data.setGeneValue(GeneInit.AGGRESSION.get(),
                    start.equals(STARTS.getFirst()) ? 50D : 0D);
            animal.setDinoData(data);
            animal.setStartingNeeds(DinoNeedsUtils.getMaxHunger(animal),
                    DinoNeedsUtils.getMaxThirst(animal),
                    (float) animal.getSpeciesData().stats().energy());
        }
        return level.getGameTime();
    }

    private static long startJourney(ServerLevel level) {
        DinoGroup group = GroupManager.groupOf(liveAnimals(level).getFirst());
        Dinosaur leader = group == null ? null : GroupManager.leaderOf(group, level);
        if (leader == null || !LeaderJourney.beginRoam(leader, GOAL)) {
            throw new IllegalStateException(
                    "The Gallimimus herd could not start its eastward trip");
        }
        return level.getGameTime();
    }

    private static List<? extends Dinosaur> liveAnimals(ServerLevel level) {
        List<? extends Dinosaur> animals = level.getEntities(EntityInit.GALLIMIMUS.get(),
                Entity::isAlive);
        if (animals.size() != STARTS.size()) {
            throw new IllegalStateException(
                    "Expected five live Gallimimus, found " + animals.size());
        }
        return animals;
    }

    private static Observation await(ClientGameTestContext context, TestSingleplayerContext world,
                                     Checkpoint checkpoint) {
        Observation observation = world.getServer().computeOnServer(
                server -> observe(server.overworld()));
        long deadline = checkpoint.deadlineTick();
        while (!checkpoint.reached().test(observation) && observation.tick() < deadline) {
            context.waitTicks((int) Math.min(SAMPLE_TICKS, deadline - observation.tick()));
            observation = world.getServer().computeOnServer(server -> observe(server.overworld()));
        }
        if (observation.tick() > deadline || !checkpoint.reached().test(observation)) {
            throw new IllegalStateException(
                    checkpoint.failure() + ". Last reading: " + observation);
        }
        return observation;
    }

    private static Observation observe(ServerLevel level) {
        List<? extends Dinosaur> animals = liveAnimals(level);
        DinoGroup group = GroupManager.groupOf(animals.getFirst());
        boolean together = group != null && group.size() == animals.size()
                && animals.stream().allMatch(animal -> GroupManager.groupOf(animal) == group)
                && animals.stream().filter(Dinosaur::isGroupLeader).count() == 1;
        Vec3 sum = Vec3.ZERO;
        double farthestFromGoal = 0D;
        for (Dinosaur animal : animals) {
            if (animal.getY() < GOAL.y - 0.5D) {
                throw new IllegalStateException(
                        "Gallimimus fell below the field at " + animal.position());
            }
            Vec3 groundPosition = new Vec3(animal.getX(), GOAL.y, animal.getZ());
            sum = sum.add(groundPosition);
            farthestFromGoal = Math.max(farthestFromGoal, groundPosition.distanceTo(GOAL));
        }
        Vec3 centre = together ? new Vec3(group.centreX(), GOAL.y, group.centreZ()) : null;
        return new Observation(level.getGameTime(), together ? group.state() : null, centre,
                sum.scale(1D / animals.size()), farthestFromGoal);
    }

    private static Vec3 requireHerdCentre(Observation observation) {
        Vec3 centre = observation.herdCentre();
        if (!hasHerdCentre(centre)) {
            throw new IllegalStateException("Gallimimus herd centre unset at tick "
                    + observation.tick() + " (centre=" + centre + ")");
        }
        return centre;
    }

    private static boolean hasHerdCentre(@Nullable Vec3 centre) {
        // The public coordinates start at the origin. The marked field is away from it.
        return centre != null && Double.isFinite(centre.x) && Double.isFinite(centre.z)
                && Math.hypot(centre.x, centre.z) >= ORIGIN_TOLERANCE;
    }

    private static boolean hasArrived(Observation formed, Vec3 startingCentre,
                                      Observation current) {
        if (current.state() != HerdState.GRAZE) {
            return false;
        }
        Vec3 centre = requireHerdCentre(current);
        return centre.distanceTo(GOAL) <= CENTRE_GOAL_RADIUS
                && centre.x - startingCentre.x >= MIN_CENTRE_TRAVEL_BLOCKS
                && current.memberCentre().x - formed.memberCentre().x >= MIN_CENTRE_TRAVEL_BLOCKS
                && current.farthestFromGoal() <= MEMBER_GOAL_RADIUS;
    }

    private static void capture(ClientGameTestContext context, TestSingleplayerContext world,
                                Observation observation, View view) {
        Vec3 centre = observation.memberCentre();
        world.getServer().runCommand(String.format(Locale.ROOT,
                "execute anchored eyes run tp @p %.2f %.2f %.2f facing %.2f %.2f %.2f",
                centre.x + CAMERA_SIDE_OFFSET, GOAL.y + CAMERA_HEIGHT, centre.z - CAMERA_BACK,
                centre.x, GOAL.y + 1D, centre.z));
        TestServerConnection connection = world.getConnection();
        world.getServer().runOnServer(server -> enableCameraFlight(connection.getServerPlayer()));
        connection.waitForClientboundPackets();
        connection.waitForChunksRender();
        context.waitTicks(2);
        connection.waitForClientboundEntityUpdates(EntityInit.GALLIMIMUS.get());
        context.runOnClient(client -> checkClientHerd(client.level.entitiesForRendering(),
                client.gameRenderer.mainCamera(), view));
        ClientGameTestScreenshots.capture(context, view.screenshot);
    }

    private static void checkClientHerd(Iterable<Entity> entities, Camera camera, View view) {
        Matrix4f viewProjection = camera.getViewRotationProjectionMatrix(new Matrix4f());
        int count = 0;
        int leaders = 0;
        for (Entity entity : entities) {
            if (entity.getType() == EntityInit.GALLIMIMUS.get()) {
                Dinosaur animal = (Dinosaur) entity;
                checkFramedAnimal(animal, camera.position(), viewProjection, view.screenshot);
                count++;
                if (animal.isGroupLeader()) {
                    leaders++;
                }
            }
        }
        if (count != STARTS.size()) {
            throw new IllegalStateException(
                    view.screenshot + " expected five client Gallimimus, found " + count);
        }
        if (view == View.FORMED && leaders != 1) {
            throw new IllegalStateException("Expected exactly one client leader crown, found "
                    + leaders + " in " + view.screenshot);
        }
    }

    private static void checkFramedAnimal(Dinosaur animal, Vec3 camera, Matrix4f viewProjection,
                                          String screenshot) {
        Vec3 feet = animal.position().subtract(camera);
        double distance = animal.position().distanceTo(camera);
        if (!animal.isAlive() || distance > CAMERA_RADIUS) {
            throw new IllegalStateException(screenshot + " needs every Gallimimus alive within "
                    + CAMERA_RADIUS + " blocks of the camera. Found one at " + animal.position()
                    + ", distance=" + distance + ", alive=" + animal.isAlive());
        }
        double crown = animal.isGroupLeader() ? CROWN_TOP_OFFSET : 0D;
        Vec3 top = feet.add(0D, animal.bodyBox().height() + crown, 0D);
        if (!insideView(feet, viewProjection) || !insideView(top, viewProjection)) {
            throw new IllegalStateException(screenshot + " would clip the Gallimimus at "
                    + animal.position() + " from camera " + camera);
        }
    }

    private static boolean insideView(Vec3 point, Matrix4f viewProjection) {
        // The camera matrix rotates and projects positions relative to the camera.
        Vector4f clip = new Vector4f((float) point.x, (float) point.y, (float) point.z, 1F)
                .mul(viewProjection);
        return clip.w > 0F && Math.abs(clip.x) <= FRAME_EDGE * clip.w
                && Math.abs(clip.y) <= FRAME_EDGE * clip.w;
    }

    private record Checkpoint(long deadlineTick, Predicate<Observation> reached, String failure) {
    }

    private record Observation(long tick, @Nullable HerdState state, @Nullable Vec3 herdCentre,
                               Vec3 memberCentre, double farthestFromGoal) {
    }

    private enum View {
        FORMED("m0_herd_formed"),
        PART_WAY("m0_herd_part_way"),
        ARRIVED("m0_herd_arrived");

        private final String screenshot;

        View(String screenshot) {
            this.screenshot = screenshot;
        }
    }
}
