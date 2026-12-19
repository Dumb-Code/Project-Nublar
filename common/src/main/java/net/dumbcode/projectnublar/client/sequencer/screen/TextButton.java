package net.dumbcode.projectnublar.client.sequencer.screen;

import net.dumbcode.projectnublar.gui.motion.ExactSpring;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;

/**
 * A text of the Sequence tab that a click or Enter uses, such as "Isolated" or "Edit it in the Edit
 * tab": only its text shows, with a light in the cut-corner shape under the pointer ({@code hov} of
 * the approved mock-up {@code docs/mockups/2026-10-30-sequencer-m3e-mockup.html}). The page draws
 * it, because it moves with the page's slide. It has no sound, as the tabs of the frame. Client
 * thread only.
 */
class TextButton extends AbstractButton {
    /** The height of the click box of most of them in GUI pixels. */
    static final int HEIGHT = 13;

    /** The height of a capital letter, which is in the middle of the click box. */
    private static final int LETTER_HEIGHT = 7;

    /** The hover light: white at 9 %. */
    private static final int HOVER_COLOUR = 0x17FFFFFF;

    private static final ExactSpring.Tuning HOVER_FADE = new ExactSpring.Tuning(900, 1);
    private static final float HOVER_VISIBLE = 0.01F;

    private final int textX;
    private final Runnable onPress;
    private final ExactSpring hoverLight = new ExactSpring(HOVER_FADE, 0);
    private FittedText text = FittedText.EMPTY;

    /**
     * Makes a button with no place.
     *
     * @param message the text
     * @param textX the left edge of the text from the left of the click box
     * @param onPress what a click does
     */
    TextButton(Component message, int textX, Runnable onPress) {
        this(message, textX, HEIGHT, onPress);
    }

    /**
     * Makes a button with no place and its own height.
     *
     * @param message the text
     * @param textX the left edge of the text from the left of the click box
     * @param height the height of the click box
     * @param onPress what a click does
     */
    protected TextButton(Component message, int textX, int height, Runnable onPress) {
        super(0, 0, 0, height, message);
        this.textX = textX;
        this.onPress = onPress;
    }

    /**
     * Fits the text to a width (D353). Call it when the screen places its parts.
     *
     * @param maxWidth the width of the text's box in GUI pixels
     * @param font the screen's font
     */
    final void fit(int maxWidth, Font font) {
        this.text = FittedText.of(getMessage(), maxWidth, font, false);
    }

    /** Returns the text as the button draws it. */
    final FittedText text() {
        return this.text;
    }

    /**
     * Moves the hover light on by one frame.
     *
     * @param stepSeconds the frame time in seconds
     * @param mouseX the mouse x in GUI pixels
     * @param mouseY the mouse y in GUI pixels
     * @param keyboard true after a key press: the focused button then shows its light
     */
    final void step(double stepSeconds, int mouseX, int mouseY, boolean keyboard) {
        boolean lit = isMouseOver(mouseX, mouseY) || (keyboard && isActive() && isFocused());
        this.hoverLight.set(lit ? 1 : 0);
        this.hoverLight.step(stepSeconds);
    }

    /** Returns the visible strength of the hover light for the button's own shape. */
    final float hoverLight() {
        float light = (float) this.hoverLight.value();
        return light > HOVER_VISIBLE ? light : 0;
    }

    /** Clears the light when a button goes dim or leaves the page. */
    final void clearHover() {
        this.hoverLight.snap(0);
    }

    /**
     * Draws the hover light and the text.
     *
     * @param graphics the graphics of the frame
     * @param font the screen's font
     * @param colour the ARGB colour of the text
     */
    final void extractLabel(GuiGraphicsExtractor graphics, Font font, int colour) {
        float light = hoverLight();
        if (light > 0) {
            graphics.blitSprite(
                    RenderPipelines.GUI_TEXTURED,
                    SequencerSprites.CHIP_FRAME,
                    getX(),
                    getY(),
                    getWidth(),
                    getHeight(),
                    ARGB.multiplyAlpha(HOVER_COLOUR, light));
        }
        int textY = getY() + (getHeight() - LETTER_HEIGHT) / 2;
        graphics.text(font, this.text.shown(), getX() + this.textX, textY, colour, true);
    }

    @Override
    public void onPress(InputWithModifiers input) {
        this.onPress.run();
    }

    /** Draws nothing: {@link #extractLabel} draws the text with the page. */
    @Override
    protected void extractContents(
            GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        // The page draws the text.
    }

    /** Plays no sound, as the tabs of the frame. */
    @Override
    public void playDownSound(SoundManager soundManager) {
        // No click sound.
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
