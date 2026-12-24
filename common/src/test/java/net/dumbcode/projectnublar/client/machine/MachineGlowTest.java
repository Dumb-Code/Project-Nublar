package net.dumbcode.projectnublar.client.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.client.incubator.IncubatorRenderer;
import net.dumbcode.projectnublar.client.processor.ProcessorScreen;
import net.dumbcode.projectnublar.processor.rule.ProcessorStatus;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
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

    @Test
    void aRendererWithNoGlassMaskDrawsNoGlassPass() {
        assertFalse(MachineRenderer.drawsGlass(null, 0x4DFFFFFF));
    }

    @Test
    void glassWithNoColourDrawsNoPass() {
        Identifier glass = Identifier.parse("test:glass");
        assertTrue(MachineRenderer.drawsGlass(glass, 0x4DFFFFFF));
        assertFalse(MachineRenderer.drawsGlass(glass, MachineRenderer.NO_TINT));
    }

    @Test
    void withNoGlassDyeTheSeeThroughTextureDraws() {
        Identifier mask = Identifier.parse("test:glass_mask");
        Identifier own = Identifier.parse("test:own_glass");
        Identifier glints = Identifier.parse("test:glints");
        int noDye = MachineRenderer.NO_TINT;

        assertEquals(own, MachineRenderer.glassPass(mask, noDye, own));
        assertEquals(0xFFFFFFFF, MachineRenderer.glassPassColour(mask, noDye));
        assertNull(MachineRenderer.glintPass(mask, noDye, glints), "glints over undyed glass");
        assertEquals(own, MachineRenderer.glassPass(null, 0x73B02E26, own), "no mask");
    }

    @Test
    void withAGlassDyeOnlyTheMaskDraws() {
        Identifier mask = Identifier.parse("test:glass_mask");
        Identifier own = Identifier.parse("test:own_glass");
        int red = 0x73B02E26;

        assertEquals(mask, MachineRenderer.glassPass(mask, red, own));
        assertEquals(red, MachineRenderer.glassPassColour(mask, red));
        assertNull(MachineRenderer.glintPass(mask, red, null), "a machine with no glint file");
    }

    @Test
    void theGlintsDrawRightOverTheDyedGlass() {
        Identifier mask = Identifier.parse("test:glass_mask");
        Identifier glints = Identifier.parse("test:glints");

        assertEquals(glints, MachineRenderer.glintPass(mask, 0x73B02E26, glints));
        assertEquals(MachineRenderer.GLASS_ORDER + 1, MachineRenderer.GLINT_ORDER);
    }

    @Test
    void withNeitherNothingDrawsInTheGlassPass() {
        Identifier mask = Identifier.parse("test:glass_mask");

        assertNull(MachineRenderer.glassPass(null, MachineRenderer.NO_TINT, null));
        assertNull(MachineRenderer.glassPass(mask, MachineRenderer.NO_TINT, null), "no dye");
        assertNull(MachineRenderer.glintPass(null, MachineRenderer.NO_TINT, null));
    }

    @Test
    void theGlassPassIsTheLastOne() {
        assertTrue(MachineRenderer.GLOW_ORDER < MachineRenderer.SCREEN_ORDER);
        assertTrue(MachineRenderer.SCREEN_ORDER + 4 < MachineRenderer.INSIDE_ORDER);
        assertTrue(MachineRenderer.INSIDE_ORDER < MachineRenderer.GLASS_ORDER);
    }

    @Test
    void theShadeDrawsAfterTheHousingFadeAndTheTint() {
        assertTrue(MachineRenderer.HOUSING_ORDER > 0);
        assertTrue(MachineRenderer.HOUSING_ORDER < MachineRenderer.TINT_ORDER);
        assertTrue(MachineRenderer.TINT_ORDER < MachineRenderer.SHADE_ORDER);
        assertTrue(MachineRenderer.SHADE_ORDER < MachineRenderer.GLOW_ORDER);
    }

    @Test
    void theGlowPassTakesTheMaskOfTheMachine() {
        Identifier painted = Identifier.parse("test:painted");
        Identifier lightsOff = Identifier.parse("test:lights_off");
        Identifier shade = Identifier.parse("test:shade_glow");
        MachineLook look = new MachineLook(painted, painted, null, null);
        Identifier glow = MachineRenderer.glowPass(shade, ASSEMBLED, 1);

        assertEquals(shade, glow);
        assertEquals(lightsOff, MachineRenderer.baseTexture(look, lightsOff, glow, 1));
        assertNull(MachineRenderer.glowPass(null, ASSEMBLED, 1));
        assertNull(MachineRenderer.glowPass(shade, UNFINISHED, 1));
    }

    @Test
    void thereIsOneGlowPassAlsoInAPowerFade() {
        Identifier shade = Identifier.parse("test:shade_glow");
        float light = 0.5F;
        assertEquals(shade, MachineRenderer.glowPass(shade, ASSEMBLED, light));
        assertEquals(0x7FFFFFFF, MachineRenderer.glowColour(light));
        assertNull(MachineRenderer.glowPass(shade, ASSEMBLED, 0));
    }

    @Test
    void aDarkMachineTakesTheDarkOverlayList() {
        float dark = MachineRenderer.housingLight(ASSEMBLED, UNPOWERED, DARK, null);
        assertTrue(MachineRenderer.usesDarkOverlays(dark));
        assertFalse(MachineRenderer.usesDarkOverlays(1));
    }

    @Test
    void aHousingFadeTakesTheDarkOverlayList() {
        ScreenState screens = new ScreenState();
        for (boolean powered : new boolean[] {false, true}) {
            screens.step(0, false, powered, 4);
            float light = MachineRenderer.housingLight(ASSEMBLED, powered, !powered, screens);
            assertTrue(light > 0 && light < 1);
            assertTrue(MachineRenderer.usesDarkOverlays(light));
        }
    }

    @Test
    void aFinishedMachineKeepsTheRulesOfTask16() {
        assertTrue(MachineRenderer.showsDarkTexture(ASSEMBLED, UNPOWERED, DARK), "dark");
        assertTrue(MachineRenderer.showsDarkTexture(ASSEMBLED, UNPOWERED, NOT_DARK), "no power");
        assertTrue(MachineRenderer.showsDarkTexture(ASSEMBLED, POWERED, DARK));
        assertFalse(MachineRenderer.showsDarkTexture(ASSEMBLED, POWERED, NOT_DARK), "powered");
    }

    @Test
    void aFarIncubatorDrawsItsEggsAtRestAndItsRows() {
        MachineRenderer<?> renderer =
                new IncubatorRenderer(
                        new BlockEntityRendererProvider.Context(
                                null, null, null, null, null, null, null, null));
        assertEquals(
                MachineRenderer.InsidePass.MODEL,
                renderer.contentsPass(true, 47 * 47, 48, false));
        for (int distance : new int[] {48, 49, 96}) {
            assertEquals(
                    MachineRenderer.InsidePass.STILL_MODEL,
                    renderer.contentsPass(true, distance * distance, 48, false));
        }
    }

    @Test
    void doneHasNoArrowGlowEvenOnTheLastPaidTick() {
        var running = ProcessorStatus.of(true, true, true, true, true, 0);
        assertTrue(ProcessorScreen.showsArrowGlow(true, running));
        assertFalse(ProcessorScreen.showsArrowGlow(false, running));
        var finished = ProcessorStatus.of(true, true, true, false, true, 0);
        assertEquals(ProcessorStatus.Kind.DONE, finished);
        assertFalse(ProcessorScreen.showsArrowGlow(true, finished));
        assertFalse(ProcessorScreen.showsArrowGlow(false, finished));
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
                    MachineRenderer.baseTexture(
                            look,
                            lightsOff,
                            MachineRenderer.glowPass(look.glowMask(), ASSEMBLED, light),
                            light));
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
    void anUnfinishedMachineIsDarkWithAndWithoutPower() {
        Identifier painted = Identifier.parse("test:painted");
        Identifier dark = Identifier.parse("test:dark");
        Identifier lightsOff = Identifier.parse("test:lights_off");
        MachineLook look = new MachineLook(painted, painted, dark, Identifier.parse("test:glow"));
        ScreenState screens = new ScreenState();
        for (boolean powered : new boolean[] {POWERED, UNPOWERED}) {
            screens.step(0, false, powered, 4);
            assertTrue(MachineRenderer.showsDarkTexture(UNFINISHED, powered, NOT_DARK));
            float light = MachineRenderer.housingLight(UNFINISHED, powered, NOT_DARK, screens);
            assertEquals(0, light);
            assertFalse(MachineRenderer.showsScreens(UNFINISHED, screens));
            assertNull(MachineRenderer.glowPass(look.glowMask(), UNFINISHED, light));
            assertEquals(dark, MachineRenderer.baseTexture(look, lightsOff, null, light));
        }
        assertEquals(painted, MachineRenderer.baseTexture(look, null, look.glowMask(), 1));
        assertEquals(dark, MachineRenderer.baseTexture(look, null, null, 0));
        MachineLook plain = new MachineLook(painted, painted, null, null);
        assertEquals(painted, MachineRenderer.baseTexture(plain, null, null, 0));
    }
}
