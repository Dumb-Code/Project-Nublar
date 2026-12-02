package net.dumbcode.projectnublar.item;

import net.dumbcode.projectnublar.machine.TieredUpgradeItem;
import net.dumbcode.projectnublar.machine.UpgradeKind;

/**
 * A tank upgrade: a {@code TANK} upgrade of a tier for the framework machines, and the amounts
 * that the old machines read from it.
 */
public class TankItem extends TieredUpgradeItem {
    private final int fluidAmount;
    private final int synthFluid;
    private final int synthPlant;
    private final int incPlant;

    /**
     * Makes the tank.
     *
     * @param properties  the item properties, with the item's registry key
     * @param tier        the upgrade tier for the framework machines: 1 or more
     * @param fluidAmount the old Processor's fluid capacity
     * @param synthFluid  the old Sequencer's water capacity
     * @param synthPlant  the old Sequencer's plant matter capacity
     * @param incPlant    a plant matter capacity that no machine reads today; -1 for no limit
     */
    public TankItem(Properties properties, int tier, int fluidAmount, int synthFluid,
            int synthPlant, int incPlant) {
        super(properties, UpgradeKind.TANK, tier);
        this.fluidAmount = fluidAmount;
        this.synthFluid = synthFluid;
        this.synthPlant = synthPlant;
        this.incPlant = incPlant;
    }

    /** Returns the old Processor's fluid capacity with this tank. */
    public int getFluidAmount() {
        return fluidAmount;
    }

    /** Returns the old Sequencer's water capacity with this tank. */
    public int getSynthFluid() {
        return synthFluid;
    }

    /** Returns the old Sequencer's plant matter capacity with this tank. */
    public int getSynthPlant() {
        return synthPlant;
    }

    /** Returns the plant matter capacity that no machine reads today; -1 for no limit. */
    public int getIncPlant() {
        return incPlant;
    }
}
