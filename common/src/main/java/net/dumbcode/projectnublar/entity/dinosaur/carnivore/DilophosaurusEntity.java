package net.dumbcode.projectnublar.entity.dinosaur.carnivore;

import net.dumbcode.projectnublar.entity.dinosaur.CarnivoreDinosaur;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

public class DilophosaurusEntity extends CarnivoreDinosaur {
    /**
     * Adult scale at {@code SIZE} gene 0: about 3 blocks to the top of the crests with the frill folded, the lead's interim
     * adult height (D11, {@code docs/plan/feature-specs.md}, "Size"). The rest-pose model is 57.4 units tall.
     * It was 0.5 on 1.20.1.
     */
    public static final float ADULT_SCALE_OFFSET = 0.84F;
    /**
     * Corrected adult body box width, in blocks: the box of {@code docs/dinosaur-hitboxes-and-movement-design.md},
     * "Part counts and boxes", line 194: 0.56 at render scale 0.5, brought to scale 0.84. The size that a player hits.
     */
    private static final float BOX_WIDTH = 0.94F;
    /**
     * Corrected adult body box height, in blocks: the rest-pose model height 57.4 units (3.59 blocks) times render scale 0.84,
     * frill folded. It replaces the open-frill height of
     * {@code docs/codebase-analysis.md}, "Model heights", line 2784. The size that a player hits.
     */
    private static final float BOX_HEIGHT = 3.01F;
    /**
     * Adult movement box width, in blocks: {@link #BOX_WIDTH} (torso and legs measure 0.92 blocks across).
     */
    private static final float MOVEMENT_BOX_WIDTH = 0.94F;
    /** Adult movement box height, in blocks: the top of the torso, without neck and head (measured, F2.2). */
    private static final float MOVEMENT_BOX_HEIGHT = 2.43F;
    /** {@link #adultBodyBox()}: built once, as herd code reads it in each tick. */
    private static final EntityDimensions BODY_BOX = EntityDimensions.scalable(BOX_WIDTH, BOX_HEIGHT);
    /** {@link #correctedBaseBox()}: built once, as each change of size and the render path read it. */
    private static final EntityDimensions MOVEMENT_BOX =
            movementBox(MOVEMENT_BOX_WIDTH, MOVEMENT_BOX_HEIGHT, BODY_BOX);
    /**
     * Drawn model reach, in blocks at render scale 1: the largest horizontal distance of any vertex from the model
     * origin in {@code dilophosaurus.geo.json}'s bind pose, bone and cube rotations applied (the tail tip). Used only
     * for view culling.
     */
    private static final float MODEL_REACH = 4.915F;
    /**
     * Drawn model top for the view culling, in blocks at render scale 1: the highest vertex with the frill open, as
     * the model rested before its frill was folded. It stays, because the raised snout of {@code call} and
     * {@code sniffair} comes to 5.3 blocks, more than the culling margin over {@link #STANDING_TOP} holds.
     */
    private static final float MODEL_TOP = 4.248F;
    /** Top of the model in its bind pose, in blocks at render scale 1: the crests, with the frill folded. */
    private static final float STANDING_TOP = 3.588F;
    /** {@link #modelBounds()}: built once, as the renderer reads it every frame. */
    private static final EntityDimensions MODEL_BOUNDS = EntityDimensions.scalable(2 * MODEL_REACH, MODEL_TOP);

    public DilophosaurusEntity(EntityType<? extends DilophosaurusEntity> $$0, Level $$1) {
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

    @Override
    protected float standingTop() {
        return this.topOfDrawnModel(STANDING_TOP);
    }
}
