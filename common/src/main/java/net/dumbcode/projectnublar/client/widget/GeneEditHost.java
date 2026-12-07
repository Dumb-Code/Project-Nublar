package net.dumbcode.projectnublar.client.widget;

import java.util.List;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.gene.Genes;
import org.jetbrains.annotations.Nullable;

/**
 * The Edit page that hosts the gene buttons and the gene control of the Advanced view. The gene
 * widgets reach the page only through this interface, so the widget package does not depend on the
 * screen's package. Client thread only.
 */
public interface GeneEditHost {
    /** Returns the left edge of the page in GUI pixels. */
    int leftPos();

    /** Returns the top edge of the page in GUI pixels. */
    int topPos();

    /** Returns the Edit page's data, which the gene widgets change in place. */
    DinoData dinoData();

    /**
     * Sends the Edit page's data to the Sequencer on the server.
     *
     * @param data the Edit page's data
     */
    void sendUpdate(DinoData data);

    /** Returns the gene buttons of the Advanced view. */
    List<GeneButton> geneButtons();

    /**
     * Marks a gene as the chosen one.
     *
     * @param gene the chosen gene, or null for none
     */
    void selectGene(Genes.@Nullable Gene gene);

    /** Returns the gene control that the page shows now. */
    GeneHolder geneControl();

    /**
     * Shows a new gene control in place of the old one.
     *
     * @param control the new control; an {@code AbstractWidget}
     */
    void replaceGeneControl(GeneHolder control);
}
