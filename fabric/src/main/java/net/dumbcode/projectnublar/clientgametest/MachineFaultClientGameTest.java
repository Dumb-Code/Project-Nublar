package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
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
 */
public final class MachineFaultClientGameTest implements FabricClientGameTest {
    private static final int RESTART_TIMEOUT_TICKS = 10;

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
