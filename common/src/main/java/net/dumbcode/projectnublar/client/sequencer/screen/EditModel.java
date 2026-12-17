package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.Function;
import net.dumbcode.projectnublar.api.dinosaur.BaseSpecies;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.EditContext;
import net.dumbcode.projectnublar.api.dinosaur.EditRules;
import net.dumbcode.projectnublar.api.dinosaur.EditVerdict;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.GenderChoice;
import net.dumbcode.projectnublar.api.dinosaur.GeneValues;
import net.dumbcode.projectnublar.api.dinosaur.GenomeRisk;
import net.dumbcode.projectnublar.api.dinosaur.LookChoice;
import net.dumbcode.projectnublar.api.dinosaur.Risk;
import net.dumbcode.projectnublar.api.gene.GeneKind;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.config.EditGates;
import net.dumbcode.projectnublar.config.RiskCoefficients;
import net.dumbcode.projectnublar.gui.widget.ColourSwatch;
import net.dumbcode.projectnublar.gui.widget.MixBar;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/**
 * Everything the Edit tab shows of one candidate genome: the base and donor rows, the open and the
 * locked donor row, the parts of the DNA mix bar, the gene values, the risk, the gene and look bars
 * that can be edited, whether the gender pick is sure, the edit slots used and free, and the
 * verdict of the server's own check ({@link EditRules#check}). The values that follow from the
 * genome read it with the sure flag that the server sets from the drive; the check reads the
 * candidate as it is, as the server reads the wish. The page builds a new model when the candidate,
 * the drive in the slot or the gene table changes, never per frame, and every part of the page
 * reads the same model, so a click shows all its results in the same frame.
 *
 * <p>The candidate is a copy of the Sequencer's genome that the page's controls change; the static
 * methods here make the next candidate. Shares are whole percents: the base share is the base
 * dinosaur's part of the mix, the donor shares are in the genome's donor map, and they add up to
 * 100 (decision 8). Immutable.
 */
final class EditModel {
    /** The screen's cyan-to-blue set of the base dinosaur, never its skin colours (D300). */
    static final ColourSwatch BASE_COLOURS = new ColourSwatch(0xFF7FE6F7, 0xFF3FA6E0, 0xFF2E6FD0);

    /** The share that a new donor starts at, from the base: the approved mock-up's 10 %. */
    static final int NEW_DONOR_SHARE = 10;

    private static final int FULL_PERCENT = 100;
    private static final double HUNDREDTHS_PER_PERCENT = 100.0;
    private static final String JUMP_GENE = "jump";

    /** The donor rows in a fixed order, by entity id, so a row does not move while it changes. */
    private static final Comparator<MixRow> DONOR_ORDER =
            Comparator.comparing(row -> EntityType.getKey(row.animal()).toString());

    private final DinoData candidate;
    private final List<MixRow> mixRows;
    private final List<MixBar.Part> mixParts;
    private final int donorSlots;
    private final boolean slidersMove;
    private final int lowestBaseShare;
    private final OptionalInt lockedRowOpensAt;
    private final GeneValues geneValues;
    private final Risk risk;
    private final boolean noDonorJump;
    private final Set<Genes.Gene> openGenes;
    private final Set<LookChoice> openLooks;
    private final boolean genderSure;
    private final int editsUsed;
    private final int editSlots;
    private final EditVerdict verdict;
    private final Sources sources;
    private final double baseDnaPercent;

    private EditModel(DinoData candidate, Sources sources) {
        this.candidate = candidate;
        this.sources = sources;
        EditGates gates = sources.gates();
        EntityType<?> base = candidate.getBaseDino();
        double baseDna =
                base == null ? 0 : sources.drive().speciesHundredths(base) / HUNDREDTHS_PER_PERCENT;
        this.baseDnaPercent = baseDna;
        this.mixRows = mixRowsOf(candidate, sources.colours());
        this.mixParts = mixPartsOf(this.mixRows);
        this.donorSlots = EditRules.donorSlots(baseDna, gates);
        this.slidersMove = EditRules.canClone(baseDna, gates);
        this.lowestBaseShare = lowestBaseShare(candidate, gates);
        this.lockedRowOpensAt = lockedRowOpensAt(this.donorSlots, gates);
        // The derived values read the genome as the server would store it: the sure flag from the
        // drive and its edit slots. The check reads the candidate as the server reads the wish.
        this.genderSure = EditRules.storedSure(candidate, sources.drive(), gates);
        DinoData stored = candidate.withGenderChoice(candidate.genderChoice(), this.genderSure);
        this.geneValues =
                GeneValues.of(
                        stored,
                        sources.table(),
                        sources.base().noDonorJump(),
                        gates,
                        sources.risk());
        this.risk = GenomeRisk.evaluate(stored, sources.risk());
        this.noDonorJump = sources.base().noDonorJump();
        this.editsUsed = stored.editCount();
        this.openGenes = openGenesOf(baseDna, sources);
        this.openLooks = openLooksOf(baseDna, sources);
        this.editSlots =
                base == null ? 0 : EditRules.editSlots(sources.drive().cloneCount(base), gates);
        this.verdict = EditRules.check(candidate, context());
    }

    /**
     * Builds the model of a candidate.
     *
     * @param candidate the candidate genome; the model keeps its own copy
     * @param sources what the page knows besides the candidate
     * @return the model
     * @throws NullPointerException if an argument is null
     * @throws IllegalArgumentException if a donor share is below 0 or not a number
     */
    static EditModel of(DinoData candidate, Sources sources) {
        Objects.requireNonNull(sources, "sources");
        return new EditModel(candidate.copy(), sources);
    }

    private static List<MixRow> mixRowsOf(
            DinoData candidate, Function<DinoData.EntityInfo, ColourSwatch> colours) {
        List<MixRow> donors = new ArrayList<>();
        for (Map.Entry<DinoData.EntityInfo, Double> entry :
                candidate.getEntityPercentages().entrySet()) {
            DinoData.EntityInfo donor = entry.getKey();
            if (donor.type() != null) {
                int share = (int) Math.round(entry.getValue());
                donors.add(
                        new MixRow(
                                donor.type(), donor.variant(), share, colours.apply(donor), false));
            }
        }
        donors.sort(DONOR_ORDER);
        List<MixRow> rows = new ArrayList<>(donors.size() + 1);
        EntityType<?> base = candidate.getBaseDino();
        if (base != null) {
            int share = (int) Math.round(candidate.getBasePercentage());
            rows.add(new MixRow(base, null, share, BASE_COLOURS, true));
        }
        rows.addAll(donors);
        return List.copyOf(rows);
    }

    private static List<MixBar.Part> mixPartsOf(List<MixRow> rows) {
        List<MixBar.Part> parts = new ArrayList<>(rows.size());
        for (MixRow row : rows) {
            if (row.share() > 0) {
                parts.add(new MixBar.Part(row.colours(), row.share()));
            }
        }
        return List.copyOf(parts);
    }

    /** The DNA percent of the next donor slot, or none when all of them are open. */
    private static OptionalInt lockedRowOpensAt(int donorSlots, EditGates gates) {
        List<Integer> thresholds = gates.donorSlotThresholds();
        return donorSlots < thresholds.size()
                ? OptionalInt.of(thresholds.get(donorSlots))
                : OptionalInt.empty();
    }

    /**
     * The genes whose bar the Advanced view opens, by the gates of {@link EditRules}: a number gene
     * from the edit threshold when the drive has isolated it, attack and defense from their own
     * threshold, and no jump for a species that takes none; the colour gene where the server allows
     * colours of the player's own ({@link EditRules#canColourFreely}): isolated, from the edit
     * threshold; the gender bar from the edit threshold, as every bar is locked below it. Which
     * gender picks its control offers is the gene control's rule (Task 19).
     */
    private static Set<Genes.Gene> openGenesOf(double baseDna, Sources sources) {
        EditGates gates = sources.gates();
        Set<Genes.Gene> open = new HashSet<>();
        for (Genes.Gene gene : GeneInit.getList()) {
            boolean isolated = EditRules.isIsolated(sources.drive(), gene, sources.table());
            boolean opens =
                    switch (gene.kind()) {
                        case NUMBER ->
                                isolated
                                        && EditRules.canEdit(baseDna, gates)
                                        && (!gene.attackOrDefense()
                                                || EditRules.canEditAttackDefense(baseDna, gates))
                                        && !gainsNothing(gene, sources.base().noDonorJump());
                        case COLOUR -> EditRules.canColourFreely(sources.drive(), baseDna, gates);
                        case GENDER -> EditRules.canEdit(baseDna, gates);
                    };
            if (opens) {
                open.add(gene);
            }
        }
        return Set.copyOf(open);
    }

    /**
     * Whether a base species gains nothing in a gene: the jump of a species that takes no jump from
     * a donor, a roll or an edit (D575), as {@link GeneValues} reads it.
     */
    private static boolean gainsNothing(Genes.Gene gene, boolean noDonorJump) {
        return noDonorJump && JUMP_GENE.equals(gene.name());
    }

    /** The look lists whose bar the Advanced view opens ({@link EditRules#isOpen}). */
    private static Set<LookChoice> openLooksOf(double baseDna, Sources sources) {
        Set<LookChoice> open = EnumSet.noneOf(LookChoice.class);
        for (LookChoice choice : LookChoice.values()) {
            if (EditRules.isOpen(choice, baseDna, sources.base(), sources.gates())) {
                open.add(choice);
            }
        }
        return Collections.unmodifiableSet(open);
    }

    /**
     * Returns a genome in the form that the Edit page writes (decision 8): the base species' share
     * as the base share and only the donors in the donor map. The legacy page kept the base species
     * in the donor map; its entry becomes the base share. Each donor share becomes a whole percent,
     * a donor of no share or no animal leaves, and the base share is what the donors leave of 100.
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
     */
    static DinoData toNewForm(DinoData genome, EditGates gates) {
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
        // The largest shares first, equal shares in the order of their animal's id.
        ranked.sort(
                Map.Entry.<DinoData.EntityInfo, Integer>comparingByValue()
                        .reversed()
                        .thenComparing(
                                entry -> EntityType.getKey(entry.getKey().type()).toString()));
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
     * Female. The pick is not sure; the server sets the sure flag.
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

    /**
     * Returns a clean genome of a base dinosaur (D840): the base at 100 %, with no donor, edit,
     * colour, gender pick or look pick. The server stores the same form ({@link
     * DefaultBase#cleanGenome}).
     *
     * @param base the base dinosaur
     * @return a new genome
     * @throws NullPointerException if {@code base} is null
     */
    static DinoData cleanGenome(EntityType<?> base) {
        return DefaultBase.cleanGenome(base);
    }

    /** A share rounded to a whole percent from 0 to 100; 0 for one that is not a number. */
    private static int wholeShare(double share) {
        return Double.isFinite(share) ? Math.clamp(Math.round(share), 0, FULL_PERCENT) : 0;
    }

    /**
     * Returns the most share that a donor can have in the candidate: its own share and what the
     * base can give above {@link EditGates#baseMinShare()}, at most {@link
     * EditGates#donorMaxShare()}. The end of the donor's slider.
     *
     * @param candidate the candidate of the new form ({@link #toNewForm}); not changed
     * @param donor the donor animal; one that is not in the mix has a share of 0
     * @param gates the editing values
     * @return the share in whole percent
     */
    static int mostDonorShare(DinoData candidate, DinoData.EntityInfo donor, EditGates gates) {
        int current = (int) Math.round(candidate.getEntityPercentage(donor));
        int base = (int) Math.round(candidate.getBasePercentage());
        return Math.min(gates.donorMaxShare(), current + Math.max(0, base - gates.baseMinShare()));
    }

    /**
     * Returns the candidate with a donor at a new share, which it takes from the base or gives back
     * to it, so the shares still add up to 100. A new donor joins the mix. The share stops at
     * {@link #mostDonorShare}. A donor moved to 0 stays in the mix at 0; the page takes it out when
     * the player lets go.
     *
     * @param candidate the candidate of the new form ({@link #toNewForm}); not changed
     * @param donor the donor animal
     * @param wantedShare the share that the player asks for, in whole percent
     * @param gates the editing values
     * @return a new candidate
     * @throws NullPointerException if an argument is null
     */
    static DinoData withDonorShare(
            DinoData candidate, DinoData.EntityInfo donor, int wantedShare, EditGates gates) {
        Objects.requireNonNull(donor, "donor");
        DinoData next = candidate.copy();
        int current = (int) Math.round(next.getEntityPercentage(donor));
        int base = (int) Math.round(next.getBasePercentage());
        int share = Math.clamp(wantedShare, 0, mostDonorShare(candidate, donor, gates));
        next.addEntity(donor, share);
        next.setBasePercentage(base + current - share);
        return next;
    }

    /**
     * Returns the lowest share that the base's slider can reach: the share at which the largest
     * donor, grown in proportion with the others, reaches {@link EditGates#donorMaxShare()}, but
     * never below {@link EditGates#baseMinShare()}. It is 100 with no donor share, and never above
     * the own share of a base that has its least share.
     *
     * @param candidate the candidate of the new form ({@link #toNewForm}); not changed
     * @param gates the editing values
     */
    static int lowestBaseShare(DinoData candidate, EditGates gates) {
        int total = 0;
        int largest = 0;
        for (double share : candidate.getEntityPercentages().values()) {
            int whole = (int) Math.round(share);
            total += whole;
            largest = Math.max(largest, whole);
        }
        if (largest <= 0) {
            return FULL_PERCENT;
        }
        long most = Math.min(FULL_PERCENT, (long) total * gates.donorMaxShare() / largest);
        return Math.max(gates.baseMinShare(), FULL_PERCENT - (int) Math.max(total, most));
    }

    /**
     * Returns the candidate with the base at a new share, and each donor changed in proportion to
     * its share in {@code start}, so the shares still add up to 100 (this plan's default for a drag
     * of the base's slider). The base stops at {@link #lowestBaseShare} and at 100; a donor that
     * reaches 0 stays in the mix at 0 until the player lets go. The donors' whole percents are
     * found by the largest remainder, so their sum is exact.
     *
     * @param start the candidate when the drag began, of the new form; not changed
     * @param wantedShare the base share that the player asks for, in whole percent
     * @param gates the editing values
     * @return a new candidate
     */
    static DinoData withBaseShare(DinoData start, int wantedShare, EditGates gates) {
        DinoData next = start.copy();
        shareOut(next, Math.clamp(wantedShare, lowestBaseShare(start, gates), FULL_PERCENT));
        return next;
    }

    /**
     * Gives the base of a candidate a share and the donors the rest, in proportion to the shares
     * that they have. A candidate with no donor share stays as it is.
     */
    private static void shareOut(DinoData candidate, int base) {
        List<Map.Entry<DinoData.EntityInfo, Double>> donors =
                new ArrayList<>(candidate.getEntityPercentages().entrySet());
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

    /**
     * Returns the candidate without its donors at 0 %: a donor that the player lets go at 0 %
     * leaves the mix. The base share stays. While the drive allows no colour of the player's own,
     * the donor swatch colours that only a leaving donor gave leave with it ({@link
     * EditRules#withoutLockedColours}), so an applied swatch never keeps its donor in the mix.
     *
     * @return a new candidate
     */
    DinoData withoutEmptyDonors() {
        DinoData next = this.candidate.copy();
        next.getEntityPercentages().values().removeIf(share -> Math.round(share) <= 0);
        return EditRules.withoutLockedColours(next, context());
    }

    /**
     * Returns the candidate without one of its donors: the base gets the donor's share. While the
     * drive allows no colour of the player's own, the donor swatch colours that only this donor
     * gave leave with it, as in {@link #withoutEmptyDonors}.
     *
     * @param donor the donor that leaves; one that is not in the mix changes nothing
     * @return a new candidate
     * @throws NullPointerException if {@code donor} is null
     */
    DinoData withoutDonor(DinoData.EntityInfo donor) {
        Objects.requireNonNull(donor, "donor");
        DinoData next = this.candidate.copy();
        Double share = next.getEntityPercentages().remove(donor);
        if (share != null) {
            next.setBasePercentage(next.getBasePercentage() + share);
        }
        return EditRules.withoutLockedColours(next, context());
    }

    /**
     * Returns the share that a new donor starts at: {@link #NEW_DONOR_SHARE}, or less when the
     * server's {@link EditGates#donorMaxShare()} is lower.
     *
     * @param gates the editing values
     */
    static int newDonorShare(EditGates gates) {
        return Math.min(NEW_DONOR_SHARE, gates.donorMaxShare());
    }

    /**
     * Returns true when the base of a candidate can give a new donor a share: the base has more
     * than {@link EditGates#baseMinShare()}.
     *
     * @param candidate the candidate of the new form; not changed
     * @param gates the editing values
     */
    static boolean canAddDonor(DinoData candidate, EditGates gates) {
        return Math.round(candidate.getBasePercentage()) > gates.baseMinShare();
    }

    /**
     * Returns the candidate with a picked donor: in the place of {@code replaced} with its share,
     * or as a new donor when there is no {@code replaced} donor in the candidate. A new donor takes
     * {@link #newDonorShare} from the base, or less when the base can give only less ({@link
     * #mostDonorShare}). When the base can give nothing ({@link #canAddDonor}), the candidate comes
     * back unchanged: the candidate can change while the picker is open.
     *
     * @param candidate the candidate of the new form; not changed
     * @param replaced the donor that the pick swaps out, or null for a new donor
     * @param picked the picked animal
     * @param gates the editing values
     * @return a new candidate, or {@code candidate} itself when no donor can join
     * @throws NullPointerException if {@code picked} is null
     */
    static DinoData withDonor(
            DinoData candidate,
            DinoData.@Nullable EntityInfo replaced,
            DinoData.EntityInfo picked,
            EditGates gates) {
        Objects.requireNonNull(picked, "picked");
        DinoData next = candidate.copy();
        Double share = replaced == null ? null : next.getEntityPercentages().remove(replaced);
        if (share != null) {
            next.addEntity(picked, share);
            return next;
        }
        if (!canAddDonor(candidate, gates)) {
            return candidate;
        }
        return withDonorShare(candidate, picked, newDonorShare(gates), gates);
    }

    /**
     * Returns the candidate with another base dinosaur: a clean genome of it ({@link #cleanGenome},
     * D840), because no donor, edit, colour or look pick of one species carries to another.
     *
     * @param candidate the candidate; not changed
     * @param base the picked dinosaur
     * @return a new candidate, or {@code candidate} itself when {@code base} is its base already
     * @throws NullPointerException if {@code base} is null
     */
    static DinoData withBase(DinoData candidate, EntityType<?> base) {
        Objects.requireNonNull(base, "base");
        return base == candidate.getBaseDino() ? candidate : cleanGenome(base);
    }

    /**
     * Returns the key of a donor of the candidate, with its variant, or null when the animal is no
     * donor.
     *
     * @param candidate the candidate
     * @param animal the donor animal
     */
    static DinoData.@Nullable EntityInfo donorKey(DinoData candidate, EntityType<?> animal) {
        for (DinoData.EntityInfo key : candidate.getEntityPercentages().keySet()) {
            if (key.type() == animal) {
                return key;
            }
        }
        return null;
    }

    /** Returns a copy of the candidate genome, which the page sends to the server. */
    DinoData candidate() {
        return this.candidate.copy();
    }

    /** The same snapshot that the server check and the open bars read. */
    Sources sources() {
        return this.sources;
    }

    /** The base species' DNA on the drive, independent of its share in the mix. */
    double baseDnaPercent() {
        return this.baseDnaPercent;
    }

    /**
     * Returns true when the page may send the candidate: the server's check passes it ({@link
     * #verdictAgainst}), and it differs from the Sequencer's genome. A candidate that the server
     * would refuse is never sent.
     *
     * @param serverGenome the Sequencer's genome as the client has it
     */
    boolean isSendable(DinoData serverGenome) {
        return !this.candidate.equals(serverGenome)
                && verdictAgainst(serverGenome) == EditVerdict.OK;
    }

    /**
     * Returns the verdict of the server's check for the candidate as the server runs it: with the
     * gender choice that the Sequencer's genome holds, which the server keeps below the edit
     * threshold ({@link EditRules#check(DinoData, EditContext, GenderChoice)}).
     *
     * @param serverGenome the Sequencer's genome as the client has it
     */
    EditVerdict verdictAgainst(DinoData serverGenome) {
        // Only the edit threshold can depend on the choice already stored by the server.
        if (this.verdict != EditVerdict.EDIT_BELOW_THRESHOLD) {
            return this.verdict;
        }
        return EditRules.check(this.candidate, context(), serverGenome.genderChoice());
    }

    /**
     * Returns true when the slot of the candidate's sure gender pick is the only thing over the
     * edit slots: the server's check refuses it for too many edits, and passes it with the pick's
     * slot counted as the stored genome holds it ({@link EditRules#checkWithStoredSure}). A drive
     * that reaches the gender sure threshold makes a Male or Female sure only with a slot free for
     * it (D576, {@link EditRules#storedSure}); the pick and its layer picks stay. Its next send
     * must free a slot or pick Random.
     *
     * @param serverGenome the Sequencer's genome as the client has it
     */
    boolean isOverSlotsOnlyBySurePick(DinoData serverGenome) {
        if (verdictAgainst(serverGenome) != EditVerdict.TOO_MANY_EDITS) {
            return false;
        }
        GenderChoice stored = serverGenome.genderChoice();
        return EditRules.checkWithStoredSure(this.candidate, context(), stored) == EditVerdict.OK;
    }

    /**
     * Returns true when locked colours are the only thing that the server's check refuses, with the
     * slot of a sure gender pick counted as the stored genome holds it ({@link
     * EditRules#checkWithStoredSure}): such as a colour that its donor gave in an older version but
     * not by its own variant, or a colour of the player's own on a drive with no Colour gene.
     *
     * @param serverGenome the Sequencer's genome as the client has it
     */
    boolean isRefusedOnlyForLockedColours(DinoData serverGenome) {
        GenderChoice stored = serverGenome.genderChoice();
        return EditRules.checkWithStoredSure(this.candidate, context(), stored)
                == EditVerdict.COLOUR_LOCKED;
    }

    /**
     * Returns the candidate without the colours that the drive locks ({@link
     * EditRules#withoutLockedColours}); every other edit stays.
     *
     * @return a new candidate
     */
    DinoData withoutLockedColours() {
        return EditRules.withoutLockedColours(this.candidate.copy(), context());
    }

    /** The context of the server's check: the same snapshot that the open bars read. */
    private EditContext context() {
        return new EditContext(
                this.sources.drive(),
                this.sources.table(),
                this.sources.gates(),
                this.sources.base());
    }

    /** Returns the base row first, then a row for each donor in the mix; immutable. */
    List<MixRow> mixRows() {
        return this.mixRows;
    }

    /** Returns one part of the DNA mix bar for each animal with a share above 0; immutable. */
    List<MixBar.Part> mixParts() {
        return this.mixParts;
    }

    /** Returns how many donors the drive's DNA of the base dinosaur allows, 0 to 3. */
    int donorSlots() {
        return this.donorSlots;
    }

    /**
     * Returns true when the share sliders move: the drive has the base dinosaur's DNA at the clone
     * threshold or above ({@link EditRules#canClone}).
     */
    boolean slidersMove() {
        return this.slidersMove;
    }

    /**
     * Returns the lowest share of the base's slider ({@link #lowestBaseShare(DinoData,
     * EditGates)}).
     */
    int lowestBaseShare() {
        return this.lowestBaseShare;
    }

    /** Returns true when the mix has room for one more donor: the "+ Add donor" row shows. */
    boolean hasOpenRow() {
        return donorRowCount() < this.donorSlots;
    }

    private int donorRowCount() {
        int donors = 0;
        for (MixRow row : this.mixRows) {
            if (!row.base()) {
                donors++;
            }
        }
        return donors;
    }

    /** Returns the DNA percent that opens the next donor row, or none when all are open. */
    OptionalInt lockedRowOpensAt() {
        return this.lockedRowOpensAt;
    }

    /** Returns the percent of each number gene, with each donor's, edit's and trade-off's part. */
    GeneValues geneValues() {
        return this.geneValues;
    }

    /** Returns the hatch risk, the odd behaviour chance and the trade-off strength. */
    Risk risk() {
        return this.risk;
    }

    /**
     * Returns true when the base species gains nothing in a gene, from a donor, a roll or an edit:
     * the jump of Tyrannosaurus, Triceratops and Brachiosaurus (D575). A random-gene donor (D578)
     * gives such a gene no random value either.
     *
     * @param gene the gene
     */
    boolean gainsNothing(Genes.Gene gene) {
        return gainsNothing(gene, this.noDonorJump);
    }

    /**
     * Returns true when the Advanced view's bar of a gene is open: purple, and it opens its
     * control.
     *
     * @param gene the gene
     */
    boolean isGeneOpen(Genes.Gene gene) {
        return this.openGenes.contains(gene);
    }

    /** Returns the edit slots that the candidate uses (D576), with the sure flag of the drive. */
    int editsUsed() {
        return this.editsUsed;
    }

    /** Returns the drive's edit slots for the base species (D577); 0 with no base. */
    int editSlots() {
        return this.editSlots;
    }

    /** Returns the drive's edit slots for the base species that the candidate leaves free. */
    int editSlotsFree() {
        return Math.max(0, this.editSlots - this.editsUsed);
    }

    /**
     * Returns true when the candidate's gender pick is sure, as the server stores it ({@link
     * EditRules#storedSure}): Male or Female at the gender sure threshold or above, with an edit
     * slot for the sure pick.
     */
    boolean isGenderSure() {
        return this.genderSure;
    }

    /**
     * Returns true when the Advanced view's bar of a look list is open ({@link EditRules#isOpen}).
     *
     * @param choice the look list
     */
    boolean isLookOpen(LookChoice choice) {
        return this.openLooks.contains(choice);
    }

    /** Returns the verdict of the server's check for the candidate and the drive in the slot. */
    EditVerdict verdict() {
        return this.verdict;
    }

    /**
     * What the page knows besides the candidate. Immutable when the colours function is.
     *
     * @param drive the drive in the slot; {@link DriveData#EMPTY} for none
     * @param table the gene table that both sides read
     * @param gates the editing values of the server file
     * @param risk the risk numbers of the server file
     * @param base the facts of the candidate's base species
     * @param colours the three colours of a donor: its variant's coat, its animal card's set, or
     *     the dim set; an animal with no chosen variant has a null variant
     */
    record Sources(
            DriveData drive,
            GeneTable table,
            EditGates gates,
            RiskCoefficients risk,
            BaseSpecies base,
            Function<DinoData.EntityInfo, ColourSwatch> colours) {
        /**
         * Checks that no component is null.
         *
         * @throws NullPointerException if a component is null
         */
        Sources {
            Objects.requireNonNull(drive, "drive");
            Objects.requireNonNull(table, "table");
            Objects.requireNonNull(gates, "gates");
            Objects.requireNonNull(risk, "risk");
            Objects.requireNonNull(base, "base");
            Objects.requireNonNull(colours, "colours");
        }
    }

    /**
     * One animal of the mix: the base dinosaur or a donor.
     *
     * @param animal the animal
     * @param variant its variant id, or null for an animal with none, as the base dinosaur
     * @param share its share of the mix in whole percent
     * @param colours its three colours for the swatch, the slider and the mix part
     * @param base true for the base dinosaur's row
     */
    record MixRow(
            EntityType<?> animal,
            @Nullable String variant,
            int share,
            ColourSwatch colours,
            boolean base) {
        /**
         * Checks the animal and the colours.
         *
         * @throws NullPointerException if the animal or the colours are null
         */
        MixRow {
            Objects.requireNonNull(animal, "animal");
            Objects.requireNonNull(colours, "colours");
        }
    }

    @Override
    public String toString() {
        return "EditModel[rows=" + this.mixRows + ", verdict=" + this.verdict + "]";
    }
}
