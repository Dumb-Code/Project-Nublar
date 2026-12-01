package net.dumbcode.projectnublar.api.fossil;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class FossilYieldTest {
    @Test
    void yieldPerQuality() {
        assertEquals(0.05, FossilYield.fraction(5, false, 1.5), 1e-12);
        assertEquals(0.075, FossilYield.fraction(7.5, false, 1.5), 1e-12);
        assertEquals(0.10, FossilYield.fraction(10, false, 1.5), 1e-12);
        assertEquals(0.30, FossilYield.fraction(30, false, 1.5), 1e-12);
    }

    @Test
    void aSpecialPieceGives1Point5Times() {
        assertEquals(0.45, FossilYield.fraction(30, true, 1.5), 1e-12);
    }
}
