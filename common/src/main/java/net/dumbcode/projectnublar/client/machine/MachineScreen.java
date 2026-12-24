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
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.tooltip.BelowOrAboveWidgetTooltipPositioner;
import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import net.minecraft.client.gui.screens.inventory.tooltip.MenuTooltipPositioner;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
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
 *   <li>nothing right of its frame (D531). A fault shows in the screen's own status text, such
 *       as the Processor's status chip, in the status panel and in the hover box. The screen
 *       narrates its top issue's words ({@link #updateNarrationState});</li>
 *   <li>the tooltips of the tab row and the screen's own content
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
    /** The colour of the vanilla container labels. */
    protected static final int LABEL_COLOUR = 0xFF404040;

    /** Vanilla draws the inventory label 12 px above the first row of inventory slots. */
    private static final int INVENTORY_LABEL_GAP = 12;
    /** The room right of a full-width label, as left of it on a vanilla screen. */
    private static final int LABEL_RIGHT_MARGIN = 8;

    /** The cut texts of the labels that do not fit, measured in this screen's font. */
    private final TextFit.CutCache cutLabels = new TextFit.CutCache(text -> this.font.width(text));
    private int lastMouseX;
    private int lastMouseY;
    private @Nullable StatusBarWidget statusBar;
    private @Nullable TabBarWidget tabBar;
    /** Draws the texts in the hover frame, one at a time; made in {@link #init()}. */
    private @Nullable MachineTooltip tooltip;
    /** This frame's answer of {@link #contentTooltip}. */
    private @Nullable Component contentText;
    private @Nullable FocusTip focusTip;
    private @Nullable BelowOrAboveWidgetTooltipPositioner focusPositioner;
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
     * Places the screen, then adds the status bar left of its frame and the tab row above it. The
     * game calls this again after a window resize. In a window with no room beside the frame, the
     * status bar stays inside the window and lies over the frame's edge.
     * <p>
     * It calls {@link #frameLeft()} to place the two parts.
     */
    @Override
    protected void init() {
        super.init();
        this.topPos = screenTop(this.height, this.imageHeight);
        // A resource reload lays the screen out again and can change the font, so cut again.
        this.cutLabels.clear();
        this.tooltip = new MachineTooltip(this.font);
        int frameLeft = frameLeft();
        this.statusBar = addRenderableWidget(new StatusBarWidget(
                statusBarLeft(frameLeft), this.topPos, this.imageHeight,
                MachineSprites.STATUS_BAR, MachineSprites.STATUS_BAR_FILL,
                MachineSprites.STATUS_BAR_TICK, this::energyPerMille, this::machineRuns));
        // A resize clears the widgets, so the old row is gone already.
        this.tabBar = null;
        showTabs(this.menu.tabs());
    }

    /** Reserves room for tabs even before the first link arrives. A taller panel stays centred. */
    static int screenTop(int windowHeight, int screenHeight) {
        int spare = windowHeight - screenHeight;
        return Math.max(spare / 2, Math.min(TabBarWidget.CLOSED_HEIGHT, spare));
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
        this.tabBar = addWidget(new TabBarWidget(frameLeft(), this.topPos, rowTabs,
                openIndex, this::selectTab));
    }

    /**
     * Returns the left edge of the machine's frame art, which the status bar and the tab row sit
     * against: {@code leftPos}. A screen whose frame is narrower than its slot area in a small
     * window returns the frame's own edge.
     */
    protected int frameLeft() {
        return this.leftPos;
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
     * Keeps the mouse position for {@link #label}, then draws the screen and, last,
     * the tooltip in the Nublar hover frame
     * ({@link #extractWidgetTooltip}). A subclass that draws after {@code super} draws in the
     * tooltip's stratum.
     */
    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
            float partialTick) {
        this.lastMouseX = mouseX;
        this.lastMouseY = mouseY;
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
     *   <li>the tab row's texts win over this one;</li>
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

    /** Returns the focused row's tooltip, or null to use the pointer. */
    protected @Nullable FocusTip contentFocusTip() {
        return null;
    }

    /** Shows the slot's item tooltip only when neither focus nor content supplies a text. */
    @Override
    protected void extractTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        FocusTip focused = contentFocusTip();
        if (focused != this.focusTip) {
            this.focusTip = focused;
            this.focusPositioner = focused == null ? null
                    : new BelowOrAboveWidgetTooltipPositioner(focused.row());
        }
        if (focused != null) {
            return;
        }
        this.contentText = contentTooltip(mouseX, mouseY);
        if (this.contentText == null) {
            super.extractTooltip(graphics, mouseX, mouseY);
        }
    }

    /**
     * Draws one text in the Nublar hover frame. Keyboard focus takes precedence over the tab
     * and content under a stationary pointer.
     */
    private void extractWidgetTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        if (this.tooltip == null) {
            return;
        }
        if (this.focusTip != null && this.focusPositioner != null) {
            this.tooltip.show(this.focusTip.text());
            this.tooltip.extract(graphics, this.focusPositioner, mouseX, mouseY);
            return;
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

    /** Darkens the world and draws the tabs before {@link #extractMachine} covers their bases. */
    @Override
    public final void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
            float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        // The menu replaces the list. Refresh before drawing so hover uses this frame's row.
        List<MachineTabsPayload.Tab> tabs = this.menu.tabs();
        if (tabs != this.shownTabs) {
            showTabs(tabs);
        }
        if (this.tabBar != null) {
            this.tabBar.extractRenderState(graphics, mouseX, mouseY, partialTick);
        }
        extractMachine(graphics, partialTick, mouseX, mouseY);
    }

    /**
     * Draws the machine's own art, behind the slots and labels, in screen coordinates
     * ({@code leftPos} and {@code topPos} give the screen's corner).
     *
     * @param graphics    the draw target
     * @param partialTick the length of the last frame in ticks, not the part of a tick; a moving
     *     part of a screen keeps its own clock
     *     ({@link net.dumbcode.projectnublar.client.sequencer.screen.SequencerScreen#frameSeconds})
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
     * Returns false for a click on the status bar or a tab of the tab row, so a click there does
     * not throw the carried stack, as a click on the screen's own background does not.
     */
    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY, int left, int top) {
        return super.hasClickedOutside(mouseX, mouseY, left, top)
                && !isOn(this.statusBar, mouseX, mouseY)
                && !isOn(this.tabBar, mouseX, mouseY);
    }

    private static boolean isOn(@Nullable AbstractWidget widget, double mouseX, double mouseY) {
        return widget != null && widget.isMouseOver(mouseX, mouseY);
    }

    /**
     * Adds one hint to the screen's narration: the top issue's words and the screen's own state
     * text ({@link #stateNarration}), so a fault reaches the narration on every page of the screen
     * (D354, D531). It calls {@link #stateNarration}.
     */
    @Override
    protected final void updateNarrationState(NarrationElementOutput output) {
        super.updateNarrationState(output);
        Component hint = withFault(this.menu.data(MachineMenu.DATA_ISSUES), stateNarration());
        if (hint != null) {
            output.add(NarratedElementType.HINT, hint);
        }
    }

    /**
     * Returns the screen's own state text for the narration, such as its status chip's text, or
     * null for none, which is what this method returns. The base adds the top issue's words when
     * this text does not name them.
     */
    protected @Nullable Component stateNarration() {
        return null;
    }

    /**
     * Returns the narration hint of a screen: the top issue's words, then the state text; only the
     * state text when it names the issue already, as a fault chip does; only the issue's words
     * when the state text is empty.
     *
     * @param issueMask the machine's issue mask, one bit per {@link MachineIssue}
     * @param state     the screen's own state text, or null for none
     * @return the hint, or null when there is neither an issue nor a state text
     */
    static @Nullable Component withFault(int issueMask, @Nullable Component state) {
        MachineIssue top = MachineIssue.top(issueMask);
        boolean noState = state == null || state.getString().isEmpty();
        if (top == null) {
            return noState ? null : state;
        }
        Component fault = Component.translatable(top.translationKey());
        if (noState) {
            return fault;
        }
        return state.getString().contains(fault.getString())
                ? state
                : CommonComponents.joinForNarration(fault, state);
    }
}
