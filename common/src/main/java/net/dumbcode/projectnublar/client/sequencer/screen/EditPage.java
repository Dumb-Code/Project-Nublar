package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.AnimalCard;
import net.dumbcode.projectnublar.api.dinosaur.BaseSpecies;
import net.dumbcode.projectnublar.api.dinosaur.ColourTrialResult;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.EditForm;
import net.dumbcode.projectnublar.api.dinosaur.EditVerdict;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.api.gene.DonorEffects;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMenu;
import net.dumbcode.projectnublar.client.sequencer.screen.EditCandidate.SpeciesFacts;
import net.dumbcode.projectnublar.config.EditGates;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.gui.motion.ContrastLevel;
import net.dumbcode.projectnublar.gui.motion.MotionSettings;
import net.dumbcode.projectnublar.gui.widget.ColourSwatch;
import net.dumbcode.projectnublar.gui.widget.EventMessage;
import net.dumbcode.projectnublar.gui.widget.NextInputGlow;
import net.dumbcode.projectnublar.network.s2c.ColourTrialPayload;
import net.dumbcode.projectnublar.network.s2c.EditAnswerPayload;
import net.dumbcode.projectnublar.network.s2c.EditViewPayload;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/**
 * The Edit tab of the Sequencer screen (F1.5): the Edit page art, the Basic and Advanced switch
 * ({@link ViewSwitch}) and the event message of the approved mock-ups ({@code drawEB} and {@code
 * drawEA} of {@code docs/mockups/2026-10-30-sequencer-m3e-mockup.html}). The Basic view shows the
 * base and donor rows with the DNA mix bar ({@link DonorRows}) and opens the {@link AnimalPicker}
 * on demand; both views show the {@link EffectPanel} and the {@link RiskStrip} under the preview;
 * the other parts of the two views join in later tasks. Each part reads the one {@link EditModel}
 * of the page.
 *
 * <p>Both views show the candidate's animal in the {@link EditPreview}; its Inspect view covers the
 * page and hides the rows.
 *
 * <p>The colour gene opens the {@link ColourControl} window. A colour try ({@link ColourTry}) lives
 * beside the candidate until Apply: the preview shows the candidate with the try, every other
 * control sends the candidate without it. Closing the screen drops it (F1.5 Task 20), and so does
 * another drive in the slot.
 *
 * <p>The page holds the candidate genome ({@link EditCandidate}): a copy of the Sequencer's genome
 * in the form that the page writes ({@link EditForm}), which the controls change. It builds a new
 * model when the candidate, the drive in the slot or the gene table changes, never per frame. When
 * the player lets go of a control it sends the candidate in the checked edit packet, but only a
 * candidate that the server's check passes and that the player changed; any other goes back to the
 * Sequencer's genome. While the player holds no control, the candidate follows the Sequencer's
 * genome when the server syncs it. Resizing replaces the controls and keeps the page's view, pick
 * and colour try. Client thread only.
 */
final class EditPage implements SequencerPage {
    /** The Edit page art with its trapezoid painted out; the switch draws its words there. */
    private static final Identifier PAGE = Constants.modLoc("textures/gui/edit_page_plain.png");

    /**
     * The line under the narrow view switch, from the Sequence page (subLineN): only its flat part,
     * because {@link ViewSwitch} draws the divider between the words.
     */
    private static final Identifier SEQUENCE_PAGE =
            Constants.modLoc("textures/gui/sequencer_page.png");

    private static final int SEQUENCE_PAGE_WIDTH = 472;
    private static final int SUB_LINE_X = 96;
    private static final int SUB_LINE_Y = 33;
    private static final int SUB_LINE_U = 112;
    private static final int SUB_LINE_V = 33;
    private static final int SUB_LINE_WIDTH = 130;
    private static final int SUB_LINE_HEIGHT = 1;

    private final SequencerScreen screen;
    private final SequencerMenu menu;
    private final ViewSwitch viewSwitch = new ViewSwitch();
    private final EventMessage message =
            new EventMessage(SequencerSprites.MESSAGE_FRAME, SequencerWidgetLooks.MESSAGE);
    private final EditCandidate candidate;
    private final DonorRows donorRows = new DonorRows(new Controls());
    private final AnimalPicker picker =
            new AnimalPicker(this::pick, this::letGo, EditPage::playClick);
    private final NextInputGlow glow = new NextInputGlow();
    private final EditPreview preview = new EditPreview(this::isPanelOpen, this::isColourOpen);
    private final EffectPanel effects = new EffectPanel(this::putSwatch);
    private final GeneGrid grid = new GeneGrid(this::openGene);
    private GeneControl geneControl;
    private final RiskStrip riskStrip = new RiskStrip();
    private final ColourTry colourTry = new ColourTry();
    private final PresetSave presetSave = new PresetSave();
    private ColourControl colour;

    /** The model of the candidate with the colour try, and what it was built from. */
    private @Nullable EditModel triedModel;

    private @Nullable EditModel triedFrom;
    private int triedVersion = -1;
    private @Nullable EditModel shownModel;
    private boolean shown;

    /** True while a pick by the mouse waits for the mouse to be let go, when it is sent. */
    private boolean pickPending;

    /** The mouse button of the last press on the open picker; only its release sends a pick. */
    private int pickButton = -1;

    /** The name of the donor that the pending pick adds, for the event message; else null. */
    private @Nullable Component pendingDonor;

    /** True while the picker holds a dinosaur below the clone threshold, only looked at. */
    private boolean lookHeld;

    private ContrastLevel contrast = MotionSettings.contrast();
    private EditLayout layout = EditLayout.forFrame(false);
    private int left;
    private int top;
    private double nowSeconds;
    private double stepSeconds;

    private DriveData shownDrive = DriveData.EMPTY;
    private @Nullable GeneTable shownTable;
    private Map<EntityType<?>, SpeciesProjection> shownSpecies = Map.of();

    /**
     * Makes the page of a screen.
     *
     * @param screen the frame that hosts the page
     */
    EditPage(SequencerScreen screen) {
        this.screen = screen;
        this.menu = screen.getMenu();
        var send = this.colourTry.sending(screen::sendUpdate);
        EditCandidate.BaseRule base =
                (stored, picks) ->
                        AnimalPicker.baseOf(
                                pool(),
                                stored,
                                picks ? SpeciesList.selectedIn(screen.children()) : null);
        Consumer<EntityType<?>> claim = first -> screen.sendBasePick(first, false);
        this.candidate = new EditCandidate(this::modelOf, send, this::showRefusal, base, claim);
    }

    @Override
    public void init(int left, int top, boolean narrow) {
        EditView.open(this.menu.containerId, this::acceptEditAnswer);
        this.layout = EditLayout.forFrame(narrow);
        this.left = SequencerFrameLayout.frameLeft(left, this.screen.width);
        this.top = top;
        this.contrast = MotionSettings.contrast();
        Font font = this.screen.getFont();
        this.viewSwitch.place(this.left, top, font, this.layout);
        for (AbstractWidget label : this.viewSwitch.widgets()) {
            this.screen.addPageWidget(label);
        }
        placeAdvanced(font);
        // Before the rows and the picker: the Inspect view takes the clicks over them.
        for (AbstractWidget control : this.preview.widgets()) {
            this.screen.addPageWidget(control);
        }
        this.donorRows.place(this.left, top, font, this.contrast);
        for (AbstractWidget widget : this.donorRows.widgets()) {
            this.screen.addPageWidget(widget);
        }
        this.picker.place(onPage(this.layout.picker), this.contrast);
        this.screen.addPageWidget(this.picker);
        this.effects.place(onPage(this.layout.effects), font, this.contrast);
        this.screen.addPageWidget(this.effects);
        this.riskStrip.place(onPage(this.layout.risk), font, this.contrast);
        this.screen.addPageWidget(this.riskStrip);
        refresh();
        this.shownModel = null;
        followModel();
        // Reopen only a pick that is still available, before the preview snaps to its room.
        var picked = this.grid.picked();
        if (picked != null) {
            this.grid.pick(picked);
        }
        this.preview.place(this.left, top, font, this.layout);
    }

    private void placeAdvanced(Font font) {
        if (this.geneControl != null) {
            // The old widget cannot receive a release after a resize. Never send its held edit.
            this.candidate.discard(this.geneControl);
        }
        this.grid.place(this.left, this.top, font, this.contrast);
        this.screen.addPageWidget(this.grid);
        this.geneControl =
                new GeneControl(this, this.screen, onPage(this.layout.genePanel), this.contrast);
        this.geneControl.placePhenotype(onPage(this.layout.back), onPage(this.layout.layers));
        this.colour =
                new ColourControl(
                        this,
                        this.screen,
                        this.colourTry,
                        this.left,
                        this.top,
                        this.contrast,
                        this.layout);
    }

    /** Returns a box of {@link EditLayout}, which is from the page's corner, on the screen. */
    private ScreenRectangle onPage(ScreenRectangle box) {
        return new ScreenRectangle(
                this.left + box.left(), this.top + box.top(), box.width(), box.height());
    }

    /** Chooses the Advanced view, which shows when the page shows next. */
    void chooseAdvanced() {
        this.viewSwitch.snapTo(ViewSwitch.View.ADVANCED);
        followModel();
        for (var child : this.screen.children()) {
            if (child instanceof GeneList list && list.selected() != null) {
                var selected = list.selected().progress().gene();
                for (var bar : GeneGridLayout.BARS) {
                    if (selected.equals(bar.gene())) {
                        this.grid.pick(bar);
                        return;
                    }
                }
            }
        }
    }

    private void openGene(GeneGridLayout.Bar bar) {
        this.grid.closePrevious(bar, this::closeGene);
        this.geneControl.open(bar, this.candidate.model(), this.nowSeconds);
        this.effects.setPicked(bar.gene());
        if (this.colour != null && ColourRules.opensWindow(bar)) {
            this.colour.open(this.nowSeconds);
        }
    }

    /** Dismisses the picked control without committing a held change. */
    void closeGene() {
        this.candidate.discard(this.geneControl);
        this.geneControl.close();
        this.grid.clearPick();
        this.effects.setPicked(null);
        if (this.colour != null) {
            this.colour.close();
        }
    }

    @Override
    public void onShown() {
        this.shown = true;
        this.candidate.pageShown(gates());
        this.colourTry.followBase(this.candidate);
        this.viewSwitch.setShown(true);
        this.preview.setShown(true);
        this.effects.visible = true;
        this.riskStrip.visible = true;
    }

    /**
     * Hides the page and goes back to the Basic view, which its tab opens with. The picker closes;
     * a pick whose mouse button is still down and a dinosaur that the player only looked at go back
     * to the Sequencer's genome, and neither is sent.
     */
    @Override
    public void onHidden() {
        this.shown = false;
        this.candidate.pageHidden();
        this.viewSwitch.setShown(false);
        this.viewSwitch.snapTo(ViewSwitch.View.BASIC);
        this.preview.setShown(false);
        this.effects.visible = false;
        this.riskStrip.visible = false;
        this.picker.close();
        this.donorRows.setShown(false);
        this.grid.visible = false;
        closeGene();
        if (this.colour != null) {
            // The badge's Apply and the swap mark are page widgets: no click on another page.
            this.colour.hideOutside();
        }
        discardPick();
        discardLook();
    }

    /** Returns true while the colour window is open: the preview moves right (Task 20). */
    boolean isColourOpen() {
        return this.colour != null && this.colour.isOpen();
    }

    /** Returns true while a right-hand panel takes part of the preview's room. */
    boolean isPanelOpen() {
        return this.picker.isOpen() || this.geneControl != null && this.geneControl.isPanelOpen();
    }

    /** Follows the Sequencer's genome, the drive and the gene table when one of them changed. */
    @Override
    public void containerTick() {
        refresh();
    }

    /**
     * Takes the Sequencer's genome as the candidate when the server synced a new one and the player
     * holds no control ({@link EditCandidate#follow}), and builds a new model when the drive, the
     * gene table or the species' variants changed. Another drive drops the colour try, the dinosaur
     * that the player only looked at and the animal of the preview. An accepted Apply shows the new
     * edit slot count. Last, the page has shown the last view of the Sequencer ({@link
     * EditView#show}).
     */
    private void refresh() {
        DriveData drive = EditModel.Sources.driveIn(this.menu.storageSlot.getItem());
        GeneTable table = GeneTable.current();
        var species = SpeciesRegistry.projections();
        boolean sourcesChanged =
                drive != this.shownDrive
                        || table != this.shownTable
                        || species != this.shownSpecies;
        this.shownSpecies = species;
        this.shownDrive = drive;
        this.shownTable = table;
        DinoData server = serverGenome();
        if (this.colourTry.followDrive(drive, server)) {
            discardLook();
            this.preview.letGoOfDrive();
        }
        this.colourTry.noteSample(
                this.menu.dnaInputSlot.getItem().get(DataComponentInit.DNA_DATA.get()));
        this.candidate.followView(EditView.current(), gates());
        var answer = server != null ? this.colourTry.follow(server) : ColourTry.Answer.NONE;
        boolean followed = server != null && this.candidate.follow(server, gates());
        if (!followed && (sourcesChanged || !this.candidate.hasModel())) {
            this.candidate.rebuild(gates());
        }
        this.colourTry.followBase(this.candidate);
        Component used = ColourRules.accepted(answer, this.candidate);
        if (used != null) {
            showEvent(used, SequencerSprites.MESSAGE_ACCENT);
        }
        EditView.show();
    }

    /** Returns the Sequencer's genome as the client has it, or null when the block is gone. */
    private @Nullable DinoData serverGenome() {
        // The client level's block entity holds the genome that the server last synced.
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null
                && level.getBlockEntity(this.menu.pos())
                        instanceof SequencerBlockEntity sequencer) {
            return sequencer.getDinoData();
        }
        return null;
    }

    /** Builds the model of a candidate from the drive in the slot and the gene table shown. */
    private EditModel modelOf(DinoData candidate) {
        return EditModel.of(
                candidate,
                new EditModel.Sources(
                        this.shownDrive,
                        GeneTable.current(),
                        gates(),
                        NublarConfig.editing().risk(),
                        baseSpecies(
                                candidate.getBaseDino(),
                                this.candidate.viewOf(candidate, this.shownDrive),
                                BaseSpecies::of),
                        this::coloursOf));
    }

    private static EditGates gates() {
        return NublarConfig.editing().gates();
    }

    /** Returns the facts of a base from its projection and its view: {@code facts} builds them. */
    static BaseSpecies baseSpecies(
            @Nullable EntityType<?> base, @Nullable EditViewPayload view, SpeciesFacts facts) {
        SpeciesProjection projection = base == null ? null : SpeciesRegistry.projection(base);
        return EditCandidate.factsOf(base, projection, view, facts);
    }

    /** Returns the page's candidate, for the page's controls and for the screen as it closes. */
    EditCandidate candidate() {
        return this.candidate;
    }

    /** Returns the three colours of a donor ({@link ColourRules#donorColours}). */
    private ColourSwatch coloursOf(DinoData.EntityInfo donor) {
        return ColourRules.donorColours(
                donor.variant(),
                GeneTable.current().of(donor.type()),
                AnimalCard.of(donor.type()),
                this.contrast.dimText());
    }

    /**
     * Shows the candidate's model in the rows and the open picker when it is a new one: after a
     * control changed the candidate, the server synced the genome, or the drive or the gene table
     * changed. A reference check in each frame; the work runs only on a change.
     */
    void followModel() {
        if (!this.candidate.hasModel()) {
            return;
        }
        EditModel model = this.candidate.model();
        if (model == this.shownModel) {
            return;
        }
        this.shownModel = model;
        DinoData shownCandidate = model.candidate();
        AnimalPicker.Pool pool = pool();
        DonorChoices donors = new DonorChoices(pool);
        this.donorRows.show(model, donors.count(), pool.gates());
        this.effects.show(EffectPanel.rowsOf(model, EditPage::isRandomGeneDonor));
        this.effects.showSwatches(EffectPanel.swatchesOf(model));
        this.riskStrip.show(model.risk(), model.sources().risk());
        this.grid.show(model);
        var picked = this.grid.picked();
        if (picked != null && !this.grid.canOpen(picked)) {
            closeGene();
        } else {
            this.geneControl.show(model, this.nowSeconds);
        }
        this.picker.follow(shownCandidate, donors, this.screen.getFont());
    }

    /** Returns what picks the animals of the picker: the drive in the slot and the gene table. */
    private AnimalPicker.Pool pool() {
        return new AnimalPicker.Pool(
                this.shownDrive,
                GeneTable.current(),
                DefaultBase::isDinosaur,
                gates(),
                this::coloursOf);
    }

    /**
     * Returns true for an animal whose DNA rolls each number gene at hatch: the villager (D578).
     */
    private static boolean isRandomGeneDonor(EntityType<?> type) {
        return type.builtInRegistryHolder().is(DonorEffects.RANDOM_GENE_DONOR);
    }

    /** Opens the animal picker for a row, with the animals or the coats that the target lists. */
    private void openPicker(AnimalPicker.Target target) {
        this.picker.open(
                target,
                this.candidate.model().candidate(),
                new DonorChoices(pool()),
                this.nowSeconds,
                this.screen.getFont());
        this.screen.setFocused(this.picker);
    }

    /**
     * Takes the picked animal on the press: the picker closes and the row fills in the same frame,
     * and the picker holds the candidate until the let-go ({@link #letGo}), which sends it
     * (decision 7). After a coat the picker stays open for its donor, so the next click swaps the
     * coat (D904). A dinosaur below the clone threshold is only looked at (decision 23): the picker
     * holds it and it is never sent; the next pick, a control of the page or the page's hiding
     * drops it. A base that the page sends drops the colour try with the old one (D840).
     */
    private void pick(AnimalPicker.Choice choice) {
        AnimalPicker.Target target = this.picker.target();
        if (target == null) {
            return;
        }
        discardLook();
        DinoData next = this.picker.take(choice, this.candidate.model(), this::modelOf);
        if (next == null) {
            return;
        }
        changeCandidate(this.picker, next);
        if (AnimalPicker.switchesBase(target, choice)) {
            // Another base starts a clean genome (D840): the try's colours go with the old base.
            this.colourTry.drop();
        }
        if (choice.needsDna()) {
            this.lookHeld = true;
            return;
        }
        this.pickPending = true;
        this.pendingDonor = DonorChoices.addedName(target, choice);
    }

    /**
     * Ends a pick when the mouse or the key is let go: the candidate is sent when the server's
     * check passes it, else it goes back. Does nothing with no pick waiting.
     */
    private void letGo() {
        if (!this.pickPending) {
            return;
        }
        this.pickPending = false;
        Component added =
                AnimalPicker.donorAddedMessage(
                        this.candidate.model(), serverGenome(), this.pendingDonor);
        releaseControl(this.picker);
        this.pendingDonor = null;
        if (added != null) {
            showEvent(added, SequencerSprites.MESSAGE_ACCENT);
        }
    }

    /** Shows why the check refuses a released candidate (F3). */
    private void showRefusal(EditVerdict verdict) {
        showEvent(ColourRules.refusal(verdict), SequencerSprites.MESSAGE_ACCENT);
    }

    private static void playClick() {
        AbstractWidget.playButtonClickSound(Minecraft.getInstance().getSoundManager());
    }

    /** Drops a pick whose mouse button is still down, and sends nothing. */
    private void discardPick() {
        if (this.pickPending) {
            this.pickPending = false;
            this.pendingDonor = null;
            this.candidate.discard(this.picker);
        }
    }

    /** Drops a dinosaur that the picker holds only to look at, and sends nothing. */
    private void discardLook() {
        if (this.lookHeld) {
            this.lookHeld = false;
            this.candidate.discard(this.picker);
        }
    }

    /** Ends a pick by the mouse when the button that made it is let go; other buttons do not. */
    @Override
    public void mouseReleased(MouseButtonEvent event) {
        this.geneControl.mouseReleased(event);
        if (event.button() == this.pickButton) {
            letGo();
        }
    }

    /**
     * Takes every click while the picker is open: one outside it or on its close mark closes it,
     * and one on the panel goes to its list, which lies over the page's other widgets.
     */
    @Override
    public boolean mouseClicked(MouseButtonEvent event) {
        // Apply, then the preview, take a click before the click outside a gene panel closes it.
        boolean onPreview = this.preview.isPointerOnWindow(event.x(), event.y());
        boolean keeps = EditPreview.keepsPanel(this.grid.picked() != null, onPreview);
        if (this.colour.clickOutsideApply(event)
                || !keeps && this.colour.mouseClicked(event, this.nowSeconds)
                || !keeps && this.geneControl.mouseClicked(event, this.nowSeconds)) {
            return true;
        }
        if (!this.picker.isOpen()) {
            return false;
        }
        boolean onClose = this.picker.isOnCloseMark(event.x(), event.y(), this.nowSeconds);
        if (onClose || !this.picker.panelContains(event.x(), event.y(), this.nowSeconds)) {
            this.picker.close();
            return true;
        }
        if (!this.pickPending) {
            // The coats stay open while a pick waits: another button must not take the pick over.
            this.pickButton = event.button();
        }
        if (this.picker.mouseClicked(event, false)) {
            // As the screen does for the child that takes a click, so a drag of the bar follows.
            this.screen.setFocused(this.picker);
            this.screen.setDragging(true);
        }
        return true;
    }

    /**
     * Takes no key while a pick waits for the mouse to be let go, except Esc, which closes the
     * screen and drops the pick when the picker is closed. Closes the open picker on Esc, so Esc
     * does not close the screen then, and gives the open picker its keys.
     */
    @Override
    public boolean keyPressed(KeyEvent event) {
        if (this.pickPending && !event.isEscape()) {
            // The pick holds the candidate until the mouse is let go: no key may reach a control
            // that would take it. Esc still closes the open picker, else the screen.
            return true;
        }
        if (this.preview.keyPressed(event)) {
            return true;
        }
        if (ColourRules.closesOnKey(event, this.grid.picked())) {
            closeGene();
            return true;
        }
        if (!this.picker.isOpen()) {
            return false;
        }
        if (event.isEscape()) {
            this.picker.close();
            return true;
        }
        // The screen focuses the row that opened the picker after its click, so the picker's keys
        // go to it from here, and it takes the focus, which shows the row of the keys.
        if (!this.picker.isFocused()) {
            this.screen.setFocused(this.picker);
        }
        return this.picker.keyPressed(event);
    }

    /**
     * Installs a changed candidate from a control of the page, such as a donor slider's change, and
     * builds its model at once, so every part of the page shows it in this frame. The control holds
     * the candidate until its own release ({@link #releaseControl}). While a pick waits for the
     * mouse to be let go, no other control may change the candidate, so the pick is sent only on
     * that release.
     *
     * @param control the control that changed the candidate
     * @param next the new candidate
     */
    void changeCandidate(Object control, DinoData next) {
        if (this.pickPending && control != this.picker) {
            return;
        }
        if (this.lookHeld && control != this.picker) {
            // The change was made from the looked-at dinosaur: drop both, so neither is sent.
            discardLook();
            return;
        }
        this.candidate.change(control, next);
    }

    /**
     * Ends the hold of a control: its own release callback calls this. Sends the candidate when the
     * server's check passes a change; else the candidate goes back to the Sequencer's genome. The
     * release of a control that holds nothing does nothing.
     *
     * @param control the control that the player let go of
     */
    void releaseControl(Object control) {
        this.candidate.release(control);
    }

    /**
     * Shows an event message of the page's controls, such as "Wolf added as a donor".
     *
     * @param text the message
     * @param accent the accent sprite of its kind
     */
    void showEvent(Component text, Identifier accent) {
        // The screen's time: the page's own stops while another tab shows.
        this.message.show(text, accent, this.screen.frameSeconds());
    }

    /** Puts the event message beside an open colour window, else at the page's spot. */
    private void placeMessage(Font font) {
        Component text = this.message.text();
        boolean beside = isColourOpen() && text != null;
        int width = beside ? EventMessage.bodyWidth(font.width(text)) : 0;
        int centre = this.left + this.layout.messageCentreX(beside, width);
        Identifier frame = this.contrast.sprite(SequencerSprites.MESSAGE_FRAME);
        this.message.place(frame, centre, this.top + EditLayout.MESSAGE_TOP);
    }

    /** Returns the page's preset save; like the colour try, a resize keeps it. */
    PresetSave presetSave() {
        return this.presetSave;
    }

    private void extractPageArt(GuiGraphicsExtractor graphics) {
        if (this.layout.narrow) {
            graphics.blit(
                    RenderPipelines.GUI_TEXTURED,
                    SEQUENCE_PAGE,
                    this.left + SUB_LINE_X,
                    this.top + SUB_LINE_Y,
                    SUB_LINE_U,
                    SUB_LINE_V,
                    SUB_LINE_WIDTH,
                    SUB_LINE_HEIGHT,
                    SEQUENCE_PAGE_WIDTH,
                    SequencerFrameLayout.HEIGHT,
                    this.screen.pageArtColour());
            return;
        }
        graphics.blit(
                RenderPipelines.GUI_TEXTURED,
                PAGE,
                this.left,
                this.top,
                0,
                0,
                SequencerFrameLayout.WIDE_WIDTH,
                SequencerFrameLayout.HEIGHT,
                SequencerFrameLayout.WIDE_WIDTH,
                SequencerFrameLayout.HEIGHT,
                this.screen.pageArtColour());
    }

    @Override
    public void extract(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        double now = this.screen.frameSeconds();
        this.stepSeconds = now - this.nowSeconds;
        this.nowSeconds = now;
        Font font = this.screen.getFont();
        // The raised colour window and Inspect both cover the narrow switch's row.
        boolean covered = this.layout.narrow && (isColourOpen() || this.preview.isInspecting());
        this.viewSwitch.setShown(this.shown && !covered);
        if (!covered) {
            extractPageArt(graphics);
            this.viewSwitch.step(this.stepSeconds);
            this.viewSwitch.extract(graphics, font, this.contrast.dimText());
        }
        followModel();
        if (this.candidate.hasModel()) {
            this.colour.follow(shownModel(), this.candidate.model());
        }
        boolean inspecting = this.preview.isInspecting();
        showAdvanced(inspecting);
        if (!inspecting) {
            extractPreview(graphics, mouseX, mouseY);
        }
        boolean basic = this.shown && this.viewSwitch.view() == ViewSwitch.View.BASIC;
        // The Inspect view covers the rows: they hide under it, out of reach of the Tab key.
        basic &= !inspecting;
        this.donorRows.setShown(basic);
        if (!basic && this.picker.isOpen()) {
            this.picker.close();
        }
        if (basic) {
            this.donorRows.extract(
                    graphics, font, mouseX, mouseY, this.picker.target(), this.stepSeconds);
        }
        // The Inspect view covers the effect panel: it hides too, with no hover text and no wheel.
        // The risk strip lies below the Inspect view and stays.
        // The colour window's preview takes the room of the effect panel and the risk strip.
        boolean bottomParts = ColourRules.showsBottomParts(this.colour.isOpen());
        this.effects.visible = this.shown && !inspecting && bottomParts;
        this.effects.step(this.stepSeconds);
        this.effects.extractRenderState(graphics, mouseX, mouseY, partialTick);
        this.riskStrip.visible = this.shown && bottomParts;
        this.riskStrip.step(this.stepSeconds);
        this.riskStrip.extractRenderState(graphics, mouseX, mouseY, partialTick);
        boolean keyboard = this.screen.isLastInputKeyboard();
        this.colour.showOutside(outsideRoom(inspecting, bottomParts), this.effects.visible);
        if (!inspecting) {
            this.colour.extractOutside(graphics, mouseX, mouseY, this.stepSeconds, keyboard);
        }
        showGlow(basic);
        this.picker.extractPanel(graphics, font, mouseX, mouseY, this.nowSeconds, this.stepSeconds);
        // Over the picker: the ring of its glow lies on the panel's edge (PANEL_GLOW).
        this.glow.extract(graphics, this.nowSeconds);
        extractAdvanced(graphics, font, mouseX, mouseY);
        if (inspecting) {
            extractPreview(graphics, mouseX, mouseY);
            this.colour.extractOutside(graphics, mouseX, mouseY, this.stepSeconds, keyboard);
        }
        placeMessage(font);
        this.message.extract(graphics, font, this.nowSeconds);
    }

    /**
     * Returns the preview's room that the colour badge and Apply sit in while the colour window is
     * closed: the Inspect view, the box beside an open panel, or the wide box; null while the
     * window is open or the page hides.
     */
    private @Nullable ScreenRectangle outsideRoom(boolean inspecting, boolean windowClosed) {
        if (!this.shown || !windowClosed) {
            return null;
        }
        return this.layout.outsideRoom(inspecting, isPanelOpen());
    }

    private void showAdvanced(boolean inspecting) {
        boolean advanced = this.shown && this.viewSwitch.view() == ViewSwitch.View.ADVANCED;
        if (!advanced && this.grid.picked() != null) {
            closeGene();
        }
        this.geneControl.setShown(advanced && !inspecting);
        this.colour.setShown(advanced && !inspecting);
        this.grid.visible =
                advanced && !inspecting && !this.geneControl.isPhenotype() && !this.colour.isOpen();
    }

    private void extractAdvanced(GuiGraphicsExtractor graphics, Font font, int mouseX, int mouseY) {
        boolean keyboard = this.screen.isLastInputKeyboard();
        this.grid.extract(graphics, font, mouseX, mouseY, keyboard);
        this.geneControl.extract(
                graphics, mouseX, mouseY, this.nowSeconds, this.stepSeconds, keyboard);
        this.colour.extract(graphics, mouseX, mouseY, this.nowSeconds, this.stepSeconds, keyboard);
    }

    /**
     * Shows the candidate's animal in the preview and draws it: under the rows and the picker, or
     * as the Inspect view over the whole page.
     */
    private void extractPreview(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        if (this.candidate.hasModel()) {
            // The one value of the editing file that the preview reads: no list copy per frame.
            int censorBelow = NublarConfig.editing().previewCensorBelow();
            this.preview.follow(shownModel(), this.shownDrive, censorBelow);
        }
        this.preview.extract(
                graphics,
                mouseX,
                mouseY,
                this.nowSeconds,
                this.stepSeconds,
                ARGB.alphaFloat(this.screen.pageArtColour()));
    }

    /** Puts the one glow on the input needed next: the open picker, else the row that adds. */
    private void showGlow(boolean basic) {
        DonorRowWidget next = this.donorRows.nextInputRow();
        if (basic && this.picker.isOpen()) {
            ScreenRectangle box = this.picker.box();
            this.glow.show(
                    SequencerWidgetLooks.PANEL_GLOW,
                    box.left() + this.picker.slideOffset(this.nowSeconds),
                    box.top(),
                    box.width(),
                    box.height());
        } else if (basic && next != null) {
            this.glow.show(
                    SequencerWidgetLooks.BUTTON_GLOW,
                    next.getX(),
                    next.getY(),
                    next.getWidth(),
                    next.getHeight());
        } else {
            this.glow.hide();
        }
    }

    /** Returns the whole text of a cut view label, row name or animal name under the pointer. */
    @Override
    public @Nullable Component tooltip(int mouseX, int mouseY) {
        // First the preview: its Inspect view covers the other parts of the page.
        Component cut = this.preview.tooltip(mouseX, mouseY);
        if (cut != null) {
            return cut;
        }
        Component label = this.viewSwitch.tooltip(mouseX, mouseY);
        if (label == null) {
            label = this.colour.tooltip(mouseX, mouseY);
        }
        if (label == null) {
            label = this.grid.tooltip(mouseX, mouseY);
        }
        if (label == null) {
            label = this.geneControl.tooltip(mouseX, mouseY);
        }
        if (label == null) {
            label = this.donorRows.tooltip(mouseX, mouseY);
        }
        if (label == null) {
            label = this.picker.titleTooltip(mouseX, mouseY, this.nowSeconds);
        }
        if (label == null) {
            label = this.effects.tooltip(mouseX, mouseY);
        }
        if (label == null) {
            label = this.riskStrip.tooltip(mouseX, mouseY);
        }
        return label == null && this.picker.isOpen() ? this.picker.tooltip() : label;
    }

    /** Returns the event message while it shows, else the open picker's title. */
    @Override
    public Component narration() {
        Component event = this.message.text();
        if (event != null && this.message.isShowing(this.nowSeconds)) {
            return event;
        }
        return this.picker.isOpen() ? this.picker.title() : Component.empty();
    }

    /**
     * Returns the model that the preview and the colour window show: the candidate with the colour
     * try. Built again only when the candidate's model or the try changed.
     */
    EditModel shownModel() {
        EditModel model = this.candidate.model();
        if (!this.colourTry.isActive()) {
            return model;
        }
        EditModel tried = this.triedModel;
        boolean stale = model != this.triedFrom || this.colourTry.version() != this.triedVersion;
        if (tried == null || stale) {
            tried = modelOf(this.colourTry.applyTo(model.candidate()));
            this.triedModel = tried;
            this.triedFrom = model;
            this.triedVersion = this.colourTry.version();
        }
        return tried;
    }

    /**
     * Sets new layer colours as the colour try: the preview shows them at once, the server gets
     * them only with Apply.
     *
     * @param colours the colour of each layer
     */
    void changeColourTry(Map<VariantLayer, LayerColour> colours) {
        if (this.candidate.hasModel()) {
            this.colourTry.set(
                    this.candidate.withoutLocked(colours), this.candidate.model().candidate());
        }
    }

    /**
     * Apply: sends the candidate with the colour try in the checked edit packet when no Apply waits
     * and the server's check passes it ({@link ColourRules#apply}). The try ends with the saved
     * genome after the server's answer; a refusal, here or by the server, shows its reason and
     * keeps the try.
     */
    void applyColours() {
        if (!this.colourTry.isActive() || !this.candidate.hasModel()) {
            return;
        }
        Component refusal =
                ColourRules.apply(this.candidate, this.colourTry, this.presetSave, shownModel());
        if (refusal != null) {
            showEvent(refusal, SequencerSprites.MESSAGE_ACCENT);
        }
    }

    /**
     * Puts the colour of a donor swatch on a layer as a try: the first swatch on the first swatch
     * layer of the server's rule ({@link ColourRules#swatchLayers}), the second on the second; the
     * swap changes the two. It works with the colour gene locked.
     */
    private void putSwatch(int rgb, int swatch) {
        if (!this.candidate.hasModel()) {
            return;
        }
        EditModel model = this.candidate.model();
        DinoData genome = model.candidate();
        List<VariantLayer> targets =
                ColourRules.swatchLayers(this.colourTry.applyTo(genome), model);
        boolean toFirst = (swatch == 0) != this.colourTry.isSwapped();
        changeColourTry(
                ColourRules.swatchTry(this.colourTry.colours(genome), targets, rgb, toFirst));
    }

    /**
     * Takes the server's answer to a packet of this menu, which {@link EditView#answer} hands on: a
     * refused edit shows its reason, and the answer to the awaited Apply or save ends its wait
     * ({@link ColourRules#serverAnswer}).
     *
     * @param answer the server's answer
     */
    private void acceptEditAnswer(EditAnswerPayload answer) {
        Component shown =
                ColourRules.serverAnswer(
                        answer, this.colour::presetAnswered, this.colourTry, serverGenome());
        if (shown != null) {
            showEvent(shown, SequencerSprites.MESSAGE_ACCENT);
        }
    }

    /**
     * Takes the server's answer to Natural, Random or Reset as a try; a roll with the colour gene
     * locked shows why.
     *
     * @param trial the server's colour try
     */
    void acceptColourTrial(ColourTrialPayload trial) {
        if (trial.containerId() != this.menu.containerId) {
            return;
        }
        if (trial.result() == ColourTrialResult.LOCKED) {
            showEvent(
                    Component.translatable(ColourControl.KEY + "locked"),
                    SequencerSprites.MESSAGE_ACCENT);
            return;
        }
        changeColourTry(trial.colours());
    }

    /** The page's side of the donor rows: the candidate and the picker. */
    private final class Controls implements DonorRows.Host {
        @Override
        public EditModel model() {
            return EditPage.this.candidate.model();
        }

        @Override
        public void change(Object control, DinoData next) {
            EditPage.this.changeCandidate(control, next);
        }

        @Override
        public void release(Object control) {
            EditPage.this.releaseControl(control);
            playClick();
        }

        @Override
        public void dropLook() {
            EditPage.this.discardLook();
        }

        @Override
        public void openPicker(AnimalPicker.Target target) {
            EditPage.this.openPicker(target);
        }
    }
}
