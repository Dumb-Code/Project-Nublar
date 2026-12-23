package net.dumbcode.projectnublar.block.entity;

import static net.dumbcode.projectnublar.incubator.rule.IncubatorRules.EGG_PLACES;

import net.dumbcode.projectnublar.incubator.rule.EggKind;
import net.dumbcode.projectnublar.incubator.rule.EggSpot;
import net.dumbcode.projectnublar.incubator.rule.IncubatorRules;
import net.dumbcode.projectnublar.incubator.rule.IncubatorState;
import net.dumbcode.projectnublar.machine.MachineMenu;
import net.dumbcode.projectnublar.registry.MenuTypeInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;

/**
 * Sends the gauge, its limit, the state and the last intake after the shared machine data. An egg
 * slot lies at the marker of its egg on the bed, and an empty place has no slot on the screen.
 */
public final class IncubatorMenu extends MachineMenu {
    /** The left edge of the bed pane on the screen. */
    public static final int PANE_X = 9;

    /** The top edge of the bed pane on the screen. */
    public static final int PANE_Y = 9;

    /** The value at which {@link #intakeCount} starts again at 0. */
    public static final int INTAKE_COUNT_WRAP = IncubatorBlockEntity.INTAKE_COUNT_WRAP;

    private static final int GAUGE = 0;
    private static final int CAPACITY = 1;
    private static final int STATE = 2;
    private static final int INTAKE_COUNT = 3;
    private static final int INTAKE_ITEM_LOW = 4;
    private static final int INTAKE_ITEM_HIGH = 5;
    private static final int DATA_COUNT = 6;

    /** A data slot goes to the client as a short, so an item id takes two of them. */
    private static final int LOW_BITS = 15;

    private static final int LOW_MASK = (1 << LOW_BITS) - 1;

    private final IncubatorBlockEntity incubator;
    private final ContainerData readings;

    /** Opens the server inventory and exposes the current readings. */
    public IncubatorMenu(int containerId, Inventory inventory, IncubatorBlockEntity machine) {
        super(MenuTypeInit.INCUBATOR.get(), containerId, inventory, machine);
        this.incubator = machine;
        this.readings =
                new ContainerData() {
                    @Override
                    public int get(int index) {
                        return switch (index) {
                            case GAUGE -> machine.plantMatter();
                            case CAPACITY -> machine.plantCapacity();
                            case STATE -> machine.state().id();
                            case INTAKE_COUNT -> machine.intakeCount();
                            case INTAKE_ITEM_LOW -> machine.intakeItem() & LOW_MASK;
                            case INTAKE_ITEM_HIGH -> machine.intakeItem() >> LOW_BITS;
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
        addDataSlots(readings);
    }

    /** Opens the client inventory on the master named by the server. */
    public IncubatorMenu(int containerId, Inventory inventory, BlockPos pos) {
        super(MenuTypeInit.INCUBATOR.get(), containerId, inventory, machineAt(inventory, pos));
        this.incubator = (IncubatorBlockEntity) machine();
        this.readings = new SimpleContainerData(DATA_COUNT);
        addDataSlots(readings);
    }

    /** Returns the Incubator of this menu. */
    public IncubatorBlockEntity incubator() {
        return incubator;
    }

    /** Returns the units of plant matter in the gauge. */
    public int plantMatter() {
        return readings.get(GAUGE);
    }

    /** Returns the units that the gauge takes with the container that is in. */
    public int plantCapacity() {
        return readings.get(CAPACITY);
    }

    /** Returns the current server state or the client's latest reading. */
    public IncubatorState state() {
        return IncubatorState.byId(readings.get(STATE));
    }

    /**
     * Returns the count of units that the gauge took in. A screen compares two readings; after
     * 29,999 the count starts again at 0.
     */
    public int intakeCount() {
        return readings.get(INTAKE_COUNT);
    }

    /** Returns the last item that the gauge took in, or air before the first one. */
    public Item intakeItem() {
        int id = readings.get(INTAKE_ITEM_HIGH) << LOW_BITS | readings.get(INTAKE_ITEM_LOW);
        return BuiltInRegistries.ITEM.byId(id);
    }

    /**
     * Turns an egg slot off while it has no egg. The stack of a new egg can reach the client before
     * its spot, so the slot also waits for the sync that says what the place shows. A stack of more
     * than one shows nothing on the bed, but the player must reach it to take it out.
     */
    @Override
    protected boolean isSlotActive(int menuIndex) {
        return menuIndex >= EGG_PLACES
                || incubator.eggKind(menuIndex) != EggKind.NONE && getSlot(menuIndex).hasItem()
                || getSlot(menuIndex).getItem().getCount() > 1;
    }

    /**
     * Moves each egg slot to the marker of its egg. The screen calls it before it draws. An egg
     * with no spot, which no click put on the bed, gets the corner of the pane.
     */
    public void syncEggSlots() {
        for (int place = 0; place < EGG_PLACES; place++) {
            EggSpot spot = incubator.eggSpot(place);
            Slot slot = getSlot(place);
            slot.x = PANE_X;
            slot.y = PANE_Y;
            if (spot != null) {
                slot.x += IncubatorRules.paneX(spot.x()) - IncubatorRules.MARKER_HALF;
                slot.y += IncubatorRules.paneY(spot.z()) - IncubatorRules.MARKER_HALF;
            }
        }
    }
}
