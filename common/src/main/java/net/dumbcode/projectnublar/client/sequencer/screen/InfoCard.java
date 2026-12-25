package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.ProjectNublar;
import net.dumbcode.projectnublar.api.dinosaur.AnimalCard;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.SkinSet;
import net.dumbcode.projectnublar.api.dinosaur.SkinSets;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.gui.motion.ContrastLevel;
import net.dumbcode.projectnublar.gui.motion.Easing;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/**
 * The info card of the Sequence tab for one row of the species list: the turning animal ({@link
 * CardModel}) with its name in a chip, its time period and diet ("Cretaceous · Carnivore"), the
 * eggs of the species that hatched and failed on this drive, and how many of its skin sets hatched
 * from it. The places, colours and the 3 px slide of a new animal are those of {@code drawSeq} in
 * the approved mock-up {@code docs/mockups/2026-10-30-sequencer-m3e-mockup.html}.
 *
 * <p>In the narrow frame ({@code drawSeqN}) the card fills the width: the texts are right of a
 * larger animal, and the link back to the list has the room above it ({@link BackLink}). The whole
 * card slides in there, so a new animal has no slide of its own.
 *
 * <p>The animal has the controls of the Edit tab's preview ({@link PreviewHand}): a drag turns it,
 * the wheel zooms, a right drag moves it, and the button in the bottom right corner opens the
 * Inspect view over the page, which "‹ Back" or Esc closes. An animal whose sexes look different
 * has a small button in the top right corner, which shows the other sex (D911, option C of {@code
 * docs/mockups/2026-12-16-sequence-preview-sex-button.png}).
 *
 * <p>The card makes its texts when the row, the drive data or the species data changes, not in each
 * frame. Client thread only.
 */
final class InfoCard {
    private static final String KEY = "gui." + Constants.MODID + ".sequencer.card.";
    private static final String PERIOD_KEY = "period." + Constants.MODID + ".";
    private static final String DIET_KEY = "diet." + Constants.MODID + ".";

    /** The period of an animal with no species record: every vanilla animal. */
    private static final String MODERN = "modern";

    private static final Component NONE_SELECTED = Component.translatable(KEY + "none");
    private static final int TEXT_COLOUR = 0xFFFFFFFF;

    /** The red of a failure ({@code P.bad}). */
    private static final int FAILED_COLOUR = 0xFFE08080;

    /** The model area: rgba(25, 59, 89, 0.45). */
    private static final int MODEL_AREA_COLOUR = 0x73193B59;

    /** The height of the card in both frames. */
    private static final int HEIGHT = 108;

    private static final int NAME_HEIGHT = 11;
    private static final int NAME_ROOM = 4;
    private static final int NAME_TEXT_Y = 2;
    private static final int TEXT_HEIGHT = 9;

    /** The texts of the wide frame, from the left top corner of the panel. */
    private static final int TEXT_X = 7;

    private static final int TEXT_WIDTH = 128;
    private static final int FACTS_Y = 71;
    private static final int DIVIDER_Y = 81;
    private static final int STAT_VALUE_Y = 85;
    private static final int STAT_LABEL_Y = 94;
    private static final int STAT_DIVIDER_HEIGHT = 16;

    /** The middle of the first stat from the left of the texts, and the step to the next one. */
    private static final int STAT_MIDDLE_X = 21;

    private static final int STAT_PITCH = 43;

    /** The line between two stats, left of the middle of the second one. */
    private static final int STAT_DIVIDER_STEP = 22;

    private static final int HINT_Y = 51;

    /** The texts of the narrow frame, right of the animal. */
    private static final int SIDE_X = 172;

    private static final int SIDE_WIDTH = 86;
    private static final int SIDE_PERIOD_Y = 21;
    private static final int SIDE_DIET_Y = 32;
    private static final int SIDE_DIVIDER_Y = 44;
    private static final int SIDE_STATS_Y = 50;
    private static final int SIDE_STAT_PITCH = 13;

    /** The words of the stats start here, or 4 px right of a longer number. */
    private static final int SIDE_LABEL_STEP = 24;

    private static final int SIDE_LABEL_GAP = 4;

    private static final int SLIDE_PIXELS = 3;

    /** The free room between the name's chip and the sex button. No source: a guess. */
    private static final int NAME_GAP = 2;

    /** The free room under the Inspect button: the mock-up's. */
    private static final int BUTTON_ROOM_BELOW = 3;

    /** The controls' room to the edge of the Inspect view, and its name right of "‹ Back". */
    private static final int INSPECT_INSET = 3;

    private static final int INSPECT_NAME_X = 54;

    private static final Identifier INSPECT_FRAME =
            Constants.modLoc("sequencer/edit/inspect_frame");
    private static final String PREVIEW_KEY = "gui." + Constants.MODID + ".sequencer.edit.preview.";

    private final PreviewView view = new PreviewView();
    private final CardModel model;
    private final PreviewHand.Window window = new ModelWindow();

    /** The model sees each change of the view by itself, so the hand has nothing to tell. */
    private final PreviewHand hand = new PreviewHand(this.view, this.window, () -> {});

    private final PreviewInspectButton inspectButton =
            new PreviewInspectButton(() -> openInspect(true), this.window);
    private final SexButton sexButton;
    private final BackLink inspectBack;
    private final Runnable onInspectChange;
    private Places places = Places.WIDE;
    private int x;
    private int y;

    /** The model area, and the Inspect view that it grows to, on the screen. */
    private ScreenRectangle modelBox = ScreenRectangle.empty();

    private ScreenRectangle inspectBox = ScreenRectangle.empty();
    private boolean inspecting;

    /** The pan of the card while the Inspect view is open: closing the view gives it back. */
    private float cardPanX;

    private float cardPanY;

    /** True while the page shows the card, and while the animal's two sexes look different. */
    private boolean onPage;

    private boolean hasSexes;

    /** The left top corner of the name's chip. */
    private int nameX;

    private int nameY;
    private Identifier panel = SequencerSprites.CARD_PANEL;
    private Identifier inspectFrame = INSPECT_FRAME;
    private Identifier chipButton = SequencerSprites.EDIT_CHIP_BUTTON;
    private int dimColour = ContrastLevel.STANDARD.dimText();
    private int lineColour = ContrastLevel.STANDARD.line();
    private @Nullable SpeciesRow row;
    private @Nullable DriveData drive;
    private Easing.@Nullable Tween slide;
    private FittedText name = FittedText.EMPTY;
    private Component facts = Component.empty();

    /** The facts of the wide frame in one line. */
    private FittedText factsLine = FittedText.EMPTY;

    /** The facts of the narrow frame in two lines; the second one can be empty. */
    private FittedText periodLine = FittedText.EMPTY;

    private FittedText dietLine = FittedText.EMPTY;
    private List<Stat> stats = List.of();

    /** The words of the stats in the narrow frame, and where they start from the numbers. */
    private List<FittedText> sideLabels = List.of();

    private int sideLabelStep = SIDE_LABEL_STEP;

    /**
     * Makes a card with no animal.
     *
     * @param previews the preview animals of the screen
     * @param onInspectChange runs after the Inspect view opened or closed, so that the page shows
     *     or hides what it covers
     */
    InfoCard(LegacyEntityPreview previews, Runnable onInspectChange) {
        this.model = new CardModel(previews, this.view);
        this.sexButton = new SexButton(this.model);
        this.onInspectChange = Objects.requireNonNull(onInspectChange, "onInspectChange");
        this.inspectBack =
                new BackLink(
                        Component.translatable(PREVIEW_KEY + "back"),
                        Component.translatable(PREVIEW_KEY + "back.narration"),
                        this::closeInspect);
        this.hand.setUsage(Component.translatable(PREVIEW_KEY + "hint"));
        setShown(false, false);
    }

    /**
     * Returns the time period and the diet of an animal.
     *
     * @param species the client's record of the species, or null for an animal with none, which is
     *     modern
     * @param card the card that the server sent for the animal, or null for none: no diet shows
     */
    static Component facts(@Nullable SpeciesProjection species, @Nullable AnimalCard card) {
        Component period = period(species);
        return card == null ? period : Component.translatable(KEY + "facts", period, diet(card));
    }

    /**
     * Returns the time period of an animal.
     *
     * @param species the client's record of the species, or null for an animal with none, which is
     *     modern
     */
    static Component period(@Nullable SpeciesProjection species) {
        String period = species == null ? MODERN : species.period();
        return Component.translatableWithFallback(
                PERIOD_KEY + period, ProjectNublar.checkReplace(period));
    }

    private static Component diet(@Nullable AnimalCard card) {
        return card == null
                ? Component.empty()
                : Component.translatable(DIET_KEY + card.diet().getSerializedName());
    }

    /**
     * Returns the stats row of a species on a drive: the eggs that hatched, the eggs that failed,
     * and the skin sets of the species of which one clone or more hatched.
     *
     * @param drive the drive's data
     * @param species the species
     * @param sets the skin sets of the species; none for a vanilla animal
     */
    static List<Stat> stats(DriveData drive, EntityType<?> species, List<SkinSet> sets) {
        int hatchedSets = 0;
        for (SkinSet set : sets) {
            if (drive.hatched(species, set.id()) > 0) {
                hatchedSets++;
            }
        }
        return List.of(
                stat("hatched", drive.hatched(species), TEXT_COLOUR),
                stat("failed", drive.failed(species), FAILED_COLOUR),
                stat("variants", hatchedSets, TEXT_COLOUR));
    }

    /**
     * Returns the middle of a stat of the wide frame, from the left of the texts.
     *
     * @param column the place of the stat in the row, 0 for the first one
     */
    static int statMiddle(int column) {
        return STAT_MIDDLE_X + column * STAT_PITCH;
    }

    /**
     * Returns the place of the line between a stat of the wide frame and the one before it, from
     * the left of the texts.
     *
     * @param column the place of the stat in the row, 1 for the second one
     */
    static int statDivider(int column) {
        return statMiddle(column) - STAT_DIVIDER_STEP;
    }

    private static Stat stat(String key, int count, int colour) {
        Component value = Component.literal(Integer.toString(count)).withStyle(ChatFormatting.BOLD);
        return new Stat(Component.translatable(KEY + key), value, colour);
    }

    /**
     * Places the card and takes the player's contrast level. Call it when the screen places its
     * parts, on open and on resize. An open Inspect view stays open.
     *
     * @param panelBox the panel of the card on the screen
     * @param inspectBox the Inspect view on the screen
     * @param narrow true for the narrow frame
     * @param contrast the player's contrast level
     * @param font the screen's font
     */
    void place(
            ScreenRectangle panelBox,
            ScreenRectangle inspectBox,
            boolean narrow,
            ContrastLevel contrast,
            Font font) {
        this.places = narrow ? Places.NARROW : Places.WIDE;
        this.x = panelBox.left();
        this.y = panelBox.top();
        this.inspectBox = inspectBox;
        this.panel = contrast.sprite(SequencerSprites.CARD_PANEL);
        this.inspectFrame = contrast.sprite(INSPECT_FRAME);
        this.chipButton = contrast.sprite(SequencerSprites.EDIT_CHIP_BUTTON);
        this.sexButton.setLook(font, this.chipButton);
        this.dimColour = contrast.dimText();
        this.lineColour = contrast.line();
        this.inspectBack.place(inspectBox.left(), inspectBox.top(), font);
        // The font can be another one.
        layOut();
    }

    /** Places the model area or the Inspect view, its buttons and the name; fits the texts next. */
    private void layOut() {
        CardModel.Area area = this.inspecting ? this.places.inspectArea : this.places.modelArea;
        this.modelBox =
                this.inspecting
                        ? this.inspectBox
                        : new ScreenRectangle(
                                this.x + this.places.modelX,
                                this.y + this.places.modelY,
                                area.width(),
                                area.height());
        this.view.clampPan(
                this.modelBox.left(),
                this.modelBox.top(),
                this.modelBox.right(),
                this.modelBox.bottom());
        int nameInset = this.inspecting ? INSPECT_INSET : this.places.nameStep;
        this.nameX = this.modelBox.left() + (this.inspecting ? INSPECT_NAME_X : nameInset);
        this.nameY = this.modelBox.top() + nameInset;
        this.model.setArea(area, animalRoom());
        int buttonRight = this.modelBox.right() - (this.inspecting ? INSPECT_INSET : 0);
        int buttonX = buttonRight - PreviewInspectButton.WIDTH;
        this.sexButton.setPosition(buttonX, this.nameY);
        this.inspectButton.setPosition(
                buttonX, this.modelBox.bottom() - BUTTON_ROOM_BELOW - PreviewInspectButton.HEIGHT);
        refresh();
    }

    ScreenRectangle animalRoom() {
        return animalRoom(this.modelBox, this.nameY, this.inspecting);
    }

    /** The name slides down with the model. Keep its whole row clear even during a pan. */
    static ScreenRectangle animalRoom(ScreenRectangle box, int nameY, boolean inspecting) {
        int top = nameY + NAME_HEIGHT + (inspecting ? 0 : SLIDE_PIXELS);
        // The picture limits the sides. Leave it free to slide horizontally with the page.
        return new ScreenRectangle(0, top, box.right() + box.width(), box.bottom() - top);
    }

    /** Returns the controls in the order of their clicks: the buttons over the hand. */
    List<AbstractWidget> widgets() {
        return List.of(this.inspectBack, this.sexButton, this.inspectButton, this.hand);
    }

    /**
     * Shows or hides the card's controls with the card.
     *
     * @param shown true while the card is on the page
     * @param active false while a slot pop-up lies over the page
     */
    void setShown(boolean shown, boolean active) {
        this.onPage = shown;
        if (!shown) {
            this.hand.letGo();
        }
        for (AbstractWidget widget : widgets()) {
            widget.active = active;
        }
        showControls();
    }

    /** Hides the controls with the page, and closes the Inspect view. */
    void hide() {
        setInspecting(false);
        setShown(false, false);
    }

    private void showControls() {
        boolean hasAnimal = this.onPage && this.row != null;
        this.hand.visible = hasAnimal;
        this.sexButton.visible = hasAnimal && this.hasSexes;
        this.inspectButton.visible = hasAnimal && !this.inspecting;
        this.inspectBack.visible = hasAnimal && this.inspecting;
    }

    /** Returns the player's view of the animal: its turn, zoom and pan. */
    PreviewView view() {
        return this.view;
    }

    /** Returns true while the Inspect view covers the page. */
    boolean isInspecting() {
        return this.inspecting;
    }

    /** Closes the Inspect view when it is open: the page shows its parts again as they were. */
    void closeInspect() {
        openInspect(false);
    }

    private void openInspect(boolean open) {
        if (setInspecting(open)) {
            this.onInspectChange.run();
        }
    }

    /**
     * Opens or closes the Inspect view. The turn and the zoom stay; the view opens centred, and the
     * card gets its own pan back, up to the edges of the zoomed animal. Returns true for a change.
     */
    private boolean setInspecting(boolean inspecting) {
        if (inspecting == this.inspecting) {
            return false;
        }
        this.inspecting = inspecting;
        this.slide = null;
        if (inspecting) {
            this.cardPanX = this.view.screenX(0, 0);
            this.cardPanY = this.view.screenY(0, 0);
        }
        this.view.centre();
        layOut();
        if (!inspecting) {
            this.view.pan(
                    this.cardPanX,
                    this.cardPanY,
                    this.modelBox.left(),
                    this.modelBox.top(),
                    this.modelBox.right(),
                    this.modelBox.bottom());
        }
        showControls();
        return true;
    }

    /** Takes a close key only while Inspect covers the card. */
    boolean keyPressed(KeyEvent event) {
        if (this.inspecting && SequencerScreen.isCloseKey(event)) {
            closeInspect();
            return true;
        }
        return false;
    }

    /** Makes the texts again at the next frame, because the facts of the animals can be others. */
    void refresh() {
        this.drive = null;
    }

    /**
     * Shows a row of the species list from this frame on. Another animal slides up 3 px in 0.15 s
     * in the wide frame; a change of the drive data changes the texts in place. The same row and
     * data do nothing. No animal closes the Inspect view.
     *
     * @param shown the row, or null for no animal
     * @param shownDrive the data of the drive in the slot
     * @param font the screen's font
     * @param nowSeconds the frame time in seconds
     */
    void show(@Nullable SpeciesRow shown, DriveData shownDrive, Font font, double nowSeconds) {
        if (shown != this.row) {
            boolean still = this.row == null || this.places == Places.NARROW || this.inspecting;
            this.row = shown;
            this.slide =
                    still
                            ? null
                            : new Easing.Tween(
                                    nowSeconds,
                                    Easing.VALUE_CHANGE_SECONDS,
                                    Easing.EMPHASIZED_DECELERATE);
            this.cardPanX = 0;
            this.cardPanY = 0;
            this.model.show(shown, nowSeconds);
        } else if (shownDrive == this.drive) {
            return;
        }
        if (shown == null) {
            closeInspect();
        } else {
            updateTexts(shown, shownDrive, font);
        }
        this.drive = shownDrive;
        showControls();
    }

    /**
     * Fits the name to its room: up to the sex button, or to the end of the model area with none.
     *
     * @param full the whole name
     * @param hasSexes true for an animal whose sexes look different: it has the sex button
     * @param font the screen's font
     */
    void fitName(Component full, boolean hasSexes, Font font) {
        this.hasSexes = hasSexes;
        int right =
                hasSexes
                        ? this.sexButton.getX() - NAME_GAP
                        : this.modelBox.right() - this.places.nameStep;
        this.name = FittedText.of(full, right - this.nameX - 2 * NAME_ROOM, font, true);
        this.hand.setMessage(full);
    }

    /** Returns the right edge of the name's chip. */
    int nameRight() {
        return this.nameX + this.name.width() + 2 * NAME_ROOM;
    }

    private void updateTexts(SpeciesRow shown, DriveData shownDrive, Font font) {
        SpeciesProjection species = SpeciesRegistry.projection(shown.species());
        fitName(shown.name(), CardModel.sexesLookDifferent(species), font);
        AnimalCard animalCard = AnimalCard.of(shown.species());
        this.facts = facts(species, animalCard);
        List<SkinSet> sets = species == null ? List.of() : SkinSets.of(species.skins());
        this.stats = stats(shownDrive, shown.species(), sets);
        if (this.places == Places.WIDE) {
            this.factsLine = FittedText.of(this.facts, TEXT_WIDTH, font, false);
            return;
        }
        this.periodLine = FittedText.of(period(species), SIDE_WIDTH, font, false);
        this.dietLine = FittedText.of(diet(animalCard), SIDE_WIDTH, font, false);
        this.sideLabelStep = SIDE_LABEL_STEP;
        for (Stat stat : this.stats) {
            this.sideLabelStep =
                    Math.max(this.sideLabelStep, font.width(stat.value()) + SIDE_LABEL_GAP);
        }
        List<FittedText> labels = new ArrayList<>(this.stats.size());
        for (Stat stat : this.stats) {
            labels.add(FittedText.of(stat.label(), SIDE_WIDTH - this.sideLabelStep, font, false));
        }
        this.sideLabels = labels;
    }

    /** Returns what the screen reader says about the animal; empty for none. */
    Component narration() {
        SpeciesRow shown = this.row;
        if (shown == null) {
            return Component.empty();
        }
        List<Component> parts = new ArrayList<>();
        parts.add(shown.name());
        parts.add(this.facts);
        for (Stat stat : this.stats) {
            parts.add(stat.label().copy().append(" ").append(stat.value()));
        }
        return CommonComponents.joinForNarration(parts.toArray(Component[]::new));
    }

    /**
     * Draws the card, but not in its Inspect view ({@link #extractInspect}).
     *
     * @param graphics the graphics of the frame
     * @param font the screen's font
     * @param mouseX the mouse x in GUI pixels
     * @param mouseY the mouse y in GUI pixels
     * @param nowSeconds the frame time in seconds
     * @param panelAlpha the alpha of the panel and its corner brackets, 0 to 1
     * @param artAlpha the alpha of the other art, 0 to 1; the text keeps its full alpha
     */
    void extract(
            GuiGraphicsExtractor graphics,
            Font font,
            int mouseX,
            int mouseY,
            double nowSeconds,
            float panelAlpha,
            float artAlpha) {
        int width = this.places.width;
        extractPanel(
                graphics,
                this.panel,
                this.x,
                this.y,
                width,
                SequencerWidgetLooks.HIGHLIGHT,
                panelAlpha);
        if (this.row == null) {
            graphics.centeredText(
                    font, NONE_SELECTED, this.x + width / 2, this.y + HINT_Y, this.dimColour);
            return;
        }
        graphics.fill(
                this.modelBox.left(),
                this.modelBox.top(),
                this.modelBox.right(),
                this.modelBox.bottom(),
                ARGB.multiplyAlpha(MODEL_AREA_COLOUR, artAlpha));
        float slid = slideOffset(nowSeconds);
        extractModel(graphics, nowSeconds, slid, artAlpha);
        int line = ARGB.multiplyAlpha(this.lineColour, artAlpha);
        if (this.places == Places.WIDE) {
            extractLines(graphics, line);
        }
        graphics.pose().pushMatrix();
        graphics.pose().translate(0, slid);
        extractName(graphics, font, artAlpha);
        if (this.places == Places.WIDE) {
            extractTexts(graphics, font);
        } else {
            extractSideTexts(graphics, font, line);
        }
        graphics.pose().popMatrix();
        this.sexButton.extractRenderState(graphics, mouseX, mouseY, 0);
        this.inspectButton.extract(graphics, this.chipButton);
    }

    /**
     * Draws the Inspect view over the page: the frame, the animal, its name, the link back and the
     * sex button.
     *
     * @param graphics the graphics of the frame
     * @param font the screen's font
     * @param mouseX the mouse x in GUI pixels
     * @param mouseY the mouse y in GUI pixels
     * @param nowSeconds the frame time in seconds
     * @param stepSeconds the time since the last frame in seconds
     * @param artAlpha the alpha of the art, 0 to 1; the text keeps its full alpha
     */
    void extractInspect(
            GuiGraphicsExtractor graphics,
            Font font,
            int mouseX,
            int mouseY,
            double nowSeconds,
            double stepSeconds,
            float artAlpha) {
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED,
                this.inspectFrame,
                this.inspectBox.left(),
                this.inspectBox.top(),
                this.inspectBox.width(),
                this.inspectBox.height(),
                ARGB.white(artAlpha));
        extractModel(graphics, nowSeconds, 0, artAlpha);
        extractName(graphics, font, artAlpha);
        this.sexButton.extractRenderState(graphics, mouseX, mouseY, 0);
        boolean keyboard = Minecraft.getInstance().getLastInputType().isKeyboard();
        this.inspectBack.step(stepSeconds, mouseX, mouseY, keyboard);
        this.inspectBack.extract(graphics, font, artAlpha);
    }

    private void extractModel(
            GuiGraphicsExtractor graphics, double nowSeconds, float slid, float artAlpha) {
        this.model.turn(nowSeconds, this.hand.held());
        this.model.extract(graphics, this.modelBox.left(), this.modelBox.top(), slid, artAlpha);
    }

    /** Draws the lines of the wide frame, which do not slide with the texts. */
    private void extractLines(GuiGraphicsExtractor graphics, int line) {
        int textX = this.x + TEXT_X;
        graphics.fill(textX, this.y + DIVIDER_Y, textX + TEXT_WIDTH, this.y + DIVIDER_Y + 1, line);
        int statTop = this.y + STAT_VALUE_Y;
        for (int column = 1; column < this.stats.size(); column++) {
            int lineX = textX + statDivider(column);
            graphics.fill(lineX, statTop, lineX + 1, statTop + STAT_DIVIDER_HEIGHT, line);
        }
    }

    /**
     * Returns the shown sex while the pointer is on the sex button, the full name or the full facts
     * when it is on the one that the card cuts, else null.
     *
     * @param mouseX the mouse x in GUI pixels
     * @param mouseY the mouse y in GUI pixels
     */
    @Nullable
    Component tooltip(int mouseX, int mouseY) {
        if (this.sexButton.isMouseOver(mouseX, mouseY)) {
            return this.sexButton.getMessage();
        }
        if (this.row == null) {
            return null;
        }
        Component cutName = nameTooltip(mouseX, mouseY);
        if (cutName != null || this.inspecting) {
            return cutName;
        }
        if (this.places == Places.WIDE) {
            int factsY = this.y + FACTS_Y;
            return isOverCut(this.factsLine, this.x + TEXT_X, factsY, mouseX, mouseY)
                    ? this.facts
                    : null;
        }
        return sideTooltip(mouseX, mouseY);
    }

    /** Returns the full name while the pointer is on the text of a cut one, else null. */
    @Nullable
    Component nameTooltip(int mouseX, int mouseY) {
        int textX = this.nameX + NAME_ROOM;
        return isOverCut(this.name, textX, this.nameY + NAME_TEXT_Y, mouseX, mouseY)
                ? this.name.full()
                : null;
    }

    private @Nullable Component sideTooltip(int mouseX, int mouseY) {
        int sideX = this.x + SIDE_X;
        if (isOverCut(this.periodLine, sideX, this.y + SIDE_PERIOD_Y, mouseX, mouseY)) {
            return this.periodLine.full();
        }
        if (isOverCut(this.dietLine, sideX, this.y + SIDE_DIET_Y, mouseX, mouseY)) {
            return this.dietLine.full();
        }
        int labelX = sideX + this.sideLabelStep;
        for (int i = 0; i < this.sideLabels.size(); i++) {
            int labelY = this.y + SIDE_STATS_Y + i * SIDE_STAT_PITCH;
            if (isOverCut(this.sideLabels.get(i), labelX, labelY, mouseX, mouseY)) {
                return this.sideLabels.get(i).full();
            }
        }
        return null;
    }

    private static boolean isOverCut(FittedText text, int x, int y, int mouseX, int mouseY) {
        return text.cut()
                && mouseX >= x
                && mouseX < x + text.width()
                && mouseY >= y
                && mouseY < y + TEXT_HEIGHT;
    }

    /**
     * Draws the panel of a card and its corner brackets, 1 px around it.
     *
     * @param graphics the graphics of the frame
     * @param panel the panel sprite of the contrast level
     * @param x the left edge of the panel
     * @param y the top edge of the panel
     * @param width the width of the panel
     * @param bracketColour the ARGB colour of the brackets
     * @param alpha the alpha of both, 0 to 1
     */
    static void extractPanel(
            GuiGraphicsExtractor graphics,
            Identifier panel,
            int x,
            int y,
            int width,
            int bracketColour,
            float alpha) {
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, panel, x, y, width, HEIGHT, alpha);
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED,
                SequencerSprites.CARD_BRACKET,
                x - 1,
                y - 1,
                width + 2,
                HEIGHT + 2,
                ARGB.multiplyAlpha(bracketColour, alpha));
    }

    /** Returns how far below its place the animal and its texts are, in steps of half a pixel. */
    private float slideOffset(double nowSeconds) {
        Easing.Tween current = this.slide;
        if (current == null) {
            return 0;
        }
        if (current.isDone(nowSeconds)) {
            this.slide = null;
            return 0;
        }
        return Math.round((1 - current.progress(nowSeconds)) * SLIDE_PIXELS * 2) / 2F;
    }

    private void extractName(GuiGraphicsExtractor graphics, Font font, float artAlpha) {
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED,
                SequencerSprites.CHIP_FRAME,
                this.nameX,
                this.nameY,
                nameRight() - this.nameX,
                NAME_HEIGHT,
                ARGB.multiplyAlpha(SequencerWidgetLooks.CHIP_PLATE, artAlpha));
        graphics.text(
                font,
                this.name.shown(),
                this.nameX + NAME_ROOM,
                this.nameY + NAME_TEXT_Y,
                TEXT_COLOUR,
                true);
    }

    /** Draws the facts and the stats of the wide frame, under the animal. */
    private void extractTexts(GuiGraphicsExtractor graphics, Font font) {
        graphics.text(
                font,
                this.factsLine.shown(),
                this.x + TEXT_X,
                this.y + FACTS_Y,
                this.dimColour,
                true);
        for (int i = 0; i < this.stats.size(); i++) {
            Stat stat = this.stats.get(i);
            int middle = this.x + TEXT_X + statMiddle(i);
            graphics.centeredText(font, stat.value(), middle, this.y + STAT_VALUE_Y, stat.colour());
            graphics.centeredText(
                    font, stat.label(), middle, this.y + STAT_LABEL_Y, this.dimColour);
        }
    }

    /** Draws the facts, the line and the stats of the narrow frame, right of the animal. */
    private void extractSideTexts(GuiGraphicsExtractor graphics, Font font, int line) {
        int sideX = this.x + SIDE_X;
        int dim = this.dimColour;
        graphics.text(font, this.periodLine.shown(), sideX, this.y + SIDE_PERIOD_Y, dim, true);
        graphics.text(font, this.dietLine.shown(), sideX, this.y + SIDE_DIET_Y, dim, true);
        int lineY = this.y + SIDE_DIVIDER_Y;
        graphics.fill(sideX, lineY, sideX + SIDE_WIDTH, lineY + 1, line);
        int labelX = sideX + this.sideLabelStep;
        for (int i = 0; i < this.stats.size(); i++) {
            Stat stat = this.stats.get(i);
            int statY = this.y + SIDE_STATS_Y + i * SIDE_STAT_PITCH;
            graphics.text(font, stat.value(), sideX, statY, stat.colour(), true);
            graphics.text(font, this.sideLabels.get(i).shown(), labelX, statY, dim, true);
        }
    }

    /**
     * One value of the stats row.
     *
     * @param label the word under the value, such as "Hatched"
     * @param value the count, in bold
     * @param colour the ARGB colour of the count
     */
    record Stat(Component label, Component value, int colour) {}

    /** The model area on the screen, for the hand and the Inspect button. */
    private final class ModelWindow implements PreviewHand.Window {
        @Override
        public boolean isPointerOn(double mouseX, double mouseY) {
            return mouseX >= left() && mouseX < right() && mouseY >= top() && mouseY < bottom();
        }

        @Override
        public int left() {
            return InfoCard.this.modelBox.left();
        }

        @Override
        public int top() {
            return InfoCard.this.modelBox.top();
        }

        @Override
        public int right() {
            return InfoCard.this.modelBox.right();
        }

        @Override
        public int bottom() {
            return InfoCard.this.modelBox.bottom();
        }
    }

    /**
     * The button that shows the other sex of the animal (D911): the chip button with the symbol of
     * the shown sex in its middle. Its message, which is also its hover text, names that sex.
     */
    static final class SexButton extends AbstractButton {
        /** The symbols: 26.2's default font has both in its own pixel glyphs. */
        private static final String MALE_SYMBOL = "\u2642";

        private static final String FEMALE_SYMBOL = "\u2640";

        /** The top of the symbol's text: the glyphs start 1 px below it. */
        private static final int SYMBOL_Y = 2;

        private final CardModel model;
        private @Nullable Font font;
        private Identifier chipSprite = SequencerSprites.EDIT_CHIP_BUTTON;

        /**
         * Makes the button of a model.
         *
         * @param model the model whose animal shows the sex
         */
        SexButton(CardModel model) {
            super(
                    0,
                    0,
                    PreviewInspectButton.WIDTH,
                    PreviewInspectButton.HEIGHT,
                    nameOf(model.sex()));
            this.model = model;
        }

        private static Component nameOf(Gender sex) {
            return Component.translatable(RiskStrip.GENDER_KEY + sex.getSerializedName());
        }

        @Override
        public void onPress(InputWithModifiers input) {
            this.model.swapSex();
            setMessage(nameOf(this.model.sex()));
        }

        /**
         * Sets the look. Call it when the card is placed, before the button draws.
         *
         * @param font the screen's font
         * @param chipSprite the chip button of the contrast level
         */
        void setLook(Font font, Identifier chipSprite) {
            this.font = font;
            this.chipSprite = chipSprite;
        }

        @Override
        protected void extractContents(
                GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
            Font symbolFont = Objects.requireNonNull(this.font, "the button has no look");
            graphics.blitSprite(
                    RenderPipelines.GUI_TEXTURED,
                    this.chipSprite,
                    getX(),
                    getY(),
                    getWidth(),
                    getHeight());
            String symbol = this.model.sex() == Gender.MALE ? MALE_SYMBOL : FEMALE_SYMBOL;
            int symbolX = getX() + (getWidth() - symbolFont.width(symbol)) / 2;
            graphics.text(symbolFont, symbol, symbolX, getY() + SYMBOL_Y, TEXT_COLOUR, false);
        }

        /** Keeps the arrow: no control of the page changes the cursor, also not under a pop-up. */
        @Override
        protected void handleCursor(GuiGraphicsExtractor graphics) {
            // The cursor stays.
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }

    /** The places of the card in GUI pixels from the left top corner of its panel. */
    private enum Places {
        /** The wide frame: the places of {@code drawSeq}. */
        WIDE(142, CardModel.Area.WIDE, CardModel.Area.WIDE_INSPECT, 3, 2, 2),
        /** The narrow frame: the places of {@code drawSeqN}. */
        NARROW(264, CardModel.Area.NARROW, CardModel.Area.NARROW_INSPECT, 4, 17, 3);

        private final int width;
        private final CardModel.Area modelArea;

        /** The size of the Inspect view. */
        private final CardModel.Area inspectArea;

        private final int modelX;
        private final int modelY;

        /** The place of the name's chip from the left and from the top of the model area. */
        private final int nameStep;

        Places(
                int width,
                CardModel.Area modelArea,
                CardModel.Area inspectArea,
                int modelX,
                int modelY,
                int nameStep) {
            this.width = width;
            this.modelArea = modelArea;
            this.inspectArea = inspectArea;
            this.modelX = modelX;
            this.modelY = modelY;
            this.nameStep = nameStep;
        }
    }
}
