package net.dumbcode.projectnublar.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.ToIntFunction;
import net.dumbcode.projectnublar.gui.TextFit;
import net.minecraft.network.chat.FormattedText;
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

    /** A label that does not fit is drawn each frame: its cut is made once, then reused. */
    @Test
    void theCacheCutsATextOnceForItsWidth() {
        AtomicInteger measures = new AtomicInteger();
        TextFit.CutCache cache = new TextFit.CutCache(s -> {
            measures.incrementAndGet();
            return WIDTH.applyAsInt(s);
        });
        FormattedText text = FormattedText.of("No plant matter");

        String first = cache.fit(text, 60);
        int measuresAfterFirst = measures.get();
        String second = cache.fit(text, 60);

        assertEquals(TextFit.fit("No plant matter", 60, WIDTH), first);
        assertSame(first, second);
        assertEquals(measuresAfterFirst, measures.get(), "the second call measured again");
    }

    @Test
    void theCacheCutsAgainForAnotherWidthAndAfterAClear() {
        TextFit.CutCache cache = new TextFit.CutCache(WIDTH);
        FormattedText text = FormattedText.of("No plant matter");
        String wide = cache.fit(text, 60);

        assertNotEquals(wide, cache.fit(text, 40));
        cache.clear();
        String afterClear = cache.fit(text, 60);
        assertEquals(wide, afterClear);
        assertNotSame(wide, afterClear);
    }

    @Test
    void aFullCacheStillGivesTheRightCut() {
        TextFit.CutCache cache = new TextFit.CutCache(WIDTH);
        List<FormattedText> texts = new ArrayList<>();
        for (int i = 0; i <= TextFit.CutCache.SIZE; i++) {
            texts.add(FormattedText.of("Species missing number " + i));
        }
        for (FormattedText text : texts) {
            cache.fit(text, 50);
        }
        for (FormattedText text : texts) {
            assertEquals(TextFit.fit(text.getString(), 50, WIDTH), cache.fit(text, 50));
        }
    }
}
