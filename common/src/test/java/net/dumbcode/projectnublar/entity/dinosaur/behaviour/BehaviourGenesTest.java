package net.dumbcode.projectnublar.entity.dinosaur.behaviour;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.CloneVariation;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.GeneFactors;
import net.dumbcode.projectnublar.api.dinosaur.MassRules;
import net.dumbcode.projectnublar.api.dinosaur.RiskBehaviour;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.config.EditGates;
import net.dumbcode.projectnublar.config.RiskCoefficients;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.GeneTuning.Percents;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.GeneTuning.Spreads;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** What the genes of a dinosaur make of its behaviour, with the worked numbers of the plan. */
class BehaviourGenesTest {
    private static final double TOLERANCE = 1e-9;
    private static final double THIRD = 1.0 / 3.0;

    /** The defaults of the server file. */
    private static final Spreads SPREADS =
            new Spreads(THIRD, 0.15, 15, 0.25, 0.5, THIRD, THIRD, THIRD);

    private static final Spreads NO_SPREAD = new Spreads(0, 0, 0, 0, 0, 0, 0, 0);
    private static final double TURN_SPREAD = 0.3;

    /** The bases of an animal whose genes are at 0. */
    private static final double WARNING_TICKS = 300;

    private static final double NOTICE_BLOCKS = 16;
    private static final double STRESS_THRESHOLD = 50;
    private static final double DROWSY_CHANCE = 1.0 / 30;
    private static final double RETREAT_RATIO = 2;
    private static final double TURN_DEGREES = 10;

    /** The clone draws of a stat: none, the lowest and the highest. */
    private static final List<Double> DRAWS = List.of(1.0, 0.92, 1.08);

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void wolfDnaAtFullEffectGivesARaptorPack5To11() {
        assertEquals(5, BehaviourGenes.groupSize(3, 75));
        assertEquals(11, BehaviourGenes.groupSize(6, 75));
        assertEquals(1, BehaviourGenes.groupSize(3, -100));
    }

    @Test
    void intelligence7GivesASearchFactorOf110() {
        assertEquals(1.10, BehaviourGenes.searchFactor(7, 0.75, 0.05), TOLERANCE);
    }

    @Test
    void aSearchFactorOf110ShortensARetryDelayOf220To200() {
        assertEquals(200, BehaviourGenes.retryDelayTicks(220, 1.10), TOLERANCE);
    }

    @Test
    void aFailedTargetOf600TicksLasts810AtIntelligence7() {
        assertEquals(810, BehaviourGenes.failedTargetTicks(600, 7, 0.05), TOLERANCE);
    }

    /** The rating of a Velociraptor is 6 to 8, and it has hyper intelligence from hatch. */
    @Test
    void anUneditedRaptorReads805AndADilophosaurus3() {
        for (double draw : DRAWS) {
            GeneFactors factors = factorsOf("intelligence", draw, RiskBehaviour.NONE);
            Genes.Gene gene = gene("intelligence");
            assertEquals(draw, factors.factor(gene), TOLERANCE);

            double percent = factors.percent(gene);
            assertEquals(8.05, BehaviourGenes.intelligence(6, 8, percent, true), TOLERANCE);
            assertEquals(3, BehaviourGenes.intelligence(2, 4, percent, false), TOLERANCE);
        }
    }

    @Test
    void anEditedHyperDilophosaurusReads345AndAShiftOf015() {
        assertEquals(3.45, BehaviourGenes.intelligence(2, 4, 0, true), TOLERANCE);
        assertEquals(0.15, BehaviourGenes.intelligenceShift(0, true), TOLERANCE);
    }

    @Test
    void anInnateHyperRaptorHasAShiftOfZero() {
        assertEquals(0, BehaviourGenes.intelligenceShift(0, false), TOLERANCE);
        assertEquals(0.5, BehaviourGenes.intelligenceShift(50, false), TOLERANCE);
    }

    @Test
    void spotsChangeAt4AndAt7() {
        assertEquals(1, BehaviourGenes.rememberedSpots(3.99));
        assertEquals(2, BehaviourGenes.rememberedSpots(4));
        assertEquals(2, BehaviourGenes.rememberedSpots(6.99));
        assertEquals(3, BehaviourGenes.rememberedSpots(7));
    }

    @Test
    void atGeneZeroEachOfTheSixEffectsReturnsItsBase() {
        assertEachEffectIsItsBase(tuning(0, 0, 0, 0, SPREADS), TURN_SPREAD);
    }

    @Test
    void stressTolerance12OnAThresholdOf50Gives52() {
        double offset = tuning(0, 12, 0, 0, SPREADS).stressThresholdOffset();

        assertEquals(52, STRESS_THRESHOLD + offset, 0);
    }

    @Test
    void theDrowsyChanceAtPlusAndMinus100Is1In24And1In40() {
        double high = tuning(0, 100, 0, 0, SPREADS).drowsyFactor();
        double low = tuning(0, -100, 0, 0, SPREADS).drowsyFactor();

        assertEquals(1.0 / 24, DROWSY_CHANCE * high, TOLERANCE);
        assertEquals(1.0 / 40, DROWSY_CHANCE * low, TOLERANCE);
    }

    /** With the default spreads the same genes change each value. */
    @Test
    void withEverySpreadAtZeroPlusAndMinus100GiveTheBase() {
        for (double percent : new double[] {100, -100}) {
            assertEachEffectIsItsBase(tuning(percent, percent, percent, percent, NO_SPREAD), 0);
        }

        GeneTuning high = tuning(100, 100, 100, 100, SPREADS);
        assertEquals(200, WARNING_TICKS * high.warningCooldownFactor(), TOLERANCE);
        assertEquals(18.4, NOTICE_BLOCKS * high.noticeRangeFactor(), TOLERANCE);
        assertEquals(65, STRESS_THRESHOLD + high.stressThresholdOffset(), TOLERANCE);
        assertEquals(2.5, RETREAT_RATIO + high.retreatRatioOffset(), TOLERANCE);
        assertEquals(13, turnDegrees(high, TURN_SPREAD), TOLERANCE);
        GeneTuning low = tuning(-100, -100, -100, -100, SPREADS);
        assertEquals(400, WARNING_TICKS * low.warningCooldownFactor(), TOLERANCE);
        assertEquals(13.6, NOTICE_BLOCKS * low.noticeRangeFactor(), TOLERANCE);
        assertEquals(35, STRESS_THRESHOLD + low.stressThresholdOffset(), TOLERANCE);
        assertEquals(1.5, RETREAT_RATIO + low.retreatRatioOffset(), TOLERANCE);
        assertEquals(7, turnDegrees(low, TURN_SPREAD), TOLERANCE);
    }

    @Test
    void aPercentOf150IsHeldToU1() {
        assertEquals(1, BehaviourGenes.u(150), 0);
        assertEquals(-1, BehaviourGenes.u(-150), 0);
        assertEquals(0.5, BehaviourGenes.u(50), TOLERANCE);
    }

    @Test
    void moreAggressiveAdds30ToTheTemperamentInputAndNothingToTheHuntShift() {
        GeneFactors factors = factorsOf("aggression", 1, RiskBehaviour.MORE_AGGRESSIVE);
        double percent = factors.percent(gene("aggression"));
        int added = RiskCoefficients.DEFAULTS.aggressionPercent();

        assertEquals(30, BehaviourGenes.aggressionPercent(percent, true, added), TOLERANCE);
        assertEquals(0, BehaviourGenes.aggressionPercent(percent, false, added), TOLERANCE);
        double huntPercent = factors.huntPercent(gene("aggression"));
        assertEquals(0, BehaviourGenes.aggressionShift(huntPercent), TOLERANCE);
        assertEquals(0.3, BehaviourGenes.aggressionShift(30), TOLERANCE);
    }

    @Test
    void energyPlus100StandsAThirdShorterAndWalksAThirdLonger() {
        GeneTuning tuning = tuning(0, 0, 100, 0, SPREADS);

        assertEquals(2.0 / 3, tuning.standFactor(), TOLERANCE);
        assertEquals(4.0 / 3, tuning.walkFactor(), TOLERANCE);
    }

    /** Without the limits the two would be 0.44 and 2.37. */
    @Test
    void theStandFactorIsHeldToHalfAndDouble() {
        assertEquals(0.5, tuning(100, 0, 100, 0, SPREADS).standFactor(), 0);
        assertEquals(2, tuning(-100, 100, -100, 0, SPREADS).standFactor(), 0);
    }

    @Test
    void noFunctionOfBehaviourGenesTakesAGenomeOrAGeneFactors() {
        List<Method> functions =
                Arrays.stream(BehaviourGenes.class.getDeclaredMethods())
                        .filter(method -> !method.isSynthetic())
                        .toList();

        assertFalse(functions.isEmpty());
        for (Method function : functions) {
            for (Class<?> type : function.getParameterTypes()) {
                assertTrue(type.isPrimitive(), function + " takes a " + type);
            }
        }
    }

    private static void assertEachEffectIsItsBase(GeneTuning tuning, double turnSpread) {
        assertEquals(WARNING_TICKS, WARNING_TICKS * tuning.warningCooldownFactor(), 0);
        assertEquals(NOTICE_BLOCKS, NOTICE_BLOCKS * tuning.noticeRangeFactor(), 0);
        assertEquals(STRESS_THRESHOLD, STRESS_THRESHOLD + tuning.stressThresholdOffset(), 0);
        assertEquals(DROWSY_CHANCE, DROWSY_CHANCE * tuning.drowsyFactor(), 0);
        assertEquals(RETREAT_RATIO, RETREAT_RATIO + tuning.retreatRatioOffset(), 0);
        assertEquals(TURN_DEGREES, turnDegrees(tuning, turnSpread), 0);
    }

    /** The turn rate of an adult. */
    private static double turnDegrees(GeneTuning tuning, double spread) {
        return MassRules.maxTurn(
                TURN_DEGREES, 2 * TURN_DEGREES, 1, tuning.agilityPercent(), spread);
    }

    private static GeneTuning tuning(
            double aggression,
            double stressTolerance,
            double energy,
            double agility,
            Spreads spreads) {
        return GeneTuning.of(
                0, new Percents(aggression, stressTolerance, energy, agility, 0), spreads, 5);
    }

    /** The gene factors of an animal with no edit, with one clone draw and a risk behaviour. */
    private static GeneFactors factorsOf(String gene, double draw, RiskBehaviour behaviour) {
        CloneVariation variation =
                new CloneVariation(
                        Map.of(gene(gene), draw),
                        1,
                        Optional.empty(),
                        behaviour,
                        Map.of(),
                        Map.of());
        return GeneFactors.of(
                new DinoData().withVariation(variation),
                GeneTable.loaded(),
                EditGates.DEFAULTS,
                RiskCoefficients.DEFAULTS);
    }

    private static Genes.Gene gene(String name) {
        return Objects.requireNonNull(Genes.byName(name), name);
    }
}
