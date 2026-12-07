package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.List;
import java.util.function.ToIntFunction;
import net.dumbcode.projectnublar.gui.TextFit;
import net.dumbcode.projectnublar.gui.motion.ContrastLevel;
import net.dumbcode.projectnublar.gui.motion.ExactSpring;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import org.jetbrains.annotations.Nullable;

/**
 * One row of the gene list: the gene's name, one small square for each animal that it needs, and
 * the count of the filled ones ("2/4"). The places and colours are those of {@code drawIso} in the
 * approved mock-up {@code docs/mockups/2026-10-30-sequencer-m3e-mockup.html}, and of {@code
 * drawIsoN} in the narrow frame.
 *
 * <p>The row of an isolated gene is purple and has a mark left of its squares, so that the colour
 * is not the only cue (D354). Its colours move to purple when the gene gets isolated. The mock-up
 * has at most six squares; a gene that needs more has them in two lines ({@link SquareGrid}). The
 * squares of a long name are further right, so that the row shows the whole name when it can.
 * Client thread only.
 */
final class GeneRow implements ScrollingRows.Row {
    /** A gene that needs more than this shows only its count. */
    static final int MAX_SQUARES = 20;

    private static final int NAME_X = 4;
    private static final int TEXT_Y = 4;

    /** The free room between the name and what is right of it. */
    private static final int NAME_GAP = 2;

    private static final int SQUARE = 4;
    private static final int SQUARE_PITCH = 6;
    private static final int SQUARE_Y = 6;

    /** The top of the first of two lines of squares: both are in the middle of the row. */
    private static final int TWO_LINES_Y = 3;

    private static final int MARK_SIZE = 7;
    private static final int MARK_STEP = 12;
    private static final int TEXT_COLOUR = 0xFFFFFFFF;

    private GeneProgress progress;
    private final Component name;
    private final RowHighlight highlight = new RowHighlight();

    /** How purple the row is: 0 for a locked gene, 1 for an isolated one. */
    private final ExactSpring isolation;

    /** False until the first frame, which shows the colours with no motion. */
    private boolean stepped;

    private Places places = Places.WIDE;
    private Component shownName;
    private boolean nameCut;
    private String count = "";
    private int countX;
    private SquareGrid grid = SquareGrid.NONE;
    private int markX;

    /** Makes the row of a gene. */
    GeneRow(GeneProgress progress) {
        this.progress = progress;
        this.name = progress.name();
        this.shownName = this.name;
        this.isolation =
                new ExactSpring(SequencerWidgetLooks.COLOUR_CHANGE, progress.isIsolated() ? 1 : 0);
    }

    /** Takes what the drive now has of the same gene. Call {@link #fit} after it. */
    void update(GeneProgress changed) {
        this.progress = changed;
        this.isolation.set(changed.isIsolated() ? 1 : 0);
    }

    /** Sets the places of the frame. Call {@link #fit} after it. */
    void setPlaces(Places places) {
        this.places = places;
    }

    @Override
    public void fit(ToIntFunction<String> textWidth) {
        this.count = this.progress.countText();
        this.countX = this.places.countRight - textWidth.applyAsInt(this.count);
        int needs = this.progress.needs().size();
        int markStep = this.progress.isIsolated() ? MARK_STEP : 0;
        String full = this.name.getString();
        int nameEnd = NAME_X + textWidth.applyAsInt(full) + NAME_GAP + markStep;
        // The widest count, so that the squares stay in their place when it grows.
        int countWidth = textWidth.applyAsInt(needs + "/" + needs);
        this.grid = SquareGrid.of(needs, countWidth, nameEnd, this.places);
        int artLeft = this.grid.columns() > 0 ? this.grid.x() : this.countX;
        this.markX = artLeft - MARK_STEP;
        int nameRight = artLeft - markStep - NAME_GAP;
        String fitted = TextFit.fit(full, nameRight - NAME_X, textWidth);
        this.nameCut = !fitted.equals(full);
        this.shownName = this.nameCut ? Component.literal(fitted) : this.name;
    }

    /** Returns what the drive has of the gene. */
    GeneProgress progress() {
        return this.progress;
    }

    @Override
    public Component name() {
        return this.name;
    }

    @Override
    public @Nullable Component cutText() {
        return this.nameCut ? this.name : null;
    }

    /** Returns where the squares of the row are. */
    SquareGrid grid() {
        return this.grid;
    }

    /**
     * Moves the row on by one frame.
     *
     * @param stepSeconds the frame time in seconds
     * @param selected true for the selected row
     * @param lit true while the pointer, or the keyboard focus, is on the row
     */
    void step(double stepSeconds, boolean selected, boolean lit) {
        this.highlight.step(stepSeconds, selected, lit);
        this.isolation.step(this.stepped ? stepSeconds : Double.POSITIVE_INFINITY);
        this.stepped = true;
    }

    /**
     * Draws the row with its top left corner at the origin of the pose.
     *
     * @param graphics the graphics of the frame
     * @param font the screen's font
     * @param look the sprites and colours of the player's contrast level
     * @param artAlpha the alpha of the squares and fills, 0 to 1; the text keeps its full alpha
     */
    void extract(GuiGraphicsExtractor graphics, Font font, Look look, float artAlpha) {
        float purple = (float) this.isolation.value();
        int width = this.places.rowWidth;
        this.highlight.extractFill(
                graphics, SequencerSprites.ROW_SELECTED_GENE, width, 0, artAlpha);
        this.highlight.extractFill(
                graphics, SequencerSprites.ROW_SELECTED_ISOLATED, width, 0, artAlpha * purple);
        this.highlight.extractLight(graphics, width, artAlpha);
        graphics.text(
                font,
                this.shownName,
                NAME_X,
                TEXT_Y,
                SequencerWidgetLooks.mix(purple, TEXT_COLOUR, SequencerWidgetLooks.ISOLATED),
                true);
        boolean isolated = this.progress.isIsolated();
        int artColour = ARGB.white(artAlpha);
        if (isolated) {
            graphics.blitSprite(
                    RenderPipelines.GUI_TEXTURED,
                    SequencerSprites.GENE_MARK,
                    this.markX,
                    TEXT_Y,
                    MARK_SIZE,
                    MARK_SIZE,
                    artColour);
        }
        extractSquares(graphics, look, isolated, artColour);
        graphics.text(
                font,
                this.count,
                this.countX,
                TEXT_Y,
                isolated ? SequencerWidgetLooks.ISOLATED : look.dimText(),
                true);
        if (this.places == Places.NARROW) {
            SelectableRows.extractOpensCard(graphics, font, TEXT_Y, look.dimText());
        }
    }

    private void extractSquares(
            GuiGraphicsExtractor graphics, Look look, boolean isolated, int artColour) {
        int columns = this.grid.columns();
        if (columns == 0) {
            return;
        }
        Identifier filled =
                isolated
                        ? SequencerSprites.GENE_SQUARE_ISOLATED
                        : SequencerSprites.GENE_SQUARE_FILLED;
        List<GeneProgress.Need> needs = this.progress.needs();
        int top = needs.size() > columns ? TWO_LINES_Y : SQUARE_Y;
        for (int i = 0; i < needs.size(); i++) {
            graphics.blitSprite(
                    RenderPipelines.GUI_TEXTURED,
                    needs.get(i).isFull() ? filled : look.emptySquare(),
                    this.grid.x() + i % columns * SQUARE_PITCH,
                    top + i / columns * SQUARE_PITCH,
                    SQUARE,
                    SQUARE,
                    artColour);
        }
    }

    /**
     * Where the squares of a row are. Up to six squares are in one line at the mock-up's place.
     * More squares are in two lines, and start further left when the count needs the room. The
     * squares start further right when the name needs the room and the count leaves it.
     *
     * @param x the left edge of the squares from the left of the row
     * @param columns how many squares a line has; 0 for a row with no squares
     */
    record SquareGrid(int x, int columns) {
        private static final SquareGrid NONE = new SquareGrid(0, 0);
        private static final int LINE_SQUARES = 6;
        private static final int COUNT_GAP = 4;

        /**
         * Returns the place of the squares of a gene.
         *
         * @param squares how many squares the row has
         * @param countWidth the width of the widest count of the row
         * @param nameEnd where the whole name ends, with the free room after it
         * @param places the places of the row
         */
        static SquareGrid of(int squares, int countWidth, int nameEnd, Places places) {
            if (squares == 0 || squares > MAX_SQUARES) {
                return NONE;
            }
            int columns = squares > LINE_SQUARES ? Math.ceilDiv(squares, 2) : squares;
            int width = columns * SQUARE_PITCH - (SQUARE_PITCH - SQUARE);
            int lastX = places.countRight - countWidth - COUNT_GAP - width;
            return new SquareGrid(Math.min(Math.max(places.squaresX, nameEnd), lastX), columns);
        }
    }

    /** The places of a row in GUI pixels from its left edge, for each frame. */
    enum Places {
        /** The wide frame: the places of {@code drawIso}. */
        WIDE(SelectableRows.WIDE_ROW_WIDTH, 82, 139),
        /** The narrow frame: the places of {@code drawIsoN}. */
        NARROW(SelectableRows.NARROW_ROW_WIDTH, 162, 249);

        private final int rowWidth;
        private final int squaresX;

        /** The right edge of the count, with the free pixel column after its last character. */
        private final int countRight;

        Places(int rowWidth, int squaresX, int countRight) {
            this.rowWidth = rowWidth;
            this.squaresX = squaresX;
            this.countRight = countRight;
        }
    }

    /**
     * What the rows take from the player's contrast level, worked out when the screen places its
     * parts.
     *
     * @param dimText the ARGB colour of the count of a gene that is not isolated
     * @param emptySquare the square of an animal that is not at 100 %
     */
    record Look(int dimText, Identifier emptySquare) {
        /** Returns the look of a contrast level. */
        static Look of(ContrastLevel contrast) {
            return new Look(contrast.dimText(), contrast.sprite(SequencerSprites.GENE_SQUARE));
        }
    }
}
