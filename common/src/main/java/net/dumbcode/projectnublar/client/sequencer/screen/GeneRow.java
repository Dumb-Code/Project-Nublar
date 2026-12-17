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
 * has at most six squares; a gene that needs more has them in lines ({@link SquareGrid}). The
 * squares of every row start at one left edge, which {@link GeneList} works out; a name that
 * reaches it is cut and gives its whole text on hover (D353). Client thread only.
 */
final class GeneRow implements ScrollingRows.Row {
    private static final int NAME_X = 4;
    private static final int TEXT_Y = 4;

    /** The free room between the name and what is right of it. */
    private static final int NAME_GAP = 2;

    private static final int SQUARE = 4;
    private static final int SQUARE_PITCH = 6;

    /** The distance both ways in three lines of squares, which are closer to fit in the row. */
    private static final int THREE_LINES_PITCH = 5;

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
    private int squaresX = Places.WIDE.squaresX;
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

    /**
     * Sets the places of the frame, with the squares at the mock-up's place. Call {@link #fit}
     * after it.
     */
    void setPlaces(Places places) {
        this.places = places;
        this.squaresX = places.squaresX;
    }

    /**
     * Returns the furthest place right at which the squares of this row can start, so that they end
     * before the count. Never right of the mock-up's place.
     */
    int lastSquaresX(ToIntFunction<String> textWidth) {
        int needs = this.progress.needs().size();
        // The widest count, so that the squares stay in their place when it grows.
        int countWidth = textWidth.applyAsInt(needs + "/" + needs);
        return SquareGrid.lastX(needs, countWidth, this.places);
    }

    /** Sets the left edge of the squares, the same for every row. Call {@link #fit} after it. */
    void setSquaresX(int squaresX) {
        this.squaresX = squaresX;
    }

    @Override
    public void fit(ToIntFunction<String> textWidth) {
        this.count = this.progress.countText();
        this.countX = this.places.countRight - textWidth.applyAsInt(this.count);
        int markStep = this.progress.isIsolated() ? MARK_STEP : 0;
        String full = this.name.getString();
        this.grid =
                new SquareGrid(
                        this.squaresX,
                        SquareGrid.columns(this.progress.needs().size(), this.places));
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
        int lines = Math.ceilDiv(needs.size(), columns);
        for (int i = 0; i < needs.size(); i++) {
            graphics.blitSprite(
                    RenderPipelines.GUI_TEXTURED,
                    needs.get(i).isFull() ? filled : look.emptySquare(),
                    this.grid.x() + i % columns * squarePitch(lines),
                    squareY(i / columns, lines),
                    SQUARE,
                    SQUARE,
                    artColour);
        }
    }

    /** Returns the distance from one square to the next in a row with this many lines of them. */
    static int squarePitch(int lines) {
        return lines == 3 ? THREE_LINES_PITCH : SQUARE_PITCH;
    }

    /**
     * Returns the top of a line of squares, so that the lines are in the middle of the row.
     *
     * @param line the line, 0 for the first
     * @param lines how many lines the row has, 1 to 3
     */
    static int squareY(int line, int lines) {
        int top =
                switch (lines) {
                    case 1 -> 6;
                    case 2 -> 3;
                    default -> 1;
                };
        return top + line * squarePitch(lines);
    }

    /**
     * Where the squares of a row are: in one line, or in as many lines of about the same length as
     * the frame needs ({@link Places}), all from the same left edge.
     *
     * @param x the left edge of the squares from the left of the row
     * @param columns how many squares a line has; 0 for a row with no squares
     */
    record SquareGrid(int x, int columns) {
        private static final SquareGrid NONE = new SquareGrid(0, 0);
        private static final int COUNT_GAP = 4;

        /** Returns how many squares a line has; 0 for a gene that shows only its count. */
        static int columns(int squares, Places places) {
            if (squares == 0 || squares > places.maxSquares) {
                return 0;
            }
            int lines = Math.min(places.maxLines, Math.ceilDiv(squares, places.lineSquares));
            return Math.ceilDiv(squares, lines);
        }

        /**
         * Returns the furthest place right at which the squares of a gene can start, at most the
         * mock-up's place.
         *
         * @param squares how many animals the gene needs
         * @param countWidth the width of the widest count of the row
         * @param places the places of the row
         */
        static int lastX(int squares, int countWidth, Places places) {
            int columns = columns(squares, places);
            if (columns == 0) {
                return places.squaresX;
            }
            int pitch = squarePitch(Math.ceilDiv(squares, columns));
            int width = columns * pitch - (pitch - SQUARE);
            return Math.min(places.squaresX, places.countRight - countWidth - COUNT_GAP - width);
        }
    }

    /** The places of a row in GUI pixels from its left edge, for each frame. */
    enum Places {
        /** The wide frame: the places of {@code drawIso}. Short lines leave room for the name. */
        WIDE(SelectableRows.WIDE_ROW_WIDTH, 82, 139, 5, 3, 18),
        /** The narrow frame: the places of {@code drawIsoN}. */
        NARROW(SelectableRows.NARROW_ROW_WIDTH, 162, 249, 6, 2, 20);

        private final int rowWidth;
        private final int squaresX;

        /** The right edge of the count, with the free pixel column after its last character. */
        private final int countRight;

        /** More squares than this start a new line; at {@link #maxLines} the lines get longer. */
        private final int lineSquares;

        private final int maxLines;

        /** A gene that needs more than this shows only its count. */
        final int maxSquares;

        Places(
                int rowWidth,
                int squaresX,
                int countRight,
                int lineSquares,
                int maxLines,
                int maxSquares) {
            this.rowWidth = rowWidth;
            this.squaresX = squaresX;
            this.countRight = countRight;
            this.lineSquares = lineSquares;
            this.maxLines = maxLines;
            this.maxSquares = maxSquares;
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
