package net.dumbcode.projectnublar.entity.dinosaur.herbivore;

import net.dumbcode.projectnublar.entity.dinosaur.HerbivoreDinosaur;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

public class TriceratopsEntity extends HerbivoreDinosaur {
    /**
     * Adult scale at {@code SIZE} gene 0: 3.0 blocks tall, the lead's interim adult height (D11, {@code docs/plan/feature-specs.md}, "Size").
     * It was 2.0 on 1.20.1.
     */
    public static final float ADULT_SCALE_OFFSET = 1.32F;
    /**
     * Corrected adult body box width, in blocks: the box of {@code docs/dinosaur-hitboxes-and-movement-design.md},
     * "Part counts and boxes", line 191 (the frill is a head part, not the movement box): 2.19 at render scale 2.0,
     * brought to scale 1.32. The size that a player hits.
     */
    private static final float BOX_WIDTH = 1.45F;
    /**
     * Corrected adult body box height, in blocks: the posed model height 2.3 times render scale 1.32,
     * {@code docs/codebase-analysis.md}, "Model heights", line 2786. The size that a player hits.
     */
    private static final float BOX_HEIGHT = 3.0F;
    /**
     * Adult movement box width, in blocks: {@link #BOX_WIDTH} (torso and legs measure 1.45 blocks across).
     */
    private static final float MOVEMENT_BOX_WIDTH = 1.45F;
    /** Adult movement box height, in blocks: the top of the torso, without neck and head (measured, F2.2). */
    private static final float MOVEMENT_BOX_HEIGHT = 2.81F;
    /** {@link #adultBodyBox()}: built once, as herd code reads it in each tick. */
    private static final EntityDimensions BODY_BOX = EntityDimensions.scalable(BOX_WIDTH, BOX_HEIGHT);
    /** {@link #correctedBaseBox()}: built once, as each change of size and the render path read it. */
    private static final EntityDimensions MOVEMENT_BOX =
            movementBox(MOVEMENT_BOX_WIDTH, MOVEMENT_BOX_HEIGHT, BODY_BOX);
    /**
     * Drawn model reach, in blocks at render scale 1: the largest horizontal distance of any vertex from the model
     * origin in {@code triceratops.geo.json}'s bind pose, bone and cube rotations applied (the tail tip). Used only
     * for view culling.
     */
    private static final float MODEL_REACH = 2.945F;
    /** Drawn model top, in blocks at render scale 1: the same measurement's highest vertex (the frill). */
    private static final float MODEL_TOP = 2.267F;
    /** {@link #modelBounds()}: built once, as the renderer reads it every frame. */
    private static final EntityDimensions MODEL_BOUNDS = EntityDimensions.scalable(2 * MODEL_REACH, MODEL_TOP);

    public TriceratopsEntity(EntityType<? extends TriceratopsEntity> $$0, Level $$1) {
        super($$0, $$1, 39);
    }

    @Override
    public float adultScaleOffset() {
        return this.scaleOffsetOfDrawnModel(ADULT_SCALE_OFFSET, BOX_HEIGHT);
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
