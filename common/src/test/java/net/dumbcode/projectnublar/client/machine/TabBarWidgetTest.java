package net.dumbcode.projectnublar.client.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.util.List;
import net.dumbcode.projectnublar.gui.widget.TabBarWidget;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

/** The exposed part of a linked-machine tab is the only part that takes the mouse. */
class TabBarWidgetTest {
    private static TabBarWidget row(int screenTop) {
        Identifier sprite = Identifier.withDefaultNamespace("tab");
        var near = new TabBarWidget.Tab(sprite, sprite, Component.literal("Near"), true);
        var far = new TabBarWidget.Tab(sprite, sprite, Component.literal("Far"), false);
        return new TabBarWidget(
                0,
                screenTop,
                List.of(near, near, far),
                0,
                index -> fail("Unexpected switch to tab " + index));
    }

    private static boolean click(TabBarWidget row, int x, int y) {
        return row.mouseClicked(new MouseButtonEvent(x, y, new MouseButtonInfo(0, 0)), false);
    }

    @Test
    void theRowNeverStartsAboveTheWindow() {
        assertEquals(10, row(30).getY());
        assertEquals(0, row(10).getY());
        assertEquals(10, row(10).getRectangle().bottom());
        assertEquals(0, row(-15).getY());
        assertEquals(0, row(-15).getHeight());
    }

    @Test
    void aCoveredTabTakesNoClick() {
        TabBarWidget row = row(10);
        assertFalse(row.isMouseOver(30, 10));
        assertFalse(click(row, 30, 10));
        assertFalse(click(row, 1, 10));
        assertFalse(click(row, 59, 10));
        assertFalse(click(row(30), 1, 30));
    }

    @Test
    void aVisiblePartOfATabTakesTheClick() {
        TabBarWidget row = row(10);
        assertTrue(row.isMouseOver(30, 0));
        assertTrue(row.isMouseOver(30, 9));
        assertFalse(row.isMouseOver(28, 9));
        // Open and distant tabs consume the click without needing a running sound manager.
        assertTrue(click(row, 1, 9));
        assertFalse(click(row, 59, 2));
        assertTrue(click(row, 59, 3));
    }

    @Test
    void theOpenTabStandsTwoPxLower() {
        TabBarWidget row = row(10);
        assertFalse(row.isMouseOver(1, 1));
        assertTrue(row.isMouseOver(1, 2));
    }
}
