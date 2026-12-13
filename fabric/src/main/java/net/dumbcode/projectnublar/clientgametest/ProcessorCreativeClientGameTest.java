package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity.SLOT_CHIP_UPGRADE;
import static net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity.SLOT_TANK_UPGRADE;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;
import static net.dumbcode.projectnublar.clientgametest.ProcessorScene.MASTER;

import net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity;
import net.dumbcode.projectnublar.block.entity.ProcessorMachine;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;

/**
 * F1.3 P12. A creative player places the item "Fossil Processor (Max Upgraded)" with one
 * right-click on the floor and opens the machine.
 *
 * <p>Code checks: the machine has all four parts, the tank tier 3, the chip tier 3 and 8000 mB of
 * water, on the server and (the parts and the tiers) on the client; the screen's gauge is filled
 * over its whole height and both upgrade slots hold the diamond upgrade.
 *
 * <p>The picture of the screen has a template ({@link ScreenTemplate}), with the gauge and the
 * upgrade slots as their own parts. The two pictures of the world have none.
 *
 * <ul>
 *   <li>{@code f13_p12_machine_left.png}: the finished Fossil Processor from one front corner: the
 *       light grey drum on its base, the dark grey cap, the blue screen with a fossil. Along the
 *       foot of the side that shows stand four blue tanks in a row.
 *   <li>{@code f13_p12_machine_right.png}: the same machine from the other front corner, also with
 *       four blue tanks in a row along the foot of the side that shows: eight tanks in all.
 *   <li>{@code f13_p12_screen.png}: the Processor screen. The gauge on the left is full of blue
 *       water up to its top, with a light grey notch near the bottom. The two slots at the bottom
 *       right hold a light blue (diamond) tank and a light blue chip. The energy bar at the left
 *       edge is full and green. The filter slot glows amber and the chip at the top right reads
 *       "Insert a filter". All other slots of the machine are empty.
 * </ul>
 */
public final class ProcessorCreativeClientGameTest implements FabricClientGameTest {
    private static final int ALL_PARTS = 0b1111;
    private static final int BEST_TIER = 3;
    private static final int FULL_TANK = 8000;
    private static final int GAUGE_ROWS = 46;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            ProcessorScene scene = new ProcessorScene(context, world);
            try (Restore _ = scene.hideReadouts();
                    Restore _ = scene.reducedMotion()) {
                scene.scene.machines.placeBase(
                        new ItemStack(BlockInit.PROCESSOR_MACHINE.maxUpgradedItem().get()));
                Fixture.waitForMachine(context, MASTER, BlockInit.PROCESSOR_MACHINE.block().get());
                scene.scene.machines.hold(ItemStack.EMPTY);
                scene.change(machine -> {
                    checkMachine(machine.getLevel());
                    require(
                            machine.waterMb() == FULL_TANK && machine.tankMb() == FULL_TANK,
                            "The tank holds " + machine.waterMb() + " of " + machine.tankMb());
                });
                context.waitFor(client ->
                        client.level.getBlockEntity(MASTER) instanceof ProcessorBlockEntity placed
                                && placed.isPowered()
                                && placed.tier(ProcessorMachine.TANK_UPGRADE) == BEST_TIER);
                context.runOnClient(client -> checkMachine(client.level));
                scene.scene.view(7.6, -60, -1.6, 4.0, -58.8, 1.0);
                scene.captureMachine("f13_p12_machine_left");
                scene.scene.view(0.4, -60, -1.6, 4.0, -58.8, 1.0);
                scene.captureMachine("f13_p12_machine_right");
                showScreen(scene);
            }
        }
    }

    private static void checkMachine(BlockGetter level) {
        ProcessorBlockEntity machine = ProcessorScene.machine(level, MASTER);
        require(
                machine.partsMask() == ALL_PARTS
                        && machine.isAssembled()
                        && machine.tier(ProcessorMachine.TANK_UPGRADE) == BEST_TIER
                        && machine.tier(ProcessorMachine.CHIP_UPGRADE) == BEST_TIER,
                "The max-upgraded machine has the parts "
                        + machine.partsMask()
                        + ", the tank tier "
                        + machine.tier(ProcessorMachine.TANK_UPGRADE)
                        + " and the chip tier "
                        + machine.tier(ProcessorMachine.CHIP_UPGRADE));
    }

    private static void showScreen(ProcessorScene scene) {
        scene.open(MASTER, Direction.NORTH);
        scene.checkFrame(frame -> {
            require(
                    frame.menu().waterMb() == FULL_TANK
                            && frame.menu().tankMb() == FULL_TANK
                            && frame.waterRows() == GAUGE_ROWS,
                    "The gauge shows "
                            + frame.waterRows()
                            + " rows of "
                            + frame.menu().waterMb()
                            + " mB");
            require(
                    frame.menu()
                                    .getSlot(SLOT_TANK_UPGRADE)
                                    .getItem()
                                    .is(ItemInit.DIAMOND_TANK_UPGRADE.get())
                            && frame.menu()
                                    .getSlot(SLOT_CHIP_UPGRADE)
                                    .getItem()
                                    .is(ItemInit.DIAMOND_COMPUTER_CHIP.get()),
                    "An upgrade slot does not hold its diamond upgrade");
            require(
                    frame.chip().text().equals("Insert a filter") && !frame.hasAmberNotch(),
                    "The new machine shows " + frame.chip());
        });
        scene.captureScreen("f13_p12_screen");
        scene.close();
    }
}
