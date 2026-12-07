package net.dumbcode.projectnublar.client.sequencer.screen;

import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.gui.motion.MotionSettings;
import net.minecraft.client.gui.GuiGraphicsExtractor;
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
import org.joml.Vector3f;

/**
 * The turning animal of the info card: the game's own entity with the variant of the drive entry,
 * as large as the model area allows at every angle (D315), on a thin ring. It is the only 3D model
 * of the Sequence tab. With reduced motion it stands still.
 *
 * <p>The card makes one entity for each animal that it shows and keeps only the last one. Client
 * thread only.
 */
final class CardModel {
    /** The size of the model area: {@code drawSeq} of the approved mock-up. */
    static final int AREA_WIDTH = 136;

    /** The size of the model area. */
    static final int AREA_HEIGHT = 66;

    /** The middle of the ring, where the animal stands, from the top of the area. */
    private static final int FLOOR_Y = 57;

    /** The room that the animal has: a little less than the area, above the ring. */
    private static final float MODEL_HEIGHT = 54;

    private static final float MODEL_WIDTH = 134;

    /** A vanilla animal is up to about two times as long as its hitbox is wide. */
    private static final float LENGTH_PER_HITBOX = 2;

    /** A vanilla animal's head or ears reach up to about one and a half times its hitbox. */
    private static final float HEIGHT_PER_HITBOX = 1.5F;

    /** The speed of the animals of the screen before the framework: 5 degrees in a tick. */
    private static final double TURN_DEGREES_PER_SECOND = 100;

    /** The angle that a new animal starts at: it looks past the player, so its side shows. */
    private static final double START_DEGREES = 40;

    /** The ring: an ellipse of 42 x 6 px, 1 px thick, in cyan at 35 %. */
    private static final int RING_RADIUS_X = 42;

    private static final int RING_RADIUS_Y = 6;
    private static final int RING_COLOUR = 0x595FD3F3;

    private final LegacyEntityPreview previews;

    /** The half widths of the hole and of the outer edge for each pixel row below the middle. */
    private final int[] ringHole = new int[RING_RADIUS_Y + 1];

    private final int[] ringEdge = new int[RING_RADIUS_Y + 1];
    private @Nullable LivingEntity animal;
    private float pixelsPerBlock;
    private double shownSince;

    /**
     * Makes a model area with no animal.
     *
     * @param previews what makes the preview animals of the screen
     */
    CardModel(LegacyEntityPreview previews) {
        this.previews = previews;
        for (int pixelRow = 0; pixelRow < this.ringEdge.length; pixelRow++) {
            this.ringHole[pixelRow] = ellipseHalfWidth(pixelRow, -0.5);
            this.ringEdge[pixelRow] = ellipseHalfWidth(pixelRow, 0.5);
        }
    }

    /** Returns the half width of the ring's ellipse, grown by some pixels, at a pixel row. */
    private static int ellipseHalfWidth(int pixelRow, double grown) {
        double part = (pixelRow + 0.5) / (RING_RADIUS_Y + grown);
        return part >= 1
                ? 0
                : (int) Math.round((RING_RADIUS_X + grown) * Math.sqrt(1 - part * part));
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
    private static float fit(LivingEntity living) {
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
        return Math.min(MODEL_WIDTH / length, MODEL_HEIGHT / height);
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
        graphics.pose().translate(areaX + AREA_WIDTH / 2F, areaY + FLOOR_Y + slid);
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
        float belowMiddle = FLOOR_Y + slid - AREA_HEIGHT / 2F;
        // The game draws an entity in a texture of its own, which does not follow the page's slide.
        int x = areaX + Math.round(graphics.pose().m20());
        graphics.entity(
                this.previews.renderState(living),
                this.pixelsPerBlock,
                new Vector3f(0, belowMiddle / this.pixelsPerBlock, 0),
                pose,
                null,
                x,
                areaY,
                x + AREA_WIDTH,
                areaY + AREA_HEIGHT);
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
}
