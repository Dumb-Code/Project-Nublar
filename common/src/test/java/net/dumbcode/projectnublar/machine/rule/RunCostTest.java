package net.dumbcode.projectnublar.machine.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

/** The run-cost rule: base × (base time ÷ tier time) × factor, rounded to whole FE per tick. */
class RunCostTest {

    @Test
    void baseTierDrawsTheBase() {
        assertEquals(20, RunCost.drawFePerTick(20, 4800, 4800, 1.0));
    }

    /** The Processor's chip times: 3,600, 2,400 and 1,200 ticks from a base of 4,800. */
    @Test
    void chipTiersMatchTheProcessorNumbers() {
        assertEquals(28, RunCost.drawFePerTick(20, 4800, 3600, 1.05));
        assertEquals(44, RunCost.drawFePerTick(20, 4800, 2400, 1.10));
        assertEquals(92, RunCost.drawFePerTick(20, 4800, 1200, 1.15));
    }

    /**
     * The Egg Printer's tier 3 cell of the spec table: 20 × 2.5 × 1.15 is exactly 57.5 and rounds
     * half up to 58, though the plain double product is 57.49999999999999.
     */
    @Test
    void anExactHalfRoundsUp() {
        assertEquals(58, RunCost.drawFePerTick(20, 12_000, 4800, 1.15));
    }

    @Test
    void aRunTimeBelowOneThrows() {
        assertThrows(IllegalArgumentException.class,
                () -> RunCost.drawFePerTick(20, 4800, 0, 1.0));
        assertThrows(IllegalArgumentException.class,
                () -> RunCost.drawFePerTick(20, 0, 4800, 1.0));
    }

    @Test
    void aNegativeDrawOrFactorThrows() {
        assertThrows(IllegalArgumentException.class,
                () -> RunCost.drawFePerTick(-1, 4800, 4800, 1.0));
        assertThrows(IllegalArgumentException.class,
                () -> RunCost.drawFePerTick(20, 4800, 4800, -0.5));
        assertThrows(IllegalArgumentException.class,
                () -> RunCost.drawFePerTick(20, 4800, 4800, Double.NaN));
    }

    @Test
    void aDrawAboveTheIntRangeThrows() {
        assertThrows(IllegalArgumentException.class,
                () -> RunCost.drawFePerTick(Integer.MAX_VALUE, 2, 1, 1.0));
    }
}
