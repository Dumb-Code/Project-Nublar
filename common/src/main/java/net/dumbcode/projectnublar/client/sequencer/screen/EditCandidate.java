package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import net.dumbcode.projectnublar.api.dinosaur.BaseSpecies;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.EditForm;
import net.dumbcode.projectnublar.api.dinosaur.EditRules;
import net.dumbcode.projectnublar.api.dinosaur.EditVerdict;
import net.dumbcode.projectnublar.api.dinosaur.GenderChoice;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.LookChoice;
import net.dumbcode.projectnublar.api.dinosaur.NamedVariant;
import net.dumbcode.projectnublar.api.dinosaur.Phenotype;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.config.EditGates;
import net.dumbcode.projectnublar.network.s2c.EditViewPayload;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/**
 * The candidate genome of the Edit page through one edit, and its {@link EditModel}. A control of
 * the page installs a changed candidate ({@link #change}), which shows in the model at once, and
 * holds the candidate until its own release ({@link #release}). The release sends a candidate that
 * the server's check passes and that differs from the Sequencer's genome; any other goes back to
 * that genome, and a refusal of the check gives its reason to the page. While a sent candidate
 * waits for the server's answer, the sent candidate stands in for the Sequencer's genome, so a
 * quick change back to the old value is sent too. A send carries the version of the view that the
 * edit began on ({@link EditView}): the one at the first change of a hold, so a drive swapped
 * during a drag never gives the old candidate the new version (D927).
 *
 * <p>While no control is held, the candidate follows the Sequencer's genome when the server syncs a
 * new one ({@link #follow}). After a send it also follows the same genome synced again: the server
 * syncs it after a refusal ({@code SequencerBlockEntity#applyEdit}), so a refused candidate goes
 * back to the server's value. The candidate starts from the genome that synthesis would print
 * ({@link EditRules#genomeToPrint}), in the page's form and with no look of a closed Phenotype
 * gene. A genome that the check refuses only for colours that the drive locks stays as it is, and
 * the player's next change drops those colours. A genome that the check refuses also in the page's
 * form, such as one of a larger drive, is no start for an edit: no single step would lead out of
 * it. The candidate then starts from a clean genome of its base, when the check passes that one. A
 * genome whose base is no dinosaur, such as that of a Sequencer that no edit has touched, which its
 * save and sync give the entity registry's default base, the pig ({@code DinoData.CODEC}, P131),
 * starts from a clean genome of the default base ({@code DefaultBase}): the dinosaur that the
 * Sequence tab selects, else the drive's first one, or no base when the drive has no dinosaur DNA.
 * The page never shows a base that is not a dinosaur, and when it shows, it sends that start, so
 * the server holds the base that the page shows ({@link #claimBase}). Not thread-safe: the client
 * thread only.
 */
final class EditCandidate {
    private final Function<DinoData, EditModel> modelOf;
    private final Send send;
    private final Consumer<EditVerdict> refused;
    private final Supplier<@Nullable EntityType<?>> firstBase;
    private final Consumer<EntityType<?>> claim;

    /** The Sequencer's genome that the candidate last followed, by identity; null before any. */
    private @Nullable DinoData followed;

    /** The view that {@link #followView} last took, by identity; null before any. */
    private @Nullable EditViewPayload view;

    /** The variants and the named variants of that view ({@link #followView}). */
    private List<SpeciesData.Variant> viewVariants = List.of();

    private List<NamedVariant> viewNamedVariants = List.of();

    /** The candidate that {@link #followed} gives with no change ({@link #startFrom}). */
    private DinoData unchanged = new DinoData();

    private DinoData candidate = new DinoData();
    private @Nullable EditModel model;

    /** The control that changed the candidate and has not let go yet; null for none. */
    private @Nullable Object heldControl;

    /** The view version at the start of the hold: its release sends with it. */
    private int heldViewVersion = EditView.NO_VERSION;

    /** The candidate last sent, from the send until the server syncs its genome; null for none. */
    private @Nullable DinoData awaited;

    /**
     * The editing values of a change of the sources while a control held the candidate: the start
     * is checked again when the hold ends ({@link #goBack}); null for none.
     */
    private @Nullable EditGates restartGates;

    /** The colours of the start that the drive locks: the player's next change drops them. */
    private Map<VariantLayer, LayerColour> lockedColours = Map.of();

    /** True while the start is of a Sequencer's genome with no dinosaur base. */
    private boolean withoutBase;

    /** True while the Edit page shows: only then does a start with no base go to the server. */
    private boolean shown;

    /** The start with no base that the page last sent ({@link #claimBase}); null for none. */
    private @Nullable DinoData claimed;

    /** The drive of the start that the page last sent; another drive opens the claim again. */
    private @Nullable DriveData claimDrive;

    /**
     * Makes the candidate of a page, an empty genome until the first {@link #follow}.
     *
     * @param modelOf builds the model of a candidate from what the page knows now
     * @param send sends a candidate to the server in the checked edit packet, with the version of
     *     the view that the edit began on, and returns the number of the send
     * @param refused takes the reason when the server's check refuses a released candidate, which
     *     then goes back
     * @param firstBase gives the base of a start whose genome has no dinosaur base ({@link
     *     AnimalPicker#firstBase}), or null when the drive has no dinosaur DNA
     * @param claim sends the base of such a start to the server in the base pick packet, which
     *     stores it only while the Sequencer's genome has no dinosaur base ({@link #claimBase})
     * @throws NullPointerException if an argument is null
     */
    EditCandidate(
            Function<DinoData, EditModel> modelOf,
            Send send,
            Consumer<EditVerdict> refused,
            Supplier<@Nullable EntityType<?>> firstBase,
            Consumer<EntityType<?>> claim) {
        this.modelOf = Objects.requireNonNull(modelOf, "modelOf");
        this.send = Objects.requireNonNull(send, "send");
        this.refused = Objects.requireNonNull(refused, "refused");
        this.firstBase = Objects.requireNonNull(firstBase, "firstBase");
        this.claim = Objects.requireNonNull(claim, "claim");
    }

    /**
     * Takes the Sequencer's genome as the candidate, unless a control is held: when its content
     * changed, or when a sent candidate waits for the server's answer. The candidate is the genome
     * in the page's form, or a clean genome of its base ({@link #startFrom}). Builds the new model
     * then.
     *
     * @param server the Sequencer's genome as the client has it; a new object at each sync
     * @param gates the editing values
     * @return true when the candidate became the server's genome
     */
    boolean follow(DinoData server, EditGates gates) {
        Objects.requireNonNull(server, "server");
        if (server == this.followed || this.heldControl != null) {
            return false;
        }
        // The client loads a new object at each block update; only new content is a change,
        // unless the page waits for the answer to a send.
        boolean newContent = this.followed == null || !server.equals(this.followed);
        this.followed = server;
        if (!newContent && this.awaited == null) {
            return false;
        }
        this.awaited = null;
        startFrom(server, gates);
        return true;
    }

    /**
     * Starts the candidate and its model from the genome that Begin makes of the Sequencer's genome
     * on the drive in the slot ({@link EditRules#genomeToPrint}), in the page's form ({@link
     * EditForm}). So the page shows what synthesis prints. With no drive or too little DNA for the
     * base that is the genome that the server holds. While the Phenotype gene is closed the start
     * holds no look of it ({@link #withoutClosedLook}). A genome whose base is no dinosaur becomes
     * a clean genome of the default base ({@link #startWithoutBase}), which goes to the server
     * while the page shows ({@link #claimBase}).
     */
    private void startFrom(DinoData server, EditGates gates) {
        this.restartGates = null;
        EditModel start = this.modelOf.apply(EditForm.of(server, gates));
        this.withoutBase = !start.sources().base().dinosaur();
        if (this.withoutBase) {
            start = this.modelOf.apply(startWithoutBase());
        } else {
            DinoData shownForm =
                    withoutClosedLook(start, EditForm.of(start.genomeToPrint(server), gates));
            if (!shownForm.equals(start.candidate())) {
                start = this.modelOf.apply(shownForm);
            }
        }
        boolean onlyColours = start.verdictAgainst(server) == EditVerdict.COLOUR_LOCKED;
        this.lockedColours = onlyColours ? start.lockedColours() : Map.of();
        this.unchanged = start.candidate();
        this.candidate = this.unchanged;
        this.model = start;
        if (!start.sources().drive().equals(this.claimDrive)) {
            // A drive taken out or swapped opens the claim again; the same drive synced again
            // keeps a refused claim from being sent in a loop.
            this.claimed = null;
        }
        if (this.withoutBase && this.shown) {
            claimBase(server);
        }
    }

    /**
     * Returns the genome with no pick of the Phenotype gene while the drive keeps that gene closed.
     * Below 100 % DNA synthesis prints the variant of the biome, but the check refuses each wish
     * that holds one. So the row and the preview show that variant ({@link
     * VariantPicks#shownVariant}), and the candidate never holds it.
     *
     * @param start a model of the same base and drive
     * @param genome the genome; not changed
     */
    private static DinoData withoutClosedLook(EditModel start, DinoData genome) {
        return start.isLookOpen(LookChoice.PHENOTYPE)
                ? genome
                : ChoiceList.phenotype(genome, Phenotype.NONE);
    }

    /**
     * Returns the start of a Sequencer's genome with no dinosaur base: a clean genome of the
     * default base (D840), or a genome with no base when the drive has no dinosaur DNA.
     */
    private DinoData startWithoutBase() {
        EntityType<?> first = this.firstBase.get();
        return first != null ? EditModel.cleanGenome(first) : new DinoData();
    }

    /**
     * Sends the base of the start of a Sequencer's genome with no dinosaur base, the Edit tab's
     * first pick, so the server holds the base that the page shows and synthesis prints it. It goes
     * in the base pick packet, not as an edit: the server stores a clean genome of it only while
     * its genome still has no dinosaur base, so a late claim never replaces a genome that another
     * player's edit stored. Only a start that the server's check passes goes, so never a base below
     * the clone threshold; and each start goes once per drive, so the same genome synced again
     * after a refusal sends nothing. The page does not wait for an answer: the server's next genome
     * takes the place of the start as any sync does.
     */
    private void claimBase(DinoData server) {
        EntityType<?> base = this.unchanged.getBaseDino();
        if (base == null || this.unchanged.equals(this.claimed) || !model().isSendable(server)) {
            return;
        }
        this.claimed = this.unchanged;
        this.claimDrive = model().sources().drive();
        this.claim.accept(base);
    }

    /**
     * Tells the candidate that the Edit page shows. A start of a Sequencer's genome with no
     * dinosaur base starts again, so its base is the dinosaur that the Sequence tab selects now,
     * and goes to the server ({@link #claimBase}).
     *
     * @param gates the editing values
     */
    void pageShown(EditGates gates) {
        this.shown = true;
        DinoData server = this.followed;
        if (this.withoutBase
                && server != null
                && this.heldControl == null
                && this.awaited == null) {
            startFrom(server, gates);
        }
    }

    /**
     * Tells the candidate that the Edit page is hidden: no start goes to the server until it shows.
     */
    void pageHidden() {
        this.shown = false;
    }

    /**
     * Installs a changed candidate from a control of the page and builds its model at once. The
     * control holds the candidate until it lets go ({@link #release}); the first change of a hold
     * notes the version of the view now ({@link EditView}), which the release sends. A change drops
     * the colours that the drive locks in the start ({@link #withoutLocked}); a control that is
     * back at the start changes nothing and keeps them.
     *
     * @param control the control that changed it, such as a donor slider
     * @param next the new candidate; the model keeps its own copy
     * @throws NullPointerException if an argument is null
     */
    void change(Object control, DinoData next) {
        if (this.heldControl == null) {
            this.heldViewVersion = EditView.version();
        }
        this.heldControl = Objects.requireNonNull(control, "control");
        Objects.requireNonNull(next, "next");
        boolean dropsLocked = !this.lockedColours.isEmpty() && !next.equals(this.unchanged);
        this.candidate =
                dropsLocked ? next.withLayerColours(withoutLocked(next.layerColours())) : next;
        buildModel();
    }

    /**
     * Returns layer colours without the ones that the drive locks in the start ({@link
     * #startFrom}). The colour try takes them through it, as the check refuses them.
     *
     * @param colours the colours of a changed candidate or of a colour try; not changed
     */
    Map<VariantLayer, LayerColour> withoutLocked(Map<VariantLayer, LayerColour> colours) {
        Map<VariantLayer, LayerColour> kept = new LinkedHashMap<>(colours);
        kept.entrySet().removeAll(this.lockedColours.entrySet());
        return kept;
    }

    /**
     * Ends the hold of a control. When the control is the one that holds the candidate, sends a
     * candidate that the server's check passes and that differs from the genome the server will
     * hold, with the view version of the hold's start: the candidate last sent while its answer is
     * awaited, else the Sequencer's genome. Any other candidate goes back to that genome ({@link
     * #goBack}); when the check refused it, its reason goes to the page, so the player sees why.
     * The release of another control does nothing.
     *
     * @param control the control that the player let go of
     * @return true when the release sent the candidate
     */
    boolean release(Object control) {
        if (control != this.heldControl) {
            return false;
        }
        this.heldControl = null;
        DinoData expected = expected();
        EditModel shown = model();
        if (shown.isSendable(expected)) {
            DinoData sent = shown.candidate();
            this.awaited = sent;
            this.send.send(wishOf(sent, expected), this.heldViewVersion);
            return true;
        }
        boolean changed = !this.candidate.equals(expected);
        EditVerdict verdict = changed ? shown.verdictAgainst(expected) : EditVerdict.OK;
        goBack(expected);
        if (changed) {
            this.refused.accept(verdict);
        }
        return false;
    }

    /**
     * Ends the hold of a control and never sends: the candidate goes back to the genome the server
     * will hold ({@link #goBack}), as for a refused release, but with no reason. For a candidate
     * that is only looked at, such as a base below the clone threshold in the preview (decision
     * 23). The discard of another control does nothing.
     *
     * @param control the control whose candidate is dropped
     */
    void discard(Object control) {
        if (control != this.heldControl) {
            return;
        }
        this.heldControl = null;
        goBack(expected());
    }

    /**
     * Returns the wish of a candidate. Its sure flag says only that the player clicked for a sure
     * pick in this edit: the server keeps the flag of its own genome. So an edit that was on its
     * way while the drive changed never makes a pick sure again (D906).
     */
    private static DinoData wishOf(DinoData sent, DinoData expected) {
        GenderChoice choice = sent.genderChoice();
        boolean wasSure = expected.genderSure() && expected.genderChoice() == choice;
        return wasSure ? sent.withGenderChoice(choice, false) : sent;
    }

    /** The genome that the server will hold: the last send while it waits, else the start. */
    private DinoData expected() {
        return this.awaited != null ? this.awaited : this.unchanged;
    }

    /**
     * Returns the Sequencer's genome that a pick is checked against: the candidate last sent while
     * its answer is awaited, else the genome last synced; null before the first sync. A named
     * variant that the server will keep is tested with its stored genes ({@link
     * VariantPicks#blockedReason}).
     */
    @Nullable
    DinoData storedGenome() {
        return this.awaited != null ? this.awaited : this.followed;
    }

    /**
     * Puts the candidate back to the genome that the server will hold at the end of a hold. When
     * the drive or the gene table changed during the hold and no send waits, the start is checked
     * again ({@link #startFrom}), so a refused release never brings back a genome that the new
     * drive refuses.
     */
    private void goBack(DinoData expected) {
        EditGates restart = this.restartGates;
        DinoData server = this.followed;
        if (restart != null && server != null && this.awaited == null) {
            startFrom(server, restart);
        } else if (!this.candidate.equals(expected)) {
            this.candidate = expected;
            buildModel();
        }
    }

    /**
     * Returns the server's check of a model of the page as a release runs it: against the genome
     * that the server will hold ({@link EditModel#verdictAgainst}).
     *
     * @param shown a model of the page, such as the candidate with the colour try
     */
    EditVerdict verdictOf(EditModel shown) {
        return shown.verdictAgainst(expected());
    }

    /**
     * Builds the model again, after the drive in the slot or the gene table changed. While no
     * control holds the candidate and no send waits, the candidate starts again from the
     * Sequencer's genome ({@link #startFrom}), so a drive swapped for one that allows less never
     * holds the page in a genome that no edit can leave, and a drive swapped back gives the genome
     * back. While a control holds it, the start is checked again when the hold ends.
     *
     * @param gates the editing values
     */
    void rebuild(EditGates gates) {
        DinoData server = this.followed;
        if (server != null && this.heldControl == null && this.awaited == null) {
            startFrom(server, gates);
            return;
        }
        if (this.heldControl != null) {
            this.restartGates = gates;
        }
        buildModel();
    }

    /**
     * Takes the server's view: one with other variants or named variants builds the model again
     * ({@link #rebuild}), as the check and the Variant row read them. Any other view changes
     * nothing. The page calls it in each tick, and a view that it took already is one reference
     * compare.
     *
     * @param next the last view of the open menu, or null before the server sent one
     * @param gates the editing values
     */
    void followView(@Nullable EditViewPayload next, EditGates gates) {
        if (next == this.view) {
            return;
        }
        this.view = next;
        List<SpeciesData.Variant> variants = variantsOf(next);
        List<NamedVariant> namedVariants = namedVariantsOf(next);
        if (variants.equals(this.viewVariants) && namedVariants.equals(this.viewNamedVariants)) {
            return;
        }
        this.viewVariants = variants;
        this.viewNamedVariants = namedVariants;
        rebuild(gates);
    }

    /**
     * Returns the facts of a base species with the variants and the named variants of a view, the
     * page's one way to build them ({@code EditPage.baseSpecies}): none of either with no view.
     *
     * @param base the base, or null when none is picked
     * @param projection the server's projection of the base, or null for none
     * @param view the view of the base, or null for none ({@link #viewOf})
     * @param facts builds the facts, {@code BaseSpecies.of} on the page
     * @return the facts
     */
    static BaseSpecies factsOf(
            @Nullable EntityType<?> base,
            @Nullable SpeciesProjection projection,
            @Nullable EditViewPayload view,
            SpeciesFacts facts) {
        return facts.of(base, projection, variantsOf(view), namedVariantsOf(view));
    }

    private static List<SpeciesData.Variant> variantsOf(@Nullable EditViewPayload view) {
        return view == null ? List.of() : view.variants();
    }

    private static List<NamedVariant> namedVariantsOf(@Nullable EditViewPayload view) {
        return view == null ? List.of() : view.namedVariants();
    }

    /**
     * Returns the last view when its species is the base of a genome, else null. A view is of the
     * Sequencer's genome, so it says nothing of another base that the player picks or looks at.
     *
     * @param genome a genome of the page
     */
    @Nullable
    EditViewPayload viewOf(DinoData genome) {
        DinoData server = this.followed;
        boolean sameBase = server != null && server.getBaseDino() == genome.getBaseDino();
        return sameBase ? EditView.current() : null;
    }

    private void buildModel() {
        this.model = this.modelOf.apply(this.candidate);
    }

    /** Returns true once the candidate has a model. */
    boolean hasModel() {
        return this.model != null;
    }

    /** Returns true while a control holds the candidate. */
    boolean isHeld() {
        return this.heldControl != null;
    }

    /**
     * Returns the model of the candidate.
     *
     * @throws IllegalStateException before the first {@link #follow}, {@link #change} or {@link
     *     #rebuild}
     */
    EditModel model() {
        EditModel built = this.model;
        if (built == null) {
            throw new IllegalStateException("the candidate has no model yet");
        }
        return built;
    }

    /** The send of the checked edit packet: the screen's {@code SequencerScreen#sendUpdate}. */
    @FunctionalInterface
    interface Send {
        /**
         * Sends a wish to the server.
         *
         * @param wish the candidate to send
         * @param viewVersion the version of the view that the edit began on
         * @return the number of the send, which the server's answer carries
         */
        int send(DinoData wish, int viewVersion);
    }

    /** Builds the facts of a base species: {@code BaseSpecies.of}, or a unit test's stand-in. */
    @FunctionalInterface
    interface SpeciesFacts {
        /**
         * Returns the facts of a base.
         *
         * @param base the base, or null when none is picked
         * @param projection the server's projection of the base, or null for none
         * @param variants the variants of the base's view; empty for only the own set
         * @param namedVariants the named variants of the base's view
         * @return the facts
         */
        BaseSpecies of(
                @Nullable EntityType<?> base,
                @Nullable SpeciesProjection projection,
                List<SpeciesData.Variant> variants,
                List<NamedVariant> namedVariants);
    }
}
