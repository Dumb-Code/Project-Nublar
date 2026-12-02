package net.dumbcode.projectnublar.gui;

import java.util.Arrays;
import java.util.Objects;
import java.util.function.ToIntFunction;
import net.minecraft.network.chat.FormattedText;

/**
 * Text fit for screen labels (D353). A font pack can draw text about a quarter wider than the
 * vanilla font. A label box therefore leaves a quarter of spare room where the layout has space
 * ({@link #roomFor}), and a label that still does not fit its box is cut and ends in "…"
 * ({@link #fit}); the screen shows the full text in a tooltip.
 * <p>
 * Every method takes the width function of the font that draws the text, so the rules run in
 * unit tests without a game. The static methods are stateless and thread-safe; a
 * {@link CutCache} keeps the cuts that a screen draws each frame.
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

    /**
     * The cut texts of one screen, so a label that does not fit is cut once and not each frame.
     * A cut is kept per text object and box width: a screen keeps its label texts, so the same
     * object comes back each frame. The cache holds {@link #SIZE} cuts and then writes over the
     * oldest one, so it never grows.
     * <p>
     * A text object that changes in place keeps its old cut until {@link #clear}. Call
     * {@link #clear} when the font can change, for example when the screen is laid out again
     * after a resource reload. Not thread-safe: use one cache on the client thread.
     */
    public static final class CutCache {
        /** The number of cuts that the cache holds: more than the cut labels of one screen. */
        public static final int SIZE = 8;

        private final ToIntFunction<String> width;
        private final FormattedText[] texts = new FormattedText[SIZE];
        private final int[] maxWidths = new int[SIZE];
        private final String[] cuts = new String[SIZE];
        private int next;

        /**
         * Makes an empty cache.
         *
         * @param width the width in GUI pixels of a text in the font that draws it
         * @throws NullPointerException if {@code width} is null
         */
        public CutCache(ToIntFunction<String> width) {
            this.width = Objects.requireNonNull(width, "width");
        }

        /**
         * Returns {@link TextFit#fit} of the text's plain string for the width. The first call
         * for a text object and a width makes the cut; the next calls return the same string
         * and allocate nothing.
         *
         * @param text     the full text; the cache compares it by identity
         * @param maxWidth the width of the box in GUI pixels
         * @return the text's plain string, or its cut form that ends in "…"
         * @throws NullPointerException if {@code text} is null
         */
        public String fit(FormattedText text, int maxWidth) {
            Objects.requireNonNull(text, "text");
            for (int i = 0; i < SIZE; i++) {
                if (this.texts[i] == text && this.maxWidths[i] == maxWidth) {
                    return this.cuts[i];
                }
            }
            String cut = TextFit.fit(text.getString(), maxWidth, this.width);
            this.texts[this.next] = text;
            this.maxWidths[this.next] = maxWidth;
            this.cuts[this.next] = cut;
            this.next = (this.next + 1) % SIZE;
            return cut;
        }

        /** Forgets all cuts, so the next {@link #fit} of each text cuts it again. */
        public void clear() {
            Arrays.fill(this.texts, null);
            Arrays.fill(this.cuts, null);
            this.next = 0;
        }
    }
}
