package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import org.jetbrains.annotations.Nullable;

/**
 * The colour try of a page: the layer colours that the preview shows and that only Apply sends, the
 * selected layer and the swap of the donor swatches. The page keeps one for its screen, so closing
 * the window keeps it and closing the screen drops it. One Apply at a time: Apply notes the colours
 * that it sent, and while they wait Apply is off ({@link #isAwaited}). The wait ends at the
 * server's acceptance, a synced genome that holds the sent colours ({@link #follow}), or at the
 * server's refusal ({@link #refused}); a later send of the page replaces the sent colours, and the
 * try takes its colours on the layers that still hold the sent ones ({@link #sending}). Closing the
 * screen drops it with the page. The player may go on trying while it waits, and no other sync
 * drops that try. Not thread-safe: the client thread only.
 */
final class ColourTry {
    private @Nullable Map<VariantLayer, LayerColour> colours;

    /** The colours that Apply sent, until the server accepts or refuses them; null for none. */
    private @Nullable Map<VariantLayer, LayerColour> sent;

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
     * Notes the colours that Apply sent: Apply is off until the server answers.
     *
     * @param colours the layer colours of the sent genome
     */
    void sent(Map<VariantLayer, LayerColour> colours) {
        this.sent = Map.copyOf(colours);
    }

    /**
     * Returns the page's send of its candidate that keeps the wait of an Apply in step: a later
     * send while the sent colours wait, such as another base or a donor that leaves before the
     * server's sync, replaces them with its own, and the try follows it ({@link #followSend}). The
     * wait then ends when the server's genome holds the later colours ({@link #follow}), or at a
     * refusal. Apply notes its own colours after its send ({@link #sent}).
     *
     * @param send the send of the edit packet
     * @return the send to give the page's candidate
     */
    Consumer<DinoData> sending(Consumer<DinoData> send) {
        Objects.requireNonNull(send, "send");
        return wish -> {
            Map<VariantLayer, LayerColour> replaced = this.sent;
            if (replaced != null) {
                Map<VariantLayer, LayerColour> later = Map.copyOf(wish.layerColours());
                this.sent = later;
                followSend(replaced, later);
            }
            send.accept(wish);
        };
    }

    /**
     * Takes a later send into the try: a layer that still has the colour that Apply sent takes the
     * later send's colour, or none when the send dropped it, such as the swatch of a donor that
     * left. A layer that the player changed after Apply keeps the change. A try equal to the later
     * colours ends.
     */
    private void followSend(
            Map<VariantLayer, LayerColour> replaced, Map<VariantLayer, LayerColour> later) {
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
        Map<VariantLayer, LayerColour> followed = kept.equals(later) ? null : Map.copyOf(kept);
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
     * Follows the Sequencer's genome: a genome that holds the sent colours is the server's
     * acceptance. While nothing waits, or at the acceptance, a try equal to the genome's colours
     * ends. While the sent colours wait, any other sync changes nothing.
     *
     * @param server the Sequencer's genome as the client has it
     * @return {@link Answer#ACCEPTED} for the acceptance of the sent colours, else {@link
     *     Answer#NONE}
     */
    Answer follow(DinoData server) {
        Map<VariantLayer, LayerColour> held = server.layerColours();
        Map<VariantLayer, LayerColour> waiting = this.sent;
        if (waiting != null && !waiting.equals(held)) {
            return Answer.NONE;
        }
        this.sent = null;
        dropWhenHeld(held);
        return waiting != null ? Answer.ACCEPTED : Answer.NONE;
    }

    /**
     * Takes the server's refusal of an edit packet while the sent colours wait: one Apply at a
     * time, so it is theirs. The try stays, unless it is the colours that the genome holds. Without
     * a wait it changes nothing.
     *
     * @param server the Sequencer's genome as the client has it, or null when the block is gone
     * @return {@link Answer#REFUSED} when colours that Apply sent waited, else {@link Answer#NONE}
     */
    Answer refused(@Nullable DinoData server) {
        if (this.sent == null) {
            return Answer.NONE;
        }
        this.sent = null;
        if (server != null) {
            dropWhenHeld(server.layerColours());
        }
        return Answer.REFUSED;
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
        /** No answer in this sync. */
        NONE,
        /** The genome holds the sent colours. */
        ACCEPTED,
        /** The server refused the sent colours; the try stays. */
        REFUSED
    }
}
