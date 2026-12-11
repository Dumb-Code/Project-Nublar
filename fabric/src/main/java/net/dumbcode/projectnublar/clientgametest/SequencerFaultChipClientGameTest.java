package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture.MASTER;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.List;
import net.dumbcode.projectnublar.Constants;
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
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

/**
 * Sequencer fault chips and the bounds of its Sequence page.
 *
 * <p>{@code f14b_p02_sequencer_no_power}: the drive and sample are in place, the power bar is
 * empty, and the red alert chip reads "No power". {@code f14b_p02_sequencer_output_full}: the
 * leftover slot is full and glows, and the red alert chip reads "Output full". Both pictures show
 * the icon and words inside the frame with nothing to its right.
 */
public final class SequencerFaultChipClientGameTest implements FabricClientGameTest {
    private static final int RED_CHIP_TINT = 0x33DC2828;
    private static final int WIDE_FRAME_WIDTH = 351;
    private static final int NARROW_FRAME_WIDTH = 320;
    private static final int TIMEOUT_TICKS = 100;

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
        waitForAssembly(fixture);
        fixture.use(MASTER, Direction.NORTH);
        fixture.context.waitForScreen(SequencerScreen.class);
        fixture.context.runOnClient(client -> screen(client));
        fixture.pointAtGui(2, 2);
    }

    static void waitForAssembly(Fixture fixture) {
        var definition = SequencerMachine.DEFINITION;
        BlockPos farCorner =
                MASTER.offset(
                        1 - definition.columns(), definition.rows() - 1, definition.depth() - 1);
        fixture.world.getConnection().waitForClientboundPackets();
        fixture.context.waitFor(
                client ->
                        client.level.getBlockEntity(MASTER) instanceof SequencerBlockEntity machine
                                && machine.isAssembled()
                                && BlockPos.betweenClosedStream(MASTER, farCorner)
                                        .filter(cell -> !cell.equals(MASTER))
                                        .allMatch(cell ->
                                                client.level
                                                        .getBlockState(cell)
                                                        .is(BlockInit.SEQUENCER.partBlock().get())),
                TIMEOUT_TICKS);
    }

    static SequencerScreen screen(Minecraft client) {
        require(
                client.gui.screen() instanceof SequencerScreen screen
                        && screen.getMenu().machine().getBlockPos().equals(MASTER),
                "Expected the Sequencer screen for the master at " + MASTER);
        return (SequencerScreen) client.gui.screen();
    }
}
