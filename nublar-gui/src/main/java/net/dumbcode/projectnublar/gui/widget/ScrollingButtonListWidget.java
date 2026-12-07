package net.dumbcode.projectnublar.gui.widget;

import net.dumbcode.projectnublar.gui.NublarGuiConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * A list of buttons that scrolls with the mouse wheel. When the buttons are taller than the list,
 * a thin Nublar scroll bar (D289) shows at its right edge, inside the list.
 */
public class ScrollingButtonListWidget<T extends GuiEventListener> extends ParentWidget<T> {
    /** The track of a scroll bar, nine-sliced to the list height. */
    public static final Identifier SCROLL_TRACK_SPRITE =
            Identifier.fromNamespaceAndPath(NublarGuiConstants.MODID, "widget/scroll_track");
    /** The thumb of a scroll bar, nine-sliced to its length. */
    public static final Identifier SCROLL_THUMB_SPRITE =
            Identifier.fromNamespaceAndPath(NublarGuiConstants.MODID, "widget/scroll_thumb");
    /** The thumb while the mouse is over the list: ribbed, not only another colour (D354). */
    public static final Identifier SCROLL_THUMB_HIGHLIGHTED_SPRITE =
            Identifier.fromNamespaceAndPath(NublarGuiConstants.MODID,
                    "widget/scroll_thumb_highlighted");
    /** Width of the scroll bar in GUI pixels (start value: the style reference's bar width). */
    public static final int SCROLL_BAR_WIDTH = 4;
    /** Shortest thumb in GUI pixels: its two slanted ends take 3 px each. */
    static final int MIN_THUMB_HEIGHT = 8;
    /** How far one wheel step scrolls, in GUI pixels. */
    private static final int WHEEL_STEP = 10;
    public int currentY = 0;
    public int scroll = 0;
    private List<AbstractButton> buttons = new ArrayList<>();

    public ScrollingButtonListWidget(@Nullable T parent, int pX, int pY, int pWidth, int pHeight, Component pMessage) {
        super(parent, pX, pY, pWidth, pHeight, pMessage);
    }

    /** Removes every button and scrolls back to the top. */
    public void clearButtons() {
        buttons.forEach(this::removeWidget);
        buttons.clear();
        currentY = 0;
        scroll = 0;
    }

    public List<AbstractButton> getButtons(){
        return buttons;
    }
    public int size(){
        return buttons.size();
    }
    public void addButton(AbstractButton button) {
        addButton(button, false);
    }

    public void addButton(AbstractButton button, boolean matchWidth) {
        addButton(button, matchWidth, 2);
    }

    /**
     * Adds a button below the last one. With {@code matchWidth} the button spans the list less
     * the padding on both sides and the scroll bar with its 1 px gap, so the bar never covers it.
     */
    public void addButton(AbstractButton button, boolean matchWidth, int padding) {
        button.setX(this.getX() + padding);
        button.setY(this.getY() + currentY + scroll);
        if (matchWidth) {
            button.setWidth(this.width - padding * 2 - SCROLL_BAR_WIDTH - 1);
        }
        buttons.add(button);
        currentY += button.getHeight() + 1;
        this.addRenderableWidget(button);
    }

    @Override
    public boolean doesScissor() {
        return true;
    }

    @Override
    public void init(boolean rebuild) {

    }

    /** Scrolls by 10 px for each wheel step, from the first button to the last one. */
    @Override
    public boolean mouseScrolled(double pMouseX, double pMouseY, double pScrollX, double pDelta) {
        int lowest = Math.min(0, getHeight() - currentY);
        int target = Mth.clamp(scroll + (int) (pDelta * WHEEL_STEP), lowest, 0);
        int change = target - scroll;
        buttons.forEach(button -> button.setY(button.getY() + change));
        scroll = target;
        return super.mouseScrolled(pMouseX, pMouseY, pScrollX, pDelta);
    }

    @Override
    protected void renderBackground(GuiGraphicsExtractor pGuiGraphics, int pMouseX, int pMouseY, float pPartialTick) {

    }

    @Override
    protected void renderForeground(GuiGraphicsExtractor pGuiGraphics, int pMouseX, int pMouseY, float pPartialTick) {
        extractScrollBar(pGuiGraphics, this, currentY, -scroll);
    }

    /**
     * Draws a scroll bar 1 px inside the right edge of a widget whose content is taller than the
     * widget; draws nothing when the content fits. The thumb is highlighted while the widget is
     * hovered, because the wheel scrolls it from anywhere over it.
     *
     * @param graphics the screen's graphics
     * @param widget the scrolling widget; the bar fills its height less 1 px at the top and bottom
     * @param contentHeight the full height of the content, in GUI pixels
     * @param scrolledPixels how far the content is scrolled down, in GUI pixels
     */
    public static void extractScrollBar(GuiGraphicsExtractor graphics, AbstractWidget widget,
            int contentHeight, int scrolledPixels) {
        int viewHeight = widget.getHeight();
        int trackHeight = viewHeight - 2;
        if (contentHeight <= viewHeight || trackHeight < MIN_THUMB_HEIGHT) {
            return;
        }
        int x = widget.getX() + widget.getWidth() - SCROLL_BAR_WIDTH - 1;
        int y = widget.getY() + 1;
        int thumbHeight = Mth.clamp(trackHeight * viewHeight / contentHeight,
                MIN_THUMB_HEIGHT, trackHeight);
        int scrolled = Mth.clamp(scrolledPixels, 0, contentHeight - viewHeight);
        int thumbY = y + (trackHeight - thumbHeight) * scrolled / (contentHeight - viewHeight);
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, SCROLL_TRACK_SPRITE,
                x, y, SCROLL_BAR_WIDTH, trackHeight);
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED,
                widget.isHovered() ? SCROLL_THUMB_HIGHLIGHTED_SPRITE : SCROLL_THUMB_SPRITE,
                x, thumbY, SCROLL_BAR_WIDTH, thumbHeight);
    }
}
