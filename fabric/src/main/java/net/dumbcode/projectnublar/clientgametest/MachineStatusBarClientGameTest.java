package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import net.dumbcode.projectnublar.client.machine.MachineSprites;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.MachineScreenClientGameTest.GuiProbe;
import net.dumbcode.projectnublar.gametest.machine.TestMachine;
import net.dumbcode.projectnublar.gametest.machine.client.TestMachineScreen;
import net.dumbcode.projectnublar.gui.widget.StatusBarWidget;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.machine.MachineMenu;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.client.renderer.state.gui.TiledBlitRenderState;
import net.minecraft.data.AtlasIds;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * P12. The energy and running indications on the machine screen.
 * <p>
 * {@code f110_p12_empty}: an empty track with no red tick.
 * {@code f110_p12_running}: a roughly three-quarters green track, with a red tick at the top.
 * {@code f110_p12_full}: a full green track with no red tick. In all three pictures the frame
 * touches the machine screen's left edge and matches its full height.
 */
public final class MachineStatusBarClientGameTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = Fixture.createWorld(context)) {
            Fixture fixture = new Fixture(context, world);
            fixture.assemble();
            fixture.open(Fixture.MASTER);
            checkBar(fixture, Readout.EMPTY);

            fixture.change(machine -> {
                machine.setItem(TestMachine.SLOT_INPUT, new ItemStack(Items.COBBLESTONE));
                machine.getEnergyStorage().setEnergy(3 * TestMachine.ENERGY_CAPACITY_FE / 4);
            });
            checkBar(fixture, Readout.RUNNING);

            fixture.change(machine -> {
                machine.setItem(TestMachine.SLOT_INPUT, ItemStack.EMPTY);
                machine.getEnergyStorage().setEnergy(TestMachine.ENERGY_CAPACITY_FE);
            });
            checkBar(fixture, Readout.FULL);
        }
    }

    private static void checkBar(Fixture fixture, Readout expected) {
        fixture.context.waitFor(client -> client.gui.screen() instanceof TestMachineScreen screen
                && expected.matches(screen.getMenu()), 30);
        fixture.context.runOnClient(client -> {
            var screen = Fixture.screen(client);
            var menu = screen.getMenu();
            require(expected.matches(menu), "Unexpected energy or active flag for " + expected);
            var state = GuiProbe.screen(client, screen, 0, 0);
            var bar = screen.children().stream().filter(StatusBarWidget.class::isInstance)
                    .map(StatusBarWidget.class::cast).findFirst().orElseThrow();
            int top = (screen.height - TestMachine.LAYOUT.height()) / 2;
            int left = (screen.width - TestMachine.LAYOUT.width()) / 2;
            require(bar.visible && bar.getY() == top && bar.getX() + bar.getWidth() == left
                            && bar.getHeight() == TestMachine.LAYOUT.height(),
                    "The status bar does not touch the full left edge of the panel");
            require(GuiProbe.hasSprite(client, state, MachineSprites.STATUS_BAR),
                    "The status bar frame was not drawn");
            List<int[]> fill = fillSpans(client, state);
            int track = bar.getHeight() - 6;
            int fillHeight = fill.stream().mapToInt(span -> span[1] - span[0]).sum();
            int fillBottom = fill.stream().mapToInt(span -> span[1]).max().orElse(0);
            require(fillHeight == menu.data(MachineMenu.DATA_ENERGY_PER_MILLE) * track / 1000
                            && (fill.isEmpty() || fillBottom == top + track + 3),
                    "The green fill does not rise from the bottom to the synced energy level: fill "
                            + fillHeight + " px, bottom " + fillBottom + ", per-mille "
                            + menu.data(MachineMenu.DATA_ENERGY_PER_MILLE) + ", track " + track
                            + ", top " + top + ", blits " + fill.size());
            var tick = GuiProbe.blits(client, state, MachineSprites.STATUS_BAR_TICK);
            require(expected.running
                            ? tick.size() == 1 && tick.getFirst().y0() == top + 3
                            : tick.isEmpty(),
                    "The red tick did not match the running state");
        });
        fixture.capture(expected.screenshot);
    }

    /**
     * Returns the vertical spans {y0, y1} of the green fill. The fill sprite tiles, so it is
     * drawn as a {@link TiledBlitRenderState}, not a plain blit; both kinds count.
     */
    static List<int[]> fillSpans(Minecraft client, GuiRenderState state) {
        var atlas = client.getAtlasManager().getAtlasOrThrow(AtlasIds.GUI);
        var sprite = atlas.getSprite(MachineSprites.STATUS_BAR_FILL);
        List<int[]> spans = new ArrayList<>();
        for (var blit : GuiProbe.blits(client, state, MachineSprites.STATUS_BAR_FILL)) {
            spans.add(new int[] {blit.y0(), blit.y1()});
        }
        state.forEachElement(element -> {
            if (element instanceof TiledBlitRenderState tile
                    && tile.textureSetup().texure0() == atlas.getTextureView()
                    && tile.u0() >= sprite.getU0() && tile.u1() <= sprite.getU1()
                    && tile.v0() >= sprite.getV0() && tile.v1() <= sprite.getV1()) {
                spans.add(new int[] {tile.y0(), tile.y1()});
            }
        }, GuiRenderState.TraverseRange.ALL);
        return spans;
    }

    private enum Readout {
        EMPTY(0, 0, false, "f110_p12_empty"),
        RUNNING(600, 750, true, "f110_p12_running"),
        FULL(1000, 1000, false, "f110_p12_full");

        private final int minimum;
        private final int maximum;
        private final boolean running;
        private final String screenshot;

        Readout(int minimum, int maximum, boolean running, String screenshot) {
            this.minimum = minimum;
            this.maximum = maximum;
            this.running = running;
            this.screenshot = screenshot;
        }

        boolean matches(MachineMenu menu) {
            int energy = menu.data(MachineMenu.DATA_ENERGY_PER_MILLE);
            int flags = menu.data(MachineMenu.DATA_FLAGS);
            boolean active = (flags & MachineBlockEntity.FLAG_ACTIVE) != 0;
            return energy >= this.minimum && energy <= this.maximum && active == this.running;
        }
    }
}
