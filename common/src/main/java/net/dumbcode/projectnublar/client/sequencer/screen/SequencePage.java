package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.AnimalCard;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DnaState;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.block.entity.SequencerMenu;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.gui.motion.ContrastLevel;
import net.dumbcode.projectnublar.gui.motion.Easing;
import net.dumbcode.projectnublar.gui.motion.MotionSettings;
import net.dumbcode.projectnublar.gui.widget.EmptySlotIcon;
import net.dumbcode.projectnublar.gui.widget.EventMessage;
import net.dumbcode.projectnublar.gui.widget.MarkerLine;
import net.dumbcode.projectnublar.gui.widget.NextInputGlow;
import net.dumbcode.projectnublar.gui.widget.StatusChip;
import net.dumbcode.projectnublar.machine.MachineMenu;
import net.dumbcode.projectnublar.machine.rule.MachineIssue;
import net.dumbcode.projectnublar.machine.rule.MachineProgress;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * The Sequence tab, as {@code drawSeq} of the approved mock-up {@code
 * docs/mockups/2026-10-30-sequencer-m3e-mockup.html} draws it: the "Regular" and "Isolated" labels
 * with a line under the chosen view, the species list ({@link SpeciesList}) with the info card of
 * the animal under the pointer or selected ({@link InfoCard}), and the helix ({@link HelixTrack})
 * between the input slot and the leftover slot. {@code drawIso} of the mock-up is the other view
 * ({@link IsolatedView}): the gene list with the card of the selected gene.
 *
 * <p>Over them are the parts that let a player use the machine with no guide: one pulsing glow on
 * the input needed next, a faint icon in each empty slot with a label under the one needed next,
 * the status chip at the top right, and an event message such as "+4% Velociraptor DNA" when a run
 * puts DNA on the drive ({@link SequenceTabRules}).
 *
 * <p>A click on a view label shows the view in the same frame. Its art fades in on the two panels,
 * which both views have in the same place, and text does not fade.
 *
 * <p>In the narrow frame ({@code drawSeqN} and {@code drawIsoN}, {@link SequenceLayout}) the list
 * fills the width. A click on a row opens its card in the place of the list, with a link back
 * ({@link ListCardSwitch}, {@link BackLink}). Another view, another tab and a drive without the
 * species of the card go back to the list.
 *
 * <p>The Inspect view of the card covers the page: while it is open, the list, the view labels, the
 * links and the display slots are off, and "‹ Back" or Esc shows them again.
 */
final class SequencePage implements SequencerPage {
    private static final Identifier PAGE = Constants.modLoc("textures/gui/sequencer_page.png");
    private static final int PAGE_TEXTURE_WIDTH = 472;
    private static final int PAGE_TEXTURE_HEIGHT = 199;

    /** The page art of the wide frame: all of it. */
    private static final List<ArtPiece> WIDE_ART =
            List.of(
                    new ArtPiece(
                            0, 0, 0, SequencerFrameLayout.WIDE_WIDTH, SequencerFrameLayout.HEIGHT));

    /**
     * The page art of the narrow frame ({@code pageN}): the line under the view labels, the boxes
     * of the drive, input and leftover slots, and the dark helix, each at its new place.
     */
    private static final List<ArtPiece> NARROW_ART =
            List.of(
                    new ArtPiece(112, 23, 96, 130, 12),
                    new ArtPiece(8, 42, 8, 22, 22),
                    new ArtPiece(24, 150, 8, 22, 22),
                    new ArtPiece(305, 150, 283, 22, 22),
                    new ArtPiece(52, 148, 32, 250, 26));

    private static final String KEY = "gui." + Constants.MODID + ".sequencer.";
    private static final Component NO_DRIVE = Component.translatable(KEY + "list.no_drive");
    private static final Component DRIVE_LABEL = Component.translatable(KEY + "slot.drive");
    private static final Component SAMPLE_LABEL = Component.translatable(KEY + "slot.sample");
    private static final Component LEFTOVER_LABEL = Component.translatable(KEY + "slot.leftover");
    private static final int TEXT_COLOUR = 0xFFFFFFFF;
    private static final int CHIP_TOP = 21;

    /** What the chip adds to the width of its text: the icon and the room around both. */
    private static final int CHIP_ROOM = 18;

    /** The top edge of the event message's body. */
    static final int MESSAGE_TOP = 178;

    /** The hint that the list panel shows with no drive, from its top. */
    private static final int HINT_ICON_STEP = 26;

    private static final int HINT_TEXT_STEP = 48;

    private static final int VIEW_LINE_Y = 30;
    private static final int VIEW_LINE_HEIGHT = 2;

    private final SequencerScreen screen;
    private final SequencerMenu menu;
    private final SpeciesList list = new SpeciesList(this::openCard);
    private final InfoCard card;
    private final HelixTrack helix = new HelixTrack();
    private final IsolatedView isolatedView;
    private final ListCardSwitch panels = new ListCardSwitch();
    private final BackLink speciesBack = makeBackLink("species");
    private final BackLink genesBack = makeBackLink("genes");
    private final ViewLabel regularLabel =
            new ViewLabel("button." + Constants.MODID + ".regular", () -> showView(View.REGULAR));
    private final ViewLabel isolatedLabel =
            new ViewLabel("button." + Constants.MODID + ".isolated", () -> showView(View.ISOLATED));
    private final MarkerLine viewLine =
            new MarkerLine(SequencerSprites.MARKER_LINE, VIEW_LINE_HEIGHT);
    private final NextInputGlow glow = new NextInputGlow();
    private final StatusChip chip = new StatusChip(SequencerWidgetLooks.CHIP_NEXT);
    private final EventMessage message =
            new EventMessage(SequencerSprites.MESSAGE_FRAME, SequencerWidgetLooks.MESSAGE);

    /** The left top corner of the frame in the window. */
    private int left;

    private int top;

    /** The places in the window, which {@link #init} works out. */
    private SequenceLayout layout = new SequenceLayout(false);

    private SlotPlace drivePlace = SlotPlace.NONE;
    private SlotPlace samplePlace = SlotPlace.NONE;
    private SlotPlace leftoverPlace = SlotPlace.NONE;
    private ScreenRectangle listBox = ScreenRectangle.empty();
    private int chipRight;
    private Identifier listPanel = SequencerSprites.LIST_PANEL;
    private ContrastLevel contrast = ContrastLevel.STANDARD;
    private View view = View.REGULAR;
    private Easing.@Nullable Tween viewChange;
    private double nowSeconds;
    private double stepSeconds;

    private int nextInput = SequenceTabRules.NONE;

    /** True while the sample in the input slot makes progress. */
    private boolean sampleRuns;

    /** The state that the chip shows; null makes the next frame show it again. */
    private SequenceTabRules.@Nullable Chip shownChip;

    private int shownPercent = -1;
    private int shownIssues = -1;

    /** The whole text of the chip, also when the chip shows only its start. */
    private Component chipText = Component.empty();

    private boolean chipCut;

    /** The leftmost place of the chip: the right edge of the "Isolated" label's click box. */
    private int chipLeft;

    /** The drive data at the last tick, and whether the drive slot held a drive then. */
    private DriveData lastDrive = DriveData.EMPTY;

    private boolean hadDrive;

    /** The sample in the input slot at the last tick, and the id of its drive entry. */
    private @Nullable DNAData lastSample;

    private @Nullable String sampleId;

    /** The drive data after the run of the sample in the input slot; no run adds nothing. */
    private DriveData driveAfterRun = DriveData.EMPTY;

    /** The species data and the cards that the texts show; a reload gives other maps. */
    private Map<EntityType<?>, SpeciesProjection> shownSpecies = SpeciesRegistry.projections();

    private Map<Identifier, AnimalCard> shownCards = AnimalCard.synced();

    /** The run's progress at the last tick, 0 to 1, which belongs to {@link #lastDrive}. */
    private double tickProgress;

    /**
     * Makes the page of a screen.
     *
     * @param screen the frame that hosts the page
     * @param previews the preview animals of the screen
     */
    SequencePage(SequencerScreen screen, LegacyEntityPreview previews) {
        this.screen = screen;
        this.menu = screen.getMenu();
        this.card = new InfoCard(previews, this::onShown);
        this.isolatedView = new IsolatedView(screen::openGeneEditor, this::openCard);
    }

    private BackLink makeBackLink(String list) {
        return new BackLink(
                Component.translatable(KEY + "back." + list),
                Component.translatable(KEY + "back." + list + ".narration"),
                this::goBack);
    }

    @Override
    public void init(int left, int top, boolean narrow) {
        this.left = SequencerFrameLayout.frameLeft(left, this.screen.width);
        this.top = top;
        this.layout = new SequenceLayout(narrow);
        this.panels.setNarrow(narrow);
        if (!this.panels.showsCard()) {
            this.card.hide();
        }
        this.contrast = MotionSettings.contrast();
        Font font = this.screen.getFont();
        placeSlots(left);
        this.chipRight = this.left + this.layout.chipRight();
        this.chip.place(this.chipRight, top + CHIP_TOP);
        this.message.place(
                this.contrast.sprite(SequencerSprites.MESSAGE_FRAME),
                this.left + this.layout.messageCentreX(),
                top + MESSAGE_TOP);
        ScreenRectangle helixBox = inWindow(this.layout.helix());
        this.helix.place(helixBox.left(), helixBox.top());
        placePanels(narrow, font);
        placeViewLabels(font);
        // The font can be another one: the next frame cuts the chip's text again.
        this.shownChip = null;

        this.screen.addPageWidget(this.regularLabel);
        this.screen.addPageWidget(this.isolatedLabel);
        this.screen.addPageWidget(this.speciesBack);
        this.screen.addPageWidget(this.genesBack);
        this.screen.addPageWidget(this.list);
        for (AbstractWidget widget : this.isolatedView.widgets()) {
            this.screen.addPageWidget(widget);
        }
        for (AbstractWidget widget : this.card.widgets()) {
            this.screen.addPageWidget(widget);
        }
    }

    private ScreenRectangle inWindow(ScreenRectangle box) {
        return new ScreenRectangle(
                this.left + box.left(), this.top + box.top(), box.width(), box.height());
    }

    /** Places the three display slots of the menu with their faint icons. */
    private void placeSlots(int screenLeft) {
        this.drivePlace =
                placeSlot(
                        this.menu.storageDisplaySlot,
                        this.layout.driveBox(),
                        SequencerSprites.SLOT_DRIVE,
                        DRIVE_LABEL,
                        screenLeft);
        this.samplePlace =
                placeSlot(
                        this.menu.dnaInputDisplaySlot,
                        this.layout.sampleBox(),
                        SequencerSprites.SLOT_SAMPLE,
                        SAMPLE_LABEL,
                        screenLeft);
        this.leftoverPlace =
                placeSlot(
                        this.menu.emptyVialOutputDisplaySlot,
                        this.layout.leftoverBox(),
                        SequencerSprites.SLOT_LEFTOVER,
                        LEFTOVER_LABEL,
                        screenLeft);
    }

    private SlotPlace placeSlot(
            Slot slot, ScreenRectangle box, Identifier sprite, Component label, int screenLeft) {
        int labelWidth = this.screen.getFont().width(label);
        int itemX = box.left() + SequenceLayout.ITEM_STEP;
        int itemY = box.top() + SequenceLayout.ITEM_STEP;
        EmptySlotIcon icon =
                SequencerWidgetLooks.slotIcon(
                        sprite, label, this.layout.labelMiddle(box, labelWidth, this.left) - itemX);
        icon.place(this.left + itemX, this.top + itemY);
        // The game draws and clicks a slot at its place from the corner of the 351 px screen.
        slot.x = this.left - screenLeft + itemX;
        slot.y = itemY;
        return new SlotPlace(inWindow(box), icon);
    }

    private void placePanels(boolean narrow, Font font) {
        this.listPanel = this.contrast.sprite(SequencerSprites.LIST_PANEL);
        this.listBox = inWindow(this.layout.listPanel());
        int listX = this.listBox.left() + 1;
        int listY = this.listBox.top() + 1;
        this.list.place(listX, listY, narrow, this.contrast, font::width);
        this.isolatedView.placeList(listX, listY, narrow, this.contrast, font);
        ScreenRectangle cardBox = inWindow(this.layout.cardPanel());
        this.card.place(cardBox, inWindow(this.layout.inspect()), narrow, this.contrast, font);
        this.isolatedView.placeCard(cardBox.left(), cardBox.top(), narrow, this.contrast, font);
        this.isolatedView.show(this.lastDrive, this.driveAfterRun, font);
        this.speciesBack.place(cardBox.left(), cardBox.top(), font);
        this.genesBack.place(cardBox.left(), cardBox.top(), font);
    }

    private void placeViewLabels(Font font) {
        int regularWidth = font.width(this.regularLabel.getMessage());
        this.regularLabel.place(
                this.left + this.layout.regularRight() - regularWidth,
                this.top,
                regularWidth,
                font);
        this.isolatedLabel.place(
                this.left + this.layout.isolatedLeft(),
                this.top,
                font.width(this.isolatedLabel.getMessage()),
                font);
        this.chipLeft = this.isolatedLabel.getRight();
        placeViewLine();
    }

    private ViewLabel chosenLabel() {
        return this.view == View.REGULAR ? this.regularLabel : this.isolatedLabel;
    }

    private void placeViewLine() {
        ViewLabel chosen = chosenLabel();
        this.viewLine.place(chosen.lineX(), this.top + VIEW_LINE_Y, chosen.lineWidth());
    }

    /** Shows a view in this frame; the line slides to its label and the art fades in. */
    private void showView(View chosen) {
        if (chosen == this.view) {
            return;
        }
        this.view = chosen;
        this.panels.reset();
        showViewWidgets();
        this.viewLine.moveTo(chosenLabel().lineX(), chosenLabel().lineWidth());
        this.viewChange =
                new Easing.Tween(
                        this.nowSeconds, Easing.VIEW_CHANGE_SECONDS, Easing.EMPHASIZED_DECELERATE);
    }

    /**
     * Shows the card of the selected row in the place of the list, in the narrow frame, with the
     * keyboard focus on its link: a click on the row or Enter on the list chose the card.
     */
    private void openCard() {
        this.panels.openCard(this.screen.frameSeconds());
        showViewWidgets();
        this.screen.setFocused(backLink());
    }

    /** Shows the list again after a click or Enter on the link, with the keyboard focus on it. */
    private void goBack() {
        closeCard();
        this.screen.setFocused(rows());
    }

    /**
     * Shows the list again, at its old place, in the narrow frame. The keyboard focus moves to it
     * only from the link, which goes.
     */
    private void closeCard() {
        this.card.closeInspect();
        boolean linkHadFocus = this.screen.getFocused() == backLink();
        this.panels.closeCard(this.screen.frameSeconds());
        showViewWidgets();
        if (linkHadFocus) {
            this.screen.setFocused(rows());
        }
    }

    /** Returns the list of the chosen view. */
    private SelectableRows<?> rows() {
        return this.view == View.REGULAR ? this.list : this.isolatedView.list();
    }

    /** Returns the link back to the list of the chosen view. */
    private BackLink backLink() {
        return this.view == View.REGULAR ? this.speciesBack : this.genesBack;
    }

    /**
     * Shows the widgets of the chosen view; under an open slot pop-up they take no input. Only the
     * Regular view has the card with the Inspect view, which covers the list and the link.
     */
    private void showViewWidgets() {
        boolean regular = this.view == View.REGULAR;
        boolean uncovered = regular && !this.card.isInspecting();
        boolean active = !this.screen.showInventory();
        this.card.setShown(regular && this.panels.showsCard(), active);
        this.list.visible = uncovered && this.panels.showsList();
        this.list.active = active;
        this.list.endDrag();
        this.speciesBack.visible = uncovered && this.panels.isCardOpen();
        this.speciesBack.active = active;
        this.genesBack.visible = !regular && this.panels.isCardOpen();
        this.genesBack.active = active;
        this.isolatedView.setVisible(
                !regular && this.panels.showsList(), !regular && this.panels.showsCard(), active);
    }

    /** Shows the page, or only the Inspect view of the card while it covers the page. */
    @Override
    public void onShown() {
        boolean uncovered = !this.card.isInspecting();
        this.regularLabel.visible = uncovered;
        this.regularLabel.active = uncovered;
        this.isolatedLabel.visible = uncovered;
        this.isolatedLabel.active = uncovered;
        showViewWidgets();
        this.menu.dnaInputDisplaySlot.setActive(uncovered);
        this.menu.emptyVialOutputDisplaySlot.setActive(uncovered);
        this.menu.storageDisplaySlot.setActive(uncovered);
    }

    /** Hides the page and goes back to the Regular view, which its tab opens with. */
    @Override
    public void onHidden() {
        this.view = View.REGULAR;
        this.panels.reset();
        this.viewChange = null;
        placeViewLine();
        this.regularLabel.visible = false;
        this.isolatedLabel.visible = false;
        this.speciesBack.visible = false;
        this.genesBack.visible = false;
        this.list.visible = false;
        this.list.endDrag();
        this.isolatedView.setVisible(false, false, false);
        this.card.hide();
        this.menu.slots.forEach(slot -> this.menu.setActive(slot, false));
    }

    @Override
    public void mouseReleased(MouseButtonEvent event) {
        this.list.endDrag();
        this.isolatedView.endDrag();
    }

    /** Takes Esc while the Inspect view is open, which closes the view and not the screen. */
    @Override
    public boolean keyPressed(KeyEvent event) {
        return this.card.keyPressed(event);
    }

    @Override
    public void extract(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        double now = this.screen.frameSeconds();
        this.stepSeconds = now - this.nowSeconds;
        this.nowSeconds = now;
        updateGuidance();
        extractPageArt(graphics);
        extractHelix(graphics);
        Font font = this.screen.getFont();
        if (this.card.isInspecting()) {
            // With no animal left, the card closes its Inspect view before anything draws.
            this.card.show(this.list.cardRow(), this.lastDrive, font, this.nowSeconds);
        }
        if (this.card.isInspecting()) {
            extractInspect(graphics, font, mouseX, mouseY);
        } else {
            extractView(graphics, mouseX, mouseY, partialTick);
            extractGuidance(graphics, font);
            extractViewLabels(graphics, font, mouseX, mouseY);
        }
        this.message.extract(graphics, font, this.nowSeconds);
        // Last, so the dim covers the whole page.
        this.screen.extractSlotPopup(graphics);
    }

    /**
     * Returns the whole text of a cut chip under the pointer, or of a cut text of the list or the
     * card, or on the helix the time left and the percent of the run. The Inspect view covers all
     * but its own texts.
     */
    @Override
    public @Nullable Component tooltip(int mouseX, int mouseY) {
        if (this.card.isInspecting()) {
            return this.card.tooltip(mouseX, mouseY);
        }
        if (this.chipCut && isOverChip(mouseX, mouseY)) {
            return this.chipText;
        }
        Component cut;
        if (this.view == View.ISOLATED) {
            cut = this.isolatedView.tooltip(mouseX, mouseY);
        } else {
            cut = this.list.tooltip();
            if (cut == null && this.panels.showsCard()) {
                cut = this.card.tooltip(mouseX, mouseY);
            }
        }
        if (cut != null) {
            return cut;
        }
        return this.helix.tooltip(
                mouseX,
                mouseY,
                progressPerMille(),
                this.menu.getDataSlot(SequencerBlockEntity.DATA_SEQUENCING_SECONDS_LEFT));
    }

    /** Returns true on the room of the chip, which a cut text fills. */
    private boolean isOverChip(int mouseX, int mouseY) {
        return mouseX >= this.chipLeft
                && mouseX < this.chipRight
                && mouseY >= this.top + CHIP_TOP
                && mouseY < this.top + CHIP_TOP + StatusChip.HEIGHT;
    }

    private void extractPageArt(GuiGraphicsExtractor graphics) {
        List<ArtPiece> art = this.layout.narrow() ? NARROW_ART : WIDE_ART;
        for (int i = 0; i < art.size(); i++) {
            ArtPiece piece = art.get(i);
            graphics.blit(
                    RenderPipelines.GUI_TEXTURED,
                    PAGE,
                    this.left + piece.x(),
                    this.top + piece.v(),
                    piece.u(),
                    piece.v(),
                    piece.width(),
                    piece.height(),
                    PAGE_TEXTURE_WIDTH,
                    PAGE_TEXTURE_HEIGHT,
                    this.screen.pageArtColour());
        }
    }

    private void extractHelix(GuiGraphicsExtractor graphics) {
        if (this.shownChip == SequenceTabRules.Chip.DONE) {
            this.helix.step(this.nowSeconds, 1, HelixTrack.Run.DONE);
        } else {
            this.helix.step(
                    this.nowSeconds,
                    progress(),
                    this.sampleRuns ? HelixTrack.Run.RUNNING : HelixTrack.Run.NONE);
        }
        this.helix.extract(graphics, this.screen.pageArtColour());
    }

    /**
     * Draws the chosen view. In a view change its art fades in on the two panels. In the narrow
     * frame the list or the card slides in as a whole.
     */
    private void extractView(
            GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        float changed = 1;
        Easing.Tween change = this.viewChange;
        if (change != null) {
            changed = (float) change.progress(this.nowSeconds);
            if (change.isDone(this.nowSeconds)) {
                this.viewChange = null;
            }
        }
        float pageAlpha = ARGB.alphaFloat(this.screen.pageArtColour());
        float artAlpha = pageAlpha * changed;
        graphics.pose().pushMatrix();
        graphics.pose().translate(this.panels.slideOffset(this.nowSeconds), 0);
        if (this.panels.showsList()) {
            extractListPanel(graphics, pageAlpha);
        }
        if (this.view == View.REGULAR) {
            extractRegularView(graphics, mouseX, mouseY, partialTick, pageAlpha, artAlpha);
        } else {
            extractIsolatedView(graphics, mouseX, mouseY, pageAlpha, artAlpha);
        }
        if (this.panels.isCardOpen()) {
            BackLink back = backLink();
            back.step(this.stepSeconds, mouseX, mouseY, this.screen.isLastInputKeyboard());
            back.extract(graphics, this.screen.getFont(), artAlpha);
        }
        graphics.pose().popMatrix();
    }

    /** Draws the Inspect view of the card over the page. */
    private void extractInspect(GuiGraphicsExtractor graphics, Font font, int mouseX, int mouseY) {
        float artAlpha = ARGB.alphaFloat(this.screen.pageArtColour());
        this.card.extractInspect(
                graphics, font, mouseX, mouseY, this.nowSeconds, this.stepSeconds, artAlpha);
    }

    private void extractIsolatedView(
            GuiGraphicsExtractor graphics,
            int mouseX,
            int mouseY,
            float panelAlpha,
            float artAlpha) {
        Font font = this.screen.getFont();
        this.isolatedView.setRun(this.sampleRuns, this.tickProgress);
        this.isolatedView.prepareFrame(
                font,
                this.nowSeconds,
                this.stepSeconds,
                mouseX,
                mouseY,
                this.screen.isLastInputKeyboard(),
                artAlpha);
        this.isolatedView.extract(
                graphics, font, mouseX, mouseY, this.stepSeconds, panelAlpha, artAlpha);
    }

    private void extractRegularView(
            GuiGraphicsExtractor graphics,
            int mouseX,
            int mouseY,
            float partialTick,
            float panelAlpha,
            float artAlpha) {
        Font font = this.screen.getFont();
        this.list.setRunning(this.sampleRuns ? this.sampleId : null);
        this.list.prepareFrame(this.nowSeconds, this.stepSeconds, mouseX, mouseY, artAlpha);
        if (this.panels.showsList() && this.menu.storageSlot.getItem().isEmpty()) {
            extractNoDriveHint(graphics, font, artAlpha);
        }
        this.list.extractRenderState(graphics, mouseX, mouseY, partialTick);
        if (this.panels.showsCard()) {
            this.card.show(this.list.cardRow(), this.lastDrive, font, this.nowSeconds);
            this.card.extract(
                    graphics, font, mouseX, mouseY, this.nowSeconds, panelAlpha, artAlpha);
        }
    }

    private void extractNoDriveHint(GuiGraphicsExtractor graphics, Font font, float artAlpha) {
        int middle = this.listBox.left() + this.listBox.width() / 2;
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED,
                SequencerSprites.SLOT_DRIVE,
                middle - EmptySlotIcon.SIZE / 2,
                this.listBox.top() + HINT_ICON_STEP,
                EmptySlotIcon.SIZE,
                EmptySlotIcon.SIZE,
                ARGB.multiplyAlpha(this.contrast.faintIcon(), artAlpha));
        graphics.centeredText(
                font,
                NO_DRIVE,
                middle,
                this.listBox.top() + HINT_TEXT_STEP,
                this.contrast.dimText());
    }

    private void extractListPanel(GuiGraphicsExtractor graphics, float alpha) {
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED,
                this.listPanel,
                this.listBox.left(),
                this.listBox.top(),
                this.listBox.width(),
                this.listBox.height(),
                alpha);
    }

    /** Draws the two view labels with their hover light, and the line under the chosen one. */
    private void extractViewLabels(
            GuiGraphicsExtractor graphics, Font font, int mouseX, int mouseY) {
        boolean keyboard = this.screen.isLastInputKeyboard();
        this.regularLabel.step(this.stepSeconds, mouseX, mouseY, keyboard);
        this.isolatedLabel.step(this.stepSeconds, mouseX, mouseY, keyboard);
        this.regularLabel.extractLabel(graphics, font, labelColour(View.REGULAR));
        this.isolatedLabel.extractLabel(graphics, font, labelColour(View.ISOLATED));
        this.viewLine.step(this.stepSeconds);
        this.viewLine.extract(graphics);
    }

    private int labelColour(View label) {
        return label == this.view ? TEXT_COLOUR : this.contrast.dimText();
    }

    /**
     * Draws the glow on the input needed next, the faint icons of the empty slots and the status
     * chip, over the view and under the pop-up.
     */
    private void extractGuidance(GuiGraphicsExtractor graphics, Font font) {
        this.glow.extract(graphics, this.nowSeconds);
        if (this.menu.storageSlot.getItem().isEmpty()) {
            this.drivePlace
                    .icon()
                    .extract(graphics, font, this.nextInput == SequencerMachine.SLOT_STORAGE);
        }
        if (this.menu.dnaInputSlot.getItem().isEmpty()) {
            this.samplePlace
                    .icon()
                    .extract(graphics, font, this.nextInput == SequencerMachine.SLOT_DNA_INPUT);
        }
        if (this.menu.emptyVialOutputSlot.getItem().isEmpty()) {
            this.leftoverPlace
                    .icon()
                    .extract(
                            graphics,
                            font,
                            this.nextInput == SequencerMachine.SLOT_EMPTY_VIAL_OUTPUT);
        }
        this.chip.extract(graphics, font, this.nowSeconds, this.sampleRuns);
    }

    /** Returns true while the sequencing job works; a synthesis run does not count. */
    private boolean isSequencing() {
        return this.menu.machine().clock(SequencerMachine.SEQUENCE_TASK).running();
    }

    /**
     * Works out the input needed next and moves the glow to it, then gives the chip a new text when
     * its state, its percent or the issues changed. No allocation while nothing changes.
     */
    private void updateGuidance() {
        int issues = this.menu.data(MachineMenu.DATA_ISSUES);
        boolean waitsForRoom = (issues & (1 << MachineIssue.OUTPUT_FULL.bit())) != 0;
        SequenceTabRules.Sample sample = sampleInSlot();
        this.nextInput =
                SequenceTabRules.nextInput(
                        !this.menu.storageSlot.getItem().isEmpty(), sample, waitsForRoom);
        if (this.nextInput == SequencerMachine.SLOT_STORAGE) {
            glowAt(this.drivePlace.box());
        } else if (this.nextInput == SequencerMachine.SLOT_DNA_INPUT) {
            glowAt(this.samplePlace.box());
        } else if (this.nextInput == SequencerMachine.SLOT_EMPTY_VIAL_OUTPUT) {
            glowAt(this.leftoverPlace.box());
        } else {
            this.glow.hide();
        }

        SequenceTabRules.Chip state =
                SequenceTabRules.chip(
                        this.nextInput,
                        sample,
                        !this.menu.emptyVialOutputSlot.getItem().isEmpty(),
                        issues != 0);
        if (this.view == View.ISOLATED && this.isolatedView.count().total() > 0) {
            state = SequenceTabRules.isolatedViewChip(state);
        }
        this.sampleRuns = state == SequenceTabRules.Chip.SEQUENCING && isSequencing();
        int percent = state == SequenceTabRules.Chip.SEQUENCING ? progressPercent() : 0;
        if (state != this.shownChip || percent != this.shownPercent || issues != this.shownIssues) {
            this.shownChip = state;
            this.shownPercent = percent;
            this.shownIssues = issues;
            showChip(state, percent, issues);
        }
    }

    /**
     * Returns what the input slot holds. The server says whether the drive has all its DNA already,
     * because the client must not work out the species of an unidentified sample.
     */
    private SequenceTabRules.Sample sampleInSlot() {
        if (!SequencerMachine.isSample(this.menu.dnaInputSlot.getItem())) {
            return SequenceTabRules.Sample.MISSING;
        }
        return this.menu.getDataSlot(SequencerBlockEntity.DATA_SAMPLE_FULL) == 0
                ? SequenceTabRules.Sample.USABLE
                : SequenceTabRules.Sample.FULL;
    }

    private void glowAt(ScreenRectangle box) {
        this.glow.show(
                SequencerWidgetLooks.SLOT_GLOW, box.left(), box.top(), box.width(), box.height());
    }

    private void showChip(SequenceTabRules.Chip state, int percent, int issues) {
        switch (state) {
            case INSERT_DRIVE -> showChip("chip.drive", SequencerWidgetLooks.CHIP_NEXT);
            case INSERT_SAMPLE -> showChip("chip.sample", SequencerWidgetLooks.CHIP_NEXT);
            case SAMPLE_FULL -> showChip("chip.full", SequencerWidgetLooks.CHIP_NEXT);
            case COLLECT_LEFTOVER -> showChip("chip.leftover", SequencerWidgetLooks.CHIP_NEXT);
            case SEQUENCING ->
                    showChip(
                            Component.translatable(KEY + "chip.sequencing", percent),
                            SequencerWidgetLooks.CHIP_RUN);
            case DONE -> showChip("chip.done", SequencerWidgetLooks.CHIP_DONE);
            case ISOLATED -> showIsolatedCount();
            case FAULT -> showChip(faultText(issues), SequencerWidgetLooks.faultChip(issues));
        }
    }

    private void showChip(String key, StatusChip.Look look) {
        showChip(Component.translatable(KEY + key), look);
    }

    /** Shows "4 of 19 isolated": in bold as in the mock-up, or plain when bold is too wide. */
    private void showIsolatedCount() {
        GeneProgress.Count count = this.isolatedView.count();
        Component text =
                Component.translatable(KEY + "chip.isolated", count.isolated(), count.total());
        showChip(
                text,
                fitChip(text, SequencerWidgetLooks.CHIP_ISOLATED).cut()
                        ? SequencerWidgetLooks.CHIP_ISOLATED_PLAIN
                        : SequencerWidgetLooks.CHIP_ISOLATED);
    }

    /** Cuts a text so that the chip starts right of the view labels (D353). */
    private FittedText fitChip(Component text, StatusChip.Look look) {
        int room = this.chipRight - this.chipLeft - CHIP_ROOM;
        return FittedText.of(text, room, this.screen.getFont(), look.bold());
    }

    private void showChip(Component text, StatusChip.Look look) {
        FittedText fitted = fitChip(text, look);
        this.chipText = text;
        this.chipCut = fitted.cut();
        this.chip.show(fitted.cut() ? fitted.shown() : text, look);
    }

    private static Component faultText(int issues) {
        MachineIssue highest = MachineIssue.top(issues);
        return highest == null
                ? Component.empty()
                : Component.translatable(highest.translationKey());
    }

    /** Returns the run's progress in whole percent, rounded down. */
    private int progressPercent() {
        return HelixTrack.percent(progressPerMille());
    }

    private int progressPerMille() {
        return this.menu.getDataSlot(SequencerBlockEntity.DATA_SEQUENCING_PER_MILLE);
    }

    /** Returns the run's progress, 0 to 1. */
    private double progress() {
        return progressPerMille() / (double) MachineProgress.FULL;
    }

    /**
     * Returns the status chip's text, the event message while one shows, and the animal or the gene
     * of the card.
     */
    @Override
    public Component narration() {
        Component event = this.message.text();
        Component state =
                event != null && this.message.isShowing(this.nowSeconds)
                        ? CommonComponents.joinForNarration(this.chipText, event)
                        : this.chipText;
        Component card;
        if (this.view == View.ISOLATED) {
            card = this.isolatedView.narration();
        } else {
            card = this.panels.showsCard() ? this.card.narration() : Component.empty();
        }
        return card.getString().isEmpty() ? state : CommonComponents.joinForNarration(state, card);
    }

    /**
     * Takes the slots of this tick: the rows of a drive whose data changed, the sample, and the
     * progress of its run. When a run put DNA on the drive since the last tick (the slot held a
     * drive at both ticks and one entry grew, decision 14), the event message shows. After a data
     * pack reload the list and the card read the new species data and diets, and the Isolated view
     * the new gene data. In the narrow frame the list comes back when the row of the open card went
     * away.
     */
    @Override
    public void containerTick() {
        ItemStack stack = this.menu.storageSlot.getItem();
        boolean hasDrive = !stack.isEmpty();
        // read only: component values are shared between stack copies
        DriveData drive = DriveData.fromStack(stack);
        boolean newSample = updateSample();
        boolean newDrive = drive != this.lastDrive;
        ScrollingRows.Row cardRow = rows().selected();
        if (newDrive) {
            this.list.show(drive, this.screen.getFont()::width);
        }
        updateFacts();
        if (newDrive || newSample || this.isolatedView.hasNewGeneData()) {
            List<GeneProgress> before = this.isolatedView.genes();
            this.driveAfterRun = afterRun(drive);
            this.isolatedView.show(drive, this.driveAfterRun, this.screen.getFont());
            // The count of the isolated genes can be another one.
            this.shownChip = null;
            if (newDrive && hasDrive && this.hadDrive) {
                showGain(SequenceTabRules.gain(this.lastDrive, drive), before);
            }
        }
        if (this.panels.isCardOpen() && rows().selected() != cardRow) {
            closeCard();
        }
        this.lastDrive = drive;
        this.hadDrive = hasDrive;
        // With the drive, so that a bar does not fall back for a frame when a run ends.
        this.tickProgress = progress();
    }

    /** Reads the time periods and the diets again when the server sent new ones. */
    private void updateFacts() {
        Map<EntityType<?>, SpeciesProjection> species = SpeciesRegistry.projections();
        Map<Identifier, AnimalCard> cards = AnimalCard.synced();
        if (species != this.shownSpecies || cards != this.shownCards) {
            this.shownSpecies = species;
            this.shownCards = cards;
            this.list.fitRows(this.screen.getFont()::width);
            this.card.refresh();
        }
    }

    /** Returns the drive's data after the run of the sample, which must name its species. */
    private DriveData afterRun(DriveData drive) {
        DNAData sample = this.lastSample;
        return sample == null || this.sampleId == null ? drive : drive.withSample(sample);
    }

    /**
     * Shows the end of a run, as each view of the mock-up does: in the Regular view the DNA that
     * the run gave and a sweep over the helix; in the Isolated view the gene that it isolated, or
     * the DNA.
     */
    private void showGain(
            SequenceTabRules.@Nullable DriveGain gain, List<GeneProgress> genesBefore) {
        if (gain == null) {
            return;
        }
        double now = this.screen.frameSeconds();
        if (this.view == View.ISOLATED) {
            List<GeneProgress> isolated =
                    GeneProgress.newlyIsolated(genesBefore, this.isolatedView.genes());
            if (!isolated.isEmpty()) {
                this.message.show(
                        isolatedText(isolated), SequencerSprites.MESSAGE_ACCENT_ISOLATED, now);
                return;
            }
        } else {
            this.helix.finish(now);
        }
        this.message.show(
                Component.translatable(
                        KEY + "message.dna",
                        SequenceTabRules.percentText(gain.gainedHundredths()),
                        SpeciesRow.nameOf(gain.entry())),
                SequencerSprites.MESSAGE_ACCENT,
                now);
    }

    private static Component isolatedText(List<GeneProgress> isolated) {
        return isolated.size() == 1
                ? Component.translatable(KEY + "message.isolated", isolated.getFirst().name())
                : Component.translatable(KEY + "message.isolated_genes", isolated.size());
    }

    /**
     * Keeps the drive entry id of the sample in the input slot, whose row waves while it runs. An
     * unidentified sample has none: only the end of its run may name its species.
     *
     * @return true when the sample is another one than at the last tick
     */
    private boolean updateSample() {
        // read only: component values are shared between stack copies
        DNAData sample = this.menu.dnaInputSlot.getItem().get(DataComponentInit.DNA_DATA.get());
        if (sample == this.lastSample) {
            return false;
        }
        this.lastSample = sample;
        this.sampleId =
                sample == null || sample.getState() == DnaState.UNIDENTIFIED
                        ? null
                        : sample.getStorageName();
        return true;
    }

    /**
     * A piece of the page art.
     *
     * @param u the left edge in the texture
     * @param v the top edge in the texture and in the frame
     * @param x the left edge in the frame
     * @param width the width in GUI pixels
     * @param height the height in GUI pixels
     */
    private record ArtPiece(int u, int v, int x, int width, int height) {}

    /**
     * Where a slot is in the window.
     *
     * @param box the mock-up's 21 px slot box, where the glow goes
     * @param icon the faint icon with its label
     */
    private record SlotPlace(ScreenRectangle box, EmptySlotIcon icon) {
        /** No place: the page is not laid out yet. */
        private static final SlotPlace NONE =
                new SlotPlace(
                        ScreenRectangle.empty(),
                        SequencerWidgetLooks.slotIcon(
                                SequencerSprites.SLOT_DRIVE, Component.empty(), 0));
    }

    /** The two views of the page. */
    private enum View {
        /** The species of the drive. */
        REGULAR,
        /** The genes that the species of the drive give. */
        ISOLATED
    }
}
