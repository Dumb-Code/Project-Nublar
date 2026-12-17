package net.dumbcode.projectnublar.api.gene;

import net.dumbcode.projectnublar.Constants;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/**
 * What a donor animal gives a genome. A value of a {@code gene_data} file is a percent delta: +75
 * is "plus 75 %", and a donor with no value for a gene gives 0. A donor gives its full value at the
 * most share that one donor can have ({@code editing.donor_max_share}, 50 % by default) and less
 * below it. Pure and thread-safe.
 */
public final class DonorEffects {
    /**
     * The base species that take no jump from a donor: Tyrannosaurus, Triceratops and Brachiosaurus
     * (D575). Tags reach every client, so the screen and the server agree.
     */
    public static final TagKey<EntityType<?>> NO_DONOR_JUMP =
            TagKey.create(Registries.ENTITY_TYPE, Constants.modLoc("no_donor_jump"));

    /**
     * The donors whose DNA gives each number gene a random value at hatch instead of a table value:
     * the villager (D578). The hatch roll reads it.
     */
    public static final TagKey<EntityType<?>> RANDOM_GENE_DONOR =
            TagKey.create(Registries.ENTITY_TYPE, Constants.modLoc("random_gene_donor"));

    /**
     * The donors whose DNA counts for less in the genome risk: the chicken and the parrot, every
     * variant (D868). What they give a gene does not change. {@code GenomeRisk} reads it.
     */
    public static final TagKey<EntityType<?>> LOW_RISK_DONORS =
            TagKey.create(Registries.ENTITY_TYPE, Constants.modLoc("low_risk_donors"));

    /** The id of the jump gene, a frozen contract of the gene registry. */
    private static final String JUMP = "jump";

    private DonorEffects() {
        throw new AssertionError("No DonorEffects instances");
    }

    /**
     * Returns the percent that a donor gives a gene: its table value times {@code min(1, share ÷
     * max share)}. A donor at half the most share gives half its value.
     *
     * @param gene the gene
     * @param donor the donor's gene data, or null for an animal with none
     * @param sharePercent the donor's share of the mix, 0 to 100
     * @param maxSharePercent the most share that one donor can have, 1 or more
     * @return the percent delta; 0 when the donor has no value for the gene
     * @throws NullPointerException if {@code gene} is null
     */
    public static double percent(
            Genes.Gene gene, @Nullable GeneData donor, double sharePercent, int maxSharePercent) {
        Double value = donor == null ? null : donor.genes().get(gene);
        if (value == null) {
            return 0;
        }
        return value * Math.min(1, sharePercent / maxSharePercent);
    }

    /**
     * Returns the percent that a donor gives a gene of a base species, which may be one that takes
     * no jump from a donor: for such a species a donor's jump value counts as 0.
     *
     * @param gene the gene
     * @param donor the donor's gene data, or null for an animal with none
     * @param sharePercent the donor's share of the mix, 0 to 100
     * @param maxSharePercent the most share that one donor can have, 1 or more
     * @param noDonorJump whether the base species is in {@link #NO_DONOR_JUMP}
     * @return the percent delta
     * @throws NullPointerException if {@code gene} is null
     */
    public static double percent(
            Genes.Gene gene,
            @Nullable GeneData donor,
            double sharePercent,
            int maxSharePercent,
            boolean noDonorJump) {
        if (noDonorJump && JUMP.equals(gene.name())) {
            return 0;
        }
        return percent(gene, donor, sharePercent, maxSharePercent);
    }

    /**
     * Returns whether a base species takes no jump from a donor. Needs the loaded tags: before they
     * bind, no species is in the tag.
     *
     * @param baseSpecies the base species, or null for a genome with none
     */
    public static boolean noDonorJump(@Nullable EntityType<?> baseSpecies) {
        return baseSpecies != null && baseSpecies.builtInRegistryHolder().is(NO_DONOR_JUMP);
    }
}
