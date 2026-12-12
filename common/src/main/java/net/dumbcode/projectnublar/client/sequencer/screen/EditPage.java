package net.dumbcode.projectnublar.client.sequencer.screen;

import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.AnimalCard;
import net.dumbcode.projectnublar.api.dinosaur.BaseSpecies;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMenu;
import net.dumbcode.projectnublar.config.EditGates;
import net.dumbcode.projectnublar.config.EditingConfig;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.gui.motion.ContrastLevel;
import net.dumbcode.projectnublar.gui.motion.MotionSettings;
import net.dumbcode.projectnublar.gui.widget.ColourSwatch;
import net.dumbcode.projectnublar.gui.widget.EventMessage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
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
 * drawEA} of {@code docs/mockups/2026-10-30-sequencer-m3e-mockup.html}). The parts of the two views
 * join from F1.5 Task 16 on; each reads the one {@link EditModel} of the page.
 *
 * <p>The page holds the candidate genome: a copy of the Sequencer's genome in the form that the
 * page writes ({@link EditModel#toNewForm}), which the controls change. It builds a new model when
 * the candidate, the drive in the slot or the gene table changes, never per frame. When the player
 * lets go of a control it sends the candidate in the checked edit packet, but only a candidate that
 * the server's check passes and that the player changed; any other goes back to the Sequencer's
 * genome. While the player holds no control, the candidate follows the Sequencer's genome when the
 * server changes it. The page ignores the narrow window until F1.5 Task 21. Client thread only.
 */
final class EditPage implements SequencerPage {
    /** The Edit page art with its trapezoid painted out; the switch draws the trapezoid. */
    private static final Identifier PAGE = Constants.modLoc("textures/gui/edit_page_plain.png");

    private final SequencerScreen screen;
    private final SequencerMenu menu;
    private final ViewSwitch viewSwitch = new ViewSwitch();
    private final EventMessage message =
            new EventMessage(SequencerSprites.MESSAGE_FRAME, SequencerWidgetLooks.MESSAGE);
    private ContrastLevel contrast = MotionSettings.contrast();
    private int left;
    private int top;
    private boolean shown;
    private double nowSeconds;
    private double stepSeconds;

    /** The Sequencer's genome that the candidate last followed, by identity; null before any. */
    private @Nullable DinoData followed;

    /** {@link #followed} in the form that the page writes: the candidate with no change. */
    private DinoData unchanged = new DinoData();

    private DinoData candidate = new DinoData();
    private DriveData shownDrive = DriveData.EMPTY;
    private @Nullable GeneTable shownTable;
    private @Nullable EditModel model;

    /**
     * Makes the page of a screen.
     *
     * @param screen the frame that hosts the page
     */
    EditPage(SequencerScreen screen) {
        this.screen = screen;
        this.menu = screen.getMenu();
    }

    @Override
    public void init(int left, int top, boolean narrow) {
        this.left = left;
        this.top = top;
        this.contrast = MotionSettings.contrast();
        this.viewSwitch.place(left, top, this.screen.getFont());
        for (AbstractWidget label : this.viewSwitch.widgets()) {
            this.screen.addPageWidget(label);
        }
        this.message.place(
                this.contrast.sprite(SequencerSprites.MESSAGE_FRAME),
                left + EditLayout.MESSAGE_CENTRE_X,
                top + EditLayout.MESSAGE_TOP);
        refresh();
    }

    /** Chooses the Advanced view, which shows when the page shows next. */
    void chooseAdvanced() {
        this.viewSwitch.snapTo(ViewSwitch.View.ADVANCED);
    }

    @Override
    public void onShown() {
        this.shown = true;
        this.viewSwitch.setShown(true);
    }

    /** Hides the page and goes back to the Basic view, which its tab opens with. */
    @Override
    public void onHidden() {
        this.shown = false;
        this.viewSwitch.setShown(false);
        this.viewSwitch.snapTo(ViewSwitch.View.BASIC);
    }

    /** Follows the Sequencer's genome, the drive and the gene table when one of them changed. */
    @Override
    public void containerTick() {
        refresh();
    }

    /**
     * Takes the Sequencer's genome as the candidate when the server changed it and the player holds
     * no control, then builds a new model when the candidate, the drive or the gene table changed.
     */
    private void refresh() {
        boolean changed = followServer();
        DriveData drive = DriveData.fromStack(this.menu.storageSlot.getItem());
        GeneTable table = GeneTable.current();
        if (changed || this.model == null || drive != this.shownDrive || table != this.shownTable) {
            this.shownDrive = drive;
            this.shownTable = table;
            rebuildModel();
        }
    }

    /** Returns true when the candidate became the Sequencer's new genome. */
    private boolean followServer() {
        DinoData server = serverGenome();
        if (server == null || server == this.followed || isHoldingControl()) {
            return false;
        }
        // The client loads a new object at each block update; only new content is a change.
        boolean newContent = this.followed == null || !server.equals(this.followed);
        this.followed = server;
        if (newContent) {
            this.unchanged = EditModel.toNewForm(server, gates());
            this.candidate = this.unchanged;
        }
        return newContent;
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

    /** Returns true while the player drags a control of the page: not a view label. */
    private boolean isHoldingControl() {
        return this.shown
                && this.screen.isDragging()
                && !this.viewSwitch.isLabel(this.screen.getFocused());
    }

    private void rebuildModel() {
        EditingConfig editing = NublarConfig.editing();
        this.model =
                EditModel.of(
                        this.candidate,
                        new EditModel.Sources(
                                this.shownDrive,
                                GeneTable.current(),
                                editing.gates(),
                                editing.risk(),
                                baseSpecies(this.candidate.getBaseDino()),
                                this::coloursOf));
    }

    private static EditGates gates() {
        return NublarConfig.editing().gates();
    }

    /**
     * Returns the facts of the base species that the client knows. A client of a dedicated server
     * has no species record, so the variants and colour layers of {@link BaseSpecies#of} stay those
     * of no record until the client has a layer table of its own; the server checks them.
     */
    private static BaseSpecies baseSpecies(@Nullable EntityType<?> base) {
        return BaseSpecies.of(base, type -> SpeciesData.FALLBACK);
    }

    /** Returns the three colours of a donor: its animal card's set, else the dim set. */
    private ColourSwatch coloursOf(EntityType<?> animal) {
        AnimalCard card = AnimalCard.of(animal);
        if (card != null && card.colours().isPresent()) {
            AnimalCard.ColourSet set = card.colours().get();
            return new ColourSwatch(
                    ARGB.opaque(set.first()), ARGB.opaque(set.second()), ARGB.opaque(set.third()));
        }
        int dim = this.contrast.dimText();
        return new ColourSwatch(dim, dim, dim);
    }

    /**
     * Sends the candidate when the player lets go of a control and the server's check passes a
     * change; else the candidate goes back to the Sequencer's genome.
     */
    @Override
    public void mouseReleased(MouseButtonEvent event) {
        if (isHoldingControl()) {
            commitCandidate();
        }
    }

    private void commitCandidate() {
        EditModel shownModel = this.model;
        if (shownModel == null) {
            return;
        }
        if (shownModel.isSendable(this.unchanged)) {
            this.screen.sendUpdate(shownModel.candidate());
        } else if (!this.candidate.equals(this.unchanged)) {
            this.candidate = this.unchanged;
            rebuildModel();
        }
    }

    /**
     * Shows an event message of the page's controls, such as "Wolf added as a donor".
     *
     * @param text the message
     * @param accent the accent sprite of its kind
     */
    void showEvent(Component text, Identifier accent) {
        this.message.show(text, accent, this.nowSeconds);
    }

    @Override
    public void extract(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        double now = this.screen.frameSeconds();
        this.stepSeconds = now - this.nowSeconds;
        this.nowSeconds = now;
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
        Font font = this.screen.getFont();
        this.viewSwitch.step(this.stepSeconds, mouseX, mouseY, this.screen.isLastInputKeyboard());
        this.viewSwitch.extract(graphics, font, this.contrast.dimText());
        this.message.extract(graphics, font, this.nowSeconds);
    }

    /** Returns the whole text of a cut view label under the pointer. */
    @Override
    public @Nullable Component tooltip(int mouseX, int mouseY) {
        return this.viewSwitch.tooltip(mouseX, mouseY);
    }

    /** Returns the event message while it shows. */
    @Override
    public Component narration() {
        Component event = this.message.text();
        return event != null && this.message.isShowing(this.nowSeconds) ? event : Component.empty();
    }
}
