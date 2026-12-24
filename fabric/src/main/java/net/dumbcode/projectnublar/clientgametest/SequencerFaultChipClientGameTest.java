package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture.MASTER;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DnaSource;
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
 * blocks in front of the machine. In each case the panel's issue lines and the server's issue mask
 * (no bit, or only {@code NO_INPUT}) stay as they are for 20 ticks:
 *
 * <ul>
 *   <li>A blank Hard Drive in, no sample, idle: no issue line. {@code
 *       f14c_p10_sequencer_drive_idle}: the panel above the Sequencer with no red issue line.
 *   <li>The drive taken out, a cow's filled syringe in as the sample: the panel says "No input".
 *       {@code f14c_p10_sequencer_sample_no_drive}: the panel with the red line "No input".
 *   <li>The sample taken out, a sequenced drive in, the synthesis inputs (water, bone meal, sugar,
 *       leaves, a chicken Embryo Syringe) put in, another screen laid over the Sequencer for a
 *       second, and Begin clicked once it is on: synthesis runs on the server, so the Sequencer
 *       still knew the drive that it showed, and the panel has no issue line. {@code
 *       f14c_p10_sequencer_synthesis}: the panel of the running synthesis with no red issue line.
 *       Begin picks the Tyrannosaurus from the drive.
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
    private static final int SYNTHESIS_DRIVE_INDEX = 27;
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
                        DRIVE_INDEX, new ItemStack(ItemInit.HARD_DRIVE.get()),
                        SYNTHESIS_DRIVE_INDEX, SequencerPlayer.synthesisDrive(),
                        SAMPLE_INDEX, cowSyringe(),
                        WATER_INDEX, new ItemStack(Items.WATER_BUCKET),
                        BONE_INDEX, new ItemStack(Items.BONE_MEAL, INGREDIENTS),
                        SUGAR_INDEX, new ItemStack(Items.SUGAR, INGREDIENTS),
                        LEAVES_INDEX, new ItemStack(Items.OAK_LEAVES, INGREDIENTS),
                        TUBE_INDEX, SequencerPlayer.birdEmbryo()));
        input.select(EMPTY_HOTBAR);
        try (Restore _ = scene.reducedMotion()) {
            player.open(MASTER, STAND);
            player.insert(menu -> menu.storageDisplaySlot, DRIVE_INDEX);
            context.runOnClient(client ->
                    require(
                            SequencerPlayer.screen(client)
                                    .getMenu()
                                    .storageSlot
                                    .getItem()
                                    .is(ItemInit.HARD_DRIVE.get()),
                            "The idle Sequencer has no drive"));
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
     * Takes the sample out, puts in a sequenced drive and the inputs through their pop-ups, goes to
     * another screen and back, and clicks Begin. Closes the screen once synthesis runs.
     */
    private static void runSynthesis(
            TestSingleplayerContext world, PlayerInput input, SequencerPlayer player) {
        player.open(MASTER, STAND);
        player.remove(menu -> menu.dnaInputDisplaySlot, menu -> menu.dnaInputSlot, SAMPLE_INDEX);
        require(input.stack(SAMPLE_INDEX).is(ItemInit.SYRINGE.get()), "The syringe did not return");
        player.insert(menu -> menu.storageDisplaySlot, SYNTHESIS_DRIVE_INDEX);
        player.tab(SequencerPlayer.SYNTHESIS_TAB_X);
        player.insert(menu -> menu.waterInputDisplaySlot, WATER_INDEX);
        player.insert(menu -> menu.boneMatterInputDisplaySlot, BONE_INDEX);
        player.insert(menu -> menu.sugarInputDisplaySlot, SUGAR_INDEX);
        player.insert(menu -> menu.plantMatterInputDisplaySlot, LEAVES_INDEX);
        player.insert(menu -> menu.embryoInputDisplaySlot, TUBE_INDEX);
        player.coverAndReturn();
        player.begin();
        try {
            world.getServer()
                    .waitFor(
                            server ->
                                    ((SequencerBlockEntity)
                                                    server.overworld().getBlockEntity(MASTER))
                                            .isSynthesizing(),
                            TIMEOUT_TICKS);
        } catch (AssertionError timeout) {
            throw new IllegalStateException(
                    "Begin started nothing after another screen lay over the Sequencer", timeout);
        }
        input.closeScreen();
    }

    /**
     * Waits until the panel shows exactly these issue lines, requires that they and the server's
     * issue mask (the bits of these issues and no other) stay so for about a second, and saves the
     * picture.
     */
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
        int mask = 0;
        for (MachineIssue issue : MachineIssue.values()) {
            if (issues.contains(Component.translatable(issue.translationKey()).getString())) {
                mask |= 1 << issue.bit();
            }
        }
        PanelProbe.requireIssuesHold(input, MASTER, issues, mask, picture);
        ClientGameTestScreenshots.capture(input.context, picture);
    }

    /** A syringe filled from a cow, as a player's draw gives it. */
    private static ItemStack cowSyringe() {
        DNAData cow = new DNAData();
        cow.setSource(DnaSource.SYRINGE);
        cow.setEntityType(EntityTypes.COW);
        cow.setDnaPercentage(0.5);
        ItemStack syringe = new ItemStack(ItemInit.SYRINGE.get());
        cow.saveTo(syringe);
        return syringe;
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
