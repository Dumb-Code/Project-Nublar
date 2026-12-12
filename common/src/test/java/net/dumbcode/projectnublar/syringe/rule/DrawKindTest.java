package net.dumbcode.projectnublar.syringe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class DrawKindTest {
    @Test
    void onlyVanillaMobsCanBeDrawnFrom() {
        assertEquals(DrawKind.NONE, DrawKind.of(false, false, false));
        assertEquals(DrawKind.NONE, DrawKind.of(false, false, true));
        assertEquals(DrawKind.NONE, DrawKind.of(false, true, false));
        assertEquals(DrawKind.NONE, DrawKind.of(false, true, true));
    }

    @Test
    void anEmbryoDonorInLoveGivesAnEmbryoRegardlessOfDna() {
        assertEquals(DrawKind.EMBRYO, DrawKind.of(true, true, false));
        assertEquals(DrawKind.EMBRYO, DrawKind.of(true, true, true));
    }

    @Test
    void aDnaDonorGivesDna() {
        assertEquals(DrawKind.DNA, DrawKind.of(true, false, true));
    }

    @Test
    void aVanillaMobWithoutADonorRowGivesNothing() {
        assertEquals(DrawKind.NONE, DrawKind.of(true, false, false));
    }
}
