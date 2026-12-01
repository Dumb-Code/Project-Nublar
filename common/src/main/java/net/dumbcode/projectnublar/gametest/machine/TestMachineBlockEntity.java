package net.dumbcode.projectnublar.gametest.machine;

import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.machine.MachineMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.block.state.BlockState;

/** The master block entity of the test machine: the framework's base with no work of its own. */
public final class TestMachineBlockEntity extends MachineBlockEntity {
    /**
     * Makes the block entity; the test machine's block entity type calls this.
     *
     * @param pos   the master cell
     * @param state the master's block state
     */
    public TestMachineBlockEntity(BlockPos pos, BlockState state) {
        super(TestMachineInit.MACHINE.masterType().get(), pos, state, TestMachine.DEFINITION);
    }

    @Override
    protected MachineMenu createMenu(int containerId, Inventory inventory) {
        return new TestMachineMenu(containerId, inventory, this);
    }
}
