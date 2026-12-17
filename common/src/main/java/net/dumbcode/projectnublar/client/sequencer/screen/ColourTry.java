package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.EditVerdict;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import org.jetbrains.annotations.Nullable;

/**
 * The colour try of a page: the layer colours that the preview shows and that only Apply sends, the
 * selected layer and the swap of the donor swatches. The page keeps one for its screen, so closing
 * the window keeps it and closing the screen drops it. One Apply at a time: Apply notes the colours
 * and the number of the send that it waits for, and while they wait Apply is off ({@link
 * #isAwaited}). A later send of the page takes over the wait with its own number and colours, and
 * the try takes its colours on the layers that still hold the sent ones ({@link #sending}).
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
     * Sets new colours as the try. Colours equal to the ones the genome will hold are no try: the
     * sent colours while they wait, else the genome's.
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
        Map<VariantLayer, LayerColour> waiting = this.sent;
        Map<VariantLayer, LayerColour> expected = waiting != null ? waiting : genome.layerColours();
        this.colours = copy.equals(expected) ? null : Map.copyOf(copy);
        this.version++;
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
     * the number of each send, and a later send while the sent colours wait, such as another base
     * or a donor that leaves, takes over the wait with its own number and colours, and the try
     * follows it ({@link #takeOver}). Apply notes its own colours after its send ({@link #sent}).
     *
     * @param send the send of the edit packet, which returns the number of each send
     * @return the send to give the page's candidate
     */
    EditCandidate.Send sending(EditCandidate.Send send) {
        Objects.requireNonNull(send, "send");
        return (wish, viewVersion) -> {
            int number = send.send(wish, viewVersion);
            this.lastNumber = number;
            Map<VariantLayer, LayerColour> replaced = this.sent;
            if (replaced != null) {
                Map<VariantLayer, LayerColour> later = Map.copyOf(wish.layerColours());
                this.sent = later;
                this.awaitedNumber = number;
                this.saved = false;
                takeOver(replaced, later, false);
            }
            return number;
        };
    }

    /**
     * Takes new colours into the try in place of the sent ones: a layer that still has the colour
     * that Apply sent takes the new colour, or none when there is none, such as the swatch of a
     * donor that left. A layer that the player changed after the send keeps the change. Only at the
     * saved genome does a try equal to the new colours end; while a later send waits, the try
     * stays, so a refusal of that send still leaves the colours to apply again.
     *
     * @param saved true when {@code later} is the saved genome's colours
     */
    private void takeOver(
            Map<VariantLayer, LayerColour> replaced,
            Map<VariantLayer, LayerColour> later,
            boolean saved) {
        Map<VariantLayer, LayerColour> tried = this.colours;
        if (tried == null) {
            return;
        }
        Map<VariantLayer, LayerColour> kept = new LinkedHashMap<>(tried);
        Set<VariantLayer> layers = new HashSet<>(replaced.keySet());
        layers.addAll(later.keySet());
        for (VariantLayer layer : layers) {
            LayerColour applied = replaced.get(layer);
            LayerColour next = later.get(layer);
            if (!Objects.equals(tried.get(layer), applied) || Objects.equals(applied, next)) {
                continue;
            }
            if (next == null) {
                kept.remove(layer);
            } else {
                kept.put(layer, next);
            }
        }
        Map<VariantLayer, LayerColour> followed =
                saved && kept.equals(later) ? null : Map.copyOf(kept);
        if (!Objects.equals(followed, tried)) {
            this.colours = followed;
            this.version++;
        }
    }

    /** Returns true while colours that Apply sent wait for the server's answer: Apply is off. */
    boolean isAwaited() {
        return this.sent != null;
    }

    /**
     * Takes the server's answer to an edit packet of the page. An answer of another number changes
     * nothing. A refusal of the awaited send ends the wait and keeps the try, unless the try is the
     * colours that the genome holds. Its {@code OK} marks the try as saved: the next genome that
     * the server syncs ends the wait ({@link #follow}).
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
            dropWhenHeld(server.layerColours());
        }
        return Answer.REFUSED;
    }

    /**
     * Follows the Sequencer's genome. After the server's {@code OK} of the awaited send, the next
     * synced genome is the saved one: each layer of the try that still holds its sent colour takes
     * the genome's colour, a layer that the player changed after the send stays, and the wait ends.
     * The server always syncs an accepted edit after its answer. Before the answer any sync changes
     * nothing. While nothing waits, a try equal to the genome's colours ends.
     *
     * @param server the Sequencer's genome as the client has it; a new object at each sync
     * @return {@link Answer#ACCEPTED} when the saved genome ended the wait, else {@link
     *     Answer#NONE}
     */
    Answer follow(DinoData server) {
        Map<VariantLayer, LayerColour> waiting = this.sent;
        if (waiting == null) {
            dropWhenHeld(server.layerColours());
            return Answer.NONE;
        }
        if (!this.saved || server == this.heldAtAnswer) {
            return Answer.NONE;
        }
        this.sent = null;
        this.saved = false;
        this.heldAtAnswer = null;
        takeOver(waiting, server.layerColours(), true);
        return Answer.ACCEPTED;
    }

    private void dropWhenHeld(Map<VariantLayer, LayerColour> held) {
        Map<VariantLayer, LayerColour> tried = this.colours;
        if (tried != null && tried.equals(held)) {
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
