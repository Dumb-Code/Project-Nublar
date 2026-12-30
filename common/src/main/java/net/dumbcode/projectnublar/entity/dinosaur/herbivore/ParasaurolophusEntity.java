package net.dumbcode.projectnublar.entity.dinosaur.herbivore;

import net.dumbcode.projectnublar.entity.dinosaur.DinosaurVoice;
import net.dumbcode.projectnublar.entity.dinosaur.HerbivoreDinosaur;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

public class ParasaurolophusEntity extends HerbivoreDinosaur {
    /**
     * Adult scale at {@code SIZE} gene 0: 4.25 blocks tall on four legs with the Walkeri crest, of
     * a model of 2.455 blocks. The size roll makes that 3.9 to 4.6, for the lead's rough range of 4
     * to 4.5 (2026-12-29); {@code CrestLook} makes a Cyrtocristatus larger.
     */
    public static final float ADULT_SCALE_OFFSET = 1.731F;

    /** Adult body box width, in blocks: torso and legs across. The size that a player hits. */
    private static final float BOX_WIDTH = 1.63F;

    /**
     * Adult body box height, in blocks: the drawn height on four legs. The size that a player hits.
     */
    private static final float BOX_HEIGHT = 4.25F;

    /** Adult movement box width, in blocks: {@link #BOX_WIDTH}. */
    private static final float MOVEMENT_BOX_WIDTH = 1.63F;

    /**
     * Adult movement box height, in blocks: the top of the torso on four legs, without neck and
     * head. On two legs the head is up to 1.5 blocks above it, as a neck is.
     */
    private static final float MOVEMENT_BOX_HEIGHT = 3.77F;

    /** {@link #adultBodyBox()}: built once, as herd code reads it in each tick. */
    private static final EntityDimensions BODY_BOX =
            EntityDimensions.scalable(BOX_WIDTH, BOX_HEIGHT);

    /**
     * {@link #correctedBaseBox()}: built once, as each change of size and the render path read it.
     */
    private static final EntityDimensions MOVEMENT_BOX =
            movementBox(MOVEMENT_BOX_WIDTH, MOVEMENT_BOX_HEIGHT, BODY_BOX);

    /**
     * Drawn model reach, in blocks at render scale 1: the largest horizontal distance of any vertex
     * from the model origin in the rest pose (the tail tip). Used only for view culling.
     */
    private static final float MODEL_REACH = 3.362F;

    /** Drawn model top, in blocks at render scale 1: the highest vertex (the Tubicen crest). */
    private static final float MODEL_TOP = 2.489F;

    /** {@link #modelBounds()}: built once, as the renderer reads it every frame. */
    private static final EntityDimensions MODEL_BOUNDS =
            EntityDimensions.scalable(2 * MODEL_REACH, MODEL_TOP);

    /** The call of an adult herd leader is heard 96 blocks away (the lead, 2026-12-29). */
    private static final float JOURNEY_CALL_VOLUME = 6;

    private static final DinosaurVoice VOICE = DinosaurVoice.PARASAUROLOPHUS;

    public ParasaurolophusEntity(EntityType<? extends ParasaurolophusEntity> type, Level level) {
        super(type, level, 20);
    }

    @Override
    public float adultScaleOffset() {
        return this.scaleOffsetOfDrawnModel(ADULT_SCALE_OFFSET, BOX_HEIGHT);
    }

    /**
     * The adult movement box, with no render offset in it. {@code Dinosaur.getDefaultDimensions}
     * multiplies it by the rest factor, and vanilla multiplies it by the {@code SCALE} attribute.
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
    protected SoundEvent getAmbientSound() {
        return VOICE.ambient().get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return VOICE.hurt().get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return VOICE.death().get();
    }

    @Override
    public SoundEvent getJourneyCallSound() {
        return VOICE.journeyCall().get();
    }

    @Override
    public float journeyCallVolume() {
        return JOURNEY_CALL_VOLUME;
    }
}
