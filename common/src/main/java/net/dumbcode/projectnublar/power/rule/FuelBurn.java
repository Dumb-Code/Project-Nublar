package net.dumbcode.projectnublar.power.rule;

/**
 * The fuel burn rule of a generator. One value, the energy per fuel tick ({@code
 * power.basic_output_fe_per_tick}), sets both the output while fuel burns and the energy that one
 * fuel item gives over its vanilla burn time.
 */
public final class FuelBurn {

    private FuelBurn() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns the energy that a burn of {@code burnTicks} gives.
     *
     * @param burnTicks the burn time in ticks, at least 0; one coal burns 1,600 ticks
     * @param energyPerFuelTick the energy of one fuel tick in FE, at least 0
     * @return the energy in FE
     * @throws IllegalArgumentException if a value is below 0
     */
    public static long energyFor(int burnTicks, int energyPerFuelTick) {
        if (burnTicks < 0 || energyPerFuelTick < 0) {
            throw new IllegalArgumentException(
                    "burn of "
                            + burnTicks
                            + " ticks at "
                            + energyPerFuelTick
                            + " FE per tick: a value is below 0");
        }
        return (long) burnTicks * energyPerFuelTick;
    }

    /**
     * Returns the burn time left after {@code elapsedTicks} of game time passed, for the catch-up
     * burn when a generator's chunk loads again. A negative elapsed time (a game clock that went
     * back) burns nothing.
     *
     * @param burnTicksLeft the burn time left before, at least 0
     * @param elapsedTicks the game time that passed
     * @return the burn time left, never below 0
     * @throws IllegalArgumentException if {@code burnTicksLeft} is below 0
     */
    public static int burnTicksLeftAfter(int burnTicksLeft, long elapsedTicks) {
        if (burnTicksLeft < 0) {
            throw new IllegalArgumentException(
                    "burn time left " + burnTicksLeft + " ticks is below 0");
        }
        if (elapsedTicks <= 0L) {
            return burnTicksLeft;
        }
        return (int) Math.max(0L, burnTicksLeft - elapsedTicks);
    }
}
