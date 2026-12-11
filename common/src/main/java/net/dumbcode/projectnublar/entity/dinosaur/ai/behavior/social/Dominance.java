package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.GenomeEffects;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.minecraft.util.Mth;

import java.util.UUID;

/**
 * Dominance decides who leads a group and who wins a rank contest (plan B18, decision of 2026-10-06).
 * <p>
 * The value comes from three inputs, each normalised to 0..1:
 * <ul>
 *   <li>age: growth from hatchling (0) to adult (1),</li>
 *   <li>size: the size gene, -100% .. +100%,</li>
 *   <li>aggression: the aggression gene, -100% .. +100%.</li>
 * </ul>
 * Each input counts by its weight in the species file ({@code group.dominance_weights}); the
 * weights sum to 1, so the result is in 0..1. With the shipped weights (age 0.5, size 0.3,
 * aggression 0.2) age carries the most weight: an animal at half growth or less, even with both
 * genes at +100%, at most ties an unedited adult. A nearly grown animal with strong genes can lead.
 */
public final class Dominance {

    /** Age in ticks of a fresh hatchling (vanilla {@code AgeableMob.BABY_START_AGE}). It must agree with B16. */
    private static final float HATCHLING_AGE = -24000F;

    private Dominance() {
    }

    /**
     * The dominance of a living animal. Server side only: the client does not know the real age.
     * The size and aggression inputs are the percents of the animal's gene factors
     * ({@link Dinosaur#geneFactors()}), which hold the rolled variation too.
     */
    public static float of(Dinosaur dinosaur) {
        float growth = 1F - Mth.clamp(dinosaur.getAge() / HATCHLING_AGE, 0F, 1F);
        return compute(dinosaur.getSpeciesData().group().dominanceWeights(), growth,
                GenomeEffects.percentOf(dinosaur.geneFactors().factor(GeneInit.SIZE.get())),
                GenomeEffects.percentOf(dinosaur.geneFactors().factor(GeneInit.AGGRESSION.get())));
    }

    /**
     * The pure rule, kept apart from the entity so a unit test can check it.
     *
     * @param weights        the species' weight of each input
     * @param growth         0 (hatchling) to 1 (adult); values outside are clamped
     * @param sizeGene       size gene in percent, -100 to 100; values outside are clamped
     * @param aggressionGene aggression gene in percent, -100 to 100; values outside are clamped
     */
    static float compute(SpeciesData.DominanceWeights weights, float growth, double sizeGene,
                         double aggressionGene) {
        return (float) (weights.age() * Mth.clamp(growth, 0F, 1F)
                + weights.size() * percentToUnit(sizeGene)
                + weights.aggression() * percentToUnit(aggressionGene));
    }

    /**
     * A total order on animals: higher dominance first, and on a tie the lower UUID.
     * Unedited adults all tie, so without the UUID the winner would depend on the order of joining.
     */
    static boolean outranks(float dominance, UUID id, float otherDominance, UUID otherId) {
        return dominance > otherDominance || (dominance == otherDominance && id.compareTo(otherId) < 0);
    }

    private static double percentToUnit(double percent) {
        return Mth.clamp((percent + 100D) / 200D, 0D, 1D);
    }
}
