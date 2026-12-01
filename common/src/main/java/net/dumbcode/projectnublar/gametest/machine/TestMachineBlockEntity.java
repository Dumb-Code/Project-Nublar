package net.dumbcode.projectnublar.gametest.machine;

import net.blay09.mods.balm.platform.fluid.DefaultFluidTank;
import net.blay09.mods.balm.platform.fluid.FluidTank;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.machine.MachineMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The master block entity of the test machine: the framework's base with no work of its own, and
 * a water tank of {@link #TANK_CAPACITY_MB} that nothing in the machine uses (a fixture for the
 * fluid path).
 */
public final class TestMachineBlockEntity extends MachineBlockEntity {
    /** The tank size in mB, a fixture value. */
    public static final int TANK_CAPACITY_MB = 1_000;
    /** The save key of the tank. */
    private static final String TANK_TAG = "tank";

    private final DefaultFluidTank tank = new WaterTank();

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

    /** Returns the water tank. */
    @Override
    protected FluidTank machineTank() {
        return this.tank;
    }

    /** Writes the tank. */
    @Override
    protected void saveMachine(ValueOutput output) {
        this.tank.serialize(output.child(TANK_TAG));
    }

    /** Reads the tank; a save with no tank has an empty one. */
    @Override
    protected void loadMachine(ValueInput input) {
        this.tank.deserialize(input.childOrEmpty(TANK_TAG));
    }

    /** A one-slot tank that takes only water; a change marks the block entity changed. */
    private final class WaterTank extends DefaultFluidTank {
        WaterTank() {
            super(TANK_CAPACITY_MB);
        }

        @Override
        public boolean canFill(int slot, Fluid fluid) {
            return fluid.isSame(Fluids.WATER) && super.canFill(slot, fluid);
        }

        @Override
        public void setChanged() {
            TestMachineBlockEntity.this.setChanged();
        }
    }
}
