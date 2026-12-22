package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.List;
import java.util.Set;
import net.dumbcode.projectnublar.clientgametest.ClientGameTestScreenshots.Part;
import net.dumbcode.projectnublar.clientgametest.ClientGameTestScreenshots.Region;
import net.dumbcode.projectnublar.clientgametest.GeneratorLookClientGameTest.Scene;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.MachineScreenClientGameTest.GuiProbe;
import net.dumbcode.projectnublar.gametest.machine.TestMachine;
import net.dumbcode.projectnublar.gametest.machine.TestMachineMenu;
import net.dumbcode.projectnublar.gametest.machine.client.TestMachineScreen;
import net.dumbcode.projectnublar.gui.widget.TabBarWidget;
import net.dumbcode.projectnublar.network.s2c.MachineTabsPayload.Tab;
import net.dumbcode.projectnublar.power.PowerNetworkManager;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

/**
 * Tab switching between machines on one real power network.
 *
 * <p>{@code f111_p02_first} shows the first tab selected and an empty input slot. {@code
 * f111_p02_second} shows the second tab selected and 32 cobblestone in its input slot. The machines
 * on the disconnected conduit line have no tabs in either picture.
 *
 * <p>Golden templates: each picture compares the machine screen with its tabs, the tab row and the
 * input slot. The world at the sides and the hand are left out.
 */
public final class ConduitTabsClientGameTest implements FabricClientGameTest {
    private static final BlockPos FIRST = Fixture.MASTER;
    private static final BlockPos SECOND = FIRST.east(4);
    private static final BlockPos OTHER = FIRST.south(3);
    private static final BlockPos OTHER_END = OTHER.east(4);
    private static final Region SCREEN = new Region(232, 36, 368, 372);
    private static final List<Part> SCREEN_PARTS =
            List.of(
                    new Part("tabs", new Region(248, 36, 120, 44)),
                    new Part("input", new Region(356, 102, 44, 44)));

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (var world = Fixture.createWorld(context)) {
            Scene scene = new Scene(context, world);
            for (BlockPos pos : List.of(FIRST, SECOND, OTHER, OTHER_END)) {
                scene.machines.assemble(pos);
            }
            scene.line(FIRST.east(), 3);
            scene.line(OTHER.east(), 3);
            requireLinked(scene, FIRST, Set.of(FIRST, SECOND));
            requireLinked(scene, OTHER, Set.of(OTHER, OTHER_END));

            ItemStack secondInput = new ItemStack(Items.COBBLESTONE, 32);
            world.getServer()
                    .runOnServer(server ->
                            Fixture.machine(server.overworld(), SECOND)
                                    .setItem(TestMachine.SLOT_INPUT, secondInput.copy()));
            scene.machines.open(FIRST);
            waitForTabs(scene, FIRST);
            captureSelected(scene, FIRST, 0, ItemStack.EMPTY, "f111_p02_first");

            pointAtTab(scene, 1);
            context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
            context.waitFor(client ->
                    client.gui.screen() instanceof TestMachineScreen screen
                            && screen.getMenu().machine().getBlockPos().equals(SECOND));
            waitForTabs(scene, SECOND);
            world.getServer()
                    .runOnServer(server ->
                            require(
                                    world.getConnection().getServerPlayer().containerMenu
                                                    instanceof TestMachineMenu menu
                                            && menu.machine().getBlockPos().equals(SECOND),
                                    "The click did not open the linked machine on the server"));
            scene.machines.pointAtGui(2, 2);
            captureSelected(scene, SECOND, 1, secondInput, "f111_p02_second");
        }
    }

    static void requireLinked(Scene scene, BlockPos source, Set<BlockPos> expected) {
        scene.world
                .getServer()
                .waitFor(server -> {
                    var level = server.overworld();
                    return Set.copyOf(
                                    PowerNetworkManager.get(level).machinesLinkedTo(level, source))
                            .equals(expected);
                });
    }

    static void waitForTabs(Scene scene, BlockPos selected) {
        scene.context.waitFor(client ->
                client.gui.screen() instanceof TestMachineScreen screen
                        && screen.getMenu().machine().getBlockPos().equals(selected)
                        && !screen.getMenu().tabs().isEmpty());
    }

    static void pointAtTab(Scene scene, int index) {
        var point =
                scene.context.computeOnClient(client -> {
                    var row = MachineTabsClientGameTest.row(Fixture.screen(client));
                    return new TabPoint(tabCenter(row, index), tabY(row));
                });
        scene.machines.pointAtGui(point.x(), point.y());
    }

    static int tabCenter(TabBarWidget row, int index) {
        return row.getX() + TabBarWidget.TAB_SPACING * index + TabBarWidget.TAB_WIDTH / 2;
    }

    /** Keeps the Too far tooltip at its template position with the shorter row rectangle. */
    static int tabY(TabBarWidget row) {
        return row.getBottom() - 2;
    }

    private static void captureSelected(
            Scene scene, BlockPos selected, int index, ItemStack expectedInput, String name) {
        scene.context.waitFor(client ->
                client.gui.screen() instanceof TestMachineScreen screen
                        && ItemStack.matches(
                                screen.getMenu().getSlot(TestMachine.SLOT_INPUT).getItem(),
                                expectedInput));
        scene.context.runOnClient(client -> {
            var screen = Fixture.screen(client);
            var menu = screen.getMenu();
            List<Tab> tabs = menu.tabs();
            require(
                    menu.machine().getBlockPos().equals(selected)
                            && Fixture.machine(client.level, selected).isAssembled()
                            && tabs.stream()
                                    .map(Tab::master)
                                    .toList()
                                    .equals(List.of(FIRST, SECOND))
                            && tabs.stream().allMatch(Tab::inReach),
                    "Unexpected selected machine, reach or tab membership at " + selected);
            var state = GuiProbe.screen(client, screen, 0, 0);
            var active = GuiProbe.blits(client, state, TestMachine.DEFINITION.tabActive());
            var row = MachineTabsClientGameTest.row(screen);
            require(
                    active.size() == 1
                            && active.getFirst().x0()
                                    == row.getX() + index * TabBarWidget.TAB_SPACING,
                    "The active tab did not follow the selected machine at " + selected);
        });
        ClientGameTestScreenshots.captureAndCompare(scene.context, name, SCREEN, SCREEN_PARTS);
    }

    private record TabPoint(int x, int y) {}
}
