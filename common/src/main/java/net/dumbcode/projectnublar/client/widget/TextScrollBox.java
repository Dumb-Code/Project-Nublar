package net.dumbcode.projectnublar.client.widget;

import net.dumbcode.projectnublar.gui.widget.EditBox;
import net.dumbcode.projectnublar.gui.widget.ScrollingButtonListWidget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * Lines of text in a box that scrolls with the mouse wheel. A bordered box draws the Nublar text
 * box frame (D289); text taller than the box shows a Nublar scroll bar at its right edge.
 */
public class TextScrollBox extends AbstractWidget {
    private static final int LINE_HEIGHT = 10;
    private List<Component> text;
    private int scroll = 0;
    private boolean isBordered = false;
    private int backgroundColor = -1;

    public TextScrollBox(int x, int y, int width, int height, List<Component> text) {
        super(x, y, width, height, Component.empty());
        this.text = text;
    }

    public void setBackgroundColor(int color) {
        this.backgroundColor = color;
    }

    /**
     * Sets whether the box draws its frame sprite.
     *
     * @param isBordered {@code true} to draw the frame
     */
    public void setBordered(boolean isBordered) {
        this.isBordered = isBordered;
    }

    /** Shows new lines from the first one on. */
    public void setText(List<Component> text) {
        this.text = text;
        this.scroll = 0;
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor guiGraphics, int i, int i1, float v) {

        if (isBordered) {
            guiGraphics.blitSprite(RenderPipelines.GUI_TEXTURED, EditBox.FRAME_SPRITE,
                    getX(), getY(), getWidth(), getHeight());
        }
        guiGraphics.enableScissor(getX() + (isBordered ? 1 : 0), getY() + (isBordered ? 1 : 0), getX() + getWidth() - (isBordered ? 1 : 0), getY() + getHeight() - (isBordered ? 1 : 0));
        if (backgroundColor != -1) {
            guiGraphics.fill(getX()+1, getY()+1, getX() + getWidth()-1, getY() + getHeight()-1, backgroundColor);
        }
        int y = getY() + 3;
        for (Component component : text) {
            guiGraphics.text(Minecraft.getInstance().font, component, getX() + 3, y + scroll, 0xFFFFFFFF);
            y += LINE_HEIGHT;
        }
        guiGraphics.disableScissor();
        // The content is the lines plus the 2 px that the scroll range in mouseScrolled leaves.
        ScrollingButtonListWidget.extractScrollBar(guiGraphics, this,
                text.size() * LINE_HEIGHT + 2, -scroll);
    }

    @Override
    public boolean mouseScrolled(double $$0, double $$1, double scrollX, double $$2) {
        int maxScroll = text.size() * -LINE_HEIGHT + getHeight() - 2;
        scroll = Math.min(0, Math.max(maxScroll, scroll + (int) $$2));
        return super.mouseScrolled($$0, $$1, scrollX, $$2);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput narrationElementOutput) {

    }
}
