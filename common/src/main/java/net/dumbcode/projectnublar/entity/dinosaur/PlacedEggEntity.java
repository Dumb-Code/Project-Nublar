package net.dumbcode.projectnublar.entity.dinosaur;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.EggHatch;
import net.dumbcode.projectnublar.api.dinosaur.EggOpening;
import net.dumbcode.projectnublar.api.dinosaur.EggOrigin;
import net.dumbcode.projectnublar.api.dinosaur.EggTimeline;
import net.dumbcode.projectnublar.api.dinosaur.EggVisual;
import net.dumbcode.projectnublar.api.dinosaur.EggVisual.EggLook;
import net.dumbcode.projectnublar.api.dinosaur.HatchLedger;
import net.dumbcode.projectnublar.api.dinosaur.HatchTrace;
import net.dumbcode.projectnublar.api.dinosaur.HatchTraceSink;
import net.dumbcode.projectnublar.api.dinosaur.HiddenColours;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.dumbcode.projectnublar.registry.ParticleInit;
import net.dumbcode.projectnublar.time.ClientClock;
import net.dumbcode.projectnublar.util.SaveVersion;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

/**
 * One pushable lab egg. Game-thread only. The server owns the genome and rolls once, when the egg
 * is placed, whether it hatches: a losing egg lies still for good. Clients need only the species,
 * the two clock readings, the outcome of the roll, whether the shell has a stamp and the broken
 * flag of an old save.
 */
public final class PlacedEggEntity extends Entity {
    private static final EntityDataAccessor<String> SPECIES =
            SynchedEntityData.defineId(PlacedEggEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Long> START =
            SynchedEntityData.defineId(PlacedEggEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> HATCH =
            SynchedEntityData.defineId(PlacedEggEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Boolean> BROKEN =
            SynchedEntityData.defineId(PlacedEggEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Byte> OUTCOME =
            SynchedEntityData.defineId(PlacedEggEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> PLAIN_SHELL =
            SynchedEntityData.defineId(PlacedEggEntity.class, EntityDataSerializers.BOOLEAN);

    private static final String EGG_KEY = "egg";
    private static final String START_KEY = "start_game_time";
    private static final String HATCH_KEY = "hatch_game_time";
    private static final String BROKEN_KEY = "broken";
    private static final String OUTCOME_KEY = "outcome";
    private static final String PLACED_BY_KEY = "placed_by";
    private static final int TICKS_PER_SECOND = 20;
    private static final int RETRY_TICKS = 100;
    private static final float NORTH_YAW = 180.0F;
    private static final int NO_ROOM_RADIUS_BLOCKS = 8;
    private static final float TAP_VOLUME = 0.25F;
    private static final float EGG_VOLUME = 0.7F;
    private static final float MIN_PITCH = 0.9F;
    private static final float PITCH_RANGE = 0.2F;
    private static final int ROCK_CHIPS = 3;
    private static final int BURST_CHIPS = 12;
    private static final double SHELL_SPREAD_BLOCKS = 0.1;
    private static final double SHELL_SPEED = 0.05;

    private final Logger log;
    private final HatchTraceSink traceSink;
    private final InterpolationHandler interpolation = new InterpolationHandler(this);
    private ItemStack egg = ItemStack.EMPTY;
    private @Nullable UUID placerId;
    private long retryAt;
    private boolean transitioning;
    private boolean hatched;

    private @Nullable EntityType<?> speciesType;
    private int boxGeneration;
    private @Nullable EggLook lastLook;
    private ItemStack lastStack = ItemStack.EMPTY;

    /** Constructs an empty entity for the entity factory. Placement or loading supplies the egg. */
    public PlacedEggEntity(EntityType<? extends PlacedEggEntity> type, Level level, Logger log) {
        this(type, level, log, HatchTraceSink.LOG);
    }

    /** Constructs an empty egg with its own destination for successful hatch traces. */
    public PlacedEggEntity(
            EntityType<? extends PlacedEggEntity> type,
            Level level,
            Logger log,
            HatchTraceSink traceSink) {
        super(type, level);
        this.log = Objects.requireNonNull(log, "log");
        this.traceSink = Objects.requireNonNull(traceSink, "traceSink");
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(SPECIES, "");
        builder.define(START, 0L);
        builder.define(HATCH, 0L);
        builder.define(BROKEN, false);
        builder.define(OUTCOME, Outcome.UNDECIDED.id());
        builder.define(PLAIN_SHELL, false);
    }

    /** Places one copy with a fresh identity. Only the caller consumes the held item on success. */
    public static Optional<PlacedEggEntity> place(ServerLevel level, Vec3 pos, ItemStack egg) {
        return place(level, pos, egg, UUID.randomUUID());
    }

    /** Places one copy with the supplied identity, or returns empty on invalid data or refusal. */
    public static Optional<PlacedEggEntity> place(
            ServerLevel level, Vec3 pos, ItemStack egg, UUID eggId) {
        return place(level, pos, egg, eggId, NORTH_YAW, null);
    }

    /**
     * Places one copy with the supplied identity and rolls at once whether it hatches. A losing egg
     * counts on its drive here. Only the caller consumes the held item.
     *
     * @param level the level of the egg
     * @param pos the bottom centre of the egg
     * @param egg the stack to copy
     * @param eggId the entity id of the placed egg
     * @param yaw the Minecraft yaw, in degrees, that the first gap faces
     * @param placerId the id of the player who places the egg, which the egg saves; null for none
     * @return the egg, or empty on invalid data or refusal
     */
    public static Optional<PlacedEggEntity> place(
            ServerLevel level,
            Vec3 pos,
            ItemStack egg,
            UUID eggId,
            float yaw,
            @Nullable UUID placerId) {
        Objects.requireNonNull(eggId, "eggId");
        PlacedEggEntity placed =
                EntityInit.PLACED_EGG.get().create(level, EntitySpawnReason.SPAWN_ITEM_USE);
        if (placed == null || !placed.setEgg(egg)) {
            return Optional.empty();
        }
        placed.setUUID(eggId);
        placed.snapTo(pos, yaw, 0);
        placed.placerId = placerId;
        if (!level.noCollision(placed)) {
            return Optional.empty();
        }
        long start = level.getGameTime();
        placed.entityData.set(START, start);
        placed.entityData.set(HATCH, start + hatchTicks());
        if (!level.addFreshEntity(placed)) {
            return Optional.empty();
        }
        // Only an egg in the world rolls: a refused add must not count on the drive.
        if (!placed.isRemoved() && placed.level() == level) {
            placed.decideOutcome(level);
            // The first rock starts at placement. The first entity tick may be a tick later.
            if (placed.outcome() == Outcome.WILL_HATCH) {
                placed.playRockEffects(level, start, placed.getHatchGameTime(), start);
            }
        }
        return Optional.of(placed);
    }

    /**
     * Rolls once whether this egg hatches. With no record of its species it stays undecided. The
     * roll follows from the id, so an old save gets the result that its hatch would have had.
     */
    private void decideOutcome(ServerLevel level) {
        if (outcome() != Outcome.UNDECIDED) {
            return;
        }
        SpeciesData species = SpeciesRegistry.records().get(speciesType);
        if (species == null) {
            return;
        }
        if (EggHatch.isSure(egg)
                || EggHatch.hatches(getUUID(), EggHatch.rate(species, EggOrigin.LAB))) {
            setOutcome(Outcome.WILL_HATCH);
            return;
        }
        setOutcome(Outcome.NEVER);
        try {
            HatchLedger.recordFailedEgg(level, egg.get(DataComponentInit.DINO_DATA.get()));
        } catch (ArithmeticException overflow) {
            log.error("Cannot count failed egg {} on its drive", getUUID(), overflow);
        }
    }

    private void setOutcome(Outcome outcome) {
        entityData.set(OUTCOME, outcome.id());
    }

    private static long hatchTicks() {
        return (long) NublarConfig.hatchSeconds() * TICKS_PER_SECOND;
    }

    private static ItemStack copyEgg(ItemStack original) {
        ItemStack copy = original.copyWithCount(1);
        // ItemStack.copy shares component values. DinoData is mutable, even on an invalid egg.
        DinoData genome = copy.get(DataComponentInit.DINO_DATA.get());
        if (genome != null) {
            copy.set(DataComponentInit.DINO_DATA.get(), genome.copy());
        }
        return copy;
    }

    private boolean setEgg(ItemStack stack) {
        egg = copyEgg(stack);
        entityData.set(PLAIN_SHELL, EggVisual.hasPlainShell(egg));
        DinoData genome = EggHatch.validGenome(egg).orElse(null);
        String id = genome == null ? "" : EntityType.getKey(genome.getBaseDino()).toString();
        entityData.set(SPECIES, id);
        return genome != null;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
        super.onSyncedDataUpdated(accessor);
        if (SPECIES.equals(accessor)) {
            String species = getSpeciesId();
            Identifier id = species.isEmpty() ? null : Identifier.tryParse(species);
            speciesType = id == null ? null : BuiltInRegistries.ENTITY_TYPE.getValue(id);
            // Both setEgg and the spawn packet arrive here. Placement checks the box next.
            refreshEggBox();
        }
    }

    /** Returns the shell scale for a server placement or print, including an unknown species. */
    public static float serverEggScale(@Nullable EntityType<?> type) {
        return eggAppearance(type, false).eggScale();
    }

    static SpeciesData.EggAppearance eggAppearance(@Nullable EntityType<?> type, boolean client) {
        if (type == null) {
            return SpeciesData.Look.NONE;
        }
        if (client) {
            SpeciesProjection projection = Dinosaur.speciesProjection(type);
            return projection == null ? SpeciesData.Look.NONE : projection;
        }
        SpeciesData data = SpeciesRegistry.records().get(type);
        return data == null ? SpeciesData.Look.NONE : data.look();
    }

    /** Returns the scale of the whole placed item, including its stamp and cracks. */
    public float eggScale() {
        return eggAppearance(speciesType, level().isClientSide()).eggScale();
    }

    private int speciesGeneration() {
        return level().isClientSide()
                ? SpeciesRegistry.projectionGeneration()
                : SpeciesRegistry.generation();
    }

    private void refreshEggBox() {
        boxGeneration = speciesGeneration();
        refreshDimensions();
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        EntityDimensions base = super.getDimensions(pose);
        if (speciesType == null) {
            return base;
        }
        var look = eggAppearance(speciesType, level().isClientSide());
        return EggOpening.hitBox(look.resolvedEggModel(), look.eggScale(), base);
    }

    /** Returns the base entity type id, or the empty string for an inert egg. */
    public String getSpeciesId() {
        return entityData.get(SPECIES);
    }

    /** Returns the game tick when the egg was placed. */
    public long getStartGameTime() {
        return entityData.get(START);
    }

    /** Returns the original deadline, including during a retry wait. */
    public long getHatchGameTime() {
        return entityData.get(HATCH);
    }

    /** Returns whether this is the broken shell of an old save. No new egg breaks by its roll. */
    public boolean isBroken() {
        return entityData.get(BROKEN);
    }

    /** Returns what the hatch roll of this egg said, on both sides. */
    public Outcome outcome() {
        return Outcome.byId(entityData.get(OUTCOME));
    }

    /** Returns whether the shell has no printer stamp, on both sides. */
    public boolean hasPlainShell() {
        return entityData.get(PLAIN_SHELL);
    }

    /**
     * Returns the id of the player who placed this egg, on the server. Null for an egg with no such
     * player: one that a machine or a command placed, or one saved before the egg stored it.
     */
    public @Nullable UUID getPlacerId() {
        return placerId;
    }

    /** Returns a separate copy of the server stack and its genome. */
    public ItemStack getEgg() {
        return copyEgg(egg);
    }

    @Override
    public ItemStack getPickResult() {
        return getEgg();
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        SaveVersion.write(out);
        if (!egg.isEmpty()) {
            out.store(EGG_KEY, ItemStack.CODEC, egg);
        }
        out.putLong(START_KEY, getStartGameTime());
        out.putLong(HATCH_KEY, getHatchGameTime());
        out.putBoolean(BROKEN_KEY, isBroken());
        out.store(OUTCOME_KEY, Outcome.CODEC, outcome());
        out.storeNullable(PLACED_BY_KEY, UUIDUtil.CODEC, placerId);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        SaveVersion.read(in);
        if (!setEgg(in.read(EGG_KEY, ItemStack.CODEC).orElse(ItemStack.EMPTY))) {
            log.warn(
                    "Placed egg {} at {} has no valid genome and cannot hatch",
                    getUUID(),
                    position());
        }
        long now = level().getGameTime();
        long duration = hatchTicks();
        Optional<Long> savedHatch = in.getLong(HATCH_KEY);
        long hatch = savedHatch.orElse(now + duration);
        long start = savedHatch.isEmpty() ? now : in.getLongOr(START_KEY, hatch - duration);
        entityData.set(START, start);
        entityData.set(HATCH, hatch);
        boolean broken = in.getBooleanOr(BROKEN_KEY, false);
        entityData.set(BROKEN, broken);
        // A broken shell lost its roll before the outcome was saved, and its drive has the count.
        setOutcome(
                broken
                        ? Outcome.NEVER
                        : in.read(OUTCOME_KEY, Outcome.CODEC).orElse(Outcome.UNDECIDED));
        placerId = in.read(PLACED_BY_KEY, UUIDUtil.CODEC).orElse(null);
        retryAt = 0;
    }

    @Override
    public boolean isPushable() {
        return true;
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    /** As for a dinosaur: an egg does not vanish before the hatchling beside it. */
    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        double limit = CullingMemory.drawDistance(getBoundingBox().getSize(), getViewScale());
        return distance < limit * limit;
    }

    @Override
    protected MovementEmission getMovementEmission() {
        return MovementEmission.NONE;
    }

    @Override
    protected double getDefaultGravity() {
        return 0.04;
    }

    @Override
    public InterpolationHandler getInterpolation() {
        return interpolation;
    }

    @Override
    public void tick() {
        Level before = level();
        super.tick();
        if (isRemoved() || level() != before) {
            return;
        }
        // A species reload can change the shell without changing the egg's species id.
        if (speciesType != null && boxGeneration != speciesGeneration()) {
            refreshEggBox();
        }
        if (before.isClientSide()) {
            interpolation.interpolate();
            return;
        }
        if (!(before instanceof ServerLevel level)) {
            return;
        }
        moveEgg(level);
        if (isRemoved() || level() != level || speciesType == null) {
            return;
        }
        // An egg of an old save, or one placed while the record of its species was missing.
        decideOutcome(level);
        if (outcome() == Outcome.NEVER) {
            return;
        }
        long now = level.getGameTime();
        long hatch = getHatchGameTime();
        if (now >= hatch && now >= retryAt) {
            completeHatchNow();
            if (isRemoved() || level() != level) {
                return;
            }
        }
        long start = getStartGameTime();
        if (outcome() == Outcome.WILL_HATCH && now > start) {
            playRockEffects(level, start, hatch, now);
        }
    }

    private void playRockEffects(ServerLevel level, long start, long hatch, long now) {
        int stage = EggTimeline.stage(start, hatch, now);
        if (stage > EggTimeline.stage(start, hatch, now - 1)) {
            playEggSound(level, SoundEvents.SNIFFER_EGG_CRACK, EGG_VOLUME);
        }
        if (EggTimeline.rockStarts(start, hatch, now)) {
            playEggSound(level, SoundEvents.TURTLE_EGG_CRACK, TAP_VOLUME);
            if (stage == EggTimeline.STAGES - 1) {
                sendShellBits(level, ROCK_CHIPS);
            }
        }
    }

    private void playEggSound(ServerLevel level, SoundEvent sound, float volume) {
        float pitch = MIN_PITCH + getRandom().nextFloat() * PITCH_RANGE;
        level.playSound(null, getX(), getY(), getZ(), sound, SoundSource.BLOCKS, volume, pitch);
    }

    private void playBreakEffects(ServerLevel level) {
        playEggSound(level, SoundEvents.TURTLE_EGG_BREAK, EGG_VOLUME);
        sendShellBits(level, BURST_CHIPS);
    }

    /** Both the printer and a placed egg use the shell from the server's species record. */
    public static ItemParticleOption shellBits(@Nullable EntityType<?> type) {
        ItemStack shell = EggVisual.shellStack(eggAppearance(type, false));
        return new ItemParticleOption(
                ParticleInit.EGG_SHELL_BIT.get(), ItemStackTemplate.fromNonEmptyStack(shell));
    }

    private void sendShellBits(ServerLevel level, int count) {
        level.sendParticles(
                shellBits(speciesType),
                getX(),
                getY(0.5),
                getZ(),
                count,
                SHELL_SPREAD_BLOCKS,
                SHELL_SPREAD_BLOCKS,
                SHELL_SPREAD_BLOCKS,
                SHELL_SPEED);
    }

    private void moveEgg(ServerLevel level) {
        applyGravity();
        move(MoverType.SELF, getDeltaMovement());
        applyEffectsFromBlocks();
        float drag = getAirDrag();
        float friction = drag;
        if (onGround()) {
            friction *=
                    level.getBlockState(getBlockPosBelowThatAffectsMyMovement())
                            .getBlock()
                            .getFriction();
        }
        Vec3 motion = getDeltaMovement().multiply(friction, drag, friction);
        if (onGround() && motion.y < 0) {
            motion = motion.multiply(1, -0.5, 1);
        }
        setDeltaMovement(motion);
    }

    // A spawn callback can hit the egg or try another hatch before addFreshEntity returns.
    private boolean beginTransition(Action action) {
        if (isRemoved() || hatched || transitioning) {
            return false;
        }
        if (action != Action.PICK_UP && (isBroken() || speciesType == null)) {
            return false;
        }
        if (action == Action.HATCH && outcome() == Outcome.NEVER) {
            return false;
        }
        transitioning = true;
        return true;
    }

    /** Tries the normal hatch immediately, bypassing only the clock and the retry delay. */
    public HatchResult completeHatchNow() {
        if (!(level() instanceof ServerLevel level) || !beginTransition(Action.HATCH)) {
            return HatchResult.IGNORED;
        }
        try {
            return hatch(level);
        } finally {
            transitioning = false;
        }
    }

    private HatchResult hatch(ServerLevel level) {
        DinoData genome = egg.get(DataComponentInit.DINO_DATA.get());
        EntityType<?> type = genome.getBaseDino();
        // SpeciesRegistry.get supplies a fallback. The egg must wait for its own record.
        SpeciesData species = SpeciesRegistry.records().get(type);
        if (species == null) {
            retryAt = level.getGameTime() + RETRY_TICKS;
            log.warn("Egg {} waiting for missing species {}", getUUID(), getSpeciesId());
            return HatchResult.IGNORED;
        }

        decideOutcome(level);
        if (outcome() == Outcome.NEVER) {
            return HatchResult.FAILED;
        }
        // The outcome is final, so the roll here only makes the clone.
        EggHatch.Result result = EggHatch.roll(genome, species, getUUID(), EggOrigin.LAB, true);
        if (!(type.create(level, EntitySpawnReason.BREEDING) instanceof Dinosaur baby)) {
            return retry(level);
        }
        baby.setUUID(result.babyId());
        baby.snapTo(position(), getYRot(), 0);
        baby.prepareHatchling(result.rolled());
        LabHatchling.onHatch(baby);
        RaisedToAdult.onHatch(baby, placerId);
        baby.setHiddenColours(
                HiddenColours.of(egg).without(result.rolled().variation().layerColours().keySet()));
        // Room for its neck and its head too, not only for the box by which it walks.
        if (!level.noCollision(baby, baby.bodyBoxInWorld()) || !level.addFreshEntity(baby)) {
            return retry(level);
        }
        discard();
        hatched = true;
        try {
            HatchLedger.recordHatch(level, baby.getDinoData());
        } catch (ArithmeticException overflow) {
            log.error("Cannot count hatched dinosaur {} on its drive", baby.getUUID(), overflow);
        }
        EggShellEntity.open(level, this, baby);
        HatchTrace.emit(
                traceSink,
                () ->
                        HatchTrace.from(
                                EntityType.getKey(baby.getType()),
                                getUUID(),
                                genome,
                                baby.getUUID(),
                                baby.getDinoData()));
        playEggSound(level, SoundEvents.SNIFFER_EGG_CRACK, EGG_VOLUME);
        playEggSound(level, SoundEvents.SNIFFER_EGG_HATCH, EGG_VOLUME);
        sendShellBits(level, BURST_CHIPS);
        return HatchResult.HATCHED;
    }

    private HatchResult retry(ServerLevel level) {
        retryAt = level.getGameTime() + RETRY_TICKS;
        Component message = Component.translatable("message.projectnublar.egg.no_room");
        for (ServerPlayer player : noRoomRecipients(level, position())) {
            player.sendOverlayMessage(message);
        }
        return HatchResult.NO_ROOM;
    }

    /** Returns a snapshot of players in this level at most eight blocks from the egg. */
    public static List<ServerPlayer> noRoomRecipients(ServerLevel level, Vec3 pos) {
        Objects.requireNonNull(pos, "pos");
        int radiusSquared = NO_ROOM_RADIUS_BLOCKS * NO_ROOM_RADIUS_BLOCKS;
        return List.copyOf(level.getPlayers(player -> player.distanceToSqr(pos) <= radiusSquared));
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        Action action;
        if (source.is(DamageTypeTags.IS_EXPLOSION)) {
            action = Action.DESTROY;
        } else if (source.getDirectEntity() instanceof Player) {
            action = Action.PICK_UP;
        } else if (source.getEntity() instanceof Mob) {
            action = Action.DESTROY;
        } else {
            return false;
        }
        if (level != level() || !beginTransition(action)) {
            return false;
        }
        try {
            if (action == Action.PICK_UP && !egg.isEmpty()) {
                ItemStack drop = pickedUpEgg();
                if (!level.addFreshEntity(new ItemEntity(level, getX(), getY(), getZ(), drop))) {
                    return false;
                }
            }
            discard();
            if (action == Action.DESTROY) {
                playBreakEffects(level);
            }
            return true;
        } finally {
            transitioning = false;
        }
    }

    /** The item that a player's hit gives. A winner keeps its luck when it is placed again. */
    private ItemStack pickedUpEgg() {
        return switch (outcome()) {
            case NEVER -> new ItemStack(ItemInit.CRACKED_ARTIFICIAL_EGG.get());
            case WILL_HATCH -> {
                ItemStack winner = getEgg();
                winner.set(DataComponentInit.SURE_HATCH.get(), true);
                yield winner;
            }
            case UNDECIDED -> getEgg();
        };
    }

    /** Returns the read-only rendering stack. Its identity is stable until the look changes. */
    public ItemStack lookStack() {
        var look = eggAppearance(speciesType, true);
        Identifier model = look.resolvedEggModel();
        int tint = look.eggTint();
        boolean printed = !hasPlainShell();
        boolean broken = isBroken();
        int stage =
                outcome() == Outcome.WILL_HATCH
                        ? EggTimeline.stage(
                                getStartGameTime(),
                                getHatchGameTime(),
                                ClientClock.ticks(level(), 0))
                        : 0;
        if (lastLook == null
                || !lastLook.eggModel().equals(model)
                || lastLook.tintRgb() != tint
                || lastLook.printed() != printed
                || lastLook.crackStage() != stage
                || lastLook.broken() != broken) {
            lastLook = new EggLook(model, tint, printed, stage, broken);
            lastStack = EggVisual.stack(lastLook);
        }
        return lastStack;
    }

    /** Returns the interpolated shell angle in degrees. Only an egg that will hatch rocks. */
    public float rockDegrees(float partialTick) {
        if (outcome() != Outcome.WILL_HATCH) {
            return 0;
        }
        double now = ClientClock.now(level(), partialTick);
        return EggTimeline.rockDegrees(
                getStartGameTime(), getHatchGameTime(), (long) now, ClientClock.part(now));
    }

    private enum Action {
        HATCH,
        PICK_UP,
        DESTROY
    }

    /**
     * What the one hatch roll of an egg said. The id goes to the clients and the name into the
     * save: both are fixed.
     */
    public enum Outcome implements StringRepresentable {
        /**
         * No roll yet: the record of the species is missing, or the save is older than the roll.
         */
        UNDECIDED(0),
        /** The egg rocks, cracks and hatches. */
        WILL_HATCH(1),
        /** The egg lost its roll. It lies still for good. */
        NEVER(2);

        /** The saved form: the lower-case name. */
        public static final EnumCodec<Outcome> CODEC =
                StringRepresentable.fromEnum(Outcome::values);

        private static final Outcome[] outcomes = values();

        private final byte id;
        private final String serializedName = name().toLowerCase(Locale.ROOT);

        Outcome(int id) {
            this.id = (byte) id;
        }

        private byte id() {
            return id;
        }

        private static Outcome byId(byte id) {
            for (Outcome outcome : outcomes) {
                if (outcome.id == id) {
                    return outcome;
                }
            }
            return UNDECIDED;
        }

        @Override
        public String getSerializedName() {
            return serializedName;
        }
    }

    /** Result of an attempt to finish an egg on the server. */
    public enum HatchResult {
        /** The baby was added and the egg removed. */
        HATCHED,
        /** The roll of an egg that was still undecided failed. The egg lies still from now on. */
        FAILED,
        /** The baby could not be placed. The egg remains for another attempt. */
        NO_ROOM,
        /** No roll or side effect was possible, as on an egg that lost its roll before. */
        IGNORED
    }
}
