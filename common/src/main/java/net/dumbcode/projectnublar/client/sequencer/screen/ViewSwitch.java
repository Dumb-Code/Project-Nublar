package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.List;
import java.util.Locale;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.gui.widget.MarkerLine;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import org.jetbrains.annotations.Nullable;

/**
 * The words "Basic" and "Advanced" at the top left of the Edit tab, with a cyan line under the
 * chosen one (D914, look B of {@code docs/mockups/2026-12-17-basic-advanced-switch-look-b.png}).
 * The chosen word is white, the other one a little darker than the dim text, with a 1 px line
 * between them: no box, no fill and no outline. A click or Enter on a word chooses its view in that
 * frame; the cyan line then slides to the word on the marker spring (D312), or moves at once with
 * reduced motion. Text does not fade. The page places the switch in {@code init} and draws it each
 * frame. Client thread only.
 */
final class ViewSwitch {
    /** The two views of the Edit tab. */
    enum View {
        /** The donor rows, the DNA mix and the animal picker. */
        BASIC,
        /** The gene grid and the gene control. */
        ADVANCED
    }

    private static final String KEY = "gui." + Constants.MODID + ".sequencer.edit.view.";

    /**
     * The left edge of the text "Basic" on the page: 3 px left of the picture's place, so that the
     * click box of "Advanced" ends where the one of the first tab starts.
     */
    private static final int BASIC_X = 7;

    /** The room between the words: 4 px, the divider and 4 px. */
    private static final int LABEL_GAP = 9;

    private static final int DIVIDER_GAP = 4;

    /** The anchors of stabs(…, -16, EDL) below the tabs. */
    private static final int BASIC_RIGHT = 158;

    private static final int ADVANCED_LEFT = BASIC_RIGHT + LABEL_GAP;

    /** The most width of "Basic", about half of the room of the two labels. */
    private static final int BASIC_ROOM = 36;

    /** The click box of a label: 3 px of room each side of the text, 14 px high. */
    private static final int LABEL_ROOM = 3;

    /** The right edge of the labels' text: the click box ends at the one of the first tab. */
    private static final int TEXT_RIGHT = SequencerFrameLayout.tabHitX(0, false) - LABEL_ROOM;

    private static final int LABEL_BOX_Y = 4;
    private static final int LABEL_BOX_HEIGHT = 14;

    /** The top of the letters, which are in the middle of the click box. */
    private static final int TEXT_Y = 7;

    /** The height of a letter with its shadow, which is the height of the divider. */
    private static final int TEXT_HEIGHT = 8;

    /** The cyan line: 1 px of room under the letters and their shadow, as in the picture. */
    private static final int UNDERLINE_Y = TEXT_Y + TEXT_HEIGHT + 1;

    private static final int UNDERLINE_HEIGHT = 2;

    /** How bright the word that is not chosen is against the dim text. */
    private static final float OTHER_BRIGHTNESS = 0.8F;

    private static final int TEXT_COLOUR = 0xFFFFFFFF;

    private final Label basic = new Label(View.BASIC);
    private final Label advanced = new Label(View.ADVANCED);
    private final MarkerLine underline =
            new MarkerLine(SequencerSprites.MARKER_LINE, UNDERLINE_HEIGHT);
    private View view = View.BASIC;
    private int top;

    /**
     * Returns the left edge of a label's text from the page's left edge: "Basic" at x 7, and
     * "Advanced" right of it.
     *
     * @param view the label's view
     * @param basicWidth the width of the text "Basic" as it shows
     */
    static int labelX(View view, int basicWidth) {
        return switch (view) {
            case BASIC -> BASIC_X;
            case ADVANCED -> BASIC_X + basicWidth + LABEL_GAP;
        };
    }

    /**
     * Returns the most width of the text "Advanced": up to the click box of the first tab, so a
     * longer translation ends in "…".
     *
     * @param basicWidth the width of the text "Basic" as it shows
     */
    static int advancedRoom(int basicWidth) {
        return TEXT_RIGHT - labelX(View.ADVANCED, basicWidth);
    }

    /** Returns the two labels, which the page adds to the screen as widgets. */
    List<AbstractWidget> widgets() {
        return List.of(this.basic, this.advanced);
    }

    /** Returns the chosen view. */
    View view() {
        return this.view;
    }

    /**
     * Places the labels and puts the cyan line under the chosen one with no motion. Fits each text
     * to its room (D353).
     *
     * @param left the page's left edge
     * @param top the page's top edge
     * @param font the screen's font
     * @param layout the frame's label strip
     */
    void place(int left, int top, Font font, EditLayout layout) {
        ScreenRectangle labels = layout.labels;
        this.top = layout.narrow ? top + labels.top() - LABEL_BOX_Y : top;
        this.basic.fit(layout.narrow ? BASIC_RIGHT - labels.left() - LABEL_ROOM : BASIC_ROOM, font);
        int basicWidth = this.basic.text().width();
        int basicX = layout.narrow ? BASIC_RIGHT - basicWidth : labelX(View.BASIC, basicWidth);
        int advancedX = layout.narrow ? ADVANCED_LEFT : labelX(View.ADVANCED, basicWidth);
        this.advanced.fit(
                layout.narrow ? labels.right() - advancedX - LABEL_ROOM : advancedRoom(basicWidth),
                font);
        this.basic.place(left + basicX, this.top, basicWidth);
        this.advanced.place(left + advancedX, this.top, this.advanced.text().width());
        placeUnderline();
    }

    /**
     * Chooses a view. The cyan line slides to its word; the page shows the view from this frame.
     *
     * @param chosen the view
     */
    void choose(View chosen) {
        this.view = chosen;
        Label label = chosenLabel();
        this.underline.moveTo(label.textX(), label.text().width());
    }

    /**
     * Chooses a view with no motion, for a page that is not on the screen.
     *
     * @param chosen the view
     */
    void snapTo(View chosen) {
        this.view = chosen;
        placeUnderline();
    }

    private void placeUnderline() {
        Label label = chosenLabel();
        this.underline.place(label.textX(), this.top + UNDERLINE_Y, label.text().width());
    }

    private Label chosenLabel() {
        return this.view == View.BASIC ? this.basic : this.advanced;
    }

    /** Returns the box of the cyan line on the screen at this frame. */
    ScreenRectangle underlineBox() {
        return new ScreenRectangle(
                this.underline.x(),
                this.top + UNDERLINE_Y,
                this.underline.width(),
                UNDERLINE_HEIGHT);
    }

    /**
     * Shows or hides the labels and lets them take input.
     *
     * @param shown true while the page is on the screen
     */
    void setShown(boolean shown) {
        if (this.basic.visible == shown) {
            return;
        }
        this.basic.visible = shown;
        this.basic.active = shown;
        this.advanced.visible = shown;
        this.advanced.active = shown;
    }

    /**
     * Moves the cyan line on by one frame. The labels have no hover light, so they do not step.
     *
     * @param stepSeconds the frame time in seconds
     */
    void step(double stepSeconds) {
        this.underline.step(stepSeconds);
    }

    /**
     * Draws the two words, the divider between them and the cyan line under the chosen word.
     *
     * @param graphics the graphics of the frame
     * @param font the screen's font
     * @param dimColour the ARGB colour of dim text
     */
    void extract(GuiGraphicsExtractor graphics, Font font, int dimColour) {
        this.basic.extractLabel(graphics, font, wordColour(View.BASIC, dimColour));
        this.advanced.extractLabel(graphics, font, wordColour(View.ADVANCED, dimColour));
        int dividerX = this.basic.textX() + this.basic.text().width() + DIVIDER_GAP;
        int dividerY = this.top + TEXT_Y;
        View other = this.view == View.BASIC ? View.ADVANCED : View.BASIC;
        graphics.fill(
                dividerX,
                dividerY,
                dividerX + 1,
                dividerY + TEXT_HEIGHT,
                wordColour(other, dimColour));
        this.underline.extract(graphics);
    }

    /**
     * Returns the colour of a word: white for the chosen one, and darker than the dim text for the
     * other. The other one takes the dim colour itself while it has the focus, so the keyboard
     * shows where it is with no box.
     *
     * @param word the view of the word
     * @param dimColour the ARGB colour of dim text
     */
    int wordColour(View word, int dimColour) {
        if (word == this.view) {
            return TEXT_COLOUR;
        }
        Label label = word == View.BASIC ? this.basic : this.advanced;
        return label.isFocused() ? dimColour : ARGB.scaleRGB(dimColour, OTHER_BRIGHTNESS);
    }

    /**
     * Returns the whole text of a cut label under the pointer, or null.
     *
     * @param mouseX the mouse x in GUI pixels
     * @param mouseY the mouse y in GUI pixels
     */
    @Nullable
    Component tooltip(int mouseX, int mouseY) {
        Component basicText = this.basic.cutText(mouseX, mouseY);
        return basicText != null ? basicText : this.advanced.cutText(mouseX, mouseY);
    }

    /** The label of a view: a click or Enter on it chooses the view. */
    private final class Label extends TextButton {
        Label(View labelView) {
            super(
                    Component.translatable(KEY + labelView.name().toLowerCase(Locale.ROOT)),
                    LABEL_ROOM,
                    LABEL_BOX_HEIGHT,
                    () -> choose(labelView));
        }

        /** Puts the click box around a text that starts at {@code textX}. */
        void place(int textX, int pageTop, int textWidth) {
            setRectangle(
                    textWidth + 2 * LABEL_ROOM,
                    LABEL_BOX_HEIGHT,
                    textX - LABEL_ROOM,
                    pageTop + LABEL_BOX_Y);
        }

        /** Returns the left edge of the text on the screen. */
        int textX() {
            return getX() + LABEL_ROOM;
        }

        /** Returns the whole text while it is cut and the pointer is on the label, else null. */
        @Nullable
        Component cutText(int mouseX, int mouseY) {
            return this.visible && text().cut() && isMouseOver(mouseX, mouseY)
                    ? text().full()
                    : null;
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            output.add(
                    NarratedElementType.TITLE,
                    Component.translatable("gui.narrate.tab", getMessage()));
        }
    }
}
