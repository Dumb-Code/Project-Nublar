package net.dumbcode.projectnublar.power.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

/**
 * The fuel burn rule: energy per fuel tick, and the burn time that passes while a chunk is away.
 */
class FuelBurnTest {

    /** Vanilla burn time of one coal: 1,600 ticks, 80 s. */
    private static final int COAL_BURN_TICKS = 1_600;

    @Test
    void oneCoalGivesThreeHundredTwentyThousandFe() {
        assertEquals(
                320_000L,
                FuelBurn.energyFor(COAL_BURN_TICKS, PowerBudget.BASIC_GENERATOR_FE_PER_TICK));
    }

    @Test
    void tenMinutesAwayBurnsFiveMinutesOfFuel() {
        assertEquals(0, FuelBurn.burnTicksLeftAfter(6_000, 12_000L));
    }

    @Test
    void aShortAbsenceLeavesTheRest() {
        assertEquals(5_800, FuelBurn.burnTicksLeftAfter(6_000, 200L));
        assertEquals(6_000, FuelBurn.burnTicksLeftAfter(6_000, 0L));
    }

    @Test
    void aClockThatWentBackBurnsNothing() {
        assertEquals(6_000, FuelBurn.burnTicksLeftAfter(6_000, -50L));
    }

    @Test
    void theEnergyDoesNotOverflowAnInt() {
        assertEquals(1_600L * 100_000L, FuelBurn.energyFor(COAL_BURN_TICKS, 100_000));
    }

    @Test
    void aNegativeValueThrows() {
        assertThrows(IllegalArgumentException.class, () -> FuelBurn.energyFor(-1, 200));
        assertThrows(IllegalArgumentException.class, () -> FuelBurn.energyFor(1_600, -1));
        assertThrows(IllegalArgumentException.class, () -> FuelBurn.burnTicksLeftAfter(-1, 10L));
    }
}
