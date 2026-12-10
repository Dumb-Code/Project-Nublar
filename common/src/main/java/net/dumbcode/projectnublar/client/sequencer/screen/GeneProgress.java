package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.ProjectNublar;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.genome.EditRules;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.DyeColor;
import org.jetbrains.annotations.Nullable;

/**
 * What a drive has of one gene: the view model of the Isolated view, as a pure function of the
 * drive and the animals that give each gene. A gene is isolated when the drive has 100 % of each of
 * them. The variants of an animal add up, to 100 % at most. The colour gene needs a sample of each
 * fish colour instead. A gene that nothing gives (gender) is never isolated. Immutable.
 *
 * @param gene the gene
 * @param needs what the gene needs, in the order of its squares: its animals, or the fish colours
 */
record GeneProgress(Genes.Gene gene, List<Need> needs) {
    private static final String NAME_KEY = "gene." + Constants.MODID + ".";
    private static final String COLOUR_KEY = "color.minecraft.";

    /** Copies the list. */
    GeneProgress {
        needs = List.copyOf(needs);
    }

    /**
     * Reads the genes of a drive.
     *
     * @param drive the drive's data
     * @param afterRun the drive's data after the run of the sample in the machine; the same as
     *     {@code drive} for no sample
     * @param donors each gene with the animals that give it; the colour gene needs none
     * @return one value for each gene, in the order of {@code donors}
     */
    static List<GeneProgress> of(
            DriveData drive, DriveData afterRun, Map<Genes.Gene, List<Donor>> donors) {
        List<GeneProgress> genes = new ArrayList<>(donors.size());
        for (Map.Entry<Genes.Gene, List<Donor>> entry : donors.entrySet()) {
            Genes.Gene gene = entry.getKey();
            List<Need> needs =
                    DriveData.isColourGene(gene)
                            ? colourNeeds(drive, afterRun)
                            : animalNeeds(drive, afterRun, entry.getValue());
            genes.add(new GeneProgress(gene, needs));
        }
        return genes;
    }

    private static List<Need> animalNeeds(DriveData drive, DriveData afterRun, List<Donor> donors) {
        List<Need> needs = new ArrayList<>(donors.size());
        for (Donor donor : donors) {
            EntityType<?> species = donor.species();
            needs.add(
                    new Need(
                            species.getDescription(),
                            donor.colour(),
                            drive.speciesHundredths(species),
                            afterRun.speciesHundredths(species)));
        }
        return needs;
    }

    private static List<Need> colourNeeds(DriveData drive, DriveData afterRun) {
        List<Need> needs = new ArrayList<>(DriveData.GENE_COLOURS.size());
        for (DyeColor colour : DriveData.GENE_COLOURS) {
            needs.add(
                    new Need(
                            Component.translatable(COLOUR_KEY + colour.getName()),
                            ARGB.opaque(colour.getTextureDiffuseColor()),
                            colourHundredths(drive, colour),
                            colourHundredths(afterRun, colour)));
        }
        return needs;
    }

    private static int colourHundredths(DriveData drive, DyeColor colour) {
        return drive.fishColours().contains(colour) ? DriveData.FULL_HUNDREDTHS : 0;
    }

    /**
     * Counts the isolated genes for the status chip. Only a gene that an animal gives counts: not
     * the colour gene, and not a gene that nothing gives.
     */
    static Count count(List<GeneProgress> genes) {
        int isolated = 0;
        int total = 0;
        for (GeneProgress gene : genes) {
            if (gene.needs().isEmpty() || gene.needsFishColours()) {
                continue;
            }
            total++;
            if (gene.isIsolated()) {
                isolated++;
            }
        }
        return new Count(isolated, total);
    }

    /** Returns the genes that are isolated in {@code after} and were not in {@code before}. */
    static List<GeneProgress> newlyIsolated(List<GeneProgress> before, List<GeneProgress> after) {
        List<GeneProgress> found = new ArrayList<>();
        for (GeneProgress gene : after) {
            if (gene.isIsolated() && !isIsolated(before, gene.gene())) {
                found.add(gene);
            }
        }
        return found;
    }

    private static boolean isIsolated(List<GeneProgress> genes, Genes.Gene gene) {
        for (GeneProgress other : genes) {
            if (other.gene().equals(gene)) {
                return other.isIsolated();
            }
        }
        return false;
    }

    /** Returns the name of the gene, such as "Herd size". */
    Component name() {
        return Component.translatableWithFallback(
                NAME_KEY + this.gene.name(), ProjectNublar.checkReplace(this.gene.name()));
    }

    /** Returns true for the colour gene, which needs fish colours and no animal at 100 %. */
    boolean needsFishColours() {
        return DriveData.isColourGene(this.gene);
    }

    /** Returns how many of the needs the drive has in full: the filled squares. */
    int fullCount() {
        int full = 0;
        for (Need need : this.needs) {
            if (need.isFull()) {
                full++;
            }
        }
        return full;
    }

    /**
     * Returns true when the drive has all that the gene needs, and the gene needs something: the
     * isolation rule that the Edit tab and the server share ({@link EditRules#isIsolated}).
     */
    boolean isIsolated() {
        return EditRules.allNeedsMet(this.needs.size(), fullCount());
    }

    /** Returns the count of the row, such as "2/4"; empty for a gene that nothing gives. */
    String countText() {
        return this.needs.isEmpty() ? "" : fullCount() + "/" + this.needs.size();
    }

    /**
     * Returns the next thing to sample: the need that is nearest to 100 % and not there yet, the
     * first one of equals. Null when the gene is isolated or nothing gives it.
     */
    @Nullable
    Need next() {
        Need nearest = null;
        for (Need need : this.needs) {
            if (!need.isFull() && (nearest == null || need.hundredths() > nearest.hundredths())) {
                nearest = need;
            }
        }
        return nearest;
    }

    /**
     * An animal that gives a gene.
     *
     * @param species the animal
     * @param colour the ARGB colour of its swatch and its bar
     */
    record Donor(EntityType<?> species, int colour) {}

    /**
     * One animal, or one fish colour, that a gene needs.
     *
     * @param name the name of the animal or the colour
     * @param colour the ARGB colour of its swatch and its bar
     * @param hundredths what the drive has of it in hundredths of a percent, up to {@link
     *     DriveData#FULL_HUNDREDTHS}
     * @param hundredthsAfterRun what the drive has of it after the run of the sample in the machine
     */
    record Need(Component name, int colour, int hundredths, int hundredthsAfterRun) {
        private static final double HUNDREDTHS_PER_PERCENT = 100;

        /** Returns true when the drive has all of it: its square is filled. */
        boolean isFull() {
            return this.hundredths >= DriveData.FULL_HUNDREDTHS;
        }

        /** Returns true when the sample in the machine adds to it. */
        boolean growsInRun() {
            return this.hundredthsAfterRun > this.hundredths;
        }

        /**
         * Returns the percent that its bar shows in a run: it fills from what the drive has to what
         * the drive will have.
         *
         * @param runProgress the progress of the run, 0 to 1; 0 for no run
         */
        double percentAt(double runProgress) {
            return (this.hundredths + (this.hundredthsAfterRun - this.hundredths) * runProgress)
                    / HUNDREDTHS_PER_PERCENT;
        }
    }

    /**
     * The isolated genes of a drive.
     *
     * @param isolated how many genes are isolated
     * @param total how many genes an animal gives
     */
    record Count(int isolated, int total) {}
}
