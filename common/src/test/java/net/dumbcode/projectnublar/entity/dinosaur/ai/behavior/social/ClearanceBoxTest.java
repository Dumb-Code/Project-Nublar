package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClearanceBoxTest {

    private static final double EPSILON = 1.0E-9D;

    @Test
    void theHerdBoxFollowsTheSizeRatio() {
        assertEquals(0.096D, 1.2D * ClearanceBox.growthScale(0.08D), EPSILON);
        assertEquals(0.6D, 1.2D * ClearanceBox.growthScale(0.5D), EPSILON);
        assertEquals(1.2D, 1.2D * ClearanceBox.growthScale(1D), EPSILON);
        // The model sets this box: 2.24 x 3.83 for an adult, so 1.12 x 1.915 at half size.
        ClearanceBox half = ClearanceBox.of("triceratops", 1D, 1.5D, 0.5D);
        assertEquals(1.25D, half.width(), EPSILON);
        assertEquals(2.25D, half.height(), EPSILON);
    }

    @Test
    void anAnimalWithNoSizeYetCountsAsAdult() {
        assertEquals(1D, ClearanceBox.growthScale(Double.NaN), EPSILON);
    }

    @Test
    void gallimimusBoxIsTheHitboxWidthRoundedUpAndAQuarterTaller() {
        // Playtest 2 fix P8a: no side margin (the hitbox is the physical body), so 1.2 rounds up to 1.25:
        // 0.375 of slack either side in a 2-wide gap, against 0.125 with the old 1.75 box.
        ClearanceBox box = ClearanceBox.of("gallimimus", 1.2D, 2.6D, 1D);
        assertEquals(1.25D, box.width(), EPSILON);
        assertEquals(3.0D, box.height(), EPSILON);
    }

    @Test
    void aModelLargerThanItsHitboxSetsTheBox() {
        ClearanceBox box = ClearanceBox.of("triceratops", 2D, 3D, 1D);
        assertEquals(2.25D, box.width(), EPSILON);
        assertEquals(4.25D, box.height(), EPSILON);
    }

    @Test
    void unknownSpeciesUsesTheHitbox() {
        ClearanceBox box = ClearanceBox.of("unknown", 1D, 1D, 1D);
        assertEquals(1.0D, box.width(), EPSILON);
        assertEquals(1.25D, box.height(), EPSILON);
    }

    @Test
    void sizeGeneNeverRaisesTheBoxTopAboveWhatTheHitboxNeeds() {
        // The hitbox of 2.6 is taller than the Gallimimus model (2.53), so the ratio alone adds nothing.
        assertEquals(3.0D, ClearanceBox.of("gallimimus", 1.2D, 2.6D, 1.1D).height(), EPSILON);
        assertEquals(3.0D, ClearanceBox.of("gallimimus", 1.2D, 2.6D, 2D).height(), EPSILON);
        // The Triceratops model (3.83) is taller than its hitbox (3.0 x ratio): the box keeps the model top
        // of ratio 1 until the hitbox itself is taller (lead decision 5).
        assertEquals(4.25D, ClearanceBox.of("triceratops", 1.45D, 3D, 1D).height(), EPSILON);
        assertEquals(4.25D, ClearanceBox.of("triceratops", 1.5225D, 3.15D, 1.05D).height(), EPSILON);
        assertEquals(4.25D, ClearanceBox.of("triceratops", 1.566D, 3.24D, 1.08D).height(), EPSILON);
        assertEquals(4.25D, ClearanceBox.of("triceratops", 1.8125D, 3.75D, 1.25D).height(), EPSILON);
        assertEquals(4.75D, ClearanceBox.of("triceratops", 2.175D, 4.5D, 1.5D).height(), EPSILON);
        // A ratio below 1 still shrinks the model top, down to the hitbox.
        assertEquals(3.25D, ClearanceBox.of("triceratops", 2D, 3D, 0.5D).height(), EPSILON);
    }

    @Test
    void aLargeAnimalScalesItsModelWidth() {
        // Size ratio 1.5: hitbox 2.175 wide, model 2.24 x 1.5 = 3.36.
        assertEquals(3.5D, ClearanceBox.of("triceratops", 2.175D, 4.5D, 1.5D).width(), EPSILON);
    }

    @Test
    void sizesRoundUpToAQuarter() {
        ClearanceBox box = new ClearanceBox(1.1D, 1.3D);
        assertEquals(1.25D, box.width(), EPSILON);
        assertEquals(1.5D, box.height(), EPSILON);
    }

    @Test
    void probeKeyTellsQuartersApart() {
        ClearanceBox box = new ClearanceBox(2.5D, 3.25D);
        assertNotEquals(box.probeKey(10.0D, 64D, 5D), box.probeKey(10.25D, 64D, 5D));
    }

    @Test
    void probeKeyIsTheSameInsideOneQuarter() {
        ClearanceBox box = new ClearanceBox(2.5D, 3.25D);
        assertEquals(box.probeKey(10.01D, 64D, 5D), box.probeKey(10.1D, 64D, 5D));
    }

    @Test
    void nodeCentreIsWhereVanillaWalksTheBody() {
        // Path.getEntityPosAtNode: node + floor(hitbox width + 1) / 2, so a 2-column body stands a whole
        // block past the node, a 1-column body half a block.
        assertEquals(11.0D, ClearanceBox.nodeCentre(10, 1.2D), EPSILON);
        assertEquals(10.5D, ClearanceBox.nodeCentre(10, 0.6D), EPSILON);
        assertEquals(12.0D, ClearanceBox.nodeCentre(10, 3.4D), EPSILON);
        assertEquals(-4.0D, ClearanceBox.nodeCentre(-5, 1.2D), EPSILON);
    }

    @Test
    void nodeCentreIsAlreadyOnTheProbeGrid() {
        double wide = ClearanceBox.nodeCentre(7, 1.2D);
        double narrow = ClearanceBox.nodeCentre(7, 0.6D);
        assertEquals(wide, ClearanceBox.quantise(wide), EPSILON);
        assertEquals(narrow, ClearanceBox.quantise(narrow), EPSILON);
    }

    @Test
    void columnFeetRestOnTheNodeCellsOwnShapeFirst() {
        // A carpet (1/16) in the node cell over a full block: the feet are on the carpet.
        assertEquals(10.0625D, ClearanceBox.columnFeet(10, 0.0625D, 1.0D), EPSILON);
        // A top slab in the node cell: the body steps onto it (at most one step up inside the cell).
        assertEquals(11.0D, ClearanceBox.columnFeet(10, 1.0D, 1.0D), EPSILON);
        assertEquals(11.0D, ClearanceBox.columnFeet(10, 1.5D, 1.0D), EPSILON);
    }

    @Test
    void columnFeetRestOnTheRowBelowWhenTheNodeCellIsEmpty() {
        // Vanilla puts the node above a bottom slab (slabs are not pathfindable): feet half a block down.
        assertEquals(9.5D, ClearanceBox.columnFeet(10, 0D, 0.5D), EPSILON);
        assertEquals(10.0D, ClearanceBox.columnFeet(10, 0D, 1.0D), EPSILON);
        // Never above the node floor from the row below (a wall's 1.5 cannot be stepped onto anyway).
        assertEquals(10.0D, ClearanceBox.columnFeet(10, 0D, 1.5D), EPSILON);
    }

    @Test
    void columnFeetIsNaNOverAHole() {
        assertTrue(Double.isNaN(ClearanceBox.columnFeet(10, 0D, 0D)));
    }

    @Test
    void probeKeyDependsOnFeetHeightAndBoxSize() {
        ClearanceBox box = new ClearanceBox(2.5D, 3.25D);
        assertNotEquals(box.probeKey(10D, 64D, 5D), box.probeKey(10D, 64.5D, 5D));
        assertNotEquals(box.probeKey(10D, 64D, 5D), new ClearanceBox(2.5D, 3.5D).probeKey(10D, 64D, 5D));
    }
}
