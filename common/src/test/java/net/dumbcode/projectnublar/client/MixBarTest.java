package net.dumbcode.projectnublar.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.client.ColourSwatchTest.RecordedGraphics;
import net.dumbcode.projectnublar.gui.motion.MotionSettings;
import net.dumbcode.projectnublar.gui.widget.ColourSwatch;
import net.dumbcode.projectnublar.gui.widget.MixBar;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The DNA mix bar of the Edit tab, 87 px wide as in the approved mock-up. */
class MixBarTest {
    private static final int WIDTH = 87;
    private static final ColourSwatch REX = new ColourSwatch(0xFF7FE6F7, 0xFF3FA6E0, 0xFF2E6FD0);
    private static final ColourSwatch TURTLE = new ColourSwatch(0xFF4E9E40, 0xFF8FA84A, 0xFFC9BC86);
    private static final ColourSwatch WOLF = new ColourSwatch(0xFFEDEDED, 0xFFB8B0A4, 0xFF7E6E5A);
    private static final double FRAME_SECONDS = 1.0 / 60;
    private static final Identifier PART =
            Identifier.fromNamespaceAndPath("projectnublar", "test/mix_part");

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @AfterEach
    void fullMotion() {
        MotionSettings.setSource(MotionSettings.DEFAULTS);
    }

    private static MixBar bar(int... shares) {
        MixBar bar = new MixBar(PART);
        bar.place(12, 153, WIDTH);
        bar.set(parts(shares));
        return bar;
    }

    private static List<MixBar.Part> parts(int... shares) {
        ColourSwatch[] colours = {REX, TURTLE, WOLF};
        MixBar.Part[] parts = new MixBar.Part[shares.length];
        for (int i = 0; i < shares.length; i++) {
            parts[i] = new MixBar.Part(colours[i], shares[i]);
        }
        return List.of(parts);
    }

    private static int sum(MixBar bar) {
        int total = 0;
        for (int i = 0; i < bar.partCount(); i++) {
            total += bar.partWidth(i);
        }
        return total;
    }

    /** Draws a bar of one part that is 12 px wide without its gap. */
    private static List<ColourSwatchTest.Draw> drawsOfTwelvePixels(ColourSwatch colours) {
        MixBar bar = new MixBar(PART);
        bar.place(12, 153, 13);
        bar.set(List.of(new MixBar.Part(colours, 100)));
        bar.step(FRAME_SECONDS);
        RecordedGraphics graphics = RecordedGraphics.create();
        bar.extract(graphics);
        return graphics.drawsOf(PART);
    }

    @Test
    void aPartShowsTheGradientOfItsThreeColours() {
        ColourSwatchTest.assertGradient(
                drawsOfTwelvePixels(REX), REX, new ScreenRectangle(12, 153, 12, MixBar.HEIGHT));
    }

    @Test
    void aPartOfOneColourIsOneDraw() {
        ColourSwatch red = new ColourSwatch(0xFFE08080, 0xFFE08080, 0xFFE08080);
        ScreenRectangle part = new ScreenRectangle(12, 153, 12, MixBar.HEIGHT);

        assertEquals(
                List.of(new ColourSwatchTest.Draw(PART, part, part, 0xFFE08080)),
                drawsOfTwelvePixels(red));
    }

    @Test
    void theWidthsAddUpToTheBar() {
        for (int[] shares : new int[][] {{60, 30, 10}, {33, 33, 34}, {100}, {51, 49}, {1, 1, 98}}) {
            MixBar bar = bar(shares);
            bar.step(FRAME_SECONDS);

            assertEquals(WIDTH, sum(bar), "shares " + Arrays.toString(shares));
        }
    }

    @Test
    void aShareOfZeroHasNoPart() {
        MixBar bar = bar(70, 0, 30);
        bar.step(FRAME_SECONDS);

        assertEquals(0, bar.partWidth(1));
        assertEquals(WIDTH, bar.partWidth(0) + bar.partWidth(2));
    }

    @Test
    void theFirstFrameShowsTheSharesWithNoMotion() {
        MixBar bar = bar(70, 30);
        bar.step(FRAME_SECONDS);

        assertEquals(Math.round(WIDTH * 0.7), bar.partWidth(0));
    }

    @Test
    void aNewShareMovesInAboutAFifthOfASecondAndANewPartShowsAtOnce() {
        MixBar bar = bar(70, 30, 0);
        bar.step(FRAME_SECONDS);

        bar.set(parts(60, 30, 10));
        bar.step(FRAME_SECONDS);
        int firstFrame = bar.partWidth(0);
        assertTrue(bar.partWidth(2) > 0, "the new part shows in the frame of the change");
        assertTrue(firstFrame > Math.round(WIDTH * 0.6), "the old part is still on its way");

        for (int frame = 0; frame < 12; frame++) {
            bar.step(FRAME_SECONDS);
        }
        assertEquals(Math.round(WIDTH * 0.6), bar.partWidth(0), "there after 0.2 s");
        assertEquals(WIDTH, sum(bar));
    }

    @Test
    void aTinyShareKeepsOnePixelAndTheWidthsStillAddUp() {
        MixBar bar = bar(50, 1, 49);
        bar.step(FRAME_SECONDS);

        assertEquals(1, bar.partWidth(1));
        assertEquals(WIDTH, sum(bar), "no part overlaps the next");
    }

    @Test
    void aRemovedShareLeavesNoHoleWhileTheOthersMove() {
        MixBar bar = bar(60, 30, 10);
        bar.step(FRAME_SECONDS);

        bar.set(parts(60, 0, 40));
        for (int frame = 0; frame < 15; frame++) {
            bar.step(FRAME_SECONDS);

            assertEquals(0, bar.partWidth(1), "frame " + frame);
            assertEquals(WIDTH, sum(bar), "frame " + frame);
        }
        assertEquals(Math.round(WIDTH * 0.6), bar.partWidth(0));
    }

    @Test
    void withReducedMotionANewShareShowsAtOnce() {
        MotionSettings.setSource(
                new MotionSettings.Fixed(true, MotionSettings.DEFAULTS.contrast()));
        MixBar bar = bar(70, 30);
        bar.step(FRAME_SECONDS);

        bar.set(parts(50, 50));
        bar.step(FRAME_SECONDS);

        assertEquals(Math.round(WIDTH * 0.5), bar.partWidth(0), "in the frame of the change");
        assertEquals(WIDTH, sum(bar));
    }
}
