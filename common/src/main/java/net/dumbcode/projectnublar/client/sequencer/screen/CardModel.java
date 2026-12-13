package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.List;
import net.dumbcode.projectnublar.client.screen.GuiEntityGroupRenderState;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.gui.motion.MotionSettings;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.feline.Cat;
import net.minecraft.world.entity.animal.parrot.Parrot;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;

/**
 * The turning animal of the info card: the game's own entity with the variant of the drive entry,
 * as large as the model area allows at every angle (D315), on a thin ring. It is the only 3D model
 * of the Sequence tab. With reduced motion it stands still.
 *
 * <p>The card makes one entity for each animal that it shows and keeps only the last one. Client
 * thread only.
 *
 * <p>A still animal is drawn once (F1.4b Task 16): while it neither turns nor slides, the card
 * names its picture ({@link #stillPicture}), and the group renderer shows the texture of an earlier
 * frame again. The card keeps the animal's render state for that picture, so it is not extracted
 * again either. A turning or sliding animal is drawn in each frame, as before.
 */
final class CardModel {
    /** The free room above the animal, and beside it at both sides together. */
    private static final int ROOM_ABOVE = 3;

    private static final int ROOM_BESIDE = 2;

    /** A vanilla animal is up to about two times as long as its hitbox is wide. */
    private static final float LENGTH_PER_HITBOX = 2;

    /** A vanilla animal's head or ears reach up to about one and a half times its hitbox. */
    private static final float HEIGHT_PER_HITBOX = 1.5F;

    /** The speed of the animals of the screen before the framework: 5 degrees in a tick. */
    static final double TURN_DEGREES_PER_SECOND = 100;

    /** The angle that a new animal starts at: it looks past the player, so its side shows. */
    static final double START_DEGREES = 40;

    /** The ring: an ellipse, 1 px thick, in cyan at 35 %. */
    private static final int RING_RADIUS_Y = 6;

    private static final int RING_COLOUR = 0x595FD3F3;

    private final LegacyEntityPreview previews;

    /** The half widths of the hole and of the outer edge for each pixel row below the middle. */
    private final int[] ringHole = new int[RING_RADIUS_Y + 1];

    private final int[] ringEdge = new int[RING_RADIUS_Y + 1];
    private Area area = Area.WIDE;
    private @Nullable LivingEntity animal;
    private float pixelsPerBlock;
    private double shownSince;

    /** Names the still picture of the shown animal in the current area; new at each change. */
    private Object pictureKey;

    /** The still picture that {@link #stillState} was made for, or null. */
    private @Nullable Object stillStateKey;

    /** The animal's render state, kept while its still picture stays the same. */
    private @Nullable EntityRenderState stillState;

    /**
     * Makes a model area with no animal.
     *
     * @param previews what makes the preview animals of the screen
     */
    CardModel(LegacyEntityPreview previews) {
        this.previews = previews;
        setArea(Area.WIDE);
    }

    /** Sets the model area. Call it when the screen places its parts, on open and on resize. */
    void setArea(Area area) {
        this.area = area;
        this.pictureKey = new Object();
        if (this.animal != null) {
            this.pixelsPerBlock = fit(this.animal);
        }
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
     * Shows the animal of a row from this frame on.
     *
     * @param row the row, or null for no animal
     * @param nowSeconds the frame time in seconds
     */
    void show(@Nullable SpeciesRow row, double nowSeconds) {
        this.shownSince = nowSeconds;
        this.animal = null;
        this.pictureKey = new Object();
        if (row == null
                || !(this.previews.createPreview(row.species()) instanceof LivingEntity living)) {
            return;
        }
        if (row.variant() != null) {
            applyVariant(living, row.variant());
        }
        this.animal = living;
        this.pixelsPerBlock = fit(living);
    }

    /** Gives a parrot or a cat the variant that its sample had (the two that a syringe reads). */
    private static void applyVariant(LivingEntity living, String variant) {
        if (living instanceof Parrot) {
            for (Parrot.Variant colour : Parrot.Variant.values()) {
                if (colour.getSerializedName().equals(variant)) {
                    living.setComponent(DataComponents.PARROT_VARIANT, colour);
                }
            }
        } else if (living instanceof Cat) {
            Identifier id = Identifier.tryParse(variant);
            if (id != null) {
                living.registryAccess()
                        .lookupOrThrow(Registries.CAT_VARIANT)
                        .get(id)
                        .ifPresent(breed -> living.setComponent(DataComponents.CAT_VARIANT, breed));
            }
        }
    }

    /**
     * Returns the GUI pixels per block at which an animal fills the area and never leaves it while
     * it turns. A dinosaur gives the bounds of its model; its hitbox is much smaller.
     */
    private float fit(LivingEntity living) {
        float length;
        float height;
        if (living instanceof Dinosaur dinosaur) {
            EntityDimensions bounds = dinosaur.modelBounds();
            length = bounds.width() * dinosaur.scaleFactor();
            height = bounds.height() * dinosaur.scaleFactor();
        } else {
            length = living.getBbWidth() * LENGTH_PER_HITBOX;
            height = living.getBbHeight() * HEIGHT_PER_HITBOX;
        }
        return fitPixelsPerBlock(
                length, height, this.area.width - ROOM_BESIDE, this.area.floorY - ROOM_ABOVE);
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
     * Draws the ring and the animal.
     *
     * @param graphics the graphics of the frame
     * @param areaX the left edge of the model area in GUI pixels
     * @param areaY the top edge of the model area in GUI pixels
     * @param slid how far below its place the animal is in GUI pixels
     * @param nowSeconds the frame time in seconds
     * @param artAlpha the alpha of the ring, 0 to 1
     */
    void extract(
            GuiGraphicsExtractor graphics,
            int areaX,
            int areaY,
            float slid,
            double nowSeconds,
            float artAlpha) {
        graphics.pose().pushMatrix();
        graphics.pose().translate(areaX + this.area.width / 2F, areaY + this.area.floorY + slid);
        extractRing(graphics, ARGB.multiplyAlpha(RING_COLOUR, artAlpha));
        graphics.pose().popMatrix();

        LivingEntity living = this.animal;
        if (living == null) {
            return;
        }
        double turned =
                MotionSettings.reducedMotion()
                        ? 0
                        : (nowSeconds - this.shownSince) * TURN_DEGREES_PER_SECOND;
        Quaternionf pose =
                new Quaternionf()
                        .rotateZ((float) Math.PI)
                        .rotateY((float) Math.toRadians((START_DEGREES + turned) % 360));
        float belowMiddle = this.area.floorY + slid - this.area.height / 2F;
        // The game draws an entity in a texture of its own, which does not follow the page's slide.
        int x = areaX + Math.round(graphics.pose().m20());
        Object still = stillPicture(this.pictureKey, turned, slid);
        // The feet where vanilla's graphics.entity put them: belowMiddle below the area's middle.
        GuiEntityGroupRenderState.Entry entry =
                new GuiEntityGroupRenderState.Entry(
                        renderState(living, still),
                        x + this.area.width / 2F,
                        areaY + this.area.height / 2F + belowMiddle,
                        0,
                        pose);
        this.previews.extractEntityGroup(
                new GuiEntityGroupRenderState(
                        List.of(entry),
                        x,
                        areaY,
                        x + this.area.width,
                        areaY + this.area.height,
                        this.pixelsPerBlock,
                        null,
                        still));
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
     * pictureKey} while the animal neither turns nor slides, else null, which draws it again in
     * each frame. The entity of a card is not ticked, so its pose does not move by itself.
     *
     * @param pictureKey names the still picture of the shown animal in the current area
     * @param turnedDegrees how far the animal has turned since it was shown
     * @param slid how far below its place the animal is in GUI pixels
     * @return {@code pictureKey}, or null
     */
    static @Nullable Object stillPicture(Object pictureKey, double turnedDegrees, float slid) {
        return turnedDegrees == 0 && slid == 0 ? pictureKey : null;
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
        NARROW(160, 86, 74, 52);

        private final int width;
        private final int height;

        /** The middle of the ring, where the animal stands, from the top of the area. */
        private final int floorY;

        private final int ringRadiusX;

        Area(int width, int height, int floorY, int ringRadiusX) {
            this.width = width;
            this.height = height;
            this.floorY = floorY;
            this.ringRadiusX = ringRadiusX;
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
