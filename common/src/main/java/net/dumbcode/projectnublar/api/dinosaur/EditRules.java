package net.dumbcode.projectnublar.api.dinosaur;

import java.util.List;
import java.util.Objects;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.config.EditGates;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.DyeColor;

/**
 * What a drive allows in the Sequencer's Edit tab: the donor, special and edit slots, the gene
 * slider range, the DNA gates, the gene isolation rule and the gender rule. The screen and the
 * server call the same methods, so a value that the screen allows is the value that the server
 * accepts. Pure: every number comes from the {@link EditGates} argument, and no method reads a
 * config file or game state. A percent of DNA is the base dinosaur's DNA on the drive, 0 to 100. No
 * argument may be null.
 */
public final class EditRules {
    private static final double FULL_PERCENT = 100.0;
    private static final double HALF = 0.5;

    private EditRules() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns how many donor animals the mix can hold: one more at each threshold of {@link
     * EditGates#donorSlotThresholds()} (0 below 50, then 1, 2, 3 at 50, 75, 100 by default).
     *
     * @param baseDnaPercent the base dinosaur's DNA percent
     * @param gates the editing values
     * @return the donor slots, 0 to 3
     */
    public static int donorSlots(double baseDnaPercent, EditGates gates) {
        return opened(baseDnaPercent, gates.donorSlotThresholds());
    }

    /**
     * Returns how many special genes the genome can hold: one more at each threshold of {@link
     * EditGates#specialSlotThresholds()}.
     *
     * @param baseDnaPercent the base dinosaur's DNA percent
     * @param gates the editing values
     * @return the special slots, 0 to 3
     */
    public static int specialSlots(double baseDnaPercent, EditGates gates) {
        return opened(baseDnaPercent, gates.specialSlotThresholds());
    }

    private static int opened(double percent, List<Integer> thresholds) {
        int open = 0;
        for (int threshold : thresholds) {
            if (percent >= threshold) {
                open++;
            }
        }
        return open;
    }

    /**
     * Returns how many edits a genome can hold: the starting slots plus one for each {@link
     * EditGates#clonesPerEditSlot()} clones. The caller passes the clones of the base species from
     * this drive only; other species on the drive open no slot for it.
     *
     * @param clonesOfSpecies the hatched and failed eggs of the base species from the drive
     * @param gates the editing values
     * @return the edit slots
     * @throws IllegalArgumentException if {@code clonesOfSpecies} is below 0
     */
    public static int editSlots(int clonesOfSpecies, EditGates gates) {
        if (clonesOfSpecies < 0) {
            throw new IllegalArgumentException("clone count " + clonesOfSpecies + " is below 0");
        }
        return gates.startingEditSlots() + clonesOfSpecies / gates.clonesPerEditSlot();
    }

    /**
     * Returns how far a number gene's slider moves each way: 0 below the edit threshold, then a
     * straight line from {@link EditGates#sliderRangeAtEditThreshold()} at the threshold to {@link
     * EditGates#sliderRangeAtFull()} at 100 %, rounded half up to a whole percent (17 at 80 % DNA
     * by default). A percent above 100 counts as 100.
     *
     * @param baseDnaPercent the base dinosaur's DNA percent
     * @param gates the editing values
     * @return the range in percent, each way
     */
    public static int sliderRangePercent(double baseDnaPercent, EditGates gates) {
        if (!canEdit(baseDnaPercent, gates)) {
            return 0;
        }
        int threshold = gates.editThreshold();
        if (threshold >= FULL_PERCENT) {
            return gates.sliderRangeAtFull();
        }
        double progress =
                (Math.min(baseDnaPercent, FULL_PERCENT) - threshold) / (FULL_PERCENT - threshold);
        int atThreshold = gates.sliderRangeAtEditThreshold();
        double range = atThreshold + progress * (gates.sliderRangeAtFull() - atThreshold);
        return (int) Math.floor(range + HALF);
    }

    /** Returns true when the drive has enough of the base dinosaur to clone it. */
    public static boolean canClone(double baseDnaPercent, EditGates gates) {
        return baseDnaPercent >= gates.cloneThreshold();
    }

    /** Returns true when the drive has enough of the base dinosaur to edit its genes. */
    public static boolean canEdit(double baseDnaPercent, EditGates gates) {
        return baseDnaPercent >= gates.editThreshold();
    }

    /**
     * Returns true when the attack and defense genes can be edited: the percent passes both the
     * edit threshold and {@link EditGates#attackDefenseThreshold()}.
     */
    public static boolean canEditAttackDefense(double baseDnaPercent, EditGates gates) {
        return canEdit(baseDnaPercent, gates) && baseDnaPercent >= gates.attackDefenseThreshold();
    }

    /**
     * Returns true when a drive has isolated a gene: 100 % of each animal that gives it (the
     * variants of an animal add up). The colour gene needs a sample of each of the 15 fish colours
     * instead ({@link DriveData#GENE_COLOURS}). A gene that nothing gives, such as gender, is never
     * isolated. The Isolated view, the Edit tab and the server's edit check share this rule: a view
     * that shows each need calls {@link #colourNeeds}, {@link #colourHundredths}, {@link #isFull}
     * and {@link #allNeedsMet}, the parts of this method.
     *
     * @param drive the drive's data
     * @param gene the gene
     * @param table the gene table that names the animals that give each gene
     */
    public static boolean isIsolated(DriveData drive, Genes.Gene gene, GeneTable table) {
        Objects.requireNonNull(drive, "drive");
        int full = 0;
        if (DriveData.isColourGene(gene)) {
            List<DyeColor> colours = colourNeeds();
            for (DyeColor colour : colours) {
                if (isFull(colourHundredths(drive, colour))) {
                    full++;
                }
            }
            return allNeedsMet(colours.size(), full);
        }
        List<EntityType<?>> donors = table.donors(gene);
        for (EntityType<?> donor : donors) {
            if (isFull(drive.speciesHundredths(donor))) {
                full++;
            }
        }
        return allNeedsMet(donors.size(), full);
    }

    /**
     * Returns the fish colours that the colour gene needs, a sample of each: every dye colour but
     * black, in dye order. Immutable.
     */
    public static List<DyeColor> colourNeeds() {
        return DriveData.GENE_COLOURS;
    }

    /**
     * Returns what a drive has of one fish colour that the colour gene needs, as a need in
     * hundredths of a percent: full when the drive has a sample of it, else 0.
     *
     * @param drive the drive's data
     * @param colour the fish colour
     */
    public static int colourHundredths(DriveData drive, DyeColor colour) {
        return drive.fishColours().contains(colour) ? DriveData.FULL_HUNDREDTHS : 0;
    }

    /**
     * Returns true when a need is full: the drive has 100 % of the animal, or the fish colour.
     *
     * @param hundredths what the drive has of the need, in hundredths of a percent
     */
    public static boolean isFull(int hundredths) {
        return hundredths >= DriveData.FULL_HUNDREDTHS;
    }

    /**
     * Returns true when a gene needs something and the drive has all of it: the end of the
     * isolation rule of {@link #isIsolated}, for a view that has already counted the gene's animals
     * or fish colours, and how many of them the drive has in full.
     *
     * @param needCount how many animals or fish colours the gene needs
     * @param metCount how many of them the drive has in full
     */
    public static boolean allNeedsMet(int needCount, int metCount) {
        return needCount > 0 && metCount >= needCount;
    }

    /**
     * Returns the gender that a clone hatches with. Random gives the coin. A sure choice gives the
     * choice. A choice that is not sure gives the coin when {@code chanceRoll} is below {@link
     * EditGates#genderRandomChance()}, else the choice.
     *
     * @param choice the genome's gender choice
     * @param sure whether the choice was made at or above the gender sure threshold
     * @param chanceRoll a random number from 0 to 1
     * @param coin a random coin: {@code true} gives male, {@code false} female
     * @param gates the editing values
     */
    public static Gender genderOutcome(
            GenderChoice choice, boolean sure, double chanceRoll, boolean coin, EditGates gates) {
        Gender byCoin = coin ? Gender.MALE : Gender.FEMALE;
        boolean keepsChoice = sure || chanceRoll >= gates.genderRandomChance();
        return switch (choice) {
            case RANDOM -> byCoin;
            case MALE -> keepsChoice ? Gender.MALE : byCoin;
            case FEMALE -> keepsChoice ? Gender.FEMALE : byCoin;
        };
    }
}
