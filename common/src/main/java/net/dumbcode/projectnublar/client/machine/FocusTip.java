package net.dumbcode.projectnublar.client.machine;

import java.util.Objects;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/**
 * A tooltip for a row with keyboard focus.
 *
 * @param text the same full text that the pointer shows
 * @param row the bounds of the row in screen coordinates
 */
public record FocusTip(Component text, ScreenRectangle row) {
    /** Requires both the full text and its row. */
    public FocusTip {
        Objects.requireNonNull(text, "text");
        Objects.requireNonNull(row, "row");
    }

    /** Reuses the last tip while the text and the bounds of the row stay the same. */
    public static FocusTip at(
            @Nullable FocusTip last, Component text, int x, int y, int width, int height) {
        if (last != null
                && last.text == text
                && last.row.left() == x
                && last.row.top() == y
                && last.row.width() == width
                && last.row.height() == height) {
            return last;
        }
        return new FocusTip(text, new ScreenRectangle(x, y, width, height));
    }
}
