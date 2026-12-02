package net.dumbcode.projectnublar.gametest.machine;

import net.dumbcode.projectnublar.machine.MachineMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;

/** The menu of the GameTest-only test machine: the framework's menu with nothing of its own. */
public final class TestMachineMenu extends MachineMenu {
    /**
     * Makes the server menu; the test machine's block entity calls this.
     *
     * @param containerId the menu id
     * @param inventory   the inventory of the player who opens the menu
     * @param machine     the test machine's master block entity
     */
    public TestMachineMenu(int containerId, Inventory inventory, TestMachineBlockEntity machine) {
        super(TestMachineInit.MENU.get(), containerId, inventory, machine);
    }

    /**
     * Makes the client menu on the machine whose master cell the server sent; the menu type's
     * factory calls this.
     *
     * @param containerId the menu id that the server sent
     * @param inventory   the client player's inventory
     * @param pos         the machine's master cell
     * @throws IllegalStateException when the client level holds no machine at {@code pos}
     */
    public TestMachineMenu(int containerId, Inventory inventory, BlockPos pos) {
        super(TestMachineInit.MENU.get(), containerId, inventory, machineAt(inventory, pos));
    }
}
