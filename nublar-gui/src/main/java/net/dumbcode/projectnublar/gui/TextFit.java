package net.dumbcode.projectnublar.gui;

import java.util.Objects;
import java.util.function.ToIntFunction;

/**
 * Text fit for screen labels (D353). A font pack can draw text about a quarter wider than the
 * vanilla font. A label box therefore leaves a quarter of spare room where the layout has space
 * ({@link #roomFor}), and a label that still does not fit its box is cut and ends in "…"
 * ({@link #fit}); the screen shows the full text in a tooltip.
 * <p>
 * Every method takes the width function of the font that draws the text, so the rules run in
 * unit tests without a game. Stateless and thread-safe.
 */
public final class TextFit {
    /** The mark at the end of a cut text. */
    public static final String ELLIPSIS = "…";

    private TextFit() {
        throw new AssertionError("No instances");
    }

    /**
     * Fits a text into a width. A text that fits comes back unchanged. A text that does not fit
     * comes back as its longest start that fits together with "…", without the spaces at the end
     * of that start. When not even "…" fits, the result is "…" alone, so a cut stays visible.
     * <p>
     * A text that fits allocates nothing; a cut text makes a few strings.
     *
     * @param text     the full text
     * @param maxWidth the width of the box in GUI pixels
     * @param width    the width in GUI pixels of a text in the font that draws it
     * @return the text, or its cut form that ends in "…"
     * @throws NullPointerException if {@code text} or {@code width} is null
     */
    public static String fit(String text, int maxWidth, ToIntFunction<String> width) {
        Objects.requireNonNull(text, "text");
        Objects.requireNonNull(width, "width");
        if (width.applyAsInt(text) <= maxWidth) {
            return text;
        }
        // The widths grow with the length, so search for the longest start that fits.
        int fits = 0;
        int tooLong = text.length();
        while (tooLong - fits > 1) {
            int middle = (fits + tooLong) >>> 1;
            if (width.applyAsInt(cut(text, middle)) <= maxWidth) {
                fits = middle;
            } else {
                tooLong = middle;
            }
        }
        return cut(text, fits);
    }

    /**
     * Returns true when a text is wider than its box, so {@link #fit} cuts it.
     *
     * @param text     the full text
     * @param maxWidth the width of the box in GUI pixels
     * @param width    the width in GUI pixels of a text in the font that draws it
     * @return true when the text does not fit
     * @throws NullPointerException if {@code text} or {@code width} is null
     */
    public static boolean isCut(String text, int maxWidth, ToIntFunction<String> width) {
        Objects.requireNonNull(text, "text");
        return width.applyAsInt(text) > maxWidth;
    }

    /**
     * Returns the width of a label box for a text that the vanilla font draws in
     * {@code vanillaWidth} pixels: a quarter more, the room that a wide font pack needs.
     *
     * @param vanillaWidth the text's width in the vanilla font, in GUI pixels
     * @return {@code vanillaWidth * 5 / 4}
     */
    public static int roomFor(int vanillaWidth) {
        return vanillaWidth * 5 / 4;
    }

    /** Returns the first {@code length} characters of the text, trailing spaces off, and "…". */
    private static String cut(String text, int length) {
        int end = length;
        // Never split a character that takes two chars (a surrogate pair).
        if (end > 0 && Character.isHighSurrogate(text.charAt(end - 1))) {
            end--;
        }
        return text.substring(0, end).stripTrailing() + ELLIPSIS;
    }
}
