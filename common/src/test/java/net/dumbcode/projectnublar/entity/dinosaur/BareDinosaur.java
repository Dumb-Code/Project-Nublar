package net.dumbcode.projectnublar.entity.dinosaur;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Optional;
import net.dumbcode.projectnublar.api.dinosaur.BodySpine;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.SkinNumbers;
import net.dumbcode.projectnublar.api.dinosaur.SkinSet;
import net.dumbcode.projectnublar.api.dinosaur.SkinSets;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.MoveOperation;
import net.dumbcode.projectnublar.entity.dinosaur.animation.DinoAnimator;
import net.dumbcode.projectnublar.entity.dinosaur.animation.OneShotAction;
import net.dumbcode.projectnublar.entity.dinosaur.animation.WalkLegs;
import net.dumbcode.projectnublar.entity.dinosaur.carnivore.TyrannosaurusRexEntity;
import net.dumbcode.projectnublar.util.DinoAnimationUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.protocol.game.VecDeltaCodec;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.SyncedDataHolder;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.EntityInLevelCallback;
import net.minecraft.world.phys.Vec3;

/**
 * A dinosaur with no game round it: a real one, with its states, its place and its animator, but
 * made without its constructor, which needs a running level. The test sets the model, the scale and
 * the level. A pig type stands for the species, because a loader registers those of the mod. The
 * test calls {@code TestBootstrap.ensure()} before it names this class.
 */
public final class BareDinosaur extends TyrannosaurusRexEntity {
    /** The radius of its smallest circle, in blocks. */
    static final double TURN_RADIUS = 2;

    /** The model that the animal draws. */
    public Identifier model;

    /** The species whose measured legs the animal has, or null for none. */
    public String species;

    /** The scale of the model, which is 1 for an adult. */
    public float scale;

    /** The scale of the model of an adult of the species. */
    public float adultScale;

    /** The skin set, with the numbers of the species; its first one names no gait. */
    public SkinSet skins;

    /** The genome; the default one shows no pigment condition. */
    public DinoData genome;

    /** Whether the animal is dead. */
    public boolean dead;

    /** The level, or null. */
    public Level level;

    /** The reaches of the body; null before a test sets them, because they come from a file. */
    public BodySpine spine;

    /** What has the body, such as a jump. */
    public MoveOperation operation;

    /** The growth fraction, 1 for an adult. */
    public double growth;

    /** Whether it rides, as in a boat. */
    public boolean rides;

    /** Whether it is in its low pose. */
    public boolean isLow;

    private BareDinosaur() {
        super(null, null);
    }

    /** Makes an animal that stands at 0, 0, 0, awake and alive, with the model of the species. */
    public static BareDinosaur make() {
        BareDinosaur animal = withoutConstructor(BareDinosaur.class);
        animal.model = Identifier.fromNamespaceAndPath("projectnublar", "tyrannosaurus_rex");
        animal.scale = 1;
        animal.adultScale = 1;
        animal.skins =
                new SkinSet(
                        SkinSets.BASE,
                        "",
                        List.of(),
                        Optional.empty(),
                        new SkinNumbers(4, 2.2, 6.5, 10, 10),
                        SkinSet.FULL_COLOUR_STRENGTH);
        animal.genome = new DinoData();
        animal.moveControl = new DinoMoveControl(animal);
        animal.operation = MoveOperation.NONE;
        animal.growth = 1;
        set(Dinosaur.class, animal, "drawnHandScale", 1.0F);
        set(Dinosaur.class, animal, "drawnReach", 1.0F);
        set(Dinosaur.class, animal, "footSteps", new FootSteps(animal));
        animal.useAnimator(new DinoAnimator(animal));
        set(Entity.class, animal, "entityData", animal.states());
        set(Entity.class, animal, "random", RandomSource.create(5));
        set(Entity.class, animal, "dimensions", animal.correctedBaseBox());
        animal.setId(1);
        animal.standAt(0, 0, 0);
        return animal;
    }

    /** Makes an object with every field at its default value. */
    public static <T> T withoutConstructor(Class<T> type) {
        try {
            // By name, because javac warns on a direct use of Unsafe.
            Class<?> unsafeType = Class.forName("sun.misc.Unsafe");
            Field field = unsafeType.getDeclaredField("theUnsafe");
            field.setAccessible(true);
            return type.cast(
                    unsafeType
                            .getMethod("allocateInstance", Class.class)
                            .invoke(field.get(null), type));
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void set(Class<?> owner, Object object, String name, Object value) {
        try {
            Field field = owner.getDeclaredField(name);
            field.setAccessible(true);
            field.set(object, value);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * The states of a dinosaur, all off. The other synced values stay out: a loader registers the
     * types of some of them.
     */
    private SynchedEntityData states() {
        try {
            Field items = SynchedEntityData.Builder.class.getDeclaredField("itemsById");
            items.setAccessible(true);
            var values =
                    (SynchedEntityData.DataItem<?>[])
                            items.get(new SynchedEntityData.Builder(this));
            put(values, ONE_SHOT, OneShotAction.NONE.id());
            for (EntityDataAccessor<Boolean> state : DinoAnimationUtils.dinoAnims().values()) {
                put(values, state, false);
            }
            put(values, REVERSING, false);
            put(values, SIZE_RATIO, 1.0F);
            put(values, ACTION_VARIANT, (byte) 0);
            put(values, STEP_STATE, 0);
            put(values, NEED_BANDS, (byte) 0);
            Constructor<SynchedEntityData> constructor =
                    SynchedEntityData.class.getDeclaredConstructor(
                            SyncedDataHolder.class, items.getType());
            constructor.setAccessible(true);
            return constructor.newInstance(this, values);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static <T> void put(
            SynchedEntityData.DataItem<?>[] values, EntityDataAccessor<T> name, T value) {
        values[name.id()] = new SynchedEntityData.DataItem<>(name, value);
    }

    /** Gives the animal what chooses its clips. Call it before its controllers are made. */
    public void useAnimator(DinoAnimator animator) {
        set(Dinosaur.class, this, "animator", animator);
    }

    /** Gives the animal its memories. */
    void useBrain(Brain<?> newBrain) {
        set(LivingEntity.class, this, "brain", newBrain);
    }

    /** Gives the animal what a client moves it with. */
    public void putOnClient(Level clientLevel) {
        this.level = clientLevel;
        set(Entity.class, this, "blockPosition", BlockPos.ZERO);
        set(Entity.class, this, "chunkPosition", new ChunkPos(0, 0));
        this.setDeltaMovement(Vec3.ZERO);
        set(Entity.class, this, "levelCallback", EntityInLevelCallback.NULL);
        set(Entity.class, this, "packetPositionCodec", new VecDeltaCodec());
        set(LivingEntity.class, this, "interpolation", new InterpolationHandler(this));
    }

    /** Moves the animal; the place before stays the one of the last tick. */
    public void standAt(double x, double y, double z) {
        Vec3 before = this.position();
        if (before != null) {
            this.xo = before.x;
            this.yo = before.y;
            this.zo = before.z;
        }
        set(Entity.class, this, "position", new Vec3(x, y, z));
    }

    /** Gives the animal the size of a young, as a share of that of an adult. */
    public void shrinkTo(float ratio) {
        this.entityData.set(SIZE_RATIO, ratio);
        set(Entity.class, this, "dimensions", this.correctedBaseBox().scale(ratio));
    }

    /** Sets how far the eyes are above the feet, in blocks. */
    public void lookFrom(float eyeHeight) {
        set(Entity.class, this, "eyeHeight", eyeHeight);
    }

    /** Sets a state of the animal, such as its rest. */
    public void setState(EntityDataAccessor<Boolean> state, boolean isOn) {
        this.entityData.set(state, isOn);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> value) {
        // The game would follow the value with a new box, which needs a level.
    }

    @Override
    public EntityType<?> getType() {
        return EntityTypes.PIG;
    }

    @Override
    public WalkLegs walkLegs() {
        return this.species == null ? null : WalkLegs.of(this.model.getPath(), this.species);
    }

    @Override
    public Level level() {
        return this.level;
    }

    @Override
    public BodySpine bodySpine() {
        return this.spine;
    }

    /** Each block is what it is in vanilla: the leaf rules come from a file. */
    @Override
    public BlockFilter blockFilter() {
        return BlockFilter.VANILLA;
    }

    @Override
    public MoveOperation moveOperation() {
        return this.operation;
    }

    @Override
    public double getGrowthFraction() {
        return this.growth;
    }

    @Override
    public LivingEntity getControllingPassenger() {
        return null;
    }

    @Override
    public boolean isCrouching() {
        return this.isLow;
    }

    @Override
    public boolean isPassenger() {
        return this.rides;
    }

    @Override
    public boolean isDeadOrDying() {
        return this.dead;
    }

    @Override
    public Identifier drawnModel() {
        return this.model;
    }

    @Override
    public DinoData getDinoData() {
        return this.genome;
    }

    @Override
    public float handScale() {
        return this.scale;
    }

    @Override
    public float scaleFactor() {
        return this.scale;
    }

    @Override
    public float adultScaleOffset() {
        return this.adultScale;
    }

    @Override
    public SkinSet skinSet() {
        return this.skins;
    }

    @Override
    public CurveStep.Limits turnLimits() {
        return new CurveStep.Limits(TURN_RADIUS, 0.1, 0.2, 0.01, 0.01, 0.03);
    }

    @Override
    public double maxTurnDegrees() {
        return 15;
    }

    @Override
    public double walkBlocksPerTick() {
        return 0.11;
    }

    @Override
    public double getAttributeBaseValue(Holder<Attribute> attribute) {
        return 0.25;
    }
}
