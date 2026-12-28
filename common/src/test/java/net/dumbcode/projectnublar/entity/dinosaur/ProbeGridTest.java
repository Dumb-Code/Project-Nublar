package net.dumbcode.projectnublar.entity.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The places at which the stand tests are made, and their cache key. */
class ProbeGridTest {
    private static final double EPSILON = 1.0E-9D;

    @Test
    void probeKeyTellsQuartersApart() {
        assertNotEquals(key(10.0D, 64D, 5D), key(10.25D, 64D, 5D));
        assertNotEquals(key(10.0D, 64D, 5D), key(10.0D, 64D, 5.25D));
    }

    @Test
    void probeKeyIsTheSameInsideOneQuarter() {
        assertEquals(key(10.01D, 64D, 5D), key(10.1D, 64D, 5D));
    }

    @Test
    void probeKeyDependsOnFeetHeightAndBoxSize() {
        assertNotEquals(key(10D, 64D, 5D), key(10D, 64.5D, 5D));
        assertNotEquals(ProbeGrid.probeKey(10D, 64D, 5D, 0), ProbeGrid.probeKey(10D, 64D, 5D, 1));
        // The largest number of a body does not reach into the height.
        assertNotEquals(
                ProbeGrid.probeKey(10D, 64.25D, 5D, 0),
                ProbeGrid.probeKey(10D, 64D, 5D, ProbeGrid.MAX_BODIES - 1));
    }

    /** A Triceratops that grew by a hair has another box than its mates: no shared answer. */
    @Test
    void twoSizesInsideOneQuarterGetTwoNumbers() {
        BodyFit fit = new BodyFit();
        int adult = fit.bodyNumber(1.45F, 2.81F);
        assertNotEquals(adult, fit.bodyNumber(1.4501F, 2.81F));
        assertNotEquals(adult, fit.bodyNumber(1.45F, 2.8101F));
        assertEquals(adult, fit.bodyNumber(1.45F, 2.81F));
    }

    @Test
    void theNumbersOfTheBodiesStayBelowTheLimitOfTheKey() {
        BodyFit fit = new BodyFit();
        for (int size = 1; size <= ProbeGrid.MAX_BODIES + 1; size++) {
            int number = fit.bodyNumber(size, 1F);
            assertTrue(number >= 0 && number < ProbeGrid.MAX_BODIES, number + " for " + size);
        }
    }

    /** With the nearest quarter the feet on a carpet lay in the carpet, so no place was free. */
    @Test
    void theFeetAreRoundedUpToAQuarter() {
        assertEquals(64.25D, ProbeGrid.quantiseFeet(64.0625D), EPSILON);
        assertEquals(64.25D, ProbeGrid.quantiseFeet(64.125D), EPSILON);
        assertEquals(64.5D, ProbeGrid.quantiseFeet(64.5D), EPSILON);
        assertEquals(65D, ProbeGrid.quantiseFeet(64.9375D), EPSILON);
        assertEquals(-3.75D, ProbeGrid.quantiseFeet(-3.9375D), EPSILON);
    }

    /** A body that stepped up stands a hair above the block, from the rounding of its step. */
    @Test
    void feetAHairAboveABlockStayOnIt() {
        assertEquals(64D, ProbeGrid.quantiseFeet(64D), EPSILON);
        assertEquals(64D, ProbeGrid.quantiseFeet(64.000001D), EPSILON);
    }

    @Test
    void nodeCentreIsTheMiddleOfTheColumnsOfTheBody() {
        // A 2-column body stands a whole block past the node, a 1-column body half a block.
        assertEquals(11.0D, ProbeGrid.nodeCentre(10, 1.2D), EPSILON);
        assertEquals(10.5D, ProbeGrid.nodeCentre(10, 0.6D), EPSILON);
        assertEquals(12.0D, ProbeGrid.nodeCentre(10, 3.4D), EPSILON);
        assertEquals(-4.0D, ProbeGrid.nodeCentre(-5, 1.2D), EPSILON);
    }

    /** Vanilla's place for each of these bodies lies half a block farther. */
    @Test
    void aBodyOfWholeBlocksStandsInTheMiddleOfThem() {
        assertEquals(10.5D, ProbeGrid.nodeCentre(10, 1.0D), EPSILON);
        assertEquals(11.0D, ProbeGrid.nodeCentre(10, 2.0D), EPSILON);
        assertEquals(11.5D, ProbeGrid.nodeCentre(10, 3.0D), EPSILON);
        assertEquals(12.0D, ProbeGrid.nodeCentre(10, 3.01D), EPSILON);
    }

    /**
     * A body a little wider than one block does not fit into one, so it needs the place of a body
     * of two. All widths that are not whole have the place that vanilla gives them.
     */
    @Test
    void aWidthThatIsNotWholeHasThePlaceOfVanilla() {
        assertEquals(10.5D, ProbeGrid.nodeCentre(10, 0.9996D), EPSILON);
        assertEquals(11.0D, ProbeGrid.nodeCentre(10, 1.0004D), EPSILON);
        for (int i = 1; i < 3500; i++) {
            float width = i / 1000F + 0.0004F;
            double vanilla = 10 + Math.floor(width + 1.0F) / 2;
            assertEquals(vanilla, ProbeGrid.nodeCentre(10, width), EPSILON, "width " + width);
        }
        // The next float above 1: vanilla's collision still lets it into a gap of 1.
        assertEquals(10.5D, ProbeGrid.nodeCentre(10, Math.nextUp(1F)), EPSILON);
    }

    @Test
    void nodeCentreIsAlreadyOnTheProbeGrid() {
        double wide = ProbeGrid.nodeCentre(7, 1.2D);
        double narrow = ProbeGrid.nodeCentre(7, 0.6D);
        assertEquals(wide, ProbeGrid.quantise(wide), EPSILON);
        assertEquals(narrow, ProbeGrid.quantise(narrow), EPSILON);
    }

    @Test
    void columnFeetRestOnTheNodeCellsOwnShapeFirst() {
        // A carpet (1/16) in the node cell over a full block: the feet are on the carpet.
        assertEquals(10.0625D, ProbeGrid.columnFeet(10, 0.0625D, 1.0D), EPSILON);
        // A top slab in the node cell: the body steps onto it (at most one step up inside the
        // cell).
        assertEquals(11.0D, ProbeGrid.columnFeet(10, 1.0D, 1.0D), EPSILON);
        assertEquals(11.0D, ProbeGrid.columnFeet(10, 1.5D, 1.0D), EPSILON);
    }

    @Test
    void columnFeetRestOnTheRowBelowWhenTheNodeCellIsEmpty() {
        // Vanilla puts the node above a bottom slab (slabs are not pathfindable): feet half a block
        // down.
        assertEquals(9.5D, ProbeGrid.columnFeet(10, 0D, 0.5D), EPSILON);
        assertEquals(10.0D, ProbeGrid.columnFeet(10, 0D, 1.0D), EPSILON);
        // Never above the node floor from the row below (a wall's 1.5 cannot be stepped onto
        // anyway).
        assertEquals(10.0D, ProbeGrid.columnFeet(10, 0D, 1.5D), EPSILON);
    }

    @Test
    void columnFeetIsNaNOverAHole() {
        assertTrue(Double.isNaN(ProbeGrid.columnFeet(10, 0D, 0D)));
    }

    private static long key(double x, double feetY, double z) {
        return ProbeGrid.probeKey(x, feetY, z, 0);
    }
}
