package net.dumbcode.projectnublar.client.sequencer.screen;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.Objects;
import net.minecraft.client.gui.ComponentPath;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.navigation.FocusNavigationEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/**
 * The window of a preview as a control (D811, D910): a drag with the left button turns the animal,
 * a drag with the right button moves the zoomed picture, the wheel zooms toward the pointer, and a
 * double-click of the left button resets the view. It takes the pointer only where its {@link
 * Window} says so, so a panel beside the preview keeps its clicks. It is no stop of the Tab key and
 * draws nothing: its preview draws. The narrator reads the message as the title. Client thread
 * only.
 */
final class PreviewHand extends AbstractWidget {
    private final PreviewView view;
    private final Window window;
    private final Runnable onViewChange;
    private Component usage = Component.empty();

    /** True while the left button holds the animal, and while the right one holds the picture. */
    private boolean turning;

    private boolean panning;

    /** Where a preview shows in this frame, in screen pixels. */
    interface Window {
        /** Returns true while the pointer is on the window, not on a panel over or beside it. */
        boolean isPointerOn(double mouseX, double mouseY);

        /** Returns the window's left edge. */
        int left();

        /** Returns the window's top edge. */
        int top();

        /** Returns the window's right edge. */
        int right();

        /** Returns the window's bottom edge. */
        int bottom();
    }

    /**
     * Makes the hand of a preview.
     *
     * @param view the view that the hand turns, zooms and pans
     * @param window the window of the preview
     * @param onViewChange runs after a zoom or a reset, so the owner can fit its zoom chip; a turn
     *     or a pan does not run it
     */
    PreviewHand(PreviewView view, Window window, Runnable onViewChange) {
        super(0, 0, 0, 0, Component.empty());
        this.view = Objects.requireNonNull(view, "view");
        this.window = Objects.requireNonNull(window, "window");
        this.onViewChange = Objects.requireNonNull(onViewChange, "onViewChange");
    }

    /** Returns true while the left button holds the animal, so it does not turn by itself. */
    boolean held() {
        return this.turning;
    }

    /** Lets go of the animal and of the picture: the preview hides. */
    void letGo() {
        this.turning = false;
        this.panning = false;
    }

    /** Sets what the narrator says about the use of the preview. */
    void setUsage(Component usage) {
        this.usage = Objects.requireNonNull(usage, "usage");
    }

    @Override
    public boolean isMouseOver(double mouseX, double mouseY) {
        return isActive() && this.window.isPointerOn(mouseX, mouseY);
    }

    /** Takes the right button too: vanilla's widgets take only the left one. */
    @Override
    protected boolean isValidClickButton(MouseButtonInfo buttonInfo) {
        return buttonInfo.button() == InputConstants.MOUSE_BUTTON_LEFT
                || buttonInfo.button() == InputConstants.MOUSE_BUTTON_RIGHT;
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT) {
            // Two quick pans are no double-click: the zoom stays.
            this.panning = true;
            return;
        }
        if (doubleClick) {
            this.view.reset();
            this.onViewChange.run();
        }
        this.turning = true;
    }

    /** Turns the animal with the left button, or moves the zoomed picture with the right one. */
    @Override
    protected void onDrag(MouseButtonEvent event, double dragX, double dragY) {
        if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT) {
            if (this.panning) {
                this.view.pan(
                        dragX,
                        dragY,
                        this.window.left(),
                        this.window.top(),
                        this.window.right(),
                        this.window.bottom());
            }
        } else if (this.turning) {
            this.view.drag(dragX);
        }
    }

    @Override
    public void onRelease(MouseButtonEvent event) {
        if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT) {
            this.panning = false;
        } else {
            this.turning = false;
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (!isMouseOver(mouseX, mouseY)) {
            return false;
        }
        boolean zoomed =
                this.view.zoomAt(
                        scrollY,
                        mouseX,
                        mouseY,
                        this.window.left(),
                        this.window.top(),
                        this.window.right(),
                        this.window.bottom());
        if (zoomed) {
            this.onViewChange.run();
        }
        return true;
    }

    @Override
    public @Nullable ComponentPath nextFocusPath(FocusNavigationEvent event) {
        return null;
    }

    /** Plays no sound: a press only takes hold of the animal or the picture. */
    @Override
    public void playDownSound(SoundManager soundManager) {
        // A drag is no button press.
    }

    /** Draws nothing: the preview draws the room. */
    @Override
    protected void extractWidgetRenderState(
            GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        // The preview draws.
    }

    /** Tells the narrator the message as the title and the owner's text as the use. */
    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        output.add(NarratedElementType.TITLE, getMessage());
        output.add(NarratedElementType.USAGE, this.usage);
    }
}
