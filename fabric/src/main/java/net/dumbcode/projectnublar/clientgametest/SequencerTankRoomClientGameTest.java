package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.block.entity.SequencerBlockEntity.DATA_BONE_MATTER_LEVEL;
import static net.dumbcode.projectnublar.block.entity.SequencerBlockEntity.DATA_MAX_PLANT_MATTER_LEVEL;
import static net.dumbcode.projectnublar.block.entity.SequencerBlockEntity.DATA_MAX_WATER_LEVEL;
import static net.dumbcode.projectnublar.block.entity.SequencerBlockEntity.DATA_PLANT_MATTER_LEVEL;
import static net.dumbcode.projectnublar.block.entity.SequencerBlockEntity.DATA_SUGAR_LEVEL;
import static net.dumbcode.projectnublar.block.entity.SequencerBlockEntity.DATA_WATER_LEVEL;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture.MASTER;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.List;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.client.sequencer.screen.SequencerScreen;
import net.dumbcode.projectnublar.clientgametest.ClientGameTestScreenshots.Part;
import net.dumbcode.projectnublar.clientgametest.ClientGameTestScreenshots.Region;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.MachineScreenClientGameTest.GuiProbe;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.WindowSize;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * The Sequencer's displayed water and matter capacity with three tank setups.
 *
 * <p>{@code f14b_p07_no_tank} shows all four ingredient bars full with one bucket and 16 of each
 * matter. With the same ingredients, {@code f14b_p07_diamond_tank} shows two-fifths water (2500 mB)
 * and two-fifths matter (40). {@code f14b_p07_netherite_tank} shows one-third water (3000 mB) and
 * one-third matter (48). All three pictures show the Synthesis tab.
 */
public final class SequencerTankRoomClientGameTest implements FabricClientGameTest {
    private static final WindowSize WIDE_WINDOW = new WindowSize(900, 540, 2);
    private static final int SYNTHESIS_TAB_X = 305;
    private static final int SYNTHESIS_TAB_Y = 10;
    private static final int WATER_MB = 1_000;
    private static final int MATTER = 16;
    private static final int FULL_BAR_PIXELS = 96;
    private static final int BAR_HEIGHT = 8;

    /** The widest band of a bar's fill is cut by 2 px at each end (SynthesisPage). */
    private static final int BAND_CUT = 2;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = Fixture.createWorld(context)) {
            Fixture fixture = new Fixture(context, world);
            ProcessorScene scene = new ProcessorScene(context, world);
            try (Restore _ = scene.window(WIDE_WINDOW);
                    Restore _ = scene.reducedMotion()) {
                world.getServer()
                        .runOnServer(server -> {
                            var machine =
                                    MachineChainClientGameTest.placeSequencer(
                                            server.overworld(), MASTER);
                            require(
                                    machine.getItem(SequencerMachine.SLOT_TANK).isEmpty(),
                                    "The Sequencer must start with no tank upgrade");
                            machine.setItem(
                                    SequencerMachine.SLOT_WATER, new ItemStack(Items.WATER_BUCKET));
                            machine.setItem(
                                    SequencerMachine.SLOT_BONE_MATTER,
                                    new ItemStack(Items.BONE_MEAL, MATTER));
                            machine.setItem(
                                    SequencerMachine.SLOT_SUGAR,
                                    new ItemStack(Items.SUGAR, MATTER));
                            machine.setItem(
                                    SequencerMachine.SLOT_PLANT_MATTER,
                                    new ItemStack(Items.OAK_LEAVES, MATTER));
                        });
                SequencerFaultChipClientGameTest.open(fixture);
                showSynthesis(fixture);
                checkRoom(fixture, ItemStack.EMPTY, 1_000, 16, "f14b_p07_no_tank");
                checkRoom(
                        fixture,
                        new ItemStack(ItemInit.DIAMOND_TANK_UPGRADE.get()),
                        2_500,
                        40,
                        "f14b_p07_diamond_tank");
                checkRoom(
                        fixture,
                        new ItemStack(ItemInit.NETHERITE_TANK_UPGRADE.get()),
                        3_000,
                        48,
                        "f14b_p07_netherite_tank");
            }
        }
    }

    private static void showSynthesis(Fixture fixture) {
        SequencerScreen screen =
                fixture.context.computeOnClient(SequencerFaultChipClientGameTest::screen);
        int x = fixture.context.computeOnClient(client -> screen.leftPos() + SYNTHESIS_TAB_X);
        int y = fixture.context.computeOnClient(client -> screen.topPos() + SYNTHESIS_TAB_Y);
        fixture.pointAtGui(x, y);
        fixture.context.getInput().pressMouse(0);
        fixture.pointAtGui(2, 2);
        fixture.context.waitFor(client ->
                client.gui.screen() == screen && screen.getMenu().waterInputDisplaySlot.isActive());
    }

    private static void checkRoom(
            Fixture fixture, ItemStack tank, int maxWater, int maxMatter, String screenshot) {
        if (!tank.isEmpty()) {
            fixture.world
                    .getServer()
                    .runOnServer(server -> {
                        var machine =
                                (SequencerBlockEntity) server.overworld().getBlockEntity(MASTER);
                        require(
                                machine.canPlaceItem(SequencerMachine.SLOT_TANK, tank),
                                "Tank slot refused " + tank);
                        machine.setItem(SequencerMachine.SLOT_TANK, tank.copy());
                    });
        }
        fixture.context.waitFor(
                client -> {
                    if (!(client.gui.screen() instanceof SequencerScreen screen)) {
                        return false;
                    }
                    var menu = screen.getMenu();
                    return ItemStack.matches(
                                    menu.getSlot(SequencerMachine.SLOT_TANK).getItem(), tank)
                            && menu.getDataSlot(DATA_MAX_WATER_LEVEL) == maxWater
                            && menu.getDataSlot(DATA_MAX_PLANT_MATTER_LEVEL) == maxMatter;
                },
                80);
        fixture.context.runOnClient(client -> {
            var screen = SequencerFaultChipClientGameTest.screen(client);
            var menu = screen.getMenu();
            require(
                    menu.waterInputDisplaySlot.isActive()
                            && menu.getDataSlot(DATA_WATER_LEVEL) == WATER_MB
                            && menu.getDataSlot(DATA_BONE_MATTER_LEVEL) == MATTER
                            && menu.getDataSlot(DATA_SUGAR_LEVEL) == MATTER
                            && menu.getDataSlot(DATA_PLANT_MATTER_LEVEL) == MATTER,
                    "Synthesis must show the same ingredients at each capacity");
            GuiRenderState draw = GuiProbe.screen(client, screen, 2, 2);
            int waterPixels = Math.round((float) FULL_BAR_PIXELS * WATER_MB / maxWater);
            int matterPixels = Math.round((float) FULL_BAR_PIXELS * MATTER / maxMatter);
            int left = screen.leftPos() + 9;
            int top = screen.topPos() + 68;
            requireBar(draw, left, top, waterPixels);
            requireBar(draw, left, top + 70, matterPixels);
            requireBar(draw, left + 236, top, matterPixels);
            requireBar(draw, left + 236, top + 70, matterPixels);
        });
        ClientGameTestScreenshots.captureAndCompare(
                fixture.context,
                screenshot,
                new Region(112, 202, 200, 24),
                List.of(
                        new Part("sugar", new Region(112, 342, 200, 24)),
                        new Part("bone", new Region(584, 202, 200, 24)),
                        new Part("plant", new Region(584, 342, 200, 24))));
    }

    private static void requireBar(GuiRenderState draw, int left, int top, int width) {
        int[] matching = {0};
        draw.forEachElement(
                element -> {
                    if (element instanceof BlitRenderState bar
                            && bar.x0() == left + BAND_CUT
                            && bar.y0() == top
                            && bar.x1() - bar.x0() == width - 2 * BAND_CUT
                            && bar.y1() - bar.y0() == BAR_HEIGHT) {
                        matching[0]++;
                    }
                },
                GuiRenderState.TraverseRange.ALL);
        require(
                matching[0] == 1,
                "Expected a " + width + "-pixel ingredient fill at " + left + ", " + top);
    }
}
