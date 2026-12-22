package net.dumbcode.projectnublar.gui.widget;

import java.util.List;
import java.util.Objects;
import java.util.function.IntConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

/**
 * A row of tabs along the top edge of a screen, one per linked machine (G2). The first tab starts
 * at the row's left edge; the tabs are {@link #TAB_SPACING} px apart. Each tab is a sprite drawn
 * whole with {@code blitSprite}:
 * <ul>
 *   <li>a closed tab draws its inactive sprite at the top of the row;</li>
 *   <li>the open tab draws its taller active sprite {@link #OPEN_DROP} px lower;</li>
 *   <li>a tab that is not enabled (a machine out of reach) draws its inactive sprite at 55 %
 *       brightness and {@link #FAR_DROP} px lower than a closed tab, so its place marks it too
 *       (D475). It cannot be clicked, and its tooltip text says "Too far".</li>
 * </ul>
 * A click on a closed, enabled tab plays the vanilla click and calls {@code onSelect} with the
 * tab's index. A click on the open tab or a far tab does nothing, and no click on a tab reaches
 * what lies under it. The row draws no tooltip itself: {@link #hoveredTooltip} gives the text of
 * the tab under the mouse, and the screen draws it in its own frame. The narration names the tab
 * under the mouse, else the open one, and adds "Too far" for a far tab.
 * <p>
 * Draw the row before the screen's art. The frame covers the lower part of each sprite and
 * only the exposed part above the frame takes the mouse. Client thread only.
 */
public class TabBarWidget extends AbstractWidget {
    /** The width of every tab sprite in GUI pixels. */
    public static final int TAB_WIDTH = 28;
    /** The height of an inactive tab sprite in GUI pixels. */
    public static final int CLOSED_HEIGHT = 20;
    /** The height of an active tab sprite in GUI pixels. */
    public static final int OPEN_HEIGHT = 23;
    /** The distance in GUI pixels from one tab's left edge to the next one's: a 1 px gap. */
    public static final int TAB_SPACING = 29;
    /** How much lower than a closed tab the open tab stands, in GUI pixels. */
    public static final int OPEN_DROP = 2;
    /** How much lower than a closed tab a far tab stands, in GUI pixels (D475). */
    public static final int FAR_DROP = 3;
    /** The language key of the far tab's text, "Too far". */
    public static final String TOO_FAR_KEY = "gui.projectnublar.tab_bar.too_far";

    /** The colour that a far tab's sprite is multiplied by: 55 % of each channel (140 of 255). */
    private static final int FAR_TINT = 0xFF8C8C8C;

    private final List<Tab> tabs;
    private final int openIndex;
    private final IntConsumer onSelect;
    /** The tooltip text of each tab, by index, made once. */
    private final Component[] tooltips;
    /** The narration of each tab, by index, made once. */
    private final Component[] narrations;
    /** The tab under the mouse at the last frame; -1 for none. */
    private int hoveredIndex = -1;

    /**
     * Makes the row. Its box covers up to {@link #CLOSED_HEIGHT} px above the frame, starting
     * no higher than the window's top edge.
     *
     * @param left      the left edge of the first tab in GUI pixels
     * @param screenTop the screen's top edge in GUI pixels
     * @param tabs      the tabs, left to right
     * @param openIndex the index of the open machine's tab; -1 when no tab is open
     * @param onSelect  called with a tab's index when the player clicks a closed, enabled tab
     * @throws NullPointerException      if {@code tabs}, a tab or {@code onSelect} is null
     * @throws IllegalArgumentException  if {@code tabs} is empty
     * @throws IndexOutOfBoundsException if {@code openIndex} is neither -1 nor a tab's index
     */
    public TabBarWidget(int left, int screenTop, List<Tab> tabs, int openIndex,
            IntConsumer onSelect) {
        super(left, Math.max(0, screenTop - CLOSED_HEIGHT), rowWidth(tabs),
                Math.clamp(screenTop, 0, CLOSED_HEIGHT), Component.empty());
        this.tabs = List.copyOf(tabs);
        if (openIndex != -1) {
            Objects.checkIndex(openIndex, this.tabs.size());
        }
        this.openIndex = openIndex;
        this.onSelect = Objects.requireNonNull(onSelect, "onSelect");
        this.tooltips = new Component[this.tabs.size()];
        this.narrations = new Component[this.tabs.size()];
        Component tooFar = Component.translatable(TOO_FAR_KEY);
        for (int i = 0; i < this.tabs.size(); i++) {
            Tab tab = this.tabs.get(i);
            this.tooltips[i] = tab.enabled() ? tab.name() : tooFar;
            this.narrations[i] = tab.enabled()
                    ? tab.name()
                    : CommonComponents.joinForNarration(tab.name(), tooFar);
        }
    }

    private static int rowWidth(List<Tab> tabs) {
        if (tabs.isEmpty()) {
            throw new IllegalArgumentException("a tab bar needs at least one tab");
        }
        return (tabs.size() - 1) * TAB_SPACING + TAB_WIDTH;
    }

    /** Returns the top edge of tab {@code index} in GUI pixels. */
    private int tabTop(int index) {
        int closedTop = getY();
        if (index == this.openIndex) {
            return closedTop + OPEN_DROP;
        }
        return this.tabs.get(index).enabled() ? closedTop : closedTop + FAR_DROP;
    }

    /** Returns the index of the exposed tab at the point, or -1 for none. */
    private int tabAt(double mouseX, double mouseY) {
        double fromLeft = mouseX - getX();
        if (fromLeft < 0) {
            return -1;
        }
        int index = (int) (fromLeft / TAB_SPACING);
        if (index >= this.tabs.size() || fromLeft - index * TAB_SPACING >= TAB_WIDTH) {
            return -1;
        }
        return mouseY >= tabTop(index) && mouseY < getBottom() ? index : -1;
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
            float partialTick) {
        this.hoveredIndex = isHovered() ? tabAt(mouseX, mouseY) : -1;
        // A long row reaches past the frame. Show only the part that takes the mouse.
        graphics.enableScissor(getX(), getY(), getRight(), getBottom());
        for (int i = 0; i < this.tabs.size(); i++) {
            Tab tab = this.tabs.get(i);
            int x = getX() + i * TAB_SPACING;
            if (i == this.openIndex) {
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, tab.activeSprite(), x,
                        tabTop(i), TAB_WIDTH, OPEN_HEIGHT);
            } else if (tab.enabled()) {
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, tab.inactiveSprite(), x,
                        tabTop(i), TAB_WIDTH, CLOSED_HEIGHT);
            } else {
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, tab.inactiveSprite(), x,
                        tabTop(i), TAB_WIDTH, CLOSED_HEIGHT, FAR_TINT);
            }
        }
        graphics.disableScissor();
    }

    /**
     * Returns the tooltip text of the tab under the mouse at the last frame: the machine's name,
     * or "Too far" for a far tab. The same object comes back each frame for one tab.
     *
     * @return the text, or null when the mouse was on no tab
     */
    public @Nullable Component hoveredTooltip() {
        return this.hoveredIndex < 0 ? null : this.tooltips[this.hoveredIndex];
    }

    /** Returns true only over a tab's sprite, not over the gaps and the screen below the tabs. */
    @Override
    public boolean isMouseOver(double mouseX, double mouseY) {
        return isActive() && tabAt(mouseX, mouseY) >= 0;
    }

    /**
     * Takes a left click on a tab. A closed, enabled tab plays the vanilla click and calls
     * {@code onSelect}; the open tab and a far tab do nothing.
     *
     * @return true when the click was on a tab
     */
    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (!isActive() || !isValidClickButton(event.buttonInfo())) {
            return false;
        }
        int index = tabAt(event.x(), event.y());
        if (index < 0) {
            return false;
        }
        if (index != this.openIndex && this.tabs.get(index).enabled()) {
            playDownSound(Minecraft.getInstance().getSoundManager());
            this.onSelect.accept(index);
        }
        return true;
    }

    /** Narrates the tab under the mouse, else the open tab, with "Too far" for a far tab. */
    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        int index = this.hoveredIndex >= 0 ? this.hoveredIndex : this.openIndex;
        if (index >= 0) {
            output.add(NarratedElementType.TITLE, this.narrations[index]);
        }
    }

    /**
     * One tab of the row.
     *
     * @param activeSprite   the sprite of the open tab, {@link #TAB_WIDTH} × {@link #OPEN_HEIGHT}
     * @param inactiveSprite the sprite of a closed or far tab, {@link #TAB_WIDTH} ×
     *                       {@link #CLOSED_HEIGHT}
     * @param name           the machine's name, for the tooltip text and the narration
     * @param enabled        false for a machine out of reach: the tab is grey, lower and not
     *                       clickable
     */
    public record Tab(Identifier activeSprite, Identifier inactiveSprite, Component name,
            boolean enabled) {
        /**
         * Checks that no value is null.
         *
         * @throws NullPointerException if a sprite or the name is null
         */
        public Tab {
            Objects.requireNonNull(activeSprite, "activeSprite");
            Objects.requireNonNull(inactiveSprite, "inactiveSprite");
            Objects.requireNonNull(name, "name");
        }
    }
}
