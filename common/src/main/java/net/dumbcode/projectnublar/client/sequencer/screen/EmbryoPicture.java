package net.dumbcode.projectnublar.client.sequencer.screen;

import net.dumbcode.projectnublar.Constants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;

/** The Synthesis tab's glow, outline and cyan fill in one pose. Client thread only. */
public final class EmbryoPicture {
    private static final Identifier GLOW =
            Constants.modLoc("textures/gui/synthesis/embryo_glow.png");
    private static final int MARGIN = 1;
    private static final int GLOW_MARGIN = 8;
    private static final int SIZE = SynthesisLayout.EMBRYO_SIZE + 2 * MARGIN;
    private static final int GLOW_SIZE = SynthesisLayout.EMBRYO_SIZE + 2 * GLOW_MARGIN;
    private static final int STRIP_ROWS = 8;
    private static final int LAST_COLUMN = SynthesisLayout.EMBRYO_SIZE - 1;

    private static boolean held;
    private static float heldX;
    private static float heldY;

    private final Copy twice = new Copy(2);
    private final Copy triple = new Copy(3);
    private final Copy quadruple = new Copy(4);
    private final SynthesisMotionClock clock;

    EmbryoPicture(SynthesisMotionClock clock) {
        this.clock = clock;
    }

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
        int size = copy.fill().size();
        float front = (float) this.clock.lightFront();
        float cut = cutTexel(litShare, factor);
        float a = guiScale * scale / factor;
        float b = guiScale * y;
        int glow = ARGB.color((float) this.clock.glow(), SequencerWidgetLooks.HIGHLIGHT);
        if (litShare > 0 && ARGB.alpha(glow) > 0) {
            if (front > 0) {
                extractGather(graphics, copy.glow(), factor, front, glow);
            } else {
                extractFill(graphics, copy.glow(), cut, a, b, glow);
            }
        }
        graphics.blit(
                RenderPipelines.GUI_TEXTURED, copy.outline(), 0, 0, 0, 0, size, size, size, size);
        if (front > 0) {
            extractGather(graphics, copy.fill(), factor, front, 0xFFFFFFFF);
        } else if (litShare > 0) {
            extractFill(graphics, copy.fill(), cut, a, b, 0xFFFFFFFF);
        }
        pose.popMatrix();
    }

    /** Width in copy texels from the left end. Column i has its centre at i + 0.5. */
    static int gatherWidth(int row, float front, int factor) {
        float middle = row + (STRIP_ROWS - 1) / 2F;
        float end = LAST_COLUMN - middle - LAST_COLUMN * front;
        return Math.max(0, Math.round((end + 0.5F) * factor));
    }

    /** The right end lights the same distance as the left end of the opposite strip. */
    private static void extractGather(
            GuiGraphicsExtractor graphics, Layer layer, int factor, float front, int colour) {
        int left = MARGIN * factor;
        int right = left + SynthesisLayout.EMBRYO_SIZE * factor;
        // At full light the glow reaches both sides and the bottom of its texture.
        int margin = layer.pad() == 0 ? 0 : left + layer.pad();
        for (int row = 0; row < SynthesisLayout.EMBRYO_SIZE; row += STRIP_ROWS) {
            int top = (MARGIN + row) * factor;
            int opposite = SynthesisLayout.EMBRYO_SIZE - STRIP_ROWS - row;
            int height = STRIP_ROWS * factor + (opposite == 0 ? margin : 0);
            int fromLeft = gatherWidth(row, front, factor);
            int fromRight = gatherWidth(opposite, front, factor);
            if (fromLeft > 0) {
                strip(graphics, layer, left - margin, left + fromLeft, top, height, colour);
            }
            if (fromRight > 0) {
                strip(graphics, layer, right - fromRight, right + margin, top, height, colour);
            }
        }
    }

    private static void strip(
            GuiGraphicsExtractor graphics,
            Layer layer,
            int left,
            int right,
            int top,
            int height,
            int colour) {
        graphics.blit(
                RenderPipelines.GUI_TEXTURED,
                layer.texture(),
                left,
                top,
                left + layer.pad(),
                top + layer.pad(),
                right - left,
                height,
                layer.size(),
                layer.size(),
                colour);
    }

    /** A whole-row blit alone would make the fill jump as the outline moves between pixels. */
    private static void extractFill(
            GuiGraphicsExtractor graphics, Layer layer, float cut, float a, float b, int colour) {
        float edge = edgeRow(cut, a, b);
        int start = (int) Math.floor(edge);
        int size = layer.size();
        int pad = layer.pad();
        int height = size - pad - start;
        var pose = graphics.pose();
        if (height > 0) {
            pose.pushMatrix();
            pose.translate(0, edge - start);
            graphics.blit(
                    RenderPipelines.GUI_TEXTURED,
                    layer.texture(),
                    -pad,
                    start,
                    0,
                    edge + pad,
                    size,
                    height,
                    size,
                    size,
                    colour);
            pose.popMatrix();
        }
        float alpha = cover(cut, a, b);
        if (alpha > 0) {
            pose.pushMatrix();
            pose.translate(0, boundaryTop(edge, a));
            pose.scale(1, 1 / a);
            graphics.blit(
                    RenderPipelines.GUI_TEXTURED,
                    layer.texture(),
                    -pad,
                    0,
                    0,
                    boundarySource(edge, a) + pad,
                    size,
                    1,
                    size,
                    size,
                    ARGB.multiplyAlpha(colour, alpha));
            pose.popMatrix();
        }
    }

    /**
     * Both layers use the enlarged copy's grid. The glow has seven extra art pixels on each side.
     * Its texture coordinates use the same factor so that the sampler reads the same cut.
     */
    private record Layer(Identifier texture, int size, int pad) {}

    private record Copy(Identifier outline, Layer fill, Layer glow) {
        private Copy(int factor) {
            this(
                    Constants.modLoc("textures/gui/synthesis/embryo_outline_" + factor + "x.png"),
                    new Layer(
                            Constants.modLoc(
                                    "textures/gui/synthesis/embryo_fill_" + factor + "x.png"),
                            SIZE * factor,
                            0),
                    new Layer(GLOW, GLOW_SIZE * factor, (GLOW_MARGIN - MARGIN) * factor));
        }
    }
}
