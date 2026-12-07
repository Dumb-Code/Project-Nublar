package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/**
 * A list at the left of the Sequence tab with one selected row, whose card shows at the right: the
 * species list and the gene list. A click on a row, or the up and down keys, selects it. The first
 * row is selected until the player picks one, as in the approved mock-up {@code
 * docs/mockups/2026-10-30-sequencer-m3e-mockup.html}. Client thread only.
 *
 * @param <R> the type of the rows
 */
abstract class SelectableRows<R extends ScrollingRows.Row> extends ScrollingRows<R> {
    /** The size of the list: the inside of its panel. */
    static final int WIDTH = 148;

    /** The size of the list: the inside of its panel. */
    static final int HEIGHT = 100;

    private static final Layout LAYOUT = new Layout(WIDTH, HEIGHT, 1, RowHighlight.ROW_WIDTH);

    private @Nullable R selected;

    /**
     * Makes an empty list.
     *
     * @param title what the screen reader calls the list
     */
    SelectableRows(Component title) {
        super(LAYOUT, new ListScroll(HEIGHT), title);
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

    /** Selects a row of this list, which shows in the next frame. */
    final void select(R row) {
        this.selected = row;
    }

    /** Returns true when the pointer, or the keyboard focus, is on a row. */
    protected final boolean isLit(R row) {
        return row == hovered() || (showsKeyboardFocus() && row == this.selected);
    }

    @Override
    protected void clickRow(R row) {
        select(row);
        playButtonClickSound(Minecraft.getInstance().getSoundManager());
    }

    /**
     * Selects the row above or below with the up and down keys and shows it. At an end of the list
     * the key goes on to the screen, which moves the focus out of the list.
     */
    @Override
    public boolean keyPressed(KeyEvent event) {
        R current = this.selected;
        if (!isActive() || current == null || !(event.isUp() || event.isDown())) {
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
