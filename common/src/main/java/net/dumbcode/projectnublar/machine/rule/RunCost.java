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
     * whole FE, a half up. At the base tier (the tier time is the base time and the factor is 1.0)
     * it is the base draw.
     *
     * <p>Before it rounds, the draw snaps to the nearest millionth of an FE, so that double error
     * cannot pull an exact half down (20 × 2.5 × 1.15 is 57.49999999999999 as a double, and the
     * spec table says 58). So any draw within 5 × 10<sup>-7</sup> FE below a half also rounds up:
     * a factor of 1.14999999 gives 58 there too.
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
        // Snap to millionths first (see the Javadoc): this also rounds up a draw that is up to
        // 5e-7 FE below a half, not only a true half.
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
