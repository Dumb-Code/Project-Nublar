package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.LinkedHashMap;
import java.util.Map;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import org.jetbrains.annotations.Nullable;

/**
 * The colour try of a page: the layer colours that the preview shows and that only Apply sends, the
 * selected layer and the swap of the donor swatches. The page keeps one for its screen, so closing
 * the window keeps it and closing the screen drops it. Apply notes the colours that it sent apart
 * from the try, so the player may go on trying: a synced genome that holds the sent colours is the
 * server's acceptance ({@link #follow}), and only the server's refusal message is a refusal ({@link
 * #refused}). Other syncs in between change nothing. Not thread-safe: the client thread only.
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
     * Sets new colours as the try; colours equal to the genome's are no try.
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
        this.colours = copy.equals(genome.layerColours()) ? null : Map.copyOf(copy);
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
     * Notes the colours that Apply sent; the server's answer is matched against them.
     *
     * @param colours the layer colours of the sent genome
     */
    void sent(Map<VariantLayer, LayerColour> colours) {
        this.sent = Map.copyOf(colours);
    }

    /** Returns true while colours that Apply sent wait for the server's answer. */
    boolean isAwaited() {
        return this.sent != null;
    }

    /**
     * Follows the Sequencer's genome: a genome that holds the sent colours is the server's
     * acceptance, and the try ends when it is those colours. A try equal to the genome's colours
     * ends as well. Any other sync, such as one before the answer, changes nothing.
     *
     * @param server the Sequencer's genome as the client has it
     * @return {@link Answer#ACCEPTED} for the acceptance of the sent colours, else {@link
     *     Answer#NONE}
     */
    Answer follow(DinoData server) {
        Map<VariantLayer, LayerColour> held = server.layerColours();
        Answer answer = Answer.NONE;
        Map<VariantLayer, LayerColour> waiting = this.sent;
        if (waiting != null && waiting.equals(held)) {
            this.sent = null;
            answer = Answer.ACCEPTED;
        }
        Map<VariantLayer, LayerColour> tried = this.colours;
        if (tried != null && tried.equals(held)) {
            drop();
        }
        return answer;
    }

    /**
     * Takes the server's refusal of an edit packet: a refusal of the sent colours keeps the try,
     * which still shows "Unapplied changes".
     *
     * @return {@link Answer#REFUSED} when colours that Apply sent waited, else {@link Answer#NONE}
     */
    Answer refused() {
        if (this.sent == null) {
            return Answer.NONE;
        }
        this.sent = null;
        return Answer.REFUSED;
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
