package net.dumbcode.projectnublar.machine;

import java.util.Objects;
import net.blay09.mods.balm.platform.fluid.FluidTank;
import net.minecraft.world.level.material.Fluid;

/**
 * A machine's tank as outside code sees it ({@link MachineBlockEntity#getFluidTank}): it takes no
 * fluid while the machine is not assembled ({@link MachineBlockEntity#isAssembled}) and passes
 * every other call to the machine's own tank. Game-thread only, as the machine.
 *
 * <p>The loaders' fluid wrappers fill it through {@link #fill}. Their transactions undo a change
 * through {@link #setFluid}, so that call passes through at all times. The view does not mark the
 * machine changed: the wrapped tank must do that on every fill, drain and set, as {@code
 * DefaultFluidTank} does.
 */
final class OutsideTank implements FluidTank {
    private final MachineBlockEntity machine;
    private final FluidTank tank;

    /**
     * Makes the view of a machine's tank.
     *
     * @param machine the machine whose assembly the view checks
     * @param tank the machine's own tank
     */
    OutsideTank(MachineBlockEntity machine, FluidTank tank) {
        this.machine = Objects.requireNonNull(machine, "machine");
        this.tank = Objects.requireNonNull(tank, "tank");
    }

    /** Fills the tank; fills nothing and returns 0 while the machine is not assembled. */
    @Override
    public int fill(int slot, Fluid fluid, int maxFill, boolean simulate) {
        return this.machine.isAssembled() ? this.tank.fill(slot, fluid, maxFill, simulate) : 0;
    }

    /** Returns false while the machine is not assembled, else the tank's answer. */
    @Override
    public boolean canFill(int slot, Fluid fluid) {
        return this.machine.isAssembled() && this.tank.canFill(slot, fluid);
    }

    @Override
    public int drain(int slot, Fluid fluid, int maxDrain, boolean simulate) {
        return this.tank.drain(slot, fluid, maxDrain, simulate);
    }

    @Override
    public boolean canDrain(int slot, Fluid fluid) {
        return this.tank.canDrain(slot, fluid);
    }

    @Override
    public Fluid getFluid(int slot) {
        return this.tank.getFluid(slot);
    }

    @Override
    public void setFluid(int slot, Fluid fluid, int amount) {
        this.tank.setFluid(slot, fluid, amount);
    }

    @Override
    public int getAmount(int slot) {
        return this.tank.getAmount(slot);
    }

    @Override
    public void setAmount(int slot, int amount) {
        this.tank.setAmount(slot, amount);
    }

    @Override
    public int getCapacity(int slot) {
        return this.tank.getCapacity(slot);
    }

    @Override
    public boolean isEmpty(int slot) {
        return this.tank.isEmpty(slot);
    }

    @Override
    public int getSlotCount() {
        return this.tank.getSlotCount();
    }
}
