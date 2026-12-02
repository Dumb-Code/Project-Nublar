package net.dumbcode.projectnublar.machine.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Progress as a per-mille fraction, which fits the 16-bit {@code ContainerData} values. */
class MachineProgressTest {

    /** The 30-minute Incubator run, the longest in Beta, is above the 32,767 of a short. */
    @Test
    void aRunOf36000TicksNeverWraps() {
        int runTimeTicks = 36_000;
        int before = 0;
        for (int progressTicks = 0; progressTicks <= runTimeTicks; progressTicks++) {
            int perMille = MachineProgress.perMille(progressTicks, runTimeTicks);
            int ticks = progressTicks;
            int previous = before;
            assertTrue(perMille >= 0 && perMille <= 1000, () -> ticks + " ticks: " + perMille);
            assertTrue(perMille >= previous, () -> ticks + " ticks goes back: " + perMille);
            assertEquals(perMille, (short) perMille, () -> ticks + " ticks: not a short");
            before = perMille;
        }
        assertEquals(1000, MachineProgress.perMille(36_000, 36_000));
        assertEquals(999, MachineProgress.perMille(35_999, 36_000));
    }

    @Test
    void progressOutsideTheRunIsClamped() {
        assertEquals(0, MachineProgress.perMille(-5, 100));
        assertEquals(1000, MachineProgress.perMille(200, 100));
        assertEquals(1000, MachineProgress.perMille(Integer.MAX_VALUE, 1));
    }

    @Test
    void aRunTimeOfZeroThrows() {
        assertThrows(IllegalArgumentException.class, () -> MachineProgress.perMille(0, 0));
        assertThrows(IllegalArgumentException.class, () -> MachineProgress.perMille(5, -1));
    }
}
