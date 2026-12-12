package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.List;
import java.util.function.BooleanSupplier;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.client.renderer.DinosaurRenderer;
import net.dumbcode.projectnublar.client.screen.GuiEntityGroupRenderState;
import net.dumbcode.projectnublar.config.EditGates;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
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
 * or Esc closes ({@code docs/mockups/2026-12-10-sequencer-phenotype-colour.png}).
 *
 * <p>Below {@code editing.preview_censor_below} percent of the base dinosaur's DNA the animal draws
 * solid black ({@link DinosaurRenderer#drawSolidBlack}) under the censor static, a new frame about
 * every 0.1 s. The animal is made on the client with {@code EntityType.create}, as on the info
 * card, and gets a new genome object at each change, so the entity data sees the change and the
 * client rebuilds the animal's size. Client thread only.
 */
final class EditPreview {
    /** The smallest and the largest zoom (D811): whole steps, one for each step of the wheel. */
    static final int MIN_ZOOM = 1;

    static final int MAX_ZOOM = 4;

    /** How far a drag turns the animal. No source sets it: a technical default. */
    static final double DRAG_DEGREES_PER_PIXEL = 1;

    /** The censor static: four frames of 16 px in one strip, a new frame every 0.1 s. */
    static final double STATIC_FRAME_SECONDS = 0.1;

    static final int STATIC_FRAMES = 4;

    /**
     * The depth that the game's picture-in-picture renderer draws, in screen pixels to each side of
     * the middle ({@code PictureInPictureRenderer}: an orthographic projection from -1000 to 1000),
     * with a margin.
     */
    static final float DEPTH_ROOM = 990;

    /** The room above the animal: the chip row of the box ({@code chipA} at y + 3, 11 high). */
    private static final int ROOM_ABOVE = 15;

    /** The animal's feet above the bottom of the box: the mock-up's ring at {@code o.h - 12}. */
    private static final int FLOOR_ABOVE_BOTTOM = 12;

    /** The free room beside the animal at both sides together, as on the info card. */
    private static final int ROOM_BESIDE = 2;

    /** The player's middle from the left of the box: the mock-up's player at x + 11, 16 wide. */
    private static final int PLAYER_CENTRE_X = 19;

    /** The player's feet below the animal's: the mock-up's player stands at {@code o.h - 9}. */
    private static final int PLAYER_IN_FRONT = 3;

    /** The Inspect view over the page (D811 mock-up, picture 5, measured at 2.4x). */
    private static final ScreenRectangle INSPECT_BOX = new ScreenRectangle(8, 20, 335, 160);

    /** The Inspect view's room above the animal (the row of "‹ Back") and its floor. */
    private static final int INSPECT_ROOM_ABOVE = 16;

    private static final int INSPECT_FLOOR_ABOVE_BOTTOM = 20;

    /** The Inspect view's chip from its left edge, right of "‹ Back". */
    private static final int INSPECT_CHIP_X = 54;

    private static final int STATIC_TILE = 16;

    /** Vanilla's look of the inventory player: the distance and the degrees of its rule. */
    private static final float LOOK_DISTANCE = 40;

    private static final float LOOK_DEGREES = 20;
    private static final float FACING_VIEWER_DEGREES = 180;

    /** The ring: {@code ellipse} of the mock-up, 46 or 30 wide, 5 high, cyan at 35 %. */
    private static final int RING_RADIUS_X_WIDE = 46;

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
    private final View view = new View();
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

    private @Nullable EditModel shownModel;
    private @Nullable DriveData shownDrive;
    private @Nullable EntityType<?> shownBase;
    private @Nullable Dinosaur animal;
    private EntityDimensions animalSize = EntityDimensions.fixed(1, 1);
    private boolean censored;
    private Component species = Component.empty();
    private int dnaPercent;

    private Fit wideFit = new Fit(0, 0, 1);
    private Fit narrowFit = new Fit(0, 0, 1);
    private Fit inspectFit = new Fit(0, 0, 1);

    /** The box's fit on the room spring, made again only while the spring moves. */
    private Fit boxFit = this.wideFit;

    private float boxFitPart;
    private FittedText chip = FittedText.EMPTY;
    private FittedText zoomChip = FittedText.EMPTY;
    private FittedText hint = FittedText.EMPTY;

    /** Makes a preview with no animal; {@code panelOpen} tells when a panel of the page is open. */
    EditPreview(BooleanSupplier panelOpen) {
        this.panelOpen = panelOpen;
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
     * @param gates the editing values
     */
    static boolean isCensored(double baseDnaPercent, EditGates gates) {
        return baseDnaPercent < gates.previewCensorBelow();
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

    /**
     * Returns where the animal stands in a room and its scale: the largest at which the turning
     * animal and the player beside it stay inside the room at every angle. A dinosaur's model
     * bounds are as wide as its turning circle ({@link Dinosaur#modelBounds}).
     *
     * @param room the room, in GUI pixels
     * @param stage the margins of the preview or of the Inspect view
     * @param animal the turning circle's width and the height of the animal, in blocks
     * @param player the width and the height of the player, in blocks
     */
    static Fit fit(
            ScreenRectangle room, Stage stage, EntityDimensions animal, EntityDimensions player) {
        float floorY = room.bottom() - stage.floorAboveBottom;
        float perBlock =
                CardModel.fitPixelsPerBlock(
                        animal.width(),
                        Math.max(animal.height(), player.height()),
                        room.width() - ROOM_BESIDE,
                        floorY - room.top() - stage.roomAbove);
        // The player stands near the left edge; its arms stay inside the room too.
        perBlock = Math.min(perBlock, (PLAYER_CENTRE_X - 1) / (player.width() / 2));
        return new Fit(room.left() + room.width() / 2F, floorY, perBlock);
    }

    /**
     * Returns how far to move the animal and the player away from the viewer, in GUI pixels, so
     * that their near side stays inside the depth that the game draws: 0 unless a large zoom at a
     * large GUI scale brings the near side past it. Only the far side, which the near side hides,
     * can then leave the drawn depth.
     *
     * @param nearSidePixels how far the near side of the player is in front of the animal's middle
     * @param guiScale the window's GUI scale
     */
    static float depthShift(float nearSidePixels, int guiScale) {
        return Math.max(0, nearSidePixels - DEPTH_ROOM / guiScale);
    }

    /** Places the preview on the page at its left top corner. Call it on open and on resize. */
    void place(int left, int top, Font font) {
        this.left = left;
        this.top = top;
        this.font = font;
        this.contrast = MotionSettings.contrast();
        this.inspectFrame = this.contrast.sprite(INSPECT_FRAME);
        this.chipButton = this.contrast.sprite(SequencerSprites.EDIT_CHIP_BUTTON);
        this.backLink.place(left + INSPECT_BOX.left(), top + INSPECT_BOX.top(), font);
        this.narrowRoom = this.panelOpen.getAsBoolean();
        this.room.snap(this.narrowRoom ? 1 : 0);
        refit();
        placeControls();
    }

    /** Returns the controls in the order of their clicks: Back and Inspect over the room. */
    List<AbstractWidget> widgets() {
        return List.of(this.backLink, this.inspectButton, this.area);
    }

    /** Shows or hides the preview's controls with the page; hiding closes the Inspect view. */
    void setShown(boolean shown) {
        this.shown = shown;
        if (!shown) {
            setInspecting(false);
        }
        updateControls();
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
     * Shows the animal of a model from this frame on, when the model or the drive is new: the base
     * dinosaur with the candidate genome, censored below the DNA that the drive allows. A new base
     * starts a new view.
     *
     * @param model the page's model of the candidate
     * @param drive the drive in the slot
     * @param gates the editing values
     */
    void follow(EditModel model, DriveData drive, EditGates gates) {
        if (model == this.shownModel && drive == this.shownDrive) {
            return;
        }
        this.shownModel = model;
        this.shownDrive = drive;
        // A new copy at each change: the entity data skips a value equal to the one it holds.
        DinoData genome = model.candidate();
        EntityType<?> base = genome.getBaseDino();
        double dna = base == null ? 0 : drive.speciesHundredths(base) / HUNDREDTHS_PER_PERCENT;
        this.censored = isCensored(dna, gates);
        this.dnaPercent = (int) Math.floor(dna);
        if (base != this.shownBase) {
            this.shownBase = base;
            this.animal =
                    base != null && this.previews.createPreview(base) instanceof Dinosaur made
                            ? made
                            : null;
            this.species = base == null ? Component.empty() : base.getDescription();
            this.view.reset();
        }
        Dinosaur shownAnimal = this.animal;
        if (shownAnimal != null) {
            shownAnimal.setDinoData(genome);
            this.animalSize = shownAnimal.modelBounds().scale(shownAnimal.scaleFactor());
        }
        refit();
    }

    /** Works out the fits of the three rooms and the texts that fit them, after a change. */
    private void refit() {
        EntityDimensions player = EntityTypes.PLAYER.getDimensions();
        this.wideFit = fit(EditLayout.previewBox(false), Stage.PREVIEW, this.animalSize, player);
        this.narrowFit = fit(EditLayout.previewBox(true), Stage.PREVIEW, this.animalSize, player);
        this.inspectFit = fit(INSPECT_BOX, Stage.INSPECT, this.animalSize, player);
        this.boxFit = this.wideFit.towards(this.narrowFit, this.boxFitPart);
        refitTexts();
    }

    /** Fits the chip, the zoom chip and the hint to the room that shows now. */
    private void refitTexts() {
        int roomWidth = shownRoom().width();
        int zoom = this.view.zoom();
        this.zoomChip =
                zoom == MIN_ZOOM
                        ? FittedText.EMPTY
                        : FittedText.of(
                                Component.translatable(KEY + "zoom", zoom),
                                roomWidth,
                                this.font,
                                false);
        int zoomRoom = zoom == MIN_ZOOM ? 0 : this.zoomChip.width() + 2 * CHIP_TEXT_X + CHIP_GAP;
        int chipLeft = this.inspecting ? INSPECT_CHIP_X : CHIP_INSET;
        int chipRoom = roomWidth - chipLeft - SWATCH_CHIP_TEXT_X - CHIP_TEXT_X - CHIP_INSET;
        Component chipText =
                this.inspecting
                        ? Component.translatable(KEY + "inspect_chip", this.species)
                        : Component.translatable(KEY + "chip", this.species, this.dnaPercent);
        this.chip =
                this.shownBase == null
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

    /** Returns the room that shows now, in page pixels: Inspect, or the box left of a panel. */
    private ScreenRectangle shownRoom() {
        return this.inspecting ? INSPECT_BOX : EditLayout.previewBox(this.narrowRoom);
    }

    /** Returns the window that the animal draws in, in page pixels: the whole box or Inspect. */
    private ScreenRectangle window() {
        return this.inspecting ? INSPECT_BOX : EditLayout.previewBox(false);
    }

    private void setInspecting(boolean inspecting) {
        if (inspecting == this.inspecting) {
            return;
        }
        this.inspecting = inspecting;
        this.view.centre();
        refitTexts();
        placeControls();
    }

    /** Places the Inspect button in the corner of the room. Call it when the room changes. */
    private void placeControls() {
        ScreenRectangle shownRoom = shownRoom();
        this.inspectButton.setRectangle(
                INSPECT_BUTTON_WIDTH,
                CHIP_HEIGHT,
                this.left + shownRoom.right() - CHIP_INSET - INSPECT_BUTTON_WIDTH,
                this.top + bottomChipY(shownRoom));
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

    private static int bottomChipY(ScreenRectangle room) {
        return room.bottom() - CHIP_INSET - CHIP_HEIGHT - 1;
    }

    /**
     * Moves the preview on by one frame and draws it: the box or the Inspect view, the ring, the
     * animal and the player, the static over a censored animal, and the chips.
     *
     * @param graphics the graphics of the frame
     * @param mouseX the mouse x in GUI pixels
     * @param mouseY the mouse y in GUI pixels
     * @param nowSeconds the frame time in seconds
     * @param stepSeconds the time since the last frame in seconds
     * @param artAlpha the alpha of the page art, 0 to 1; texts keep their full alpha
     */
    void extract(
            GuiGraphicsExtractor graphics,
            int mouseX,
            int mouseY,
            double nowSeconds,
            double stepSeconds,
            float artAlpha) {
        step(stepSeconds);
        ScreenRectangle window = window();
        Fit fit = this.inspecting ? this.inspectFit : this.boxFit;
        if (this.inspecting) {
            graphics.blitSprite(
                    RenderPipelines.GUI_TEXTURED,
                    this.inspectFrame,
                    this.left + window.left(),
                    this.top + window.top(),
                    window.width(),
                    window.height(),
                    ARGB.white(artAlpha));
        } else {
            extractBox(graphics, window, artAlpha);
            if (this.view.zoom() == MIN_ZOOM) {
                extractRing(graphics, fit, artAlpha);
            }
        }
        Dinosaur shownAnimal = this.animal;
        if (shownAnimal != null) {
            extractModels(graphics, shownAnimal, fit, window, mouseX, mouseY);
            if (this.censored) {
                extractStatic(graphics, window, nowSeconds);
            }
        }
        extractChips(graphics, mouseX, mouseY);
        if (this.inspecting) {
            boolean keyboard = Minecraft.getInstance().getLastInputType().isKeyboard();
            this.backLink.step(stepSeconds, mouseX, mouseY, keyboard);
            this.backLink.extract(graphics, this.font, artAlpha);
        }
    }

    /** Turns the animal by frame time and moves it toward the room that a panel leaves. */
    private void step(double stepSeconds) {
        boolean reducedMotion = MotionSettings.reducedMotion();
        if (turnsByItself(reducedMotion, this.area.held)) {
            this.view.turn(stepSeconds);
        }
        boolean narrow = this.panelOpen.getAsBoolean();
        if (narrow != this.narrowRoom) {
            this.narrowRoom = narrow;
            refitTexts();
            placeControls();
        }
        this.room.set(narrow ? 1 : 0);
        if (reducedMotion) {
            this.room.snap(narrow ? 1 : 0);
        } else {
            this.room.step(stepSeconds);
        }
        float part = (float) this.room.value();
        if (part != this.boxFitPart) {
            this.boxFitPart = part;
            this.boxFit = this.wideFit.towards(this.narrowFit, part);
        }
    }

    private void extractBox(GuiGraphicsExtractor graphics, ScreenRectangle box, float artAlpha) {
        int x0 = this.left + box.left();
        int y0 = this.top + box.top();
        int x1 = x0 + box.width();
        int y1 = y0 + box.height();
        int border = ARGB.multiplyAlpha(this.contrast.border(), artAlpha);
        graphics.fill(x0 + 1, y0 + 1, x1 - 1, y1 - 1, ARGB.multiplyAlpha(BOX_FILL, artAlpha));
        graphics.fill(x0, y0, x1, y0 + 1, border);
        graphics.fill(x0, y1 - 1, x1, y1, border);
        graphics.fill(x0, y0 + 1, x0 + 1, y1 - 1, border);
        graphics.fill(x1 - 1, y0 + 1, x1, y1 - 1, border);
    }

    /** Draws the ring under the animal's feet: two short runs in each pixel row of the ellipse. */
    private void extractRing(GuiGraphicsExtractor graphics, Fit fit, float artAlpha) {
        float radiusX = Mth.lerp(this.boxFitPart, RING_RADIUS_X_WIDE, RING_RADIUS_X_NARROW);
        int centreX = this.left + Math.round(fit.centreX());
        int centreY = this.top + Math.round(fit.floorY());
        int colour = ARGB.multiplyAlpha(RING_COLOUR, artAlpha);
        for (int row = 0; row <= RING_RADIUS_Y; row++) {
            int hole = ellipseHalfWidth(row, radiusX, -RING_HALF_THICKNESS);
            int edge = ellipseHalfWidth(row, radiusX, RING_HALF_THICKNESS);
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
     */
    private void extractModels(
            GuiGraphicsExtractor graphics,
            Dinosaur shownAnimal,
            Fit fit,
            ScreenRectangle window,
            int mouseX,
            int mouseY) {
        // The game draws entities in a texture of its own, which does not follow the page's slide.
        int originX = this.left + Math.round(graphics.pose().m20());
        float perBlock = fit.pixelsPerBlock() * this.view.zoom();
        EntityDimensions player = EntityTypes.PLAYER.getDimensions();
        float radius = this.animalSize.width() / 2 * perBlock;
        int guiScale = Minecraft.getInstance().getWindow().getGuiScale();
        float shift = depthShift(radius + player.width() / 2 * perBlock, guiScale);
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
                        originX + Math.round(this.view.screenX(fit.centreX(), window)),
                        this.top + Math.round(this.view.screenY(fit.floorY(), window)),
                        Math.round(-shift),
                        this.animalTurn);
        // The player stands at the front of the animal's turning circle, so the two never cross.
        float playerX = this.view.screenX(shownRoom().left() + PLAYER_CENTRE_X, window);
        float playerY = this.view.screenY(fit.floorY() + PLAYER_IN_FRONT, window);
        GuiEntityGroupRenderState.Entry playerEntry =
                playerEntry(
                        originX + Math.round(playerX),
                        this.top + Math.round(playerY),
                        Math.round(radius - shift),
                        player.height() * perBlock,
                        mouseX,
                        mouseY);
        this.previews.extractEntityGroup(
                new GuiEntityGroupRenderState(
                        playerEntry == null
                                ? List.of(animalEntry)
                                : List.of(animalEntry, playerEntry),
                        originX + window.left() + 1,
                        this.top + window.top() + 1,
                        originX + window.right() - 1,
                        this.top + window.bottom() - 1,
                        perBlock));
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

    /** Lays one frame of the censor static over the window, in 16 px tiles cut at its edges. */
    private void extractStatic(GuiGraphicsExtractor graphics, ScreenRectangle window, double now) {
        int frameX = staticFrame(now) * STATIC_TILE;
        int x0 = this.left + window.left() + 1;
        int y0 = this.top + window.top() + 1;
        int x1 = this.left + window.right() - 1;
        int y1 = this.top + window.bottom() - 1;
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
                        Math.min(STATIC_TILE, y1 - y));
            }
        }
    }

    /**
     * Draws the species chip, the zoom chip while zoomed, and while the pointer is on the preview
     * the hint and the Inspect button; in the Inspect view the hint always shows.
     */
    private void extractChips(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        ScreenRectangle shownRoom = shownRoom();
        int roomX = this.left + shownRoom.left();
        int chipY = this.top + shownRoom.top() + CHIP_INSET;
        if (this.chip.width() > 0) {
            int chipX = roomX + (this.inspecting ? INSPECT_CHIP_X : CHIP_INSET);
            int width = SWATCH_CHIP_TEXT_X + this.chip.width() + CHIP_TEXT_X;
            extractPlate(graphics, chipX, chipY, width);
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
            int width = this.zoomChip.width() + 2 * CHIP_TEXT_X;
            int chipX = this.left + shownRoom.right() - CHIP_INSET - width;
            extractTextChip(graphics, this.zoomChip, chipX, chipY, SequencerWidgetLooks.HIGHLIGHT);
        }
        if (this.inspecting || isPointerOn(mouseX, mouseY) || this.inspectButton.isFocused()) {
            int hintY = this.top + bottomChipY(shownRoom);
            int hintColour = this.contrast.dimText();
            extractTextChip(graphics, this.hint, roomX + CHIP_INSET, hintY, hintColour);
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

    /** Returns true while the pointer is on the room of the preview, not on a panel beside it. */
    private boolean isPointerOn(double mouseX, double mouseY) {
        ScreenRectangle shownRoom = shownRoom();
        return mouseX >= this.left + shownRoom.left()
                && mouseX < this.left + shownRoom.right()
                && mouseY >= this.top + shownRoom.top()
                && mouseY < this.top + shownRoom.bottom();
    }

    /** The margins of the two places that the preview draws in. */
    enum Stage {
        /** The preview box of the Edit page. */
        PREVIEW(ROOM_ABOVE, FLOOR_ABOVE_BOTTOM),
        /** The Inspect view over the page. */
        INSPECT(INSPECT_ROOM_ABOVE, INSPECT_FLOOR_ABOVE_BOTTOM);

        private final int roomAbove;
        private final int floorAboveBottom;

        Stage(int roomAbove, int floorAboveBottom) {
            this.roomAbove = roomAbove;
            this.floorAboveBottom = floorAboveBottom;
        }
    }

    /**
     * Where the animal stands in a room and how large it draws, before the zoom.
     *
     * @param centreX the middle of the animal's turning circle, in page pixels
     * @param floorY the line that the animal stands on, in page pixels
     * @param pixelsPerBlock the GUI pixels of one block, for the animal and the player alike
     */
    record Fit(float centreX, float floorY, float pixelsPerBlock) {
        /** Returns the fit a part of the way to another one: 0 is this one, 1 the other. */
        Fit towards(Fit other, float part) {
            return new Fit(
                    Mth.lerp(part, this.centreX, other.centreX),
                    Mth.lerp(part, this.floorY, other.floorY),
                    Mth.lerp(part, this.pixelsPerBlock, other.pixelsPerBlock));
        }
    }

    /**
     * The player's hand on the preview: the turn, the zoom and the pan of the zoom. A point of the
     * unzoomed preview draws at the window's middle plus the pan plus the zoom times its distance
     * from that middle. At 1x there is no pan; at a larger zoom the pan never shows anything past
     * the edges of the zoomed preview. Not thread-safe: the client thread only.
     */
    static final class View {
        private double degrees = CardModel.START_DEGREES;
        private int zoom = MIN_ZOOM;
        private float panX;
        private float panY;

        /** Returns the animal's turn in degrees, 0 to 360. */
        double degrees() {
            return this.degrees;
        }

        /** Returns the zoom, 1 to 4. */
        int zoom() {
            return this.zoom;
        }

        /** Turns the animal slowly by a frame's time in seconds, at the info card's speed. */
        void turn(double seconds) {
            this.degrees = wrap(this.degrees + seconds * CardModel.TURN_DEGREES_PER_SECOND);
        }

        /** Turns the animal by hand: the pointer moved that many GUI pixels to the right. */
        void drag(double pixels) {
            this.degrees = wrap(this.degrees + pixels * DRAG_DEGREES_PER_PIXEL);
        }

        private static double wrap(double degrees) {
            double wrapped = degrees % 360;
            return wrapped < 0 ? wrapped + 360 : wrapped;
        }

        /**
         * Zooms in or out toward the pointer, one step for each step of the wheel: the point of the
         * preview under the pointer stays under it, unless that would show past the zoomed
         * preview's edges.
         *
         * @param wheel the wheel's turn; above 0 zooms in, below 0 out
         * @param pointerX the pointer's x, in the window's pixels
         * @param pointerY the pointer's y, in the window's pixels
         * @param window the window that the preview draws in
         * @return true when the zoom changed
         */
        boolean zoomAt(double wheel, double pointerX, double pointerY, ScreenRectangle window) {
            if (wheel == 0) {
                return false;
            }
            // A fast wheel can give more than one step at once; a fine one gives less.
            int steps = (int) Math.min(MAX_ZOOM, Math.max(1, Math.round(Math.abs(wheel))));
            int next = Mth.clamp(this.zoom + (wheel > 0 ? steps : -steps), MIN_ZOOM, MAX_ZOOM);
            if (next == this.zoom) {
                return false;
            }
            float middleX = window.left() + window.width() / 2F;
            float middleY = window.top() + window.height() / 2F;
            float pointX = (float) (pointerX - middleX - this.panX) / this.zoom;
            float pointY = (float) (pointerY - middleY - this.panY) / this.zoom;
            this.panX = (float) (pointerX - middleX) - next * pointX;
            this.panY = (float) (pointerY - middleY) - next * pointY;
            this.zoom = next;
            float roomX = (next - 1) * window.width() / 2F;
            float roomY = (next - 1) * window.height() / 2F;
            this.panX = Mth.clamp(this.panX, -roomX, roomX);
            this.panY = Mth.clamp(this.panY, -roomY, roomY);
            return true;
        }

        /** Puts the zoomed preview back in the middle of its window; the zoom stays. */
        void centre() {
            this.panX = 0;
            this.panY = 0;
        }

        /** Goes back to the start: no zoom and the start angle (a double-click, a new animal). */
        void reset() {
            this.degrees = CardModel.START_DEGREES;
            this.zoom = MIN_ZOOM;
            centre();
        }

        /** Returns where the x of a point of the unzoomed preview in a window draws. */
        float screenX(float x, ScreenRectangle window) {
            float middle = window.left() + window.width() / 2F;
            return middle + this.panX + this.zoom * (x - middle);
        }

        /** Returns where the y of a point of the unzoomed preview in a window draws. */
        float screenY(float y, ScreenRectangle window) {
            float middle = window.top() + window.height() / 2F;
            return middle + this.panY + this.zoom * (y - middle);
        }
    }

    /**
     * The preview's room as a control: a drag turns the animal, the wheel zooms, a double-click
     * resets the view. It takes the pointer only over the room that shows, so a panel beside it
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
            double pageX = mouseX - EditPreview.this.left;
            double pageY = mouseY - EditPreview.this.top;
            if (EditPreview.this.view.zoomAt(scrollY, pageX, pageY, window())) {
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
            super(0, 0, 0, 0, Component.translatable(KEY + "inspect"));
        }

        @Override
        public void onPress(InputWithModifiers input) {
            setInspecting(true);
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
}
