package net.dumbcode.projectnublar.client.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.TestBootstrap;
import net.minecraft.util.ARGB;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The glow layer's rules: which machine glows and shows which texture, and the brightness rule (the
 * glow pass draws the mask in white with the brightness as its alpha, so a machine package can make
 * its glow pulse, and draws nothing at 0).
 */
class MachineGlowTest {
    private static final boolean HAS_MASK = true;
    private static final boolean NO_MASK = false;
    private static final boolean ASSEMBLED = true;
    private static final boolean UNFINISHED = false;
    private static final boolean POWERED = true;
    private static final boolean UNPOWERED = false;
    private static final boolean DARK = true;
    private static final boolean NOT_DARK = false;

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

    /** A finished machine with power that is not dark glows, when its look has a mask. */
    @Test
    void aFinishedPoweredMachineWithAMaskGlows() {
        assertTrue(MachineRenderer.glows(HAS_MASK, ASSEMBLED, POWERED, NOT_DARK));
    }

    /** No power, the dark state, a missing part or a look with no mask each turn the glow off. */
    @Test
    void noPowerDarkUnfinishedOrNoMaskGivesNoGlow() {
        assertFalse(MachineRenderer.glows(HAS_MASK, ASSEMBLED, UNPOWERED, NOT_DARK), "no power");
        assertFalse(MachineRenderer.glows(HAS_MASK, ASSEMBLED, POWERED, DARK), "dark");
        assertFalse(MachineRenderer.glows(HAS_MASK, UNFINISHED, POWERED, NOT_DARK), "unfinished");
        assertFalse(MachineRenderer.glows(NO_MASK, ASSEMBLED, POWERED, NOT_DARK), "no mask");
    }

    /**
     * The dark texture shows while the machine is dark and while a finished machine has no power,
     * as the unlit idle block model; a powered or an unfinished machine keeps its texture.
     */
    @Test
    void theDarkTextureShowsWhenDarkOrFinishedWithoutPower() {
        assertTrue(MachineRenderer.showsDarkTexture(ASSEMBLED, UNPOWERED, DARK), "dark");
        assertTrue(MachineRenderer.showsDarkTexture(ASSEMBLED, UNPOWERED, NOT_DARK), "no power");
        assertFalse(MachineRenderer.showsDarkTexture(ASSEMBLED, POWERED, NOT_DARK), "powered");
        assertFalse(
                MachineRenderer.showsDarkTexture(UNFINISHED, UNPOWERED, NOT_DARK), "unfinished");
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
