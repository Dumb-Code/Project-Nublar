package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToIntFunction;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.gui.motion.ContrastLevel;
import net.minecraft.client.gui.ComponentPath;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.navigation.FocusNavigationEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

/**
 * The animals that the gene of the card needs, between the two lines of the card. The approved
 * mock-up {@code docs/mockups/2026-10-30-sequencer-m3e-mockup.html} has two animals, which fit the
 * place. A gene with more scrolls by the mouse wheel, by a drag of the bar and by the up and down
 * keys (D302). Client thread only.
 */
final class DonorList extends ScrollingRows<DonorRow> {
    /** The height of the place between the two lines of the card, in each frame. */
    private static final int WIDE_HEIGHT = 37;

    private static final int NARROW_HEIGHT = 36;

    /** The room of the scroll bar between the percents and the edge of the card, in each frame. */
    private static final int WIDE_SCROLL_ROOM = 7;

    private static final int NARROW_SCROLL_ROOM = 6;
    private static final int ROOM = 3;
    private static final Layout WIDE = layout(DonorRow.Places.WIDE, WIDE_SCROLL_ROOM, WIDE_HEIGHT);
    private static final Layout NARROW =
            layout(DonorRow.Places.NARROW, NARROW_SCROLL_ROOM, NARROW_HEIGHT);
    private static final Component TITLE =
            Component.translatable("gui." + Constants.MODID + ".sequencer.list.animals");

    private DonorRow.Places places = DonorRow.Places.WIDE;
    private Genes.@Nullable Gene gene;
    private Identifier track = SequencerSprites.ROW_BAR_TRACK;
    private int dimText = ContrastLevel.STANDARD.dimText();
    private boolean sampleRuns;
    private double runProgress;

    /** Makes an empty list at the top left corner. */
    DonorList() {
        super(WIDE, new ListScroll(WIDE_HEIGHT, DonorRow.PITCH, ROOM), TITLE);
    }

    private static Layout layout(DonorRow.Places places, int scrollRoom, int height) {
        return new Layout(places.width() + scrollRoom, height, 0, places.width());
    }

    /**
     * Places the list and takes the player's contrast level. Call it when the screen places its
     * parts, on open and on resize, and {@link #show} after it.
     *
     * @param x the left edge in GUI pixels
     * @param y the top edge in GUI pixels
     * @param narrow true for the narrow frame
     * @param contrast the player's contrast level
     */
    void place(int x, int y, boolean narrow, ContrastLevel contrast) {
        setPosition(x, y);
        this.places = narrow ? DonorRow.Places.NARROW : DonorRow.Places.WIDE;
        setLayout(narrow ? NARROW : WIDE);
        this.track = contrast.sprite(SequencerSprites.ROW_BAR_TRACK);
        this.dimText = contrast.dimText();
    }

    /**
     * Shows what a gene needs. Another gene starts at its first animal. The same gene keeps its
     * rows and its place, so a bar moves to its new percent.
     *
     * @param progress what the drive has of the gene
     * @param textWidth the width of a text in the screen's font
     */
    void show(GeneProgress progress, ToIntFunction<String> textWidth) {
        List<GeneProgress.Need> needs = progress.needs();
        if (progress.gene().equals(this.gene) && hasRowsOf(needs)) {
            for (int i = 0; i < needs.size(); i++) {
                rows().get(i).update(needs.get(i));
            }
        } else {
            this.gene = progress.gene();
            List<DonorRow> built = new ArrayList<>(needs.size());
            for (GeneProgress.Need need : needs) {
                built.add(new DonorRow(need, this.runProgress));
            }
            setRows(built);
            scroll().reset();
            endDrag();
        }
        int longestName = 0;
        for (DonorRow row : rows()) {
            longestName = Math.max(longestName, textWidth.applyAsInt(row.name().getString()));
        }
        for (DonorRow row : rows()) {
            row.setPlaces(this.places, longestName);
        }
        fitRows(textWidth);
    }

    private boolean hasRowsOf(List<GeneProgress.Need> needs) {
        if (needs.size() != rows().size()) {
            return false;
        }
        for (int i = 0; i < needs.size(); i++) {
            if (!needs.get(i).name().equals(rows().get(i).name())) {
                return false;
            }
        }
        return true;
    }

    /**
     * Sets the run that the bars show.
     *
     * @param sampleRuns true while the sample in the machine makes progress
     * @param runProgress the progress of the run, 0 to 1; 0 for no run
     */
    void setRun(boolean sampleRuns, double runProgress) {
        this.sampleRuns = sampleRuns;
        this.runProgress = runProgress;
    }

    /** Returns the offset that the list scrolls to. */
    double scrollTarget() {
        return scroll().target();
    }

    @Override
    protected void extractRow(GuiGraphicsExtractor graphics, Font font, DonorRow row) {
        row.step(stepSeconds(), this.sampleRuns, this.runProgress);
        row.extract(graphics, font, this.track, this.dimText, artAlpha(), nowSeconds());
    }

    /** Scrolls by one animal with the up and down keys; at an end the key goes on to the screen. */
    @Override
    public boolean keyPressed(KeyEvent event) {
        if (!isActive() || !(event.isUp() || event.isDown())) {
            return false;
        }
        double before = scroll().target();
        scroll().wheel(event.isUp() ? 1 : -1);
        return scroll().target() != before;
    }

    /** Takes the keyboard focus only when there is something to scroll. */
    @Override
    public @Nullable ComponentPath nextFocusPath(FocusNavigationEvent event) {
        return scroll().canScroll() ? super.nextFocusPath(event) : null;
    }

    /** Narrates every animal with its percent. */
    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        output.add(NarratedElementType.TITLE, getMessage());
        output.add(NarratedElementType.HINT, narration());
    }

    /** Returns every animal with its percent, for the screen reader; empty for none. */
    Component narration() {
        List<Component> parts = new ArrayList<>(rows().size());
        for (DonorRow row : rows()) {
            parts.add(row.name().copy().append(" ").append(row.drivePercent()));
        }
        return CommonComponents.joinForNarration(parts.toArray(Component[]::new));
    }
}
