package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.clientgametest.PlacedEggLookClientGameTest.EggScene;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.WindowSize;
import net.dumbcode.projectnublar.clientgametest.StillAnimalScene.Body;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.NearestBlock;
import net.dumbcode.projectnublar.entity.dinosaur.ai.WaterSpots;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.client.GraphicsPreset;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState.WorldTypeEntry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * What a frame costs with a herd in view and without it, on one computer: the comparison of {@code
 * docs/performance-baseline.md}. The test logs numbers and takes no picture. It checks only that
 * every animal is there; no time passes or fails it. It names nothing of the baked skins, so the
 * same class also measures the older version of the mod, which drew each colour layer in a pass of
 * its own. {@link FramePerformance} says what each number means.
 *
 * <p>Two views, each first empty:
 *
 * <ul>
 *   <li>The herds of {@link HerdCostCases}, 20 Gallimimus and ten Dilophosaurus, in a window of
 *       1920 x 1080 pixels, once with the Fast and once with the Fancy graphics.
 *   <li>The {@link Crowd}: 100 unedited Gallimimus, then 140 that a player coloured, in a window of
 *       1280 x 720 pixels with the graphics of the client tests.
 *   <li>Both again in a window of 2560 x 1440 pixels with the Fancy graphics, as the lead plays,
 *       and then with every graphics option at its most and 32 chunks of distance.
 * </ul>
 *
 * <p>Each herd first stands in view once with no line, in both versions. Else the first line, that
 * of the Fast graphics, would be the one of code that Java has not compiled yet. A line in the log
 * names what the two versions do not draw alike.
 *
 * <p>All have V-Sync off and no frame limit, and but for the last one 12 chunks of render and
 * simulation distance. The page names the time 1000 and clear weather too, and so does this world.
 *
 * <p>Opt-in, as it takes long: the test runs only when the selection names it.
 */
public final class CrowdCostClientGameTest implements FabricClientGameTest {
    private static final WindowSize HERD_WINDOW = new WindowSize(1920, 1080, 4);

    /** The lead's own screen. */
    static final WindowSize LARGE_WINDOW = new WindowSize(2560, 1440, 4);

    private static final String REGULAR_SEED = "nublar";

    /** The render distance of the Fancy preset. */
    static final int FANCY_CHUNKS = 16;

    // The clearing in the regular world, round the middle of the crowd.
    private static final int CLEARING_SIDE = 42;
    private static final int CLEARING_NORTH = 50;
    private static final int CLEARING_SOUTH = 30;
    private static final int CLEARING_HEIGHT = 35;
    private static final int CLEARING_DEPTH = 5;

    /** So many layers of the clearing stay below the limit of one fill command. */
    private static final int FILL_LAYERS = 4;

    // The wall between the low camera and the crowd: it fills the whole picture.
    private static final int WALL_NORTH = 12;
    private static final int WALL_HEIGHT = 30;

    /** The ground below the camera of the herds. */
    private static final Vec3 HERD_GROUND = new Vec3(8.5, EggScene.FLOOR_Y, -28);

    // The camera of HerdCostCases, over that ground.
    private static final Vec3 HERD_EYE = HERD_GROUND.add(0, 12, 0);
    private static final Vec3 HERD_MIDDLE = HERD_GROUND.add(0, 1.5, 9.5);

    /** What the reader of two logs must know. The line is the same in both. */
    private static final String DIFFERENCES =
            "the version with baked skins and the one before it do not draw the same picture. Of"
                    + " the 100 unedited animals 32 have colours of their own with baked skins, and the"
                    + " others share those of their species; before, all 100 have their own. The male"
                    + " Dilophosaurus has new art with baked skins, with three layers fewer:"
                    + " frillsgreen, frillswhite and whiteoutline";

    private static final int UNEDITED = 100;
    private static final int EDITED = 140;

    private static final int WARM_UP_FRAMES = 200;
    private static final int TIMED_FRAMES = 300;

    /** The frames of a stage of {@link #profile}. */
    private static final int PROFILED_FRAMES = 1500;

    /** After this the first skin of a new herd is there, and one more comes in each frame. */
    private static final int SKIN_TICKS = 40;

    // The walk: the time to get going, and a place in the clearing that the camera sees.
    private static final int WALK_TICKS = 100;
    private static final int WALK_FRAMES = 1000;
    private static final int WALK_SERVER_TICKS = 600;

    // The herd stops for as long as in the acceptance line of F2.13, and then all scan again.
    private static final int STOP_TICKS = 200;

    // The dearest search: high in the air, where the sections hold nothing else.
    private static final int SEARCH_HEIGHT = 64;
    private static final int SEARCH_RADIUS = 20;
    private static final int SEARCHES = 400;
    private static final int WAKE_TICKS = 5;
    private static final double WALK_SIDE = 25;
    private static final double WALK_NORTH = 8;
    private static final double WALK_SOUTH = 25;
    private static final double LEAST_WAY_BLOCKS = 1;

    private static final int CLIENT_TIMEOUT_TICKS = 400;
    private static final int CHUNK_TIMEOUT_TICKS = 24_000;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRunOptIn(getClass())) {
            return;
        }
        try (Restore _ = FramePerformance.fixedSettings(context);
                TestSingleplayerContext world = createWorld(context)) {
            StillAnimalScene scene = new StillAnimalScene(context, world);
            scene.eggs.input.command("time set 1000");
            scene.eggs.input.command("weather clear");
            Run run = new Run(scene, Vec3.ZERO, false);
            Constants.LOG.info("Performance: {}", DIFFERENCES);
            try (Restore _ = scene.noHud()) {
                try (Restore _ = scene.eggs.processor.window(HERD_WINDOW)) {
                    run.warmUp();
                    run.herds(GraphicsPreset.FAST);
                    run.herds(GraphicsPreset.FANCY);
                }
                try (Restore _ = scene.eggs.processor.window(LARGE_WINDOW)) {
                    run.herds(GraphicsPreset.FANCY);
                    try (Restore _ = FramePerformance.graphics(context, GraphicsPreset.FANCY)) {
                        run.crowds();
                    }
                    try (Restore _ = FramePerformance.mostGraphics(context)) {
                        run.herdsNow("EVERY SETTING AT ITS MOST");
                        run.crowds();
                    }
                }
                try (Restore _ = scene.eggs.processor.window(Crowd.WINDOW);
                        Restore _ = FramePerformance.graphics(context, null)) {
                    run.crowds();
                }
            }
        }
    }

    /** The herds in a regular world, for {@link CrowdRegularWorldClientGameTest}. */
    static void regularWorld(ClientGameTestContext context) {
        try (Restore _ = FramePerformance.fixedSettings(context);
                TestSingleplayerContext world = createRegularWorld(context)) {
            StillAnimalScene scene = new StillAnimalScene(context, world);
            asThePlayer(scene, clearing(scene), "REGULAR WORLD");
        }
    }

    /**
     * 100 Gallimimus and 100 Brachiosaurus in a regular world with every setting at its most, for
     * {@link CrowdProfileClientGameTest}.
     *
     * @param recorder records what the render thread does in a stage that repeats a timed one
     */
    static void profile(ClientGameTestContext context, Recorder recorder) {
        try (Restore _ = FramePerformance.fixedSettings(context);
                TestSingleplayerContext world = createRegularWorld(context)) {
            StillAnimalScene scene = new StillAnimalScene(context, world);
            Vec3 shift = clearing(scene);
            scene.eggs.input.command("time set 1000");
            scene.eggs.input.command("weather clear");
            Run run = new Run(scene, shift, true);
            try (Restore _ = scene.noHud();
                    Restore _ = scene.eggs.processor.window(LARGE_WINDOW);
                    Restore _ = FramePerformance.mostGraphics(context)) {
                run.profile(recorder);
            }
        }
    }

    /** Records the render thread. */
    @FunctionalInterface
    interface Recorder {
        /** Starts a recording of this name; the restore ends it. */
        Restore start(String name);
    }

    /** The herds in the flat world, for {@link CrowdFlatWorldClientGameTest}. */
    static void flatWorld(ClientGameTestContext context) {
        try (Restore _ = FramePerformance.fixedSettings(context);
                TestSingleplayerContext world = createWorld(context)) {
            StillAnimalScene scene = new StillAnimalScene(context, world);
            logDearestSearch(scene);
            asThePlayer(scene, Vec3.ZERO, "FLAT WORLD");
        }
    }

    /**
     * Logs what one search for water costs at its dearest: water in each section round the animal,
     * and none of it counts, so that the search reads every block in reach. No real place is so
     * bad.
     */
    private static void logDearestSearch(StillAnimalScene scene) {
        double[] millis =
                scene.eggs.onServer(level -> {
                    BlockPos middle = BlockPos.containing(Crowd.MIDDLE).atY(SEARCH_HEIGHT);
                    BoundingBox box = new BoundingBox(middle).inflatedBy(SEARCH_RADIUS);
                    List<BlockPos> water = new ArrayList<>();
                    for (BlockPos pos :
                            BlockPos.betweenClosed(
                                    box.minX(),
                                    box.minY(),
                                    box.minZ(),
                                    box.maxX(),
                                    box.maxY(),
                                    box.maxZ())) {
                        if (pos.getX() % 8 == 0 && pos.getY() % 8 == 0 && pos.getZ() % 8 == 0) {
                            water.add(pos.immutable());
                        }
                    }
                    int silent = Block.UPDATE_CLIENTS | Block.UPDATE_SKIP_ALL_SIDEEFFECTS;
                    water.forEach(
                            pos -> level.setBlock(pos, Blocks.WATER.defaultBlockState(), silent));
                    double[] times = new double[SEARCHES];
                    for (int search = 0; search < SEARCHES; search++) {
                        long start = System.nanoTime();
                        BlockPos found =
                                NearestBlock.find(
                                        level,
                                        Vec3.atCenterOf(middle),
                                        box,
                                        LevelChunkSection::hasFluid,
                                        WaterSpots::isWater,
                                        _ -> false);
                        times[search] = (System.nanoTime() - start) / 1.0E6;
                        require(found == null, "The search found " + found);
                    }
                    water.forEach(
                            pos -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), silent));
                    // The first half is slower: Java has not compiled the code yet.
                    double[] warm = Arrays.copyOfRange(times, SEARCHES / 2, SEARCHES);
                    Arrays.sort(warm);
                    return warm;
                });
        Constants.LOG.info(
                "Performance: the dearest search for water takes {} ms (median) and {} ms (95 %)",
                String.format(Locale.ROOT, "%.3f", millis[millis.length / 2]),
                String.format(Locale.ROOT, "%.3f", millis[millis.length * 95 / 100]));
    }

    /** The herds as a player sees them, on Fancy and with every setting at its most. */
    private static void asThePlayer(StillAnimalScene scene, Vec3 shift, String world) {
        ClientGameTestContext context = scene.eggs.context;
        scene.eggs.input.command("time set 1000");
        scene.eggs.input.command("weather clear");
        Run run = new Run(scene, shift, true);
        try (Restore _ = scene.noHud();
                Restore _ = scene.eggs.processor.window(LARGE_WINDOW)) {
            run.warmUp();
            try (Restore _ =
                    FramePerformance.graphics(context, GraphicsPreset.FANCY, FANCY_CHUNKS)) {
                run.herdsNow(world + ", FANCY");
                run.crowds();
            }
            try (Restore _ = FramePerformance.mostGraphics(context)) {
                run.herdsNow(world + ", EVERY SETTING AT ITS MOST");
                run.crowds();
            }
        }
    }

    /** Creates the regular world of the measurements. */
    static TestSingleplayerContext createRegularWorld(ClientGameTestContext context) {
        return context.worldBuilder()
                .setUseConsistentSettings(false)
                .adjustSettings(CrowdCostClientGameTest::regular)
                .create();
    }

    /** A new world as a player makes it, but of one seed and with a day that stands still. */
    private static void regular(WorldCreationUiState settings) {
        ClientGameTestScreenshots.configureWorld(settings);
        settings.setSeed(REGULAR_SEED);
        var presets =
                settings.getSettings().worldgenLoadContext().lookupOrThrow(Registries.WORLD_PRESET);
        settings.setWorldType(new WorldTypeEntry(presets.getOrThrow(WorldPresets.NORMAL)));
        GameRules rules = settings.getGameRules();
        rules.set(GameRules.SHOW_ADVANCEMENT_MESSAGES, false, null);
        rules.set(GameRules.ADVANCE_TIME, false, null);
        rules.set(GameRules.ADVANCE_WEATHER, false, null);
    }

    /**
     * Makes a flat clearing of grass at the start of the world, so that the herds stand as in the
     * flat world and none is inside a hill.
     *
     * @return the way from the middle of the crowd in the flat world to the one here
     */
    static Vec3 clearing(StillAnimalScene scene) {
        BlockPos start =
                scene.eggs.onServer(level -> {
                    BlockPos spawn = level.getRespawnData().pos();
                    level.getChunk(spawn);
                    return level.getHeightmapPos(Heightmap.Types.WORLD_SURFACE, spawn);
                });
        int west = start.getX() - CLEARING_SIDE;
        int east = start.getX() + CLEARING_SIDE;
        int north = start.getZ() - CLEARING_NORTH;
        int south = start.getZ() + CLEARING_SOUTH;
        // The commands reach loaded chunks only, and those round the player are loaded.
        scene.eggs.input.stand(
                Vec3.atBottomCenterOf(start).add(0, 2, 0), Vec3.atBottomCenterOf(start));
        scene.eggs.context.waitTicks(SKIN_TICKS);
        for (int from = 0; from < CLEARING_HEIGHT; from += FILL_LAYERS) {
            fill(scene, west, start.getY() + from, north, east, FILL_LAYERS, south, "air");
        }
        fill(scene, west, start.getY() - CLEARING_DEPTH, north, east, FILL_LAYERS, south, "dirt");
        fill(scene, west, start.getY() - 1, north, east, 1, south, "grass_block");
        boolean isGrass =
                scene.eggs.onServer(level ->
                        level.getBlockState(new BlockPos(west, start.getY() - 1, north))
                                        .is(Blocks.GRASS_BLOCK)
                                && level.getBlockState(new BlockPos(east, start.getY() - 1, south))
                                        .is(Blocks.GRASS_BLOCK));
        require(isGrass, "The clearing at " + start + " is not whole");
        Constants.LOG.info("Performance: the regular world has its clearing at {}", start);
        return Vec3.atBottomCenterOf(start).subtract(Crowd.MIDDLE);
    }

    private static void fill(
            StillAnimalScene scene,
            int west,
            int bottom,
            int north,
            int east,
            int layers,
            int south,
            String block) {
        scene.eggs.input.command(
                "fill %d %d %d %d %d %d minecraft:%s"
                        .formatted(west, bottom, north, east, bottom + layers - 1, south, block));
    }

    /** Creates the creative flat world with no time, weather or mob change. */
    static TestSingleplayerContext createWorld(ClientGameTestContext context) {
        return context.worldBuilder()
                .setUseConsistentSettings(true)
                .adjustSettings(settings -> {
                    ClientGameTestScreenshots.configureWorld(settings);
                    GameRules rules = settings.getGameRules();
                    rules.set(GameRules.SHOW_ADVANCEMENT_MESSAGES, false, null);
                    rules.set(GameRules.ADVANCE_TIME, false, null);
                    rules.set(GameRules.ADVANCE_WEATHER, false, null);
                    rules.set(GameRules.SPAWN_MOBS, false, null);
                })
                .create();
    }

    /** A sorted copy of the integrated server's recent tick times. */
    static long[] sortedTickNanos(MinecraftServer server) {
        long[] nanos = server.getTickTimesNanos().clone();
        Arrays.sort(nanos);
        return nanos;
    }

    /** The stages with their scene. GameTest thread only. */
    private static final class Run {
        private final StillAnimalScene scene;
        private final ClientGameTestContext context;

        /** The way from each place in the flat world to the one in this world. */
        private final Vec3 shift;

        /** Whether the camera is low and sees the horizon, not only the ground round the herds. */
        private final boolean isLow;

        private Run(StillAnimalScene scene, Vec3 shift, boolean isLow) {
            this.scene = scene;
            this.context = scene.eggs.context;
            this.shift = shift;
            this.isLow = isLow;
        }

        private boolean isFlat() {
            return this.shift.equals(Vec3.ZERO);
        }

        private void lookAtHerds() {
            if (this.isLow) {
                standAt(HERD_GROUND.add(0, 4, -6), HERD_GROUND.add(0, 3, 9.5));
            } else {
                standAt(HERD_EYE, HERD_MIDDLE);
            }
        }

        private void lookAtCrowd() {
            if (this.isLow) {
                standAt(Crowd.MIDDLE.add(0, 8, -44), Crowd.MIDDLE.add(0, 4, 0));
            } else {
                standAt(Crowd.EYE, Crowd.MIDDLE);
            }
        }

        private void placeHerds() {
            HerdCostCases.place(this.context, this.scene.eggs.world, HERD_GROUND.add(this.shift));
            // It moves the camera to a place of its own.
            lookAtHerds();
        }

        /** Draws each herd and each crowd until Java has compiled the drawing. */
        void warmUp() {
            try (Restore _ = FramePerformance.graphics(this.context, GraphicsPreset.FAST);
                    FramePerformance frames = timer()) {
                lookAtHerds();
                placeHerds();
                this.context.waitTicks(SKIN_TICKS);
                frames.warmUp("the herds", WARM_UP_FRAMES);
                clearDinosaurs();
                lookAtCrowd();
                add(Crowd.rows(0, UNEDITED, false));
                frames.warmUp("the unedited crowd", WARM_UP_FRAMES);
                clearDinosaurs();
                add(Crowd.rows(0, EDITED, true));
                frames.warmUp("the edited crowd", WARM_UP_FRAMES);
                clearDinosaurs();
            }
        }

        void herds(GraphicsPreset preset) {
            try (Restore _ = FramePerformance.graphics(this.context, preset)) {
                herdsNow(preset.getSerializedName().toUpperCase(Locale.ROOT));
            }
        }

        /** Times the herds with the graphics that are set now. */
        void herdsNow(String name) {
            FramePerformance.logSettings(this.context, "the herds, " + name);
            lookAtHerds();
            try (FramePerformance frames = timer()) {
                settled(frames, "view of the herds, empty, " + name, 0);
                placeHerds();
                this.context.waitTicks(SKIN_TICKS);
                settled(
                        frames,
                        "view with 20 Gallimimus and 10 Dilophosaurus, " + name,
                        HerdCostCases.GALLIMIMUS + HerdCostCases.DILOPHOSAURUS);
            }
            clearDinosaurs();
        }

        /**
         * Times each crowd as it stands and as it walks. The view of the standing one comes again
         * in a small window, where the graphics card has a quarter of the work.
         */
        void profile(Recorder recorder) {
            FramePerformance.logSettings(this.context, "the profile");
            lookAtCrowd();
            try (FramePerformance frames = timer()) {
                still(frames, "empty floor, first", 0);
                for (Body body : List.of(Body.GALLIMIMUS, Body.BRACHIOSAURUS)) {
                    String name = body.name().toLowerCase(Locale.ROOT);
                    add(
                            body == Body.GALLIMIMUS
                                    ? Crowd.rows(0, UNEDITED, false)
                                    : Crowd.giants(UNEDITED));
                    this.context.waitTicks(SKIN_TICKS);
                    still(frames, UNEDITED + " " + name + " settled", UNEDITED);
                    ClientGameTestScreenshots.capture(this.context, "profile_" + name);
                    try (Restore _ = this.scene.eggs.processor.window(Crowd.WINDOW)) {
                        still(frames, UNEDITED + " " + name + " settled, 720p", UNEDITED);
                    }
                    try (Restore _ = recorder.start(name + "_settled")) {
                        still(frames, UNEDITED + " " + name + " settled, recorded", UNEDITED);
                    }
                    try (Restore _ = wall()) {
                        still(frames, UNEDITED + " " + name + " settled, behind a wall", UNEDITED);
                        ClientGameTestScreenshots.capture(
                                this.context, "profile_" + name + "_behind_a_wall");
                    }
                    walking(frames, body, UNEDITED, recorder);
                    clearDinosaurs();
                    still(frames, "empty floor, after " + name, 0);
                }
                try (Restore _ = wall()) {
                    still(frames, "empty floor, behind a wall", 0);
                }
                try (Restore _ = this.scene.eggs.processor.window(Crowd.WINDOW)) {
                    still(frames, "empty floor, 720p", 0);
                }
                try (Restore _ = recorder.start("empty")) {
                    still(frames, "empty floor, recorded", 0);
                }
            }
        }

        /**
         * Builds a wall that hides the crowd from the low camera. A view of the crowd behind it,
         * less the one of the empty floor behind it, is what animals cost that nobody can see.
         *
         * @return takes the wall away
         */
        private Restore wall() {
            fillWall("stone");
            return () -> fillWall("air");
        }

        private void fillWall(String block) {
            BlockPos middle = BlockPos.containing(Crowd.MIDDLE.add(this.shift));
            int west = middle.getX() - CLEARING_SIDE;
            int east = middle.getX() + CLEARING_SIDE;
            int north = middle.getZ() - WALL_NORTH;
            fill(this.scene, west, middle.getY(), north, east, WALL_HEIGHT, north, block);
            this.context.waitTicks(SKIN_TICKS);
            BlockPos corner = new BlockPos(east, middle.getY() + WALL_HEIGHT - 1, north);
            boolean isAir = this.scene.eggs.onServer(level -> level.getBlockState(corner).isAir());
            require(isAir == block.equals("air"), "The wall is not of " + block + " at " + corner);
            // The sections of the wall are drawn anew.
            lookAtCrowd();
        }

        void crowds() {
            FramePerformance.logSettings(this.context, "the crowds");
            lookAtCrowd();
            try (FramePerformance frames = timer()) {
                settled(frames, "empty floor", 0);
                add(Crowd.rows(0, UNEDITED, false));
                settled(frames, UNEDITED + " Gallimimus settled", UNEDITED);
                if (this.isLow) {
                    ClientGameTestScreenshots.capture(
                            this.context, (isFlat() ? "f24_flat" : "f24_regular") + "_world");
                    walking(frames, Body.GALLIMIMUS, UNEDITED, null);
                }
                clearDinosaurs();
                add(Crowd.rows(0, EDITED, true));
                settled(frames, EDITED + " edited settled", EDITED);
                if (this.isLow) {
                    walking(frames, Body.GALLIMIMUS, EDITED, null);
                }
                clearDinosaurs();
            }
        }

        /**
         * Times the animals that are there while they walk about with their AI on. Each one gets a
         * new place in the clearing when it has none to go to.
         *
         * @param recorder records a second walk after the timed one, or null for none
         */
        private void walking(
                FramePerformance frames, Body body, int animals, @Nullable Recorder recorder) {
            wake(animals, "for the first time");
            Vec3 middle = Crowd.MIDDLE.add(this.shift);
            AtomicBoolean isOver = new AtomicBoolean();
            Random random = new Random(1);
            ServerTickEvents.END_SERVER_TICK.register(server -> {
                if (!isOver.get()) {
                    sendOn(server.overworld(), middle, random);
                }
            });
            try {
                this.context.waitTicks(WALK_TICKS);
                boolean isHerd = body == Body.GALLIMIMUS;
                String name =
                        animals + (isHerd ? " Gallimimus" : " Brachiosaurus") + " that walk about";
                // The giants stand in one another's way.
                int fewestWalkers = isHerd ? animals / 2 : 0;
                Map<UUID, Vec3> starts = this.context.computeOnClient(_ -> places());
                this.context.runOnClient(_ -> ServerPace.restart());
                frames.moving(
                        name,
                        (_, count) ->
                                count >= WALK_FRAMES && ServerPace.ticks() >= WALK_SERVER_TICKS,
                        animals / 2,
                        () -> walkers(starts) + " of " + animals + " walked; " + ServerPace.text());
                ClientGameTestScreenshots.capture(
                        this.context,
                        (isFlat() ? "f24_flat" : "f24_regular")
                                + "_walk_"
                                + animals
                                + (isHerd ? "" : "_giants"));
                int walked = this.context.computeOnClient(_ -> walkers(starts));
                require(walked >= fewestWalkers, "Only " + walked + " of " + animals + " walked");
                if (recorder != null) {
                    try (Restore _ =
                            recorder.start(body.name().toLowerCase(Locale.ROOT) + "_walk")) {
                        frames.moving(
                                name + ", recorded",
                                (_, count) -> count >= WALK_FRAMES,
                                animals / 2,
                                () -> "");
                    }
                    return;
                }
                setAi(false);
                this.context.waitTicks(STOP_TICKS);
                wake(animals, "after a stop of " + STOP_TICKS + " ticks");
            } finally {
                isOver.set(true);
            }
        }

        /** Lets all animals live in the same tick, and logs the longest tick that comes of it. */
        private void wake(int animals, String when) {
            this.context.runOnClient(_ -> ServerPace.restart());
            setAi(true);
            this.context.waitTicks(WAKE_TICKS);
            double longest = this.context.computeOnClient(_ -> ServerPace.longest());
            Constants.LOG.info(
                    "Performance: {} Gallimimus wake together {}: the longest server tick is {} ms",
                    animals,
                    when,
                    String.format(Locale.ROOT, "%.1f", longest));
        }

        private void setAi(boolean isOn) {
            this.scene.eggs.onServer(level -> {
                for (Entity entity : level.getAllEntities()) {
                    if (entity instanceof Dinosaur dinosaur) {
                        dinosaur.setNoAi(!isOn);
                    }
                }
                return isOn;
            });
        }

        private static void sendOn(ServerLevel level, Vec3 middle, Random random) {
            for (Entity entity : level.getAllEntities()) {
                if (entity instanceof Dinosaur animal
                        && !animal.getBrain().hasMemoryValue(MemoryModuleType.WALK_TARGET)) {
                    Vec3 place =
                            middle.add(
                                    random.nextDouble(-WALK_SIDE, WALK_SIDE),
                                    0,
                                    random.nextDouble(-WALK_NORTH, WALK_SOUTH));
                    animal.getBrain()
                            .setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(place, 1, 1));
                }
            }
        }

        /** Where each dinosaur is now. Client thread only. */
        private static Map<UUID, Vec3> places() {
            Map<UUID, Vec3> places = new HashMap<>();
            for (Entity entity : Minecraft.getInstance().level.entitiesForRendering()) {
                if (entity instanceof Dinosaur) {
                    places.put(entity.getUUID(), entity.position());
                }
            }
            return places;
        }

        /** How many dinosaurs have left their starts. Client thread only. */
        private static int walkers(Map<UUID, Vec3> starts) {
            int walkers = 0;
            for (Map.Entry<UUID, Vec3> now : places().entrySet()) {
                Vec3 start = starts.get(now.getKey());
                if (start != null && start.distanceTo(now.getValue()) > LEAST_WAY_BLOCKS) {
                    walkers++;
                }
            }
            return walkers;
        }

        /** Discards the dinosaurs. The mobs of a regular world stay, as they belong to its cost. */
        private void clearDinosaurs() {
            this.scene.eggs.onServer(level -> {
                List<Dinosaur> dinosaurs = new ArrayList<>();
                for (Entity entity : level.getAllEntities()) {
                    if (entity instanceof Dinosaur dinosaur) {
                        dinosaurs.add(dinosaur);
                    }
                }
                dinosaurs.forEach(Entity::discard);
                return dinosaurs.size();
            });
            this.context.waitFor(
                    client -> {
                        for (Entity entity : client.level.entitiesForRendering()) {
                            if (entity instanceof Dinosaur) {
                                return false;
                            }
                        }
                        return true;
                    },
                    CLIENT_TIMEOUT_TICKS);
        }

        private FramePerformance timer() {
            List<EntityType<?>> animals =
                    List.of(
                            Body.GALLIMIMUS.type(),
                            Body.DILOPHOSAURUS.type(),
                            Body.BRACHIOSAURUS.type());
            return FramePerformance.start(this.context, animals);
        }

        private void settled(FramePerformance frames, String name, int animals) {
            this.context.runOnClient(_ -> ServerPace.restart());
            frames.settled(name, WARM_UP_FRAMES, TIMED_FRAMES, animals, ServerPace::text);
        }

        /** As {@link #settled}, but so long that chance does not decide between two versions. */
        private void still(FramePerformance frames, String name, int animals) {
            this.context.runOnClient(_ -> ServerPace.restart());
            frames.settled(name, WARM_UP_FRAMES, PROFILED_FRAMES, animals, ServerPace::text);
        }

        private void add(List<Crowd.Animal> animals) {
            List<Crowd.Animal> here =
                    animals.stream()
                            .map(animal ->
                                    new Crowd.Animal(
                                            animal.body(),
                                            animal.genome(),
                                            animal.place().add(this.shift)))
                            .toList();
            Set<UUID> ids = Crowd.add(this.scene, here);
            this.context.waitFor(
                    client ->
                            ids.stream()
                                    .allMatch(id -> client.level.getEntity(id) instanceof Dinosaur),
                    CLIENT_TIMEOUT_TICKS);
            this.context.waitTicks(SKIN_TICKS);
        }

        private void standAt(Vec3 eye, Vec3 target) {
            double eyeHeight =
                    this.context.computeOnClient(client -> (double) client.player.getEyeHeight());
            this.scene.eggs.input.stand(
                    eye.add(this.shift).subtract(0, eyeHeight, 0), target.add(this.shift));
            FramePerformance.awaitChunks(this.context, this.scene.eggs.world, CHUNK_TIMEOUT_TICKS);
        }
    }
}
