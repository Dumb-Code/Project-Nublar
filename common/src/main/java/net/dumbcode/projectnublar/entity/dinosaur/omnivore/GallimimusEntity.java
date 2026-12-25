package net.dumbcode.projectnublar.entity.dinosaur.omnivore;

import net.dumbcode.projectnublar.entity.dinosaur.HerbivoreDinosaur;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

public class GallimimusEntity extends HerbivoreDinosaur {
    /** Adult scale at {@code SIZE} gene 0 (moved from the 1.20.1 {@code GallimimusRenderer}). */
    public static final float ADULT_SCALE_OFFSET = 1F;
    /**
     * Adult body box width, in blocks: the size that a player hits, and the width for the distances in a herd.
     */
    private static final float BOX_WIDTH = 1.2F;
    /**
     * Adult body box height, in blocks: the size that a player hits. This is not the animal's height for mass and
     * water: that is the {@code base_height_blocks} of its species file, 3.3.
     */
    private static final float BOX_HEIGHT = 2.6F;
    /** Adult movement box width, in blocks: the lead's value (torso and legs measure 0.77 blocks across). */
    private static final float MOVEMENT_BOX_WIDTH = 0.80F;
    /** Adult movement box height, in blocks: the top of the torso, without neck and head (measured, F2.2). */
    private static final float MOVEMENT_BOX_HEIGHT = 2.39F;
    /** {@link #adultBodyBox()}: built once, as herd code reads it in each tick. */
    private static final EntityDimensions BODY_BOX = EntityDimensions.scalable(BOX_WIDTH, BOX_HEIGHT);
    /** {@link #correctedBaseBox()}: built once, as each change of size and the render path read it. */
    private static final EntityDimensions MOVEMENT_BOX =
            movementBox(MOVEMENT_BOX_WIDTH, MOVEMENT_BOX_HEIGHT, BODY_BOX);
    /** The height of an adult of the size of {@link #BOX_HEIGHT}, in blocks: its head is above the box. */
    private static final float ADULT_HEIGHT = 3.3F;
    /**
     * Drawn model reach, in blocks at render scale 1: the largest horizontal distance of any vertex from the model
     * origin in {@code gallimimus.geo.json}'s bind pose, bone and cube rotations applied (the tail tip). Used only
     * for view culling.
     */
    private static final float MODEL_REACH = 2.950F;
    /** Drawn model top, in blocks at render scale 1: the same measurement's highest vertex (the head). */
    private static final float MODEL_TOP = 3.301F;
    /** {@link #modelBounds()}: built once, as the renderer reads it every frame. */
    private static final EntityDimensions MODEL_BOUNDS = EntityDimensions.scalable(2 * MODEL_REACH, MODEL_TOP);

    public GallimimusEntity(EntityType<? extends GallimimusEntity> $$0, Level $$1) {
        super($$0, $$1, 0);
    }

    @Override
    public float adultScaleOffset() {
        return this.scaleOffsetOfDrawnModel(ADULT_SCALE_OFFSET, ADULT_HEIGHT);
    }

    /**
     * The adult movement box, with no render offset in it. {@code Dinosaur.getDefaultDimensions} multiplies it by
     * the rest factor, and vanilla multiplies it by the {@code SCALE} attribute.
     */
    @Override
    public EntityDimensions correctedBaseBox() {
        return MOVEMENT_BOX;
    }

    @Override
    public EntityDimensions adultBodyBox() {
        return BODY_BOX;
    }

    @Override
    public EntityDimensions modelBounds() {
        return this.boundsOfDrawnModel(MODEL_BOUNDS);
    }
}
