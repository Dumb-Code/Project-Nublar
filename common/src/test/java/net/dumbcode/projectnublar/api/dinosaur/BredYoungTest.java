package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.CloneVariation.RolledHorns;
import net.dumbcode.projectnublar.config.ColourGates;
import net.dumbcode.projectnublar.config.EditGates;
import net.dumbcode.projectnublar.config.RiskCoefficients;
import net.minecraft.resources.Identifier;
import net.minecraft.util.InclusiveRange;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.levelgen.PositionalRandomFactory;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * {@link CloneRoll#bredYoung}: the genome of a young that two animals breed. The species of these
 * tests has two skin sets with one model. The Nublar male has blue, and the Sorna male has head
 * quills, a part that a young inherits on its own. No female has either.
 */
class BredYoungTest {
    private static final UUID BABY = UUID.fromString("00000000-0000-0000-0000-000000000007");
    private static final String SORNA = "sorna";
    private static final int YOUNG = 300;

    private static final VariantLayer BLUE = VariantLayer.ownSet("blue");
    private static final VariantLayer QUILLS = new VariantLayer(SORNA, "quills");

    /** Each lab clone shows two conditions or more, so a roll that a nest young made would show. */
    private static final CloneRoll.Numbers NUMBERS =
            new CloneRoll.Numbers(
                    EditGates.DEFAULTS,
                    RiskCoefficients.DEFAULTS,
                    ColourGates.DEFAULTS,
                    1,
                    PigmentRollTest.rates(new double[] {0.5, 0.5, 1, 0, 0, 0, 0, 0}, 1, 1));

    private static final CloneRoll.Rules RULES =
            new CloneRoll.Rules(BredYoungTest::rows, NUMBERS, type -> false);

    private static SpeciesData twoSets;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
        twoSets = species();
    }

    // The pigment genes

    @Test
    void aYoungHasOneCopyOfEachGeneFromEachParent() {
        PigmentGenes ofMother =
                PigmentGenes.NORMAL
                        .with(
                                PigmentGene.DARK,
                                PigmentCondition.ALBINO,
                                PigmentCondition.MELANISTIC)
                        .with(PigmentGene.YELLOW, PigmentCondition.AXANTHIC, PigmentCondition.CYAN)
                        .with(
                                PigmentGene.RED,
                                PigmentCondition.ERYTHRISTIC,
                                PigmentCondition.ERYTHRISTIC)
                        .with(
                                PigmentGene.CELLS,
                                PigmentCondition.LEUCISTIC,
                                PigmentCondition.NORMAL);
        PigmentGenes ofFather =
                PigmentGenes.NORMAL
                        .with(PigmentGene.DARK, PigmentCondition.INO, PigmentCondition.ISABELLINE)
                        .with(PigmentGene.YELLOW, PigmentCondition.NORMAL, PigmentCondition.XANTHIC)
                        .with(
                                PigmentGene.RED,
                                PigmentCondition.ANERYTHRISTIC,
                                PigmentCondition.NORMAL)
                        .with(
                                PigmentGene.CELLS,
                                PigmentCondition.PIEBALD,
                                PigmentCondition.ABUNDANT);
        DinoData mother = parent("", Gender.FEMALE).withPigment(ofMother);
        DinoData father = parent("", Gender.MALE).withPigment(ofFather);
        Map<PigmentGene, Set<PigmentCondition>> first = new EnumMap<>(PigmentGene.class);
        Map<PigmentGene, Set<PigmentCondition>> second = new EnumMap<>(PigmentGene.class);

        for (int seed = 0; seed < YOUNG; seed++) {
            PigmentGenes young = breed(mother, father, seed).pigment();
            for (PigmentGene gene : PigmentGene.values()) {
                PigmentGenes.Copies copies = young.copies(gene);
                first.computeIfAbsent(gene, _ -> EnumSet.noneOf(PigmentCondition.class))
                        .add(copies.first());
                second.computeIfAbsent(gene, _ -> EnumSet.noneOf(PigmentCondition.class))
                        .add(copies.second());
            }
        }

        // Over many young both copies of a parent come, and never one of the other parent.
        for (PigmentGene gene : PigmentGene.values()) {
            assertEquals(bothOf(ofMother, gene), first.get(gene), "from the mother: " + gene);
            assertEquals(bothOf(ofFather, gene), second.get(gene), "from the father: " + gene);
        }
    }

    private static Set<PigmentCondition> bothOf(PigmentGenes genes, PigmentGene gene) {
        return EnumSet.of(genes.copies(gene).first(), genes.copies(gene).second());
    }

    /**
     * Neither the chances of a lab clone nor a donor or the fossils of the mother reach a young.
     */
    @Test
    void aNestYoungRollsNoNewGeneAndNoPull() {
        PigmentPull full = new PigmentPull(1, 1, 1, 1, 1);
        DinoData mother = parent("", Gender.FEMALE).withPigmentPull(full);
        mother.addEntity(new DinoData.EntityInfo(EntityTypes.RABBIT, null), 50);
        DinoData father = parent(SORNA, Gender.MALE).withPigmentPull(full);
        DinoData clone =
                CloneRoll.roll(
                        mother.withVariation(CloneVariation.EMPTY),
                        twoSets,
                        HatchInput.of(BABY, EggOrigin.LAB),
                        NUMBERS,
                        type -> false,
                        RandomSource.create(1));
        assertTrue(clone.pigment().shown().size() >= 2, "a lab clone of the mother's genome");

        for (int seed = 0; seed < YOUNG; seed++) {
            DinoData young = breed(mother, father, seed);
            assertEquals(PigmentGenes.NORMAL, young.pigment(), "seed " + seed);
            assertEquals(PigmentPull.NONE, young.pigmentPull(), "seed " + seed);
        }
    }

    // The look

    /** Each layer that the young draws has a natural colour, also one of the other set. */
    @Test
    void aYoungOfTwoSetsHasAMixedLook() {
        DinoData mother = parent("", Gender.FEMALE);
        DinoData father = parent(SORNA, Gender.MALE);
        int mixed = 0;
        for (int seed = 0; seed < YOUNG; seed++) {
            DinoData young = breed(mother, father, seed);
            List<VariantLayer> drawn = drawn(young);
            assertTrue(
                    young.variation().layerColours().keySet().containsAll(drawn),
                    "seed " + seed + ": no colour for a layer of " + drawn);
            Set<String> sets = new HashSet<>();
            drawn.forEach(layer -> sets.add(layer.variant()));
            if (sets.size() == 2) {
                mixed++;
                assertTrue(young.lookChoices().phenotype().layers().isPresent(), "seed " + seed);
            }
        }
        // The base, the belly and the pattern come from one parent in fewer than half of them.
        assertTrue(mixed > YOUNG / 2, mixed + " young have layers of both sets");
    }

    /** Also the size is that of the set, and the horn pick of the mother stays. */
    @Test
    void aYoungOfTwoParentsOfOneSetHasThatSet() {
        LookChoices picks =
                new LookChoices(pick(SORNA), Optional.of("horn2"), Optional.of("grey"), List.of());
        DinoData mother = parent("", Gender.FEMALE).withLookChoices(picks);
        DinoData father = parent(SORNA, Gender.MALE);
        for (int seed = 0; seed < YOUNG; seed++) {
            DinoData young = breed(mother, father, seed);
            assertEquals(picks, young.lookChoices(), "seed " + seed);
            // Sorna animals are 4.9 to 5.05 blocks tall on a base of 5.
            double size = young.variation().sizeFactor();
            assertTrue(size >= 0.98 && size <= 1.01, "seed " + seed + ": size " + size);
        }
    }

    // The sex

    /**
     * The young is what these steps give from one seed, with not one draw more or less: its sex,
     * its look for that sex, one copy of each gene from each parent, and a hatch that knows the
     * sex.
     */
    @Test
    void theSexOfAYoungIsRolledOnceAndBeforeItsLook() {
        SpeciesData plain =
                twoSets.withLook(
                        new SpeciesData.Look(
                                Optional.empty(), twoSets.look().variants(), List.of()));
        DinoData mother =
                parent("", Gender.FEMALE)
                        .withGenderChoice(GenderChoice.FEMALE, true)
                        .withPigment(
                                PigmentGenes.NORMAL.with(
                                        PigmentGene.DARK,
                                        PigmentCondition.ALBINO,
                                        PigmentCondition.NORMAL));
        DinoData father = parent(SORNA, Gender.MALE);
        Set<Gender> sexes = EnumSet.noneOf(Gender.class);
        for (int seed = 0; seed < 50; seed++) {
            var random = new CountingRandom(seed);
            DinoData young = CloneRoll.bredYoung(mother, father, plain, BABY, RULES, random);

            var steps = new CountingRandom(seed);
            steps.nextDouble();
            Gender sex = steps.nextBoolean() ? Gender.MALE : Gender.FEMALE;
            Phenotype look =
                    MixedLook.ofParents(
                            BredYoungTest::rows, SkinSets.of(plain), mother, father, sex, steps);
            PigmentGenes genes = PigmentGenes.ofParents(mother.pigment(), father.pigment(), steps);
            int beforeTheHatch = steps.draws;
            DinoData hatched =
                    CloneRoll.roll(
                            young.withVariation(CloneVariation.EMPTY),
                            plain,
                            new HatchInput(BABY, EggOrigin.NEST, mother, father, sex),
                            NUMBERS,
                            type -> false,
                            steps);

            assertEquals(sex, young.gender(), "seed " + seed);
            assertEquals(look, young.lookChoices().phenotype(), "seed " + seed);
            assertEquals(genes, young.pigment(), "seed " + seed);
            assertEquals(hatched, young, "seed " + seed);
            assertEquals(steps.draws, random.draws, "the draws of seed " + seed);
            // A hatch with no sex known takes the two draws of a sex more.
            var unknown = new CountingRandom(seed);
            CloneRoll.roll(
                    young.withVariation(CloneVariation.EMPTY),
                    plain,
                    HatchInput.of(BABY, EggOrigin.NEST),
                    NUMBERS,
                    type -> false,
                    unknown);
            assertEquals(unknown.draws - 2, steps.draws - beforeTheHatch, "seed " + seed);

            assertEquals(GenderChoice.RANDOM, young.genderChoice());
            assertFalse(young.genderSure());
            sexes.add(sex);
        }
        assertEquals(EnumSet.allOf(Gender.class), sexes);
    }

    @Test
    void fromOnePairAFemaleYoungHasNoMaleRowAndAMaleYoungHasWhatItInherited() {
        DinoData mother = parent("", Gender.FEMALE);
        DinoData father = parent(SORNA, Gender.MALE);
        Set<List<Boolean>> males = new HashSet<>();
        int females = 0;
        for (int seed = 0; seed < YOUNG; seed++) {
            DinoData young = breed(mother, father, seed);
            List<VariantLayer> drawn = drawn(young);
            if (young.gender() == Gender.FEMALE) {
                females++;
                assertFalse(drawn.contains(BLUE), "blue on the female of seed " + seed);
                assertFalse(drawn.contains(QUILLS), "quills on the female of seed " + seed);
                continue;
            }
            // Blue goes with the pattern of the mother's set, the quills are the father's.
            assertEquals(
                    drawn.contains(VariantLayer.ownSet("back")),
                    drawn.contains(BLUE),
                    "seed " + seed + ": " + drawn);
            males.add(List.of(drawn.contains(BLUE), drawn.contains(QUILLS)));
        }
        assertEquals(YOUNG / 2.0, females, 40, "the females of " + YOUNG);
        assertEquals(4, males.size(), "blue and quills of the males: " + males);
    }

    // The game's own rules

    /** A young of two shipped Triceratops has the horns of its id, no tips, and natural colours. */
    @Test
    void theYoungOfAShippedSpeciesHatchesWithItsOwnValues() {
        SpeciesData triceratops = SpeciesDataCodecTest.shipped("triceratops");
        DinoData mother = parent("", Gender.FEMALE);
        DinoData father = parent("", Gender.MALE);
        DinoData before = mother.copy();

        DinoData first =
                CloneRoll.bredYoung(mother, father, triceratops, BABY, RandomSource.create(1));
        DinoData second =
                CloneRoll.bredYoung(mother, father, triceratops, BABY, RandomSource.create(2));

        CloneVariation rolled = first.variation();
        assertEquals(Optional.of(new RolledHorns("horn4", "grey")), rolled.horns());
        assertFalse(rolled.yellowTips());
        assertFalse(rolled.layerColours().isEmpty());
        assertTrue(rolled.pigmentLook().main().strength() >= 0.6);
        assertNotEquals(rolled, second.variation());
        assertEquals(before, mother, "the mother's genome");
    }

    // Helpers

    private static DinoData breed(DinoData mother, DinoData father, long seed) {
        return CloneRoll.bredYoung(
                mother, father, twoSets, BABY, RULES, RandomSource.create(seed * 7_919));
    }

    /** The belly and the pattern layers that an animal draws, from the bottom to the top. */
    private static List<VariantLayer> drawn(DinoData animal) {
        Phenotype look = animal.lookChoices().phenotype();
        return look.layers()
                .map(LayerPicks::order)
                .orElseGet(() ->
                        LookRows.defaultOrder(
                                BredYoungTest::rows,
                                SkinSets.of(twoSets),
                                look.modelVariant(),
                                animal.gender()));
    }

    private static Phenotype pick(String set) {
        return new Phenotype(Optional.of(set), Optional.empty(), Optional.empty());
    }

    /** A hatched animal of a whole skin set; a pig stands in for the mod's dinosaurs. */
    private static DinoData parent(String set, Gender sex) {
        CloneVariation rolled =
                new CloneVariation(
                        Map.of(), 1, Optional.of(sex), RiskBehaviour.NONE, Map.of(), Map.of());
        return DefaultBase.cleanGenome(EntityTypes.PIG)
                .withLookChoices(
                        new LookChoices(pick(set), Optional.empty(), Optional.empty(), List.of()))
                .withVariation(rolled);
    }

    private static List<SpeciesLayers.Layer> rows(
            SkinSet set, @Nullable Identifier model, Gender sex) {
        List<SpeciesLayers.Layer> rows = new ArrayList<>();
        rows.add(LookRowsTest.row("base"));
        rows.add(LookRowsTest.row("belly"));
        rows.add(LookRowsTest.row(set.id().equals(SORNA) ? "stripes" : "back"));
        rows.add(LookRowsTest.row("eyes"));
        if (sex == Gender.MALE && set.id().equals(SORNA)) {
            rows.add(
                    new SpeciesLayers.Layer(
                            "quills",
                            SpeciesLayers.Kind.PATTERN,
                            1,
                            null,
                            false,
                            "quills",
                            List.of()));
        } else if (sex == Gender.MALE) {
            rows.add(LookRowsTest.row("blue"));
        }
        return rows;
    }

    /** The test species: a palette for each layer, and a Sorna set with a height of its own. */
    private static SpeciesData species() {
        SkinProfile.GrowthValues heights =
                new SkinProfile.GrowthValues(Optional.of(5.0), Optional.of(4.9), Optional.of(5.05));
        SpeciesData.Variant sorna =
                new SpeciesData.Variant(SORNA, "forest", SORNA)
                        .withOverrides(
                                new SkinProfile.Overrides(
                                        heights,
                                        SkinProfile.MovementValues.NONE,
                                        SkinProfile.BodyValues.NONE));
        List<Palette.Layer> palettes = new ArrayList<>();
        int hue = 0;
        for (String set : List.of("", SORNA)) {
            for (String layer : List.of("base", "belly", "back", "stripes", "blue", "quills")) {
                Palette palette =
                        new Palette(
                                new InclusiveRange<>(hue, hue + 20),
                                new InclusiveRange<>(30, 70),
                                new InclusiveRange<>(20, 70),
                                10);
                palettes.add(
                        new Palette.Layer(
                                new VariantLayer(set, layer), List.of(palette), Optional.empty()));
                hue += 25;
            }
        }
        return SpeciesDataCodecTest.full()
                .withLook(new SpeciesData.Look(Optional.empty(), List.of(sorna), palettes));
    }

    /** A random of one seed that counts its draws. */
    private static final class CountingRandom implements RandomSource {
        private final RandomSource source;
        private int draws;

        private CountingRandom(long seed) {
            this.source = RandomSource.create(seed);
        }

        @Override
        public RandomSource fork() {
            throw new UnsupportedOperationException("a hatch makes no second random");
        }

        @Override
        public PositionalRandomFactory forkPositional() {
            throw new UnsupportedOperationException("a hatch makes no second random");
        }

        @Override
        public void setSeed(long seed) {
            throw new UnsupportedOperationException("a hatch never sets the seed");
        }

        @Override
        public int nextInt() {
            draws++;
            return source.nextInt();
        }

        @Override
        public int nextInt(int bound) {
            draws++;
            return source.nextInt(bound);
        }

        @Override
        public long nextLong() {
            draws++;
            return source.nextLong();
        }

        @Override
        public boolean nextBoolean() {
            draws++;
            return source.nextBoolean();
        }

        @Override
        public float nextFloat() {
            draws++;
            return source.nextFloat();
        }

        @Override
        public double nextDouble() {
            draws++;
            return source.nextDouble();
        }

        @Override
        public double nextGaussian() {
            draws++;
            return source.nextGaussian();
        }
    }
}
