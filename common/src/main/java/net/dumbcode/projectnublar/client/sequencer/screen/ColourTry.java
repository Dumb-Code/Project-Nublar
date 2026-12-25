package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.EditRules;
import net.dumbcode.projectnublar.api.dinosaur.EditVerdict;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/**
 * The colour try of a page: the layer colours that the preview shows and that only Apply sends, the
 * selected layer and the swap of the donor swatches. The page keeps one for its screen, so closing
 * the window keeps it and closing the screen drops it. A try goes with the drive and the dinosaur
 * that it was made on, as the edits do: another drive in the slot drops it ({@link #followDrive}),
 * and so does another dinosaur on the page ({@link #followBase}). One Apply at a time: Apply notes
 * the colours and the number of the send that it waits for, and while they wait Apply is off
 * ({@link #isAwaited}) and the page sends nothing else: the server can store other colours than the
 * sent ones, so the page's candidate holds a later release until they come ({@link #sending},
 * {@link EditCandidate}). That release goes out as soon as the saved genome is there, and the try
 * follows its colours, so a donor that left while Apply waited takes its applied swatch out of the
 * try.
 *
 * <p>The wait ends at the server's answer to that very send ({@link #answered}, F1.5b Task 16): a
 * refusal ends it and keeps the try; {@code OK} marks the try as saved, and the next genome that
 * the server syncs is the saved one, also when the server stored another colour than the one sent
 * ({@link #follow}). A sync before the answer, such as another player's edit, changes nothing, and
 * no other sync drops the try. The player may go on trying while it waits. Not thread-safe: the
 * client thread only.
 */
final class ColourTry {
    private @Nullable Map<VariantLayer, LayerColour> colours;

    /** The colours that the awaited send holds, until the wait ends; null for none. */
    private @Nullable Map<VariantLayer, LayerColour> sent;

    /** The number of the send that the wait is for. */
    private int awaitedNumber;

    /** The number of the page's last send. */
    private int lastNumber;

    /** True from the server's {@code OK} of the awaited send until the next synced genome. */
    private boolean saved;

    /** The genome that the client held at the {@code OK}, by identity; the next is the saved. */
    private @Nullable DinoData heldAtAnswer;

    /**
     * The colours of the genome that ended the last wait as saved, until the page's next refresh
     * ({@link #follow}); null for none. A send in that time is the release that waited ({@link
     * #followSend}).
     */
    private @Nullable Map<VariantLayer, LayerColour> justSaved;

    /** The drive that was in the slot last ({@link #followDrive}); empty before the first one. */
    private DriveData drive = DriveData.EMPTY;

    /** True while the slot is empty: a drive with no id can then be another one after it. */
    private boolean driveOut;

    /** The DNA of the last sample in the input slot ({@link #noteSample}); null before one. */
    private @Nullable DNAData sample;

    /** The dinosaur that the try was made on ({@link #set}); null for none. */
    private @Nullable EntityType<?> base;

    private @Nullable VariantLayer selected;
    private boolean swapped;
    private int version;

    /** Returns true while a try waits for Apply: the "Unapplied changes" badge shows. */
    boolean isActive() {
        return this.colours != null;
    }

    /** Returns a number that changes with each change of the try. */
    int version() {
        return this.version;
    }

    /**
     * Returns the colours that the preview shows: the try's, else the genome's.
     *
     * @param genome the candidate genome
     */
    Map<VariantLayer, LayerColour> colours(DinoData genome) {
        Map<VariantLayer, LayerColour> tried = this.colours;
        return tried != null ? tried : genome.layerColours();
    }

    /**
     * Sets new colours as the try. Colours equal to the genome's are no try, but not while sent
     * colours wait: then every colour stays a try, also the sent ones, so a refusal leaves it.
     *
     * @param next the colours; copied, unset colours left out
     * @param genome the candidate genome
     */
    void set(Map<VariantLayer, LayerColour> next, DinoData genome) {
        Map<VariantLayer, LayerColour> copy = new LinkedHashMap<>();
        for (Map.Entry<VariantLayer, LayerColour> entry : next.entrySet()) {
            if (!entry.getValue().isUnset()) {
                copy.put(entry.getKey(), entry.getValue());
            }
        }
        boolean isHeld = this.sent == null && copy.equals(genome.layerColours());
        this.colours = isHeld ? null : Map.copyOf(copy);
        this.base = genome.getBaseDino();
        this.version++;
    }

    /**
     * Follows the drive in the slot: another drive drops the try, so Apply never stores the colours
     * of one drive on the next. An empty slot keeps it, because the same drive can come back; so
     * does the same drive with more DNA. With no drive yet since the screen opened, the try is of
     * the stored edits, which name their drive. The page calls it in each refresh, also while
     * another tab shows, and the same value is one reference compare.
     *
     * @param next the drive in the slot, {@link DriveData#EMPTY} for none
     * @param server the Sequencer's genome as the client has it, or null when the block is gone
     * @return true when another drive came
     */
    boolean followDrive(DriveData next, @Nullable DinoData server) {
        DriveData last = this.drive;
        boolean wasOut = this.driveOut;
        this.driveOut = next.equals(DriveData.EMPTY);
        if (next == last || this.driveOut) {
            return false;
        }
        this.drive = next;
        boolean isSame =
                last.equals(DriveData.EMPTY)
                        ? server == null || !EditRules.isOfAnotherDrive(server, next)
                        : isSameDrive(last, next, wasOut);
        if (!isSame) {
            drop();
        }
        return !isSame;
    }

    /**
     * Notes the sample in the input slot. A run puts its DNA on the drive, which is then still the
     * same drive ({@link #isSameDrive}). The page calls it in each refresh after {@link
     * #followDrive}, so a drive that comes back from a run meets the sample of that run. An empty
     * slot changes nothing: the client can hear of the used sample before it hears of the drive.
     *
     * @param next the DNA of the sample, or null for none; kept, never changed
     */
    void noteSample(@Nullable DNAData next) {
        if (next != null && next.getEntityType() != null) {
            this.sample = next;
        }
    }

    /**
     * Whether two values of the slot are of one drive. A drive that went in after the screen opened
     * has no id until the first edit on it, and that edit gives the id and changes nothing else on
     * the drive. While it has none, a slot that was never empty has the same drive when the DNA is
     * the same, so a saved preset keeps the try, or when the DNA of the sample came on it, as a run
     * leaves it. Any other DNA is of another drive.
     *
     * @param wasOut true when the slot was empty between the two values
     */
    private boolean isSameDrive(DriveData last, DriveData next, boolean wasOut) {
        if (last.hasId()) {
            return last.id().equals(next.id());
        }
        if (wasOut) {
            return false;
        }
        DriveData afterRun = this.sample == null ? last : last.withSample(this.sample);
        return next.id()
                .map(id -> next.equals(last.withId(id)) || next.equals(afterRun.withId(id)))
                .orElseGet(() ->
                        next.equals(afterRun)
                                || !SequenceTabRules.lostDna(last, next)
                                        && !SequenceTabRules.lostDna(next, last));
    }

    /**
     * Follows the dinosaur of the page: a try of another dinosaur goes. The page changes its
     * dinosaur with no pick on a drive that cannot make the one of the stored edits: with the row
     * that the Sequence tab selects, or when that drive gets enough DNA. While a control holds the
     * candidate the try stays: the picker holds a dinosaur with too little DNA that the player only
     * looks at, and the page goes back to its own one after it.
     *
     * @param candidate the page's candidate, with a model
     */
    void followBase(EditCandidate candidate) {
        if (!candidate.isHeld()) {
            followBase(candidate.model().candidate());
        }
    }

    /**
     * Drops a try of another dinosaur than the one of a genome ({@link
     * #followBase(EditCandidate)}).
     *
     * @param genome the genome that the page shows and that no control holds
     */
    void followBase(DinoData genome) {
        if (this.base != genome.getBaseDino()) {
            drop();
        }
    }

    /** Drops the try; colours that Apply sent still wait for the server's answer. */
    void drop() {
        if (this.colours != null) {
            this.colours = null;
            this.version++;
        }
    }

    /**
     * Notes the colours that Apply sent, with the number of its send, the page's last ({@link
     * #sending}): Apply is off until the server answers that number.
     *
     * @param colours the layer colours of the sent genome
     */
    void sent(Map<VariantLayer, LayerColour> colours) {
        this.sent = Map.copyOf(colours);
        this.awaitedNumber = this.lastNumber;
        this.saved = false;
    }

    /**
     * Returns the page's send of its candidate that keeps the wait of an Apply in step: it notes
     * the number of each send, which Apply waits for ({@link #sent}), holds the page's later
     * releases while the sent colours wait ({@link EditCandidate.Send#holds}), and lets the try
     * follow the release that waited ({@link #followSend}).
     *
     * @param out the send of the edit packet, which returns the number of each send
     * @return the send to give the page's candidate
     */
    EditCandidate.Send sending(EditCandidate.Send out) {
        Objects.requireNonNull(out, "out");
        return new EditCandidate.Send() {
            @Override
            public int send(DinoData wish, int viewVersion) {
                int number = out.send(wish, viewVersion);
                ColourTry.this.lastNumber = number;
                followSend(wish.layerColours());
                return number;
            }

            @Override
            public boolean holds() {
                return isAwaited();
            }
        };
    }

    /**
     * Takes the colours of a send that goes out just after the saved genome of an Apply, as the
     * release that waited for it does: each layer of the try that holds the saved colour takes the
     * sent colour, or none, such as the swatch of a donor that left while Apply waited. A layer
     * that the player changed stays, and the try stays while the send waits for its answer.
     */
    private void followSend(Map<VariantLayer, LayerColour> later) {
        Map<VariantLayer, LayerColour> saved = this.justSaved;
        Map<VariantLayer, LayerColour> tried = this.colours;
        this.justSaved = null;
        if (saved == null || tried == null) {
            return;
        }
        Map<VariantLayer, LayerColour> kept = Map.copyOf(rebased(tried, saved, later));
        if (!kept.equals(tried)) {
            this.colours = kept;
            this.version++;
        }
    }

    /**
     * Takes the saved genome's colours into the try in place of the sent ones ({@link #rebased}),
     * and ends a try that equals them.
     */
    private void takeOver(
            Map<VariantLayer, LayerColour> sent, Map<VariantLayer, LayerColour> saved) {
        Map<VariantLayer, LayerColour> tried = this.colours;
        if (tried == null) {
            return;
        }
        Map<VariantLayer, LayerColour> kept = rebased(tried, sent, saved);
        Map<VariantLayer, LayerColour> followed = kept.equals(saved) ? null : Map.copyOf(kept);
        if (!Objects.equals(followed, tried)) {
            this.colours = followed;
            this.version++;
        }
    }

    /**
     * Returns colours that were built on sent ones, with the stored colour on each layer that still
     * has the sent colour, or with none there when the server stored none, such as the follower of
     * a lead that lost its colour. A layer that was changed after the send keeps the change. The
     * one rule of the try and of the page's candidate after an Apply: the server can store another
     * colour than the sent one, a moved link follower or a nudge (D796).
     *
     * @param colours the colours built on the sent ones; not changed
     * @param sent the colours that the send held
     * @param stored the colours that the server stored for it
     * @return a new map
     */
    static Map<VariantLayer, LayerColour> rebased(
            Map<VariantLayer, LayerColour> colours,
            Map<VariantLayer, LayerColour> sent,
            Map<VariantLayer, LayerColour> stored) {
        Map<VariantLayer, LayerColour> kept = new LinkedHashMap<>(colours);
        Set<VariantLayer> layers = new HashSet<>(sent.keySet());
        layers.addAll(stored.keySet());
        for (VariantLayer layer : layers) {
            LayerColour applied = sent.get(layer);
            LayerColour next = stored.get(layer);
            if (!Objects.equals(colours.get(layer), applied) || Objects.equals(applied, next)) {
                continue;
            }
            if (next == null) {
                kept.remove(layer);
            } else {
                kept.put(layer, next);
            }
        }
        return kept;
    }

    /** Returns true while colours that Apply sent wait for the server's answer: Apply is off. */
    boolean isAwaited() {
        return this.sent != null;
    }

    /**
     * Takes the server's answer to an edit packet of the page. An answer of another number changes
     * nothing. A refusal of the awaited send ends the wait and keeps the try, unless the drive's
     * own edits have its colours. Its {@code OK} marks the try as saved: the next genome that the
     * server syncs ends the wait ({@link #follow}).
     *
     * @param number the number of the answered send
     * @param verdict the server's verdict
     * @param server the Sequencer's genome as the client has it, or null when the block is gone
     * @return {@link Answer#REFUSED} for a refusal of the awaited send, else {@link Answer#NONE}
     */
    Answer answered(int number, EditVerdict verdict, @Nullable DinoData server) {
        if (this.sent == null || this.saved || number != this.awaitedNumber) {
            return Answer.NONE;
        }
        if (verdict == EditVerdict.OK) {
            this.saved = true;
            this.heldAtAnswer = server;
            return Answer.NONE;
        }
        this.sent = null;
        if (server != null) {
            dropWhenHeld(server);
        }
        return Answer.REFUSED;
    }

    /**
     * Follows the Sequencer's genome. After the server's {@code OK} of the awaited send, the next
     * synced genome is the saved one: each layer of the try that still holds its sent colour takes
     * the genome's colour, a layer that the player changed after the send stays, and the wait ends.
     * The server always syncs an accepted edit after its answer. Before the answer any sync changes
     * nothing. While nothing waits, a try ends when the drive's own edits have its colours. The
     * page calls it in each refresh before {@link EditCandidate#follow}, which then sees the end of
     * the wait and sends the release that waited ({@link #followSend}).
     *
     * @param server the Sequencer's genome as the client has it; a new object at each sync
     * @return {@link Answer#ACCEPTED} when the saved genome ended the wait, else {@link
     *     Answer#NONE}
     */
    Answer follow(DinoData server) {
        this.justSaved = null;
        Map<VariantLayer, LayerColour> waiting = this.sent;
        if (waiting == null) {
            dropWhenHeld(server);
            return Answer.NONE;
        }
        if (!this.saved || server == this.heldAtAnswer) {
            return Answer.NONE;
        }
        this.sent = null;
        this.saved = false;
        this.heldAtAnswer = null;
        takeOver(waiting, server.layerColours());
        this.justSaved = server.layerColours();
        return Answer.ACCEPTED;
    }

    /**
     * Drops a try that the edits of the drive in the slot hold already ({@link
     * EditRules#ownEdits}). Equal colours that the Sequencer keeps for another drive say nothing.
     */
    private void dropWhenHeld(DinoData server) {
        Map<VariantLayer, LayerColour> tried = this.colours;
        if (tried != null && tried.equals(EditRules.ownEdits(server, this.drive).layerColours())) {
            drop();
        }
    }

    /**
     * Returns the genome with the try's colours, or the genome itself with no try.
     *
     * @param genome the candidate genome; not changed
     */
    DinoData applyTo(DinoData genome) {
        Map<VariantLayer, LayerColour> tried = this.colours;
        return tried == null ? genome : genome.withLayerColours(tried);
    }

    /** Returns the selected layer, or null before the window chose one. */
    @Nullable
    VariantLayer selected() {
        return this.selected;
    }

    /** Selects the layer that the tools act on. */
    void select(@Nullable VariantLayer key) {
        this.selected = key;
    }

    /** Returns true while the first swatch goes to the second layer and the second to the first. */
    boolean isSwapped() {
        return this.swapped;
    }

    /** Swaps the layers of the two donor swatches. */
    void swap() {
        this.swapped = !this.swapped;
    }

    /** The server's answer to a try that Apply sent. */
    enum Answer {
        /** No end of the wait. */
        NONE,
        /** The saved genome came: the wait ended, and the try took the saved colours. */
        ACCEPTED,
        /** The server refused the sent colours; the try stays. */
        REFUSED
    }
}
