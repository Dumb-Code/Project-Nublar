package net.dumbcode.projectnublar.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.gui.widget.ScrollingButtonListWidget;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The scroll range of the button list, in the size of the Edit tab's animal list. */
class ScrollingButtonListWidgetTest {
    private static final int TOP = 25;
    private static final int HEIGHT = 98;
    private static final int ROW_HEIGHT = 20;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    private static ScrollingButtonListWidget<GuiEventListener> list(int rows) {
        ScrollingButtonListWidget<GuiEventListener> list =
                new ScrollingButtonListWidget<>(null, 233, TOP, 107, HEIGHT, Component.empty());
        addRows(list, rows);
        return list;
    }

    private static void addRows(ScrollingButtonListWidget<GuiEventListener> list, int rows) {
        for (int i = 0; i < rows; i++) {
            list.addButton(new Row(), true, 0);
        }
    }

    private static void wheel(ScrollingButtonListWidget<GuiEventListener> list, double steps) {
        list.mouseScrolled(240, TOP + 10, 0, steps);
    }

    private static int topOf(ScrollingButtonListWidget<GuiEventListener> list, int row) {
        return list.getButtons().get(row).getY();
    }

    @Test
    void aClearedListStartsAtItsTopAgain() {
        ScrollingButtonListWidget<GuiEventListener> list = list(30);
        wheel(list, -20);
        assertEquals(TOP - 200, topOf(list, 0));

        list.clearButtons();
        addRows(list, 3);

        assertEquals(TOP, topOf(list, 0));
        wheel(list, -1);
        assertEquals(TOP, topOf(list, 0), "three rows fit and do not scroll");
    }

    @Test
    void aListScrollsToItsLastRowAndNotPastIt() {
        ScrollingButtonListWidget<GuiEventListener> list = list(7);

        for (int step = 0; step < 20; step++) {
            wheel(list, -1);
        }
        // Each row has 1 px of room below it.
        assertEquals(TOP + HEIGHT, topOf(list, 6) + ROW_HEIGHT + 1);

        for (int step = 0; step < 20; step++) {
            wheel(list, 1);
        }
        assertEquals(TOP, topOf(list, 0));
    }

    /** A row that does nothing. */
    private static final class Row extends AbstractButton {
        Row() {
            super(0, 0, 10, ROW_HEIGHT, Component.empty());
        }

        @Override
        public void onPress(InputWithModifiers input) {
            // Only its place counts here.
        }

        @Override
        protected void extractContents(
                GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
            // Never drawn.
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            // Never narrated.
        }
    }
}
