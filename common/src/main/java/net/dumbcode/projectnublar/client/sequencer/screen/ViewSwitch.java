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
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

/**
 * The "Basic" and "Advanced" labels at the top left of the Edit tab, with the trapezoid of the Edit
 * page under the chosen one ({@code esub} of the approved mock-up {@code
 * docs/mockups/2026-10-30-sequencer-m3e-mockup.html}). A click or Enter on a label chooses its view
 * in that frame; the trapezoid then slides to the label on the marker spring (D312), drawn inside
 * the strip of the frame's top bar. With reduced motion it moves at once. Text does not fade. The
 * page places the switch in {@code init} and draws it each frame. Client thread only.
 */
final class ViewSwitch {
    /** The two views of the Edit tab. */
    enum View {
        /** The donor rows, the DNA mix and the animal picker. */
        BASIC,
        /** The gene grid and the gene control. */
        ADVANCED
    }

    /** The trapezoid of {@code edit_page.png}, a nine-slice that stretches to a label. */
    private static final Identifier TRAPEZOID = Constants.modLoc("sequencer/edit/view_trapezoid");

    private static final String KEY = "gui." + Constants.MODID + ".sequencer.edit.view.";

    /** The left edge of the text "Basic" on the page. */
    private static final int BASIC_X = 10;

    /** The room between "Basic" and "Advanced". */
    private static final int LABEL_GAP = 3;

    /** The anchors of stabs(…, -16, EDL) below the tabs. */
    private static final int BASIC_RIGHT = 158;

    private static final int ADVANCED_LEFT = 164;

    /** The most width of "Basic", about half of the room of the two labels. */
    private static final int BASIC_ROOM = 36;

    /**
     * The right edge of the labels' text: the switch's right edge less the slanted end of the
     * trapezoid.
     */
    private static final int TEXT_RIGHT = 88;

    /** How far the trapezoid reaches past its label at each end: its slant and 3 px of room. */
    private static final int TRAPEZOID_PADDING = 12;

    private static final int TRAPEZOID_Y = 8;
    private static final int TRAPEZOID_HEIGHT = 10;

    /** The click box of a label: 3 px of room each side of the text, 11 px high. */
    private static final int LABEL_ROOM = 3;

    private static final int LABEL_BOX_Y = 8;
    private static final int LABEL_BOX_HEIGHT = 11;
    private static final int TEXT_COLOUR = 0xFFFFFFFF;

    private final Label basic = new Label(View.BASIC);
    private final Label advanced = new Label(View.ADVANCED);
    private final MarkerLine trapezoid = new MarkerLine(TRAPEZOID, TRAPEZOID_HEIGHT);
    private View view = View.BASIC;
    private int left;
    private int top;

    /** The switch's box on the screen, which cuts the trapezoid; placed with the labels. */
    private ScreenRectangle clip = EditLayout.viewSwitch();

    /**
     * Returns the left edge of a label's text from the page's left edge: "Basic" at the mock-up's x
     * 10, and "Advanced" right of it.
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
     * Returns the most width of the text "Advanced": up to the switch's right edge less the
     * trapezoid's slanted end, so a longer translation ends in "…".
     *
     * @param basicWidth the width of the text "Basic" as it shows
     */
    static int advancedRoom(int basicWidth) {
        return TEXT_RIGHT - labelX(View.ADVANCED, basicWidth);
    }

    /**
     * Returns the box of the trapezoid under a label, from the page's left top corner. It reaches
     * 12 px past the text at each end; the switch's box cuts it ({@link EditLayout#viewSwitch}).
     *
     * @param view the chosen view
     * @param basicWidth the width of the text "Basic" as it shows
     * @param advancedWidth the width of the text "Advanced" as it shows
     */
    static ScreenRectangle trapezoidBox(View view, int basicWidth, int advancedWidth) {
        int labelWidth = view == View.BASIC ? basicWidth : advancedWidth;
        return trapezoidAt(labelX(view, basicWidth), labelWidth);
    }

    private static ScreenRectangle trapezoidAt(int textX, int labelWidth) {
        return new ScreenRectangle(
                textX - TRAPEZOID_PADDING,
                TRAPEZOID_Y,
                labelWidth + 2 * TRAPEZOID_PADDING,
                TRAPEZOID_HEIGHT);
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
     * Places the labels and puts the trapezoid under the chosen one with no motion. Fits each text
     * to its room (D353).
     *
     * @param left the page's left edge
     * @param top the page's top edge
     * @param font the screen's font
     * @param layout the frame's label strip
     */
    void place(int left, int top, Font font, EditLayout layout) {
        this.left = left;
        ScreenRectangle switchBox = layout.labels;
        this.top = layout.narrow ? top + switchBox.top() - LABEL_BOX_Y : top;
        this.basic.fit(
                layout.narrow ? BASIC_RIGHT - switchBox.left() - TRAPEZOID_PADDING : BASIC_ROOM,
                font);
        int basicWidth = this.basic.text().width();
        int basicX = layout.narrow ? BASIC_RIGHT - basicWidth : labelX(View.BASIC, basicWidth);
        int advancedX = layout.narrow ? ADVANCED_LEFT : labelX(View.ADVANCED, basicWidth);
        this.advanced.fit(
                layout.narrow
                        ? switchBox.right() - advancedX - TRAPEZOID_PADDING
                        : advancedRoom(basicWidth),
                font);
        this.basic.place(left + basicX, this.top, basicWidth);
        this.advanced.place(left + advancedX, this.top, this.advanced.text().width());
        ScreenRectangle box = trapezoidBox();
        this.trapezoid.place(left + box.left(), this.top + box.top(), box.width());
        this.clip =
                new ScreenRectangle(
                        left + switchBox.left(),
                        top + switchBox.top(),
                        switchBox.width(),
                        switchBox.height());
    }

    /**
     * Chooses a view. The trapezoid slides to its label; the page shows the view from this frame.
     *
     * @param chosen the view
     */
    void choose(View chosen) {
        this.view = chosen;
        ScreenRectangle box = trapezoidBox();
        this.trapezoid.moveTo(this.left + box.left(), box.width());
    }

    /**
     * Chooses a view with no motion, for a page that is not on the screen.
     *
     * @param chosen the view
     */
    void snapTo(View chosen) {
        this.view = chosen;
        ScreenRectangle box = trapezoidBox();
        this.trapezoid.place(this.left + box.left(), this.top + box.top(), box.width());
    }

    private ScreenRectangle trapezoidBox() {
        Label chosen = this.view == View.BASIC ? this.basic : this.advanced;
        return trapezoidAt(chosen.getX() + LABEL_ROOM - this.left, chosen.text().width());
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
     * Moves the hover lights and the trapezoid on by one frame.
     *
     * @param stepSeconds the frame time in seconds
     * @param mouseX the mouse x in GUI pixels
     * @param mouseY the mouse y in GUI pixels
     * @param keyboard true after a key press: the focused label then shows its hover light
     */
    void step(double stepSeconds, int mouseX, int mouseY, boolean keyboard) {
        this.basic.step(stepSeconds, mouseX, mouseY, keyboard);
        this.advanced.step(stepSeconds, mouseX, mouseY, keyboard);
        this.trapezoid.step(stepSeconds);
    }

    /**
     * Draws the other label dim, the trapezoid inside the switch's box, then the chosen label
     * white: the chosen label over the trapezoid, the trapezoid over the other label (the lead's
     * pick, 2026-12-12).
     *
     * @param graphics the graphics of the frame
     * @param font the screen's font
     * @param dimColour the ARGB colour of the label that is not chosen
     */
    void extract(GuiGraphicsExtractor graphics, Font font, int dimColour) {
        Label chosen = this.view == View.BASIC ? this.basic : this.advanced;
        Label other = chosen == this.basic ? this.advanced : this.basic;
        other.extractLabel(graphics, font, dimColour);
        graphics.enableScissor(
                this.clip.left(), this.clip.top(), this.clip.right(), this.clip.bottom());
        this.trapezoid.extract(graphics);
        graphics.disableScissor();
        chosen.extractLabel(graphics, font, TEXT_COLOUR);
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
