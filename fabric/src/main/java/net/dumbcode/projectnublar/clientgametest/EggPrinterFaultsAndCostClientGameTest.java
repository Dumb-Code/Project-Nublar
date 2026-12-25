package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.EggPrinterScene.MASTER;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import java.util.stream.IntStream;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.entity.EggPrinterBlockEntity;
import net.dumbcode.projectnublar.block.entity.EggPrinterMachine;
import net.dumbcode.projectnublar.clientgametest.EggPrinterScene.Contents;
import net.dumbcode.projectnublar.clientgametest.EggPrinterScene.Difference;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.MachineCostClientGameTest.CaseResult;
import net.dumbcode.projectnublar.clientgametest.MachineCostClientGameTest.FrameClock;
import net.dumbcode.projectnublar.clientgametest.MachineCostClientGameTest.FrameWindow;
import net.dumbcode.projectnublar.clientgametest.MachineScreenClientGameTest.GuiProbe;
import net.dumbcode.projectnublar.clientgametest.Pictures.PixelBox;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.WindowSize;
import net.dumbcode.projectnublar.gametest.machine.EggPrinterFixtures;
import net.dumbcode.projectnublar.machine.MachineTurbo;
import net.dumbcode.projectnublar.machine.rule.MachineDye;
import net.dumbcode.projectnublar.machine.rule.RunClock;
import net.dumbcode.projectnublar.printer.rule.EggShow;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.InactivityFpsLimit;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * F1.7 P5. The faults of the Egg Printer and what it costs.
 *
 * <p>What to look for:
 *
 * <ul>
 *   <li>{@code f17_p05_idle}: a printer with power at rest: the lights are lit and stand still.
 *   <li>{@code f17_p05_printing_a} and {@code _b}: 20 and at least 60 % of one print. The two
 *       meters show one and three green cells of four, the patterns of the red and the blue screen
 *       have moved, and another one of the six lamps is dark.
 *   <li>{@code f17_p05_no_power}: a dark printer with grey lights, and dark grey smoke beside its
 *       lamp panel at the viewer's right. No smoke covers the lid.
 *   <li>{@code f17_p05_no_power_screen}: its screen with the red chip "No power".
 *   <li>{@code f17_p05_failed}: bits of shell fly at the platform, which stands down with no egg on
 *       it. The lid is shut.
 *   <li>{@code f17_p05_crosshair_on} and {@code _off}: the views of the outline's cost: the block
 *       outline around the printer, then none.
 * </ul>
 *
 * <p>Code checks: the changes and the stillness of the lights; smoke, dark lights and the red chip
 * at a power loss; a failed print leaves bits, a Cracked Artificial Egg and no egg on the platform.
 *
 * <p>Cost, in one flat world with turbo off and no chips. The machine gate (D285): the server's
 * smoothed tick time, the median of three readings one minute apart, without a machine and with
 * four printing Egg Printers, may rise by less than 2 ms; more fails the scene. Two limits are only
 * reported, with "over the limit" beside a number that is over: the frame rate with one printing
 * printer 3 and 12 blocks in front of the camera keeps at least 90 % of that of the same view with
 * no machine, the crosshair on no block; and with the crosshair on the printer at 3 blocks, the
 * outline and the hover box add at most 1.31 ms to a frame. All numbers go to the log and to {@code
 * cost/f17_egg_printer_cost.txt} in the run folder. They hold for the computer that ran it, with no
 * other work on it.
 *
 * <p>This is the last of the printer's scenes, so it reports the guessed limits that did not hold
 * in any of them ({@link EggPrinterScene#reportGuessedLimits}), also in a run that does not name
 * it.
 *
 * <p>The round starts with {@code tools/client-gametest/run_on_hidden_desktop.py} and the scenes by
 * name in {@code NUBLAR_TESTS}: one run of all, then one more run that names only the scenes that
 * failed. All five scenes take about 26 minutes, this one about 14 of them.
 */
public final class EggPrinterFaultsAndCostClientGameTest implements FabricClientGameTest {
    private static final WindowSize WINDOW = new WindowSize(1280, 960, 2);
    private static final int FIRST_TICKS = EggPrinterScene.PRINT_TICKS / 5;
    private static final int SECOND_PERCENT = 60;
    private static final int LAST_TICKS = EggPrinterScene.PRINT_TICKS - 10;

    /** The steps of the lights' motion come every 10 ticks and start again after 60 steps. */
    private static final int LIGHT_STEP_TICKS = 10;

    private static final int LIGHT_ROUND_TICKS = 60 * LIGHT_STEP_TICKS;

    /** The fronts of the two walls that hold the lights, at the viewer's left and right. */
    private static final AABB LEFT_WALL =
            new AABB(0.5, 0.25, -0.125, 0.8125, 0.8125, -0.125).move(MASTER);

    private static final AABB RIGHT_WALL =
            new AABB(-0.8125, 0.25, -0.125, -0.5, 0.8125, -0.125).move(MASTER);

    private static final double MIN_LIGHT_CHANGE = 0.02;
    private static final double MAX_STILL_CHANGE = 0.001;
    private static final int STILL_TICKS = 25;

    /** The red screen: a cold grey with no power, a clear red with power. */
    private static final Vec3 RED_SCREEN = EggPrinterScene.leftWall(62, 57);

    private static final int LIT_RED = 60;
    private static final int DARK_RED = 15;
    private static final int LOSS_TIMEOUT_TICKS = 80;
    private static final int CLEAR_AIR_TIMEOUT_TICKS = 200;

    /** The first two puffs of three hang beside the machine at this tick after the loss. */
    private static final int SMOKE_TICKS = 14;

    private static final float BREAK = 0;
    private static final int BREAK_TIMEOUT_TICKS = 60;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            // Report the scenes before this one in a run that does not name this one.
            EggPrinterScene.reportGuessedLimits();
            return;
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            EggPrinterScene scene = new EggPrinterScene(context, world);
            try (Restore _ = scene.studio(WINDOW)) {
                scene.look(EggPrinterScene.CLOSED_BOX, EggPrinterScene.FRONT);
                showIdle(scene);
                showPrinting(scene);
                showPowerLoss(scene);
                showFailedPrint(scene);
            }
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            new Cost(context, world).measure();
        }
        EggPrinterScene.reportGuessedLimits();
    }

    private static void showIdle(EggPrinterScene scene) {
        scene.loadIdle(true, MachineDye.NONE);
        Path first = scene.picture("f17_p05_idle");
        scene.context.waitTicks(STILL_TICKS);
        Path second = scene.picture("f17_p05_idle_later");
        double moved = changedShare(scene, first, second, EggPrinterScene.CLOSED_BOX);
        EggPrinterScene.checkGuessedLimit(
                moved <= MAX_STILL_CHANGE,
                "The idle printer: share " + moved + " changed, at most " + MAX_STILL_CHANGE);
        int red = redness(scene, first);
        EggPrinterScene.checkGuessedLimit(
                red >= LIT_RED,
                "The red screen with power: red over blue " + red + ", at least " + LIT_RED);
    }

    private static void showPrinting(EggPrinterScene scene) {
        scene.loadPrint(EntityInit.GALLIMIMUS.get(), FIRST_TICKS, MachineDye.NONE);
        try (Restore _ = scene.frames.freeze()) {
            RunClock clock = scene.clock();
            long first = Math.max(scene.frames.gameTime(), ScreenFrames.runTime(clock, 20)) + 1;
            long later = ScreenFrames.runTime(clock, SECOND_PERCENT);
            // One step past a whole round, so that both screens and the lamps show another picture.
            long second =
                    first
                            + Math.ceilDiv(later - first, LIGHT_ROUND_TICKS) * LIGHT_ROUND_TICKS
                            + LIGHT_STEP_TICKS;
            Path one = scene.pictureAt("f17_p05_printing_a", first);
            Path two = scene.pictureAt("f17_p05_printing_b", second);
            for (AABB wall : List.of(LEFT_WALL, RIGHT_WALL)) {
                double moved = changedShare(scene, one, two, wall);
                EggPrinterScene.checkGuessedLimit(
                        moved >= MIN_LIGHT_CHANGE,
                        "The lights at "
                                + wall
                                + " in a print: share "
                                + moved
                                + " changed, at least "
                                + MIN_LIGHT_CHANGE);
            }
        }
    }

    private static double changedShare(EggPrinterScene scene, Path first, Path second, AABB box) {
        PixelBox pixels = scene.boxOf(box);
        return Difference.of(Pictures.read(first), Pictures.read(second), pixels).changedShare();
    }

    /** Returns red over blue of the red screen in a picture. */
    private static int redness(EggPrinterScene scene, Path picture) {
        BufferedImage image = Pictures.read(picture);
        int colour = scene.colourAt(image, RED_SCREEN);
        return ((colour >> 16) & 0xFF) - (colour & 0xFF);
    }

    private static void showPowerLoss(EggPrinterScene scene) {
        scene.look(EggPrinterScene.OPEN_BOX, EggPrinterScene.FRONT);
        scene.loadPrint(EntityInit.GALLIMIMUS.get(), FIRST_TICKS, MachineDye.NONE);
        scene.context.runOnClient(client ->
                require(ProcessorScene.particles(client) == 0, "Smoke is in the air already"));
        scene.change(printer -> printer.getEnergyStorage().setEnergy(0));
        scene.context.waitFor(
                client -> EggPrinterScene.printer(client.level).isDark(), LOSS_TIMEOUT_TICKS);
        scene.context.waitTicks(SMOKE_TICKS);
        scene.context.runOnClient(client ->
                require(ProcessorScene.particles(client) > 0, "The power loss gave no smoke"));
        Path dark = scene.picture("f17_p05_no_power");
        int red = redness(scene, dark);
        EggPrinterScene.checkGuessedLimit(
                Math.abs(red) <= DARK_RED,
                "The dark red screen: red over blue " + red + ", at most " + DARK_RED);

        scene.openScreen();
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
                                Constants.modLoc("egg_printer/chip_fault")),
                        "The chip \"No power\" is not red"));
        scene.processor.capture("f17_p05_no_power_screen");
        scene.processor.close();
    }

    private static void showFailedPrint(EggPrinterScene scene) {
        scene.loadIdle(true, MachineDye.NONE);
        scene.look(EggPrinterScene.CLOSED_BOX, EggPrinterScene.ABOVE);
        scene.context.waitFor(
                client -> ProcessorScene.particles(client) == 0, CLEAR_AIR_TIMEOUT_TICKS);
        scene.load(Contents.print(EntityInit.GALLIMIMUS.get(), LAST_TICKS), BREAK);
        scene.context.waitFor(client -> ProcessorScene.particles(client) > 0, BREAK_TIMEOUT_TICKS);
        scene.picture("f17_p05_failed");
        scene.await(printer ->
                printer.eggShow() == EggShow.NONE
                        && printer.platformBlend().active()
                        && !printer.lidBlend().active());
        scene.context.runOnClient(client ->
                require(
                        Pictures.submittedItemSprites(client, MASTER).isEmpty(),
                        "An egg stands on the platform after the failed print"));
        scene.change(printer -> {
            ItemStack egg = printer.getItem(EggPrinterMachine.SLOT_EGG_OUTPUT);
            require(
                    egg.is(ItemInit.CRACKED_ARTIFICIAL_EGG.get()) && egg.getCount() == 1,
                    "The failed print gave " + egg);
        });
    }

    /**
     * The cost cases in a world with no wall and no other machine. The Creative Generators lie in
     * the floor below the printers; the first one is there from the start, so that the views with
     * and without the printer have the same ground.
     */
    private static final class Cost {
        private static final WindowSize WINDOW = new WindowSize(1920, 1080, 4);
        private static final int PRINTERS = 4;
        private static final int SPACING_BLOCKS = 4;
        private static final List<BlockPos> MASTERS =
                IntStream.range(0, PRINTERS)
                        .mapToObj(index -> MASTER.east(SPACING_BLOCKS * index))
                        .toList();

        private static final int BONE_MEAL = 64;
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

        private static final double PRINTER_MIDDLE = 0.55;

        /**
         * Just over the printer, so that the crosshair is on nothing, with the machine and without.
         */
        private static final double OVER_PRINTER = 1.4;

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
                                    "F1.7 P5", "printer", "f17_egg_printer_cost.txt"));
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
            this.scene.scene.place(MASTER.below(), BlockInit.CREATIVE_GENERATOR.get());
            view(NEAR_BLOCKS, OVER_PRINTER);
            this.context.waitTicks(WARM_UP_TICKS);
            double without = serverMillis(List.of());
            measureFrames();
            // The frame numbers are safe before the second half of the gate can fail.
            this.report.write();
            MASTERS.subList(1, PRINTERS).forEach(this::startPrinter);
            double with = serverMillis(MASTERS);
            boolean gateHolds = with - without < GATE_LIMIT_MS;
            this.report.limit(
                    gateHolds,
                    "Server tick: %.3f ms without a machine, %.3f ms with four printing Egg"
                            + " Printers, %.3f ms more, limit %.2f ms",
                    without,
                    with,
                    with - without,
                    GATE_LIMIT_MS);
            this.report.write();
            require(
                    gateHolds,
                    "Four printing Egg Printers cost too much: " + this.report.lastLine());
        }

        /** Places a printer over a Creative Generator and starts a print of ten minutes. */
        private void startPrinter(BlockPos master) {
            this.scene.scene.place(master.below(), BlockInit.CREATIVE_GENERATOR.get());
            this.world
                    .getServer()
                    .runOnServer(server -> {
                        EggPrinterBlockEntity printer =
                                EggPrinterFixtures.place(server.overworld(), master);
                        ProcessorScene.charge(printer);
                        printer.setItem(
                                EggPrinterMachine.SLOT_BONE_MEAL,
                                new ItemStack(Items.BONE_MEAL, BONE_MEAL));
                        printer.setItem(
                                EggPrinterMachine.SLOT_SYRINGE,
                                EggPrinterMachine.embryoSyringe(EntityInit.GALLIMIMUS.get()));
                    });
            Fixture.waitForMachine(this.context, master, EggPrinterFixtures.block());
            this.context.waitFor(
                    client ->
                            client.level.getBlockEntity(master)
                                            instanceof EggPrinterBlockEntity printer
                                    && printer.isActive()
                                    && EggPrinterScene.animated(printer),
                    CostReport.SETTLE_TICKS);
        }

        /** Returns the median of the server's tick times, with a proof that the printers print. */
        private double serverMillis(List<BlockPos> printing) {
            var server = this.world.getServer();
            double[] readings = new double[CostReport.READINGS];
            for (int i = 0; i < CostReport.READINGS; i++) {
                List<Integer> before = server.computeOnServer(s -> progress(s, printing));
                this.context.waitTicks(READING_TICKS);
                readings[i] =
                        server.computeOnServer(MinecraftServer::getAverageTickTimeNanos)
                                / NANOS_PER_MILLI;
                List<Integer> after = server.computeOnServer(s -> progress(s, printing));
                for (int machine = 0; machine < printing.size(); machine++) {
                    int worked = after.get(machine) - before.get(machine);
                    require(
                            worked >= READING_TICKS - MISSED_TICKS,
                            "Printer " + machine + " printed only " + worked + " ticks");
                }
            }
            this.report.add(
                    "Server tick with %d printing Egg Printers: %s ms",
                    printing.size(), Arrays.toString(readings));
            Arrays.sort(readings);
            require(readings[0] > 0, "The server gave no tick time");
            return readings[CostReport.READINGS / 2];
        }

        private static List<Integer> progress(MinecraftServer server, List<BlockPos> printing) {
            return printing.stream()
                    .map(master -> {
                        require(
                                server.overworld().getBlockEntity(master)
                                                instanceof EggPrinterBlockEntity printer
                                        && printer.isActive(),
                                "The Egg Printer at " + master + " does not print");
                        return EggPrinterFixtures.progress(
                                (EggPrinterBlockEntity) server.overworld().getBlockEntity(master));
                    })
                    .toList();
        }

        private void measureFrames() {
            try (Restore _ = this.scene.window(WINDOW);
                    Restore _ = this.report.option(Options::enableVsync, false);
                    Restore _ = this.report.option(Options::framerateLimit, UNLIMITED_FRAME_RATE);
                    Restore _ =
                            this.report.option(
                                    Options::inactivityFpsLimit, InactivityFpsLimit.MINIMIZED)) {
                view(NEAR_BLOCKS, OVER_PRINTER);
                double noneNear = this.report.frameMillis("no machine, 3 blocks");
                view(FAR_BLOCKS, OVER_PRINTER);
                double noneFar = this.report.frameMillis("no machine, 12 blocks");

                startPrinter(MASTER);
                view(FAR_BLOCKS, OVER_PRINTER);
                double printerFar = this.report.frameMillis("one printing Egg Printer, 12 blocks");
                view(NEAR_BLOCKS, OVER_PRINTER);
                requireCrosshair(false);
                this.scene.capture("f17_p05_crosshair_off");
                double printerNear =
                        this.report.frameMillis(
                                "one printing Egg Printer, 3 blocks, crosshair over it");
                view(NEAR_BLOCKS, PRINTER_MIDDLE);
                requireCrosshair(true);
                this.scene.capture("f17_p05_crosshair_on");
                double outlined =
                        this.report.frameMillis(
                                "one printing Egg Printer, 3 blocks, crosshair on it");

                this.report.reportShare("3 blocks", noneNear, printerNear);
                this.report.reportShare("12 blocks", noneFar, printerFar);
                this.report.limit(
                        outlined - printerNear <= OUTLINE_LIMIT_MS,
                        "Outline and hover box at 3 blocks: %.3f ms more in a frame, limit %.2f ms",
                        outlined - printerNear,
                        OUTLINE_LIMIT_MS);
            }
        }

        /** Looks from the ground in front of the printer's place at a height over its foot. */
        private void view(int blocks, double targetHeight) {
            this.scene.scene.view(
                    MASTER.getX(),
                    MASTER.getY(),
                    MASTER.getZ() - blocks,
                    MASTER.getX(),
                    MASTER.getY() + targetHeight,
                    MASTER.getZ());
        }

        private void requireCrosshair(boolean onPrinter) {
            this.context.waitTicks(2);
            this.context.runOnClient(client -> {
                boolean onBlock =
                        client.hitResult instanceof BlockHitResult hit
                                && hit.getType() == HitResult.Type.BLOCK;
                boolean on =
                        onBlock
                                && EggPrinterScene.CLOSED_BOX
                                        .inflate(0.1)
                                        .contains(client.hitResult.getLocation());
                require(
                        client.gameMode.getPlayerMode() == GameType.CREATIVE
                                && on == onPrinter
                                && onBlock == onPrinter,
                        "The crosshair is on " + client.hitResult);
            });
        }
    }

    /** The measurements and ledger shared by the Egg Printer and Incubator cost scenes. */
    static final class CostReport {
        static final int SETTLE_TICKS = 100;
        static final int READINGS = 3;
        private static final int WINDOW_TICKS = 400;
        private static final double MILLIS_PER_SECOND = 1000;
        private static final double MIN_FRAME_SHARE = 0.9;

        /** The tester's frame, which every frame gate is judged on (MachineCostClientGameTest). */
        private static final double REFERENCE_FRAME_MS = MILLIS_PER_SECOND / 85;

        /** A little over 20 frames per second: a view at this pace waits for the ticks. */
        private static final double TICK_PACE_FPS = 25;

        private static final FrameClock CLOCK = new FrameClock();

        record Labels(String scene, String machine, String file) {}

        private final ClientGameTestContext context;
        private final Labels labels;
        private final List<String> lines = new ArrayList<>();

        CostReport(ClientGameTestContext context, Labels labels) {
            this.context = context;
            this.labels = labels;
            this.context.runOnClient(client -> CLOCK.registerOnce());
        }

        String lastLine() {
            return this.lines.getLast();
        }

        /** Sets a client option until the restore. */
        <T> Restore option(Function<Options, OptionInstance<T>> option, T value) {
            T before = this.context.computeOnClient(client -> option.apply(client.options).get());
            this.context.runOnClient(client -> option.apply(client.options).set(value));
            return () ->
                    this.context.runOnClient(client -> option.apply(client.options).set(before));
        }

        /**
         * Returns the time of a frame at the median of the windows' frame rates. The picture first:
         * in the round of 2026-12-22 the client drew one frame per tick until it had taken one, so
         * the views before that had no usable frame rate. A view that is still at that pace says
         * so.
         */
        double frameMillis(String view) {
            ClientGameTestScreenshots.capture(
                    this.context,
                    (this.labels.scene() + " cost " + view)
                            .toLowerCase(Locale.ROOT)
                            .replaceAll("[^a-z0-9]+", "_"));
            this.context.waitTicks(SETTLE_TICKS);
            List<FrameWindow> windows = new ArrayList<>(READINGS);
            for (int i = 0; i < READINGS; i++) {
                this.context.runOnClient(client -> CLOCK.start());
                this.context.waitTicks(WINDOW_TICKS);
                windows.add(this.context.computeOnClient(client -> CLOCK.stop()));
            }
            CaseResult result = new CaseResult(view, view, "", windows);
            limit(result.medianFps() > TICK_PACE_FPS, "Frame, %s: %s", view, result.summary());
            return MILLIS_PER_SECOND / result.medianFps();
        }

        /**
         * Judges the added time per frame; two readings, of which one is at tick pace, give none.
         */
        void reportShare(String view, double without, double with) {
            if (Math.max(without, with) >= MILLIS_PER_SECOND / TICK_PACE_FPS) {
                add("Frame rate at %s: no usable reading", view);
                return;
            }
            double added = with - without;
            limit(
                    added <= REFERENCE_FRAME_MS / MIN_FRAME_SHARE - REFERENCE_FRAME_MS,
                    "Frame rate at %s: %.1f fps without the %s, %.1f fps with it, %.3f ms more in"
                            + " a frame; that keeps %.1f %% of 85 fps, at least %.0f %%",
                    view,
                    MILLIS_PER_SECOND / without,
                    this.labels.machine(),
                    MILLIS_PER_SECOND / with,
                    added,
                    REFERENCE_FRAME_MS / (REFERENCE_FRAME_MS + added) * 100,
                    MIN_FRAME_SHARE * 100);
        }

        /** Reports a result, with "over the limit" beside it when its limit does not hold. */
        void limit(boolean holds, String text, Object... values) {
            add(holds ? text : text + " - over the limit", values);
        }

        void add(String text, Object... values) {
            String line = String.format(Locale.ROOT, text, values);
            Constants.LOG.info("{} cost: {}", this.labels.scene(), line);
            this.lines.add(line);
        }

        void write() {
            Path file =
                    this.context.computeOnClient(client ->
                            client.gameDirectory
                                    .toPath()
                                    .resolve("cost")
                                    .resolve(this.labels.file()));
            try {
                Files.createDirectories(file.getParent());
                Files.write(file, this.lines);
            } catch (IOException exception) {
                throw new UncheckedIOException("Cannot write " + file, exception);
            }
        }
    }
}
