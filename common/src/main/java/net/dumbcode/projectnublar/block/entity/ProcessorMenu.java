package net.dumbcode.projectnublar.block.entity;

import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.machine.MachineMenu;
import net.dumbcode.projectnublar.registry.MenuTypeInit;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;

/**
 * Processor inventory with the tank and remaining run time synchronized after the framework data.
 */
public final class ProcessorMenu extends MachineMenu {
    private static final int WATER = 0;
    private static final int CAPACITY = 1;

    /** Ticks left, capped at 32,767. No screen reads this slot. */
    private static final int TIME_LEFT = 2;

    private static final int WATER_PER_RUN = 3;
    private static final int SETTLEMENTS = 4;
    private static final int DATA_COUNT = 5;
    private final ContainerData readings;

    /** Opens the server inventory and exposes the current readings. */
    public ProcessorMenu(int containerId, Inventory inventory, ProcessorBlockEntity machine) {
        super(MenuTypeInit.PROCESSOR.get(), containerId, inventory, machine);
        this.readings =
                new ContainerData() {
                    @Override
                    public int get(int index) {
                        return switch (index) {
                            case WATER -> machine.waterMb();
                            case CAPACITY -> machine.tankMb();
                            case TIME_LEFT -> Math.min(Short.MAX_VALUE, machine.ticksLeft());
                            case WATER_PER_RUN -> NublarConfig.processorWaterPerRunMb();
                            // A menu reading travels as a short.
                            case SETTLEMENTS -> machine.settlements() & Short.MAX_VALUE;
                            default -> throw new IndexOutOfBoundsException(index);
                        };
                    }

                    @Override
                    public void set(int index, int value) {
                        // Only the client receives menu readings.
                    }

                    @Override
                    public int getCount() {
                        return DATA_COUNT;
                    }
                };
        addDataSlots(this.readings);
    }

    /** Opens the client inventory on the master named by the server. */
    public ProcessorMenu(int containerId, Inventory inventory, BlockPos pos) {
        super(MenuTypeInit.PROCESSOR.get(), containerId, inventory, machineAt(inventory, pos));
        this.readings = new SimpleContainerData(DATA_COUNT);
        addDataSlots(this.readings);
    }

    /** Returns the water stored in millibuckets. */
    public int waterMb() {
        return this.readings.get(WATER);
    }

    /** Returns the tank capacity in millibuckets. */
    public int tankMb() {
        return this.readings.get(CAPACITY);
    }

    /** Returns the capped menu reading. The screen uses the synced run clock. */
    public int ticksLeft() {
        return this.readings.get(TIME_LEFT);
    }

    /** Returns the water cost of one run in millibuckets. */
    public int waterPerRunMb() {
        return this.readings.get(WATER_PER_RUN);
    }

    /**
     * Returns the low bits of {@link MachineBlockEntity#settlements}. They come with the slots, so
     * a screen that sees another count says nothing of what is new.
     */
    public int settlements() {
        return this.readings.get(SETTLEMENTS);
    }
}
