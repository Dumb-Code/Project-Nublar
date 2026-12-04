package net.dumbcode.projectnublar.client.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.dumbcode.projectnublar.TestBootstrap;
import net.minecraft.util.ARGB;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The glow layer's brightness rule: the glow pass draws the mask in white with the brightness as
 * its alpha, so a machine package can make its glow pulse, and draws nothing at 0.
 */
class MachineGlowTest {
    /** White, the colour of every glow pixel's multiplier. */
    private static final int WHITE_RGB = 0xFFFFFF;

    /** A pulse value between the full and the faintest glow, as a pulsing machine gives. */
    private static final float PULSE_BRIGHTNESS = 0.6F;

    /** 0.6 of 255, rounded down as {@code ARGB.as8BitChannel} rounds. */
    private static final int PULSE_ALPHA = 153;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    /** The default brightness, a steady glow, draws the mask as it is: opaque white. */
    @Test
    void theSteadyGlowDrawsTheMaskAsItIs() {
        assertEquals(0xFFFFFFFF, MachineRenderer.glowColour(MachineRenderer.STEADY_GLOW));
    }

    /** A lower brightness from a machine package fades the mask over the texture. */
    @Test
    void aLowerBrightnessFadesTheMask() {
        int colour = MachineRenderer.glowColour(PULSE_BRIGHTNESS);

        assertEquals(PULSE_ALPHA, ARGB.alpha(colour));
        assertEquals(WHITE_RGB, colour & WHITE_RGB);
    }

    /** No brightness, or a value that is not a number, draws no glow pass at all. */
    @Test
    void noBrightnessDrawsNothing() {
        assertEquals(0, MachineRenderer.glowColour(0.0F));
        assertEquals(0, MachineRenderer.glowColour(-1.0F));
        assertEquals(0, MachineRenderer.glowColour(Float.NaN));
    }

    /** A brightness above full draws the full glow, never more. */
    @Test
    void aBrightnessAboveFullDrawsTheFullGlow() {
        assertEquals(0xFFFFFFFF, MachineRenderer.glowColour(2.0F));
    }
}
