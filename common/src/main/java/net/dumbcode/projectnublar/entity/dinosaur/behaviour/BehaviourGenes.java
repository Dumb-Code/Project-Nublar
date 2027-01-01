package net.dumbcode.projectnublar.entity.dinosaur.behaviour;

/**
 * How the genes of a dinosaur change what it does. A function takes the percent of a gene, without
 * the variation of the clone, and the numbers of the species and the server file. An animal keeps
 * the results that it needs often in its {@link GeneTuning}.
 */
public final class BehaviourGenes {
    private static final double PERCENT = 100;

    /** The intelligence of a dinosaur is 0 to this. */
    private static final double HIGHEST_INTELLIGENCE = 10;

    /** What the hyper intelligence gene adds: a part of the intelligence, and of the hunt shift. */
    private static final double HYPER_INTELLIGENCE = 0.15;

    /** The intelligence from which an animal remembers two places, and three. */
    private static final double TWO_SPOTS_FROM = 4;

    private static final double THREE_SPOTS_FROM = 7;

    private BehaviourGenes() {
        throw new AssertionError("No BehaviourGenes instances");
    }

    /**
     * Returns the strength u of a gene: its percent ÷ 100, held to −1 to 1. An animal with no edit
     * and no donor has 0.
     *
     * @param percent the percent of the gene, without the variation of the clone
     */
    public static double u(double percent) {
        return Math.clamp(percent / PERCENT, -1.0, 1.0);
    }

    /**
     * Returns a value that a gene multiplies: {@code base × (1 + spread × u)}. At u = 0 it is the
     * base exactly.
     *
     * @param base the value of an animal whose gene is at 0
     * @param spread the part of the base that the gene adds at u = 1; below 0 the gene lowers it
     * @param u the strength of the gene ({@link #u})
     */
    public static double multiplied(double base, double spread, double u) {
        return base * (1 + spread * u);
    }

    /**
     * Returns a value that a gene adds to: {@code base + spread × u}. At u = 0 it is the base
     * exactly.
     *
     * @param base the value of an animal whose gene is at 0
     * @param spread what the gene adds at u = 1
     * @param u the strength of the gene ({@link #u})
     */
    public static double added(double base, double spread, double u) {
        return base + spread * u;
    }

    /**
     * Returns the intelligence of an animal, 0 to 10: the middle of the rating of its species, with
     * its gene percent on it, and × 1.15 with hyper intelligence (D726).
     *
     * @param ratingMin the lowest rating of the species
     * @param ratingMax the highest rating of the species
     * @param percent the percent of the intelligence gene, without the variation of the clone
     * @param hyper whether the animal has hyper intelligence, from hatch or from an edit
     */
    public static double intelligence(
            double ratingMin, double ratingMax, double percent, boolean hyper) {
        double middle = (ratingMin + ratingMax) / 2;
        double own = middle * (1 + percent / PERCENT);
        return Math.clamp(hyper ? own * (1 + HYPER_INTELLIGENCE) : own, 0.0, HIGHEST_INTELLIGENCE);
    }

    /**
     * Returns the factor of how far an animal looks for food and water. Caller: F2.9.
     *
     * @param intelligence the intelligence of the animal, 0 to 10
     * @param base the factor at an intelligence of 0
     * @param perPoint what each point adds
     */
    public static double searchFactor(double intelligence, double base, double perPoint) {
        return base + perPoint * intelligence;
    }

    /**
     * Returns the ticks until an animal tries a search again. Caller: F2.9.
     *
     * @param delayTicks the ticks at a factor of 1
     * @param searchFactor the factor of {@link #searchFactor}, above 0
     */
    public static double retryDelayTicks(double delayTicks, double searchFactor) {
        return delayTicks / searchFactor;
    }

    /**
     * Returns the ticks for which an animal remembers a target that it could not get to. Caller:
     * F2.9.
     *
     * @param ticks the ticks at an intelligence of 0
     * @param intelligence the intelligence of the animal, 0 to 10
     * @param perPoint the part of the ticks that each point adds
     */
    public static double failedTargetTicks(double ticks, double intelligence, double perPoint) {
        return ticks * (1 + perPoint * intelligence);
    }

    /**
     * Returns how many places with food, and how many with water, an animal remembers: 1 below an
     * intelligence of 4, 2 below 7, else 3 (D386). Caller: F2.9.
     *
     * @param intelligence the intelligence of the animal, 0 to 10
     */
    public static int rememberedSpots(double intelligence) {
        if (intelligence < TWO_SPOTS_FROM) {
            return 1;
        }
        return intelligence < THREE_SPOTS_FROM ? 2 : 3;
    }

    /**
     * Returns the smallest or the largest group of an animal: that of its species × (1 + its gene
     * percent ÷ 100), rounded, and at least 1. Caller: F2.10.
     *
     * @param speciesSize the group size of the species
     * @param socialPercent the percent of the social gene, without the variation of the clone
     */
    public static int groupSize(int speciesSize, double socialPercent) {
        long size = Math.round(speciesSize * (1 + socialPercent / PERCENT));
        return Math.clamp(size, 1, Integer.MAX_VALUE);
    }

    /**
     * Returns the percent of aggression that an animal acts with. The hunt does not take it, but
     * {@link #aggressionShift}.
     *
     * @param percent the percent of the aggression gene, without the variation of the clone
     * @param moreAggressive whether the animal hatched with the "more aggressive" risk behaviour
     * @param addedPercent what that behaviour adds
     */
    public static double aggressionPercent(
            double percent, boolean moreAggressive, double addedPercent) {
        return moreAggressive ? percent + addedPercent : percent;
    }

    /**
     * Returns how much the aggression gene shifts the hunt, −1 to 1 (D709). Caller: F2.19.
     *
     * @param aggressionHuntPercent the percent of the aggression gene with no random part
     */
    public static double aggressionShift(double aggressionHuntPercent) {
        return u(aggressionHuntPercent);
    }

    /**
     * Returns how much intelligence shifts the hunt, −1 to 1 (D709). Caller: F2.19.
     *
     * @param intelligenceHuntPercent the percent of the intelligence gene with no random part
     * @param hyperNotFromHatch whether the animal has hyper intelligence that not every animal of
     *     its species has
     */
    public static double intelligenceShift(
            double intelligenceHuntPercent, boolean hyperNotFromHatch) {
        double own = intelligenceHuntPercent / PERCENT;
        return Math.clamp(hyperNotFromHatch ? own + HYPER_INTELLIGENCE : own, -1.0, 1.0);
    }
}
