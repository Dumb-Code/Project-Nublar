package net.dumbcode.projectnublar.client.machine;

import java.util.List;
import java.util.Objects;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector2i;
import org.joml.Vector2ic;

/**
 * A machine screen's tooltip in the Nublar hover frame ({@link MachineSprites#HOVER_BOX},
 * nine-sliced), laid out as the hover box is: the frame's border is the padding and the lines are
 * {@link #LINE_STEP} px apart. A vanilla positioner places the text, so the box stands where the
 * vanilla tooltip stood, and {@link #place} keeps the whole frame on the screen.
 * <p>
 * The vanilla tooltip style hook ({@code Tooltip.create(message, component, style)}) cannot take
 * the hover frame: it draws {@code tooltip/<style>_background} and {@code _frame} sprites with a
 * margin that the hover frame does not have. So the screen draws this one after its own content.
 * <p>
 * Client thread only.
 */
final class MachineTooltip {
    /** The width at which a line wraps: vanilla's tooltip width. */
    private static final int MAX_WIDTH = 170;
    /** The step from one line to the next, in GUI pixels: vanilla's tooltip line step. */
    private static final int LINE_STEP = 10;
    private static final int TEXT_COLOUR = 0xFFFFFFFF;

    private final Font font;
    /** The text that {@link #lines} hold; null until the first {@link #show}. */
    private @Nullable Component text;
    private List<FormattedCharSequence> lines = List.of();
    private int textWidth;

    MachineTooltip(Font font) {
        this.font = Objects.requireNonNull(font, "font");
    }

    /**
     * Sets the text to draw. Wraps it only when it is another text object than the last one, so
     * pass the same object each frame.
     */
    void show(Component text) {
        if (text == this.text) {
            return;
        }
        this.text = text;
        this.lines = this.font.split(text, MAX_WIDTH);
        int widest = 0;
        for (FormattedCharSequence line : this.lines) {
            widest = Math.max(widest, this.font.width(line));
        }
        this.textWidth = widest;
    }

    /**
     * Draws the text of the last {@link #show} in the hover frame, in a new stratum so that it
     * lies over everything that the screen drew before.
     *
     * @param graphics   the screen's graphics
     * @param positioner places the text's top-left corner, before {@link #place}
     * @param mouseX     the mouse x in GUI pixels
     * @param mouseY     the mouse y in GUI pixels
     */
    void extract(GuiGraphicsExtractor graphics, ClientTooltipPositioner positioner, int mouseX,
            int mouseY) {
        if (this.lines.isEmpty()) {
            return;
        }
        int border = MachineSprites.HOVER_BORDER;
        int textHeight = (this.lines.size() - 1) * LINE_STEP + this.font.lineHeight;
        int guiWidth = graphics.guiWidth();
        int guiHeight = graphics.guiHeight();
        Vector2ic origin = place(positioner.positionTooltip(guiWidth, guiHeight, mouseX, mouseY,
                this.textWidth, textHeight), this.textWidth, textHeight, guiWidth, guiHeight);
        graphics.nextStratum();
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, MachineSprites.HOVER_BOX,
                origin.x() - border, origin.y() - border, this.textWidth + 2 * border,
                textHeight + 2 * border);
        for (int i = 0; i < this.lines.size(); i++) {
            graphics.text(this.font, this.lines.get(i), origin.x(), origin.y() + i * LINE_STEP,
                    TEXT_COLOUR, true);
        }
    }

    /**
     * Returns the top-left corner of the text, moved so that the whole frame, the text plus
     * {@link MachineSprites#HOVER_BORDER} on each side, stays on the screen. The vanilla
     * positioners know only the text's size, and the default one has no limit at the top. Returns
     * {@code fromPositioner} itself when the frame fits there.
     *
     * @param fromPositioner the corner that the positioner gave
     * @param textWidth      the width of the widest line, in GUI pixels
     * @param textHeight     the height of all lines, in GUI pixels
     * @param guiWidth       the screen's width, in GUI pixels
     * @param guiHeight      the screen's height, in GUI pixels
     */
    static Vector2ic place(Vector2ic fromPositioner, int textWidth, int textHeight, int guiWidth,
            int guiHeight) {
        int border = MachineSprites.HOVER_BORDER;
        int x = border + HoverBoxOverlay.place(
                fromPositioner.x() - border, textWidth + 2 * border, guiWidth);
        int y = border + HoverBoxOverlay.place(
                fromPositioner.y() - border, textHeight + 2 * border, guiHeight);
        boolean fits = x == fromPositioner.x() && y == fromPositioner.y();
        return fits ? fromPositioner : new Vector2i(x, y);
    }
}
