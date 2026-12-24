package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.EditContext;
import net.dumbcode.projectnublar.api.dinosaur.EditRules;
import net.dumbcode.projectnublar.api.dinosaur.EditVerdict;
import net.dumbcode.projectnublar.api.dinosaur.LookChoice;
import net.dumbcode.projectnublar.api.dinosaur.NamedVariant;
import net.dumbcode.projectnublar.api.dinosaur.NamedVariants;
import net.dumbcode.projectnublar.api.dinosaur.Phenotype;
import net.dumbcode.projectnublar.api.dinosaur.PigmentCondition;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/**
 * The picks of the Variant row of the Phenotype list ({@link ChoiceList.Layers}): the variant that
 * the row and the preview show, and the named variants (D800) with the reason that keeps one
 * closed. Pure functions of the page's model.
 */
final class VariantPicks {
    private static final String KEY = GeneGrid.KEY;
    private static final double HUNDREDTHS_PER_PERCENT = 100.0;

    /** The colour of a donor where no swatch draws. */
    private static final int NO_COLOUR = 0;

    private VariantPicks() {
        throw new AssertionError("No VariantPicks instances");
    }

    /**
     * Returns the Phenotype of a whole variant, with no named variant and no layer picks. The
     * pigment pick stays: a condition shows on each variant.
     *
     * @param old the look before the pick
     * @param id the variant id; {@link VariantLayer#OWN_SET} for the base set, which is a pick too
     */
    static Phenotype whole(Phenotype old, String id) {
        return new Phenotype(
                Optional.of(id), Optional.empty(), Optional.empty(), Map.of(), old.pigment());
    }

    /**
     * Returns the variant that the Variant row and the preview show for a genome: its own pick
     * while the Phenotype gene is open, else the one that the biome of the drive's DNA decides
     * ({@link EditRules#biomeVariant}), which synthesis prints too. So with no pick the biome
     * decides at 100 % DNA as well.
     *
     * @param genome a genome of the page
     * @param sources what the page knows besides it
     * @return the variant id; {@link VariantLayer#OWN_SET} for the base set
     */
    static String shownVariant(DinoData genome, EditModel.Sources sources) {
        EntityType<?> base = genome.getBaseDino();
        Phenotype look = genome.lookChoices().phenotype();
        if (base == null) {
            return look.modelVariant();
        }
        double dnaPercent = sources.drive().speciesHundredths(base) / HUNDREDTHS_PER_PERCENT;
        boolean open =
                EditRules.isOpen(LookChoice.PHENOTYPE, dnaPercent, sources.base(), sources.gates());
        return open && look.picksSkinSet()
                ? look.modelVariant()
                : EditRules.biomeVariant(sources.base().sets(), sources.drive().biomeShare(base));
    }

    /**
     * Returns the genome with a named variant, as the server stores the pick (D928), so the page
     * shows what the server stores: the skin and the genes that the Sequencer's genome holds when
     * it keeps this pick, else the variant's skin and its genes as the server applies them. Layer
     * picks go, as with each pick of a whole variant, and so do the donor swatch colours that have
     * no place in the new look ({@link ChoiceList#withPicked}); every other edit stays, the pigment
     * pick too.
     *
     * @param model the page's model
     * @param named a named variant of the base species
     * @param stored the genome that the server will hold ({@link EditCandidate#storedGenome}), or
     *     null for none
     * @return the new genome; the candidate as it is below 100 % DNA or while the pick is blocked
     *     ({@link #blockedReason})
     */
    static DinoData pickNamed(EditModel model, NamedVariant named, @Nullable DinoData stored) {
        DinoData genome = model.candidate();
        boolean open = model.isLookOpen(LookChoice.PHENOTYPE);
        if (!open || blockedReason(model, named, stored) != null) {
            return genome;
        }
        return ChoiceList.withPicked(model, lookOf(model, named, stored));
    }

    /**
     * Returns why a named variant cannot be picked, or null when it can. A pick that the
     * Sequencer's genome keeps is tested as the server tests it, with its stored skin and genes
     * ({@code NamedVariants.withoutLostPick}): a data reload can give the id other genes, and the
     * same id counts as new only once the server dropped the kept one. The reason names each gene
     * that the drive has not isolated with its count of the Isolated view, "Isolate first:
     * Aggression 2/4", else the refusal of a variant that the species does not list.
     *
     * @param model the page's model
     * @param named a named variant of the base species
     * @param stored the genome that the server will hold ({@link EditCandidate#storedGenome}), or
     *     null for none
     */
    static @Nullable Component blockedReason(
            EditModel model, NamedVariant named, @Nullable DinoData stored) {
        Phenotype look = lookOf(model, named, stored);
        Component missing = isolateFirst(model, look.namedVariantGenes().keySet());
        if (missing != null || stored == null) {
            return missing;
        }
        DinoData picked = ChoiceList.phenotype(model.candidate(), look);
        EditModel.Sources sources = model.sources();
        EditContext context =
                new EditContext(sources.drive(), sources.table(), sources.gates(), sources.base());
        boolean kept =
                NamedVariants.withoutLostPick(picked, stored, context)
                        .lookChoices()
                        .phenotype()
                        .namedVariant()
                        .isPresent();
        return kept
                ? null
                : Component.translatable(
                        ColourRules.refusalKey(EditVerdict.PHENOTYPE_UNKNOWN_VARIANT));
    }

    /**
     * The look of a pick: the stored one when the Sequencer's genome keeps this pick. The pigment
     * pick is that of the page.
     */
    private static Phenotype lookOf(
            EditModel model, NamedVariant named, @Nullable DinoData stored) {
        DinoData genome = model.candidate();
        Optional<PigmentCondition> pigment = genome.lookChoices().phenotype().pigment();
        if (stored != null && stored.getBaseDino() == genome.getBaseDino()) {
            Phenotype kept = stored.lookChoices().phenotype();
            if (kept.namedVariant().filter(named.id()::equals).isPresent()) {
                return kept.withLayers(null).withPigment(pigment.orElse(null));
            }
        }
        NamedVariant applied = named.appliedAt(model.sources().gates().sliderRangeAtFull());
        return new Phenotype(
                Optional.of(applied.skin()),
                Optional.of(applied.id()),
                Optional.empty(),
                applied.genes(),
                pigment);
    }

    /**
     * Returns "Isolate first: Aggression 2/4", with each of the genes that the drive has not
     * isolated and its count of the Isolated view ({@link GeneProgress#countText}), in the order of
     * {@link NamedVariant#GENES}; null when the drive has isolated all of them.
     */
    private static @Nullable Component isolateFirst(EditModel model, Set<Genes.Gene> genes) {
        EditModel.Sources sources = model.sources();
        Map<Genes.Gene, List<GeneProgress.Donor>> donorsOfGene = new LinkedHashMap<>();
        for (String name : NamedVariant.GENES) {
            Genes.Gene gene = Genes.byName(name);
            if (genes.contains(gene)) {
                List<GeneProgress.Donor> donors = new ArrayList<>();
                for (EntityType<?> donor : sources.table().donors(gene)) {
                    donors.add(new GeneProgress.Donor(donor, NO_COLOUR));
                }
                donorsOfGene.put(gene, donors);
            }
        }
        List<Component> missing = new ArrayList<>();
        for (GeneProgress gene : GeneProgress.of(sources.drive(), sources.drive(), donorsOfGene)) {
            if (!gene.isIsolated()) {
                String count = gene.countText();
                missing.add(
                        count.isEmpty()
                                ? gene.name()
                                : Component.translatable(KEY + "row", gene.name(), count));
            }
        }
        if (missing.isEmpty()) {
            return null;
        }
        return Component.translatable(
                KEY + "named_variant.isolate_first",
                ComponentUtils.formatList(missing, Component.literal(", ")));
    }

    /**
     * Returns the name of a named variant: the text of {@code
     * named_variant.<namespace>.<species>.<id>}, else its id.
     *
     * @param base the base species
     * @param id the id of the named variant
     */
    static Component namedVariantName(EntityType<?> base, String id) {
        return Component.translatableWithFallback(
                EntityType.getKey(base).toLanguageKey("named_variant", id), id);
    }
}
