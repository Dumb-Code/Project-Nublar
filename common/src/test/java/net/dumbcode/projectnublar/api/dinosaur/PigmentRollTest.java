package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import java.io.IOException;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.PigmentLook.HalfLook;
import net.dumbcode.projectnublar.api.dinosaur.PigmentLook.Piebald;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.client.model.ChimeraRig;
import net.dumbcode.projectnublar.config.ColourGates;
import net.dumbcode.projectnublar.config.EditGates;
import net.dumbcode.projectnublar.config.PigmentRates;
import net.dumbcode.projectnublar.config.RiskCoefficients;
import net.minecraft.core.RegistryAccess;
import net.minecraft.util.InclusiveRange;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * {@link PigmentRoll}: how often a lab clone shows or carries a pigment condition, what raises the
 * chances, and what the patches of an animal are rolled in. Each rate is counted over 400,000
 * clones from one seed. The chances that the tests expect are written here.
 */
class PigmentRollTest {
    private static final int CLONES = 400_000;

    /** How far a counted rate may be from its chance, as a part of it. */
    private static final double RATE_TOLERANCE = 0.15;

    /** The chance to show a condition, in the order of the genes and of their lists. */
    private static final Map<PigmentCondition, Double> SHOW =
            byCondition(0.01, 0.003_03, 0.001_25, 0.001);

    private static final Map<PigmentCondition, Double> CARRY =
            byCondition(0.125, 0.05, 0.025, 0.01);

    /** The chance of each gene to show a condition: the sums of {@link #SHOW}. */
    private static final double[] NO_PULL = {0.026_78, 0.005_28, 0.011_25, 0.007_31};

    /** With all DNA from red biomes, erythristic has 0.015 in place of 0.01. */
    private static final double[] FULL_RED_PULL = {0.026_78, 0.005_28, 0.016_25, 0.007_31};

    private static final PigmentPull RED = new PigmentPull(0, 0, 1, 0, 0);

    private static final PigmentRates SINGLE_ROLLS = withCombo(0);

    /** Each clone shows two conditions or more. */
    private static final PigmentRates ALWAYS_A_PAIR = withCombo(1);

    /** The clones of an egg with no pull and no donor, with the extra roll off. */
    private static Count ofSingleRolls;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
        ofSingleRolls = count(egg(), SINGLE_ROLLS, 2);
    }

    // The single rolls

    @Test
    void aboutOneCloneInTwentyShowsACondition() {
        Count count = count(egg(), PigmentRates.DEFAULTS, 1);

        double share = count.share(count.showOne + count.showMore);
        assertTrue(share >= 0.047 && share <= 0.057, "the share that shows one: " + share);
    }

    @Test
    void theShowRateOfEachTierIsItsKey() {
        SHOW.forEach((condition, chance) ->
                assertRate(chance, ofSingleRolls.shown.get(condition), "shows " + condition));
    }

    @Test
    void theCarrierRateOfEachTierIsItsKey() {
        CARRY.forEach((condition, chance) ->
                assertRate(chance, ofSingleRolls.carried.get(condition), "carries " + condition));
    }

    /** Chances of a config that add up to more than 1 share the clones by their size. */
    @Test
    void chancesAboveOneInAllShareTheClones() {
        PigmentRates rates = rates(new double[] {1, 1, 0, 0, 0, 0, 0, 0}, 0, 0);

        Count count = count(egg(), rates, 4);

        assertRate(0.5, count.shown.get(PigmentCondition.HYPOMELANISTIC), "hypomelanistic");
        assertRate(0.5, count.shown.get(PigmentCondition.MELANISTIC), "melanistic");
        assertEquals(CLONES, count.shown.get(PigmentCondition.ERYTHRISTIC));
    }

    /** So do the chances to carry, also when they share what the chances to show leave. */
    @Test
    void carrierChancesAboveOneInAllShareTheClones() {
        PigmentRates carriers = rates(new double[] {0, 1, 0, 0, 0, 0, 0, 0}, 0, 0);
        PigmentRates both = rates(new double[] {0.2, 1, 0, 0, 0, 0, 0, 0}, 0, 0);

        Count count = count(egg(), carriers, 14);
        Count beside = count(egg(), both, 15);

        assertRate(0.5, count.carried.get(PigmentCondition.HYPOMELANISTIC), "hypomelanistic");
        assertRate(0.5, count.carried.get(PigmentCondition.MELANISTIC), "melanistic");
        assertRate(0.2, beside.shown.get(PigmentCondition.HYPOMELANISTIC), "hypo shows");
        assertRate(0.2, beside.shown.get(PigmentCondition.MELANISTIC), "melanistic shows");
        assertRate(0.3, beside.carried.get(PigmentCondition.HYPOMELANISTIC), "hypo beside");
        assertRate(0.3, beside.carried.get(PigmentCondition.MELANISTIC), "melanistic beside");
    }

    // Donors and biomes

    /** 0.00125 of its tier plus 0.05 of the rabbit; half the rabbit adds 0.025. */
    @Test
    void aFullRabbitShareAddsFivePercentAlbino() {
        Count full = count(DonorShareTest.mix(EntityTypes.RABBIT, "brown", 50), SINGLE_ROLLS, 5);
        Count half = count(DonorShareTest.mix(EntityTypes.RABBIT, "brown", 25), SINGLE_ROLLS, 6);

        double share = full.share(full.shown.get(PigmentCondition.ALBINO));
        assertEquals(0.051_25, share, 0.001_5);
        double halfShare = half.share(half.shown.get(PigmentCondition.ALBINO));
        assertEquals(0.026_25, halfShare, 0.001);
        SHOW.forEach((condition, chance) -> {
            if (condition != PigmentCondition.ALBINO) {
                assertRate(chance, full.shown.get(condition), "shows " + condition);
            }
        });
        CARRY.forEach((condition, chance) ->
                assertRate(chance, full.carried.get(condition), "carries " + condition));
    }

    /** All DNA from one class of biomes: × 1.5 for the conditions that it favours, no other one. */
    @Test
    void aFullShareOfAFavouringClassRaisesItsConditionsByHalf() {
        Map<PigmentPull, Set<PigmentCondition>> favoured =
                Map.of(
                        new PigmentPull(1, 0, 0, 0, 0),
                        EnumSet.of(PigmentCondition.LEUCISTIC, PigmentCondition.ALBINO),
                        new PigmentPull(0, 1, 0, 0, 0),
                        EnumSet.of(PigmentCondition.MELANISTIC, PigmentCondition.ABUNDANT),
                        RED,
                        EnumSet.of(PigmentCondition.ERYTHRISTIC),
                        new PigmentPull(0, 0, 0, 1, 0),
                        EnumSet.of(PigmentCondition.ISABELLINE, PigmentCondition.HYPOMELANISTIC),
                        new PigmentPull(0, 0, 0, 0, 1),
                        EnumSet.of(
                                PigmentCondition.XANTHIC,
                                PigmentCondition.AXANTHIC,
                                PigmentCondition.CYAN));
        favoured.forEach((pull, raised) -> {
            Count count = count(egg().withPigmentPull(pull), SINGLE_ROLLS, 7);
            SHOW.forEach((condition, chance) -> {
                double factor = raised.contains(condition) ? 1.5 : 1;
                String what = condition + " with " + pull;
                assertRate(chance * factor, count.shown.get(condition), "shows " + what);
                assertRate(
                        CARRY.get(condition) * factor,
                        count.carried.get(condition),
                        "carries " + what);
            });
        });
    }

    /** DNA of the plains, the hills and the caves: Begin writes no pull, so the clones stay. */
    @Test
    void aClassThatFavoursNothingChangesNothing() {
        DinoData egg =
                printed(
                        Map.of(
                                BiomeGroup.PLAINS, 0.5,
                                BiomeGroup.HILLS, 0.3,
                                BiomeGroup.CAVES, 0.2));

        assertEquals(PigmentPull.NONE, egg.pigmentPull());
        RandomSource random = RandomSource.create(8);
        RandomSource same = RandomSource.create(8);
        for (int i = 0; i < 5_000; i++) {
            assertEquals(genes(egg(), random), genes(egg, same), "clone " + i);
        }
    }

    // The pull that Begin writes

    /** The share of each class, by the groups of its biomes; swamp and river are one class. */
    @Test
    void beginWritesTheShareOfEachClass() {
        PigmentPull each =
                printed(
                                Map.of(
                                        BiomeGroup.TAIGA, 0.1,
                                        BiomeGroup.FOREST, 0.2,
                                        BiomeGroup.BADLANDS, 0.3,
                                        BiomeGroup.DESERT, 0.15,
                                        BiomeGroup.SWAMP, 0.05,
                                        BiomeGroup.RIVER, 0.1,
                                        BiomeGroup.PLAINS, 0.1))
                        .pigmentPull();

        assertEquals(0.1, each.white(), 1e-9);
        assertEquals(0.2, each.dark(), 1e-9);
        assertEquals(0.3, each.red(), 1e-9);
        assertEquals(0.15, each.pale(), 1e-9);
        assertEquals(0.15, each.shifts(), 1e-9);
    }

    /** Two rounded shares never add up to more than the whole, which no genome could save. */
    @Test
    void swampAndRiverAloneAreAFullShare() {
        for (int swamp = 1; swamp < 100; swamp++) {
            DinoData egg =
                    printed(
                            Map.of(
                                    BiomeGroup.SWAMP,
                                    swamp / 100.0,
                                    BiomeGroup.RIVER,
                                    1 - swamp / 100.0));
            assertEquals(1, egg.pigmentPull().shifts(), 1e-9, swamp + " % swamp");
        }
    }

    // The pair roll

    @Test
    void theExtraPairChanceWithNoPullIsAboutOnePointOneNineInAThousand() {
        assertEquals(0.001_192_78, PigmentRoll.extraPairChance(NO_PULL, 0.002), 0.000_001);
    }

    @Test
    void withAFullRedPullTheExtraChanceIsSmallerAndTheSumIsStillTwoInAThousand() {
        // The share of the clones that show two or more by these four chances alone.
        double natural = 0.001_001_29;

        double extra = PigmentRoll.extraPairChance(FULL_RED_PULL, 0.002);

        assertTrue(extra < 0.001_192_78, "the extra chance is " + extra);
        assertEquals(0.002, natural + (1 - natural) * extra, 0.000_001);
    }

    @Test
    void aTargetBelowTheNaturalPairsGivesNoExtraChance() {
        assertEquals(0, PigmentRoll.extraPairChance(NO_PULL, 0.000_8));
        assertEquals(0, PigmentRoll.extraPairChance(NO_PULL, 0));
        // Every clone shows two by its single rolls.
        assertEquals(0, PigmentRoll.extraPairChance(new double[] {1, 1, 0, 0}, 1));
    }

    @Test
    void oneCloneInFiveHundredShowsTwoConditionsOrMore() {
        for (PigmentPull pull : List.of(PigmentPull.NONE, RED)) {
            Count count = count(egg().withPigmentPull(pull), PigmentRates.DEFAULTS, 9);
            double share = count.share(count.showMore);
            assertTrue(share >= 0.001_7 && share <= 0.002_3, share + " with " + pull);
        }
    }

    @Test
    void withTheExtraRollOffThePairsOfTheSingleRollsAreAboutEightInTenThousand() {
        double share = ofSingleRolls.share(ofSingleRolls.showMore);
        assertTrue(share >= 0.000_6 && share <= 0.001, "the share with two or more: " + share);
    }

    /** From one seed the clone is the same one with the extra roll off. */
    @Test
    void aCloneThatShowsNoneGetsTwoGenesAndOneThatShowsOneGetsOneMore() {
        int none = 0;
        int one = 0;
        for (int seed = 0; seed < 8_000; seed++) {
            PigmentGenes single = genes(egg(), SINGLE_ROLLS, RandomSource.create(seed));
            if (single.shown().size() >= 2) {
                continue;
            }
            PigmentGenes paired = genes(egg(), ALWAYS_A_PAIR, RandomSource.create(seed));
            assertEquals(2, paired.shown().size(), "seed " + seed + ": " + paired);
            assertTrue(paired.shown().containsAll(single.shown()), "seed " + seed);
            for (PigmentGene gene : PigmentGene.values()) {
                if (paired.shown(gene) == PigmentCondition.NORMAL) {
                    assertEquals(single.copies(gene), paired.copies(gene), "seed " + seed);
                }
            }
            if (single.shown().isEmpty()) {
                none++;
            } else {
                one++;
            }
        }
        assertTrue(none > 6_000 && one > 100, none + " showed none, " + one + " showed one");
    }

    @Test
    void aCloneThatShowsTwoGetsNoExtraRoll() {
        // Each clone shows a condition of the dark gene, and half of them one of the red gene.
        double[] tiers = {0.5, 0, 0, 0, 0, 0, 0, 0};
        int more = 0;
        for (int seed = 0; seed < 1_000; seed++) {
            RandomSource random = RandomSource.create(seed);
            PigmentGenes paired = genes(egg(), rates(tiers, 1, 0), random);
            PigmentGenes single = genes(egg(), rates(tiers, 0, 0), RandomSource.create(seed));
            if (single.shown().size() >= 2) {
                more++;
                assertEquals(single, paired, "seed " + seed);
                RandomSource oneDrawPerGene = RandomSource.create(seed);
                for (int gene = 0; gene < 4; gene++) {
                    oneDrawPerGene.nextDouble();
                }
                assertEquals(
                        oneDrawPerGene.nextLong(), random.nextLong(), "a fifth draw, seed " + seed);
            }
        }
        assertTrue(more > 300, more + " clones showed two");
    }

    /** Each pair of genes comes, and the common conditions come most, as the chances say. */
    @Test
    void aPairIsAlwaysOfTwoDifferentGenes() {
        Set<Set<PigmentGene>> pairs = new HashSet<>();
        Map<PigmentCondition, Integer> added = new EnumMap<>(PigmentCondition.class);
        RandomSource random = RandomSource.create(11);
        for (int i = 0; i < 20_000; i++) {
            List<PigmentCondition> shown = genes(egg(), ALWAYS_A_PAIR, random).shown();
            Set<PigmentGene> genes = EnumSet.noneOf(PigmentGene.class);
            for (PigmentCondition condition : shown) {
                assertTrue(genes.add(condition.gene()), "two of one gene: " + shown);
                added.merge(condition, 1, Integer::sum);
            }
            assertTrue(genes.size() >= 2, "one condition alone: " + shown);
            pairs.add(genes);
        }
        for (PigmentGene first : PigmentGene.values()) {
            for (PigmentGene second : PigmentGene.values()) {
                if (first != second) {
                    assertTrue(pairs.contains(EnumSet.of(first, second)), first + " " + second);
                }
            }
        }
        assertEquals(SHOW.keySet(), added.keySet());
        // Both are of the dark gene, so their weights alone part them: 0.01 against 0.00125.
        double ratio =
                added.get(PigmentCondition.MELANISTIC)
                        / (double) added.get(PigmentCondition.ALBINO);
        assertEquals(8, ratio, 1);
    }

    /** With one gene that can show, or none, no second condition exists: the clone stays. */
    @Test
    void withNoSecondGeneToPickTheExtraRollAddsNothing() {
        double[] noChance = {0, 0, 0, 0, 0, 0, 0, 0};
        double[] cyanAlone = {0, 0, 0, 0, 0, 0, 0.5, 0};
        int cyan = 0;
        for (int seed = 0; seed < 1_000; seed++) {
            assertEquals(
                    PigmentGenes.NORMAL,
                    genes(egg(), rates(noChance, 1, 0), RandomSource.create(seed)));
            PigmentGenes single = genes(egg(), rates(cyanAlone, 0, 0), RandomSource.create(seed));
            assertEquals(
                    single,
                    genes(egg(), rates(cyanAlone, 1, 0), RandomSource.create(seed)),
                    "seed " + seed);
            cyan += single.shown().size();
        }
        assertTrue(cyan > 300 && cyan < 700, cyan + " clones are cyan");
    }

    // The rolled look

    @Test
    void theStrengthLiesInItsRange() {
        double least = 1;
        double most = 0;
        Set<Long> seeds = new HashSet<>();
        RandomSource random = RandomSource.create(13);
        for (int i = 0; i < 10_000; i++) {
            HalfLook look = PigmentRoll.look(PigmentGenes.NORMAL, PigmentRates.DEFAULTS, random);
            least = Math.min(least, look.strength());
            most = Math.max(most, look.strength());
            seeds.add(look.patchSeed());
            assertEquals(Optional.empty(), look.piebald());
            assertEquals(0, look.abundantGrowth());
        }
        assertTrue(least >= 0.6 && least < 0.61, "the least strength: " + least);
        assertTrue(most <= 1 && most > 0.99, "the most strength: " + most);
        assertTrue(seeds.size() > 9_900, seeds.size() + " different seeds");
    }

    /** The ranges are those of the approved pictures. */
    @Test
    void aPiebaldCloneRollsOneOfFourPatternsInsideItsRanges() {
        Map<PiebaldPattern, PatchRanges> ranges =
                Map.of(
                        PiebaldPattern.EXTREMITIES, new PatchRanges(3, 7, 0.50, 0.75),
                        PiebaldPattern.SPLASHES, new PatchRanges(12, 30, 0.12, 0.30),
                        PiebaldPattern.ROUNDED_SPOTS, new PatchRanges(10, 25, 0.60, 0.80),
                        PiebaldPattern.MOTTLED, new PatchRanges(40, 100, 0.45, 0.70));
        PigmentGenes piebald = showing(PigmentCondition.PIEBALD);
        Map<PiebaldPattern, Integer> counts = new EnumMap<>(PiebaldPattern.class);
        Map<PiebaldPattern, Set<Integer>> seeds = new EnumMap<>(PiebaldPattern.class);
        Map<PiebaldPattern, Double> least = new EnumMap<>(PiebaldPattern.class);
        Map<PiebaldPattern, Double> most = new EnumMap<>(PiebaldPattern.class);
        RandomSource random = RandomSource.create(14);
        for (int i = 0; i < 40_000; i++) {
            HalfLook look = PigmentRoll.look(piebald, PigmentRates.DEFAULTS, random);
            assertEquals(0, look.abundantGrowth());
            Piebald patches = look.piebald().orElseThrow();
            counts.merge(patches.pattern(), 1, Integer::sum);
            seeds.computeIfAbsent(patches.pattern(), _ -> new HashSet<>()).add(patches.seeds());
            least.merge(patches.pattern(), patches.coverage(), Math::min);
            most.merge(patches.pattern(), patches.coverage(), Math::max);
        }
        ranges.forEach((pattern, range) -> {
            assertEquals(10_000, counts.get(pattern), 400, "how often " + pattern + " came");
            Set<Integer> all = new HashSet<>();
            for (int count = range.minSeeds(); count <= range.maxSeeds(); count++) {
                all.add(count);
            }
            assertEquals(all, seeds.get(pattern), "the seed counts of " + pattern);
            assertTrue(least.get(pattern) >= range.minCoverage(), "too little of " + pattern);
            assertEquals(range.minCoverage(), least.get(pattern), 0.001, "" + pattern);
            assertTrue(most.get(pattern) <= range.maxCoverage(), "too much of " + pattern);
            assertEquals(range.maxCoverage(), most.get(pattern), 0.001, "" + pattern);
        });
    }

    @Test
    void onlyAnAbundantCloneRollsAGrowthOfItsPattern() {
        double least = 1;
        double most = 0;
        RandomSource random = RandomSource.create(15);
        for (int i = 0; i < 10_000; i++) {
            HalfLook look =
                    PigmentRoll.look(
                            showing(PigmentCondition.ABUNDANT), PigmentRates.DEFAULTS, random);
            assertEquals(Optional.empty(), look.piebald());
            least = Math.min(least, look.abundantGrowth());
            most = Math.max(most, look.abundantGrowth());
        }
        assertTrue(least >= 0.2 && least < 0.21, "the least growth: " + least);
        assertTrue(most <= 1 && most > 0.99, "the most growth: " + most);
        HalfLook white =
                PigmentRoll.look(showing(PigmentCondition.LEUCISTIC), withCombo(0), random);
        assertEquals(0, white.abundantGrowth());
        assertEquals(Optional.empty(), white.piebald());
    }

    // The hatch

    /** The look of {@code /projectnublar debug spawn}, which rolls nothing. */
    @Test
    void theFixedLookOfAPiebaldAnimalPutsPatchesOnItsSkin() throws IOException {
        PigmentGenes genes = showing(PigmentCondition.PIEBALD);
        ChimeraRig rex = new ChimeraRig();
        int[] plain = rex.bake(male(PigmentGenes.NORMAL, HalfLook.NONE));

        int[] patched = rex.bake(male(genes, PigmentRoll.fixedLook(genes)));

        for (boolean left : new boolean[] {true, false}) {
            double changed = rex.changed(plain, patched, left);
            assertTrue(changed > 0.1, changed + " of a side has patches");
        }
    }

    @Test
    void theFixedLookHoldsWhatTheShownConditionNeedsAndNothingElse() {
        HalfLook albino = PigmentRoll.fixedLook(showing(PigmentCondition.ALBINO));
        HalfLook abundant = PigmentRoll.fixedLook(showing(PigmentCondition.ABUNDANT));

        assertEquals(new HalfLook(0.8, 1, Optional.empty(), 0), albino);
        assertEquals(new HalfLook(0.8, 1, Optional.empty(), 1), abundant);
    }

    private static DinoData male(PigmentGenes genes, HalfLook look) {
        return egg().withPigment(genes)
                .withVariation(
                        new CloneVariation(
                                Map.of(),
                                1,
                                Optional.of(Gender.MALE),
                                RiskBehaviour.NONE,
                                Map.of(),
                                Map.of(),
                                Optional.empty(),
                                false,
                                false,
                                new PigmentLook(look, Optional.empty(), Optional.empty())));
    }

    /** A clone of a lab egg has the rolled genes in its genome and the look in its variation. */
    @Test
    void aLabCloneSavesItsGenesAndItsLook() {
        PigmentRates everyUncommon = rates(new double[] {0, 0, 1, 0, 0, 0, 0, 0}, 0, 0);
        Set<PigmentCondition> cells = EnumSet.noneOf(PigmentCondition.class);
        for (int seed = 0; seed < 40; seed++) {
            DinoData egg = egg();
            DinoData clone = hatch(egg, everyUncommon, seed);
            assertEquals(PigmentGenes.NORMAL, egg.pigment(), "the egg");
            assertEquals(3, clone.pigment().shown().size(), "seed " + seed);
            HalfLook look = clone.variation().pigmentLook().main();
            assertTrue(look.strength() >= 0.6, "seed " + seed + ": " + look);
            PigmentCondition shown = clone.pigment().shown(PigmentGene.CELLS);
            assertEquals(
                    shown == PigmentCondition.PIEBALD, look.piebald().isPresent(), "seed " + seed);
            assertEquals(
                    shown == PigmentCondition.ABUNDANT, look.abundantGrowth() > 0, "seed " + seed);
            cells.add(shown);
        }
        assertEquals(EnumSet.of(PigmentCondition.PIEBALD, PigmentCondition.ABUNDANT), cells);
    }

    /**
     * Pinned: five eggs and the clone that each one hatches; the last id is that of the placed egg
     * in the save fixtures. A draw in another place of the roll, or one more in front of these,
     * gives each egg in a world another animal. A new draw goes to the end of the hatch roll, and
     * then these values stay.
     */
    @Test
    void anEggHatchesTheCloneThatItsIdHasAlwaysGiven() {
        assertHatches(
                new UUID(0, 1),
                0xCFCB95,
                0x806F23,
                true,
                PigmentGenes.NORMAL.with(
                        PigmentGene.CELLS, PigmentCondition.ABUNDANT, PigmentCondition.NORMAL),
                new HalfLook(0.682_510_352, -2_847_150_282_193_451_565L, Optional.empty(), 0));
        assertHatches(
                new UUID(0, 3),
                0xA95F31,
                0xBCAA84,
                false,
                PigmentGenes.NORMAL.with(
                        PigmentGene.RED, PigmentCondition.ERYTHRISTIC, PigmentCondition.NORMAL),
                new HalfLook(0.770_239_699, 6_774_757_655_380_021_000L, Optional.empty(), 0));
        assertHatches(
                new UUID(0, 147),
                0xD7A079,
                0xA8813C,
                false,
                showing(PigmentCondition.ABUNDANT)
                        .with(
                                PigmentGene.DARK,
                                PigmentCondition.ISABELLINE,
                                PigmentCondition.NORMAL),
                new HalfLook(
                        0.686_752_594,
                        -1_424_145_382_594_877_984L,
                        Optional.empty(),
                        0.341_855_586));
        assertHatches(
                new UUID(0, 1_018),
                0x714D36,
                0xC3C27D,
                false,
                showing(PigmentCondition.PIEBALD)
                        .with(
                                PigmentGene.DARK,
                                PigmentCondition.MELANISTIC,
                                PigmentCondition.MELANISTIC),
                new HalfLook(
                        0.762_134_540,
                        -5_608_947_344_791_781_503L,
                        Optional.of(new Piebald(PiebaldPattern.ROUNDED_SPOTS, 25, 0.659_693_229)),
                        0));
        assertHatches(
                UUID.fromString("c362a91d-5e72-4719-92e7-665645474f31"),
                0x906345,
                0xBFB349,
                false,
                showing(PigmentCondition.HYPOMELANISTIC)
                        .with(
                                PigmentGene.RED,
                                PigmentCondition.ERYTHRISTIC,
                                PigmentCondition.NORMAL),
                new HalfLook(0.963_400_340, -4_572_767_928_550_726_868L, Optional.empty(), 0));
    }

    private static void assertHatches(
            UUID egg, int belly, int back, boolean tips, PigmentGenes genes, HalfLook look) {
        JsonObject json = SpeciesDataCodecTest.toJson(SpeciesDataCodecTest.full());
        json.addProperty("entity_type", "projectnublar:triceratops");
        VariantLayer bellyLayer = VariantLayer.ownSet("belly");
        VariantLayer backLayer = VariantLayer.ownSet("osteoderms");
        SpeciesData triceratops =
                SpeciesDataCodecTest.parse(json)
                        .getOrThrow()
                        .withLook(
                                new SpeciesData.Look(
                                        Optional.empty(),
                                        List.of(),
                                        List.of(brown(bellyLayer), brown(backLayer))));
        DinoData female = egg().withGenderChoice(GenderChoice.FEMALE, true);

        EggHatch.Result baby = EggHatch.roll(female, triceratops, egg, EggOrigin.LAB);

        String what = "egg " + egg;
        assertTrue(baby.hatched(), what);
        CloneVariation rolled = baby.rolled().variation();
        assertEquals(
                Map.of(bellyLayer, LayerColour.of(belly), backLayer, LayerColour.of(back)),
                rolled.layerColours(),
                what);
        assertEquals(tips, rolled.yellowTips(), what);
        assertEquals(genes, baby.rolled().pigment(), what);
        HalfLook main = rolled.pigmentLook().main();
        assertEquals(look.strength(), main.strength(), 1e-8, what);
        assertEquals(look.patchSeed(), main.patchSeed(), what);
        assertEquals(look.abundantGrowth(), main.abundantGrowth(), 1e-8, what);
        assertEquals(look.piebald().isPresent(), main.piebald().isPresent(), what);
        if (look.piebald().isPresent()) {
            Piebald patches = main.piebald().orElseThrow();
            assertEquals(look.piebald().get().pattern(), patches.pattern(), what);
            assertEquals(look.piebald().get().seeds(), patches.seeds(), what);
            assertEquals(look.piebald().get().coverage(), patches.coverage(), 1e-8, what);
        }
    }

    private static Palette.Layer brown(VariantLayer layer) {
        Palette palette =
                new Palette(
                        new InclusiveRange<>(20, 60),
                        new InclusiveRange<>(30, 60),
                        new InclusiveRange<>(30, 70),
                        10);
        return new Palette.Layer(layer, List.of(palette), Optional.empty());
    }

    /** The genes pass on, but each young rolls its own strength, seed and patches. */
    @Test
    void theRolledLookIsNotInTheYoungsGenome() {
        PigmentRates everyUncommon = rates(new double[] {0, 0, 1, 0, 0, 0, 0, 0}, 0, 0);
        DinoData parent = hatch(egg(), everyUncommon, 1);
        assertNotEquals(PigmentLook.NONE, parent.variation().pigmentLook());

        DinoData young = parent.toBredYoung();

        assertEquals(parent.pigment(), young.pigment());
        assertFalse(young.pigment().shown().isEmpty());
        assertEquals(PigmentLook.NONE, young.variation().pigmentLook());
    }

    // Helpers

    /** The genes that 400,000 clones of one egg rolled. */
    private static final class Count {
        private final Map<PigmentCondition, Integer> shown = zeros();
        private final Map<PigmentCondition, Integer> carried = zeros();
        private int showOne;
        private int showMore;

        private void add(PigmentGenes genes) {
            for (PigmentCondition condition : genes.shown()) {
                shown.merge(condition, 1, Integer::sum);
            }
            for (PigmentGene gene : PigmentGene.values()) {
                PigmentGenes.Copies copies = genes.copies(gene);
                if (copies.first() != copies.second()) {
                    PigmentCondition one =
                            copies.first() == PigmentCondition.NORMAL
                                    ? copies.second()
                                    : copies.first();
                    carried.merge(one, 1, Integer::sum);
                }
            }
            showOne += genes.shown().size() == 1 ? 1 : 0;
            showMore += genes.shown().size() > 1 ? 1 : 0;
        }

        private double share(int clones) {
            return clones / (double) CLONES;
        }

        private static Map<PigmentCondition, Integer> zeros() {
            Map<PigmentCondition, Integer> zeros = new EnumMap<>(PigmentCondition.class);
            for (PigmentCondition condition : PigmentCondition.values()) {
                zeros.put(condition, 0);
            }
            return zeros;
        }
    }

    private static Count count(DinoData egg, PigmentRates rates, long seed) {
        RandomSource random = RandomSource.create(seed);
        Count count = new Count();
        for (int i = 0; i < CLONES; i++) {
            count.add(genes(egg, rates, random));
        }
        return count;
    }

    private static void assertRate(double chance, int clones, String what) {
        double expected = chance * CLONES;
        assertEquals(expected, clones, expected * RATE_TOLERANCE, what);
    }

    private static Map<PigmentCondition, Double> byCondition(
            double common, double uncommon, double rare, double veryRare) {
        return Map.ofEntries(
                Map.entry(PigmentCondition.ALBINO, rare),
                Map.entry(PigmentCondition.AMELANISTIC, rare),
                Map.entry(PigmentCondition.INO, rare),
                Map.entry(PigmentCondition.HYPOMELANISTIC, common),
                Map.entry(PigmentCondition.ISABELLINE, uncommon),
                Map.entry(PigmentCondition.MELANISTIC, common),
                Map.entry(PigmentCondition.AXANTHIC, rare),
                Map.entry(PigmentCondition.XANTHIC, uncommon),
                Map.entry(PigmentCondition.CYAN, veryRare),
                Map.entry(PigmentCondition.ANERYTHRISTIC, rare),
                Map.entry(PigmentCondition.ERYTHRISTIC, common),
                Map.entry(PigmentCondition.LEUCISTIC, rare),
                Map.entry(PigmentCondition.PIEBALD, uncommon),
                Map.entry(PigmentCondition.ABUNDANT, uncommon));
    }

    private static PigmentGenes genes(DinoData egg, RandomSource random) {
        return genes(egg, PigmentRates.DEFAULTS, random);
    }

    private static PigmentGenes genes(DinoData egg, PigmentRates rates, RandomSource random) {
        return PigmentRoll.genes(egg, EditGates.DEFAULTS, rates, random);
    }

    private static PigmentGenes showing(PigmentCondition condition) {
        return PigmentGenes.NORMAL.with(condition.gene(), condition, condition);
    }

    private static DinoData hatch(DinoData egg, PigmentRates rates, long seed) {
        CloneRoll.Numbers numbers =
                new CloneRoll.Numbers(
                        EditGates.DEFAULTS,
                        RiskCoefficients.DEFAULTS,
                        ColourGates.DEFAULTS,
                        0,
                        rates);
        return CloneRoll.roll(
                egg,
                SpeciesDataCodecTest.full(),
                HatchInput.of(new UUID(0, 1), EggOrigin.LAB),
                numbers,
                type -> false,
                RandomSource.create(seed));
    }

    /** The genome that Begin prints from a drive with DNA of these biome groups. */
    private static DinoData printed(Map<BiomeGroup, Double> shares) {
        EntityType<?> base = EntityTypes.HORSE;
        DriveData drive = DriveData.EMPTY.withId(new UUID(0, 2));
        for (Map.Entry<BiomeGroup, Double> share : shares.entrySet()) {
            DNAData sample = new DNAData();
            sample.setEntityType(base);
            sample.setDnaPercentage(share.getValue());
            sample.setBiomeGroup(share.getKey());
            drive = drive.withSample(sample);
        }
        BaseSpecies species =
                new BaseSpecies(true, false, false, List.of(VariantLayer.OWN_SET), List.of());
        EditContext context =
                new EditContext(drive, GeneTable.current(), EditGates.DEFAULTS, species);
        return SequencerEditState.runStart(
                        DefaultBase.cleanGenome(base),
                        base,
                        HiddenColours.NONE,
                        context,
                        RegistryAccess.EMPTY)
                .genome();
    }

    /** The default rates with another share of clones that show two conditions or more. */
    private static PigmentRates withCombo(double combo) {
        return rates(
                new double[] {0.01, 0.125, 0.003_03, 0.05, 0.001_25, 0.025, 0.001, 0.01},
                combo,
                0.05);
    }

    /**
     * The default rates with other chances.
     *
     * @param tiers the chance to show and the chance to carry, of each tier from common to very
     *     rare
     * @param combo the share of clones that show two conditions or more
     * @param donor what a full share of each donor adds
     */
    static PigmentRates rates(double[] tiers, double combo, double donor) {
        return new PigmentRates(
                tiers[0], tiers[1], tiers[2], tiers[3], tiers[4], tiers[5], tiers[6], tiers[7], 0.5,
                combo, 0.6, 1, 0.2, 1, 0.02, 10, 2, 10, 40, 0.333, 0.002, 0.2, donor, donor, donor,
                donor, donor);
    }

    /** The default editing values with another albino chance of a full rabbit share. */
    static EditGates gates(double rabbitAlbinoChance) {
        EditGates gates = EditGates.DEFAULTS;
        return new EditGates(
                gates.cloneThreshold(),
                gates.editThreshold(),
                gates.genderSureThreshold(),
                gates.genderRandomChance(),
                gates.donorSlotThresholds(),
                gates.donorMaxShare(),
                gates.attackDefenseThreshold(),
                gates.clonesPerEditSlot(),
                gates.startingEditSlots(),
                gates.specialSlotThresholds(),
                gates.variationPercent(),
                gates.sliderRangeAtEditThreshold(),
                gates.sliderRangeAtFull(),
                gates.previewCensorBelow(),
                gates.hornListThreshold(),
                gates.randomGeneRange(),
                rabbitAlbinoChance);
    }

    private static DinoData egg() {
        return DefaultBase.cleanGenome(EntityTypes.PIG);
    }
}
