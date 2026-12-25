package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.EggPrinterScene.MASTER;
import static net.dumbcode.projectnublar.clientgametest.IncubatorBuildAndTurnClientGameTest.BASE_TICKS;
import static net.dumbcode.projectnublar.clientgametest.IncubatorBuildAndTurnClientGameTest.TIMEOUT;
import static net.dumbcode.projectnublar.clientgametest.IncubatorBuildAndTurnClientGameTest.WINDOW;
import static net.dumbcode.projectnublar.clientgametest.IncubatorBuildAndTurnClientGameTest.await;
import static net.dumbcode.projectnublar.clientgametest.IncubatorBuildAndTurnClientGameTest.machine;
import static net.dumbcode.projectnublar.clientgametest.IncubatorBuildAndTurnClientGameTest.onMachine;
import static net.dumbcode.projectnublar.clientgametest.IncubatorBuildAndTurnClientGameTest.open;
import static net.dumbcode.projectnublar.clientgametest.IncubatorBuildAndTurnClientGameTest.show;
import static net.dumbcode.projectnublar.clientgametest.IncubatorBuildAndTurnClientGameTest.stall;
import static net.dumbcode.projectnublar.clientgametest.IncubatorBuildAndTurnClientGameTest.studio;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;
import static net.dumbcode.projectnublar.incubator.rule.IncubatorRules.EGG_PLACES;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.EggTimeline;
import net.dumbcode.projectnublar.block.entity.IncubatorBlockEntity;
import net.dumbcode.projectnublar.clientgametest.EggPrinterFaultsAndCostClientGameTest.CostReport;
import net.dumbcode.projectnublar.clientgametest.IncubatorBuildAndTurnClientGameTest.Bed;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.MachineScreenClientGameTest.GuiProbe;
import net.dumbcode.projectnublar.clientgametest.PlacedEggLookClientGameTest.Species;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.WindowSize;
import net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures;
import net.dumbcode.projectnublar.incubator.rule.EggKind;
import net.dumbcode.projectnublar.machine.MachineTurbo;
import net.dumbcode.projectnublar.machine.rule.MachineDye;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.time.ClientClock;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.InactivityFpsLimit;
import net.minecraft.client.Options;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * F1.8 I5. Loss of power, the two deaths and D285. The server limit gates the run. The frame limits
 * are first readings for the lead, recorded even when over the limit.
 */
public final class IncubatorFaultsAndCostClientGameTest implements FabricClientGameTest {
    private static final int SMOKE_TICKS = 14;
    private static final float FAILED_ROLL = -1;
    private static final AABB TRAY = new AABB(-1.2, 0.9, -0.35, 0.2, 1.9, 1.15).move(MASTER);

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            EggPrinterScene scene = studio(context, world);
            try (Restore _ = scene.studio(WINDOW)) {
                powerLoss(scene);
                deaths(scene);
            }
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            new Cost(context, world).measure();
        }
    }

    private static void powerLoss(EggPrinterScene scene) {
        scene.frames.daylight("midnight");
        scene.placeSource();
        show(scene, Bed.SINGLE, MachineDye.NONE, EggPrinterScene.FULL_ENERGY_FE, BASE_TICKS / 2);
        scene.look(IncubatorBuildAndTurnClientGameTest.OPEN, EggPrinterScene.FRONT);
        scene.context.waitFor(client -> ProcessorScene.particles(client) == 0, TIMEOUT);
        scene.picture("f18_i05_powered");
        scene.removeSource();
        scene.world
                .getServer()
                .runOnServer(
                        server -> scene.frames.machine(server).getEnergyStorage().setEnergy(0));
        await(scene, IncubatorBlockEntity::isDark);
        scene.context.waitTicks(SMOKE_TICKS);
        scene.context.runOnClient(client ->
                require(
                        ProcessorScene.particles(client) > 0,
                        "No smoke beside the stalled Incubator"));
        scene.picture("f18_i05_smoke");
        IncubatorLooksClientGameTest.waitForLight(scene, 0);
        scene.picture("f18_i05_dark");
        open(scene);
        scene.context.waitFor(client ->
                client.gui.screen() != null
                        && GuiProbe.text(GuiProbe.screen(client, client.gui.screen(), 0, 0))
                                .stream()
                                .anyMatch(text -> text.value().equals("No power")));
        scene.context.runOnClient(client ->
                require(
                        GuiProbe.hasSprite(
                                client,
                                GuiProbe.screen(client, client.gui.screen(), 0, 0),
                                Constants.modLoc("incubator/chip_fault")),
                        "The chip \"No power\" is not red"));
        scene.processor.capture("f18_i05_no_power_screen");
        scene.processor.close();
    }

    private static void deaths(EggPrinterScene scene) {
        scene.frames.daylight("noon");
        scene.look(TRAY, new Vec3(0, 0.2, -1));
        await(
                scene,
                client ->
                        !client.lid().up()
                                && !client.lid().moving(ClientClock.ticks(client.getLevel(), 0)));
        scene.picture("f18_i05_before_stall_death");
        stall(scene);
        cracked(scene, "stall");
        scene.placeSource();
        show(scene, Bed.SINGLE);
        scene.context.waitFor(client -> ProcessorScene.particles(client) == 0, TIMEOUT);
        scene.picture("f18_i05_before_failure");
        scene.world
                .getServer()
                .runOnServer(server -> {
                    var incubator = (IncubatorBlockEntity) scene.frames.machine(server);
                    Bed.SINGLE.load(
                            incubator,
                            MachineDye.NONE,
                            EggPrinterScene.FULL_ENERGY_FE,
                            BASE_TICKS - 1,
                            0);
                    incubator.queueRolls(new float[] {FAILED_ROLL});
                });
        cracked(scene, "failure");
    }

    private static void cracked(EggPrinterScene scene, String cause) {
        await(
                scene,
                client ->
                        client.eggKind(0) == EggKind.DEAD
                                && Bed.SINGLE.spot(0).equals(client.eggSpot(0)));
        scene.context.runOnClient(client -> {
            var sprites = Pictures.submittedItemSprites(client, MASTER);
            require(
                    sprites.contains(
                            Species.VELOCIRAPTOR.sprite("crack_" + (EggTimeline.STAGES - 1))),
                    "Missing cracked shell after " + cause + ", got " + sprites);
        });
        scene.picture("f18_i05_" + cause);
    }

    /** All four supplies stay under the same ground for both halves of the measurement. */
    private static final class Cost {
        private static final WindowSize WINDOW = new WindowSize(1920, 1080, 4);
        private static final int INCUBATORS = 4;
        private static final int SPACING_BLOCKS = 4;
        private static final List<BlockPos> MASTERS =
                IntStream.range(0, INCUBATORS)
                        .mapToObj(index -> MASTER.east(SPACING_BLOCKS * index))
                        .toList();

        private static final int WARM_UP_TICKS = 600;

        /** One minute between two readings of the server's tick time. */
        private static final int READING_TICKS = 1200;

        /** The ticks of a minute that may pass without progress: packets and the start. */
        private static final int MISSED_TICKS = 10;

        private static final double NANOS_PER_MILLI = 1.0e6;
        private static final double GATE_LIMIT_MS = 2;

        private static final int NEAR_BLOCKS = 3;
        private static final int FAR_BLOCKS = 12;
        private static final int UNLIMITED_FRAME_RATE = 260;

        /** The tenth of a frame that the gate allows at the 85 frames per second of a tester. */
        private static final double OUTLINE_LIMIT_MS = 1.31;

        // The cap's north face starts at z = 3/16 and reaches y = 31/16.
        private static final double CAP_FRONT = 3.0 / 16;
        private static final double CAP_TOP = 31.0 / 16;
        private static final double OVER_LID = CAP_TOP + 1.0 / 16;
        private static final double ON_LID = CAP_TOP - 1.0 / 16;

        private final ClientGameTestContext context;
        private final TestSingleplayerContext world;
        private final ProcessorScene scene;
        private final CostReport report;

        Cost(ClientGameTestContext context, TestSingleplayerContext world) {
            this.context = context;
            this.world = world;
            this.scene = new ProcessorScene(context, world);
            this.report =
                    new CostReport(
                            context,
                            new CostReport.Labels(
                                    "F1.8 I5", "Incubator", "f18_incubator_cost.txt"));
        }

        void measure() {
            for (String rule : List.of("advance_time", "advance_weather", "spawn_mobs")) {
                this.scene.command("gamerule minecraft:" + rule + " false");
            }
            this.scene.command("time set 1000");
            this.scene.command("weather clear");
            this.scene.scene.machines.hold(ItemStack.EMPTY);
            this.world
                    .getServer()
                    .runOnServer(server ->
                            require(!MachineTurbo.isOn(), "Turbo is on, so no cost counts"));
            for (BlockPos master : MASTERS) {
                this.scene.scene.place(master.below(), BlockInit.CREATIVE_GENERATOR.get());
            }
            view(NEAR_BLOCKS, OVER_LID);
            this.context.waitTicks(WARM_UP_TICKS);
            double without = serverMillis(List.of());
            measureFrames();
            // The frame numbers are safe before the second half of the gate can fail.
            this.report.write();
            MASTERS.subList(1, INCUBATORS).forEach(this::startIncubator);
            view(NEAR_BLOCKS, OVER_LID);
            this.context.waitTicks(CostReport.SETTLE_TICKS);
            double with = serverMillis(MASTERS);
            boolean gateHolds = with - without < GATE_LIMIT_MS;
            this.report.limit(
                    gateHolds,
                    "Server tick: %.3f ms without a machine, %.3f ms with four running"
                            + " Incubators, %.3f ms more, limit %.2f ms",
                    without,
                    with,
                    with - without,
                    GATE_LIMIT_MS);
            this.report.write();
            require(gateHolds, "Four running Incubators cost too much: " + this.report.lastLine());
        }

        private void startIncubator(BlockPos master) {
            this.world
                    .getServer()
                    .runOnServer(server -> {
                        var incubator = IncubatorFixtures.place(server.overworld(), master);
                        Bed.MIXED.load(
                                incubator, MachineDye.NONE, EggPrinterScene.FULL_ENERGY_FE, 0, 0);
                    });
            Fixture.waitForMachine(this.context, master, IncubatorFixtures.block());
            this.context.waitFor(
                    client ->
                            client.level.getBlockEntity(master)
                                            instanceof IncubatorBlockEntity machine
                                    && machine.isActive()
                                    && Bed.MIXED.matches(machine),
                    CostReport.SETTLE_TICKS);
        }

        /** The three samples are a minute apart on the server clock, even on a slow client. */
        private double serverMillis(List<BlockPos> running) {
            var server = this.world.getServer();
            double[] readings = new double[CostReport.READINGS];
            for (int i = 0; i < CostReport.READINGS; i++) {
                List<Integer> before = server.computeOnServer(s -> progress(s, running));
                long start = server.computeOnServer(s -> s.overworld().getGameTime());
                server.waitFor(
                        s -> s.overworld().getGameTime() >= start + READING_TICKS,
                        READING_TICKS + CostReport.SETTLE_TICKS);
                readings[i] =
                        server.computeOnServer(MinecraftServer::getAverageTickTimeNanos)
                                / NANOS_PER_MILLI;
                List<Integer> after = server.computeOnServer(s -> progress(s, running));
                for (int egg = 0; egg < before.size(); egg++) {
                    int worked = after.get(egg) - before.get(egg);
                    require(
                            worked >= READING_TICKS - MISSED_TICKS,
                            "Egg " + egg + " advanced only " + worked + " ticks");
                }
            }
            this.report.add(
                    "Server tick with %d running Incubators: %s ms",
                    running.size(), Arrays.toString(readings));
            Arrays.sort(readings);
            require(readings[0] > 0, "The server gave no tick time");
            return readings[CostReport.READINGS / 2];
        }

        private static List<Integer> progress(MinecraftServer server, List<BlockPos> running) {
            require(!MachineTurbo.isOn(), "Turbo enabled during cost measurement");
            List<Integer> values = new ArrayList<>();
            for (BlockPos master : running) {
                var incubator =
                        (IncubatorBlockEntity) ScreenFrames.machine(server.overworld(), master);
                require(
                        incubator.isActive()
                                && incubator.lampTier() == 0
                                && Bed.MIXED.matches(incubator),
                        "Missing base lamp or mixed bed at " + master);
                for (int place = 0; place < EGG_PLACES; place++) {
                    require(
                            incubator.clock(place).running(),
                            "Stopped egg " + place + " at " + master);
                    values.add(IncubatorFixtures.progress(incubator, place));
                }
            }
            return List.copyOf(values);
        }

        private void measureFrames() {
            try (Restore _ = this.scene.window(WINDOW);
                    Restore _ = this.report.option(Options::enableVsync, false);
                    Restore _ = this.report.option(Options::framerateLimit, UNLIMITED_FRAME_RATE);
                    Restore _ =
                            this.report.option(
                                    Options::inactivityFpsLimit, InactivityFpsLimit.MINIMIZED)) {
                view(NEAR_BLOCKS, OVER_LID);
                double noneNear = this.report.frameMillis("no machine, 3 blocks");
                requireCrosshair(false);
                view(FAR_BLOCKS, OVER_LID);
                double noneFar = this.report.frameMillis("no machine, 12 blocks");

                startIncubator(MASTER);
                verifyWork();
                view(FAR_BLOCKS, OVER_LID);
                double incubatorFar = this.report.frameMillis("one running Incubator, 12 blocks");
                view(NEAR_BLOCKS, OVER_LID);
                requireCrosshair(false);
                this.scene.capture("f18_i05_crosshair_off");
                double incubatorNear =
                        this.report.frameMillis(
                                "one running Incubator, 3 blocks, crosshair over it");
                view(NEAR_BLOCKS, ON_LID);
                requireCrosshair(true);
                this.scene.capture("f18_i05_crosshair_on");
                double outlined =
                        this.report.frameMillis("one running Incubator, 3 blocks, crosshair on it");

                verifyWork();
                this.report.reportShare("3 blocks", noneNear, incubatorNear);
                this.report.reportShare("12 blocks", noneFar, incubatorFar);
                this.report.limit(
                        outlined - incubatorNear <= OUTLINE_LIMIT_MS,
                        "Outline and hover box at 3 blocks: %.3f ms more in a frame, limit %.2f ms",
                        outlined - incubatorNear,
                        OUTLINE_LIMIT_MS);
            }
        }

        private void verifyWork() {
            this.world.getServer().runOnServer(server -> progress(server, List.of(MASTER)));
        }

        private void view(int blocks, double targetHeight) {
            double x = MASTER.getX() - 0.5;
            this.scene.scene.view(
                    x,
                    MASTER.getY(),
                    MASTER.getZ() - blocks,
                    x,
                    MASTER.getY() + targetHeight,
                    MASTER.getZ() + CAP_FRONT);
        }

        private void requireCrosshair(boolean expected) {
            this.context.waitTicks(2);
            this.context.runOnClient(client ->
                    require(
                            client.gameMode.getPlayerMode() == GameType.CREATIVE
                                    && onMachine(client) == expected,
                            "Crosshair at " + client.hitResult));
        }
    }
}
