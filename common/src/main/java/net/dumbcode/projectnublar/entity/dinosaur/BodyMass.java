package net.dumbcode.projectnublar.entity.dinosaur;

import net.dumbcode.projectnublar.api.dinosaur.BodyProfile;
import net.dumbcode.projectnublar.api.dinosaur.MassRules;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;

/**
 * The one reader of an animal's height, size ratio and body values (F2.1). They follow the size in
 * use, which only {@link Dinosaur#commitSize} changes, so an animal that has no room to grow keeps
 * its mass too. Code never reads the {@code SCALE} attribute or a box for them. No method
 * allocates, so tick code may call them.
 */
public final class BodyMass {
    /** The size ratio that the body has before its first size: its box is the adult box. */
    private static final double RATIO_BEFORE_FIRST_SIZE = 1.0;

    private BodyMass() {
        throw new AssertionError("No BodyMass instances");
    }

    /**
     * Returns the height in use, in blocks. Server only: a client gets the size ratio.
     *
     * @param animal the animal
     * @return the height of the last {@link Dinosaur#commitSize}; NaN before the first one, and on
     *     a client
     */
    public static double heightBlocks(Dinosaur animal) {
        return animal.growth().heightInUse();
    }

    /**
     * Returns the size ratio: the height in use against the species' base height. Both sides.
     *
     * @param animal the animal
     * @return the synced size ratio; NaN before the first {@link Dinosaur#commitSize}
     */
    public static double sizeRatio(Dinosaur animal) {
        return animal.getEntityData().get(Dinosaur.SIZE_RATIO);
    }

    /**
     * Returns the body values of the animal: those of its species, or of its skin set where the set
     * has its own. Server only, as {@link Dinosaur#skinProfile} is.
     *
     * @param animal the animal
     * @return the body values
     */
    public static BodyProfile profile(Dinosaur animal) {
        return animal.skinProfile().body();
    }

    /**
     * Returns the mass of the animal now: the adult mass × the cube of the size ratio. Both sides:
     * a client takes the adult mass from the synced species projection. An animal with no size yet
     * has the adult box, so it has the adult mass.
     *
     * @param animal the animal
     * @return the mass, in kg
     */
    public static double currentKg(Dinosaur animal) {
        return MassRules.massKg(adultKg(animal), ratioOfBox(animal));
    }

    /**
     * Returns the ticks that the animal needs to reach its speed; a smaller animal needs fewer.
     * Server only.
     *
     * @param animal the animal
     * @return the ticks, 2 or more
     */
    public static int accelerationTicks(Dinosaur animal) {
        return MassRules.accelerationTicks(profile(animal).accelerationTicks(), ratioOfBox(animal));
    }

    /**
     * Returns the ticks that the animal needs to stop. Server only.
     *
     * @param animal the animal
     * @return the ticks, 2 or more
     */
    public static int brakingTicks(Dinosaur animal) {
        return MassRules.brakingTicks(accelerationTicks(animal));
    }

    private static double adultKg(Dinosaur animal) {
        if (!animal.level().isClientSide()) {
            return profile(animal).adultMassKg();
        }
        SpeciesProjection projection = Dinosaur.speciesProjection(animal.getType());
        return projection == null ? BodyProfile.FALLBACK.adultMassKg() : projection.adultMassKg();
    }

    /** The size ratio of the box in use: 1 while the animal has no size. */
    private static double ratioOfBox(Dinosaur animal) {
        double ratio = sizeRatio(animal);
        return Double.isNaN(ratio) ? RATIO_BEFORE_FIRST_SIZE : ratio;
    }
}
