package net.dumbcode.projectnublar.entity.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.SkinModel;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The drawn size of an animal ({@link Dinosaur#scaleFactor(float, double)}): the render offset of
 * its model times the size ratio, the height in use against the species' base height (F2.1). The
 * size ratio holds the size factor of the genome, the height of the skin set and the growth, so
 * there are no growth stage steps. And the click target of a small animal ({@link
 * Dinosaur#pickRadius}).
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

    /**
     * The animal of the Edit preview. A Velociraptor of a set of 2.31 blocks is 1.1 times as large
     * as one of the base set, which is 2.1 blocks high; its size gene comes on top.
     */
    @Test
    void anAnimalWithNoSizeYetTakesTheHeightOfItsSet() {
        assertEquals(1.1, Dinosaur.ratioBeforeFirstSize(1, 2.31, 2.1), TOLERANCE);
        assertEquals(1.32, Dinosaur.ratioBeforeFirstSize(1.2, 2.31, 2.1), TOLERANCE);
        assertEquals(1.2, Dinosaur.ratioBeforeFirstSize(1.2, 2.1, 2.1), TOLERANCE);
    }

    /**
     * A Velociraptor with a model of 4.2 blocks draws it at half its size. With the scale mode on
     * GeckoLib scales by the attribute, which holds the size ratio, so the renderer scales by the
     * offset of that model alone. Below a sixteenth the attribute stops, and the offset has the
     * rest.
     */
    @Test
    void handScaleUsesTheOffsetOfTheDrawnModelWhileTheScaleModeIsOn() throws IOException {
        SkinModel model = new SkinModel(Constants.modLoc("tall"), 4.2, 8, 4.5);
        SkinState skin = new SkinState();
        skin.onServer(
                ModelHeightsTest.withSet(ModelHeightsTest.species("velociraptor"), "tall", model),
                "tall");
        float offset = skin.ownModel().scaleOffset(2.1F);

        assertEquals(0.5F, Dinosaur.handScale(offset, 1.0), TOLERANCE);
        assertEquals(0.5F, Dinosaur.handScale(offset, 1.1), TOLERANCE);
        assertEquals(0.25F, Dinosaur.handScale(offset, 0.03125), TOLERANCE);
        assertEquals(0.55F, Dinosaur.scaleFactor(offset, 1.1), TOLERANCE);
    }

    @Test
    void theClickTargetIsAtLeastAQuarterBlockWide() {
        assertEquals(0.098F, Dinosaur.pickRadius(0.054F), TOLERANCE);
        assertEquals(0F, Dinosaur.pickRadius(0.25F), TOLERANCE);
        assertEquals(0F, Dinosaur.pickRadius(1.5F), TOLERANCE);
    }
}
