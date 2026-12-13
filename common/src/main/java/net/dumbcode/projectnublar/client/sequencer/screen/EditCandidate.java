package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.config.EditGates;
import org.jetbrains.annotations.Nullable;

/**
 * The candidate genome of the Edit page through one edit, and its {@link EditModel}. A control of
 * the page installs a changed candidate ({@link #change}), which shows in the model at once, and
 * holds the candidate until its own release ({@link #release}). The release sends a candidate that
 * the server's check passes and that differs from the Sequencer's genome; any other goes back to
 * that genome. While a sent candidate waits for the server's answer, the sent candidate stands in
 * for the Sequencer's genome, so a quick change back to the old value is sent too.
 *
 * <p>While no control is held, the candidate follows the Sequencer's genome when the server syncs a
 * new one ({@link #follow}). After a send it also follows the same genome synced again: the server
 * syncs it after a refusal ({@code SequencerBlockEntity#applyEdit}), so a refused candidate goes
 * back to the server's value. Not thread-safe: the client thread only.
 */
final class EditCandidate {
    private final Function<DinoData, EditModel> modelOf;
    private final Consumer<DinoData> send;

    /** The Sequencer's genome that the candidate last followed, by identity; null before any. */
    private @Nullable DinoData followed;

    /** {@link #followed} in the form that the page writes: the candidate with no change. */
    private DinoData unchanged = new DinoData();

    private DinoData candidate = new DinoData();
    private @Nullable EditModel model;

    /** The control that changed the candidate and has not let go yet; null for none. */
    private @Nullable Object heldControl;

    /** The candidate last sent, from the send until the server syncs its genome; null for none. */
    private @Nullable DinoData awaited;

    /**
     * Makes the candidate of a page, an empty genome until the first {@link #follow}.
     *
     * @param modelOf builds the model of a candidate from what the page knows now
     * @param send sends a candidate to the server in the checked edit packet
     * @throws NullPointerException if an argument is null
     */
    EditCandidate(Function<DinoData, EditModel> modelOf, Consumer<DinoData> send) {
        this.modelOf = Objects.requireNonNull(modelOf, "modelOf");
        this.send = Objects.requireNonNull(send, "send");
    }

    /**
     * Takes the Sequencer's genome as the candidate, unless a control is held: when its content
     * changed, or when a sent candidate waits for the server's answer. Builds the new model then.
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
        this.unchanged = EditModel.toNewForm(server, gates);
        this.candidate = this.unchanged;
        rebuild();
        return true;
    }

    /**
     * Installs a changed candidate from a control of the page and builds its model at once. The
     * control holds the candidate until it lets go ({@link #release}).
     *
     * @param control the control that changed it, such as a donor slider
     * @param next the new candidate; the model keeps its own copy
     * @throws NullPointerException if an argument is null
     */
    void change(Object control, DinoData next) {
        this.heldControl = Objects.requireNonNull(control, "control");
        this.candidate = Objects.requireNonNull(next, "next");
        rebuild();
    }

    /**
     * Ends the hold of a control. When the control is the one that holds the candidate, sends a
     * candidate that the server's check passes and that differs from the genome the server will
     * hold: the candidate last sent while its answer is awaited, else the Sequencer's genome. Any
     * other candidate goes back to that genome. The release of another control does nothing.
     *
     * @param control the control that the player let go of
     * @return true when the release sent the candidate
     */
    boolean release(Object control) {
        if (control != this.heldControl) {
            return false;
        }
        this.heldControl = null;
        DinoData expected = this.awaited != null ? this.awaited : this.unchanged;
        EditModel shown = model();
        if (shown.isSendable(expected)) {
            DinoData sent = shown.candidate();
            this.awaited = sent;
            this.send.accept(sent);
            return true;
        }
        if (!this.candidate.equals(expected)) {
            this.candidate = expected;
            rebuild();
        }
        return false;
    }

    /**
     * Ends the hold of a control and never sends: the candidate goes back to the genome the server
     * will hold, as for a refused release. For a candidate that is only looked at, such as a base
     * below the clone threshold in the preview (decision 23). The discard of another control does
     * nothing.
     *
     * @param control the control whose candidate is dropped
     */
    void discard(Object control) {
        if (control != this.heldControl) {
            return;
        }
        this.heldControl = null;
        DinoData expected = this.awaited != null ? this.awaited : this.unchanged;
        if (!this.candidate.equals(expected)) {
            this.candidate = expected;
            rebuild();
        }
    }

    /** Builds the model again, after the drive in the slot or the gene table changed. */
    void rebuild() {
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
}
