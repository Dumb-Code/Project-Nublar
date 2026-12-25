package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.stream.LongStream;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.WindowSize;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.DinoGroup;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.GroupManager;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.JoinGroup;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.LeaderJourney;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.client.GraphicsPreset;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * What a herd on a journey costs, in the flat world and in a regular world of a fixed seed with its
 * hills, trees, water and mobs: 12 Gallimimus, the largest natural herd, and 36 in three bands. The
 * herd walks through the view of a camera beside its way, in 2560 x 1440 pixels, on Fancy with 16
 * chunks and with every graphics option at its most and 32 chunks. {@link FramePerformance} says
 * what each number means; each line also has the ticks of the server and the latency of the player.
 *
 * <p>The test only logs times. It fails when no herd forms or when the leader does not get on its
 * way.
 *
 * <p>Opt-in, as it takes long: the test runs only when the selection names it.
 */
public final class HerdTravelCostClientGameTest implements FabricClientGameTest {
    private static final WindowSize LARGE_WINDOW = new WindowSize(2560, 1440, 4);
    private static final int FANCY_CHUNKS = 16;

    private static final int HERD = 12;
    private static final int BANDS = 36;

    /** +200 % is the factor 3 for the 12 of the species record. */
    private static final double SOCIAL_EDIT = 200;

    private static final double LEADER_AGGRESSION = 50;
    private static final int COLUMNS = 6;
    private static final double GRID_STEP = 2.4;
    private static final int FORMING_ROUNDS = 4;

    private static final int GOAL_BLOCKS = 160;
    private static final int HEADINGS = 16;

    /**
     * Even enough for the start of a herd, with no tree on it, and for its goal against the start.
     */
    private static final int START_RISE = 3;

    private static final int GOAL_RISE = 16;
    private static final int SEARCH_STEP = 16;
    private static final int SEARCH_RINGS = 12;

    // The camera stands beside the first part of the way.
    private static final double WATCHED_BLOCKS = 25;
    private static final double CAMERA_BESIDE = 38;
    private static final double CAMERA_ABOVE = 16;

    private static final int TIMED_FRAMES = 4000;

    /** At least 10 seconds, so 200 ticks of the server, however fast the frames are. */
    private static final long TIMED_NANOS = 10_000_000_000L;

    private static final double LEAST_WAY_BLOCKS = 10;

    /** The part of a herd that must walk before a stage begins: one or two may stand at a tree. */
    private static final double LEAST_WALKING = 0.8;

    /** An animal that goes less than this in a tick stands, in blocks. */
    private static final double WALKING_BLOCKS = 0.02;

    private static final long LATE_NANOS = 50_000_000L;
    private static final int SETTLE_TICKS = 20;
    private static final int WALK_TIMEOUT_TICKS = 1_600;
    private static final int CLIENT_TIMEOUT_TICKS = 400;
    private static final int CHUNK_TIMEOUT_TICKS = 24_000;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRunOptIn(getClass())) {
            return;
        }
        try (Restore _ = FramePerformance.fixedSettings(context)) {
            try (TestSingleplayerContext world = CrowdCostClientGameTest.createWorld(context)) {
                new Run(context, world, "FLAT WORLD").all();
            }
            try (TestSingleplayerContext world =
                    CrowdCostClientGameTest.createRegularWorld(context)) {
                new Run(context, world, "REGULAR WORLD").all();
            }
        }
    }

    /** The ground where a herd starts, and the place that it goes to. */
    private record Way(BlockPos start, BlockPos goal) {
        Vec3 direction() {
            return Vec3.atLowerCornerOf(this.goal.subtract(this.start).atY(0)).normalize();
        }
    }

    /** The times of all ticks of the server while a stage runs. Server thread only. */
    private static final class ServerTicks {
        private long[] nanos = new long[1024];
        private int count;
        private boolean isRunning;

        ServerTicks() {
            // Fabric keeps a listener for the whole run, so a stage switches it on and off.
            ServerTickEvents.START_SERVER_TICK.register(server -> {
                if (this.isRunning && server.getTickCount() > 1) {
                    add(lastTick(server));
                }
            });
        }

        /** The time of the tick before this one: the server notes it when the tick is over. */
        private static long lastTick(MinecraftServer server) {
            long[] times = server.getTickTimesNanos();
            return times[Math.floorMod(server.getTickCount() - 1, times.length)];
        }

        private void add(long time) {
            if (this.count == this.nanos.length) {
                this.nanos = Arrays.copyOf(this.nanos, 2 * this.count);
            }
            this.nanos[this.count++] = time;
        }

        void start() {
            this.count = 0;
            this.isRunning = true;
        }

        String stop() {
            this.isRunning = false;
            require(this.count > 0, "The server had no tick");
            long[] sorted = LongStream.of(this.nanos).limit(this.count).sorted().toArray();
            StringBuilder late = new StringBuilder();
            int lateCount = 0;
            for (int i = 0; i < this.count; i++) {
                if (this.nanos[i] > LATE_NANOS) {
                    lateCount++;
                    late.append(" %d: %.0f ms".formatted(i, this.nanos[i] / 1e6));
                }
            }
            return "%d server ticks of %.1f / %.1f / %.1f ms (median / 95 %% / longest), %d over 50 ms%s"
                    .formatted(
                            this.count,
                            sorted[this.count / 2] / 1e6,
                            sorted[this.count * 95 / 100] / 1e6,
                            sorted[this.count - 1] / 1e6,
                            lateCount,
                            lateCount == 0 ? "" : " (tick of the stage and its time:" + late + ")");
        }
    }

    /** The stages in one world. GameTest thread only. */
    private static final class Run {
        private final StillAnimalScene scene;
        private final ClientGameTestContext context;
        private final String world;
        private final ServerTicks ticks = new ServerTicks();
        private final Way way;
        private final List<UUID> herd = new ArrayList<>();

        private Run(ClientGameTestContext context, TestSingleplayerContext world, String name) {
            this.scene = new StillAnimalScene(context, world);
            this.context = context;
            this.world = name;
            this.scene.eggs.input.command("time set 1000");
            this.scene.eggs.input.command("weather clear");
            this.way = this.scene.eggs.onServer(Run::findWay);
        }

        void all() {
            try (Restore _ = this.scene.noHud();
                    Restore _ = this.scene.eggs.processor.window(LARGE_WINDOW)) {
                lookAtTheWay();
                // Java compiles the code of the walk in the first herd, so that one has no line.
                walk(HERD, null);
                try (Restore _ =
                        FramePerformance.graphics(
                                this.context, GraphicsPreset.FANCY, FANCY_CHUNKS)) {
                    stages("FANCY");
                }
                try (Restore _ = FramePerformance.mostGraphics(this.context)) {
                    stages("EVERY SETTING AT ITS MOST");
                }
            }
        }

        private void stages(String graphics) {
            String where = this.world + ", " + graphics;
            FramePerformance.logSettings(this.context, "herd travel, " + where);
            lookAtTheWay();
            try (FramePerformance frames = timer()) {
                time(frames, "herd travel, empty view, " + where);
            }
            walk(HERD, "herd travel, 12 Gallimimus, " + where);
            walk(BANDS, "herd travel, 36 Gallimimus in bands, " + where);
        }

        /** Lets a herd walk through the view, times it, and takes it away. */
        private void walk(int size, @Nullable String name) {
            spawn(size);
            Vec3 start = this.scene.eggs.onServer(this::setOff);
            awaitWalk(name, size);
            try (FramePerformance frames = timer()) {
                time(frames, name == null ? "warm-up" : name);
            }
            if (name != null) {
                ClientGameTestScreenshots.capture(
                        this.context,
                        "f22_travel_"
                                + this.world.substring(0, 4).toLowerCase(Locale.ROOT)
                                + "_"
                                + size);
            }
            double walked = walkedFrom(start);
            require(
                    walked >= LEAST_WAY_BLOCKS,
                    "%s: the leader of %d walked %.1f blocks only"
                            .formatted(this.world, size, walked));
            clear();
        }

        /**
         * Waits until the last band has set off too: until then the rear bands stand, and a stage
         * would time a herd of which a part only walks.
         */
        private void awaitWalk(@Nullable String name, int size) {
            int walking = 0;
            for (int waited = 0; waited < WALK_TIMEOUT_TICKS; waited += SETTLE_TICKS) {
                this.context.waitTicks(SETTLE_TICKS);
                walking = this.scene.eggs.onServer(this::walking);
                if (walking >= size * LEAST_WALKING) {
                    return;
                }
            }
            throw new IllegalStateException(
                    "%s, %s: only %d of %d walk"
                            .formatted(this.world, name == null ? "warm-up" : name, walking, size));
        }

        /** How many animals of the herd walk in this tick. */
        private int walking(ServerLevel level) {
            int count = 0;
            for (UUID id : this.herd) {
                if (level.getEntity(id) instanceof Dinosaur animal
                        && animal.position().subtract(animal.oldPosition()).horizontalDistance()
                                > WALKING_BLOCKS) {
                    count++;
                }
            }
            return count;
        }

        private double walkedFrom(Vec3 start) {
            return this.scene.eggs.onServer(level -> leader(level).position().distanceTo(start));
        }

        private void time(FramePerformance frames, String name) {
            frames.begin(name);
            int first =
                    this.scene.eggs.onServer(level -> {
                        this.ticks.start();
                        return walking(level);
                    });
            long end = System.nanoTime() + TIMED_NANOS;
            frames.until((_, count) -> count >= TIMED_FRAMES && System.nanoTime() >= end);
            String server =
                    this.scene.eggs.onServer(level ->
                            this.ticks.stop()
                                    + "; walking at the start %d and at the end %d of %d; "
                                            .formatted(first, walking(level), this.herd.size())
                                    + latency(level));
            frames.end(() -> server);
        }

        private static String latency(ServerLevel level) {
            ServerPlayer player = level.players().getFirst();
            return "latency " + player.connection.latency() + " ms";
        }

        private FramePerformance timer() {
            return FramePerformance.start(this.context, List.of(EntityInit.GALLIMIMUS.get()));
        }

        // The herd.

        private void spawn(int size) {
            this.scene.eggs.onServer(level -> {
                Vec3 ahead = this.way.direction();
                Vec3 beside = new Vec3(-ahead.z, 0, ahead.x);
                for (int i = 0; i < size; i++) {
                    double back = i / COLUMNS * GRID_STEP;
                    double side = (i % COLUMNS - (COLUMNS - 1) / 2.0) * GRID_STEP;
                    Vec3 place =
                            Vec3.atBottomCenterOf(this.way.start)
                                    .subtract(ahead.scale(back))
                                    .add(beside.scale(side));
                    this.herd.add(add(level, place, ahead, i == 0, size > HERD && i < 2));
                }
                formHerd(level);
                return size;
            });
            this.context.waitFor(
                    client -> this.herd.stream().allMatch(id -> client.level.getEntity(id) != null),
                    CLIENT_TIMEOUT_TICKS);
        }

        private static UUID add(
                ServerLevel level, Vec3 place, Vec3 ahead, boolean leads, boolean makesRoom) {
            Dinosaur animal = EntityInit.GALLIMIMUS.get().create(level, EntitySpawnReason.EVENT);
            require(animal != null, "No Gallimimus");
            BlockPos ground = ground(level, BlockPos.containing(place));
            float yaw = (float) Math.toDegrees(Math.atan2(-ahead.x, ahead.z));
            animal.snapTo(place.x, ground.getY(), place.z, yaw, 0F);
            animal.setYBodyRot(yaw);
            animal.setYHeadRot(yaw);
            DinoData genome = new DinoData();
            genome.setBaseDino(EntityInit.GALLIMIMUS.get());
            genome.setBasePercentage(100);
            genome.setGeneValue(GeneInit.GENDER.get(), 1D);
            genome.setGeneValue(GeneInit.AGGRESSION.get(), leads ? LEADER_AGGRESSION : 0D);
            genome.setGeneValue(GeneInit.SOCIAL.get(), makesRoom ? SOCIAL_EDIT : 0D);
            animal.prepareSpawn(genome, 1);
            require(level.addFreshEntity(animal), animal + " was not added");
            return animal.getUUID();
        }

        /** Lets the animals join, the first two first: either can found the herd. */
        private void formHerd(ServerLevel level) {
            List<Dinosaur> animals = new ArrayList<>();
            for (UUID id : this.herd) {
                animals.add((Dinosaur) level.getEntity(id));
            }
            for (int joined : new int[] {2, animals.size()}) {
                for (int round = 0; round < FORMING_ROUNDS; round++) {
                    for (Dinosaur animal : animals.subList(0, joined)) {
                        new JoinGroup<Dinosaur>().tryStart(level, animal, level.getGameTime());
                    }
                }
            }
            DinoGroup group = GroupManager.groupOf(animals.getFirst());
            require(
                    group != null && group.size() == animals.size(),
                    "The " + animals.size() + " are not one herd");
        }

        private Vec3 setOff(ServerLevel level) {
            Dinosaur leader = leader(level);
            Vec3 goal = Vec3.atBottomCenterOf(this.way.goal);
            // With no height, as a journey of its own: then the leader goes in legs of 24 blocks.
            Vec3 far = new Vec3(goal.x, Double.NaN, goal.z);
            require(LeaderJourney.beginRoam(leader, far), "The leader starts no journey");
            return leader.position();
        }

        private Dinosaur leader(ServerLevel level) {
            for (UUID id : this.herd) {
                if (level.getEntity(id) instanceof Dinosaur animal
                        && GroupManager.isLeader(animal)) {
                    return animal;
                }
            }
            throw new IllegalStateException("The herd has no leader");
        }

        private void clear() {
            this.scene.eggs.onServer(level -> {
                for (UUID id : this.herd) {
                    if (level.getEntity(id) instanceof Dinosaur animal) {
                        animal.discard();
                    }
                }
                return true;
            });
            this.context.waitFor(
                    client -> this.herd.stream().allMatch(id -> client.level.getEntity(id) == null),
                    CLIENT_TIMEOUT_TICKS);
            this.herd.clear();
        }

        // The land.

        private void lookAtTheWay() {
            Vec3 ahead = this.way.direction();
            Vec3 watched = Vec3.atBottomCenterOf(this.way.start).add(ahead.scale(WATCHED_BLOCKS));
            Vec3 eye = watched.add(-ahead.z * CAMERA_BESIDE, CAMERA_ABOVE, ahead.x * CAMERA_BESIDE);
            this.scene.eggs.input.stand(eye, watched);
            FramePerformance.awaitChunks(this.context, this.scene.eggs.world, CHUNK_TIMEOUT_TICKS);
        }

        /** Finds even, dry ground near the start of the world with dry ground to go to. */
        private static Way findWay(ServerLevel level) {
            BlockPos middle = level.getRespawnData().pos();
            for (int ring = 0; ring <= SEARCH_RINGS; ring++) {
                for (int x = -ring; x <= ring; x++) {
                    for (int z = -ring; z <= ring; z++) {
                        if (Math.max(Math.abs(x), Math.abs(z)) != ring) {
                            continue;
                        }
                        BlockPos start =
                                ground(level, middle.offset(x * SEARCH_STEP, 0, z * SEARCH_STEP));
                        Way way = isEven(level, start) ? wayFrom(level, start) : null;
                        if (way != null) {
                            return way;
                        }
                    }
                }
            }
            throw new IllegalStateException("No even ground near " + middle);
        }

        private static @Nullable Way wayFrom(ServerLevel level, BlockPos start) {
            for (int heading = 0; heading < HEADINGS; heading++) {
                double angle = 2 * Math.PI * heading / HEADINGS;
                BlockPos goal =
                        ground(
                                level,
                                start.offset(
                                        (int) Math.round(GOAL_BLOCKS * Math.cos(angle)),
                                        0,
                                        (int) Math.round(GOAL_BLOCKS * Math.sin(angle))));
                BlockPos half =
                        ground(
                                level,
                                new BlockPos(
                                        (start.getX() + goal.getX()) / 2,
                                        0,
                                        (start.getZ() + goal.getZ()) / 2));
                if (isDry(level, goal)
                        && isDry(level, half)
                        && Math.abs(goal.getY() - start.getY()) <= GOAL_RISE) {
                    return new Way(start, goal);
                }
            }
            return null;
        }

        private static boolean isEven(ServerLevel level, BlockPos start) {
            int side = (int) (COLUMNS * GRID_STEP);
            for (int x = -side; x <= side; x++) {
                for (int z = -side; z <= side; z++) {
                    BlockPos place = ground(level, start.offset(x, 0, z));
                    if (!isDry(level, place)
                            || hasLeavesAbove(level, place)
                            || Math.abs(place.getY() - start.getY()) > START_RISE) {
                        return false;
                    }
                }
            }
            return true;
        }

        /** Also true on the trunk of a tree, which counts as ground. */
        private static boolean hasLeavesAbove(ServerLevel level, BlockPos ground) {
            return level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, ground).getY()
                    > ground.getY();
        }

        private static boolean isDry(ServerLevel level, BlockPos ground) {
            return level.getFluidState(ground.below()).isEmpty();
        }

        /** Loads the chunk of the place: it can be new land. */
        private static BlockPos ground(ServerLevel level, BlockPos place) {
            level.getChunk(place);
            return level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, place);
        }
    }
}
