package net.dumbcode.projectnublar.client.sequencer.screen;

import net.dumbcode.projectnublar.Constants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;

/** The Synthesis tab's outline and cyan fill in one pose. Client thread only. */
public final class EmbryoPicture {
    private static final int MARGIN = 1;
    private static final int SIZE = SynthesisLayout.EMBRYO_SIZE + 2 * MARGIN;

    private static boolean held;
    private static float heldX;
    private static float heldY;

    private final Copy twice = new Copy(2);
    private final Copy triple = new Copy(3);
    private final Copy quadruple = new Copy(4);

    EmbryoPicture() {}

    /**
     * Holds the offset of all pictures until the client test releases it.
     *
     * @param dx horizontal offset in GUI pixels
     * @param dy vertical offset in GUI pixels
     */
    public static void holdFloatForTest(float dx, float dy) {
        heldX = dx;
        heldY = dy;
        held = true;
    }

    /** Gives control of the offset back to the page after a client test. */
    public static void releaseFloatForTest() {
        held = false;
    }

    static int copyFactor(int guiScale) {
        return Math.clamp(guiScale, 2, 4);
    }

    static float cutTexel(float litShare, int factor) {
        return factor * (MARGIN + SynthesisLayout.EMBRYO_SIZE * (1 - litShare));
    }

    /** The first full screen row, in texels of the enlarged copy. */
    static float edgeRow(float cutTexel, float a, float b) {
        return (float) ((Math.ceil(a * cutTexel + b) - b) / a);
    }

    static float cover(float cutTexel, float a, float b) {
        float cut = a * cutTexel + b;
        return (float) Math.ceil(cut) - cut;
    }

    static float boundaryTop(float edgeRow, float a) {
        return edgeRow - 1 / a;
    }

    /** The middle of the source texel lies at the middle of the last partly lit screen row. */
    static float boundarySource(float edgeRow, float a) {
        return edgeRow - 0.5F / a - 0.5F;
    }

    /** Draws the picture about the centre of the art. The copy includes a clear margin. */
    void extract(
            GuiGraphicsExtractor graphics,
            int left,
            int top,
            float litShare,
            float scale,
            float dx,
            float dy) {
        int guiScale = Minecraft.getInstance().getWindow().getGuiScale();
        int factor = copyFactor(guiScale);
        Copy copy =
                switch (factor) {
                    case 2 -> this.twice;
                    case 3 -> this.triple;
                    case 4 -> this.quadruple;
                    default -> throw new AssertionError(factor);
                };
        float cx = left + SynthesisLayout.EMBRYO_CENTRE_X;
        float cy = top + SynthesisLayout.EMBRYO_CENTRE_Y;
        float x = cx + (held ? heldX : dx) + scale * (left - MARGIN - cx);
        float y = cy + (held ? heldY : dy) + scale * (top - MARGIN - cy);
        var pose = graphics.pose();
        pose.pushMatrix();
        pose.translate(x, y);
        pose.scale(scale / factor, scale / factor);
        int size = copy.size();
        graphics.blit(
                RenderPipelines.GUI_TEXTURED, copy.outline(), 0, 0, 0, 0, size, size, size, size);
        if (litShare > 0) {
            extractFill(
                    graphics,
                    copy,
                    cutTexel(litShare, factor),
                    guiScale * scale / factor,
                    guiScale * y);
        }
        pose.popMatrix();
    }

    /** A whole-row blit alone would make the fill jump as the outline moves between pixels. */
    private static void extractFill(
            GuiGraphicsExtractor graphics, Copy copy, float cut, float a, float b) {
        float edge = edgeRow(cut, a, b);
        int start = (int) Math.floor(edge);
        int size = copy.size();
        var pose = graphics.pose();
        if (start < size) {
            pose.pushMatrix();
            pose.translate(0, edge - start);
            graphics.blit(
                    RenderPipelines.GUI_TEXTURED,
                    copy.fill(),
                    0,
                    start,
                    0,
                    edge,
                    size,
                    size - start,
                    size,
                    size);
            pose.popMatrix();
        }
        float alpha = cover(cut, a, b);
        if (alpha > 0) {
            pose.pushMatrix();
            pose.translate(0, boundaryTop(edge, a));
            pose.scale(1, 1 / a);
            graphics.blit(
                    RenderPipelines.GUI_TEXTURED,
                    copy.fill(),
                    0,
                    0,
                    0,
                    boundarySource(edge, a),
                    size,
                    1,
                    size,
                    size,
                    ARGB.white(alpha));
            pose.popMatrix();
        }
    }

    private record Copy(Identifier outline, Identifier fill, int size) {
        private Copy(int factor) {
            this(
                    Constants.modLoc("textures/gui/synthesis/embryo_outline_" + factor + "x.png"),
                    Constants.modLoc("textures/gui/synthesis/embryo_fill_" + factor + "x.png"),
                    SIZE * factor);
        }
    }
}
