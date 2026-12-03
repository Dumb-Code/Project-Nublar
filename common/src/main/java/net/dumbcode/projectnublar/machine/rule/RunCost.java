package net.dumbcode.projectnublar.machine.rule;

/**
 * The run-cost rule (D141): an upgrade tier that makes a machine faster also makes each run cost
 * more energy. Only chips and bulbs raise the cost; filters, the Leveling Sensor, containers and
 * tanks cost nothing extra.
 */
public final class RunCost {

    /** The steps per FE that the raw draw snaps to before it rounds, far below any FE step. */
    private static final double SNAP_STEPS_PER_FE = 1_000_000.0;

    private RunCost() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns the energy that a machine draws per working tick at an upgrade tier: the base draw
     * times the speed ({@code baseTimeTicks / tierTimeTicks}) times the run-cost factor, rounded to
     * whole FE, an exact half up. At the base tier (the tier time is the base time and the factor is 1.0) it is the
     * base draw.
     *
     * @param baseDrawFe    the draw at the base tier in FE per tick, at least 0
     * @param baseTimeTicks the run time at the base tier, at least 1
     * @param tierTimeTicks the run time at the current tier, at least 1
     * @param factor        the run-cost factor of the current tier, finite and at least 0; the
     *                      config gives it per tier ({@code NublarConfig.runCostFactor})
     * @return the draw in FE per tick
     * @throws IllegalArgumentException if a value is outside its range, or the draw is above
     *                                  {@link Integer#MAX_VALUE}
     */
    public static int drawFePerTick(int baseDrawFe, int baseTimeTicks, int tierTimeTicks,
            double factor) {
        if (baseDrawFe < 0 || baseTimeTicks < 1 || tierTimeTicks < 1 || !Double.isFinite(factor)
                || factor < 0) {
            throw new IllegalArgumentException(describe(baseDrawFe, baseTimeTicks, tierTimeTicks,
                    factor) + ": a value is outside its range");
        }
        double rawDraw = baseDrawFe * ((double) baseTimeTicks / tierTimeTicks) * factor;
        // Snap to millionths first: a double product such as 20 x 2.5 x 1.15 comes out as
        // 57.49999999999999, and an exact half must round up (57.5 -> 58, the spec table).
        long draw = Math.round(Math.rint(rawDraw * SNAP_STEPS_PER_FE) / SNAP_STEPS_PER_FE);
        if (draw > Integer.MAX_VALUE) {
            throw new IllegalArgumentException(describe(baseDrawFe, baseTimeTicks, tierTimeTicks,
                    factor) + ": the draw " + draw + " FE per tick is above the int range");
        }
        return (int) draw;
    }

    private static String describe(int baseDrawFe, int baseTimeTicks, int tierTimeTicks,
            double factor) {
        return "run cost of base draw " + baseDrawFe + " FE, base time " + baseTimeTicks
                + " ticks, tier time " + tierTimeTicks + " ticks, factor " + factor;
    }
}
