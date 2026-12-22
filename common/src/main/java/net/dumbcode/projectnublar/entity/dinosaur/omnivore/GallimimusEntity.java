package net.dumbcode.projectnublar.entity.dinosaur.omnivore;

import net.dumbcode.projectnublar.entity.dinosaur.HerbivoreDinosaur;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public class GallimimusEntity extends HerbivoreDinosaur {
    /** Adult scale at {@code SIZE} gene 0 (moved from the 1.20.1 {@code GallimimusRenderer}). */
    private static final float ADULT_SCALE_OFFSET = 1F;
    /**
     * Adult box width, in blocks: the herd box, the same as the {@code sized()} value of the entity type.
     * Used in both size modes.
     */
    private static final float BOX_WIDTH = 1.2F;
    /**
     * Adult box height, in blocks: the herd box, the same as the {@code sized()} value of the entity type.
     * Used in both size modes. This is not the animal's height for mass and water: that is the
     * {@code base_height_blocks} of its species file, 3.3.
     */
    private static final float BOX_HEIGHT = 2.6F;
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
        return ADULT_SCALE_OFFSET;
    }

    /**
     * The adult hitbox, with no render offset in it. {@code Dinosaur.getDefaultDimensions} multiplies it by
     * the rest factor, and vanilla multiplies it by the {@code SCALE} attribute.
     */
    @Override
    public EntityDimensions correctedBaseBox() {
        return EntityDimensions.scalable(BOX_WIDTH, BOX_HEIGHT);
    }

    @Override
    public EntityDimensions modelBounds() {
        return MODEL_BOUNDS;
    }

    @Override
    public boolean canTarget(LivingEntity target) {
        super.canTarget(target);
        if(this.getLastAttacker() != target ){
            return false;
        }
        return target.getVehicle() != this;
    }
}
