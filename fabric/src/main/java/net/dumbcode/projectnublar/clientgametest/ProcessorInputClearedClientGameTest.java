package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;
import static net.dumbcode.projectnublar.clientgametest.ProcessorScene.MASTER;

import java.util.Map;
import net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity;
import net.dumbcode.projectnublar.client.processor.ProcessorScreen;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.machine.MachineMenu;
import net.dumbcode.projectnublar.machine.rule.MachineIssue;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/**
 * F1.4c P9 (Task 13). A survival player puts a Diamond Computer Chip into a powered Fossil
 * Processor with a right-click, then loads it through its screen with an Iron Filter, two test
 * tubes, two fossils of one kind and a water bucket. The first run ends (its DNA tube lies in the
 * output grid) and the second runs to about half. The player then opens the screen and takes the
 * last fossil out with the mouse.
 *
 * <p>Code checks, while the second run is at about half: the bar on the machine's face has a fill
 * and the floating panel's bar fill covers some area (the same probes as below, so they can see a
 * fill). After the fossil is out: on the server the run's progress is 0, its clock is stopped, and
 * the issue mask has no {@code NO_INPUT} bit; the open screen's bar (the menu's per-mille value) is
 * 0; the bar on the machine's face (the renderer's progress meter) has no fill; the floating
 * panel's line reads "Extracting DNA 0 %", its bar fill covers no area, and no line says "No
 * input".
 *
 * <p>Pictures, the lead's three scenes with empty bars:
 *
 * <ul>
 *   <li>{@code f14c_p09_screen.png}: the Processor screen with its "Done" chip, the DNA tube of the
 *       first run in the output grid, the empty fossil slot and an empty progress arrow.
 *   <li>{@code f14c_p09_face.png}: the machine's front from close by: the left drum meter
 *       (progress) shows only its dark track, no green.
 *   <li>{@code f14c_p09_panel.png}: the machine from six blocks with the floating panel above it:
 *       "Extracting DNA 0 %" and an empty bar; no "No input" line.
 * </ul>
 */
public final class ProcessorInputClearedClientGameTest implements FabricClientGameTest {
    private static final int EMPTY_HOTBAR = 8;
    private static final int CHIP_SLOT = 0;
    private static final int FOSSILS = 2;

    /** The share of the second run at which the fossil comes out: about half. */
    private static final double HALF = 0.45;

    private static final int RUN_TIMEOUT_TICKS = 3_000;
    private static final String EXTRACTING_ZERO = "Extracting DNA 0 %";

    /** Ticks for the panel's bar to ease to the run's progress. */
    private static final int PANEL_SETTLE_TICKS = 10;

    private static final int FACE_FOV_DEGREES = 48;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            ProcessorScene scene = new ProcessorScene(context, world);
            PlayerInput input = new PlayerInput(context, world);
            ProcessorPlayer player = new ProcessorPlayer(input, scene);
            scene.command("time set noon");
            scene.place(MASTER);
            scene.power(MASTER);
            input.gameMode(GameType.SURVIVAL);
            input.give(Map.of(CHIP_SLOT, new ItemStack(ItemInit.DIAMOND_COMPUTER_CHIP.get())));
            input.select(CHIP_SLOT);
            player.rightClick(MASTER);
            require(input.stack(CHIP_SLOT).isEmpty(), "The right-click did not put in the chip");
            load(input, scene, player);

            int runTicks = runToHalfOfTheSecondRun(input);
            require(runTicks > 0, "The run has no length");
            checkBarsFilled(input, scene);
            player.takeFossil(MASTER, EMPTY_HOTBAR);
            checkCleared(input, scene);
            ClientGameTestScreenshots.capture(context, "f14c_p09_screen");
            input.closeScreen();
            // The usual close-up floats above the ground. A survival player falls out of it.
            try (Restore _ = scene.hideReadouts();
                    Restore _ =
                            ProcessorScreensClientGameTest.frames(scene)
                                    .closeUp(
                                            new Vec3(5.3, -60, -3.4),
                                            new Vec3(4.0, -58.5, 1.0),
                                            FACE_FOV_DEGREES)) {
                scene.captureMachine("f14c_p09_face");
            }
            standAtPanelView(input);
            context.waitFor(client -> PanelProbe.of(client, MASTER).hasLine(EXTRACTING_ZERO));
            context.runOnClient(ProcessorInputClearedClientGameTest::checkPanel);
            scene.capture("f14c_p09_panel");
        }
    }

    /** Puts the run's inputs into the inventory and moves each into its slot with the mouse. */
    private static void load(PlayerInput input, ProcessorScene scene, ProcessorPlayer player) {
        input.put(
                Map.of(
                        ProcessorPlayer.FILTER_INDEX, new ItemStack(ItemInit.IRON_FILTER.get()),
                        ProcessorPlayer.TUBE_INDEX,
                                new ItemStack(ItemInit.TEST_TUBE_ITEM.get(), FOSSILS),
                        ProcessorPlayer.FOSSIL_INDEX,
                                ProcessorPlayer.fossil().copyWithCount(FOSSILS),
                        ProcessorPlayer.WATER_INDEX, new ItemStack(Items.WATER_BUCKET)));
        player.open(MASTER, EMPTY_HOTBAR);
        scene.moveToMachine(ProcessorPlayer.FILTER_INDEX, ProcessorBlockEntity.SLOT_FILTER);
        scene.moveToMachine(ProcessorPlayer.WATER_INDEX, ProcessorBlockEntity.SLOT_WATER);
        scene.moveToMachine(ProcessorPlayer.TUBE_INDEX, ProcessorBlockEntity.SLOT_TEST_TUBE);
        scene.moveToMachine(ProcessorPlayer.FOSSIL_INDEX, ProcessorBlockEntity.SLOT_INPUT);
        input.closeScreen();
    }

    /** Waits until the first tube is out and the second run is at about half; its run time. */
    private static int runToHalfOfTheSecondRun(PlayerInput input) {
        input.world
                .getServer()
                .waitFor(
                        server -> {
                            ProcessorBlockEntity machine =
                                    ProcessorScene.machine(server.overworld(), MASTER);
                            var task = machine.tasks().getFirst();
                            return !machine.getItem(ProcessorBlockEntity.OUTPUT_SLOT_START)
                                            .isEmpty()
                                    && machine.getItem(ProcessorBlockEntity.SLOT_INPUT).getCount()
                                            == 1
                                    && task.running()
                                    && task.progressTicks() >= task.currentRunTimeTicks() * HALF;
                        },
                        RUN_TIMEOUT_TICKS);
        return input.world
                .getServer()
                .computeOnServer(server ->
                        ProcessorScene.machine(server.overworld(), MASTER)
                                .tasks()
                                .getFirst()
                                .currentRunTimeTicks());
    }

    /** Stands six blocks in front of the machine, with its floating panel in view. */
    private static void standAtPanelView(PlayerInput input) {
        input.stand(
                new Vec3(MASTER.getX() + 0.5, -60, MASTER.getZ() - 6.0),
                new Vec3(MASTER.getX(), -56.5, MASTER.getZ() + 1.0));
        input.world.getConnection().waitForChunksRender();
    }

    /**
     * The positive control of the empty bars, while the second run is at about half: the bar on the
     * machine's face and the panel's bar have a fill, read with the probes of the checks after the
     * fossil is out.
     */
    private static void checkBarsFilled(PlayerInput input, ProcessorScene scene) {
        double face =
                ProcessorScreensClientGameTest.frames(scene)
                        .live((machine, screens) ->
                                screens.fill(ProcessorScreensClientGameTest.PROGRESS));
        require(face > 0, "At half of the run the bar on the machine's face has no fill");
        standAtPanelView(input);
        input.context.waitFor(client -> !PanelProbe.of(client, MASTER).frame.isEmpty(), 40);
        input.context.waitTicks(PANEL_SETTLE_TICKS);
        input.context.runOnClient(client -> {
            PanelProbe panel = PanelProbe.of(client, MASTER);
            require(
                    panel.fillArea() > 0,
                    "At half of the run the panel's bar has no fill: " + panel.lines);
        });
    }

    /** Checks the server, the open screen and the face's meter after the fossil is out. */
    private static void checkCleared(PlayerInput input, ProcessorScene scene) {
        int noInput = 1 << MachineIssue.NO_INPUT.bit();
        input.world
                .getServer()
                .waitFor(
                        server -> {
                            ProcessorBlockEntity machine =
                                    ProcessorScene.machine(server.overworld(), MASTER);
                            return machine.tasks().getFirst().progressTicks() == 0
                                    && !machine.clock(0).running();
                        },
                        40);
        input.world
                .getServer()
                .runOnServer(server -> {
                    ProcessorBlockEntity machine =
                            ProcessorScene.machine(server.overworld(), MASTER);
                    require(
                            (machine.issueMask() & noInput) == 0,
                            "The emptied Processor raises No input: " + machine.issueMask());
                });
        input.context.waitFor(
                client ->
                        client.gui.screen() instanceof ProcessorScreen screen
                                && screen.getMenu().data(MachineMenu.DATA_FIRST_TASK) == 0,
                40);
        input.context.runOnClient(client -> {
            ProcessorScreen screen = (ProcessorScreen) client.gui.screen();
            require(
                    screen.getMenu().getSlot(ProcessorBlockEntity.OUTPUT_SLOT_START).hasItem(),
                    "The first run's tube is not in the output grid");
        });
        double face =
                ProcessorScreensClientGameTest.frames(scene)
                        .live((machine, screens) ->
                                screens.fill(ProcessorScreensClientGameTest.PROGRESS));
        require(face == 0, "The bar on the machine's face shows " + face);
    }

    private static void checkPanel(Minecraft client) {
        PanelProbe panel = PanelProbe.of(client, MASTER);
        String noInput = Component.translatable(MachineIssue.NO_INPUT.translationKey()).getString();
        require(
                panel.hasLine(EXTRACTING_ZERO),
                "The panel reads " + panel.lines + ", not " + EXTRACTING_ZERO);
        require(!panel.lines.contains(noInput), "The panel says " + noInput + ": " + panel.lines);
        require(!panel.frame.isEmpty(), "No status panel frame was drawn");
        require(panel.fillArea() == 0, "The panel's bar fill covers " + panel.fillArea());
    }
}
