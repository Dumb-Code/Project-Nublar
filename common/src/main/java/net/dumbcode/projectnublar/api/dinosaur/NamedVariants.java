package net.dumbcode.projectnublar.api.dinosaur;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.config.EditGates;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/**
 * The rules of a named variant pick (D800, D928) and of the skin set that the biome of the fossils
 * gives an animal with no pick. {@link EditRules} calls them, so the screen and the server have one
 * rule.
 *
 * <p>A pick is <em>kept</em> when the Sequencer's genome has the same id and the same base species;
 * any other pick is <em>new</em>. A new pick takes its skin and its genes from the species record,
 * never from the wish. A kept pick keeps the skin and the gene values that the server stored with
 * it, also after a data reload gave the id other ones: they are what the animal gets. {@code
 * allowed} is the one test of a pick, at an edit and at Begin.
 *
 * <p>Pure functions of their arguments; none changes a genome that it gets.
 */
public final class NamedVariants {
    private NamedVariants() {
        throw new AssertionError("No NamedVariants instances");
    }

    /**
     * Checks a wish that passed the other steps of {@link EditRules#check}: first its named variant
     * pick, then the colour rules that need the stored genome ({@link ApplyColours#check}), on the
     * wish with the skin that the server stores ({@link #withServerPick}) and that its animal draws
     * ({@link #withBiomeVariant}). Only a new pick can be refused for itself. With any pick, an own
     * edit of a gene that the pick sets must be the stored one: its bar is locked.
     *
     * @param wish the genome that the player's screen sent
     * @param stored the genome on the Sequencer before this wish
     * @param context the drive, the gene table, the editing values and the base species' facts
     * @return {@link EditVerdict#OK}, the reason why the drive does not allow a new pick, {@link
     *     EditVerdict#GENE_SET_BY_VARIANT}, or the refusal of the colour rules
     */
    public static EditVerdict check(DinoData wish, DinoData stored, EditContext context) {
        EditVerdict verdict = checkPick(wish, stored, context);
        return verdict == EditVerdict.OK
                ? ApplyColours.check(drawnPick(wish, stored, context), stored, context)
                : verdict;
    }

    /** The wish with the server's pick on the variant that its animal draws: the colours' skin. */
    private static DinoData drawnPick(DinoData wish, DinoData stored, EditContext context) {
        return withBiomeVariant(withServerPick(wish, stored, context), context);
    }

    /**
     * Returns the lead of the first link follower that a wish edits alone, on the skin that {@link
     * #check} reads, so the refusal's text names the lead that the check found.
     *
     * @param wish the genome that the player's screen sent
     * @param stored the genome on the Sequencer before this wish
     * @param context the drive, the gene table, the editing values and the base species' facts
     * @return the lead; empty when no follower is edited alone
     */
    public static Optional<VariantLayer> leadOfFollowerEditedAlone(
            DinoData wish, DinoData stored, EditContext context) {
        DinoData before = EditRules.ownEdits(stored, context.drive());
        DinoData drawn = drawnPick(wish, before, context);
        return ApplyColours.leadOfFollowerEditedAlone(drawn, before, context);
    }

    private static EditVerdict checkPick(DinoData wish, DinoData stored, EditContext context) {
        String id = phenotypeOf(wish).namedVariant().orElse(null);
        if (id == null) {
            return EditVerdict.OK;
        }
        boolean kept = isKept(wish, stored);
        if (!kept) {
            EditVerdict verdict = allowed(id, null, wish, context);
            if (verdict != EditVerdict.OK) {
                return verdict;
            }
        }
        Phenotype pick =
                kept ? phenotypeOf(stored) : fresh(listed(id, context.base()), context.gates());
        for (Genes.Gene gene : pick.namedVariantGenes().keySet()) {
            if (ownEdit(wish, gene) != storedEdit(wish, stored, gene)) {
                return EditVerdict.GENE_SET_BY_VARIANT;
            }
        }
        return EditVerdict.OK;
    }

    /**
     * The one test of a pick against the drive and the species record. It tests, in this order: the
     * id is a named variant of the species and the pick sets a gene ({@link
     * EditVerdict#NAMED_VARIANT_UNKNOWN}); the Phenotype gene is open ({@link EditRules#isOpen}:
     * 100 % base DNA on the drive); the skin is a skin set of the species; the drive has isolated
     * each gene that the pick sets.
     *
     * @param id the id of the pick
     * @param kept the stored look of a kept pick, tested with its own skin and genes; null for a
     *     new pick, tested with the skin and the genes of the species record
     * @param genome the genome that has the pick: its base species
     * @param context the drive, the gene table, the editing values and the base species' facts
     * @return {@link EditVerdict#OK}, or the first reason why the drive does not allow the pick
     */
    private static EditVerdict allowed(
            String id, @Nullable Phenotype kept, DinoData genome, EditContext context) {
        BaseSpecies species = context.base();
        NamedVariant listed = listed(id, species);
        if (listed == null) {
            return EditVerdict.NAMED_VARIANT_UNKNOWN;
        }
        Phenotype pick = kept != null ? kept : fresh(listed, context.gates());
        if (pick.namedVariantGenes().isEmpty()) {
            return EditVerdict.NAMED_VARIANT_UNKNOWN;
        }
        if (!isPhenotypeOpen(genome, context)) {
            return EditVerdict.LOOK_CLOSED;
        }
        if (!pick.variant().map(species::hasVariant).orElse(true)) {
            return EditVerdict.PHENOTYPE_UNKNOWN_VARIANT;
        }
        for (Genes.Gene gene : pick.namedVariantGenes().keySet()) {
            if (!EditRules.isIsolated(context.drive(), gene, context.table())) {
                return EditVerdict.NAMED_VARIANT_GENE_NOT_ISOLATED;
            }
        }
        return EditVerdict.OK;
    }

    /**
     * Returns a genome without the kept picks that the drive or the species record does not allow
     * any more. A named variant, such as a saved id with no genes, goes with its genes and its
     * skin; below 100 % DNA the layer picks go too, as the check refuses any look there. A pigment
     * pick goes when the drive does not have the condition unlocked ({@link
     * EditRules#pigmentEntries}). Every other edit stays. A caller does this before the check, at
     * an edit, at Begin and on the screen. A pick that the stored genome made on another drive is
     * not kept ({@link EditRules#ownEdits}): the check tests the same pick as a new one.
     *
     * @param genome the genome, such as a wish
     * @param stored the genome on the Sequencer; {@code genome} itself to test its own pick
     * @param context the drive, the gene table, the editing values and the base species' facts
     * @return {@code genome} itself when it has no such pick, else a copy
     */
    public static DinoData withoutLostPick(DinoData genome, DinoData stored, EditContext context) {
        DinoData before = EditRules.ownEdits(stored, context.drive());
        return withoutLostPigment(withoutLostName(genome, before, context), before, context);
    }

    private static DinoData withoutLostName(DinoData genome, DinoData before, EditContext context) {
        if (!isKept(genome, before)) {
            return genome;
        }
        Phenotype look = phenotypeOf(before);
        String id = look.namedVariant().orElseThrow();
        if (allowed(id, look, before, context) == EditVerdict.OK) {
            return genome;
        }
        return isPhenotypeOpen(genome, context)
                ? withLook(genome, null)
                : withPhenotype(genome, Phenotype.NONE);
    }

    private static DinoData withoutLostPigment(
            DinoData genome, DinoData before, EditContext context) {
        Phenotype look = phenotypeOf(genome);
        Optional<PigmentCondition> picked = look.pigment();
        EntityType<?> base = genome.getBaseDino();
        boolean isKeptPick =
                picked.isPresent()
                        && picked.equals(phenotypeOf(before).pigment())
                        && base == before.getBaseDino();
        if (!isKeptPick
                || (isPhenotypeOpen(genome, context)
                        && EditRules.pigmentEntries(base, context.drive())
                                .contains(picked.orElseThrow()))) {
            return genome;
        }
        return withPhenotype(genome, look.withPigment(null));
    }

    /**
     * Returns a wish with its named variant pick as the server stores it, never with the wish's own
     * values: a kept pick has the stored skin and gene values, and a new one the skin of the
     * species record and its genes as they act at the gene slider range of 100 % DNA ({@link
     * NamedVariant#appliedAt}). The layer picks and the pigment pick are those of the wish.
     *
     * @param wish a genome that passed {@link #check}
     * @param stored the genome on the Sequencer that the check read
     * @param context the context that the check read
     * @return {@code wish} itself when it has no pick, else a copy; a pick of an id that the
     *     species does not list is dropped
     */
    public static DinoData withServerPick(DinoData wish, DinoData stored, EditContext context) {
        Phenotype look = phenotypeOf(wish);
        String id = look.namedVariant().orElse(null);
        if (id == null) {
            return wish;
        }
        NamedVariant listed = listed(id, context.base());
        Phenotype pick;
        if (isKept(wish, stored)) {
            pick = phenotypeOf(stored);
        } else if (listed != null) {
            pick = fresh(listed, context.gates());
        } else {
            return withLook(wish, null);
        }
        return withPhenotype(
                wish,
                pick.withLayers(look.layers().orElse(null))
                        .withPigment(look.pigment().orElse(null)));
    }

    /**
     * Returns the wish as the server stores its look and its colours: the named variant pick of
     * {@link #withServerPick}, then the colours of the colour rules ({@link
     * ApplyColours#resolved}), which read the layers of the skin that its animal draws ({@link
     * #withBiomeVariant}). Only the colours come from that skin: a variant of the biome is never
     * stored.
     *
     * @param wish a genome that passed {@link #check}
     * @param stored the genome on the Sequencer that the check read
     * @param context the context that the check read
     * @return {@code wish} itself when nothing changes, else a copy
     */
    public static DinoData resolved(DinoData wish, DinoData stored, EditContext context) {
        DinoData picked = withServerPick(wish, stored, context);
        Map<VariantLayer, LayerColour> colours =
                ApplyColours.resolved(withBiomeVariant(picked, context), stored, context)
                        .layerColours();
        return colours.equals(picked.layerColours()) ? picked : picked.withLayerColours(colours);
    }

    /**
     * Returns the genome that Begin prints ({@link EditRules#genomeToPrint}): first edits that were
     * made on another drive make way for a clean genome ({@link EditRules#ownEdits}); then a pick
     * that the drive does not allow goes away ({@link #withoutLostPick}); then the first of these
     * that the check passes, or refuses only for its locked colours ({@code
     * EditRules.allowedGenome}): that genome, its {@link EditForm}, a clean genome of its base,
     * else that genome itself; then, for a genome with no pick of a skin set, the set that the
     * drive's biomes give ({@link #withBiomeVariant}). No edit stores that set, so each drive gives
     * its own.
     *
     * @param stored the Sequencer's stored Edit data
     * @param context the drive, the gene table, the editing values and the base species' facts
     * @return {@code stored} itself when nothing changes, as for a species with the base set alone;
     *     else a copy
     */
    public static DinoData printedGenome(DinoData stored, EditContext context) {
        return withBiomeVariant(printedPicks(stored, context), context);
    }

    /**
     * Returns the look that the player picked, as Begin keeps it: the one of {@link #printedGenome}
     * before the biome decides. The Edit tab starts from it, so a set that only the biome gives is
     * never sent as a pick, and another drive can still change it.
     *
     * @param stored the Sequencer's stored Edit data
     * @param context the drive, the gene table, the editing values and the base species' facts
     */
    public static Phenotype pickedLook(DinoData stored, EditContext context) {
        return phenotypeOf(printedPicks(stored, context));
    }

    private static DinoData printedPicks(DinoData stored, EditContext context) {
        DinoData own = EditRules.ownEdits(stored, context.drive());
        return EditRules.allowedGenome(withoutLostPick(own, own, context), context);
    }

    /**
     * Returns a genome with the skin set that its animal draws. A pick of the player decides it
     * while the Phenotype gene is open, at 100 % DNA: a set of the Variant row, the base set too,
     * or a named variant. Else the biomes of the drive's DNA do ({@link EditRules#biomeVariant}).
     * Begin prints that genome ({@link #printedGenome}), and the colour rules of the Edit tab and
     * of the check read its layers, so a colour lands on a layer that the preview and the clone
     * draw. No caller stores the result as an edit: it is no pick of the player.
     *
     * @param genome the genome, such as a wish
     * @param context the drive, the gene table, the editing values and the base species' facts
     * @return {@code genome} itself when a pick decides, for a species with the base set alone and
     *     for a genome with that set; else a copy with no named variant
     */
    public static DinoData withBiomeVariant(DinoData genome, EditContext context) {
        EntityType<?> base = genome.getBaseDino();
        List<SkinSet> sets = context.base().sets();
        Phenotype look = phenotypeOf(genome);
        if (base == null
                || sets.size() <= 1
                || (look.picksSkinSet() && isPhenotypeOpen(genome, context))) {
            return genome;
        }
        String variant = EditRules.biomeVariant(sets, context.drive().biomeShare(base));
        return look.variant().filter(variant::equals).isPresent()
                ? genome
                : withLook(genome, variant);
    }

    /**
     * Returns the genome of an animal's young without the animal's named variant (D800): the name
     * and its genes are the animal's alone, and the young keeps the skin.
     *
     * @param genome the genome that the young takes over
     * @return {@code genome} itself when it has no named variant, else a copy
     */
    static DinoData withoutName(DinoData genome) {
        Phenotype look = phenotypeOf(genome);
        if (look.namedVariant().isEmpty()) {
            return genome;
        }
        return withLook(genome, look.variant().orElse(null));
    }

    /** Whether the genome has the pick that the Sequencer's genome has: one id on one base. */
    private static boolean isKept(DinoData genome, DinoData stored) {
        Optional<String> id = phenotypeOf(genome).namedVariant();
        return id.isPresent()
                && id.equals(phenotypeOf(stored).namedVariant())
                && genome.getBaseDino() == stored.getBaseDino();
    }

    /**
     * The look of a new pick: the skin of the species record and its genes as they act. It has no
     * layer picks and no pigment pick: {@link #withServerPick} puts in those of the wish.
     */
    private static Phenotype fresh(NamedVariant listed, EditGates gates) {
        return new Phenotype(
                Optional.of(listed.skin()),
                Optional.of(listed.id()),
                Optional.empty(),
                listed.appliedAt(gates.sliderRangeAtFull()).genes());
    }

    private static @Nullable NamedVariant listed(String id, BaseSpecies species) {
        for (NamedVariant variant : species.namedVariants()) {
            if (variant.id().equals(id)) {
                return variant;
            }
        }
        return null;
    }

    private static boolean isPhenotypeOpen(DinoData genome, EditContext context) {
        double baseDna = EditRules.baseDnaPercent(genome, context.drive());
        return EditRules.isOpen(LookChoice.PHENOTYPE, baseDna, context.base(), context.gates());
    }

    /** The player's own edit of a gene; 0 is no edit. */
    private static double ownEdit(DinoData genome, Genes.Gene gene) {
        return genome.getAdvancedGenes().getOrDefault(gene, 0D);
    }

    /** The own edit that the Sequencer has under a wish's pick: none after a new base. */
    private static double storedEdit(DinoData wish, DinoData stored, Genes.Gene gene) {
        return wish.getBaseDino() == stored.getBaseDino() ? ownEdit(stored, gene) : 0;
    }

    private static Phenotype phenotypeOf(DinoData genome) {
        return genome.lookChoices().phenotype();
    }

    /**
     * A copy with this skin set, null for no pick, no named variant, and the layer picks and the
     * pigment pick that the genome has.
     */
    private static DinoData withLook(DinoData genome, @Nullable String variant) {
        Phenotype look = phenotypeOf(genome);
        return withPhenotype(
                genome,
                new Phenotype(
                        Optional.ofNullable(variant),
                        Optional.empty(),
                        look.layers(),
                        Map.of(),
                        look.pigment()));
    }

    private static DinoData withPhenotype(DinoData genome, Phenotype phenotype) {
        return genome.withLookChoices(genome.lookChoices().withPhenotype(phenotype));
    }
}
