package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity.SLOT_FILTER;
import static net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity.SLOT_INPUT;
import static net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity.SLOT_TEST_TUBE;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;
import static net.dumbcode.projectnublar.clientgametest.ProcessorScene.MASTER;

import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import net.dumbcode.projectnublar.api.fossil.Quality;
import net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity;
import net.dumbcode.projectnublar.client.processor.ProcessorScreen;
import net.dumbcode.projectnublar.clientgametest.ClientGameTestScreenshots.Part;
import net.dumbcode.projectnublar.clientgametest.ClientGameTestScreenshots.Region;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Panel;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.gametest.machine.ProcessorFixtures;
import net.dumbcode.projectnublar.machine.MachineMenu;
import net.dumbcode.projectnublar.machine.rule.MachineIssue;
import net.dumbcode.projectnublar.processor.rule.ProcessorStatus.Kind;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;

/**
 * F1.3 P6. A working Processor loses its power, then gets it back, then the player takes its filter
 * out.
 *
 * <p>Code checks: at the loss the only issue is NO_POWER, the client's machine is dark, not powered
 * and not at work, and the run keeps its progress; the client gets the smoke of exactly three puffs
 * and the power-down sound plays once; the chip reads "No power" in red; with power again the run
 * goes on from the kept progress; without the filter the only issue is NO_FILTER; the screen has no
 * warning tab (D531), and its narration names the chip's text.
 *
 * <p>The two screen pictures have templates ({@link ScreenTemplate}), with the chip and the slots
 * as their own parts. The two pictures of the world have none.
 *
 * <ul>
 *   <li>{@code f13_p06_working.png}: at noon, the Fossil Processor from the front: a tall, light
 *       grey drum on a low base, with a wide dark grey cap, a blue screen with a beige fossil and
 *       small blue tanks at both sides. No smoke.
 *   <li>{@code f13_p06_dark_with_smoke.png}: the same machine from the same camera, a moment after
 *       the power loss. Its housing is slightly darker, and the screen, the gauges and the tanks
 *       are dark grey in place of blue and green. Dark grey smoke hangs just above the cap.
 *   <li>{@code f13_p06_no_power_screen.png}: the Processor screen, with nothing right of the panel.
 *       The energy bar at the left edge is empty. The chip reads "No power" on a red frame with a
 *       red "!" icon (D533), and no slot glows.
 *   <li>{@code f13_p06_no_filter_screen.png}: the same screen with a full energy bar, and nothing
 *       right of the panel. The filter slot at the top left is empty and has an amber glow with the
 *       word "Filter", and the chip reads "Insert a filter". The filter is in the first slot of the
 *       inventory.
 *   <li>{@code f14b_p02_processor_output_full.png}: the output grid is full, the red chip reads
 *       "Output full" beside its red alert icon, and nothing lies right of the panel.
 * </ul>
 */
public final class ProcessorFaultClientGameTest implements FabricClientGameTest {
    private static final int FILTER_PLACE = 9;
    private static final int WORK_TICKS = 5;

    /**
     * The progress at the power loss, exact for the template: the chip reads "4m 0s" for the last
     * time and the gauge shows the first used water.
     */
    private static final int LOSS_PROGRESS = 19;

    private static final int PUFFS_OF_A_LOSS = 3;

    /** The puffs come 0, 10 and 20 ticks after the loss. The rest shows that no fourth comes. */
    private static final int PUFF_WATCH_TICKS = 50;

    /** The tick of the watch at which the first two puffs hang over the machine. */
    private static final int PICTURE_TICK = 14;

    private static final int FAULT_TIMEOUT_TICKS = 80;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            ProcessorScene scene = new ProcessorScene(context, world);
            scene.place(MASTER);
            try (Restore _ = scene.hideReadouts()) {
                scene.scene.view(5.3, -60, -4.6, 4.0, -58.3, 1.0);
                startRun(scene);
                followLoss(scene);
                showNoPower(scene);
                scene.change(machine -> {
                    require(
                            ProcessorFixtures.progress(machine) == LOSS_PROGRESS,
                            "The run moved without power");
                    ProcessorScene.charge(machine);
                });
                AtomicInteger observedProgress = new AtomicInteger(LOSS_PROGRESS);
                world.getServer()
                        .waitFor(server -> {
                            if (!(server.overworld().getBlockEntity(MASTER)
                                    instanceof ProcessorBlockEntity machine)) {
                                return false;
                            }
                            int now = ProcessorFixtures.progress(machine);
                            boolean regressed = now < LOSS_PROGRESS;
                            if (regressed) {
                                observedProgress.set(now);
                            }
                            return regressed || (machine.isActive() && now > LOSS_PROGRESS);
                        });
                require(
                        observedProgress.get() == LOSS_PROGRESS,
                        "The run fell from tick "
                                + LOSS_PROGRESS
                                + " to "
                                + observedProgress.get());
                takeFilterOut(scene);
                showOutputFull(scene);
            }
        }
    }

    /** Starts a run, takes its picture and empties the machine's buffer at an exact progress. */
    private static void startRun(ProcessorScene scene) {
        scene.change(machine -> {
            machine.setItem(SLOT_FILTER, new ItemStack(ItemInit.IRON_FILTER.get()));
            machine.setItem(SLOT_TEST_TUBE, new ItemStack(ItemInit.TEST_TUBE_ITEM.get()));
            machine.setItem(
                    SLOT_INPUT,
                    ProcessorScene.fossil(EntityInit.TYRANNOSAURUS_REX.getId(), Quality.COMMON));
            machine.getFluidTank().fill(0, Fluids.WATER, 1000, false);
            ProcessorScene.charge(machine);
        });
        scene.context.waitFor(client ->
                client.level.getBlockEntity(MASTER) instanceof ProcessorBlockEntity machine
                        && machine.isActive());
        scene.context.waitTicks(WORK_TICKS);
        try (Restore _ = scene.frozenTicks()) {
            scene.context.runOnClient(client ->
                    require(
                            clientMachine(client).isPowered()
                                    && !clientMachine(client).isDark()
                                    && ProcessorScene.particles(client) == 0,
                            "The working machine is dark, or smoke is in the air already"));
            scene.captureMachine("f13_p06_working");
            scene.advanceRunTo(LOSS_PROGRESS);
            scene.change(machine -> {
                require(machine.powerDownSounds() == 0, "The machine lost its power before");
                machine.getEnergyStorage().setEnergy(0);
            });
        }
    }

    /** Counts the smoke puffs of the loss and takes the picture of the dark machine. */
    private static void followLoss(ProcessorScene scene) {
        int puffs = 0;
        int before = 0;
        boolean pictureTaken = false;
        int ticksAfterLoss = 0;
        for (int tick = 0; ticksAfterLoss < PUFF_WATCH_TICKS; tick++) {
            require(tick < FAULT_TIMEOUT_TICKS + PUFF_WATCH_TICKS, "The machine never went dark");
            int now = scene.context.computeOnClient(ProcessorScene::particles);
            puffs += now > before ? 1 : 0;
            before = now;
            ticksAfterLoss += puffs > 0 ? 1 : 0;
            if (ticksAfterLoss >= PICTURE_TICK && !pictureTaken) {
                require(puffs == 2, "Expected the second puff by now, found " + puffs);
                requireDark(scene);
                scene.captureMachine("f13_p06_dark_with_smoke");
                pictureTaken = true;
            }
            scene.context.waitTick();
        }
        require(puffs == PUFFS_OF_A_LOSS, "The loss sent " + puffs + " smoke puffs, not 3");
        requireDark(scene);
        scene.change(machine ->
                require(
                        machine.powerDownSounds() == 1,
                        "The power-down sound played " + machine.powerDownSounds() + " times"));
    }

    private static void requireDark(ProcessorScene scene) {
        scene.change(machine ->
                require(
                        machine.issueMask() == 1 << MachineIssue.NO_POWER.bit()
                                && ProcessorFixtures.progress(machine) == LOSS_PROGRESS,
                        "Expected only NO_POWER at progress "
                                + LOSS_PROGRESS
                                + ", found the issues "
                                + machine.issueMask()
                                + " at "
                                + ProcessorFixtures.progress(machine)));
        scene.context.runOnClient(client -> {
            ProcessorBlockEntity machine = clientMachine(client);
            require(
                    machine.isDark() && !machine.isPowered() && !machine.isActive(),
                    "The client's machine is not dark");
        });
    }

    private static void showNoPower(ProcessorScene scene) {
        try (Restore _ = scene.reducedMotion()) {
            scene.open(MASTER, Direction.NORTH);
            scene.checkFrame(frame -> {
                require(
                        frame.menu().data(MachineMenu.DATA_ISSUES)
                                == 1 << MachineIssue.NO_POWER.bit(),
                        "The menu has the issues " + frame.menu().data(MachineMenu.DATA_ISSUES));
                frame.requireNoFaultTab();
                frame.requireNarration("No power");
                frame.requireChipIcon("icon_fault");
                require(
                        frame.chip().text().equals("No power")
                                && frame.chip().look().equals("chip_fault")
                                && frame.status() == Kind.NO_POWER
                                && frame.menu().ticksLeft() == 4800 - LOSS_PROGRESS
                                && frame.menu().data(MachineMenu.DATA_ENERGY_PER_MILLE) == 0,
                        "The paused run shows " + frame.chip());
                frame.requireNoSlotGlow();
            });
            scene.captureScreen("f13_p06_no_power_screen");
            scene.close();
        }
    }

    private static void showOutputFull(ProcessorScene scene) {
        scene.change(machine -> {
            require(!machine.getItem(SLOT_INPUT).isEmpty(), "The paused fossil is missing");
            machine.setItem(SLOT_FILTER, new ItemStack(ItemInit.IRON_FILTER.get()));
            for (int index = 0; index < ProcessorBlockEntity.OUTPUT_SLOT_COUNT; index++) {
                machine.setItem(
                        ProcessorBlockEntity.OUTPUT_SLOT_START + index,
                        new ItemStack(Items.COBBLESTONE, 64));
            }
            ProcessorScene.charge(machine);
        });
        try (Restore _ = scene.reducedMotion()) {
            scene.context.waitFor(
                    client ->
                            client.gui.screen() instanceof ProcessorScreen screen
                                    && screen.getMenu().data(MachineMenu.DATA_ISSUES)
                                            == 1 << MachineIssue.OUTPUT_FULL.bit(),
                    80);
            scene.checkFrame(frame -> {
                require(
                        frame.status() == Kind.OUTPUT_FULL
                                && frame.chip().text().equals("Output full")
                                && frame.chip().look().equals("chip_fault"),
                        "The blocked Processor shows " + frame.chip());
                frame.requireChipIcon("icon_fault");
                frame.requireNoFaultTab();
            });
            scene.captureAndCompare(
                    "f14b_p02_processor_output_full",
                    new Region(440, 22, 154, 26),
                    new Part("grid", new Region(361, 144, 130, 128)));
            scene.context.runOnClient(ProcessorFaultClientGameTest::checkAllIssueMasks);
        }
    }

    private static void checkAllIssueMasks(Minecraft client) {
        MachineMenu menu = ProcessorFrame.screen(client).getMenu();
        int actual = menu.data(MachineMenu.DATA_ISSUES);
        try {
            for (int mask = 0; mask < (1 << MachineIssue.values().length); mask++) {
                menu.setData(MachineMenu.DATA_ISSUES, mask);
                new ProcessorFrame(client).requireNoFaultTab();
            }
        } finally {
            menu.setData(MachineMenu.DATA_ISSUES, actual);
        }
    }

    private static void takeFilterOut(ProcessorScene scene) {
        scene.give(Map.of());
        try (Restore _ = scene.reducedMotion()) {
            scene.open(MASTER, Direction.NORTH);
            // Each click takes some ticks and no generator feeds the machine.
            scene.change(ProcessorScene::charge);
            scene.clickSlot(Panel.PROCESSOR, SLOT_FILTER);
            scene.clickSlot(Panel.PROCESSOR, scene.inventorySlot(FILTER_PLACE));
            scene.parkMouse();
            scene.change(ProcessorScene::charge);
            scene.context.waitFor(client ->
                    client.gui.screen() instanceof ProcessorScreen screen
                            && screen.getMenu().data(MachineMenu.DATA_ISSUES)
                                    == 1 << MachineIssue.NO_FILTER.bit());
            scene.change(machine ->
                    require(
                            machine.getItem(SLOT_FILTER).isEmpty()
                                    && ProcessorFixtures.wrongFilter(machine)
                                    && !machine.isActive(),
                            "The machine still works without a filter"));
            scene.checkFrame(frame -> {
                frame.requireNoFaultTab();
                frame.requireNarration("Insert a filter");
                require(
                        frame.chip().text().equals("Insert a filter"),
                        "Without a filter the chip is " + frame.chip());
                frame.requireOnlyGlow("glow_slot_warn", 22, 19);
            });
            scene.captureScreen("f13_p06_no_filter_screen");
        }
    }

    private static ProcessorBlockEntity clientMachine(Minecraft client) {
        return ProcessorScene.machine(client.level, MASTER);
    }
}
