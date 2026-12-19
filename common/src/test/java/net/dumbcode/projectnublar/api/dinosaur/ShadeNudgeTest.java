package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.StringWriter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.ToDoubleFunction;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.ShadeNudge.Window;
import net.minecraft.util.InclusiveRange;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.Logger;
import org.apache.logging.log4j.core.appender.WriterAppender;
import org.junit.jupiter.api.Test;

/**
 * {@link ShadeNudge}: a colour that is far enough stays as it is; else the first lightness step,
 * then the first hue step, that is far enough; a matched layer stays in its lead's window.
 */
class ShadeNudgeTest {
    private static final double MIN_DIFFERENCE = 3.5;

    /** HSL 120 degrees, 50 %, 40 %, and not the default of any other part. */
    private static final LayerColour GREEN = new LayerColour(0x339933, 90, 80, 100);

    /** A layer painted in HSL 120 degrees, 50 %, 40 %. */
    private static final Palette.Layer LAYER =
            new Palette.Layer(
                    VariantLayer.ownSet("stripes"),
                    Optional.empty(),
                    List.of(
                            new Palette(
                                    new InclusiveRange<>(120, 120),
                                    new InclusiveRange<>(50, 50),
                                    new InclusiveRange<>(40, 40),
                                    1)),
                    Optional.empty(),
                    Optional.of(new Palette.Median(50F, 40F)));

    private static int drawn(LayerColour colour) {
        return LayerTint.drawn(colour, LAYER, null);
    }

    /** The smallest distance of the drawn tint to other drawn tints. */
    private static ToDoubleFunction<LayerColour> awayFrom(int... others) {
        return colour -> {
            double smallest = Double.POSITIVE_INFINITY;
            for (int other : others) {
                smallest = Math.min(smallest, ColourDistance.deltaE00(drawn(colour), other));
            }
            return smallest;
        };
    }

    @Test
    void aColourThatPassesIsReturnedBitForBit() {
        assertSame(GREEN, ShadeNudge.nudge(GREEN, colour -> MIN_DIFFERENCE, MIN_DIFFERENCE, null));
        // Far enough stays, also outside the window: the caller decides what it nudges.
        Window red = new Window(0F, 10, 40, 4);
        assertSame(GREEN, ShadeNudge.nudge(GREEN, colour -> 9, MIN_DIFFERENCE, red));
    }

    @Test
    void aPairAt349IsNudgedAndAPairAt351IsKeptBitForBit() {
        int tooClose = neighbourAt(3.49);
        int farEnough = neighbourAt(3.51);

        LayerColour nudged = ShadeNudge.nudge(GREEN, awayFrom(tooClose), MIN_DIFFERENCE, null);
        assertNotEquals(GREEN.rgb(), nudged.rgb());
        assertTrue(awayFrom(tooClose).applyAsDouble(nudged) >= MIN_DIFFERENCE);
        assertEquals(GREEN.saturationPercent(), nudged.saturationPercent());
        assertEquals(GREEN.opacityPercent(), nudged.opacityPercent());
        assertEquals(GREEN.tintStrengthPercent(), nudged.tintStrengthPercent());
        assertSame(GREEN, ShadeNudge.nudge(GREEN, awayFrom(farEnough), MIN_DIFFERENCE, null));
    }

    /** A colour near the drawn green at this distance from it, to half a hundredth. */
    private static int neighbourAt(double wanted) {
        int green = drawn(GREEN);
        for (int step = 0; step < 32 * 32 * 32; step++) {
            int other = green + ((step >> 10) << 16) + ((step >> 5 & 31) << 8) + (step & 31);
            if (Math.abs(ColourDistance.deltaE00(green, other) - wanted) < 0.005) {
                return other;
            }
        }
        throw new AssertionError("no colour at " + wanted);
    }

    /** Only a hue step of 8 degrees passes: every lightness step is tried before it, one time. */
    @Test
    void lightnessMovesBeforeHue() {
        List<LayerColour> tried = new ArrayList<>();
        float startHue = LayerTint.hueOf(GREEN.rgb());
        double lightness = ColourDistance.hslLightness(GREEN.rgb());
        LayerColour nudged =
                ShadeNudge.nudge(
                        GREEN,
                        colour -> {
                            tried.add(colour);
                            // A nearly black or white step has no hue to speak of.
                            boolean isOfTheStartsLightness =
                                    Math.abs(ColourDistance.hslLightness(colour.rgb()) - lightness)
                                            < 0.5;
                            float turned = LayerTint.hueOf(colour.rgb()) - startHue;
                            return isOfTheStartsLightness && turned > 7.5F / 360 ? 5 : 1;
                        },
                        MIN_DIFFERENCE,
                        null);

        assertEquals(lightness, ColourDistance.hslLightness(nudged.rgb()), 0.5);
        // The colour itself, 100 steps of the lightness (40 down and 60 up), then 8 degrees.
        assertEquals(1 + 100 + 15, tried.size());
        for (LayerColour step : tried.subList(1, 101)) {
            assertNotEquals(lightness, ColourDistance.hslLightness(step.rgb()), 0.5);
        }
        assertEquals(nudged, tried.getLast());
        assertEquals(8F / 360, LayerTint.hueOf(nudged.rgb()) - startHue, 0.003F);
    }

    @Test
    void theSideAwayFromTheClosestOtherComesFirst() {
        LayerColour middle = LayerColour.of(Palette.rgbOf(120, 50, 40));
        double start = ColourDistance.hslLightness(middle.rgb());
        LayerColour lighter = LayerColour.of(Palette.rgbOf(120, 50, 41));
        LayerColour darker = LayerColour.of(Palette.rgbOf(120, 50, 39));

        LayerColour down = ShadeNudge.nudge(middle, awayFrom(drawn(lighter)), MIN_DIFFERENCE, null);
        LayerColour up = ShadeNudge.nudge(middle, awayFrom(drawn(darker)), MIN_DIFFERENCE, null);

        assertTrue(ColourDistance.hslLightness(down.rgb()) < start, down::toString);
        assertTrue(ColourDistance.hslLightness(up.rgb()) > start, up::toString);
    }

    @Test
    void aLayerWithAWindowStaysInIt() {
        // The window is 40 to 48 % light, and every darker shade would pass at once.
        Window window = new Window(120F, 20, 44, 4);
        ToDoubleFunction<LayerColour> light =
                colour -> {
                    double lightness = ColourDistance.hslLightness(colour.rgb());
                    return lightness < 39.5 || lightness > 46.5 ? 5 : 1;
                };

        LayerColour free = ShadeNudge.nudge(GREEN, light, MIN_DIFFERENCE, null);
        LayerColour held = ShadeNudge.nudge(GREEN, light, MIN_DIFFERENCE, window);

        assertFalse(window.contains(free.rgb()));
        assertTrue(window.contains(held.rgb()));
        assertEquals(47, ColourDistance.hslLightness(held.rgb()), 0.5);
    }

    @Test
    void withNoFreePointInTheWindowItTakesTheBestPointOfTheWindow() {
        Window window = new Window(120F, 20, 44, 4);
        // Farther with each percent of lightness, but never far enough inside the window.
        ToDoubleFunction<LayerColour> rising =
                colour -> ColourDistance.hslLightness(colour.rgb()) / 20;

        String log =
                logOf(() -> {
                    LayerColour best = ShadeNudge.nudge(GREEN, rising, MIN_DIFFERENCE, window);
                    assertTrue(window.contains(best.rgb()));
                    assertEquals(48, ColourDistance.hslLightness(best.rgb()), 0.5);
                });

        assertEquals(1, log.lines().count(), log);
    }

    @Test
    void theWindowHoldsItsEdgesAndAGreyOfItsLightness() {
        Window window = new Window(350F, 20, 44, 4);

        assertTrue(window.contains(Palette.rgbOf(9, 100, 44)), "across 0 degrees");
        assertFalse(window.contains(Palette.rgbOf(12, 100, 44)));
        assertTrue(window.contains(Palette.rgbOf(350, 100, 47.9F)));
        assertFalse(window.contains(Palette.rgbOf(350, 100, 48.3F)));
        assertTrue(window.contains(0x707070), "a grey has no hue");
        assertFalse(window.contains(0x202020));
    }

    @Test
    void theSameInputGivesTheSameOutput() {
        int[] crowd = crowd();
        LayerColour first = ShadeNudge.nudge(GREEN, awayFrom(crowd), MIN_DIFFERENCE, null);
        assertNotEquals(GREEN, first);
        for (int i = 0; i < 3; i++) {
            assertEquals(first, ShadeNudge.nudge(GREEN, awayFrom(crowd), MIN_DIFFERENCE, null));
        }
    }

    @Test
    void atMost560Candidates() {
        for (int rgb : new int[] {0x339933, 0x000000, 0xFFFFFF, 0x808080}) {
            List<LayerColour> tried = new ArrayList<>();
            ShadeNudge.nudge(
                    LayerColour.of(rgb),
                    colour -> {
                        tried.add(colour);
                        return 0;
                    },
                    MIN_DIFFERENCE,
                    null);
            assertTrue(tried.size() > 360 && tried.size() <= 1 + 560, tried.size() + " tries");
        }
    }

    /** A grey can only go lighter or darker, and seven greys leave no gap of 10 on that line. */
    @Test
    void withSevenCrowdedOthersAndAMinimumOfTenTheBestCandidateComesWithOneLogLine() {
        LayerColour grey = LayerColour.of(0x666666);
        int[] greys = new int[7];
        for (int i = 0; i < greys.length; i++) {
            greys[i] = drawn(LayerColour.of(Palette.rgbOf(0, 0, 7 + 14 * i)));
        }
        List<Double> distances = new ArrayList<>();
        ToDoubleFunction<LayerColour> measured =
                colour -> {
                    double distance = awayFrom(greys).applyAsDouble(colour);
                    distances.add(distance);
                    return distance;
                };

        String log =
                logOf(() -> {
                    LayerColour best = ShadeNudge.nudge(grey, measured, 10, null);
                    double largest = distances.stream().mapToDouble(d -> d).max().orElseThrow();
                    assertTrue(largest < 10, "a candidate passes at " + largest);
                    assertEquals(largest, awayFrom(greys).applyAsDouble(best));
                    assertNotEquals(grey, best);
                });

        assertEquals(1, log.lines().count(), log);
    }

    private static int[] crowd() {
        int[] crowd = new int[7];
        for (int i = 0; i < crowd.length; i++) {
            crowd[i] = Palette.rgbOf(120, 50, 25 + 5 * i);
        }
        return crowd;
    }

    /** What the mod's logger writes while the task runs. */
    private static String logOf(Runnable task) {
        var output = new StringWriter();
        var appender = WriterAppender.newBuilder().setName("nudge-test").setTarget(output).build();
        var logger = (Logger) LogManager.getLogger(Constants.LOG.getName());
        appender.start();
        logger.addAppender(appender);
        try {
            task.run();
        } finally {
            logger.removeAppender(appender);
            appender.stop();
        }
        return output.toString();
    }
}
