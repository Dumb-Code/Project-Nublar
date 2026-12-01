package net.dumbcode.projectnublar.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.function.ToIntFunction;
import net.dumbcode.projectnublar.gui.TextFit;
import org.junit.jupiter.api.Test;

/**
 * Text fit (D353): a label that does not fit its box ends in "…" and still fits, and a font pack
 * that draws text a quarter wider cuts a label earlier. The width functions stand for the vanilla
 * font (6 px a character) and a font 25 % wider.
 */
class TextFitTest {

    private static final String ELLIPSIS = "…";
    private static final ToIntFunction<String> WIDTH = s -> s.length() * 6;
    private static final ToIntFunction<String> WIDE = s -> s.length() * 6 * 5 / 4;

    @Test
    void shortTextIsUnchanged() {
        assertEquals("Idle", TextFit.fit("Idle", 100, WIDTH));
        assertFalse(TextFit.isCut("Idle", 100, WIDTH));
    }

    @Test
    void longTextEndsInAnEllipsisAndFits() {
        String text = "Tyrannosaurus Rex is working";
        for (int maxWidth = 20; maxWidth <= 200; maxWidth++) {
            String fitted = TextFit.fit(text, maxWidth, WIDTH);
            assertTrue(WIDTH.applyAsInt(fitted) <= maxWidth,
                    "\"" + fitted + "\" is wider than " + maxWidth);
            if (TextFit.isCut(text, maxWidth, WIDTH)) {
                assertTrue(fitted.endsWith(ELLIPSIS), "\"" + fitted + "\" has no ellipsis");
                assertTrue(text.startsWith(fitted.substring(0, fitted.length() - 1).strip()),
                        "\"" + fitted + "\" is not a cut of the text");
            } else {
                assertEquals(text, fitted);
            }
        }
    }

    @Test
    void aWiderFontCutsEarlier() {
        String text = "No plant matter";
        assertEquals(text, TextFit.fit(text, 100, WIDTH));
        assertFalse(TextFit.isCut(text, 100, WIDTH));

        String wide = TextFit.fit(text, 100, WIDE);
        assertTrue(TextFit.isCut(text, 100, WIDE));
        assertTrue(wide.endsWith(ELLIPSIS));
        assertTrue(WIDE.applyAsInt(wide) <= 100);
        assertTrue(wide.length() < text.length());
    }

    @Test
    void roomForAddsAQuarter() {
        assertEquals(125, TextFit.roomFor(100));
    }

    @Test
    void aWidthBelowTheEllipsisGivesTheEllipsis() {
        assertEquals(ELLIPSIS, TextFit.fit("Output full", 3, WIDTH));
        assertEquals(ELLIPSIS, TextFit.fit("Output full", 0, WIDTH));
    }
}
