package net.dumbcode.projectnublar.client.sequencer.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class RunRingTest {
    @Test
    void arcStartsAtTopLeftCoversHalfTheNextPixelAndLeavesTheCentrePaper() {
        assertEquals(1, RunRing.arcCoverage(0, 0, 0), 1e-9);
        assertEquals(.5, RunRing.arcCoverage(1, 0, 0), 1e-9);
        assertEquals(0, RunRing.arcCoverage(2, 0, 0), 1e-9);
        assertEquals(0x4DC3E3, RunRing.colour(0, 0, 0));
        assertEquals(0x1F222A, RunRing.colour(1, 1, 0));
        assertEquals(0x203751, RunRing.colour(2, 0, 0));
    }

    @Test
    void arcGrowsClockwiseAndWrapsBackToItsStart() {
        double cycle = 4.0 / 3;
        double sum = 0;
        for (int y = 0; y < 3; y++) {
            for (int x = 0; x < 3; x++) {
                sum += RunRing.arcCoverage(x, y, cycle / 2);
                assertEquals(RunRing.arcCoverage(x, y, 0), RunRing.arcCoverage(x, y, cycle), 1e-9);
            }
        }
        assertEquals(7.5, sum, 1e-9);
        assertEquals(1, RunRing.arcCoverage(0, 1, cycle / 2), 1e-9);
        assertEquals(.5, RunRing.arcCoverage(0, 0, cycle / 2), 1e-9);
    }
}
