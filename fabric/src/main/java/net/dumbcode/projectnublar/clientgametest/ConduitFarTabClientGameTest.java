package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.List;
import java.util.Set;
import net.dumbcode.projectnublar.clientgametest.ClientGameTestScreenshots.Part;
import net.dumbcode.projectnublar.clientgametest.ClientGameTestScreenshots.Region;
import net.dumbcode.projectnublar.clientgametest.GeneratorLookClientGameTest.Scene;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.MachineScreenClientGameTest.GuiProbe;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.gametest.machine.TestMachine;
import net.dumbcode.projectnublar.gui.widget.TabBarWidget;
import net.dumbcode.projectnublar.network.s2c.MachineTabsPayload.Tab;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/**
 * Real conduit tabs outside opening range.
 *
 * <p>{@code f111_p01_status_range}: both Test Machines and their status panels are visible,
 * including the far machine inside the 12-block status-panel range. {@code f111_p01_too_far}: two
 * tabs above the near machine's screen. The far tab sits lower, is grey and shows "Too far" under
 * the cursor.
 *
 * <p>Golden templates: the status picture compares the two machines, their status panels and the
 * line between them, and the far panel alone. The too-far picture compares the machine screen with
 * its tabs and tooltip, the tab row and the tooltip. Both leave out the hand; the status picture
 * keeps the sky between the two panels, which does not change from run to run.
 */
public final class ConduitFarTabClientGameTest implements FabricClientGameTest {
    private static final BlockPos NEAR = Fixture.MASTER;
    private static final int SEPARATION_BLOCKS = 12;
    private static final BlockPos FAR = NEAR.east(SEPARATION_BLOCKS);
    // The flight that Scene.view turns on widens the field of view by half the remaining step
    // each tick. Every compared frame comes some ticks after the capture, so the view must settle.
    private static final int FOV_SETTLE_TICKS = 10;
    private static final Region STATUS_SCENE = new Region(130, 140, 600, 150);
    private static final List<Part> STATUS_PARTS =
            List.of(new Part("far_panel", new Region(609, 150, 94, 34)));
    private static final Region SCREEN = new Region(232, 36, 368, 372);
    private static final List<Part> TOO_FAR_PARTS =
            List.of(
                    new Part("tabs", new Region(248, 36, 120, 44)),
                    new Part("tooltip", new Region(350, 78, 98, 34)));

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (var world = Fixture.createWorld(context)) {
            Scene scene = new Scene(context, world);
            scene.machines.assemble(NEAR);
            scene.machines.assemble(FAR);
            scene.line(NEAR.east(), SEPARATION_BLOCKS - 1);
            ConduitTabsClientGameTest.requireLinked(scene, NEAR, Set.of(NEAR, FAR));

            scene.view(10.5, -60, -7.5, 10.5, -59, 0.5);
            context.waitTicks(FOV_SETTLE_TICKS);
            context.runOnClient(ConduitFarTabClientGameTest::requireStatusScene);
            ClientGameTestScreenshots.captureAndCompare(
                    context, "f111_p01_status_range", STATUS_SCENE, STATUS_PARTS);
            scene.view(8.5, -60, -4.5, 4.5, -59.5, 0.5);
            scene.machines.open(NEAR);
            ConduitTabsClientGameTest.waitForTabs(scene, NEAR);
            ConduitTabsClientGameTest.pointAtTab(scene, 1);
            context.waitTicks(3);
            context.runOnClient(ConduitFarTabClientGameTest::checkFarTab);
            ClientGameTestScreenshots.captureAndCompare(
                    context, "f111_p01_too_far", SCREEN, TOO_FAR_PARTS);

            context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
            scene.machines.sync();
            context.runOnClient(client ->
                    require(
                            Fixture.screen(client).getMenu().machine().getBlockPos().equals(NEAR),
                            "An out-of-reach tab switched the open menu"));
        }
    }

    private static void requireStatusScene(Minecraft client) {
        require(
                Fixture.machine(client.level, NEAR).isAssembled()
                        && Fixture.machine(client.level, FAR).isAssembled(),
                "Both machines must have a master and top for the status view");
        GeneratorLookClientGameTest.requireInView(client, NEAR);
        GeneratorLookClientGameTest.requireInView(client, FAR);
        require(
                NublarConfig.statusDisplayEnabled()
                        && NublarConfig.statusDisplayRange() == SEPARATION_BLOCKS
                        && FAR.distToCenterSqr(client.player.getEyePosition())
                                <= SEPARATION_BLOCKS * SEPARATION_BLOCKS,
                "The far machine must be within the enabled 12-block status range");
    }

    private static void checkFarTab(Minecraft client) {
        var screen = Fixture.screen(client);
        List<Tab> tabs = screen.getMenu().tabs();
        require(
                tabs.stream().map(Tab::master).toList().equals(List.of(NEAR, FAR))
                        && tabs.get(0).inReach()
                        && !tabs.get(1).inReach(),
                "Expected a reachable near tab and an out-of-reach far tab");
        TabBarWidget row = MachineTabsClientGameTest.row(screen);
        var state =
                GuiProbe.screen(
                        client,
                        screen,
                        ConduitTabsClientGameTest.tabCenter(row, 1),
                        ConduitTabsClientGameTest.tabY(row));
        var active = GuiProbe.blits(client, state, TestMachine.DEFINITION.tabActive());
        var inactive = GuiProbe.blits(client, state, TestMachine.DEFINITION.tabInactive());
        require(
                active.size() == 1
                        && inactive.size() == 1
                        && inactive.getFirst().y0() > active.getFirst().y0()
                        && inactive.getFirst().color() == 0xFF8C8C8C,
                "The far tab must draw lower and grey");
        String tooltip = Component.translatable(TabBarWidget.TOO_FAR_KEY).getString();
        require(
                GuiProbe.text(state).stream().anyMatch(text -> text.value().equals(tooltip)),
                "The far tab lacks its Too far tooltip");
        MachineScreenClientGameTest.requireHoverFrame(client, state, "The Too far tooltip");
    }
}
