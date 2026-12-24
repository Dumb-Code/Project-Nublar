package net.dumbcode.projectnublar.api.dinosaur;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.ToDoubleFunction;
import net.dumbcode.projectnublar.api.dinosaur.DonorShare.Donor;
import net.dumbcode.projectnublar.api.dinosaur.PigmentLook.HalfLook;
import net.dumbcode.projectnublar.api.dinosaur.PigmentLook.Piebald;
import net.dumbcode.projectnublar.config.EditGates;
import net.dumbcode.projectnublar.config.PigmentRates;
import net.minecraft.util.RandomSource;
import org.jetbrains.annotations.Nullable;

/**
 * The pigment part of a hatch ({@link CloneRoll}): about one lab clone in 20 is an albino, a
 * melanistic, a piebald animal or shows another condition, and many more carry one copy of a
 * condition that only their young can show.
 *
 * <ul>
 *   <li>Each of the four genes rolls apart, with one draw: the clone shows a condition (two
 *       copies), carries one (one copy) or has none, at the chances of the condition's {@link
 *       PigmentTier}.
 *   <li>DNA from a biome that favours a condition raises both of its chances ({@link PigmentPull}).
 *   <li>A donor animal adds to the chance to show its own condition: a rabbit albino, a pink
 *       axolotl leucistic, a black cat melanistic, a blue parrot axanthic ({@link DonorShare}).
 *   <li>An extra roll gives some clones a second condition, or two at once, so that the share of
 *       {@code pigment.combo_chance} shows two or more.
 *   <li>A clone of an egg with a pigment pick ({@link Phenotype#pigment()}) shows that condition:
 *       both copies of its gene. The other three genes roll, and there is no extra roll.
 * </ul>
 *
 * <p>Pure functions of their arguments but for the random.
 */
public final class PigmentRoll {
    /** The conditions of each gene, in the order of the gene's list. */
    private static final Map<PigmentGene, List<PigmentCondition>> CONDITIONS = conditions();

    /** How many conditions the extra roll fills a clone up to. */
    private static final int PAIR = 2;

    /** The strength of {@link #fixedLook}: the middle of what a clone rolls by default. */
    private static final double FIXED_STRENGTH = 0.8;

    /** The seed of {@link #fixedLook}. Any number: it only keeps the patches at one place. */
    private static final long FIXED_PATCH_SEED = 1;

    private PigmentRoll() {
        throw new AssertionError("No PigmentRoll instances");
    }

    private static Map<PigmentGene, List<PigmentCondition>> conditions() {
        Map<PigmentGene, List<PigmentCondition>> conditions = new EnumMap<>(PigmentGene.class);
        for (PigmentCondition condition : PigmentCondition.values()) {
            if (condition != PigmentCondition.NORMAL) {
                conditions.computeIfAbsent(condition.gene(), _ -> new ArrayList<>()).add(condition);
            }
        }
        return conditions;
    }

    /**
     * Rolls the pigment genes of a lab clone. It draws one number for each gene, also for the gene
     * of a pigment pick, so that the pick changes no other gene of the clone. With no pick it draws
     * one more for a clone that then shows fewer than two conditions, and one for each condition
     * that the extra roll adds.
     *
     * @param genome the genome of the egg: its pigment pick, its donors and the pull of its fossil
     *     biomes
     * @param gates the albino chance of a rabbit and the most share of one donor
     * @param rates the chances
     * @param random the random source
     * @return the genes
     */
    static PigmentGenes genes(
            DinoData genome, EditGates gates, PigmentRates rates, RandomSource random) {
        Map<PigmentCondition, Double> show = showChances(genome, gates, rates);
        Map<PigmentCondition, Double> carry =
                pulledChances(tier -> carrierChance(tier, rates), genome.pigmentPull(), rates);
        PigmentGenes genes = PigmentGenes.NORMAL;
        for (PigmentGene gene : PigmentGene.values()) {
            genes = withRolled(genes, gene, show, carry, random.nextDouble());
        }
        PigmentCondition picked = genome.lookChoices().phenotype().pigment().orElse(null);
        if (picked != null) {
            return genes.with(picked.gene(), picked, picked);
        }
        return withExtraPair(genes, show, rates.comboChance(), random);
    }

    /** The single roll of one gene: two copies of a condition, one copy or none. */
    private static PigmentGenes withRolled(
            PigmentGenes genes,
            PigmentGene gene,
            Map<PigmentCondition, Double> show,
            Map<PigmentCondition, Double> carry,
            double draw) {
        // With chances above 1 in all, as an extreme config gives, each condition keeps its part.
        double toShow = chanceOf(gene, show);
        double point = draw * Math.max(1, toShow);
        for (PigmentCondition condition : CONDITIONS.get(gene)) {
            point -= show.get(condition);
            if (point < 0) {
                return genes.with(gene, condition, condition);
            }
        }
        // The carriers share what is left in the same way.
        double left = Math.max(0, 1 - toShow);
        double toCarry = chanceOf(gene, carry);
        double part = toCarry > left ? left / toCarry : 1;
        for (PigmentCondition condition : CONDITIONS.get(gene)) {
            point -= carry.get(condition) * part;
            if (point < 0) {
                return genes.with(gene, condition, PigmentCondition.NORMAL);
            }
        }
        return genes;
    }

    /**
     * The extra roll: fills a clone that shows fewer than two conditions up to two, each of another
     * gene. It does nothing when the chances leave no second gene to pick.
     */
    private static PigmentGenes withExtraPair(
            PigmentGenes genes,
            Map<PigmentCondition, Double> show,
            double target,
            RandomSource random) {
        if (genes.shown().size() >= PAIR
                || random.nextDouble() >= extraPairChance(showChanceOfEachGene(show), target)) {
            return genes;
        }
        PigmentGenes paired = genes;
        while (paired.shown().size() < PAIR) {
            PigmentCondition added = pickOfOtherGene(paired, show, random);
            if (added == null) {
                return genes;
            }
            paired = paired.with(added.gene(), added, added);
        }
        return paired;
    }

    /**
     * Picks a condition of a gene that shows nothing yet, each at the weight of its chance to show.
     *
     * @return the condition; null when no such condition has a chance
     */
    private static @Nullable PigmentCondition pickOfOtherGene(
            PigmentGenes genes, Map<PigmentCondition, Double> show, RandomSource random) {
        double total = 0;
        for (PigmentGene gene : PigmentGene.values()) {
            total += isFree(genes, gene) ? chanceOf(gene, show) : 0;
        }
        double point = random.nextDouble() * total;
        PigmentCondition last = null;
        for (Map.Entry<PigmentCondition, Double> condition : show.entrySet()) {
            if (condition.getValue() > 0 && isFree(genes, condition.getKey().gene())) {
                last = condition.getKey();
                point -= condition.getValue();
                if (point < 0) {
                    return last;
                }
            }
        }
        // The rounding of the sum can leave a rest above the last chance.
        return last;
    }

    private static boolean isFree(PigmentGenes genes, PigmentGene gene) {
        return genes.shown(gene) == PigmentCondition.NORMAL;
    }

    /**
     * Returns the chance of the extra roll. With it, the share of the clones that show two
     * conditions or more is {@code target}: the single rolls alone give some of them.
     *
     * @param showChanceOfEachGene the chance, 0 to 1, that a clone shows a condition of each gene
     *     by its single roll
     * @param target the share of the clones that shows two conditions or more, 0 to 1
     * @return max(0, (target − p) ÷ (1 − p)), with p the share that the single rolls give
     */
    public static double extraPairChance(double[] showChanceOfEachGene, double target) {
        double none = 1;
        double one = 0;
        double more = 0;
        for (double chance : showChanceOfEachGene) {
            more += one * chance;
            one = one * (1 - chance) + none * chance;
            none *= 1 - chance;
        }
        return more >= target ? 0 : (target - more) / (1 - more);
    }

    // The chances

    /**
     * Returns the chance of each condition to show by the single roll of its gene: that of its
     * tier, with the pull of the biomes, and what the DNA of the condition's own donor adds.
     */
    private static Map<PigmentCondition, Double> showChances(
            DinoData genome, EditGates gates, PigmentRates rates) {
        Map<PigmentCondition, Double> show =
                pulledChances(tier -> showChance(tier, rates), genome.pigmentPull(), rates);
        double rabbit = DonorShare.factor(genome, Donor.RABBIT, gates);
        double axolotl = DonorShare.factor(genome, Donor.AXOLOTL, gates);
        double blackCat = DonorShare.factor(genome, Donor.BLACK_CAT, gates);
        double blueParrot = DonorShare.factor(genome, Donor.BLUE_PARROT, gates);
        add(show, PigmentCondition.ALBINO, gates.rabbitAlbinoChance() * rabbit);
        add(show, PigmentCondition.LEUCISTIC, rates.donorChanceAxolotl() * axolotl);
        add(show, PigmentCondition.MELANISTIC, rates.donorChanceBlackCat() * blackCat);
        add(show, PigmentCondition.AXANTHIC, rates.donorChanceBlueParrot() * blueParrot);
        return show;
    }

    private static void add(
            Map<PigmentCondition, Double> show, PigmentCondition condition, double chance) {
        show.merge(condition, chance, Double::sum);
    }

    /** The chance of each condition by its tier, raised by the biomes that favour it. */
    private static Map<PigmentCondition, Double> pulledChances(
            ToDoubleFunction<PigmentTier> chanceOfTier, PigmentPull pull, PigmentRates rates) {
        Map<PigmentCondition, Double> chances = new EnumMap<>(PigmentCondition.class);
        for (List<PigmentCondition> ofGene : CONDITIONS.values()) {
            for (PigmentCondition condition : ofGene) {
                chances.put(
                        condition,
                        chanceOfTier.applyAsDouble(condition.tier())
                                * pull.factorOf(condition, rates.biomePull()));
            }
        }
        return chances;
    }

    private static double showChance(PigmentTier tier, PigmentRates rates) {
        return switch (tier) {
            case COMMON -> rates.commonShowChance();
            case UNCOMMON -> rates.uncommonShowChance();
            case RARE -> rates.rareShowChance();
            case VERY_RARE -> rates.veryRareShowChance();
        };
    }

    private static double carrierChance(PigmentTier tier, PigmentRates rates) {
        return switch (tier) {
            case COMMON -> rates.commonCarrierChance();
            case UNCOMMON -> rates.uncommonCarrierChance();
            case RARE -> rates.rareCarrierChance();
            case VERY_RARE -> rates.veryRareCarrierChance();
        };
    }

    /** The sum of the chances of the conditions of one gene: to show them, or to carry them. */
    private static double chanceOf(PigmentGene gene, Map<PigmentCondition, Double> chances) {
        double chance = 0;
        for (PigmentCondition condition : CONDITIONS.get(gene)) {
            chance += chances.get(condition);
        }
        return chance;
    }

    private static double[] showChanceOfEachGene(Map<PigmentCondition, Double> show) {
        double[] chances = new double[CONDITIONS.size()];
        int place = 0;
        for (PigmentGene gene : PigmentGene.values()) {
            chances[place] = Math.min(1, chanceOf(gene, show));
            place++;
        }
        return chances;
    }

    // The look

    /**
     * Rolls what the conditions of one body half need: their strength, the seed of the patches, and
     * the pattern of a piebald half or the growth of an abundant one. Every animal gets a strength
     * and a seed, also one that shows nothing.
     *
     * @param genes the pigment genes of the half
     * @param rates the ranges of the strength and the growth
     * @param random the random source
     * @return the look
     */
    static HalfLook look(PigmentGenes genes, PigmentRates rates, RandomSource random) {
        double strength = between(rates.strengthMin(), rates.strengthMax(), random);
        long seed = random.nextLong();
        PigmentCondition cells = genes.shown(PigmentGene.CELLS);
        Optional<Piebald> piebald =
                cells == PigmentCondition.PIEBALD ? Optional.of(piebald(random)) : Optional.empty();
        double growth =
                cells == PigmentCondition.ABUNDANT
                        ? between(rates.abundantGrowthMin(), rates.abundantGrowthMax(), random)
                        : 0;
        return new HalfLook(strength, seed, piebald, growth);
    }

    /**
     * Returns a look for an animal that shows its conditions with no hatch, such as one of a debug
     * command: nothing in it is rolled, so equal genes give equal looks. The patches of a piebald
     * animal are {@link PiebaldPattern#EXTREMITIES}, at the middle of their ranges, and the
     * patterns of an abundant one have grown as far as they can.
     *
     * @param genes the pigment genes of the animal
     * @return the look
     */
    public static HalfLook fixedLook(PigmentGenes genes) {
        PigmentCondition cells = genes.shown(PigmentGene.CELLS);
        PiebaldPattern pattern = PiebaldPattern.EXTREMITIES;
        PatchRanges ranges = pattern.ranges();
        Piebald patches =
                new Piebald(
                        pattern,
                        (ranges.minSeeds() + ranges.maxSeeds()) / 2,
                        (ranges.minCoverage() + ranges.maxCoverage()) / 2);
        return new HalfLook(
                FIXED_STRENGTH,
                FIXED_PATCH_SEED,
                cells == PigmentCondition.PIEBALD ? Optional.of(patches) : Optional.empty(),
                cells == PigmentCondition.ABUNDANT ? 1 : 0);
    }

    private static Piebald piebald(RandomSource random) {
        PiebaldPattern[] patterns = PiebaldPattern.values();
        PiebaldPattern pattern = patterns[random.nextInt(patterns.length)];
        PatchRanges ranges = pattern.ranges();
        int seeds = random.nextIntBetweenInclusive(ranges.minSeeds(), ranges.maxSeeds());
        double coverage = between(ranges.minCoverage(), ranges.maxCoverage(), random);
        return new Piebald(pattern, seeds, coverage);
    }

    /** A number from min to max; the rounding never takes it over the end that a save allows. */
    private static double between(double min, double max, RandomSource random) {
        return Math.min(max, min + (max - min) * random.nextDouble());
    }
}
