package net.dumbcode.projectnublar.client.sequencer.screen;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.client.machine.FocusTip;
import net.dumbcode.projectnublar.gui.TextFit;
import net.dumbcode.projectnublar.gui.motion.ContrastLevel;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.FormattedCharSequence;
import org.jetbrains.annotations.Nullable;

/**
 * One row of the Edit tab's Basic view ({@code donor}, the add row and the locked row of {@code
 * drawEB} in the approved mock-up {@code docs/mockups/2026-10-30-sequencer-m3e-mockup.html}). A
 * base or donor row draws the swatch and the name, with the share on the line below, after its
 * {@link net.dumbcode.projectnublar.gui.widget.ShareSlider}, which is a widget of its own. The base
 * row has the dim "Base" mark after a name that leaves room for the whole mark; with no mark its
 * tooltip says "Base". A donor row always has an × at the right end of its name line (D926). The
 * add row is the cut-corner "+ Add donor" button in amber, which reads "Pick one →" in cyan while
 * its picker is open. The locked row shows the lock, "Locked" and the DNA percent that opens it;
 * the row in the place of the base while the drive has no dinosaur DNA shows the lock and "Sequence
 * a dinosaur".
 *
 * <p>A click or Enter on a base, donor or add row opens the animal picker for it; a click on the ×
 * of a donor row, or Delete or Backspace on the row, removes the donor. The locked row and the
 * no-base row take no input. {@link DonorRows} gives the row its line when the page's model
 * changes; a name that does not fit ends in "…" and gives its whole text on hover (D353). Client
 * thread only.
 */
final class DonorRowWidget extends AbstractButton {
    private static final Identifier ROW_ADD = Constants.modLoc("sequencer/edit/row_add");
    private static final Identifier ROW_ADD_EDGE = Constants.modLoc("sequencer/edit/row_add_edge");
    private static final Identifier ROW_LOCKED = Constants.modLoc("sequencer/edit/row_locked");
    private static final Identifier ICON_PLUS = Constants.modLoc("sequencer/edit/icon_plus");

    private static final int TEXT_COLOUR = 0xFFFFFFFF;

    /** The light of the add row under the pointer: white at 9 % ({@code hov}). */
    private static final int ADD_LIGHT = 0x17FFFFFF;

    private static final float ADD_FILL_ALPHA = 0.2F;
    private static final float LOCKED_ALPHA = 0.7F;
    private static final int ROW_X = 10;
    private static final int ROW_WIDTH = 90;
    private static final int ROW_HEIGHT = 22;
    private static final int BUTTON_WIDTH = 88;
    private static final int BUTTON_HEIGHT = 16;
    private static final int LOCKED_HEIGHT = 24;

    /** The lines of the no-base row's text beside the lock, and the step from one to the next. */
    private static final int WRAPPED_LINES = 2;

    private static final int LINE_STEP = 11;
    private static final int SWATCH_X = 12;
    private static final int NAME_X = 21;
    private static final int RIGHT_EDGE = 98;

    /** The top of the share from the top of the name: on the slider's line. */
    private static final int SHARE_DOWN = 10;

    /** The room of the base's name: the last clear pixel of its width may pass the right edge. */
    private static final int BASE_NAME_ROOM = RIGHT_EDGE + 1 - NAME_X;

    /** The × of a donor row, from the left edge of the page and from the top of the name. */
    private static final int CROSS_X = 93;

    private static final int CROSS_DOWN = 1;

    /** The clear pixels between a donor's name and the ×. */
    private static final int CROSS_GAP = 3;

    /** The room of a donor's name: as the base's, but it ends before the ×. */
    private static final int DONOR_NAME_ROOM = CROSS_X - CROSS_GAP + 1 - NAME_X;

    /** The × takes a press from here to the end of the row box, on the whole name line. */
    private static final int CROSS_HIT_X = 90;

    private static final int LOCKED_RIGHT_EDGE = 94;
    private static final int BUTTON_MIDDLE = 54;
    private static final int ICON_SIZE = 5;
    private static final int ICON_ROOM = 8;
    private static final int GAP = 4;

    /**
     * The room of the share: it starts 4 px after the slider, which is past the 3 px where the
     * slider still takes a press ({@link DonorRows#SLIDER_GRAB}).
     */
    private static final int SHARE_ROOM =
            RIGHT_EDGE - DonorRows.SLIDER_X - DonorRows.SLIDER_WIDTH - GAP;

    /** How far the box of a base or donor row starts above its name. */
    private static final int ROW_ABOVE = 2;

    private final Consumer<AnimalPicker.Target> openPicker;
    private final Consumer<DinoData.EntityInfo> remove;
    private final Component baseMark = Component.translatable(DonorRows.BASE_KEY);
    private final Component pickOne = Component.translatable(DonorRows.PICK_ONE_KEY);
    private DonorRows.@Nullable Line line;
    private AnimalPicker.@Nullable Target picking;

    /** The screen's font from {@link #place}; null before it, when the row fits no text. */
    private @Nullable Font font;

    private int left;
    private int rowY;
    private int dimText = ContrastLevel.STANDARD.dimText();
    private Component shownLabel = Component.empty();
    private List<FormattedCharSequence> wrappedLabel = List.of();
    private Component shownDetail = Component.empty();
    private boolean baseMarkShown;
    private Component shownPickOne = this.pickOne;
    private int labelWidth;
    private int detailWidth;
    private int pickOneWidth;
    private @Nullable Component cutText;
    private @Nullable FocusTip lastTip;

    /** "Remove Wolf" of a donor row; null for every other row, which has no ×. */
    private @Nullable Component removeText;

    /** The key that removed a donor and is still down; 0 for none. */
    private int heldRemoveKey;

    /**
     * Makes a hidden row with no line.
     *
     * @param openPicker opens the animal picker for a target
     * @param remove takes the donor of the row out of the mix, and plays the click
     */
    DonorRowWidget(Consumer<AnimalPicker.Target> openPicker, Consumer<DinoData.EntityInfo> remove) {
        super(0, 0, 0, 0, Component.empty());
        this.openPicker = Objects.requireNonNull(openPicker, "openPicker");
        this.remove = Objects.requireNonNull(remove, "remove");
        this.visible = false;
    }

    /**
     * Places the row and takes the player's contrast level. Call {@link #show} after it.
     *
     * @param left the left edge of the page
     * @param rowY the top of the row's text in GUI pixels
     * @param font the screen's font
     * @param contrast the player's contrast level
     */
    void place(int left, int rowY, Font font, ContrastLevel contrast) {
        this.left = left;
        this.rowY = rowY;
        this.font = font;
        this.dimText = contrast.dimText();
        this.shownPickOne = fitted(font, this.pickOne, BUTTON_WIDTH - 2 * GAP);
        this.pickOneWidth = font.width(this.shownPickOne);
        show(this.line);
    }

    /** Returns the text itself when it fits the room, else its start with "…" (D353). */
    private static Component fitted(Font font, Component text, int room) {
        String full = text.getString();
        String fitted = TextFit.fit(full, room, font::width);
        return fitted.equals(full) ? text : Component.literal(fitted);
    }

    /**
     * Shows a line in this row, or nothing. Before {@link #place} the row has no font, and it fits
     * its texts when it is placed.
     *
     * @param shown the line, or null for an empty row
     */
    void show(DonorRows.@Nullable Line shown) {
        this.line = shown;
        this.removeText =
                shown instanceof DonorRows.DonorLine
                        ? Component.translatable(DonorRows.REMOVE_KEY, shown.label())
                        : null;
        if (shown == null) {
            setRectangle(0, 0, this.left, this.rowY);
            return;
        }
        switch (shown) {
            case DonorRows.BaseLine _ -> box(ROW_WIDTH, ROW_HEIGHT, ROW_ABOVE);
            case DonorRows.DonorLine _ -> box(ROW_WIDTH, ROW_HEIGHT, ROW_ABOVE);
            case DonorRows.AddLine _ -> box(BUTTON_WIDTH, BUTTON_HEIGHT, 2);
            case DonorRows.NoBaseLine _ -> box(BUTTON_WIDTH, LOCKED_HEIGHT, GAP);
            case DonorRows.LockedLine _ -> box(BUTTON_WIDTH, LOCKED_HEIGHT, GAP);
        }
        Component label = shown.label();
        Component detail = shown.detail();
        boolean base = shown instanceof DonorRows.BaseLine;
        Component whole =
                base
                        ? CommonComponents.joinForNarration(label, this.baseMark, detail)
                        : CommonComponents.joinForNarration(label, detail);
        setMessage(whole);
        Font placed = this.font;
        if (placed == null) {
            return;
        }
        if (shown instanceof DonorRows.NoBaseLine) {
            // Wider than one line: two lines beside the lock, in the locked row's plate.
            this.wrappedLabel = placed.split(label, labelRoom(shown));
            this.cutText = this.wrappedLabel.size() > WRAPPED_LINES ? label : null;
            return;
        }
        this.shownLabel = fitted(placed, label, labelRoom(shown));
        this.shownDetail = fitted(placed, detail, detailRoom(shown));
        this.labelWidth = placed.width(this.shownLabel);
        this.detailWidth = placed.width(this.shownDetail);
        boolean labelCut = this.shownLabel != label;
        this.baseMarkShown =
                base && !labelCut && baseMarkFits(this.labelWidth, placed.width(this.baseMark));
        if (this.shownDetail != detail || (labelCut && !base)) {
            this.cutText = whole;
        } else if (base && !this.baseMarkShown) {
            this.cutText = CommonComponents.joinForNarration(label, this.baseMark);
        } else {
            this.cutText = null;
        }
    }

    private void box(int width, int height, int above) {
        setRectangle(width, height, this.left + ROW_X, this.rowY - above);
    }

    /**
     * Returns the room of a row's main text: up to the right edge, the × or the button's edge. A
     * text fits when its width, with the clear pixel after its last glyph, is not more.
     *
     * @param shown the line of the row
     */
    static int labelRoom(DonorRows.Line shown) {
        return switch (shown) {
            case DonorRows.BaseLine _ -> BASE_NAME_ROOM;
            case DonorRows.DonorLine _ -> DONOR_NAME_ROOM;
            case DonorRows.AddLine _ -> BUTTON_WIDTH - 2 * GAP - ICON_ROOM;
            case DonorRows.NoBaseLine _ -> BUTTON_WIDTH - 2 * GAP - ICON_ROOM;
            case DonorRows.LockedLine _ -> BUTTON_WIDTH - 2 * GAP - ICON_ROOM;
        };
    }

    /** The room of a row's second text: right of the slider, or the button's width. */
    private static int detailRoom(DonorRows.Line shown) {
        return shown instanceof DonorRows.BaseLine || shown instanceof DonorRows.DonorLine
                ? SHARE_ROOM
                : BUTTON_WIDTH - 2 * GAP;
    }

    /**
     * Returns true when the whole "Base" mark has room after the base dinosaur's name.
     *
     * @param nameWidth the width of the name in the screen's font
     * @param markWidth the width of the mark in the screen's font
     */
    static boolean baseMarkFits(int nameWidth, int markWidth) {
        return nameWidth + GAP + markWidth <= BASE_NAME_ROOM;
    }

    /**
     * Returns the left edge of a share that ends at the row's right edge, from the left edge of the
     * page.
     *
     * @param shareWidth the width of the share in the screen's font
     */
    static int shareX(int shareWidth) {
        return RIGHT_EDGE - shareWidth;
    }

    /**
     * Returns true when a point is on the click box of the × of a donor row: the right end of the
     * name line, down to the slider's line.
     *
     * @param x the x from the left edge of the page
     * @param y the y from the top of the row's name
     */
    static boolean isInCrossBox(double x, double y) {
        return x >= CROSS_HIT_X
                && x < ROW_X + ROW_WIDTH
                && y >= -ROW_ABOVE
                && y < DonorRows.SLIDER_DOWN;
    }

    /** Returns true when the row holds a donor and the point is on its ×. */
    private boolean isOnCross(double mouseX, double mouseY) {
        return this.line instanceof DonorRows.DonorLine
                && isInCrossBox(mouseX - this.left, mouseY - this.rowY);
    }

    /**
     * Sets what the open picker fills, so the add row reads "Pick one →" while its picker is open.
     *
     * @param target the open picker's target, or null while it is closed
     */
    void setPicking(AnimalPicker.@Nullable Target target) {
        this.picking = target;
    }

    /**
     * Returns the tooltip of the row under the pointer: "Remove" with the donor's name on the ×,
     * else the whole texts of a row that shows a cut one or a base with no "Base" mark, else null.
     *
     * @param mouseX the mouse x in GUI pixels
     * @param mouseY the mouse y in GUI pixels
     */
    @Nullable
    Component tooltip(int mouseX, int mouseY) {
        return isOnCross(mouseX, mouseY) ? this.removeText : cutText();
    }

    /** Returns the full row text at the focused button, away from the remove mark. */
    @Nullable
    FocusTip focusTip() {
        Component text = isActive() && isFocused() ? cutText() : null;
        if (text == null) {
            return null;
        }
        this.lastTip = FocusTip.at(this.lastTip, text, getX(), getY(), getWidth(), getHeight());
        return this.lastTip;
    }

    /**
     * Returns the whole texts of the row when it shows a cut one, else null; for a base with no
     * "Base" mark its name and "Base". While the add row shows "Pick one →", that is its only text:
     * the whole "Pick one →" when it is cut, else null.
     */
    private @Nullable Component cutText() {
        if (this.line instanceof DonorRows.AddLine
                && this.picking instanceof AnimalPicker.ForNewDonor) {
            return this.shownPickOne != this.pickOne ? this.pickOne : null;
        }
        return this.cutText;
    }

    /**
     * Takes a press on the × before the button does: it removes the donor. The removal plays the
     * click, so the button's own press sound must not play too.
     */
    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (isActive()
                && isValidClickButton(event.buttonInfo())
                && isOnCross(event.x(), event.y())) {
            return removeDonor();
        }
        return super.mouseClicked(event, doubleClick);
    }

    /**
     * Removes the donor of the row on Delete or Backspace; the other keys are the button's. The
     * game sends a held key again and again as new presses, with no mark of a repeat. The next
     * donor moves up into this row, so a held key removes nothing more until it is let go.
     */
    @Override
    public boolean keyPressed(KeyEvent event) {
        int key = event.key();
        if (key != InputConstants.KEY_DELETE && key != InputConstants.KEY_BACKSPACE) {
            return super.keyPressed(event);
        }
        if (key == this.heldRemoveKey) {
            return true;
        }
        boolean removed = isActive() && removeDonor();
        if (removed) {
            this.heldRemoveKey = key;
        }
        return removed;
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        if (event.key() == this.heldRemoveKey) {
            this.heldRemoveKey = 0;
        }
        return super.keyReleased(event);
    }

    /** Forgets a held key when the focus leaves: the release then goes to another widget. */
    @Override
    public void setFocused(boolean focused) {
        super.setFocused(focused);
        if (!focused) {
            this.heldRemoveKey = 0;
        }
    }

    /** Takes the donor of the row out of the mix; returns false when the row holds none. */
    private boolean removeDonor() {
        if (this.line instanceof DonorRows.DonorLine donor) {
            this.remove.accept(donor.donor());
            return true;
        }
        return false;
    }

    /**
     * Opens the animal picker for the row. The locked row, the no-base row and a closed add row
     * take no input.
     */
    @Override
    public void onPress(InputWithModifiers input) {
        DonorRows.Line shown = this.line;
        AnimalPicker.Target target =
                switch (shown) {
                    case null -> null;
                    case DonorRows.BaseLine base -> new AnimalPicker.ForBase(base.row().animal());
                    case DonorRows.NoBaseLine _ -> null;
                    case DonorRows.DonorLine donor -> new AnimalPicker.ForSwap(donor.donor());
                    case DonorRows.AddLine add ->
                            add.canAdd() ? new AnimalPicker.ForNewDonor() : null;
                    case DonorRows.LockedLine _ -> null;
                };
        if (target != null) {
            this.openPicker.accept(target);
        }
    }

    @Override
    protected void extractContents(
            GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        Font placed = this.font;
        if (placed == null) {
            return;
        }
        switch (this.line) {
            case null -> {
                // An empty row draws nothing.
            }
            case DonorRows.BaseLine base -> extractAnimal(graphics, placed, base.row());
            case DonorRows.DonorLine donor -> {
                extractAnimal(graphics, placed, donor.row());
                extractCross(graphics);
            }
            case DonorRows.AddLine _ -> extractButton(graphics, placed);
            case DonorRows.NoBaseLine _ -> extractNoBase(graphics, placed);
            case DonorRows.LockedLine locked -> extractLocked(graphics, placed, locked);
        }
    }

    /** Draws a base or donor row: the light under the pointer, the swatch, the texts. */
    private void extractAnimal(GuiGraphicsExtractor graphics, Font font, EditModel.MixRow row) {
        if (isHoveredOrFocused()) {
            graphics.blitSprite(
                    RenderPipelines.GUI_TEXTURED,
                    SequencerSprites.ROW_HOVER,
                    getX(),
                    getY(),
                    getWidth(),
                    getHeight());
        }
        row.colours()
                .extract(
                        graphics,
                        SequencerWidgetLooks.SWATCH_BAND,
                        this.left + SWATCH_X,
                        this.rowY + 1,
                        1);
        int nameX = this.left + NAME_X;
        graphics.text(font, this.shownLabel, nameX, this.rowY, TEXT_COLOUR, true);
        if (this.baseMarkShown) {
            int markX = nameX + this.labelWidth + GAP;
            graphics.text(font, this.baseMark, markX, this.rowY, this.dimText, true);
        }
        int shareX = this.left + shareX(this.detailWidth);
        graphics.text(font, this.shownDetail, shareX, this.rowY + SHARE_DOWN, TEXT_COLOUR, true);
    }

    /**
     * Draws the × of a donor row, with or without the pointer on it (D926), in the dim text colour
     * of the close mark of a raised panel ({@link SequencerWidgetLooks#raisedPanel}).
     */
    private void extractCross(GuiGraphicsExtractor graphics) {
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED,
                SequencerSprites.EDIT_ICON_CLOSE,
                this.left + CROSS_X,
                this.rowY + CROSS_DOWN,
                ICON_SIZE,
                ICON_SIZE,
                this.dimText);
    }

    /**
     * Draws the add row in the mock-up's three layers: the dark plate, the state colour at 20 % and
     * the edge in the state colour; amber, or cyan while its picker is open. A closed add row is
     * dim and has the lock in the place of the plus, so the colour is not the only cue (D354).
     */
    private void extractButton(GuiGraphicsExtractor graphics, Font font) {
        boolean closed = this.line instanceof DonorRows.AddLine add && !add.canAdd();
        boolean open = this.picking instanceof AnimalPicker.ForNewDonor;
        int state =
                closed
                        ? this.dimText
                        : open ? SequencerWidgetLooks.HIGHLIGHT : SequencerWidgetLooks.NEXT_COLOUR;
        blit(graphics, ROW_ADD, SequencerWidgetLooks.CHIP_PLATE);
        blit(graphics, ROW_ADD, ARGB.multiplyAlpha(state, ADD_FILL_ALPHA));
        blit(graphics, ROW_ADD_EDGE, state);
        if (!closed && isHoveredOrFocused()) {
            blit(graphics, ROW_ADD, ADD_LIGHT);
        }
        int middle = this.left + BUTTON_MIDDLE;
        if (open) {
            int x = middle - this.pickOneWidth / 2;
            graphics.text(font, this.shownPickOne, x, this.rowY + 2, state, true);
            return;
        }
        int x = Math.round(middle - (this.labelWidth + ICON_ROOM) / 2F);
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED,
                closed ? SequencerSprites.ICON_LOCK : ICON_PLUS,
                x,
                this.rowY + 3,
                ICON_SIZE,
                ICON_SIZE,
                state);
        graphics.text(font, this.shownLabel, x + ICON_ROOM, this.rowY + 2, state, true);
    }

    /**
     * Draws the no-base row as the locked row: its faint plate, then the lock and "Sequence a
     * dinosaur" in two lines at 70 %, so the colour is not the only cue (D354).
     */
    private void extractNoBase(GuiGraphicsExtractor graphics, Font font) {
        blit(graphics, ROW_LOCKED, TEXT_COLOUR);
        int dim = ARGB.multiplyAlpha(this.dimText, LOCKED_ALPHA);
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED,
                SequencerSprites.ICON_LOCK,
                this.left + SWATCH_X + 2,
                this.rowY,
                ICON_SIZE,
                ICON_SIZE,
                dim);
        int lines = Math.min(WRAPPED_LINES, this.wrappedLabel.size());
        for (int i = 0; i < lines; i++) {
            int y = this.rowY - 1 + i * LINE_STEP;
            graphics.text(font, this.wrappedLabel.get(i), this.left + NAME_X + 1, y, dim, true);
        }
    }

    /** Draws the locked row: its faint plate, then the lock and the texts at 70 %. */
    private void extractLocked(
            GuiGraphicsExtractor graphics, Font font, DonorRows.LockedLine locked) {
        blit(graphics, ROW_LOCKED, TEXT_COLOUR);
        int dim = ARGB.multiplyAlpha(this.dimText, LOCKED_ALPHA);
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED,
                SequencerSprites.ICON_LOCK,
                this.left + SWATCH_X + 2,
                this.rowY,
                ICON_SIZE,
                ICON_SIZE,
                dim);
        graphics.text(font, this.shownLabel, this.left + NAME_X + 1, this.rowY - 1, dim, true);
        int detailX = this.left + LOCKED_RIGHT_EDGE - this.detailWidth;
        graphics.text(font, this.shownDetail, detailX, this.rowY + 10, dim, true);
    }

    private void blit(GuiGraphicsExtractor graphics, Identifier sprite, int colour) {
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED,
                sprite,
                getX(),
                getY(),
                getWidth(),
                getHeight(),
                colour);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
        Component removes = this.removeText;
        if (removes != null) {
            output.add(NarratedElementType.HINT, removes);
        }
    }
}
