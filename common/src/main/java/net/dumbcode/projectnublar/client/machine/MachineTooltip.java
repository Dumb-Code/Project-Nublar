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
import org.joml.Vector2ic;

/**
 * A machine screen's tooltip in the Nublar hover frame ({@link MachineSprites#HOVER_BOX},
 * nine-sliced), laid out as the hover box is: the frame's border is the padding and the lines are
 * {@link #LINE_STEP} px apart. A vanilla positioner places the text, so the box stands where the
 * vanilla tooltip stood.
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
     * @param positioner places the text's top-left corner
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
        Vector2ic origin = positioner.positionTooltip(graphics.guiWidth(), graphics.guiHeight(),
                mouseX, mouseY, this.textWidth, textHeight);
        graphics.nextStratum();
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, MachineSprites.HOVER_BOX,
                origin.x() - border, origin.y() - border, this.textWidth + 2 * border,
                textHeight + 2 * border);
        for (int i = 0; i < this.lines.size(); i++) {
            graphics.text(this.font, this.lines.get(i), origin.x(), origin.y() + i * LINE_STEP,
                    TEXT_COLOUR, true);
        }
    }
}
