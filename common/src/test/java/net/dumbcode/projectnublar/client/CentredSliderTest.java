package net.dumbcode.projectnublar.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.gui.motion.MotionSettings;
import net.dumbcode.projectnublar.gui.widget.CentredSlider;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * The gene slider of the gene control, in the size of the approved mock-up: 100 px wide, centred on
 * 0, with a range of ±22 %.
 */
class CentredSliderTest {
    private static final int X = 237;
    private static final int WIDTH = 100;
    private static final int MIDDLE = X + WIDTH / 2;
    private static final int GLFW_KEY_RIGHT = 262;
    private static final int GLFW_KEY_LEFT = 263;

    private final List<Integer> changes = new ArrayList<>();
    private final List<Integer> releases = new ArrayList<>();

    @AfterEach
    void fullMotion() {
        MotionSettings.setSource(MotionSettings.DEFAULTS);
    }

    private CentredSlider slider(int range) {
        CentredSlider slider =
                new CentredSlider(
                        look(), Component.literal("Immunity"), changes::add, releases::add);
        slider.setRectangle(WIDTH, CentredSlider.HEIGHT, X, 70);
        slider.setRange(range);
        return slider;
    }

    private static CentredSlider.Look look() {
        return new CentredSlider.Look(
                id("track"),
                id("mark"),
                id("fill"),
                id("handle"),
                0xFF8FB3D1,
                0xFF6EE36E,
                0xFF3FE0A0,
                0xFFE08080);
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("projectnublar", "test/" + path);
    }

    private static MouseButtonEvent mouse(double x) {
        return new MouseButtonEvent(x, 75, new MouseButtonInfo(0, 0));
    }

    @Test
    void theCentreGivesZeroAndEachHalfItsShareOfTheRange() {
        CentredSlider slider = slider(22);

        assertEquals(0, slider.valueAt(MIDDLE));
        assertEquals(11, slider.valueAt(MIDDLE + WIDTH / 4.0));
        assertEquals(-11, slider.valueAt(MIDDLE - WIDTH / 4.0));
    }

    @Test
    void theValueStopsAtPlusAndMinusTheRange() {
        CentredSlider slider = slider(22);

        assertEquals(22, slider.valueAt(X + WIDTH + 50));
        assertEquals(-22, slider.valueAt(X - 50));

        slider.setValue(40);
        assertEquals(22, slider.value());
        slider.setRange(10);
        assertEquals(10, slider.value(), "a smaller range pulls the value in");
    }

    @Test
    void aRangeOfZeroIsALockedSliderThatNeverMoves() {
        CentredSlider slider = slider(0);

        assertTrue(slider.isLocked());
        slider.onClick(mouse(X + WIDTH), false);
        slider.mouseDragged(mouse(X), 0, 0);
        slider.keyPressed(new KeyEvent(GLFW_KEY_RIGHT, 0, 0));
        slider.onRelease(mouse(X));

        assertEquals(0, slider.value());
        assertEquals(List.of(), changes);
        assertEquals(List.of(), releases);
    }

    @Test
    void oneKeyStepIsOnePercent() {
        CentredSlider slider = slider(22);

        slider.keyPressed(new KeyEvent(GLFW_KEY_RIGHT, 0, 0));
        assertEquals(1, slider.value());
        slider.keyPressed(new KeyEvent(GLFW_KEY_LEFT, 0, 0));
        slider.keyPressed(new KeyEvent(GLFW_KEY_LEFT, 0, 0));

        assertEquals(-1, slider.value());
        assertEquals(List.of(1, 0, -1), releases, "each key step is sent");
        assertFalse(slider.isLocked());
    }

    @Test
    void anArrowKeyAtALimitSendsNothing() {
        CentredSlider slider = slider(22);
        slider.setValue(22);
        slider.keyPressed(new KeyEvent(GLFW_KEY_RIGHT, 0, 0));

        slider.setValue(-22);
        slider.keyPressed(new KeyEvent(GLFW_KEY_LEFT, 0, 0));

        assertEquals(-22, slider.value());
        assertEquals(List.of(), changes);
        assertEquals(List.of(), releases);
    }

    @Test
    void anOddWidthReachesTheWholeRangeAtBothEnds() {
        CentredSlider slider = slider(100);
        slider.setRectangle(WIDTH + 1, CentredSlider.HEIGHT, X, 70);

        assertEquals(-100, slider.valueAt(X));
        assertEquals(0, slider.valueAt(X + WIDTH / 2));
        assertEquals(100, slider.valueAt(X + WIDTH));
        assertEquals(-50, slider.valueAt(X + WIDTH / 4));
        assertEquals(50, slider.valueAt(X + 3 * WIDTH / 4));
    }

    @Test
    void theRangeTextsAreSignedAndALockedSliderShowsNone() {
        CentredSlider slider = slider(22);

        assertEquals("-22%", slider.lowRangeText().getString());
        assertEquals("+22%", slider.highRangeText().getString());

        slider.setRange(0);
        assertEquals("", slider.lowRangeText().getString());
        assertEquals("", slider.highRangeText().getString());
    }

    @Test
    void theHandleGetsThinnerWhileItIsDraggedAndBackAfter() {
        CentredSlider slider = slider(22);
        slider.step(1);
        int resting = slider.handleWidth();

        slider.onClick(mouse(MIDDLE + 10), false);
        slider.step(1);
        int dragged = slider.handleWidth();
        slider.onRelease(mouse(MIDDLE + 10));
        slider.step(1);

        assertEquals(3, resting);
        assertEquals(1, dragged);
        assertEquals(resting, slider.handleWidth());
        assertEquals(List.of(slider.value()), releases);
    }

    @Test
    void withReducedMotionTheHandleChangesAtOnce() {
        MotionSettings.setSource(
                new MotionSettings.Fixed(true, MotionSettings.DEFAULTS.contrast()));
        CentredSlider slider = slider(22);

        slider.onClick(mouse(MIDDLE), false);

        assertEquals(1, slider.handleWidth());
    }
}
