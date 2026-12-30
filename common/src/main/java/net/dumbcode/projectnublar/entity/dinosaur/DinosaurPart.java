package net.dumbcode.projectnublar.entity.dinosaur;

import java.util.List;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A part of a dinosaur. The parts that are in play fill the body box of their animal ({@link
 * Dinosaur#bodyBox}): so a player hits and clicks the neck, the head and the sides, though the
 * animal walks by its smaller movement box.
 *
 * <p>They are slices of that box, one on the other from the feet up, each as wide as the box and at
 * most {@link #MAX_SLICE_BLOCKS} high. An adult Brachiosaurus has four, each other adult has one.
 * {@link #follow} makes them, gives them their size and puts them in their place. F2.6 replaces them
 * with the real hit parts.
 */
public class DinosaurPart extends PartEntity{
    /**
     * The highest slice, in blocks. Vanilla looks for the entities in a place at most 4 blocks below it
     * ({@code EntitySectionStorage}), so it would not find a higher one above a border between two sections.
     */
    private static final float MAX_SLICE_BLOCKS = 4F;

    /** What rounding leaves of a body of exactly one slice, in slices: it is no second one. */
    private static final double SLICE_ROUNDING = 1.0E-4;

    /** Far more than the tallest animal has: 256 blocks of body. */
    private static final int MOST_SLICES = 64;

    /** The number of the slice, 0 at the feet, or {@link #NO_SLICE}. */
    private static final EntityDataAccessor<Integer> SLICE = SynchedEntityData.defineId(DinosaurPart.class, EntityDataSerializers.INT);

    /** A part that is no slice of the body box, such as the head of the Tyrannosaurus. */
    private static final int NO_SLICE = -1;

    /** The body box that this slice has its size from. */
    private @Nullable EntityDimensions sizedFor;

    public DinosaurPart(EntityType<?> t, Level world) {
        super(t, world);
    }

    public DinosaurPart(Dinosaur parent,String name, float radius, float angleYaw, float offsetY, float sizeX, float sizeY, float damageMultiplier) {
        super(EntityInit.DINOSAUR_PART.get(), parent,name, radius, angleYaw, offsetY, sizeX, sizeY,
                damageMultiplier);
    }

    /** A slice of the body box; {@link #follow} gives it its size and its place. */
    private DinosaurPart(Dinosaur parent, int slice) {
        this(parent, "body", 0F, 0F, 0F, 1F, 1F, 1F);
        this.entityData.set(SLICE, slice);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SLICE, NO_SLICE);
    }

    // The slices of a body box.

    /**
     * Puts the slices of an animal's body box where the animal is now, with its size of now. The server also makes
     * the slices that are missing and takes those away that are too many. Call it on both sides at the end of each
     * tick of the animal. A tick of an animal that stands and does not grow allocates nothing.
     *
     * @param animal the animal
     * @param slices its slices: on the server in their order, on a client as they came
     */
    static void follow(Dinosaur animal, List<DinosaurPart> slices) {
        if (animal.isRemoved()) {
            return;
        }
        EntityDimensions box = animal.bodyBox();
        if (animal.level() instanceof ServerLevel level) {
            keepSlices(level, animal, slices, sliceCount(box));
        } else {
            slices.removeIf(DinosaurPart::isRemoved);
        }
        for (int i = 0; i < slices.size(); i++) {
            slices.get(i).followBody(box, animal.getX(), animal.getY(), animal.getZ());
        }
    }

    /**
     * Client: puts the slices of an animal to where it is drawn on a vehicle, so that a click on its
     * picture finds it. The next tick of the animal takes them back ({@link #follow}).
     *
     * @param animal the animal
     * @param feet the place of its picture
     */
    public static void moveToPicture(Dinosaur animal, Vec3 feet) {
        List<DinosaurPart> slices = animal.bodyParts();
        EntityDimensions box = animal.bodyBox();
        for (int i = 0; i < slices.size(); i++) {
            slices.get(i).followBody(box, feet.x, feet.y, feet.z);
        }
    }

    /** Takes the slices of an animal out of the world with it. */
    static void discardAll(List<DinosaurPart> slices) {
        for (DinosaurPart slice : slices) {
            slice.discard();
        }
        slices.clear();
    }

    private static void keepSlices(ServerLevel level, Dinosaur animal, List<DinosaurPart> slices, int count) {
        while (slices.size() > count) {
            slices.removeLast().discard();
        }
        for (int slice = 0; slice < count; slice++) {
            if (slice == slices.size()) {
                slices.add(spawn(level, animal, slice));
            } else if (slices.get(slice).isRemoved()) {
                slices.set(slice, spawn(level, animal, slice));
            }
        }
    }

    private static DinosaurPart spawn(ServerLevel level, Dinosaur animal, int slice) {
        DinosaurPart part = new DinosaurPart(animal, slice);
        // In its place before a client hears of it.
        part.followBody(animal.bodyBox(), animal.getX(), animal.getY(), animal.getZ());
        level.addFreshEntity(part);
        return part;
    }

    /**
     * Returns how many slices a body box has. Both sides get the same number from it. A height out
     * of a damaged save makes no more than {@value #MOST_SLICES}: each one is an entity.
     */
    static int sliceCount(EntityDimensions box) {
        double wanted = Math.ceil(box.height() / MAX_SLICE_BLOCKS - SLICE_ROUNDING);
        return Mth.clamp((int) wanted, 1, MOST_SLICES);
    }

    private void followBody(EntityDimensions box, double x, double feet, double z) {
        if (this.sizedFor != box) {
            this.sizedFor = box;
            this.refreshDimensions();
        }
        double y = feet + this.slice() * (double) this.getBbHeight();
        if (this.getX() != x || this.getY() != y || this.getZ() != z) {
            this.setPos(x, y, z);
        }
    }

    private int slice() {
        return this.entityData.get(SLICE);
    }

    private boolean isSlice() {
        return this.slice() != NO_SLICE;
    }

    /** The size of a slice comes from the animal, on both sides, so nothing sends it. */
    @Override
    public @NotNull EntityDimensions getDimensions(@NotNull Pose pose) {
        if (!this.isSlice() || !(this.getParent() instanceof Dinosaur animal)) {
            return super.getDimensions(pose);
        }
        EntityDimensions box = animal.bodyBox();
        return EntityDimensions.scalable(box.width(), box.height() / sliceCount(box));
    }

    /** On a client a slice only tells its animal that it is here; the animal does the rest ({@link #follow}). */
    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()
                && this.isSlice()
                && this.getParent() instanceof Dinosaur animal) {
            animal.addBodyPart(this);
        }
    }

    /** The animal takes a projectile itself: its damage, its push and its effects. */
    @Override
    public @NotNull ProjectileDeflection deflection(@NotNull Projectile projectile) {
        return this.isSlice() && this.getParent() instanceof Dinosaur animal
                ? animal.bodyHits().takeAtPart(projectile)
                : super.deflection(projectile);
    }

    /** A slice belongs to its animal while the animal lists it. */
    @Override
    protected boolean isOwned() {
        return this.isSlice()
                ? this.getParent() instanceof Dinosaur animal && animal.bodyParts().contains(this)
                : super.isOwned();
    }
}
