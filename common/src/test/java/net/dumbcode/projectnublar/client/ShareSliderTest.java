package net.dumbcode.projectnublar.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.client.ColourSwatchTest.RecordedGraphics;
import net.dumbcode.projectnublar.gui.widget.ColourSwatch;
import net.dumbcode.projectnublar.gui.widget.ShareSlider;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The donor share slider of the Edit tab, in the size of the approved mock-up's donor row: 86 px
 * wide at x 12. The track is the scale from 0 to 100 %; the value stops at the row's maximum.
 */
class ShareSliderTest {
    private static final int X = 12;
    private static final int WIDTH = 86;
    private static final int BOTTOM = 60 + ShareSlider.HEIGHT;
    private static final int GLFW_KEY_RIGHT = 262;
    private static final int GLFW_KEY_LEFT = 263;

    /** The share whose fill is 12 px wide: the handle's middle is at 14 px, less the gap of 2. */
    private static final int TWELVE_PIXEL_SHARE = 16;

    private static final ScreenRectangle TWELVE_PIXEL_FILL = new ScreenRectangle(X, 63, 12, 4);

    private final List<Integer> changes = new ArrayList<>();
    private final List<Integer> releases = new ArrayList<>();

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    private ShareSlider slider() {
        ShareSlider slider =
                new ShareSlider(look(), Component.literal("Turtle"), changes::add, releases::add);
        slider.setRectangle(WIDTH, ShareSlider.HEIGHT, X, 60);
        return slider;
    }

    private static ShareSlider.Look look() {
        return new ShareSlider.Look(id("track"), id("fill"), id("handle"), id("dot"));
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("projectnublar", "test/" + path);
    }

    private static MouseButtonEvent mouse(double x) {
        return mouse(x, 64);
    }

    private static MouseButtonEvent mouse(double x, double y) {
        return new MouseButtonEvent(x, y, new MouseButtonInfo(0, 0));
    }

    private List<ColourSwatchTest.Draw> fillOfTwelvePixels(ColourSwatch colours) {
        ShareSlider slider = slider();
        slider.setColours(colours);
        slider.setValue(TWELVE_PIXEL_SHARE);
        RecordedGraphics graphics = RecordedGraphics.create();
        slider.extractRenderState(graphics, 0, 0, 0);
        return graphics.drawsOf(look().fill());
    }

    @Test
    void theFillShowsTheGradientOfItsThreeColours() {
        ColourSwatch turtle = new ColourSwatch(0xFF4E9E40, 0xFF8FA84A, 0xFFC9BC86);

        ColourSwatchTest.assertGradient(fillOfTwelvePixels(turtle), turtle, TWELVE_PIXEL_FILL);
    }

    @Test
    void aFillOfOneColourIsOneDraw() {
        assertEquals(
                List.of(
                        new ColourSwatchTest.Draw(
                                look().fill(), TWELVE_PIXEL_FILL, TWELVE_PIXEL_FILL, 0xFFFFFFFF)),
                fillOfTwelvePixels(ColourSwatch.WHITE));
    }

    @Test
    void aMouseXGivesItsPercentOfTheTrack() {
        ShareSlider slider = slider();

        assertEquals(0, slider.valueAt(X));
        assertEquals(50, slider.valueAt(X + WIDTH / 2.0));
        assertEquals(100, slider.valueAt(X + WIDTH));
        assertEquals(0, slider.valueAt(X - 40), "left of the track");
    }

    @Test
    void theValueStopsAtItsMaximum() {
        ShareSlider slider = slider();
        slider.setMaximum(50);

        assertEquals(50, slider.valueAt(X + WIDTH));
        slider.onClick(mouse(X + WIDTH), false);
        assertEquals(50, slider.value());

        slider.setValue(80);
        assertEquals(50, slider.value(), "the page cannot set more than the maximum");

        slider.setMaximum(20);
        assertEquals(20, slider.value(), "a lower maximum pulls the value down");
    }

    @Test
    void theValueIsAWholePercentRoundedToTheNearest() {
        ShareSlider slider = slider();
        double onePercent = WIDTH / 100.0;

        assertEquals(1, slider.valueAt(X + 0.6 * onePercent));
        assertEquals(0, slider.valueAt(X + 0.4 * onePercent));
        assertEquals(33, slider.valueAt(X + 33.2 * onePercent));
    }

    @Test
    void aDragCallsOncePerNewValueAndOnceOnRelease() {
        ShareSlider slider = slider();

        slider.onClick(mouse(X + 10 * WIDTH / 100.0), false);
        slider.mouseDragged(mouse(X + 10 * WIDTH / 100.0), 0, 0);
        slider.mouseDragged(mouse(X + 20 * WIDTH / 100.0), 0, 0);
        slider.onRelease(mouse(X + 20 * WIDTH / 100.0));

        assertEquals(List.of(10, 20), changes);
        assertEquals(List.of(20), releases);
    }

    @Test
    void theArrowKeysStepOnePercentAndSendEachStep() {
        ShareSlider slider = slider();
        slider.setValue(30);

        slider.keyPressed(new KeyEvent(GLFW_KEY_RIGHT, 0, 0));
        slider.keyPressed(new KeyEvent(GLFW_KEY_LEFT, 0, 0));
        slider.keyPressed(new KeyEvent(GLFW_KEY_LEFT, 0, 0));

        assertEquals(29, slider.value());
        assertEquals(List.of(31, 30, 29), changes);
        assertEquals(List.of(31, 30, 29), releases);
    }

    @Test
    void anArrowKeyAtALimitSendsNothing() {
        ShareSlider slider = slider();
        slider.keyPressed(new KeyEvent(GLFW_KEY_LEFT, 0, 0));

        slider.setMaximum(40);
        slider.setValue(40);
        slider.keyPressed(new KeyEvent(GLFW_KEY_RIGHT, 0, 0));

        assertEquals(40, slider.value());
        assertEquals(List.of(), changes);
        assertEquals(List.of(), releases);
    }

    @Test
    void theHandleFitsTheHeightOfTheTrack() {
        ShareSlider slider = slider();
        assertEquals(10, slider.handleHeight());
        slider.setRectangle(68, 7, X, 60);
        assertEquals(7, slider.handleHeight());
    }

    @Test
    void theSetValueOfThePageCallsNothing() {
        ShareSlider slider = slider();
        slider.setValue(40);

        assertEquals(40, slider.value());
        assertEquals(List.of(), changes);
    }

    /** The 2 px handle stands at its share of the track, its middle kept 2 px inside each end. */
    @Test
    void theHandleStandsAtItsShareInsideTheEnds() {
        assertEquals(1, ShareSlider.handleLeft(WIDTH, 0));
        assertEquals(42, ShareSlider.handleLeft(WIDTH, 50));
        assertEquals(WIDTH - 3, ShareSlider.handleLeft(WIDTH, 99));
        assertEquals(WIDTH - 3, ShareSlider.handleLeft(WIDTH, 100));
    }

    /**
     * A share that cannot move, such as the base's below the clone threshold, takes no click and no
     * key, so a click on it reaches the row under it (the lead's bug of 2026-12-13: the middle of
     * the base row was its slider). It still shows its value.
     */
    @Test
    void aSliderThatCannotMoveTakesNoClickAndNoKey() {
        ShareSlider slider = slider();
        slider.setValue(30);
        slider.setMovable(false);

        assertFalse(slider.isMouseOver(X + 10, 64), "a fixed slider is under the pointer");
        assertFalse(slider.mouseClicked(mouse(X + 10), false), "a fixed slider took the click");
        assertFalse(slider.keyPressed(new KeyEvent(GLFW_KEY_RIGHT, 0, 0)), "it took the key");
        assertEquals(30, slider.value());
        assertEquals(List.of(), changes);

        slider.setMovable(true);
        assertTrue(slider.isMouseOver(X + 10, 64), "a movable slider is not under the pointer");
    }

    /** A slider with the margin of a donor row: none above, 3 px below and past the ends. */
    private ShareSlider sliderWithMargin() {
        ShareSlider slider = slider();
        slider.setGrabMargin(0, 3, 3);
        return slider;
    }

    /** The lead's note on 0.0.33: the slider handles are hard to grab. */
    @Test
    void aDonorSliderIsGrabbedJustBelowItsTrackAndPastItsEnds() {
        ShareSlider slider = sliderWithMargin();

        assertTrue(slider.isMouseOver(X + 10, BOTTOM + 2), "just below");
        assertTrue(slider.isMouseOver(X - 3, 64), "past the left end");
        assertTrue(slider.isMouseOver(X + WIDTH + 2, 64), "past the right end");

        slider.onClick(mouse(X + WIDTH + 2), false);
        assertEquals(100, slider.value(), "a press past the end gives the end's value");
    }

    @Test
    void aSliderWithNoMarginKeepsItsHitBox() {
        ShareSlider slider = slider();

        assertTrue(slider.isMouseOver(X, 60));
        assertTrue(slider.isMouseOver(X + WIDTH - 1, BOTTOM - 1));
        assertFalse(slider.isMouseOver(X + 10, 59), "above");
        assertFalse(slider.isMouseOver(X + 10, BOTTOM), "below");
        assertFalse(slider.isMouseOver(X - 1, 64), "left");
        assertFalse(slider.isMouseOver(X + WIDTH, 64), "right");
    }

    /** The line above the slider is the row's name: its click opens the animal picker. */
    @Test
    void aPressPastTheMarginDoesNothing() {
        ShareSlider slider = sliderWithMargin();
        assertTrue(slider.isMouseOver(X + 10, BOTTOM + 2), "the margin is not set");

        for (MouseButtonEvent press :
                List.of(
                        mouse(X + 10, 59),
                        mouse(X + 10, BOTTOM + 3),
                        mouse(X - 4, 64),
                        mouse(X + WIDTH + 3, 64))) {
            assertFalse(slider.mouseClicked(press, false), "took the press at " + press);
        }
        assertEquals(List.of(), changes);
    }

    @Test
    void aSliderThatCannotMoveIsNotGrabbedInItsMargin() {
        ShareSlider slider = sliderWithMargin();
        assertTrue(slider.isMouseOver(X + 10, BOTTOM + 2), "the margin is not set");

        slider.setMovable(false);
        assertFalse(slider.isMouseOver(X + 10, BOTTOM + 2), "a fixed slider");

        slider.setMovable(true);
        slider.visible = false;
        assertFalse(slider.isMouseOver(X + 10, BOTTOM + 2), "a hidden slider");
    }
}
