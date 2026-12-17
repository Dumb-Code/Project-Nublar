package net.dumbcode.projectnublar.gui.widget;

import java.util.Objects;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;

/**
 * The three colours of an animal on a machine screen, such as a donor of the Edit tab, as one
 * smooth gradient with its stops at 0, 0.5 and 1. It is drawn as a swatch of {@value #SIZE} x
 * {@value #SIZE} px from top to bottom, and over a filled strip from left to right, such as the
 * share slider's fill and a part of the DNA mix bar ({@code gf} and {@code grd} of the approved
 * mock-up {@code docs/mockups/2026-10-29-sequencer-screens-approved.html}).
 *
 * <p>Machine-neutral (D513): the screen passes the white band or strip sprite, which this value
 * tints. A decoration with no input and no narration: the row that shows it names the animal.
 * Immutable.
 *
 * @param top the ARGB colour of the top of the swatch and of the left end of a strip
 * @param middle the ARGB colour of the middle
 * @param bottom the ARGB colour of the bottom of the swatch and of the right end of a strip
 */
public record ColourSwatch(int top, int middle, int bottom) {
    /** The width and the height of the swatch in GUI pixels. */
    public static final int SIZE = 6;

    /** White in all three places, for a part with no animal yet. */
    public static final ColourSwatch WHITE = new ColourSwatch(0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF);

    /** The height of the band sprite, which holds two rows of the swatch. */
    private static final int BAND_HEIGHT = 2;

    private static final float MIDDLE_STOP = 0.5F;

    /**
     * Returns the colour at a place of the gradient.
     *
     * @param position the place from 0, the first colour, through 0.5, the second, to 1, the third
     */
    public int colourAt(float position) {
        return position <= MIDDLE_STOP
                ? ARGB.srgbLerp(position * 2, this.top, this.middle)
                : ARGB.srgbLerp(position * 2 - 1, this.middle, this.bottom);
    }

    /**
     * Draws the swatch: {@value #SIZE} rows of 1 px, from the first colour at the top to the third
     * at the bottom.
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
        for (int row = 0; row < SIZE; row++) {
            // The cut by texture row, not by a scissor: a scrolling list draws its rows at half
            // pixels, and a scissor there falls on whole pixels.
            graphics.blitSprite(
                    RenderPipelines.GUI_TEXTURED,
                    band,
                    SIZE,
                    BAND_HEIGHT,
                    0,
                    row % BAND_HEIGHT,
                    x,
                    y + row,
                    SIZE,
                    1,
                    ARGB.multiplyAlpha(colourAtPixel(row, SIZE), alpha));
        }
    }

    /**
     * Draws a white strip in the gradient from left to right, over the strip's own width. Each GUI
     * pixel column is the whole strip cut to that column, so a nine-slice keeps its rounded ends;
     * columns of one colour are one draw. Makes no allocation of its own.
     *
     * @param graphics the graphics of the frame
     * @param strip the white strip sprite, such as a nine-slice fill
     * @param x the left edge of the strip in GUI pixels
     * @param y the top edge of the strip in GUI pixels
     * @param width the width of the strip; 0 or less draws nothing
     * @param height the height of the strip; 0 or less draws nothing
     * @throws NullPointerException if {@code strip} is null
     */
    public void extractGradient(
            GuiGraphicsExtractor graphics, Identifier strip, int x, int y, int width, int height) {
        Objects.requireNonNull(strip, "strip");
        if (width <= 0 || height <= 0) {
            return;
        }
        int from = 0;
        while (from < width) {
            int colour = colourAtPixel(from, width);
            int to = from + 1;
            while (to < width && colourAtPixel(to, width) == colour) {
                to++;
            }
            // Vanilla cuts a nine-slice with a scissor here, and a plain sprite by its texture.
            graphics.blitSprite(
                    RenderPipelines.GUI_TEXTURED,
                    strip,
                    width,
                    height,
                    from,
                    0,
                    x + from,
                    y,
                    to - from,
                    height,
                    colour);
            from = to;
        }
    }

    /** Returns the colour at the middle of a pixel of a gradient that is {@code length} px long. */
    private int colourAtPixel(int pixel, int length) {
        return colourAt((pixel + 0.5F) / length);
    }
}
