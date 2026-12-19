package net.dumbcode.projectnublar.api.dinosaur;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.api.gene.GeneKind;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.config.EditGates;
import net.minecraft.world.entity.EntityType;

/**
 * The form that the Edit tab gives a stored genome, so that its controls can show and change it. A
 * genome of an older version, or of other editing values, can have another form. The Edit tab shows
 * the form, and Begin prints it ({@link EditRules#genomeToPrint}), so both make the same animal.
 * Pure functions of their arguments.
 */
public final class EditForm {
    private static final int FULL_PERCENT = 100;

    /** Donors by the id of their animal, then by their variant, with no variant first. */
    private static final Comparator<DinoData.EntityInfo> BY_ID =
            Comparator.<DinoData.EntityInfo, String>comparing(
                            donor -> EntityType.getKey(donor.type()).toString())
                    .thenComparing(
                            DinoData.EntityInfo::variant,
                            Comparator.nullsFirst(Comparator.naturalOrder()));

    private EditForm() {
        throw new AssertionError("No EditForm instances");
    }

    /**
     * Returns a genome in the form of the Edit tab (decision 8): the base species' share as the
     * base share and only the donors in the donor map. The legacy page kept the base species in the
     * donor map; its entry becomes the base share. Each donor share becomes a whole percent, a
     * donor of no share or no animal leaves, and the base share is what the donors leave of 100.
     * The legacy page had eight donor sliders; the new form keeps at most as many donors as the
     * most donor slots ({@link EditGates#donorSlotThresholds()}), the largest shares, and the share
     * of the others goes to the base, so every donor shows in a row and the server's check can
     * pass. Donors that leave the base less than {@link EditGates#baseMinShare()} are cut in
     * proportion to their stored shares, so the base has that share (D919). Only a donor that is
     * then still above {@link EditGates#donorMaxShare()} is cut to it, and the base gets the rest.
     * The gene values keep only the edits of number genes ({@link #withNumberEdits}). A genome of
     * the new form comes back equal.
     *
     * @param genome the genome; not changed
     * @param gates the editing values
     * @return a new genome
     * @throws NullPointerException if an argument is null
     */
    public static DinoData of(DinoData genome, EditGates gates) {
        DinoData candidate = withNumberEdits(genome);
        EntityType<?> base = candidate.getBaseDino();
        Map<DinoData.EntityInfo, Double> mix = candidate.getEntityPercentages();
        List<Map.Entry<DinoData.EntityInfo, Integer>> ranked = new ArrayList<>();
        for (Map.Entry<DinoData.EntityInfo, Double> entry : mix.entrySet()) {
            EntityType<?> animal = entry.getKey().type();
            int share = wholeShare(entry.getValue());
            if (animal != null && animal != base && share > 0) {
                ranked.add(Map.entry(entry.getKey(), share));
            }
        }
        // The largest shares first, equal shares in the order of BY_ID.
        ranked.sort(
                Map.Entry.<DinoData.EntityInfo, Integer>comparingByValue()
                        .reversed()
                        .thenComparing(Map.Entry::getKey, BY_ID));
        int kept = Math.min(ranked.size(), gates.donorSlotThresholds().size());
        int left = FULL_PERCENT;
        mix.clear();
        for (Map.Entry<DinoData.EntityInfo, Integer> donor : ranked.subList(0, kept)) {
            candidate.addEntity(donor.getKey(), donor.getValue());
            left -= donor.getValue();
        }
        candidate.setBasePercentage(left);
        if (left < gates.baseMinShare()) {
            // Before the cap of each donor: a capped share would lose its part of the proportion.
            shareOut(candidate, gates.baseMinShare());
            // The cut can round a small share to 0 %: such a donor has no row.
            mix.values().removeIf(share -> share <= 0);
        }
        capDonors(candidate, gates.donorMaxShare());
        return candidate;
    }

    /** Cuts each donor share above {@code most} to it; the base gets what is cut. */
    private static void capDonors(DinoData candidate, int most) {
        double base = candidate.getBasePercentage();
        for (Map.Entry<DinoData.EntityInfo, Double> donor :
                candidate.getEntityPercentages().entrySet()) {
            double over = donor.getValue() - most;
            if (over > 0) {
                donor.setValue((double) most);
                base += over;
            }
        }
        candidate.setBasePercentage(base);
    }

    /**
     * Returns a copy of the genome whose gene values are only edits of number genes: a value of 0
     * or one that is not a number is no edit (D576), and the server's check refuses a value of any
     * other gene. The legacy page's gene button wrote 0 for each bar that the player clicked, the
     * colour and gender bars too. A genome with no gender pick takes the meaning of the old gender
     * gene as its pick, as the hatch reads it today (decision 10): 2.0 is Male, any other value
     * Female. The pick is not sure: only the player's click makes it so (D906).
     */
    private static DinoData withNumberEdits(DinoData genome) {
        DinoData copy = genome.copy();
        boolean oldGender = false;
        for (Map.Entry<Genes.Gene, Double> value : genome.getAdvancedGenes().entrySet()) {
            Genes.Gene gene = value.getKey();
            oldGender |= gene != null && gene.kind() == GeneKind.GENDER;
            if (!isNumberEdit(value)) {
                copy.removeGeneValue(gene);
            }
        }
        if (!oldGender || genome.genderChoice() != GenderChoice.RANDOM) {
            return copy;
        }
        GenderChoice pick =
                genome.gender() == Gender.MALE ? GenderChoice.MALE : GenderChoice.FEMALE;
        return copy.withGenderChoice(pick, false);
    }

    private static boolean isNumberEdit(Map.Entry<Genes.Gene, Double> value) {
        Genes.Gene gene = value.getKey();
        double edit = value.getValue();
        return gene != null && gene.kind() == GeneKind.NUMBER && Double.isFinite(edit) && edit != 0;
    }

    /** A share rounded to a whole percent from 0 to 100; 0 for one that is not a number. */
    private static int wholeShare(double share) {
        return Double.isFinite(share) ? Math.clamp(Math.round(share), 0, FULL_PERCENT) : 0;
    }

    /**
     * Gives the base of a genome a share and the donors the rest, in proportion to the shares that
     * they have, in whole percents. A genome with no donor share stays as it is.
     *
     * @param candidate the genome of this form; it changes
     * @param base the new base share, in whole percent from 0 to 100
     */
    public static void shareOut(DinoData candidate, int base) {
        List<Map.Entry<DinoData.EntityInfo, Double>> donors =
                new ArrayList<>(candidate.getEntityPercentages().entrySet());
        // The map has no fixed order: without this, the screen and the server could round two equal
        // shares in another way.
        donors.sort(Map.Entry.comparingByKey(BY_ID));
        int total = 0;
        for (Map.Entry<DinoData.EntityInfo, Double> donor : donors) {
            total += (int) Math.round(donor.getValue());
        }
        if (total <= 0) {
            return;
        }
        int[] shares = proportionalShares(donors, total, FULL_PERCENT - base);
        for (int i = 0; i < shares.length; i++) {
            candidate.addEntity(donors.get(i).getKey(), shares[i]);
        }
        candidate.setBasePercentage(base);
    }

    /** Splits {@code sum} in proportion to the donors' whole shares, by the largest remainder. */
    private static int[] proportionalShares(
            List<Map.Entry<DinoData.EntityInfo, Double>> donors, int total, int sum) {
        int[] shares = new int[donors.size()];
        long[] remainders = new long[donors.size()];
        int given = 0;
        for (int i = 0; i < shares.length; i++) {
            long exact = Math.round(donors.get(i).getValue()) * (long) sum;
            shares[i] = (int) (exact / total);
            remainders[i] = exact % total;
            given += shares[i];
        }
        for (; given < sum; given++) {
            int largest = 0;
            for (int i = 1; i < shares.length; i++) {
                if (remainders[i] > remainders[largest]) {
                    largest = i;
                }
            }
            shares[largest]++;
            remainders[largest] = -1;
        }
        return shares;
    }
}
