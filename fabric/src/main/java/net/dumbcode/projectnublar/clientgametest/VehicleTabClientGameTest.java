package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.List;
import net.dumbcode.projectnublar.entity.vehicle.VehicleInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

/**
 * F1.15 V18: the icons of the finished vehicles, for the lead's list.
 *
 * <ul>
 *   <li>{@code f115_v18_vehicles_tab}: the Vehicles tab of the creative inventory. The first four
 *       slots hold the Jeep with the roll bar, the Jeep with the soft top, the open Jeep and the
 *       FMTV truck, each as its own small model with its wheels, seats and doors on. Each vehicle
 *       is whole inside its slot and looks to the front right. After them come the flat icons of
 *       the parts and the Wrench. No slot shows the magenta and black missing texture.
 *   <li>{@code f115_v18_in_the_hand}: a small Jeep with the soft top in the right hand.
 * </ul>
 */
public final class VehicleTabClientGameTest implements FabricClientGameTest {
    private static final int SETTLE_TICKS = 5;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context);
                var window = ProcessorScene.window(context, ProcessorScene.LARGE_ICONS)) {
            world.getConnection().waitForChunksRender();
            new PlayerInput(context, world).gameMode(GameType.CREATIVE);
            context.runOnClient(client -> client.gui.setScreen(creativeScreen(client)));
            context.waitForScreen(CreativeModeInventoryScreen.class);
            context.runOnClient(VehicleTabClientGameTest::openVehicles);
            capture(context, "f115_v18_vehicles_tab");
            context.runOnClient(client -> client.gui.screen().onClose());

            world.getServer()
                    .runOnServer(server ->
                            world.getConnection()
                                    .getServerPlayer()
                                    .getInventory()
                                    .setSelectedItem(
                                            new ItemStack(VehicleInit.JEEP_SOFT_TOP.get())));
            world.getConnection().waitForClientboundPackets();
            capture(context, "f115_v18_in_the_hand");
        }
    }

    private static CreativeModeInventoryScreen creativeScreen(Minecraft client) {
        return new CreativeModeInventoryScreen(
                client.player,
                client.player.connection.enabledFeatures(),
                client.options.operatorItemsTab().get());
    }

    private static void openVehicles(Minecraft client) {
        CreativeModeTab tab = VehicleInit.TAB.get();
        ((CreativeModeInventoryScreen) client.gui.screen()).setSelectedTab(tab);
        List<Item> first = tab.getDisplayItems().stream().limit(4).map(ItemStack::getItem).toList();
        List<Item> expected =
                List.of(
                        VehicleInit.JEEP_ROLL_BAR.get(),
                        VehicleInit.JEEP_SOFT_TOP.get(),
                        VehicleInit.JEEP_OPEN.get(),
                        VehicleInit.FMTV_TRUCK.get());
        require(first.equals(expected), "The tab starts with " + first);
    }

    private static void capture(ClientGameTestContext context, String name) {
        context.getInput().setCursorPos(2.0, 2.0);
        context.waitTicks(SETTLE_TICKS);
        ClientGameTestScreenshots.capture(context, name);
    }
}
