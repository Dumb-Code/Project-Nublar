package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import net.dumbcode.projectnublar.api.dinosaur.SpeciesData.DominanceWeights;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for the pure dominance rule, with the weights of the shipped species files (age
 * 0.5, size 0.3, aggression 0.2) unless a test says otherwise.
 */
class DominanceTest {

    private static final float EPSILON = 1.0E-6F;
    private static final UUID LOW_ID = new UUID(0L, 1L);
    private static final UUID HIGH_ID = new UUID(0L, 2L);
    private static final DominanceWeights WEIGHTS = new DominanceWeights(0.5D, 0.3D, 0.2D);
    /** Weights that put aggression before age: a species file may give its own. */
    private static final DominanceWeights AGGRESSION_FIRST =
            new DominanceWeights(0.2D, 0.3D, 0.5D);

    private static float score(float growth, double sizeGene, double aggressionGene) {
        return Dominance.compute(WEIGHTS, growth, sizeGene, aggressionGene);
    }

    @Test
    void neutralAdultScoresAgeWeightPlusHalfOfEachGene() {
        float expected =
                (float) (WEIGHTS.age() + WEIGHTS.size() / 2D + WEIGHTS.aggression() / 2D);
        assertEquals(expected, score(1F, 0D, 0D), EPSILON);
    }

    @Test
    void weightsSumToOneSoTheRangeIsZeroToOne() {
        assertEquals(0F, score(0F, -100D, -100D), EPSILON);
        assertEquals(1F, score(1F, 100D, 100D), EPSILON);
    }

    @Test
    void outOfRangeInputsAreClamped() {
        assertEquals(score(1F, 100D, 100D), score(2F, 500D, 500D), EPSILON);
        assertEquals(score(0F, -100D, -100D), score(-1F, -500D, -500D), EPSILON);
    }

    @Test
    void halfGrownAnimalAtMostTiesAnUneditedAdult() {
        // Largest and most aggressive possible at half growth:
        // 0.25 + 0.3 + 0.2 = 0.75 = 0.5 + 0.15 + 0.1.
        assertTrue(score(0.5F, 100D, 100D) <= score(1F, 0D, 0D) + EPSILON);
    }

    @Test
    void theGrowthShareIsTheGrowthFraction() {
        // Equal genes: 0.15 + 0.1 from the genes, plus 0.5 x the growth fraction.
        assertEquals(0.25F, score(0F, 0D, 0D), EPSILON);
        assertEquals(0.5F, score(0.5F, 0D, 0D), EPSILON);
        assertEquals(0.75F, score(1F, 0D, 0D), EPSILON);
    }

    @Test
    void largerAndMoreAggressiveWinsBetweenAdults() {
        assertTrue(score(1F, 20D, 0D) > score(1F, 0D, 0D));
        assertTrue(score(1F, 0D, 20D) > score(1F, 0D, 0D));
    }

    @Test
    void otherWeightsChangeTheScore() {
        // An unedited adult: 0.2 + 0.3 / 2 + 0.5 / 2 = 0.6, not the 0.75 of the shipped weights.
        float adult = Dominance.compute(AGGRESSION_FIRST, 1F, 0D, 0D);
        assertEquals(0.6F, adult, EPSILON);
        // Half grown at +100% aggression: 0.1 + 0.15 + 0.5 = 0.75, so it outranks that adult.
        assertTrue(Dominance.compute(AGGRESSION_FIRST, 0.5F, 0D, 100D) > adult);
        assertTrue(score(0.5F, 0D, 100D) < score(1F, 0D, 0D),
                "with the shipped weights the adult still wins");
    }

    @Test
    void higherDominanceOutranksWhateverTheIds() {
        assertTrue(Dominance.outranks(0.8F, HIGH_ID, 0.7F, LOW_ID));
        assertFalse(Dominance.outranks(0.7F, LOW_ID, 0.8F, HIGH_ID));
    }

    @Test
    void tieGoesToTheLowerIdInBothDirections() {
        assertTrue(Dominance.outranks(0.75F, LOW_ID, 0.75F, HIGH_ID));
        assertFalse(Dominance.outranks(0.75F, HIGH_ID, 0.75F, LOW_ID));
    }

    @Test
    void noAnimalOutranksItself() {
        assertFalse(Dominance.outranks(0.75F, LOW_ID, 0.75F, LOW_ID));
    }
}
