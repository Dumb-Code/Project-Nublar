package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.OptionalDouble;
import org.junit.jupiter.api.Test;

/** The body formulas with the numbers of the seven species. */
class MassRulesTest {
    private static final double TOLERANCE = 1e-6;
    private static final double SPECIES_TOLERANCE = 1e-3;
    private static final double HATCHLING_RATIO = 0.08;

    @Test
    void halfSizeIsAnEighthOfTheMass() {
        assertEquals(53.125, MassRules.massKg(425, 0.5), TOLERANCE);
    }

    @Test
    void resistanceFollowsTheCappedLogCurve() {
        assertEquals(0.0, resistance(10), TOLERANCE);
        assertEquals(0.400006, resistance(100), TOLERANCE);
        assertEquals(0.800012, resistance(1_000), TOLERANCE);
        assertEquals(1.0, resistance(3_162), TOLERANCE);
        assertEquals(0.0, resistance(0), TOLERANCE);
    }

    @Test
    void theLargestResistanceScalesTheCurve() {
        assertEquals(0.5, MassRules.knockbackResistance(6_940, 10, 3_162, 0.5), TOLERANCE);
    }

    @Test
    void aBodyTenTimesLighterDoesNotPushTheHeavyOne() {
        assertEquals(0.0, MassRules.pushShare(6_940, 11.2), TOLERANCE);
        assertEquals(1.0, MassRules.pushShare(11.2, 6_940), TOLERANCE);
        assertEquals(1.0, MassRules.pushShare(600, 600), TOLERANCE);
        assertEquals(0.264598, MassRules.pushShare(425, 64.8), TOLERANCE);
        assertEquals(1.0, MassRules.pushShare(64.8, 425), TOLERANCE);
        assertEquals(0.271493, MassRules.pushShare(3_820, 600), TOLERANCE);
        assertEquals(0.0, MassRules.pushShare(1_000, 99), TOLERANCE);
        assertEquals(0.181818, MassRules.pushShare(1_000, 100), TOLERANCE);
    }

    @Test
    void theBoxGivesTheMassOfOtherBodies() {
        assertEquals(64.8, MassRules.boxKg(0.6, 1.8), TOLERANCE, "player");
        assertEquals(72.9, MassRules.boxKg(0.9, 0.9), TOLERANCE, "pig");
        assertEquals(11.2, MassRules.boxKg(0.4, 0.7), TOLERANCE, "chicken");
    }

    @Test
    void theSixAdultsAndTheirHatchlings() {
        assertEquals(0.6514, resistance(425), SPECIES_TOLERANCE, "Velociraptor");
        assertEquals(0.6408, resistance(400), SPECIES_TOLERANCE, "Dilophosaurus");
        assertEquals(0.7113, resistance(600), SPECIES_TOLERANCE, "Gallimimus");
        assertEquals(0.9909, resistance(3_000), SPECIES_TOLERANCE, "Parasaurolophus");
        assertEquals(1.0, resistance(3_820), SPECIES_TOLERANCE, "Tyrannosaurus");
        assertEquals(1.0, resistance(6_940), SPECIES_TOLERANCE, "Triceratops");
        assertEquals(1.0, resistance(56_400), SPECIES_TOLERANCE, "Brachiosaurus");

        double velociraptorKg = MassRules.massKg(425, HATCHLING_RATIO);
        assertEquals(0.2176, velociraptorKg, SPECIES_TOLERANCE);
        assertEquals(0.0, resistance(velociraptorKg), SPECIES_TOLERANCE);
        double brachiosaurusKg = MassRules.massKg(56_400, HATCHLING_RATIO);
        assertEquals(28.877, brachiosaurusKg, SPECIES_TOLERANCE);
        assertEquals(0.1842, resistance(brachiosaurusKg), SPECIES_TOLERANCE);
    }

    private static double resistance(double massKg) {
        return MassRules.knockbackResistance(massKg, 10, 3_162, 1.0);
    }

    @Test
    void aTyrannosaurusStaysInsideItsHeightRange() {
        OptionalDouble min = OptionalDouble.of(3.78);
        OptionalDouble max = OptionalDouble.of(6.0);
        assertEquals(3.78, MassRules.adultHeight(4.0, 0.7, min, max), TOLERANCE);
        assertEquals(6.0, MassRules.adultHeight(4.0, 1.9, min, max), TOLERANCE);
        OptionalDouble none = OptionalDouble.empty();
        assertEquals(4.4, MassRules.adultHeight(4.0, 1.1, none, none), TOLERANCE);
    }

    @Test
    void theSizeRatioIsTheHeightAgainstTheBaseHeight() {
        assertEquals(0.5, MassRules.sizeRatio(2.0, 4.0), TOLERANCE);
    }

    @Test
    void theScaleAttributeStopsAtVanillasLimits() {
        assertEquals(0.08, MassRules.scaleAttribute(0.08), TOLERANCE);
        assertEquals(0.0625, MassRules.scaleAttribute(0.048), TOLERANCE);
        assertEquals(0.0625, MassRules.scaleAttribute(0.02), TOLERANCE);
        assertEquals(16.0, MassRules.scaleAttribute(20), TOLERANCE);
    }

    @Test
    void theRestFactorCarriesWhatTheAttributeCannot() {
        assertEquals(1.0, MassRules.restFactor(0.08), TOLERANCE);
        assertEquals(0.768, MassRules.restFactor(0.048), TOLERANCE);
        assertEquals(0.32, MassRules.restFactor(0.02), TOLERANCE);
        assertEquals(1.25, MassRules.restFactor(20), TOLERANCE);
    }

    @Test
    void accelerationFollowsTheSize() {
        assertEquals(20, MassRules.accelerationTicks(20, 1.0));
        assertEquals(10, MassRules.accelerationTicks(20, 0.5));
        assertEquals(2, MassRules.accelerationTicks(20, 0.08));
        assertEquals(13, MassRules.brakingTicks(20));
        assertEquals(7, MassRules.brakingTicks(10));
        assertEquals(2, MassRules.brakingTicks(2));
    }

    @Test
    void theStepHeightFollowsTheBox() {
        assertEquals(1.0, MassRules.stepHeight(2.39), TOLERANCE);
        assertEquals(2.5, MassRules.stepHeight(8.87), TOLERANCE);
        assertEquals(1.0, MassRules.stepHeight(3.0), TOLERANCE);
        assertEquals(3.5, MassRules.stepHeight(12.43), TOLERANCE);
        assertEquals(1.0, MassRules.stepHeight(0.24), TOLERANCE);
    }

    /** The movement boxes of the seven adults, with no step of the species. */
    @Test
    void theStepHeightOfEachMovementBox() {
        assertEquals(1.0, MassRules.stepHeight(3.81), TOLERANCE, "Tyrannosaurus");
        assertEquals(1.0, MassRules.stepHeight(1.53), TOLERANCE, "Velociraptor");
        assertEquals(1.0, MassRules.stepHeight(2.43), TOLERANCE, "Dilophosaurus");
        assertEquals(1.0, MassRules.stepHeight(2.39), TOLERANCE, "Gallimimus");
        assertEquals(1.0, MassRules.stepHeight(2.81), TOLERANCE, "Triceratops");
        assertEquals(1.5, MassRules.stepHeight(5.96), TOLERANCE, "Brachiosaurus");
        assertEquals(1.0, MassRules.stepHeight(3.77), TOLERANCE, "Parasaurolophus");
    }

    @Test
    void theStepOfTheSpeciesFollowsTheSizeRatio() {
        assertEquals(2.5, MassRules.speciesStepHeight(2.5, 1), TOLERANCE);
        assertEquals(2.0, MassRules.speciesStepHeight(2.5, 0.99), TOLERANCE);
        assertEquals(1.0, MassRules.speciesStepHeight(2.5, 0.5), TOLERANCE);
        assertEquals(1.0, MassRules.speciesStepHeight(2.5, 0.08), TOLERANCE);
        assertEquals(3.0, MassRules.speciesStepHeight(2.5, 1.2), TOLERANCE);
    }

    @Test
    void aGroundSpeedShareIsItsSquareRootOnTheAttribute() {
        assertEquals(0.948683, MassRules.attributeFactor(0.9), TOLERANCE);
        assertEquals(0.774597, MassRules.attributeFactor(0.6), TOLERANCE);
        assertEquals(1.0, MassRules.attributeFactor(1), TOLERANCE);
    }

    @Test
    void theSpeedAttributeMovesTheWalkSpeed() {
        assertEquals(0.223473, MassRules.speedAttribute(2.2), TOLERANCE);
        assertEquals(0.228495, MassRules.speedAttribute(2.3), TOLERANCE);
        assertEquals(0.252111, MassRules.speedAttribute(2.8), TOLERANCE);
        assertEquals(0.178269, MassRules.speedAttribute(1.4), TOLERANCE);
        assertEquals(0.171785, MassRules.speedAttribute(1.3), TOLERANCE);
        assertEquals(0.25, MassRules.speedAttribute(2.753304), TOLERANCE);
    }

    @Test
    void theRunModifierIsTheRootOfRunOverWalk() {
        assertEquals(1.718879, MassRules.runModifier(2.2, 6.5), TOLERANCE, "Tyrannosaurus");
        assertEquals(1.846372, MassRules.runModifier(2.2, 7.5), TOLERANCE, "Velociraptor");
        assertEquals(1.655032, MassRules.runModifier(2.3, 6.3), TOLERANCE, "Dilophosaurus");
        assertEquals(1.752549, MassRules.runModifier(2.8, 8.6), TOLERANCE, "Gallimimus");
        assertEquals(1.690309, MassRules.runModifier(1.4, 4.0), TOLERANCE, "Triceratops");
        assertEquals(1.493576, MassRules.runModifier(1.3, 2.9), TOLERANCE, "Brachiosaurus");
        assertEquals(1.825742, MassRules.runModifier(1.8, 6.0), TOLERANCE, "Parasaurolophus");
        assertEquals(1.0, MassRules.runModifier(3, 3), TOLERANCE, "a run as fast as the walk");
    }

    /** The seven adults: the middle of the range from the amble to the run, above today's walk. */
    @Test
    void theMiddleOfTheRangeIsTheStroll() {
        assertStroll(3.82, 2.25, 6.5, 2.2, "Tyrannosaurus");
        assertStroll(1.64, 0.67, 4.0, 1.4, "Triceratops");
        assertStroll(1.46, 0.73, 2.9, 1.3, "Brachiosaurus");
        assertStroll(3.14, 1.15, 8.6, 2.8, "Gallimimus");
        assertStroll(2.94, 1.15, 7.5, 2.2, "Velociraptor");
        assertStroll(3.51, 1.96, 6.3, 2.3, "Dilophosaurus");
        assertStroll(3.46, 2.0, 6.0, 1.8, "Parasaurolophus");
    }

    private static void assertStroll(
            double expected, double amble, double run, double walk, String species) {
        double stroll = MassRules.paceSpeed(amble, run, 0.5);
        assertEquals(expected, stroll, 0.02, species);
        assertTrue(stroll > walk, species + ": " + stroll + " is no faster than its walk");
    }

    @Test
    void evenStepsOfTheWishAreEvenFactors() {
        double[] speeds = {0.5, 1, 2, 4, 8};
        for (int i = 0; i < speeds.length; i++) {
            assertEquals(speeds[i], MassRules.paceSpeed(0.5, 8, i * 0.25), TOLERANCE);
            assertEquals(i * 0.25, MassRules.paceWish(0.5, 8, speeds[i]), TOLERANCE);
        }
        assertEquals(0.5, MassRules.paceSpeed(0.5, 8, -1), TOLERANCE, "never below the amble");
        assertEquals(8, MassRules.paceSpeed(0.5, 8, 2), TOLERANCE, "never above the run");
    }

    /** The ones of the Tyrannosaurus and the Parasaurolophus are below their ambles. */
    @Test
    void theWishOfTodaysWalk() {
        assertEquals(0, MassRules.paceWish(2.0, 6.0, 1.8), TOLERANCE, "Parasaurolophus");
        assertEquals(0, MassRules.paceWish(2.25, 6.5, 2.2), TOLERANCE, "Tyrannosaurus");
        assertWishOfTheWalk(0.41, 0.67, 4.0, 1.4, "Triceratops");
        assertWishOfTheWalk(0.42, 0.73, 2.9, 1.3, "Brachiosaurus");
        assertWishOfTheWalk(0.44, 1.15, 8.6, 2.8, "Gallimimus");
        assertWishOfTheWalk(0.35, 1.15, 7.5, 2.2, "Velociraptor");
        assertWishOfTheWalk(0.14, 1.96, 6.3, 2.3, "Dilophosaurus");
    }

    private static void assertWishOfTheWalk(
            double expected, double amble, double run, double walk, String species) {
        double wish = MassRules.paceWish(amble, run, walk);
        assertEquals(expected, wish, 0.01, species);
        assertEquals(walk, MassRules.paceSpeed(amble, run, wish), TOLERANCE, species);
    }

    /** The half below the middle is as likely as the half above it, whatever their sizes are. */
    @Test
    void aDrawRoundTheMiddleFallsBelowItAsOftenAsAboveIt() {
        assertEquals(0.44, MassRules.drawRoundMiddle(0.44, 0.5, 0.65, 0), TOLERANCE);
        assertEquals(0.47, MassRules.drawRoundMiddle(0.44, 0.5, 0.65, 0.25), TOLERANCE);
        assertEquals(0.5, MassRules.drawRoundMiddle(0.44, 0.5, 0.65, 0.5), TOLERANCE);
        assertEquals(0.575, MassRules.drawRoundMiddle(0.44, 0.5, 0.65, 0.75), TOLERANCE);
        assertEquals(0.65, MassRules.drawRoundMiddle(0.44, 0.5, 0.65, 1), TOLERANCE);
    }

    /** A species file may have a run as fast as its walk, and no pace of its own. */
    @Test
    void aSpeciesWithOneSpeedHasOnePace() {
        assertEquals(0, MassRules.paceWish(3, 3, 3), TOLERANCE);
        assertEquals(3, MassRules.paceSpeed(3, 3, 0.5), TOLERANCE);
    }

    @Test
    void backwardIsAtMost1Point8WAnd2Point6() {
        assertEquals(2.6, MassRules.backSpeed(2.81), TOLERANCE, "Tyrannosaurus");
        assertEquals(1.512, MassRules.backSpeed(0.84), TOLERANCE, "Triceratops");
        assertEquals(1.656, MassRules.backSpeed(0.92), TOLERANCE, "Brachiosaurus");
        assertEquals(2.592, MassRules.backSpeed(1.44), TOLERANCE, "the two small ones");
        assertEquals(2.6, MassRules.backSpeed(2.45), TOLERANCE, "Dilophosaurus");
    }

    @Test
    void onlyTheWalkClipUpTo1Point1WAndOnlyTheRunClipFrom0Point97R() {
        assertMixedBetween(3.1, 6.4, 2.81, 6.64, "Tyrannosaurus");
        assertMixedBetween(0.9, 3.8, 0.84, 3.89, "Triceratops");
        assertMixedBetween(1.0, 1.6, 0.92, 1.62, "Brachiosaurus");
        assertMixedBetween(1.6, 7.4, 1.44, 7.59, "Gallimimus");
        assertMixedBetween(1.6, 4.5, 1.44, 4.64, "Velociraptor");
        assertMixedBetween(2.7, 4.9, 2.45, 5.04, "Dilophosaurus");
        // It runs on two legs, so its run comes out of its walk on two.
        assertMixedBetween(4.25, 8.33, 3.86, 8.59, "Parasaurolophus");
    }

    /** The mix begins at one speed and ends at the other, each within 0.05 blocks per second. */
    private static void assertMixedBetween(
            double from, double to, double walkClipSpeed, double runClipSpeed, String species) {
        double near = 0.05;
        assertEquals(
                0.0, MassRules.runClipShare(from - near, walkClipSpeed, runClipSpeed), species);
        assertTrue(MassRules.runClipShare(from + near, walkClipSpeed, runClipSpeed) > 0, species);
        assertTrue(MassRules.runClipShare(to - near, walkClipSpeed, runClipSpeed) < 1, species);
        assertEquals(1.0, MassRules.runClipShare(to + near, walkClipSpeed, runClipSpeed), species);
    }

    @Test
    void theShareIsSmooth() {
        // With these clips the mix goes from 1.1 to 9.7 blocks per second.
        assertEquals(0.5, MassRules.runClipShare(1.1 + 0.5 * 8.6, 1, 10), TOLERANCE);
        assertEquals(0.15625, MassRules.runClipShare(1.1 + 0.25 * 8.6, 1, 10), TOLERANCE);
    }

    @Test
    void aHatchlingTurnsAtItsOwnRateAndAnAdultAtTheAdultRate() {
        assertEquals(20.0, MassRules.maxTurn(10, 20, 0, 0, 0.3), TOLERANCE);
        assertEquals(15.0, MassRules.maxTurn(10, 20, 0.5, 0, 0.3), TOLERANCE);
        assertEquals(10.0, MassRules.maxTurn(10, 20, 1, 0, 0.3), TOLERANCE);
    }

    @Test
    void agilityMovesTheTurnRateInsideTheSpread() {
        assertEquals(13.0, MassRules.maxTurn(10, 10, 1, 100, 0.3), TOLERANCE);
        assertEquals(7.0, MassRules.maxTurn(10, 10, 1, -100, 0.3), TOLERANCE);
        assertEquals(10.4, MassRules.maxTurn(8, 8, 1, 100, 0.3), TOLERANCE);
        assertEquals(15.6, MassRules.maxTurn(12, 12, 1, 250, 0.3), TOLERANCE);
        assertEquals(26.0, MassRules.maxTurn(10, 20, 0, 100, 0.3), TOLERANCE);
        assertEquals(15.0, MassRules.maxTurn(10, 20, 0.5, 100, 0), TOLERANCE);
    }

    @Test
    void theTurnRateStaysInsideTwoToThirty() {
        assertEquals(30.0, MassRules.maxTurn(10, 30, 0, 100, 0.3), TOLERANCE);
        assertEquals(2.0, MassRules.maxTurn(2, 2, 1, -100, 0.3), TOLERANCE);
    }
}
