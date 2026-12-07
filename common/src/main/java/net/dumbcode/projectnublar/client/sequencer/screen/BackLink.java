package net.dumbcode.projectnublar.client.sequencer.screen;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.ARGB;

/**
 * The link at the top of a card in the narrow frame that brings the list back: "‹ Species" and "‹
 * Genes" of {@code drawSeqN} and {@code drawIsoN} in the approved mock-up {@code
 * docs/mockups/2026-10-30-sequencer-m3e-mockup.html}. Client thread only.
 */
final class BackLink extends TextButton {
    /** The place of the click box from the left top corner of the card's panel. */
    private static final int STEP = 3;

    private static final int HEIGHT = 11;
    private static final int ARROW_X = 3;
    private static final int ARROW_Y = 2;
    private static final int ARROW_WIDTH = 3;
    private static final int ARROW_HEIGHT = 6;
    private static final int TEXT_X = 10;
    private static final int ROOM_RIGHT = 4;

    private final Component spoken;

    /**
     * Makes a link with no place.
     *
     * @param text the name of the list, such as "Species"
     * @param spoken what the screen reader says, such as "Back to the species list"
     * @param onPress brings the list back
     */
    BackLink(Component text, Component spoken, Runnable onPress) {
        super(text, TEXT_X, HEIGHT, onPress);
        this.spoken = spoken;
    }

    /**
     * Places the link on its card. Call it when the screen places its parts, on open and on resize.
     *
     * @param cardX the left edge of the card's panel in GUI pixels
     * @param cardY the top edge of the card's panel in GUI pixels
     * @param font the screen's font
     */
    void place(int cardX, int cardY, Font font) {
        int textWidth = font.width(getMessage());
        setRectangle(TEXT_X + textWidth + ROOM_RIGHT, HEIGHT, cardX + STEP, cardY + STEP);
        fit(textWidth, font);
    }

    /**
     * Draws the link.
     *
     * @param graphics the graphics of the frame
     * @param font the screen's font
     * @param artAlpha the alpha of the arrow, 0 to 1; the text keeps its full alpha
     */
    void extract(GuiGraphicsExtractor graphics, Font font, float artAlpha) {
        extractLabel(graphics, font, SequencerWidgetLooks.HIGHLIGHT);
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED,
                SequencerSprites.BACK_ARROW,
                getX() + ARROW_X,
                getY() + ARROW_Y,
                ARROW_WIDTH,
                ARROW_HEIGHT,
                ARGB.white(artAlpha));
    }

    /**
     * Returns false after a click, which put the list in the place of the link: it has the focus.
     */
    @Override
    public boolean shouldTakeFocusAfterInteraction() {
        return isActive();
    }

    @Override
    protected MutableComponent createNarrationMessage() {
        return wrapDefaultNarrationMessage(this.spoken);
    }
}
