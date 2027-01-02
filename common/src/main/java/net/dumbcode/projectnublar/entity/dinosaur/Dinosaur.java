package net.dumbcode.projectnublar.entity.dinosaur;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.animation.IdleHabits;
import net.dumbcode.projectnublar.api.dinosaur.ActivityWindow;
import net.dumbcode.projectnublar.api.dinosaur.BodySpine;
import net.dumbcode.projectnublar.api.dinosaur.CloneRoll;
import net.dumbcode.projectnublar.api.dinosaur.DeathRules;
import net.dumbcode.projectnublar.api.dinosaur.DinoActivity;
import net.dumbcode.projectnublar.api.dinosaur.CrestLook;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DinoDietData;
import net.dumbcode.projectnublar.api.dinosaur.EffectStamp;
import net.dumbcode.projectnublar.api.dinosaur.EggModels;
import net.dumbcode.projectnublar.api.dinosaur.EggOpening;
import net.dumbcode.projectnublar.api.dinosaur.GeneFactors;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.GrowthClock;
import net.dumbcode.projectnublar.api.dinosaur.GrowthCurve;
import net.dumbcode.projectnublar.api.dinosaur.HealthRules;
import net.dumbcode.projectnublar.api.dinosaur.HiddenColours;
import net.dumbcode.projectnublar.api.dinosaur.HornLook;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.LyingEggOpening;
import net.dumbcode.projectnublar.api.dinosaur.MassRules;
import net.dumbcode.projectnublar.api.dinosaur.RiskBehaviour;
import net.dumbcode.projectnublar.api.dinosaur.SkinNumbers;
import net.dumbcode.projectnublar.api.dinosaur.SkinProfile;
import net.dumbcode.projectnublar.api.dinosaur.SkinSet;
import net.dumbcode.projectnublar.api.dinosaur.SkinSets;
import net.dumbcode.projectnublar.api.dinosaur.SleepHours;
import net.dumbcode.projectnublar.api.dinosaur.SleepWindow;
import net.dumbcode.projectnublar.api.dinosaur.SpawnEggChoice;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesCapabilities;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesCapabilities.Capability;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;
import net.dumbcode.projectnublar.api.dinosaur.Stat;
import net.dumbcode.projectnublar.api.dinosaur.Temperament;
import net.dumbcode.projectnublar.api.dinosaur.UrgentNeed;
import net.dumbcode.projectnublar.api.dinosaur.VitiligoRoll;
import net.dumbcode.projectnublar.api.dinosaur.WaterMotion;
import net.dumbcode.projectnublar.block.DinosaurFeederBlock;
import net.dumbcode.projectnublar.block.entity.DinosaurFeederBlockEntity;
import net.dumbcode.projectnublar.client.renderer.bake.DrawnSkin;
import net.dumbcode.projectnublar.client.renderer.layer.DinoLayer;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.config.NublarFeatures;
import net.dumbcode.projectnublar.config.RuleReloads;
import net.dumbcode.projectnublar.config.SpeciesCoreConfig;
import net.dumbcode.projectnublar.data.DietReloadListener;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchControl;
import net.dumbcode.projectnublar.entity.dinosaur.ai.WaterSpots;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.FenceAwareNavigation;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.OrderProgress;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.SweptBody;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.action.BiteAttack;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.action.BreakFenceBehaviour;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.action.ChaseWalk;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.action.DinosaurLookAtTarget;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.action.GettingUpFromRestBehaviour;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.action.OwnedAttackWalk;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.action.OwnedRandomWalk;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.action.RefreshGates;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.need.ClimbOutOfWater;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.need.EatCarcass;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.need.SeekBank;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.need.SoloHuntRoamBehaviour;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.need.SoloHuntingBehaviour;
import net.dumbcode.projectnublar.entity.dinosaur.ai.sensor.NearestFeederSensor;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.LowPose;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.MoveOperation;
import net.dumbcode.projectnublar.entity.dinosaur.animation.RestartableAnimationController;
import net.dumbcode.projectnublar.entity.dinosaur.ai.task.*;
import net.dumbcode.projectnublar.entity.api.FossilRevived;
import net.dumbcode.projectnublar.entity.dinosaur.ai.sensor.NearestWaterSourceSensor;
import net.dumbcode.projectnublar.entity.dinosaur.ai.BrainCount;
import net.dumbcode.projectnublar.entity.dinosaur.ai.FailedGoals;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SensorSpread;
import net.dumbcode.projectnublar.registry.*;
import net.dumbcode.projectnublar.time.ClientClock;
import net.dumbcode.projectnublar.util.DinoAnimationLengths;
import net.dumbcode.projectnublar.util.DinoAnimationUtils;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.dumbcode.projectnublar.util.SaveVersion;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.behavior.BehaviorControl;
import net.minecraft.world.entity.ai.behavior.PositionTracker;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.api.SmartBrainOwner;
import net.tslat.smartbrainlib.api.core.ActivityBuilder;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.action.ThreatDisplay;
import net.dumbcode.projectnublar.entity.dinosaur.animation.AnimationChoice;
import net.dumbcode.projectnublar.entity.dinosaur.animation.DinoAnimator;
import net.dumbcode.projectnublar.entity.dinosaur.animation.DinoOneShots;
import net.dumbcode.projectnublar.entity.dinosaur.animation.OneShotAction;
import net.dumbcode.projectnublar.entity.dinosaur.animation.WalkLegs;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.GeneTuning;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.NeedBands;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.SpinWatch;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Kind;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Owner;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Slot;
import net.tslat.smartbrainlib.api.core.behaviour.base.ExtendedBehaviour;
import net.tslat.smartbrainlib.api.core.behaviour.base.FirstApplicableBehaviour;
import net.tslat.smartbrainlib.api.core.behaviour.custom.target.InvalidateAttackTarget;
import net.tslat.smartbrainlib.api.core.sensor.ExtendedSensor;
import net.tslat.smartbrainlib.api.core.sensor.custom.NearbyBlocksSensor;
import net.tslat.smartbrainlib.api.core.sensor.vanilla.NearbyLivingEntitySensor;
import net.tslat.smartbrainlib.api.core.sensor.vanilla.NearestItemSensor;
import net.tslat.smartbrainlib.api.internal.SmartBrain;
import net.tslat.smartbrainlib.util.BrainUtil;
import net.tslat.smartbrainlib.util.SensoryUtil;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.cache.animation.Animation;
import com.geckolib.util.GeckoLibUtil;

import java.util.*;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.dumbcode.projectnublar.api.dinosaur.ScientificNames;
import net.minecraft.network.chat.Component;

/**
 * Base class of every dinosaur entity: genetics ({@link DinoData}), the species record of its
 * data pack ({@link SpeciesData}), needs (hunger/thirst/stamina/social), breeding, growth
 * ({@link GrowthPass}), multipart support, and the SmartBrainLib brain definition.
 *
 * <p>SmartBrainLib 2 builds and ticks the brain; nothing here ticks it. Its mixin runs the brain once per
 * tick, right after {@link #customServerAiStep}.
 *
 * <p><b>Frozen invariants:</b> every {@link EntityDataAccessor} of a dinosaur is declared in this
 * class, in the order given by the comment above {@link #DINO_DATA}; every NBT tag name is a save
 * contract; all numeric constants are behavioral contracts.
 */
public abstract class Dinosaur extends TamableAnimal
        implements FossilRevived, GeoEntity, SmartBrainOwner<Dinosaur>, GeoAnimatable,
                WaterSpots.Drinker {

    /**
     * The mod's logger, by its name: a read of {@code Constants.LOG} would close a new package cycle
     * ({@code ArchitectureTest}).
     */
    private static final Logger LOG = LoggerFactory.getLogger(Constants.MOD_NAME);

    /** {@link #BIRTH_STAMP} of an animal that has none yet: {@link GrowthPass} gives it one. */
    static final long NO_BIRTH_STAMP = Long.MIN_VALUE;
    /** {@link #FROZEN_AGE} of an animal that grows. */
    static final long NO_FROZEN_AGE = -1;
    /** The smallest width of the click target ({@link #getPickRadius}), in blocks (start value). */
    private static final float MIN_PICK_WIDTH = 0.25F;

    /**
     * How far a hunter walks to look for prey, in blocks, across and up or down. Only a few up or
     * down, as in vanilla's random stroll: a target 40 blocks up or down is in the air or
     * underground, has no path, and the walk ends after a few steps.
     */
    private static final double PREY_WALK_BLOCKS = 40;

    private static final double PREY_WALK_BLOCKS_UP = 7;

    /** The old gender gene's numbers, given by {@link #getDinoGender()}: 2.0 male, 1.0 female. */
    private static final double MALE_GENE_VALUE = 2.0;
    private static final double FEMALE_GENE_VALUE = 1.0;
    /** The ticks from the death to the carcass of a species with no death clip: vanilla's death time. */
    private static final int DEATH_TICKS_WITHOUT_CLIP = 20;
    /** The ticks in which an animal gets up when its model has no clip for it, or one with no length. */
    private static final int GET_UP_TICKS_WITHOUT_CLIP = 69;
    /** The ticks in which an animal lies down when its model has no clip for it, or no length. */
    private static final int LIE_DOWN_TICKS_WITHOUT_CLIP = 69;
    /**
     * What a death takes longer than its clip, in ticks. The clip starts after its blend. A client is up to 3 ticks
     * behind: it hears of the death late, starts the clip on the next frame, and loses the last tick to the carcass.
     * The clip holds its last frame, so a tick too many does not show.
     */
    private static final int DEATH_CLIP_LEAD_TICKS = AnimationChoice.DEAD.entryTicks() + 3;
    /** Vanilla's share of a block's volume in the sound of a step on it ({@code Entity.playStepSound}). */
    private static final float VANILLA_STEP_VOLUME = 0.15F;
    /** A voice or a step is up to this share louder or quieter, and a step up to this share higher or lower. */
    private static final float SOUND_JITTER = 0.05F;
    /** The volume of a newborn's voice and of its step, as a share of an adult's (start values). */
    private static final float NEWBORN_VOLUME = 0.2F;
    private static final float NEWBORN_STEP_VOLUME = 0.1F;
    /** Vanilla's random part of a voice's pitch, up and down ({@code LivingEntity.getVoicePitch}). */
    private static final float VOICE_PITCH_SPREAD = 0.2F;
    /**
     * The box round the eyes in vanilla's test for a wall ({@code Entity.isInWall}): its width as a
     * share of the body's, and its height in blocks.
     */
    private static final double IN_WALL_WIDTH_SHARE = 0.8;
    /** Vanilla's eye height, as a share of the height of the box ({@code EntityDimensions}). */
    private static final double VANILLA_EYE_SHARE = 0.85;
    private static final double IN_WALL_HEIGHT = 1.0E-6;
    /** The name of the base pass's colour layer. */
    private static final String BASE_LAYER = "base";

    // Breeding cooldown starts at 500, retries above a 50% roll, resets at 2000.
    private static final int INITIAL_BREEDING_COOLDOWN = 500;
    private static final int BREEDING_COOLDOWN_RESET = 2000;
    private static final int BREEDING_ATTEMPT_THRESHOLD = 50;

    // Need-ticking intervals/amounts.
    private static final int STAMINA_DRAIN_INTERVAL_TICKS = 20;
    private static final int REST_RECOVERY_INTERVAL_TICKS = 20;
    private static final float REST_STAMINA_RECOVERY = 10F;
    private static final int SOCIAL_DRAIN_INTERVAL_TICKS = 300;
    private static final long DAY_LENGTH = 24000L;
    /** The time of day after which {@link #isNight} counts the night. */
    private static final long NIGHT_START = 12_000L;
    private static final long NOCTURNAL_ACTIVE_START = 12000;
    private static final long NOCTURNAL_ACTIVE_END = 23999;
    private static final long DIURNAL_ACTIVE_START = 0;
    private static final long DIURNAL_ACTIVE_END = 12000;
    /**
     * Blocks round the animal, each way, in which it sees food lying on the ground: the food-item sensor's radius, and
     * the range in which a hunter eats meat first instead of starting a hunt (SoloHuntingBehaviour).
     */
    public static final double FOOD_ITEM_RANGE = 20;

    /** The ticks between two scans of an animal for water, a feeder, food on the ground and other animals. */
    private static final int SCAN_TICKS = 20;

    /** The place of the first behaviour of a rung in a brain tick. The library gives its fight and idle group the same. */
    private static final int RUNG_PRIORITY = 50;

    /** The library asks for it in each tick. It counts only beside a schedule, and no dinosaur has one. */
    private static final Set<Activity> SCHEDULE_IGNORING = Set.of(Activity.FIGHT);

    // Synced values. Every EntityDataAccessor of a dinosaur is defined in this class: NeoForge 26.2 refuses a
    // definition made in another class (it stops the game in development). The game numbers these values in the
    // order they are defined here, from DINO_DATA down to NEED_BANDS, and the server and every
    // client must give each value the same number. Do not move or reorder them; add a new value only
    // after the last one.
    public static EntityDataAccessor<DinoData> DINO_DATA = SynchedEntityData.defineId(Dinosaur.class, DataSerializerInit.DINO_DATA);

    public static EntityDataAccessor<Optional<UUID>> DINO_FAMILY_UUID = SynchedEntityData.defineId(Dinosaur.class, DataSerializerInit.OPTIONAL_UUID);
    public static EntityDataAccessor<Optional<UUID>> DINO_MATE = SynchedEntityData.defineId(Dinosaur.class, DataSerializerInit.OPTIONAL_UUID);
    public static EntityDataAccessor<Boolean> BABY_DATA_ID = SynchedEntityData.defineId(Dinosaur.class, EntityDataSerializers.BOOLEAN);
    public static EntityDataAccessor<Boolean> JUVENILE_DATA_ID = SynchedEntityData.defineId(Dinosaur.class, EntityDataSerializers.BOOLEAN);
    public static EntityDataAccessor<Boolean> SUB_ADULT_DATA_ID = SynchedEntityData.defineId(Dinosaur.class, EntityDataSerializers.BOOLEAN);
    public static EntityDataAccessor<Boolean> ADULT_DATA_ID = SynchedEntityData.defineId(Dinosaur.class, EntityDataSerializers.BOOLEAN);
    public static EntityDataAccessor<Boolean> SHOULD_TICK_STAMINA = SynchedEntityData.defineId(Dinosaur.class, EntityDataSerializers.BOOLEAN);
    /** The one-shot action the server plays ({@link OneShotAction#id}) (fix P10). */
    public static final EntityDataAccessor<Byte> ONE_SHOT = SynchedEntityData.defineId(Dinosaur.class, EntityDataSerializers.BYTE);
    /**
     * The animal's size mode, fixed once per animal (D-g, P28): true when the {@code SCALE} attribute sets its model
     * and box size ({@link #updateScale}), false when the box takes the size ratio itself and the renderer scales the
     * model by hand. The boxes are the same in both modes.
     * The server
     * reads {@link NublarConfig#useScaleAttribute()} once for a new animal and saves the mode with it; client and
     * server read this value, never the config, so both pick the same render path.
     */
    public static final EntityDataAccessor<Boolean> SCALE_MODE = SynchedEntityData.defineId(Dinosaur.class, EntityDataSerializers.BOOLEAN);
    /**
     * Save key of {@link #SCALE_MODE}, written only once the mode is decided: an undecided animal is saved without it,
     * and an animal loaded without it takes the config at the end of that load ({@link GrowthPass#firstSize}).
     */
    private static final String SCALE_MODE_KEY = "scale_mode";
    /** Save key of {@link #hiddenColours}, written only when a layer has a hidden colour. */
    private static final String HIDDEN_COLOURS_KEY = "hidden_colours";
    /** Save keys of the hunger, the thirst and the stamina bar ({@link NeedState}). */
    private static final String HUNGER_BAR_KEY = "hunger_bar";
    private static final String THIRST_BAR_KEY = "thirst_bar";
    private static final String STAMINA_BAR_KEY = "stamina_bar";
    /** Save keys of the hunger and the thirst maximum of the time of the save. */
    private static final String HUNGER_MAX_KEY = "hunger_max";
    private static final String THIRST_MAX_KEY = "thirst_max";
    /** The maximum of both bars in a save without its key: 100 for all species before the key. */
    private static final float OLD_BAR_MAXIMUM = 100F;
    /**
     * Save key of {@link #cachedDayTime}, the world day of the animal's last new-day check, so a
     * load runs a new day only when a dawn passed since the save. Written always. An animal loaded
     * without it, as from {@code /summon}, reads {@link #NO_DAY}.
     */
    private static final String DAY_COUNT_KEY = "day_count";
    /** {@link #cachedDayTime} of a new animal before its first tick ({@link #startFirstDay}). */
    private static final int NO_DAY = -1;
    /**
     * Save keys of {@link #hungerSchedule} and {@link #thirstSchedule}: the times of day, in
     * ticks, of the hunger and thirst ticks left today, so after a load on the same day the animal
     * gets hungry and thirsty at the same times. Written always, also when empty.
     * {@link #readNeedTimes} skips non-number entries and keeps the decoded times if they pass
     * validation. A missing list or one with no usable decode result loads as empty.
     */
    private static final String HUNGER_TIMES_KEY = "hunger_times";
    private static final String THIRST_TIMES_KEY = "thirst_times";
    /** Save key of {@link #drawnSleepOffset}. Written always: a save before the first tick draws it. */
    private static final String SLEEP_OFFSET_KEY = "sleep_offset";
    /** {@link #drawnSleepOffset} of an animal that has drawn none yet. */
    private static final int NO_SLEEP_OFFSET = Integer.MIN_VALUE;
    /** Key of {@link #diedCooked} in the {@link #saveContainer}, written only for an animal that died in fire. */
    private static final String DIED_COOKED_KEY = "died_cooked";
    /** Key of the {@link #deathGameTime} in the {@link #saveContainer}, written at the death. */
    private static final String DEATH_GAME_TIME_KEY = "death_game_time";
    /**
     * Key of {@link #IS_SWIMMING_STATE} in the {@link #saveContainer}, written only for a swimmer.
     * A client gets the first data of a loaded animal before its first tick, so without it a
     * swimmer seems to start its swim.
     */
    private static final String SWIMMING_KEY = "swimming";
    /** Key of the low pose ({@link LowPose}) in the {@link #saveContainer}; vanilla saves no pose. */
    private static final String LOW_POSE_KEY = "low_pose";
    /** Save key of {@link #isWaterTired}, written only for a tired animal. */
    private static final String WATER_TIRED_KEY = "WaterTired";
    /**
     * The most hunger or thirst times a save may hold: a species eats and drinks at most 100
     * times a day, and its day has one time less than that.
     */
    private static final int MAX_NEED_TIMES = 100;
    /**
     * Codec of {@link #HUNGER_TIMES_KEY} and {@link #THIRST_TIMES_KEY}. Validation rejects all
     * decoded times if there are more than {@link #MAX_NEED_TIMES} or if any time is outside
     * 0 to {@link #DAY_LENGTH} - 1.
     */
    private static final Codec<List<Long>> NEED_TIMES_CODEC =
            Codec.LONG.listOf().validate(Dinosaur::checkNeedTimes);

    // Animation states (in DinoAnimationUtils until 26.2, in the same order).
    public static final EntityDataAccessor<Boolean> IS_EATING_STATE = SynchedEntityData.defineId(Dinosaur.class, EntityDataSerializers.BOOLEAN);
    public static final EntityDataAccessor<Boolean> IS_DRINKING_STATE = SynchedEntityData.defineId(Dinosaur.class, EntityDataSerializers.BOOLEAN);
    public static final EntityDataAccessor<Boolean> IS_NESTING_STATE = SynchedEntityData.defineId(Dinosaur.class, EntityDataSerializers.BOOLEAN);
    public static final EntityDataAccessor<Boolean> IS_ROARING_STATE = SynchedEntityData.defineId(Dinosaur.class, EntityDataSerializers.BOOLEAN);
    public static final EntityDataAccessor<Boolean> IS_SPEAKING_STATE = SynchedEntityData.defineId(Dinosaur.class, EntityDataSerializers.BOOLEAN);
    public static final EntityDataAccessor<Boolean> IS_SITTING_STATE = SynchedEntityData.defineId(Dinosaur.class, EntityDataSerializers.BOOLEAN);
    public static final EntityDataAccessor<Boolean> IS_RESTING_STATE = SynchedEntityData.defineId(Dinosaur.class, EntityDataSerializers.BOOLEAN);
    public static final EntityDataAccessor<Boolean> IS_RISING_STATE = SynchedEntityData.defineId(Dinosaur.class, EntityDataSerializers.BOOLEAN);
    public static final EntityDataAccessor<Boolean> IS_ATTACKING_STATE = SynchedEntityData.defineId(Dinosaur.class, EntityDataSerializers.BOOLEAN);
    public static final EntityDataAccessor<Boolean> IS_FLINCHING_STATE = SynchedEntityData.defineId(Dinosaur.class, EntityDataSerializers.BOOLEAN);
    public static final EntityDataAccessor<Boolean> IS_DEAD_STATE = SynchedEntityData.defineId(Dinosaur.class, EntityDataSerializers.BOOLEAN);
    public static final EntityDataAccessor<Boolean> IS_SWIMMING_STATE = SynchedEntityData.defineId(Dinosaur.class, EntityDataSerializers.BOOLEAN);
    public static final EntityDataAccessor<Boolean> LOOKING_LEFT_STATE = SynchedEntityData.defineId(Dinosaur.class, EntityDataSerializers.BOOLEAN);
    public static final EntityDataAccessor<Boolean> LOOKING_RIGHT_STATE = SynchedEntityData.defineId(Dinosaur.class, EntityDataSerializers.BOOLEAN);

    // Growth (F2.1). Each is written when it changes and never counts per tick: both sides compute the growth
    // fraction from the growth clock (getGrowthFraction).
    /**
     * The {@link GrowthClock} value from which the animal's age counts while it grows, or {@link
     * #NO_BIRTH_STAMP}. It is the birth, later by the time in which growth was off.
     */
    public static final EntityDataAccessor<Long> BIRTH_STAMP = SynchedEntityData.defineId(Dinosaur.class, EntityDataSerializers.LONG);
    /**
     * The age in ticks that the animal keeps while {@code growth.enabled} is off, and from its death
     * on; {@link #NO_FROZEN_AGE} for an animal that grows.
     */
    public static final EntityDataAccessor<Long> FROZEN_AGE = SynchedEntityData.defineId(Dinosaur.class, EntityDataSerializers.LONG);
    /**
     * The size ratio in use: the height in use against the species' base height ({@link BodyMass#sizeRatio}). NaN
     * before the first {@link #commitSize}, the one writer.
     */
    public static final EntityDataAccessor<Float> SIZE_RATIO = SynchedEntityData.defineId(Dinosaur.class, EntityDataSerializers.FLOAT);

    // The status of the animal for a client's display (F2.1): all that a client learns of the needs (NeedState).
    /** The animal's most urgent need, an {@link UrgentNeed#id()}. The server writes it; it is sent when it changes. */
    public static final EntityDataAccessor<Byte> URGENT_NEED = SynchedEntityData.defineId(Dinosaur.class, EntityDataSerializers.BYTE);
    /**
     * The rung that the brain of the animal runs now ({@link #activity()}), a {@link DinoActivity#id()}. The server
     * writes it when the brain picks another rung.
     */
    public static final EntityDataAccessor<Byte> ACTIVITY = SynchedEntityData.defineId(Dinosaur.class, EntityDataSerializers.BYTE);
    /**
     * The animal walks backward now. The server writes it at the start and at the end ({@link
     * DinoMoveControl}).
     */
    public static final EntityDataAccessor<Boolean> REVERSING =
            SynchedEntityData.defineId(Dinosaur.class, EntityDataSerializers.BOOLEAN);
    /**
     * Which clip the last meal or drink plays: its candidate index in {@link AnimationChoice} plus
     * 1, or 0 when the server picked none. {@code ActionClips.start} writes it before the state
     * goes on.
     */
    public static final EntityDataAccessor<Byte> ACTION_VARIANT =
            SynchedEntityData.defineId(Dinosaur.class, EntityDataSerializers.BYTE);
    /**
     * Where the step of the legs is, and whether the animal walks by itself ({@link GaitMix.Phase#state}), and on how
     * many legs it goes ({@link GaitMix#isOnTwoLegs}). The server writes it on a change that a client cannot know,
     * never per tick ({@link FootSteps}).
     */
    public static final EntityDataAccessor<Integer> STEP_STATE =
            SynchedEntityData.defineId(Dinosaur.class, EntityDataSerializers.INT);
    /**
     * How pressing the needs are: the {@link NeedBands.Band#id()} of the hunger in the bits 0 and 1, of the thirst in 2 and 3, of
     * the stamina in 4 and 5. The bits 6 and 7 are 0 until F2.5 gives them the band of the stress. The server writes it
     * when a band changes ({@link #updateBand}).
     */
    public static final EntityDataAccessor<Byte> NEED_BANDS =
            SynchedEntityData.defineId(Dinosaur.class, EntityDataSerializers.BYTE);
    /**
     * The {@code MOVEMENT_SPEED} attribute of a dinosaur before its first stats, and the adult's value for a species
     * with no walk speed in its file. The ground speed is 0.138 x modifier^2 blocks per tick at this value.
     */
    public static final double BASE_MOVEMENT_SPEED = 0.25D;

    /** The speed modifier of the run at an attack target, for a species with no run speed of its own. */
    private static final float DEFAULT_RUN_MODIFIER = 1.5F;

    /** The wish of a calm walk for {@link #paceModifier}: the middle of the strolls of its species. */
    public static final double STROLL = 0.5;

    /** The lowest wish of a stroll, for a species whose walk before F2.2 was not faster (a guess). */
    private static final double SLOWEST_STROLL = 0.35;

    /** The highest wish of a stroll (a guess), for a species with no faster walk before F2.2. */
    private static final double FASTEST_STROLL = 0.65;

    /** The reach of a bite, in widths of the animal. */
    private static final double BITE_REACH_WIDTHS = 3;

    /**
     * A body that is slower than this stands, in blocks per tick: under the slowest walk, the steering floor
     * ({@link GroundSpeed#MIN_WALK_BLOCKS_PER_TICK}).
     */
    private static final double STANDING_BLOCKS_PER_TICK = 0.015D;

    /** Client: chooses the animations (fix P10). Before {@link #cache}: the controllers refer to it. */
    private final DinoAnimator animator = new DinoAnimator(this);
    public final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    /** Server: the one-shot animation triggers (fix P10). */
    private final DinoOneShots oneShots = new DinoOneShots(this);
    /** Server: the steps of the legs, with their sounds. */
    private final FootSteps footSteps = new FootSteps(this);
    /**
     * {@link #getSpeciesData()}: the cached record and the {@link SpeciesRegistry#generation()}
     * it was read at.
     */
    private @Nullable SpeciesData speciesData;
    private int speciesDataGeneration;
    /** The skin set of this animal, for {@link #skinSet()}. */
    private final SkinState skin = new SkinState();
    /** The new saved keys of this animal, in one compound of its save (F2.1). */
    private final NublarSaveContainer saveContainer = new NublarSaveContainer();
    /** Server: what the growth keeps between two passes ({@link GrowthPass}). */
    private final GrowthPass.State growth = new GrowthPass.State(this);
    /** Server: the need bars and scores ({@link #needs}). */
    private final NeedState needs = new NeedState();
    // Server: how pressing each of the three needs is. They follow the bars (updateBand).
    private NeedBands.Band hungerBand = NeedBands.Band.SATISFIED;
    private NeedBands.Band thirstBand = NeedBands.Band.SATISFIED;
    private NeedBands.Band staminaBand = NeedBands.Band.SATISFIED;
    /** Server: what the water rules keep between two ticks ({@link SwimTravel}). */
    private final SwimTravel.State water = new SwimTravel.State();
    /**
     * Server: a bank search runs now ({@link #seeksBank}), apart from the saved tired flag. Not
     * saved.
     */
    private boolean seeksBank;
    /** Server: the last jump of this animal away from its young ({@link #youngGuard}). */
    private final YoungGuard youngGuard = new YoungGuard();
    /** Server: how long this animal stays where it is before its next stroll ({@link #linger}). It is not saved. */
    private final Linger linger = new Linger();
    /** Server: who wrote the walk, the look and the poses of this animal ({@link #ledger}). */
    private final WriteLedger ledger = new WriteLedger();
    /** Server: what this animal can drink and eat now ({@link #foodFinds}). Not saved. */
    private final FoodFinds foodFinds = new FoodFinds(this);
    /** Server: which rungs are due ({@link #ladderGates}). Not saved. */
    private final LadderGates ladderGates = new LadderGates(this);
    /** Server: the sleep offset as it was drawn or loaded, also above the maximum of now ({@link #sleepOffset()}). */
    private int drawnSleepOffset = NO_SLEEP_OFFSET;
    /** Server: {@link #sleepWindows()} and what they were made from; null before the first call. Not saved. */
    private @Nullable OwnSleep ownSleep;
    /** Server: the rung that the brain runs since its last tick ({@link #activity()}). */
    private DinoActivity activity = DinoActivity.IDLE;
    /** Server: {@link #lastChange()}. Not saved. */
    private @Nullable RungChange lastChange;
    /** Server: how many effects of its tuning a Debug Stick has shown ({@link #nextTuningLine}). Not saved. */
    private int shownTuningLines;
    /** Server, and in a development run only: whether this animal spins on its spot. Else null. Not saved. */
    private final @Nullable SpinWatch spinWatch =
            !this.level().isClientSide() && EntityInit.isDevelopmentRun() ? new SpinWatch() : null;
    /** Server: the goals that this animal could not get to ({@link #failedGoals}). Not saved. */
    private final FailedGoals failedGoals = new FailedGoals();
    /** Server: the little food that this animal gets where it stands on grass. It is not saved. */
    private final StandingGraze standingGraze = new StandingGraze();
    /** Client: the starts and ends of a swim, for effects ({@link #swimEdge}). */
    private final SyncedEdge<Boolean> swimEdge = new SyncedEdge<>(false);
    /** Client: the starts and ends of a walk backward, for effects ({@link #reverseEdge}). */
    private final SyncedEdge<Boolean> reverseEdge = new SyncedEdge<>(false);
    /** Server: the animal died in fire ({@link #diedCooked}). Saved under {@link #DIED_COOKED_KEY}. */
    private boolean diedCooked;
    /** Server: the prey of the running hunt ({@link #huntTarget}). Not saved. */
    private @Nullable LivingEntity huntTarget;
    /** Server: a lab hatchling with no adult near ({@link #isAlone}). */
    private boolean alone;
    /** Client: how far a carcass has darkened ({@link #displayTintStep}). */
    private int displayTintStep;
    /** Server: how many {@link #withHealthKept} calls run now, one inside the other. */
    private int healthKeepers;
    /** Client: the last good culling box ({@link #cullingMemory}), made when the animal first draws. Not saved. */
    private @Nullable CullingMemory cullingMemory;
    /** Client: the skin that this animal draws ({@link #drawnSkin}), made when the animal first draws. Not saved. */
    private @Nullable DrawnSkin drawnSkin;
    /** Client: {@link #handScale()} of the last frame as an object ({@link #drawnHandScale}). Not saved. */
    private Float drawnHandScale = 1.0F;
    /** Client: the reach of the drawn body as an object ({@link #drawnReach}). Not saved. */
    private Float drawnReach = 1.0F;
    /**
     * The factor of each gene from the last stat rebuild ({@link GenomeEffects}): on the server
     * from {@code apply}, on a client from the synced genome. Gene readers take it from here
     * ({@link #geneFactors()}), never from the genome.
     */
    private GeneFactors geneFactors = GeneFactors.NEUTRAL;
    /** Server: what the genes make of the behaviour, from the same rebuild ({@link #tuning()}). */
    private GeneTuning tuning = GeneTuning.NEUTRAL;
    /** Server: whether the loaded diet holds meat ({@link #eatsMeat()}). */
    private final CarcassEntity.MeatDiet meatDiet = new CarcassEntity.MeatDiet();
    /** What the last stat rebuild read ({@link GenomeEffects}); null before the first one. */
    private @Nullable EffectStamp effectStamp;
    /** The hidden colour of each layer, beside the genome ({@link #hiddenColours()}). */
    private HiddenColours hiddenColours = HiddenColours.NONE;
    /** {@link #bodyBox()} and the {@link #SIZE_RATIO} that it was made for; null before the first call. */
    private @Nullable EntityDimensions bodyBox;
    private float bodyBoxRatio;
    /** {@link #bodySpine()} and the species record that it is from; null before the first call. */
    private @Nullable BodySpine bodySpine;
    private @Nullable SpeciesData bodySpineSource;
    /** Both sides: the parts that fill the body box ({@link DinosaurPart#follow}). */
    private final List<DinosaurPart> bodyParts = new ArrayList<>();
    /** Both sides: what meets the body box outside the movement box. */
    private final BodyHits bodyHits = new BodyHits(this);
    /** Server: {@link #isCharging}. */
    private boolean charging;
    /** Server: what blocks are for the body ({@link #blockFilter()}). */
    private final BlockFilter.OfAnimal blockFilter = new BlockFilter.OfAnimal(this);
    /** Server: {@link #sweptBody()}; null before the first call. */
    private @Nullable SweptBody sweptBody;
    /** Server: the leaves and logs that the body breaks on its way. */
    private final BodyBreaks bodyBreaks = new BodyBreaks(this);
    /**
     * Server: the game time of the next natural heal ({@link GenomeEffects#tickRegen}, D922), or
     * {@link GenomeEffects#REGEN_NOT_SET}. Not saved: after a load the first heal comes one
     * interval later.
     */
    private long nextRegenGameTime = GenomeEffects.REGEN_NOT_SET;
    /**
     * Server: the animal was loaded with vanilla's saved health ({@link LivingEntity#TAG_HEALTH}).
     * Every save has the key, so a chunk load, a dimension change and {@code /summon} with data
     * that holds a health set it. An animal spawned from an item with entity data (a spawn egg)
     * sets it too: vanilla saves the fresh animal, merges the item's data in and loads that, so
     * the key holds the default health. {@link #freshSpawn} tells that animal apart. Not saved.
     */
    private boolean healthFromSave;
    /**
     * Server: the {@link LivingEntity#TAG_HEALTH} value of the loaded data, read as vanilla
     * reads it but not cut: vanilla's load cuts it to the maximum the data's attributes give, 20
     * for {@code /summon} with data that holds no attributes, before the first tick sets the
     * species maximum. That tick sets the health from this value ({@link #onFirstServerTick}).
     * Meaningful only while {@link #healthFromSave} is set. Not saved.
     */
    private float savedHealth;
    /**
     * Server: the maximum health that the loaded data gave, or NaN when the data held no maximum
     * health attribute. The first tick keeps the health points that {@link #savedHealth} missed of
     * it, also when the species record changed while the animal was not loaded. Not saved.
     */
    private float savedMax = Float.NaN;
    /**
     * On the server, a spawn egg or {@code /summon} without data runs {@link #finalizeSpawn}.
     * A placed egg skips that step. Spawn set-up runs before an item's entity data is loaded in,
     * and not for a chunk load or {@code /summon} with data. Such an animal starts at full health
     * whatever health the data gave it. Not saved.
     */
    private boolean freshSpawn;
    /**
     * Server: an egg hatch set this new animal's need bars ({@link #setStartingNeeds}), so its
     * first server tick keeps them instead of filling them. Not saved.
     */
    private boolean startingNeedsSet;
    /** Local to this hatch. A loaded baby has no opening to finish. */
    private long eggClimbEnd;
    /** How the lying egg of this hatch opens; null for an egg that stood. */
    private @Nullable LyingEggOpening lyingEgg;
    /** How far this hatchling stands from the middle of that lying egg, in blocks. */
    private float eggCrawlWay;
    /**
     * Server: the loaded data held the hunger, thirst or stamina bar ({@link #HUNGER_BAR_KEY}
     * and the others). The first tick keeps a bar that data gave, as from {@code /summon} with
     * data, and fills the bars it did not give ({@link #fillNeedBars}). The exception is an
     * animal that vanilla's spawn set-up ran for ({@link #freshSpawn}, a spawn egg): its data is
     * vanilla's own save of the fresh animal, so every bar is filled. Not saved.
     */
    private boolean hungerFromSave;
    private boolean thirstFromSave;
    private boolean staminaFromSave;
    public  DinosaurPart head;
    private int staminaDrainTick;
    private int lastEatTime;
    private int lastDrinkTime;
    private int socialDrainTick;
    private int breedingCoolDown = INITIAL_BREEDING_COOLDOWN;
    private int flinchAnimLength;
    /** Server: a teleport sets the place and the yaw of this animal now ({@link #setYRot}). */
    private boolean isTeleporting;
    /** Server: {@link #SCALE_MODE} is fixed, from the save or from the config on the first tick in the level. */
    private boolean scaleModeFixed;
    public DinosaurPart[] subEntities;
    private int cachedDayTime = NO_DAY;
    public boolean isNewDay;
    List<Long> hungerSchedule = new ArrayList<>();
    List<Long> thirstSchedule = new ArrayList<>();

    public Dinosaur(EntityType<? extends Dinosaur> $$0, Level $$1, int flinchAnimLength) {
        super($$0, $$1);
        this.flinchAnimLength = flinchAnimLength;
        this.moveControl = new DinoMoveControl(this);
    }
    //ANIMATION
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        // The legs from the real ground speed (fix P10; GeckoLib's generic walk controller only walks).
        // Blends instead of snaps between animations (fix P12a), and from rest after a stop (RestartableAnimationController).
        // The main controller restarts an animation that plays again (DinoAnimator.set).
        // A clip may have sound keyframes for sounds the mod never registered: no sound plays, the same as 1.20.1, and
        // the log names each once (reportKeyframes). The legs play a clip with none.
        controllers.add(this.animator.newMovementController());
        controllers.add(this.animator.reportKeyframes(new RestartableAnimationController<>("dino_controller",
                DinoAnimator.MAIN_TRANSITION_TICKS, this.animator::main)));
        // Last: it adds the stance to what the others play.
        controllers.add(this.animator.newStanceController());
    }

    /**
     * Client: starts the clips of this animal again when it draws another model than in its last frame, or when a
     * resource reload loaded the files of the model again, so that no clip of the old file plays on. The renderer
     * calls it for each frame, and the owner of a preview animal may too. It must come before GeckoLib takes the state
     * of the clips. No allocation.
     */
    public void restartClipsIfModelChanged() {
        this.animator.restartChangedClips();
    }

    /**
     * Client: returns a clip that the mod makes from the file of the model that this animal draws, or null for the name
     * of any other clip ({@link DinoAnimator#madeClip}). Its model asks at each start of a clip.
     */
    public @Nullable Animation madeClip(String name) {
        return this.animator.madeClip(name);
    }

    /**
     * Client: plays one clip on this animal in place of every other one, or ends that
     * ({@link DinoAnimator#preview}).
     *
     * @param clip  the name of a clip of the model that this animal draws, or null for none
     * @param ticks for how many client ticks it plays; 0 for none
     */
    public void previewClip(@Nullable String clip, int ticks) {
        this.animator.preview(clip, ticks);
    }

    // DEATH

    /**
     * Counts the ticks since the death ({@link LivingEntity#deathTime}, which vanilla saves). At the end of the death
     * clip the server puts a carcass at the animal's place and removes the animal. Vanilla's rule takes 20 ticks for
     * every mob and ends it in a smoke; no smoke here, because the body stays.
     *
     * <p>In the first tick the animal stops its path and all behaviours, each through its own stop, so the attack, eat
     * and sit states go off: a dead animal has no brain tick that would end them. Not in {@link #die}: an animal can
     * die inside its own brain tick.
     */
    @Override
    protected void tickDeath() {
        this.deathTime++;
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        if (this.deathTime == 1) {
            this.getNavigation().stop();
            this.getBrain().stopAll(level, this);
            // The move control, which writes it, no longer ticks.
            this.setReversing(false);
        }
        if (this.deathTime >= this.deathTicks() && !this.isRemoved()) {
            CarcassEntity.spawnFrom(this);
            this.remove(RemovalReason.KILLED);
        }
    }

    /**
     * The ticks from the death to the carcass: until each client that saw the animal die has shown the last frame of
     * the death clip, which is the pose of the carcass, or vanilla's 20 with no clip.
     */
    private int deathTicks() {
        int clipTicks = DinoAnimationLengths.lengthTicks(this.drawnModel(), AnimationChoice.DEAD);
        return clipTicks > 0 ? clipTicks + DEATH_CLIP_LEAD_TICKS : DEATH_TICKS_WITHOUT_CLIP;
    }

    /**
     * The ticks in which this animal gets up: the blend into the clip that its model has for it and
     * the whole clip, or a fixed time.
     */
    int getUpTicks() {
        int clipTicks = DinoAnimationLengths.lengthTicks(this.drawnModel(), AnimationChoice.GET_UP);
        return clipTicks > 0
                ? AnimationChoice.blendTicks(null, AnimationChoice.GET_UP) + clipTicks
                : GET_UP_TICKS_WITHOUT_CLIP;
    }

    /**
     * The ticks in which this animal lies down: the blend into the clip that its model has for it
     * and the whole clip, or a fixed time.
     */
    int lieDownTicks() {
        int clipTicks = DinoAnimationLengths.lengthTicks(this.drawnModel(), AnimationChoice.SIT);
        return clipTicks > 0
                ? AnimationChoice.blendTicks(null, AnimationChoice.SIT) + clipTicks
                : LIE_DOWN_TICKS_WITHOUT_CLIP;
    }

    /** Returns this animal's brain. SmartBrainLib builds it for this animal, so it runs behaviours for a dinosaur. */
    @Override
    @SuppressWarnings("unchecked") // The brain that LivingEntity made for this animal, as vanilla's Villager casts it.
    public Brain<Dinosaur> getBrain() {
        return (Brain<Dinosaur>) super.getBrain();
    }

    /**
     * Returns whether this animal died cooked, so that its carcass gives cooked meat: it was on fire at its death, or
     * its killer's main-hand item has an enchantment that smelts loot, such as Fire Aspect. False for a living animal.
     * The server's only.
     */
    public boolean diedCooked() {
        return this.diedCooked;
    }

    /**
     * Returns the game time at which this animal died, from which its carcass decays: also after a
     * save in its fall. The time of now for an animal that has not died. The server's only.
     */
    long deathGameTime() {
        return this.saveContainer
                .get(DEATH_GAME_TIME_KEY, Codec.LONG)
                .orElse(this.level().getGameTime());
    }

    /** Vanilla's rule for loot that comes out cooked ({@code EntityLootSubProvider.shouldSmeltLoot}). */
    private boolean diesCooked(DamageSource source) {
        return this.isOnFire() || source.getDirectEntity() instanceof LivingEntity attacker
                && EnchantmentHelper.hasTag(attacker.getMainHandItem(), EnchantmentTags.SMELTS_LOOT);
    }

    /**
     * The experience of this animal, by the width of its body, its growth and its species
     * ({@link DeathRules#deathXp}, D967).
     * Vanilla asks for it at the death, only after a player's hit, and gives it.
     */
    @Override
    protected int getBaseExperienceReward(ServerLevel level) {
        return DeathRules.deathXp(this.bodyBox().width(), this.getGrowthFraction(),
                this.getSpeciesData().growth().growthDays(), this instanceof CarnivoreDinosaur,
                NublarConfig.species().deathXpCap());
    }

    /**
     * Returns whether this animal sprints: its walk follows its attack target, and its stamina lets it ({@link
     * DinoMoveControl#isSprint}). How fast its legs go does not count: a brisk walk is no sprint. The server's only.
     */
    public boolean sprints() {
        return this.ownMoveControl().isSprint();
    }

    /** Whether the body stood in the last tick: it moved less than in its slowest walk. The server's only. */
    public boolean stoodInLastTick() {
        return this.getKnownSpeed().horizontalDistance() < STANDING_BLOCKS_PER_TICK;
    }

    /**
     * Whether the clip of a meal or a drink may start: a body that glides on land needs its legs, but one that wades
     * or swims does not. The server's only.
     */
    public boolean standsOrIsInWater() {
        WaterMotion.Mode mode = this.waterMode();
        return mode == WaterMotion.Mode.WADE || mode == WaterMotion.Mode.SWIM || this.stoodInLastTick();
    }

    public boolean isFlinching(){
        return this.entityData.get(IS_FLINCHING_STATE);
    }

    /** Whether a hit, a startle, a call or a watch plays now, which a client shows in place of a drink or a meal. */
    public boolean isInterrupted() {
        return this.isFlinching() || this.oneShot() != OneShotAction.NONE;
    }

    /**
     * How long the flinch state lasts: a positive species value, else the length of the flinch clip of the animal's
     * model (fix P10; the Gallimimus passes 0, which showed its flinch for one tick).
     */
    private int flinchTicks() {
        return AnimationChoice.flinchTicks(this.flinchAnimLength,
                DinoAnimationLengths.lengthTicks(this.drawnModel(), AnimationChoice.FLINCH));
    }

    /** The one-shot action the server plays now, from the synced {@link #ONE_SHOT}. */
    public OneShotAction oneShot() {
        return OneShotAction.byId(this.entityData.get(ONE_SHOT));
    }

    /**
     * Rebuilds the multipart hit parts of a species, such as the head of the Tyrannosaurus. Nothing calls it yet
     * (activation is B26/B27); a part takes the sizes given here unscaled and follows the parent's
     * {@link #getScale()} itself ({@link PartEntity}). The parts of the body box are apart from these
     * ({@link DinosaurPart#follow}).
     */
    public void resetParts(float scale) {}
    public void removeParts() {}
    public void updateParts(){}
    public void updatePart(@Nullable final DinosaurPart part, @NotNull final Dinosaur parent) {}

    //SIZE
    /**
     * The adult scale at {@code SIZE} gene 0 of the model that this animal draws: at it the model has the height that
     * the hitbox of the species is made for. A species class hands the measured value of its own model to
     * {@link #scaleOffsetOfDrawnModel}. Public, as {@link #correctedBaseBox()} is, so that the scale GameTest checks
     * sizes against the species values.
     */
    public abstract float adultScaleOffset();

    /**
     * Returns the render offset of the model that this animal draws. It comes from numbers of the species class, as
     * the hitbox does, and not from the {@code base_height_blocks} of the species file: another value there changes
     * the size ratio of a new size and no box, so a model that followed it would leave its hitbox.
     *
     * @param speciesOffset the offset of the species' own model, for an animal whose skin set has no model of its own
     * @param adultHeight the height of an adult that the numbers of the species class are for, in blocks
     */
    protected final float scaleOffsetOfDrawnModel(float speciesOffset, float adultHeight) {
        SkinState.OwnModel own = this.modelOfSkinSet();
        return own == null ? speciesOffset : own.scaleOffset(adultHeight);
    }

    /**
     * The movement box of an adult of the species' base height, in both size modes: the torso and the legs, with
     * which the animal meets blocks and other entities and for which its paths are planned. Its eyes and its name tag
     * are at the heights of the body box ({@link #adultBodyBox()}), so the eyes can be above it.
     */
    public abstract EntityDimensions correctedBaseBox();

    /**
     * Returns the body box of an adult of the species' base height, the same in both size modes: the size that a
     * player hits and clicks. The same object on every call. A species with one box for both does not override it.
     */
    public EntityDimensions adultBodyBox() {
        return this.correctedBaseBox();
    }

    /**
     * Makes the movement box of a species ({@link #correctedBaseBox()}).
     *
     * @param width  the width, in blocks
     * @param height the height of the torso, in blocks
     * @param body   the body box, which gives the height of the eyes and of the name tag
     */
    protected static EntityDimensions movementBox(float width, float height, EntityDimensions body) {
        return EntityDimensions.scalable(width, height)
                .withEyeHeight(body.eyeHeight())
                .withAttachments(EntityAttachments.builder()
                        .attach(EntityAttachment.NAME_TAG, 0F, body.height(), 0F));
    }

    /**
     * Returns the body box at the size of this animal: with its neck and its head. A player hits and clicks it, and
     * its carcass, its experience and its bite have their size from it. For the box that meets blocks see
     * {@link #getBbWidth()}. An animal with no size yet has the box of an adult. The same object until the size
     * changes, so tick code may call it. Both sides.
     */
    public EntityDimensions bodyBox() {
        float ratio = this.entityData.get(SIZE_RATIO);
        if (this.bodyBox == null || Float.compare(ratio, this.bodyBoxRatio) != 0) {
            this.bodyBoxRatio = ratio;
            this.bodyBox = this.adultBodyBox().scale(Float.isNaN(ratio) ? 1.0F : ratio);
        }
        return this.bodyBox;
    }

    /**
     * Returns {@link #bodyBox()} at the place of this animal, for a distance to food or to another animal. Makes a new
     * object on every call.
     */
    public AABB bodyBoxInWorld() {
        return this.bodyBox().makeBoundingBox(this.position());
    }

    /**
     * Returns the reaches and the trunk of an adult of this species ({@code body.spine}), for a size ratio of 1: a
     * reader multiplies by {@link BodyMass#sizeRatio}. A species with none in its file has a trunk as large as its
     * movement box, and no reach. The same object between two reloads, so tick code may call it. The server's only,
     * as {@link #getSpeciesData()} is.
     */
    public BodySpine bodySpine() {
        SpeciesData data = this.getSpeciesData();
        if (this.bodySpine == null || this.bodySpineSource != data) {
            this.bodySpineSource = data;
            this.bodySpine = data.body().flatMap(SpeciesData.Body::spine).orElseGet(this::spineOfBox);
        }
        return this.bodySpine;
    }

    private BodySpine spineOfBox() {
        EntityDimensions box = this.correctedBaseBox();
        return BodySpine.ofBox(box.width(), box.height());
    }

    /**
     * Returns whether this animal charges now. No animal does in play yet; a test sets it ({@link ChargeFlag}). The
     * server's only.
     */
    public boolean isCharging() {
        return this.charging;
    }

    /**
     * Returns what blocks are for the body of this animal now: leaves that it passes or breaks, and logs that a charge
     * breaks. The same object until its growth, its pace, its species record or the game rule changes, so tick code may
     * call it. The server's only.
     */
    public BlockFilter blockFilter() {
        return this.blockFilter.now();
    }

    /** Returns the tests of the ways of this body, with what they keep of it. The server's only. */
    public SweptBody sweptBody() {
        if (this.sweptBody == null) {
            this.sweptBody = new SweptBody(this);
        }
        return this.sweptBody;
    }

    /** {@link ChargeFlag}: sets whether this animal charges. */
    void setCharging(boolean charging) {
        this.charging = charging;
    }

    /** {@link DinosaurPart}: the parts that fill the body box of this animal, the list itself. */
    List<DinosaurPart> bodyParts() {
        return this.bodyParts;
    }

    /** {@link DinosaurPart}: takes what meets the body box outside the movement box. */
    BodyHits bodyHits() {
        return this.bodyHits;
    }

    /** Client: a part of the body box tells its animal that it is in the world. */
    void addBodyPart(DinosaurPart part) {
        if (!this.bodyParts.contains(part)) {
            this.bodyParts.add(part);
        }
    }

    /**
     * Client: the drawn model's bind-pose size at render scale 1, in blocks, for the renderer's view culling (not a
     * hitbox): the width is twice the largest horizontal distance of any vertex from the model origin, the height is
     * the model's top. Measured from the species' {@code .geo.json}. Each species hands one constant to
     * {@link #boundsOfDrawnModel}, because the renderer reads this for every dinosaur every frame.
     */
    public abstract EntityDimensions modelBounds();

    /**
     * Returns the bounds of the model that this animal draws: the same object on every call.
     *
     * @param speciesBounds the bounds of the species' own model, for an animal whose skin set has no model of its own
     */
    protected final EntityDimensions boundsOfDrawnModel(EntityDimensions speciesBounds) {
        SkinState.OwnModel own = this.modelOfSkinSet();
        return own == null ? speciesBounds : own.bounds();
    }

    /**
     * Returns the top of the standing model at render scale 1, in blocks, for the room that the body needs
     * ({@link BodyRoom}). For the species' own model, the top of {@link #modelBounds()}; a species that keeps more room
     * there for its culling hands its own value to {@link #topOfDrawnModel}.
     */
    protected float standingTop() {
        return this.topOfDrawnModel(this.modelBounds().height());
    }

    /**
     * Returns the top of the standing model that this animal draws: the measured height of the model of its skin set.
     *
     * @param speciesTop the top of the species' own model, for an animal whose skin set has no model of its own
     */
    protected final float topOfDrawnModel(float speciesTop) {
        SkinState.OwnModel own = this.modelOfSkinSet();
        return own == null ? speciesTop : own.height();
    }

    /**
     * Returns the drawn size of this animal against its model: the render offset of the model
     * ({@link #adultScaleOffset()}) times the size ratio in use ({@link #SIZE_RATIO}), in both size modes. An animal
     * with no size yet, such as the one of the Edit preview, is an adult of its skin set
     * ({@link #ratioBeforeFirstSize}). Both sides may call it every frame.
     */
    public float scaleFactor() {
        double ratio = BodyMass.sizeRatio(this);
        return scaleFactor(this.adultScaleOffset(), Double.isNaN(ratio) ? this.ratioBeforeFirstSize() : ratio);
    }

    /** The drawn size against the model: the render offset times the size ratio. */
    static float scaleFactor(float adultOffset, double sizeRatio) {
        return (float) (adultOffset * sizeRatio);
    }

    /** The size ratio of an adult with this animal's size factor ({@link #geneFactors()}) and skin set. */
    private double ratioBeforeFirstSize() {
        double setHeight = this.skinSet().numbers().adultHeightBlocks();
        return ratioBeforeFirstSize(this.geneFactors.factor(GeneInit.SIZE.get()), setHeight, this.skin.baseHeight());
    }

    /** The size ratio of an adult: its size factor times the height of its set against the species' base height. */
    static double ratioBeforeFirstSize(double sizeFactor, double setHeight, double baseHeight) {
        return sizeFactor * (setHeight / baseHeight);
    }

    /**
     * Returns what the renderer scales the model by itself. With {@link #SCALE_MODE} true GeckoLib has already
     * scaled by the {@code SCALE} attribute, which cannot hold every size ratio, so this is the render offset times
     * the rest ({@link MassRules#restFactor}). With it false the attribute is 1 and this is {@link #scaleFactor()}.
     */
    public float handScale() {
        double ratio = BodyMass.sizeRatio(this);
        if (!this.entityData.get(SCALE_MODE) || Double.isNaN(ratio)) {
            return this.scaleFactor();
        }
        return handScale(this.adultScaleOffset(), ratio);
    }

    /** Client: returns {@link #handScale()} as an object for the renderer: the same one until the scale changes. */
    public Float drawnHandScale() {
        float scale = this.handScale();
        if (this.drawnHandScale != scale) {
            this.drawnHandScale = scale;
        }
        return this.drawnHandScale;
    }

    /**
     * Client: returns the reach of the drawn body as {@link #drawnHandScale()} returns the scale.
     *
     * @param reach how far the body reaches from the position of this animal now, in blocks
     */
    public Float drawnReach(float reach) {
        if (this.drawnReach != reach) {
            this.drawnReach = reach;
        }
        return this.drawnReach;
    }

    /** The scale by hand with {@link #SCALE_MODE} true: the render offset times what the attribute does not hold. */
    static float handScale(float adultOffset, double sizeRatio) {
        return adultOffset * (float) MassRules.restFactor(sizeRatio);
    }

    /** The part of the size ratio that the {@code SCALE} attribute does not hold; 1 with no size yet. */
    private float restScale() {
        double ratio = BodyMass.sizeRatio(this);
        return Double.isNaN(ratio) ? 1.0F : (float) MassRules.restFactor(ratio);
    }

    /**
     * Returns this animal's gene factors, {@code (1 + gene % / 100)} times the rolled variation of
     * each gene, from its last stat rebuild ({@link GenomeEffects}). Gene readers take a gene's
     * value from here, never from the genome:
     * {@code animal.geneFactors().factor(GeneInit.SPEED.get())}. One hash look-up, no allocation,
     * so tick and render code may call it. All factors are 1 before the first rebuild.
     */
    public GeneFactors geneFactors() {
        return this.geneFactors;
    }

    /**
     * Returns what this animal's genes make of its behaviour. The server's only: on a client it is
     * {@link GeneTuning#NEUTRAL}. The first read after a reload of the rules rebuilds the stats, and
     * the tuning with them ({@link GenomeEffects#apply}); every other read is two compares, so tick
     * code may call it.
     */
    public GeneTuning tuning() {
        if (!this.level().isClientSide() && this.tuning.reloadCount() != RuleReloads.count()) {
            GenomeEffects.apply(this);
        }
        return this.tuning;
    }

    /** {@link GenomeEffects}: keeps the tuning that a stat rebuild made. */
    void setTuning(GeneTuning tuning) {
        this.tuning = Objects.requireNonNull(tuning, "tuning");
    }

    /** {@link GenomeEffects}: the stamp of the last stat rebuild, or null before the first one. */
    @Nullable EffectStamp effectStamp() {
        return this.effectStamp;
    }

    /** {@link GenomeEffects}: keeps what a stat rebuild read and the gene factors it made. */
    void setGenomeEffects(EffectStamp stamp, GeneFactors factors) {
        this.effectStamp = Objects.requireNonNull(stamp, "stamp");
        this.geneFactors = Objects.requireNonNull(factors, "factors");
    }

    /**
     * {@link GenomeEffects#readFactors}: the gene factors alone; the next growth pass sets every stat, and the next
     * read of the tuning too.
     */
    void setGeneFactorsOnly(GeneFactors factors) {
        this.effectStamp = null;
        this.tuning = GeneTuning.NEUTRAL;
        this.geneFactors = Objects.requireNonNull(factors, "factors");
    }

    /** {@link GrowthPass}: what the growth of this animal keeps between two passes. */
    GrowthPass.State growth() {
        return this.growth;
    }

    /**
     * Returns the next effect of {@link #tuning()} in words, for the Debug Stick: each call the one after that of the
     * call before, and after the last one the first again. The server's only.
     */
    public Component nextTuningLine() {
        TuningLine[] lines = TuningLine.values();
        return lines[this.shownTuningLines++ % lines.length].text(this);
    }

    /**
     * Returns the compound of this animal's save that holds the new keys of the mod (F2.1). A key that this version
     * does not know stays in it.
     */
    public NublarSaveContainer saveContainer() {
        return this.saveContainer;
    }

    /**
     * Returns the need bars and scores of this animal: the same object on every call. The server's only; a client
     * gets the most urgent need ({@link #URGENT_NEED}).
     */
    public NeedState needs() {
        return this.needs;
    }

    /** Returns how pressing the hunger of this animal is. The server's only; a client reads {@link #NEED_BANDS}. */
    public NeedBands.Band hungerBand() {
        return this.hungerBand;
    }

    /** Returns how pressing the thirst of this animal is. The server's only; a client reads {@link #NEED_BANDS}. */
    public NeedBands.Band thirstBand() {
        return this.thirstBand;
    }

    /** Returns how pressing the tiredness of this animal is, by its stamina. The server's only, as the others. */
    public NeedBands.Band staminaBand() {
        return this.staminaBand;
    }

    /**
     * Server: works out again how pressing a need is. Whoever changes its bar or its maximum calls this, and a bar that
     * {@link DinoNeedsUtils} sets has had its call. A reload that moves a line needs none: the rebuild of the stats
     * after it, in the next growth pass at the latest, sets each bar again ({@link GenomeEffects}). On a client this
     * does nothing.
     *
     * @param need the need; {@link UrgentNeed#REST} for the stamina
     */
    public void updateBand(UrgentNeed need) {
        if (this.level().isClientSide()) {
            return;
        }
        SpeciesCoreConfig config = NublarConfig.species();
        switch (need) {
            case HUNGER -> this.setBands(
                    NeedBands.of(DinoNeedsUtils.getCurrentHunger(this), DinoNeedsUtils.getMaxHunger(this),
                            config.hungerWantsLine(), config.hungerUrgentLine()),
                    this.thirstBand, this.staminaBand);
            case THIRST -> this.setBands(this.hungerBand,
                    NeedBands.of(DinoNeedsUtils.getCurrentThirst(this), DinoNeedsUtils.getMaxThirst(this),
                            this.getSpeciesData().carriedOver().uncomfortableThreshold(), config.thirstUrgentLine()),
                    this.staminaBand);
            case REST -> this.setBands(this.hungerBand, this.thirstBand,
                    NeedBands.of(DinoNeedsUtils.getCurrentStamina(this), DinoNeedsUtils.getMaxStamina(this),
                            config.staminaWantsLine(), config.staminaUrgentLine()));
            case NONE -> throw new IllegalArgumentException("no need has no band");
        }
    }

    /** A band that changes is an event: the clients hear of it, and the gates of the ladder are marked. */
    private void setBands(NeedBands.Band hunger, NeedBands.Band thirst, NeedBands.Band stamina) {
        if (hunger == this.hungerBand && thirst == this.thirstBand && stamina == this.staminaBand) {
            return;
        }
        this.hungerBand = hunger;
        this.thirstBand = thirst;
        this.staminaBand = stamina;
        this.entityData.set(NEED_BANDS, (byte) (hunger.id() | thirst.id() << 2 | stamina.id() << 4));
        this.ladderGates.mark();
    }

    /** A command or an effect can change the maximum of a need alone, which moves its band. */
    @Override
    protected void onAttributeUpdated(Holder<Attribute> attribute) {
        super.onAttributeUpdated(attribute);
        if (attribute.value() == AttributesInit.DINO_HUNGER_NEED.get()) {
            this.updateBand(UrgentNeed.HUNGER);
        } else if (attribute.value() == AttributesInit.DINO_THIRST_NEED.get()) {
            this.updateBand(UrgentNeed.THIRST);
        } else if (attribute.value() == AttributesInit.DINO_ENERGY_NEED.get()) {
            this.updateBand(UrgentNeed.REST);
        }
    }

    /**
     * Returns whether this animal is a young lab hatchling with no adult of its species near: it stays round its hatch
     * point ({@link LabHatchling}). The server's only.
     */
    public boolean isAlone() {
        return this.alone;
    }

    /** Server: sets whether this animal is a lone lab hatchling; {@link LabHatchling} calls it. */
    public void setAlone(boolean alone) {
        this.alone = alone;
    }

    /**
     * Client: returns how dark the skin of this animal is baked, 0 for a living animal. The animal that a carcass
     * draws has the carcass's step.
     */
    public int displayTintStep() {
        return this.displayTintStep;
    }

    /** Client: sets how dark the skin of this animal is baked; the renderer of a carcass calls it. */
    public void setDisplayTintStep(int step) {
        this.displayTintStep = step;
    }

    /** Client: returns the last good culling box of this animal, for the renderer: the same object on every call. */
    public CullingMemory cullingMemory() {
        if (this.cullingMemory == null) {
            this.cullingMemory = new CullingMemory();
        }
        return this.cullingMemory;
    }

    /** Client: returns what this animal remembers of its drawing, for the renderer: the same object on every call. */
    public DrawnSkin drawnSkin() {
        if (this.drawnSkin == null) {
            this.drawnSkin = new DrawnSkin();
        }
        return this.drawnSkin;
    }

    /**
     * The box before vanilla's {@code LivingEntity.getDimensions(Pose)} (final on 26.2) scales it by
     * {@link #getScale()} (the {@code SCALE} attribute): the movement box, {@link #correctedBaseBox()}, times the part
     * of the size ratio that the attribute does not hold ({@link #getAgeScale()}). So the box in use is the adult box
     * times the ratio in both size modes, and so is the height of the eyes, which can be above it. In the low pose the
     * box is lower ({@link LowPose}); the server's only, because a client has no species records.
     */
    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        EntityDimensions box = this.correctedBaseBox();
        boolean isLow = pose == Pose.CROUCHING && !this.level().isClientSide();
        return (isLow ? LowPose.boxOf(this, box) : box).scale(this.getAgeScale());
    }

    /**
     * Vanilla looks for water at the eyes only inside this box. So it goes up to eyes that are above
     * the hitbox ({@link #getDefaultDimensions}): else a Velociraptor, a Dilophosaurus and a
     * Brachiosaurus would not drown. But it does so only when one fluid reaches from the hitbox up
     * to the eyes: vanilla also takes from this box whether the animal is in water or lava, and a
     * lake over the ceiling of a tunnel does not touch an animal in the tunnel.
     */
    @Override
    public @Nullable AABB getFluidInteractionBox() {
        AABB box = super.getFluidInteractionBox();
        double eyeY = this.getEyeY();
        if (box == null || eyeY <= box.maxY || !this.isOneFluidBetween(box.maxY, eyeY)) {
            return box;
        }
        return box.setMaxY(eyeY);
    }

    /**
     * Whether one fluid fills each cell of the middle column from one height to a higher one. That
     * is the column in which vanilla looks for the eyes. Out of a fluid it reads one cell.
     */
    private boolean isOneFluidBetween(double lowY, double highY) {
        BlockPos.MutableBlockPos cell =
                new BlockPos.MutableBlockPos(this.getBlockX(), Mth.floor(lowY), this.getBlockZ());
        FluidState lowest = this.level().getFluidState(cell);
        if (lowest.isEmpty()) {
            return false;
        }
        int lastY = Mth.floor(highY);
        for (int y = cell.getY() + 1; y <= lastY; y++) {
            FluidState fluid = this.level().getFluidState(cell.setY(y));
            if (!fluid.getType().isSame(lowest.getType())) {
                return false;
            }
        }
        return true;
    }

    /**
     * For eyes above the hitbox ({@link #getDefaultDimensions}) vanilla's test runs at the eye
     * height of the box: the animal walks by its box, so it goes under a roof that its eyes are in,
     * and that must not hurt it.
     */
    @Override
    public boolean isInWall() {
        if (this.noPhysics || this.isSleeping() || this.getEyeHeight() <= this.getBbHeight()) {
            return super.isInWall();
        }
        double width = this.getBbWidth() * IN_WALL_WIDTH_SHARE;
        Vec3 eyes = this.position().add(0, this.getBbHeight() * VANILLA_EYE_SHARE, 0);
        AABB eyeBox = AABB.ofSize(eyes, width, IN_WALL_HEIGHT, width);
        return this.level().collidesWithSuffocatingBlock(this, eyeBox);
    }

    /**
     * Server: gives the attribute and the box the size ratio in use. With {@link #SCALE_MODE} true the
     * {@code SCALE} attribute's base value becomes the ratio inside vanilla's limits
     * ({@link MassRules#scaleAttribute}); with it false it is vanilla's 1.0. Vanilla does the rest:
     * {@code Attributes.SCALE} is client-syncable, {@code LivingEntity.getScale()} reads it,
     * {@code getDimensions(Pose)} scales the box by it, {@code onAttributeUpdated} refreshes the dimensions, and the
     * base value is saved and restored with the entity's attributes. Only {@link #commitSize} calls this. It does not
     * call {@link #resetParts}: those parts follow the parent's scale themselves, and nothing creates them before
     * B26/B27. The parts of the body box take the new size at the end of the tick ({@link DinosaurPart#follow}).
     */
    void updateScale() {
        DinoNeedsUtils.setBaseValue(this, Attributes.SCALE, this.entityData.get(SCALE_MODE)
                ? MassRules.scaleAttribute(BodyMass.sizeRatio(this)) : 1.0D);
        this.refreshDimensions();
    }

    /**
     * Server: the one way to change the size in use. It sets the height in use, the synced size ratio, the
     * {@code SCALE} attribute and the box, then what follows from them: the two knockback resistances (the mass) and
     * the step height (the box). It does not test for room; the growth pass does before it calls this.
     *
     * @param heightBlocks the new height in use, in blocks
     */
    void commitSize(double heightBlocks) {
        GrowthPass.commit(this, heightBlocks);
    }

    /**
     * Never moves the animal. Vanilla moves an entity whose box grew into free space, for a box of at most 4 x 4
     * blocks. {@link GrowthPass} does this before the size changes, for a body of any size and with room for the
     * head, so a second move could only take the animal out of the place that was tested.
     */
    @Override
    public boolean fudgePositionAfterSizeChange(EntityDimensions previousDimensions) {
        return false;
    }

    /** Returns whether the size in use may grow now; the room test of the growth pass asks it. Always true here. */
    protected boolean sizeMayChange() {
        return true;
    }

    /**
     * The growth-step hook: runs on the server at the end of a growth pass in which the size or a stat of this
     * animal got a new value: about 1,000 times in the growth of an animal ({@link GrowthCurve#statFraction}), and
     * for an adult only after a reload or a new genome.
     *
     * <p>It also runs in {@link #prepareSpawn}, before the animal is in the world. A bred young has no place yet at
     * that time: its position is still 0, 0, 0. So a line here must not read blocks or neighbours.
     */
    protected void onGrowthStep() {
        PathCosts.invalidate(this);
        this.blockFilter.forget();
    }

    /**
     * Runs on the server at the end of every growth pass, each {@link GrowthCurve#PASS_TICKS} ticks.
     *
     * <p>It also runs in {@link #prepareSpawn}, before the animal is in the world. A bred young has no place yet at
     * that time: its position is still 0, 0, 0. So a line here must not read blocks or neighbours.
     */
    protected void afterGrowthPass() {
        LabHatchling.tick(this);
        RaisedToAdult.tick(this);
        VitiligoWatch.tick(this);
    }

    /**
     * Server: returns the factor on the chance that this animal gets vitiligo on the present day. No dinosaur has
     * stress yet, so the factor is 1. The growth pass of an adult asks it every {@link GrowthCurve#PASS_TICKS} ticks.
     */
    protected double vitiligoStressFactor() {
        return 1.0D;
    }

    /**
     * Server: runs changes that can give this animal another maximum health, and keeps the number of its missing
     * health points: a wound stays as large as it was, and a rise of the maximum raises the health by the same
     * points ({@link HealthRules#keepMissing}). The health is set one time, after the last change: a call inside a
     * running call only runs its changes.
     *
     * @param changes the changes; they must not set the health
     */
    public void withHealthKept(Runnable changes) {
        float maxBefore = this.getMaxHealth();
        this.healthKeepers++;
        try {
            changes.run();
        } finally {
            this.healthKeepers--;
        }
        float maxAfter = this.getMaxHealth();
        if (this.healthKeepers == 0 && maxAfter != maxBefore) {
            this.setHealth(HealthRules.keepMissing(this.getHealth(), maxBefore, maxAfter));
        }
    }

    /**
     * Server: decides the size mode of an animal that has none: {@link NublarConfig#useScaleAttribute()}, read one
     * time per animal. The mode is saved, so the config is never read again for this animal.
     */
    void fixScaleMode() {
        if (!this.scaleModeFixed) {
            this.entityData.set(SCALE_MODE, NublarConfig.useScaleAttribute());
            this.scaleModeFixed = true;
        }
    }

    /**
     * Server, the animal's first tick in the level. This is the add-to-level hook: on 26.2 common code has no
     * add-to-level method an entity can override (vanilla has none; NeoForge's {@code onAddedToLevel} is not visible
     * in common). An animal with no size mode takes it here ({@link #fixScaleMode}). Then the first growth pass sets
     * the age, the stage, the stats and the size for the record, the genome and the growth fraction
     * ({@link GrowthPass#run}); an animal that already has its size ({@link GrowthPass#firstSize}) keeps it while it
     * has no room to grow. The health comes after it ({@link #setStartingHealth}). A dead animal runs no pass, here
     * or later: a carcass does not grow.
     * Any animal's hunger, thirst and stamina that its data did not hold start full
     * ({@link #fillNeedBars}), unless a hatch set them ({@link #setStartingNeeds}):
     * {@code /summon} loads an animal with no saved bars. A new animal starts its first day here
     * ({@link #startFirstDay}).
     * Last, an animal with little water left is thirsty again
     * ({@link DinoNeedsUtils#updateThirstyFlag}), one that wants food is hungry again, and one with
     * little stamina is tired again ({@link #restoreTiredFlag}).
     */
    private void onFirstServerTick() {
        this.fixScaleMode();
        if (!this.isDeadOrDying()) {
            GrowthPass.run(this);
        }
        this.setStartingHealth();
        // Apart from the health rule: /summon with a health but no bars must not keep bars of 0.
        if (!this.startingNeedsSet) {
            this.fillNeedBars();
        }
        if (this.freshSpawn || this.cachedDayTime == NO_DAY) {
            this.startFirstDay();
        }
        // The memory is not saved, and a load on the day of the save can have no thirst time left
        // that sets it.
        DinoNeedsUtils.updateThirstyFlag(this);
        // Before the tired flag: the brain ticks before the needs code of this tick, and a hungry, tired animal eats
        // from a carcass before it lies down.
        DinoNeedsUtils.updateHungryFlag(this);
        this.restoreTiredFlag();
    }

    /**
     * Sets the {@code IS_TIRED} memory, which starts the rest, for an animal that is tired
     * ({@link DinoNeedsUtils#isTired}). The memory is not saved, and only a drain while the animal
     * walks sets it: without this, a hunter that was saved in its rest stood up at the load and
     * could hunt at once.
     */
    private void restoreTiredFlag() {
        if (DinoNeedsUtils.isTired(this)) {
            BrainUtil.setMemory(this, MemoryModuleTypeInit.IS_TIRED.get(), true);
            this.ladderGates.mark();
        }
    }

    /**
     * The first tick's health. An animal that died before this tick (/summon, then /kill in the
     * same tick) keeps its health: a health set here would let {@code isAlive()} hold again. A new
     * animal starts at its maximum: one that vanilla's spawn set-up ran for ({@link #freshSpawn}),
     * or one not loaded with a saved health ({@link #healthFromSave}; a breed, a GameTest spawn).
     * An animal whose data held its maximum health ({@link #savedMax}) keeps the points that it
     * missed of it. Any other animal takes its saved health ({@link #savedHealth}), at most the
     * maximum: {@code /summon} with a health of 30 keeps 30 on a 35-health species.
     */
    private void setStartingHealth() {
        if (this.isDeadOrDying()) {
            return;
        }
        if (this.freshSpawn || !this.healthFromSave) {
            this.setHealth(this.getMaxHealth());
        } else if (!Float.isNaN(this.savedMax)) {
            this.setHealth(HealthRules.keepMissing(this.savedHealth, this.savedMax, this.getMaxHealth()));
        } else {
            // setHealth cuts it to the maximum of the species at this age.
            this.setHealth(this.savedHealth);
        }
    }

    /**
     * Fills need bars to their maximums: every bar after vanilla's spawn set-up
     * ({@link #freshSpawn}: a spawn egg's data is vanilla's own save of the fresh animal, so its
     * bars are not chosen, as with its health), else each bar that the loaded data did not hold,
     * so {@code /summon} with data keeps the bars it sets. A real save and a dimension change hold
     * all three bars, so such an animal keeps them, a bar of 0 too. A structure template holds
     * them as well, but one placed with entity finalising
     * ({@code StructurePlaceSettings.setFinalizeEntities}) runs vanilla's spawn set-up after the
     * load, so its animal counts as a fresh spawn and every bar is filled. The stamina maximum is
     * the species' {@code energy}, so this runs after the first growth pass.
     */
    private void fillNeedBars() {
        if (this.freshSpawn || !this.hungerFromSave) {
            DinoNeedsUtils.setCurrentHunger(this, DinoNeedsUtils.getMaxHunger(this));
        }
        if (this.freshSpawn || !this.thirstFromSave) {
            DinoNeedsUtils.setCurrentThirst(this, DinoNeedsUtils.getMaxThirst(this));
        }
        if (this.freshSpawn || !this.staminaFromSave) {
            DinoNeedsUtils.setCurrentStamina(this, DinoNeedsUtils.getMaxStamina(this));
        }
    }

    /**
     * Notes that vanilla's spawn set-up runs for this animal ({@link #freshSpawn}), then runs it
     * and gives the animal its size, before a player can see it ({@link GrowthPass#firstSize}).
     * {@code EntityType.create} calls this before it loads an item's entity data into the animal.
     */
    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level,
                                                  DifficultyInstance difficulty,
                                                  EntitySpawnReason spawnReason,
                                                  @Nullable SpawnGroupData groupData) {
        this.freshSpawn = true;
        SpawnGroupData group = super.finalizeSpawn(level, difficulty, spawnReason, groupData);
        this.keepShownCrest();
        GrowthPass.firstSize(this);
        return group;
    }

    /**
     * Server: a new animal without a genome keeps the crest that its UUID shows ({@link
     * CloneRoll#ofShownCrest}). It counts for its size, and its young can get it. The genome of a
     * loaded animal stays as it is.
     */
    private void keepShownCrest() {
        if (this.getDinoData().getBaseDino() == null
                && CrestLook.isCrested(EntityType.getKey(this.getType()))) {
            // /summon loads empty data first, and that load gave the animal a size.
            GrowthPass.dropSize(this);
            this.entityData.set(
                    DINO_DATA, CloneRoll.ofShownCrest(this.getType(), this.getUUID()));
        }
    }

    /**
     * A new {@link #SCALE_MODE} or {@link #SIZE_RATIO} changes the box: the client refreshes it here, as vanilla
     * {@code AgeableMob} does for its baby flag, because the {@code SCALE} attribute may keep its value (at its
     * limit, or with the mode off). The server refreshes the box itself ({@link #updateScale}).
     * A new genome on a client (a {@link DinoData} that is not equal to the one before) rebuilds
     * the gene factors ({@link GenomeEffects#refreshFactors}), so the client's reads match the
     * server's. A genome changed in place and set again is the same value, and rebuilds nothing.
     */
    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
        super.onSyncedDataUpdated(accessor);
        if (SCALE_MODE.equals(accessor)) {
            this.refreshDimensions();
        } else if (SIZE_RATIO.equals(accessor) && this.level().isClientSide()) {
            this.refreshDimensions();
        } else if (DINO_DATA.equals(accessor) && this.level().isClientSide()) {
            GenomeEffects.refreshFactors(this);
        } else if (IS_SWIMMING_STATE.equals(accessor)) {
            this.swimEdge.onUpdate(this.entityData.get(IS_SWIMMING_STATE));
        } else if (REVERSING.equals(accessor)) {
            this.reverseEdge.onUpdate(this.entityData.get(REVERSING));
        } else if (STEP_STATE.equals(accessor) && this.level().isClientSide()) {
            this.animator.takeStepState(this.entityData.get(STEP_STATE));
        }
    }

    // WATER

    /**
     * Returns how this animal moves through the place where it is: on land, wading or swimming.
     * {@code UNSET} until its first tick after a spawn or a load. The server's only: a client reads
     * {@link #IS_SWIMMING_STATE}.
     */
    public WaterMotion.Mode waterMode() {
        return this.water.mode();
    }

    /**
     * Returns the water at the feet of this animal, as the last probe saw it: at most 4 ticks old
     * while the animal is in water. A column with no water before the first probe. The server's
     * only.
     */
    public WaterMotion.Column waterColumn() {
        return this.water.column();
    }

    /** Returns the height of the top of the water at its feet, as {@link #waterColumn} has it. */
    public double waterTopY() {
        return this.water.column().waterTopY();
    }

    /**
     * Returns whether this animal swam until it was tired, so that it stays out of deep water. The
     * server's only.
     */
    public boolean isWaterTired() {
        return this.water.isTired();
    }

    /** Server: sets whether this animal is tired of swimming. It is saved. */
    public void setWaterTired(boolean tired) {
        if (tired != this.water.isTired()) {
            this.water.setTired(tired);
            this.ladderGates.mark();
        }
    }

    /**
     * Returns whether this animal is too worn out to get up for food or water: its stamina is below the line now, or it
     * is tired from a swim. It does not ask the memory {@code IS_TIRED}, which a rest keeps until it ends. The server's
     * only.
     */
    public boolean isWornOut() {
        return DinoNeedsUtils.isTired(this) || this.isWaterTired();
    }

    /**
     * Returns whether this animal looks for a bank or swims to one now, because it is tired. Its
     * walks to food and water wait for that time. It is not saved. The server's only.
     */
    public boolean seeksBank() {
        return this.seeksBank;
    }

    /** Server: sets whether this animal is on its way to a bank. Only {@link SeekBank} sets it. */
    public void setSeeksBank(boolean seeksBank) {
        this.seeksBank = seeksBank;
    }

    /**
     * Returns by how much this animal swims faster than its calm pace, 1 for a calm swim. The
     * server's only.
     */
    public double swimFactor() {
        return this.water.swimFactor();
    }

    /**
     * Server: sets the swim speed against the calm pace.
     *
     * @param factor the factor, 1 or more
     */
    public void setSwimFactor(double factor) {
        this.water.setSwimFactor(factor);
    }

    /**
     * Returns the edge that tells a client's effects when this animal starts and stops to swim: the
     * same object on every call.
     */
    public SyncedEdge<Boolean> swimEdge() {
        return this.swimEdge;
    }

    /** Vanilla's speed factor of the block under the feet, for the own step of the animal. */
    double soilFactor() {
        return this.getBlockSpeedFactor();
    }

    /** {@link SwimTravel}: what the water rules of this animal keep between two ticks. */
    SwimTravel.State water() {
        return this.water;
    }

    /** Vanilla looks for water at the body here; then the server sets the mode of this tick. */
    @Override
    public void baseTick() {
        super.baseTick();
        if (!this.level().isClientSide()) {
            SwimTravel.updateMode(this);
        }
    }

    /**
     * The one place that moves this animal, once a tick: by the motion that a running move
     * operation chose for this tick; else by what pushes it, as vanilla or the swim step moves
     * that, with the own step of the animal in the same move ({@link DinoMoveControl#joinStep}).
     * Vanilla's forward input moves no dinosaur.
     */
    @Override
    public void travel(Vec3 input) {
        DinoMoveControl control = this.ownMoveControl();
        Vec3 operationMotion = control.takeOperationMotion();
        if (operationMotion != null) {
            SwimTravel.breakCovers(this, operationMotion);
            this.setDeltaMovement(operationMotion);
            this.move(MoverType.SELF, operationMotion);
            control.afterOperationMove();
            return;
        }
        control.beginTravel();
        if (this.waterMode() == WaterMotion.Mode.SWIM) {
            SwimTravel.swim(this, control.step());
        } else {
            SwimTravel.breakCovers(this, this.getDeltaMovement().add(control.step()));
            super.travel(Vec3.ZERO);
        }
        control.endTravel();
    }

    /**
     * Each move of the body, also a push. The control adds the own step of the animal, and settles whether it may step
     * up. A charge takes the logs in its way away before both look at the blocks, and the leaves that the body touches
     * break after the move ({@link BodyBreaks}).
     */
    @Override
    public void move(MoverType type, Vec3 outside) {
        DinoMoveControl control = this.ownMoveControl();
        Vec3 motion = control.joinStep(type, outside);
        this.bodyBreaks.beforeMove(type, motion);
        Vec3 from = this.position();
        boolean refusedBefore = control.beginMove(type, motion);
        try {
            super.move(type, motion);
        } finally {
            control.endMove(refusedBefore);
        }
        if (motion != outside) {
            control.afterStep(outside, from);
        }
        this.bodyBreaks.afterMove(type);
    }

    /** Returns this animal's own control. {@link #getMoveControl} gives that of a mob that it rides. */
    public DinoMoveControl ownMoveControl() {
        return (DinoMoveControl) this.moveControl;
    }

    /** {@link SwimTravel#swim}: vanilla's one step in water, without its gravity. */
    void travelInWaterWithNoGravity() {
        this.travelInWater(Vec3.ZERO, 0, false, this.getY());
    }

    /**
     * The step height of this animal. Only while a swim step moves it, at most up to the surface of
     * the water. Only while it walks into a fence, a wall or a block with a gap, 0 ({@link
     * DinoMoveControl#beginMove}).
     */
    @Override
    public float maxUpStep() {
        double limit = this.ownMoveControl().refusesStep() ? 0 : this.water.stepLimit();
        return (float) Math.min(super.maxUpStep(), limit);
    }

    /** Returns what owns the body of this animal now, such as a jump. The server's only. */
    public MoveOperation moveOperation() {
        return this.ownMoveControl().moveOperation();
    }

    /** Returns whether a jump, a climb out of the water or a walk backward has the body now. */
    public boolean isInMoveOperation() {
        return this.moveOperation() != MoveOperation.NONE;
    }

    /** Whether the climb out of the water moves this animal now. It still swims until it is out. */
    public boolean isClimbingOut() {
        return this.moveOperation() == MoveOperation.CLIMB_OUT;
    }

    /** A wading animal walks on the ground under the water, as on land. */
    @Override
    protected boolean shouldTravelInFluid(FluidState fluidState) {
        return this.waterMode() != WaterMotion.Mode.WADE && super.shouldTravelInFluid(fluidState);
    }

    /** The current does not move a wading animal. */
    @Override
    public boolean isPushedByFluid() {
        return this.waterMode() != WaterMotion.Mode.WADE && super.isPushedByFluid();
    }

    /** Whether a move operation or the swim step sets the height of the body, and not a jump. */
    private boolean isHeightTaken() {
        return this.waterMode() == WaterMotion.Mode.SWIM || this.isInMoveOperation();
    }

    @Override
    public void jumpFromGround() {
        if (!this.isHeightTaken()) {
            super.jumpFromGround();
        }
    }

    /**
     * Stops the jump of the move control at its input. The two loaders have different methods for a
     * jump in water, so an override of vanilla's {@code jumpInLiquid} does nothing on NeoForge. The
     * jump control calls this in each tick, before vanilla reads the flag. It also stops the hop
     * that vanilla asks for in leaves that the animal walks through.
     */
    @Override
    public void setJumping(boolean jump) {
        super.setJumping(jump && !this.isHeightTaken() && !LeafShapes.isNeedlessHop(this));
    }

    /** Vanilla's test, but the look goes through leaves, and each leaf block shortens it. */
    @Override
    public boolean hasLineOfSight(
            Entity target, ClipContext.Block blocks, ClipContext.Fluid fluids, double targetY) {
        return LeafShapes.hasLineOfSight(this, target, blocks, fluids, targetY);
    }

    /**
     * Vanilla makes a boat solid for each entity. Not for a big dinosaur in water ({@link
     * SwimTravel#pushesPast}).
     */
    @Override
    public boolean canCollideWith(Entity other) {
        return !SwimTravel.pushesPast(this, other) && super.canCollideWith(other);
    }

    /**
     * Vanilla's test, and also true for a boat that this animal goes through ({@link
     * SwimTravel#pushesPast}), which does not ride it. In its own tick a boat pushes each entity
     * that touches it, by 0.05 blocks, but not one that has the boat as a passenger ({@code
     * AbstractBoat.tick}). A swim stroke is only 0.02, so with that push a boat would stop the
     * swimmer. No other vanilla code asks a mob this about a boat that does not ride it.
     */
    @Override
    public boolean hasPassenger(Entity other) {
        return super.hasPassenger(other) || SwimTravel.pushesPast(this, other);
    }

    /**
     * Vanilla's rule, but no animal rides a boat that is not wider than its body. A boat picks up what touches it by
     * the width of the movement box, which would let a larger Gallimimus in.
     */
    @Override
    protected boolean canRide(Entity vehicle) {
        return !(vehicle instanceof AbstractBoat boat && SwimTravel.isTooWideFor(this, boat)) && super.canRide(vehicle);
    }

    // THE WAY BACKWARD

    /**
     * Returns the edge that tells a client's effects when this animal starts and stops to walk
     * backward: the same object on every call.
     */
    public SyncedEdge<Boolean> reverseEdge() {
        return this.reverseEdge;
    }

    /** Server: tells the clients whether this animal walks backward on its way. */
    void setReversing(boolean isReversing) {
        this.entityData.set(REVERSING, isReversing);
    }

    // GROWTH

    /**
     * Returns the growth fraction of this animal, 0 at birth to 1 for an adult: the time since its birth stamp on the
     * {@link GrowthClock} against the growth days of its species. Both sides compute it, and nothing counts per tick.
     * An animal with no birth stamp yet is born now when vanilla calls it a baby, else it is adult. It allocates
     * nothing.
     *
     * <p>The server's value is right in every tick. A client takes the growth days from the synced species
     * projection, and gives 1 with none. After a reload that changes the growth days, its value can be off until the
     * animal's next growth pass has sent the new birth stamp ({@link GrowthPass#followGrowthTime}): up to 8 ticks and
     * the send time. For a dead animal, which runs no pass, it stays off. Use it on a client only where that does no
     * harm. The size, the stage and the sign of vanilla's age are synced values of their own.
     *
     * <p>A dead animal keeps the fraction of its death ({@link GrowthPass#stopAge}).
     *
     * @return the fraction, held in 0 to 1
     */
    public double getGrowthFraction() {
        if (!GrowthPass.hasBirthStamp(this)) {
            return this.isBaby() ? 0.0D : 1.0D;
        }
        long frozenAge = this.entityData.get(FROZEN_AGE);
        long ageTicks = frozenAge >= 0 ? frozenAge
                : GrowthClock.now(this.level()) - this.entityData.get(BIRTH_STAMP);
        return GrowthCurve.fractionOfAge(ageTicks, this.growthTicks());
    }

    /**
     * The ticks from birth to adult that the age belongs to: on the server those of the last growth pass, on a client
     * those of the synced record; 0, which gives a fraction of 1, on a client with none.
     */
    private long growthTicks() {
        if (!this.level().isClientSide()) {
            return this.growth.growthTicks();
        }
        SpeciesProjection projection = speciesProjection(this.getType());
        return projection == null ? 0 : GrowthCurve.growthTicks(projection.growthDays());
    }

    /** Returns whether this animal is in the young band: at most half grown. Both sides. */
    public boolean isYoung() {
        return GrowthCurve.isYoung(this.getGrowthFraction());
    }

    /** Returns whether this animal is in the adult band: more than three quarters grown. Both sides. */
    public boolean isAdult() {
        return GrowthCurve.isAdult(this.getGrowthFraction());
    }

    /**
     * Returns the value of a stat in use now: the species value times the gene, the growth and the rolled variation,
     * with any effect on the animal. It reads the attribute of the stat.
     *
     * @param stat the stat
     * @return the attribute's value
     */
    public double getEffectiveStat(Stat stat) {
        return this.getAttributeValue(switch (stat) {
            case HEALTH -> Attributes.MAX_HEALTH;
            case ATTACK -> Attributes.ATTACK_DAMAGE;
            case DEFENSE -> Attributes.ARMOR;
            case SPEED -> Attributes.MOVEMENT_SPEED;
            case ENERGY -> BuiltInRegistries.ATTRIBUTE.wrapAsHolder(AttributesInit.DINO_ENERGY_NEED.get());
        });
    }

    /**
     * Server: gives this animal the age of a growth fraction, then runs a growth pass. It also does
     * so with {@code growth.enabled} off.
     *
     * @param fraction the growth fraction, held in 0 to 1
     */
    public void setGrowthFraction(double fraction) {
        GrowthPass.setAge(this, fraction);
        GrowthPass.run(this);
    }

    /**
     * Server: moves the birth of this animal back in time, as if the time had passed, then runs a growth pass. With
     * {@code growth.enabled} off time does not make an animal older, so the animal keeps its age.
     *
     * @param ticks the ticks that the animal gets older by; a negative value makes it younger
     */
    public void shiftBirthStamp(long ticks) {
        GrowthPass.resolveBirthStamp(this);
        // The ticks count at the pace of now, also right after a reload.
        GrowthPass.followGrowthTime(this);
        GrowthPass.addAge(this, ticks);
        GrowthPass.run(this);
    }

    /** Vanilla never makes a dinosaur older: its age follows the birth stamp ({@link GrowthPass}). */
    @Override
    public boolean canAgeUp() {
        return false;
    }

    /** Does nothing: food does not make a dinosaur older. */
    @Override
    public void ageUp(int seconds, boolean forced) {
    }

    /**
     * How far outside its hitbox the crosshair still picks this animal, so that a hatchling of 5 cm can be clicked
     * ({@link #pickRadius}).
     */
    @Override
    public float getPickRadius() {
        return pickRadius(this.getBbWidth());
    }

    /**
     * Returns the margin that makes a click target at least a quarter block wide.
     *
     * @param boxWidth the width of the hitbox, in blocks
     * @return the margin on each side, in blocks; 0 for a box that is wide enough
     */
    public static float pickRadius(float boxWidth) {
        return Math.max(0, (MIN_PICK_WIDTH - boxWidth) / 2);
    }

    /**
     * Vanilla's rule for the body box, with a least distance ({@link CullingMemory#drawDistance}): by its box alone a
     * hatchling would vanish a few blocks away.
     */
    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        EntityDimensions box = this.bodyBox();
        // The mean of the three sides, as AABB.getSize has it.
        double meanSide = (2.0 * box.width() + box.height()) / 3;
        double limit = CullingMemory.drawDistance(meanSide, getViewScale());
        return distance < limit * limit;
    }

    //MAIN DATA GETTERS
    public DinoData getDinoData() {
        return this.entityData.get(DINO_DATA);
    }

    /** The name by the look of the animal: a Sorna Velociraptor is a Velociraptor galtuul. */
    @Override
    protected Component getTypeName() {
        return ScientificNames.of(this.getType(), this.getDinoData(), this.getUUID());
    }

    /** Returns the synced species projection, or null before sync or for a missing species. */
    public static @Nullable SpeciesProjection speciesProjection(EntityType<?> type) {
        return SpeciesRegistry.projection(type);
    }

    /**
     * Client: returns how this species spends its time while it stands, as the server sent it, or
     * the default before the first sync. No allocation.
     */
    public IdleHabits idleHabits() {
        SpeciesProjection projection = speciesProjection(this.getType());
        return projection == null ? IdleHabits.DEFAULT : projection.idle();
    }

    /**
     * Server: returns the egg model of a species from its record, or the normal model for null and
     * for an unknown species. The projection is the client's copy; a dedicated server has none.
     */
    public static Identifier serverEggModel(@Nullable EntityType<?> type) {
        SpeciesData species = type == null ? null : SpeciesRegistry.records().get(type);
        return species == null ? EggModels.NORMAL : EggModels.orDefault(species.look().eggModel());
    }

    /** Server: returns whether a data pack has a record of the species; null has none. */
    public static boolean hasSpeciesRecord(@Nullable EntityType<?> type) {
        return type != null && SpeciesRegistry.records().containsKey(type);
    }

    /**
     * Returns this animal's species record, {@link SpeciesRegistry#get} for its type, read again
     * only after a data pack load or reload (a new {@link SpeciesRegistry#generation()}). Never
     * null: a species with no record gets the fallback. Between reloads it is two field reads and
     * an int compare, with no allocation, so tick code may call it.
     *
     * <p>Server only: on a client this returns the fallback or a stale local load. Only a local
     * data pack load fills the records, so a client of a dedicated server never has the server's
     * records; client code must not decide anything from them.
     *
     * @return the species record of the current load
     */
    public SpeciesData getSpeciesData() {
        // The generation first: read after the record, a reload between the two reads would keep
        // the old record under the new generation until the next reload.
        int generation = SpeciesRegistry.generation();
        SpeciesData data = this.speciesData;
        if (data == null || this.speciesDataGeneration != generation) {
            data = SpeciesRegistry.get(this.getType());
            this.speciesData = data;
            this.speciesDataGeneration = generation;
        }
        return data;
    }

    /**
     * Returns the skin set that this animal wears: the Variant pick of its genome among the sets of its species. An
     * animal with no pick has the base set, and so has one whose set is gone; its genome keeps the id. Both sides: the
     * server reads the species record, a client what the server sent of it. Before the first species sync a client has
     * the base set of {@link SpeciesData#FALLBACK}. No allocation while the species data and the pick stay the same, so
     * tick and render code may call it.
     */
    public SkinSet skinSet() {
        return this.level().isClientSide()
                ? this.skin.onClient(speciesProjection(this.getType()), this.skinSetId())
                : this.skin.onServer(this.getSpeciesData(), this.skinSetId());
    }

    /**
     * Returns the size, movement and body values of this animal: those of its species, each replaced by the one that
     * its skin set names (D795). Rules that a skin set can change read them here, not from {@link #getSpeciesData()}.
     * No allocation. Server only, as {@link #getSpeciesData()} is.
     */
    public SkinProfile skinProfile() {
        return SkinSets.profile(this.getSpeciesData(), this.skinSetId());
    }

    /**
     * Returns whether this animal shows a condition of its pigment genes, such as an albino, on its body or on the
     * second half of a chimera. The colour of the condition is in its skin, and so are its closed eyelids. Both
     * sides, with no allocation.
     */
    public boolean showsPigmentCondition() {
        return VitiligoRoll.showsCondition(this.getDinoData());
    }

    /** The id of the skin set in the genome; the species may not have it. */
    private String skinSetId() {
        return this.getDinoData().lookChoices().phenotype().modelVariant();
    }

    /**
     * The model of the skin set; null when the set draws on the model of the species. A client that lacks a file of the
     * set draws the base set in its place ({@link BrokenSkinSets}), so it has null then too: the size, the space and
     * the clips are always those of the model that is drawn.
     */
    private SkinState.@Nullable OwnModel modelOfSkinSet() {
        String set = this.skinSet().id();
        SkinState.OwnModel own = this.skin.ownModel();
        boolean isBroken = own != null && this.level().isClientSide()
                && BrokenSkinSets.has(EntityType.getKey(this.getType()), this.getDinoData().gender(), set);
        return isBroken ? null : own;
    }

    /**
     * Returns the name of the model file and of the animation file that this animal draws, such as
     * {@code projectnublar:velociraptor}: the model of its skin set, else the one of its species
     * ({@link #speciesModel()}), as on a client that lacks a file of the set. Whoever asks for a clip or for the
     * length of a clip asks by this name. Both sides, with no allocation.
     */
    public Identifier drawnModel() {
        SkinState.OwnModel own = this.modelOfSkinSet();
        return own == null ? this.speciesModel() : own.files();
    }

    /**
     * Returns the name of the model files that this animal has with the base set of its species. An animal whose skin
     * set is broken draws this model. Both sides, with no allocation.
     */
    public Identifier modelOfSpecies() {
        return this.speciesModel();
    }

    /**
     * Returns the measured legs of the model that this animal draws, else those of its species: on four legs for one
     * that also goes on two. Null for a species that is not measured.
     */
    public @Nullable WalkLegs walkLegs() {
        return WalkLegs.of(this.drawnModel().getPath(), EntityType.getKey(this.getType()).getPath());
    }

    /** Returns the name of the species' own model files, which is the species id unless the sexes have two models. */
    protected Identifier speciesModel() {
        return BuiltInRegistries.ENTITY_TYPE.getKey(this.getType());
    }

    /**
     * Returns the diet that this animal's species record names ({@code diet.diet}), from the
     * diets of the last data pack load. Null when no diet file has that id, such as the fallback
     * record's {@code projectnublar:none}. Then the animal eats nothing: {@link #isFood},
     * {@link #wantsToPickUp} and {@link #canTargetFoodItem} are false. One map look-up, with no
     * allocation, so tick code may call it.
     *
     * <p>Server only, as {@link #getSpeciesData()} is: a client has no diets of a dedicated
     * server, and its species record is the fallback or a stale local load.
     *
     * @return the diet, or null
     */
    public @Nullable DinoDietData getDinoDiet() {
        return DietReloadListener.getDietInfoForType(this.getSpeciesData().diet().diet());
    }

    /**
     * Returns whether the loaded diet of this animal ({@link #getDinoDiet}) holds meat; false
     * without a diet. A data pack reload that changes the diet counts at the next call. The
     * server's only, as the diet is.
     */
    public boolean eatsMeat() {
        return this.meatDiet.hasMeat(this);
    }

    /**
     * Returns the temperament of this animal now: of its species, its diet, its hunger and its
     * aggression ({@link Temperament#of}). The server's only, as the diet and the hunger are.
     */
    public Temperament temperament() {
        return Temperament.of(this.getSpeciesData().behaviour().fleeOrStand(), this.eatsMeat(),
                DinoNeedsUtils.isHungry(this), this.tuning().aggressionPercent(),
                NublarConfig.species().temperamentLine());
    }

    /** Whether {@code stack} is in this animal's diet ({@link #getDinoDiet}); false without one. */
    private boolean isInDiet(ItemStack stack) {
        return DinoNeedsUtils.inDiet(this.getDinoDiet(), stack.getItem().getDescriptionId());
    }
    //DATA SYNC
    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DINO_DATA, new DinoData());
        builder.define(DINO_FAMILY_UUID, Optional.empty());
        builder.define(DINO_MATE, Optional.empty());

        builder.define(BABY_DATA_ID, false);
        builder.define(JUVENILE_DATA_ID, false);
        builder.define(SUB_ADULT_DATA_ID, false);
        builder.define(ADULT_DATA_ID, true);
        builder.define(SHOULD_TICK_STAMINA, true);
        builder.define(ONE_SHOT, OneShotAction.NONE.id());

        builder.define(IS_EATING_STATE, false);
        builder.define(IS_DRINKING_STATE, false);
        builder.define(IS_NESTING_STATE, false);
        builder.define(IS_RESTING_STATE, false);
        builder.define(IS_RISING_STATE, false);
        builder.define(IS_SITTING_STATE, false);
        builder.define(IS_ATTACKING_STATE, false);
        builder.define(IS_FLINCHING_STATE, false);
        builder.define(IS_DEAD_STATE, false);
        builder.define(IS_SWIMMING_STATE, false);
        builder.define(LOOKING_LEFT_STATE, false);
        builder.define(LOOKING_RIGHT_STATE, false);
        builder.define(IS_ROARING_STATE, false);
        builder.define(IS_SPEAKING_STATE, false);
        builder.define(SCALE_MODE, false);

        builder.define(BIRTH_STAMP, NO_BIRTH_STAMP);
        builder.define(FROZEN_AGE, NO_FROZEN_AGE);
        builder.define(SIZE_RATIO, Float.NaN);
        builder.define(URGENT_NEED, UrgentNeed.NONE.id());
        builder.define(ACTIVITY, DinoActivity.IDLE.id());
        builder.define(REVERSING, false);
        builder.define(ACTION_VARIANT, (byte) 0);
        builder.define(STEP_STATE, 0);
        builder.define(NEED_BANDS, (byte) 0);
    }

    @Override
    public void addAdditionalSaveData(ValueOutput output) {
        SaveVersion.write(output);
        super.addAdditionalSaveData(output);
        this.saveOwnData(output);
    }

    /**
     * Writes the saved values that a dinosaur has and vanilla's animals do not: the part of
     * {@link #addAdditionalSaveData} after vanilla's own. The GameTest that saves and loads an
     * animal reads it, to find a key that a load does not bring back.
     *
     * @param output the save data of this animal
     */
    public void saveOwnData(ValueOutput output) {
        output.store("dino_data", DinoData.CODEC, this.getDinoData());
        output.storeNullable(HIDDEN_COLOURS_KEY, HiddenColours.CODEC,
                this.hiddenColours.isEmpty() ? null : this.hiddenColours);
        output.putFloat(HUNGER_BAR_KEY, this.needs.getHunger());
        output.putFloat(HUNGER_MAX_KEY, DinoNeedsUtils.getMaxHunger(this));
        output.putFloat(THIRST_BAR_KEY, this.needs.getThirst());
        output.putFloat(THIRST_MAX_KEY, DinoNeedsUtils.getMaxThirst(this));
        output.putFloat(STAMINA_BAR_KEY, this.needs.getStamina());
        output.putInt(DAY_COUNT_KEY, this.cachedDayTime);
        output.store(HUNGER_TIMES_KEY, NEED_TIMES_CODEC, this.hungerSchedule);
        output.store(THIRST_TIMES_KEY, NEED_TIMES_CODEC, this.thirstSchedule);
        output.putInt(SLEEP_OFFSET_KEY, this.sleepOffsetToSave());
        output.putFloat("social_bar", this.needs.getSocial());
        output.putFloat("trust_threshold", this.needs.getTamingScore());
        output.putFloat("dino_vision", this.needs.getVision());
        output.putFloat("dino_aggression", this.needs.getAggression());
        output.putFloat("dino_fertility", this.needs.getFertility());
        output.putFloat("dino_domesticity", this.needs.getDomesticity());
        output.putFloat("dino_size", this.needs.getSize());
        output.putFloat("dino_intelligence", this.needs.getIntelligence());
        output.putFloat("dino_immunity", this.needs.getImmunity());
        output.putBoolean("baby_age_boolean", this.entityData.get(BABY_DATA_ID));
        output.putBoolean("juvenile_age_boolean", this.entityData.get(JUVENILE_DATA_ID));
        output.putBoolean("sub_adult_age_boolean", this.entityData.get(SUB_ADULT_DATA_ID));
        output.putBoolean("adult_age_boolean", this.entityData.get(ADULT_DATA_ID));
        if (this.scaleModeFixed) {
            output.putBoolean(SCALE_MODE_KEY, this.entityData.get(SCALE_MODE));
        }
        if (this.isWaterTired()) {
            output.putBoolean(WATER_TIRED_KEY, true);
        }
        GrowthPass.save(this);
        this.saveContainer.put(DIED_COOKED_KEY, Codec.BOOL, this.diedCooked ? true : null);
        this.saveContainer.put(
                SWIMMING_KEY, Codec.BOOL, this.entityData.get(IS_SWIMMING_STATE) ? true : null);
        this.saveContainer.put(LOW_POSE_KEY, Codec.BOOL, this.isCrouching() ? true : null);
        this.saveContainer.write(output);

        // UUIDUtil.CODEC is the int-array form that 1.20.1's putUUID wrote.
        this.entityData.get(DINO_MATE).ifPresent(uuid -> output.store("mate_uuid", UUIDUtil.CODEC, uuid));
        this.entityData.get(DINO_FAMILY_UUID).ifPresent(uuid -> output.store("family_uuid", UUIDUtil.CODEC, uuid));
    }

    @Override
    public void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.healthFromSave = input.read(LivingEntity.TAG_HEALTH, Codec.FLOAT).isPresent();
        this.savedHealth = input.getFloatOr(LivingEntity.TAG_HEALTH, 0F);
        this.savedMax = holdsMaxHealth(input) ? this.getMaxHealth() : Float.NaN;
        entityData.set(DINO_DATA, input.read("dino_data", DinoData.CODEC).orElseGet(DinoData::new));
        this.hiddenColours =
                input.read(HIDDEN_COLOURS_KEY, HiddenColours.CODEC).orElse(HiddenColours.NONE);
        // The species record replaced the "behaviour_profile" of older saves: that key is ignored.
        this.hungerFromSave = input.read(HUNGER_BAR_KEY, Codec.FLOAT).isPresent();
        this.thirstFromSave = input.read(THIRST_BAR_KEY, Codec.FLOAT).isPresent();
        this.staminaFromSave = input.read(STAMINA_BAR_KEY, Codec.FLOAT).isPresent();
        this.readNeedBars(input);
        DinoNeedsUtils.setCurrentStamina(this, input.getFloatOr(STAMINA_BAR_KEY, 0F));
        // One new day runs at the first tick if the world day differs, however many dawns passed.
        this.cachedDayTime = input.getIntOr(DAY_COUNT_KEY, NO_DAY);
        readNeedTimes(input, HUNGER_TIMES_KEY, this.hungerSchedule);
        readNeedTimes(input, THIRST_TIMES_KEY, this.thirstSchedule);
        this.drawnSleepOffset = input.getIntOr(SLEEP_OFFSET_KEY, NO_SLEEP_OFFSET);
        this.needs.setSocial(input.getFloatOr("social_bar", 0F));
        // The first growth pass sets them again from the growth fraction.
        this.entityData.set(BABY_DATA_ID, input.getBooleanOr("baby_age_boolean", false));
        this.entityData.set(JUVENILE_DATA_ID, input.getBooleanOr("juvenile_age_boolean", false));
        this.entityData.set(SUB_ADULT_DATA_ID, input.getBooleanOr("sub_adult_age_boolean", false));
        this.entityData.set(ADULT_DATA_ID, input.getBooleanOr("adult_age_boolean", false));
        // A saved mode wins (P28, P66); without the key (saved before this port) the animal takes the config at the
        // end of this load (GrowthPass.firstSize).
        input.read(SCALE_MODE_KEY, Codec.BOOL).ifPresent(mode -> {
            this.entityData.set(SCALE_MODE, mode);
            this.scaleModeFixed = true;
        });
        this.needs.setTamingScore(input.getFloatOr("trust_threshold", 0F));
        this.needs.setVision(input.getFloatOr("dino_vision", 0F));
        this.needs.setAggression(input.getFloatOr("dino_aggression", 0F));
        this.needs.setFertility(input.getFloatOr("dino_fertility", 0F));
        this.needs.setDomesticity(input.getFloatOr("dino_domesticity", 0F));
        this.needs.setSize(input.getFloatOr("dino_size", 0F));
        this.needs.setIntelligence(input.getFloatOr("dino_intelligence", 0F));
        this.needs.setImmunity(input.getFloatOr("dino_immunity", 0F));

        this.entityData.set(DINO_MATE, input.read("mate_uuid", UUIDUtil.CODEC));
        this.entityData.set(DINO_FAMILY_UUID, input.read("family_uuid", UUIDUtil.CODEC));

        this.saveContainer.read(input);
        this.diedCooked = this.saveContainer.get(DIED_COOKED_KEY, Codec.BOOL).orElse(false);
        this.entityData.set(
                IS_SWIMMING_STATE,
                this.saveContainer.get(SWIMMING_KEY, Codec.BOOL).orElse(false));
        if (this.saveContainer.get(LOW_POSE_KEY, Codec.BOOL).orElse(false)) {
            this.setPose(Pose.CROUCHING);
        }
        this.setWaterTired(input.getBooleanOr(WATER_TIRED_KEY, false));
        GrowthPass.load(this);
        if (!this.level().isClientSide()) {
            GrowthPass.firstSize(this);
        }
    }

    /**
     * Reads the hunger and the thirst bar. The maxima of the species come first, so a save before
     * the first tick holds each bar with its own maximum.
     */
    private void readNeedBars(ValueInput input) {
        if (!this.level().isClientSide()) {
            DinoNeedsUtils.applyNeedMaxima(this, this.getSpeciesData());
        }
        DinoNeedsUtils.setCurrentHunger(this, loadedBar(input, HUNGER_BAR_KEY, HUNGER_MAX_KEY,
                DinoNeedsUtils.getMaxHunger(this)));
        DinoNeedsUtils.setCurrentThirst(this, loadedBar(input, THIRST_BAR_KEY, THIRST_MAX_KEY,
                DinoNeedsUtils.getMaxThirst(this)));
    }

    /**
     * The saved bar for the maximum of now: the animal keeps its share of the bar when its species
     * got another maximum ({@link DinoNeedsUtils#keepShare}). Data with no maximum, as an old save
     * or that of {@code /summon}, counts as one of {@link #OLD_BAR_MAXIMUM}. With no bar the
     * animal is full.
     */
    private static float loadedBar(ValueInput input, String barKey, String maximumKey,
                                   float maximum) {
        float savedMaximum = input.getFloatOr(maximumKey, OLD_BAR_MAXIMUM);
        return input.read(barKey, Codec.FLOAT)
                .map(bar -> DinoNeedsUtils.keepShare(bar, savedMaximum, maximum))
                .orElse(maximum);
    }

    /** Whether the loaded data holds the maximum health attribute, which vanilla's load has applied by now. */
    private static boolean holdsMaxHealth(ValueInput input) {
        for (AttributeInstance.Packed saved : input.read(LivingEntity.TAG_ATTRIBUTES,
                AttributeInstance.Packed.LIST_CODEC).orElse(List.of())) {
            if (saved.attribute().is(Attributes.MAX_HEALTH)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Replaces the content of {@code times} with the decoded list under {@code key}. A non-number
     * entry produces a decode problem, and the reader returns the remaining times if they pass
     * {@link #NEED_TIMES_CODEC} validation. The list stays empty if the key is missing or the
     * reader returns no result.
     */
    private static void readNeedTimes(ValueInput input, String key, List<Long> times) {
        times.clear();
        input.read(key, NEED_TIMES_CODEC).ifPresent(times::addAll);
    }

    /**
     * Accepts need times that a save may hold ({@link #NEED_TIMES_CODEC}): at most
     * {@link #MAX_NEED_TIMES} of them, each a time of day from 0 to {@link #DAY_LENGTH} - 1.
     */
    private static DataResult<List<Long>> checkNeedTimes(List<Long> times) {
        if (times.size() > MAX_NEED_TIMES) {
            return DataResult.error(() -> times.size() + " need times, more than "
                    + MAX_NEED_TIMES);
        }
        for (long time : times) {
            if (time < 0 || time >= DAY_LENGTH) {
                return DataResult.error(() -> "need time " + time + " is not a time of day");
            }
        }
        return DataResult.success(times);
    }

    @Override
    public boolean isPersistenceRequired() {
        return true;
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
    //MAIN DATA SETTERS
    /**
     * Sets the genetics; on the server the stats follow the new genome at once
     * ({@link GenomeEffects#apply}) and the size in the next growth pass, and a client rebuilds its
     * gene factors when the genome reaches it ({@link #onSyncedDataUpdated}).
     */
    public void setDinoData(DinoData dinoData) {
        this.entityData.set(DINO_DATA, dinoData);
        if (!this.level().isClientSide()) {
            GenomeEffects.apply(this);
        }
    }

    /**
     * Returns the hidden colour of each layer, for this animal's young (D927). The server's only:
     * no accessor syncs it, so a client always reads none.
     */
    public HiddenColours hiddenColours() {
        return this.hiddenColours;
    }

    /**
     * Sets the hidden colours that came with this animal's genome; the hatch of a lab egg calls it.
     *
     * @param colours the hidden colours, {@link HiddenColours#NONE} for none
     */
    public void setHiddenColours(HiddenColours colours) {
        this.hiddenColours = Objects.requireNonNull(colours, "colours");
    }

    /**
     * Prepares a hatched or bred young on the server before its collision check and first tick:
     * {@link #prepareSpawn} at the growth fraction 0.
     *
     * @param rolled the genome of the young
     */
    public void prepareHatchling(DinoData rolled) {
        this.prepareSpawn(rolled, 0.0D);
    }

    /**
     * Server: gives a new animal its genome, its age and all that follows from them, before it is in
     * the world: the size mode, the stats and the real box of a growth pass, full health and full
     * need bars. So a test for room beside it, and the first packet to a player, have the right size.
     *
     * @param genome   the genome
     * @param fraction the growth fraction, 0 for a newborn to 1 for an adult
     */
    public void prepareSpawn(DinoData genome, double fraction) {
        this.fixScaleMode();
        // A size from an earlier step is not one to keep: the first size never waits for room.
        GrowthPass.dropSize(this);
        GrowthPass.setAge(this, fraction);
        this.setDinoData(genome);
        GrowthPass.run(this);
        // A save before the first tick keeps the saved health, so it must be right by now.
        this.setHealth(this.getMaxHealth());
        this.setStartingNeeds(DinoNeedsUtils.getMaxHunger(this), DinoNeedsUtils.getMaxThirst(this),
                DinoNeedsUtils.getMaxStamina(this));
    }

    void beginEggClimb(long start, float yaw, @Nullable LyingEggOpening lying, Vec3 egg) {
        this.eggClimbEnd = start + EggOpening.OPEN_TICKS;
        this.lyingEgg = lying;
        this.eggCrawlWay = (float) this.position().subtract(egg).horizontalDistance();
        // snapTo sets the yaw, and the body and the head take it only in the next tick.
        this.setYHeadRot(yaw);
        this.setYBodyRot(yaw);
        this.yHeadRotO = yaw;
        this.yBodyRotO = yaw;
    }

    void endEggClimb(long start) {
        if (this.eggClimbEnd == start + EggOpening.OPEN_TICKS) {
            this.eggClimbEnd = 0;
        }
    }

    private long eggClimbTicksLeft() {
        return this.eggClimbEnd == 0 ? 0 : this.eggClimbEnd - ClientClock.ticks(this.level(), 0);
    }

    /**
     * Whether this animal runs no AI step in this tick: while it climbs out of its egg, or by vanilla's rule, which
     * stops a dying animal. So a dying animal starts nothing and ends no bite that it began. A later state only adds
     * one more "or" here; the two tests stay.
     */
    @Override
    protected boolean isImmobile() {
        return this.eggClimbTicksLeft() > 0 || super.isImmobile();
    }

    /** A hatchling stays in its shell until it has climbed out. */
    @Override
    public boolean isPushable() {
        return this.eggClimbTicksLeft() <= 0 && super.isPushable();
    }

    /** Returns the time since the climb began, including the frame fraction, or zero before it. */
    public static float eggClimbTicks(double now, long eggClimbEnd) {
        return (float) Math.max(0, now - (eggClimbEnd - EggOpening.OPEN_TICKS));
    }

    /** Returns the whole-model transform in blocks, or null outside the opening. */
    public @Nullable Matrix4f eggClimbPose(float partialTick) {
        if (this.eggClimbEnd == 0) {
            return null;
        }
        float ticks = eggClimbTicks(ClientClock.now(this.level(), partialTick), this.eggClimbEnd);
        if (ticks >= EggOpening.OPEN_TICKS) {
            return null;
        }
        EggOpening.BabyPose pose = this.eggClimbAt(ticks);
        // Work in the shell's frame, then leave the ordinary body turn to the renderer.
        float turn = EggShellEntity.modelTurn(this.yBodyRot);
        return new Matrix4f().rotationY(turn)
                .translate(0, pose.up(), -pose.forward())
                .rotateX((float) Math.toRadians(pose.tiltDegrees()))
                .scale(pose.scale())
                .rotateY(-turn);
    }

    private EggOpening.BabyPose eggClimbAt(float ticks) {
        var look = PlacedEggEntity.eggAppearance(this.getType(), this.level().isClientSide());
        Identifier shell = look.resolvedEggModel();
        EntityDimensions bounds = EggOpening.hatchlingBounds(this.drawnModel(), this.modelBounds());
        return this.lyingEgg == null
                ? EggOpening.baby(ticks, shell, look.eggScale(), bounds, this.scaleFactor())
                : this.lyingEgg.baby(ticks, shell, look.eggScale(), bounds, this.scaleFactor(),
                        this.eggCrawlWay);
    }

    /**
     * Client: returns how far this hatchling walked out of its lying egg in the last tick, in
     * blocks: the entity itself stands at the end of that way. 0 at any other time.
     */
    public double eggCrawlStep() {
        if (this.lyingEgg == null || this.eggClimbTicksLeft() <= 0) {
            return 0;
        }
        var look = PlacedEggEntity.eggAppearance(this.getType(), this.level().isClientSide());
        Identifier shell = look.resolvedEggModel();
        float ticks = eggClimbTicks(ClientClock.ticks(this.level(), 0), this.eggClimbEnd);
        if (this.eggClimbAt(ticks).forward() >= 0) {
            // It is at its place already, because its way out was short.
            return 0;
        }
        return this.lyingEgg.crawled(ticks, shell, look.eggScale())
                - this.lyingEgg.crawled(ticks - 1, shell, look.eggScale());
    }

    /**
     * Server: sets the need bars this new animal starts with, as an egg hatch does. Its first
     * server tick keeps them; without this call it fills the bars that its data did not hold
     * ({@link #fillNeedBars}). Call it before that tick.
     *
     * @param hunger  the hunger bar, at most the maximum of the animal
     *                ({@link DinoNeedsUtils#getMaxHunger})
     * @param thirst  the thirst bar, at most the maximum of the animal
     *                ({@link DinoNeedsUtils#getMaxThirst})
     * @param stamina the stamina bar, at most the stamina maximum that the genome gives
     *                ({@link DinoNeedsUtils#getMaxStamina}); the first tick does not always cut it
     */
    public void setStartingNeeds(float hunger, float thirst, float stamina) {
        DinoNeedsUtils.setCurrentHunger(this, hunger);
        DinoNeedsUtils.setCurrentThirst(this, thirst);
        DinoNeedsUtils.setCurrentStamina(this, stamina);
        this.startingNeedsSet = true;
    }

    //TARGETING BOOLEANS FOR BRAIN
    public boolean canTargetWaterSource(BlockState entity){
        if(this.isSleeping()){
            return false;
        }

        return WaterSpots.isWater(entity);
    }

    @Override
    public boolean wantsToPickUp(ServerLevel level, ItemStack stack) {
        if(this.isSleeping()){
            return false;
        }
        return this.isInDiet(stack);
    }

    // TODO(BUG): always applies a generic damage source, discarding the real source (attacker,
    // armor bypass flags, etc.) passed in by the part entity.
    public boolean hurtFromPart(DinosaurPart part, ServerLevel level, DamageSource source, float amount) {
        return this.hurtServer(level, this.damageSources().generic(), amount);
    }

    /**
     * The rule for a hunt target. This base rule refuses the animal's own rider, a player for an animal that is not
     * adult, and a target that the species never hunts, or hunts only when it starves ({@link PreyRules#mayHunt}). A
     * species class overrides it with its own rule and keeps a refusal of this one. The hunt never calls it alone:
     * {@link #isHuntTarget} first refuses a target that does not count ({@link #isValidTarget}) and one that no bite
     * can hurt, so an override does not have to repeat those tests and cannot drop them.
     */
    public boolean canTarget(LivingEntity target) {
        if (target.getVehicle() == this) {
            return false;
        }
        if (!this.isAdult() && target instanceof Player) {
            return false;
        }
        return PreyRules.mayHunt(this, target);
    }

    /**
     * Returns the prey of the running hunt, or null with none. An attack target of a fight between two large
     * carnivores is no hunt target. The server's only.
     */
    public @Nullable LivingEntity huntTarget() {
        return this.huntTarget;
    }

    /**
     * Server: names the prey of a hunt that starts. It only stores the prey: the caller sets the attack target. The
     * animal forgets the prey in its first AI step in which the attack target is gone or another one.
     *
     * @param target the prey, or null for none
     */
    public void setHuntTarget(@Nullable LivingEntity target) {
        this.huntTarget = target;
    }

    /**
     * Server: the hunt is over when its prey is no longer the attack target. The walk to that prey ends with it: the
     * fight sets the walk target, and nothing else takes it away, so a hunter that gave up ran on at its prey.
     * A walk that no fight has set stays.
     * The wish to break a fence ends too: it is for the prey behind that fence. Prey to which the
     * hunter had no way is no prey for a while ({@link #failedGoals}). Prey that died leaves food
     * ({@link FoodFinds#preyDied}).
     */
    private void forgetEndedHunt() {
        if (this.huntTarget != null
                && BrainUtil.getMemory(this, MemoryModuleType.ATTACK_TARGET) != this.huntTarget) {
            WalkTarget walk = BrainUtil.getMemory(this, MemoryModuleType.WALK_TARGET);
            Owner walker = this.ledger.ownerOf(Slot.WALK, walk);
            if (walker != null && walker.kind() == Kind.FIGHT
                    && ChaseWalk.follows(this, this.huntTarget)) {
                BrainUtil.clearMemory(this, MemoryModuleType.WALK_TARGET);
            }
            BrainUtil.clearMemory(this, MemoryModuleTypeInit.WANTS_TO_BREAK_FENCE.get());
            if (BrainUtil.hasMemory(this, MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE)) {
                this.failedGoals.addPrey(this.huntTarget, this.level().getGameTime());
            }
            if (this.huntTarget.isDeadOrDying()) {
                this.foodFinds.preyDied(this.huntTarget);
            }
            this.huntTarget = null;
        }
    }

    /**
     * Returns whether this animal is strong enough for a fight with a target. A hunt asks it when it picks its prey
     * ({@link #canTarget}) and in each tick while it runs, so a hunter that a wound makes too weak gives up. An
     * animal with no rule of its own is strong enough for each target.
     *
     * @param target the prey
     */
    public boolean isStrongEnoughFor(LivingEntity target) {
        return true;
    }

    /**
     * Returns whether an attack target still counts, in a hunt and in a fight: it is alive, in the
     * same world, inside the follow range, and no player in creative or spectator mode. The prey of the
     * running hunt must also pass {@link #mayHuntOn}.
     *
     * <p>Later packages add their own end of a hunt or a fight to this test and never replace it.
     *
     * @param target the target, or an animal that may become one
     */
    public final boolean isValidTarget(LivingEntity target) {
        if (!target.isAlive()
                || target.level() != this.level()
                || !EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(target)
                || !SensoryUtil.isInFollowRange(this, target)) {
            return false;
        }
        return target != this.huntTarget || this.mayHuntOn(target);
    }

    /**
     * Whether the running hunt goes on. It ends when the hunter is no longer adult, when its stamina bar is empty,
     * when its species may no longer hunt that prey ({@link PreyRules#mayHunt}), such as after a data pack reload with
     * another clade, and when it is no longer strong enough for the prey ({@link #isStrongEnoughFor}), such as after a
     * wound. It does not ask the whole {@link #canTarget}: the enclosure test reads each block between the two. The
     * target of a fight between two large carnivores is no prey, so these rules do not judge it.
     */
    private boolean mayHuntOn(LivingEntity prey) {
        return this.isAdult()
                && !DinoNeedsUtils.isExhausted(this)
                && PreyRules.mayHunt(this, prey)
                && this.isStrongEnoughFor(prey);
    }

    /**
     * Returns the target that the brain fights, on every difficulty. Vanilla's own rule gives no player
     * on Peaceful, but Peaceful changes nothing in how a dinosaur behaves.
     */
    @Override
    public @Nullable LivingEntity getTarget() {
        // Not BrainUtil.getTargetOfEntity: it calls this method.
        return BrainUtil.getMemory(this, MemoryModuleType.ATTACK_TARGET);
    }

    /**
     * The target test at the start of a hunt ({@link #isNewPrey}): the test that each target must pass all the time
     * ({@link #isValidTarget}), then what counts only at the start of a hunt. Its test for a dead target matters here too: the
     * hunt picks from a nearby-entity list that is rescanned only every 20 ticks, and its score rises as the target's
     * health falls, so without it a hunter picks its kill again during the death animation. Not a target that no bite
     * can hurt: an armour stand (vanilla's {@code attackable}, which the wither asks too) or an invulnerable entity. A
     * hungry hunter locked on to one and picked nothing else. Not a target whose eyes are under water; one that stands
     * in the shallows is prey. The species rule ({@link #canTarget}) comes last, because it can read each block between
     * the two.
     */
    boolean isHuntTarget(LivingEntity target) {
        if (!this.isValidTarget(target)) {
            return false;
        }
        if (!target.attackable() || target.isInvulnerable()) {
            return false;
        }
        if (target.isEyeInFluid(FluidTags.WATER)) {
            return false;
        }
        return canTarget(target);
    }

    /**
     * Returns whether this animal may begin a hunt of a target: {@link #isHuntTarget} holds, and the animal did not
     * fail to get to it a short time ago ({@link #failedGoals}). Such prey counts only when it was the last to hit this
     * animal.
     */
    boolean isNewPrey(LivingEntity target) {
        return (target == this.getLastHurtByMob()
                        || !this.failedGoals.isFailedPrey(target, this.level().getGameTime()))
                && this.isHuntTarget(target);
    }

    public boolean isChild(){
        return this.isDinoBaby() || this.isJuvanile();
    }

    /**
     * Returns whether this animal starts no hunt now: its stamina bar is empty, it rests, eats or drinks, or it sees
     * meat on the ground.
     */
    public boolean isHuntingBlocked(){
        return DinoNeedsUtils.isExhausted(this) ||
                BrainUtil.hasMemory(this, MemoryModuleTypeInit.IS_RESTING.get()) ||BrainUtil.hasMemory(this, MemoryModuleType.NEAREST_VISIBLE_WANTED_ITEM) || BrainUtil.hasMemory(this, MemoryModuleTypeInit.IS_EATING.get()) ||
                BrainUtil.hasMemory(this, MemoryModuleTypeInit.IS_DRINKING.get());
    }

    /** Returns what this animal does for its young. The server's only. */
    public YoungGuard youngGuard() {
        return this.youngGuard;
    }

    /** Returns what holds the next stroll of this animal. The server's only. */
    public Linger linger() {
        return this.linger;
    }

    /**
     * Returns who wrote the walk, the look and the poses of this animal last. A behaviour that
     * stops asks it, so that it ends nothing of another. The server's only.
     */
    @Override
    public WriteLedger ledger() {
        return this.ledger;
    }

    /**
     * Returns what this animal can drink and eat now, and what it found to eat. The server's only.
     */
    public FoodFinds foodFinds() {
        return this.foodFinds;
    }

    /**
     * Returns what works out which rungs of the activity ladder are due. Whoever changes a need or
     * a source marks it ({@link LadderGates#mark}). The server's only.
     */
    public LadderGates ladderGates() {
        return this.ladderGates;
    }

    // Its sleep hours.

    /**
     * Returns whether this animal is in its own sleep hours now: {@link #sleepWindows()} by the overworld clock, in
     * every dimension, moved by {@link #sleepOffset()}. The server's only. It makes no object, unless the windows are
     * made again.
     */
    public boolean inOwnSleepWindow() {
        return SleepHours.sleeps(this.sleepWindows(), this.level().getOverworldClockTime(), this.sleepOffset());
    }

    /**
     * Returns the sleep windows of this animal without its offset: those of its species, moved by its nocturnal gene, by
     * a flipped day and night, and by its age ({@link SleepHours#of}). The server's only. The list is kept until the
     * genes or the rules change, or the animal is no baby any more.
     */
    public List<SleepWindow> sleepWindows() {
        GeneTuning genes = this.tuning();
        boolean isBaby = this.isDinoBaby();
        int ruleLoads = RuleReloads.count();
        if (this.ownSleep == null || !this.ownSleep.isFrom(genes, isBaby, ruleLoads)) {
            SpeciesCoreConfig config = NublarConfig.species();
            List<SleepWindow> windows = SleepHours.of(
                    this.getSpeciesData().behaviour(),
                    genes.nocturnalPercent(),
                    config.nocturnalEdgeShiftHoursMax(),
                    this.riskBehaviour() == RiskBehaviour.FLIPPED_DAY_NIGHT,
                    isBaby,
                    config.babyNapTicks(),
                    config.babyNightExtraTicks());
            this.ownSleep = new OwnSleep(windows, genes, isBaby, ruleLoads);
        }
        return this.ownSleep.windows();
    }

    /**
     * The sleep windows of an animal and what they were made from. A new genome or a reload makes a new tuning.
     *
     * @param windows   its windows
     * @param genes     its tuning then
     * @param isBaby    whether it was a baby
     * @param ruleLoads the loads of the rules until then
     */
    private record OwnSleep(List<SleepWindow> windows, GeneTuning genes, boolean isBaby, int ruleLoads) {
        /** The tuning by its identity: a rebuild makes a new one. */
        boolean isFrom(GeneTuning genesNow, boolean isBabyNow, int ruleLoadsNow) {
            return this.genes == genesNow && this.isBaby == isBabyNow && this.ruleLoads == ruleLoadsNow;
        }
    }

    /**
     * Returns how many ticks later than its windows this animal sleeps, or earlier when negative, so that not all of a
     * species lie down in one tick. The first read draws it, from the {@code sleep.offset_max_ticks} of then, and the
     * animal keeps it for life. A smaller maximum of now holds only what this returns.
     */
    public int sleepOffset() {
        int most = NublarConfig.species().sleepOffsetMaxTicks();
        return Math.clamp(this.sleepOffsetToSave(), -most, most);
    }

    /** The sleep offset as it was drawn, now if it was not before. */
    private int sleepOffsetToSave() {
        if (this.drawnSleepOffset == NO_SLEEP_OFFSET) {
            int most = NublarConfig.species().sleepOffsetMaxTicks();
            this.drawnSleepOffset = this.getRandom().nextIntBetweenInclusive(-most, most);
        }
        return this.drawnSleepOffset;
    }

    /**
     * Returns what a memory of this animal holds, or null. It makes no object, as
     * {@code BrainUtil.getMemory} does at each read, so code that runs in every tick asks this.
     */
    <T> @Nullable T remembered(MemoryModuleType<T> memory) {
        return ((SmartBrain<Dinosaur>) this.getBrain()).getMemorySlotIfPresent(memory).value();
    }

    /**
     * Server: gives this animal a walk, in place of the one that it has, and writes down whose
     * it is. The walk lasts until somebody ends it.
     *
     * @param owner who gives it
     * @param walk the walk
     */
    public void setWalk(Owner owner, WalkTarget walk) {
        this.endTimedWalk();
        BrainUtil.setMemory(this, MemoryModuleType.WALK_TARGET, walk);
        this.ledger.write(Slot.WALK, owner, walk);
    }

    /**
     * Ends a walk target that has an end of its own, as after a meal. The library keeps a list of
     * such memories. It empties each of them that no longer has an end, so a new walk in the place
     * of the old one would be gone in the next tick. It also takes each empty one off the list. The
     * other memories with an end come one tick nearer to it here.
     */
    private void endTimedWalk() {
        SmartBrain<Dinosaur> brain = (SmartBrain<Dinosaur>) this.getBrain();
        if (brain.getMemorySlotIfPresent(MemoryModuleType.WALK_TARGET).canExpire()) {
            BrainUtil.clearMemory(this, MemoryModuleType.WALK_TARGET);
            brain.forgetOutdatedMemories();
        }
    }

    /**
     * Server: writes down whose the walk of now is, after a behaviour of the library that can have
     * set one. With no walk now, or still the one from before, it has set none.
     *
     * @param owner whose behaviour ran
     * @param before the walk target from before it ran, or null for none
     */
    public void noteWalk(Owner owner, @Nullable WalkTarget before) {
        WalkTarget now = BrainUtil.getMemory(this, MemoryModuleType.WALK_TARGET);
        if (now != null && now != before) {
            this.ledger.write(Slot.WALK, owner, now);
        }
    }

    /**
     * Server: ends the walk that an owner gave this animal in its run of now. The walk of another
     * stays, also one to the same place.
     */
    public void endWalk(Owner owner) {
        WalkTarget walk = BrainUtil.getMemory(this, MemoryModuleType.WALK_TARGET);
        if (this.ledger.owns(Slot.WALK, owner, walk)) {
            BrainUtil.clearMemory(this, MemoryModuleType.WALK_TARGET);
        }
    }

    /** Server: {@link #setWalk} for what this animal looks at. */
    public void setLook(Owner owner, PositionTracker look) {
        BrainUtil.setMemory(this, MemoryModuleType.LOOK_TARGET, look);
        this.ledger.write(Slot.LOOK, owner, look);
    }

    /** Server: {@link #noteWalk} for what this animal looks at. */
    public void noteLook(Owner owner, @Nullable PositionTracker before) {
        PositionTracker now = BrainUtil.getMemory(this, MemoryModuleType.LOOK_TARGET);
        if (now != null && now != before) {
            this.ledger.write(Slot.LOOK, owner, now);
        }
    }

    /** Server: {@link #endWalk} for what this animal looks at. */
    public void endLook(Owner owner) {
        PositionTracker look = BrainUtil.getMemory(this, MemoryModuleType.LOOK_TARGET);
        if (this.ledger.owns(Slot.LOOK, owner, look)) {
            BrainUtil.clearMemory(this, MemoryModuleType.LOOK_TARGET);
        }
    }

    /**
     * Returns the rung that the brain runs now, never {@link DinoActivity#CORE}, which runs beside
     * each of them. The brain picks it at the end of its tick, and its behaviours start in the next
     * one. The server's only; a client reads {@link #ACTIVITY}.
     */
    public DinoActivity activity() {
        return this.activity;
    }

    /**
     * Returns the last change of {@link #activity()} with its cause, or null for an animal that has run one rung since
     * it was loaded or made. The server's only.
     */
    public @Nullable RungChange lastChange() {
        return this.lastChange;
    }

    /**
     * Server: runs after each tick of the brain, before the body moves. When the brain has picked
     * another rung, the clients hear of it, and all that the left one wrote ends now: its walk with
     * the step of this tick, its look and its poses. The library stops the behaviours themselves one
     * brain tick later. What the change came from is kept ({@link #lastChange}).
     */
    void afterBrainTick() {
        Brain<Dinosaur> brain = this.getBrain();
        if (!brain.isActive(this.activity.activity())) {
            DinoActivity from = this.activity;
            Activity left = from.activity();
            long now = this.level().getGameTime();
            this.activity = Ladder.activeRung(brain);
            this.entityData.set(ACTIVITY, this.activity.id());
            boolean isHigher = Ladder.isHigher(this.activity, from);
            this.lastChange = new RungChange(from, this.activity, now, isHigher,
                    isHigher ? this.ladderGates.subjectOf(this.activity) : null);
            this.ledger.release(left, now, this::endWritten);
            this.ownMoveControl().letGoOf(left);
            // A search that a fight held back runs now, before a rest or a new hunt can begin.
            this.ladderGates.mark();
        }
        this.ladderGates.forgetSubjects();
        this.endStrollToItsOwnPlace();
    }

    /**
     * Ends what a behaviour of the left activity wrote, if it is still there. It stops no
     * behaviour, and it leaves what another one has written meanwhile.
     */
    private void endWritten(Slot slot, @Nullable Object value) {
        switch (slot) {
            case WALK -> this.clearIfHeld(MemoryModuleType.WALK_TARGET, value);
            case LOOK -> this.clearIfHeld(MemoryModuleType.LOOK_TARGET, value);
            // A drink or a meal whose clip has not begun has the memory and no pose yet.
            case EATING -> {
                BrainUtil.clearMemory(this, MemoryModuleTypeInit.IS_EATING.get());
                DinoAnimationUtils.setAnimationState(this, "eat", false);
                this.ladderGates.mark();
            }
            case DRINKING -> {
                BrainUtil.clearMemory(this, MemoryModuleTypeInit.IS_DRINKING.get());
                DinoAnimationUtils.setAnimationState(this, "drink", false);
                this.ladderGates.mark();
            }
            case ATTACKING -> DinoAnimationUtils.setAnimationState(this, "attack", false);
            case ROARING -> DinoAnimationUtils.setAnimationState(this, "roar", false);
            case ACT -> {
                // No behaviour writes this slot yet.
            }
        }
    }

    /** Erases a memory that still holds this very object. */
    private void clearIfHeld(MemoryModuleType<?> type, @Nullable Object value) {
        if (BrainUtil.getMemory(this, type) == value) {
            BrainUtil.clearMemory(this, type);
        }
    }

    /**
     * Ends a stroll, or a search for prey, to the place where the animal is already. The walker
     * ends each walk on which it arrives, but it never begins one that is over before its first
     * step, so the animal stood there for ever. The next stroll needs no pause. The place that a
     * meal holds and the walk of anything else stay.
     */
    private void endStrollToItsOwnPlace() {
        // The walker runs: it ends its walk itself.
        if (BrainUtil.hasMemory(this, MemoryModuleType.PATH)) {
            return;
        }
        WalkTarget walk = this.remembered(MemoryModuleType.WALK_TARGET);
        Owner walker = walk == null ? null : this.ledger.ownerOf(Slot.WALK, walk);
        boolean hasNoGoal =
                walker != null
                        && (walker.kind() == Kind.STROLL || walker.kind() == Kind.SEARCH);
        if (hasNoGoal && ChaseWalk.isThere(this, walk)) {
            BrainUtil.clearMemory(this, MemoryModuleType.WALK_TARGET);
            this.linger.skipPause();
        }
    }

    /**
     * Returns the food, water and prey that this animal could not get to a short time ago. The
     * server's only.
     */
    public FailedGoals failedGoals() {
        return this.failedGoals;
    }

    public boolean canTargetFeeder(BlockState target){
        return target.getBlock() instanceof DinosaurFeederBlock;
    }

    /**
     * Returns whether this animal wants an item on the ground: food of its diet that it did not fail to get to a short
     * time ago ({@link #failedGoals}).
     */
    public boolean canTargetFoodItem(ItemEntity target) {
        if(this.isSleeping()){
            return false;
        }
        if(target.getItem().is(Items.AIR)){
            return false;
        }
        return this.isInDiet(target.getItem())
                && !this.failedGoals.isFailedItem(target, this.level().getGameTime());
    }

    /**
     * Whether {@code stack} is in this animal's diet; false for an animal with no diet. On a
     * client always false, the neutral answer, so the server decides: the client has no species
     * data of a dedicated server ({@link #getDinoDiet}). No client code calls it today
     * ({@link #mobInteract} returns before it on a client).
     */
    @Override
    public boolean isFood(ItemStack stack) {
        if (this.level().isClientSide()) {
            return false;
        }
        return this.isInDiet(stack);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new FenceAwareNavigation(this,level);
    }


    @Override
    public int getMaxHeadYRot() {
        return 2;
    }

    @Override
    public int getHeadRotSpeed() {
        return 2;
    }

    public boolean hasWantedLookTarget(){
        double x;
        double z;

        if(this.getLookControl() != null) {
            x = this.getLookControl().getWantedX();
            z = this.getLookControl().getWantedZ();
        } else{
            x = 0.0;
            z = 0.0;
        }
    return x != 0.0 && z != 0.0;
    }


    /**
     * The yaw is the way in which the animal walks, and it turns only by its own walk (F2.2, rule 6). So on the server
     * a living animal that walks by itself takes a yaw only from its move control ({@link #turnTo}), from a vehicle
     * that turns with the animal on top ({@link #turnWithDeck}) and from a teleport. Every other call changes nothing:
     * a look, a lead or a behaviour does not turn a standing animal. Before the first tick (a spawn, a load from the
     * disk), for a passenger, a dead animal and one with no AI the yaw is set as given. A client takes it as given too.
     */
    @Override
    public void setYRot(float yRot) {
        if (this.isYawFree()) {
            super.setYRot(yRot);
        }
    }

    private boolean isYawFree() {
        return this.firstTick || this.isTeleporting || this.level().isClientSide() || !this.isAlive()
                || this.isNoAi() || this.isPassenger();
    }

    /** Server: sets the yaw to which the own step of this tick or a jump has turned the animal, in degrees. */
    void turnTo(float yaw) {
        super.setYRot(yaw);
    }

    /**
     * Server: turns this animal round with a vehicle on which it stands. That is no turn on its own legs, and it gives
     * no walking distance. Only the vehicle calls it.
     *
     * @param degrees how far the vehicle turned
     */
    public void turnWithDeck(float degrees) {
        super.setYRot(this.getYRot() + degrees);
    }

    /**
     * A teleport sets the yaw too. The animal stands at its new place at first, and the way there is no walk.
     */
    @Override
    public void teleportSetPosition(PositionMoveRotation now, PositionMoveRotation destination, Set<Relative> relatives) {
        this.isTeleporting = true;
        try {
            super.teleportSetPosition(now, destination, relatives);
        } finally {
            this.isTeleporting = false;
        }
        this.standAfterTeleport();
    }

    private void standAfterTeleport() {
        this.ownMoveControl().forgetMove();
        this.footSteps.tellAgain();
    }

    /** A walk that a player begins to see has gone on since the clients heard of its step. */
    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        this.footSteps.tellAgain();
    }

    /**
     * Returns whether a rest, a drink or a swim has the legs of this animal now, so that they stand in no step of a
     * walk any more. Both sides ask it. A bite never counts, nor a hit or a meal: their clips mostly leave the legs in
     * the last step, and only a client knows which clip it plays.
     */
    public boolean hasLegsOutOfStep() {
        return this.isSitting() || this.isResting() || this.isRising() || this.isDrinking()
                || this.entityData.get(IS_SWIMMING_STATE);
    }

    /** Sets the animal elsewhere, as when it is spawned: a teleport with its yaw. */
    @Override
    public void snapTo(double x, double y, double z, float yRot, float xRot) {
        boolean wasTeleporting = this.isTeleporting;
        this.isTeleporting = true;
        try {
            super.snapTo(x, y, z, yRot, xRot);
        } finally {
            this.isTeleporting = wasTeleporting;
        }
        this.standAfterTeleport();
    }

    /** Returns the lowest share of its hunger, thirst and stamina bars, from 0 to 1. The server's only. */
    public float leastNeedShare() {
        float hunger = DinoNeedsUtils.getCurrentHunger(this) / DinoNeedsUtils.getMaxHunger(this);
        float thirst = DinoNeedsUtils.getCurrentThirst(this) / DinoNeedsUtils.getMaxThirst(this);
        float stamina = DinoNeedsUtils.getCurrentStamina(this) / DinoNeedsUtils.getMaxStamina(this);
        return Math.min(hunger, Math.min(thirst, stamina));
    }

    /**
     * Returns whether this animal walks a path that leads round each vehicle, and not through one that it shoves. The
     * server's only.
     */
    public boolean goesRoundVehicles() {
        return this.navigation instanceof FenceAwareNavigation own && own.goesRoundVehicles();
    }

    /**
     * Returns the navigation of this animal itself, also while it rides: {@code getNavigation} then gives that of the
     * mob under it. The server's only.
     */
    public FenceAwareNavigation ownNavigation() {
        return (FenceAwareNavigation) this.navigation;
    }

    /** Returns the state of the order of this animal: its walk to one goal, with its tries. The server's only. */
    public OrderProgress orderProgress() {
        return this.ownNavigation().orderProgress();
    }

    /**
     * Names what this animal acts on at the end of the walk that it has now, after its walk target is set ({@link
     * FenceAwareNavigation#actAim(ActReach.Aim)}). The server's only.
     */
    public void aimWalkAt(ActReach.Aim aim) {
        if (this.navigation instanceof FenceAwareNavigation own) {
            own.actAim(aim);
        }
    }

    /**
     * Returns what this animal acts on at the end of its walk: food, water, a feeder, the adult that it follows, or
     * its prey. Null for any other walk and for none. The server's only.
     */
    public ActReach.@Nullable Aim walkAim() {
        return this.navigation instanceof FenceAwareNavigation own ? own.actAim() : null;
    }

    /**
     * Whether this animal would go on over an edge or into a hazard, such as water, before it comes to rest. The
     * server's only.
     */
    public boolean rollsOffLand() {
        return this.ownMoveControl().rollsOffLand();
    }

    /**
     * Returns what this animal can do now with its species, its size, its genes and its effects: its smallest circle,
     * the most turn in a tick, and how fast it speeds up and brakes ({@link DinoMoveControl#limits}). The server's only.
     */
    public CurveStep.Limits turnLimits() {
        return this.ownMoveControl().limits();
    }

    /**
     * Returns the ground speed of this animal at its walk, in blocks per tick, with its age, its genes and its effects.
     * This and {@link #runBlocksPerTick} are the one reader for its paces, its start and its braking.
     */
    public double walkBlocksPerTick() {
        return GroundSpeed.groundSpeed(1, this.getAttributeValue(Attributes.MOVEMENT_SPEED));
    }

    /** Returns the ground speed of this animal at its run, in blocks per tick. The server's only. */
    public double runBlocksPerTick() {
        return GroundSpeed.groundSpeed(this.runModifier(), this.getAttributeValue(Attributes.MOVEMENT_SPEED));
    }

    /**
     * Returns the most that this animal turns in one tick, in degrees: the rate of its skin set between the
     * hatchling's and the adult's by its growth, changed by its agility gene ({@link MassRules#maxTurn}, D757 and
     * D965), without the variation of the clone. Both sides have the same two rates
     * ({@link #skinSet()}); a client turns at the default rate before the first species sync. Computed at each call,
     * with no allocation but for the rebuild of {@link #tuning()} after a reload.
     *
     * @return the top turn, in degrees per tick, 2 to 30
     */
    public double maxTurnDegrees() {
        SkinNumbers numbers = this.skinSet().numbers();
        double agilityPercent = this.level().isClientSide()
                ? this.geneFactors.percent(GeneInit.AGILITY.get()) : this.tuning().agilityPercent();
        return MassRules.maxTurn(numbers.turnRateDegrees(), numbers.hatchlingTurnRateDegrees(),
                this.getGrowthFraction(), agilityPercent, NublarConfig.species().agilityTurnRateSpread());
    }

    /** Vanilla gives the body the yaw of the head at a spawn. Here it has the yaw of the animal from the start. */
    @Override
    public void recreateFromPacket(ClientboundAddEntityPacket packet) {
        super.recreateFromPacket(packet);
        this.setYBodyRot(this.getYRot());
        this.yBodyRotO = this.yBodyRot;
    }

    /** The body yaw is the yaw: {@link DinoBodyRotationControl}. */
    @Override
    protected BodyRotationControl createBodyControl() {
        return new DinoBodyRotationControl(this);
    }

    /**
     * Looks at an entity with the head: its yaw, as far as the body lets it, and its pitch. Vanilla turns the yaw of
     * the whole mob, but a dinosaur turns only by its own walk.
     */
    @Override
    public void lookAt(Entity target, float mostYaw, float mostPitch) {
        this.getLookControl().setLookAt(target, mostYaw, mostPitch);
    }

    //BRAIN

    /**
     * What the start of a bite ({@link BiteAttack}) and the walk to the attack target check: {@link
     * #canBite} with nothing added to the reach. 26.2 vanilla measures reach from the hitbox
     * instead and has no range method to override, so the 1.20.1 distance is kept here. The 1.20.1
     * rider-shielding offset (a rider on a camel) is gone, as in vanilla 26.2.
     */
    @Override
    public boolean isWithinMeleeAttackRange(LivingEntity target) {
        return this.canBite(target, 0);
    }

    /**
     * Returns whether a bite of this animal gets to a target now: the target is in reach ({@link
     * #isWithinBiteReach}) and before its mouth. That is {@link ActReach#canAct} with no aim to
     * make, because a hunt asks this in each tick.
     *
     * @param target the target of the bite
     * @param extraBlocks how far beyond the reach the target may be, in blocks, 0 or more
     */
    public boolean canBite(LivingEntity target, double extraBlocks) {
        return this.isWithinBiteReach(target, extraBlocks)
                && ActReach.isBeforeMouth(this, target.position(), ActReach.HALF_ANGLE);
    }

    /** A mob without a reach of its own, such as a zombie or a wolf, bites the body box and not only the legs. */
    @Override
    public AABB getHitbox() {
        return this.bodyBoxInWorld().setMinY(super.getHitbox().minY);
    }

    /**
     * Returns whether a target is near enough for a bite of this animal, in whatever direction it
     * is ({@link #canBite} asks for that too): the distance to the target's position is at most the
     * square root of (3 x this width)^2 + the target's width, and the blocks added to it. The width of a dinosaur is
     * that of its body box.
     *
     * @param target the target of the bite
     * @param extraBlocks how far beyond the reach the target may be, in blocks, 0 or more
     */
    public boolean isWithinBiteReach(LivingEntity target, double extraBlocks) {
        return this.isWithinBiteReach(target, extraBlocks, this.position());
    }

    /** {@link #isWithinBiteReach(LivingEntity, double)} for an animal with its feet at another place. */
    public boolean isWithinBiteReach(LivingEntity target, double extraBlocks, Vec3 feet) {
        double ownReach = this.bodyBox().width() * BITE_REACH_WIDTHS;
        float targetWidth = target instanceof Dinosaur other ? other.bodyBox().width() : target.getBbWidth();
        double reach = Math.sqrt(ownReach * ownReach + targetWidth) + extraBlocks;
        return feet.distanceToSqr(target.position()) <= reach * reach;
    }

    /**
     * Returns the speed modifier with which this animal runs at its attack target: the run speed of its skin set
     * against its walk speed ({@link MassRules#runModifier}), or 1.5 for a species with no run speed. It works on the
     * animal's own movement attribute, so an animal that still grows and one with a speed gene run at their own share.
     * It is the server's only: a client has no species records of a dedicated server.
     */
    public float runModifier() {
        SpeciesData.Movement movement = this.skinProfile().movement();
        // A species file has both speeds or none. Tested first, so that no default is boxed in each tick.
        if (movement.walkSpeed().isEmpty() || movement.runSpeed().isEmpty()) {
            return DEFAULT_RUN_MODIFIER;
        }
        return (float) MassRules.runModifier(movement.walkSpeed().orElseThrow(), movement.runSpeed().orElseThrow());
    }

    /**
     * Returns the speed modifier of a wish: 0 for the amble of the animal's skin set, 1 for its run, and even factors
     * of the ground speed between them ({@link MassRules#paceSpeed}). 1, its one walk, for a species with no speeds. As
     * {@link #runModifier}, it works on the animal's own movement attribute and is the server's only. The ground speed
     * goes with its square ({@link GroundSpeed#groundSpeed}).
     *
     * @param wish how fast the animal wants to go, held to 0 to 1; {@link #STROLL} for a calm walk
     */
    public float paceModifier(double wish) {
        SpeciesData.Movement movement = this.skinProfile().movement();
        if (movement.walkSpeed().isEmpty() || movement.runSpeed().isEmpty()) {
            return 1F;
        }
        double pace = MassRules.paceSpeed(movement.ambleSpeed(), movement.runSpeed().orElseThrow(), wish);
        return (float) MassRules.attributeFactor(pace / movement.walkSpeed().orElseThrow());
    }

    /**
     * Returns the speed modifier of a new stroll. Its wish is drawn between {@link #slowestStroll} and {@value
     * #FASTEST_STROLL}, below and above {@link #STROLL} with equal chance. Call it once for each walk.
     */
    public float strollModifier() {
        return this.paceModifier(strollWish(this.slowestStroll(), this.random.nextDouble()));
    }

    /**
     * Returns the wish of a stroll. A species file can name a walk above the middle of the strolls,
     * or above their end: no stroll is slower than that walk either.
     *
     * @param slowest the lowest wish of the species ({@link #slowestStroll})
     * @param draw a random number, 0 to below 1
     */
    static double strollWish(double slowest, double draw) {
        return MassRules.drawRoundMiddle(
                slowest, Math.max(STROLL, slowest), Math.max(FASTEST_STROLL, slowest), draw);
    }

    /** Returns the speed modifier of the fastest stroll: an animal that is faster runs. */
    public float fastestStrollModifier() {
        return this.paceModifier(Math.max(FASTEST_STROLL, this.slowestStroll()));
    }

    /** Returns the lowest wish of a stroll of this animal: no stroll is slower than its walk before F2.2. */
    public double slowestStroll() {
        SpeciesData.Movement movement = this.skinProfile().movement();
        if (movement.walkSpeed().isEmpty() || movement.runSpeed().isEmpty()) {
            return SLOWEST_STROLL;
        }
        return Math.max(SLOWEST_STROLL, MassRules.paceWish(movement.ambleSpeed(),
                movement.runSpeed().orElseThrow(), movement.walkSpeed().orElseThrow()));
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        BrainCount.stepBegins();
        super.customServerAiStep(level);
        this.forgetEndedHunt();
        // Before the brain and the stamina: they read the swim speed and the end of a rest in deep water.
        SwimEffort.tick(this);
        this.standingGraze.tick(level, this);
        // SmartBrainLib 2 ticks the brain after this method returns, so the steps below read last tick's brain result.
        // Stamina drains only while the animal moves under its own power: a navigation path, a wanted
        // position in the move control or a hunter that keeps up beside its prey, and the body actually moving. Not
        // velocity alone: a shove from another animal is velocity too. The server owns stamina, so it decides here;
        // the animation predicate runs on the client only.
        boolean selfPropelled = this.ownMoveControl().isSelfPropelled();
        this.entityData.set(SHOULD_TICK_STAMINA, selfPropelled || SwimEffort.swims(this));
        this.youngGuard.tickAlone(level, this);
        LabHatchling.noteWayHome(level, this);
        // It is sent only when it changes. The other status byte follows the brain (afterBrainTick).
        this.entityData.set(URGENT_NEED, DinoStatus.needOf(this).id());
        BrainCount.stepEnds();
    }

    @Override
    public List<? extends ExtendedSensor<? extends Dinosaur>> getSensors(Dinosaur owner) {
        NearestWaterSourceSensor<Dinosaur> waterSourceSensor = new NearestWaterSourceSensor<>();
        waterSourceSensor.setPredicate((dinosaur, block) -> dinosaur.canTargetWaterSource(block));
        waterSourceSensor.setRadius(20);
        waterSourceSensor.scanRate(SensorSpread.every(() -> SCAN_TICKS));
        // SmartBrainLib keeps one callback per sensor: what follows a scan goes into that method.
        waterSourceSensor.afterScanning(Dinosaur::afterWaterScan);
        NearestFeederSensor<Dinosaur> feederSensor = new NearestFeederSensor<>();
        feederSensor.setPredicate((dinosaur, block) -> dinosaur.canTargetFeeder(block));
        feederSensor.setRadius(20);
        feederSensor.scanRate(SensorSpread.every(() -> SCAN_TICKS));
        feederSensor.afterScanning(Dinosaur::afterFeederScan);
        NearbyBlocksSensor<Dinosaur> fenceProximinitySensor = new NearbyBlocksSensor<>();
        // No animal looks for a fence to break, however hungry it is: the scan covers its own box only.
        fenceProximinitySensor.detectionRadius(0);
        // SmartBrainLib 2 scans blocks every 30 ticks by default; the server file's 20 is the
        // 1.x rate. The function runs at each scan, in the server brain tick, so it reads the
        // server file only while a server runs; getSensors also runs on the client, where that
        // file may be unloaded.
        fenceProximinitySensor.scanRate(SensorSpread.every(NublarConfig::fenceSensorScanIntervalTicks));
        fenceProximinitySensor.setPredicate((dinosaur, block) -> block.getSecond().is(BlockInit.ELECTRIC_FENCE.get()));
        NearestItemSensor<Dinosaur> foodItemSensor = new NearestItemSensor<>();
        // Not outside the home of a lone lab hatchling: a nearer item there would hide one inside.
        foodItemSensor.setPredicate((dinosaur, item) -> dinosaur.canTargetFoodItem(item)
                && LabHatchling.mayGoTo(dinosaur, item.getX(), item.getZ()));
        foodItemSensor.setRadius(FOOD_ITEM_RANGE);
        foodItemSensor.scanRate(SensorSpread.every(() -> SCAN_TICKS));
        foodItemSensor.afterScanning(Dinosaur::afterItemScan);
        NearbyLivingEntitySensor<Dinosaur> nearbyLivingEntitySensor = new NearbyLivingEntitySensor<>();
        nearbyLivingEntitySensor.scanRate(SensorSpread.every(() -> SCAN_TICKS));
        nearbyLivingEntitySensor.afterScanning(Dinosaur::afterNearbyScan);
        return List.of(
                waterSourceSensor,
                feederSensor,
                nearbyLivingEntitySensor,
                foodItemSensor,
                fenceProximinitySensor
        );
    }

    /** Runs after each scan of the water sensor. */
    private void afterWaterScan() {
        BrainCount.addScan();
        this.ladderGates.mark();
    }

    /** Runs after each scan of the feeder sensor. */
    private void afterFeederScan() {
        BrainCount.addScan();
        this.ladderGates.mark();
    }

    /** Runs after each scan of the item sensor, which asks the level for entities once. */
    private void afterItemScan() {
        BrainCount.addScan();
        BrainCount.addItemQuery();
        this.foodFinds.itemsScanned((ServerLevel) this.level(), this.level().getGameTime());
        this.ladderGates.mark();
    }

    /** Runs after each scan of the nearby-entity sensor. A close prey is picked from its new list. */
    private void afterNearbyScan() {
        BrainCount.addScan();
        this.ladderGates.markNearbyScan(this.level().getGameTime());
    }

    // The ladder: one rung runs at a time, the highest that is due, and the core beside it.

    /**
     * Returns the rungs in the order in which the brain asks them, in a new array. Only the library
     * asks for it, when it builds a brain: {@link #getCurrentRelevantActivity} picks the rung.
     */
    @Override
    public Activity[] getActivityActivationPriority() {
        Activity[] order = new Activity[Ladder.RUNGS.length];
        for (int i = 0; i < order.length; i++) {
            order[i] = Ladder.RUNGS[i].activity();
        }
        return order;
    }

    /** Returns the highest rung that is due. It runs at the end of each brain tick and makes no object. */
    @Override
    public Optional<Activity> getCurrentRelevantActivity(Predicate<Activity> canRunActivity) {
        for (Ladder.Rung rung : Ladder.RUNGS) {
            if (canRunActivity.test(rung.activity())) {
                return rung.answer();
            }
        }
        return Optional.empty();
    }

    @Override
    public Set<Activity> getScheduleIgnoringActivities() {
        return SCHEDULE_IGNORING;
    }

    /**
     * Returns the group of a rung with a gate: its behaviours ({@link #rungBehaviours}) and the gate
     * memory that lets it run. A rung with no behaviour stays out of the brain, so it never runs.
     * The library adds the fight and the idle group itself, so for these two it gets an empty one.
     */
    @Override
    public ActivityBuilder<? extends Dinosaur> getActivityGroupFor(Activity activity) {
        MemoryModuleType<Boolean> gate = Ladder.gateOf(activity);
        if (gate == null) {
            return SmartBrainOwner.super.getActivityGroupFor(activity);
        }
        return ActivityBuilder.<Dinosaur>create(activity)
                .behaviourPriorityBase(RUNG_PRIORITY)
                .behaviours(this.rungBehaviours(activity))
                .addMemoryRequirement(gate, MemoryStatus.VALUE_PRESENT);
    }

    /**
     * Returns the behaviours of a rung with a gate, in their order. The hunt, the feed and the rest rung have some yet.
     *
     * @implSpec The brain is built in the constructor of {@code LivingEntity}, before the fields of
     *     a dinosaur are set. So an override reads no instance field. A behaviour may, when it runs.
     * @param activity the activity of the rung; never the core, the fight or the idle activity
     */
    protected List<BehaviorControl<? super Dinosaur>> rungBehaviours(Activity activity) {
        if (activity.equals(ActivityInit.HUNT.get())) {
            return this.huntBehaviours(activity);
        }
        if (activity.equals(ActivityInit.FEED.get())) {
            return feedBehaviours(activity);
        }
        return activity.equals(Activity.REST) ? restBehaviours() : List.of();
    }

    /**
     * The hunt rung: the first of these that can begin. It is empty for a species that cannot hunt.
     *
     * @param hunt its activity, to which all that it writes belongs
     */
    private List<BehaviorControl<? super Dinosaur>> huntBehaviours(Activity hunt) {
        List<ExtendedBehaviour<? super Dinosaur>> hunts = behavioursOfSpecies(this, DinoActivity.HUNT, List.of(
                // No hunt starts in a flinch or a startle: the meal or the drink that it stopped comes first after it.
                new SoloHuntingBehaviour<>(this::isNewPrey)
                        .startCondition(dinosaur -> !dinosaur.isInterrupted() && mayHunt(dinosaur)),
                preyWalk(hunt)
                        .startCondition(Dinosaur::mayHunt)
                        .stopIf(dino -> BrainUtil.hasMemory(dino, MemoryModuleType.ATTACK_TARGET))));
        if (hunts.isEmpty()) {
            return List.of();
        }
        // Before all others: a swimmer with no path leaves the water first.
        hunts.addFirst(new ClimbOutOfWater<>());
        return List.of(firstApplicable(hunts));
    }

    /**
     * Whether a hunt or a walk to find prey may start: the animal stands, and its gate is open still, also in the tick
     * in which the brain is about to leave the rung.
     */
    private static boolean mayHunt(Dinosaur dinosaur) {
        return BrainUtil.hasMemory(dinosaur, MemoryModuleTypeInit.HUNT_DUE.get()) && !Rest.isDown(dinosaur);
    }

    /** The walk of a hunter that looks for prey. */
    private static SoloHuntRoamBehaviour<Dinosaur> preyWalk(Activity hunt) {
        return new SoloHuntRoamBehaviour<Dinosaur>(new Owner(hunt, Kind.SEARCH))
                .dontAvoidWater()
                .setRadius(PREY_WALK_BLOCKS, PREY_WALK_BLOCKS_UP)
                .speedModifier((dinosaur, pos) -> dinosaur.strollModifier());
    }

    /** The rest rung: the rest alone. */
    private static List<BehaviorControl<? super Dinosaur>> restBehaviours() {
        return List.of(
                // No rest starts in a flinch or a startle: the meal or the drink that it stopped comes first after it.
                new Rest<Dinosaur>(Dinosaur::lieDownTicks)
                        .startCondition(dinosaur -> !dinosaur.isInterrupted() && mayLieDown(dinosaur))
                        .whenStarting(dinosaur -> DinoAnimationUtils.setAnimationState(dinosaur,"sit",true)));
    }

    /**
     * Whether a rest may start: no higher rung takes over in this tick, and a hungry meat eater has looked for a
     * carcass. Else the animal would lie down, get up at once and only then eat.
     */
    private static boolean mayLieDown(Dinosaur dinosaur) {
        return !BrainUtil.hasMemory(dinosaur, MemoryModuleTypeInit.HUNT_DUE.get())
                && !BrainUtil.hasMemory(dinosaur, MemoryModuleTypeInit.FEED_DUE.get())
                && !dinosaur.foodFinds().waitsForFirstCarcassSearch();
    }

    /**
     * The feed rung: the walks to what a sensor found, and beside them the first of the others that
     * can begin.
     *
     * @param feed its activity, to which all that it writes belongs
     */
    private static List<BehaviorControl<? super Dinosaur>> feedBehaviours(Activity feed) {
        GrazePlant<Dinosaur> plantMeal = new GrazePlant<>(feed);
        List<ExtendedBehaviour<? super Dinosaur>> acts = List.of(
                // Before all others: a swimmer with no path leaves the water first.
                new ClimbOutOfWater<>(),
                // It sets its own pose: the animal stands still for a moment first. One that is down gets up before,
                // and a tired swimmer goes to its bank before.
                new Drink<>(feed).startCondition(Dinosaur::mayStartMeal).stopIf(Dinosaur::seeksBank),
                // The meals set their own pose too, and a swimmer that gets tired leaves them for its bank.
                new EatFromMeatFeeder<>(feed).startCondition(Dinosaur::mayStartMeal).stopIf(Dinosaur::seeksBank),
                new Eat<>(feed).startCondition(Dinosaur::mayStartMeal).stopIf(Dinosaur::seeksBank),
                // A fresh kill is a carcass only after its death clip, so a tired hunter can lie down beside it before
                // it eats.
                new EatCarcass<>(feed).startCondition(dinosaur -> !Rest.isDown(dinosaur)).stopIf(Dinosaur::seeksBank),
                // The last of the foods: the plants that a plant eater finds where they grow.
                plantMeal.startCondition(Dinosaur::mayStartMeal).stopIf(Dinosaur::seeksBank),
                new WalkToPlant<>(plantMeal, new Owner(feed, Kind.NEED_WALK))
                        .startCondition(Dinosaur::mayStartMeal).stopIf(Dinosaur::seeksBank));
        return List.of(
                new SetWalkTargetToWaterSource<>(new Owner(feed, Kind.NEED_WALK))
                        .startCondition(Dinosaur::mayWalkForNeed),
                new WalkToNearestFeeder<>(new Owner(feed, Kind.NEED_WALK))
                        .startCondition(Dinosaur::mayWalkForNeed),
                new SetWalkTargetToFoodItem<>(new Owner(feed, Kind.NEED_WALK))
                        .predicate(Dinosaur::canTargetFoodItem)
                        .startCondition(Dinosaur::mayWalkForNeed),
                firstApplicable(acts));
    }

    /** Returns a group that runs the first of these behaviours that can begin. */
    private static FirstApplicableBehaviour<Dinosaur> firstApplicable(
            List<ExtendedBehaviour<? super Dinosaur>> behaviours) {
        FirstApplicableBehaviour<Dinosaur> group = new FirstApplicableBehaviour<>(List.of());
        behaviours.forEach(group::add);
        return group;
    }

    /**
     * Returns the behaviours of a rung that the species of an animal has: without those that need a
     * capability which it lacks ({@link SpeciesCapabilities}).
     */
    private static <B extends BehaviorControl<?>> List<B> behavioursOfSpecies(
            Dinosaur owner, DinoActivity rung, List<B> behaviours) {
        List<B> own = new ArrayList<>(behaviours);
        own.removeIf(behaviour ->
                SpeciesCapabilities.leavesOut(owner.getType(), rung, behaviour.debugString()));
        return own;
    }

    /** The core activity: always active, next to the rung that runs. */
    @Override
    public List<? extends BehaviorControl<?>> getAlwaysRunningBehaviours(Dinosaur owner) {
        return behavioursOfSpecies(owner, DinoActivity.CORE, List.of(
                // Before all others, right after the sensors: what they found decides the pick of the same tick.
                new RefreshGates(),
                // The bank comes before the needs of a tired swimmer.
                new SeekBank<>(new Owner(Activity.CORE, Kind.BANK)),
                new DinosaurLookAtTarget<>().stopIf(dinosaur -> dinosaur.isDrinking() || dinosaur.isDeadOrDying()),
                // It does not start in a drink or a meal, whatever else the animal wants to walk to. An animal that is
                // down keeps its walk target, and walks when it stands again.
                new ChaseWalk()
                        .startCondition(dinosaur ->
                                !dinosaur.isDrinking() && !dinosaur.isEating() && !Rest.isDown(dinosaur))
                        .stopIf(dinosaur -> Rest.isDown(dinosaur) || dinosaur.isDrinking() || dinosaur.isEating() || dinosaur.isDeadOrDying()),
                new SetHunting<>(),
                new CalfFollow(new Owner(Activity.CORE, Kind.FOLLOW))
                        .startCondition(calf -> !calf.seeksBank()),
                // Here, so that an animal whose rest was cut gets up whatever it does next.
                new GettingUpFromRestBehaviour<Dinosaur>(Dinosaur::getUpTicks)
                        .whenStarting(dinosaur -> DinoAnimationUtils.setAnimationState(dinosaur,"getup",true))
                        .whenStopping(dinosaur ->DinoAnimationUtils.setAnimationState(dinosaur,"getup",false)),
                new ThreatDisplay<>(34, new Owner(Activity.CORE, Kind.OTHER))
        ));
    }

    /** Whether a walk to water or food may start: the way of a tired swimmer to a bank comes first. */
    private static boolean mayWalkForNeed(Dinosaur dinosaur) {
        return !dinosaur.seeksBank();
    }

    /** Whether a drink or a meal in reach may start: an animal that is down gets up first. */
    private static boolean mayStartMeal(Dinosaur dinosaur) {
        return mayWalkForNeed(dinosaur) && !Rest.isDown(dinosaur);
    }

    @Override
    public List<? extends BehaviorControl<?>> getIdleBehaviours(Dinosaur owner) {
        List<ExtendedBehaviour<? super Dinosaur>> habits = List.of(
                // Before all others: a swimmer with no path leaves the water first.
                new ClimbOutOfWater<>(),
                // TODO(DEAD): a Panic behaviour was commented out here; left unwired.
                new OwnedRandomWalk(new Owner(Activity.IDLE, Kind.STROLL))
                        .dontAvoidWater().setRadius(10, 4)
                        .speedModifier((dinosaur, pos) -> dinosaur.strollModifier())
                        // Last, because it sets the limits of the stroll: no jump that a young of this animal cannot make (D1094).
                        .isValidPositionIf((dinosaur, pos) -> !BrainUtil.hasMemory(dinosaur, MemoryModuleTypeInit.BRAIN_OVERRIDE.get())
                                && YoungGuard.mayStrollTo(dinosaur, pos))
                        .startCondition(dinosaur -> dinosaur.isIdle() && !Rest.isDown(dinosaur)
                                && mayStroll(dinosaur)
                                && dinosaur.youngGuard().mayStroll(dinosaur.level().getGameTime())
                                // Last: the pause between two strolls counts from the first tick in which all else allows one.
                                && dinosaur.linger().mayStroll(dinosaur.level().getGameTime(), dinosaur.getRandom())));
        return List.of(firstApplicable(habits));
    }

    /**
     * Whether a stroll may start: no higher rung takes over in this tick, in which the animal finds food or water, sees
     * its prey or gets tired. A hungry meat eater looks for a carcass before its first stroll too, and a hunter for what
     * its prey left.
     */
    private static boolean mayStroll(Dinosaur dinosaur) {
        return !BrainUtil.hasMemory(dinosaur, MemoryModuleTypeInit.REST_DUE.get()) && mayLieDown(dinosaur)
                && !dinosaur.foodFinds().looksForWhatItsPreyLeft();
    }

    /** Returns the walk of a hunter that looks for prey, with no start condition, for a GameTest. */
    public static BehaviorControl<? super Dinosaur> lookForPrey() {
        return preyWalk(ActivityInit.HUNT.get());
    }

    /** The fight activity: SmartBrainLib runs it while the attack target is set and clears the target when it ends. */
    @Override
    public List<? extends BehaviorControl<?>> getFightingBehaviours(Dinosaur owner) {
        return List.of(
                new InvalidateAttackTarget<Dinosaur>()
                        .invalidateIf((dinosaur, target) -> !dinosaur.isValidTarget(target)),
                new OwnedAttackWalk(new Owner(Activity.FIGHT, Kind.FIGHT))
                        .speedModifier((attacker, target) -> attacker.runModifier()),
                new BreakFenceBehaviour<>(20, new Owner(Activity.FIGHT, Kind.FIGHT))
                        .startCondition(dinosaur -> !Rest.isDown(dinosaur)),
                new BiteAttack(20, new Owner(Activity.FIGHT, Kind.FIGHT))
                        .startCondition(dinosaur -> !Rest.isDown(dinosaur))
        );
    }
    private int flinchAnimTicks;
    private int restTicks;

    /**
     * The server-side tick is a fixed sequence of steps; the call order below matches the
     * original inline code exactly and must not change. Before them, on the server: the
     * first-tick set-up ({@link #onFirstServerTick}), or the growth pass when it is due, which also
     * takes a data pack or config reload (a dead animal does not grow); then the natural heal
     * ({@link GenomeEffects#tickRegen}), here and not in the AI step, which vanilla skips for a mob
     * with no AI.
     */
    @Override
    public void tick() {
        if (!this.level().isClientSide()) {
            BrainCount.tickBegins();
            if (this.firstTick) {
                this.onFirstServerTick();
            } else if (GrowthPass.isDue(this) && !this.isDeadOrDying()) {
                GrowthPass.run(this);
            }
            this.nextRegenGameTime = GenomeEffects.tickRegen(this, this.nextRegenGameTime);
            // After the size and before the first move: a loaded animal can be under a low roof.
            LowPose.tick(this);
            BrainCount.tickEnds();
        }
        super.tick();
        if (!this.level().isClientSide()) {
            BrainCount.tickBegins();
        }

        tickFlinchAnimation();

        if (level().isClientSide()) {
            // A new gene table (a gene-data sync after /reload) rebuilds the client's gene factors
            // before the gait reads the size; else one table read and a compare.
            GenomeEffects.followGeneTable(this);
            this.animator.clientTick();
        } else {
            this.oneShots.serverTick();
            this.footSteps.tick();
        }

        if(!level().isClientSide() && !this.isDeadOrDying()) {
            // TODO(BUG): the socialDrainTick++ increment was commented out in the original, so
            // the social-drain branch below never fires.
            if(this.isResting()) {
                this.restTicks++;
            }
            if(this.shouldTickStamina()) {
                this.staminaDrainTick++;
            }

            tickBreedingCooldown();
            tickStaminaDrain();
            tickRestRecovery();
            tickSocialDrain();
            detectNewDay();
            if(this.isNewDay){
                processNewDay();
            }
            processThirstSchedule();
            processHungerSchedule();
            // The hungry flag follows the bar (set below 75 %, cleared above 90 %, lead 2026-10-27), also for a bar
            // set by a command; a hunter that no longer wants food stops hunting, and so does one
            // whose diet lost its meat at a reload. A species that cannot hunt keeps no flag either.
            DinoNeedsUtils.updateHungryFlag(this);
            // One with no prey goes to a feeder with its food as soon as it knows one; a fight goes on.
            if(BrainUtil.hasMemory(this, MemoryModuleTypeInit.HUNTING.get())
                    && (!SpeciesCapabilities.of(this.getType()).contains(Capability.HUNT)
                            || !DinoNeedsUtils.isHungry(this) || !this.eatsMeat()
                            || this.leavesHuntForFeeder())){
                BrainUtil.clearMemory(this, MemoryModuleTypeInit.HUNTING.get());
                this.ladderGates.mark();
            }
            // Last of the needs: it can kill the animal, and a dead one gets no step (D466).
            DinoNeedsUtils.tickEmptyBars((ServerLevel) this.level(), this);
        }
        // Last: the animal has moved, and it may have grown or gone.
        DinosaurPart.follow(this, this.bodyParts);
        if (this.level() instanceof ServerLevel serverLevel && !this.isRemoved()) {
            this.bodyHits.tick(serverLevel);
        }
        if (this.spinWatch != null) {
            this.reportSpin(this.spinWatch);
        }
        if (!this.level().isClientSide()) {
            BrainCount.tickEnds();
        }
    }

    /** Writes one line with what this animal does when it has turned round and round on its spot. */
    private void reportSpin(SpinWatch watch) {
        boolean standsAlone = this.onGround() && !this.isPassenger() && !this.isVehicle();
        if (!watch.tick(this.getYRot(), this.getX(), this.getY(), this.getZ(), standsAlone,
                this.level().getGameTime())) {
            return;
        }
        List<String> behaviours = new ArrayList<>();
        for (BehaviorControl<?> behaviour : this.getBrain().getRunningBehaviors()) {
            behaviours.add(behaviour.debugString());
        }
        WalkTarget walk = this.remembered(MemoryModuleType.WALK_TARGET);
        PositionTracker look = this.remembered(MemoryModuleType.LOOK_TARGET);
        Path path = this.getNavigation().getPath();
        LOG.warn("Dinosaur {} ({}) spins on its spot at {}: {}, running {}, walk target {}, next node {}, last node {},"
                        + " look target {}",
                this.getId(), EntityType.getKey(this.getType()), this.blockPosition().toShortString(), this.activity,
                behaviours, walk == null ? null : walk.getTarget().currentBlockPosition(),
                path == null || path.isDone() ? null : path.getNextNodePos(),
                path == null || path.getEndNode() == null ? null : path.getEndNode().asBlockPos(),
                look == null ? null : look.currentBlockPosition());
    }

    private boolean leavesHuntForFeeder() {
        return BrainUtil.getTargetOfEntity(this) == null
                && this.level() instanceof ServerLevel level
                && this.foodFinds.usableFeeder(level, level.getGameTime()) != null;
    }

    /** A vehicle moves its passenger after the passenger's tick, so the parts follow once more. */
    @Override
    public void rideTick() {
        super.rideTick();
        DinosaurPart.follow(this, this.bodyParts);
    }

    /**
     * Counts down the flinch animation and clears the flag when it has played out. A flinch that ends
     * without this count, on a client that saw only its last part, leaves nothing for the next one.
     */
    void tickFlinchAnimation() {
        if (!this.isFlinching()) {
            this.flinchAnimTicks = 0;
            return;
        }
        this.flinchAnimTicks++;
        if (this.flinchAnimTicks > this.flinchTicks()) {
            this.entityData.set(IS_FLINCHING_STATE, false);
            this.flinchAnimTicks = 0;
        }
    }

    /**
     * At cooldown 0 the (gender == 1) partner with a mate attempts breeding; the counter then
     * counts up to 2000 before resetting to 0. Does nothing while the breeding switch
     * ({@link NublarFeatures#breeding()}) is off.
     *
     * <p>TODO(BUG): the initiator check uses {@code getDinoGender() == 1.0F} while other code
     * treats 2.0 as male.
     */
    private void tickBreedingCooldown() {
        if (!NublarFeatures.breeding()) {
            return;
        }
        if(this.breedingCoolDown == 0){
            if(this.getDinoGender() == 1.0F && this.hasMate()) {
                this.tryBreedWithMate();
                this.breedingCoolDown++;
            }
        }
        if(this.breedingCoolDown >= 1){
            this.breedingCoolDown++;
        }
        if(this.breedingCoolDown > BREEDING_COOLDOWN_RESET){
            this.breedingCoolDown = 0;
        }
    }

    private void tickStaminaDrain() {
        if(this.staminaDrainTick >= STAMINA_DRAIN_INTERVAL_TICKS && this.shouldTickStamina()){
            DinoNeedsUtils.tickStamina(this);
            if(DinoNeedsUtils.isTired(this) && !BrainUtil.hasMemory(this, MemoryModuleTypeInit.IS_TIRED.get())){
                BrainUtil.setMemory(this, MemoryModuleTypeInit.IS_TIRED.get(), true);
                this.ladderGates.mark();
            }
            this.staminaDrainTick = 0;
        }
    }

    private void tickRestRecovery() {
        if (this.isResting()
                && restTicks >= REST_RECOVERY_INTERVAL_TICKS
                && !SwimEffort.swims(this)) {
            if(DinoNeedsUtils.getMaxStamina(this) > DinoNeedsUtils.getCurrentStamina(this)) {
                float stamina = DinoNeedsUtils.getCurrentStamina(this);
                // Never above the maximum: a full bar is what ends the rest.
                float newStamina = Math.min(
                        DinoNeedsUtils.getMaxStamina(this), stamina + REST_STAMINA_RECOVERY);
                DinoNeedsUtils.setCurrentStamina(this, newStamina);
            }
            restTicks = 0;
        }
    }

    // TODO(DEAD): dead branch - socialDrainTick is never incremented (see tick()) and
    // DinoNeedsUtils.tickSocial() is an empty stub.
    private void tickSocialDrain() {
        if(this.socialDrainTick >= SOCIAL_DRAIN_INTERVAL_TICKS){
            DinoNeedsUtils.tickSocial();
            this.socialDrainTick = 0;
        }
    }

    private void detectNewDay() {
        int today = dayOf(this.level().getOverworldClockTime());
        if(cachedDayTime != today){
            cachedDayTime = today;
            this.isNewDay = true;
        }
    }

    /**
     * The first day of a new animal: its bars start full, so the day that runs takes no step, and
     * neither does this tick. Only the later times of that day take one. World day 0 has no times.
     */
    private void startFirstDay() {
        long clock = this.level().getOverworldClockTime();
        this.cachedDayTime = dayOf(clock);
        if (this.cachedDayTime != 0) {
            this.rollNeedTimes(clock % DAY_LENGTH + 1);
        }
    }

    /**
     * The world day of {@code clock}: whole days since day 0. The division is done on the
     * {@code long} clock, so a clock of 2^31 ticks or more (about 3.4 years of server time, or a
     * {@code /time set}) still gives its day. The result is an {@code int}, as the saved day
     * count: it wraps from {@link Integer#MAX_VALUE} to {@link Integer#MIN_VALUE} at the dawn of
     * day 2^31 (about 81 700 years at 20 ticks a second). Consecutive days still differ there,
     * so the wrap gives one new day, the right one, and no extra one.
     *
     * @param clock the overworld clock, in ticks
     */
    static int dayOf(long clock) {
        return (int) (clock / DAY_LENGTH);
    }

    /**
     * Day rollover: resets the meals of the day, applies one hunger and one thirst step, and rolls
     * a fresh random hunger/thirst schedule ({@link #rollNeedTimes}).
     */
    private void processNewDay() {
        this.isNewDay = false;
        BrainUtil.setMemory(this,MemoryModuleTypeInit.MEAL_COUNTER.get(), 0);
        DinoNeedsUtils.tickThirst(this);
        DinoNeedsUtils.tickHunger(this);
        this.rollNeedTimes(this.level().getOverworldClockTime() % DAY_LENGTH);
    }

    /**
     * Rolls the hunger and thirst times of the day inside the species' active hours, moved as far as
     * this animal sleeps later than its species ({@link SleepHours#needTime}). They replace
     * any times left from an earlier day, such as those saved before dawn or those a nocturnal
     * animal misses when sleep skips the night. Missed times give no step. An animal whose day
     * starts late (the first tick after a summon or a hatch, or a load on a later day) gets only
     * the day's remaining steps.
     *
     * @param earliest the earliest time of day that is kept, in ticks
     */
    private void rollNeedTimes(long earliest) {
        SpeciesData species = this.getSpeciesData();
        SpeciesData.CarriedOver needs = species.carriedOver();
        long activeStart;
        long activeEnd;

        // A cathemeral species keeps the day schedule; only a nocturnal one eats and drinks by night.
        if(species.behaviour().activityWindow() == ActivityWindow.NOCTURNAL){
            activeStart = NOCTURNAL_ACTIVE_START;
            activeEnd = NOCTURNAL_ACTIVE_END;
        } else {
            activeStart = DIURNAL_ACTIVE_START;
            activeEnd = DIURNAL_ACTIVE_END;
        }
        int shiftOfDay = SleepHours.shiftOfDay(SleepHours.ofSpecies(species.behaviour()), this.sleepWindows());
        int offset = this.sleepOffset();
        Random random = new Random();
        // A time already past is drawn but not kept: an animal whose new day runs late (it
        // appeared or loaded then) gets no burst of the day's earlier ticks. At dawn the time of
        // day is 0, so an animal that lives through the day keeps every time.
        hungerSchedule.clear();
        thirstSchedule.clear();
        for (int i = 0; i < needs.eatRatePerDay() - 1; i++) {
            long hungerTime = SleepHours.needTime(random.nextInt((int)activeStart,(int) activeEnd), shiftOfDay, offset);
            if (hungerTime >= earliest) {
                hungerSchedule.add(hungerTime);
            }
        }
        for (int i = 0; i < needs.drinkRatePerDay() - 1; i++) {
            long thirstTime = SleepHours.needTime(random.nextInt((int)activeStart,(int) activeEnd), shiftOfDay, offset);
            if (thirstTime >= earliest) {
                thirstSchedule.add(thirstTime);
            }
        }
    }

    /**
     * Removes today's thirst times that are due, and gives one thirst step if there were any.
     * Several are due at once when the animal did not tick for a part of the day, or after a
     * {@code /time add}: all of their steps could empty the bar with water beside the animal.
     */
    private void processThirstSchedule() {
        long timeOfDay = this.level().getOverworldClockTime() % DAY_LENGTH;
        if (thirstSchedule.removeIf(time -> time <= timeOfDay)) {
            DinoNeedsUtils.tickThirst(this);
        }
    }

    /** Does for hunger what {@link #processThirstSchedule} does for thirst. */
    private void processHungerSchedule() {
        long timeOfDay = this.level().getOverworldClockTime() % DAY_LENGTH;
        if (hungerSchedule.removeIf(time -> time <= timeOfDay)) {
            DinoNeedsUtils.tickHunger(this);
        }
    }

    /**
     * Clock ticks to this animal's next hunger tick, for the Debug Stick: the earliest entry left in today's schedule,
     * or the next day rollover, which always ticks hunger. 0 means an entry is due now.
     */
    public long ticksToNextHungerTick() {
        long timeOfDay = this.level().getOverworldClockTime() % DAY_LENGTH;
        long next = DAY_LENGTH - timeOfDay;
        for (long hungerTime : hungerSchedule) {
            next = Math.min(next, Math.max(0, hungerTime - timeOfDay));
        }
        return next;
    }

    Random random = new Random();

    /** Rolls 0–99; above {@value #BREEDING_ATTEMPT_THRESHOLD} both partners enter love mode. */
    public void tryBreedWithMate(){
        int attempt = random.nextInt(0,100);
        if(attempt > BREEDING_ATTEMPT_THRESHOLD) {
            this.setInLove(null);
            @Nullable Dinosaur mate = BrainUtil.getMemory(this, MemoryModuleTypeInit.MATE.get());

            if(mate != null) {
                mate.setInLove(null);
            } else {
                this.clearDinoMate();
            }
        }
    }

    /** Whether the overworld clock is in a night ({@link #isNightAt}). */
    public boolean isNight(){
        return isNightAt(this.level().getOverworldClockTime());
    }
    public boolean isDay(){
        return !this.isNight() ;
    }

    /**
     * Whether {@code clock} falls in a night: its time of day is after {@link #NIGHT_START}. The
     * remainder is taken on the {@code long} clock, so a clock of 2^31 ticks or more still gives
     * its time of day.
     *
     * @param clock the overworld clock, in ticks
     */
    static boolean isNightAt(long clock) {
        return clock % DAY_LENGTH > NIGHT_START;
    }


    //ATTRIBUTES
    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.FOLLOW_RANGE, 35)
                .add(Attributes.MOVEMENT_SPEED, BASE_MOVEMENT_SPEED)
                .add(Attributes.ATTACK_DAMAGE, 3)
                .add(Attributes.ARMOR, 2)
                .add(Attributes.SPAWN_REINFORCEMENTS_CHANCE)
                // Walk up one-block rises like a horse. With the default 0.6, a body 2 or more blocks wide never
                // gets close enough to its next path point to trigger MoveControl's jump, so it stalls at the step.
                .add(Attributes.STEP_HEIGHT, 1.0D)
                .add(BuiltInRegistries.ATTRIBUTE.wrapAsHolder(AttributesInit.DINO_ENERGY_NEED.get()),100)
                .add(BuiltInRegistries.ATTRIBUTE.wrapAsHolder(AttributesInit.DINO_THIRST_NEED.get()), 100)
                .add(BuiltInRegistries.ATTRIBUTE.wrapAsHolder(AttributesInit.DINO_HUNGER_NEED.get()),100)
                .add(BuiltInRegistries.ATTRIBUTE.wrapAsHolder(AttributesInit.DINO_SOCIAL_NEED.get()),100)
                .add(BuiltInRegistries.ATTRIBUTE.wrapAsHolder(AttributesInit.TRUST_SCORE.get()),1000)
                .add(BuiltInRegistries.ATTRIBUTE.wrapAsHolder(AttributesInit.DINO_VISION.get()),100)
                .add(BuiltInRegistries.ATTRIBUTE.wrapAsHolder(AttributesInit.DINO_AGGRESSION.get()), 0)
                .add(BuiltInRegistries.ATTRIBUTE.wrapAsHolder(AttributesInit.DINO_INTELLIGENCE.get()), 50)
                .add(BuiltInRegistries.ATTRIBUTE.wrapAsHolder(AttributesInit.DINO_FERTILITY.get()),50)
                .add(BuiltInRegistries.ATTRIBUTE.wrapAsHolder(AttributesInit.DINO_IMMUNITY.get()),0);
    }

    public boolean isDrinking() {
        return this.entityData.get(IS_DRINKING_STATE);
    }
    public boolean isEating() {return this.entityData.get(IS_EATING_STATE);}

    /**
     * Returns the clip that the server picked for the last meal or drink, as its candidate index in
     * {@link AnimationChoice}, or -1 when it picked none ({@link #ACTION_VARIANT}).
     */
    public int actionVariant() {
        return this.entityData.get(ACTION_VARIANT) - 1;
    }

    public boolean isSitting() {return this.entityData.get(IS_SITTING_STATE);}
    public boolean isRising() {
        return this.entityData.get(IS_RISING_STATE);
    }
    public boolean isResting() {
        return this.entityData.get(IS_RESTING_STATE);
    }
    public boolean isRoaring() {
        return this.entityData.get(IS_ROARING_STATE);
    }
    public boolean isAttacking() {return this.entityData.get(IS_ATTACKING_STATE);}
    public boolean isIdle(){return !this.isDrinking() && !this.isEating() && !this.isResting() && !this.isRoaring() && !this.isAttacking();}

    /**
     * Returns whether something keeps this animal at its place on purpose, so that it is not stuck: it eats, drinks,
     * attacks, breaks a fence (which has the pose of an attack), sits, rests or gets up, or a move operation has
     * its body. The server's only.
     */
    public boolean isStandingOnPurpose() {
        return this.isEating() || this.isDrinking() || this.isAttacking()
                || this.isInMoveOperation()
                || Rest.isDown(this);
    }

    /**
     * Returns whether the animal is male, by {@link DinoData#gender()}: the rolled gender, else the
     * old gene value 2.0 for male; with neither it is female.
     *
     * <p>TODO(BUG): gender encoding is inconsistent across the codebase: the breeding initiator
     * checks {@link #getDinoGender()} {@code == 1.0F} and mother selection checks {@code == 1}
     * (the breeding lines are F2.5's).
     */
    public boolean isMale() {
        return this.getDinoData().gender() == Gender.MALE;
    }

    /**
     * Returns the odd behaviour that this animal's hatch rolled from a risky genome ({@code
     * CloneRoll}); {@link RiskBehaviour#NONE} for an animal with none or one hatched before F1.5.
     * {@link #tuning()} and {@link #sleepWindows()} read it; "stresses easily" and "loner" wait for F2.5 and F2.10.
     */
    public RiskBehaviour riskBehaviour() {
        return this.getDinoData().variation().riskBehaviour();
    }

    /**
     * The gender as the old gene number, for the breeding lines and the T-Rex male layers: 2.0 for
     * a male ({@link DinoData#gender()}), 1.0 for a female that the hatch rolled, else the old gene
     * value, so an animal saved before F1.5 gives the number it gave before.
     */
    public double getDinoGender() {
        DinoData data = this.getDinoData();
        if (data.gender() == Gender.MALE) {
            return MALE_GENE_VALUE;
        }
        if (data.isGenderRolled()) {
            return FEMALE_GENE_VALUE;
        }
        return data.getGeneValue(GeneInit.GENDER.get());
    }
    // TODO(BUG): nothing ever populates the PLAYER_REPUTATION memory, and the mutators below
    // return early when the player is *not* in the map - so reputation is permanently inert.
    @Nullable
    public Map<Player,Integer> getPlayerReputationMap(){
        if(BrainUtil.hasMemory(this, MemoryModuleTypeInit.PLAYER_REPUTATION.get())){
            return BrainUtil.getMemory(this, MemoryModuleTypeInit.PLAYER_REPUTATION.get());
        } else return null;
    }

    public int getReputationForPlayer(Player player){
        if(this.getPlayerReputationMap() != null){
            return this.getPlayerReputationMap().getOrDefault(player, 0);
        } else return 0;
    }
    public void increaseReputationForPlayer(Player player, int increase){
        if(this.getPlayerReputationMap() == null || !this.getPlayerReputationMap().containsKey(player)){
            return;
        }
        Map<Player,Integer> reputationMap = this.getPlayerReputationMap();
        int currentReputation = reputationMap.get(player);
        reputationMap.remove(player);
        reputationMap.put(player,currentReputation + increase);
    }
    public void decreaseReputationForPlayer(Player player, int decrease){
        if(this.getPlayerReputationMap() == null || !this.getPlayerReputationMap().containsKey(player)){
            return;
        }
        Map<Player,Integer> reputationMap = this.getPlayerReputationMap();
        int currentReputation = reputationMap.get(player);
        reputationMap.remove(player);
        reputationMap.put(player,currentReputation - decrease);
    }

    /**
     * Returns a newborn of this animal's own type, with the size of its age. The base species of the genome does not
     * decide: a summoned parent has none. {@link #spawnChildFromBreeding} gives the newborn a genome; vanilla adds it
     * to the world as it is when a spawn egg is used on this animal.
     */
    @Override
    public @Nullable AgeableMob getBreedOffspring(ServerLevel serverLevel, AgeableMob ageableMob) {
        Dinosaur young = (Dinosaur) this.getType().create(serverLevel, EntitySpawnReason.BREEDING);
        if (young != null) {
            young.setBaby(true);
            GrowthPass.firstSize(young);
        }
        return young;
    }

    @Override
    public void spawnChildFromBreeding(ServerLevel level, Animal mate) {
        @Nullable Dinosaur dinosaur = (Dinosaur) this.getBreedOffspring(level, mate);
        Dinosaur mother;
        // TODO(BUG): part of the inconsistent gender encoding (see isMale).
        if(this.getDinoGender() == 1){
            mother = this;
        } else mother = (Dinosaur) mate;

        if(mate instanceof Dinosaur) {
            if (dinosaur != null) {
                Dinosaur father = (Dinosaur) (mother == this ? mate : this);
                // The baby gets a genome of its own: synced data must not be changed in place (P121).
                // The rolled values and the gender of the parents are theirs: the baby rolls its own.
                dinosaur.prepareHatchling(CloneRoll.bredYoung(
                        CrestLook.withShownCrest(mother.getDinoData(), mother.getUUID()),
                        CrestLook.withShownCrest(father.getDinoData(), father.getUUID()),
                        dinosaur.getSpeciesData(), dinosaur.getUUID(), level.getRandom()));
                dinosaur.setDinoFamilyUuid(this.getFamilyId());
                dinosaur.snapTo(this.getX(), this.getY(), this.getZ(), 0.0F, 0.0F);
                this.finalizeSpawnChildFromBreeding(level, mate, dinosaur);
                level.addFreshEntityWithPassengers(dinosaur);
            }
        }
    }

    /**
     * Growth stage 1, below a quarter grown: the 1.20.1 {@code isBaby()} rule of this mod. On 26.2
     * vanilla's {@code AgeableMob.isBaby()} is final and true at any negative age (stages 1 to 3), so
     * this mod's readers call this method instead. Like the other stage readers it reads a synced
     * flag, which the growth pass sets: both sides.
     */
    public boolean isDinoBaby() {
        return this.entityData.get(BABY_DATA_ID);
    }

    /**
     * The part of the size ratio that {@link #getScale()} does not hold, so vanilla's product of the
     * two is the ratio in both size modes. With {@link #SCALE_MODE} false it is the whole ratio. 1
     * for an animal with no size yet.
     */
    @Override
    public float getAgeScale() {
        if (this.entityData.get(SCALE_MODE)) {
            return this.restScale();
        }
        float ratio = this.entityData.get(SIZE_RATIO);
        return Float.isNaN(ratio) ? 1.0F : ratio;
    }

    /**
     * Vanilla's rule ({@code !isBaby()}) with the 1.20.1 baby test: only a {@link #isDinoBaby() stage 1} animal drops
     * no XP. On 26.2 {@code isBaby()} is final and true at any negative age, so stages 2 and 3 would drop none (P89).
     */
    @Override
    public boolean shouldDropExperience() {
        return !this.isDinoBaby();
    }

    /**
     * Vanilla's rule ({@code !isBaby()} and the {@code MOB_DROPS} game rule) with the 1.20.1 baby test,
     * {@link #isDinoBaby()}. On 26.2 {@code isBaby()} is final and true at any negative age (P89).
     */
    @Override
    protected boolean shouldDropLoot(ServerLevel level) {
        return !this.isDinoBaby() && level.getGameRules().get(GameRules.MOB_DROPS);
    }

    // SOUNDS

    /**
     * Returns the pitch of this animal's voice: it gets deeper from a quarter to three quarters grown ({@link
     * GrowthCurve#voicePitch}), with vanilla's random part of up to 0.2 up or down. The server picks it and sends it
     * with the sound, so every player hears the same.
     */
    @Override
    public float getVoicePitch() {
        RandomSource source = this.getRandom();
        return (float) GrowthCurve.voicePitch(this.getGrowthFraction())
                + (source.nextFloat() - source.nextFloat()) * VOICE_PITCH_SPREAD;
    }

    /** Returns how loud this animal's voice is, from 0.2 for a newborn to 1 for an adult. Both sides. */
    public float growthVolume() {
        return (float) GrowthCurve.linearShare(this.getGrowthFraction(), NEWBORN_VOLUME);
    }

    /** The volume of this animal's voice ({@link #growthVolume}), each time a little different. */
    @Override
    protected float getSoundVolume() {
        return this.growthVolume() * this.soundJitter();
    }

    /**
     * Does nothing. Vanilla plays a step each time the body has gone some way, whatever moved it. Here each foot that
     * lands makes one ({@link FootSteps}).
     */
    @Override
    protected void playStepSound(BlockPos pos, BlockState blockState) {}

    /**
     * Plays the step sound of the ground as vanilla does, quieter and higher for a young animal: a newborn's step has a
     * tenth of the volume and twice the pitch of an adult's, which are the block's own. Air has no sound.
     */
    protected void playFootfall(BlockState ground) {
        if (ground.isAir()) {
            return;
        }
        SoundType sound = ground.getSoundType();
        float fraction = (float) this.getGrowthFraction();
        float volume = Mth.lerp(fraction, NEWBORN_STEP_VOLUME, 1.0F) * this.soundJitter();
        float pitch = (float) GrowthCurve.stepPitch(fraction) * this.soundJitter();
        this.playSound(sound.getStepSound(), sound.getVolume() * VANILLA_STEP_VOLUME * volume,
                sound.getPitch() * pitch);
    }

    /** A random factor close to 1, so that no two sounds of an animal are the same. */
    private float soundJitter() {
        return 1.0F + (this.getRandom().nextFloat() * 2.0F - 1.0F) * SOUND_JITTER;
    }

    /** Growth stage 2: from a quarter to half grown. */
    public boolean isJuvanile(){
        return this.entityData.get(JUVENILE_DATA_ID);
    }

    /** Growth stage 3: between half and three quarters grown. */
    public boolean isSubAdult(){
        return this.entityData.get(SUB_ADULT_DATA_ID);
    }

    public int getGrowthStage(){
        if(this.entityData.get(BABY_DATA_ID)){
            return 1;
        }
        else if(this.entityData.get(JUVENILE_DATA_ID)){
            return 2;
        }
        else if(this.entityData.get(SUB_ADULT_DATA_ID)){
            return 3;

        } else return 4;
    }

    public boolean shouldTickStamina(){
        // A swim drains an animal that still has its resting flag too: it cannot rest in deep water.
        return this.entityData.get(SHOULD_TICK_STAMINA)
                && (!this.isResting() || SwimEffort.swims(this));
    }


    public void createDinosaurFamily(Dinosaur mate){
        UUID newFamilyId = UUID.randomUUID();
        this.setDinoFamilyUuid(newFamilyId);
        mate.setDinoFamilyUuid(newFamilyId);
    }
    public void setDinoFamilyUuid(UUID familyUuid){
        this.entityData.set(DINO_FAMILY_UUID,Optional.of(familyUuid));
    }
    public @Nullable UUID getFamilyId(){
        if(this.entityData.get(DINO_FAMILY_UUID).isPresent()) {
            return this.entityData.get(DINO_FAMILY_UUID).get();
        } else return null;
    }

    // The dying animal stays in the world for its death clip (tickDeath), so its bonds end here at once.
    // Vanilla sends the death message, to the owner only and under the game rule show_death_messages.
    @Override
    public void die(DamageSource source) {
        HerdYoung.forget(this);
        this.withdrawPathRequest();
        if (!this.dead) {
            this.diedCooked = this.diesCooked(source);
            if (!this.level().isClientSide()) {
                GrowthPass.stopAge(this);
                VitiligoWatch.stop(this);
                this.saveContainer.put(DEATH_GAME_TIME_KEY, Codec.LONG, this.level().getGameTime());
            }
        }
        super.die(source);
    }

    /**
     * The parts of the body box go with the animal, and the bonds of one that does not come back end. Vanilla does not
     * call {@link #remove} for an animal whose chunk unloads or that changes the dimension, but it calls this for each
     * removal. A client keeps what the server still shows it: a part with no animal there takes no click.
     */
    @Override
    public void onRemoval(RemovalReason reason) {
        super.onRemoval(reason);
        if (this.level().isClientSide()) {
            this.bodyParts.clear();
        } else {
            DinosaurPart.discardAll(this.bodyParts);
            this.withdrawPathRequest();
            // An animal that unloads keeps its bonds. The level is still the old one after a trip.
            if (reason.shouldDestroy() || reason == RemovalReason.CHANGED_DIMENSION) {
                HerdYoung.forget(this);
            }
        }
    }

    /** Gives up a path search that waits: an animal that is gone must hold back nobody in a line. */
    private void withdrawPathRequest() {
        if (this.navigation instanceof SearchControl search) {
            search.withdrawRequest();
        }
    }

    @Override
    public boolean canMate(Animal otherAnimal) {
        return this.isMate(otherAnimal.getUUID());
    }

    /** Only an adult can breed, and only while the breeding switch is on. */
    @Override
    public boolean canBreed() {
        return NublarFeatures.breeding() && this.isAdult();
    }

    /**
     * Server: gives an animal of a spawn egg of the mod a genome of its own, with the look and the
     * sex that the egg holds now: an average adult, or a hatchling when the egg was used on an
     * adult. Vanilla calls this after {@link #finalizeSpawn} and before it loads the entity data of
     * the stack, so that data wins, except for {@code Age}: the birth stamp that the animal gets here
     * decides its age ({@link GrowthPass#save}).
     */
    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        SpawnEggChoice choice = components.get(DataComponentInit.SPAWN_EGG.get());
        if (choice != null) {
            this.prepareSpawn(choice.genome(this.getType(), this.getSpeciesData(), this.getUUID()),
                    this.isBaby() ? 0.0D : 1.0D);
        }
    }

    /**
     * Returns the spawn egg of this species and look. Vanilla takes any egg of the entity type, and
     * a species can have two.
     */
    @Override
    public @Nullable ItemStack getPickResult() {
        return ItemInit.spawnEggOf(this.getType(), this.skinSet().id())
                .map(ItemStack::new).orElse(null);
    }

    /**
     * A spawn egg on an animal of its species gives a female hatchling, and a male one while the
     * player sneaks. Vanilla makes the hatchling here and asks the egg item nothing.
     */
    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        return SpawnEggChoice.useWithSexOf(player, player.getItemInHand(hand),
                () -> super.interact(player, hand, location));
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack itemStack = player.getItemInHand(hand);

        if (this.level().isClientSide()) {
            boolean flag = this.isOwnedBy(player) || this.isTame() || itemStack.is(Items.STICK) && !(this.getLastHurtByMob() != null && this.getLastAttacker().is(player));
            return flag ? InteractionResult.CONSUME : InteractionResult.PASS;
        } else if (this.isTame()) {
            if (this.isFood(itemStack) && this.getHealth() < this.getMaxHealth()) {
                FoodProperties food = itemStack.get(DataComponents.FOOD);
                if (food == null) {
                    // A diet item with no food value, such as wheat, heals nothing. Vanilla's rule
                    // would use it up all the same, to breed.
                    return InteractionResult.PASS;
                }
                if (!player.getAbilities().instabuild) {
                    itemStack.shrink(1);
                }
                this.heal((float) food.nutrition());
                return InteractionResult.SUCCESS;
            } else {
                InteractionResult interactionresult = super.mobInteract(player, hand);
                if ((!interactionresult.consumesAction() || this.isDinoBaby()) && this.isOwnedBy(player)) {
                    this.setOrderedToSit(!this.isOrderedToSit());
                    this.jumping = false;
                    this.navigation.stop();
                    this.setTarget((LivingEntity) null);
                    return InteractionResult.SUCCESS;
                } else {
                    return interactionresult;
                }
            }
        } else if (itemStack.is(Items.STICK)) {
            if (!player.getAbilities().instabuild) {
                itemStack.shrink(1);
            }

            if (this.random.nextInt(3) == 0) {
                this.increaseReputationForPlayer(player,10);

                if(!this.isTame() && this.getReputationForPlayer(player) > 100){
                    this.tame(player);
                }
                this.navigation.stop();
                this.setTarget(null);
                this.setOrderedToSit(false);
                this.level().broadcastEntityEvent(this, (byte) 7);
            } else {
                this.level().broadcastEntityEvent(this, (byte) 6);
            }
            return InteractionResult.SUCCESS;


        } else {
            return super.mobInteract(player, hand);
        }
    }

    /**
     * Returns whether two dinosaurs can become mates: the breeding switch is on, both are living
     * adults without a mate, and their genders differ.
     *
     * @param pDinosaur the dinosaur that looks for a mate
     * @param pMate     the candidate mate
     * @return {@code true} when the two can become mates
     */
    public boolean canMateWith(Dinosaur pDinosaur, Dinosaur pMate){
        if (!NublarFeatures.breeding()) {
            return false;
        }
        if(pDinosaur.isDinoBaby() || pMate.isDinoBaby()){
            return false;
        }if(pDinosaur.isJuvanile() || pMate.isJuvanile()){
            return false;
        }if(pDinosaur.isSubAdult() || pMate.isSubAdult()) {
            return false;
        }
        if(!pDinosaur.isAlive() || !pMate.isAlive()){
            return false;
        }
        if(pDinosaur.hasMate() || pMate.hasMate()){
            return false;
        }

        return pDinosaur.getDinoGender() != pMate.getDinoGender();
    }

    public boolean isMate(UUID mateId){
        if(this.entityData.get(DINO_MATE).isPresent()) {
            return mateId == this.entityData.get(DINO_MATE).get();
        } else return false;
    }
    public boolean isFamily(LivingEntity pMob){
        if(pMob instanceof Dinosaur mob){
            if(mob.getFamilyId() != null && this.getFamilyId() != null){
            return mob.getFamilyId().equals(this.getFamilyId());
            } else return false;
        } else return false;
    }

    public boolean hasMate(){
        return !this.entityData.get(DINO_MATE).isEmpty();
    }
    public void registerDinoMate(UUID pMateId){
        this.entityData.set(DINO_MATE,Optional.of(pMateId));
    }
    public void clearDinoMate(){
        this.entityData.set(DINO_MATE, Optional.empty());
    }

    //SKIN SETTER
    /**
     * The colour of a skin layer as an ARGB int (GeckoLib 5 has no colour class): the
     * {@link LayerColour#argb()} of the layer's colour by its name ({@link DinoData#colourOf}),
     * which is {@code 0x00FFFFFF} for a layer with no colour, as before. White for a layer with
     * no basic colour. Each layer has its own colour, so no layer borrows its basic layer's
     * colour any more: no genome saved before F1.5 holds a colour.
     *
     * @param layer     the layer's draw index; the colour no longer depends on it
     * @param dinoLayer the layer, or null for the base pass, whose colour is the one of
     *                  {@code base}
     */
    public int layerColor(int layer, DinoLayer dinoLayer) {
        if (dinoLayer != null && dinoLayer.getBasicLayer() == -1) {
            return 0xFFFFFFFF;
        }
        String name = dinoLayer == null ? BASE_LAYER : dinoLayer.getLayerName();
        return this.getDinoData().colourOf(name).argb();
    }

    /**
     * Returns the horn set that this animal shows, 1 to 4: the pick of its genome, else the one
     * that its hatch saved, else the one of its UUID ({@link HornLook#set}). Only the Triceratops
     * has horn art. Allocates nothing, so the renderer may call it every frame.
     */
    public int hornSet() {
        return HornLook.set(this.getDinoData(), this.getUUID());
    }

    /**
     * Returns the horn colour that this animal shows, a place in {@link HornLook#COLOURS}, found as
     * {@link #hornSet()} finds the set ({@link HornLook#colour}). Allocates nothing.
     */
    public int hornColour() {
        return HornLook.colour(this.getDinoData(), this.getUUID());
    }

    public @Nullable SoundEvent getRoarSound(){
        return null;
    }

    /**
     * The call of a herd leader that starts a roaming journey, or null for a species with none. Nothing plays it until
     * the herds are back (F2.10).
     */
    public @Nullable SoundEvent getJourneyCallSound() {
        return null;
    }

    /** The volume of that call for an adult. Vanilla plays 4 up to 64 blocks away, 16 for each 1. */
    public float journeyCallVolume() {
        return 4;
    }

    public @Nullable SoundEvent getAttackGrowlSound(){
        return null;
    }
    public @Nullable SoundEvent getAttackSound(){
        return null;
    }

    /**
     * Cuts fire and lava damage ({@code DamageTypeTags.IS_FIRE}) by the heat resistance gene
     * ({@link GenomeEffects#fireDamage}) before vanilla takes the hit. With no damage left the
     * animal is not hurt at all, as vanilla's Fire Resistance does in this method. Runs per hit,
     * never per tick.
     */
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (!source.is(DamageTypeTags.IS_FIRE)) {
            return super.hurtServer(level, source, damage);
        }
        float taken = GenomeEffects.fireDamage(
                damage, this.geneFactors.factor(GeneInit.HEAT_RESISTANCE.get()));
        return taken > 0 && super.hurtServer(level, source, taken);
    }

    /** The stab of a spear meets this animal and its parts together, and counts once. */
    @Override
    public boolean skipAttackInteraction(Entity source) {
        if (source instanceof Player player && !this.bodyHits.isNewStab(player)) {
            return true;
        }
        return super.skipAttackInteraction(source);
    }

    /** An arrow hits this animal once, though it can meet its box and each of its parts. */
    @Override
    public ProjectileDeflection deflection(Projectile projectile) {
        ProjectileDeflection own = super.deflection(projectile);
        if (own == ProjectileDeflection.NONE && !this.bodyHits.isNewHit(projectile)) {
            return BodyHits.TAKEN;
        }
        return own;
    }

    /** The thorns of a berry bush do not get through the hide of a dinosaur (D793). */
    @Override
    public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
        return source.is(DamageTypes.SWEET_BERRY_BUSH) || super.isInvulnerableTo(level, source);
    }

    /**
     * A berry bush does not slow a dinosaur (D793). It still breaks a fall, as vanilla's rule for such a block does.
     * A cobweb and powder snow hold a dinosaur as any animal.
     */
    @Override
    public void makeStuckInBlock(BlockState blockState, Vec3 speedMultiplier) {
        if (blockState.is(Blocks.SWEET_BERRY_BUSH)) {
            this.resetFallDistance();
        } else {
            super.makeStuckInBlock(blockState, speedMultiplier);
        }
    }

    /**
     * How deep a drop this animal takes on a path, in blocks: vanilla's rule, 3 with no attack target and more with
     * one, the healthier the animal, but at most {@link BodyFit#MAX_HUNT_DROP}.
     */
    @Override
    public int getMaxFallDistance() {
        return Math.min(BodyFit.MAX_HUNT_DROP, super.getMaxFallDistance());
    }

    /** A contact in the other's tick. Two living bodies part by their weights ({@link BodyPush}). */
    @Override
    public void push(Entity other) {
        if (other instanceof LivingEntity body) {
            BodyPush.pushApart(this, body);
        } else {
            super.push(other);
        }
    }

    /**
     * A contact in this animal's own tick, as {@link #push(Entity)}. Vanilla's {@code push} of a sleeping body and of
     * a shulker does nothing, so only the other's own tick pushes such a pair: {@code super} keeps that one push.
     * A boat that this animal goes through in water drifts aside ({@link SwimTravel#shoveBoat}).
     */
    @Override
    protected void doPush(Entity other) {
        if (other instanceof AbstractBoat boat && SwimTravel.pushesPast(this, boat)) {
            SwimTravel.shoveBoat(this, boat);
        } else if (other instanceof LivingEntity body
                && !body.isSleeping()
                && !(other instanceof Shulker)) {
            BodyPush.pushApart(this, body);
        } else {
            super.doPush(other);
        }
    }

    /**
     * Refuses Poison when the immunity gene leaves it no time
     * ({@link GenomeEffects#poisonTimeScaleOf}, D581), as vanilla refuses it to an animal in
     * {@code EntityTypeTags.IGNORES_POISON_AND_REGEN}.
     */
    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        if (effect.is(MobEffects.POISON) && GenomeEffects.poisonTimeScaleOf(this) <= 0) {
            return false;
        }
        return super.canBeAffected(effect);
    }

    /**
     * Gives a Poison effect its time times the immunity gene's share ({@link
     * GenomeEffects#poisonTimeScaleOf}, D581) through vanilla's
     * {@code MobEffectInstance.withScaledDuration}, which keeps an endless effect endless. Runs
     * when an effect is added, never per tick.
     */
    @Override
    public boolean addEffect(MobEffectInstance effect, @Nullable Entity source) {
        if (effect.is(MobEffects.POISON)) {
            double scale = GenomeEffects.poisonTimeScaleOf(this);
            if (scale > 0 && scale != 1) {
                return super.addEffect(effect.withScaledDuration((float) scale), source);
            }
        }
        return super.addEffect(effect, source);
    }

    /**
     * A hit makes the animal flinch, and a flinch stops a drink and a meal
     * ({@link #isInterrupted}). The hit of an empty bar makes none: it comes every few seconds, and
     * only that drink or meal ends it.
     */
    @Override
    protected void actuallyHurt(ServerLevel level, DamageSource damageSource, float damageAmount) {
        if(damageSource.getEntity() instanceof Player player){
            this.decreaseReputationForPlayer(player, 20);
            if(this.isTame() && this.getOwner().is(player) && this.getReputationForPlayer(player) < 40){
                this.setTame(false, true);
                this.setOwnerReference(null);
            }
        }
        if (!damageSource.is(DamageTypes.STARVE)) {
            DinoAnimationUtils.setAnimationState(this,"flinch", true);
        }
        super.actuallyHurt(level, damageSource, damageAmount);

    }

    /**
     * The activity ladder of the brain: its rungs, the highest first. It is a class of its own, so
     * that it reads the registries at the first brain and not when {@link Dinosaur} loads.
     */
    private static final class Ladder {
        private static final Rung[] RUNGS = {
            withGate(DinoActivity.AVOID, MemoryModuleTypeInit.AVOID_DUE),
            // The library gives the fight its requirement, the attack target.
            withoutGate(DinoActivity.FIGHT),
            withGate(DinoActivity.HUNT, MemoryModuleTypeInit.HUNT_DUE),
            withGate(DinoActivity.FEED, MemoryModuleTypeInit.FEED_DUE),
            withGate(DinoActivity.REST, MemoryModuleTypeInit.REST_DUE),
            withGate(DinoActivity.HERD_TRAVEL, MemoryModuleTypeInit.HERD_TRAVEL_DUE),
            withGate(DinoActivity.BREED, MemoryModuleTypeInit.BREED_DUE),
            withGate(DinoActivity.SOCIAL, MemoryModuleTypeInit.SOCIAL_DUE),
            withoutGate(DinoActivity.IDLE)
        };

        private Ladder() {
            throw new AssertionError("No instances");
        }

        private static Rung withGate(
                DinoActivity name, Supplier<MemoryModuleType<Boolean>> gate) {
            Activity activity = name.activity();
            return new Rung(name, activity, Optional.of(activity), gate.get());
        }

        private static Rung withoutGate(DinoActivity name) {
            Activity activity = name.activity();
            return new Rung(name, activity, Optional.of(activity), null);
        }

        /** The first rung that is active; idle for an activity that is not on the ladder. */
        private static DinoActivity activeRung(Brain<?> brain) {
            for (Rung rung : RUNGS) {
                if (brain.isActive(rung.activity())) {
                    return rung.name();
                }
            }
            return DinoActivity.IDLE;
        }

        /** Whether the first of two rungs is the higher one. */
        private static boolean isHigher(DinoActivity rung, DinoActivity other) {
            for (Rung each : RUNGS) {
                if (each.name() == rung || each.name() == other) {
                    return each.name() == rung;
                }
            }
            return false;
        }

        private static @Nullable MemoryModuleType<Boolean> gateOf(Activity activity) {
            for (Rung rung : RUNGS) {
                if (rung.activity().equals(activity)) {
                    return rung.gate();
                }
            }
            return null;
        }

        /**
         * One rung.
         *
         * @param name what the clients hear of it
         * @param activity its activity in the brain
         * @param answer the activity as the library wants it, made once: a pick makes no object
         * @param gate the memory that lets it run, or null for the two groups of the library
         */
        private record Rung(
                DinoActivity name,
                Activity activity,
                Optional<Activity> answer,
                @Nullable MemoryModuleType<Boolean> gate) {}
    }
}
