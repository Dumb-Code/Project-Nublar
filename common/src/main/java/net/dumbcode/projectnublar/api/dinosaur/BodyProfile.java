package net.dumbcode.projectnublar.api.dinosaur;

/**
 * The body values of a species that the game uses: each value is the species' own one, else the
 * value of its weight class (D758). {@link SpeciesData#bodyProfile()} holds it.
 *
 * <p>Immutable.
 *
 * @param adultMassKg the mass of an adult of the species' base height, in kilograms
 * @param accelerationTicks the ticks that an adult takes from rest to full speed
 * @param wadeShare the water depth above which the animal swims, as a share of its height
 * @param waterline the share of its height that is under water while it floats
 */
public record BodyProfile(
        double adultMassKg, int accelerationTicks, double wadeShare, double waterline) {
    /** The body of a species with no species file, and of one with no body block anywhere. */
    public static final BodyProfile FALLBACK = new BodyProfile(400, 8, 0.55, 0.5);

    /**
     * Returns the values of {@code weightClass}, each replaced by the one that {@code body} names.
     *
     * @param weightClass the class that {@code body} names
     * @param body the body block of a species file
     */
    public static BodyProfile of(WeightClass weightClass, SpeciesData.Body body) {
        return new BodyProfile(
                body.adultMassKg().orElse(weightClass.adultMassKg()),
                body.accelerationTicks().orElse(weightClass.accelerationTicks()),
                body.wadeShare().orElse(weightClass.wadeShare()),
                body.waterline().orElse(weightClass.waterline()));
    }
}
