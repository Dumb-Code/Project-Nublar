package net.dumbcode.projectnublar.entity.dinosaur.carnivore;

import net.dumbcode.projectnublar.entity.dinosaur.CarnivoreDinosaur;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

public class VelociraptorEntity extends CarnivoreDinosaur {
    /** Adult scale at {@code SIZE} gene 0 (moved from the 1.20.1 {@code VelociraptorRenderer}). */
    public static final float ADULT_SCALE_OFFSET = 0.6F;
    /**
     * Corrected adult box width, in blocks: the movement box of {@code docs/dinosaur-hitboxes-and-movement-design.md},
     * "Part counts and boxes", line 193. Used in both size modes.
     */
    private static final float BOX_WIDTH = 0.67F;
    /**
     * Corrected adult box height, in blocks: the posed model height 3.5 times render scale 0.6, with the quills as
     * the highest point, {@code docs/codebase-analysis.md}, "Model heights", line 2783. Used in both size modes.
     */
    private static final float BOX_HEIGHT = 2.1F;
    /** {@link #correctedBaseBox()}: built once, so that code of the render path may ask for it. */
    private static final EntityDimensions BASE_BOX = EntityDimensions.scalable(BOX_WIDTH, BOX_HEIGHT);
    /**
     * Drawn model reach, in blocks at render scale 1: the largest horizontal distance of any vertex from the model
     * origin in {@code velociraptor.geo.json}'s bind pose, bone and cube rotations applied (the tail tip). Used only
     * for view culling.
     */
    private static final float MODEL_REACH = 5.174F;
    /** Drawn model top, in blocks at render scale 1: the same measurement's highest vertex (the quills). */
    private static final float MODEL_TOP = 3.490F;
    /** {@link #modelBounds()}: built once, as the renderer reads it every frame. */
    private static final EntityDimensions MODEL_BOUNDS = EntityDimensions.scalable(2 * MODEL_REACH, MODEL_TOP);

    public VelociraptorEntity(EntityType<? extends VelociraptorEntity> $$0, Level $$1) {
        super($$0, $$1, 0);
    }

    @Override
    public float adultScaleOffset() {
        return this.scaleOffsetOfDrawnModel(ADULT_SCALE_OFFSET, BOX_HEIGHT);
    }

    /**
     * The adult hitbox, with no render offset in it. {@code Dinosaur.getDefaultDimensions} multiplies it by
     * the rest factor, and vanilla multiplies it by the {@code SCALE} attribute.
     */
    @Override
    public EntityDimensions correctedBaseBox() {
        return BASE_BOX;
    }

    @Override
    public EntityDimensions modelBounds() {
        return this.boundsOfDrawnModel(MODEL_BOUNDS);
    }
}
