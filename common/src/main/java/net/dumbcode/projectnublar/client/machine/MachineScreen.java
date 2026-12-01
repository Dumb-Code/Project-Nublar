package net.dumbcode.projectnublar.client.machine;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.ToIntFunction;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.gui.TextFit;
import net.dumbcode.projectnublar.gui.widget.StatusBarWidget;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.machine.MachineMenu;
import net.dumbcode.projectnublar.machine.layout.MachineLayout;
import net.dumbcode.projectnublar.machine.rule.MachineIssue;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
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
 *   <li>labels that fit their box ({@link #label}, D353): the title and the inventory title
 *       already use it.</li>
 * </ul>
 * A machine screen draws its own art in {@link #extractMachine} and its own labels in
 * {@code extractLabels}, after a call to {@code super}. A subclass that overrides {@link #init()}
 * calls {@code super.init()} first. Client thread only.
 *
 * @param <M> the machine's menu type
 */
public abstract class MachineScreen<M extends MachineMenu> extends AbstractContainerScreen<M> {
    /** The language key of a machine's progress text, "Working NN %"; its argument is a percent. */
    public static final String WORKING_KEY = "gui.projectnublar.machine.working";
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

    /** The width of a text in this screen's font, for {@link TextFit}. */
    private final ToIntFunction<String> textWidth = text -> this.font.width(text);
    private int lastMouseX;
    private int lastMouseY;
    private @Nullable StatusBarWidget statusBar;
    private @Nullable WarningTab warningTab;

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
     * Places the screen, then adds the status bar left of it and the warning tab right of it.
     * The game calls this again after a window resize.
     */
    @Override
    protected void init() {
        super.init();
        this.statusBar = addRenderableWidget(new StatusBarWidget(
                this.leftPos - StatusBarWidget.WIDTH, this.topPos, this.imageHeight,
                MachineSprites.STATUS_BAR, MachineSprites.STATUS_BAR_FILL,
                MachineSprites.STATUS_BAR_TICK, this::energyPerMille, this::machineRuns));
        int tabLeft = this.leftPos + this.imageWidth;
        this.warningTab = addRenderableWidget(new WarningTab(tabLeft, this.topPos + WARNING_TAB_TOP,
                this.width - tabLeft, this.font));
        this.warningTab.show(this.menu.data(MachineMenu.DATA_ISSUES));
    }

    /** Returns the stored energy in per-mille, as the server last sent it. */
    private int energyPerMille() {
        return this.menu.data(MachineMenu.DATA_ENERGY_PER_MILLE);
    }

    /** Returns true while a task of the machine advances, as the server last sent it. */
    private boolean machineRuns() {
        return (this.menu.data(MachineMenu.DATA_FLAGS) & MachineBlockEntity.FLAG_ACTIVE) != 0;
    }

    /** Keeps the mouse position for {@link #label} and the warning tab in step with the issues. */
    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
            float partialTick) {
        this.lastMouseX = mouseX;
        this.lastMouseY = mouseY;
        if (this.warningTab != null) {
            this.warningTab.show(this.menu.data(MachineMenu.DATA_ISSUES));
        }
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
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
     * A cut label loses the text's own style and makes its cut text each frame; only a font pack
     * that draws text wider than the box makes a cut.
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
        graphics.text(this.font, TextFit.fit(text.getString(), maxWidth, this.textWidth), x, y,
                colour, false);
        if (isHovering(x, y, maxWidth, this.font.lineHeight, this.lastMouseX, this.lastMouseY)) {
            graphics.setTooltipForNextFrame(this.font, text, this.lastMouseX, this.lastMouseY);
        }
    }

    /**
     * Returns false for a click on the status bar or the warning tab, so a click there does not
     * throw the carried stack, as a click on the screen's own background does not.
     */
    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY, int left, int top) {
        return super.hasClickedOutside(mouseX, mouseY, left, top)
                && !isOn(this.statusBar, mouseX, mouseY)
                && !isOn(this.warningTab, mouseX, mouseY);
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
        /** The room between the tab's edges and its text: the sprite's nine-slice border. */
        private static final int PADDING = 4;
        /** The room between the "!" and the issue's words. */
        private static final int MARK_GAP = 3;
        /** The text's top below the tab's top, so the 8 px glyphs sit in the middle. */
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
                setTooltip(null);
                return;
            }
            Component reason = Component.translatable(top.translationKey());
            int frame = PADDING + this.markWidth + MARK_GAP + PADDING;
            this.reasonText = TextFit.fit(reason.getString(), this.room - frame, this.font::width);
            setWidth(frame + this.font.width(this.reasonText));
            setMessage(reason);
            List<MachineIssue> issues = MachineIssue.inOrder(issueMask);
            List<Component> reasons = new ArrayList<>(issues.size());
            for (MachineIssue issue : issues) {
                reasons.add(Component.translatable(issue.translationKey()));
            }
            // The tab narrates the top issue itself, so the list adds no narration of its own.
            setTooltip(Tooltip.create(CommonComponents.joinLines(reasons), null));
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
