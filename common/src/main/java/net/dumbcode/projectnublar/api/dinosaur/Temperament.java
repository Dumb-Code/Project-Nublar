package net.dumbcode.projectnublar.api.dinosaur;

/**
 * How an animal meets others: what its species does at a threat, its diet, its hunger and its
 * aggression gene in one word. The value is worked out at each read and never saved. Pure: it reads
 * no world and no config.
 */
public enum Temperament {
    /** It attacks, and it fights back. */
    AGGRESSIVE,
    /** It fights back, and it hunts only when it is hungry. */
    NEUTRAL,
    /** It never hunts, and it panics when it is hurt. */
    SCARED;

    /**
     * Returns the temperament of an animal. The aggression gene makes a neutral animal aggressive,
     * also a fed one and a plant eater; it never changes a scared one.
     *
     * @param stand             what the species does at a threat
     * @param eatsMeat          whether the diet of the animal holds meat
     * @param hungry            whether the animal wants food
     * @param aggressionPercent the percent of its aggression
     * @param temperamentLine   the percent from which a neutral animal is aggressive
     */
    public static Temperament of(
            SpeciesData.FleeOrStand stand,
            boolean eatsMeat,
            boolean hungry,
            double aggressionPercent,
            double temperamentLine) {
        Temperament ofSpecies =
                switch (stand) {
                    case FLEES -> SCARED;
                    case STANDS, DEFENDS -> NEUTRAL;
                    case STANDS_OR_RETREATS -> hungry && eatsMeat ? AGGRESSIVE : NEUTRAL;
                };
        return ofSpecies == NEUTRAL && aggressionPercent >= temperamentLine
                ? AGGRESSIVE
                : ofSpecies;
    }

    /**
     * Returns whether an animal of this temperament hunts. Only one whose diet holds meat does
     * (D390): an aggressive one always, a neutral one when it is hungry.
     *
     * @param eatsMeat whether the diet of the animal holds meat
     * @param hungry   whether the animal wants food
     */
    public boolean hunts(boolean eatsMeat, boolean hungry) {
        return eatsMeat && (this == AGGRESSIVE || this == NEUTRAL && hungry);
    }

    /** Returns whether an animal of this temperament fights back when it is not cornered. */
    public boolean fightsBack() {
        return this != SCARED;
    }

    /** Returns whether an animal of this temperament runs in panic when it is hurt. */
    public boolean panicsWhenHurt() {
        return this == SCARED;
    }
}
