package net.dumbcode.projectnublar.client.sequencer.screen;

import net.dumbcode.projectnublar.gui.motion.ExactSpring;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;

/**
 * The fill of a selected row and the light over a row under the pointer, for the species list and
 * the gene list. The fill grows from the middle of the row to its full width on the spring of D312,
 * as {@code drawSeq} of the approved mock-up {@code
 * docs/mockups/2026-10-30-sequencer-m3e-mockup.html} draws it. With reduced motion both show at
 * once. Client thread only.
 */
final class RowHighlight {
    private static final int ROW_HEIGHT = 15;

    /** The width of the fill when it starts to grow, as a share of the full width. */
    private static final double FILL_START = 0.85;

    private static final float VISIBLE = 0.01F;
    private static final ExactSpring.Tuning HOVER = new ExactSpring.Tuning(900, 1);
    private static final ExactSpring.Tuning APPEAR = new ExactSpring.Tuning(1200, 1);

    private final ExactSpring hoverLight = new ExactSpring(HOVER, 0);
    private final ExactSpring fillStrength = new ExactSpring(APPEAR, 0);
    private final ExactSpring fillGrowth = new ExactSpring(ExactSpring.SELECTED_ROW, 0);

    /** False until the first frame, which shows the fill with no motion. */
    private boolean stepped;

    /**
     * Moves the fill and the light on by one frame.
     *
     * @param stepSeconds the frame time in seconds
     * @param selected true for the selected row
     * @param lit true while the pointer, or the keyboard focus, is on the row
     */
    void step(double stepSeconds, boolean selected, boolean lit) {
        this.hoverLight.set(lit ? 1 : 0);
        this.fillStrength.set(selected ? 1 : 0);
        this.fillGrowth.set(selected ? 1 : 0);
        double seconds = this.stepped ? stepSeconds : Double.POSITIVE_INFINITY;
        this.stepped = true;
        this.hoverLight.step(seconds);
        this.fillStrength.step(seconds);
        this.fillGrowth.step(seconds);
    }

    /**
     * Draws the fill of the selected row, with the top left corner of the row at the origin.
     *
     * @param graphics the graphics of the frame
     * @param sprite the sprite of the fill
     * @param rowWidth the width of the row in GUI pixels
     * @param cornerCut the cut of the sprite's corners, 0 for none: until half way the corners lie
     *     outside the drawn part, so the fill is square
     * @param alpha the alpha of the full fill, 0 to 1
     */
    void extractFill(
            GuiGraphicsExtractor graphics,
            Identifier sprite,
            int rowWidth,
            int cornerCut,
            float alpha) {
        float strength = (float) Math.min(1, this.fillStrength.value()) * alpha;
        if (strength < VISIBLE) {
            return;
        }
        double growth = this.fillGrowth.value();
        int width = (int) Math.round(rowWidth * (FILL_START + (1 - FILL_START) * growth));
        int outside = growth < 0.5 ? cornerCut : 0;
        graphics.pose().pushMatrix();
        graphics.pose().translate((rowWidth - width) / 2F, 0);
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED,
                sprite,
                width + 2 * outside,
                ROW_HEIGHT + 2 * outside,
                outside,
                outside,
                0,
                0,
                width,
                ROW_HEIGHT,
                ARGB.white(strength));
        graphics.pose().popMatrix();
    }

    /**
     * Draws the light of a row under the pointer, with the top left corner of the row at the
     * origin.
     *
     * @param graphics the graphics of the frame
     * @param rowWidth the width of the row in GUI pixels
     * @param alpha the alpha of the row's art, 0 to 1
     */
    void extractLight(GuiGraphicsExtractor graphics, int rowWidth, float alpha) {
        float light = (float) this.hoverLight.value() * alpha;
        if (light > VISIBLE) {
            graphics.blitSprite(
                    RenderPipelines.GUI_TEXTURED,
                    SequencerSprites.ROW_HOVER,
                    0,
                    0,
                    rowWidth,
                    ROW_HEIGHT,
                    ARGB.white(light));
        }
    }
}
