package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToIntFunction;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.gui.motion.ContrastLevel;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/**
 * The gene list of the Isolated view: one {@link GeneRow} for each gene, sorted by name. {@link
 * #show} builds the rows when the drive data changes. Client thread only.
 */
final class GeneList extends SelectableRows<GeneRow> {
    private static final Component TITLE =
            Component.translatable("gui." + Constants.MODID + ".sequencer.list.genes");

    private static final Comparator<GeneRow> BY_NAME =
            Comparator.comparing(
                            (GeneRow row) -> row.name().getString(), String.CASE_INSENSITIVE_ORDER)
                    .thenComparing(row -> row.progress().gene().name());

    private GeneRow.Look look = GeneRow.Look.of(ContrastLevel.STANDARD);

    /**
     * Makes an empty list at the top left corner.
     *
     * @param openCard opens the card of the selected row in the narrow frame
     */
    GeneList(Runnable openCard) {
        super(TITLE, openCard);
    }

    /**
     * Places the list and takes the player's contrast level. Call it when the screen places its
     * parts, on open and on resize; the choice and the scroll place stay.
     *
     * @param x the left edge in GUI pixels
     * @param y the top edge in GUI pixels
     * @param narrow true for the narrow frame
     * @param contrast the player's contrast level
     * @param textWidth the width of a text in the screen's font
     */
    void place(
            int x, int y, boolean narrow, ContrastLevel contrast, ToIntFunction<String> textWidth) {
        place(x, y, narrow);
        this.look = GeneRow.Look.of(contrast);
        for (GeneRow row : rows()) {
            row.setPlaces(places());
        }
        fitInLine(textWidth);
    }

    /**
     * Fits the rows with one left edge for the squares of them all, so that the squares line up. It
     * is the place of the mock-up, or further left when a row of many squares needs the room.
     */
    private void fitInLine(ToIntFunction<String> textWidth) {
        int squaresX = Integer.MAX_VALUE;
        for (GeneRow row : rows()) {
            squaresX = Math.min(squaresX, row.lastSquaresX(textWidth));
        }
        for (GeneRow row : rows()) {
            row.setSquaresX(squaresX);
        }
        fitRows(textWidth);
    }

    private GeneRow.Places places() {
        return isNarrow() ? GeneRow.Places.NARROW : GeneRow.Places.WIDE;
    }

    /**
     * Builds the rows. A gene that had a row keeps it, so its colours move when it gets isolated.
     *
     * @param genes what the drive has of each gene
     * @param textWidth the width of a text in the screen's font
     */
    void show(List<GeneProgress> genes, ToIntFunction<String> textWidth) {
        Map<Genes.Gene, GeneRow> known = new HashMap<>();
        for (GeneRow row : rows()) {
            known.put(row.progress().gene(), row);
        }
        List<GeneRow> built = new ArrayList<>(genes.size());
        for (GeneProgress gene : genes) {
            GeneRow row = known.get(gene.gene());
            if (row == null) {
                row = new GeneRow(gene);
                row.setPlaces(places());
            } else {
                row.update(gene);
            }
            built.add(row);
        }
        built.sort(BY_NAME);
        showRows(built);
        fitInLine(textWidth);
    }

    @Override
    protected void extractRow(GuiGraphicsExtractor graphics, Font font, GeneRow row) {
        row.step(stepSeconds(), row == selected(), isLit(row));
        row.extract(graphics, font, this.look, artAlpha());
    }

    /** Narrates the selected gene, with its count. */
    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        output.add(NarratedElementType.TITLE, getMessage());
        GeneRow row = selected();
        if (row != null) {
            output.add(
                    NarratedElementType.HINT,
                    CommonComponents.joinForNarration(
                            row.name(), Component.literal(row.progress().countText())));
        }
    }
}
