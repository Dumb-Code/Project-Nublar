package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.IntConsumer;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.block.entity.SequencerMenu;
import net.dumbcode.projectnublar.client.machine.FocusTip;
import net.dumbcode.projectnublar.client.machine.MachineScreen;
import net.dumbcode.projectnublar.container.CloneDisplaySlot;
import net.dumbcode.projectnublar.gui.TextFit;
import net.dumbcode.projectnublar.gui.motion.Easing;
import net.dumbcode.projectnublar.gui.motion.ExactSpring;
import net.dumbcode.projectnublar.gui.motion.MotionSettings;
import net.dumbcode.projectnublar.gui.widget.MarkerLine;
import net.dumbcode.projectnublar.gui.widget.SlotPopup;
import net.dumbcode.projectnublar.network.c2s.BasePickPayload;
import net.dumbcode.projectnublar.network.s2c.ColourTrialPayload;
import net.dumbcode.projectnublar.platform.Services;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import org.jetbrains.annotations.Nullable;

/**
 * The Sequencer screen frame: the art of {@code gui/sequencer.png}, the "PN" logo with the ring
 * arcs that turn one turn in 20 s by frame time, and three tabs (Sequence, Edit and Synthesis). The
 * chosen tab draws the brighter tab shape and a bold name, and a cyan line under its name slides to
 * a new tab on the marker spring. The framework's {@link MachineScreen} adds the status bar and the
 * linked-machine tabs.
 *
 * <p>The frame hosts three {@link SequencerPage}s and shows one at a time. A click on a tab shows
 * the new page in the same frame and tells the server through {@code clickMenuButton} with the ids
 * of {@link SequencerMenu.MenuButton}; the page slides about 10 px and its art fades in on top of
 * it. Text does not fade. In a window narrower than 351 px the frame is 320 px wide ({@link
 * SequencerFrameLayout}). All three tabs use their narrow layouts in that frame. The screen places
 * each part in {@link #init()} on open and resize. With reduced motion the rings stand still and
 * every motion ends at once.
 *
 * <p>The slot rule of the screen before the framework stays here: a click on a display slot opens
 * its machine slot with the player inventory in a {@link SlotPopup} over the dimmed page, and a
 * click outside closes it. While the pop-up is open the display slots are off, so the dim covers
 * them too. Client thread only.
 */
public final class SequencerScreen extends MachineScreen<SequencerMenu> {
    private static final int TAB_SEQUENCE = 0;
    private static final int TAB_EDIT = 1;
    private static final int TAB_SYNTHESIS = 2;
    private static final int RING_COUNT = 5;
    private static final int RING_SHEET_COLUMNS = 3;

    /** The distance that a new page slides in from (spec: about 10 px). */
    private static final int PAGE_SLIDE_PIXELS = 10;

    private static final int NAME_COLOUR = 0xFFFFFFFF;
    private static final int NO_BUTTON = -1;

    /**
     * The pop-up's box: where the screen before the framework drew its inventory overlay, around
     * the machine slot and the player inventory.
     */
    private static final int POPUP_LEFT = 87;

    private static final int POPUP_TOP = 31;
    private static final int POPUP_WIDTH = 176;
    private static final int POPUP_HEIGHT = 136;

    /** A clicked slot's box, where the pop-up outline starts: the mock-up's 21 px slot box. */
    private static final int SLOT_BOX_INSET = 3;

    private static final int SLOT_BOX_SIZE = 21;
    private static final String POPUP_KEY = "gui." + Constants.MODID + ".sequencer.popup.";
    private static final double NANOS_PER_SECOND = 1.0e9;

    /** The fade of a tab's hover light: the approved mock-up's hover spring (900, 1). */
    private static final ExactSpring.Tuning HOVER_FADE = new ExactSpring.Tuning(900, 1);

    /** A hover light below this strength is not drawn. */
    private static final float HOVER_VISIBLE = 0.01F;

    private final List<SequencerPage> pages;
    private final EditPage editPage;
    private final CoveredWidgets covered = new CoveredWidgets();
    private final MarkerLine marker =
            new MarkerLine(SequencerSprites.MARKER_LINE, SequencerFrameLayout.MARKER_HEIGHT);

    /** The widgets of the pages, which the slot rule switches off while a slot is open. */
    private final List<AbstractWidget> pageWidgets = new ArrayList<>();

    private final SlotPopup popup = new SlotPopup(SequencerWidgetLooks.POPUP);
    private final RightDrag rightDrag = new RightDrag();

    /** The screen's corner, which the menu's slot places are relative to; set in init. */
    private ScreenRectangle slotOrigin = ScreenRectangle.empty();

    /** The eleven display slots, which the pop-up switches off while it is open. */
    private final List<Slot> displaySlots;

    /** The display slots that were on when the pop-up opened: the page draws their items dimmed. */
    private final List<Slot> dimmedSlots = new ArrayList<>();

    private final TabButton[] tabButtons = new TabButton[SequencerFrameLayout.TAB_COUNT];
    private final Component[] fullNames = new Component[SequencerFrameLayout.TAB_COUNT];
    private final Component[] names = new Component[SequencerFrameLayout.TAB_COUNT];
    private final Component[] boldNames = new Component[SequencerFrameLayout.TAB_COUNT];
    private final int[] boldNameWidths = new int[SequencerFrameLayout.TAB_COUNT];
    private final int[] nameWidths = new int[SequencerFrameLayout.TAB_COUNT];
    private final boolean[] nameCut = new boolean[SequencerFrameLayout.TAB_COUNT];

    /** The strength of each tab's hover light, 0 to 1. */
    private final ExactSpring[] tabHover = {
        new ExactSpring(HOVER_FADE, 0),
        new ExactSpring(HOVER_FADE, 0),
        new ExactSpring(HOVER_FADE, 0)
    };

    /** The mouse button whose release belongs to a click that only closed the pop-up. */
    private int swallowedButton = NO_BUTTON;

    /** Mouse motion alone does not change Minecraft's last input type. */
    private boolean keyboardTips;

    private int currentTab = TAB_SEQUENCE;
    private boolean narrow;
    private int frameX;
    private int dimNameColour;
    private long lastFrameNanos;
    private double frameSeconds;
    private Easing.@Nullable Tween pageChange;
    private int pageSlideDirection;
    private int pageOffset;
    private int pageArtColour = NAME_COLOUR;

    /**
     * Makes the screen and its three pages.
     *
     * @param menu the Sequencer's menu
     * @param inventory the player's inventory
     * @param title the screen title
     */
    public SequencerScreen(SequencerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        // Another world can give its menu the id of one that a lost connection left open.
        EditView.clear();
        this.editPage = new EditPage(this);
        this.pages =
                List.of(
                        new SequencePage(this, new LegacyEntityPreview()),
                        this.editPage,
                        new SynthesisPage(this));
        // The menu starts with every machine and inventory slot off; only the Sequence tab's
        // display slots show at first.
        menu.waterInputDisplaySlot.setActive(false);
        menu.boneMatterInputDisplaySlot.setActive(false);
        menu.sugarInputDisplaySlot.setActive(false);
        menu.plantMatterInputDisplaySlot.setActive(false);
        menu.embryoInputDisplaySlot.setActive(false);
        menu.synthesisOutputDisplaySlot.setActive(false);
        menu.chipDisplaySlot.setActive(false);
        menu.tankDisplaySlot.setActive(false);
        this.displaySlots =
                List.of(
                        menu.storageDisplaySlot,
                        menu.dnaInputDisplaySlot,
                        menu.emptyVialOutputDisplaySlot,
                        menu.waterInputDisplaySlot,
                        menu.boneMatterInputDisplaySlot,
                        menu.sugarInputDisplaySlot,
                        menu.plantMatterInputDisplaySlot,
                        menu.embryoInputDisplaySlot,
                        menu.synthesisOutputDisplaySlot,
                        menu.chipDisplaySlot,
                        menu.tankDisplaySlot);
    }

    /**
     * Places the frame for the window width, adds the tab buttons and lays out the three pages,
     * then shows the chosen one. The game calls it on open and after each resize.
     */
    @Override
    protected void init() {
        super.init();
        this.keyboardTips = isLastInputKeyboard();
        this.pageWidgets.clear();
        this.covered.uncover();
        this.narrow = SequencerFrameLayout.isNarrow(this.width);
        this.frameX = frameLeft();
        this.dimNameColour = MotionSettings.contrast().dimText();
        this.slotOrigin = new ScreenRectangle(this.leftPos, this.topPos, 0, 0);
        this.popup.place(
                new ScreenRectangle(
                        this.leftPos + POPUP_LEFT,
                        this.topPos + POPUP_TOP,
                        POPUP_WIDTH,
                        POPUP_HEIGHT),
                this.width,
                this.height);
        for (int tab = 0; tab < SequencerFrameLayout.TAB_COUNT; tab++) {
            layOutTab(tab);
        }
        this.marker.place(
                markerX(this.currentTab),
                this.topPos + SequencerFrameLayout.MARKER_TOP,
                SequencerFrameLayout.markerWidth(this.boldNameWidths[this.currentTab]));
        for (SequencerPage page : this.pages) {
            page.init(this.leftPos, this.topPos, this.narrow);
        }
        showCurrentPage();
    }

    /** Fits a tab's name to the tab (D353) in its plain and bold forms and adds its button. */
    private void layOutTab(int tab) {
        Component full = Component.translatable(nameKey(tab));
        String text = full.getString();
        int room = SequencerFrameLayout.TAB_NAME_WIDTH;
        String plain = TextFit.fit(text, room, this.font::width);
        String bold = TextFit.fit(text, room, part -> this.font.width(boldText(part)));
        this.fullNames[tab] = full;
        this.names[tab] = Component.literal(plain);
        this.boldNames[tab] = boldText(bold);
        this.nameWidths[tab] = this.font.width(this.names[tab]);
        this.boldNameWidths[tab] = this.font.width(this.boldNames[tab]);
        this.nameCut[tab] = !bold.equals(text) || !plain.equals(text);
        this.tabButtons[tab] =
                addWidget(
                        new TabButton(
                                this.frameX + SequencerFrameLayout.tabHitX(tab, this.narrow),
                                this.topPos + SequencerFrameLayout.TAB_HIT_TOP,
                                full,
                                tab,
                                this::selectTab));
    }

    private static String nameKey(int tab) {
        String page =
                switch (tab) {
                    case TAB_SEQUENCE -> "sequence";
                    case TAB_EDIT -> "edit";
                    case TAB_SYNTHESIS -> "synthesis";
                    default -> throw new IndexOutOfBoundsException("no tab " + tab);
                };
        return "gui_tab." + Constants.MODID + "." + page;
    }

    private static Component boldText(String text) {
        return Component.literal(text).withStyle(ChatFormatting.BOLD);
    }

    private int markerX(int tab) {
        return this.frameX
                + SequencerFrameLayout.markerX(tab, this.narrow, this.boldNameWidths[tab]);
    }

    /**
     * Hides every other page, then shows the chosen one. An open pop-up stays open over a page
     * whose machine slot is still on, for example after a resize, and closes when the hidden pages
     * switched it off.
     */
    private void showCurrentPage() {
        for (int tab = 0; tab < this.pages.size(); tab++) {
            if (tab != this.currentTab) {
                this.pages.get(tab).onHidden();
            }
        }
        this.pages.get(this.currentTab).onShown();
        if (!showInventory()) {
            this.popup.close(this.frameSeconds);
        } else {
            hideDisplaySlots();
            this.covered.cover(this.pageWidgets);
        }
    }

    /**
     * Shows a tab's page in this frame and tells the server. It closes an open pop-up, which the
     * keyboard can leave this way. A new tab starts the page slide and the line's move.
     */
    private void selectTab(int tab) {
        closePopup();
        int previous = this.currentTab;
        this.currentTab = tab;
        showCurrentPage();
        Minecraft.getInstance()
                .gameMode
                .handleInventoryButtonClick(this.menu.containerId, buttonOf(tab).getId());
        if (previous == tab) {
            return;
        }
        this.pageSlideDirection = tab > previous ? 1 : -1;
        this.pageChange =
                new Easing.Tween(
                        this.frameSeconds, Easing.TAB_CHANGE_SECONDS, Easing.EMPHASIZED_DECELERATE);
        this.marker.moveTo(
                markerX(tab), SequencerFrameLayout.markerWidth(this.boldNameWidths[tab]));
        // The motion plays on top of the new state, from this frame on.
        stepPageChange();
    }

    /** Opens the Edit tab in its Advanced view, where the player edits an isolated gene. */
    void openGeneEditor() {
        this.editPage.chooseAdvanced();
        selectTab(TAB_EDIT);
    }

    private static SequencerMenu.MenuButton buttonOf(int tab) {
        return switch (tab) {
            case TAB_SEQUENCE -> SequencerMenu.MenuButton.SEQUENCE_TAB;
            case TAB_EDIT -> SequencerMenu.MenuButton.EDIT_TAB;
            case TAB_SYNTHESIS -> SequencerMenu.MenuButton.SYNTH_TAB;
            default -> throw new IndexOutOfBoundsException("no tab " + tab);
        };
    }

    /** Moves the frame clock, the line and the page slide on by one frame, then draws. */
    @Override
    public void extractRenderState(
            GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        long now = System.nanoTime();
        double stepSeconds =
                this.lastFrameNanos == 0 ? 0 : (now - this.lastFrameNanos) / NANOS_PER_SECOND;
        this.lastFrameNanos = now;
        this.frameSeconds += stepSeconds;
        this.marker.step(stepSeconds);
        stepPageChange();
        stepTabHover(mouseX, mouseY, stepSeconds);
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

    /**
     * Fades each tab's hover light towards on while the mouse is on the tab or the keyboard focus
     * is on it, and towards off otherwise.
     */
    private void stepTabHover(int mouseX, int mouseY, double stepSeconds) {
        boolean keyboard = isLastInputKeyboard();
        for (int tab = 0; tab < SequencerFrameLayout.TAB_COUNT; tab++) {
            TabButton button = this.tabButtons[tab];
            boolean lit =
                    button != null
                            && (button.isMouseOver(mouseX, mouseY)
                                    || (keyboard && button.isFocused()));
            this.tabHover[tab].set(lit ? 1 : 0);
            this.tabHover[tab].step(stepSeconds);
        }
    }

    /** Works out the page's slide offset and the alpha of its art for this frame. */
    private void stepPageChange() {
        Easing.Tween change = this.pageChange;
        if (change == null) {
            return;
        }
        double progress = change.progress(this.frameSeconds);
        this.pageOffset =
                (int) Math.round(PAGE_SLIDE_PIXELS * this.pageSlideDirection * (1 - progress));
        this.pageArtColour = ARGB.white((float) progress);
        if (change.isDone(this.frameSeconds)) {
            this.pageChange = null;
            this.pageOffset = 0;
            this.pageArtColour = NAME_COLOUR;
        }
    }

    /**
     * Draws the frame art, the rings and logo, the tabs, then the shown page, whose slot pop-up
     * dims all of them.
     */
    @Override
    protected void extractMachine(
            GuiGraphicsExtractor graphics, float partialTick, int mouseX, int mouseY) {
        if (this.narrow) {
            extractNarrowFrame(graphics);
        } else {
            extractWideFrame(graphics);
        }
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED,
                SequencerSprites.TAB_SELECTED,
                this.frameX + SequencerFrameLayout.tabShapeX(this.currentTab, this.narrow),
                this.topPos + SequencerFrameLayout.TAB_TOP,
                SequencerFrameLayout.TAB_SHAPE_WIDTH,
                SequencerFrameLayout.TAB_SHAPE_HEIGHT);
        extractTabHover(graphics);
        extractTabNames(graphics);
        graphics.pose().pushMatrix();
        graphics.pose().translate(this.pageOffset, 0);
        this.pages.get(this.currentTab).extract(graphics, mouseX, mouseY, partialTick);
        graphics.pose().popMatrix();
    }

    /** Draws the hover light over each tab whose light is on or fading. */
    private void extractTabHover(GuiGraphicsExtractor graphics) {
        for (int tab = 0; tab < SequencerFrameLayout.TAB_COUNT; tab++) {
            float strength = (float) this.tabHover[tab].value();
            if (strength < HOVER_VISIBLE) {
                continue;
            }
            graphics.blitSprite(
                    RenderPipelines.GUI_TEXTURED,
                    SequencerSprites.TAB_HOVER,
                    this.frameX + SequencerFrameLayout.tabShapeX(tab, this.narrow),
                    this.topPos + SequencerFrameLayout.TAB_TOP,
                    SequencerFrameLayout.TAB_SHAPE_WIDTH,
                    SequencerFrameLayout.TAB_SHAPE_HEIGHT,
                    ARGB.white(Math.min(1F, strength)));
        }
    }

    /** Draws the tab names and the line under the chosen one. */
    private void extractTabNames(GuiGraphicsExtractor graphics) {
        for (int tab = 0; tab < SequencerFrameLayout.TAB_COUNT; tab++) {
            boolean chosen = tab == this.currentTab;
            int nameWidth = chosen ? this.boldNameWidths[tab] : this.nameWidths[tab];
            graphics.text(
                    this.font,
                    chosen ? this.boldNames[tab] : this.names[tab],
                    this.frameX + SequencerFrameLayout.nameX(tab, this.narrow, nameWidth),
                    this.topPos + SequencerFrameLayout.TAB_TOP,
                    chosen ? NAME_COLOUR : this.dimNameColour,
                    true);
        }
        this.marker.extract(graphics);
    }

    @Override
    protected @Nullable FocusTip contentFocusTip() {
        if (!this.keyboardTips || showInventory()) {
            return null;
        }
        return getFocused() instanceof ScrollingRows<?> list
                ? list.focusTip()
                : this.pages.get(this.currentTab).focusTip();
    }

    /**
     * Returns the full name of a tab whose name is cut, else the shown page's text. An open slot
     * pop-up covers both, so there is no text then.
     */
    @Override
    protected @Nullable Component contentTooltip(int mouseX, int mouseY) {
        if (showInventory()) {
            return null;
        }
        for (int tab = 0; tab < SequencerFrameLayout.TAB_COUNT; tab++) {
            if (this.nameCut[tab] && this.tabButtons[tab].isMouseOver(mouseX, mouseY)) {
                return this.fullNames[tab];
            }
        }
        return this.pages.get(this.currentTab).tooltip(mouseX, mouseY);
    }

    /**
     * Returns the left edge of the frame art: in a narrow window the 320 px frame in the middle of
     * the 351 px page area, so the status bar and the tab row sit against it.
     */
    @Override
    protected int frameLeft() {
        return SequencerFrameLayout.frameLeft(this.leftPos, this.width);
    }

    private void extractWideFrame(GuiGraphicsExtractor graphics) {
        int width = SequencerFrameLayout.WIDE_WIDTH;
        int height = SequencerFrameLayout.HEIGHT;
        frameBlit(graphics, this.frameX, this.topPos, 0, 0, width, height);
        extractRings(graphics, this.frameX + width / 2F);
        frameBlit(graphics, this.frameX, this.topPos, 0, height, width, height);
    }

    /**
     * Draws the 320 px frame as the approved mock-up does: the two outer halves of the art, the
     * rings and logo in the new middle, then the tab shapes, the two cyan lines and the corner
     * piece of the art's top layer, each at its new place.
     */
    private void extractNarrowFrame(GuiGraphicsExtractor graphics) {
        int half = SequencerFrameLayout.HALF_WIDTH;
        int height = SequencerFrameLayout.HEIGHT;
        int left = this.frameX;
        int top = this.topPos;
        frameBlit(graphics, left, top, SequencerFrameLayout.halfSourceU(0), 0, half, height);
        frameBlit(graphics, left + half, top, SequencerFrameLayout.halfSourceU(1), 0, half, height);
        extractRings(graphics, left + half);
        for (int tab = 0; tab < SequencerFrameLayout.TAB_COUNT; tab++) {
            frameBlit(
                    graphics,
                    left + SequencerFrameLayout.tabShapeX(tab, true),
                    top + SequencerFrameLayout.TAB_TOP,
                    SequencerFrameLayout.tabSourceU(tab),
                    height + SequencerFrameLayout.TAB_TOP,
                    SequencerFrameLayout.TAB_SHAPE_WIDTH,
                    SequencerFrameLayout.TAB_SHAPE_HEIGHT);
        }
        // The cyan lines of the top layer at y 19 and 183, cut to the narrow frame, and the
        // corner piece at the bottom right, moved left by the 31 px that the frame drops.
        frameBlit(graphics, left + 8, top + 19, 8, height + 19, 304, 1);
        frameBlit(graphics, left + 8, top + 183, 8, height + 183, 304, 1);
        frameBlit(graphics, left + 294, top + 186, 325, height + 186, 18, 9);
    }

    private static void frameBlit(
            GuiGraphicsExtractor graphics, int x, int y, int u, int v, int width, int height) {
        graphics.blit(
                RenderPipelines.GUI_TEXTURED,
                SequencerSprites.FRAME,
                x,
                y,
                u,
                v,
                width,
                height,
                SequencerSprites.FRAME_TEXTURE_WIDTH,
                SequencerSprites.FRAME_TEXTURE_HEIGHT);
    }

    /**
     * Draws the five ring arcs, turned in turn one way and the other, and the "PN" logo, centred on
     * {@code centreX} and the frame's middle row.
     */
    private void extractRings(GuiGraphicsExtractor graphics, float centreX) {
        int size = SequencerFrameLayout.RING_SIZE;
        float centreY = this.topPos + SequencerFrameLayout.HEIGHT / 2F;
        float angle =
                Mth.DEG_TO_RAD
                        * (float)
                                SequencerFrameLayout.ringAngleDegrees(
                                        this.frameSeconds, MotionSettings.reducedMotion());
        SynthesisMotionClock motion = this.pages.get(this.currentTab).motion(this.frameSeconds);
        var rings = SequencerSprites.CENTER;
        int ringColour = 0xFFFFFFFF;
        int logoColour = 0xFFFFFFFF;
        if (motion != null) {
            SynthesisPage.extractStart(
                    graphics, motion, this.narrow, this.frameX, this.topPos, centreX, centreY);
            rings = SynthesisPage.WHITE_RINGS;
            ringColour = SynthesisPage.ringColour(motion);
            logoColour = ARGB.white((float) motion.logoAlpha());
        }
        for (int ring = 0; ring < RING_COUNT; ring++) {
            graphics.pose().pushMatrix();
            graphics.pose().translate(centreX, centreY);
            float turn = angle;
            if (motion != null) {
                turn += (float) motion.extraTurn(ring);
                float scale = (float) motion.ringScale(ring);
                graphics.pose().scale(scale, scale);
            }
            graphics.pose().rotate(ring % 2 == 0 ? turn : -turn);
            graphics.pose().translate(-size / 2F, -size / 2F);
            graphics.blit(
                    RenderPipelines.GUI_TEXTURED,
                    rings,
                    0,
                    0,
                    (ring % RING_SHEET_COLUMNS) * size,
                    (ring / RING_SHEET_COLUMNS) * size,
                    size,
                    size,
                    SequencerSprites.CENTER_TEXTURE_WIDTH,
                    SequencerSprites.CENTER_TEXTURE_HEIGHT,
                    ringColour);
            graphics.pose().popMatrix();
        }
        int logo = SequencerFrameLayout.LOGO_SIZE;
        graphics.blit(
                RenderPipelines.GUI_TEXTURED,
                SequencerSprites.CENTER,
                (int) (centreX - logo / 2F),
                this.topPos + (SequencerFrameLayout.HEIGHT - logo) / 2,
                2 * size,
                size,
                logo,
                logo,
                SequencerSprites.CENTER_TEXTURE_WIDTH,
                SequencerSprites.CENTER_TEXTURE_HEIGHT,
                logoColour);
    }

    /** Draws no title and no inventory title, as the screen before the framework. */
    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        // The frame art has no room for them; the tabs name the page.
    }

    /**
     * Draws no slots while the open pop-up waits for its outline. The slots stay active and accept
     * clicks.
     */
    @Override
    protected void extractSlot(GuiGraphicsExtractor graphics, Slot slot, int mouseX, int mouseY) {
        if (!this.popup.isOpen() || this.popup.isContentShown(this.frameSeconds)) {
            super.extractSlot(graphics, slot, mouseX, mouseY);
        }
    }

    @Override
    public void mouseMoved(double x, double y) {
        this.keyboardTips = false;
        super.mouseMoved(x, y);
    }

    /**
     * Gives a click to the open pop-up first ({@link #endsAtPopup}). With no pop-up open, the shown
     * page and the widgets take the click, and a widget under a right press holds its drag.
     */
    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        this.keyboardTips = false;
        // A new press of the button: the release of the last one never came (a loading overlay).
        this.rightDrag.press(event, null);
        if (event.button() == this.swallowedButton) {
            this.swallowedButton = NO_BUTTON;
        }
        if (showInventory()) {
            return endsAtPopup(event) || super.mouseClicked(event, doubleClick);
        }
        if (this.pages.get(this.currentTab).mouseClicked(event)) {
            return true;
        }
        boolean taken = super.mouseClicked(event, doubleClick);
        this.rightDrag.press(event, getFocused());
        return taken;
    }

    /** Applies {@link SequencerFrameLayout#popupClick}; returns true when the click ends here. */
    private boolean endsAtPopup(MouseButtonEvent event) {
        double x = event.x() - this.leftPos;
        double y = event.y() - this.topPos;
        int frameX = Mth.floor(event.x()) - this.frameX;
        int hit = SequencerFrameLayout.tabAt(frameX, Mth.floor(y), this.narrow);
        int tab = event.button() == 0 ? hit : SequencerFrameLayout.NO_TAB;
        boolean outside = SequencerFrameLayout.isOutsideInventory(x, y);
        boolean inFrame = SequencerFrameLayout.isInFrame(x, y);
        var click = SequencerFrameLayout.popupClick(outside, inFrame, tab);
        switch (click) {
            case TO_POPUP -> {
                return false;
            }
            case OPEN_TAB -> selectTab(tab);
            case CLOSE, CLOSE_AND_PASS -> dismissPopup();
        }
        if (click == SequencerFrameLayout.PopupClick.CLOSE_AND_PASS) {
            return false;
        }
        this.swallowedButton = event.button();
        return true;
    }

    /**
     * Switches every machine slot and the player inventory off and closes the pop-up. When a slot
     * was open, the page widgets that its pop-up switched off take their own flags back, as when
     * its display slot closes it ({@link #toggleSlotExclusive}): the shown page takes input again
     * (lead, 2026-12-13) and a hidden page's widget stays off.
     */
    private void closePopup() {
        SequencerMenu menu = this.menu;
        this.covered.uncover();
        menu.inventorySlots.forEach(slot -> menu.setActive(slot, false));
        for (Slot display : this.displaySlots) {
            menu.setActive(menu.getSlot(display.getContainerSlot()), false);
        }
        this.popup.close(this.frameSeconds);
    }

    private void dismissPopup() {
        closePopup();
        this.pages.get(this.currentTab).onShown();
    }

    /** Returns true for Escape or the player's inventory key. */
    static boolean isCloseKey(KeyEvent event) {
        return isCloseKey(event, key -> Minecraft.getInstance().options.keyInventory.matches(key));
    }

    static boolean isCloseKey(KeyEvent event, Predicate<KeyEvent> inventoryKey) {
        return event.isEscape() || inventoryKey.test(event);
    }

    /** Closes only the top window, even when a focused widget also uses the inventory key. */
    @Override
    public boolean keyPressed(KeyEvent event) {
        this.keyboardTips = true;
        boolean closeKey = isCloseKey(event);
        if (closeKey && showInventory()) {
            dismissPopup();
            return true;
        }
        if (this.pages.get(this.currentTab).keyPressed(event)) {
            return true;
        }
        if (closeKey) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        return this.rightDrag.drag(event, dragX, dragY)
                || (this.getFocused() != null
                        && this.isDragging()
                        && event.button() == 0
                        && this.getFocused().mouseDragged(event, dragX, dragY))
                || super.mouseDragged(event, dragX, dragY);
    }

    /**
     * Ends the release of a click that only closed the pop-up: the game would put a carried stack
     * into the slot under the pointer.
     */
    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (this.rightDrag.release(event)) {
            return true;
        }
        if (event.button() == this.swallowedButton) {
            this.swallowedButton = NO_BUTTON;
            return true;
        }
        this.pages.get(this.currentTab).mouseReleased(event);
        return super.mouseReleased(event);
    }

    /**
     * Gives the wheel to the widget under the pointer, such as the species list. The vanilla
     * container screen gives it only to the item in a slot.
     */
    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        this.keyboardTips = false;
        Optional<GuiEventListener> child = getChildAt(mouseX, mouseY);
        return child.isPresent()
                ? child.get().mouseScrolled(mouseX, mouseY, scrollX, scrollY)
                : super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    /**
     * Returns no child while a slot is under the pointer, so the slot takes the click, as on
     * 1.20.1. 26.2 {@code ContainerEventHandler.mouseClicked} ends the click at the first child
     * under the pointer even when that child ignores it, and the slot is then never clicked: the
     * Edit tab's animal list covers the Synthesis tab's Bone Matter and Plant Matter squares. Only
     * active slots count as hovered, and the Edit tab has none, so its sliders and dinosaur list
     * keep their clicks. The scroll wheel uses the same lookup, so a scroll over a slot does not
     * reach a widget.
     */
    @Override
    public Optional<GuiEventListener> getChildAt(double mouseX, double mouseY) {
        // Vanilla field behind NeoForge's getHoveredSlot(); common compiles against vanilla.
        return this.hoveredSlot != null ? Optional.empty() : super.getChildAt(mouseX, mouseY);
    }

    /**
     * Clicking a display slot toggles its real slot and deactivates the rest of its tab group; the
     * player inventory mirrors the toggled slot's state and every page widget is disabled while it
     * is open. A shift-click moves the machine slot's stack to the inventory and opens no pop-up;
     * vanilla stops at a display slot, which cannot be picked up.
     */
    @Override
    protected void slotClicked(
            @Nullable Slot clickedSlot, int slotId, int mouseButton, ContainerInput clickType) {
        SequencerMenu menu = this.menu;
        if (clickType == ContainerInput.QUICK_MOVE && clickedSlot instanceof CloneDisplaySlot) {
            Slot machineSlot = menu.getSlot(clickedSlot.getContainerSlot());
            super.slotClicked(machineSlot, machineSlot.index, mouseButton, clickType);
            return;
        }
        if (clickedSlot == menu.storageDisplaySlot) {
            toggleSlotExclusive(menu.storageSlot);
        } else if (clickedSlot == menu.dnaInputDisplaySlot) {
            toggleSlotExclusive(menu.dnaInputSlot);
        } else if (clickedSlot == menu.emptyVialOutputDisplaySlot) {
            toggleSlotExclusive(menu.emptyVialOutputSlot);
        } else if (clickedSlot == menu.waterInputDisplaySlot) {
            toggleSlotExclusive(menu.waterInputSlot);
        } else if (clickedSlot == menu.boneMatterInputDisplaySlot) {
            toggleSlotExclusive(menu.boneMatterInputSlot);
        } else if (clickedSlot == menu.sugarInputDisplaySlot) {
            toggleSlotExclusive(menu.sugarInputSlot);
        } else if (clickedSlot == menu.plantMatterInputDisplaySlot) {
            toggleSlotExclusive(menu.plantMatterInputSlot);
        } else if (clickedSlot == menu.embryoInputDisplaySlot) {
            toggleSlotExclusive(menu.embryoInputSlot);
        } else if (clickedSlot == menu.synthesisOutputDisplaySlot) {
            toggleSlotExclusive(menu.synthesisOutputSlot);
        } else if (clickedSlot == menu.chipDisplaySlot) {
            toggleSlotExclusive(menu.chipSlot);
        } else if (clickedSlot == menu.tankDisplaySlot) {
            toggleSlotExclusive(menu.tankSlot);
        }
        // A click outside the screen has no slot, and List.of refuses null in contains.
        if (clickedSlot != null && this.displaySlots.contains(clickedSlot)) {
            showPopup(clickedSlot);
        }

        super.slotClicked(clickedSlot, slotId, mouseButton, clickType);
    }

    /**
     * Opens the pop-up from a clicked display slot when its machine slot is now open, with the
     * page's display slots off under the dim, or closes it.
     */
    private void showPopup(Slot display) {
        if (!showInventory()) {
            this.popup.close(this.frameSeconds);
            return;
        }
        this.popup.open(
                popupTitle(display),
                new ScreenRectangle(
                        this.leftPos + display.x - SLOT_BOX_INSET,
                        this.topPos + display.y - SLOT_BOX_INSET,
                        SLOT_BOX_SIZE,
                        SLOT_BOX_SIZE),
                this.frameSeconds);
        hideDisplaySlots();
    }

    /**
     * Switches the display slots off while the pop-up is open. The game draws an active slot over
     * the dim, so {@link #extractSlotPopup} draws the items of the shown page's slots under it.
     */
    private void hideDisplaySlots() {
        this.dimmedSlots.clear();
        for (Slot slot : this.displaySlots) {
            if (slot.isActive()) {
                this.dimmedSlots.add(slot);
            }
            this.menu.setActive(slot, false);
        }
    }

    /** Returns the title of the pop-up for a display slot. */
    private Component popupTitle(Slot display) {
        SequencerMenu menu = this.menu;
        if (display == menu.storageDisplaySlot) {
            return Component.translatable(POPUP_KEY + "drive");
        }
        if (display == menu.dnaInputDisplaySlot) {
            return Component.translatable(POPUP_KEY + "sample");
        }
        if (display == menu.emptyVialOutputDisplaySlot) {
            return Component.translatable(POPUP_KEY + "leftover");
        }
        String key = SynthesisPage.KEY + "popup.";
        if (display == menu.waterInputDisplaySlot) {
            return Component.translatable(key + "water");
        }
        if (display == menu.boneMatterInputDisplaySlot) {
            return Component.translatable(key + "bone_matter");
        }
        if (display == menu.sugarInputDisplaySlot) {
            return Component.translatable(key + "sugar");
        }
        if (display == menu.plantMatterInputDisplaySlot) {
            return Component.translatable(key + "plant_matter");
        }
        if (display == menu.embryoInputDisplaySlot) {
            return Component.translatable(key + "embryo");
        }
        if (display == menu.synthesisOutputDisplaySlot) {
            return Component.translatable(key + "result");
        }
        if (display == menu.chipDisplaySlot) {
            return Component.translatable(key + "chip");
        }
        if (display == menu.tankDisplaySlot) {
            return Component.translatable(key + "tank");
        }
        return Component.empty();
    }

    /**
     * Draws the slot pop-up, its dim and its outline. The shown page calls it last, so the dim
     * covers the page and the items of its slots.
     *
     * @param graphics the draw target
     */
    void extractSlotPopup(GuiGraphicsExtractor graphics) {
        if (this.popup.isOpen()) {
            for (int i = 0; i < this.dimmedSlots.size(); i++) {
                Slot slot = this.dimmedSlots.get(i);
                int x = this.leftPos + slot.x;
                int y = this.topPos + slot.y;
                graphics.item(slot.getItem(), x, y);
                graphics.itemDecorations(this.font, slot.getItem(), x, y);
            }
        }
        this.popup.extract(
                graphics, this.font, this.menu.slots, this.slotOrigin, this.frameSeconds);
    }

    /** Returns true after a key press: the focused control then shows its hover light. */
    boolean isLastInputKeyboard() {
        return this.minecraft.getLastInputType().isKeyboard();
    }

    /** Returns the frame time in seconds: the clock of the screen's motion. */
    double frameSeconds() {
        return this.frameSeconds;
    }

    /**
     * Returns the open pop-up's title and the shown page's state, such as the status chip's text,
     * for the narration of the screen.
     */
    @Override
    protected @Nullable Component stateNarration() {
        Component state = this.pages.get(this.currentTab).narration();
        boolean hasState = !state.getString().isEmpty();
        boolean hasTitle = this.popup.isOpen() && !this.popup.title().getString().isEmpty();
        if (hasTitle && hasState) {
            return CommonComponents.joinForNarration(this.popup.title(), state);
        }
        if (hasTitle) {
            return this.popup.title();
        }
        return hasState ? state : null;
    }

    private void toggleSlotExclusive(Slot toggled) {
        SequencerMenu menu = this.menu;
        boolean open = !toggled.isActive();
        for (int index = 0; index < SequencerMachine.SLOT_COUNT; index++) {
            Slot machineSlot = menu.getSlot(index);
            menu.setActive(machineSlot, machineSlot == toggled && open);
        }
        menu.inventorySlots.forEach(slot -> menu.setActive(slot, open));
        if (open) {
            this.covered.cover(this.pageWidgets);
        } else {
            this.covered.uncover();
        }
    }

    /** Updates every page once per client tick. */
    @Override
    protected void containerTick() {
        for (SequencerPage page : this.pages) {
            page.containerTick();
        }
    }

    /** Returns true while a machine slot is open, so the player inventory shows over the page. */
    boolean showInventory() {
        for (Slot display : this.displaySlots) {
            if (this.menu.getSlot(display.getContainerSlot()).isActive()) {
                return true;
            }
        }
        return false;
    }

    /**
     * Returns the colour for the art of the shown page: white, with an alpha that rises from 0 to 1
     * while the page fades in after a tab change.
     */
    int pageArtColour() {
        return this.pageArtColour;
    }

    /**
     * Adds a page's widget that the page draws itself.
     *
     * @param widget the widget
     * @param <T> the widget type
     * @return the widget
     */
    <T extends AbstractWidget> T addPageWidget(T widget) {
        this.pageWidgets.add(widget);
        return addWidget(widget);
    }

    /** Sends the Edit tab's data made on the screen's view now; returns the send's number. */
    public int sendUpdate(DinoData data) {
        return sendUpdate(data, EditView.version());
    }

    /** Sends the Edit tab's data made on view {@code viewVersion} ({@link EditView#send}). */
    public int sendUpdate(DinoData data, int viewVersion) {
        return EditView.send(data, this.menu.pos(), viewVersion);
    }

    /** Sends a base pick, or Begin with one, to this Sequencer ({@link BasePickPayload}). */
    void sendBasePick(@Nullable EntityType<?> picked, boolean begin) {
        var pick =
                new BasePickPayload(
                        this.menu.pos(), Optional.ofNullable(picked), begin, EditView.version());
        Services.NETWORK.sendToServer(pick);
    }

    /** Sends Begin for the dinosaur that the screen shows ({@link EditCandidate#baseOfBegin}). */
    void sendBegin() {
        sendBasePick(this.editPage.candidate().baseOfBegin(), true);
    }

    /** Hands the server's colour try to the Edit page of the open Sequencer screen (Task 20). */
    public static void acceptColourTrial(ColourTrialPayload trial) {
        if (Minecraft.getInstance().gui.screen() instanceof SequencerScreen screen) {
            screen.editPage.acceptColourTrial(trial);
        }
    }

    @Override
    public void onClose() {
        // Before super.onClose(): it sends the container close packet, and the server takes no edit
        // after that.
        this.editPage.candidate().sendWaiting();
        super.onClose();
    }

    @Override
    public void removed() {
        LocalPlayer player = this.minecraft.player;
        EditView.leave(player != null && player.containerMenu == this.menu);
        super.removed();
    }

    /** Returns the left edge of the 351 px screen, where the pages draw. */
    public int leftPos() {
        return this.leftPos;
    }

    /** Returns the top edge of the screen. */
    public int topPos() {
        return this.topPos;
    }

    /**
     * One tab of the frame: a click or Enter on it shows its page. The frame draws its shape and
     * name; the button only takes input and narrates "Sequence tab".
     */
    private static final class TabButton extends AbstractButton {
        private final int tab;
        private final IntConsumer onSelect;

        TabButton(int x, int y, Component name, int tab, IntConsumer onSelect) {
            super(
                    x,
                    y,
                    SequencerFrameLayout.TAB_HIT_WIDTH,
                    SequencerFrameLayout.TAB_HIT_HEIGHT,
                    name);
            this.tab = tab;
            this.onSelect = onSelect;
        }

        @Override
        public void onPress(InputWithModifiers input) {
            this.onSelect.accept(this.tab);
        }

        /** Draws nothing: the frame draws the tab under the slots and its name over them. */
        @Override
        protected void extractContents(
                GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
            // The frame draws the tab.
        }

        /** Plays no sound, as the tab boxes of the screen before the frame did not. */
        @Override
        public void playDownSound(SoundManager soundManager) {
            // No click sound on a tab.
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            output.add(
                    NarratedElementType.TITLE,
                    Component.translatable("gui.narrate.tab", getMessage()));
        }
    }
}
