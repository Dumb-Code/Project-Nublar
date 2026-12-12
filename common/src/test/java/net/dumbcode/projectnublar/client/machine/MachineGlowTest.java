package net.dumbcode.projectnublar.client.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.TestBootstrap;
import net.minecraft.resources.Identifier;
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
        assertTrue(glowsWithoutScreens(HAS_MASK, ASSEMBLED, POWERED, NOT_DARK));
    }

    /** No power, the dark state, a missing part or a look with no mask each turn the glow off. */
    @Test
    void noPowerDarkUnfinishedOrNoMaskGivesNoGlow() {
        assertFalse(glowsWithoutScreens(HAS_MASK, ASSEMBLED, UNPOWERED, NOT_DARK), "no power");
        assertFalse(glowsWithoutScreens(HAS_MASK, ASSEMBLED, POWERED, DARK), "dark");
        assertFalse(glowsWithoutScreens(HAS_MASK, UNFINISHED, POWERED, NOT_DARK), "unfinished");
        assertFalse(glowsWithoutScreens(NO_MASK, ASSEMBLED, POWERED, NOT_DARK), "no mask");
    }

    private static boolean glowsWithoutScreens(
            boolean hasMask, boolean assembled, boolean powered, boolean dark) {
        return MachineRenderer.glows(
                hasMask, assembled, MachineRenderer.housingLight(assembled, powered, dark, null));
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

    @Test
    void theGlowFadesOverUnlitLightsUntilTheFrameIsFullyDark() {
        Identifier painted = Identifier.parse("test:painted");
        Identifier dark = Identifier.parse("test:dark");
        Identifier lightsOff = Identifier.parse("test:lights_off");
        MachineLook look = new MachineLook(painted, painted, dark, Identifier.parse("test:glow"));
        ScreenState screens = new ScreenState();
        screens.step(0, false, false, 0);
        for (int age : new int[] {0, 4, 10, 18}) {
            screens.step(age / 20.0, false, false, age);
            float light = MachineRenderer.housingLight(ASSEMBLED, UNPOWERED, DARK, screens);
            assertEquals(
                    age < 10 ? lightsOff : dark,
                    MachineRenderer.baseTexture(look, lightsOff, ASSEMBLED, light));
            assertEquals(age < 10, MachineRenderer.glows(HAS_MASK, ASSEMBLED, light));
        }
        screens.step(1, false, true, 0);
        assertFalse(MachineRenderer.glows(HAS_MASK, ASSEMBLED, screens.housingLight()));
        screens.step(1.2, false, true, 4);
        assertTrue(MachineRenderer.glows(HAS_MASK, ASSEMBLED, screens.housingLight()));
        assertEquals(0.0F, MachineRenderer.housingLight(ASSEMBLED, POWERED, DARK, screens));
        assertFalse(MachineRenderer.glows(NO_MASK, ASSEMBLED, screens.housingLight()));
        assertFalse(MachineRenderer.glows(HAS_MASK, UNFINISHED, screens.housingLight()));
    }

    @Test
    void onlyAnAssembledMachineWithScreensDrawsTheScreenLayer() {
        var screens = new ScreenState();
        assertFalse(MachineRenderer.showsScreens(UNFINISHED, screens));
        assertTrue(MachineRenderer.showsScreens(ASSEMBLED, screens));
        assertFalse(MachineRenderer.showsScreens(ASSEMBLED, null));
    }

    @Test
    void anUnfinishedMachineAndALookWithoutScreensKeepTheirPaintedTexture() {
        Identifier painted = Identifier.parse("test:painted");
        Identifier dark = Identifier.parse("test:dark");
        Identifier lightsOff = Identifier.parse("test:lights_off");
        MachineLook look = new MachineLook(painted, painted, dark, Identifier.parse("test:glow"));
        ScreenState screens = new ScreenState();
        screens.step(0, false, false, 10);
        float unfinished = MachineRenderer.housingLight(UNFINISHED, UNPOWERED, NOT_DARK, screens);
        assertEquals(painted, MachineRenderer.baseTexture(look, lightsOff, UNFINISHED, unfinished));
        assertEquals(painted, MachineRenderer.baseTexture(look, null, ASSEMBLED, 1));
        assertEquals(dark, MachineRenderer.baseTexture(look, null, ASSEMBLED, 0));
        MachineLook plain = new MachineLook(painted, painted, null, null);
        assertEquals(painted, MachineRenderer.baseTexture(plain, null, ASSEMBLED, 0));
    }
}
