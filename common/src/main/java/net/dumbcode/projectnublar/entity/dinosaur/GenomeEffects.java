package net.dumbcode.projectnublar.entity.dinosaur;

import java.util.Objects;
import java.util.OptionalInt;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.EffectStamp;
import net.dumbcode.projectnublar.api.dinosaur.GeneFactors;
import net.dumbcode.projectnublar.api.dinosaur.GrowthCurve;
import net.dumbcode.projectnublar.api.dinosaur.MassRules;
import net.dumbcode.projectnublar.api.dinosaur.RiskBehaviour;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.config.EditGates;
import net.dumbcode.projectnublar.config.EditingConfig;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.config.RiskCoefficients;
import net.dumbcode.projectnublar.config.RuleReloads;
import net.dumbcode.projectnublar.config.SpeciesCoreConfig;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.BehaviourGenes;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.GeneTuning;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.jetbrains.annotations.Nullable;

/**
 * Turns an animal's genome into its stats: the one rebuild of its derived stats (F1.5). The
 * effective value of a stat is the species base × {@code (1 + gene % ÷ 100)} × the growth share ×
 * the clone variation ({@link #effective}).
 *
 * <p>{@link #apply} runs on the server when a new genome is set ({@code Dinosaur.setDinoData}) and
 * at the first read of an animal's tuning after a reload ({@link Dinosaur#tuning}), and the growth
 * pass runs the same rebuild for everything else that changes a stat: the first server tick, a data
 * pack or config reload and the growth of the animal ({@link #applyInPass}). It keeps an {@link
 * EffectStamp} of what it read; with an equal stamp it does no work and writes no attribute, and
 * the animal keeps the same {@link GeneFactors} object. A rebuild sets a new one, and with it the
 * {@link GeneTuning} that the animal's behaviour reads; a new growth step alone keeps both and
 * writes only the stats that grow. A client builds only the factors, from the synced genome ({@link
 * #refreshFactors}) and again when its gene table changes ({@link #followGeneTable}), so its reads
 * match the server's.
 *
 * <p>The rules that take a gene's factor to the value that its reader uses are here too: the group
 * capacity, the trust threshold, the fire damage, the Poison time, the oxygen bonus and the jump
 * (F1.5 Task 7), and the time between two natural heals (F1.5b Task 15, D922). Each works on a gene
 * factor, {@code (1 + gene % ÷ 100)} times the rolled variation, which the animal reads from {@link
 * Dinosaur#geneFactors()}. The natural heal is the one step here that runs each server tick ({@link
 * #tickRegen}).
 *
 * <p>This class names no gene type, so the package gains no dependency on {@code api.gene}: the
 * gene work is in {@link GeneFactors} and {@code GeneValues}. Game-thread only.
 */
public final class GenomeEffects {
    /** The species generation before the first data pack load: no record is loaded. */
    private static final int NOT_LOADED = 0;

    private static final double PERCENT = 100.0;

    /** The trust threshold never falls below this share of the species base (D112). */
    private static final double TRUST_FLOOR_SHARE = 0.25;

    /** Vanilla's gravity, {@code Attributes.GRAVITY}'s default, in blocks per tick per tick. */
    private static final double GRAVITY = 0.08;

    /** {@code Attributes.JUMP_STRENGTH}'s highest value. */
    private static final double MAX_JUMP_STRENGTH = 32.0;

    /** Halvings of {@link #jumpStrength}'s search: far below a float's step at 32. */
    private static final int JUMP_SEARCH_STEPS = 64;

    /** The heal timer of an animal that has none yet: its first heal is one interval away. */
    static final long REGEN_NOT_SET = Long.MIN_VALUE;

    /** {@link #intervalTicks} of an animal that does not heal by itself; no real interval is 0. */
    private static final int NO_REGEN = 0;

    /** The health of one natural heal: 1 point, half a heart. */
    private static final float REGEN_HEALTH_POINTS = 1F;

    /** The special gene that raises the intelligence ({@code SpecialGenes.NAMES}). */
    private static final String HYPER_INTELLIGENCE = "hyper_intelligence";

    private GenomeEffects() {
        throw new AssertionError("No GenomeEffects instances");
    }

    /**
     * Returns a stat's effective value: {@code speciesBase × (1 + genePercent ÷ 100) × growthShare
     * × variation}, never below 0 ({@link GeneFactors#factorOf}).
     *
     * @param speciesBase the species' value of the stat
     * @param genePercent the gene's percent delta
     * @param growthShare the share of the adult value at the animal's age, 1 for an adult
     * @param variation the stat's rolled variation, 1 for none
     * @return the effective value
     */
    public static double effective(
            double speciesBase, double genePercent, double growthShare, double variation) {
        return speciesBase * GeneFactors.factorOf(genePercent, variation) * growthShare;
    }

    /**
     * Server: rebuilds the animal's derived stats from its genome when its stamp changed. It sets
     * the gene factors, the tuning of its behaviour and every attribute that the species record,
     * the genome and the growth fraction give ({@link DinoNeedsUtils#applySpeciesAttributes}). The
     * animal keeps its missing health points under a new maximum ({@code Dinosaur.withHealthKept}).
     * The health regen gene sets no attribute: {@link #tickRegen} reads its factor from the gene
     * factors each tick.
     *
     * <p>It does not change the size: the next growth pass sees the new factors, gives the body its
     * new size and calls the growth-step hook ({@link GrowthPass}).
     *
     * <p>Returns at once, and leaves the stamp unset so the next pass tries again, while the
     * species records are not loaded. With no gene data (an empty gene table) it still sets the
     * species stats, as before F1.5, with every gene factor 1: only the gene part waits, for the
     * data pack reload that brings gene data and a new stamp. With an equal stamp it writes
     * nothing.
     *
     * @param animal the animal
     * @throws NullPointerException if {@code animal} is null
     * @throws IllegalStateException if the animal is on a client
     */
    public static void apply(Dinosaur animal) {
        Objects.requireNonNull(animal, "animal");
        if (animal.level().isClientSide()) {
            throw new IllegalStateException("GenomeEffects.apply runs on the server only");
        }
        if (rebuild(animal, animal.getGrowthFraction())) {
            animal.growth().markRefreshDue();
        }
    }

    /**
     * Server, the growth pass only: gives the animal the stats of its growth and of the rules now.
     * The stats rise in steps ({@link GrowthCurve#statFraction}), so most passes of a growing
     * animal, and every pass of an adult, are a few compares, allocate nothing and send nothing.
     * When only the step is new, it writes the four stats that grow and keeps the gene factors.
     *
     * @param animal the animal
     * @param fraction the growth fraction of this pass
     * @return whether the stats were set again
     */
    static boolean applyInPass(Dinosaur animal, double fraction) {
        EffectStamp stamp = animal.effectStamp();
        boolean scaleMode = animal.getEntityData().get(Dinosaur.SCALE_MODE);
        if (stamp == null
                || !stamp.hasRules(SpeciesRegistry.generation(), RuleReloads.count(), scaleMode)) {
            return rebuild(animal, fraction);
        }
        double statFraction = GrowthCurve.statFraction(fraction);
        if (Double.compare(stamp.growthFraction(), statFraction) == 0) {
            return false;
        }
        GeneFactors factors = animal.geneFactors();
        animal.setGenomeEffects(stamp.withGrowthFraction(statFraction), factors);
        animal.withHealthKept(
                () -> applyGrowingStats(animal, animal.getSpeciesData(), factors, statFraction));
        return true;
    }

    /** Sets every stat again when the stamp changed; returns whether it did. */
    private static boolean rebuild(Dinosaur animal, double fraction) {
        int generation = SpeciesRegistry.generation();
        if (generation == NOT_LOADED) {
            return false;
        }
        EffectStamp stamp = stampOf(animal, generation, fraction);
        if (stamp.equals(animal.effectStamp())) {
            return false;
        }
        GeneFactors factors = factorsOf(stamp);
        SpeciesData species = animal.getSpeciesData();
        animal.setGenomeEffects(stamp, factors);
        animal.setTuning(tuningOf(stamp.ruleLoads(), animal.getDinoData(), factors, species));
        animal.withHealthKept(() ->
                DinoNeedsUtils.applySpeciesAttributes(
                        animal, species, factors, stamp.growthFraction()));
        return true;
    }

    /**
     * Returns the tuning of an animal's behaviour: its gene percents without the rolled variation,
     * the spread keys of the server file, and its intelligence from the rating of its species.
     *
     * @param ruleLoads the loads of the rules so far, read before the numbers of the server file
     * @param genome its genome, for the risk behaviour and the special genes
     * @param factors the gene factors of the genome
     * @param species its species record
     */
    private static GeneTuning tuningOf(
            int ruleLoads, DinoData genome, GeneFactors factors, SpeciesData species) {
        double aggression =
                BehaviourGenes.aggressionPercent(
                        factors.percent(GeneInit.AGGRESSION.get()),
                        genome.variation().riskBehaviour() == RiskBehaviour.MORE_AGGRESSIVE,
                        risk().aggressionPercent());
        GeneTuning.Percents percents =
                new GeneTuning.Percents(
                        aggression,
                        factors.percent(GeneInit.STRESS_TOLERANCE.get()),
                        factors.percent(GeneInit.ENERGY.get()),
                        factors.percent(GeneInit.AGILITY.get()),
                        factors.percent(GeneInit.NOCTURNAL.get()));
        SpeciesCoreConfig config = NublarConfig.species();
        GeneTuning.Spreads spreads =
                new GeneTuning.Spreads(
                        config.warningCooldownSpread(),
                        config.noticeRangeSpread(),
                        config.stressThresholdSpread(),
                        config.drowsySpread(),
                        config.retreatRatioSpread(),
                        config.strollEnergySpread(),
                        config.strollAggressionSpread(),
                        config.strollStressToleranceSpread());
        SpeciesData.Behaviour behaviour = species.behaviour();
        boolean hyper =
                behaviour.defaultSpecialGene().filter(HYPER_INTELLIGENCE::equals).isPresent()
                        || genome.lookChoices().specialGenes().contains(HYPER_INTELLIGENCE);
        double intelligence =
                BehaviourGenes.intelligence(
                        behaviour.intelligenceRatingMin(),
                        behaviour.intelligenceRatingMax(),
                        factors.percent(GeneInit.INTELLIGENCE.get()),
                        hyper);
        return GeneTuning.of(ruleLoads, percents, spreads, intelligence);
    }

    /**
     * Server: makes the gene factors of an animal that has not ticked yet, for its first size
     * ({@code GrowthPass.firstSize}). It writes no attribute and leaves the animal with no stamp,
     * so the next pass sets every stat.
     *
     * @param animal the animal
     */
    static void readFactors(Dinosaur animal) {
        int generation = SpeciesRegistry.generation();
        animal.setGeneFactorsOnly(
                generation == NOT_LOADED
                        ? GeneFactors.NEUTRAL
                        : factorsOf(stampOf(animal, generation, animal.getGrowthFraction())));
    }

    /**
     * Server: sets the four attributes that follow the growth of an animal, each base value only
     * where it differs: {@code MAX_HEALTH} from {@code stats.max_health}, the health gene and
     * {@link GrowthCurve#healthShare}; {@code ATTACK_DAMAGE} and {@code ARMOR} from {@code
     * attack_damage} and {@code defense}, their genes and {@link GrowthCurve#linearShare}; and
     * {@code MOVEMENT_SPEED} from the {@code movement.walk_speed} of the animal's skin set, else of
     * its species ({@link Dinosaur#BASE_MOVEMENT_SPEED} for a species with none) and one square
     * root over the speed gene and the ground speed share, because the ground speed rises with the
     * square of the attribute: a gene of +30 % gives 30 % more speed on land. The shares at birth
     * come from the {@code growth} block of the server config.
     *
     * @param animal the animal
     * @param data its species record
     * @param genes the animal's gene factors
     * @param fraction the growth fraction that the stats use, 0 at birth to 1 for an adult
     * @throws IllegalStateException if the animal lacks one of these attributes
     */
    public static void applyGrowingStats(
            Dinosaur animal, SpeciesData data, GeneFactors genes, double fraction) {
        SpeciesData.Stats stats = data.stats();
        SpeciesCoreConfig config = NublarConfig.species();
        double healthShare = GrowthCurve.healthShare(fraction, config.hatchlingHealthShare());
        double attackShare = GrowthCurve.linearShare(fraction, config.hatchlingAttackShare());
        double ageSpeedShare = GrowthCurve.linearShare(fraction, config.hatchlingSpeedShare());
        double groundSpeedShare = genes.factor(GeneInit.SPEED.get()) * ageSpeedShare;
        double adultSpeed =
                animal.skinProfile()
                        .movement()
                        .walkSpeed()
                        .map(MassRules::speedAttribute)
                        .orElse(Dinosaur.BASE_MOVEMENT_SPEED);
        DinoNeedsUtils.setBaseValue(
                animal,
                Attributes.MAX_HEALTH,
                stats.maxHealth() * genes.factor(GeneInit.HEALTH.get()) * healthShare);
        DinoNeedsUtils.setBaseValue(
                animal,
                Attributes.ATTACK_DAMAGE,
                stats.attackDamage() * genes.factor(GeneInit.STRENGTH.get()) * attackShare);
        DinoNeedsUtils.setBaseValue(
                animal,
                Attributes.ARMOR,
                stats.defense() * genes.factor(GeneInit.DEFENSE.get()) * attackShare);
        DinoNeedsUtils.setBaseValue(
                animal,
                Attributes.MOVEMENT_SPEED,
                adultSpeed * MassRules.attributeFactor(groundSpeedShare));
    }

    /**
     * Client: rebuilds the animal's gene factors from its synced genome, so that its size and other
     * reads match the server's: with no gene data every factor is 1, as on the server ({@link
     * #factorsOf}). Writes no attribute: the server's attributes reach the client by vanilla's
     * sync. Does nothing with an equal stamp.
     *
     * @param animal the animal
     */
    static void refreshFactors(Dinosaur animal) {
        EffectStamp stamp =
                stampOf(animal, SpeciesRegistry.generation(), animal.getGrowthFraction());
        if (stamp.equals(animal.effectStamp())) {
            return;
        }
        animal.setGenomeEffects(stamp, factorsOf(stamp));
    }

    /**
     * Client, each tick: rebuilds the animal's gene factors when the gene table that the client
     * reads is not the one of its last rebuild ({@link #followsAnotherTable}): a new gene-data sync
     * from a dedicated server after a {@code /reload}, or a reload in single player, also one that
     * removes all gene data. No genome change follows such a sync, so {@link #refreshFactors} would
     * not run otherwise. A field read and a compare per tick, and no allocation while the table
     * stays the same. The Edit tab's preview calls it in each frame for its animal, which no tick
     * reaches.
     *
     * @param animal the animal
     */
    public static void followGeneTable(Dinosaur animal) {
        if (followsAnotherTable(animal.effectStamp())) {
            refreshFactors(animal);
        }
    }

    /**
     * Whether an animal with this stamp must rebuild its factors for the gene table that this side
     * reads now: with no stamp yet, once the table has gene data; with a stamp, when the table is
     * another one, empty or not. Allocates nothing.
     */
    static boolean followsAnotherTable(@Nullable EffectStamp stamp) {
        return stamp == null ? EffectStamp.currentGenesLoaded() : !stamp.hasCurrentGenes();
    }

    /** The stamp of an animal of this growth fraction, with the last stat step in it. */
    private static EffectStamp stampOf(Dinosaur animal, int generation, double fraction) {
        return EffectStamp.of(
                generation,
                animal.getDinoData(),
                GrowthCurve.statFraction(fraction),
                RuleReloads.count(),
                animal.getEntityData().get(Dinosaur.SCALE_MODE));
    }

    /**
     * The factors of the stamp's genome against the stamp's gene table, and {@link
     * GeneFactors#NEUTRAL} when that table has no gene data. A broken genome gets {@link
     * GeneFactors#NEUTRAL} too, so a bad save cannot stop the tick. Both sides use this rule.
     */
    static GeneFactors factorsOf(EffectStamp stamp) {
        if (!stamp.genesLoaded()) {
            return GeneFactors.NEUTRAL;
        }
        return GeneFactors.of(stamp.genome(), stamp.genes(), gates(), risk());
    }

    /** The server file's edit gates, or their defaults while no server file is loaded. */
    private static EditGates gates() {
        return NublarConfig.SERVER_SPEC.isLoaded()
                ? NublarConfig.editing().gates()
                : EditGates.DEFAULTS;
    }

    /** The server file's risk numbers, or their defaults while no server file is loaded. */
    private static RiskCoefficients risk() {
        return NublarConfig.SERVER_SPEC.isLoaded()
                ? NublarConfig.editing().risk()
                : RiskCoefficients.DEFAULTS;
    }

    /**
     * Returns the percent delta of a gene factor: {@code (factor − 1) × 100}. A factor holds the
     * rolled variation too, so this is the gene's percent with the variation in it.
     *
     * @param factor the gene factor
     * @return the percent delta
     */
    public static double percentOf(double factor) {
        return (factor - 1) * PERCENT;
    }

    /**
     * Returns the most animals of a group that an animal starts: the species {@code group_size_max}
     * × the herd or pack size factor, rounded, and at least 1 (spec F2.0, "Herd size, pack size").
     *
     * @param groupSizeMax the species' {@code group_size_max}
     * @param factor the herd size or pack size factor
     * @return the capacity, 1 or more
     */
    public static int groupCapacity(int groupSizeMax, double factor) {
        return Math.clamp(Math.round(groupSizeMax * factor), 1, Integer.MAX_VALUE);
    }

    /**
     * Returns the trust that a player needs to tame an animal: the species threshold ÷ the
     * tamability factor, never below a quarter of the species threshold (D112). A tamability loss
     * raises it; a factor of 0 makes it endless, and the attribute stops it at its highest value.
     *
     * @param speciesThreshold the species' trust threshold
     * @param tamabilityFactor the tamability factor, 0 or more
     * @return the trust threshold
     */
    public static double trustThreshold(double speciesThreshold, double tamabilityFactor) {
        if (tamabilityFactor <= 0) {
            return Double.POSITIVE_INFINITY;
        }
        return Math.max(speciesThreshold * TRUST_FLOOR_SHARE, speciesThreshold / tamabilityFactor);
    }

    /**
     * Returns the fire or lava damage that an animal takes: the damage × {@code (1 − heat % ÷
     * 100)}, never below 0. A heat loss makes fire hurt more.
     *
     * @param damage the damage of the hit
     * @param heatFactor the heat resistance factor
     * @return the damage taken, 0 or more
     */
    public static float fireDamage(float damage, double heatFactor) {
        return (float) (damage * Math.max(0, 1 - percentOf(heatFactor) / PERCENT));
    }

    /**
     * Returns the share of a Poison effect's time that an animal keeps: {@code 1 − immunity % ÷
     * immuneAtPercent}, never below 0 (D581). At 0 the animal is immune; a loss of immunity makes
     * Poison last longer.
     *
     * @param immunityFactor the immunity factor
     * @param immuneAtPercent the immunity percent at which Poison has no time left, 1 or more
     *     ({@code editing.immunity_immune_at})
     * @return the time share, 0 or more
     */
    public static double poisonTimeScale(double immunityFactor, int immuneAtPercent) {
        return Math.max(0, 1 - percentOf(immunityFactor) / immuneAtPercent);
    }

    /**
     * Returns an animal's Poison time share ({@link #poisonTimeScale(double, int)}) from its
     * immunity factor and the server file. With no server file loaded, Poison keeps its time.
     *
     * @param animal the animal
     * @return the time share, 0 or more
     */
    public static double poisonTimeScaleOf(Dinosaur animal) {
        if (!NublarConfig.SERVER_SPEC.isLoaded()) {
            return 1;
        }
        double factor = animal.geneFactors().factor(GeneInit.IMMUNITY.get());
        return poisonTimeScale(factor, NublarConfig.editing().immunityImmuneAt());
    }

    /**
     * Returns the ticks between two natural heals of 1 health point: the species' {@code
     * stats.health_regen_ticks_per_half_heart} ÷ the health regen factor, rounded, and at least 1
     * (D922). A gain heals sooner and a loss later: a factor of 1.25 turns 20 ticks into 16, and
     * 0.5 turns them into 40. A factor of 0 or less, or not a number, gives no natural healing.
     *
     * @param speciesTicks the species' ticks for 1 health point
     * @param regenFactor the health regen factor
     * @return the interval in ticks, 1 or more; empty when the animal does not heal by itself
     * @throws IllegalArgumentException if {@code speciesTicks} is below 0
     */
    public static OptionalInt regenIntervalTicks(int speciesTicks, double regenFactor) {
        if (speciesTicks < 0) {
            throw new IllegalArgumentException(
                    "speciesTicks must be 0 or more, not " + speciesTicks);
        }
        int ticks = intervalTicks(speciesTicks, regenFactor);
        return ticks == NO_REGEN ? OptionalInt.empty() : OptionalInt.of(ticks);
    }

    /** {@link #regenIntervalTicks} with {@link #NO_REGEN} for none: the tick allocates nothing. */
    private static int intervalTicks(int speciesTicks, double regenFactor) {
        if (!(regenFactor > 0)) {
            return NO_REGEN;
        }
        return Math.clamp(Math.round(speciesTicks / regenFactor), 1, Integer.MAX_VALUE);
    }

    /**
     * Server, each tick: the natural healing of D922. While the animal lives and its health is
     * below its maximum, it heals 1 health point when the game time reaches {@code
     * nextRegenGameTime}, and the next heal comes one interval later ({@link #regenIntervalTicks}
     * of its species' rate and its health regen factor). At full health, and with no timer set, the
     * timer starts again from now: the first heal comes one full interval after a hurt, and one
     * interval after a load. A dead animal, and one whose species has no rate, keeps no timer.
     * Hunger plays no part (D771 is F2.4). Vanilla heals no mob by itself, so {@link
     * LivingEntity#heal} is the whole mechanism.
     *
     * <p>{@code Dinosaur.tick} calls it, not the AI step, which vanilla skips for a mob with no AI.
     * A few field reads, one gene factor look-up and no allocation.
     *
     * @param animal the animal, on the server
     * @param nextRegenGameTime the game time of the next heal, or {@link #REGEN_NOT_SET}
     * @return the new timer: the game time of the next heal, or {@link #REGEN_NOT_SET}
     */
    static long tickRegen(Dinosaur animal, long nextRegenGameTime) {
        int interval = animal.isDeadOrDying() ? NO_REGEN : regenTicksOf(animal);
        if (interval == NO_REGEN) {
            return REGEN_NOT_SET;
        }
        long now = animal.level().getGameTime();
        if (nextRegenGameTime == REGEN_NOT_SET || animal.getHealth() >= animal.getMaxHealth()) {
            return now + interval;
        }
        if (now < nextRegenGameTime) {
            return nextRegenGameTime;
        }
        animal.heal(REGEN_HEALTH_POINTS);
        return now + interval;
    }

    /** The animal's interval ({@link #intervalTicks}), or {@link #NO_REGEN}. Server only. */
    private static int regenTicksOf(Dinosaur animal) {
        // orElse(null) neither allocates nor boxes: the record holds the Integer.
        Integer speciesTicks =
                animal.getSpeciesData().stats().healthRegenTicksPerHalfHeart().orElse(null);
        if (speciesTicks == null) {
            return NO_REGEN;
        }
        return intervalTicks(
                speciesTicks, animal.geneFactors().factor(GeneInit.HEALTH_REGEN.get()));
    }

    /**
     * Returns the value of vanilla's {@code OXYGEN_BONUS} attribute for an underwater capacity
     * factor: {@code factor − 1}. Each tick under water an animal then loses air with a chance of
     * {@code 1 ÷ (1 + bonus)}, so on average its air lasts {@code factor} times as long. The
     * attribute has no value below 0, so a loss gives no bonus and changes nothing.
     *
     * @param underwaterFactor the underwater capacity factor
     * @return the oxygen bonus, 0 or more
     */
    public static double oxygenBonus(double underwaterFactor) {
        return Math.max(0, underwaterFactor - 1);
    }

    /**
     * Returns the jump strength (vanilla's {@code JUMP_STRENGTH} attribute) of a jump factor and
     * the server file's jump numbers: the strength of {@link JumpRule#height}. With no server file
     * loaded, vanilla's jump strength.
     *
     * @param jumpFactor the jump factor; 1 for an animal whose jump no gene changes
     * @return the jump strength
     */
    public static double jumpStrengthOf(double jumpFactor) {
        if (!NublarConfig.SERVER_SPEC.isLoaded()) {
            return Attributes.JUMP_STRENGTH.value().getDefaultValue();
        }
        return jumpStrength(JumpRule.of(NublarConfig.editing()).height(jumpFactor));
    }

    /**
     * Returns the safe fall distance (vanilla's {@code SAFE_FALL_DISTANCE} attribute) of a jump
     * factor and the server file's jump numbers ({@link #safeFallDistance}). With no server file
     * loaded, vanilla's safe fall distance.
     *
     * @param jumpFactor the jump factor; 1 for an animal whose jump no gene changes
     * @return the safe fall distance in blocks
     */
    public static double safeFallDistanceOf(double jumpFactor) {
        if (!NublarConfig.SERVER_SPEC.isLoaded()) {
            return Attributes.SAFE_FALL_DISTANCE.value().getDefaultValue();
        }
        return safeFallDistance(JumpRule.of(NublarConfig.editing()), jumpFactor);
    }

    /**
     * Returns vanilla's safe fall distance plus the height that the jump gains ({@link
     * JumpRule#heightGain}), so a landing from the peak of a raised jump hurts no more than one
     * from the peak of a jump of no jump gene. Vanilla's Jump Boost raises the same attribute with
     * the jump (1 block a level). A jump loss lowers nothing.
     *
     * @param rule the jump numbers
     * @param jumpFactor the jump factor
     * @return the safe fall distance in blocks
     */
    static double safeFallDistance(JumpRule rule, double jumpFactor) {
        return Attributes.SAFE_FALL_DISTANCE.value().getDefaultValue()
                + rule.heightGain(jumpFactor);
    }

    /**
     * Returns the jump strength whose jump peaks at {@code heightBlocks}: the least strength that
     * reaches it ({@link #jumpPeak}). Vanilla has no formula for this, so it searches its own
     * motion: halving the range of the attribute until the step is far below a float's.
     *
     * @param heightBlocks the jump height in blocks
     * @return the jump strength, 0 for a height of 0 or less
     */
    public static double jumpStrength(double heightBlocks) {
        if (heightBlocks <= 0) {
            return 0;
        }
        double low = 0;
        double high = MAX_JUMP_STRENGTH;
        for (int step = 0; step < JUMP_SEARCH_STEPS; step++) {
            double middle = (low + high) / 2;
            if (jumpPeak(middle) < heightBlocks) {
                low = middle;
            } else {
                high = middle;
            }
        }
        return high;
    }

    /**
     * Returns the height in blocks that a jump of this strength lifts an animal's feet, by
     * vanilla's motion on land: the jump sets the upward speed to the strength as a float ({@code
     * LivingEntity.jumpFromGround}); each tick a speed under {@link
     * LivingEntity#MIN_MOVEMENT_DISTANCE} becomes 0 ({@code aiStep}), the animal moves by the
     * speed, and then the speed loses gravity and keeps {@link LivingEntity#BASE_VERTICAL_AIR_DRAG}
     * of the rest ({@code travelInAir}).
     *
     * @param strength the jump strength
     * @return the height of the peak
     */
    static double jumpPeak(double strength) {
        double speed = (float) strength;
        double height = 0;
        while (true) {
            if (Math.abs(speed) < LivingEntity.MIN_MOVEMENT_DISTANCE) {
                speed = 0;
            }
            if (speed <= 0) {
                return height;
            }
            height += speed;
            speed = (speed - GRAVITY) * LivingEntity.BASE_VERTICAL_AIR_DRAG;
        }
    }

    /**
     * The jump numbers of D575: an animal with no jump gene jumps {@code baseHeight} blocks, a gene
     * adds {@code perGene} times its fraction to the factor of that height, and no jump goes higher
     * than {@code maxHeight}. Tuned in playtest ({@code editing.jump}).
     *
     * @param baseHeight the jump height with no jump gene, in blocks
     * @param perGene the height factor per jump gene fraction
     * @param maxHeight the highest jump, in blocks
     */
    public record JumpRule(double baseHeight, double perGene, double maxHeight) {

        /**
         * Checks the jump numbers. They are plain numbers, so there is nothing to copy.
         *
         * @throws IllegalArgumentException if a number is below 0 or not finite
         */
        public JumpRule {
            requireHeight(baseHeight, "baseHeight");
            requireHeight(perGene, "perGene");
            requireHeight(maxHeight, "maxHeight");
        }

        private static void requireHeight(double value, String name) {
            if (!Double.isFinite(value) || value < 0) {
                throw new IllegalArgumentException(
                        name + " must be finite and 0 or more, not " + value);
            }
        }

        /**
         * Returns the server file's jump numbers.
         *
         * @param editing the {@code editing} block of the loaded server file
         * @return the jump numbers
         */
        public static JumpRule of(EditingConfig editing) {
            return new JumpRule(
                    editing.jumpBaseHeight(), editing.jumpPerGene(), editing.jumpMaxHeight());
        }

        /**
         * Returns the jump height of a jump factor: {@code baseHeight × (1 + perGene × jump % ÷
         * 100)}, from 0 to {@code maxHeight}. A +30 % gene gives 3.125 blocks with the D575
         * numbers, and the cap is 4.
         *
         * @param jumpFactor the jump factor
         * @return the jump height in blocks
         */
        public double height(double jumpFactor) {
            double height = this.baseHeight * (1 + this.perGene * percentOf(jumpFactor) / PERCENT);
            return Math.clamp(height, 0, this.maxHeight);
        }

        /**
         * Returns how much higher a jump factor jumps than a factor of 1, at least 0: {@code
         * height(jumpFactor) - height(1)}. A +30 % gene gains 1.875 blocks with the D575 numbers.
         *
         * @param jumpFactor the jump factor
         * @return the height gained in blocks; 0 for a jump that is no higher
         */
        public double heightGain(double jumpFactor) {
            return Math.max(0, height(jumpFactor) - height(1));
        }
    }
}
