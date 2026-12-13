package net.dumbcode.projectnublar.entity.dinosaur;

import net.dumbcode.projectnublar.TestBootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The size of an animal ({@link Dinosaur#scaleFactor(double, int, float)}): the render scale, which the renderer
 * applies by hand with the scale switch off and the {@code SCALE} attribute holds with it on. An adult is the species
 * offset times the size factor ({@code 1 + SIZE gene / 100}, times the rolled size; F1.5); the growth stages 1 to 3
 * are a quarter, a half and three quarters of that. Before F1.5 an adult was the gene / 100 plus the offset.
 */
class DinoScaleTest {

    /** The static call loads {@link Dinosaur}, whose entity superclasses need vanilla's registries. */
    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void adultIsTheOffsetTimesTheSizeFactor() {
        // The additive form of 1.20.1 gave 2.5 here (0.5 + 2.0).
        assertEquals(3.0F, Dinosaur.scaleFactor(1.5, 4, 2.0F));
    }

    @Test
    void babyIsAQuarterOfAdult() {
        assertEquals(0.375F, Dinosaur.scaleFactor(1.5, 1, 1.0F));
    }

    @Test
    void juvenileIsHalf() {
        assertEquals(0.75F, Dinosaur.scaleFactor(1.5, 2, 1.0F));
    }

    @Test
    void subAdultIsThreeQuarters() {
        assertEquals(1.125F, Dinosaur.scaleFactor(1.5, 3, 1.0F));
    }

    @Test
    void zeroGeneGivesTheSpeciesOffset() {
        assertEquals(2.5F, Dinosaur.scaleFactor(1.0, 4, 2.5F));
    }
}
