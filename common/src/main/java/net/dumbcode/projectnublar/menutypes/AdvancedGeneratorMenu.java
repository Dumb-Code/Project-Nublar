package net.dumbcode.projectnublar.menutypes;

import java.util.List;
import net.dumbcode.projectnublar.power.rule.BreakerRule.State;
import net.dumbcode.projectnublar.registry.MenuTypeInit;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.level.block.entity.FuelValues;

/**
 * The Advanced Generator's four fuel slots and server-supplied display values. Game thread only.
 */
public final class AdvancedGeneratorMenu extends GeneratorMenu {
    /** A Advanced Generator is never creative, so this value carries the server's fuel factor. */
    public static final int FUEL_MULTIPLIER = GeneratorMenu.CREATIVE;

    /** Whether the network is riding an overload. */
    public static final int OVERLOADED = 10;

    /** Whether the pump has started the engine's delay. */
    public static final int STARTING = 11;

    /** Whether a network trip prevents a stopped generator from draining. */
    public static final int HELD = 12;

    /** Whole seconds to the trip, rounded up while the network rides. */
    public static final int TRIP_SECONDS = 13;

    /** The ten shared positions, three Advanced Generator flags and the trip time. */
    public static final int VALUE_COUNT = 14;

    /** Each value crosses the wire in two signed halves. */
    public static final int DATA_SLOT_COUNT = VALUE_COUNT * 2;

    private static final List<FuelSlot> FUEL_SLOTS =
            List.of(
                    new FuelSlot(8, 21),
                    new FuelSlot(26, 21),
                    new FuelSlot(8, 39),
                    new FuelSlot(26, 39));
    private static final int PLAYER_INVENTORY_Y = 100;

    /** Creates the client menu. The server owns the reach check and fills the slots and data. */
    public AdvancedGeneratorMenu(int containerId, Inventory inventory) {
        this(
                containerId,
                inventory,
                new SimpleContainer(FUEL_SLOTS.size()),
                new SimpleContainerData(DATA_SLOT_COUNT));
    }

    /** Opens the core's fuel inventory with its live data and footprint reach check. */
    public AdvancedGeneratorMenu(
            int containerId, Inventory inventory, Container fuel, ContainerData data) {
        super(
                MenuTypeInit.ADVANCED_GENERATOR_MENU.get(),
                containerId,
                inventory,
                fuel,
                data,
                FUEL_SLOTS,
                PLAYER_INVENTORY_Y,
                VALUE_COUNT);
    }

    /** Returns the server's Advanced Generator fuel multiplier, including on the client. */
    public int fuelMultiplier() {
        return value(FUEL_MULTIPLIER);
    }

    /** Adds queued furnace fuel to the already scaled time left on the lit item. */
    // The stack-aware NeoForge extension is unavailable in common code.
    @SuppressWarnings("deprecation")
    public long fuelTicks(FuelValues fuelValues) {
        long ticks = value(BURN_TICKS_LEFT);
        int factor = fuelMultiplier();
        for (int slot = 0; slot < FUEL_SLOTS.size(); slot++) {
            var stack = getSlot(slot).getItem();
            ticks += (long) fuelValues.burnDuration(stack) * stack.getCount() * factor;
        }
        return ticks;
    }

    /** Shows a ride in red only while burning. At idle the lit bolt has zero green rows. */
    public static BoltLook boltLook(State state, boolean burning, boolean overloaded) {
        return switch (state) {
            case OFF, STARTING -> BoltLook.OFF;
            case TRIPPED -> BoltLook.OVERLOAD;
            case ON -> GeneratorMenu.boltLook(true, burning && overloaded, burning);
        };
    }
}
