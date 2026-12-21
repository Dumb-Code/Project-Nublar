package net.dumbcode.projectnublar.api.dinosaur;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.dumbcode.projectnublar.api.gene.DonorEffects;
import net.dumbcode.projectnublar.api.gene.GeneKind;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.config.EditGates;
import net.dumbcode.projectnublar.config.RiskCoefficients;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.minecraft.world.entity.EntityType;

/**
 * The percent delta of each number gene of a genome, and the parts it is made of: what each donor
 * gives ({@link DonorEffects}), what a random-gene donor rolled at hatch (D578), the edit (decision
 * 9) or, in its place, what the picked named variant sets (D800), and the costs of the stat
 * trade-offs ({@link TradeOffPairs}). Each cost is the trade-off strength of {@link GenomeRisk}
 * times a gain before any cost applies, so a cost never feeds another cost. A named variant's gene
 * is a gain as an edit is. Only these parts of the genome cost: a value of the species record, such
 * as the Velociraptor's intelligence, costs nothing. The Edit tab and the animal ({@code
 * GenomeEffects}) read the same values. Immutable and thread-safe.
 */
public final class GeneValues {
    /**
     * The jump gene: a base species in {@link DonorEffects#NO_DONOR_JUMP} gains none from a donor,
     * a roll or an edit (D575).
     */
    private static final Genes.Gene JUMP = Objects.requireNonNull(Genes.byName("jump"), "jump");

    /** The order of the donor parts: the largest share first, then by entity id. */
    private static final Comparator<Donor> DONOR_ORDER =
            Comparator.comparingDouble(Donor::share).reversed().thenComparing(Donor::id);

    private final Map<Genes.Gene, GeneValue> values;

    private final boolean noDonorJump;

    private GeneValues(Map<Genes.Gene, GeneValue> values, boolean noDonorJump) {
        this.values = Map.copyOf(values);
        this.noDonorJump = noDonorJump;
    }

    /**
     * Works out the value of every number gene of a genome.
     *
     * @param genome the genome; its donors, edits, named variant and rolled variation are read
     * @param table the gene data of the donors
     * @param noDonorJump whether the base species gains no jump ({@link DonorEffects#noDonorJump}):
     *     its jump gene then has no part, from a donor, a roll or an edit (D575)
     * @param gates the edit gates; the most share that one donor can have is read
     * @param coefficients the risk numbers, for the trade-off strength and the weight of a cost
     * @return the values
     * @throws NullPointerException if an argument is null
     * @throws IllegalArgumentException if the genome's donor share is below 0 or not finite, or a
     *     gain is not finite
     */
    public static GeneValues of(
            DinoData genome,
            GeneTable table,
            boolean noDonorJump,
            EditGates gates,
            RiskCoefficients coefficients) {
        Objects.requireNonNull(genome, "genome");
        Objects.requireNonNull(table, "table");
        Objects.requireNonNull(gates, "gates");
        Objects.requireNonNull(coefficients, "coefficients");

        List<Donor> donors = donorsOf(genome);
        Map<Genes.Gene, List<Part>> parts = new LinkedHashMap<>();
        Map<Genes.Gene, Double> gains = new HashMap<>();
        for (Genes.Gene gene : GeneInit.getList()) {
            if (gene.kind() == GeneKind.NUMBER) {
                List<Part> own =
                        ownParts(gene, donors, genome, table, noDonorJump, gates.donorMaxShare());
                parts.put(gene, own);
                gains.put(gene, sum(own));
            }
        }

        double strength = GenomeRisk.evaluate(genome, coefficients).tradeOffStrength();
        for (TradeOffPairs.TradeOff pair : TradeOffPairs.ALL) {
            double cost = pair.cost(gains.getOrDefault(pair.gain(), 0.0), strength, coefficients);
            if (cost != 0) {
                parts.computeIfAbsent(pair.cost(), gene -> new ArrayList<>())
                        .add(new TradeOffPart(pair.gain(), cost));
            }
        }

        Map<Genes.Gene, GeneValue> values = new HashMap<>();
        parts.forEach(
                (gene, geneParts) -> values.put(gene, new GeneValue(sum(geneParts), geneParts)));
        return new GeneValues(values, noDonorJump);
    }

    /**
     * The donors of a genome in {@link #DONOR_ORDER}. A genome of the legacy Edit page holds its
     * base species among the donors (decision 8); that entry is no donor.
     */
    private static List<Donor> donorsOf(DinoData genome) {
        List<Donor> donors = new ArrayList<>();
        for (Map.Entry<DinoData.EntityInfo, Double> entry :
                genome.getEntityPercentages().entrySet()) {
            EntityType<?> type = entry.getKey().type();
            if (type != null && type != genome.getBaseDino()) {
                donors.add(new Donor(type, entry.getValue(), EntityType.getKey(type).toString()));
            }
        }
        donors.sort(DONOR_ORDER);
        return donors;
    }

    /**
     * The donor parts, the rolled random part and the edit part of one gene, before costs; none for
     * a gene that the base species gains nothing in ({@link #gainsNothing(Genes.Gene, boolean)}). A
     * gene that the picked named variant sets has its value in place of the own edit, which stays
     * in the genome and counts again after the pick is cleared. The list is mutable: a trade-off
     * cost may join it.
     */
    private static List<Part> ownParts(
            Genes.Gene gene,
            List<Donor> donors,
            DinoData genome,
            GeneTable table,
            boolean noDonorJump,
            int maxShare) {
        List<Part> parts = new ArrayList<>();
        if (gainsNothing(gene, noDonorJump)) {
            return parts;
        }
        for (Donor donor : donors) {
            double percent =
                    DonorEffects.percent(gene, table.of(donor.type()), donor.share(), maxShare);
            if (percent != 0) {
                parts.add(new DonorPart(donor.type(), percent));
            }
        }
        Double rolled = genome.variation().randomGenePercents().get(gene);
        if (rolled != null && rolled != 0) {
            parts.add(new RandomPart(rolled));
        }
        Phenotype look = genome.lookChoices().phenotype();
        Double set = look.namedVariantGenes().get(gene);
        Double edit = genome.getAdvancedGenes().get(gene);
        if (set != null) {
            // Also at 0: the variant sets the gene and holds the own edit back.
            parts.add(new NamedVariantPart(look.namedVariant().orElseThrow(), set));
        } else if (edit != null && edit != 0) {
            parts.add(new EditPart(edit));
        }
        return parts;
    }

    /**
     * Whether a base species gains nothing in a gene: the jump of a species in {@link
     * DonorEffects#NO_DONOR_JUMP} (D575).
     */
    private static boolean gainsNothing(Genes.Gene gene, boolean noDonorJump) {
        return noDonorJump && gene.equals(JUMP);
    }

    /**
     * Returns whether the genome's base species gains nothing in a gene: the jump of a species in
     * {@link DonorEffects#NO_DONOR_JUMP} (D575). Such a gene has no part, so its percent is 0, and
     * {@link GeneFactors} gives it no rolled factor either.
     *
     * @param gene the gene
     * @return true for the jump gene of a base species that gains no jump
     */
    boolean gainsNothing(Genes.Gene gene) {
        return gainsNothing(gene, this.noDonorJump);
    }

    private static double sum(List<Part> parts) {
        double sum = 0;
        for (Part part : parts) {
            sum += part.percent();
        }
        return sum;
    }

    /**
     * Returns a gene's percent delta: the sum of its parts.
     *
     * @param gene the gene
     * @return the percent delta; 0 for a gene with no part and for a gene that is not a number gene
     */
    public double percent(Genes.Gene gene) {
        GeneValue value = this.values.get(gene);
        return value == null ? 0 : value.percent();
    }

    /**
     * Returns the parts of a gene's percent, for the effect bars: the donors, the largest share
     * first and at an equal share by entity id; then the rolled random part, the edit or the named
     * variant in its place, and the trade-off costs in {@link TradeOffPairs#ALL} order. A part of 0
     * is left out, but the named variant's: a gene that it sets at 0 shows that it is set.
     *
     * @param gene the gene
     * @return the parts: an immutable list, empty for a gene with none
     */
    public List<Part> parts(Genes.Gene gene) {
        GeneValue value = this.values.get(gene);
        return value == null ? List.of() : value.parts();
    }

    @Override
    public String toString() {
        return "GeneValues" + this.values;
    }

    /** One part of a gene's percent delta. */
    public sealed interface Part
            permits DonorPart, RandomPart, EditPart, NamedVariantPart, TradeOffPart {
        /** Returns the part's percent delta. */
        double percent();
    }

    /**
     * What a donor gives a gene: its table value times its share of the most share.
     *
     * @param donor the donor animal
     * @param percent the percent delta
     */
    public record DonorPart(EntityType<?> donor, double percent) implements Part {
        /**
         * Checks the donor.
         *
         * @throws NullPointerException if {@code donor} is null
         */
        public DonorPart {
            Objects.requireNonNull(donor, "donor");
        }
    }

    /**
     * What a random-gene donor rolled for a gene at hatch (D578); the effect row reads "Random".
     *
     * @param percent the percent delta
     */
    public record RandomPart(double percent) implements Part {}

    /**
     * The edit of a gene, added to the donor value (decision 9).
     *
     * @param percent the percent delta
     */
    public record EditPart(double percent) implements Part {}

    /**
     * What the picked named variant (D800) sets for a gene, in place of the own edit.
     *
     * @param variantId the id of the named variant
     * @param percent the percent delta, as the server applied it at the pick
     */
    public record NamedVariantPart(String variantId, double percent) implements Part {
        /**
         * Checks the id.
         *
         * @throws NullPointerException if {@code variantId} is null
         */
        public NamedVariantPart {
            Objects.requireNonNull(variantId, "variantId");
        }
    }

    /**
     * The cost that a gain in another gene puts on this one.
     *
     * @param gain the gene whose gain has the cost
     * @param percent the percent delta; below 0 when the gain lowers this gene
     */
    public record TradeOffPart(Genes.Gene gain, double percent) implements Part {
        /**
         * Checks the gain gene.
         *
         * @throws NullPointerException if {@code gain} is null
         */
        public TradeOffPart {
            Objects.requireNonNull(gain, "gain");
        }
    }

    /** One donor of a genome: its animal, its share in percent and its entity id. */
    private record Donor(EntityType<?> type, double share, String id) {}

    /** A gene's percent and its parts. */
    private record GeneValue(double percent, List<Part> parts) {
        private GeneValue {
            parts = List.copyOf(parts);
        }
    }
}
