package net.dumbcode.projectnublar.client.machine;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.gui.TextFit;
import net.dumbcode.projectnublar.gui.widget.StatusBarWidget;
import net.dumbcode.projectnublar.gui.widget.TabBarWidget;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.machine.MachineDefinition;
import net.dumbcode.projectnublar.machine.MachineDefinitions;
import net.dumbcode.projectnublar.machine.MachineMenu;
import net.dumbcode.projectnublar.machine.MachineRegistration;
import net.dumbcode.projectnublar.machine.layout.MachineLayout;
import net.dumbcode.projectnublar.machine.rule.MachineIssue;
import net.dumbcode.projectnublar.network.c2s.SwitchMachineTabPayload;
import net.dumbcode.projectnublar.network.s2c.MachineTabsPayload;
import net.dumbcode.projectnublar.platform.Services;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.tooltip.BelowOrAboveWidgetTooltipPositioner;
import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import net.minecraft.client.gui.screens.inventory.tooltip.MenuTooltipPositioner;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.Nullable;

/**
 * The base of every framework machine screen. The machine's layout record gives the screen size
 * and the place of the inventory label. The world behind the screen darkens through the vanilla
 * background call. Every position is worked out in {@link #init()}, which the game calls again
 * after a window resize, so the screen stays right.
 * <p>
 * Every machine screen has:
 * <ul>
 *   <li>the status bar outside the left edge, touching the screen and as high as it (G1): green
 *       for the stored energy, a red tick while the machine runs;</li>
 *   <li>the warning tab on the right outside edge while the machine has an issue: the
 *       {@code machine/warning_tab} sprite with a "!" and the top issue's words. Its tooltip lists
 *       every set issue in fault order and it narrates the top one, so a shape and a word carry
 *       the meaning, not the colour (D354);</li>
 *   <li>the tooltips of the warning tab, the tab row and the screen's own content
 *       ({@link #contentTooltip}) in the Nublar hover frame ({@link MachineTooltip}), drawn last,
 *       over the screen's content;</li>
 *   <li>labels that fit their box ({@link #label}, D353): the title and the inventory title
 *       already use it;</li>
 *   <li>the linked-machine tabs along the top-left outside edge, in chain order, the first one
 *       at the screen's left edge (G2), while the machine has two or more linked machines
 *       ({@code MachineMenu.tabs}). A click on another machine's tab asks the server to open
 *       that machine's menu ({@link SwitchMachineTabPayload}). The tab row is above the status
 *       bar, so they do not meet.</li>
 * </ul>
 * A machine screen draws its own art in {@link #extractMachine} and its own labels in
 * {@code extractLabels}, after a call to {@code super}. A subclass that overrides {@link #init()}
 * calls {@code super.init()} first. Client thread only.
 *
 * @param <M> the machine's menu type
 */
public abstract class MachineScreen<M extends MachineMenu> extends AbstractContainerScreen<M> {
    /** The language key of a machine's progress text, "Working NN %"; its argument is a percent. */
    public static final String WORKING_KEY = MachineBlockEntity.WORKING_KEY;
    /** The language key of a machine's progress text while no task runs, "Idle". */
    public static final String IDLE_KEY = MachineBlockEntity.IDLE_KEY;
    /** The sprite of the warning tab, nine-sliced to the tab's width (Task 13's art). */
    public static final Identifier WARNING_TAB_SPRITE = Constants.modLoc("machine/warning_tab");
    /** The colour of the vanilla container labels. */
    protected static final int LABEL_COLOUR = 0xFF404040;

    /** Vanilla draws the inventory label 12 px above the first row of inventory slots. */
    private static final int INVENTORY_LABEL_GAP = 12;
    /** The room right of a full-width label, as left of it on a vanilla screen. */
    private static final int LABEL_RIGHT_MARGIN = 8;
    /** The warning tab's top edge below the screen's top edge (start value). */
    private static final int WARNING_TAB_TOP = 20;

    /** The cut texts of the labels that do not fit, measured in this screen's font. */
    private final TextFit.CutCache cutLabels = new TextFit.CutCache(text -> this.font.width(text));
    private int lastMouseX;
    private int lastMouseY;
    private @Nullable StatusBarWidget statusBar;
    private @Nullable WarningTab warningTab;
    private @Nullable TabBarWidget tabBar;
    /** Draws the texts in the hover frame, one at a time; made in {@link #init()}. */
    private @Nullable MachineTooltip tooltip;
    /** This frame's answer of {@link #contentTooltip}. */
    private @Nullable Component contentText;
    /** The menu's tab list that {@link #tabBar} shows; null until the first {@link #showTabs}. */
    private @Nullable List<MachineTabsPayload.Tab> shownTabs;
    /** The master cell of each tab of {@link #tabBar}, by tab index. */
    private List<BlockPos> tabMasters = List.of();

    /**
     * Makes the screen with the size of the machine's layout.
     *
     * @param menu      the machine's menu
     * @param inventory the player's inventory
     * @param title     the screen title
     */
    protected MachineScreen(M menu, Inventory inventory, Component title) {
        super(menu, inventory, title, layout(menu).width(), layout(menu).height());
        MachineLayout layout = layout(menu);
        this.inventoryLabelX = layout.inventoryX();
        this.inventoryLabelY = layout.inventoryY() - INVENTORY_LABEL_GAP;
    }

    private static MachineLayout layout(MachineMenu menu) {
        return Objects.requireNonNull(menu, "menu").machine().definition().layout();
    }

    /**
     * Places the screen, then adds the status bar left of its frame, the warning tab right of the
     * frame and the tab row above it. The game calls this again after a window resize. In a window
     * with no room beside the frame, the status bar and the warning tab stay inside the window and
     * lie over the frame's edge.
     * <p>
     * It calls {@link #frameLeft()}, {@link #frameWidth()} and {@link #warningTabTopOverFrame()}
     * to place the three parts.
     */
    @Override
    protected void init() {
        super.init();
        // A resource reload lays the screen out again and can change the font, so cut again.
        this.cutLabels.clear();
        this.tooltip = new MachineTooltip(this.font);
        int frameLeft = frameLeft();
        this.statusBar = addRenderableWidget(new StatusBarWidget(
                statusBarLeft(frameLeft), this.topPos, this.imageHeight,
                MachineSprites.STATUS_BAR, MachineSprites.STATUS_BAR_FILL,
                MachineSprites.STATUS_BAR_TICK, this::energyPerMille, this::machineRuns));
        int frameRight = frameLeft + frameWidth();
        int tabLeft = warningTabLeft(frameRight, this.width, WarningTab.smallestWidth(this.font));
        int tabTop = tabLeft < frameRight ? warningTabTopOverFrame() : WARNING_TAB_TOP;
        this.warningTab = addRenderableWidget(new WarningTab(tabLeft, this.topPos + tabTop,
                this.width - tabLeft, this.font));
        this.warningTab.show(this.menu.data(MachineMenu.DATA_ISSUES));
        // A resize clears the widgets, so the old row is gone already.
        this.tabBar = null;
        showTabs(this.menu.tabs());
    }

    /**
     * Returns the left edge of the status bar: beside the frame, or at the window's edge when there
     * is no room, where the bar lies over the frame.
     *
     * @param frameLeft the left edge of the frame in GUI pixels
     */
    public static int statusBarLeft(int frameLeft) {
        return Math.max(0, frameLeft - StatusBarWidget.WIDTH);
    }

    /**
     * Returns the left edge of the warning tab: beside the frame, or as far left as the smallest
     * tab needs to stay in the window, where the tab lies over the frame.
     *
     * @param frameRight    the right edge of the frame in GUI pixels
     * @param windowWidth   the scaled window width in GUI pixels
     * @param smallestWidth the width of the tab with no room for words
     */
    public static int warningTabLeft(int frameRight, int windowWidth, int smallestWidth) {
        return Math.min(frameRight, windowWidth - smallestWidth);
    }

    /**
     * Returns the top edge of the warning tab, from the screen's top edge, in a window where the
     * tab lies over the frame's right edge: the same height as beside the frame. A screen with
     * something at that place returns a free one.
     */
    protected int warningTabTopOverFrame() {
        return WARNING_TAB_TOP;
    }

    /**
     * Builds the tab row for the menu's tabs, in place of the old one. With one tab or none, or
     * with a tab of a machine that this client does not know, it shows no row.
     */
    private void showTabs(List<MachineTabsPayload.Tab> tabs) {
        this.shownTabs = tabs;
        if (this.tabBar != null) {
            removeWidget(this.tabBar);
            this.tabBar = null;
        }
        if (tabs.size() < 2) {
            return;
        }
        List<TabBarWidget.Tab> rowTabs = new ArrayList<>(tabs.size());
        List<BlockPos> masters = new ArrayList<>(tabs.size());
        int openIndex = -1;
        BlockPos openMaster = this.menu.machine().getBlockPos();
        for (MachineTabsPayload.Tab tab : tabs) {
            MachineRegistration<?> registration = MachineDefinitions.get(tab.machine());
            if (registration == null) {
                Constants.LOG.warn("No machine named {} for the tab at {}", tab.machine(),
                        tab.master());
                return;
            }
            if (tab.master().equals(openMaster)) {
                openIndex = masters.size();
            }
            MachineDefinition definition = registration.definition();
            rowTabs.add(new TabBarWidget.Tab(definition.tabActive(), definition.tabInactive(),
                    registration.block().get().getName(), tab.inReach()));
            masters.add(tab.master());
        }
        this.tabMasters = List.copyOf(masters);
        this.tabBar = addRenderableWidget(new TabBarWidget(frameLeft(), this.topPos, rowTabs,
                openIndex, this::selectTab));
    }

    /**
     * Returns the left edge of the machine's frame art, which the status bar, the warning tab and
     * the tab row sit against: {@code leftPos}. A screen whose frame is narrower than its slot area
     * in a small window returns the frame's own edge.
     */
    protected int frameLeft() {
        return this.leftPos;
    }

    /**
     * Returns the width of the machine's frame art: {@code imageWidth}. See {@link #frameLeft()}.
     */
    protected int frameWidth() {
        return this.imageWidth;
    }

    /** Asks the server to open the menu of the machine of tab {@code index}. */
    private void selectTab(int index) {
        Services.NETWORK.sendToServer(
                new SwitchMachineTabPayload(this.menu.containerId, this.tabMasters.get(index)));
    }

    /** Returns the stored energy in per-mille, as the server last sent it. */
    private int energyPerMille() {
        return this.menu.data(MachineMenu.DATA_ENERGY_PER_MILLE);
    }

    /**
     * Returns true while a task of the machine advances, as the server last sent it: the progress
     * label shows "Working NN %" only then.
     */
    protected boolean machineRuns() {
        return (this.menu.data(MachineMenu.DATA_FLAGS) & MachineBlockEntity.FLAG_ACTIVE) != 0;
    }

    /**
     * Keeps the mouse position for {@link #label}, the warning tab in step with the issues and the
     * tab row in step with the menu's tabs, then draws the screen and, last, the tooltip in the
     * Nublar hover frame ({@link #extractWidgetTooltip}). A subclass that draws after
     * {@code super} draws in the tooltip's stratum.
     */
    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
            float partialTick) {
        this.lastMouseX = mouseX;
        this.lastMouseY = mouseY;
        if (this.warningTab != null) {
            this.warningTab.show(this.menu.data(MachineMenu.DATA_ISSUES));
        }
        // The menu replaces its list when new tabs arrive, so one compare finds a change.
        if (this.menu.tabs() != this.shownTabs) {
            showTabs(this.menu.tabs());
        }
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        extractWidgetTooltip(graphics, mouseX, mouseY);
    }

    /**
     * Returns the text to show in the Nublar hover frame beside the mouse, or null for none, which
     * is what this method returns. A screen that does not override it draws as before. The game
     * asks once per frame, after the slots are drawn, so {@code hoveredSlot} is the slot under the
     * mouse.
     * <p>
     * A "\n" in the text starts a new line, and a long line wraps. Return the same
     * {@code Component} object in each frame while the text stays the same. The tooltip reuses
     * the split lines until the object changes.
     * <p>
     * The order, so that two texts never show at once:
     * <ol>
     *   <li>the warning tab's and the tab row's texts win over this one;</li>
     *   <li>this text wins over the vanilla tooltip of the item in the hovered slot, which then
     *       does not show. Return null for a slot with an item to keep the item's tooltip.</li>
     * </ol>
     * The game asks with a carried stack too, when vanilla shows no item tooltip for most items.
     * The text sits beside the carried stack. It can overlap the stack if the window's left edge
     * pushes the tooltip inward. A screen that wants no text at that time checks
     * {@code menu.getCarried()} and returns null. Do not also call
     * {@code graphics.setTooltipForNextFrame} for the same place, and do not return a text on a
     * cut {@link #label}: the game would draw its own tooltip as well.
     *
     * @param mouseX the mouse x in GUI pixels
     * @param mouseY the mouse y in GUI pixels
     */
    protected @Nullable Component contentTooltip(int mouseX, int mouseY) {
        return null;
    }

    /** Shows the hovered slot's item tooltip, unless {@link #contentTooltip} gives a text. */
    @Override
    protected void extractTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        this.contentText = contentTooltip(mouseX, mouseY);
        if (this.contentText == null) {
            super.extractTooltip(graphics, mouseX, mouseY);
        }
    }

    /**
     * Draws one text in the Nublar hover frame: the warning tab's, else that of the tab under the
     * mouse, else {@link #contentTooltip}'s. It stands where the vanilla tooltip would: beside the
     * mouse, or below the warning tab while that has keyboard focus.
     */
    private void extractWidgetTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        if (this.tooltip == null) {
            return;
        }
        WarningTab warning = this.warningTab;
        Component warningText = warning == null || !warning.visible ? null : warning.tooltip();
        if (warningText != null) {
            boolean keyboard = !warning.isHovered() && warning.isFocused()
                    && this.minecraft.getLastInputType().isKeyboard();
            if (warning.isHovered() || keyboard) {
                // Vanilla makes a new positioner each frame too; it holds the widget's rectangle.
                this.tooltip.show(warningText);
                this.tooltip.extract(graphics, keyboard
                        ? new BelowOrAboveWidgetTooltipPositioner(warning.getRectangle())
                        : new MenuTooltipPositioner(warning.getRectangle()), mouseX, mouseY);
                return;
            }
        }
        TabBarWidget row = this.tabBar;
        Component tabText = row == null ? null : row.hoveredTooltip();
        if (tabText != null) {
            this.tooltip.show(tabText);
            this.tooltip.extract(graphics, new MenuTooltipPositioner(row.getRectangle()),
                    mouseX, mouseY);
            return;
        }
        if (this.contentText != null) {
            this.tooltip.show(this.contentText);
            this.tooltip.extract(graphics, DefaultTooltipPositioner.INSTANCE, mouseX, mouseY);
        }
    }

    /** Darkens the world behind the screen (the vanilla background call), then the machine art. */
    @Override
    public final void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
            float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        extractMachine(graphics, partialTick, mouseX, mouseY);
    }

    /**
     * Draws the machine's own art, behind the slots and labels, in screen coordinates
     * ({@code leftPos} and {@code topPos} give the screen's corner).
     *
     * @param graphics    the draw target
     * @param partialTick the part of the tick since the last game tick
     * @param mouseX      the mouse x in GUI pixels
     * @param mouseY      the mouse y in GUI pixels
     */
    protected abstract void extractMachine(GuiGraphicsExtractor graphics, float partialTick,
            int mouseX, int mouseY);

    /** Draws the title and the inventory title as labels that fit the screen's width. */
    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        label(graphics, this.title, this.titleLabelX, this.titleLabelY,
                this.imageWidth - this.titleLabelX - LABEL_RIGHT_MARGIN, LABEL_COLOUR);
        label(graphics, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY,
                this.imageWidth - this.inventoryLabelX - LABEL_RIGHT_MARGIN, LABEL_COLOUR);
    }

    /**
     * Draws a label that fits its box (D353). The text is measured with {@code Font.width} each
     * time. A text that fits is drawn as it is. A text that does not fit is cut to end in "…"
     * ({@link TextFit#fit}), and the full text shows as a tooltip while the mouse is on the box.
     * A cut happens when a wide font pack or a long translation makes the text wider than the
     * box. The cut text is made once per text object and box width and kept until the screen is
     * laid out again, so pass the same {@code Component} object each frame. A cut label loses the
     * text's own style.
     * <p>
     * The position is relative to the screen's top-left corner, as in {@code extractLabels},
     * where the game has moved the drawing origin to that corner; call it from there.
     *
     * @param graphics the draw target
     * @param text     the full text
     * @param x        the left edge, relative to the screen's left edge
     * @param y        the top edge, relative to the screen's top edge
     * @param maxWidth the width of the label's box in GUI pixels; leave a quarter of spare room
     *                 ({@link TextFit#roomFor}) where the layout has space
     * @param colour   the text colour, ARGB
     */
    protected void label(GuiGraphicsExtractor graphics, Component text, int x, int y, int maxWidth,
            int colour) {
        if (this.font.width(text) <= maxWidth) {
            graphics.text(this.font, text, x, y, colour, false);
            return;
        }
        graphics.text(this.font, this.cutLabels.fit(text, maxWidth), x, y, colour, false);
        if (isHovering(x, y, maxWidth, this.font.lineHeight, this.lastMouseX, this.lastMouseY)) {
            graphics.setTooltipForNextFrame(this.font, text, this.lastMouseX, this.lastMouseY);
        }
    }

    /**
     * Returns false for a click on the status bar, the warning tab or a tab of the tab row, so a
     * click there does not throw the carried stack, as a click on the screen's own background
     * does not.
     */
    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY, int left, int top) {
        return super.hasClickedOutside(mouseX, mouseY, left, top)
                && !isOn(this.statusBar, mouseX, mouseY)
                && !isOn(this.warningTab, mouseX, mouseY)
                && !isOn(this.tabBar, mouseX, mouseY);
    }

    private static boolean isOn(@Nullable AbstractWidget widget, double mouseX, double mouseY) {
        return widget != null && widget.isMouseOver(mouseX, mouseY);
    }

    /**
     * The warning tab on the right outside edge: hidden while the machine has no issue, else the
     * {@code machine/warning_tab} sprite with a "!" and the top issue's words, cut to the room up
     * to the window's right edge. It builds its texts only when the issue mask changes. It is not
     * clickable.
     */
    private static final class WarningTab extends AbstractWidget {
        /** The height of the tab, the sprite's own height. */
        private static final int HEIGHT = 20;
        /**
         * The room between the tab's edges and its text: the sprite's nine-slice border (start
         * value).
         */
        private static final int PADDING = 4;
        /** The room between the "!" and the issue's words (start value). */
        private static final int MARK_GAP = 3;
        /** The text's top below the tab's top, so 8 px glyphs sit in the middle (start value). */
        private static final int TEXT_TOP = 6;
        /** The mark of a fault (D354). */
        private static final String MARK = "!";
        private static final int TEXT_COLOUR = 0xFFFFFFFF;

        private final Font font;
        /** The room in GUI pixels from the tab's left edge to the window's right edge. */
        private final int room;
        private final int markWidth;
        /** The issue mask that the tab shows; -1 until the first {@link #show}. */
        private int shownMask = -1;
        private String reasonText = "";
        /** Every set issue in fault order, one per line; null while the tab is hidden. */
        private @Nullable Component tooltipText;

        /**
         * Returns the width of the tab with no room for words: its frame, the "!" and the "…" of a
         * cut reason, whose last pixel column is free and lies in the frame. A window with less
         * room right of the machine moves the tab left by the rest, over the machine's edge.
         */
        static int smallestWidth(Font font) {
            return PADDING + font.width(MARK) + MARK_GAP + font.width(TextFit.ELLIPSIS) - 1
                    + PADDING;
        }

        WarningTab(int x, int y, int room, Font font) {
            super(x, y, 0, HEIGHT, Component.empty());
            this.font = font;
            this.room = room;
            this.markWidth = font.width(MARK);
            this.visible = false;
        }

        /**
         * Shows the top issue of the mask, or hides the tab when no issue bit is set. Does nothing
         * when the mask has not changed.
         */
        void show(int issueMask) {
            if (issueMask == this.shownMask) {
                return;
            }
            this.shownMask = issueMask;
            MachineIssue top = MachineIssue.top(issueMask);
            this.visible = top != null;
            if (top == null) {
                this.tooltipText = null;
                return;
            }
            Component reason = Component.translatable(top.translationKey());
            int frame = PADDING + this.markWidth + MARK_GAP + PADDING;
            this.reasonText = TextFit.fit(reason.getString(), this.room - frame, this.font::width);
            setWidth(Math.min(this.room, frame + this.font.width(this.reasonText)));
            setMessage(reason);
            List<MachineIssue> issues = MachineIssue.inOrder(issueMask);
            List<Component> reasons = new ArrayList<>(issues.size());
            for (MachineIssue issue : issues) {
                reasons.add(Component.translatable(issue.translationKey()));
            }
            // The tab narrates the top issue itself, so the list adds no narration of its own.
            this.tooltipText = CommonComponents.joinLines(reasons);
        }

        /**
         * Returns the tooltip text: every set issue in fault order, one per line. The same object
         * comes back until the issues change.
         */
        @Nullable Component tooltip() {
            return this.tooltipText;
        }

        @Override
        protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX,
                int mouseY, float partialTick) {
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, WARNING_TAB_SPRITE, getX(), getY(),
                    getWidth(), getHeight());
            int textX = getX() + PADDING;
            int textY = getY() + TEXT_TOP;
            graphics.text(this.font, MARK, textX, textY, TEXT_COLOUR, true);
            graphics.text(this.font, this.reasonText, textX + this.markWidth + MARK_GAP, textY,
                    TEXT_COLOUR, true);
        }

        /** Takes no click, so a click on the tab does nothing. */
        @Override
        public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
            return false;
        }

        /** Narrates the top issue's words. */
        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            output.add(NarratedElementType.TITLE, getMessage());
        }
    }
}
