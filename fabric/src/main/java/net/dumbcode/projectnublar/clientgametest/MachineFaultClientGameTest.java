package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Panel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.dumbcode.projectnublar.clientgametest.ClientGameTestScreenshots.Region;
import net.dumbcode.projectnublar.client.machine.HoverBoxOverlay;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.MachineScreenClientGameTest.GuiProbe;
import net.dumbcode.projectnublar.gametest.machine.TestMachine;
import net.dumbcode.projectnublar.gametest.machine.TestMachineBlockEntity;
import net.dumbcode.projectnublar.gametest.machine.client.TestMachineScreen;
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.machine.MachineMenu;
import net.dumbcode.projectnublar.machine.rule.MachineIssue;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * P4. Power loss and restart of a running machine.
 * <p>
 * {@code f110_p04_loss_05}: the initial large smoke puff lingering just above the top cube.
 * {@code f110_p04_loss_25}: the same machine, with smoke from the later puffs.
 * {@code f110_p04_restart}: the resumed machine with one new puff. The status panel and hover
 * box show the running machine with the power warning cleared. The fixture uses the same iron
 * texture in the fault and running states.
 * <p>{@code f14b_p01_test_machine}: the open Test Machine during a power fault, with the
 * machine frame and inventory visible and nothing to the right of the frame.
 *
 * <p>F1.4c P10 (Task 13), in a second world: a survival player loads a powered Fossil Processor
 * through its screen with the mouse. The code reads the floating panel's lines as the renderer
 * submits them, from six blocks in front of the machine:
 *
 * <ul>
 *   <li>A filter, a test tube and water, no fossil: the panel has no issue line, and the server's
 *       issue mask is 0. In each case the panel's issue lines and the server's mask stay as they
 *       are for 20 ticks. {@code f14c_p10_processor_idle}: the panel above the idle Processor with
 *       no red issue line.
 *   <li>The filter taken out again: the panel says "No filter" and not "No input".
 *       {@code f14c_p10_processor_no_filter}: the panel with the red line "No filter".
 *   <li>The filter back, a fossil in and the test tube taken out: the panel says "No input".
 *       {@code f14c_p10_processor_no_tube}: the panel with the red line "No input".
 * </ul>
 */
public final class MachineFaultClientGameTest implements FabricClientGameTest {
    private static final int RESTART_TIMEOUT_TICKS = 10;
    private static final int PROCESSOR_EMPTY_HOTBAR = 8;
    private static final double PANEL_DISTANCE = 6.0;
    private static final int ISSUE_TICKS = 60;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = Fixture.createWorld(context)) {
            Fixture fixture = new Fixture(context, world);
            fixture.assemble();
            fixture.change(machine -> {
                machine.setItem(TestMachine.SLOT_INPUT, new ItemStack(Items.COBBLESTONE));
                machine.getEnergyStorage().setEnergy(TestMachine.ENERGY_CAPACITY_FE);
            });
            context.waitFor(client ->
                    client.level.getBlockEntity(Fixture.MASTER)
                                    instanceof TestMachineBlockEntity machine
                            && machine.isActive());
            fixture.change(machine -> {
                require(machine.puffs() == 0, "A working machine had already sent fault smoke");
                machine.getEnergyStorage().setEnergy(0);
            });
            world.getServer().waitFor(server ->
                    server.overworld().getBlockEntity(Fixture.MASTER)
                                    instanceof TestMachineBlockEntity machine
                            && machine.isDark());
            long lostAt = world.getServer().computeOnServer(server ->
                    server.overworld().getGameTime());
            waitForFaultAge(fixture, lostAt, 5);
            checkLoss(fixture, 1, "f110_p04_loss_05");
            waitForFaultAge(fixture, lostAt, 25);
            checkLoss(fixture, 3, "f110_p04_loss_25");
            waitForFaultAge(fixture, lostAt, MachineBlockEntity.ACTIVE_LOOK_TICKS + 10);
            context.runOnClient(client -> {
                var machine = Fixture.machine(client.level, Fixture.MASTER);
                require(machine.isDark() && machine.getBlockState().getValue(MachineBlock.ANIMATED),
                        "The unpowered machine lost its dark animated appearance");
            });
            fixture.change(machine -> require(machine.puffs() == 3,
                    "The prolonged power fault should still have exactly three puffs"));
            restart(fixture);
            checkScreenBounds(fixture);
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            checkProcessorInputRule(context, world);
        }
    }

    /** The Processor's "No input" rule, seen on its floating panel (F1.4c P10). */
    private static void checkProcessorInputRule(ClientGameTestContext context,
            TestSingleplayerContext world) {
        ProcessorScene scene = new ProcessorScene(context, world);
        PlayerInput input = new PlayerInput(context, world);
        ProcessorPlayer player = new ProcessorPlayer(input, scene);
        BlockPos master = ProcessorScene.MASTER;
        scene.command("time set noon");
        scene.place(master);
        scene.power(master);
        input.gameMode(GameType.SURVIVAL);
        player.load(master, PROCESSOR_EMPTY_HOTBAR, ItemStack.EMPTY, true);
        requireIssues(scene, input, List.of(), "f14c_p10_processor_idle");

        player.open(master, PROCESSOR_EMPTY_HOTBAR);
        scene.clickSlot(Panel.PROCESSOR, ProcessorBlockEntity.SLOT_FILTER);
        scene.clickSlot(Panel.PROCESSOR, scene.inventorySlot(ProcessorPlayer.FILTER_INDEX));
        input.closeScreen();
        requireIssues(scene, input, List.of(text(MachineIssue.NO_FILTER)),
                "f14c_p10_processor_no_filter");

        input.put(Map.of(ProcessorPlayer.FOSSIL_INDEX, ProcessorPlayer.fossil()));
        player.open(master, PROCESSOR_EMPTY_HOTBAR);
        scene.moveToMachine(ProcessorPlayer.FILTER_INDEX, ProcessorBlockEntity.SLOT_FILTER);
        scene.clickSlot(Panel.PROCESSOR, ProcessorBlockEntity.SLOT_TEST_TUBE);
        scene.clickSlot(Panel.PROCESSOR, scene.inventorySlot(ProcessorPlayer.TUBE_INDEX));
        scene.moveToMachine(ProcessorPlayer.FOSSIL_INDEX, ProcessorBlockEntity.SLOT_INPUT);
        input.closeScreen();
        requireIssues(scene, input, List.of(text(MachineIssue.NO_INPUT)),
                "f14c_p10_processor_no_tube");
    }

    /**
     * Stands six blocks in front of the Processor, waits until its panel shows exactly these
     * issue lines, requires that they and the server's issue mask (the bits of these issues and no
     * other) stay so for about a second, and saves the picture.
     */
    private static void requireIssues(ProcessorScene scene, PlayerInput input,
            List<String> issues, String picture) {
        BlockPos master = ProcessorScene.MASTER;
        input.stand(new Vec3(master.getX() + 0.5, -60, master.getZ() - PANEL_DISTANCE),
                new Vec3(master.getX(), -56.5, master.getZ() + 1.0));
        input.world.getConnection().waitForChunksRender();
        try {
            input.context.waitFor(client ->
                    PanelProbe.of(client, master).issueLines().equals(issues), ISSUE_TICKS);
        } catch (AssertionError timeout) {
            List<String> lines = input.context.computeOnClient(client ->
                    PanelProbe.of(client, master).lines);
            throw new IllegalStateException(picture + ": the panel reads " + lines
                    + ", not the issues " + issues, timeout);
        }
        input.context.runOnClient(client -> require(!PanelProbe.of(client, master).frame
                .isEmpty(), picture + ": no status panel was drawn"));
        int mask = 0;
        for (MachineIssue issue : MachineIssue.values()) {
            if (issues.contains(text(issue))) {
                mask |= 1 << issue.bit();
            }
        }
        PanelProbe.requireIssuesHold(input, master, issues, mask, picture);
        scene.capture(picture);
    }

    private static String text(MachineIssue issue) {
        return Component.translatable(issue.translationKey()).getString();
    }

    private static void checkScreenBounds(Fixture fixture) {
        fixture.change(machine -> machine.getEnergyStorage().setEnergy(0));
        fixture.open(Fixture.MASTER);
        fixture.context.waitFor(client -> client.gui.screen() instanceof TestMachineScreen screen
                && screen.getMenu().data(MachineMenu.DATA_ISSUES) == 1 << MachineIssue.NO_POWER.bit(),
                80);
        fixture.pointAtGui(2, 2);
        fixture.context.runOnClient(client -> {
            var screen = Fixture.screen(client);
            var menu = screen.getMenu();
            int actual = menu.data(MachineMenu.DATA_ISSUES);
            int width = TestMachine.LAYOUT.width();
            int right = (screen.width - width) / 2 + width;
            require(GuiProbe.hasSprite(client, GuiProbe.screen(client, screen, 2, 2),
                            Identifier.withDefaultNamespace("container/slot")),
                    "The Test Machine must draw its slot frames");
            try {
                for (int mask = 0; mask < (1 << MachineIssue.values().length); mask++) {
                    menu.setData(MachineMenu.DATA_ISSUES, mask);
                    GuiProbe.requireNothingRightOf(screen, GuiProbe.screen(client, screen, 2, 2),
                            right);
                }
            } finally {
                menu.setData(MachineMenu.DATA_ISSUES, actual);
            }
        });
        ClientGameTestScreenshots.captureAndCompare(
                fixture.context, "f14b_p01_test_machine", new Region(468, 78, 154, 132),
                List.of());
    }

    private static void waitForFaultAge(Fixture fixture, long lostAt, int age) {
        fixture.world.getServer().waitFor(server ->
                server.overworld().getGameTime() >= lostAt + age);
    }

    private static void checkLoss(Fixture fixture, int expectedPuffs, String screenshot) {
        fixture.change(machine -> require(machine.puffs() == expectedPuffs,
                "Expected " + expectedPuffs + " fault puffs, found " + machine.puffs()));
        fixture.context.runOnClient(client -> {
            var machine = Fixture.machine(client.level, Fixture.MASTER);
            require(machine.isDark() && !machine.isActive() && !machine.isPowered()
                            && machine.getBlockState().getValue(MachineBlock.ANIMATED),
                    "The power fault did not reach the client renderer");
        });
        fixture.capture(screenshot);
    }

    private static void restart(Fixture fixture) {
        fixture.change(machine ->
                machine.getEnergyStorage().setEnergy(TestMachine.ENERGY_CAPACITY_FE));
        var problems = fixture.context.computeOnClient(MachineFaultClientGameTest::restartProblems);
        for (int tick = 0; !problems.isEmpty() && tick < RESTART_TIMEOUT_TICKS; tick++) {
            fixture.context.waitTick();
            problems = fixture.context.computeOnClient(MachineFaultClientGameTest::restartProblems);
        }
        require(problems.isEmpty(), "Restart after " + RESTART_TIMEOUT_TICKS + " client ticks: "
                + String.join(", ", problems));
        fixture.change(machine -> require(machine.puffs() == 4,
                "Restart must send exactly one additional puff"));
        fixture.capture("f110_p04_restart");
        fixture.context.waitTicks(12);
        fixture.change(machine -> require(machine.puffs() == 4,
                "Restart smoke repeated while the machine was powered"));
    }

    private static List<String> restartProblems(Minecraft client) {
        var machine = Fixture.machine(client.level, Fixture.MASTER);
        List<String> problems = new ArrayList<>();
        if (!machine.isActive() || !machine.isPowered() || machine.isDark()) {
            problems.add("client machine has not resumed");
        }
        String noPower = Component.translatable(MachineIssue.NO_POWER.translationKey()).getString();
        var dispatcher = client.getBlockEntityRenderDispatcher();
        // MachineRenderer is registered for the off-screen block entity pass.
        var state = dispatcher.tryExtractRenderState(machine, 0F, null, true);
        PanelText panel = new PanelText();
        if (state != null) {
            var camera = client.gameRenderer.gameRenderState().levelRenderState.cameraRenderState;
            dispatcher.submit(state, new PoseStack(), panel, camera);
        }
        checkReadout(problems, "status panel", panel.lines, noPower);

        GuiRenderState hud = new GuiRenderState();
        HoverBoxOverlay.extract(new GuiGraphicsExtractor(client, hud, 0, 0),
                client.getDeltaTracker());
        var hoverLines = GuiProbe.text(hud).stream().map(GuiProbe.DrawnText::value).toList();
        checkReadout(problems, "hover box", hoverLines, noPower);
        return problems;
    }

    private static void checkReadout(List<String> problems, String name, List<String> lines,
            String noPower) {
        if (lines.isEmpty()) {
            problems.add(name + " drew no text");
        } else if (lines.stream().anyMatch(line -> line.contains(noPower))) {
            problems.add(name + " still shows " + noPower);
        }
    }

    private static final class PanelText extends SubmitNodeStorage {
        private final List<String> lines = new ArrayList<>();

        @Override
        public void submitText(PoseStack pose, float x, float y, FormattedCharSequence text,
                boolean shadow, Font.DisplayMode mode, int light, int color, int background,
                int outlineColor) {
            this.lines.add(GuiProbe.string(text));
        }
    }
}
