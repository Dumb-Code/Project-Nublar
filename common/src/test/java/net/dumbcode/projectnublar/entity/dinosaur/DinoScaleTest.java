package net.dumbcode.projectnublar.entity.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.dumbcode.projectnublar.TestBootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The drawn size of an animal ({@link Dinosaur#scaleFactor(float, double)}): the species' render
 * offset times the size ratio, the height in use against the species' base height (F2.1). The size
 * ratio holds the size factor of the genome and the growth, so there are no growth stage steps. And
 * the click target of a small animal ({@link Dinosaur#pickRadius}).
 */
class DinoScaleTest {
    private static final float TOLERANCE = 1.0E-6F;

    /** The static calls load {@link Dinosaur}, whose superclasses need vanilla's registries. */
    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void anAdultOfTheBaseHeightHasTheRenderOffset() {
        assertEquals(2.5F, Dinosaur.scaleFactor(2.5F, 1.0), TOLERANCE);
    }

    @Test
    void theDrawnSizeIsTheOffsetTimesTheSizeRatio() {
        // The additive form of 1.20.1 gave 2.5 here (0.5 + 2.0).
        assertEquals(3.0F, Dinosaur.scaleFactor(2.0F, 1.5), TOLERANCE);
    }

    @Test
    void theDrawnSizeOfAHalfHeightAnimalIsHalfTheAdults() {
        assertEquals(0.8F, Dinosaur.scaleFactor(1.6F, 0.5), TOLERANCE);
    }

    @Test
    void aVelociraptorHatchlingIsEightPercentOfTheAdult() {
        assertEquals(0.048F, Dinosaur.scaleFactor(0.6F, 0.08), TOLERANCE);
    }

    @Test
    void theClickTargetIsAtLeastAQuarterBlockWide() {
        assertEquals(0.098F, Dinosaur.pickRadius(0.054F), TOLERANCE);
        assertEquals(0F, Dinosaur.pickRadius(0.25F), TOLERANCE);
        assertEquals(0F, Dinosaur.pickRadius(1.5F), TOLERANCE);
    }
}
