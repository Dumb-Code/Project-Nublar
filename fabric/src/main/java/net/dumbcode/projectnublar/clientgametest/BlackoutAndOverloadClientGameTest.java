package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.client.screen.AdvancedGeneratorScreen;
import net.dumbcode.projectnublar.clientgametest.AdvancedGeneratorStatesClientGameTest.Site;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.MachineScreenClientGameTest.GuiProbe;
import net.dumbcode.projectnublar.clientgametest.MachineScreenClientGameTest.GuiProbe.DrawnText;
import net.dumbcode.projectnublar.clientgametest.PlayerInput.GuiPoint;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.WindowSize;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.gametest.machine.EggPrinterFixtures;
import net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures;
import net.dumbcode.projectnublar.gametest.power.AdvancedGeneratorFixtures;
import net.dumbcode.projectnublar.gametest.power.PowerTestInit;
import net.dumbcode.projectnublar.gametest.power.TestConsumerBlockEntity;
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.machine.rule.MachineIssue;
import net.dumbcode.projectnublar.menutypes.AdvancedGeneratorMenu;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * A blackout of a lab, and the overload of a advanced generator (F1.14 scene S6; audits 714 and
 * 629).
 *
 * <ul>
 *   <li>{@code f114_blackout_lit}: from left to right an Incubator, a Sequencer, an Egg Printer and
 *       a Fossil Processor on one cable, 4.5 seconds after their Basic Generator tripped. All four
 *       are still lit.
 *   <li>{@code f114_blackout_dark}: half a second after the 5 seconds. All four are dark, and the
 *       panel over each says "No power".
 *   <li>{@code f114_blackout_still}: some seconds later the same dark lab. The Sequencer and the
 *       Egg Printer are still models now and look the same as before.
 *   <li>{@code f114_blackout_back}: the generator runs again, and all four are lit.
 *   <li>{@code f114_overload_screen}: the generator's screen in an overload. The box at the top
 *       right is red, with "Overload" and under it "Trip: 20 s", whole inside the box. {@code
 *       f114_overload_screen_beside} has the approved view on the left; there the lower line is
 *       still the fuel time.
 *   <li>{@code f114_overload_over}: the same screen after the load went down, with a green box and
 *       the fuel time in the lower line.
 *   <li>{@code f114_overload_hover}: the hover box of the generator says "Overload: trips in 20 s"
 *       in red.
 * </ul>
 */
public final class BlackoutAndOverloadClientGameTest implements FabricClientGameTest {
    private static final int LINE_Z = 2;
    private static final BlockPos PROCESSOR = new BlockPos(2, -60, LINE_Z - 2);
    private static final BlockPos PRINTER = new BlockPos(5, -60, LINE_Z - 1);
    private static final BlockPos SEQUENCER = new BlockPos(8, -60, LINE_Z - 2);
    private static final int INCUBATOR_X = 11;
    private static final BlockPos LINE_START = new BlockPos(0, -60, LINE_Z);
    private static final int LINE = 13;
    private static final BlockPos BASIC = LINE_START.east(LINE);
    private static final BlockPos BIG_LOAD = BASIC.east();
    private static final Vec3 LAB_VIEW = new Vec3(6.5, -60, -7);

    private static final int COAL = 16;
    private static final int TOO_MUCH_FE = 1_000;
    private static final int TIMEOUT_TICKS = 400;
    private static final int LIT_PICTURE_AGE = 90;
    private static final int DARK_PICTURE_AGE = 110;
    private static final int BLACKOUT_SLACK_TICKS = 6;

    /** The Sequencer and the Egg Printer give up their renderer this long after the dark. */
    private static final int LOOK_TICKS = 60;

    private static final int LOOK_SLACK_TICKS = 8;
    private static final int RELIGHT_TICKS = 40;

    private static final BlockPos ADVANCED = new BlockPos(4, -60, -16);
    private static final Vec3 ADVANCED_VIEW = new Vec3(4.5, -60, -19.5);
    private static final WindowSize LAB_WINDOW = new WindowSize(1280, 720, 2);

    /** The scale of the upper row of the approved picture. */
    private static final WindowSize SCREEN_WINDOW = new WindowSize(1080, 720, 3);

    private static final String APPROVED = "2026-12-21-large-generator-screen-approved.png";

    /** The left and top edge of the overload view in the approved picture, with its energy bar. */
    private static final int APPROVED_LEFT = 616;

    private static final int APPROVED_TOP = 40;
    private static final int BAR_WIDTH = 8;
    private static final int PANEL_WIDTH = 184;
    private static final int PANEL_HEIGHT = 182;
    private static final int TRIP_ROOM = 54;
    private static final String TRIP = "Trip: 20 s";
    private static final String HOVER_TRIP = "Overload: trips in 20 s";
    private static final int LIGHT_LOAD_FE = 200;
    private static final Identifier RED_CHIP = Constants.modLoc("generator/chip_overload");

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        require(
                NublarConfig.overloadTrips()
                        && TOO_MUCH_FE - NublarConfig.advancedOutputFePerTick() == 200,
                "The scene needs the default output and a generator that trips");
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            Site site = new Site(context, world);
            try (Restore _ = site.scene.processor.window(LAB_WINDOW)) {
                blackout(site);
            }
            overload(site);
        }
    }

    // The blackout (audit 714).

    private static void blackout(Site site) {
        List<BlockPos> lab = buildLab(site);
        ClientGameTestContext context = site.context;
        site.scene.input.stand(LAB_VIEW, new Vec3(LAB_VIEW.x, -59, LINE_Z - 1));
        site.world.getConnection().waitForChunksRender();
        requireLit(site, lab, true, "before the blackout");
        site.server(level -> {
            // A load that keeps its energy is soon full and no longer empties the reserve.
            consumer(level).setDrainFePerTick(TOO_MUCH_FE);
            consumer(level).setRatedDrawFePerTick(TOO_MUCH_FE);
        });
        site.world
                .getServer()
                .waitFor(
                        server ->
                                GeneratorLookClientGameTest.generator(server.overworld(), BASIC)
                                        .isTripped(),
                        TIMEOUT_TICKS);

        // A picture can take some ticks, so the game's clock counts.
        long trip = gameTime(site);
        waitUntil(site, trip + LIT_PICTURE_AGE);
        requireLit(site, lab, true, LIT_PICTURE_AGE + " ticks after the trip");
        site.scene.processor.capture("f114_blackout_lit");
        requireDarkInTime(site, lab, trip);
        requireNoPower(site, lab);
        site.scene.processor.capture("f114_blackout_dark");

        long dark = trip + NublarConfig.unpoweredRunTicks();
        waitUntil(site, dark + LOOK_TICKS - LOOK_SLACK_TICKS);
        requireStill(site, false);
        waitUntil(site, dark + LOOK_TICKS + LOOK_SLACK_TICKS);
        requireStill(site, true);
        requireLit(site, lab, false, "at rest in the dark");
        requireNoPower(site, lab);
        site.scene.processor.capture("f114_blackout_still");

        // A Basic Generator starts again by itself once the load is gone.
        site.server(level -> level.setBlockAndUpdate(BIG_LOAD, Blocks.AIR.defaultBlockState()));
        context.waitFor(
                client -> lab.stream().noneMatch(pos -> machine(client.level, pos).isDark()),
                TIMEOUT_TICKS);
        context.waitTicks(RELIGHT_TICKS);
        requireLit(site, lab, true, "after the line came back");
        site.scene.processor.capture("f114_blackout_back");
    }

    /** Watches each machine until half a second after the time at which it must go dark. */
    private static void requireDarkInTime(Site site, List<BlockPos> lab, long trip) {
        long[] darkAt = new long[lab.size()];
        Arrays.fill(darkAt, -1);
        while (gameTime(site) < trip + DARK_PICTURE_AGE) {
            long age = gameTime(site) - trip;
            for (int i = 0; i < darkAt.length; i++) {
                BlockPos pos = lab.get(i);
                if (darkAt[i] < 0
                        && site.context.computeOnClient(
                                client -> machine(client.level, pos).isDark())) {
                    darkAt[i] = age;
                }
            }
            site.context.waitTick();
        }
        int expected = NublarConfig.unpoweredRunTicks();
        for (long age : darkAt) {
            require(
                    Math.abs(age - expected) <= BLACKOUT_SLACK_TICKS,
                    "The machines went dark at " + Arrays.toString(darkAt) + ", not " + expected);
        }
    }

    private static long gameTime(Site site) {
        return site.context.computeOnClient(client -> client.level.getGameTime());
    }

    private static void waitUntil(Site site, long gameTime) {
        site.context.waitFor(client -> client.level.getGameTime() >= gameTime, TIMEOUT_TICKS);
    }

    /** Builds the four machines with full buffers on one cable; returns their master cells. */
    private static List<BlockPos> buildLab(Site site) {
        var scene = site.scene.processor.scene;
        int cells = BlockInit.INCUBATOR.definition().cellCount();
        int depth = 0;
        for (int cell = 0; cell < cells; cell++) {
            depth = Math.max(depth, IncubatorFixtures.cell(BlockPos.ZERO, cell).getZ());
        }
        BlockPos incubator = new BlockPos(INCUBATOR_X, -60, LINE_Z - 1 - depth);
        List<BlockPos> lab = List.of(PROCESSOR, PRINTER, SEQUENCER, incubator);
        site.scene.processor.place(PROCESSOR);
        site.server(level -> {
            EggPrinterFixtures.place(level, PRINTER);
            MachineChainClientGameTest.placeSequencer(level, SEQUENCER);
            // The Creative Generator that comes with it would feed it for ever.
            level.setBlockAndUpdate(SEQUENCER.east(), Blocks.AIR.defaultBlockState());
            IncubatorFixtures.place(level, incubator);
        });
        Fixture.waitForMachine(site.context, PRINTER, EggPrinterFixtures.block());
        Fixture.waitForMachine(site.context, SEQUENCER, BlockInit.SEQUENCER.block().get());
        Fixture.waitForMachine(site.context, incubator, IncubatorFixtures.block());
        scene.place(BASIC, BlockInit.BASIC_GENERATOR.get());
        scene.line(LINE_START, LINE);
        scene.place(BIG_LOAD, PowerTestInit.CONSUMER.get());
        site.server(level -> consumer(level).setRatedDrawFePerTick(0));
        scene.fuel(BASIC, COAL);
        site.server(level -> lab.forEach(pos -> ProcessorScene.charge(machine(level, pos))));
        site.context.waitFor(
                client ->
                        lab.stream()
                                .map(pos -> machine(client.level, pos))
                                .allMatch(machine -> machine.isPowered() && !machine.isDark()),
                TIMEOUT_TICKS);
        site.context.waitFor(
                client -> isStill(client, PRINTER) && isStill(client, SEQUENCER), TIMEOUT_TICKS);
        return lab;
    }

    private static TestConsumerBlockEntity consumer(BlockGetter level) {
        return StarterLabClientGameTest.consumer(level, BIG_LOAD);
    }

    private static MachineBlockEntity machine(BlockGetter level, BlockPos pos) {
        require(
                level.getBlockEntity(pos) instanceof MachineBlockEntity,
                "Missing the machine at " + pos);
        return (MachineBlockEntity) level.getBlockEntity(pos);
    }

    private static void requireLit(Site site, List<BlockPos> lab, boolean lit, String when) {
        site.context.runOnClient(client -> {
            for (BlockPos pos : lab) {
                require(
                        MachineAssemblyClientGameTest.isLit(client, pos) == lit
                                && machine(client.level, pos).isDark() != lit,
                        "Lit is not " + lit + " at " + pos + " " + when);
            }
        });
    }

    private static void requireNoPower(Site site, List<BlockPos> lab) {
        String noPower = Component.translatable(MachineIssue.NO_POWER.translationKey()).getString();
        site.context.runOnClient(client -> {
            for (BlockPos pos : lab) {
                PanelProbe panel = PanelProbe.of(client, pos);
                require(
                        panel.hasLine(noPower),
                        "The panel at " + pos + " says " + panel.lines + ", not " + noPower);
            }
        });
    }

    private static boolean isStill(Minecraft client, BlockPos pos) {
        return !machine(client.level, pos).getBlockState().getValue(MachineBlock.ANIMATED);
    }

    private static void requireStill(Site site, boolean still) {
        site.context.runOnClient(client -> {
            for (BlockPos pos : List.of(PRINTER, SEQUENCER)) {
                require(
                        isStill(client, pos) == still,
                        "The still model of the dark machine at " + pos + " is not " + still);
            }
        });
    }

    // The overload (audit 629).

    private static void overload(Site site) {
        AdvancedGeneratorFixtures generator = site.place(ADVANCED, Direction.SOUTH);
        site.server(level -> generator.fuel(COAL));
        site.start(generator);
        site.waitAge(ADVANCED, Site.RUNNING_AGE);
        TestConsumerBlockEntity load = site.load(generator, LIGHT_LOAD_FE);
        try (Restore _ = site.scene.processor.window(SCREEN_WINDOW)) {
            open(site);
            awaitFuelLine(site);
            startOverload(site, generator, load);
            site.context.runOnClient(BlackoutAndOverloadClientGameTest::checkTripLine);
            Path picture = site.scene.processor.capture("f114_overload_screen");
            sheet(site, picture);
            site.thaw();

            site.server(level -> load.setRatedDrawFePerTick(LIGHT_LOAD_FE));
            awaitFuelLine(site);
            site.scene.processor.capture("f114_overload_over");
            site.scene.input.closeScreen();
        }
        aim(site);
        site.context.waitFor(
                client -> !GeneratorHoverClientGameTest.hudText(client).isEmpty(), TIMEOUT_TICKS);
        startOverload(site, generator, load);
        site.context.waitFor(
                client -> GeneratorHoverClientGameTest.hudText(client).contains(HOVER_TRIP));
        site.scene.processor.capture("f114_overload_hover");
        site.thaw();
    }

    /** Fills the buffer, draws 200 FE per tick too much and stops the ticks in the overload. */
    private static void startOverload(
            Site site, AdvancedGeneratorFixtures generator, TestConsumerBlockEntity load) {
        site.server(level -> {
            generator.fill();
            load.setRatedDrawFePerTick(TOO_MUCH_FE);
        });
        site.context.waitFor(client ->
                GeneratorHoverClientGameTest.hoverLines(client, ADVANCED).stream()
                        .anyMatch(line -> line.startsWith("Overload: trips in ")));
        if (site.context.computeOnClient(client -> client.gui.screen() != null)) {
            site.context.waitFor(client ->
                    screen(client).getMenu().value(AdvancedGeneratorMenu.OVERLOADED) == 1);
        }
        site.scene.freeze();
    }

    private static void aim(Site site) {
        site.scene.input.aim(ADVANCED_VIEW, ADVANCED.above(), Direction.NORTH);
    }

    private static void open(Site site) {
        site.scene.input.give(Map.of());
        site.scene.input.useOn(ADVANCED_VIEW, ADVANCED.above(), Direction.NORTH);
        site.context.waitForScreen(AdvancedGeneratorScreen.class);
        site.scene.input.parkMouse();
    }

    private static AdvancedGeneratorScreen screen(Minecraft client) {
        require(client.gui.screen() instanceof AdvancedGeneratorScreen, "The screen is closed");
        return (AdvancedGeneratorScreen) client.gui.screen();
    }

    private static GuiRenderState frame(Minecraft client) {
        return GuiProbe.screen(client, screen(client), 2, 2);
    }

    private static List<DrawnText> texts(Minecraft client) {
        return GuiProbe.text(frame(client));
    }

    /** Waits until the screen shows the fuel time in the line, and no trip time. */
    private static void awaitFuelLine(Site site) {
        site.context.waitFor(
                client ->
                        texts(client).stream().anyMatch(line -> line.value().startsWith("Fuel: "))
                                && texts(client).stream()
                                        .noneMatch(line -> line.value().startsWith("Trip: ")),
                TIMEOUT_TICKS);
    }

    /** A line that does not fit its room ends in an ellipsis, so the whole text proves the fit. */
    private static void checkTripLine(Minecraft client) {
        require(
                GuiProbe.hasSprite(client, frame(client), RED_CHIP),
                "The box of the overload is not red");
        List<String> lines = texts(client).stream().map(DrawnText::value).toList();
        require(
                lines.contains("Overload")
                        && lines.contains(TRIP)
                        && lines.stream().noneMatch(line -> line.startsWith("Fuel")),
                "The overload shows " + lines);
        require(
                client.font.width(TRIP) <= TRIP_ROOM,
                TRIP + " is " + client.font.width(TRIP) + " pixels wide");
    }

    private static void sheet(Site site, Path picture) {
        GuiPoint corner =
                site.context.computeOnClient(client -> PlayerInput.corner(screen(client)));
        int scale = SCREEN_WINDOW.scale();
        int width = PANEL_WIDTH * scale;
        int height = PANEL_HEIGHT * scale;
        BufferedImage approved =
                PictureSheet.mockUp(picture, APPROVED)
                        .getSubimage(APPROVED_LEFT, APPROVED_TOP, width, height);
        BufferedImage game =
                Pictures.read(picture)
                        .getSubimage(
                                (corner.x() - BAR_WIDTH) * scale,
                                corner.y() * scale,
                                width,
                                height);
        PictureSheet.beside(picture, "f114_overload_screen_beside", approved, game);
    }
}
