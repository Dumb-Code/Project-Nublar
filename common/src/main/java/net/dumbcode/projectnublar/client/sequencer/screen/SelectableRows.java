package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/**
 * A list of the Sequence tab with one selected row: the species list and the gene list. A click on
 * a row, or the up and down keys, selects it. The first row is selected until the player picks one,
 * as in the approved mock-up {@code docs/mockups/2026-10-30-sequencer-m3e-mockup.html}.
 *
 * <p>In the wide frame the card of the selected row shows right of the list. In the narrow frame
 * the list fills the width, each row ends in "›", and a click on a row, or Enter, opens its card in
 * the place of the list. Client thread only.
 *
 * @param <R> the type of the rows
 */
abstract class SelectableRows<R extends ScrollingRows.Row> extends ScrollingRows<R> {
    /** The end of a row in the narrow frame: a click opens the row's card. */
    private static final Component OPENS_CARD = Component.literal("›");

    private static final int OPENS_CARD_X = 252;

    /** The width of a row in the wide frame. */
    static final int WIDE_ROW_WIDTH = 140;

    /** The width of a row in the narrow frame. */
    static final int NARROW_ROW_WIDTH = 254;

    /** The room beside the rows: 1 px at the left, and the scroll bar at the right. */
    private static final int ROOM_BESIDE_ROWS = 8;

    private static final int HEIGHT = 100;
    private static final Layout WIDE = layout(WIDE_ROW_WIDTH);
    private static final Layout NARROW = layout(NARROW_ROW_WIDTH);

    private final Runnable openCard;
    private boolean narrow;
    private @Nullable R selected;

    /**
     * Makes an empty list.
     *
     * @param title what the screen reader calls the list
     * @param openCard opens the card of the selected row in the narrow frame
     */
    SelectableRows(Component title, Runnable openCard) {
        super(WIDE, new ListScroll(HEIGHT), title);
        this.openCard = openCard;
    }

    private static Layout layout(int rowWidth) {
        return new Layout(rowWidth + ROOM_BESIDE_ROWS, HEIGHT, 1, rowWidth);
    }

    /**
     * Places the list in the wide or the narrow frame; the choice and the scroll place stay.
     *
     * @param x the left edge in GUI pixels
     * @param y the top edge in GUI pixels
     * @param narrow true for the narrow frame
     */
    protected final void place(int x, int y, boolean narrow) {
        this.narrow = narrow;
        setPosition(x, y);
        setLayout(narrow ? NARROW : WIDE);
    }

    /** Draws the "›" of a row of the narrow frame, with the row's left top corner at the origin. */
    static void extractOpensCard(GuiGraphicsExtractor graphics, Font font, int y, int colour) {
        graphics.text(font, OPENS_CARD, OPENS_CARD_X, y, colour, true);
    }

    /** Returns true while the list is in the narrow frame. */
    protected final boolean isNarrow() {
        return this.narrow;
    }

    /**
     * Sets the rows. The choice stays while its row is one of them.
     *
     * @param rows the rows from the top down
     */
    protected final void showRows(List<R> rows) {
        setRows(rows);
        if (this.selected == null || !rows.contains(this.selected)) {
            this.selected = rows.isEmpty() ? null : rows.getFirst();
        }
    }

    /** Returns the selected row, or null when the list is empty. */
    @Nullable
    final R selected() {
        return this.selected;
    }

    @Override
    protected final @Nullable R keyboardRow() {
        return selected();
    }

    /** Selects a row of this list, which shows in the next frame. */
    final void select(R row) {
        this.selected = row;
    }

    /** Returns true when the pointer, or the keyboard focus, is on a row. */
    protected final boolean isLit(R row) {
        return row == hovered() || (showsKeyboardFocus() && row == this.selected);
    }

    /** Returns false after a click that put the card in the place of the list: it has the focus. */
    @Override
    public boolean shouldTakeFocusAfterInteraction() {
        return isActive();
    }

    @Override
    protected void clickRow(R row) {
        select(row);
        playButtonClickSound(Minecraft.getInstance().getSoundManager());
        if (this.narrow) {
            this.openCard.run();
        }
    }

    /**
     * Selects the row above or below with the up and down keys and shows it. At an end of the list
     * the key goes on to the screen, which moves the focus out of the list. In the narrow frame
     * Enter opens the card of the selected row.
     */
    @Override
    public boolean keyPressed(KeyEvent event) {
        R current = this.selected;
        if (!isActive() || current == null) {
            return false;
        }
        if (this.narrow && event.isSelection()) {
            clickRow(current);
            return true;
        }
        if (!(event.isUp() || event.isDown())) {
            return false;
        }
        int next = rows().indexOf(current) + (event.isDown() ? 1 : -1);
        if (next < 0 || next >= rows().size()) {
            return false;
        }
        select(rows().get(next));
        scroll().reveal(next);
        return true;
    }
}
