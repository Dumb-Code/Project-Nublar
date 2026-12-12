package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.Objects;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.gui.TextFit;
import net.dumbcode.projectnublar.gui.motion.ContrastLevel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import org.jetbrains.annotations.Nullable;

/**
 * One row of the Edit tab's Basic view ({@code donor}, the add row and the locked row of {@code
 * drawEB} in the approved mock-up {@code docs/mockups/2026-10-30-sequencer-m3e-mockup.html}). A
 * base or donor row draws the swatch, the name, the dim "Base" mark of the base and the share; its
 * {@link net.dumbcode.projectnublar.gui.widget.ShareSlider} is a widget of its own. The add row is
 * the cut-corner "+ Add donor" button in amber, which reads "Pick one →" in cyan while its picker
 * is open. The locked row shows the lock, "Locked" and the DNA percent that opens it.
 *
 * <p>A click or Enter on a base, donor or add row opens the animal picker for it; the locked row
 * takes no input. {@link DonorRows} gives the row its line when the page's model changes; a name
 * that does not fit ends in "…" and gives its whole text on hover (D353). Client thread only.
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
    private static final int SWATCH_X = 12;
    private static final int NAME_X = 21;
    private static final int RIGHT_EDGE = 98;
    private static final int LOCKED_RIGHT_EDGE = 94;
    private static final int BUTTON_MIDDLE = 54;
    private static final int ICON_SIZE = 5;
    private static final int ICON_ROOM = 8;
    private static final int GAP = 4;

    /** The most room of the dim "Base" mark, so the base dinosaur's name keeps room too. */
    private static final int BASE_MARK_ROOM = 30;

    private final Consumer<AnimalPicker.Target> openPicker;
    private final Component baseMark = Component.translatable(DonorRows.BASE_KEY);
    private final Component pickOne = Component.translatable(DonorRows.PICK_ONE_KEY);
    private DonorRows.@Nullable Line line;
    private AnimalPicker.@Nullable Target picking;
    private Font font = Minecraft.getInstance().font;
    private int left;
    private int rowY;
    private int dimText = ContrastLevel.STANDARD.dimText();
    private Component shownLabel = Component.empty();
    private Component shownDetail = Component.empty();
    private Component shownBaseMark = this.baseMark;
    private Component shownPickOne = this.pickOne;
    private int labelWidth;
    private int detailWidth;
    private int baseMarkWidth;
    private int pickOneWidth;
    private @Nullable Component cutText;

    /**
     * Makes a hidden row with no line.
     *
     * @param openPicker opens the animal picker for a target
     */
    DonorRowWidget(Consumer<AnimalPicker.Target> openPicker) {
        super(0, 0, 0, 0, Component.empty());
        this.openPicker = Objects.requireNonNull(openPicker, "openPicker");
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
        this.shownBaseMark = fitted(this.baseMark, BASE_MARK_ROOM);
        this.baseMarkWidth = font.width(this.shownBaseMark);
        this.shownPickOne = fitted(this.pickOne, BUTTON_WIDTH - 2 * GAP);
        this.pickOneWidth = font.width(this.shownPickOne);
        show(this.line);
    }

    /** Returns the text itself when it fits the room, else its start with "…" (D353). */
    private Component fitted(Component text, int room) {
        String full = text.getString();
        String fitted = TextFit.fit(full, room, this.font::width);
        return fitted.equals(full) ? text : Component.literal(fitted);
    }

    /**
     * Shows a line in this row, or nothing.
     *
     * @param shown the line, or null for an empty row
     */
    void show(DonorRows.@Nullable Line shown) {
        this.line = shown;
        if (shown == null) {
            setRectangle(0, 0, this.left, this.rowY);
            return;
        }
        switch (shown) {
            case DonorRows.BaseLine _ -> box(ROW_WIDTH, ROW_HEIGHT, 2);
            case DonorRows.DonorLine _ -> box(ROW_WIDTH, ROW_HEIGHT, 2);
            case DonorRows.AddLine _ -> box(BUTTON_WIDTH, BUTTON_HEIGHT, 2);
            case DonorRows.NoBaseLine _ -> box(BUTTON_WIDTH, BUTTON_HEIGHT, 2);
            case DonorRows.LockedLine _ -> box(BUTTON_WIDTH, LOCKED_HEIGHT, GAP);
        }
        Component label = shown.label();
        Component detail = shown.detail();
        this.shownLabel = fitted(label, labelRoom(shown));
        this.shownDetail = fitted(detail, BUTTON_WIDTH - 2 * GAP);
        this.labelWidth = this.font.width(this.shownLabel);
        this.detailWidth = this.font.width(this.shownDetail);
        Component whole = CommonComponents.joinForNarration(label, detail);
        boolean cut =
                this.shownLabel != label
                        || this.shownDetail != detail
                        || shown instanceof DonorRows.BaseLine
                                && this.shownBaseMark != this.baseMark
                        || shown instanceof DonorRows.AddLine && this.shownPickOne != this.pickOne;
        this.cutText = cut ? whole : null;
        setMessage(whole);
    }

    private void box(int width, int height, int above) {
        setRectangle(width, height, this.left + ROW_X, this.rowY - above);
    }

    /** The room of a row's main text: up to the share, the "Base" mark or the button's edge. */
    private int labelRoom(DonorRows.Line shown) {
        int detailRoom = this.font.width("100%") + GAP;
        return switch (shown) {
            case DonorRows.BaseLine _ ->
                    RIGHT_EDGE - detailRoom - NAME_X - this.baseMarkWidth - GAP;
            case DonorRows.DonorLine _ -> RIGHT_EDGE - detailRoom - NAME_X;
            case DonorRows.AddLine _ -> BUTTON_WIDTH - 2 * GAP - ICON_ROOM;
            case DonorRows.NoBaseLine _ -> BUTTON_WIDTH - 2 * GAP - ICON_ROOM;
            case DonorRows.LockedLine _ -> BUTTON_WIDTH - 2 * GAP - ICON_ROOM;
        };
    }

    /**
     * Sets what the open picker fills, so the add row reads "Pick one →" while its picker is open.
     *
     * @param target the open picker's target, or null while it is closed
     */
    void setPicking(AnimalPicker.@Nullable Target target) {
        this.picking = target;
    }

    /** Returns the whole texts of the row when it shows a cut one, else null. */
    @Nullable
    Component cutText() {
        return this.cutText;
    }

    /** Opens the animal picker for the row. The locked row and a closed add row take no input. */
    @Override
    public void onPress(InputWithModifiers input) {
        DonorRows.Line shown = this.line;
        AnimalPicker.Target target =
                switch (shown) {
                    case null -> null;
                    case DonorRows.BaseLine base -> new AnimalPicker.ForBase(base.row().animal());
                    case DonorRows.NoBaseLine _ -> new AnimalPicker.ForBase(null);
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
        switch (this.line) {
            case null -> {
                // An empty row draws nothing.
            }
            case DonorRows.BaseLine base -> extractAnimal(graphics, base.row(), true);
            case DonorRows.DonorLine donor -> extractAnimal(graphics, donor.row(), false);
            case DonorRows.AddLine _ -> extractButton(graphics);
            case DonorRows.NoBaseLine _ -> extractButton(graphics);
            case DonorRows.LockedLine locked -> extractLocked(graphics, locked);
        }
    }

    /** Draws a base or donor row: the light under the pointer, the swatch, the texts. */
    private void extractAnimal(GuiGraphicsExtractor graphics, EditModel.MixRow row, boolean base) {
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
        graphics.text(this.font, this.shownLabel, nameX, this.rowY, TEXT_COLOUR, true);
        if (base) {
            int markX = nameX + this.labelWidth + GAP;
            graphics.text(this.font, this.shownBaseMark, markX, this.rowY, this.dimText, true);
        }
        int detailX = this.left + RIGHT_EDGE - this.detailWidth;
        graphics.text(this.font, this.shownDetail, detailX, this.rowY, TEXT_COLOUR, true);
    }

    /**
     * Draws the add row in the mock-up's three layers: the dark plate, the state colour at 20 % and
     * the edge in the state colour; amber, or cyan while its picker is open. A closed add row is
     * dim and has the lock in the place of the plus, so the colour is not the only cue (D354).
     */
    private void extractButton(GuiGraphicsExtractor graphics) {
        boolean closed = this.line instanceof DonorRows.AddLine add && !add.canAdd();
        boolean open =
                this.line instanceof DonorRows.AddLine
                        ? this.picking instanceof AnimalPicker.ForNewDonor
                        : this.picking instanceof AnimalPicker.ForBase;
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
        if (open && this.line instanceof DonorRows.AddLine) {
            int x = middle - this.pickOneWidth / 2;
            graphics.text(this.font, this.shownPickOne, x, this.rowY + 2, state, true);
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
        graphics.text(this.font, this.shownLabel, x + ICON_ROOM, this.rowY + 2, state, true);
    }

    /** Draws the locked row: its faint plate, then the lock and the texts at 70 %. */
    private void extractLocked(GuiGraphicsExtractor graphics, DonorRows.LockedLine locked) {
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
        graphics.text(this.font, this.shownLabel, this.left + NAME_X + 1, this.rowY - 1, dim, true);
        int detailX = this.left + LOCKED_RIGHT_EDGE - this.detailWidth;
        graphics.text(this.font, this.shownDetail, detailX, this.rowY + 10, dim, true);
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
    }
}
