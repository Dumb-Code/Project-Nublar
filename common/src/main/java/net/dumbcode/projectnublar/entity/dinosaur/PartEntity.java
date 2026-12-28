package net.dumbcode.projectnublar.entity.dinosaur;

import java.util.function.Predicate;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.KineticWeapon;
import net.minecraft.world.item.component.PiercingWeapon;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * An invisible box that belongs to another entity, its parent. A player who hits or clicks it hits
 * or clicks the parent, with the same weapon, arrow or item.
 *
 * <p>It collides with nothing, nothing pushes it, and no block, fluid, fire or portal acts on it: the
 * parent meets the world with its own box. It is never saved. Both sides know the parent, so the
 * client gives a click the parent's answer.
 */
public abstract class PartEntity extends Entity {
    /** The entity id of the parent, or {@link #NO_PARENT}. An id is new after each load. */
    private static final EntityDataAccessor<Integer> PARENT_ID = SynchedEntityData.defineId(PartEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SCALE_WIDTH = SynchedEntityData.defineId(PartEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> SCALE_HEIGHT = SynchedEntityData.defineId(PartEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> PART_YAW = SynchedEntityData.defineId(PartEntity.class, EntityDataSerializers.FLOAT);

    /** No entity has this id. */
    private static final int NO_PARENT = -1;

    /** The ticks after which a part that nobody owns goes. */
    private static final int ORPHAN_TICKS = 20;

    /** Vanilla's entity event for a spear charge that met something: a client plays the sound. */
    private static final byte SPEAR_HIT_EVENT = 2;

    public EntityDimensions multiPartSize;
    public float radius;
    public float angleYaw;
    public float offsetY;
    protected float damageMultiplier = 1F;
    private String name;
    /** The parent that was found last ({@link #getParent}). */
    private @Nullable Entity parent;
    private int ticksWithNoOwner;

    protected PartEntity(EntityType<?> type,Level world) {
        super(type, world);
        multiPartSize = type.getDimensions();
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {

    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {

    }

    @Override
    protected void doWaterSplashEffect() {

    }
    /**
     * A part of {@code parent}. {@code radius}, {@code offsetY}, {@code sizeX} and {@code sizeY} are kept unscaled;
     * where a size is used it is multiplied by the parent's current scale ({@link #parentScale()}), so the part
     * follows the parent's {@code SCALE} attribute without being rebuilt. Today only the size is used.
     */
    public PartEntity(EntityType<?> type, Entity parent,String name, float radius, float angleYaw, float offsetY, float sizeX,
                               float sizeY, float damageMultiplier) {
        super(type, parent.level());
        this.setParent(parent);
        this.setScaleX(sizeX);
        this.setScaleY(sizeY);
        this.radius = radius;
        this.angleYaw = (angleYaw + 90.0F) * ((float) Math.PI / 180.0F);
        this.offsetY = offsetY;
        this.name = name;
        this.damageMultiplier = damageMultiplier;
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return EntityDimensions.scalable(getScaleX(), getScaleY()).scale(parentScale());
    }

    /** The parent's {@link LivingEntity#getScale()} (its {@code SCALE} attribute), or 1 when there is no living parent. */
    protected float parentScale() {
        return getParent() instanceof LivingEntity living ? living.getScale() : 1F;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(PARENT_ID, NO_PARENT);
        builder.define(SCALE_WIDTH, 0.5F);
        builder.define(SCALE_HEIGHT, 0.5F);
        builder.define(PART_YAW, 0F);
    }

    private float getScaleX() {
        return this.entityData.get(SCALE_WIDTH);
    }

    private void setScaleX(float scale) {
        this.entityData.set(SCALE_WIDTH, scale);
    }

    private float getScaleY() {
        return this.entityData.get(SCALE_HEIGHT);
    }

    private void setScaleY(float scale) {
        this.entityData.set(SCALE_HEIGHT, scale);
    }

    public float getPartYaw() {
        return this.entityData.get(PART_YAW);
    }

    private void setPartYaw(float yaw) {
        this.entityData.set(PART_YAW, yaw % 360);
    }
    public String getPartName(){
        if(name != null){
            return this.name;
        } else return "body";
    }

    /**
     * Only takes a part that nobody owns out of the world, after {@value #ORPHAN_TICKS} ticks. It does not call
     * vanilla's tick, in which water, fire, the void and portals act on an entity.
     */
    @Override
    public void tick() {
        if (this.level().isClientSide()) {
            return;
        }
        if (this.isOwned()) {
            this.ticksWithNoOwner = 0;
        } else if (++this.ticksWithNoOwner > ORPHAN_TICKS) {
            this.discard();
        }
    }

    /** Whether the parent is in the world and knows this part. The server's only. */
    protected boolean isOwned() {
        return this.getParent() != null;
    }

    protected boolean isSlowFollow(){
        return false;
    }
    /** Source: net.minecraft.world.entity.ai.control.MoveControl#rotlerp */
    protected float limitAngle(float sourceAngle, float targetAngle, float maximumChange) {
        float f = Mth.wrapDegrees(targetAngle - sourceAngle);
        if (f > maximumChange) {
            f = maximumChange;
        }

        if (f < -maximumChange) {
            f = -maximumChange;
        }

        float f1 = sourceAngle + f;
        if (f1 < 0.0F) {
            f1 += 360.0F;
        } else if (f1 > 360.0F) {
            f1 -= 360.0F;
        }

        return f1;
    }

    // The parent.

    /** Returns the entity that this part belongs to, on both sides; null when it is not in the world. */
    public @Nullable Entity getParent() {
        if (this.parent == null || this.parent.isRemoved()) {
            this.parent = this.level().getEntity(this.entityData.get(PARENT_ID));
        }
        return this.parent;
    }

    /** Sets the entity that this part belongs to. */
    public void setParent(Entity entity) {
        this.parent = entity;
        this.entityData.set(PARENT_ID, entity.getId());
    }

    /** Returns the parent's name, so that a look at any place of the animal names the animal. */
    @Override
    public Component getName() {
        Entity owner = this.getParent();
        return owner == null ? super.getName() : owner.getName();
    }

    @Override
    public boolean is(@NotNull Entity entity) {
        return this == entity || this.getParent() == entity;
    }

    /** A part rides with its parent: a projectile of a shooter in the same boat passes both. */
    @Override
    public @NotNull Entity getRootVehicle() {
        Entity owner = this.getParent();
        return owner == null ? super.getRootVehicle() : owner.getRootVehicle();
    }

    /**
     * Tells a client the place of now. Vanilla tells the place of the last position packet, and the server sends none
     * for a part.
     */
    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket(ServerEntity serverEntity) {
        return new ClientboundAddEntityPacket(this.getId(), this.getUUID(), this.getX(), this.getY(), this.getZ(),
                this.getXRot(), this.getYRot(), this.getType(), 0, Vec3.ZERO, this.getYHeadRot());
    }

    /** A part has no model, so no frame spends time on it. F3 + B shows the box of the parent alone. */
    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return false;
    }

    // Hits and clicks: the parent takes them.

    /** The crosshair finds a part while it finds its parent. */
    @Override
    public boolean isPickable() {
        Entity owner = this.getParent();
        return owner != null && owner.isPickable();
    }

    /** A projectile meets a part while it meets its parent: not the falling body of a dead one. */
    @Override
    public boolean canBeHitByProjectile() {
        Entity owner = this.getParent();
        return !this.isRemoved() && owner != null && owner.canBeHitByProjectile();
    }

    @Override
    public @Nullable ItemStack getPickResult() {
        Entity owner = this.getParent();
        return owner == null ? null : owner.getPickResult();
    }

    /**
     * Passes the whole click to the parent. Vanilla asks an item what it does to an entity only for a living one
     * ({@code Player.interactOn}), so the parent alone would not do: the syringe, the Debug Stick and a name tag
     * would do nothing.
     */
    @Override
    public @NotNull InteractionResult interact(@NotNull Player player, @NotNull InteractionHand hand,
                                               @NotNull Vec3 location) {
        Entity owner = this.getParent();
        if (owner == null) {
            return InteractionResult.PASS;
        }
        // A click is told from the feet of the entity.
        Vec3 fromParent = location.add(this.position()).subtract(owner.position());
        return player.interactOn(owner, hand, fromParent);
    }

    /**
     * Passes a player's melee hit to the parent as a hit of its own, so it keeps its critical hit, its knockback and
     * the enchantments of its weapon. Then there is nothing left to do at this part.
     *
     * <p>A spear meets the parent and its parts together. Its charge counts once, and a dinosaur
     * counts its stab once too.
     */
    @Override
    public boolean skipAttackInteraction(@NotNull Entity source) {
        if (!(source instanceof Player player) || !(this.getParent() instanceof LivingEntity owner)) {
            return super.skipAttackInteraction(source);
        }
        KineticWeapon lance = player.getUseItem().get(DataComponents.KINETIC_WEAPON);
        if (player.isUsingItem() && lance != null) {
            charge(player, owner, lance);
            return true;
        }
        PiercingWeapon spear = player.getWeaponItem().get(DataComponents.PIERCING_WEAPON);
        if (spear == null) {
            player.attack(owner);
        } else if (stab(player, owner, spear)) {
            spear.makeHitSound(player);
        }
        return true;
    }

    /**
     * The speed of the parent. Vanilla measures the charge of a spear by it before it stabs, so a
     * spear that a standing player holds against a running animal hurts it.
     */
    @Override
    public Vec3 getKnownSpeed() {
        Entity owner = this.getParent();
        return owner == null ? super.getKnownSpeed() : owner.getKnownSpeed();
    }

    /** The stab of {@code PiercingWeapon.attack}. */
    private static boolean stab(Player player, LivingEntity target, PiercingWeapon spear) {
        float damage = (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE);
        return player.stabAttack(EquipmentSlot.MAINHAND, target, damage, true, spear.dealsKnockback(), spear.dismounts());
    }

    /**
     * The charge of {@code KineticWeapon.damageEntities}, at the parent. At a part vanilla does the
     * damage without the push and the wear, and it does not tell the part how strong the charge is,
     * so this works that out again from the same values.
     */
    private static void charge(Player player, LivingEntity target, KineticWeapon spear) {
        if (player.wasRecentlyStabbed(target, spear.contactCooldownTicks())) {
            return;
        }
        player.rememberStabbedEntity(target);
        int ticks = player.getTicksUsingItem() - spear.delayTicks();
        Vec3 look = player.getLookAngle();
        double speed = look.dot(KineticWeapon.getMotion(player));
        double relativeSpeed = Math.max(0, speed - look.dot(KineticWeapon.getMotion(target)));
        Predicate<KineticWeapon.Condition> isMet =
                condition -> condition.test(ticks, speed, relativeSpeed, 1);
        boolean isStabbed = player.stabAttack(player.getUsedItemHand().asEquipmentSlot(), target,
                (float) player.getAttributeBaseValue(Attributes.ATTACK_DAMAGE)
                        + Mth.floor(relativeSpeed * spear.damageMultiplier()),
                spear.damageConditions().filter(isMet).isPresent(),
                spear.knockbackConditions().filter(isMet).isPresent(),
                spear.dismountConditions().filter(isMet).isPresent());
        if (isStabbed) {
            player.level().broadcastEntityEvent(player, SPEAR_HIT_EVENT);
            if (player instanceof ServerPlayer stabber) {
                CriteriaTriggers.SPEAR_MOBS_TRIGGER.trigger(stabber,
                        stabber.stabbedEntities(LivingEntity.class::isInstance));
            }
        }
    }

    /** Passes the damage, scaled by this part's multiplier, to the parent with the real source (ruling P41). */
    @Override
    public boolean hurtServer(@NotNull ServerLevel level, @NotNull DamageSource source, float damage) {
        Entity owner = this.getParent();
        return owner != null && owner.hurtServer(level, source, damage * this.damageMultiplier);
    }

    // What acts on the body acts on the parent alone.

    /** Nothing pushes a part; its parent takes each push itself. */
    @Override
    public void push(double x, double y, double z) {
    }

    /** The blast finds the parent: with each part it would count more than once. */
    @Override
    public boolean ignoreExplosion(@NotNull Explosion explosion) {
        return true;
    }

    /** The bolt finds the parent. */
    @Override
    public void thunderHit(@NotNull ServerLevel level, @NotNull LightningBolt lightningBolt) {
    }

    /** Only the feet of the parent press a plate or a tripwire. */
    @Override
    public boolean isIgnoringBlockTriggers() {
        return true;
    }

    @Override
    public @NotNull PushReaction getPistonPushReaction() {
        return PushReaction.IGNORE;
    }

    /** A part never moves away from its parent, also not when it grows. */
    @Override
    public boolean fudgePositionAfterSizeChange(@NotNull EntityDimensions previousDimensions) {
        return false;
    }

    // TODO(BUG): the logic looks inverted - it reports "continue persisting" when the part is
    // already removed and bases the no-parent case on isRemoved() too.
    public boolean shouldContinuePersisting() {
        if(this.getParent() != null) {
            return getParent().isAlive() || this.isRemoved();
        } else return this.isRemoved();
    }

}
