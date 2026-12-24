package net.dumbcode.projectnublar.entity.dinosaur;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.dumbcode.projectnublar.api.dinosaur.CarcassRules;
import net.dumbcode.projectnublar.api.dinosaur.CloneVariation;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DinoDietData;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.PigmentLook;
import net.dumbcode.projectnublar.api.dinosaur.SkinSet;
import net.dumbcode.projectnublar.api.dinosaur.SkinSets;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.registry.DataSerializerInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.dumbcode.projectnublar.util.SaveVersion;
import net.minecraft.core.Holder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The body of a dead dinosaur (F2.1): it lies where the animal died, darkens in four steps and goes
 * after {@code needs.carcass_ticks}. It holds a pool of food in stages ({@link CarcassRules}). A
 * player takes one stage per use, as the meat of a loot table, and a meat eater one per bite. After
 * the last stage a grown animal leaves its bones, one per tick, and the carcass goes.
 *
 * <p>Only {@link #takeShare} changes the pool: no blow, arrow, fire or blast does. A carcass that
 * burns gives cooked meat from then on. The ages come from the game time, so nothing counts per
 * tick and nothing is sent while the carcass lies there.
 *
 * <p>Game-thread only. The server owns the values; a client reads the synced ones to draw it.
 */
public final class CarcassEntity extends Entity {
    private static final EntityDataAccessor<String> SPECIES =
            SynchedEntityData.defineId(CarcassEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<DinoData> GENOME =
            SynchedEntityData.defineId(CarcassEntity.class, DataSerializerInit.DINO_DATA);

    /** The UUID of the animal: the horns of a Triceratops with no pick come from it. */
    private static final EntityDataAccessor<Optional<UUID>> ANIMAL_ID =
            SynchedEntityData.defineId(CarcassEntity.class, DataSerializerInit.OPTIONAL_UUID);

    private static final EntityDataAccessor<Float> GROWTH_FRACTION =
            SynchedEntityData.defineId(CarcassEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> SIZE_RATIO =
            SynchedEntityData.defineId(CarcassEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> BOX_WIDTH =
            SynchedEntityData.defineId(CarcassEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> BOX_HEIGHT =
            SynchedEntityData.defineId(CarcassEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Long> DEATH_TIME =
            SynchedEntityData.defineId(CarcassEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Boolean> COOKED =
            SynchedEntityData.defineId(CarcassEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> POOL =
            SynchedEntityData.defineId(CarcassEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> START_POOL =
            SynchedEntityData.defineId(CarcassEntity.class, EntityDataSerializers.FLOAT);

    private static final String SPECIES_KEY = "species";
    private static final String GENOME_KEY = "genome";
    private static final String ANIMAL_ID_KEY = "animal";
    private static final String GROWTH_FRACTION_KEY = "growth_fraction";
    private static final String SIZE_RATIO_KEY = "size_ratio";
    private static final String BOX_WIDTH_KEY = "box_width";
    private static final String BOX_HEIGHT_KEY = "box_height";
    private static final String DEATH_TIME_KEY = "death_game_time";
    private static final String COOKED_KEY = "cooked";
    private static final String POOL_KEY = "pool";
    private static final String START_POOL_KEY = "start_pool";
    private static final String REMAINS_KEY = "remains";
    private static final String REMAINS_CURSOR_KEY = "remains_cursor";

    /** The ticks from one harvest of this carcass to the next. */
    private static final int USE_GAP_TICKS = 10;

    /** Vanilla's gravity of a living body, which the carcass was. */
    private static final double GRAVITY = 0.08;

    /** A carcass that lies still tests its ground each this many ticks, as a dropped item does. */
    private static final int REST_CHECK_TICKS = 4;

    /** The square of the speed below which a carcass on the ground lies still. */
    private static final double REST_SPEED_SQR = 1.0E-5;

    private final InterpolationHandler interpolation = new InterpolationHandler(this);

    /** The entity type of {@link #SPECIES}; null for an id that the game does not know. */
    private @Nullable EntityType<?> species;

    /** The bones that this carcass leaves, one stack each; null until its pool is empty. */
    private @Nullable List<ItemStack> remains;

    /** The first stack of {@link #remains} that has not dropped yet. */
    private int remainsCursor;

    /** The game time from which the next use harvests. Not saved: a load is longer than the gap. */
    private long nextUseTime = Long.MIN_VALUE;

    /** Client: the animal that the renderer draws ({@link #displayAnimal}). */
    private @Nullable Dinosaur displayAnimal;

    /** Client: the model that {@link #displayAnimal} drew when the renderer laid it down. */
    private @Nullable Identifier displayModel;

    private final RemainsRoller remainsRoller;

    /**
     * Constructs an empty carcass for the entity factory; {@link #spawnFrom} or a load fills it.
     *
     * @param type the entity type
     * @param level the level of the carcass
     * @param remainsRoller rolls the bones that the carcass leaves
     */
    public CarcassEntity(
            EntityType<? extends CarcassEntity> type, Level level, RemainsRoller remainsRoller) {
        super(type, level);
        this.remainsRoller = remainsRoller;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(SPECIES, "");
        builder.define(GENOME, new DinoData());
        builder.define(ANIMAL_ID, Optional.empty());
        builder.define(GROWTH_FRACTION, 0F);
        builder.define(SIZE_RATIO, 1F);
        builder.define(BOX_WIDTH, 0F);
        builder.define(BOX_HEIGHT, 0F);
        builder.define(DEATH_TIME, 0L);
        builder.define(COOKED, false);
        builder.define(POOL, 0F);
        builder.define(START_POOL, 0F);
    }

    /**
     * Server: puts the carcass of a dead animal into the world, at the animal's place and with the
     * yaw of its body, which is the one that a player sees. The caller removes the animal.
     *
     * @param dead the animal at the end of its death; on a client nothing happens
     */
    public static void spawnFrom(Dinosaur dead) {
        if (!(dead.level() instanceof ServerLevel level)) {
            return;
        }
        CarcassEntity carcass =
                EntityInit.CARCASS.get().create(level, EntitySpawnReason.CONVERSION);
        if (carcass == null) {
            return;
        }
        carcass.takeBody(dead);
        carcass.snapTo(dead.position(), dead.yBodyRot, 0);
        level.addFreshEntity(carcass);
    }

    private void takeBody(Dinosaur dead) {
        double fraction = dead.getGrowthFraction();
        float pool = CarcassRules.startPool(dead.getSpeciesData().stats().hunger(), fraction);
        this.entityData.set(SPECIES, EntityType.getKey(dead.getType()).toString());
        // The stored genome must never change in place (DataSerializerInit).
        this.entityData.set(GENOME, dead.getDinoData().copy());
        this.entityData.set(ANIMAL_ID, Optional.of(dead.getUUID()));
        this.entityData.set(GROWTH_FRACTION, (float) fraction);
        this.entityData.set(SIZE_RATIO, (float) BodyMass.sizeRatio(dead));
        this.entityData.set(BOX_WIDTH, dead.getBbWidth());
        this.entityData.set(BOX_HEIGHT, dead.getBbHeight());
        this.entityData.set(DEATH_TIME, dead.deathGameTime());
        this.entityData.set(COOKED, dead.diedCooked());
        this.entityData.set(START_POOL, pool);
        this.entityData.set(POOL, pool);
        this.refreshDimensions();
    }

    // The body.

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return EntityDimensions.scalable(
                this.entityData.get(BOX_WIDTH), this.entityData.get(BOX_HEIGHT));
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
        super.onSyncedDataUpdated(accessor);
        if (SPECIES.equals(accessor)) {
            Identifier id = Identifier.tryParse(this.entityData.get(SPECIES));
            this.species =
                    id == null ? null : BuiltInRegistries.ENTITY_TYPE.getOptional(id).orElse(null);
        }
        boolean isBox = BOX_WIDTH.equals(accessor) || BOX_HEIGHT.equals(accessor);
        if (isBox && this.level().isClientSide()) {
            this.refreshDimensions();
        }
    }

    /** True while the carcass is in the world: the crosshair picks no plain entity without it. */
    @Override
    public boolean isPickable() {
        return !this.isRemoved();
    }

    /** As for a living hatchling, so that a newborn's carcass can be clicked. */
    @Override
    public float getPickRadius() {
        return Dinosaur.pickRadius(this.getBbWidth());
    }

    /** As for the living animal: a hatchling does not vanish when its carcass appears. */
    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        double limit = CullingMemory.drawDistance(this.getBoundingBox().getSize(), getViewScale());
        return distance < limit * limit;
    }

    /** No damage uses up a carcass: vanilla then plays the sound of a hit that does nothing. */
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return false;
    }

    /** A blast does not throw the carcass: only a living body has a resistance against it. */
    @Override
    public boolean ignoreExplosion(Explosion explosion) {
        return true;
    }

    @Override
    protected MovementEmission getMovementEmission() {
        return MovementEmission.NONE;
    }

    @Override
    protected double getDefaultGravity() {
        return GRAVITY;
    }

    @Override
    public InterpolationHandler getInterpolation() {
        return this.interpolation;
    }

    // The tick.

    @Override
    public void tick() {
        Level before = this.level();
        super.tick();
        if (this.isRemoved() || this.level() != before) {
            return;
        }
        if (!(before instanceof ServerLevel level)) {
            this.interpolation.interpolate();
            return;
        }
        this.fall();
        if (this.isRemoved() || this.level() != level) {
            return;
        }
        if (this.isOnFire()) {
            this.entityData.set(COOKED, true);
        }
        if (this.stagesLeft() == 0) {
            this.dropNextRemains(level);
        } else if (this.ageTicks() >= NublarConfig.species().carcassTicks()) {
            this.discard();
        }
    }

    /**
     * A carcass does not bounce. On a slime block or a bed the ground test of a resting one would
     * else throw it up again and again.
     */
    @Override
    public boolean isSuppressingBounce() {
        return true;
    }

    /**
     * Falls and slides as a dropped item does. A carcass that lies still tests its ground each
     * {@value #REST_CHECK_TICKS} ticks only, and gets no gravity between two tests: a speed that
     * changes would go to each player near it.
     */
    private void fall() {
        boolean isResting = this.onGround() && this.getDeltaMovement().lengthSqr() < REST_SPEED_SQR;
        if (isResting && (this.tickCount + this.getId()) % REST_CHECK_TICKS != 0) {
            this.applyEffectsFromBlocksForLastMovements();
            return;
        }
        this.applyGravity();
        this.move(MoverType.SELF, this.getDeltaMovement());
        this.applyEffectsFromBlocks();
        float drag = this.getAirDrag();
        float friction = drag;
        if (this.onGround()) {
            friction *=
                    this.level()
                            .getBlockState(this.getBlockPosBelowThatAffectsMyMovement())
                            .getBlock()
                            .getFriction();
        }
        this.setDeltaMovement(this.getDeltaMovement().multiply(friction, drag, friction));
    }

    /**
     * Drops one stack of the remains; the first call rolls them. The list and the cursor are saved,
     * so a save between two stacks loses none and drops none twice. After the last stack, and at
     * once with no remains, the carcass goes.
     */
    private void dropNextRemains(ServerLevel level) {
        if (this.remains == null) {
            this.remains = this.rollRemains();
        }
        if (this.remainsCursor < this.remains.size()) {
            // The dropped stack is the item entity's own: a player can change it.
            this.spawnAtLocation(level, this.remains.get(this.remainsCursor).copy());
            this.remainsCursor++;
        }
        if (this.remainsCursor >= this.remains.size()) {
            this.discard();
        }
    }

    private List<ItemStack> rollRemains() {
        return this.species == null
                ? List.of()
                : this.remainsRoller.roll(
                        EntityType.getKey(this.species),
                        this.entityData.get(GROWTH_FRACTION),
                        NublarConfig.species().remainsMinGrowth(),
                        this.getRandom());
    }

    // The pool.

    /** Returns the hunger points left in this carcass. Both sides. */
    public float pool() {
        return this.entityData.get(POOL);
    }

    /** Returns how many stages are left to take, 0 for a carcass with no meat. Both sides. */
    public int stagesLeft() {
        return CarcassRules.stagesLeft(this.pool(), this.share());
    }

    /** Returns the hunger points of one stage. */
    private float share() {
        return CarcassRules.share(
                this.entityData.get(START_POOL),
                CarcassRules.stageCount(
                        this.entityData.get(BOX_WIDTH), this.entityData.get(BOX_HEIGHT)));
    }

    /**
     * Server: takes one share of the pool, for a harvest or a bite. The last share takes the
     * rounding rest with it.
     *
     * @return the hunger points taken, 0 when the carcass has no meat
     */
    public float takeShare() {
        if (this.stagesLeft() == 0) {
            return 0;
        }
        float before = this.pool();
        float taken = Math.min(before, this.share());
        this.entityData.set(POOL, before - taken);
        if (this.stagesLeft() == 0) {
            this.entityData.set(POOL, 0F);
        }
        return taken;
    }

    /** Returns whether this carcass gives cooked meat: the animal died in fire, or it burned. */
    public boolean isCooked() {
        return this.entityData.get(COOKED) || this.isOnFire();
    }

    /**
     * A use with the main hand takes one stage and drops its meat; the off hand never harvests, and
     * a player who may not build gets nothing. The client answers at once from the synced pool.
     */
    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        boolean mayHarvest = hand == InteractionHand.MAIN_HAND && player.mayBuild();
        if (!mayHarvest || this.stagesLeft() == 0) {
            return InteractionResult.PASS;
        }
        if (!(this.level() instanceof ServerLevel level)) {
            return InteractionResult.SUCCESS;
        }
        long now = level.getGameTime();
        if (now < this.nextUseTime || this.species == null) {
            return InteractionResult.PASS;
        }
        this.nextUseTime = now + USE_GAP_TICKS;
        this.takeShare();
        LootTable table =
                level.getServer()
                        .reloadableRegistries()
                        .getLootTable(harvestTable(this.species, this.isCooked()));
        for (ItemStack stack : rollHarvest(level, table, this, player, player.getMainHandItem())) {
            this.spawnAtLocation(level, stack);
        }
        return InteractionResult.SUCCESS;
    }

    private static ResourceKey<LootTable> harvestTable(EntityType<?> species, boolean cooked) {
        String table = cooked ? "/harvest_cooked" : "/harvest";
        Identifier id = EntityType.getKey(species).withPath(path -> "carcass/" + path + table);
        return ResourceKey.create(Registries.LOOT_TABLE, id);
    }

    /**
     * Server: rolls a harvest table with the parameters of vanilla's {@code
     * LivingEntity.dropFromEntityInteractLootTable}: a table names the carcass {@code
     * target_entity} and the player {@code interacting_entity}, and can ask for the tool. The set
     * takes no place, so there is none. Public for the GameTests, which live in another package.
     *
     * @param level the level of the carcass
     * @param table the harvest table
     * @param carcass the carcass
     * @param player the player who cuts, or null for none
     * @param tool the stack that the player cuts with, {@link ItemStack#EMPTY} for a bare hand
     * @return the stacks of the roll
     */
    public static List<ItemStack> rollHarvest(
            ServerLevel level,
            LootTable table,
            Entity carcass,
            @Nullable Player player,
            ItemStack tool) {
        LootParams params =
                new LootParams.Builder(level)
                        .withParameter(LootContextParams.TARGET_ENTITY, carcass)
                        .withOptionalParameter(LootContextParams.INTERACTING_ENTITY, player)
                        .withParameter(LootContextParams.TOOL, tool)
                        .create(LootContextParamSets.ENTITY_INTERACT);
        return table.getRandomItems(params);
    }

    // What the renderer reads.

    /** Returns the species of the animal, or null for a carcass with none that the game knows. */
    public @Nullable EntityType<?> species() {
        return this.species;
    }

    /** Returns the UUID of the animal, empty for a carcass that no animal left. */
    public Optional<UUID> animalId() {
        return this.entityData.get(ANIMAL_ID);
    }

    /** Returns the size ratio of the animal at its death ({@link BodyMass#sizeRatio}). */
    public float sizeRatio() {
        return this.entityData.get(SIZE_RATIO);
    }

    private long ageTicks() {
        return this.level().getGameTime() - this.entityData.get(DEATH_TIME);
    }

    /** Returns how far this carcass has darkened, 0 (fresh) to 3. Both sides; no allocation. */
    public int tintStep() {
        return CarcassRules.tintStep(this.ageTicks(), NublarConfig.species().carcassTicks());
    }

    /**
     * Returns what a tint step multiplies the painted colour of a layer with no saved colour by.
     *
     * @param step the tint step, 0 to 3
     * @return the brightness, 1 for a fresh carcass
     */
    public static float brightness(int step) {
        return CarcassRules.brightness(step);
    }

    /**
     * Client: returns the genome that this carcass shows at a tint step: the whole genome of the
     * dead animal, with darker colours. Allocates: the renderer calls it once per step.
     *
     * @param step the tint step, 0 to 3
     */
    public DinoData displayGenome(int step) {
        SpeciesProjection projection =
                this.species == null ? null : Dinosaur.speciesProjection(this.species);
        return displayGenome(this.entityData.get(GENOME), projection, step);
    }

    /**
     * Returns the genome that the carcass of an animal shows at a tint step. Each saved colour, of
     * the player and of the hatch, gets darker and duller, and stays with its own skin set. The
     * skin set, the layer picks and all other values are those of the animal.
     *
     * <p>The recolour reads a saved colour as a hue and two shifts, which a factor on the finished
     * texel would break, so the darker colour goes in where the shifts are made. The skin darkens
     * the layers with no saved colour, and every layer of an animal of {@link #darkensInSkin}.
     *
     * @param genome the genome of the dead animal; it does not change
     * @param projection what the server sent of its species, or null before that
     * @param step the tint step, 0 to 3
     * @return the genome to draw: {@code genome} itself when no colour of it changes
     */
    public static DinoData displayGenome(
            DinoData genome, @Nullable SpeciesProjection projection, int step) {
        CloneVariation rolled = genome.variation();
        boolean hasColours = !genome.layerColours().isEmpty() || !rolled.layerColours().isEmpty();
        if (step == 0 || !hasColours || darkensInSkin(genome)) {
            return genome;
        }
        Gender sex = genome.gender();
        // The colours of the player and of the hatch stay apart: one map could get too large.
        CloneVariation darkened =
                new CloneVariation(
                        rolled.statFactors(),
                        rolled.sizeFactor(),
                        rolled.gender(),
                        rolled.riskBehaviour(),
                        rolled.randomGenePercents(),
                        tinted(rolled.layerColours(), projection, sex, step),
                        rolled.horns(),
                        rolled.yellowTips(),
                        rolled.coloursEdited(),
                        rolled.pigmentLook());
        return genome.withLayerColours(tinted(genome.layerColours(), projection, sex, step))
                .withVariation(darkened);
    }

    /**
     * Returns whether the baked skin of a carcass darkens every layer of an animal, and {@link
     * #displayGenome} none: the animal shows a pigment condition, or it has vitiligo or is a
     * chimera. The change of its colours starts from the saved ones, so they get darker after it.
     *
     * @param genome the genome of the animal
     */
    public static boolean darkensInSkin(DinoData genome) {
        PigmentLook look = genome.variation().pigmentLook();
        return !genome.pigment().shown().isEmpty()
                || look.vitiligo().isPresent()
                || look.chimera().isPresent();
    }

    /** Returns the colours of a tint step, each under its own skin set and layer. */
    private static Map<VariantLayer, LayerColour> tinted(
            Map<VariantLayer, LayerColour> colours,
            @Nullable SpeciesProjection projection,
            Gender sex,
            int step) {
        List<SkinSet> sets = projection == null ? List.of() : SkinSets.of(projection.skins());
        Map<VariantLayer, LayerColour> tinted = new HashMap<>();
        for (Map.Entry<VariantLayer, LayerColour> entry : colours.entrySet()) {
            int paintedRgb = LayerColour.MAX_RGB;
            if (projection != null) {
                VariantLayer saved = entry.getKey();
                // A layer of a set that is gone draws the file of the base set.
                String set = SkinSets.resolve(sets, saved.variant()).id();
                paintedRgb = projection.paintedOf(new VariantLayer(set, saved.layer()), sex);
            }
            tinted.put(entry.getKey(), CarcassRules.tinted(entry.getValue(), paintedRgb, step));
        }
        return tinted;
    }

    /**
     * Client: returns the animal that the renderer draws for this carcass. Null before the first,
     * and when the animal now draws another model than the one that it lay down with, as after a
     * reload of the data packs: the time of the animal stands still, so its death clip would start
     * from the new file and never end, and the dead animal would stand. No allocation.
     */
    public @Nullable Dinosaur displayAnimal() {
        Dinosaur animal = this.displayAnimal;
        return animal != null && animal.drawnModel().equals(this.displayModel) ? animal : null;
    }

    /**
     * Client: keeps the animal that the renderer made for this carcass. The carcass keeps it, so
     * that it goes with the carcass and with the level.
     *
     * @param animal the display animal, which is in no world and lies in the last frame of its clip
     */
    public void setDisplayAnimal(Dinosaur animal) {
        this.displayAnimal = animal;
        this.displayModel = animal.drawnModel();
    }

    // The save.

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        SaveVersion.write(output);
        output.putString(SPECIES_KEY, this.entityData.get(SPECIES));
        output.store(GENOME_KEY, DinoData.CODEC, this.entityData.get(GENOME));
        output.storeNullable(ANIMAL_ID_KEY, UUIDUtil.CODEC, this.animalId().orElse(null));
        output.putFloat(GROWTH_FRACTION_KEY, this.entityData.get(GROWTH_FRACTION));
        output.putFloat(SIZE_RATIO_KEY, this.sizeRatio());
        output.putFloat(BOX_WIDTH_KEY, this.entityData.get(BOX_WIDTH));
        output.putFloat(BOX_HEIGHT_KEY, this.entityData.get(BOX_HEIGHT));
        output.putLong(DEATH_TIME_KEY, this.entityData.get(DEATH_TIME));
        output.putBoolean(COOKED_KEY, this.entityData.get(COOKED));
        output.putFloat(POOL_KEY, this.pool());
        output.putFloat(START_POOL_KEY, this.entityData.get(START_POOL));
        output.storeNullable(REMAINS_KEY, ItemStack.CODEC.listOf(), this.remains);
        output.putInt(REMAINS_CURSOR_KEY, this.remainsCursor);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        SaveVersion.read(input);
        this.entityData.set(SPECIES, input.getStringOr(SPECIES_KEY, ""));
        this.entityData.set(
                GENOME, input.read(GENOME_KEY, DinoData.CODEC).orElseGet(DinoData::new));
        this.entityData.set(ANIMAL_ID, input.read(ANIMAL_ID_KEY, UUIDUtil.CODEC));
        this.entityData.set(GROWTH_FRACTION, input.getFloatOr(GROWTH_FRACTION_KEY, 0F));
        this.entityData.set(SIZE_RATIO, input.getFloatOr(SIZE_RATIO_KEY, 1F));
        this.entityData.set(BOX_WIDTH, input.getFloatOr(BOX_WIDTH_KEY, 0F));
        this.entityData.set(BOX_HEIGHT, input.getFloatOr(BOX_HEIGHT_KEY, 0F));
        this.entityData.set(
                DEATH_TIME, input.getLongOr(DEATH_TIME_KEY, this.level().getGameTime()));
        this.entityData.set(COOKED, input.getBooleanOr(COOKED_KEY, false));
        this.entityData.set(START_POOL, input.getFloatOr(START_POOL_KEY, 0F));
        this.entityData.set(POOL, input.getFloatOr(POOL_KEY, 0F));
        this.remains =
                input.read(REMAINS_KEY, ItemStack.CODEC.listOf()).map(List::copyOf).orElse(null);
        this.remainsCursor = Math.max(0, input.getIntOr(REMAINS_CURSOR_KEY, 0));
        this.refreshDimensions();
    }

    /**
     * Rolls what a carcass leaves when its meat is gone. The registration passes {@code
     * RemainsRoll}: the items know the animals, so the animals do not name the items.
     */
    @FunctionalInterface
    public interface RemainsRoller {
        /**
         * Rolls the remains of one animal, one stack per bone.
         *
         * @param species the species entity id
         * @param growthFraction the animal's growth at its death, 0 to 1
         * @param minGrowth the growth that the animal must be above; 0 for no limit
         * @param random the random source of the roll
         * @return the stacks, empty for an animal that leaves nothing
         */
        List<ItemStack> roll(
                Identifier species, double growthFraction, double minGrowth, RandomSource random);
    }

    /**
     * Whether one animal eats from a carcass: its diet holds an item of {@code minecraft:meat}. The
     * tag is read once per loaded diet, because a reload makes new diets. Server thread only.
     */
    public static final class MeatDiet {
        private @Nullable DinoDietData checkedDiet;
        private boolean hasMeat;

        /**
         * Returns whether the diet of an animal holds meat; false for an animal with no diet.
         *
         * @param animal the animal, the same one at each call
         */
        public boolean hasMeat(Dinosaur animal) {
            DinoDietData diet = animal.getDinoDiet();
            if (diet != this.checkedDiet) {
                this.checkedDiet = diet;
                this.hasMeat = diet != null && holdsMeat(diet);
            }
            return this.hasMeat;
        }

        private static boolean holdsMeat(DinoDietData diet) {
            for (Holder<Item> meat : BuiltInRegistries.ITEM.getTagOrEmpty(ItemTags.MEAT)) {
                if (DinoNeedsUtils.inDiet(diet, meat.value().getDescriptionId())) {
                    return true;
                }
            }
            return false;
        }
    }
}
