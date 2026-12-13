package net.dumbcode.projectnublar.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.gui.widget.BrightnessStrip;
import net.dumbcode.projectnublar.gui.widget.ColourWheel;
import net.minecraft.client.gui.narration.ScreenNarrationCollector;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

/**
 * The colour wheel of the colour window and its brightness strip, in the sizes of picture C5 B: an
 * 82 px disc and a 3 x 82 strip. The hue turns as the wheel sprite draws it: red to the right,
 * yellow above it, counter-clockwise.
 */
class ColourWheelTest {
    private static final int X = 9;
    private static final int Y = 40;
    private static final int SIZE = 82;
    private static final double CENTRE_X = X + SIZE / 2.0;
    private static final double CENTRE_Y = Y + SIZE / 2.0;
    private static final double CLOSE = 1.0e-9;
    private static final int GLFW_KEY_UP = 265;
    private static final int GLFW_KEY_DOWN = 264;

    private final List<double[]> picks = new ArrayList<>();

    private ColourWheel wheel() {
        ColourWheel wheel =
                new ColourWheel(
                        new ColourWheel.Look(id("wheel"), id("shade"), id("blip"), id("blip_on")),
                        new ColourWheel.Texts(
                                Component.literal("Colour"),
                                Component.literal("Hue"),
                                Component.literal("Saturation"),
                                Component.literal("Click or drag on the wheel")),
                        (hue, saturation) -> picks.add(new double[] {hue, saturation}),
                        () -> {});
        wheel.setRectangle(SIZE, SIZE, X, Y);
        return wheel;
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("projectnublar", "test/" + path);
    }

    private static MouseButtonEvent mouse(double x, double y) {
        return new MouseButtonEvent(x, y, new MouseButtonInfo(0, 0));
    }

    @Test
    void theCentreGivesNoSaturationAndTheEdgeFull() {
        ColourWheel wheel = wheel();

        assertEquals(0, wheel.saturationAt(CENTRE_X, CENTRE_Y), CLOSE);
        assertEquals(1, wheel.saturationAt(X + SIZE, CENTRE_Y), CLOSE);
        assertEquals(0.5, wheel.saturationAt(CENTRE_X, CENTRE_Y - SIZE / 4.0), CLOSE);
    }

    @Test
    void theHueTurnsCounterClockwiseFromRedOnTheRight() {
        ColourWheel wheel = wheel();

        assertEquals(0, wheel.hueAt(CENTRE_X + 20, CENTRE_Y), CLOSE);
        assertEquals(0.25, wheel.hueAt(CENTRE_X, CENTRE_Y - 20), CLOSE);
        assertEquals(0.5, wheel.hueAt(CENTRE_X - 20, CENTRE_Y), CLOSE);
        assertEquals(0.75, wheel.hueAt(CENTRE_X, CENTRE_Y + 20), CLOSE);
    }

    @Test
    void aClickOutsideTheDiscGivesNothing() {
        ColourWheel wheel = wheel();

        assertFalse(wheel.isInDisc(X + 2, Y + 2), "a corner of the box is outside the disc");
        wheel.onClick(mouse(X + 2, Y + 2), false);

        assertEquals(List.of(), picks);
    }

    @Test
    void aClickInsideTheDiscGivesItsHueAndSaturation() {
        ColourWheel wheel = wheel();

        wheel.onClick(mouse(CENTRE_X, CENTRE_Y - SIZE / 4.0), false);

        assertEquals(1, picks.size());
        assertEquals(0.25, picks.get(0)[0], CLOSE);
        assertEquals(0.5, picks.get(0)[1], CLOSE);
        assertEquals(0.25, wheel.hue(), CLOSE);
        assertEquals(0.5, wheel.saturation(), CLOSE);
    }

    @Test
    void aDragThatLeavesTheDiscStaysOnItsEdge() {
        ColourWheel wheel = wheel();

        wheel.onClick(mouse(CENTRE_X, CENTRE_Y), false);
        wheel.mouseDragged(mouse(CENTRE_X + SIZE, CENTRE_Y), 0, 0);

        assertEquals(1, wheel.saturation(), CLOSE);
        assertEquals(0, wheel.hue(), CLOSE);
    }

    @Test
    void theBlipOfAColourGivesTheColourBack() {
        ColourWheel wheel = wheel();
        for (double hue = 0; hue < 1; hue += 0.125) {
            for (double saturation = 0.1; saturation <= 1; saturation += 0.3) {
                wheel.setColour(hue, saturation);

                double blipX = wheel.blipCentreX();
                double blipY = wheel.blipCentreY();
                assertEquals(hue, wheel.hueAt(blipX, blipY), 1.0e-6);
                assertEquals(saturation, wheel.saturationAt(blipX, blipY), 1.0e-6);
            }
        }
        wheel.setColour(0, 1);
        assertEquals(X + SIZE, wheel.blipCentreX(), CLOSE);
        assertEquals(CENTRE_Y, wheel.blipCentreY(), CLOSE);
    }

    @Test
    void theHitTestFollowsTheWheelWhenItMoves() {
        ColourWheel wheel = wheel();

        wheel.setX(200);

        assertFalse(wheel.isInDisc(CENTRE_X, CENTRE_Y));
        assertTrue(wheel.isInDisc(200 + SIZE / 2.0, CENTRE_Y));
        assertEquals(0, wheel.saturationAt(200 + SIZE / 2.0, CENTRE_Y), CLOSE);
    }

    @Test
    void theBrightnessStripGivesFullAtTheTopAndNoneAtTheBottom() {
        List<Double> values = new ArrayList<>();
        BrightnessStrip strip =
                new BrightnessStrip(
                        new BrightnessStrip.Look(id("strip"), id("marker"), id("marker_on")),
                        Component.literal("Brightness"),
                        values::add,
                        () -> {});
        strip.setRectangle(3, SIZE, 97, Y);

        assertEquals(1, strip.brightnessAt(Y), CLOSE);
        assertEquals(0, strip.brightnessAt(Y + SIZE), CLOSE);
        assertEquals(0.25, strip.brightnessAt(Y + SIZE * 0.75), CLOSE);
        assertEquals(1, strip.brightnessAt(Y - 30), CLOSE);

        strip.onClick(mouse(98, Y + SIZE / 2.0), false);
        assertEquals(List.of(0.5), values);
        assertEquals(Y + SIZE / 2.0, strip.markerCentreY(), CLOSE);
    }

    @Test
    void theNarrationReadsTheHueTheSaturationAndHowToUseTheWheel() {
        ColourWheel wheel = wheel();
        wheel.setColour(0.25, 0.5);
        String first = narration(wheel);

        wheel.onClick(mouse(CENTRE_X - SIZE / 4.0, CENTRE_Y), false);
        String second = narration(wheel);

        assertTrue(first.contains("Hue") && first.contains("25"), first);
        assertTrue(first.contains("Saturation") && first.contains("50"), first);
        assertTrue(first.contains("Click or drag on the wheel"), first);
        assertTrue(second.contains("Hue") && second.contains("50"), second);
        assertFalse(second.contains("25"), second);
    }

    private static String narration(ColourWheel wheel) {
        ScreenNarrationCollector collector = new ScreenNarrationCollector();
        collector.update(wheel::updateNarration);
        return collector.collectNarrationText(false);
    }

    @Test
    void theBrightnessStripFollowsADragAndSendsOneRelease() {
        List<Double> values = new ArrayList<>();
        List<String> releases = new ArrayList<>();
        BrightnessStrip strip = strip(values, releases);

        strip.onClick(mouse(98, Y), false);
        strip.mouseDragged(mouse(98, Y + SIZE * 0.25), 0, 0);
        strip.mouseDragged(mouse(98, Y + SIZE * 2.0), 0, 0);
        strip.onRelease(mouse(98, Y + SIZE * 2.0));

        assertEquals(List.of(0.75, 0.0), values, "the top gives no change: it starts at 1");
        assertEquals(List.of("release"), releases);
        assertEquals(0, strip.brightness(), CLOSE);
    }

    @Test
    void anArrowKeyAtALimitOfTheStripSendsNothing() {
        List<Double> values = new ArrayList<>();
        List<String> releases = new ArrayList<>();
        BrightnessStrip strip = strip(values, releases);
        strip.keyPressed(new KeyEvent(GLFW_KEY_UP, 0, 0));

        strip.setBrightness(0);
        strip.keyPressed(new KeyEvent(GLFW_KEY_DOWN, 0, 0));

        assertEquals(List.of(), values);
        assertEquals(List.of(), releases);
    }

    private static BrightnessStrip strip(List<Double> values, List<String> releases) {
        BrightnessStrip strip =
                new BrightnessStrip(
                        new BrightnessStrip.Look(id("strip"), id("marker"), id("marker_on")),
                        Component.literal("Brightness"),
                        values::add,
                        () -> releases.add("release"));
        strip.setRectangle(3, SIZE, 97, Y);
        return strip;
    }
}
