package net.dumbcode.projectnublar.api.dinosaur;

import it.unimi.dsi.fastutil.objects.Object2DoubleOpenHashMap;
import java.util.List;
import java.util.Objects;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.gene.DonorEffects;
import net.dumbcode.projectnublar.api.gene.GeneKind;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.config.EditGates;
import net.dumbcode.projectnublar.config.RiskCoefficients;
import net.dumbcode.projectnublar.registry.GeneInit;

/**
 * The factor of each gene of one animal: {@code (1 + gene % ÷ 100)} times the gene's rolled
 * variation ({@link #factorOf}). The animal keeps the factors of its last stat rebuild ({@code
 * GenomeEffects}), and its stats and readers take a gene's value from them, never from the genome:
 * a read is one hash look-up with no allocation and no boxing, so tick and render code may call
 * {@link #factor(Genes.Gene)}.
 *
 * <p>It also keeps the percent of each gene without the variation ({@link #percent}). Behaviour
 * takes this one, so two unedited animals of one species behave the same.
 *
 * <p>Code outside this package reads a factor as {@code factors.factor(GeneInit.SIZE.get())}: it
 * names no gene type, so it adds no package dependency on {@code api.gene}. Immutable and
 * thread-safe: the maps are filled before the constructor returns and never change.
 */
public final class GeneFactors {
    /** Every factor 1: an animal before its first rebuild, and a genome with no gene value. */
    public static final GeneFactors NEUTRAL =
            new GeneFactors(
                    new Object2DoubleOpenHashMap<>(),
                    new Object2DoubleOpenHashMap<>(),
                    new Object2DoubleOpenHashMap<>());

    /** The size gene: its variation is the rolled size, not a stat factor. */
    private static final Genes.Gene SIZE = Objects.requireNonNull(Genes.byName("size"), "size");

    /** The jump gene ({@link #jumpPercent}). */
    private static final Genes.Gene JUMP = Objects.requireNonNull(Genes.byName("jump"), "jump");

    /** The genes of the hunt shifts, which have a {@link #huntPercent}. */
    private static final List<Genes.Gene> HUNT_GENES =
            List.of(
                    Objects.requireNonNull(Genes.byName("aggression"), "aggression"),
                    Objects.requireNonNull(Genes.byName("intelligence"), "intelligence"));

    /**
     * The smallest size factor: a quarter of the species' size. A legal donor mix can take the size
     * gene below -100 % (40 % rabbit and 40 % cat: -108 %), and a factor of 0 drew no animal and
     * gave it no box. A quarter is the floor that the other {@code (1 + gene %)} factor with one
     * keeps (the trust threshold, D112), and the smallest growth share of the size.
     */
    static final double MIN_SIZE_FACTOR = 0.25;

    private static final double NO_CHANGE = 1.0;
    private static final double PERCENT = 100.0;

    private final Object2DoubleOpenHashMap<Genes.Gene> factors;
    private final Object2DoubleOpenHashMap<Genes.Gene> percents;
    private final Object2DoubleOpenHashMap<Genes.Gene> huntPercents;

    private GeneFactors(
            Object2DoubleOpenHashMap<Genes.Gene> factors,
            Object2DoubleOpenHashMap<Genes.Gene> percents,
            Object2DoubleOpenHashMap<Genes.Gene> huntPercents) {
        this.factors = factors;
        this.factors.defaultReturnValue(NO_CHANGE);
        this.percents = percents;
        this.huntPercents = huntPercents;
    }

    /**
     * Returns the factor of a gene percent and its variation: {@code (1 + genePercent ÷ 100) ×
     * variation}, at least 0, because no stat goes below none.
     *
     * @param genePercent the gene's percent delta
     * @param variation the gene's rolled variation, 1 for none
     * @return the factor, 0 or more
     */
    public static double factorOf(double genePercent, double variation) {
        return Math.max(0, (1 + genePercent / PERCENT) * variation);
    }

    /**
     * Returns the factors of a genome. The size gene takes the rolled size ({@link
     * CloneVariation#sizeFactor()}) and is at least {@link #MIN_SIZE_FACTOR}, so every reader of
     * the size (the renderer, the Edit preview, the {@code SCALE} attribute and so the box) draws
     * and sizes a visible animal; a gene that the base species gains nothing in (the jump of a
     * species in {@code projectnublar:no_donor_jump}, D575: {@link GeneValues}) takes no rolled
     * factor, so its factor is 1; every other number gene takes its stat factor, 1 when none was
     * rolled.
     *
     * @param genome the genome
     * @param table the gene data of the donors
     * @param noDonorJump whether the base species gains no jump ({@link DonorEffects#noDonorJump})
     * @param gates the edit gates
     * @param coefficients the risk numbers
     * @return the factors
     * @throws NullPointerException if an argument is null
     * @throws IllegalArgumentException if {@link GeneValues#of} refuses the genome
     */
    static GeneFactors of(
            DinoData genome,
            GeneTable table,
            boolean noDonorJump,
            EditGates gates,
            RiskCoefficients coefficients) {
        GeneValues values = GeneValues.of(genome, table, noDonorJump, gates, coefficients);
        CloneVariation variation = genome.variation();
        int genes = GeneInit.getList().size();
        Object2DoubleOpenHashMap<Genes.Gene> factors = new Object2DoubleOpenHashMap<>(genes);
        Object2DoubleOpenHashMap<Genes.Gene> percents = new Object2DoubleOpenHashMap<>(genes);
        for (Genes.Gene gene : GeneInit.getList()) {
            if (gene.kind() == GeneKind.NUMBER) {
                double percent = values.percent(gene);
                double factor = factorOf(percent, rolled(gene, values, variation));
                factors.put(gene, gene.equals(SIZE) ? Math.max(MIN_SIZE_FACTOR, factor) : factor);
                percents.put(gene, percent);
            }
        }

        // Most animals have no random part, and then the values are the same.
        GeneValues lasting =
                variation.randomGenePercents().isEmpty()
                        ? values
                        : withoutRandomParts(genome, table, noDonorJump, gates, coefficients);
        Object2DoubleOpenHashMap<Genes.Gene> huntPercents =
                new Object2DoubleOpenHashMap<>(HUNT_GENES.size());
        for (Genes.Gene gene : HUNT_GENES) {
            huntPercents.put(gene, lasting.percent(gene));
        }
        return new GeneFactors(factors, percents, huntPercents);
    }

    /**
     * Returns the gene values of a genome with every random part taken as 0. It is the same
     * calculation on the genome with nothing rolled, so a trade-off cost follows the gain without
     * its random part.
     */
    static GeneValues withoutRandomParts(
            DinoData genome,
            GeneTable table,
            boolean noDonorJump,
            EditGates gates,
            RiskCoefficients coefficients) {
        DinoData notRolled = genome.withVariation(CloneVariation.EMPTY);
        return GeneValues.of(notRolled, table, noDonorJump, gates, coefficients);
    }

    /** The rolled factor that a gene's percent is multiplied by. */
    private static double rolled(Genes.Gene gene, GeneValues values, CloneVariation variation) {
        if (values.gainsNothing(gene)) {
            return NO_CHANGE;
        }
        return gene.equals(SIZE)
                ? variation.sizeFactor()
                : variation.statFactors().getOrDefault(gene, NO_CHANGE);
    }

    /**
     * Returns the factors of an animal's genome against a gene table: its {@link GeneValues} (the
     * base species' no-donor-jump tag from {@link DonorEffects#noDonorJump}) and its rolled
     * variation. A genome that {@link GeneValues#of} refuses (a donor share below 0 or not a
     * number, or a gain that is not a number, from a broken save) gets {@link #NEUTRAL} and one
     * warning in the log, so a bad save cannot stop the animal's tick.
     *
     * @param genome the genome
     * @param table the gene data of the donors
     * @param gates the edit gates
     * @param coefficients the risk numbers
     * @return the factors
     * @throws NullPointerException if an argument is null
     */
    public static GeneFactors of(
            DinoData genome, GeneTable table, EditGates gates, RiskCoefficients coefficients) {
        boolean noDonorJump = DonorEffects.noDonorJump(genome.getBaseDino());
        try {
            return of(genome, table, noDonorJump, gates, coefficients);
        } catch (IllegalArgumentException e) {
            Constants.LOG.warn(
                    "A genome of base {} has no valid gene values, so its animal gets"
                            + " no gene effect: {}",
                    genome.getBaseDino(),
                    e.getMessage());
            return NEUTRAL;
        }
    }

    /**
     * Returns a gene's factor, {@code (1 + gene % ÷ 100) × variation}. Safe to call every tick and
     * every frame: no allocation, no boxing.
     *
     * @param gene the gene
     * @return the factor; 1 for a gene that is not a number gene
     */
    public double factor(Genes.Gene gene) {
        return this.factors.getDouble(gene);
    }

    /**
     * Returns a gene's percent without the variation that the hatch rolled for it: the donors, the
     * random part of a random-gene donor, the edit or the named variant, and the trade-off costs
     * ({@link GeneValues#percent}). One hash look-up, no allocation, so tick code may call it.
     *
     * @param gene the gene
     * @return the percent; 0 for a gene that is not a number gene
     */
    public double percent(Genes.Gene gene) {
        return this.percents.getDouble(gene);
    }

    /**
     * Returns a gene's percent with every random part taken as 0: what donors, edits, a named
     * variant and heredity gave, with the trade-off costs of these alone. Kept for the aggression
     * and the intelligence gene only, for the hunt shifts (D709). Caller: F2.19.
     *
     * @param gene the aggression or the intelligence gene
     * @return the percent; 0 for every other gene
     */
    public double huntPercent(Genes.Gene gene) {
        return this.huntPercents.getDouble(gene);
    }

    /**
     * Returns the {@link #percent} of the jump gene. The jump height takes this number (D575): it
     * says whether the gene is raised, and a roll raises no gene.
     *
     * @return the percent; 0 for no jump gene and for a species that gains no jump
     */
    public double jumpPercent() {
        return percent(JUMP);
    }

    @Override
    public String toString() {
        return "GeneFactors" + this.factors;
    }
}
