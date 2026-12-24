package net.dumbcode.projectnublar.client.sequencer.screen;

import net.dumbcode.projectnublar.client.machine.FocusTip;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/**
 * One page of the Sequencer screen: the Sequence, Edit or Synthesis tab. The frame ({@link
 * SequencerScreen}) makes each page once, lays all of them out on open and on resize, shows one at
 * a time and passes it the frame's draw and input calls. Client thread only.
 */
interface SequencerPage {
    /**
     * Places the page's parts and adds its widgets to the screen. The frame calls it when the
     * screen opens and after each resize, after it removed every widget.
     *
     * @param left the left edge of the page: the 351 px screen's left edge
     * @param top the top edge of the page
     * @param narrow true when the window is narrower than 351 px and the frame is 320 px wide, in
     *     the middle of the 351 px screen
     */
    void init(int left, int top, boolean narrow);

    /**
     * Samples the motion shared by the rings and the page. A null sample keeps the frame's usual
     * rings.
     *
     * @param frameSeconds the screen clock in seconds
     */
    default @Nullable SynthesisMotionClock motion(double frameSeconds) {
        return null;
    }

    /**
     * Draws the page over the frame art and under the slots.
     *
     * @param graphics the draw target
     * @param mouseX the mouse x in GUI pixels
     * @param mouseY the mouse y in GUI pixels
     * @param partialTick the length of the last frame in ticks, not the part of a tick; a moving
     *     part of a screen keeps its own clock ({@link SequencerScreen#frameSeconds})
     */
    void extract(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick);

    /**
     * Returns the text of the shown page for the hover frame beside the mouse, or null for none.
     * The frame asks after {@link #extract}, and not while a slot pop-up is open. A page returns
     * the same object until its text changes, as {@code MachineScreen.contentTooltip} asks for.
     *
     * @param mouseX the mouse x in GUI pixels
     * @param mouseY the mouse y in GUI pixels
     */
    default @Nullable Component tooltip(int mouseX, int mouseY) {
        return null;
    }

    /** Returns the tip of a focused row outside a scrolling list, or null. */
    default @Nullable FocusTip focusTip() {
        return null;
    }

    /**
     * Takes a click on the shown page before the screen passes it to the widgets.
     *
     * @param event the click
     * @return true when the page used the click and nothing else may take it
     */
    default boolean mouseClicked(MouseButtonEvent event) {
        return false;
    }

    /**
     * Takes a key after the slot pop-up and before the widgets. Escape and the inventory key can
     * close a panel or a view of the page and leave the screen open.
     *
     * @param event the key
     * @return true when the page used the key and nothing else may take it
     */
    default boolean keyPressed(KeyEvent event) {
        return false;
    }

    /**
     * Takes the release of a mouse button on the shown page.
     *
     * @param event the release
     */
    default void mouseReleased(MouseButtonEvent event) {}

    /**
     * Returns what the screen reader says about the page's state, such as the status chip's text;
     * empty for none.
     */
    default Component narration() {
        return Component.empty();
    }

    /** Updates the page once per client tick, shown or hidden. */
    default void containerTick() {}

    /** Shows the page's widgets and switches its display slots on. */
    void onShown();

    /** Hides the page's widgets and switches its display slots off. */
    void onHidden();
}
