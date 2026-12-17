package net.dumbcode.projectnublar.item;

import net.dumbcode.projectnublar.machine.TieredUpgradeItem;
import net.dumbcode.projectnublar.machine.UpgradeKind;

/**
 * A tank upgrade: a {@code TANK} upgrade of a tier for the framework machines, which read what the
 * tier holds from the config, and one amount of the machines before the framework.
 */
public class TankItem extends TieredUpgradeItem {
    private final int incPlant;

    /**
     * Makes the tank.
     *
     * @param properties  the item properties, with the item's registry key
     * @param tier        the upgrade tier for the framework machines: 1 or more
     * @param incPlant    a plant matter capacity that no machine reads today; -1 for no limit
     */
    public TankItem(Properties properties, int tier, int incPlant) {
        super(properties, UpgradeKind.TANK, tier);
        this.incPlant = incPlant;
    }

    /** Returns the plant matter capacity that no machine reads today; -1 for no limit. */
    public int getIncPlant() {
        return incPlant;
    }
}
