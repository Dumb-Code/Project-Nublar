package net.dumbcode.projectnublar.block.entity;

import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.machine.MachineMenu;
import net.dumbcode.projectnublar.printer.rule.PrintState;
import net.dumbcode.projectnublar.registry.MenuTypeInit;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;

/** Sends the gauge, the current print state and the cost after the shared machine data. */
public final class EggPrinterMenu extends MachineMenu {
    private static final int GAUGE = 0;
    private static final int STATE = 1;
    private static final int PER_EGG = 2;
    private static final int SETTLEMENTS = 3;
    private static final int DATA_COUNT = 4;
    private final ContainerData readings;

    /** Opens the server inventory and exposes the current readings. */
    public EggPrinterMenu(int containerId, Inventory inventory, EggPrinterBlockEntity machine) {
        super(MenuTypeInit.EGG_PRINTER.get(), containerId, inventory, machine);
        this.readings =
                new ContainerData() {
                    @Override
                    public int get(int index) {
                        return switch (index) {
                            case GAUGE -> machine.boneMeal();
                            case STATE -> machine.printState().id();
                            case PER_EGG -> NublarConfig.printerBoneMealPerEgg();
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
    public EggPrinterMenu(int containerId, Inventory inventory, BlockPos pos) {
        super(MenuTypeInit.EGG_PRINTER.get(), containerId, inventory, machineAt(inventory, pos));
        this.readings = new SimpleContainerData(DATA_COUNT);
        addDataSlots(this.readings);
    }

    /** Returns the amount in the gauge. */
    public int boneMeal() {
        return this.readings.get(GAUGE);
    }

    /** Returns the current server state or the client's latest reading. */
    public PrintState printState() {
        return PrintState.byId(this.readings.get(STATE));
    }

    /** Returns the bone meal needed for one egg. */
    public int boneMealPerEgg() {
        return this.readings.get(PER_EGG);
    }

    /**
     * Returns the low bits of {@link MachineBlockEntity#settlements}. They come with the slots, so
     * a screen that sees another count says nothing of what is new.
     */
    public int settlements() {
        return this.readings.get(SETTLEMENTS);
    }
}
