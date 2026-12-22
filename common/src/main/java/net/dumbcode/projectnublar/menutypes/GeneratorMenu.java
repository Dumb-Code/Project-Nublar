package net.dumbcode.projectnublar.menutypes;

import net.dumbcode.projectnublar.registry.MenuTypeInit;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * The generator menu with its fuel slots, the player's
 * inventory and the values that the generator screen shows (F1.11, D512).
 *
 * <p>Values: {@link #VALUE_COUNT} ints, read with {@link #value}, at the indices
 * {@link #STORED_ENERGY} to {@link #CREATIVE}. The game sends each menu data slot as a signed
 * 16-bit number, so each value takes two data slots, its low and its high 16 bits
 * ({@link #dataSlotPart}, {@link #joinDataSlots}); a buffer above 32,767 FE still shows whole.
 *
 * <p>Switch: the screen's button sends the vanilla menu-button click with
 * {@link #SWITCH_BUTTON_ID}. On the server, {@link #clickMenuButton} sets the switch data slot,
 * and the generator's data switches the generator ({@code toggleSwitch}), so the menu needs no
 * packet and no reference to the block entity.
 *
 * <p>The static methods are the screen's pure rules: the bolt meter, the green bar and the load
 * marker. They allocate nothing.
 */
public class GeneratorMenu extends AbstractContainerMenu {
    /** The value index of the stored energy in FE. */
    public static final int STORED_ENERGY = 0;
    /** The value index of the buffer size in FE. */
    public static final int CAPACITY = 1;
    /** The value index of the burn ticks left of the lit fuel item; 0 when none burns. */
    public static final int BURN_TICKS_LEFT = 2;
    /** The value index of the burn ticks of the lit fuel item when it was lit. */
    public static final int LIT_ITEM_BURN_TICKS = 3;
    /** The value index of the switch: 1 while the generator is switched on, else 0. */
    public static final int SWITCHED_ON = 4;
    /** The value index of the tripped flag: 1 while an overload has tripped the generator. */
    public static final int TRIPPED = 5;
    /**
     * The value index of the burning flag: 1 while fuel burns; always 1 for the Creative
     * Generator.
     */
    public static final int BURNING = 6;
    /** The value index of the network's rated demand in FE per tick, as the hover box shows it. */
    public static final int LOAD_DEMAND = 7;
    /** The value index of the network's supply in FE per tick, as the hover box shows it. */
    public static final int LOAD_SUPPLY = 8;
    /** The value index of the creative flag: 1 for the Creative Generator (no fuel time). */
    public static final int CREATIVE = 9;
    /** The number of values. */
    public static final int VALUE_COUNT = 10;
    /** The number of menu data slots: two for each value. */
    public static final int DATA_SLOT_COUNT = VALUE_COUNT * 2;
    /** The id of the screen's On/Off button in the vanilla menu-button click. */
    public static final int SWITCH_BUTTON_ID = 0;
    /** The height of the bolt meter in rows (its sprites are 16 × 16). */
    public static final int BOLT_ROWS = 16;

    /** The fuel slot sits in the T2b housing's baked slot frame. */
    private static final List<FuelSlot> BASIC_FUEL_SLOTS = List.of(new FuelSlot(8, 47));
    private static final int PLAYER_INVENTORY_X = 8;
    private static final int PLAYER_INVENTORY_Y = 84;
    private static final int HALF_BITS = 16;
    private static final int LOW_HALF = 0xFFFF;
    /** Ticks that each pulse frame shows: 8 steps of 5 ticks make a 2 s cycle. */
    private static final int PULSE_STEP_TICKS = 5;
    /** The pulse frames in play order: up to the peak and back (the concept's order). */
    private static final int[] PULSE_ORDER = {0, 1, 2, 3, 4, 3, 2, 1};
    private static final int PER_MILLE_FULL = 1000;

    private final Container container;
    private final ContainerData data;
    private final int fuelSlotCount;

    /**
     * The top left of a fuel slot in the menu.
     *
     * @implSpec The list index gives the corresponding fuel container slot.
     * @param x horizontal position in pixels
     * @param y vertical position in pixels
     */
    protected record FuelSlot(int x, int y) {
        /** Lets menu subclasses in other packages supply their own slot positions. */
        public FuelSlot {
        }
    }

    /** Makes the client's menu, with an empty container and data that the server fills. */
    public GeneratorMenu(int containerId, Inventory playerInventory) {
        this(
                containerId,
                playerInventory,
                new SimpleContainer(BASIC_FUEL_SLOTS.size()),
                new SimpleContainerData(DATA_SLOT_COUNT));
    }

    /**
     * Makes the menu of a generator.
     *
     * @param containerId     the menu's container id
     * @param playerInventory the player's inventory
     * @param container       the generator's fuel slot
     * @param data            the generator's {@link #DATA_SLOT_COUNT} data slots
     */
    public GeneratorMenu(int containerId, Inventory playerInventory, Container container, ContainerData data) {
        this(MenuTypeInit.GENERATOR_MENU.get(), containerId, playerInventory, container, data,
                BASIC_FUEL_SLOTS, PLAYER_INVENTORY_Y, VALUE_COUNT);
    }

    /**
     * Creates a generator menu with the given fuel slots and player inventory origin.
     *
     * @implSpec Adds the fuel slots in list order, then the standard inventory and hotbar.
     *     Each menu value uses two data slots.
     * @throws IllegalArgumentException if there are no fuel slots or too few slots or data
     */
    protected GeneratorMenu(MenuType<?> type, int containerId, Inventory playerInventory,
            Container container, ContainerData data, List<FuelSlot> fuelSlots,
            int playerInventoryY, int valueCount) {
        super(type, containerId);
        if (fuelSlots.isEmpty()) {
            throw new IllegalArgumentException("A generator menu needs a fuel slot");
        }
        this.fuelSlotCount = fuelSlots.size();
        checkContainerSize(container, this.fuelSlotCount);
        checkContainerDataCount(data, valueCount * 2);
        this.container = container;
        Level level = playerInventory.player.level();
        for (int slot = 0; slot < this.fuelSlotCount; slot++) {
            addFuelSlot(container, level, slot, fuelSlots.get(slot));
        }
        addStandardInventorySlots(playerInventory, PLAYER_INVENTORY_X, playerInventoryY);
        this.data = data;
        this.addDataSlots(data);
    }

    /**
     * Returns a value of the generator, as the server last sent it on the client.
     *
     * @param index a value index, {@link #STORED_ENERGY} to {@link #CREATIVE}
     * @return the value
     */
    public int value(int index) {
        int low = lowDataSlot(index);
        return joinDataSlots(this.data.get(low), this.data.get(low + 1));
    }

    /**
     * Switches the generator on the server when {@code id} is {@link #SWITCH_BUTTON_ID} and the
     * menu is still valid for the player; any other id, or a menu that is no longer valid,
     * changes nothing.
     *
     * @return true when the click switched the generator
     */
    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id != SWITCH_BUTTON_ID || !stillValid(player)) {
            return false;
        }
        setData(lowDataSlot(SWITCHED_ON), value(SWITCHED_ON) == 0 ? 1 : 0);
        return true;
    }

    /**
     * Returns the first of the two data slots of a value; the second holds its high 16 bits.
     *
     * @param index a value index
     * @return the data slot of the value's low 16 bits
     */
    public static int lowDataSlot(int index) {
        return index * 2;
    }

    /**
     * Returns what a data slot holds of a value: the low 16 bits for the value's first (even)
     * slot, the high 16 bits for its second (odd) slot.
     *
     * @param value the whole value
     * @param slot  the data slot
     * @return the part of the value that the slot sends
     */
    public static int dataSlotPart(int value, int slot) {
        return (slot & 1) == 0 ? value & LOW_HALF : value >>> HALF_BITS;
    }

    /**
     * Joins the two data slots of a value again, also after each one crossed the network as a
     * signed 16-bit number.
     *
     * @param low  the first data slot: the low 16 bits
     * @param high the second data slot: the high 16 bits
     * @return the whole value
     */
    public static int joinDataSlots(int low, int high) {
        return (high << HALF_BITS) | (low & LOW_HALF);
    }

    /** What the bolt meter shows. */
    public enum BoltLook {
        /** The green bolt that pulses, lit from the bottom by the output. */
        LIT,
        /** The grey bolt with a slash: switched off, or no fuel burns. */
        OFF,
        /** The red bolt: an overload tripped the generator. */
        OVERLOAD
    }

    /**
     * Returns what the bolt meter shows: {@link BoltLook#OFF} while the generator is switched off
     * (also while it is tripped, as the state chip says "Off"); else {@link BoltLook#OVERLOAD}
     * while it is tripped; else {@link BoltLook#LIT} while fuel burns, or {@link BoltLook#OFF}.
     *
     * @param switchedOn whether the player has the generator switched on
     * @param tripped    whether an overload has tripped it
     * @param burning    whether fuel burns
     * @return the look
     */
    public static BoltLook boltLook(boolean switchedOn, boolean tripped, boolean burning) {
        if (!switchedOn) {
            return BoltLook.OFF;
        }
        if (tripped) {
            return BoltLook.OVERLOAD;
        }
        return burning ? BoltLook.LIT : BoltLook.OFF;
    }

    /**
     * Returns the lit rows of the bolt, from the bottom: the output, the network's demand up to
     * its supply, over the supply, in whole rows of {@link #BOLT_ROWS} (rounded). With one
     * generator the supply is its rated output, 200 FE per tick by default.
     *
     * @param demandFePerTick the network's rated demand
     * @param supplyFePerTick the network's supply
     * @return 0 to {@link #BOLT_ROWS}; 0 with no demand or no supply
     */
    public static int boltLitRows(int demandFePerTick, int supplyFePerTick) {
        if (demandFePerTick <= 0 || supplyFePerTick <= 0) {
            return 0;
        }
        long output = Math.min(demandFePerTick, supplyFePerTick);
        return (int) ((2L * BOLT_ROWS * output + supplyFePerTick) / (2L * supplyFePerTick));
    }

    /**
     * Returns the pulse frame of the lit bolt at a game time: frames 0 (dim) to 4 (peak) and
     * back, 5 ticks each, so one pulse takes 2 s.
     *
     * @param gameTime the client level's game time
     * @return the frame, 0 to 4
     */
    public static int pulseFrame(long gameTime) {
        long step = Math.floorMod(gameTime / PULSE_STEP_TICKS, (long) PULSE_ORDER.length);
        return PULSE_ORDER[(int) step];
    }

    /**
     * Returns the stored energy in per-mille of the buffer, for the green bar.
     *
     * @param storedFe   the stored energy
     * @param capacityFe the buffer size
     * @return 0 to 1000; 0 for a buffer of no size
     */
    public static int energyPerMille(int storedFe, int capacityFe) {
        if (storedFe <= 0 || capacityFe <= 0) {
            return 0;
        }
        return (int) Math.min(PER_MILLE_FULL, (long) storedFe * PER_MILLE_FULL / capacityFe);
    }

    /**
     * Returns the load marker's place on the load scale: the network's demand over its supply,
     * rounded down, in pixels from the scale's start. A demand above the supply, also a demand
     * with no supply, puts the marker at the scale's end, where the load text gives the number.
     *
     * @param demandFePerTick the network's rated demand
     * @param supplyFePerTick the network's supply
     * @param scalePixels     the length of the scale
     * @return 0 to {@code scalePixels}
     */
    public static int loadMarkerOffset(int demandFePerTick, int supplyFePerTick,
            int scalePixels) {
        if (demandFePerTick <= 0) {
            return 0;
        }
        if (demandFePerTick >= supplyFePerTick) {
            return scalePixels;
        }
        return (int) ((long) demandFePerTick * scalePixels / supplyFePerTick);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }

        ItemStack stack = slot.getItem();
        int end = this.fuelSlotCount + Inventory.INVENTORY_SIZE;
        int hotbar = end - Inventory.SELECTION_SIZE;
        boolean moved;
        if (index < this.fuelSlotCount) {
            moved = moveItemStackTo(stack, hotbar, end, false)
                    || moveItemStackTo(stack, this.fuelSlotCount, hotbar, false);
        } else {
            moved = this.slots.get(0).mayPlace(stack)
                    && moveItemStackTo(stack, 0, this.fuelSlotCount, false);
            if (!moved) {
                moved = index < hotbar ? moveItemStackTo(stack, hotbar, end, false)
                        : moveItemStackTo(stack, this.fuelSlotCount, hotbar, false);
            }
        }
        if (!moved) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        slot.onTake(player, stack);
        // A nonempty result makes vanilla retry with the remainder in a different range.
        return ItemStack.EMPTY;
    }

    /**
     * Returns the generator's own check on the server: the menu closes when the generator is gone
     * or the player is out of the vanilla container reach. The client's container always holds.
     */
    @Override
    public boolean stillValid(Player pPlayer) {
        return this.container.stillValid(pPlayer);
    }

    /** Adds one slot that accepts furnace fuel. */
    private void addFuelSlot(Container container, Level level, int index, FuelSlot place) {
        this.addSlot(new Slot(container, index, place.x(), place.y()) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return level.fuelValues().isFuel(stack);
            }
        });
    }
}
