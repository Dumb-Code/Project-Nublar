package net.dumbcode.projectnublar.gui.widget;

import java.util.Objects;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;

/**
 * The three colours of an animal on a machine screen, such as a donor of the Edit tab: drawn as a
 * swatch of three bands, {@value #SIZE} x {@value #SIZE} px ({@code swatch} of the approved mock-up
 * {@code docs/mockups/2026-10-30-sequencer-m3e-mockup.html}), and as the three slices of a filled
 * strip, such as the share slider's fill and a part of the DNA mix bar.
 *
 * <p>Machine-neutral (D513): the screen passes the white band or strip sprite, which this value
 * tints. A decoration with no input and no narration: the row that shows it names the animal.
 * Immutable.
 *
 * @param top the ARGB colour of the top band and of the left slice
 * @param middle the ARGB colour of the middle band and slice
 * @param bottom the ARGB colour of the bottom band and of the right slice
 */
public record ColourSwatch(int top, int middle, int bottom) {
    /** The width and the height of the swatch in GUI pixels. */
    public static final int SIZE = 6;

    /** White in all three places, for a part with no animal yet. */
    public static final ColourSwatch WHITE = new ColourSwatch(0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF);

    private static final int SLICES = 3;
    private static final int BAND_HEIGHT = SIZE / SLICES;

    /**
     * Draws the swatch: three bands of {@value #SIZE} x 2 px, the top colour at the top.
     *
     * @param graphics the graphics of the frame
     * @param band the white {@value #SIZE} x 2 band sprite
     * @param x the left edge in GUI pixels
     * @param y the top edge in GUI pixels
     * @param alpha the opacity of the swatch, 0 to 1, such as 0.55 for an animal that is in the mix
     * @throws NullPointerException if {@code band} is null
     */
    public void extract(GuiGraphicsExtractor graphics, Identifier band, int x, int y, float alpha) {
        Objects.requireNonNull(band, "band");
        blitBand(graphics, band, x, y, this.top, alpha);
        blitBand(graphics, band, x, y + BAND_HEIGHT, this.middle, alpha);
        blitBand(graphics, band, x, y + 2 * BAND_HEIGHT, this.bottom, alpha);
    }

    private static void blitBand(
            GuiGraphicsExtractor graphics, Identifier band, int x, int y, int colour, float alpha) {
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED,
                band,
                x,
                y,
                SIZE,
                BAND_HEIGHT,
                ARGB.multiplyAlpha(colour, alpha));
    }

    /**
     * Draws a white strip in the three colours, in three slices of its width from left to right.
     * The strip is drawn whole three times, each time cut to its slice, so a nine-slice keeps its
     * rounded ends. A strip of no width draws nothing. Makes no allocation of its own.
     *
     * @param graphics the graphics of the frame
     * @param strip the white strip sprite, such as a nine-slice fill
     * @param x the left edge of the strip in GUI pixels
     * @param y the top edge of the strip in GUI pixels
     * @param width the width of the strip; 0 or less draws nothing
     * @param height the height of the strip; 0 or less draws nothing
     * @throws NullPointerException if {@code strip} is null
     */
    public void extractSlices(
            GuiGraphicsExtractor graphics, Identifier strip, int x, int y, int width, int height) {
        Objects.requireNonNull(strip, "strip");
        if (width <= 0 || height <= 0) {
            return;
        }
        for (int slice = 0; slice < SLICES; slice++) {
            int fromX = x + slice * width / SLICES;
            int toX = x + (slice + 1) * width / SLICES;
            if (toX > fromX) {
                graphics.enableScissor(fromX, y, toX, y + height);
                graphics.blitSprite(
                        RenderPipelines.GUI_TEXTURED, strip, x, y, width, height, colour(slice));
                graphics.disableScissor();
            }
        }
    }

    /** Returns the colour of a band or slice: 0 is the top or left one. */
    private int colour(int slice) {
        return switch (slice) {
            case 0 -> this.top;
            case 1 -> this.middle;
            default -> this.bottom;
        };
    }
}
