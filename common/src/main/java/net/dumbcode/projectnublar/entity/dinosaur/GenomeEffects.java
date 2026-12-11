package net.dumbcode.projectnublar.entity.dinosaur;

import java.util.Objects;
import net.dumbcode.projectnublar.api.dinosaur.EffectStamp;
import net.dumbcode.projectnublar.api.dinosaur.GeneFactors;
import net.dumbcode.projectnublar.config.EditGates;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.config.RiskCoefficients;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;

/**
 * Turns an animal's genome into its stats: the one rebuild of its derived stats (F1.5). The
 * effective value of a stat is the species base × {@code (1 + gene % ÷ 100)} × the growth factor ×
 * the clone variation ({@link #effective}).
 *
 * <p>{@link #apply} runs on the server on a change only, never per tick: the animal's first server
 * tick, a new genome ({@code Dinosaur.setDinoData}), a data pack reload and a growth stage change.
 * It keeps an {@link EffectStamp} of what it read; with an equal stamp it does no work and writes
 * no attribute, and the animal keeps the same {@link GeneFactors} object. A rebuild always sets a
 * new one. A client builds only the factors, from the synced genome ({@link #refreshFactors}), so
 * its size reads match the server's.
 *
 * <p>This class names no gene type, so the package gains no dependency on {@code api.gene}: the
 * gene work is in {@link GeneFactors} and {@code GeneValues}. Game-thread only.
 */
public final class GenomeEffects {
    /** The species generation before the first data pack load: no record is loaded. */
    private static final int NOT_LOADED = 0;

    /** The growth factor of every stat in F1.5 ({@link #growthFactor}). */
    private static final double NO_GROWTH_CURVE = 1.0;

    private GenomeEffects() {
        throw new AssertionError("No GenomeEffects instances");
    }

    /**
     * Returns a stat's effective value: {@code speciesBase × (1 + genePercent ÷ 100) × growthFactor
     * × variation}, never below 0 ({@link GeneFactors#factorOf}).
     *
     * @param speciesBase the species' value of the stat
     * @param genePercent the gene's percent delta
     * @param growthFactor the growth factor of the stat, 1 for an adult
     * @param variation the stat's rolled variation, 1 for none
     * @return the effective value
     */
    public static double effective(
            double speciesBase, double genePercent, double growthFactor, double variation) {
        return speciesBase * GeneFactors.factorOf(genePercent, variation) * growthFactor;
    }

    /**
     * Server: rebuilds the animal's derived stats from its genome when its stamp changed. It sets
     * the gene factors, maximum health, attack damage, armour and movement speed, each as the
     * effective value, the other species attributes, and the size ({@code Dinosaur.updateScale});
     * health is cut to a lower maximum. Health regeneration has no reader yet: its value is ready
     * in the gene factors.
     *
     * <p>Returns at once, and leaves the stamp unset so the next call tries again, while the
     * species records or the gene table are not loaded. With an equal stamp it writes nothing.
     *
     * @param animal the animal
     * @throws NullPointerException if {@code animal} is null
     * @throws IllegalStateException if the animal is on a client
     */
    public static void apply(Dinosaur animal) {
        Objects.requireNonNull(animal, "animal");
        if (animal.level().isClientSide()) {
            throw new IllegalStateException("GenomeEffects.apply runs on the server only");
        }
        int generation = SpeciesRegistry.generation();
        if (generation == NOT_LOADED) {
            return;
        }
        EffectStamp stamp = stampOf(animal, generation);
        if (!stamp.genesLoaded() || stamp.equals(animal.effectStamp())) {
            return;
        }
        GeneFactors factors = factorsOf(stamp);
        animal.setGenomeEffects(stamp, factors);
        DinoNeedsUtils.applySpeciesAttributes(
                animal, animal.getSpeciesData(), factors, growthFactor());
        animal.updateScale();
    }

    /**
     * Client: rebuilds the animal's gene factors from its synced genome, so that its size and other
     * reads match the server's. Writes no attribute: the server's attributes reach the client by
     * vanilla's sync. Does nothing with an equal stamp or before the gene table loads.
     *
     * @param animal the animal
     */
    static void refreshFactors(Dinosaur animal) {
        EffectStamp stamp = stampOf(animal, SpeciesRegistry.generation());
        if (!stamp.genesLoaded() || stamp.equals(animal.effectStamp())) {
            return;
        }
        animal.setGenomeEffects(stamp, factorsOf(stamp));
    }

    private static EffectStamp stampOf(Dinosaur animal, int generation) {
        return EffectStamp.of(
                generation,
                animal.getDinoData(),
                animal.getGrowthStage(),
                animal.getEntityData().get(Dinosaur.SCALE_MODE));
    }

    /**
     * The factors of the stamp's genome against the stamp's gene table. A broken genome gets {@link
     * GeneFactors#NEUTRAL}, so a bad save cannot stop the tick.
     */
    private static GeneFactors factorsOf(EffectStamp stamp) {
        return GeneFactors.of(stamp.genome(), stamp.genes(), gates(), risk());
    }

    /**
     * The growth factor of each stat: 1 in F1.5. F2.1 owns the growth curve, from a hatchling's
     * value to 1, and sets it here.
     */
    private static double growthFactor() {
        return NO_GROWTH_CURVE;
    }

    /** The server file's edit gates, or their defaults while no server file is loaded. */
    private static EditGates gates() {
        return NublarConfig.SERVER_SPEC.isLoaded()
                ? NublarConfig.editing().gates()
                : EditGates.DEFAULTS;
    }

    /** The server file's risk numbers, or their defaults while no server file is loaded. */
    private static RiskCoefficients risk() {
        return NublarConfig.SERVER_SPEC.isLoaded()
                ? NublarConfig.editing().risk()
                : RiskCoefficients.DEFAULTS;
    }
}
