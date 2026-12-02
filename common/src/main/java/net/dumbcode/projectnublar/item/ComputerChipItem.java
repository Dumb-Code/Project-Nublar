package net.dumbcode.projectnublar.item;

import net.dumbcode.projectnublar.machine.TieredUpgradeItem;
import net.dumbcode.projectnublar.machine.UpgradeKind;

/**
 * A computer chip: a {@code CHIP} upgrade of a tier for the framework machines, and the run times
 * that the old machines read from it.
 */
public class ComputerChipItem extends TieredUpgradeItem {
    private final int maxProcessingTime;
    private final int maxSynthTime;
    private final int maxPrintTime;

    /**
     * Makes the chip.
     *
     * @param properties        the item properties, with the item's registry key
     * @param tier              the upgrade tier for the framework machines: 1 or more
     * @param maxProcessingTime the old Processor's run time in ticks
     * @param maxSynthTime      the old Sequencer's run time in ticks; -1 for no limit
     * @param maxPrintTime      the old Egg Printer's run time in ticks
     */
    public ComputerChipItem(Properties properties, int tier, int maxProcessingTime,
            int maxSynthTime, int maxPrintTime) {
        super(properties, UpgradeKind.CHIP, tier);
        this.maxProcessingTime = maxProcessingTime;
        this.maxSynthTime = maxSynthTime;
        this.maxPrintTime = maxPrintTime;
    }

    /** Returns the old Processor's run time with this chip, in ticks. */
    public int getMaxProcessingTime() {
        return maxProcessingTime;
    }

    /** Returns the old Sequencer's run time with this chip, in ticks; -1 for no limit. */
    public int getMaxSynthTime() {
        return maxSynthTime;
    }

    /** Returns the old Egg Printer's run time with this chip, in ticks. */
    public int getMaxPrintTime() {
        return maxPrintTime;
    }
}
