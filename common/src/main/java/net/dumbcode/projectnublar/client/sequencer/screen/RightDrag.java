package net.dumbcode.projectnublar.client.sequencer.screen;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.input.MouseButtonEvent;
import org.jetbrains.annotations.Nullable;

/**
 * The hold of the right mouse button on one widget. The game gives a drag and a release to the
 * focused widget only for the left button, so the screen passes its right-button events through
 * here: the widget that took the press gets every drag and the release, also when the pointer
 * leaves it. Client thread only.
 */
final class RightDrag {
    private @Nullable GuiEventListener held;

    /**
     * Holds the focused widget when a right press is on it, and nothing when it is beside it. Call
     * it after the screen took the press: a widget that accepts the button has the focus then. Call
     * it with null before that, so a hold whose release never came cannot take this press's drag.
     *
     * @param event the press
     * @param focused the screen's focused widget, or null to hold nothing
     */
    void press(MouseButtonEvent event, @Nullable GuiEventListener focused) {
        if (event.button() != InputConstants.MOUSE_BUTTON_RIGHT) {
            return;
        }
        boolean onWidget = focused != null && focused.isMouseOver(event.x(), event.y());
        this.held = onWidget ? focused : null;
    }

    /**
     * Gives a right drag to the held widget.
     *
     * @param event the drag
     * @param dragX the way along x since the last event
     * @param dragY the way along y since the last event
     * @return true when the widget took the drag
     */
    boolean drag(MouseButtonEvent event, double dragX, double dragY) {
        return this.held != null
                && event.button() == InputConstants.MOUSE_BUTTON_RIGHT
                && this.held.mouseDragged(event, dragX, dragY);
    }

    /**
     * Gives the release of the right button to the held widget and ends the hold.
     *
     * @param event the release
     * @return true when the widget took the release
     */
    boolean release(MouseButtonEvent event) {
        GuiEventListener widget = this.held;
        if (widget == null || event.button() != InputConstants.MOUSE_BUTTON_RIGHT) {
            return false;
        }
        this.held = null;
        return widget.mouseReleased(event);
    }
}
