package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.Test;

/** The pool, the stages and the tint of a carcass. */
class CarcassRulesTest {
    private static final double TOLERANCE = 1.0E-6;
    private static final int DAY = 24_000;
    private static final int PAINTED = 0x808080;

    @Test
    void aBrachiosaurusBoxGivesTenStages() {
        assertEquals(10, CarcassRules.stageCount(3.68, 8.87));
    }

    @Test
    void theOtherBoxes() {
        assertEquals(4, CarcassRules.stageCount(1.56, 4.0));
        assertEquals(2, CarcassRules.stageCount(0.67, 2.1));
        assertEquals(1, CarcassRules.stageCount(0.05, 0.17));
        assertEquals(10, CarcassRules.stageCount(20, 20));
    }

    @Test
    void aShareIsThePoolByTheStages() {
        assertEquals(20, CarcassRules.share(80, 4), TOLERANCE);
        assertEquals(3, CarcassRules.stagesLeft(41, 20));
        assertEquals(0, CarcassRules.stagesLeft(0, 20));
    }

    /** Ten thirds of a point leave a rounding rest in a float, which is no eleventh stage. */
    @Test
    void theRoundingOfSharesLeavesNoStage() {
        float share = CarcassRules.share(100F / 3, 10);
        float pool = 100F / 3;
        for (int left = 10; left > 0; left--) {
            assertEquals(left, CarcassRules.stagesLeft(pool, share));
            pool -= share;
        }
        assertEquals(0, CarcassRules.stagesLeft(Math.abs(pool), share));
    }

    @Test
    void aCarcassWithNoShareHasNoStage() {
        assertEquals(0, CarcassRules.stagesLeft(0, 0));
    }

    @Test
    void aNewbornStillHasAPoolOfOne() {
        assertEquals(1, CarcassRules.startPool(80, 0), TOLERANCE);
        assertEquals(40, CarcassRules.startPool(80, 0.5), TOLERANCE);
    }

    @Test
    void theTintHasFourSteps() {
        assertEquals(0, CarcassRules.tintStep(0, DAY));
        assertEquals(0, CarcassRules.tintStep(5_999, DAY));
        assertEquals(1, CarcassRules.tintStep(6_000, DAY));
        assertEquals(3, CarcassRules.tintStep(23_999, DAY));
        assertEquals(3, CarcassRules.tintStep(30_000, DAY));
    }

    /** A death time after the world's time, as a changed save can hold, is a fresh carcass. */
    @Test
    void aDeathInTheFutureIsFresh() {
        assertEquals(0, CarcassRules.tintStep(-10_000, DAY));
    }

    @Test
    void eachStepIsDarker() {
        assertEquals(1.0, CarcassRules.brightness(0), TOLERANCE);
        assertEquals(0.85, CarcassRules.brightness(1), TOLERANCE);
        assertEquals(0.7, CarcassRules.brightness(2), TOLERANCE);
        assertEquals(0.55, CarcassRules.brightness(3), TOLERANCE);
    }

    @Test
    void aFreshCarcassAndALayerWithNoColourKeepTheirColour() {
        LayerColour colour = LayerColour.of(0xC86432);
        assertSame(colour, CarcassRules.tinted(colour, PAINTED, 0));
        assertSame(LayerColour.UNSET, CarcassRules.tinted(LayerColour.UNSET, PAINTED, 3));
    }

    /** 0xC86432 is 200, 100, 50: times 0.7 it is 140, 70, 35; the opacity stays. */
    @Test
    void aStepDarkensAColourAndTakesSaturation() {
        LayerColour colour = new LayerColour(0xC86432, 100, 70, 100);
        assertEquals(
                new LayerColour(0x8C4623, 60, 70, 100), CarcassRules.tinted(colour, PAINTED, 2));
    }

    /** With a tint strength of 0 the layer shows its paint, 128 grey: times 0.55 it is 70. */
    @Test
    void theShownPaintDarkensToo() {
        LayerColour colour = new LayerColour(0xC86432, 100, 100, 0);
        assertEquals(
                new LayerColour(0x464646, 40, 100, 100), CarcassRules.tinted(colour, PAINTED, 3));
    }
}
