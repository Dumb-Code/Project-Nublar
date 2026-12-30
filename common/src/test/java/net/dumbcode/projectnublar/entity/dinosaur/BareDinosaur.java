package net.dumbcode.projectnublar.entity.dinosaur;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import net.dumbcode.projectnublar.api.dinosaur.BodySpine;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.MoveOperation;
import net.dumbcode.projectnublar.entity.dinosaur.animation.DinoAnimator;
import net.dumbcode.projectnublar.entity.dinosaur.animation.OneShotAction;
import net.dumbcode.projectnublar.entity.dinosaur.carnivore.TyrannosaurusRexEntity;
import net.dumbcode.projectnublar.util.DinoAnimationUtils;
import net.minecraft.core.Holder;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.SyncedDataHolder;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A dinosaur with no game round it: a real one, with its states, its place and its animator, but
 * made without its constructor, which needs a running level. The test sets the model, the scale and
 * the level. A pig type stands for the species, because a loader registers those of the mod. The
 * test calls {@code TestBootstrap.ensure()} before it names this class.
 */
public final class BareDinosaur extends TyrannosaurusRexEntity {
    /** The model that the animal draws. */
    public Identifier model;

    /** The scale of the model. */
    public float scale;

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

    private BareDinosaur() {
        super(null, null);
    }

    /** Makes an animal that stands at 0, 0, 0, awake and alive, with the model of the species. */
    public static BareDinosaur make() {
        BareDinosaur animal = withoutConstructor(BareDinosaur.class);
        animal.model = Identifier.fromNamespaceAndPath("projectnublar", "tyrannosaurus_rex");
        animal.scale = 1;
        animal.genome = new DinoData();
        animal.operation = MoveOperation.NONE;
        animal.growth = 1;
        set(Dinosaur.class, animal, "drawnHandScale", 1.0F);
        set(Dinosaur.class, animal, "drawnReach", 1.0F);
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
    public double walkBlocksPerTick() {
        return 0.11;
    }

    @Override
    public double getAttributeBaseValue(Holder<Attribute> attribute) {
        return 0.25;
    }
}
