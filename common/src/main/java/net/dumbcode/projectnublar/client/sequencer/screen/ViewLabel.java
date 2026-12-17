package net.dumbcode.projectnublar.client.sequencer.screen;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

/**
 * The label of a view of the Sequence tab ({@link SequencePage}): a click or Enter on it shows the
 * view. Client thread only.
 */
final class ViewLabel extends TextButton {
    /** The click box has 4 px of room around the text. */
    private static final int BOX_Y = 19;

    private static final int BOX_ROOM = 4;

    /**
     * Makes a label with no place.
     *
     * @param key the language key of the view's name
     * @param onChoose shows the view
     */
    ViewLabel(String key, Runnable onChoose) {
        super(Component.translatable(key), BOX_ROOM, onChoose);
    }

    /** Puts the click box around a label that starts at a place. */
    void place(int textX, int pageTop, int textWidth, Font font) {
        setRectangle(textWidth + 2 * BOX_ROOM, HEIGHT, textX - BOX_ROOM, pageTop + BOX_Y);
        fit(textWidth, font);
    }

    /** Returns the left edge of the line under the label: 1 px left of the text. */
    int lineX() {
        return getX() + BOX_ROOM - 1;
    }

    /** Returns the width of the line under the label: 1 px wider than the text at each end. */
    int lineWidth() {
        return getWidth() - 2 * BOX_ROOM + 2;
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        output.add(
                NarratedElementType.TITLE, Component.translatable("gui.narrate.tab", getMessage()));
    }
}
