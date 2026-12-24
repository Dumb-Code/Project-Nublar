package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;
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
import net.dumbcode.projectnublar.api.dinosaur.NamedVariants;
import net.dumbcode.projectnublar.api.dinosaur.Phenotype;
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
 * edit began on ({@link EditView}): the one at the first change of a hold, taken together with the
 * genome that the hold starts from ({@link #startOf}), so a drive swapped during a drag never gives
 * the old candidate the new version (D927).
 *
 * <p>The server can store other colours than an Apply sent: it moves a link follower with its lead
 * and nudges a colour that comes too close to another (D796). So while the colours of an Apply wait
 * for the server ({@link Send#holds}), the sent candidate stands for the server's genome, no sync
 * takes its place, and a release that passes the check waits ({@link #waiting}). At the end of the
 * wait it goes out with the stored colour on each layer that still has the sent one ({@link
 * #takeAppliedColours}), and the server checks it again: a drive that changed meanwhile refuses it
 * as any late edit.
 *
 * <p>While no control is held, the candidate follows the Sequencer's genome when the server syncs a
 * new one ({@link #follow}). After a send it also follows the same genome synced again: the server
 * syncs it after a refusal ({@code SequencerBlockEntity#applyEdit}), so a refused candidate goes
 * back to the server's value. The candidate starts from the genome that synthesis would print
 * ({@link EditRules#genomeToPrint}), in the page's form and with no look but the player's own. The
 * edits belong to the drive that they were made on ({@link EditRules#ownEdits}): with another drive
 * in the slot the candidate starts from a clean genome of the base, also when that drive allows the
 * edits, and the first drive put back gives them back. When the other drive cannot make that base,
 * the genome is of the drive's own dinosaur ({@code DefaultBase#forEdits}). A genome that the check
 * refuses only for colours that the drive locks stays as it is, and the player's next change drops
 * those colours. A genome that the check refuses also in the page's form, such as one of a larger
 * drive, is no start for an edit: no single step would lead out of it. The candidate then starts
 * from a clean genome of its base, when the check passes that one. A genome whose base is no
 * dinosaur, such as that of a Sequencer that no edit has touched, which its save and sync give the
 * entity registry's default base, the pig ({@code DinoData.CODEC}, P131), starts from a clean
 * genome of the default base ({@code DefaultBase}): the dinosaur that the Sequence tab selects,
 * else the drive's first one, or no base when the drive has no dinosaur DNA. The page never shows a
 * base that is not a dinosaur, and when it shows, it sends that start, so the server holds the base
 * that the page shows ({@link #claimBase}). Not thread-safe: the client thread only.
 */
final class EditCandidate {
    private final Function<DinoData, EditModel> modelOf;
    private final Send send;
    private final Consumer<EditVerdict> refused;
    private final BaseRule bases;
    private final Consumer<EntityType<?>> claim;

    /** The Sequencer's genome that the candidate last followed, by identity; null before any. */
    private @Nullable DinoData followed;

    /** The view that {@link #followView} last took, by identity; null before any. */
    private @Nullable EditViewPayload view;

    /** The named variants of that view ({@link #followView}). */
    private List<NamedVariant> viewNamedVariants = List.of();

    /** The candidate that {@link #followed} gives with no change ({@link #startFrom}). */
    private DinoData unchanged = new DinoData();

    private DinoData candidate = new DinoData();
    private @Nullable EditModel model;

    /** The control that changed the candidate and has not let go yet; null for none. */
    private @Nullable Object heldControl;

    /** The candidate before the first change of {@link #heldControl} ({@link #startOf}). */
    private DinoData heldStart = this.candidate;

    /** The view version at the start of the hold: its release sends with it. */
    private int heldViewVersion = EditView.NO_VERSION;

    /** The candidate last sent, from the send until the server syncs its genome; null for none. */
    private @Nullable DinoData awaited;

    /**
     * The candidate that the releases during the wait of an Apply made, until the wait ends ({@link
     * #followApply}); null for none.
     */
    private @Nullable Waiting waiting;

    /** True from a look at the wait of an Apply ({@link Send#holds}) until its end is taken. */
    private boolean applyWaitSeen;

    /**
     * The colours that the server stored for the last Apply beside the ones sent, from the end of
     * its wait until the next release or start from the server's genome; null for none.
     */
    private @Nullable StoredColours applied;

    /**
     * The editing values of a change of the sources while a control held the candidate: the start
     * is checked again when the hold ends ({@link #goBack}); null for none.
     */
    private @Nullable EditGates restartGates;

    /** The colours of the start that the drive locks: the player's next change drops them. */
    private Map<VariantLayer, LayerColour> lockedColours = Map.of();

    /** True while the start is of a Sequencer's genome with no dinosaur base. */
    private boolean withoutBase;

    /** True while the start has the drive's own dinosaur and not the base of the genome. */
    private boolean ofTheDrive;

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
     * @param bases gives the base of a start ({@link AnimalPicker#baseOf})
     * @param claim sends the base of such a start to the server in the base pick packet, which
     *     stores it only while the Sequencer's genome has no dinosaur base ({@link #claimBase})
     * @throws NullPointerException if an argument is null
     */
    EditCandidate(
            Function<DinoData, EditModel> modelOf,
            Send send,
            Consumer<EditVerdict> refused,
            BaseRule bases,
            Consumer<EntityType<?>> claim) {
        this.modelOf = Objects.requireNonNull(modelOf, "modelOf");
        this.send = Objects.requireNonNull(send, "send");
        this.refused = Objects.requireNonNull(refused, "refused");
        this.bases = Objects.requireNonNull(bases, "bases");
        this.claim = Objects.requireNonNull(claim, "claim");
    }

    /**
     * Takes the Sequencer's genome as the candidate, unless a control is held: when its content
     * changed, or when a sent candidate waits for the server's answer. The candidate is the genome
     * in the page's form, or a clean genome of its base ({@link #startFrom}). Builds the new model
     * then. While the colours of an Apply wait, a synced genome is of another submission and
     * changes nothing: the server stores the Apply over it, or refuses it and syncs again. The end
     * of that wait comes first ({@link #followApply}).
     *
     * @param server the Sequencer's genome as the client has it; a new object at each sync
     * @param gates the editing values
     * @return true when the candidate became the server's genome
     */
    boolean follow(DinoData server, EditGates gates) {
        Objects.requireNonNull(server, "server");
        if (this.send.holds()) {
            this.applyWaitSeen = true;
            return false;
        }
        if (followApply(server) || server == this.followed || this.heldControl != null) {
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
     * Takes the end of the wait of an Apply, by the server's refusal or by its synced genome
     * ({@link ColourTry}): notes the server's colours beside the sent ones ({@link #applied}) and
     * sends the candidate that waited for them, with the view version of its first hold. The screen
     * checked it at its release and does not check it again: what changed since is the server's to
     * refuse.
     *
     * @param server the Sequencer's genome as the client has it
     * @return true when the waiting candidate went out, which stands for this genome then
     */
    private boolean followApply(DinoData server) {
        if (!this.applyWaitSeen) {
            return false;
        }
        this.applyWaitSeen = false;
        DinoData sent = lastSent();
        StoredColours colours = StoredColours.of(sent, server);
        this.applied = colours;
        Waiting next = this.waiting;
        if (next == null) {
            return false;
        }
        this.waiting = null;
        if (this.heldControl == null) {
            takeAppliedColours();
        }
        send(colours.applyTo(next.genome()), colours.applyTo(sent), next.viewVersion());
        this.followed = server;
        return true;
    }

    /**
     * Returns true while the colours of an Apply wait for the server, or came and the candidate has
     * not taken them yet ({@link #followApply}): then no release sends, and no Apply ({@link
     * ColourRules#apply}).
     */
    boolean waitsForApply() {
        return this.send.holds() || this.applyWaitSeen;
    }

    /**
     * Starts the candidate and its model from the genome that Begin makes of the Sequencer's genome
     * on the drive in the slot ({@link EditRules#genomeToPrint}), in the page's form ({@link
     * EditForm}). So the page shows what synthesis prints. With no drive or too little DNA for the
     * base that is the genome that the server holds. The start holds no look but the player's own
     * ({@link #withPickedLook}). A genome whose base is no dinosaur becomes a clean genome of the
     * drive's own dinosaur ({@link BaseRule}), or a genome with no base when the drive has no
     * dinosaur DNA; it goes to the server while the page shows ({@link #claimBase}). Edits of
     * another drive whose base this one cannot make start in the same way, but nothing goes to the
     * server: they stay there for their own drive.
     */
    private void startFrom(DinoData server, EditGates gates) {
        this.restartGates = null;
        // A start from the server's genome holds its colours: nothing to take from an Apply.
        this.applyWaitSeen = false;
        this.applied = null;
        EditModel start = this.modelOf.apply(EditForm.of(server, gates));
        this.withoutBase = !start.sources().base().dinosaur();
        EntityType<?> base = this.bases.of(server, true);
        this.ofTheDrive = this.withoutBase || base != server.getBaseDino();
        if (this.ofTheDrive) {
            // A clean genome of the drive's own dinosaur (D840).
            start = this.modelOf.apply(base != null ? EditModel.cleanGenome(base) : new DinoData());
        } else {
            DinoData printed = EditForm.of(start.genomeToPrint(server), gates);
            DinoData shownForm = withPickedLook(start, server, printed);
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
     * Returns the genome that synthesis prints with no look but the player's own: none while the
     * drive keeps the Phenotype gene closed. With no pick synthesis prints the skin set of the
     * biome, and the row and the preview show it ({@link VariantPicks#shownVariant}), but the
     * candidate never holds it. Below 100 % DNA the check refuses each wish that holds a look, and
     * at 100 % the next edit of a gene would store that set as a pick, so a drive from another
     * biome could not change it any more.
     *
     * @param start a model of the same base and drive
     * @param server the Sequencer's genome
     * @param printed the genome that synthesis prints of it; not changed
     */
    private static DinoData withPickedLook(EditModel start, DinoData server, DinoData printed) {
        Phenotype look =
                start.isLookOpen(LookChoice.PHENOTYPE)
                        ? NamedVariants.pickedLook(server, start.context())
                        : Phenotype.NONE;
        return ChoiceList.phenotype(printed, look);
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
     * Tells the candidate that the Edit page shows. A start with the drive's own dinosaur starts
     * again, so its base is the dinosaur that the Sequence tab selects now. For a Sequencer's
     * genome with no dinosaur base it goes to the server ({@link #claimBase}).
     *
     * @param gates the editing values
     */
    void pageShown(EditGates gates) {
        this.shown = true;
        DinoData server = this.followed;
        if (this.ofTheDrive && server != null && this.heldControl == null && this.awaited == null) {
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
     * notes the candidate that it starts from ({@link #startOf}) and the version of the view now
     * ({@link EditView}), which the release sends. A change drops the colours that the drive locks
     * in the start ({@link #withoutLocked}); a control that is back at the start changes nothing
     * and keeps them.
     *
     * @param control the control that changed it, such as a donor slider
     * @param next the new candidate; the model keeps its own copy
     * @throws NullPointerException if an argument is null
     */
    void change(Object control, DinoData next) {
        if (this.heldControl == null) {
            this.heldViewVersion = EditView.version();
        }
        if (control != this.heldControl) {
            this.heldStart = this.candidate;
        }
        this.applyWaitSeen |= this.send.holds();
        this.heldControl = Objects.requireNonNull(control, "control");
        Objects.requireNonNull(next, "next");
        boolean dropsLocked = !this.lockedColours.isEmpty() && !next.equals(this.unchanged);
        this.candidate =
                dropsLocked ? next.withLayerColours(withoutLocked(next.layerColours())) : next;
        buildModel();
    }

    /**
     * Returns the genome that the changes of a control start from, such as each step of a slider's
     * drag: the candidate before the first change of its hold, or now while it holds nothing. A
     * press alone takes no start: another genome can come before the first step, such as the one
     * that the server saved for an Apply, and an older start would bring its colours back.
     *
     * @param control the control
     */
    DinoData startOf(Object control) {
        return control == this.heldControl ? this.heldStart : this.candidate;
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
     * The release of another control does nothing. While the colours of an Apply wait ({@link
     * #waitsForApply}), a candidate that would go out waits for them ({@link #followApply}); the
     * first release after them takes the colours that the server stored for that Apply ({@link
     * #takeAppliedColours}).
     *
     * @param control the control that the player let go of
     * @return true when the release sent the candidate, false also when the candidate waits
     */
    boolean release(Object control) {
        if (control != this.heldControl) {
            return false;
        }
        this.heldControl = null;
        takeAppliedColours();
        DinoData expected = expected();
        EditModel shown = model();
        if (shown.isSendable(expected)) {
            DinoData next = shown.candidate();
            if (waitsForApply()) {
                Waiting before = this.waiting;
                int version = before == null ? this.heldViewVersion : before.viewVersion();
                this.waiting = new Waiting(next, version);
                return false;
            }
            send(next, expected, this.heldViewVersion);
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
     * Sends the candidate that waits for the end of an Apply's wait at once, with the colours that
     * the page has; the server judges it. The screen calls it before it closes: no later refresh
     * sends that candidate, and the server takes no edit of a closed menu.
     */
    void sendWaiting() {
        Waiting next = this.waiting;
        if (next != null) {
            this.waiting = null;
            send(next.genome(), lastSent(), next.viewVersion());
        }
    }

    private void send(DinoData next, DinoData expected, int viewVersion) {
        this.awaited = next;
        this.send.send(wishOf(next, expected), viewVersion);
    }

    /**
     * Gives the candidate, the sent one and the start the colours that the server stored for the
     * last Apply, on each layer that still has the sent colour ({@link ColourTry#rebased}). So a
     * control whose start was taken before they came, such as a held slider, never sends the sent
     * colours back: the server would refuse a moved follower that seems edited alone.
     */
    private void takeAppliedColours() {
        StoredColours colours = this.applied;
        if (colours == null) {
            return;
        }
        // Once: a later Apply of the sent colour is the player's own wish.
        this.applied = null;
        DinoData sent = this.awaited;
        if (sent != null) {
            this.awaited = colours.applyTo(sent);
        }
        this.unchanged = colours.applyTo(this.unchanged);
        DinoData next = colours.applyTo(this.candidate);
        if (next != this.candidate) {
            this.candidate = next;
            buildModel();
        }
    }

    /**
     * Ends the hold of a control and never sends: the candidate goes back to the genome the server
     * will hold ({@link #goBack}), as for a refused release, but with no reason. For a candidate
     * that is only looked at, such as a base below the clone threshold in the preview (decision
     * 23). The discard of another control does nothing. The genome goes back with the colours that
     * the server stored for the last Apply ({@link #takeAppliedColours}).
     *
     * @param control the control whose candidate is dropped
     */
    void discard(Object control) {
        if (control != this.heldControl) {
            return;
        }
        this.heldControl = null;
        takeAppliedColours();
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

    /**
     * The genome that the server will hold: the candidate that waits for the end of an Apply's
     * wait, else the last one sent.
     */
    private DinoData expected() {
        return this.waiting != null ? this.waiting.genome() : lastSent();
    }

    /** The last send while its answer is awaited, else the start. */
    private DinoData lastSent() {
        return this.awaited != null ? this.awaited : this.unchanged;
    }

    /**
     * Returns the Sequencer's genome that a pick is checked against: the candidate last sent, or
     * let go to be sent, while its answer is awaited, else the genome last synced; null before the
     * first sync. A named variant that the server will keep is tested with its stored genes ({@link
     * VariantPicks#blockedReason}). A genome of another drive than the one in the slot counts as a
     * clean one ({@link EditRules#ownEdits}).
     */
    @Nullable
    DinoData storedGenome() {
        DinoData stored = heldByServer();
        return stored == null ? null : EditRules.ownEdits(stored, model().sources().drive());
    }

    /**
     * Returns the dinosaur that Begin makes, as the player's pages show it: the server refuses a
     * Begin for another one. It is the base that the drive in the slot gives ({@link BaseRule}) for
     * the genome that the server will hold, so a Begin just after the player's own pick of a base
     * names that base.
     *
     * @return the base, or null before the first sync and when neither the genome nor the drive has
     *     one
     */
    @Nullable
    EntityType<?> baseOfBegin() {
        DinoData stored = heldByServer();
        return stored == null ? null : this.bases.of(stored, true);
    }

    /**
     * The candidate last sent, or let go to be sent, while its answer is awaited, else the genome
     * last synced; null before the first sync.
     */
    private @Nullable DinoData heldByServer() {
        return this.waiting != null || this.awaited != null ? expected() : this.followed;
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
     * Sequencer's genome ({@link #startFrom}): another drive gives a clean genome of the base, and
     * the drive of the edits gives them back. So also a drive that allows less than the edits never
     * holds the page in a genome that no edit can leave. While a control holds it, the start is
     * checked again when the hold ends.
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
     * Takes the server's view: one of another version, or with other named variants, builds the
     * model again ({@link #rebuild}). The check and the Variant row read the named variants, and a
     * new version comes from each reload of the rules or of the species, whose new editing values
     * and skin sets the model must take before the page sends that version. Any other view changes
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
        boolean sameVersion = versionOf(next) == versionOf(this.view);
        this.view = next;
        List<NamedVariant> namedVariants = namedVariantsOf(next);
        if (sameVersion && namedVariants.equals(this.viewNamedVariants)) {
            return;
        }
        this.viewNamedVariants = namedVariants;
        rebuild(gates);
    }

    /**
     * Returns the facts of a base species with the skin sets of its projection and the named
     * variants of a view, the page's one way to build them ({@code EditPage.baseSpecies}): the base
     * set alone with no projection, and no named variant with no view.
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
        return facts.of(base, projection, namedVariantsOf(view));
    }

    private static List<NamedVariant> namedVariantsOf(@Nullable EditViewPayload view) {
        return view == null ? List.of() : view.namedVariants();
    }

    private static int versionOf(@Nullable EditViewPayload view) {
        return view == null ? EditView.NO_VERSION : view.viewVersion();
    }

    /**
     * Returns what the last view says of the base of a model, or null for nothing. A view is of the
     * Sequencer's genome, so it says nothing of another base that the player picks or looks at. For
     * edits of another drive it is of the base that the server gives a clean genome with no pick
     * ({@code SequencerBlockEntity#editsInSlot}), and it holds a view of each other dinosaur that
     * the Sequence tab can pick there ({@link EditViewPayload#others}).
     *
     * @param shown a model of the page
     */
    @Nullable
    EditViewPayload viewOf(EditModel shown) {
        return viewOf(shown.candidate(), shown.sources().drive());
    }

    /**
     * Returns what the last view says of the base of a genome ({@link #viewOf(EditModel)}), for a
     * genome that has no model yet.
     *
     * @param genome a genome of the page
     * @param drive the drive in the slot
     */
    @Nullable
    EditViewPayload viewOf(DinoData genome, DriveData drive) {
        DinoData server = this.followed;
        EditViewPayload last = EditView.current();
        if (server == null || last == null) {
            return null;
        }
        boolean ofAnother =
                !drive.equals(DriveData.EMPTY) && EditRules.isOfAnotherDrive(server, drive);
        EntityType<?> species = ofAnother ? this.bases.of(server, false) : server.getBaseDino();
        EntityType<?> base = genome.getBaseDino();
        if (species == base) {
            return last;
        }
        return base == null ? null : last.others().get(base);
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

        /**
         * Returns true while the colours of an Apply wait for the server, which can store others
         * ({@link ColourTry#isAwaited}): a release then waits for them. A send with no colour try
         * never holds.
         */
        default boolean holds() {
            return false;
        }
    }

    /**
     * A candidate that passed the check at its release and waits for the end of an Apply's wait.
     *
     * @param genome the candidate, with every change since the Apply
     * @param viewVersion the view version of the first hold that changed it
     */
    private record Waiting(DinoData genome, int viewVersion) {}

    /**
     * The colours that the server stored for an Apply, beside the ones that the candidate sent.
     * They are of one base species: a candidate of another base keeps its own.
     *
     * @param base the base of the sent candidate
     * @param sent the colours of the sent candidate that the later candidates are built on
     * @param stored the colours of the server's genome at the end of the Apply's wait
     */
    private record StoredColours(
            @Nullable EntityType<?> base,
            Map<VariantLayer, LayerColour> sent,
            Map<VariantLayer, LayerColour> stored) {
        /** The colours of a sent candidate and of the server's genome; of another base, none. */
        static StoredColours of(DinoData sent, DinoData server) {
            boolean sameBase = sent.getBaseDino() == server.getBaseDino();
            DinoData stored = sameBase ? server : sent;
            return new StoredColours(
                    sent.getBaseDino(), sent.layerColours(), stored.layerColours());
        }

        /**
         * Returns the genome with the stored colour on each layer that has the sent one; the genome
         * itself when it has another base.
         */
        DinoData applyTo(DinoData genome) {
            if (genome.getBaseDino() != this.base) {
                return genome;
            }
            Map<VariantLayer, LayerColour> colours =
                    ColourTry.rebased(genome.layerColours(), this.sent, this.stored);
            return colours.equals(genome.layerColours())
                    ? genome
                    : genome.withLayerColours(colours);
        }
    }

    /**
     * Gives the base dinosaur that the Sequencer's genome has on the drive in the slot, by the rule
     * that the server has too ({@link AnimalPicker#baseOf}).
     */
    @FunctionalInterface
    interface BaseRule {
        /**
         * Returns the base of a start.
         *
         * @param stored the Sequencer's genome as the client has it
         * @param picks true to count the dinosaur that the Sequence tab selects, false for the base
         *     that the server gives without it
         * @return the base, or null when the genome has none and the drive has no dinosaur DNA
         */
        @Nullable
        EntityType<?> of(DinoData stored, boolean picks);
    }

    /** Builds the facts of a base species: {@code BaseSpecies.of}, or a unit test's stand-in. */
    @FunctionalInterface
    interface SpeciesFacts {
        /**
         * Returns the facts of a base.
         *
         * @param base the base, or null when none is picked
         * @param projection the server's projection of the base, or null for none
         * @param namedVariants the named variants of the base's view
         * @return the facts
         */
        BaseSpecies of(
                @Nullable EntityType<?> base,
                @Nullable SpeciesProjection projection,
                List<NamedVariant> namedVariants);
    }
}
