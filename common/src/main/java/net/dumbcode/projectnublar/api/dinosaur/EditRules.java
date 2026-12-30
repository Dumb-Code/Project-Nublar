package net.dumbcode.projectnublar.api.dinosaur;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.dumbcode.projectnublar.api.gene.GeneData;
import net.dumbcode.projectnublar.api.gene.GeneKind;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.config.EditGates;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.DyeColor;
import org.jetbrains.annotations.Nullable;

/**
 * What a drive allows in the Sequencer's Edit tab: the donor, special and edit slots, the gene
 * slider range, the DNA gates, the gene isolation rule, the gender rule, the look lists and the
 * check of a whole edit wish ({@link #check}). The screen and the server call the same methods, so
 * a value that the screen allows is the value that the server accepts. Pure: every number comes
 * from the {@link EditGates} argument or the {@link EditContext}, and no method reads a config file
 * or game state. A percent of DNA is the base dinosaur's DNA on the drive, 0 to 100. No argument
 * may be null unless it is marked {@code @Nullable}.
 */
public final class EditRules {
    /**
     * The detail layers that take no colour of their own: the colour window does not list them, and
     * no donor swatch goes on them (D811).
     */
    public static final Set<String> FIXED_COLOUR_LAYERS =
            Set.of("claws", "teeth", "nostrils", "eyes", "eyelids", "mouth");

    /**
     * How many swatches a donor has, and how many layers they colour: the first two of the window's
     * list.
     */
    private static final int DONOR_SWATCH_LAYERS = 2;

    private static final double FULL_PERCENT = 100.0;
    private static final double HALF = 0.5;
    private static final double HUNDREDTHS_PER_PERCENT = 100.0;

    /** The id of the jump gene, a frozen contract of the gene registry. */
    private static final String JUMP_GENE = "jump";

    /** The value of the genome's incubation progress and time while it is not incubating. */
    private static final int NOT_INCUBATING = -1;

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
        if (DriveData.isColourGene(gene)) {
            return isColourIsolated(drive);
        }
        int full = 0;
        List<EntityType<?>> donors = table.donors(gene);
        for (EntityType<?> donor : donors) {
            if (isFull(drive.speciesHundredths(donor))) {
                full++;
            }
        }
        return allNeedsMet(donors.size(), full);
    }

    /** Returns true when the drive has a sample of each fish colour that the colour gene needs. */
    private static boolean isColourIsolated(DriveData drive) {
        int full = 0;
        List<DyeColor> colours = colourNeeds();
        for (DyeColor colour : colours) {
            if (isFull(colourHundredths(drive, colour))) {
                full++;
            }
        }
        return allNeedsMet(colours.size(), full);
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

    /**
     * Returns true when the DNA allows a sure gender pick: Male or Female at or above {@link
     * EditGates#genderSureThreshold()}. Random is never sure. It makes no pick sure: only the
     * player's click does (D906).
     *
     * @param choice the gender pick
     * @param baseDnaPercent the base dinosaur's DNA percent
     * @param gates the editing values
     */
    public static boolean canBeSure(GenderChoice choice, double baseDnaPercent, EditGates gates) {
        return choice != GenderChoice.RANDOM && baseDnaPercent >= gates.genderSureThreshold();
    }

    /**
     * Returns whether the sure pick of a genome stays sure on a drive: the one rule of the stored
     * genome ({@link #storedGenome}, {@link #withoutLostSure}), the Edit tab's sure mark and its
     * risk numbers. A pick that the player made sure stays so while {@link #canBeSure} holds and
     * the genome fits the drive's edit slots for its base, as a sure pick uses a slot (D576). A
     * pick that is not sure never turns sure here (D906).
     *
     * @param genome the genome with its sure flag
     * @param drive the drive in the slot
     * @param gates the editing values
     */
    public static boolean storedSure(DinoData genome, DriveData drive, EditGates gates) {
        EntityType<?> base = genome.getBaseDino();
        return base != null
                && genome.genderSure()
                && canBeSure(genome.genderChoice(), baseDnaPercent(genome, drive), gates)
                && genome.editCount() <= editSlots(drive.cloneCount(base), gates);
    }

    /**
     * Returns the skin set that the biomes of the fossils give a clone: the set of the one biome
     * group with the largest share of the DNA. The groups are never added up by set. When two or
     * more groups share the largest share, the clone has the base set, also when those groups
     * belong to one other set (D180); so it has with no sample from a biome.
     *
     * @param sets the skin sets of the species; empty for facts with none
     * @param shares the drive's biome shares for this species
     * @return the id of the set; {@link SkinSets#BASE} for the base set
     */
    public static String biomeVariant(List<SkinSet> sets, Map<BiomeGroup, Double> shares) {
        BiomeGroup leader = leadingGroup(shares);
        for (SkinSet set : sets) {
            if (leader != null && set.biomeGroups().contains(leader)) {
                return set.id();
            }
        }
        return SkinSets.BASE;
    }

    /** Returns the one biome group with the largest share, or null for a tie and for no share. */
    static @Nullable BiomeGroup leadingGroup(Map<BiomeGroup, Double> shares) {
        double largest = 0;
        BiomeGroup leader = null;
        for (Map.Entry<BiomeGroup, Double> group : shares.entrySet()) {
            int order = Double.compare(group.getValue(), largest);
            if (order > 0) {
                largest = group.getValue();
                leader = group.getKey();
            } else if (order == 0) {
                leader = null;
            }
        }
        return leader;
    }

    /**
     * Returns true when a look list is open: the Phenotype gene at 100 % (D811); the Triceratops
     * horn set, horn colour and yellow tips at {@link EditGates#hornListThreshold()}, for a species
     * with horn lists only (D571); the crest of a Parasaurolophus, in the place of the horn set, at
     * 100 % (D1238); a special gene while a special slot is open.
     *
     * @param choice the look list
     * @param baseDnaPercent the base dinosaur's DNA percent
     * @param species the facts of the base species
     * @param gates the editing values
     */
    public static boolean isOpen(
            LookChoice choice, double baseDnaPercent, BaseSpecies species, EditGates gates) {
        return switch (choice) {
            case PHENOTYPE -> baseDnaPercent >= FULL_PERCENT;
            case HORN_SET, HORN_COLOUR, YELLOW_TIPS ->
                    species.hornLists() && baseDnaPercent >= gates.hornListThreshold()
                            || choice == LookChoice.HORN_SET
                                    && species.hasCrests()
                                    && baseDnaPercent >= FULL_PERCENT;
            case SPECIAL_GENE -> specialSlots(baseDnaPercent, gates) > 0;
        };
    }

    /**
     * Returns the ids that a look list offers, the one list of the screen and of the check: the
     * species' skin sets for the Phenotype gene, else the species' horn sets, horn colours, yellow
     * tips or special genes ({@link BaseSpecies.LookLists}). The special genes are empty until F2.7
     * fills them (decision 12), and the check refuses a pick that its list does not hold.
     *
     * @param choice the look list
     * @param species the facts of the base species
     * @return the ids in the order of the list; immutable
     */
    public static List<String> lookEntries(LookChoice choice, BaseSpecies species) {
        BaseSpecies.LookLists lists = species.lookLists();
        return switch (choice) {
            case PHENOTYPE -> species.variants();
            case HORN_SET -> lists.hornSets();
            case HORN_COLOUR -> lists.hornColours();
            case YELLOW_TIPS -> lists.yellowTips();
            case SPECIAL_GENE -> lists.specialGenes();
        };
    }

    /**
     * Returns the pigment conditions that the Pigment row of the Phenotype gene offers beside
     * "none", the one list of the screen and of the check: those that a hatched clone of this drive
     * has shown ({@link DriveData#unlockedPigment}). Vitiligo and chimera are no conditions, so no
     * list has them.
     *
     * @param base the base species; null for none
     * @param drive the drive in the slot
     * @return the conditions in the order of the genes, without {@link PigmentCondition#NORMAL};
     *     immutable
     */
    public static List<PigmentCondition> pigmentEntries(
            @Nullable EntityType<?> base, DriveData drive) {
        return base == null ? List.of() : List.copyOf(drive.unlockedPigment(base));
    }

    /**
     * Checks a wish without a prior genome: every explicit gender choice is a new pick, and a sure
     * pick uses its slot.
     *
     * @param wish the genome that the player's screen sent
     * @param context the drive, gene table, editing values and base species
     * @return the first refusal or {@link EditVerdict#OK}
     */
    public static EditVerdict check(DinoData wish, EditContext context) {
        return checkWish(wish, wish, context, GenderChoice.RANDOM);
    }

    /**
     * Checks an edit wish against what the drive allows: the server's check of the edit packet. The
     * screen calls it too, so a wish that the screen shows as allowed passes. It refuses, in this
     * order, each reason over all the wish's entries before the next reason:
     *
     * <ul>
     *   <li>a value that is not a number, a share that is not a whole percent from 0 to 100, no
     *       base or one that is not a dinosaur of the mod, a rolled value, an incubation value;
     *   <li>a base below the clone threshold on the drive;
     *   <li>shares that do not add up to 100, a base below its least share, more donors than the
     *       donor slots, a donor above the most share, not on the drive, with no gene data, or
     *       listed twice;
     *   <li>a value for a non-number gene, a number edit or new explicit gender below the edit
     *       threshold, a jump edit for a species that takes no jump, an edit of a gene the drive
     *       has not isolated, an edit outside the slider range, or attack or defense below its
     *       threshold (an edit of 0 is no edit);
     *   <li>more edits than the drive's edit slots for the base species ({@link
     *       DinoData#editCount}); a Male or Female that is not sure uses none (D906);
     *   <li>more special genes than the special slots, or one special gene twice;
     *   <li>a look choice whose list is closed ({@link #isOpen}) or does not hold it ({@link
     *       #lookEntries}, {@link #pigmentEntries}), and a Phenotype pick that the species or the
     *       drive does not allow (D811);
     *   <li>a sure gender claimed below the gender threshold;
     *   <li>while the drive allows no colour of the player's own ({@link #canColourFreely}), a
     *       colour that is not a donor swatch ({@link #donorSwatchLayers}, {@link
     *       #donorSwatchColours}) of a donor with a share above 0, on the server's skin ({@link
     *       NamedVariants#withServerPick}); then a colour on a layer that the species does not have
     *       for the chosen sex, which also refuses more colours than the species has layers;
     *   <li>a named variant pick, then a follower edited alone ({@link NamedVariants#check}).
     * </ul>
     *
     * <p>A layer percent outside 0 to 100 never gets here: {@link LayerColour} refuses it. Nor does
     * the check name the drive: the server refuses an empty slot itself and gives an unnamed drive
     * its id before the stored copy ({@link #storedGenome}), so a drive put in while the screen is
     * open passes on both sides. A stored genome of another drive counts as a clean one ({@link
     * #ownEdits}).
     *
     * <p>The sure flag of the wish is the player's click, and the stored genome keeps its own
     * ({@link #withServerSure}): a click that the drive does not allow any more leaves the pick not
     * sure and never refuses the other edits of the wish (D906).
     *
     * @param wish the genome that the player's screen sent; not changed
     * @param context the drive, the gene table, the editing values and the base species' facts
     * @param stored the genome on the Sequencer before this wish
     * @return {@link EditVerdict#OK}, or the first reason of the refusal
     */
    public static EditVerdict check(DinoData wish, EditContext context, DinoData stored) {
        DinoData before = ownEdits(stored, context.drive());
        DinoData sure = withServerSure(wish, context, before);
        DinoData drawn = NamedVariants.withServerPick(sure, before, context);
        EditVerdict verdict = checkWish(sure, drawn, context, before.genderChoice());
        return verdict == EditVerdict.OK ? NamedVariants.check(wish, before, context) : verdict;
    }

    /**
     * Returns a wish with the sure flag that the server counts and stores. A pick that the stored
     * genome holds as sure stays sure with its slot, so an edit that needs this slot is refused.
     * For any other pick the flag of the wish is the player's click, which counts only where the
     * drive allows it ({@link #storedSure}).
     */
    private static DinoData withServerSure(DinoData wish, EditContext context, DinoData stored) {
        GenderChoice choice = wish.genderChoice();
        boolean keepsSure =
                stored.genderChoice() == choice
                        && stored.getBaseDino() == wish.getBaseDino()
                        && storedSure(stored, context.drive(), context.gates());
        return keepsSure
                ? wish.withGenderChoice(choice, true)
                : withoutLostSure(wish, context.drive(), context.gates());
    }

    /**
     * The steps of the check; {@code drawn} is the wish on the server's skin, which has the model
     * and the colours.
     */
    private static EditVerdict checkWish(
            DinoData wish, DinoData drawn, EditContext context, GenderChoice storedChoice) {
        Objects.requireNonNull(wish, "wish");
        Objects.requireNonNull(context, "context");
        EditVerdict verdict = checkValues(wish, context.base());
        if (verdict != EditVerdict.OK) {
            return verdict;
        }
        double baseDna = baseDnaPercent(wish, context.drive());
        if (!canClone(baseDna, context.gates())) {
            return EditVerdict.BASE_BELOW_CLONE_THRESHOLD;
        }
        verdict = checkMix(wish, context, baseDna);
        if (verdict == EditVerdict.OK) {
            verdict = checkGeneEdits(wish, context, baseDna, storedChoice);
        }
        if (verdict == EditVerdict.OK) {
            verdict = checkSlots(wish, context, baseDna);
        }
        if (verdict == EditVerdict.OK) {
            verdict = checkLooks(wish, drawn, context, baseDna);
        }
        if (verdict == EditVerdict.OK
                && wish.genderSure()
                && baseDna < context.gates().genderSureThreshold()) {
            verdict = EditVerdict.GENDER_SURE_BELOW_THRESHOLD;
        }
        return verdict == EditVerdict.OK ? checkColours(drawn, context, baseDna) : verdict;
    }

    /**
     * Returns the edits that the drive in the slot has. Edits belong to the drive that they were
     * made on ({@link DinoData#sourceDrive}), as files belong to a disk. On another drive, whatever
     * its DNA, the animal starts clean: no look, gene edit, gender pick or colour comes along. This
     * is the one place that decides it: the rules that read the Sequencer's stored Edit data take
     * them through it. The stored data themselves stay until the first edit on the other drive, so
     * the first drive has its edits again when it is back.
     *
     * @param stored the Sequencer's stored Edit data; not changed
     * @param drive the drive of an {@link EditContext}: {@link DriveData#EMPTY} is an empty slot,
     *     which leaves the edits in view
     * @return a clean genome of the base when the edits are of another drive ({@link
     *     #isOfAnotherDrive}), else {@code stored} itself
     */
    public static DinoData ownEdits(DinoData stored, DriveData drive) {
        return drive.equals(DriveData.EMPTY)
                ? stored
                : ownEdits(stored, drive, stored.getBaseDino());
    }

    /**
     * Returns the edits that the drive in the slot has, as {@link #ownEdits(DinoData, DriveData)}
     * does, with the base that a clean genome gets. The Edit tab and Begin give the one of {@link
     * DefaultBase#forEdits}: a drive with no DNA of the first drive's dinosaur has its own. The
     * caller knows that a drive is in the slot ({@link #isOfAnotherDrive}).
     *
     * @param stored the Sequencer's stored Edit data; not changed
     * @param drive the drive in the slot, also a new one with no data
     * @param base the base dinosaur of the clean genome; null only for Edit data with no base
     * @return a clean genome of {@code base} when the edits are of another drive, else {@code
     *     stored} itself
     */
    public static DinoData ownEdits(
            DinoData stored, DriveData drive, @Nullable EntityType<?> base) {
        return base != null && isOfAnotherDrive(stored, drive)
                ? DefaultBase.cleanGenome(base)
                : stored;
    }

    /**
     * Returns true when stored Edit data name another drive than the one in the slot. A drive with
     * no id is another one too: the server names a drive before it stores an edit. Edit data that
     * name no drive, such as those of an old save, are of no other drive.
     *
     * <p>The data of a new drive equal {@link DriveData#EMPTY}, so this cannot see an empty slot.
     * Only a caller that knows of a drive in the slot asks.
     *
     * @param stored the Sequencer's stored Edit data
     * @param drive the drive in the slot, also a new one with no data
     */
    public static boolean isOfAnotherDrive(DinoData stored, DriveData drive) {
        Optional<UUID> source = stored.sourceDrive();
        return source.isPresent() && !source.equals(drive.id());
    }

    /**
     * Chooses the genome that Begin prints, the Edit tab starts from and the risk line of the
     * Synthesis tab shows ({@link NamedVariants#printedGenome}); the caller must leave it as it is.
     * Edits of another drive are none here ({@link #ownEdits}). At Begin the server names the drive
     * and stamps it on a new genome ({@link #storedGenome}).
     *
     * @param stored the Sequencer's stored Edit data
     * @param context the current drive, gene table, editing values and stored base's facts
     * @return a new genome when something changes, otherwise {@code stored} itself
     */
    public static DinoData genomeToPrint(DinoData stored, EditContext context) {
        return NamedVariants.printedGenome(stored, context);
    }

    /** The genome that keeps its edits, the second step of {@link NamedVariants#printedGenome}. */
    static DinoData allowedGenome(DinoData stored, EditContext context) {
        EntityType<?> base = stored.getBaseDino();
        if (base == null || keepsEdits(stored, context, stored)) {
            return stored;
        }
        DinoData form = EditForm.of(stored, context.gates());
        if (keepsEdits(form, context, stored)) {
            return form;
        }
        DinoData clean = DefaultBase.cleanGenome(base);
        return check(clean, context) == EditVerdict.OK ? clean : stored;
    }

    /** Whether the check passes a genome, or refuses it only for the colours that it locks. */
    private static boolean keepsEdits(DinoData genome, EditContext context, DinoData stored) {
        // The check asks for the colours last: it refuses nothing else in such a genome.
        EditVerdict verdict = check(genome, context, stored);
        return verdict == EditVerdict.OK || verdict == EditVerdict.COLOUR_LOCKED;
    }

    /**
     * Returns the genome that the server stores for a wish that passed {@link #check}: a copy with
     * the server's own derived values, never the wish's (Global constraints, "Server owns the
     * genome"): a named variant's skin and genes and the layer colours that the colour rules give
     * ({@link NamedVariants#resolved}), the sure flag of the check ({@link #withServerSure}), the
     * drive's id as its source drive and no rolled value.
     *
     * @param wish the genome that passed the check; not changed
     * @param context the context that the check read
     * @param stored the genome on the Sequencer that the check read
     * @return the new genome
     * @throws IllegalArgumentException if the drive has no id: the server names the drive in the
     *     slot before it stores a wish
     */
    public static DinoData storedGenome(DinoData wish, EditContext context, DinoData stored) {
        DriveData drive = context.drive();
        UUID id =
                drive.id()
                        .orElseThrow(() ->
                                new IllegalArgumentException("the drive has no id: " + drive));
        DinoData before = ownEdits(stored, drive);
        return withServerSure(NamedVariants.resolved(wish, before, context), context, before)
                .withVariation(CloneVariation.EMPTY)
                .withSourceDrive(id);
    }

    /**
     * Returns a genome whose sure pick turns not sure when the drive does not allow it any more
     * ({@link #storedSure}): too little DNA, or fewer edit slots than edits. The server calls it
     * when the drive in the slot changes. It never makes a pick sure: after the DNA or the slot is
     * back, the player must click again (D906). The gender choice never changes, so a stored Male
     * or Female stays below the edit threshold too.
     *
     * @param genome the genome; not changed
     * @param drive the drive in the slot
     * @param gates the editing values
     * @return {@code genome} itself when its flag stays, else a copy that is not sure
     */
    public static DinoData withoutLostSure(DinoData genome, DriveData drive, EditGates gates) {
        return !genome.genderSure() || storedSure(genome, drive, gates)
                ? genome
                : genome.withGenderChoice(genome.genderChoice(), false);
    }

    /**
     * Returns true when the drive allows layer colours of the player's own: the colour gene
     * isolated ({@link #isIsolated}) and the edit threshold ({@link #canEdit}), the gates of the
     * colour window. Without them only a donor swatch goes on a layer.
     *
     * @param drive the drive in the slot
     * @param baseDnaPercent the base dinosaur's DNA percent
     * @param gates the editing values
     */
    public static boolean canColourFreely(DriveData drive, double baseDnaPercent, EditGates gates) {
        return canEdit(baseDnaPercent, gates) && isColourIsolated(drive);
    }

    /**
     * Returns the genome without the layer colours that the check refuses as locked: while the
     * drive allows no colour of the player's own ({@link #canColourFreely}), each colour that no
     * donor in the mix gives as a swatch on a swatch layer. So a donor that leaves the mix takes
     * the swatch colours that it alone gave with it.
     *
     * @param genome the genome; not changed
     * @param context the drive, the gene table, the editing values and the base species' facts
     * @return {@code genome} itself when the check refuses none of its colours, else a copy
     */
    public static DinoData withoutLockedColours(DinoData genome, EditContext context) {
        Map<VariantLayer, LayerColour> colours = genome.layerColours();
        Swatches rule = swatchRule(genome, context, baseDnaPercent(genome, context.drive()));
        if (colours.isEmpty() || rule == null) {
            return genome;
        }
        Map<VariantLayer, LayerColour> kept = new LinkedHashMap<>();
        for (Map.Entry<VariantLayer, LayerColour> colour : colours.entrySet()) {
            if (rule.allows(colour.getKey(), colour.getValue())) {
                kept.put(colour.getKey(), colour.getValue());
            }
        }
        return kept.size() == colours.size() ? genome : genome.withLayerColours(kept);
    }

    /**
     * Returns the colours of a donor's two swatches, the screen's and the check's one rule: the
     * first two of the colour set ({@link AnimalCard.ColourSet#ofCoat}) of its variant's coat; with
     * no variant, or a variant with no colour in the data, of its {@code base} coat, else of its
     * first coat with a colour; none for an animal with no gene data or no colour.
     *
     * @param data the donor's gene data, or null
     * @param variant the donor's variant id, or null
     * @return the colours as {@code 0xRRGGBB}; immutable
     */
    public static List<Integer> donorSwatchColours(
            @Nullable GeneData data, @Nullable String variant) {
        if (data == null) {
            return List.of();
        }
        List<Integer> coat = swatchCoat(data.colors(), variant);
        if (coat.isEmpty()) {
            return List.of();
        }
        AnimalCard.ColourSet set = AnimalCard.ColourSet.ofCoat(coat);
        return List.of(set.first(), set.second());
    }

    /** The coat that a donor's swatches show; empty when no coat has a colour. */
    private static List<Integer> swatchCoat(
            Map<String, List<Integer>> coats, @Nullable String variant) {
        if (variant != null) {
            List<Integer> own = coats.getOrDefault(AnimalVariants.coatKey(variant), List.of());
            if (!own.isEmpty()) {
                return own;
            }
        }
        List<Integer> base = coats.getOrDefault(BaseSpecies.BASE_LAYER, List.of());
        if (!base.isEmpty()) {
            return base;
        }
        for (List<Integer> coat : coats.values()) {
            if (!coat.isEmpty()) {
                return coat;
            }
        }
        return List.of();
    }

    /**
     * Returns the layers that a donor swatch may colour while the drive allows no colour of the
     * player's own ({@link #canColourFreely}; the donor swatches of the colour control): the first
     * two layers of the colour window's list ({@link #colourLayers}), so the first swatch goes on
     * the first listed layer and the second on the second. One layer when the list has no other, as
     * the base with an empty Phenotype order.
     *
     * @param genome the genome
     * @param species the facts of its base species
     * @return the layers, the base first when the species has it; immutable
     */
    public static List<VariantLayer> donorSwatchLayers(DinoData genome, BaseSpecies species) {
        List<VariantLayer> layers = colourLayers(genome, species);
        return layers.size() <= DONOR_SWATCH_LAYERS
                ? layers
                : List.copyOf(layers.subList(0, DONOR_SWATCH_LAYERS));
    }

    /**
     * Returns the colour layers of a genome in the order of the colour window's list (D811), the
     * one order of the window and of the donor swatches: the base of the base variant (the layer
     * picks' fixed base, else the variant that the animal draws, {@link Phenotype#modelVariant()})
     * when the species has that colour layer, then the Phenotype order of the layer picks; with no
     * layer picks, Belly and then the other layers of the drawn variant for the genome's gender
     * choice, in the order of the species file, without a layer that the whole set does not draw
     * ({@link BaseSpecies#wholeSetLayers}), such as a crest that was fitted to another model. Only
     * colour layers of the species ({@link BaseSpecies#isColourLayer}), no detail layer ({@link
     * #FIXED_COLOUR_LAYERS}) and no layer twice.
     *
     * @param genome the genome
     * @param species the facts of its base species
     * @return the layers, the base first when the species has it; immutable
     */
    public static List<VariantLayer> colourLayers(DinoData genome, BaseSpecies species) {
        Phenotype phenotype = genome.lookChoices().phenotype();
        String variant = phenotype.modelVariant();
        LayerPicks picks = phenotype.layers().orElse(null);
        String baseVariant =
                picks == null
                        ? variant
                        : picks.fixedLayers().getOrDefault(BaseSpecies.BASE_LAYER, variant);
        GenderChoice choice = genome.genderChoice();
        List<VariantLayer> layers = new ArrayList<>();
        VariantLayer base = new VariantLayer(baseVariant, BaseSpecies.BASE_LAYER);
        if (species.isColourLayer(base, choice)) {
            layers.add(base);
        }
        List<VariantLayer> drawn =
                picks == null ? wholeSetColours(variant, choice, species) : picks.order();
        for (VariantLayer key : drawn) {
            if (species.isColourLayer(key, choice)) {
                addListed(layers, key);
            }
        }
        return List.copyOf(layers);
    }

    /**
     * The colour entries of a whole variant but its base: its belly ({@link LookRows#isBelly}),
     * then the others in file order.
     */
    private static List<VariantLayer> wholeSetColours(
            String variant, GenderChoice choice, BaseSpecies species) {
        List<VariantLayer> ownRows = species.wholeSetLayers(variant, choice);
        List<VariantLayer> colours = new ArrayList<>();
        for (BaseSpecies.ColourLayer layer : species.colourLayers()) {
            VariantLayer key = layer.key();
            // Facts with no rows know only the entries of the file, so each of them counts.
            if (!key.variant().equals(variant)
                    || BaseSpecies.BASE_LAYER.equals(key.layer())
                    || (species.rows() != null && !ownRows.contains(key))) {
                continue;
            }
            if (LookRows.isBelly(species, key)) {
                colours.addFirst(key);
            } else {
                colours.add(key);
            }
        }
        return colours;
    }

    /** Adds a layer to the colour window's list unless it is a detail layer or already in it. */
    private static void addListed(List<VariantLayer> layers, VariantLayer key) {
        if (!FIXED_COLOUR_LAYERS.contains(key.layer()) && !layers.contains(key)) {
            layers.add(key);
        }
    }

    /** The base dinosaur's DNA percent on the drive, the sum of its variants; 0 with no base. */
    static double baseDnaPercent(DinoData wish, DriveData drive) {
        EntityType<?> base = wish.getBaseDino();
        return base == null ? 0 : drive.speciesHundredths(base) / HUNDREDTHS_PER_PERCENT;
    }

    /**
     * The values that no screen sends: one that is not a number, a share out of range, no dinosaur
     * base, a rolled value or an incubation value. The pigment genes and the pull of the fossil
     * biomes on them are the server's own, as what the hatch rolls is.
     */
    private static EditVerdict checkValues(DinoData wish, BaseSpecies base) {
        if (!isAllNumbers(wish)) {
            return EditVerdict.NOT_A_NUMBER;
        }
        if (!isWholeShare(wish.getBasePercentage())) {
            return EditVerdict.SHARE_NOT_WHOLE;
        }
        for (double share : wish.getEntityPercentages().values()) {
            if (!isWholeShare(share)) {
                return EditVerdict.SHARE_NOT_WHOLE;
            }
        }
        if (wish.getBaseDino() == null || !base.dinosaur()) {
            return EditVerdict.BASE_NOT_DINOSAUR;
        }
        if (!wish.variation().isEmpty()
                || !wish.pigment().equals(PigmentGenes.NORMAL)
                || !wish.pigmentPull().equals(PigmentPull.NONE)
                || wish.crest().isPresent()) {
            return EditVerdict.ROLLED_VALUE;
        }
        return isIncubating(wish) ? EditVerdict.INCUBATING : EditVerdict.OK;
    }

    private static boolean isAllNumbers(DinoData wish) {
        if (!Double.isFinite(wish.getBasePercentage())) {
            return false;
        }
        for (double share : wish.getEntityPercentages().values()) {
            if (!Double.isFinite(share)) {
                return false;
            }
        }
        for (double value : wish.getAdvancedGenes().values()) {
            if (!Double.isFinite(value)) {
                return false;
            }
        }
        return true;
    }

    /** Shares are whole percents (decision 8), so "adds up to 100" is exact. */
    private static boolean isWholeShare(double share) {
        return share >= 0 && share <= FULL_PERCENT && share == Math.rint(share);
    }

    /**
     * True when the wish holds an incubation progress or time: it differs from its own copy with
     * both at their value for "not incubating". {@link DinoData} has no getter of the time left.
     */
    private static boolean isIncubating(DinoData wish) {
        DinoData idle = wish.copy();
        idle.setIncubationProgress(NOT_INCUBATING);
        idle.setIncubationTimeLeft(NOT_INCUBATING);
        return !idle.equals(wish);
    }

    /**
     * The shares and the donors of the mix. Each donor reason is checked over every donor before
     * the next one, so the order of the mix's map never picks the reason.
     */
    private static EditVerdict checkMix(DinoData wish, EditContext context, double baseDna) {
        Map<DinoData.EntityInfo, Double> donors = wish.getEntityPercentages();
        double total = wish.getBasePercentage();
        for (double share : donors.values()) {
            total += share;
        }
        if (Double.compare(total, FULL_PERCENT) != 0) {
            return EditVerdict.SHARES_NOT_ONE_HUNDRED;
        }
        if (wish.getBasePercentage() < context.gates().baseMinShare()) {
            return EditVerdict.BASE_BELOW_MIN_SHARE;
        }
        if (donors.size() > donorSlots(baseDna, context.gates())) {
            return EditVerdict.TOO_MANY_DONORS;
        }
        for (double share : donors.values()) {
            if (share > context.gates().donorMaxShare()) {
                return EditVerdict.DONOR_ABOVE_MAX_SHARE;
            }
        }
        return checkDonorAnimals(donors.keySet(), context);
    }

    /** The donor animals: each on the drive, each with gene data, each once. */
    private static EditVerdict checkDonorAnimals(
            Set<DinoData.EntityInfo> donors, EditContext context) {
        for (DinoData.EntityInfo donor : donors) {
            if (!isOnDrive(donor, context.drive())) {
                return EditVerdict.DONOR_NOT_ON_DRIVE;
            }
        }
        for (DinoData.EntityInfo donor : donors) {
            if (context.table().of(donor.type()) == null) {
                return EditVerdict.DONOR_WITHOUT_GENE_DATA;
            }
        }
        Set<EntityType<?>> animals = new HashSet<>();
        for (DinoData.EntityInfo donor : donors) {
            if (!animals.add(donor.type())) {
                return EditVerdict.DONOR_LISTED_TWICE;
            }
        }
        return EditVerdict.OK;
    }

    /**
     * True when the drive has DNA of the donor's own entry. The entry under the donor's key must be
     * of its type and variant: the key joins the two, so another animal can have the same key (the
     * zombie with the variant "horse" and the zombie horse).
     */
    private static boolean isOnDrive(DinoData.EntityInfo donor, DriveData drive) {
        EntityType<?> type = donor.type();
        if (type == null) {
            return false;
        }
        DriveData.Entry entry = drive.entry(DNAData.createStorageKey(type, donor.variant()));
        return entry != null
                && entry.entityType() == type
                && Objects.equals(entry.variant(), donor.variant())
                && entry.percentHundredths() > 0;
    }

    /**
     * The gene values. Only a number gene takes one: an unknown gene would crash the Sequencer's
     * save, and the old gender gene would pick the gender past the gender rule. A value of 0 is no
     * edit (D576), as the legacy page's gene button writes it. Each reason is checked over every
     * edit before the next one, so the order of the map never picks the reason.
     */
    private static EditVerdict checkGeneEdits(
            DinoData wish, EditContext context, double baseDna, GenderChoice storedChoice) {
        List<Map.Entry<Genes.Gene, Double>> edits = new ArrayList<>();
        for (Map.Entry<Genes.Gene, Double> value : wish.getAdvancedGenes().entrySet()) {
            Genes.Gene gene = value.getKey();
            if (gene == null || gene.kind() != GeneKind.NUMBER) {
                return EditVerdict.GENE_NOT_EDITABLE;
            }
            if (value.getValue() != 0) {
                edits.add(value);
            }
        }
        GenderChoice choice = wish.genderChoice();
        if (edits.isEmpty() && (choice == GenderChoice.RANDOM || choice == storedChoice)) {
            return EditVerdict.OK;
        }
        EditGates gates = context.gates();
        if (!canEdit(baseDna, gates)) {
            return EditVerdict.EDIT_BELOW_THRESHOLD;
        }
        if (context.base().noDonorJump() && hasGene(edits, JUMP_GENE)) {
            return EditVerdict.NO_JUMP_FOR_SPECIES;
        }
        for (Map.Entry<Genes.Gene, Double> edit : edits) {
            if (!isIsolated(context.drive(), edit.getKey(), context.table())) {
                return EditVerdict.GENE_NOT_ISOLATED;
            }
        }
        int range = sliderRangePercent(baseDna, gates);
        for (Map.Entry<Genes.Gene, Double> edit : edits) {
            if (Math.abs(edit.getValue()) > range) {
                return EditVerdict.EDIT_OUT_OF_RANGE;
            }
        }
        return !canEditAttackDefense(baseDna, gates) && hasAttackOrDefense(edits)
                ? EditVerdict.ATTACK_DEFENSE_BELOW_THRESHOLD
                : EditVerdict.OK;
    }

    private static boolean hasGene(List<Map.Entry<Genes.Gene, Double>> edits, String name) {
        for (Map.Entry<Genes.Gene, Double> edit : edits) {
            if (name.equals(edit.getKey().name())) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasAttackOrDefense(List<Map.Entry<Genes.Gene, Double>> edits) {
        for (Map.Entry<Genes.Gene, Double> edit : edits) {
            if (edit.getKey().attackOrDefense()) {
                return true;
            }
        }
        return false;
    }

    /** The edit slots of the base species on the drive (D576, D577) and the special slots. */
    private static EditVerdict checkSlots(DinoData wish, EditContext context, double baseDna) {
        EditGates gates = context.gates();
        if (wish.editCount() > editSlots(context.drive().cloneCount(wish.getBaseDino()), gates)) {
            return EditVerdict.TOO_MANY_EDITS;
        }
        List<String> specials = wish.lookChoices().specialGenes();
        if (specials.size() > specialSlots(baseDna, gates)) {
            return EditVerdict.TOO_MANY_SPECIAL_GENES;
        }
        return Set.copyOf(specials).size() == specials.size()
                ? EditVerdict.OK
                : EditVerdict.SPECIAL_GENE_TWICE;
    }

    /**
     * The horn lists, the special genes and the Phenotype gene. A horn, special or pigment pick
     * that its list does not hold is refused as closed: only the Triceratops lists horns, and the
     * Parasaurolophus its crests in their place; F2.7 fills the special genes (decision 12), and a
     * drive unlocks each pigment condition by a hatch. A forged id would take an edit slot that no
     * control can give back.
     */
    private static EditVerdict checkLooks(
            DinoData wish, DinoData drawn, EditContext context, double baseDna) {
        LookChoices look = wish.lookChoices();
        BaseSpecies species = context.base();
        EditGates gates = context.gates();
        boolean hornsClosed =
                (look.hornSet().isPresent()
                                && !isOpen(LookChoice.HORN_SET, baseDna, species, gates))
                        || (look.hornColour().isPresent()
                                && !isOpen(LookChoice.HORN_COLOUR, baseDna, species, gates))
                        || (look.yellowTips().isPresent()
                                && !isOpen(LookChoice.YELLOW_TIPS, baseDna, species, gates));
        String hornSet = look.hornSet().orElse(null);
        String hornColour = look.hornColour().orElse(null);
        String yellowTips = look.yellowTips().map(HornLook::tipsEntry).orElse(null);
        boolean unlisted =
                !isListed(hornSet, LookChoice.HORN_SET, species)
                        || !isListed(hornColour, LookChoice.HORN_COLOUR, species)
                        || !isListed(yellowTips, LookChoice.YELLOW_TIPS, species)
                        || !lookEntries(LookChoice.SPECIAL_GENE, species)
                                .containsAll(look.specialGenes());
        if (hornsClosed || unlisted) {
            return EditVerdict.LOOK_CLOSED;
        }
        Phenotype phenotype = look.phenotype();
        if (phenotype.equals(Phenotype.NONE)) {
            return EditVerdict.OK;
        }
        PigmentCondition pigment = phenotype.pigment().orElse(null);
        boolean isLocked =
                pigment != null
                        && !pigmentEntries(wish.getBaseDino(), context.drive()).contains(pigment);
        if (isLocked || !isOpen(LookChoice.PHENOTYPE, baseDna, species, gates)) {
            return EditVerdict.LOOK_CLOSED;
        }
        if (!hasOnlyVariantsOf(phenotype, species)) {
            return EditVerdict.PHENOTYPE_UNKNOWN_VARIANT;
        }
        return phenotype
                .layers()
                .map(picks -> checkLayerPicks(picks, drawn, context))
                .orElse(EditVerdict.OK);
    }

    /** True for no pick, or a pick that the look list holds ({@link #lookEntries}). */
    private static boolean isListed(@Nullable String pick, LookChoice choice, BaseSpecies species) {
        return pick == null || lookEntries(choice, species).contains(pick);
    }

    /**
     * True when the Variant pick and the variant of each fixed layer are skin sets of the species
     * ({@link BaseSpecies#hasVariant}). Checked over every fixed layer before any other layer
     * fault, so the order of the map never picks the reason.
     */
    private static boolean hasOnlyVariantsOf(Phenotype phenotype, BaseSpecies species) {
        if (!phenotype.variant().map(species::hasVariant).orElse(true)) {
            return false;
        }
        LayerPicks picks = phenotype.layers().orElse(null);
        if (picks == null) {
            return true;
        }
        for (String variant : picks.fixedLayers().values()) {
            if (!species.hasVariant(variant)) {
                return false;
            }
        }
        return true;
    }

    /**
     * The layer picks of a mixed look (D811), whose variants {@link #hasOnlyVariantsOf} checked: a
     * sure sex, every variant hatched on the drive, and only layers with a file for the model that
     * the animal draws ({@link BaseSpecies#availableLayers}): an order of any number of pattern
     * layers and one layer at most of each part of the body, such as the belly and the crest
     * ({@link LookRows#partOf}), none of them twice and never the base, and as the fixed layers a
     * base, or a detail layer that the animal draws, in the colour of a variant that has it ({@link
     * BaseSpecies#isDetailPick}). So a pattern of either sex and an unknown name are refused among
     * the fixed layers.
     *
     * @param drawn the wish on the server's skin: its Variant pick, or the biome with no pick,
     *     gives the model
     */
    private static EditVerdict checkLayerPicks(
            LayerPicks picks, DinoData drawn, EditContext context) {
        GenderChoice choice = drawn.genderChoice();
        if (choice == GenderChoice.RANDOM) {
            return EditVerdict.PHENOTYPE_GENDER_RANDOM;
        }
        BaseSpecies species = context.base();
        if (firstUnhatched(drawn, species, context.drive()).isPresent()) {
            return EditVerdict.PHENOTYPE_NOT_HATCHED;
        }
        Phenotype look = NamedVariants.withBiomeVariant(drawn, context).lookChoices().phenotype();
        String worn = look.modelVariant();
        List<VariantLayer> available = species.availableLayers(worn, choice);
        Set<VariantLayer> on = new HashSet<>();
        Set<String> parts = new HashSet<>();
        for (VariantLayer layer : picks.order()) {
            if (BaseSpecies.BASE_LAYER.equals(layer.layer())
                    || !available.contains(layer)
                    || !on.add(layer)) {
                return EditVerdict.PHENOTYPE_LAYER_INVALID;
            }
            String part = LookRows.partOf(species, layer);
            if (part != null && !parts.add(part)) {
                return EditVerdict.PHENOTYPE_LAYER_INVALID;
            }
        }
        for (Map.Entry<String, String> fixed : picks.fixedLayers().entrySet()) {
            VariantLayer layer = new VariantLayer(fixed.getValue(), fixed.getKey());
            boolean allowed =
                    BaseSpecies.BASE_LAYER.equals(fixed.getKey())
                            ? available.contains(layer)
                            : species.isDetailPick(worn, layer, choice);
            if (!allowed) {
                return EditVerdict.PHENOTYPE_LAYER_INVALID;
            }
        }
        return EditVerdict.OK;
    }

    /**
     * Returns the first variant the drive still needs for layer picks, in species order.
     *
     * @param wish the genome whose base is being edited
     * @param species the base species' look facts
     * @param drive the drive in the slot
     * @return the missing variant, including the empty id for the base set, or empty if all hatched
     */
    public static Optional<String> firstUnhatched(
            DinoData wish, BaseSpecies species, DriveData drive) {
        for (String variant : species.variants()) {
            if (wish.getBaseDino() == null || drive.hatched(wish.getBaseDino(), variant) < 1) {
                return Optional.of(variant);
            }
        }
        return Optional.empty();
    }

    /**
     * The layer colours, in the plan's order: while the drive allows no colour of the player's own
     * ({@link #canColourFreely}), each a donor swatch ({@link #swatchRule}); then each on a colour
     * layer of the species for the chosen sex, which also bounds their count.
     */
    private static EditVerdict checkColours(DinoData wish, EditContext context, double baseDna) {
        Map<VariantLayer, LayerColour> colours = wish.layerColours();
        if (colours.isEmpty()) {
            return EditVerdict.OK;
        }
        Swatches rule = swatchRule(wish, context, baseDna);
        if (rule != null) {
            for (Map.Entry<VariantLayer, LayerColour> colour : colours.entrySet()) {
                if (!rule.allows(colour.getKey(), colour.getValue())) {
                    return EditVerdict.COLOUR_LOCKED;
                }
            }
        }
        BaseSpecies species = context.base();
        for (VariantLayer layer : colours.keySet()) {
            if (!species.isColourLayer(layer, wish.genderChoice())) {
                return EditVerdict.COLOUR_LAYER_UNKNOWN;
            }
        }
        return EditVerdict.OK;
    }

    /**
     * The donor swatch rule, or null with free colours ({@link #canColourFreely}): each picked
     * colour ({@link LayerColour#picked}) is a donor swatch on a swatch layer of the drawn variant.
     */
    private static @Nullable Swatches swatchRule(
            DinoData genome, EditContext context, double baseDna) {
        if (canColourFreely(context.drive(), baseDna, context.gates())) {
            return null;
        }
        DinoData drawn = NamedVariants.withBiomeVariant(genome, context);
        return new Swatches(
                donorSwatchLayers(drawn, context.base()), donorSwatches(drawn, context.table()));
    }

    /**
     * The colours that a donor swatch sets: the swatch colours ({@link #donorSwatchColours}) of
     * each donor with a share above 0, by its variant, at full saturation, opacity and tint
     * strength ({@link LayerColour#of}). A donor at 0 % is on its way out of the mix and gives
     * none.
     */
    private static Set<LayerColour> donorSwatches(DinoData genome, GeneTable table) {
        Set<LayerColour> swatches = new HashSet<>();
        for (Map.Entry<DinoData.EntityInfo, Double> donor :
                genome.getEntityPercentages().entrySet()) {
            if (donor.getValue() > 0) {
                DinoData.EntityInfo animal = donor.getKey();
                for (int rgb : donorSwatchColours(table.of(animal.type()), animal.variant())) {
                    swatches.add(LayerColour.of(rgb));
                }
            }
        }
        return swatches;
    }

    /**
     * What a donor swatch may set while colours of the player's own are locked.
     *
     * @param layers the swatch layers, the first one first
     * @param colours the colours of the donors' swatches
     */
    private record Swatches(List<VariantLayer> layers, Set<LayerColour> colours) {
        /** True when the picked colour is a donor swatch and the layer a swatch layer. */
        boolean allows(VariantLayer layer, LayerColour colour) {
            return this.layers.contains(layer) && this.colours.contains(colour.picked());
        }
    }
}
