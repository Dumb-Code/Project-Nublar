package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The growth fraction, and the size, stats, band and stage that follow from it. */
class GrowthCurveTest {
    private static final double TOLERANCE = 1e-6;
    private static final int TYRANNOSAURUS_DAYS = 45;
    private static final int VELOCIRAPTOR_DAYS = 29;

    @Test
    void aTyrannosaurusIsAQuarterGrownAfter270000Ticks() {
        assertEquals(0.25, GrowthCurve.fraction(270_000, 0, TYRANNOSAURUS_DAYS), TOLERANCE);
        assertEquals(1.0, GrowthCurve.fraction(1_080_000, 0, TYRANNOSAURUS_DAYS), TOLERANCE);
        assertEquals(1.0, GrowthCurve.fraction(2_000_000, 0, TYRANNOSAURUS_DAYS), TOLERANCE);
        assertEquals(0.0, GrowthCurve.fraction(100, 200, TYRANNOSAURUS_DAYS), TOLERANCE);
    }

    @Test
    void twelveThousandTicksGrowAVelociraptorByAboutTwoPercent() {
        assertEquals(0.017241, GrowthCurve.fraction(12_000, 0, VELOCIRAPTOR_DAYS), TOLERANCE);
    }

    @Test
    void aSpeciesWithNoGrowthDaysIsAdultAtBirth() {
        assertEquals(1.0, GrowthCurve.fraction(0, 0, 0), TOLERANCE);
    }

    @Test
    void aGrowthTimeAboveTheIntRangeKeepsItsFraction() {
        // 100,000 days are 2,400,000,000 ticks: more than an int holds.
        assertEquals(0.5, GrowthCurve.fraction(1_200_000_000L, 0, 100_000), TOLERANCE);
    }

    @Test
    void anAgeIsAFractionOfTheGrowthTime() {
        assertEquals(696_000, GrowthCurve.growthTicks(VELOCIRAPTOR_DAYS));
        assertEquals(0, GrowthCurve.growthTicks(-1));
        assertEquals(0.5, GrowthCurve.fractionOfAge(348_000, 696_000), TOLERANCE);
        assertEquals(0.25, GrowthCurve.fractionOfAge(348_000, 1_392_000), TOLERANCE);
        assertEquals(1.0, GrowthCurve.fractionOfAge(0, 0), TOLERANCE);
    }

    @Test
    void healthGoesHalfWayAtAQuarterGrown() {
        assertEquals(0.08, GrowthCurve.healthShare(0, 0.08), TOLERANCE);
        assertEquals(0.54, GrowthCurve.healthShare(0.25, 0.08), TOLERANCE);
        assertEquals(0.730538, GrowthCurve.healthShare(0.5, 0.08), TOLERANCE);
        assertEquals(1.0, GrowthCurve.healthShare(1, 0.08), TOLERANCE);
    }

    @Test
    void attackGrowsInAStraightLine() {
        assertEquals(0.54, GrowthCurve.linearShare(0.5, 0.08), TOLERANCE);
    }

    @Test
    void speedStartsAtSixTenths() {
        assertEquals(0.6, GrowthCurve.linearShare(0, 0.6), TOLERANCE);
        assertEquals(0.8, GrowthCurve.linearShare(0.5, 0.6), TOLERANCE);
    }

    @Test
    void sizeIsEightPercentAtHatchAndThirtyTwoAtTheInfantPoint() {
        assertEquals(0.08, GrowthCurve.sizeShare(0, 0.08, 0.32, 0.25), TOLERANCE);
        assertEquals(0.2, GrowthCurve.sizeShare(0.125, 0.08, 0.32, 0.25), TOLERANCE);
        assertEquals(0.32, GrowthCurve.sizeShare(0.25, 0.08, 0.32, 0.25), TOLERANCE);
        assertEquals(0.546667, GrowthCurve.sizeShare(0.5, 0.08, 0.32, 0.25), TOLERANCE);
        assertEquals(0.66, GrowthCurve.sizeShare(0.625, 0.08, 0.32, 0.25), TOLERANCE);
        assertEquals(1.0, GrowthCurve.sizeShare(1, 0.08, 0.32, 0.25), TOLERANCE);
    }

    @Test
    void anAdultsSizeShareIsExactlyOneForEveryInfantPoint() {
        // sizeMoved compares the last step with the adult height, so no rounding error may stay.
        for (int percent = 5; percent <= 95; percent++) {
            double infantFraction = percent / 100.0;
            for (int share = 1; share <= 99; share++) {
                double infant = share / 100.0;
                assertEquals(1.0, GrowthCurve.sizeShare(1, 0.01, infant, infantFraction), 0.0);
            }
        }
    }

    @Test
    void theBandsAreYoungToHalfAndAdultAboveThreeQuarters() {
        assertTrue(GrowthCurve.isYoung(0.5));
        assertFalse(GrowthCurve.isYoung(0.51));
        assertFalse(GrowthCurve.isAdult(0.75));
        assertTrue(GrowthCurve.isAdult(0.76));
    }

    @Test
    void theStagesFollowTheBands() {
        assertEquals(1, GrowthCurve.stage(0.24));
        assertEquals(2, GrowthCurve.stage(0.25));
        assertEquals(2, GrowthCurve.stage(0.5));
        assertEquals(3, GrowthCurve.stage(0.51));
        assertEquals(3, GrowthCurve.stage(0.75));
        assertEquals(4, GrowthCurve.stage(0.76));
    }

    @Test
    void theSizeMovesByMoreThanOneHundredthOfABlock() {
        assertTrue(GrowthCurve.sizeMoved(Double.NaN, 1, 4));
        assertFalse(GrowthCurve.sizeMoved(1.0, 1.009, 4));
        assertTrue(GrowthCurve.sizeMoved(1.0, 1.011, 4));
    }

    @Test
    void theLastStepToTheAdultHeightAlwaysCounts() {
        assertTrue(GrowthCurve.sizeMoved(3.995, 4.0, 4.0));
        assertFalse(GrowthCurve.sizeMoved(4.0, 4.0, 4.0));
    }

    @Test
    void aNewbornsHealthShareRisesInEightTicks() {
        double fraction = GrowthCurve.fraction(8, 0, TYRANNOSAURUS_DAYS);
        assertEquals(0.082504, GrowthCurve.healthShare(fraction, 0.08), TOLERANCE);
    }

    @Test
    void theStatsMoveInAThousandSteps() {
        assertEquals(0, GrowthCurve.statFraction(0), 0);
        assertEquals(0.25, GrowthCurve.statFraction(0.25), TOLERANCE);
        assertEquals(0.499849, GrowthCurve.statFraction(0.5), TOLERANCE);
        assertEquals(0.998001, GrowthCurve.statFraction(0.9999), TOLERANCE);
        assertEquals(1, GrowthCurve.statFraction(1), 0);
    }

    @Test
    void theVoiceGetsDeeperFromAQuarterToThreeQuartersGrown() {
        assertEquals(1.5, GrowthCurve.voicePitch(0.1), TOLERANCE);
        assertEquals(1.5, GrowthCurve.voicePitch(0.25), TOLERANCE);
        assertEquals(1.25, GrowthCurve.voicePitch(0.5), TOLERANCE);
        assertEquals(1.0, GrowthCurve.voicePitch(0.75), TOLERANCE);
        assertEquals(1.0, GrowthCurve.voicePitch(1), TOLERANCE);
    }

    @Test
    void theStepGetsDeeperAllTheWayFromTwoToOne() {
        assertEquals(2.0, GrowthCurve.stepPitch(0), TOLERANCE);
        assertEquals(1.75, GrowthCurve.stepPitch(0.25), TOLERANCE);
        assertEquals(1.5, GrowthCurve.stepPitch(0.5), TOLERANCE);
        assertEquals(1.25, GrowthCurve.stepPitch(0.75), TOLERANCE);
        assertEquals(1.0, GrowthCurve.stepPitch(1), TOLERANCE);
        for (int step = 1; step <= 1_000; step++) {
            double younger = GrowthCurve.stepPitch((step - 1) / 1_000.0);
            double older = GrowthCurve.stepPitch(step / 1_000.0);
            assertTrue(older < younger, "step " + step + ": " + younger + " to " + older);
        }
    }

    @Test
    void aBirthStampGivesItsFractionBack() {
        long clock = 500_000;
        assertEquals(230_000, GrowthCurve.birthStampFor(clock, 0.25, TYRANNOSAURUS_DAYS));
        for (double fraction : new double[] {0, 0.1, 0.25, 0.3333, 0.5, 0.76, 1}) {
            long birthStamp = GrowthCurve.birthStampFor(clock, fraction, TYRANNOSAURUS_DAYS);
            assertEquals(
                    fraction,
                    GrowthCurve.fraction(clock, birthStamp, TYRANNOSAURUS_DAYS),
                    TOLERANCE);
        }
    }
}
