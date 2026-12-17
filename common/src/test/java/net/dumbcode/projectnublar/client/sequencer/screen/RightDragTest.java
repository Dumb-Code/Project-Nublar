package net.dumbcode.projectnublar.client.sequencer.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import org.junit.jupiter.api.Test;

/** The right-button hold that the Sequencer screen passes its right drags through. */
class RightDragTest {
    private static final int LEFT = 0;
    private static final int RIGHT = 1;
    private static final double TOLERANCE = 1.0e-9;

    private final RightDrag rightDrag = new RightDrag();
    private final Preview preview = new Preview();

    private static MouseButtonEvent mouse(double x, int button) {
        return new MouseButtonEvent(x, 50, new MouseButtonInfo(button, 0));
    }

    @Test
    void aRightPressDragAndReleaseGoToTheWidgetThatTookThePress() {
        this.rightDrag.press(mouse(20, RIGHT), this.preview);

        assertTrue(this.rightDrag.drag(mouse(25, RIGHT), 5, 0));
        assertTrue(
                this.rightDrag.drag(mouse(150, RIGHT), 125, -3),
                "the pointer may leave the widget");
        assertTrue(this.rightDrag.release(mouse(150, RIGHT)));
        assertEquals(List.of("drag", "drag", "release"), this.preview.events);
        assertWay(5, 0, this.preview.ways.get(0));
        assertWay(125, -3, this.preview.ways.get(1));
    }

    @Test
    void aLeftDragIsNotTaken() {
        this.rightDrag.press(mouse(20, LEFT), this.preview);
        assertFalse(this.rightDrag.drag(mouse(25, RIGHT), 5, 0), "a left press holds nothing");

        this.rightDrag.press(mouse(20, RIGHT), this.preview);
        assertFalse(this.rightDrag.drag(mouse(25, LEFT), 5, 0));
        assertFalse(this.rightDrag.release(mouse(25, LEFT)));
        assertEquals(List.of(), this.preview.events);
        assertTrue(this.rightDrag.drag(mouse(25, RIGHT), 5, 0), "the right hold goes on");
    }

    @Test
    void afterTheReleaseADragGoesNowhere() {
        this.rightDrag.press(mouse(20, RIGHT), this.preview);
        assertTrue(this.rightDrag.release(mouse(20, RIGHT)));

        assertFalse(this.rightDrag.drag(mouse(25, RIGHT), 5, 0));
        assertFalse(this.rightDrag.release(mouse(25, RIGHT)));
        assertEquals(List.of("release"), this.preview.events);
    }

    @Test
    void aRightPressBesideTheFocusedWidgetHoldsNothing() {
        // The last hold never got its release; the new press beside the widget ends it.
        this.rightDrag.press(mouse(20, RIGHT), this.preview);
        assertTrue(this.rightDrag.drag(mouse(25, RIGHT), 5, 0));

        this.rightDrag.press(mouse(150, RIGHT), this.preview);

        assertFalse(this.rightDrag.drag(mouse(155, RIGHT), 5, 0));
        assertFalse(this.rightDrag.release(mouse(155, RIGHT)));
        assertEquals(List.of("drag"), this.preview.events);

        // The screen's first call for each press: no widget, also when the press is on the old one.
        this.rightDrag.press(mouse(20, RIGHT), this.preview);
        this.rightDrag.press(mouse(20, RIGHT), null);
        assertFalse(this.rightDrag.drag(mouse(25, RIGHT), 5, 0));
        assertFalse(this.rightDrag.release(mouse(25, RIGHT)));
        assertEquals(List.of("drag"), this.preview.events);
    }

    private static void assertWay(double x, double y, Way way) {
        assertEquals(x, way.x(), TOLERANCE);
        assertEquals(y, way.y(), TOLERANCE);
    }

    /** The way of one drag event. */
    private record Way(double x, double y) {}

    /** A widget from x 0 to 100 that takes every button and keeps what it got. */
    private static final class Preview implements GuiEventListener {
        private final List<String> events = new ArrayList<>();
        private final List<Way> ways = new ArrayList<>();

        @Override
        public boolean isMouseOver(double mouseX, double mouseY) {
            return mouseX >= 0 && mouseX < 100;
        }

        @Override
        public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
            this.ways.add(new Way(dragX, dragY));
            return this.events.add("drag");
        }

        @Override
        public boolean mouseReleased(MouseButtonEvent event) {
            return this.events.add("release");
        }

        @Override
        public void setFocused(boolean focused) {
            // The hold never changes the focus.
        }

        @Override
        public boolean isFocused() {
            return true;
        }
    }
}
