package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture.MASTER;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DnaSource;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.client.sequencer.screen.SequencerScreen;
import net.dumbcode.projectnublar.clientgametest.ClientGameTestScreenshots.Part;
import net.dumbcode.projectnublar.clientgametest.ClientGameTestScreenshots.Region;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.MachineScreenClientGameTest.GuiProbe;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.machine.MachineMenu;
import net.dumbcode.projectnublar.machine.MachineTurbo;
import net.dumbcode.projectnublar.machine.rule.MachineIssue;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Sequencer fault chips and the bounds of its Sequence page.
 *
 * <p>{@code f14b_p02_sequencer_no_power}: the drive and sample are in place, the power bar is
 * empty, and the red alert chip reads "No power". {@code f14b_p02_sequencer_output_full}: the
 * leftover slot is full and glows, and the red alert chip reads "Output full". Both pictures show
 * the icon and words inside the frame with nothing to its right.
 *
 * <p>F1.4c P10 (Task 13), in a second world: a survival player opens a placed Sequencer with a
 * right-click and moves each stack through the slot pop-ups with the mouse. The code reads the
 * floating panel's lines as the renderer submits them, with the screen closed and the player four
 * blocks in front of the machine:
 *
 * <ul>
 *   <li>A Hard Drive in, no sample, idle: no issue line. {@code f14c_p10_sequencer_drive_idle}: the
 *       panel above the Sequencer with no red issue line.
 *   <li>The drive taken out, a sample in: the panel says "No input". {@code
 *       f14c_p10_sequencer_sample_no_drive}: the panel with the red line "No input".
 *   <li>The sample taken out, the drive back in, the synthesis inputs (water, bone meal, sugar,
 *       leaves, an empty tube) put in and Begin clicked: synthesis runs on the server and the panel
 *       has no issue line. {@code f14c_p10_sequencer_synthesis}: the panel of the running synthesis
 *       with no red issue line. The genome that synthesis makes is set on the server, as the Edit
 *       tab leaves it: the Edit tab is not this line's feature.
 * </ul>
 */
public final class SequencerFaultChipClientGameTest implements FabricClientGameTest {
    private static final int RED_CHIP_TINT = 0x33DC2828;
    private static final int WIDE_FRAME_WIDTH = 351;
    private static final int NARROW_FRAME_WIDTH = 320;
    private static final int TIMEOUT_TICKS = 100;
    private static final int EMPTY_HOTBAR = 8;
    private static final int DRIVE_INDEX = 20;
    private static final int SAMPLE_INDEX = 21;
    private static final int WATER_INDEX = 22;
    private static final int BONE_INDEX = 23;
    private static final int SUGAR_INDEX = 24;
    private static final int LEAVES_INDEX = 25;
    private static final int TUBE_INDEX = 26;
    private static final int INGREDIENTS = 16;
    private static final Vec3 STAND = new Vec3(4.5, -60, -3.5);

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = Fixture.createWorld(context)) {
            Fixture fixture = new Fixture(context, world);
            ProcessorScene scene = new ProcessorScene(context, world);
            try (Restore _ = scene.reducedMotion()) {
                world.getServer()
                        .runOnServer(server -> {
                            var level = server.overworld();
                            var machine = MachineChainClientGameTest.placeSequencer(level, MASTER);
                            SequencerMachine.DEFINITION.rig().accept(machine);
                            level.setBlockAndUpdate(MASTER.east(), Blocks.AIR.defaultBlockState());
                            machine.getEnergyStorage().setEnergy(0);
                        });
                open(fixture);
                captureFault(
                        fixture, MachineIssue.NO_POWER, "No power", "f14b_p02_sequencer_no_power");
                blockLeftover(fixture);
                captureFault(
                        fixture,
                        MachineIssue.OUTPUT_FULL,
                        "Output full",
                        "f14b_p02_sequencer_output_full");
                context.runOnClient(SequencerFaultChipClientGameTest::checkAllIssueMasks);
            }
        }
        try (TestSingleplayerContext world = Fixture.createWorld(context)) {
            checkInputRule(context, world);
        }
    }

    /** The Sequencer's "No input" rule, seen on its floating panel (F1.4c P10). */
    private static void checkInputRule(
            ClientGameTestContext context, TestSingleplayerContext world) {
        Fixture fixture = new Fixture(context, world);
        ProcessorScene scene = new ProcessorScene(context, world);
        PlayerInput input = new PlayerInput(context, world);
        SequencerPlayer player = new SequencerPlayer(input);
        world.getServer()
                .runOnServer(server ->
                        MachineChainClientGameTest.placeSequencer(server.overworld(), MASTER));
        Fixture.waitForMachine(context, MASTER, BlockInit.SEQUENCER.block().get());
        input.gameMode(GameType.SURVIVAL);
        input.give(
                Map.of(
                        DRIVE_INDEX, rexDrive(),
                        SAMPLE_INDEX, cowSample(),
                        WATER_INDEX, new ItemStack(Items.WATER_BUCKET),
                        BONE_INDEX, new ItemStack(Items.BONE_MEAL, INGREDIENTS),
                        SUGAR_INDEX, new ItemStack(Items.SUGAR, INGREDIENTS),
                        LEAVES_INDEX, new ItemStack(Items.OAK_LEAVES, INGREDIENTS),
                        TUBE_INDEX, new ItemStack(ItemInit.TEST_TUBE_ITEM.get())));
        input.select(EMPTY_HOTBAR);
        try (Restore _ = scene.reducedMotion()) {
            player.open(MASTER, STAND);
            player.insert(menu -> menu.storageDisplaySlot, DRIVE_INDEX);
            input.closeScreen();
            requirePanelIssues(input, List.of(), "f14c_p10_sequencer_drive_idle");

            player.open(MASTER, STAND);
            player.remove(menu -> menu.storageDisplaySlot, menu -> menu.storageSlot, DRIVE_INDEX);
            player.insert(menu -> menu.dnaInputDisplaySlot, SAMPLE_INDEX);
            input.closeScreen();
            requirePanelIssues(
                    input,
                    List.of(
                            Component.translatable(MachineIssue.NO_INPUT.translationKey())
                                    .getString()),
                    "f14c_p10_sequencer_sample_no_drive");

            runSynthesis(world, input, player);
            requirePanelIssues(input, List.of(), "f14c_p10_sequencer_synthesis");
            world.getServer()
                    .runOnServer(server ->
                            require(
                                    ((SequencerBlockEntity)
                                                    server.overworld().getBlockEntity(MASTER))
                                            .isSynthesizing(),
                                    "Synthesis stopped before the panel was read"));
        }
    }

    /**
     * Takes the sample out, puts the drive back, puts the synthesis inputs in through their
     * pop-ups, sets the genome on the server and clicks Begin. Closes the screen once synthesis
     * runs.
     */
    private static void runSynthesis(
            TestSingleplayerContext world, PlayerInput input, SequencerPlayer player) {
        player.open(MASTER, STAND);
        player.remove(menu -> menu.dnaInputDisplaySlot, menu -> menu.dnaInputSlot, SAMPLE_INDEX);
        player.insert(menu -> menu.storageDisplaySlot, DRIVE_INDEX);
        world.getServer()
                .runOnServer(server ->
                        ((SequencerBlockEntity) server.overworld().getBlockEntity(MASTER))
                                .setDinoData(rexGenome()));
        player.tab(SequencerPlayer.SYNTHESIS_TAB_X);
        player.insert(menu -> menu.waterInputDisplaySlot, WATER_INDEX);
        player.insert(menu -> menu.boneMatterInputDisplaySlot, BONE_INDEX);
        player.insert(menu -> menu.sugarInputDisplaySlot, SUGAR_INDEX);
        player.insert(menu -> menu.plantMatterInputDisplaySlot, LEAVES_INDEX);
        player.insert(menu -> menu.emptyVialInputDisplaySlot, TUBE_INDEX);
        player.begin();
        world.getServer()
                .waitFor(
                        server ->
                                ((SequencerBlockEntity) server.overworld().getBlockEntity(MASTER))
                                        .isSynthesizing(),
                        TIMEOUT_TICKS);
        input.closeScreen();
    }

    /** Waits until the panel shows exactly these issue lines and saves the picture. */
    private static void requirePanelIssues(PlayerInput input, List<String> issues, String picture) {
        input.stand(STAND, new Vec3(MASTER.getX() + 0.5, MASTER.getY() + 3.0, MASTER.getZ() + 1.0));
        input.world.getConnection().waitForChunksRender();
        try {
            input.context.waitFor(
                    client -> PanelProbe.of(client, MASTER).issueLines().equals(issues),
                    TIMEOUT_TICKS);
        } catch (AssertionError timeout) {
            List<String> lines =
                    input.context.computeOnClient(client -> PanelProbe.of(client, MASTER).lines);
            throw new IllegalStateException(
                    picture + ": the panel reads " + lines + ", not the issues " + issues, timeout);
        }
        input.context.runOnClient(client ->
                require(
                        !PanelProbe.of(client, MASTER).frame.isEmpty(),
                        picture + ": no status panel was drawn"));
        ClientGameTestScreenshots.capture(input.context, picture);
    }

    /** A Hard Drive with a full Tyrannosaurus sample, enough for a synthesis of one. */
    private static ItemStack rexDrive() {
        DNAData rex = new DNAData();
        rex.setEntityType(EntityInit.TYRANNOSAURUS_REX.get());
        rex.setDnaPercentage(1.0);
        ItemStack drive = new ItemStack(ItemInit.HARD_DRIVE.get());
        DriveData.EMPTY.withSample(rex).saveTo(drive);
        return drive;
    }

    private static DinoData rexGenome() {
        var rex = EntityInit.TYRANNOSAURUS_REX.get();
        DinoData genome = new DinoData();
        genome.setBaseDino(rex);
        genome.addEntity(new DinoData.EntityInfo(rex, null), 100);
        return genome;
    }

    private static ItemStack cowSample() {
        DNAData cow = new DNAData();
        cow.setEntityType(EntityTypes.COW);
        cow.setDnaPercentage(0.5);
        cow.setSource(DnaSource.SYRINGE);
        ItemStack tube = new ItemStack(ItemInit.TEST_TUBE_ITEM.get());
        cow.saveTo(tube);
        return tube;
    }

    private static void blockLeftover(Fixture fixture) {
        var server = fixture.world.getServer();
        boolean turbo = server.computeOnServer(game -> MachineTurbo.isOn());
        server.runOnServer(game -> {
            var level = game.overworld();
            var machine = (SequencerBlockEntity) level.getBlockEntity(MASTER);
            ItemStack tubes = new ItemStack(ItemInit.TEST_TUBE_ITEM.get());
            machine.setItem(
                    SequencerMachine.SLOT_EMPTY_VIAL_OUTPUT,
                    tubes.copyWithCount(tubes.getMaxStackSize()));
            level.setBlockAndUpdate(
                    MASTER.east(), BlockInit.CREATIVE_GENERATOR.get().defaultBlockState());
            ProcessorScene.charge(machine);
            MachineTurbo.set(true);
        });
        try {
            server.waitFor(
                    game ->
                            game.overworld().getBlockEntity(MASTER)
                                            instanceof SequencerBlockEntity machine
                                    && machine.issueMask() == 1 << MachineIssue.OUTPUT_FULL.bit(),
                    TIMEOUT_TICKS);
        } finally {
            server.runOnServer(game -> MachineTurbo.set(turbo));
        }
    }

    private static void captureFault(
            Fixture fixture, MachineIssue issue, String words, String screenshot) {
        fixture.context.waitFor(
                client -> {
                    if (!(client.gui.screen() instanceof SequencerScreen screen)) {
                        return false;
                    }
                    var menu = screen.getMenu();
                    return menu.data(MachineMenu.DATA_ISSUES) == 1 << issue.bit()
                            && !menu.storageSlot.getItem().isEmpty()
                            && SequencerMachine.isSample(menu.dnaInputSlot.getItem());
                },
                TIMEOUT_TICKS);
        fixture.context.runOnClient(client -> {
            SequencerScreen screen = screen(client);
            if (issue == MachineIssue.OUTPUT_FULL) {
                ItemStack leftover = screen.getMenu().emptyVialOutputSlot.getItem();
                require(
                        leftover.is(ItemInit.TEST_TUBE_ITEM.get())
                                && leftover.getCount() == leftover.getMaxStackSize(),
                        "The leftover slot must be full while the sample waits");
            }
            GuiRenderState state = GuiProbe.screen(client, screen, 2, 2);
            require(
                    GuiProbe.text(state).stream().anyMatch(line -> line.value().equals(words)),
                    "The Sequencer chip did not draw " + words);
            require(
                    GuiProbe.hasSprite(
                                    client, state, Constants.modLoc("sequencer/chip_alert_fault"))
                            && GuiProbe.blits(
                                            client, state, Constants.modLoc("sequencer/chip_frame"))
                                    .stream()
                                    .anyMatch(piece -> piece.color() == RED_CHIP_TINT),
                    "The Sequencer chip has no red alert icon and tinted frame");
            requireInsideFrame(screen, state);
        });
        List<Part> parts =
                issue == MachineIssue.OUTPUT_FULL
                        ? List.of(new Part("leftover", new Region(684, 336, 50, 54)))
                        : List.of();
        ClientGameTestScreenshots.captureAndCompare(
                fixture.context, screenshot, new Region(610, 80, 148, 26), parts);
    }

    private static void checkAllIssueMasks(Minecraft client) {
        SequencerScreen screen = screen(client);
        MachineMenu menu = screen.getMenu();
        int actual = menu.data(MachineMenu.DATA_ISSUES);
        try {
            for (int mask = 0; mask < (1 << MachineIssue.values().length); mask++) {
                menu.setData(MachineMenu.DATA_ISSUES, mask);
                requireInsideFrame(screen, GuiProbe.screen(client, screen, 2, 2));
            }
        } finally {
            menu.setData(MachineMenu.DATA_ISSUES, actual);
        }
    }

    private static void requireInsideFrame(SequencerScreen screen, GuiRenderState state) {
        int width = screen.width < WIDE_FRAME_WIDTH ? NARROW_FRAME_WIDTH : WIDE_FRAME_WIDTH;
        int right = screen.leftPos() + (WIDE_FRAME_WIDTH - width) / 2 + width;
        GuiProbe.requireNothingRightOf(screen, state, right);
    }

    static void open(Fixture fixture) {
        // The menu packet resolves its master immediately on the client.
        Fixture.waitForMachine(fixture.context, MASTER, BlockInit.SEQUENCER.block().get());
        fixture.use(MASTER, Direction.NORTH);
        fixture.context.waitForScreen(SequencerScreen.class);
        fixture.context.runOnClient(client -> screen(client));
        fixture.pointAtGui(2, 2);
    }

    static SequencerScreen screen(Minecraft client) {
        require(
                client.gui.screen() instanceof SequencerScreen screen
                        && screen.getMenu().machine().getBlockPos().equals(MASTER),
                "Expected the Sequencer screen for the master at " + MASTER);
        return (SequencerScreen) client.gui.screen();
    }
}
