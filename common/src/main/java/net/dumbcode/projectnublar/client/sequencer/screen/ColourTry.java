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
 * the window keeps it and closing the screen drops it. After Apply the try stays until the server's
 * genome holds its colours; a refusal of the server keeps it ({@link #follow}). Not thread-safe:
 * the client thread only.
 */
final class ColourTry {
    private @Nullable Map<VariantLayer, LayerColour> colours;

    /** The Sequencer's genome when Apply sent the try, until the server answers; null for none. */
    private @Nullable DinoData sentOver;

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

    /** Drops the try, when the Sequencer's genome holds its colours. */
    void drop() {
        this.sentOver = null;
        if (this.colours != null) {
            this.colours = null;
            this.version++;
        }
    }

    /**
     * Notes that Apply sent the try; the next genome that the server syncs is its answer.
     *
     * @param server the Sequencer's genome as the client has it at the send
     */
    void sent(DinoData server) {
        this.sentOver = server;
    }

    /**
     * Follows the Sequencer's genome: drops the try once the genome holds its colours, and tells
     * the answer to an Apply. The server syncs a genome after each edit packet, also after a
     * refusal ({@code SequencerBlockEntity#applyEdit}), so a new genome without the try's colours
     * after a send is a refusal; the try stays.
     *
     * @param server the Sequencer's genome as the client has it; a new object at each sync
     * @return the answer to a sent try, or {@link Answer#NONE}
     */
    Answer follow(DinoData server) {
        Map<VariantLayer, LayerColour> tried = this.colours;
        boolean awaited = this.sentOver != null;
        if (tried != null && tried.equals(server.layerColours())) {
            drop();
            return awaited ? Answer.ACCEPTED : Answer.NONE;
        }
        if (!awaited || server == this.sentOver) {
            return Answer.NONE;
        }
        this.sentOver = null;
        return tried != null ? Answer.REFUSED : Answer.NONE;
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
        /** The genome holds the try's colours; the try ended. */
        ACCEPTED,
        /** The server synced its genome without them; the try stays. */
        REFUSED
    }
}
