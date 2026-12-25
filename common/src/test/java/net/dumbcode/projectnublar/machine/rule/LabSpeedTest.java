package net.dumbcode.projectnublar.machine.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** The lab speed changes how fast a run uses energy and how much the buffer can hold. */
class LabSpeedTest {
    @Test
    void aFactorOf1ChangesNothing() {
        assertEquals(4800, LabSpeed.runTicks(4800, 1.0));
        assertEquals(115, LabSpeed.drawFe(115, 1.0));
        assertEquals(1000, LabSpeed.bufferFe(1000, 1.0));
    }

    @Test
    void runTicksAndDrawAt0Point5And1Point5And2() {
        assertEquals(22, LabSpeed.runTicks(11, 0.5));
        assertEquals(58, LabSpeed.drawFe(115, 0.5));
        assertEquals(7, LabSpeed.runTicks(11, 1.5));
        assertEquals(173, LabSpeed.drawFe(115, 1.5));
        assertEquals(6, LabSpeed.runTicks(11, 2.0));
        assertEquals(230, LabSpeed.drawFe(115, 2.0));
        assertEquals(1, LabSpeed.runTicks(1, 10.0));
    }

    @Test
    void aDrawNeverRoundsToZero() {
        assertEquals(1, LabSpeed.drawFe(1, 0.1));
        assertEquals(0, LabSpeed.drawFe(0, 0.1));
        assertEquals(0, LabSpeed.drawFe(0, 10.0));
    }

    @Test
    void theBufferGrowsOnlyAbove1() {
        assertEquals(1000, LabSpeed.bufferFe(1000, 0.1));
        assertEquals(1000, LabSpeed.bufferFe(1000, 0.5));
        assertEquals(126, LabSpeed.bufferFe(101, 1.24));
        assertEquals(10_000, LabSpeed.bufferFe(1000, 10.0));
    }
}
