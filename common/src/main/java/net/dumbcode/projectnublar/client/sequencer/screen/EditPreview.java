package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.List;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.CloneVariation;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.GenderChoice;
import net.dumbcode.projectnublar.client.renderer.DinosaurRenderer;
import net.dumbcode.projectnublar.client.screen.GuiEntityGroupRenderState;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.GenomeEffects;
import net.dumbcode.projectnublar.gui.motion.ContrastLevel;
import net.dumbcode.projectnublar.gui.motion.ExactSpring;
import net.dumbcode.projectnublar.gui.motion.MotionSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ComponentPath;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.navigation.FocusNavigationEvent;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Pose;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;

/**
 * The preview of the Edit tab (F1.5 Task 17, D811): the candidate's animal as an adult with the
 * candidate's size, as large as its box allows at every angle of its turn, beside the player at the
 * same scale ({@code preview} of {@code docs/mockups/2026-10-30-sequencer-m3e-mockup.html}). The
 * player looks toward the mouse by the rule of vanilla's inventory player. The animal turns slowly
 * at the info card's speed ({@link CardModel}), and a drag turns it by hand; with reduced motion
 * only the drag turns it. The wheel zooms from 1x to 4x toward the pointer, a double-click resets
 * the view, and a corner button opens Inspect, the same preview over the whole page, which "‹ Back"
 * or Esc closes ({@code docs/mockups/2026-12-10-sequencer-phenotype-colour.png}). While a picker is
 * open, the box narrows on a spring to the room left of it, and the animal, the zoom, the clip and
 * the static follow the narrow box. The picker takes the pointer at once, the animal fits the box's
 * whole-pixel width in each frame, and the models' picture keeps the wide box's size, cut to the
 * box ({@link PreviewFit}). The texts fit the narrow box until the box is wide again.
 *
 * <p>Below {@code editing.preview_censor_below} percent of the base dinosaur's DNA the animal draws
 * solid black ({@link DinosaurRenderer#drawSolidBlack}) under a light censor static, a new frame
 * about every 0.1 s. The animal is made on the client with {@code EntityType.create}, as on the
 * info card, and gets a new genome object at each change, so the entity data sees the change and
 * the client rebuilds the animal's size; a new gene table or censor value also reaches it ({@link
 * PreviewSubject}). The page's hiding frees the animal. Each frame allocates only the render states
 * of the two models and the group that carries them, as vanilla's inventory player does, and the
 * window and the cut of the picture only while the window moves. Client thread only.
 */
final class EditPreview {
    /** The censor static: four frames of 16 px in one strip, a new frame every 0.1 s. */
    static final double STATIC_FRAME_SECONDS = 0.1;

    static final int STATIC_FRAMES = 4;

    /** The player's feet below the animal's: the mock-up's player stands at {@code o.h - 9}. */
    private static final int PLAYER_IN_FRONT = 3;

    /** The Inspect view's chip from its left edge, right of "‹ Back". */
    private static final int INSPECT_CHIP_X = 54;

    private static final int STATIC_TILE = 16;

    /**
     * The alpha of the static over the black animal: a light static (the plan), through which the
     * animal's outline reads. No source sets the value: a technical default.
     */
    private static final float STATIC_ALPHA = 0.3F;

    /** Vanilla's look of the inventory player: the distance and the degrees of its rule. */
    private static final float LOOK_DISTANCE = 40;

    private static final float LOOK_DEGREES = 20;
    private static final float FACING_VIEWER_DEGREES = 180;

    /** Ring radii in the wide and 320 px frames and beside a panel. */
    private static final int RING_RADIUS_X_WIDE = 46;

    private static final int RING_RADIUS_X_COMPACT = 40;
    private static final int RING_RADIUS_X_NARROW = 30;
    private static final int RING_RADIUS_Y = 5;
    private static final float RING_HALF_THICKNESS = 0.5F;
    private static final int RING_COLOUR = 0x595FD3F3;

    /** The fill of the box ({@code P.box}). */
    private static final int BOX_FILL = 0xD9193B59;

    /** The chips: 3 px inside the box, 11 high; a text starts 4 px in, after a swatch 12 px in. */
    private static final int CHIP_INSET = 3;

    private static final int CHIP_HEIGHT = 11;
    private static final int CHIP_TEXT_X = 4;
    private static final int SWATCH_X = 3;
    private static final int SWATCH_CHIP_TEXT_X = 12;
    private static final int CHIP_TEXT_Y = 2;
    private static final int CHIP_GAP = 4;

    /** The Inspect button: the chip button with the corner marks in its middle. */
    private static final int INSPECT_BUTTON_WIDTH = 12;

    private static final int INSPECT_ICON_WIDTH = 8;
    private static final int INSPECT_ICON_HEIGHT = 7;

    private static final double HUNDREDTHS_PER_PERCENT = 100.0;
    private static final int TEXT_COLOUR = 0xFFFFFFFF;

    private static final Identifier CENSOR_STATIC =
            Constants.modLoc("sequencer/edit/censor_static");
    private static final Identifier ICON_INSPECT = Constants.modLoc("sequencer/edit/icon_inspect");
    private static final Identifier INSPECT_FRAME =
            Constants.modLoc("sequencer/edit/inspect_frame");

    private static final String KEY = "gui." + Constants.MODID + ".sequencer.edit.preview.";
    private static final Component HINT = Component.translatable(KEY + "hint");
    private static final Component INSPECT_HINT = Component.translatable(KEY + "inspect_hint");

    private final LegacyEntityPreview previews = new LegacyEntityPreview();
    private final BooleanSupplier panelOpen;
    private final BooleanSupplier colourOpen;
    private final PreviewView view = new PreviewView();
    private final ExactSpring room = new ExactSpring(ExactSpring.MARKER, 0);
    private final Quaternionf animalTurn = new Quaternionf();
    private final Quaternionf playerTurn = new Quaternionf();
    private final Area area = new Area();
    private final InspectButton inspectButton = new InspectButton();
    private final BackLink backLink;

    private int left;
    private int top;
    private Font font = Minecraft.getInstance().font;
    private ContrastLevel contrast = MotionSettings.contrast();
    private Identifier inspectFrame = INSPECT_FRAME;
    private Identifier chipButton = SequencerSprites.EDIT_CHIP_BUTTON;
    private boolean shown;
    private boolean inspecting;
    private boolean narrowRoom;

    private final PreviewSubject<Dinosaur> subject =
            new PreviewSubject<>(new DinosaurAnimals(this.previews));
    private boolean censored;
    private Component species = Component.empty();
    private int dnaPercent;

    /** The box on its spring toward a panel: 0 wide, 1 narrow ({@link PreviewFit#boxPart}). */
    private float boxPart;

    private EditLayout layout = EditLayout.forFrame(false);

    /** The box that the spring moves toward: the narrow box, or the colour window's box. */
    private ScreenRectangle sideBox = this.layout.besidePanel;

    /** The picture of the models, cut to the window ({@link PreviewPicture}). */
    private final PreviewPicture modelPicture = new PreviewPicture();

    /** The window as one rectangle for the picture's cut; {@link #layOut} makes it. */
    private ScreenRectangle windowBox = this.layout.preview;

    /** The window of this frame in page pixels, and the fit in it ({@link #layOut}). */
    private int windowLeft;

    private int windowTop;
    private int windowRight;
    private int windowBottom;
    private float perBlock = 1;
    private float floorY;
    private float playerX;
    private float ringRadiusX = RING_RADIUS_X_WIDE;

    private FittedText chip = FittedText.EMPTY;
    private FittedText zoomChip = FittedText.EMPTY;
    private FittedText hint = FittedText.EMPTY;

    /** The width that the texts fit ({@link EditLayout#textRoom}). */
    private int textRoom;

    /**
     * Makes a preview with no animal.
     *
     * @param panelOpen tells when a picker or a gene control of the page is open
     * @param colourOpen tells when the colour window is open: the box moves right (Task 20)
     */
    EditPreview(BooleanSupplier panelOpen, BooleanSupplier colourOpen) {
        this.panelOpen = panelOpen;
        this.colourOpen = colourOpen;
        this.backLink =
                new BackLink(
                        Component.translatable(KEY + "back"),
                        Component.translatable(KEY + "back.narration"),
                        () -> setInspecting(false));
    }

    /**
     * Returns true when the preview hides the animal: below {@code editing.preview_censor_below}
     * percent of the base dinosaur's DNA on the drive.
     *
     * @param baseDnaPercent the base dinosaur's DNA on the drive, 0 to 100
     * @param censorBelow the value of {@code editing.preview_censor_below}
     */
    static boolean isCensored(double baseDnaPercent, int censorBelow) {
        return baseDnaPercent < censorBelow;
    }

    /**
     * Returns the genome that the preview's animal shows for a candidate. With a Male or Female
     * choice it is a copy whose rolled gender is that choice: the model, its layers and its crest
     * follow {@link DinoData#gender()}, which reads only a rolled gender, so a Male choice drew the
     * female look before. With Random it is the candidate, which keeps the look it had. The
     * candidate does not change, so the genome that the page sends holds no rolled value.
     *
     * @param candidate the candidate genome
     * @return the genome to show
     */
    static DinoData shownGenome(DinoData candidate) {
        GenderChoice choice = candidate.genderChoice();
        if (choice == GenderChoice.RANDOM) {
            return candidate;
        }
        Gender shown = choice == GenderChoice.MALE ? Gender.MALE : Gender.FEMALE;
        CloneVariation rolled = candidate.variation();
        return candidate.withVariation(
                new CloneVariation(
                        rolled.statFactors(),
                        rolled.sizeFactor(),
                        rolled.morph(),
                        Optional.of(shown),
                        rolled.riskBehaviour(),
                        rolled.randomGenePercents(),
                        rolled.layerColours()));
    }

    /**
     * Returns true when the animal turns by itself: not with reduced motion, and not while a drag
     * holds it. A drag turns it in both cases.
     *
     * @param reducedMotion the reduced-motion setting
     * @param held true while the player drags the animal
     */
    static boolean turnsByItself(boolean reducedMotion, boolean held) {
        return !reducedMotion && !held;
    }

    /**
     * Returns the frame of the censor static to show at a time, 0 to 3: a new one every 0.1 s.
     *
     * @param nowSeconds the frame time in seconds
     */
    static int staticFrame(double nowSeconds) {
        return Math.floorMod((long) Math.floor(nowSeconds / STATIC_FRAME_SECONDS), STATIC_FRAMES);
    }

    /** Places the preview on the page at its left top corner. Call it on open and on resize. */
    void place(int left, int top, Font font, EditLayout layout) {
        this.layout = layout;
        this.sideBox = layout.besidePanel;
        this.left = left;
        this.top = top;
        this.font = font;
        this.contrast = MotionSettings.contrast();
        this.inspectFrame = this.contrast.sprite(INSPECT_FRAME);
        this.chipButton = this.contrast.sprite(SequencerSprites.EDIT_CHIP_BUTTON);
        ScreenRectangle inspectBox = layout.inspect;
        this.backLink.place(left + inspectBox.left(), top + inspectBox.top(), font);
        this.narrowRoom = followSide();
        this.room.snap(this.narrowRoom ? 1 : 0);
        this.boxPart = PreviewFit.boxPart(this.room.value());
        layOut();
        refitTexts();
    }

    /** Returns the controls in the order of their clicks: Back and Inspect over the room. */
    List<AbstractWidget> widgets() {
        return List.of(this.backLink, this.inspectButton, this.area);
    }

    /**
     * Shows or hides the preview's controls with the page. Hiding closes the Inspect view, lets go
     * of the animal and frees it, its model and its drive; the next show makes the animal again.
     */
    void setShown(boolean shown) {
        this.shown = shown;
        if (!shown) {
            setInspecting(false);
            forget();
        }
        updateControls();
    }

    private void forget() {
        this.area.held = false;
        this.subject.hide();
        this.censored = false;
        this.species = Component.empty();
        refitTexts();
    }

    /** Takes Esc while the Inspect view is open, closes the view and returns true; else false. */
    boolean keyPressed(KeyEvent event) {
        if (this.inspecting && event.isEscape()) {
            setInspecting(false);
            return true;
        }
        return false;
    }

    /** Returns true while the Inspect view covers the page. */
    boolean isInspecting() {
        return this.inspecting;
    }

    /**
     * Shows the animal of a model from this frame on: the base dinosaur with the candidate genome,
     * censored below the DNA that the drive allows. A new model, drive or censor value shows again;
     * a new gene table (a {@code /reload}) rebuilds the animal's size, which no tick of this animal
     * would do. A new base starts a new view. Allocates nothing while nothing changes.
     *
     * @param model the page's model of the candidate
     * @param drive the drive in the slot
     * @param censorBelow the value of {@code editing.preview_censor_below}
     */
    void follow(EditModel model, DriveData drive, int censorBelow) {
        if (this.subject.showsAgain(model, drive, censorBelow)) {
            show(model, drive, censorBelow);
        }
        if (this.subject.followsGeneTable()) {
            layOut();
        }
    }

    private void show(EditModel model, DriveData drive, int censorBelow) {
        // A new copy at each change: the entity data skips a value equal to the one it holds.
        DinoData genome = model.candidate();
        EntityType<?> base = genome.getBaseDino();
        double dna = base == null ? 0 : drive.speciesHundredths(base) / HUNDREDTHS_PER_PERCENT;
        this.censored = isCensored(dna, censorBelow);
        this.dnaPercent = (int) Math.floor(dna);
        if (this.subject.makesNewAnimal(base)) {
            this.species = base == null ? Component.empty() : base.getDescription();
            this.view.reset();
        }
        Dinosaur shownAnimal = this.subject.animal();
        if (shownAnimal != null) {
            shownAnimal.setDinoData(shownGenome(genome));
        }
        refitTexts();
    }

    /**
     * Sets this frame's window and the fit in it ({@link PreviewFit}): the Inspect view, or the box
     * on its spring with the fit in its whole-pixel width, so no frame of the spring draws the
     * animal wider than the box. The pan is cut to the window, so a narrower window still shows no
     * place past the zoomed preview. Allocates only the window's rectangle.
     */
    private void layOut() {
        PreviewFit.Stage stage;
        if (this.inspecting) {
            ScreenRectangle box = this.layout.inspect;
            this.windowLeft = box.left();
            this.windowTop = box.top();
            this.windowRight = box.right();
            this.windowBottom = box.bottom();
            stage = PreviewFit.Stage.INSPECT;
        } else {
            ScreenRectangle box = this.layout.preview;
            ScreenRectangle side = this.sideBox;
            float part = this.boxPart;
            this.windowLeft = PreviewFit.edge(part, box.left(), side.left());
            this.windowTop = PreviewFit.edge(part, box.top(), side.top());
            this.windowRight = PreviewFit.edge(part, box.right(), side.right());
            this.windowBottom = PreviewFit.edge(part, box.bottom(), side.bottom());
            int radius = this.layout.narrow ? RING_RADIUS_X_COMPACT : RING_RADIUS_X_WIDE;
            this.ringRadiusX = Mth.lerp(this.boxPart, radius, RING_RADIUS_X_NARROW);
            stage = PreviewFit.Stage.PREVIEW;
        }
        this.perBlock =
                PreviewFit.perBlockAt(
                        this.windowRight - this.windowLeft,
                        this.windowBottom - this.windowTop,
                        stage,
                        this.subject.size(),
                        EntityTypes.PLAYER.getDimensions());
        this.floorY = PreviewFit.floorY(this.windowBottom, stage);
        this.playerX = PreviewFit.playerX(this.windowLeft, this.perBlock);
        this.windowBox =
                new ScreenRectangle(
                        this.windowLeft,
                        this.windowTop,
                        this.windowRight - this.windowLeft,
                        this.windowBottom - this.windowTop);
        this.view.clampPan(this.windowLeft, this.windowTop, this.windowRight, this.windowBottom);
        this.inspectButton.setPosition(
                this.left + this.windowRight - CHIP_INSET - INSPECT_BUTTON_WIDTH,
                this.top + bottomChipY());
    }

    private int textWidth() {
        // A closing colour window moves the left edge while the right edge stays still.
        boolean reduced = this.narrowRoom || this.windowLeft > this.layout.preview.left();
        return this.layout.textRoom(this.inspecting, reduced, this.windowRight);
    }

    /** Fits the chip, the zoom chip and the hint to the room that they have in this frame. */
    private void refitTexts() {
        int roomWidth = textWidth();
        this.textRoom = roomWidth;
        int zoom = this.view.zoom();
        this.zoomChip =
                zoom == PreviewView.MIN_ZOOM
                        ? FittedText.EMPTY
                        : FittedText.of(
                                Component.translatable(KEY + "zoom", zoom),
                                roomWidth,
                                this.font,
                                false);
        int zoomRoom = zoom == PreviewView.MIN_ZOOM ? 0 : zoomChipWidth() + CHIP_GAP;
        int chipRoom = roomWidth - chipInset() - SWATCH_CHIP_TEXT_X - CHIP_TEXT_X - CHIP_INSET;
        Component chipText =
                this.inspecting
                        ? Component.translatable(KEY + "inspect_chip", this.species)
                        : Component.translatable(KEY + "chip", this.species, this.dnaPercent);
        this.chip =
                this.subject.base() == null
                        ? FittedText.EMPTY
                        : FittedText.of(chipText, chipRoom - zoomRoom, this.font, false);
        int buttonRoom = this.inspecting ? 0 : INSPECT_BUTTON_WIDTH + CHIP_GAP;
        this.hint =
                FittedText.of(
                        this.inspecting ? INSPECT_HINT : HINT,
                        roomWidth - 2 * (CHIP_INSET + CHIP_TEXT_X) - buttonRoom,
                        this.font,
                        false);
    }

    private void setInspecting(boolean inspecting) {
        if (inspecting == this.inspecting) {
            return;
        }
        this.inspecting = inspecting;
        this.view.centre();
        layOut();
        refitTexts();
        updateControls();
    }

    private void updateControls() {
        this.backLink.visible = this.shown && this.inspecting;
        this.backLink.active = this.backLink.visible;
        this.inspectButton.visible = this.shown && !this.inspecting;
        this.inspectButton.active = this.inspectButton.visible;
        this.area.visible = this.shown;
        this.area.active = this.shown;
    }

    /**
     * Moves the preview on by the frame's step and draws it at the frame time: the box or the
     * Inspect view, the ring, the animal and the player, the static over a censored animal, and the
     * chips. The art takes {@code artAlpha}, 0 to 1; texts keep their full alpha.
     */
    void extract(
            GuiGraphicsExtractor graphics,
            int mouseX,
            int mouseY,
            double nowSeconds,
            double stepSeconds,
            float artAlpha) {
        step(stepSeconds);
        if (this.inspecting) {
            graphics.blitSprite(
                    RenderPipelines.GUI_TEXTURED,
                    this.inspectFrame,
                    this.left + this.windowLeft,
                    this.top + this.windowTop,
                    this.windowRight - this.windowLeft,
                    this.windowBottom - this.windowTop,
                    ARGB.white(artAlpha));
        } else {
            extractBox(graphics, artAlpha);
            if (this.view.zoom() == PreviewView.MIN_ZOOM) {
                extractRing(graphics, artAlpha);
            }
        }
        Dinosaur shownAnimal = this.subject.animal();
        if (shownAnimal != null) {
            extractModels(graphics, shownAnimal, mouseX, mouseY);
            if (this.censored) {
                extractStatic(graphics, nowSeconds, artAlpha);
            }
        }
        extractChips(graphics, mouseX, mouseY);
        if (this.inspecting) {
            boolean keyboard = Minecraft.getInstance().getLastInputType().isKeyboard();
            this.backLink.step(stepSeconds, mouseX, mouseY, keyboard);
            this.backLink.extract(graphics, this.font, artAlpha);
        }
    }

    /**
     * Turns the animal by frame time, moves the box toward the room that a panel leaves, and fits
     * the texts again when their room changes: at once to a narrower box, and to the wide box only
     * once the box is wide.
     */
    private void step(double stepSeconds) {
        boolean reducedMotion = MotionSettings.reducedMotion();
        if (turnsByItself(reducedMotion, this.area.held)) {
            this.view.turn(stepSeconds);
        }
        boolean narrow = followSide();
        this.narrowRoom = narrow;
        this.room.set(narrow ? 1 : 0);
        if (reducedMotion) {
            this.room.snap(narrow ? 1 : 0);
        } else {
            this.room.step(stepSeconds);
        }
        float part = PreviewFit.boxPart(this.room.value());
        if (part != this.boxPart) {
            this.boxPart = part;
            layOut();
        }
        if (textWidth() != this.textRoom) {
            refitTexts();
        }
    }

    private void extractBox(GuiGraphicsExtractor graphics, float artAlpha) {
        int x0 = this.left + this.windowLeft;
        int y0 = this.top + this.windowTop;
        int x1 = this.left + this.windowRight;
        int y1 = this.top + this.windowBottom;
        int border = ARGB.multiplyAlpha(this.contrast.border(), artAlpha);
        graphics.fill(x0 + 1, y0 + 1, x1 - 1, y1 - 1, ARGB.multiplyAlpha(BOX_FILL, artAlpha));
        graphics.fill(x0, y0, x1, y0 + 1, border);
        graphics.fill(x0, y1 - 1, x1, y1, border);
        graphics.fill(x0, y0 + 1, x0 + 1, y1 - 1, border);
        graphics.fill(x1 - 1, y0 + 1, x1, y1 - 1, border);
    }

    /** Draws the ring under the animal's feet: two short runs in each pixel row of the ellipse. */
    private void extractRing(GuiGraphicsExtractor graphics, float artAlpha) {
        int centreX = this.left + PreviewView.middle(this.windowLeft, this.windowRight);
        int centreY = this.top + Math.round(this.floorY);
        int colour = ARGB.multiplyAlpha(RING_COLOUR, artAlpha);
        for (int row = 0; row <= RING_RADIUS_Y; row++) {
            int hole = ellipseHalfWidth(row, this.ringRadiusX, -RING_HALF_THICKNESS);
            int edge = ellipseHalfWidth(row, this.ringRadiusX, RING_HALF_THICKNESS);
            if (edge > hole) {
                int below = centreY + row;
                int above = centreY - row - 1;
                graphics.fill(centreX - edge, below, centreX - hole, below + 1, colour);
                graphics.fill(centreX + hole, below, centreX + edge, below + 1, colour);
                graphics.fill(centreX - edge, above, centreX - hole, above + 1, colour);
                graphics.fill(centreX + hole, above, centreX + edge, above + 1, colour);
            }
        }
    }

    /**
     * Returns the half width of the ring's ellipse, grown by some pixels, at a pixel row below its
     * middle: the info card's rule ({@link CardModel}) for a half width that springs.
     */
    private static int ellipseHalfWidth(int row, float radiusX, float grown) {
        double part = (row + 0.5) / (RING_RADIUS_Y + grown);
        return part >= 1 ? 0 : (int) Math.round((radiusX + grown) * Math.sqrt(1 - part * part));
    }

    /**
     * Draws the animal and the player into one picture with one depth buffer ({@link
     * GuiEntityGroupRenderState}), zoomed and moved by the view, cut to the inside of the window.
     * The picture keeps the size of the wide box or of the Inspect view, so the game keeps its
     * textures while the box narrows ({@link PreviewPicture}). The animal turns about the middle of
     * the depth and the player stands at the front of its turning circle, so the two never cross;
     * the group's renderer draws as deep as a 4x zoom needs.
     */
    private void extractModels(
            GuiGraphicsExtractor graphics, Dinosaur shownAnimal, int mouseX, int mouseY) {
        // The game draws entities in a texture of its own, which does not follow the page's slide.
        int originX = this.left + Math.round(graphics.pose().m20());
        int middleX = PreviewView.middle(this.windowLeft, this.windowRight);
        int middleY = PreviewView.middle(this.windowTop, this.windowBottom);
        float scale = this.perBlock * this.view.zoom();
        this.animalTurn
                .rotationZ((float) Math.PI)
                .rotateY((float) Math.toRadians(this.view.degrees()));
        EntityRenderState animalState = this.previews.renderState(shownAnimal);
        if (this.censored && animalState instanceof LivingEntityRenderState living) {
            DinosaurRenderer.drawSolidBlack(living);
        }
        GuiEntityGroupRenderState.Entry animalEntry =
                new GuiEntityGroupRenderState.Entry(
                        animalState,
                        originX + Math.round(this.view.screenX(middleX, middleX)),
                        this.top + Math.round(this.view.screenY(this.floorY, middleY)),
                        0,
                        this.animalTurn);
        float playerFeetY = this.view.screenY(this.floorY + PLAYER_IN_FRONT, middleY);
        GuiEntityGroupRenderState.Entry playerEntry =
                playerEntry(
                        originX + Math.round(this.view.screenX(this.playerX, middleX)),
                        this.top + Math.round(playerFeetY),
                        Math.round(this.subject.size().width() / 2 * scale),
                        EntityTypes.PLAYER.getDimensions().height() * scale,
                        mouseX,
                        mouseY);
        ScreenRectangle picture = pictureBox();
        this.previews.extractEntityGroup(
                this.modelPicture.group(
                        playerEntry == null
                                ? List.of(animalEntry)
                                : List.of(animalEntry, playerEntry),
                        scale,
                        picture,
                        originX,
                        this.top,
                        this.windowBox));
    }

    /** Returns where the picture may draw: the Inspect view, or the wide box and its side box. */
    private ScreenRectangle pictureBox() {
        if (this.inspecting) {
            return this.layout.inspect;
        }
        return this.sideBox == this.layout.besideColour && this.boxPart > 0
                ? this.layout.colourPicture
                : this.layout.preview;
    }

    /**
     * Takes the box that an open panel leaves: the colour window's box while it is open, the narrow
     * box while a picker or a gene control is open. With neither, the box springs back to the wide
     * box from the last one. A change of the side box lays the window out again.
     *
     * @return true while a panel or the colour window is open
     */
    private boolean followSide() {
        boolean colour = this.colourOpen.getAsBoolean();
        boolean panel = this.panelOpen.getAsBoolean();
        ScreenRectangle side = this.sideBox;
        if (colour) {
            side = this.layout.besideColour;
        } else if (panel) {
            side = this.layout.besidePanel;
        }
        if (side != this.sideBox) {
            this.sideBox = side;
            layOut();
        }
        return colour || panel;
    }

    /**
     * Returns the player's entry, facing the viewer and looking toward the mouse by vanilla's rule
     * of the inventory player, or null with no player.
     */
    private GuiEntityGroupRenderState.@Nullable Entry playerEntry(
            int feetX, int feetY, int depth, float heightPixels, int mouseX, int mouseY) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return null;
        }
        // Vanilla looks from the middle of the drawn player.
        float lookX = (float) Math.atan((feetX - mouseX) / LOOK_DISTANCE);
        float lookY = (float) Math.atan((feetY - heightPixels / 2 - mouseY) / LOOK_DISTANCE);
        this.playerTurn
                .rotationZ((float) Math.PI)
                .rotateX((float) Math.toRadians(lookY * LOOK_DEGREES));
        EntityRenderState state = this.previews.renderState(player);
        if (state instanceof LivingEntityRenderState living) {
            living.bodyRot = FACING_VIEWER_DEGREES + lookX * LOOK_DEGREES;
            living.yRot = lookX * LOOK_DEGREES;
            living.xRot = living.pose == Pose.FALL_FLYING ? 0 : -lookY * LOOK_DEGREES;
            living.boundingBoxWidth = living.boundingBoxWidth / living.scale;
            living.boundingBoxHeight = living.boundingBoxHeight / living.scale;
            living.scale = 1;
        }
        return new GuiEntityGroupRenderState.Entry(state, feetX, feetY, depth, this.playerTurn);
    }

    /**
     * Lays one frame of the censor static, light, over the window in 16 px tiles cut at its edges.
     */
    private void extractStatic(GuiGraphicsExtractor graphics, double now, float artAlpha) {
        int frameX = staticFrame(now) * STATIC_TILE;
        int colour = ARGB.white(STATIC_ALPHA * artAlpha);
        int x0 = this.left + this.windowLeft + 1;
        int y0 = this.top + this.windowTop + 1;
        int x1 = this.left + this.windowRight - 1;
        int y1 = this.top + this.windowBottom - 1;
        for (int y = y0; y < y1; y += STATIC_TILE) {
            for (int x = x0; x < x1; x += STATIC_TILE) {
                graphics.blitSprite(
                        RenderPipelines.GUI_TEXTURED,
                        CENSOR_STATIC,
                        STATIC_TILE * STATIC_FRAMES,
                        STATIC_TILE,
                        frameX,
                        0,
                        x,
                        y,
                        Math.min(STATIC_TILE, x1 - x),
                        Math.min(STATIC_TILE, y1 - y),
                        colour);
            }
        }
    }

    /**
     * Draws the species chip, the zoom chip while zoomed, and while the pointer is on the preview
     * the hint and the Inspect button; in the Inspect view the hint always shows.
     */
    private void extractChips(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        int chipY = chipY();
        if (this.chip.width() > 0) {
            int chipX = chipX();
            extractPlate(graphics, chipX, chipY, chipWidth());
            EditModel.BASE_COLOURS.extract(
                    graphics,
                    SequencerWidgetLooks.SWATCH_BAND,
                    chipX + SWATCH_X,
                    chipY + CHIP_TEXT_Y,
                    1);
            int textX = chipX + SWATCH_CHIP_TEXT_X;
            graphics.text(
                    this.font, this.chip.shown(), textX, chipY + CHIP_TEXT_Y, TEXT_COLOUR, true);
        }
        if (this.zoomChip.width() > 0) {
            int zoomX = zoomChipX();
            extractTextChip(graphics, this.zoomChip, zoomX, chipY, SequencerWidgetLooks.HIGHLIGHT);
        }
        if (hintShows(mouseX, mouseY)) {
            int hintColour = this.contrast.dimText();
            extractTextChip(graphics, this.hint, hintX(), this.top + bottomChipY(), hintColour);
            if (!this.inspecting) {
                this.inspectButton.extract(graphics, this.chipButton);
            }
        }
    }

    private void extractTextChip(
            GuiGraphicsExtractor graphics, FittedText text, int x, int y, int colour) {
        extractPlate(graphics, x, y, text.width() + 2 * CHIP_TEXT_X);
        graphics.text(this.font, text.shown(), x + CHIP_TEXT_X, y + CHIP_TEXT_Y, colour, true);
    }

    /** Draws the dark cut-corner plate of a chip ({@code cham} with {@code P.dark}). */
    private static void extractPlate(GuiGraphicsExtractor graphics, int x, int y, int width) {
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED,
                SequencerSprites.CHIP_FRAME,
                x,
                y,
                width,
                CHIP_HEIGHT,
                SequencerWidgetLooks.CHIP_PLATE);
    }

    /** Returns the whole text of a cut chip or hint under the mouse, in GUI px (D353), or null. */
    @Nullable
    Component tooltip(int mouseX, int mouseY) {
        if (!this.shown || !isPointerOn(mouseX, mouseY)) {
            return null;
        }
        int chipY = chipY();
        if (this.chip.cut() && isOnChip(mouseX, mouseY, chipX(), chipY, chipWidth())) {
            return this.chip.full();
        }
        if (this.zoomChip.cut() && isOnChip(mouseX, mouseY, zoomChipX(), chipY, zoomChipWidth())) {
            return this.zoomChip.full();
        }
        int hintWidth = this.hint.width() + 2 * CHIP_TEXT_X;
        if (this.hint.cut()
                && hintShows(mouseX, mouseY)
                && isOnChip(mouseX, mouseY, hintX(), this.top + bottomChipY(), hintWidth)) {
            return this.hint.full();
        }
        return null;
    }

    private static boolean isOnChip(int mouseX, int mouseY, int x, int y, int width) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + CHIP_HEIGHT;
    }

    private boolean hintShows(int mouseX, int mouseY) {
        return this.inspecting || isPointerOn(mouseX, mouseY) || this.inspectButton.isFocused();
    }

    private int chipInset() {
        return this.inspecting ? INSPECT_CHIP_X : CHIP_INSET;
    }

    private int chipX() {
        return this.left + this.windowLeft + chipInset();
    }

    private int chipY() {
        return this.top + this.windowTop + CHIP_INSET;
    }

    private int chipWidth() {
        return SWATCH_CHIP_TEXT_X + this.chip.width() + CHIP_TEXT_X;
    }

    private int zoomChipWidth() {
        return this.zoomChip.width() + 2 * CHIP_TEXT_X;
    }

    private int zoomChipX() {
        return this.left + this.windowRight - CHIP_INSET - zoomChipWidth();
    }

    private int hintX() {
        return this.left + this.windowLeft + CHIP_INSET;
    }

    /** Returns the top of the bottom chip row (the hint and the Inspect button), in page px. */
    private int bottomChipY() {
        return this.windowBottom - CHIP_INSET - CHIP_HEIGHT - 1;
    }

    /**
     * Returns true while the pointer is on the window of the preview, not on a panel beside it: an
     * open panel takes its room at once, while the box still narrows ({@link EditLayout#hitRight}).
     */
    private boolean isPointerOn(double mouseX, double mouseY) {
        int right =
                this.layout.hitRight(
                        this.inspecting, this.panelOpen.getAsBoolean(), this.windowRight);
        return mouseX >= this.left + this.windowLeft
                && mouseX < this.left + right
                && mouseY >= this.top + this.windowTop
                && mouseY < this.top + this.windowBottom;
    }

    /**
     * The preview's window as a control: a drag turns the animal, the wheel zooms, a double-click
     * resets the view. It takes the pointer only over the window that shows, so a panel beside it
     * keeps its clicks, and in the Inspect view it takes the whole page under the view. It is no
     * stop of the Tab key: the Inspect button is the keyboard's way in. The preview draws it.
     */
    private final class Area extends AbstractWidget {
        private boolean held;

        Area() {
            super(0, 0, 0, 0, Component.empty());
        }

        @Override
        public boolean isMouseOver(double mouseX, double mouseY) {
            return isActive() && isPointerOn(mouseX, mouseY);
        }

        @Override
        public void onClick(MouseButtonEvent event, boolean doubleClick) {
            if (doubleClick) {
                EditPreview.this.view.reset();
                refitTexts();
            }
            this.held = true;
        }

        @Override
        protected void onDrag(MouseButtonEvent event, double dragX, double dragY) {
            if (this.held) {
                EditPreview.this.view.drag(dragX);
            }
        }

        @Override
        public void onRelease(MouseButtonEvent event) {
            this.held = false;
        }

        @Override
        public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
            if (!isMouseOver(mouseX, mouseY)) {
                return false;
            }
            EditPreview preview = EditPreview.this;
            boolean zoomed =
                    preview.view.zoomAt(
                            scrollY,
                            mouseX - preview.left,
                            mouseY - preview.top,
                            preview.windowLeft,
                            preview.windowTop,
                            preview.windowRight,
                            preview.windowBottom);
            if (zoomed) {
                refitTexts();
            }
            return true;
        }

        @Override
        public @Nullable ComponentPath nextFocusPath(FocusNavigationEvent event) {
            return null;
        }

        /** Plays no sound: a press only takes hold of the animal. */
        @Override
        public void playDownSound(SoundManager soundManager) {
            // A drag is no button press.
        }

        /** Draws nothing: the preview draws the room. */
        @Override
        protected void extractWidgetRenderState(
                GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
            // The preview draws.
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            output.add(NarratedElementType.TITLE, EditPreview.this.chip.full());
            Component usage = EditPreview.this.inspecting ? INSPECT_HINT : HINT;
            output.add(NarratedElementType.USAGE, usage);
        }
    }

    /** The corner button that opens the Inspect view: the chip button with the corner marks. */
    private final class InspectButton extends AbstractButton {
        InspectButton() {
            super(0, 0, INSPECT_BUTTON_WIDTH, CHIP_HEIGHT, Component.translatable(KEY + "inspect"));
        }

        @Override
        public void onPress(InputWithModifiers input) {
            setInspecting(true);
        }

        /** Takes the pointer only on the preview: a panel beside it keeps its clicks at once. */
        @Override
        public boolean isMouseOver(double mouseX, double mouseY) {
            return super.isMouseOver(mouseX, mouseY) && isPointerOn(mouseX, mouseY);
        }

        /** Draws the button: the contrast level's chip and the cyan corner marks in its middle. */
        void extract(GuiGraphicsExtractor graphics, Identifier chipSprite) {
            graphics.blitSprite(
                    RenderPipelines.GUI_TEXTURED,
                    chipSprite,
                    getX(),
                    getY(),
                    getWidth(),
                    getHeight());
            graphics.blitSprite(
                    RenderPipelines.GUI_TEXTURED,
                    ICON_INSPECT,
                    getX() + (getWidth() - INSPECT_ICON_WIDTH) / 2,
                    getY() + (getHeight() - INSPECT_ICON_HEIGHT) / 2,
                    INSPECT_ICON_WIDTH,
                    INSPECT_ICON_HEIGHT);
        }

        /** Draws nothing: the preview draws the button while the pointer is on the preview. */
        @Override
        protected void extractContents(
                GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
            // The preview draws.
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }

    /**
     * The preview's dinosaurs: made on the client as on the info card, with the gene table that
     * {@link GenomeEffects#followGeneTable} keeps current, and sized by their turning circle.
     */
    private static final class DinosaurAnimals implements PreviewSubject.Animals<Dinosaur> {
        private final LegacyEntityPreview previews;

        DinosaurAnimals(LegacyEntityPreview previews) {
            this.previews = previews;
        }

        @Override
        public @Nullable Dinosaur make(EntityType<?> base) {
            return this.previews.createPreview(base) instanceof Dinosaur made ? made : null;
        }

        @Override
        public float followGeneTable(Dinosaur animal) {
            GenomeEffects.followGeneTable(animal);
            return animal.scaleFactor();
        }

        @Override
        public EntityDimensions size(Dinosaur animal, float scale) {
            return animal.modelBounds().scale(scale);
        }
    }
}
