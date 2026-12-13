package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.MachineScreenClientGameTest.GuiProbe;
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
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

/**
 * P5 and the linked-tab art view for P10.
 * <p>
 * {@code f110_p05_first}: the three linked tabs start at the top-left edge. The first tab
 * sits two pixels lower and overlaps the screen. The third tab is grey.
 * {@code f110_p05_second}: the screen stays open with the second tab now overlapping its edge.
 * {@code f110_p05_too_far}: the grey third tab shows “Too far” in the Nublar hover frame and the
 * second stays selected.
 * Only the Processor active and inactive sprite pair is shown. The unrelated fourth machine
 * has no tab in any view.
 */
public final class MachineTabsClientGameTest implements FabricClientGameTest {
    private static final BlockPos NEAR = Fixture.MASTER.east(3);
    private static final BlockPos FAR = Fixture.MASTER.east(12);
    private static final BlockPos OTHER_NETWORK = Fixture.MASTER.west(3);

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
            int left = (screen.width - TestMachine.LAYOUT.width()) / 2;
            int top = (screen.height - TestMachine.LAYOUT.height()) / 2;
            require(row.getX() == left && row.getY() == top - 20 && row.getWidth() == 86,
                    "The tab row is not aligned to the machine panel");
            var open = GuiProbe.blits(client, state, TestMachine.DEFINITION.tabActive());
            require(open.size() == 1 && open.getFirst().x0() == left + active * 29
                            && open.getFirst().y0() == top - 18 && open.getFirst().y1() == top + 5,
                    "The active tab did not overlap the panel by five pixels");
            var closed = GuiProbe.blits(client, state, TestMachine.DEFINITION.tabInactive());
            require(closed.size() == 2 && closed.stream().anyMatch(tab -> tab.x0() == left + 58
                            && tab.y0() == top - 17 && tab.color() == 0xFF8C8C8C),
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
