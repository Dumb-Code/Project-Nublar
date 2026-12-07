package net.dumbcode.projectnublar.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import net.dumbcode.projectnublar.gui.motion.Easing;
import net.dumbcode.projectnublar.gui.motion.MotionSettings;
import net.dumbcode.projectnublar.gui.widget.NextInputGlow;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * The opacity of the glow on the input needed next: 30 % to 65 % and back in one pulse, on a sprite
 * with any baked opacity.
 */
class NextInputGlowTest {
    private static final double TOLERANCE = 1.0e-9;
    private static final Identifier SPRITE =
            Identifier.fromNamespaceAndPath("projectnublar", "test/glow");

    @AfterEach
    void fullMotion() {
        MotionSettings.setSource(MotionSettings.DEFAULTS);
    }

    @Test
    void theGlowPulsesBetweenThirtyAndSixtyFivePercent() {
        double period = Easing.GLOW_PULSE_SECONDS;

        assertEquals(0.30, NextInputGlow.opacityAt(0), TOLERANCE);
        assertEquals(0.65, NextInputGlow.opacityAt(period / 2), TOLERANCE);
        assertEquals(0.30, NextInputGlow.opacityAt(period), TOLERANCE);
    }

    @Test
    void reducedMotionHoldsTheMiddleOfThePulse() {
        MotionSettings.setSource(
                new MotionSettings.Fixed(true, MotionSettings.DEFAULTS.contrast()));

        assertEquals(0.475, NextInputGlow.opacityAt(0), TOLERANCE);
        assertEquals(0.475, NextInputGlow.opacityAt(0.7), TOLERANCE);
    }

    @Test
    void aSpriteWithABakedOpacityGivesTheSameGlow() {
        NextInputGlow.Look peakFrame =
                new NextInputGlow.Look(SPRITE, 12, NextInputGlow.PEAK_OPACITY);
        NextInputGlow.Look fullAlpha = new NextInputGlow.Look(SPRITE, 4, 1);

        assertEquals(1, peakFrame.alphaFor(0.65), TOLERANCE, "the sprite is the peak frame");
        assertEquals(0.30, 0.65 * peakFrame.alphaFor(0.30), TOLERANCE);
        assertEquals(0.65, fullAlpha.alphaFor(0.65), TOLERANCE, "nothing is baked in");
    }

    @Test
    void aBadLookIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> new NextInputGlow.Look(SPRITE, -1, 1));
        assertThrows(
                IllegalArgumentException.class,
                () -> new NextInputGlow.Look(SPRITE, 4, 0.5),
                "too faint for the peak of the pulse");
        assertThrows(IllegalArgumentException.class, () -> new NextInputGlow.Look(SPRITE, 4, 1.1));
    }
}
