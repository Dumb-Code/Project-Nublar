package net.dumbcode.projectnublar.entity.dinosaur.carnivore;

import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.entity.dinosaur.CarnivoreDinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.DinosaurPart;
import net.dumbcode.projectnublar.registry.SoundInit;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public class TyrannosaurusRexEntity extends CarnivoreDinosaur {
    /** Adult scale at {@code SIZE} gene 0 (moved from the 1.20.1 {@code TyrannosaurusRenderer}). */
    private static final float ADULT_SCALE_OFFSET = 1F;
    /**
     * Corrected adult body box width, in blocks: the box of {@code docs/dinosaur-hitboxes-and-movement-design.md},
     * "Part counts and boxes", line 190. The size that a player hits.
     */
    private static final float BOX_WIDTH = 1.56F;
    /**
     * Corrected adult body box height, in blocks: the posed model height at render scale 1.0, {@code docs/codebase-analysis.md},
     * "Model heights", line 2782 (inside the card's adult range of 3.78 to 6 blocks). The size that a player hits.
     */
    private static final float BOX_HEIGHT = 4.0F;
    /**
     * Adult movement box width, in blocks: {@link #BOX_WIDTH} (torso and legs measure 1.58 blocks across).
     */
    private static final float MOVEMENT_BOX_WIDTH = 1.56F;
    /** Adult movement box height, in blocks: the top of the torso, without neck and head (measured, F2.2). */
    private static final float MOVEMENT_BOX_HEIGHT = 3.81F;
    /** {@link #adultBodyBox()}: built once, as herd code reads it in each tick. */
    private static final EntityDimensions BODY_BOX = EntityDimensions.scalable(BOX_WIDTH, BOX_HEIGHT);
    /** {@link #correctedBaseBox()}: built once, as each change of size reads it. */
    private static final EntityDimensions MOVEMENT_BOX =
            movementBox(MOVEMENT_BOX_WIDTH, MOVEMENT_BOX_HEIGHT, BODY_BOX);
    /**
     * Drawn model reach, in blocks at render scale 1: the largest horizontal distance of any vertex from the model
     * origin in {@code tyrannosaurus_rex.geo.json}'s bind pose, bone and cube rotations applied (the tail tip). Used
     * only for view culling.
     */
    private static final float MODEL_REACH = 6.194F;
    /**
     * Drawn model top, in blocks at render scale 1: the same measurement's highest vertex (the neck, bone
     * {@code bone}).
     */
    private static final float MODEL_TOP = 4.023F;
    /** {@link #modelBounds()}: built once, as the renderer reads it every frame. */
    private static final EntityDimensions MODEL_BOUNDS = EntityDimensions.scalable(2 * MODEL_REACH, MODEL_TOP);

    public TyrannosaurusRexEntity(EntityType<? extends TyrannosaurusRexEntity> $$0, Level $$1) {
        super($$0, $$1, 34);
    }

    @Override
    public float adultScaleOffset() {
        return ADULT_SCALE_OFFSET;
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
        return MODEL_BOUNDS;
    }

    /** The head part, in unscaled sizes: the part follows this animal's scale itself ({@code PartEntity}). */
    @Override
    public void resetParts(float scale) {
        removeParts();
        head = new DinosaurPart(this,"head", 1.0F, 0, 2.0F, 1F, 1F, 1.5F);
        head.setParent(this);

        this.subEntities = new DinosaurPart[]{this.head};
    }

    @Override
    public void removeParts() {
        if (head != null) {
            head.remove(RemovalReason.DISCARDED);
            head = null;
        }
        if (subEntities != null) {
            subEntities = null;
        }
    }

    @Override
    public void updateParts() {
        updatePart(head, this);
        this.subEntities = new DinosaurPart[]{this.head};
    }

    @Override
    public void updatePart(@Nullable DinosaurPart part, @NotNull Dinosaur parent) {
        if (part == null || !(parent.level() instanceof ServerLevel serverLevel) || parent.isRemoved()) {
            return;
        }

        if (!part.shouldContinuePersisting()) {
            UUID uuid = part.getUUID();
            Entity existing = serverLevel.getEntity(uuid);

            // Update UUID if a different entity with the same UUID exists already
            if (existing != null && existing != part) {
                while (serverLevel.getEntity(uuid) != null) {
                    uuid = Mth.createInsecureUUID(parent.getRandom());
                }
                Constants.LOG.debug("Updated the UUID of [{}] due to a clash with [{}]", part, existing);
            }

            part.setUUID(uuid);
            serverLevel.addFreshEntity(part);
        }
        part.setParent(parent);
        if (parent != null && !part.level().isClientSide()) {
            float renderYawOffset =  parent.yBodyRot;

            if(part.getPartName().equals("head")) {
                part.setPos(parent.getHeadBonePos());
                //   part.setPos(parent.getHeadBonePos().x + part.radius * Mth.cos((float) (renderYawOffset * (Math.PI / 180.0F) + part.angleYaw)), parent.getEntityData().get(Dinosaur.DINOSAUR_HEAD_Y), parent.getHeadBonePos().z + part.radius * Mth.sin((float) (renderYawOffset * (Math.PI / 180.0F) + part.angleYaw)));
            }


        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
    }

    @Override
    public void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);

    }

    @Override
    public void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
    }

    @Override
    public void tick() {
        super.tick();
        updateParts();
    }


    @Override
    public void remove(RemovalReason reason) {
        removeParts();
        super.remove(reason);
    }

    @Override
    public @Nullable SoundEvent getRoarSound() {return SoundInit.TYRANNOSAUR_ROAR.get();}
    @Override
    protected @Nullable SoundEvent getAmbientSound() {return SoundInit.TYRANNOSAUR_BREATH.get();}
    @Override
    protected @Nullable SoundEvent getHurtSound(DamageSource damageSource) {
        return SoundInit.TYRANNOSAUR_HURT.get();
    }
    @Override
    protected @Nullable SoundEvent getDeathSound() {
        return SoundInit.TYRANNOSAUR_DEATH.get();
    }
    @Override
    public @Nullable SoundEvent getAttackGrowlSound() {return SoundInit.TYRANNOSAUR_GROWL.get();}
    @Override
    public @Nullable SoundEvent getAttackSound() {return SoundInit.TYRANNOSAUR_BITE.get();}
}
