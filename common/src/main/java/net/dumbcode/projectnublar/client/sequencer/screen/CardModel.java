package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.api.dinosaur.AnimalVariants;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.Palette;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.client.renderer.bake.BakeCache;
import net.dumbcode.projectnublar.client.screen.GuiEntityGroupRenderState;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.gui.motion.MotionSettings;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;

/**
 * The turning animal of the info card: the game's own entity with the variant of the drive entry,
 * as large as the model area allows at every angle (D315, {@link CardFit}), on a thin ring. It is
 * the only 3D model of the Sequence tab. The player's hand turns, zooms and moves it ({@link
 * PreviewView}); with reduced motion only the hand turns it. A dinosaur shows the chosen sex (D911)
 * and plays its idle clip, also while the hand holds it.
 *
 * <p>The card makes one entity for each animal that it shows and keeps only the last one. Client
 * thread only.
 *
 * <p>A still animal is drawn once (F1.4b Task 16): while it neither moves nor slides, the card
 * names its picture ({@link #stillPicture}), and the group renderer shows the texture of an earlier
 * frame again. The card keeps the animal's render state for that picture, so it is not extracted
 * again either. Still are a vanilla animal that the hand holds, and with reduced motion every
 * animal. The skin of a still dinosaur is a part of its picture ({@link #followSkin}): when it is
 * ready, the card draws the dinosaur once more. A moving or sliding animal is drawn in each frame.
 */
final class CardModel {
    /** The free room above the animal: the row of the name, so no animal stands behind it. */
    private static final int ROOM_ABOVE = 17;

    /**
     * The free room beside the animal, at both sides together. A dinosaur's tail swings past the
     * bounds of its model ({@link CardFit.Size#swing}).
     */
    private static final int ROOM_BESIDE = 16;

    /** The Inspect view's room above the animal: the row of "‹ Back", as {@link PreviewFit}'s. */
    private static final int INSPECT_ROOM_ABOVE = 16;

    /** The slow turn of this card and of the Edit tab's preview: one turn in 12 seconds. */
    static final double TURN_DEGREES_PER_SECOND = 30;

    /** The angle that a new animal starts at: it looks past the player, so its side shows. */
    static final double START_DEGREES = 40;

    /** The ring: an ellipse, 1 px thick, in cyan at 35 %. */
    private static final int RING_RADIUS_Y = 6;

    private static final int RING_COLOUR = 0x595FD3F3;

    private final LegacyEntityPreview previews;
    private final PreviewView view;

    /** The half widths of the hole and of the outer edge for each pixel row below the middle. */
    private final int[] ringHole = new int[RING_RADIUS_Y + 1];

    private final int[] ringEdge = new int[RING_RADIUS_Y + 1];
    private Area area = Area.WIDE;
    private ScreenRectangle animalRoom;
    private @Nullable LivingEntity animal;
    private CardFit.Size size = new CardFit.Size(1, 1, 0);
    private float pixelsPerBlock;

    /** The sex that a dinosaur shows: at first the look of a genome with no rolled sex. */
    private Gender sex = Gender.FEMALE;

    /** The genome of the shown dinosaur and what gives it another one; null for other animals. */
    private @Nullable DinoData genome;

    private @Nullable Consumer<DinoData> setGenome;

    /** The frame time up to which the animal has turned and aged. */
    private double turnedUntil;

    /** Whether the animal looks different in each frame: it turns by itself or plays its clip. */
    private boolean moves;

    /**
     * Names the still picture of the shown animal; new for another animal, area, sex, view or skin.
     */
    private Object pictureKey = new Object();

    /** The view that {@link #pictureKey} was made for. */
    private double pictureDegrees;

    private float pictureZoom;
    private float picturePanX;
    private float picturePanY;

    /** The texture that the dinosaur of {@link #pictureKey} wears, and the slot of its skin. */
    private @Nullable Identifier pictureTexture;

    private BakeCache.@Nullable Slot pictureSlot;

    /** The still picture that {@link #stillState} was made for, or null. */
    private @Nullable Object stillStateKey;

    /** The animal's render state, kept while its still picture stays the same. */
    private @Nullable EntityRenderState stillState;

    /**
     * Makes a model area with no animal.
     *
     * @param previews what makes the preview animals of the screen
     * @param view the player's hand on the animal: its turn, zoom and pan
     */
    CardModel(LegacyEntityPreview previews, PreviewView view) {
        this.previews = Objects.requireNonNull(previews, "previews");
        this.view = Objects.requireNonNull(view, "view");
        this.animalRoom = ScreenRectangle.empty();
    }

    /**
     * Returns true when the males and the females of a species look different: they differ in their
     * colour layers, or in the median colour of one.
     *
     * @param species the client's record of the species, or null for an animal with none: every
     *     vanilla animal, which has one look here
     */
    static boolean sexesLookDifferent(@Nullable SpeciesProjection species) {
        return species != null
                && !coloursOf(species, Gender.MALE).equals(coloursOf(species, Gender.FEMALE));
    }

    private static Map<VariantLayer, Palette.Median> coloursOf(
            SpeciesProjection species, Gender sex) {
        Map<VariantLayer, Palette.Median> colours = new HashMap<>();
        for (SpeciesProjection.LayerMedian layer : species.layers()) {
            if (layer.sex() == null || layer.sex() == sex) {
                colours.put(layer.layer(), layer.median());
            }
        }
        return colours;
    }

    /** Returns the sex that a dinosaur shows. */
    Gender sex() {
        return this.sex;
    }

    /**
     * Shows the other sex from this frame on, also on the next animals. Only the preview animal
     * changes: no drive and no sample does.
     */
    void swapSex() {
        this.sex = otherSex();
        this.pictureKey = new Object();
        showSex(this.sex);
    }

    private Gender otherSex() {
        return this.sex == Gender.MALE ? Gender.FEMALE : Gender.MALE;
    }

    /**
     * Shows the chosen sex on a dinosaur now and at each later change, until another animal shows.
     *
     * @param genome the dinosaur's genome, which does not change
     * @param setGenome gives the dinosaur the copy to show
     */
    void followSex(DinoData genome, Consumer<DinoData> setGenome) {
        this.genome = genome;
        this.setGenome = setGenome;
        showSex(this.sex);
    }

    private void showSex(Gender shown) {
        if (this.genome != null && this.setGenome != null) {
            this.setGenome.accept(PreviewSubject.withShownGender(this.genome, shown));
        }
    }

    /**
     * Sets the model area. Call it when the screen places its parts, on open and on resize, and
     * when the Inspect view opens or closes. The visible room excludes the name's row.
     */
    void setArea(Area area, ScreenRectangle animalRoom) {
        this.area = area;
        this.animalRoom = animalRoom;
        this.pictureKey = new Object();
        fit(this.size);
        for (int pixelRow = 0; pixelRow < this.ringEdge.length; pixelRow++) {
            this.ringHole[pixelRow] = ellipseHalfWidth(pixelRow, -0.5);
            this.ringEdge[pixelRow] = ellipseHalfWidth(pixelRow, 0.5);
        }
    }

    /** Returns the name of the shown animal's still picture in the current area. */
    Object pictureKey() {
        return this.pictureKey;
    }

    /** Returns the half width of the ring's ellipse, grown by some pixels, at a pixel row. */
    private int ellipseHalfWidth(int pixelRow, double grown) {
        double part = (pixelRow + 0.5) / (RING_RADIUS_Y + grown);
        return part >= 1
                ? 0
                : (int) Math.round((this.area.ringRadiusX + grown) * Math.sqrt(1 - part * part));
    }

    /**
     * Shows the animal of a row from this frame on, in a new view and with the chosen sex.
     *
     * @param row the row, or null for no animal
     * @param nowSeconds the frame time in seconds
     */
    void show(@Nullable SpeciesRow row, double nowSeconds) {
        this.turnedUntil = nowSeconds;
        this.view.reset();
        this.animal = null;
        this.genome = null;
        this.setGenome = null;
        this.pictureKey = new Object();
        if (row == null
                || !(this.previews.createPreview(row.species()) instanceof LivingEntity living)) {
            return;
        }
        if (row.variant() != null) {
            AnimalVariants.apply(living, row.variant(), living.registryAccess());
        }
        this.animal = living;
        if (living instanceof Dinosaur dinosaur) {
            followSex(dinosaur.getDinoData(), genome -> this.previews.setGenome(dinosaur, genome));
            fit(sizeOfLargerSex(dinosaur));
        } else {
            fit(sizeOf(living));
        }
    }

    /**
     * Returns the size that the larger one of the two sexes needs. The card draws both at its
     * scale, so the sex button shows which one is larger, and neither leaves the area.
     */
    private CardFit.Size sizeOfLargerSex(Dinosaur dinosaur) {
        showSex(otherSex());
        CardFit.Size other = sizeOf(dinosaur);
        showSex(this.sex);
        CardFit.Size shown = sizeOf(dinosaur);
        return shown.with(other);
    }

    /**
     * Returns the size of an animal. A dinosaur needs the room of its main idle ({@link
     * PreviewFit#sizeOf}); a vanilla animal is measured as it draws, because its hitbox is much
     * smaller.
     */
    private CardFit.Size sizeOf(LivingEntity living) {
        if (living instanceof Dinosaur dinosaur) {
            return sizeOf(dinosaur.drawnModel(), dinosaur.modelBounds(), dinosaur.scaleFactor());
        }
        return CardFit.of(
                this.previews.renderState(living), living.getBbWidth(), living.getBbHeight());
    }

    /** Returns the size of a dinosaur: see {@link PreviewFit#sizeOf} for the parameters. */
    static CardFit.Size sizeOf(Identifier model, EntityDimensions bounds, float scale) {
        EntityDimensions needed = PreviewFit.sizeOf(model, bounds, scale);
        return new CardFit.Size(bounds.width() * scale, needed.width(), needed.height(), 0);
    }

    /** Sizes the animal so that it fills the area and never leaves it while it turns. */
    void fit(CardFit.Size size) {
        this.size = size;
        this.pixelsPerBlock = perBlockAt(this.area, size);
    }

    /**
     * Returns the GUI pixels per block at which an animal fits an area. The free room beside its
     * model is for a moving tail, which may reach up to the edge of the picture and not past it.
     */
    static float perBlockAt(Area area, CardFit.Size size) {
        int inside = 2 * (area.width / 2);
        float perBlock =
                fitPixelsPerBlock(
                        size.length(),
                        size.height() + size.below(),
                        inside - ROOM_BESIDE,
                        area.floorY - area.roomAbove);
        return Math.min(perBlock, (inside - 2) / size.swing());
    }

    /**
     * Returns the GUI pixels per block at which a model fills a room and never leaves it while it
     * turns about its middle: the card's rule, which the Edit tab's preview shares.
     *
     * @param length the width of the model's turning circle in blocks
     * @param height the height of the model in blocks
     * @param roomWidth the width of the room in GUI pixels
     * @param roomHeight the height of the room above the floor in GUI pixels
     */
    static float fitPixelsPerBlock(float length, float height, float roomWidth, float roomHeight) {
        return Math.min(roomWidth / length, roomHeight / height);
    }

    /**
     * Turns the animal up to a frame's time while it turns by itself ({@link
     * EditPreview#turnsByItself}), and moves the clip of a dinosaur on. Call it once before {@link
     * #extract}.
     *
     * @param nowSeconds the frame time in seconds
     * @param held true while the player drags the animal
     */
    void turn(double nowSeconds, boolean held) {
        boolean reducedMotion = MotionSettings.reducedMotion();
        boolean turns = EditPreview.turnsByItself(reducedMotion, held, false);
        double stepSeconds = nowSeconds - this.turnedUntil;
        if (turns) {
            this.view.turn(stepSeconds);
        }
        this.previews.age(stepSeconds);
        this.moves = turns || (!reducedMotion && this.animal instanceof Dinosaur);
        this.turnedUntil = nowSeconds;
    }

    /**
     * Draws the ring and the animal. The zoomed animal has no ring, as on the Edit tab.
     *
     * @param graphics the graphics of the frame
     * @param areaX the left edge of the model area in GUI pixels
     * @param areaY the top edge of the model area in GUI pixels
     * @param slid how far below its place the animal is in GUI pixels
     * @param artAlpha the alpha of the ring, 0 to 1
     */
    void extract(GuiGraphicsExtractor graphics, int areaX, int areaY, float slid, float artAlpha) {
        if (this.area.ringRadiusX > 0 && this.view.zoom() == PreviewView.MIN_ZOOM) {
            graphics.pose().pushMatrix();
            graphics.pose()
                    .translate(areaX + this.area.width / 2F, areaY + this.area.floorY + slid);
            extractRing(graphics, ARGB.multiplyAlpha(RING_COLOUR, artAlpha));
            graphics.pose().popMatrix();
        }
        LivingEntity living = this.animal;
        if (living == null) {
            return;
        }
        // The game draws an entity in a texture of its own, which does not follow the page's slide.
        int x = areaX + Math.round(graphics.pose().m20());
        this.previews.extractEntityGroup(frame(living, x, areaY, slid));
    }

    /**
     * Returns the shown animal as this frame draws it: its still picture, or a new one.
     *
     * @param living the shown animal
     * @param areaX the left edge of the model area on the screen
     * @param areaY the top edge of the model area on the screen
     * @param slid how far below its place the animal is in GUI pixels
     */
    GuiEntityGroupRenderState frame(LivingEntity living, int areaX, int areaY, float slid) {
        Object still = picture(slid);
        return group(renderState(living, still), areaX, areaY, slid, still);
    }

    /**
     * Returns the animal in its view as the picture of the model area, cut 1 px inside its edges.
     * Its lowest point stands on the middle of the ring.
     *
     * @param state the animal's render state
     * @param areaX the left edge of the model area on the screen
     * @param areaY the top edge of the model area on the screen
     * @param slid how far below its place the animal is in GUI pixels
     * @param still the name of the still picture, or null
     */
    GuiEntityGroupRenderState group(
            EntityRenderState state, int areaX, int areaY, float slid, @Nullable Object still) {
        int right = areaX + this.area.width;
        int bottom = areaY + this.area.height;
        int middleX = PreviewView.middle(areaX, right);
        float lifted = this.size.below() * this.pixelsPerBlock;
        float feetY = areaY + this.area.floorY + slid - lifted;
        GuiEntityGroupRenderState.Entry entry =
                new GuiEntityGroupRenderState.Entry(
                        state,
                        this.view.screenX(middleX, middleX),
                        this.view.screenY(feetY, PreviewView.middle(areaY, bottom)),
                        0,
                        new Quaternionf()
                                .rotateZ((float) Math.PI)
                                .rotateY((float) Math.toRadians(this.view.degrees())));
        return new GuiEntityGroupRenderState(
                List.of(entry),
                areaX + 1,
                areaY + 1,
                right - 1,
                bottom - 1,
                this.pixelsPerBlock * this.view.zoom(),
                this.animalRoom,
                still);
    }

    /**
     * Returns the name of this frame's still picture, or null while the animal moves or slides. A
     * zoom, a pan, a turn by hand or another skin since the last frame gives it a new name.
     *
     * @param slid how far below its place the animal is in GUI pixels
     */
    @Nullable
    Object picture(float slid) {
        if (!this.moves) {
            followView();
            followSkin();
        }
        return stillPicture(this.pictureKey, this.moves, slid);
    }

    private void followView() {
        double degrees = this.view.degrees();
        float zoom = this.view.zoom();
        float panX = this.view.screenX(0, 0);
        float panY = this.view.screenY(0, 0);
        if (degrees == this.pictureDegrees
                && zoom == this.pictureZoom
                && panX == this.picturePanX
                && panY == this.picturePanY) {
            return;
        }
        this.pictureDegrees = degrees;
        this.pictureZoom = zoom;
        this.picturePanX = panX;
        this.picturePanY = panY;
        this.pictureKey = new Object();
    }

    /**
     * Asks for the skin of a still dinosaur in this frame, so that no other animal takes its slot,
     * and starts a new picture when the dinosaur wears another skin than in the last one. The same
     * slot can hold another skin later, so the slot counts beside the texture. Allocates nothing
     * while the skin stays.
     */
    private void followSkin() {
        if (!(this.animal instanceof Dinosaur dinosaur)) {
            return;
        }
        Identifier texture = this.previews.skinOf(dinosaur);
        BakeCache.Slot slot = dinosaur.drawnSkin().slot();
        if (texture.equals(this.pictureTexture) && Objects.equals(slot, this.pictureSlot)) {
            return;
        }
        this.pictureTexture = texture;
        this.pictureSlot = slot;
        this.pictureKey = new Object();
    }

    /**
     * Returns the animal's render state: the kept one while the still picture stays the same, so a
     * still animal is not extracted again in each frame, else a new one.
     */
    private EntityRenderState renderState(LivingEntity living, @Nullable Object still) {
        if (keepsRenderState(still, this.stillStateKey) && this.stillState != null) {
            return this.stillState;
        }
        EntityRenderState state = this.previews.renderState(living);
        this.stillStateKey = still;
        this.stillState = still == null ? null : state;
        return state;
    }

    /**
     * Returns true when the render state made for the still picture {@code keptFor} shows the
     * frame's still picture {@code still}: both name the same still picture. A moving animal has no
     * still picture and is extracted again in each frame.
     *
     * @param still the frame's still picture, or null
     * @param keptFor the still picture that the kept render state was made for, or null
     * @return true when the kept render state can be drawn again
     */
    static boolean keepsRenderState(@Nullable Object still, @Nullable Object keptFor) {
        return still != null && still == keptFor;
    }

    /**
     * Returns the name of the animal's picture while it stays the same from frame to frame: {@code
     * pictureKey} while the animal neither moves nor slides, else null, which draws it again in
     * each frame.
     *
     * @param pictureKey names the still picture of the shown animal in the current area and view
     * @param moves true while the animal turns by itself or plays its clip
     * @param slid how far below its place the animal is in GUI pixels
     * @return {@code pictureKey}, or null
     */
    static @Nullable Object stillPicture(Object pictureKey, boolean moves, float slid) {
        return !moves && slid == 0 ? pictureKey : null;
    }

    /** Draws the ring around the origin of the pose: two short runs in each pixel row. */
    private void extractRing(GuiGraphicsExtractor graphics, int colour) {
        for (int pixelRow = 0; pixelRow < this.ringEdge.length; pixelRow++) {
            int hole = this.ringHole[pixelRow];
            int edge = this.ringEdge[pixelRow];
            if (edge > hole) {
                graphics.fill(-edge, pixelRow, -hole, pixelRow + 1, colour);
                graphics.fill(hole, pixelRow, edge, pixelRow + 1, colour);
                graphics.fill(-edge, -pixelRow - 1, -hole, -pixelRow, colour);
                graphics.fill(hole, -pixelRow - 1, edge, -pixelRow, colour);
            }
        }
    }

    /** The size of the model area in GUI pixels, for each frame. */
    enum Area {
        /** The wide frame: the area of {@code drawSeq} in the approved mock-up. */
        WIDE(136, 66, 57, 42),
        /** The narrow frame: the area of {@code drawSeqN}. */
        NARROW(160, 86, 74, 52),
        /** The Inspect view over the page in the wide frame, as the Edit tab's: no ring. */
        WIDE_INSPECT(new SequenceLayout(false).inspect()),
        /** The Inspect view over the page in the narrow frame. */
        NARROW_INSPECT(new SequenceLayout(true).inspect());

        private final int width;
        private final int height;

        /** The middle of the ring, where the animal stands, from the top of the area. */
        private final int floorY;

        /** The free room above the animal. */
        private final int roomAbove;

        private final int ringRadiusX;

        Area(int width, int height, int floorY, int ringRadiusX) {
            this.width = width;
            this.height = height;
            this.floorY = floorY;
            this.roomAbove = ROOM_ABOVE;
            this.ringRadiusX = ringRadiusX;
        }

        Area(ScreenRectangle inspect) {
            this.width = inspect.width();
            this.height = inspect.height();
            this.floorY = (int) PreviewFit.floorY(inspect.height(), PreviewFit.Stage.INSPECT);
            this.roomAbove = INSPECT_ROOM_ABOVE;
            this.ringRadiusX = 0;
        }

        /** Returns the width of the area. */
        int width() {
            return this.width;
        }

        /** Returns the height of the area. */
        int height() {
            return this.height;
        }
    }
}
