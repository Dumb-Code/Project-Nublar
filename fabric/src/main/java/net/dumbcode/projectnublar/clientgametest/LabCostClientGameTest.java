package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.CrowdCostClientGameTest.FANCY_CHUNKS;
import static net.dumbcode.projectnublar.clientgametest.CrowdCostClientGameTest.LARGE_WINDOW;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;
import static net.dumbcode.projectnublar.incubator.rule.IncubatorRules.EGG_PLACES;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.function.Supplier;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.fossil.Quality;
import net.dumbcode.projectnublar.block.AdvancedGeneratorCells;
import net.dumbcode.projectnublar.block.entity.AdvancedGeneratorBlockEntity;
import net.dumbcode.projectnublar.block.entity.ConduitBlockEntity;
import net.dumbcode.projectnublar.block.entity.EggPrinterBlockEntity;
import net.dumbcode.projectnublar.block.entity.EggPrinterMachine;
import net.dumbcode.projectnublar.block.entity.IncubatorBlockEntity;
import net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.clientgametest.AdvancedGeneratorStatesClientGameTest.Site;
import net.dumbcode.projectnublar.clientgametest.EggPrinterFaultsAndCostClientGameTest.CostReport;
import net.dumbcode.projectnublar.clientgametest.FramePerformance.FrameSample;
import net.dumbcode.projectnublar.clientgametest.IncubatorBuildAndTurnClientGameTest.Bed;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.gametest.machine.EggPrinterFixtures;
import net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures;
import net.dumbcode.projectnublar.gametest.machine.ProcessorFixtures;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.machine.MachineTurbo;
import net.dumbcode.projectnublar.machine.rule.MachineDye;
import net.dumbcode.projectnublar.power.rule.BreakerRule.State;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.GraphicsPreset;
import net.minecraft.client.Options;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.Vec3;

/**
 * The cost of a working lab in a flat world and a regular world with seed {@code nublar}. Select
 * this test by name. It runs on the GameTest thread. Each game thread reads its own world.
 *
 * <p>Each world runs at 2560 x 1440 with V-Sync off and no frame limit. Fancy uses 16 chunks of
 * view and 12 of simulation. Maximum uses 32 of each. At each setting the camera looks from about 8
 * and 24 blocks away. A practice pass draws the empty ground and the lab. Each measured view shows
 * the same spot before the build, with the lab and after removal.
 *
 * <p>The log and {@code cost/f114_lab_cost.txt} give one line per view. Frames count the pictures
 * timed by {@link FramePerformance}. Frame time excludes the test and its wait for the server. The
 * tick count says how many frames included a client tick. If at least 80 percent did, the test
 * repeats the window once. A second such window gives no usable reading for fps. The median is the
 * middle time in milliseconds. Median fps is 1000 divided by that time. P99 is the time that 99
 * percent of frames meet or beat. The slowest one percent have their own mean time. Longest is the
 * worst single frame. Over 50 ms counts frames longer than one game tick.
 *
 * <p>Tick times are the median and longest of the server's last 100 ticks. Each rise compares the
 * lab median with one empty median. Both rises must reach 2 ms to fail. If the empty medians differ
 * by at least 2 ms, the world was unsteady and the tick check is skipped. A lab below 100 median
 * fps fails only when both empty views reached 100 and all three frame readings are usable. A
 * stopped job fails the test even during a retry.
 *
 * <p>{@code f114_lab_flat} shows the working row on the flat floor. {@code f114_lab_regular} shows
 * it in the clearing at spawn. Both pictures use the near view at maximum settings.
 */
public final class LabCostClientGameTest implements FabricClientGameTest {
    private static final int FOV_DEGREES = 75;
    private static final int NEAR_BLOCKS = 8;
    private static final int FAR_BLOCKS = 24;
    private static final double EYE_HEIGHT = 4.0;
    private static final double AIM_HEIGHT = 1.1;
    private static final int CHUNK_TIMEOUT_TICKS = 6000;
    private static final int START_TIMEOUT_TICKS = 200;
    private static final int WARM_UP_FRAMES = 200;
    private static final int SETTLE_FRAMES = 40;
    private static final int WINDOW_TICKS = 120;
    // At 20 ticks per second, four ticks in five frames match CostReport's 25 fps.
    private static final int TICK_PACE_PERCENT = 80;

    /** Frames as slow as this have a tick each by themselves: 25 a second. */
    private static final long TICK_FRAME_NANOS = 40_000_000;

    private static final int MAX_ATTEMPTS = 2;
    private static final long RUN_BUDGET_NANOS =
            TimeUnit.MINUTES.toNanos(15) - TimeUnit.SECONDS.toNanos(30);
    private static final int FLOOR_FPS = 100;
    private static final long TICK_LIMIT_NANOS = TimeUnit.MILLISECONDS.toNanos(2);
    private static final long SLOW_FRAME_NANOS = TimeUnit.MILLISECONDS.toNanos(50);
    private static final double NANOS_PER_MS = 1_000_000.0;
    private static final double NANOS_PER_SECOND = 1_000_000_000.0;
    private static final int COAL = 64;
    private static final int BONE_MEAL = 64;
    private static final int WATER_MB = 1000;
    private static final int CABLE_BLOCKS = 14;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRunOptIn(getClass())) {
            return;
        }
        var budget = new Budget(System.nanoTime());
        var report =
                new CostReport(
                        context, new CostReport.Labels("F1.14 lab", "lab", "f114_lab_cost.txt"));
        List<String> failures = new ArrayList<>();
        try (Restore _ = FramePerformance.fixedSettings(context);
                Restore _ = report.option(Options::fov, FOV_DEGREES)) {
            report.add(
                    "2560 x 1440, V-Sync off, unlimited, FOV %d, regular seed nublar", FOV_DEGREES);
            for (Terrain terrain : Terrain.values()) {
                budget.check();
                try (TestSingleplayerContext world = terrain.create.apply(context)) {
                    var scene = new StillAnimalScene(context, world);
                    measureWorld(scene, terrain, report, failures, budget);
                }
            }
        } finally {
            report.write();
        }
        require(failures.isEmpty(), String.join("\n", failures));
    }

    private enum Terrain {
        FLAT(CrowdCostClientGameTest::createWorld, "f114_lab_flat", _ -> Crowd.MIDDLE),
        REGULAR(
                CrowdCostClientGameTest::createRegularWorld,
                "f114_lab_regular",
                scene -> Crowd.MIDDLE.add(CrowdCostClientGameTest.clearing(scene)));

        private final Function<ClientGameTestContext, TestSingleplayerContext> create;
        private final String picture;
        private final Function<StillAnimalScene, Vec3> centre;

        Terrain(
                Function<ClientGameTestContext, TestSingleplayerContext> create,
                String picture,
                Function<StillAnimalScene, Vec3> centre) {
            this.create = create;
            this.picture = picture;
            this.centre = centre;
        }
    }

    private enum Setting {
        FANCY(
                "Fancy 16/12",
                context -> FramePerformance.graphics(context, GraphicsPreset.FANCY, FANCY_CHUNKS)),
        MAXIMUM("maximum 32/32", FramePerformance::mostGraphics);

        private final String label;
        private final Function<ClientGameTestContext, Restore> configure;

        Setting(String label, Function<ClientGameTestContext, Restore> configure) {
            this.label = label;
            this.configure = configure;
        }
    }

    /** Leaves time to close the world, restore the options and write the report. */
    private record Budget(long startNanos) {
        void check() {
            require(
                    System.nanoTime() - startNanos < RUN_BUDGET_NANOS,
                    "Lab cost ran out of time before all comparisons finished");
        }

        int chunkTimeoutTicks() {
            check();
            long left = RUN_BUDGET_NANOS - (System.nanoTime() - startNanos);
            // The server download and the client render wait each get this timeout.
            long ticks = left / TimeUnit.MILLISECONDS.toNanos(50);
            return Math.clamp(ticks / 2, 1, CHUNK_TIMEOUT_TICKS);
        }
    }

    private static void measureWorld(
            StillAnimalScene scene,
            Terrain terrain,
            CostReport report,
            List<String> failures,
            Budget budget) {
        var site = new Site(scene.eggs);
        site.scene.input.command("time set 1000");
        site.scene.input.command("weather clear");
        var lab = new Lab(BlockPos.containing(terrain.centre.apply(scene)));
        var run = new Run(site, lab, report, failures, budget);
        try (Restore _ = scene.noHud();
                Restore _ = site.scene.processor.window(LARGE_WINDOW)) {
            site.context.runOnClient(client -> {
                var window = client.getWindow();
                require(
                        window.getWidth() == LARGE_WINDOW.width()
                                && window.getHeight() == LARGE_WINDOW.height(),
                        "Lab window is " + window.getWidth() + " x " + window.getHeight());
            });
            for (Setting setting : Setting.values()) {
                try (Restore _ = setting.configure.apply(site.context)) {
                    run.compare(terrain, setting);
                }
            }
        }
    }

    /** One world's comparisons. The GameTest thread owns the report and the failure list. */
    private record Run(
            Site site, Lab lab, CostReport report, List<String> failures, Budget budget) {
        void compare(Terrain terrain, Setting setting) {
            String name = terrain + " " + setting.label;
            FramePerformance.logSettings(site.context, name);
            try (FramePerformance frames = FramePerformance.start(site.context, List.of())) {
                warmUp(frames);
                Reading nearBefore = empty(frames, name, NEAR_BLOCKS, "before");
                Reading farBefore = empty(frames, name, FAR_BLOCKS, "before");

                budget.check();
                lab.build(site);
                Reading farLab = working(frames, name, FAR_BLOCKS);
                Reading nearLab = working(frames, name, NEAR_BLOCKS);
                if (setting == Setting.MAXIMUM) {
                    ClientGameTestScreenshots.capture(site.context, terrain.picture);
                }
                site.server(lab::clear);

                Reading nearAfter = empty(frames, name, NEAR_BLOCKS, "after");
                Reading farAfter = empty(frames, name, FAR_BLOCKS, "after");
                judge(name, NEAR_BLOCKS, nearBefore, nearLab, nearAfter);
                judge(name, FAR_BLOCKS, farBefore, farLab, farAfter);
            }
        }

        /** Draws the empty floor and all working machines once before taking any readings. */
        private void warmUp(FramePerformance frames) {
            standAt(NEAR_BLOCKS);
            site.server(lab::requireEmpty);
            frames.warmUp("empty practice", WARM_UP_FRAMES);
            budget.check();
            lab.build(site);
            standAt(NEAR_BLOCKS);
            frames.warmUp("lab practice", WARM_UP_FRAMES);
            site.scene.onServer(lab::work);
            site.server(lab::clear);
        }

        private Reading empty(FramePerformance frames, String setting, int distance, String when) {
            String name = setting + ", " + distance + " blocks, empty " + when;
            standAt(distance);
            site.server(lab::requireEmpty);
            frames.warmUp(name, SETTLE_FRAMES);
            return read(frames, name, () -> measure(frames, name));
        }

        private Reading working(FramePerformance frames, String setting, int distance) {
            String name = setting + ", " + distance + " blocks, lab";
            standAt(distance);
            frames.warmUp(name, SETTLE_FRAMES);
            return read(frames, name, () -> checkWork(frames, name));
        }

        private Reading checkWork(FramePerformance frames, String name) {
            site.context.runOnClient(client -> require(lab.ready(client.level), name + " missing"));
            Work before = site.scene.onServer(lab::work);
            Reading loaded = measure(frames, name);
            Work after = site.scene.onServer(lab::work);
            after.checkSince(before, name);
            site.context.runOnClient(client -> require(lab.ready(client.level), name + " changed"));
            return loaded;
        }

        private void standAt(int distance) {
            budget.check();
            double eyes =
                    site.context.computeOnClient(client -> (double) client.player.getEyeHeight());
            Vec3 floor = Vec3.atLowerCornerOf(lab.centre);
            site.scene.input.stand(
                    floor.add(0, EYE_HEIGHT - eyes, -distance), floor.add(0, AIM_HEIGHT, 0));
            FramePerformance.awaitChunks(site.context, site.world, budget.chunkTimeoutTicks());
            budget.check();
        }

        private Reading read(FramePerformance frames, String name, Supplier<Reading> window) {
            Reading result = window.get();
            for (int attempt = 1; !result.hasUsableFps() && attempt < MAX_ATTEMPTS; attempt++) {
                report.add(
                        "%s, retry after %d of %d frames had a client tick",
                        name, result.frames.ticked, result.frames.count());
                frames.warmUp(name, SETTLE_FRAMES);
                result = window.get();
            }
            result.log(report, name);
            return result;
        }

        private Reading measure(FramePerformance frames, String name) {
            // Even at one frame per tick, a fixed tick window replaces the full server history.
            budget.check();
            var server = site.world.getServer();
            frames.begin(name);
            long start = site.scene.onServer(ServerLevel::getGameTime);
            server.waitFor(
                    game -> game.overworld().getGameTime() >= start + WINDOW_TICKS,
                    WINDOW_TICKS + CostReport.SETTLE_TICKS);
            FrameSample sample = frames.finishFrameNanos();
            long[] ticks = server.computeOnServer(CrowdCostClientGameTest::sortedTickNanos);
            require(
                    ticks.length > 0 && ticks.length <= WINDOW_TICKS && ticks[0] > 0,
                    name + " has incomplete server history");
            var reading = new Reading(sample, ticks[ticks.length / 2], ticks[ticks.length - 1]);
            require(
                    !reading.hasUsableFps() || !sample.hasFrameLimit(),
                    name + " had a frame limit of " + sample.lowestLimit);
            require(
                    !reading.hasUsableFps() || reading.frameNanos() > 0,
                    "Invalid median frame time for " + name);
            budget.check();
            return reading;
        }

        private void judge(
                String setting, int distance, Reading before, Reading loaded, Reading after) {
            long riseBefore = loaded.tickNanos - before.tickNanos;
            long riseAfter = loaded.tickNanos - after.tickNanos;
            boolean unsteady = Math.abs(after.tickNanos - before.tickNanos) >= TICK_LIMIT_NANOS;
            boolean slowTicks =
                    !unsteady && riseBefore >= TICK_LIMIT_NANOS && riseAfter >= TICK_LIMIT_NANOS;

            boolean usable = before.hasUsableFps() && loaded.hasUsableFps() && after.hasUsableFps();
            boolean slowWorld = before.isBelowFloor() || after.isBelowFloor();
            boolean slowLab = usable && !slowWorld && loaded.isBelowFloor();
            report.add(
                    "%s, %d blocks, empty before / lab / empty after,"
                            + " median ticks %.6f / %.6f / %.6f ms, median fps %s / %s / %s,"
                            + " tick rises %+.6f / %+.6f ms%s%s%s%s%s",
                    setting,
                    distance,
                    before.tickNanos / NANOS_PER_MS,
                    loaded.tickNanos / NANOS_PER_MS,
                    after.tickNanos / NANOS_PER_MS,
                    before.fpsText(),
                    loaded.fpsText(),
                    after.fpsText(),
                    riseBefore / NANOS_PER_MS,
                    riseAfter / NANOS_PER_MS,
                    unsteady ? ", the world was unsteady, tick check skipped" : "",
                    slowTicks ? ", FAIL server tick rise" : "",
                    usable ? "" : ", fps check skipped",
                    slowWorld ? ", the world alone is under the floor" : "",
                    slowLab ? ", FAIL lab below 100 fps" : "");
            if (slowTicks || slowLab) {
                failures.add(report.lastLine());
            }
        }
    }

    private record Reading(FrameSample frames, long tickNanos, long worstTickNanos) {
        long frameNanos() {
            return frames.nanos(frames.count() / 2);
        }

        boolean hasUsableFps() {
            // At one frame per tick the wait is not in the frame time, so quick frames show it.
            return 100L * frames.ticked < (long) TICK_PACE_PERCENT * frames.count()
                    || frameNanos() >= TICK_FRAME_NANOS;
        }

        boolean isBelowFloor() {
            return hasUsableFps() && NANOS_PER_SECOND / frameNanos() < FLOOR_FPS;
        }

        String fpsText() {
            return hasUsableFps()
                    ? String.format(Locale.ROOT, "%.5f", NANOS_PER_SECOND / frameNanos())
                    : "no usable reading";
        }

        void log(CostReport report, String name) {
            int count = frames.count();
            int tail = Math.ceilDiv(count, 100);
            long total = 0;
            for (int i = count - tail; i < count; i++) {
                total += frames.nanos(i);
            }
            int slow = 0;
            while (slow < count && frames.nanos(count - 1 - slow) > SLOW_FRAME_NANOS) {
                slow++;
            }
            report.add(
                    "%s, %d frames, a client tick in %d frames, median %.6f ms, median fps %s,"
                            + " p99 %.3f ms, slowest 1%% mean %.3f ms, longest %.3f ms,"
                            + " %d over 50 ms, server median %.6f ms, worst %.3f ms",
                    name,
                    count,
                    frames.ticked,
                    frameNanos() / NANOS_PER_MS,
                    fpsText(),
                    frames.p99Nanos() / NANOS_PER_MS,
                    total / NANOS_PER_MS / tail,
                    frames.nanos(count - 1) / NANOS_PER_MS,
                    slow,
                    tickNanos / NANOS_PER_MS,
                    worstTickNanos / NANOS_PER_MS);
        }
    }

    /**
     * The centre is on the front edge of the row. Each north-facing machine extends one cell west
     * of its master. The south-facing generator's west socket meets the cable at x + 5.
     */
    private record Lab(BlockPos centre) {
        private BlockPos idleSequencer() {
            return centre.west(7);
        }

        private BlockPos firstProcessor() {
            return centre.west(5);
        }

        private BlockPos sequencer() {
            return centre.west(3);
        }

        private BlockPos printer() {
            return centre.west();
        }

        private BlockPos incubator() {
            return centre.east();
        }

        private BlockPos secondProcessor() {
            return centre.east(3);
        }

        private BlockPos idlePrinter() {
            return centre.east(5);
        }

        private BlockPos generator() {
            return centre.east(7).north(2);
        }

        void build(Site site) {
            var source = site.place(generator(), Direction.SOUTH);
            site.server(_ -> source.fuel(COAL));
            site.start(source);
            site.waitAge(generator(), Site.RUNNING_AGE);

            site.act(level -> {
                placeMachines(level);
                return null;
            });
            BlockPos socket =
                    Site.socket(
                            generator(), Direction.SOUTH, AdvancedGeneratorCells.PORT_RIGHT_CELL);
            require(socket.equals(idlePrinter().north()), "Unexpected socket at " + socket);
            site.scene.processor.scene.line(socket.west(CABLE_BLOCKS - 1), CABLE_BLOCKS);

            var server = site.world.getServer();
            server.waitFor(game -> synthesis(game.overworld()).canSynth(), START_TIMEOUT_TICKS);
            site.server(level ->
                    require(
                            synthesis(level).beginSynthesis(null),
                            "Cannot start at " + sequencer()));
            // The network refreshes the displayed load only once a second.
            server.waitFor(
                    game -> Site.core(game.overworld(), generator()).loadDemandFePerTick() > 0,
                    START_TIMEOUT_TICKS);
            site.context.waitFor(client -> ready(client.level), START_TIMEOUT_TICKS);
        }

        private void placeMachines(ServerLevel level) {
            require(!MachineTurbo.isOn(), "Turbo is on before lab setup");
            loadProcessor(ProcessorFixtures.place(level, firstProcessor()));
            loadProcessor(ProcessorFixtures.place(level, secondProcessor()));
            SequencerMachine.rigSynthesis(
                    MachineChainClientGameTest.placeSequencerOnly(level, sequencer()));

            var printing = EggPrinterFixtures.place(level, printer());
            ProcessorScene.charge(printing);
            printing.setItem(
                    EggPrinterMachine.SLOT_BONE_MEAL, new ItemStack(Items.BONE_MEAL, BONE_MEAL));
            printing.setItem(
                    EggPrinterMachine.SLOT_SYRINGE,
                    EggPrinterMachine.embryoSyringe(EntityInit.GALLIMIMUS.get()));
            Bed.MIXED.load(
                    IncubatorFixtures.place(level, incubator()),
                    MachineDye.NONE,
                    EggPrinterScene.FULL_ENERGY_FE,
                    0,
                    0);

            dye(
                    level,
                    MachineChainClientGameTest.placeSequencerOnly(level, idleSequencer()),
                    DyeColor.CYAN);
            dye(level, EggPrinterFixtures.place(level, idlePrinter()), DyeColor.ORANGE);
        }

        private static void loadProcessor(ProcessorBlockEntity machine) {
            ProcessorScene.charge(machine);
            machine.setItem(
                    ProcessorBlockEntity.SLOT_FILTER, new ItemStack(ItemInit.IRON_FILTER.get()));
            machine.setItem(
                    ProcessorBlockEntity.SLOT_TEST_TUBE,
                    new ItemStack(ItemInit.TEST_TUBE_ITEM.get()));
            machine.setItem(
                    ProcessorBlockEntity.SLOT_INPUT,
                    ProcessorScene.fossil(EntityInit.TYRANNOSAURUS_REX.getId(), Quality.COMMON));
            machine.getFluidTank().fill(0, Fluids.WATER, WATER_MB, false);
        }

        private static void dye(ServerLevel level, MachineBlockEntity machine, DyeColor colour) {
            var registries = level.registryAccess();
            var save = machine.saveWithFullMetadata(registries);
            // The Sequencer keeps its body colour at the root. The printer uses the mod compound.
            var data =
                    machine instanceof SequencerBlockEntity
                            ? save
                            : save.getCompoundOrEmpty(Constants.MODID);
            new MachineDye(colour, null).save(data);
            machine.loadWithComponents(
                    TagValueInput.create(ProblemReporter.DISCARDING, registries, save));
            machine.setChanged();
            var state = machine.getBlockState();
            level.sendBlockUpdated(machine.getBlockPos(), state, state, Block.UPDATE_CLIENTS);
        }

        private SequencerBlockEntity synthesis(ServerLevel level) {
            return (SequencerBlockEntity) level.getBlockEntity(sequencer());
        }

        boolean ready(BlockGetter level) {
            return level.getBlockEntity(firstProcessor()) instanceof ProcessorBlockEntity first
                    && first.isActive()
                    && level.getBlockEntity(secondProcessor()) instanceof ProcessorBlockEntity next
                    && next.isActive()
                    && level.getBlockEntity(sequencer()) instanceof SequencerBlockEntity working
                    && working.isActive()
                    && level.getBlockEntity(printer()) instanceof EggPrinterBlockEntity printing
                    && printing.isActive()
                    && level.getBlockEntity(incubator()) instanceof IncubatorBlockEntity bed
                    && bed.isActive()
                    && Bed.MIXED.matches(bed)
                    && level.getBlockEntity(idleSequencer()) instanceof SequencerBlockEntity cyan
                    && !cyan.isActive()
                    && cyan.dye().body() == DyeColor.CYAN
                    && level.getBlockEntity(idlePrinter()) instanceof EggPrinterBlockEntity orange
                    && !orange.isActive()
                    && orange.dye().body() == DyeColor.ORANGE
                    && level.getBlockEntity(generator())
                            instanceof AdvancedGeneratorBlockEntity core
                    && core.breakerState() == State.ON;
        }

        /** Reads every paid job at one server tick. Buffer power alone cannot pass this check. */
        Work work(ServerLevel level) {
            require(!MachineTurbo.isOn(), "Turbo is on during a lab window");
            require(ready(level), "The lab at " + centre + " is incomplete or stopped");
            BlockPos cable = idlePrinter().north();
            for (int i = 0; i < CABLE_BLOCKS; i++) {
                require(
                        level.getBlockEntity(cable.west(i)) instanceof ConduitBlockEntity,
                        "Missing cable at " + cable.west(i));
            }
            var source = Site.core(level, generator());
            require(
                    source.hasFuel()
                            && source.isLit()
                            && source.loadDemandFePerTick() > 0
                            && source.loadSupplyFePerTick() >= source.loadDemandFePerTick(),
                    "No fuel or insufficient supply at " + generator());
            var machine = synthesis(level);
            var task = machine.tasks().get(SequencerMachine.SYNTHESIS_TASK);
            require(
                    machine.isSynthesizing() && task.running(),
                    "Synthesis stopped at " + sequencer());
            var printing = (EggPrinterBlockEntity) level.getBlockEntity(printer());
            require(printing.tasks().getFirst().running(), "Print stopped at " + printer());
            var bed = (IncubatorBlockEntity) level.getBlockEntity(incubator());

            Map<String, Integer> paid = new HashMap<>();
            paid.put("west Processor", processorTicks(level, firstProcessor()));
            paid.put("east Processor", processorTicks(level, secondProcessor()));
            paid.put("Sequencer", task.progressTicks());
            paid.put("Egg Printer", EggPrinterFixtures.progress(printing));
            for (int place = 0; place < EGG_PLACES; place++) {
                require(bed.clock(place).running(), "Stopped egg " + place + " at " + incubator());
                paid.put("egg " + place, IncubatorFixtures.progress(bed, place));
            }
            return new Work(level.getGameTime(), source.lastTickGameTime(), paid);
        }

        private static int processorTicks(ServerLevel level, BlockPos pos) {
            var machine = ProcessorScene.machine(level, pos);
            require(machine.tasks().getFirst().running(), "Processor stopped at " + pos);
            return ProcessorFixtures.progress(machine);
        }

        private Iterable<BlockPos> cells() {
            return BlockPos.betweenClosed(centre.west(8).north(2), centre.east(7).south().above(2));
        }

        void clear(ServerLevel level) {
            // Remove the complete row without spilling inventory or breaking adjacent parts.
            int flags =
                    Block.UPDATE_CLIENTS
                            | Block.UPDATE_KNOWN_SHAPE
                            | Block.UPDATE_SKIP_ALL_SIDEEFFECTS;
            for (BlockPos pos : cells()) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), flags);
            }
        }

        void requireEmpty(ServerLevel level) {
            for (BlockPos pos : cells()) {
                require(
                        level.getBlockState(pos).isAir() && level.getBlockEntity(pos) == null,
                        "Expected an empty view at " + pos);
            }
        }
    }

    private record Work(long tick, long generatorTick, Map<String, Integer> paid) {
        private Work {
            paid = Map.copyOf(paid);
        }

        void checkSince(Work before, String view) {
            long elapsed = tick - before.tick;
            require(elapsed >= WINDOW_TICKS, view + " lasted only " + elapsed + " server ticks");
            require(
                    generatorTick - before.generatorTick == elapsed,
                    view
                            + ", generator clock advanced "
                            + (generatorTick - before.generatorTick)
                            + " of "
                            + elapsed
                            + " ticks");
            for (var job : paid.entrySet()) {
                int worked = job.getValue() - before.paid.get(job.getKey());
                require(
                        worked == elapsed,
                        view
                                + ", "
                                + job.getKey()
                                + " worked "
                                + worked
                                + " of "
                                + elapsed
                                + " ticks");
            }
        }
    }
}
