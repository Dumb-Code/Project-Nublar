package net.dumbcode.projectnublar.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.gui.motion.Easing;
import net.dumbcode.projectnublar.gui.motion.MotionSettings;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * The M3 easing curves, the tween and the pulse. The reference values come from a bisection solve
 * of each cubic Bézier curve.
 */
class EasingTest {

    private static final double TOLERANCE = 1.0e-5;

    @BeforeEach
    void fullMotion() {
        MotionSettings.setSource(MotionSettings.DEFAULTS);
    }

    @Test
    void theCurvesStartAtZeroEndAtOneAndStayInRange() {
        for (Easing curve : Easing.values()) {
            assertEquals(0, curve.apply(0), curve.name());
            assertEquals(1, curve.apply(1), curve.name());
            assertEquals(0, curve.apply(-0.5), curve.name());
            assertEquals(1, curve.apply(1.5), curve.name());
            assertEquals(0, curve.apply(Double.NaN), curve.name());
            double last = 0;
            for (int i = 0; i <= 1000; i++) {
                double value = curve.apply(i / 1000.0);
                assertTrue(value >= 0 && value <= 1, curve.name() + " at " + i);
                assertTrue(value >= last - 1.0e-9, curve.name() + " only rises, at " + i);
                last = value;
            }
        }
    }

    @Test
    void theCurvesHaveTheM3Shapes() {
        assertCurve(Easing.STANDARD, 0.60722, 0.877834, 0.97548);
        assertCurve(Easing.EMPHASIZED_DECELERATE, 0.83153, 0.950247, 0.990511);
        assertCurve(Easing.EMPHASIZED_ACCELERATE, 0.035343, 0.153998, 0.405586);
    }

    @Test
    void theDurationsHaveTheSpecValues() {
        assertEquals(0.24, Easing.TAB_CHANGE_SECONDS);
        assertEquals(0.18, Easing.VIEW_CHANGE_SECONDS);
        assertEquals(0.15, Easing.VALUE_CHANGE_SECONDS);
        assertEquals(0.3, Easing.POPUP_OUTLINE_IN_SECONDS);
        assertEquals(0.2, Easing.POPUP_OUTLINE_OUT_SECONDS);
        assertEquals(0.2, Easing.PANEL_SLIDE_SECONDS);
        assertEquals(0.22, Easing.NARROW_CARD_SECONDS);
        assertEquals(1.9, Easing.MESSAGE_STAY_SECONDS);
        assertEquals(2, Easing.GLOW_PULSE_SECONDS);
        assertEquals(20, Easing.RING_TURN_SECONDS);
    }

    @Test
    void aTweenRunsFromItsStartForItsDuration() {
        Easing.Tween tween = new Easing.Tween(10, 0.24, Easing.STANDARD);

        assertEquals(0, tween.progress(9));
        assertEquals(0, tween.progress(10));
        assertEquals(Easing.STANDARD.apply(0.5), tween.progress(10.12), TOLERANCE);
        assertEquals(1, tween.progress(10.24));
        assertEquals(1, tween.progress(100));
        assertFalse(tween.isDone(10.2));
        assertTrue(tween.isDone(10.24));
    }

    @Test
    void aTweenOfNoDurationIsDoneAtOnce() {
        Easing.Tween tween = new Easing.Tween(3, 0, Easing.STANDARD);

        assertEquals(1, tween.progress(3));
        assertTrue(tween.isDone(3));
    }

    @Test
    void aBadTweenIsRefused() {
        assertThrows(
                IllegalArgumentException.class, () -> new Easing.Tween(0, -1, Easing.STANDARD));
        assertThrows(
                IllegalArgumentException.class,
                () -> new Easing.Tween(0, Double.NaN, Easing.STANDARD));
        assertThrows(NullPointerException.class, () -> new Easing.Tween(0, 1, null));
    }

    @Test
    void aPulseGoesFromNoneToFullAndBackInItsPeriod() {
        double period = Easing.GLOW_PULSE_SECONDS;

        assertEquals(0, Easing.pulse(0, period), TOLERANCE);
        assertEquals(0.5, Easing.pulse(0.5, period), TOLERANCE);
        assertEquals(1, Easing.pulse(1, period), TOLERANCE);
        assertEquals(0, Easing.pulse(2, period), TOLERANCE);
        assertEquals(1, Easing.pulse(1001, period), TOLERANCE);
        assertThrows(IllegalArgumentException.class, () -> Easing.pulse(1, 0));
    }

    private static void assertCurve(
            Easing curve, double quarter, double half, double threeQuarters) {
        assertEquals(quarter, curve.apply(0.25), TOLERANCE, curve.name());
        assertEquals(half, curve.apply(0.5), TOLERANCE, curve.name());
        assertEquals(threeQuarters, curve.apply(0.75), TOLERANCE, curve.name());
    }
}
