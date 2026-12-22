package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.client.machine.MachineScreen;
import net.dumbcode.projectnublar.client.printer.EggPrinterScreen;
import net.dumbcode.projectnublar.client.processor.ProcessorScreen;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.MachineScreenClientGameTest.GuiProbe;
import net.dumbcode.projectnublar.gametest.machine.EggPrinterFixtures;
import net.dumbcode.projectnublar.gametest.machine.TestMachine;
import net.dumbcode.projectnublar.gametest.machine.TestMachineBlockEntity;
import net.dumbcode.projectnublar.gametest.machine.client.TestMachineScreen;
import net.dumbcode.projectnublar.gui.widget.TabBarWidget;
import net.dumbcode.projectnublar.machine.MachineNetworkLookup;
import net.dumbcode.projectnublar.machine.MachineNetworks;
import net.dumbcode.projectnublar.network.s2c.MachineTabsPayload.Tab;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;

/**
 * P5 and the linked-tab art view for P10.
 * <p>
 * {@code f110_p05_first}: the three linked tabs start at the top-left edge. The first tab
 * sits two pixels lower behind the screen. The third tab is grey.
 * {@code f110_p05_second}: the screen stays open with the second tab now selected.
 * {@code f110_p05_too_far}: the grey third tab shows “Too far” in the Nublar hover frame and the
 * second stays selected.
 * The unrelated fourth machine has no tab in any view.
 * <p>
 * The small-window pictures pair each real machine with its approved view. The Processor
 * leaves 18 pixels for the row and the Egg Printer leaves 10. Both switch on the last pixel.
 */
public final class MachineTabsClientGameTest implements FabricClientGameTest {
    private static final BlockPos NEAR = Fixture.MASTER.east(3);
    private static final BlockPos FAR = Fixture.MASTER.east(12);
    private static final BlockPos OTHER_NETWORK = Fixture.MASTER.west(3);
    private static final String APPROVED = "2026-12-21-machine-tabs-behind-the-screen.png";
    private static final ProcessorScene.WindowSize SMALL =
            new ProcessorScene.WindowSize(854, 480, 2);

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = Fixture.createWorld(context)) {
            Fixture fixture = new Fixture(context, world);
            fixture.assemble();
            fixture.assemble(NEAR);
            fixture.assemble(FAR);
            fixture.assemble(OTHER_NETWORK);
            MachineNetworkLookup previous = link(fixture,
                    List.of(Fixture.MASTER, NEAR, FAR, OTHER_NETWORK));
            try {
                exerciseTabs(fixture);
            } finally {
                world.getServer().runOnServer(server -> MachineNetworks.setLookup(previous));
            }
        }
        smallWindow(context);
    }

    private static void smallWindow(ClientGameTestContext context) {
        try (var world = ProcessorScene.createWorld(context)) {
            ProcessorScene scene = new ProcessorScene(context, world);
            BlockPos processor = ProcessorScene.MASTER;
            BlockPos printer = processor.east(3);
            scene.place(processor);
            world.getServer().runOnServer(server ->
                    EggPrinterFixtures.place(server.overworld(), printer));
            Fixture.waitForMachine(context, printer, EggPrinterFixtures.block());
            try (var _ = scene.window(SMALL)) {
                scene.open(processor, Direction.NORTH);
                context.runOnClient(client -> {
                    var screen = ProcessorFrame.screen(client);
                    require(screen.getMenu().tabs().size() < 2
                                    && PlayerInput.corner(screen).y() == 18,
                            "The unlinked Processor did not reserve the tab space");
                });
                // Link the open Processor to the printer's west cell without reopening its menu.
                scene.power(processor);
                captureAndSwitch(scene, "f110_p05_processor", 902, 18, printer);
                context.waitForScreen(EggPrinterScreen.class);
                captureAndSwitch(scene, "f110_p05_egg_printer", 24, 10, processor);
                context.waitForScreen(ProcessorScreen.class);
                scene.close();
            }
        }
    }

    /** The two approved 854 x 480 views start at y = 130 in the top row of the sheet. */
    private static void captureAndSwitch(ProcessorScene scene, String name, int approvedLeft,
            int expectedTop, BlockPos target) {
        scene.parkMouse();
        scene.context.waitFor(client -> client.gui.screen() instanceof MachineScreen<?> screen
                && screen.getMenu().tabs().size() == 2);
        var point = scene.context.computeOnClient(client -> {
            var screen = (MachineScreen<?>) client.gui.screen();
            var corner = PlayerInput.corner(screen);
            require(screen.width == 427 && screen.height == 240 && corner.y() == expectedTop,
                    "Unexpected window or panel corner for " + name);
            int firstX = corner.x() + TabBarWidget.TAB_WIDTH / 2;
            GuiProbe.screen(client, screen, firstX, expectedTop - 1);
            TabBarWidget row = row(screen);
            require(row.hoveredTooltip() != null, "Missing tab tooltip above " + name);
            GuiProbe.screen(client, screen, firstX, expectedTop);
            require(row.hoveredTooltip() == null, "Tab still hovered inside " + name);
            var tabs = screen.getMenu().tabs();
            int index = tabs.getFirst().master().equals(target) ? 0 : 1;
            require(tabs.get(index).master().equals(target) && tabs.get(index).inReach(),
                    "Missing reachable tab for " + target);
            int x = tabX(row, index);
            require(row.getX() == corner.x() && row.getY() == 0 && row.getBottom() == expectedTop
                            && row.isMouseOver(x, 0) && row.isMouseOver(x, expectedTop - 1)
                            && !row.isMouseOver(x, expectedTop),
                    "The tab does not stop at the frame of " + name);
            return new GuiPoint(x, expectedTop - 1);
        });
        var picture = scene.capture(name);
        var approved = PictureSheet.mockUp(picture, APPROVED);
        PictureSheet.beside(picture, name + "_beside",
                approved.getSubimage(approvedLeft, 130, SMALL.width(), SMALL.height()),
                Pictures.read(picture));
        scene.scene.machines.pointAtGui(point.x(), point.y());
        scene.context.getInput().pressMouse(0);
        scene.scene.machines.sync();
    }

    private static void exerciseTabs(Fixture fixture) {
        ClientGameTestContext context = fixture.context;
        fixture.open(Fixture.MASTER);
        context.waitFor(client -> client.gui.screen() instanceof TestMachineScreen screen
                && screen.getMenu().tabs().size() == 3);
        checkRow(fixture, 0);
        fixture.capture("f110_p05_first");
        pointAtTab(fixture, 1);
        context.getInput().pressMouse(0);
        fixture.sync();
        context.waitFor(client -> client.gui.screen() instanceof TestMachineScreen screen
                && screen.getMenu().machine().getBlockPos().equals(NEAR));
        context.waitFor(client -> client.gui.screen() instanceof TestMachineScreen screen
                && screen.getMenu().tabs().size() == 3);
        checkRow(fixture, 1);
        fixture.pointAtGui(2, 2);
        fixture.capture("f110_p05_second");

        pointAtTab(fixture, 2);
        context.waitTicks(3);
        context.runOnClient(client -> {
            var screen = Fixture.screen(client);
            TabBarWidget row = row(screen);
            var state = GuiProbe.screen(client, screen, tabX(row, 2), row.getY() + 10);
            String expected = Component.translatable(TabBarWidget.TOO_FAR_KEY).getString();
            require(GuiProbe.text(state).stream().anyMatch(text -> text.value().equals(expected)),
                    "The out-of-reach machine does not show the Too far tooltip");
            MachineScreenClientGameTest.requireHoverFrame(client, state, "The Too far tooltip");
        });
        fixture.capture("f110_p05_too_far");
        var selected = context.computeOnClient(Fixture::screen);
        context.getInput().pressMouse(0);
        fixture.sync();
        context.runOnClient(client -> require(Fixture.screen(client) == selected,
                "Clicking the far tab replaced or closed the selected screen"));
    }

    static MachineNetworkLookup link(Fixture fixture, List<BlockPos> positions) {
        return fixture.world.getServer().computeOnServer(server -> {
            var level = server.overworld();
            List<TestMachineBlockEntity> chain = positions.stream()
                    .map(pos -> Fixture.machine(level, pos)).toList();
            for (TestMachineBlockEntity machine : chain) {
                machine.setNetworkId(machine.getBlockPos().equals(OTHER_NETWORK) ? 2 : 1);
            }
            MachineNetworkLookup previous = MachineNetworks.lookup();
            MachineNetworks.setLookup((lookupLevel, master) -> lookupLevel == level
                    ? connected(chain, master) : List.of());
            return previous;
        });
    }

    private static List<BlockPos> connected(List<TestMachineBlockEntity> chain, BlockPos master) {
        for (TestMachineBlockEntity source : chain) {
            if (!source.isRemoved() && source.getBlockPos().equals(master)) {
                List<BlockPos> found = new ArrayList<>();
                for (TestMachineBlockEntity machine : chain) {
                    if (!machine.isRemoved() && machine.networkId() == source.networkId()) {
                        found.add(machine.getBlockPos());
                    }
                }
                return found;
            }
        }
        return List.of();
    }

    private static void checkRow(Fixture fixture, int active) {
        fixture.context.runOnClient(client -> {
            var screen = Fixture.screen(client);
            List<Tab> tabs = screen.getMenu().tabs();
            require(tabs.stream().map(Tab::master).toList()
                            .equals(List.of(Fixture.MASTER, NEAR, FAR))
                            && tabs.get(0).inReach() && tabs.get(1).inReach()
                            && !tabs.get(2).inReach(),
                    "Expected two enabled tabs and one far tab in chain order");
            var state = GuiProbe.screen(client, screen, 0, 0);
            TabBarWidget row = row(screen);
            var corner = PlayerInput.corner(screen);
            int left = corner.x();
            int top = corner.y();
            require(row.getX() == left && row.getY() == Math.max(0, top - 20)
                            && row.getBottom() == top && row.getWidth() == 86,
                    "The tab row is not aligned to the machine panel");
            var open = GuiProbe.blits(client, state, TestMachine.DEFINITION.tabActive());
            require(open.size() == 1 && open.getFirst().x0() == left + active * 29
                            && open.getFirst().y0() == row.getY() + 2,
                    "The active tab did not sit two pixels lower");
            List<GuiElementRenderState> layers = new ArrayList<>();
            state.forEachElement(layers::add, GuiRenderState.TraverseRange.ALL);
            require(layers.stream().skip(layers.indexOf(open.getFirst()) + 1L)
                            .anyMatch(element -> element instanceof BlitRenderState panel
                                    && panel.x0() == left && panel.y0() == top
                                    && panel.x1() == left + TestMachine.LAYOUT.width()),
                    "The panel header did not draw over the active tab");
            var closed = GuiProbe.blits(client, state, TestMachine.DEFINITION.tabInactive());
            require(closed.size() == 2 && closed.stream().anyMatch(tab -> tab.x0() == left + 58
                            && tab.y0() == row.getY() + 3 && tab.color() == 0xFF8C8C8C),
                    "The far tab did not draw lower and grey");
        });
    }

    static TabBarWidget row(net.minecraft.client.gui.screens.Screen screen) {
        return screen.children().stream().filter(TabBarWidget.class::isInstance)
                .map(TabBarWidget.class::cast).findFirst()
                .orElseThrow(() -> new IllegalStateException("The machine tab row is missing"));
    }

    private static void pointAtTab(Fixture fixture, int index) {
        var point = fixture.context.computeOnClient(client -> {
            TabBarWidget row = row(Fixture.screen(client));
            return new GuiPoint(tabX(row, index), row.getY() + 10);
        });
        fixture.pointAtGui(point.x(), point.y());
    }

    private static int tabX(TabBarWidget row, int index) {
        return row.getX() + TabBarWidget.TAB_SPACING * index + TabBarWidget.TAB_WIDTH / 2;
    }

    private record GuiPoint(int x, int y) {
    }
}
