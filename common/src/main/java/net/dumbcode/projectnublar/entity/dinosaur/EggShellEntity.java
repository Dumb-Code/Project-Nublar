package net.dumbcode.projectnublar.entity.dinosaur;

import java.util.List;
import java.util.Objects;
import net.dumbcode.projectnublar.api.dinosaur.EggModels;
import net.dumbcode.projectnublar.api.dinosaur.EggOpening;
import net.dumbcode.projectnublar.api.dinosaur.EggVisual;
import net.dumbcode.projectnublar.api.dinosaur.LyingEgg;
import net.dumbcode.projectnublar.api.dinosaur.LyingEggOpening;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.time.ClientClock;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

/**
 * A successful hatch's short-lived display. Game-thread only, with no genome or saved state. It
 * syncs how the egg opens, so a client that comes in the middle of the opening shows the same.
 */
public final class EggShellEntity extends Entity {
    private static final EntityDataAccessor<String> SPECIES =
            SynchedEntityData.defineId(EggShellEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Long> START =
            SynchedEntityData.defineId(EggShellEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> BABY_ID =
            SynchedEntityData.defineId(EggShellEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> PLAIN_SHELL =
            SynchedEntityData.defineId(EggShellEntity.class, EntityDataSerializers.BOOLEAN);

    /** The id of the way in which a lying egg opens, or {@link #UPRIGHT}. */
    private static final EntityDataAccessor<Byte> WAY =
            SynchedEntityData.defineId(EggShellEntity.class, EntityDataSerializers.BYTE);

    /** How far the lying egg has rolled about its long axis, in degrees. */
    private static final EntityDataAccessor<Float> ROLL =
            SynchedEntityData.defineId(EggShellEntity.class, EntityDataSerializers.FLOAT);

    private static final byte UPRIGHT = 0;

    private boolean linked;
    private @Nullable LyingEggOpening lying;
    private @Nullable EntityType<?> speciesType;
    private @Nullable SpeciesData.EggAppearance lastAppearance;
    private boolean lastPlain;
    private Identifier model = EggModels.NORMAL;
    private float eggScale = SpeciesData.Look.DEFAULT_EGG_SCALE;
    private ItemStack[] pieces = new ItemStack[0];

    /** Creates a stationary display for the entity factory. */
    public EggShellEntity(EntityType<? extends EggShellEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(SPECIES, "");
        builder.define(START, 0L);
        builder.define(BABY_ID, 0);
        builder.define(PLAIN_SHELL, false);
        builder.define(WAY, UPRIGHT);
        builder.define(ROLL, 0F);
    }

    /**
     * Starts the added baby's climb. A refused display never rolls back the completed hatch.
     *
     * @param level the level of the egg
     * @param egg the egg that hatched
     * @param baby its hatchling, at the place where it stands after the opening
     * @param lying how the lying egg opens, or null for an egg that stands
     */
    public static void open(
            ServerLevel level,
            PlacedEggEntity egg,
            Dinosaur baby,
            @Nullable LyingEggOpening lying) {
        Objects.requireNonNull(egg, "egg");
        long start = level.getGameTime();
        float yaw = baby.getYRot();
        baby.beginEggClimb(start, yaw, lying, egg.position());
        EggShellEntity shell =
                EntityInit.EGG_SHELL.get().create(level, EntitySpawnReason.TRIGGERED);
        if (shell == null) {
            return;
        }
        shell.snapTo(egg.position(), yaw, 0);
        shell.entityData.set(SPECIES, egg.getSpeciesId());
        shell.entityData.set(START, start);
        shell.entityData.set(BABY_ID, baby.getId());
        shell.entityData.set(PLAIN_SHELL, egg.hasPlainShell());
        if (lying != null) {
            shell.entityData.set(WAY, lying.way().id());
            shell.entityData.set(ROLL, lying.rollDegrees());
        }
        level.addFreshEntity(shell);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
        super.onSyncedDataUpdated(accessor);
        if (SPECIES.equals(accessor)) {
            Identifier id = Identifier.tryParse(entityData.get(SPECIES));
            speciesType = id == null ? null : BuiltInRegistries.ENTITY_TYPE.getValue(id);
        } else if (WAY.equals(accessor) || ROLL.equals(accessor)) {
            LyingEgg.Opening way = LyingEgg.Opening.byId(entityData.get(WAY));
            lying = way == null ? null : new LyingEggOpening(way, entityData.get(ROLL));
        }
    }

    @Override
    public void onSyncedDataUpdated(List<SynchedEntityData.DataValue<?>> changes) {
        super.onSyncedDataUpdated(changes);
        // The spawn packet already set the yaw. Link as soon as the baby id and time arrive.
        if (level().isClientSide()) {
            linkBaby();
        }
    }

    @Override
    public void tick() {
        // Like a vanilla display, this has no movement, portal or fluid tick.
        if (level().isClientSide()) {
            linkBaby();
        } else if (level().getGameTime() - entityData.get(START) >= EggOpening.LIFE_TICKS) {
            discard();
        }
    }

    private void linkBaby() {
        if (linked) {
            return;
        }
        long start = entityData.get(START);
        if (ClientClock.ticks(level(), 0) - start < EggOpening.OPEN_TICKS
                && level().getEntity(entityData.get(BABY_ID)) instanceof Dinosaur baby) {
            baby.beginEggClimb(start, getYRot(), lying, position());
            linked = true;
        }
    }

    @Override
    public void onRemoval(RemovalReason reason) {
        super.onRemoval(reason);
        if (linked && level().getEntity(entityData.get(BABY_ID)) instanceof Dinosaur baby) {
            baby.endEggClimb(entityData.get(START));
        }
    }

    /** Returns the turn in radians from model north (-Z) to a Minecraft yaw in degrees. */
    public static float modelTurn(float yaw) {
        return (float) Math.toRadians(180 - yaw);
    }

    /** Returns the game tick when the egg began to open, on both sides. */
    public long startGameTime() {
        return entityData.get(START);
    }

    /** Returns how the lying egg opens, on both sides, or null for an egg that stood. */
    public @Nullable LyingEggOpening lyingOpening() {
        return lying;
    }

    private void refreshPieces() {
        var look = PlacedEggEntity.eggAppearance(speciesType, level().isClientSide());
        boolean plain = entityData.get(PLAIN_SHELL);
        if (look == lastAppearance && plain == lastPlain) {
            return;
        }
        model = look.resolvedEggModel();
        eggScale = look.eggScale();
        pieces = new ItemStack[EggOpening.pieceCount(model)];
        for (int i = 0; i < pieces.length; i++) {
            pieces[i] = EggVisual.pieceStack(model, i, look.eggTint(), !plain);
        }
        lastAppearance = look;
        lastPlain = plain;
    }

    /** Returns the number of pieces in the client's current shell model. */
    public int pieceCount() {
        refreshPieces();
        return pieces.length;
    }

    /**
     * Returns a read-only render stack, reused until the species projection or the stamp changes.
     *
     * @throws IndexOutOfBoundsException if the piece is outside the current model
     */
    public ItemStack pieceStack(int piece) {
        refreshPieces();
        return pieces[Objects.checkIndex(piece, pieces.length)];
    }

    /**
     * Returns a piece's interpolated transform about the egg's base, facing the hatchling's way.
     *
     * @throws IndexOutOfBoundsException if the piece is outside the current model
     */
    public Matrix4f piecePose(int piece, float partialTick) {
        refreshPieces();
        Objects.checkIndex(piece, pieces.length);
        double now = ClientClock.now(level(), partialTick);
        float ticks = (float) Math.max(0, now - entityData.get(START));
        Matrix4f pose =
                lying == null
                        ? EggOpening.piecePose(model, piece, ticks, eggScale)
                        : lying.piecePose(model, piece, ticks, eggScale);
        return pose.rotateLocalY(modelTurn(getYRot()));
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return false;
    }

    @Override
    public void push(double x, double y, double z) {
        // Direct impulses bypass the ordinary isPushable check.
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public PushReaction getPistonPushReaction() {
        return PushReaction.IGNORE;
    }

    @Override
    public boolean isIgnoringBlockTriggers() {
        return true;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        // noSave blocks serialization. The chunk manager still needs to unload this entity.
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        // A loaded baby never resumes a previous opening.
    }
}
