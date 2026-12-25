package net.dumbcode.projectnublar.block.entity;

import java.util.Objects;
import java.util.function.IntSupplier;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.FuelValues;

/**
 * The rules of a fuel-burning generator. Suppliers read the loaded common config on demand.
 *
 * @param outputFePerTick FE made per burning tick and offered per tick
 * @param bufferFe storage capacity when the buffer is made
 * @param fuelMultiplier factor applied to furnace burn times
 * @param fuelSlots number of fuel slots, at least one
 * @param sounds edge and loop events
 * @param vanillaSmoke whether the server sends vanilla smoke puffs
 * @param startsOff switch default for a new generator or a save without the switch key
 */
public record GeneratorRules(
        IntSupplier outputFePerTick,
        IntSupplier bufferFe,
        IntSupplier fuelMultiplier,
        int fuelSlots,
        GeneratorSounds.Events sounds,
        boolean vanillaSmoke,
        boolean startsOff) {
    /** The Advanced Generator's two rows of two fuel slots. */
    public static final int FUEL_SLOTS_ADVANCED = 4;

    /** The Basic Generator burns at furnace speed and starts switched on. */
    public static final GeneratorRules BASIC =
            new GeneratorRules(
                    NublarConfig::basicOutputFePerTick,
                    NublarConfig::basicBufferFe,
                    () -> 1,
                    1,
                    GeneratorSounds.BASIC,
                    true,
                    false);

    /** The Advanced Generator starts off and supplies its own smoke on the client. */
    public static final GeneratorRules ADVANCED =
            new GeneratorRules(
                    NublarConfig::advancedOutputFePerTick,
                    NublarConfig::advancedBufferFe,
                    NublarConfig::advancedFuelMultiplier,
                    FUEL_SLOTS_ADVANCED,
                    GeneratorSounds.ADVANCED,
                    false,
                    true);

    /**
     * Checks the rules without reading the config during registration.
     *
     * @throws NullPointerException if a supplier or the sound events are missing
     * @throws IllegalArgumentException if there is no fuel slot
     */
    public GeneratorRules {
        Objects.requireNonNull(outputFePerTick);
        Objects.requireNonNull(bufferFe);
        Objects.requireNonNull(fuelMultiplier);
        Objects.requireNonNull(sounds);
        if (fuelSlots < 1) {
            throw new IllegalArgumentException("Invalid generator fuel slot count " + fuelSlots);
        }
    }

    /** Returns one item's duration, capped to the saved tick counter for very long mod fuels. */
    // NeoForge's stack-aware extension is unavailable in common code.
    @SuppressWarnings("deprecation")
    int burnTicks(FuelValues fuelValues, ItemStack stack) {
        long ticks = (long) fuelValues.burnDuration(stack) * fuelMultiplier.getAsInt();
        return Math.clamp(ticks, 0, Integer.MAX_VALUE);
    }
}
