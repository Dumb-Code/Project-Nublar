package net.dumbcode.projectnublar.client.sequencer.screen;

import net.dumbcode.projectnublar.gui.TextFit;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;

/**
 * A text that fits its box: the whole text, or its start with "…" (D353). Make it when the text or
 * the font changes, not in each frame. Immutable.
 *
 * @param full the whole text, for the pointer on a cut one
 * @param shown the text to draw
 * @param width the width of {@code shown} in GUI pixels
 * @param cut true when {@code shown} is only the start of {@code full}
 */
record FittedText(Component full, Component shown, int width, boolean cut) {
    /** No text. */
    static final FittedText EMPTY = new FittedText(Component.empty(), Component.empty(), 0, false);

    /**
     * Fits a text to a box.
     *
     * @param full the whole text
     * @param maxWidth the width of the box in GUI pixels
     * @param font the font that draws the text
     * @param bold true for a bold text
     */
    static FittedText of(Component full, int maxWidth, Font font, boolean bold) {
        Style style = Style.EMPTY.withBold(bold);
        String text = full.getString();
        String fitted =
                TextFit.fit(
                        text,
                        maxWidth,
                        part -> font.width(Component.literal(part).setStyle(style)));
        Component shown = Component.literal(fitted).setStyle(style);
        return new FittedText(full, shown, font.width(shown), !fitted.equals(text));
    }
}
