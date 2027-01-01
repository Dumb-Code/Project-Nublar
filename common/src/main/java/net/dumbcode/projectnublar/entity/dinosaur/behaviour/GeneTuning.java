package net.dumbcode.projectnublar.entity.dinosaur.behaviour;

/**
 * What the genes of one dinosaur make of its behaviour. The animal keeps it from the last rebuild
 * of its stats until its genome or the rules change. A factor is for a base of 1 and an offset for
 * a base of 0: the reader applies it to its own base. An animal with no edit and no donor has the
 * values of {@link #NEUTRAL}, and the intelligence of its species. Immutable.
 *
 * <p>The warning, the notice range and the retreat have their callers in F2.21, the stress
 * threshold and the chance to get drowsy in F2.5.
 *
 * @param reloadCount the count of rule loads that this was made with
 * @param warningCooldownFactor the factor of the time between two warnings, lower with aggression
 * @param noticeRangeFactor the factor of the range at which it notices a player
 * @param stressThresholdOffset the whole points that its stress threshold lies higher
 * @param drowsyFactor the factor of its chance to get drowsy
 * @param retreatRatioOffset how much higher the threat ratio is at which it retreats
 * @param agilityPercent the percent of the agility gene, for its turn rate
 * @param standFactor the factor of how long it stands between two strolls, 0.5 to 2
 * @param walkFactor the factor of how long a stroll is
 * @param strollWishShift how much faster it wishes to stroll
 * @param checkFactor the factor of the time between two check looks
 * @param nocturnalPercent the percent of the nocturnal gene, for its sleep hours
 * @param aggressionPercent the percent of the aggression gene, with what the "more aggressive" risk
 *     behaviour adds
 * @param intelligence its intelligence, 0 to 10
 */
public record GeneTuning(
        int reloadCount,
        double warningCooldownFactor,
        double noticeRangeFactor,
        double stressThresholdOffset,
        double drowsyFactor,
        double retreatRatioOffset,
        double agilityPercent,
        double standFactor,
        double walkFactor,
        double strollWishShift,
        double checkFactor,
        double nocturnalPercent,
        double aggressionPercent,
        double intelligence) {

    /** No count of rule loads is this number, so an animal with {@link #NEUTRAL} has no tuning. */
    private static final int NOT_MADE = -1;

    /** The least and the most that the genes make of the time that an animal stands (a guess). */
    private static final double LEAST_STAND_FACTOR = 0.5;

    private static final double MOST_STAND_FACTOR = 2;

    /** What aggression adds to the wish of a stroll at 100 % (a guess). */
    private static final double STROLL_WISH_SPREAD = 0.1;

    /** What stress tolerance adds to the time between two check looks at 100 % (a guess). */
    private static final double CHECK_SPREAD = 0.5;

    /** No gene changes anything: an animal before its first rebuild, and every one of a client. */
    public static final GeneTuning NEUTRAL =
            new GeneTuning(NOT_MADE, 1, 1, 0, 1, 0, 0, 1, 1, 0, 1, 0, 0, 0);

    /**
     * Makes the tuning of an animal.
     *
     * @param reloadCount the count of rule loads that the numbers belong to
     * @param percents the percents of its genes
     * @param spreads the spread keys
     * @param intelligence its intelligence ({@link BehaviourGenes#intelligence})
     */
    public static GeneTuning of(
            int reloadCount, Percents percents, Spreads spreads, double intelligence) {
        double aggression = BehaviourGenes.u(percents.aggression());
        double stress = BehaviourGenes.u(percents.stressTolerance());
        double energy = BehaviourGenes.u(percents.energy());
        double stand =
                BehaviourGenes.multiplied(1, -spreads.strollEnergy(), energy)
                        * BehaviourGenes.multiplied(1, -spreads.strollAggression(), aggression)
                        * BehaviourGenes.multiplied(1, spreads.strollStressTolerance(), stress);

        return new GeneTuning(
                reloadCount,
                BehaviourGenes.multiplied(1, -spreads.warningCooldown(), aggression),
                BehaviourGenes.multiplied(1, spreads.noticeRange(), aggression),
                Math.round(BehaviourGenes.added(0, spreads.stressThreshold(), stress)),
                BehaviourGenes.multiplied(1, spreads.drowsy(), stress),
                BehaviourGenes.added(0, spreads.retreatRatio(), stress),
                percents.agility(),
                Math.clamp(stand, LEAST_STAND_FACTOR, MOST_STAND_FACTOR),
                BehaviourGenes.multiplied(1, spreads.strollEnergy(), energy),
                BehaviourGenes.added(0, STROLL_WISH_SPREAD, aggression),
                BehaviourGenes.multiplied(1, CHECK_SPREAD, stress),
                percents.nocturnal(),
                percents.aggression(),
                intelligence);
    }

    /**
     * The percents of the genes that the tuning takes, without the variation of the clone.
     *
     * @param aggression the aggression, as of {@link BehaviourGenes#aggressionPercent}
     * @param stressTolerance the stress tolerance gene
     * @param energy the energy gene
     * @param agility the agility gene
     * @param nocturnal the nocturnal gene
     */
    public record Percents(
            double aggression,
            double stressTolerance,
            double energy,
            double agility,
            double nocturnal) {}

    /**
     * How far a gene of 100 % moves each value: the spread keys of the server file.
     *
     * @param warningCooldown the part that aggression takes off the time between two warnings
     * @param noticeRange the part that aggression adds to the notice range
     * @param stressThreshold the points that stress tolerance adds to the stress threshold
     * @param drowsy the part that stress tolerance adds to the chance to get drowsy
     * @param retreatRatio what stress tolerance adds to the threat ratio of a retreat
     * @param strollEnergy the part that energy takes off a stand and adds to a stroll
     * @param strollAggression the part that aggression takes off a stand
     * @param strollStressTolerance the part that stress tolerance adds to a stand
     */
    public record Spreads(
            double warningCooldown,
            double noticeRange,
            double stressThreshold,
            double drowsy,
            double retreatRatio,
            double strollEnergy,
            double strollAggression,
            double strollStressTolerance) {}
}
