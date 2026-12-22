package net.dumbcode.projectnublar.api.dinosaur;

import java.util.Objects;
import net.dumbcode.projectnublar.api.gene.GeneTable;

/**
 * What an animal's stat rebuild ({@code GenomeEffects.apply}) read: the species data generation,
 * the count of rule loads, the gene table, the genome, the growth fraction and the size mode. An
 * equal stamp means the same stats, so the rebuild does no work and writes no attribute. A data
 * pack reload makes a new generation and a new table; a load of the server config raises the count;
 * a new genome, a growing animal and the first fix of the size mode change the stamp too.
 *
 * <p>Two tables are equal only when they are the same load ({@link GeneTable} never changes); two
 * genomes are equal by {@link DinoData#equals}. The stamp keeps its own copy of the genome, which
 * is a mutable class. Immutable.
 *
 * @param speciesGeneration the generation of the species records ({@code SpeciesRegistry})
 * @param genes the gene table
 * @param genome the genome; the stamp keeps a copy and returns a copy
 * @param growthFraction the growth fraction of the stats, 0 at birth to 1 for an adult: the last
 *     step of {@link GrowthCurve#statFraction}
 * @param ruleLoads the loads of the rules so far ({@code RuleReloads.count()})
 * @param scaleMode whether the {@code SCALE} attribute sets the animal's size
 */
public record EffectStamp(
        int speciesGeneration,
        GeneTable genes,
        DinoData genome,
        double growthFraction,
        int ruleLoads,
        boolean scaleMode) {

    /**
     * Keeps a copy of the genome and checks the table.
     *
     * @throws NullPointerException if {@code genes} or {@code genome} is null
     */
    public EffectStamp {
        genome = Objects.requireNonNull(genome, "genome").copy();
        Objects.requireNonNull(genes, "genes");
    }

    /**
     * Returns the stamp of an animal now, with the gene table that the code of this side reads
     * ({@link GeneTable#current()}).
     *
     * @param speciesGeneration the generation of the species records
     * @param genome the animal's genome
     * @param growthFraction the growth fraction that the animal's stats use
     * @param ruleLoads the loads of the rules so far
     * @param scaleMode the animal's size mode
     * @return the stamp
     * @throws NullPointerException if {@code genome} is null
     */
    public static EffectStamp of(
            int speciesGeneration,
            DinoData genome,
            double growthFraction,
            int ruleLoads,
            boolean scaleMode) {
        return new EffectStamp(
                speciesGeneration,
                GeneTable.current(),
                genome,
                growthFraction,
                ruleLoads,
                scaleMode);
    }

    /**
     * Returns whether a rebuild now would read the same rules: the same species records, rule
     * loads, gene table and size mode. The genome is not compared: each code path that sets a
     * genome rebuilds the stats itself. A few compares and no allocation, so a tick may call it.
     *
     * @param speciesGeneration the generation of the species records now
     * @param ruleLoads the loads of the rules now
     * @param scaleMode the animal's size mode now
     * @return whether only the growth fraction can differ
     */
    public boolean hasRules(int speciesGeneration, int ruleLoads, boolean scaleMode) {
        return this.speciesGeneration == speciesGeneration
                && this.ruleLoads == ruleLoads
                && this.scaleMode == scaleMode
                && hasCurrentGenes();
    }

    /**
     * Returns this stamp with another growth fraction: what the next stat step of a growing animal
     * reads.
     *
     * @param fraction the growth fraction that the stats use
     * @return the new stamp
     */
    public EffectStamp withGrowthFraction(double fraction) {
        return new EffectStamp(
                this.speciesGeneration,
                this.genes,
                this.genome,
                fraction,
                this.ruleLoads,
                this.scaleMode);
    }

    /** Returns a copy of the genome: a change to it does not reach the stamp. */
    @Override
    public DinoData genome() {
        return this.genome.copy();
    }

    /**
     * Returns whether the gene data is loaded: the table has an animal. Before the first data pack
     * load and the first sync it is empty, and a data pack set with no gene data counts as not
     * loaded too.
     */
    public boolean genesLoaded() {
        return !this.genes.animals().isEmpty();
    }

    /**
     * Returns whether this stamp read the gene table that the code of this side reads now ({@link
     * GeneTable#current()}). A data pack reload, and on a client of another game a new gene-data
     * sync, makes another table. One field read and a compare, so a tick may call it.
     */
    public boolean hasCurrentGenes() {
        return this.genes == GeneTable.current();
    }

    /**
     * Returns whether the gene table that the code of this side reads now has gene data. One field
     * read, so a tick may call it.
     */
    public static boolean currentGenesLoaded() {
        return !GeneTable.current().animals().isEmpty();
    }
}
