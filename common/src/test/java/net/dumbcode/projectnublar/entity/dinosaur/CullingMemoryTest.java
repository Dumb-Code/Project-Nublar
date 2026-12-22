package net.dumbcode.projectnublar.entity.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;
import org.junit.jupiter.api.Test;

/** The fallback chain of a dinosaur's culling box, its log rule, and the draw distance. */
class CullingMemoryTest {
    private static final AABB VANILLA = new AABB(0, 0, 0, 1, 2, 1);
    private static final AABB VALID = new AABB(-5, 0, -5, 5, 8, 5);
    private static final AABB TOO_LARGE = new AABB(-30, 0, -30, 30, 60, 30);
    private static final AABB NOT_FINITE = new AABB(0, 0, Double.NaN, 1, 1, Double.NaN);

    /** The view scale of the "Entity Distance" option at 100 %. */
    private static final double NORMAL_VIEW = 1;

    private static final double HATCHLING_SIZE = 0.08;

    /**
     * Width, height and vanilla draw distance of each adult hitbox: Tyrannosaurus, Velociraptor,
     * Dilophosaurus, Gallimimus, Triceratops, Brachiosaurus.
     */
    private static final double[][] ADULTS = {
        {1.56, 4.0, 151.9},
        {0.67, 2.1, 73.4},
        {0.94, 3.01, 104.3},
        {1.2, 2.6, 106.7},
        {1.45, 3.0, 125.9},
        {2.37, 12.43, 366.3},
    };

    @Test
    void aCullingBoxMustBeFiniteAndUnder204800Blocks() {
        assertTrue(CullingMemory.fits(18.8, 15.5));
        assertFalse(CullingMemory.fits(60, 60));
        assertFalse(CullingMemory.fits(Double.NaN, 4));
        assertFalse(CullingMemory.fits(4, Double.NaN));
        assertFalse(CullingMemory.fits(Double.POSITIVE_INFINITY, 4));
        assertFalse(CullingMemory.fits(4, Double.POSITIVE_INFINITY));
    }

    @Test
    void anInvalidBoxUsesTheLastValidOneForOneTick() {
        CullingMemory memory = new CullingMemory();

        assertSame(VALID, memory.choose(VALID, VANILLA, 10));
        assertSame(VALID, memory.choose(TOO_LARGE, VANILLA, 11));
        assertSame(VALID, memory.choose(NOT_FINITE, VANILLA, 11));
        assertSame(VANILLA, memory.choose(TOO_LARGE, VANILLA, 12));
    }

    @Test
    void anInvalidBoxWithNoMemoryUsesTheVanillaBox() {
        assertSame(VANILLA, new CullingMemory().choose(TOO_LARGE, VANILLA, 0));
        assertSame(VANILLA, new CullingMemory().choose(NOT_FINITE, VANILLA, 1));
    }

    @Test
    void oneLogLinePerSpeciesPerSync() {
        Identifier velociraptor = Identifier.fromNamespaceAndPath("projectnublar", "velociraptor");
        Identifier triceratops = Identifier.fromNamespaceAndPath("projectnublar", "triceratops");
        CullingMemory.ReportedSpecies reported = new CullingMemory.ReportedSpecies();

        assertTrue(reported.add(velociraptor, 0));
        assertFalse(reported.add(velociraptor, 0));
        assertTrue(reported.add(triceratops, 0));

        assertTrue(reported.add(velociraptor, 1));
        assertFalse(reported.add(velociraptor, 1));
    }

    @Test
    void theDrawDistanceOfEachSpeciesAtHatchAndAdult() {
        for (double[] adult : ADULTS) {
            double size = (2 * adult[0] + adult[1]) / 3;
            assertEquals(adult[2], CullingMemory.drawDistance(size, NORMAL_VIEW), 0.1);

            double hatchling = size * HATCHLING_SIZE;
            assertEquals(48, CullingMemory.drawDistance(hatchling, NORMAL_VIEW), 1e-9);
            assertEquals(120, CullingMemory.drawDistance(hatchling, 2.5), 1e-9);
        }
        assertEquals(64, CullingMemory.drawDistance(Double.NaN, NORMAL_VIEW), 1e-9);
    }
}
