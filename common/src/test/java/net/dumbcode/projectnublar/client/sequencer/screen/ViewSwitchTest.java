package net.dumbcode.projectnublar.client.sequencer.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.gui.motion.ContrastLevel;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.ARGB;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The Basic and Advanced switch of the Edit page (D914, look B of {@code
 * docs/mockups/2026-12-17-basic-advanced-switch-look-b.png}): where the words and the cyan line
 * stand, and which colour each word has.
 */
class ViewSwitchTest {
    /** The width of "Basic" and "Advanced" in the vanilla font. */
    private static final int BASIC_WIDTH = 26;

    private static final int ADVANCED_WIDTH = 48;

    /** The room of the click box at each side of its text. */
    private static final int LABEL_ROOM = 3;

    private static final int LEFT = 40;
    private static final int TOP = 20;
    private static final String LONG_TEXT = "A translation that is far too long";

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void theLabelsSitAtTheTopLeftWithAdvancedRightOfBasic() {
        assertEquals(7, ViewSwitch.labelX(ViewSwitch.View.BASIC, BASIC_WIDTH));
        assertEquals(42, ViewSwitch.labelX(ViewSwitch.View.ADVANCED, BASIC_WIDTH));
    }

    @Test
    void theAdvancedLabelFitsInsideTheSwitch() {
        int room = ViewSwitch.advancedRoom(BASIC_WIDTH);
        assertTrue(room >= ADVANCED_WIDTH, "\"Advanced\" is cut at " + room + " px");
        assertTrue(
                ViewSwitch.labelX(ViewSwitch.View.ADVANCED, BASIC_WIDTH) + room
                        <= EditLayout.viewSwitch().right(),
                "the Advanced label passes the switch's right edge");
    }

    @Test
    void theUnderlineIsAsWideAsTheChosenWordAndUnderIt() {
        ViewSwitch wide = placed("Basic", "Advanced", false);
        assertEquals(new ScreenRectangle(LEFT + 7, TOP + 16, BASIC_WIDTH, 2), wide.underlineBox());
        wide.snapTo(ViewSwitch.View.ADVANCED);
        assertEquals(
                new ScreenRectangle(LEFT + 42, TOP + 16, ADVANCED_WIDTH, 2), wide.underlineBox());

        ViewSwitch narrow = placed("Basic", "Advanced", true);
        assertEquals(
                new ScreenRectangle(LEFT + 132, TOP + 31, BASIC_WIDTH, 2), narrow.underlineBox());
        narrow.snapTo(ViewSwitch.View.ADVANCED);
        assertEquals(
                new ScreenRectangle(LEFT + 167, TOP + 31, ADVANCED_WIDTH, 2),
                narrow.underlineBox());
        assertTrue(
                narrow.underlineBox().bottom() <= TOP + EditLayout.forFrame(true).preview.top(),
                "the line runs into the preview");
    }

    @Test
    void aClickMovesTheUnderlineToTheOtherWord() {
        ViewSwitch views = placed("Basic", "Advanced", false);
        ScreenRectangle start = views.underlineBox();

        click(advanced(views));

        assertEquals(ViewSwitch.View.ADVANCED, views.view());
        assertEquals(start, views.underlineBox(), "the line jumps");
        views.step(0.05);
        int sliding = views.underlineBox().left();
        assertTrue(sliding > start.left(), "the line does not slide: x " + sliding);
        views.step(Double.POSITIVE_INFINITY);
        assertEquals(textBox(advanced(views)).left(), views.underlineBox().left());
        assertEquals(ADVANCED_WIDTH, views.underlineBox().width());

        click(basic(views));
        views.step(Double.POSITIVE_INFINITY);

        assertEquals(ViewSwitch.View.BASIC, views.view());
        assertEquals(start, views.underlineBox());
    }

    @Test
    void theOtherWordIsDarkerThanTheDimText() {
        ViewSwitch views = placed("Basic", "Advanced", false);
        for (ContrastLevel contrast : ContrastLevel.values()) {
            int dim = contrast.dimText();
            assertEquals(0xFFFFFFFF, views.wordColour(ViewSwitch.View.BASIC, dim));
            int other = views.wordColour(ViewSwitch.View.ADVANCED, dim);
            assertEquals(ARGB.scaleRGB(dim, 0.8F), other);
            assertTrue(ARGB.green(other) < ARGB.green(dim), "not darker at " + contrast);
        }

        int dim = ContrastLevel.STANDARD.dimText();
        advanced(views).setFocused(true);
        assertEquals(dim, views.wordColour(ViewSwitch.View.ADVANCED, dim), "focus does not show");
        views.snapTo(ViewSwitch.View.ADVANCED);
        assertEquals(0xFFFFFFFF, views.wordColour(ViewSwitch.View.ADVANCED, dim));
        assertEquals(ARGB.scaleRGB(dim, 0.8F), views.wordColour(ViewSwitch.View.BASIC, dim));
    }

    @Test
    void theClickBoxIs14PixelsHigh() {
        for (boolean narrow : new boolean[] {false, true}) {
            ViewSwitch views = placed("Basic", "Advanced", narrow);
            int top = TOP + (narrow ? 19 : 4);
            for (AbstractWidget label : views.widgets()) {
                assertEquals(14, label.getHeight());
                assertEquals(top, label.getY());
            }
            assertEquals(BASIC_WIDTH + 2 * LABEL_ROOM, basic(views).getWidth());
            assertEquals(ADVANCED_WIDTH + 2 * LABEL_ROOM, advanced(views).getWidth());
        }
    }

    @Test
    void noLabelCoversALetterOfTheOther() {
        for (boolean narrow : new boolean[] {false, true}) {
            for (String basicText : new String[] {"Basic", LONG_TEXT}) {
                for (String advancedText : new String[] {"Advanced", LONG_TEXT}) {
                    ViewSwitch views = placed(basicText, advancedText, narrow);
                    ScreenRectangle basic = textBox(basic(views));
                    ScreenRectangle advanced = textBox(advanced(views));
                    String texts = basicText + " / " + advancedText + ", narrow " + narrow;
                    assertEquals(9, advanced.left() - basic.right(), texts);
                    assertTrue(
                            basic(views).getRight() <= advanced(views).getX(),
                            "the click boxes meet: " + texts);
                }
            }
        }
    }

    @Test
    void noClickBoxRunsUnderATabOfTheFrame() {
        for (boolean narrow : new boolean[] {false, true}) {
            for (String text : new String[] {"Advanced", LONG_TEXT}) {
                ViewSwitch views = placed("Basic", text, narrow);
                for (int tab = 0; tab < SequencerFrameLayout.TAB_COUNT; tab++) {
                    ScreenRectangle tabBox =
                            new ScreenRectangle(
                                    LEFT + SequencerFrameLayout.tabHitX(tab, narrow),
                                    TOP + SequencerFrameLayout.TAB_HIT_TOP,
                                    SequencerFrameLayout.TAB_HIT_WIDTH,
                                    SequencerFrameLayout.TAB_HIT_HEIGHT);
                    String place = text + ", tab " + tab + ", narrow " + narrow;
                    assertFalse(basic(views).getRectangle().overlaps(tabBox), "Basic, " + place);
                    assertFalse(advanced(views).getRectangle().overlaps(tabBox), place);
                }
            }
        }
    }

    @Test
    void aWordUsesTheWholeRoomOfTheNarrowFrameBeforeItIsCut() {
        // 54 px: inside the 55 px beside the divider, and more than the trapezoid once left.
        ViewSwitch views = placed("Grundlage", "Advanced", true);
        AbstractWidget label = basic(views);

        assertEquals("Grundlage", ((TextButton) label).text().shown().getString());
        assertNull(views.tooltip(label.getX() + LABEL_ROOM, label.getY() + 5));
        assertEquals(54, views.underlineBox().width());
    }

    @Test
    void aLongTranslationIsCutAndShowsInTheTooltip() {
        for (boolean narrow : new boolean[] {false, true}) {
            ViewSwitch views = placed(LONG_TEXT, LONG_TEXT, narrow);
            ScreenRectangle strip = EditLayout.forFrame(narrow).labels;
            for (AbstractWidget label : views.widgets()) {
                String shown = ((TextButton) label).text().shown().getString();
                assertTrue(shown.endsWith("\u2026"), "not cut: " + shown);
                assertEquals(
                        Component.literal(LONG_TEXT),
                        views.tooltip(label.getX() + LABEL_ROOM, label.getY() + 5));
                assertTrue(label.getX() >= LEFT + strip.left(), "left of the strip");
                assertTrue(label.getRight() <= LEFT + strip.right(), "right of the strip");
            }
            ViewSwitch english = placed("Basic", "Advanced", narrow);
            AbstractWidget whole = advanced(english);
            assertNull(english.tooltip(whole.getX() + LABEL_ROOM, whole.getY() + 5));
        }
    }

    private static ViewSwitch placed(String basicText, String advancedText, boolean narrow) {
        ViewSwitch views = new ViewSwitch();
        basic(views).setMessage(Component.literal(basicText));
        advanced(views).setMessage(Component.literal(advancedText));
        views.place(LEFT, TOP, new WordFont(), EditLayout.forFrame(narrow));
        return views;
    }

    private static AbstractWidget basic(ViewSwitch views) {
        return views.widgets().getFirst();
    }

    private static AbstractWidget advanced(ViewSwitch views) {
        return views.widgets().getLast();
    }

    /** Returns the box of a label's text: its click box less the room at each side. */
    private static ScreenRectangle textBox(AbstractWidget label) {
        return new ScreenRectangle(
                label.getX() + LABEL_ROOM,
                label.getY(),
                label.getWidth() - 2 * LABEL_ROOM,
                label.getHeight());
    }

    private static void click(AbstractWidget label) {
        MouseButtonEvent press =
                new MouseButtonEvent(label.getX() + 5, label.getY() + 5, new MouseButtonInfo(0, 0));
        label.onClick(press, false);
    }

    /** The vanilla widths of the letters of "Basic" and "Advanced", without the game's glyphs. */
    private static final class WordFont extends Font {
        WordFont() {
            super(null);
        }

        @Override
        public int width(FormattedText text) {
            return width(text.getString());
        }

        @Override
        public int width(String text) {
            return text.chars().map(letter -> letter == 'i' ? 2 : 6).sum();
        }
    }
}
