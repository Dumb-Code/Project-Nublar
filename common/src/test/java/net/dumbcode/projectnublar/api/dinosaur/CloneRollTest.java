package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.gene.GeneData;
import net.dumbcode.projectnublar.api.gene.GeneKind;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.config.ColourGates;
import net.dumbcode.projectnublar.config.EditGates;
import net.dumbcode.projectnublar.config.RiskCoefficients;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.minecraft.util.ARGB;
import net.minecraft.util.InclusiveRange;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * {@link CloneRoll}: the hatch roll that makes each clone of one genome differ: the stat and size
 * factors, the gender, the morph, the layer colours, the risk behaviour and a random-gene donor's
 * percents. The roll never changes the egg's genome.
 */
class CloneRollTest {
    private static final int ROLLS = 1000;

    /** Enough rolls for a 20 % chance to land near 2,000. */
    private static final int MANY_ROLLS = 10_000;

    private static final VariantLayer BASE = VariantLayer.ownSet("base");
    private static final VariantLayer BODY = VariantLayer.ownSet("body");
    private static final VariantLayer OUTLINE = VariantLayer.ownSet("outline");
    private static final VariantLayer BELLY = VariantLayer.ownSet("belly");

    /** HSL read back from an 8-bit colour: hue in degrees, saturation and lightness in percent. */
    private static final double HUE_TOLERANCE = 2;

    private static final double SATURATION_TOLERANCE = 2;
    private static final double LIGHTNESS_TOLERANCE = 1;

    /** Four palettes a quarter turn of hue apart: a rolled hue tells which one was picked. */
    private static final int FOUR = 4;

    private static final int QUARTER_TURN = 90;

    /** How far a pair count may stray from its expected count, as a share of it (5 sigma). */
    private static final double PAIR_TOLERANCE = 0.2;

    /** How far the males of {@link #MANY_ROLLS} coin rolls may stray from half: 5 sigma of 50. */
    private static final double EVEN_ODDS_TOLERANCE = 250;

    /** A wide, mid-grey palette: enough colour that 8 bits read its hue back closely. */
    private static final Palette WIDE = palette(20, 40, 40, 60, 40, 60, 10);

    private static final Genes.Gene SIZE = gene("size");
    private static final Genes.Gene GENDER = gene("gender");
    private static final Genes.Gene SPEED = gene("speed");

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    // Colours

    @Test
    void oneThousandNaturalRollsStayInsideThePaletteRanges() {
        Palette narrow = palette(200, 220, 30, 45, 35, 50, 10);
        SpeciesData species = species(layer(BODY, WIDE, narrow));
        RandomSource random = RandomSource.create(1);

        for (int i = 0; i < ROLLS; i++) {
            LayerColour colour = CloneRoll.rollNatural(species, Gender.FEMALE, random).get(BODY);
            double[] hsl = hslOf(colour.rgb());
            assertTrue(
                    isInside(hsl, WIDE) || isInside(hsl, narrow),
                    "roll " + i + " gave HSL " + hsl[0] + ", " + hsl[1] + ", " + hsl[2]);
        }
    }

    @Test
    void aPaletteWithWeightZeroIsNeverPicked() {
        Palette never = palette(200, 220, 40, 60, 40, 60, 0);
        SpeciesData species = species(layer(BODY, never, WIDE));
        RandomSource random = RandomSource.create(2);

        for (int i = 0; i < ROLLS; i++) {
            LayerColour colour = CloneRoll.rollNatural(species, Gender.FEMALE, random).get(BODY);
            double[] hsl = hslOf(colour.rgb());
            assertTrue(isInside(hsl, WIDE), "the weight 0 palette was picked: hue " + hsl[0]);
        }
    }

    @Test
    void eachSexRollsOnlyItsOwnPalettesOfALayer() {
        Palette male = palette(80, 85, 28, 30, 33, 35, 10);
        Palette female = palette(30, 35, 27, 28, 38, 40, 10);
        SpeciesData species =
                species(sexLayer(BODY, Gender.MALE, male), sexLayer(BODY, Gender.FEMALE, female));
        RandomSource random = RandomSource.create(6);

        for (int i = 0; i < ROLLS; i++) {
            double[] maleHsl =
                    hslOf(CloneRoll.rollNatural(species, Gender.MALE, random).get(BODY).rgb());
            double[] femaleHsl =
                    hslOf(CloneRoll.rollNatural(species, Gender.FEMALE, random).get(BODY).rgb());
            assertTrue(isInside(maleHsl, male), "a male rolled hue " + maleHsl[0]);
            assertTrue(isInside(femaleHsl, female), "a female rolled hue " + femaleHsl[0]);
        }
    }

    @Test
    void eachLayerOfOneRollPicksItsPaletteApartFromTheOtherLayers() {
        List<Palette> four = new ArrayList<>();
        for (int i = 0; i < FOUR; i++) {
            four.add(palette(i * QUARTER_TURN, i * QUARTER_TURN + 10, 40, 60, 40, 60, 10));
        }
        SpeciesData species =
                species(
                        new Palette.Layer(BODY, four, Optional.empty()),
                        new Palette.Layer(BELLY, four, Optional.empty()));
        RandomSource random = RandomSource.create(8);
        int[][] pairs = new int[FOUR][FOUR];

        for (int i = 0; i < MANY_ROLLS; i++) {
            Map<VariantLayer, LayerColour> colours =
                    CloneRoll.rollNatural(species, Gender.FEMALE, random);
            pairs[quarterOf(colours.get(BODY))][quarterOf(colours.get(BELLY))]++;
        }

        // Picks of their own put each of the 16 (body, belly) pairs near 1/16 of the rolls; a
        // shared pick would fill only the 4 pairs of one palette index.
        double expected = (double) MANY_ROLLS / (FOUR * FOUR);
        for (int body = 0; body < FOUR; body++) {
            for (int belly = 0; belly < FOUR; belly++) {
                assertEquals(
                        expected,
                        pairs[body][belly],
                        PAIR_TOLERANCE * expected,
                        "body palette " + body + " with belly palette " + belly);
            }
        }
    }

    @Test
    void theSpeciesColourRangeScalesTheRoll() {
        // WIDE has its centre at hue 30, saturation 50 and lightness 50.
        SpeciesData asRolled = species(1, layer(BODY, WIDE));
        SpeciesData doubled = species(2, layer(BODY, WIDE));
        SpeciesData centred = species(0, layer(BODY, WIDE));

        for (int seed = 0; seed < ROLLS; seed++) {
            double[] one = hslOf(naturalBody(asRolled, seed).rgb());
            double[] two = hslOf(naturalBody(doubled, seed).rgb());
            assertEquals(2 * (one[0] - 30), two[0] - 30, 3 * HUE_TOLERANCE, "hue, seed " + seed);
            assertEquals(
                    2 * (one[1] - 50),
                    two[1] - 50,
                    3 * SATURATION_TOLERANCE,
                    "saturation, seed " + seed);
            assertEquals(
                    2 * (one[2] - 50),
                    two[2] - 50,
                    3 * LIGHTNESS_TOLERANCE,
                    "lightness, seed " + seed);
            assertHsl(naturalBody(centred, seed), 30, 50, 50);
        }

        DinoData hatched = rollWithoutMorph(egg(), centred, 9);
        assertHsl(hatched.variation().layerColours().get(BODY), 30, 50, 50);
    }

    private static LayerColour naturalBody(SpeciesData species, long seed) {
        return CloneRoll.rollNatural(species, Gender.FEMALE, RandomSource.create(seed)).get(BODY);
    }

    @Test
    void theHatchRollsThePalettesOfTheRolledGender() {
        Palette male = palette(80, 85, 28, 30, 33, 35, 10);
        Palette female = palette(30, 35, 27, 28, 38, 40, 10);
        SpeciesData species =
                species(sexLayer(BODY, Gender.MALE, male), sexLayer(BODY, Gender.FEMALE, female));
        RandomSource random = RandomSource.create(7);

        for (int i = 0; i < ROLLS; i++) {
            DinoData hatched = rollWithoutMorph(egg(), species, random);
            Palette expected =
                    hatched.variation().gender().orElseThrow() == Gender.MALE ? male : female;
            double[] hsl = hslOf(hatched.variation().layerColours().get(BODY).rgb());
            assertTrue(isInside(hsl, expected), "roll " + i + " gave hue " + hsl[0]);
        }
    }

    @Test
    void aMorphReplacesThePaletteResult() {
        SpeciesData species = species(layer(BODY, WIDE), layer(BELLY, WIDE));
        LayerColour picked = LayerColour.of(0x336699);
        DinoData egg = egg().withLayerColours(Map.of(BELLY, picked));
        EditGates alwaysMorph = gates(EditGates.DEFAULTS.variationPercent(), 1.0);
        RandomSource random = RandomSource.create(3);

        for (int i = 0; i < ROLLS; i++) {
            DinoData hatched = roll(egg, species, alwaysMorph, RiskCoefficients.DEFAULTS, random);
            assertNotEquals(Morph.NONE, hatched.variation().morph());
            assertEquals(Map.of(), hatched.variation().layerColours(), "a morph rolled colours");
            assertTrue(hatched.colourOf("body").isUnset(), "a morph rolled a palette colour");
            assertEquals(picked, hatched.colourOf("belly"), "a morph lost the player's colour");
        }
    }

    @Test
    void oneThousandRandomRollsNeverGiveNeon() {
        RandomSource random = RandomSource.create(4);
        for (int i = 0; i < ROLLS; i++) {
            Map<VariantLayer, LayerColour> colours =
                    CloneRoll.rollRandom(List.of(BODY, BELLY), random);
            assertEquals(Set.of(BODY, BELLY), colours.keySet());
            for (LayerColour colour : colours.values()) {
                double[] hsl = hslOf(colour.rgb());
                assertTrue(
                        hsl[1] <= 35 + SATURATION_TOLERANCE
                                && hsl[1] >= 20 - SATURATION_TOLERANCE
                                && hsl[2] <= 38 + LIGHTNESS_TOLERANCE
                                && hsl[2] >= 26 - LIGHTNESS_TOLERANCE,
                        "roll " + i + " gave saturation " + hsl[1] + ", lightness " + hsl[2]);
            }
        }
    }

    @Test
    void anOutlineLayerFollowsItsSourceLayerByItsOffset() {
        Palette fixed = palette(100, 100, 50, 50, 40, 40, 10);
        Palette.Layer outline =
                new Palette.Layer(
                        OUTLINE, List.of(), Optional.of(new Palette.Offset("body", 20, -10, -8)));
        SpeciesData species = species(layer(BODY, fixed), outline);

        Map<VariantLayer, LayerColour> colours =
                CloneRoll.rollNatural(species, Gender.FEMALE, RandomSource.create(5));

        assertHsl(colours.get(BODY), 100, 50, 40);
        assertHsl(colours.get(OUTLINE), 120, 40, 32);

        // A source that the player coloured: the outline follows the player's colour.
        LayerColour picked = LayerColour.of(rgbOf(300, 60, 50));
        DinoData hatched =
                rollWithoutMorph(egg().withLayerColours(Map.of(BODY, picked)), species, 6);
        assertEquals(picked, hatched.colourOf("body"));
        assertHsl(hatched.colourOf("outline"), 320, 50, 42);
    }

    @Test
    void aLayerThatThePlayerColouredKeepsItsColour() {
        SpeciesData species = species(layer(BODY, WIDE), layer(BELLY, WIDE));
        LayerColour picked = new LayerColour(0x112233, 80, 90, 70);
        DinoData egg = egg().withLayerColours(Map.of(BELLY, picked));
        RandomSource random = RandomSource.create(7);

        for (int i = 0; i < ROLLS; i++) {
            DinoData hatched = rollWithoutMorph(egg, species, random);
            assertEquals(Map.of(BELLY, picked), hatched.layerColours(), "the player's colours");
            assertEquals(Set.of(BODY), hatched.variation().layerColours().keySet());
            assertEquals(picked, hatched.colourOf("belly"));
            assertFalse(hatched.colourOf("body").isUnset(), "the body got no natural colour");
        }
    }

    @Test
    void aLayerWithNoPaletteStaysUnset() {
        SpeciesData species = species(layer(BODY, WIDE));

        DinoData hatched = rollWithoutMorph(egg(), species, 8);

        assertFalse(hatched.colourOf("body").isUnset());
        assertTrue(hatched.colourOf("belly").isUnset(), "a layer with no palette got a colour");
        assertEquals(Set.of(BODY), hatched.variation().layerColours().keySet());
        assertEquals(Map.of(), roll(egg(), SpeciesData.FALLBACK, 9).variation().layerColours());
    }

    // The donor tint (D878)

    /**
     * Half a bee: the first listed layer, the base, shifts to the bee's first swatch and the body
     * to its second, each one time. The outline follows the shifted body and is not shifted again.
     * The belly has the player's colour, bit for bit.
     */
    @Test
    void aRolledColourIsShiftedOneTime() {
        Palette.Offset offset = new Palette.Offset("body", 20, -10, -8);
        SpeciesData species =
                species(
                        layer(BODY, WIDE),
                        layer(BASE, WIDE),
                        layer(BELLY, WIDE),
                        new Palette.Layer(OUTLINE, List.of(), Optional.of(offset)));
        LayerColour picked = new LayerColour(0x112233, 80, 90, 70);
        DinoData plain = egg().withLayerColours(Map.of(BELLY, picked));
        DinoData tinted = plain.copy();
        tinted.setBasePercentage(50);
        tinted.addEntity(new DinoData.EntityInfo(EntityTypes.BEE, null), 50);
        int first = 0xE6C15E;
        int second = 0x5A3023;
        Map<EntityType<?>, GeneData> loadedBefore = GeneTable.loaded().animals();
        GeneTable.publishLoaded(
                Map.of(
                        EntityTypes.BEE,
                        new GeneData(Map.of(), Map.of("base", List.of(first, second)))));
        try {
            DinoData rolled = rollWithNoRisk(plain, species);
            DinoData hatched = rollWithNoRisk(tinted, species);

            LayerColour base =
                    DonorTint.shifted(rolled.colourOf("base"), new DonorTint.Tint(first, 0.6));
            LayerColour body =
                    DonorTint.shifted(rolled.colourOf("body"), new DonorTint.Tint(second, 0.6));
            assertEquals(
                    Map.of(BASE, base, BODY, body, OUTLINE, offset.apply(body)),
                    hatched.variation().layerColours());
            assertEquals(Map.of(BELLY, picked), hatched.layerColours());
            assertEquals(picked, hatched.colourOf("belly"));
        } finally {
            GeneTable.publishLoaded(loadedBefore);
        }
    }

    /** One seed with no morph and no risk behaviour, so the mix changes no random draw. */
    private static DinoData rollWithNoRisk(DinoData genome, SpeciesData species) {
        EditGates noMorph = gates(EditGates.DEFAULTS.variationPercent(), 0);
        return roll(genome, species, noMorph, abnormal(0, 0), RandomSource.create(22));
    }

    /**
     * The player takes a Natural roll as an edit, and an edit is never shifted: it is the colour of
     * the palette, while a clone of half a wolf gets that colour shifted.
     */
    @Test
    void theNaturalButtonIsNotShifted() {
        SpeciesData species = species(layer(BASE, palette(30, 30, 50, 50, 40, 40, 10)));
        DinoData wolfMix = egg();
        wolfMix.setBasePercentage(50);
        wolfMix.addEntity(new DinoData.EntityInfo(EntityTypes.WOLF, null), 50);
        Map<EntityType<?>, GeneData> loadedBefore = GeneTable.loaded().animals();
        GeneTable.publishLoaded(
                Map.of(
                        EntityTypes.WOLF,
                        new GeneData(Map.of(), Map.of("base", List.of(0xB2B2B2)))));
        try {
            LayerColour natural =
                    CloneRoll.rollNatural(species, Gender.FEMALE, RandomSource.create(23))
                            .get(BASE);

            assertHsl(natural, 30, 50, 40);
            assertEquals(
                    DonorTint.shifted(natural, new DonorTint.Tint(0xB2B2B2, 0.6)),
                    rollWithNoRisk(wolfMix, species).colourOf("base"));
        } finally {
            GeneTable.publishLoaded(loadedBefore);
        }
    }

    /**
     * The rolled colours sit apart from the player's: a hatch whose player coloured nothing keeps
     * the egg's edit count, so the roll adds no trade-off.
     */
    @Test
    void aHatchWithNoPlayerColourKeepsTheEggsEditCountAndTradeOff() {
        SpeciesData species = species(layer(BODY, WIDE));
        DinoData egg = egg();
        egg.setGeneValue(SPEED, 20);
        egg.addEntity(new DinoData.EntityInfo(EntityTypes.COW, null), 25);

        DinoData hatched = rollWithoutMorph(egg, species, 21);

        assertFalse(hatched.colourOf("body").isUnset(), "the body got no natural colour");
        assertEquals(egg.editCount(), hatched.editCount(), "the edit count");
        assertEquals(
                GenomeRisk.evaluate(egg, RiskCoefficients.DEFAULTS).tradeOffStrength(),
                GenomeRisk.evaluate(hatched, RiskCoefficients.DEFAULTS).tradeOffStrength(),
                1.0E-9,
                "the trade-off strength");
    }

    // Stats, size and gender

    @Test
    void everyStatFactorStaysInsideTheVariationPercent() {
        assertFactorsInside(EditGates.DEFAULTS, 0.08);
        assertFactorsInside(gates(20, EditGates.DEFAULTS.morphChance()), 0.20);
    }

    private static void assertFactorsInside(EditGates gates, double variation) {
        RandomSource random = RandomSource.create(10);
        double furthest = 0;
        for (int i = 0; i < ROLLS; i++) {
            CloneVariation rolled =
                    roll(egg(), SpeciesData.FALLBACK, gates, RiskCoefficients.DEFAULTS, random)
                            .variation();
            for (Genes.Gene gene : numberGenesButSize()) {
                double factor = rolled.statFactors().get(gene);
                assertTrue(
                        factor >= 1 - variation && factor <= 1 + variation,
                        gene.name() + " factor " + factor + " is outside ±" + variation);
                furthest = Math.max(furthest, Math.abs(factor - 1));
            }
            assertFalse(rolled.statFactors().containsKey(SIZE), "size has its own factor");
        }
        assertTrue(furthest > variation * 0.9, "the rolls never came near ±" + variation);
    }

    /** Decision 24: a factor inside the variation percent, times the rolled gender's weight. */
    @Test
    void theSizeFactorFollowsTheVariationAndTheGenderWeight() {
        SpeciesData weighted = species(); // male 1.0, female 1.1
        RandomSource random = RandomSource.create(11);
        for (int i = 0; i < ROLLS; i++) {
            double female =
                    roll(egg().withGenderChoice(GenderChoice.FEMALE, true), weighted, random)
                            .variation()
                            .sizeFactor();
            assertTrue(female >= 0.92 * 1.1 && female <= 1.08 * 1.1, "female size " + female);
            double male =
                    roll(egg().withGenderChoice(GenderChoice.MALE, true), weighted, random)
                            .variation()
                            .sizeFactor();
            assertTrue(male >= 0.92 && male <= 1.08, "male size " + male);
            double plain = roll(egg(), SpeciesData.FALLBACK, random).variation().sizeFactor();
            assertTrue(plain >= 0.92 && plain <= 1.08, "size with no weights " + plain);
        }
    }

    @Test
    void aSureGenderChoiceHatchesThatGender() {
        RandomSource random = RandomSource.create(12);
        for (int i = 0; i < ROLLS; i++) {
            DinoData hatched =
                    roll(egg().withGenderChoice(GenderChoice.FEMALE, true), species(), random);
            assertEquals(Optional.of(Gender.FEMALE), hatched.variation().gender());
            assertEquals(Gender.FEMALE, hatched.gender());
        }
    }

    /**
     * Two edits fill the slots of a drive at 80 % DNA, so a Male beside them is stored as not sure
     * and hatches so: 30 % of the eggs flip a coin, and half of those are female. Three clones open
     * a third slot, and nothing changes until the player clicks for it (D906): then the stored Male
     * is sure and every egg is male (D576, F1.4d).
     */
    @Test
    void aMaleWithNoEditSlotAtEightyPercentHatchesFemaleInFifteenPercentOfTheEggs() {
        DNAData sample = new DNAData();
        sample.setEntityType(EntityTypes.PIG);
        sample.setDnaPercentage(0.8);
        DriveData twoSlots = DriveData.EMPTY.withSample(sample);
        DriveData threeSlots =
                twoSlots.withHatch(EntityTypes.PIG)
                        .withHatch(EntityTypes.PIG)
                        .withHatch(EntityTypes.PIG);
        DinoData male = egg().withGenderChoice(GenderChoice.MALE, false);
        male.setGeneValue(SPEED, 5);
        male.setGeneValue(SIZE, 5);

        assertEquals(0.15 * MANY_ROLLS, femalesOf(male, twoSlots), EVEN_ODDS_TOLERANCE);
        assertEquals(0.15 * MANY_ROLLS, femalesOf(male, threeSlots), EVEN_ODDS_TOLERANCE);
        assertEquals(0, femalesOf(male.withGenderChoice(GenderChoice.MALE, true), threeSlots));
    }

    /** The females among the eggs of a genome that a Sequencer holds for a drive. */
    private static int femalesOf(DinoData genome, DriveData drive) {
        DinoData stored = EditRules.withoutLostSure(genome, drive, EditGates.DEFAULTS);
        RandomSource random = RandomSource.create(13);
        int females = 0;
        for (int i = 0; i < MANY_ROLLS; i++) {
            if (roll(stored, species(), random).gender() == Gender.FEMALE) {
                females++;
            }
        }
        return females;
    }

    /**
     * An egg of the creative tab, or one saved before F1.5, holds the old gender gene and no gender
     * choice: it keeps the gender that the gene gives (2.0 male, else female).
     */
    @Test
    void anEggWithTheOldGenderGeneKeepsItsGender() {
        RandomSource random = RandomSource.create(13);
        DinoData male = egg();
        male.setGeneValue(GENDER, 2.0);
        DinoData female = egg();
        female.setGeneValue(GENDER, 1.0);
        for (int i = 0; i < ROLLS; i++) {
            assertEquals(Gender.MALE, roll(male, species(), random).gender());
            assertEquals(Gender.FEMALE, roll(female, species(), random).gender());
        }
    }

    // Bred young

    /**
     * A bred young rolls its gender at even odds, as an unedited egg does: its mother's rolled
     * gender and her old gender gene do not pass on.
     */
    @Test
    void aBredYoungIsMaleOrFemaleAtEvenOdds() {
        DinoData egg = egg();
        egg.setGeneValue(GENDER, 1.0);
        DinoData mother = roll(egg, species(), 22);
        assertEquals(Gender.FEMALE, mother.gender(), "the mother's gender");

        assertYoungAtEvenOdds(mother, RandomSource.create(23));
    }

    /**
     * A mother whose genome has a sure gender pick from the Edit tab does not force it on her
     * young: they are male or female at even odds.
     */
    @Test
    void aMothersEditedGenderDoesNotPassToHerYoung() {
        DinoData mother = roll(egg().withGenderChoice(GenderChoice.FEMALE, true), species(), 24);
        assertEquals(Gender.FEMALE, mother.gender(), "the mother's gender");

        assertYoungAtEvenOdds(mother, RandomSource.create(25));
    }

    /**
     * Rolls {@link #MANY_ROLLS} young of one mother, as her breeding does: about half are male, and
     * each young rolls the palettes and the size weight of its own sex (male 1.0, female 1.1).
     */
    private static void assertYoungAtEvenOdds(DinoData mother, RandomSource random) {
        Palette male = palette(80, 85, 28, 30, 33, 35, 10);
        Palette female = palette(30, 35, 27, 28, 38, 40, 10);
        SpeciesData species =
                species(sexLayer(BODY, Gender.MALE, male), sexLayer(BODY, Gender.FEMALE, female));
        int males = 0;

        for (int i = 0; i < MANY_ROLLS; i++) {
            DinoData young = rollWithoutMorph(mother.toBredYoung(), species, random);
            boolean isMale = young.gender() == Gender.MALE;
            double[] hsl = hslOf(young.variation().layerColours().get(BODY).rgb());
            assertTrue(isInside(hsl, isMale ? male : female), "young " + i + " hue " + hsl[0]);
            double weight = isMale ? 1.0 : 1.1;
            double size = young.variation().sizeFactor();
            assertTrue(size >= 0.92 * weight && size <= 1.08 * weight, "young " + i + " " + size);
            if (isMale) {
                males++;
            }
        }
        assertEquals(MANY_ROLLS / 2.0, males, EVEN_ODDS_TOLERANCE, "males in " + MANY_ROLLS);
    }

    // One roll per animal

    @Test
    void twoRollsOfOneGenomeDiffer() {
        DinoData egg = egg();
        RandomSource random = RandomSource.create(14);

        DinoData first = roll(egg, species(), random);
        DinoData second = roll(egg, species(), random);

        assertFalse(first.variation().isEmpty());
        assertNotEquals(first.variation(), second.variation());
        assertNotEquals(
                first.variation().statFactors().get(SPEED),
                second.variation().statFactors().get(SPEED));
    }

    @Test
    void theRollNeverChangesTheEggsGenome() {
        DinoData egg = egg().withLayerColours(Map.of(BELLY, LayerColour.of(0x445566)));
        egg.setGeneValue(SPEED, 20);
        egg.addEntity(new DinoData.EntityInfo(EntityTypes.VILLAGER, null), 25);
        DinoData before = egg.copy();

        DinoData hatched = roll(egg, species(layer(BODY, WIDE)), 15);

        assertEquals(before, egg);
        assertTrue(egg.variation().isEmpty(), "the egg's genome holds a rolled value");
        assertNotEquals(egg, hatched);
        assertEquals(egg.getAdvancedGenes(), hatched.getAdvancedGenes(), "a gene value changed");
    }

    // Risk behaviour

    @Test
    void aChanceOfZeroGivesNoRiskBehaviour() {
        RiskCoefficients never = abnormal(0, 0);
        DinoData risky = egg();
        risky.addEntity(new DinoData.EntityInfo(EntityTypes.COW, null), 50);
        risky.setGeneValue(SPEED, 30);
        RandomSource random = RandomSource.create(16);

        for (int i = 0; i < ROLLS; i++) {
            DinoData hatched = roll(risky, species(), EditGates.DEFAULTS, never, random);
            assertEquals(RiskBehaviour.NONE, hatched.variation().riskBehaviour());
        }
    }

    @Test
    void aChanceOfOneGivesOneOfTheFour() {
        RiskCoefficients always = abnormal(0, 100);
        DinoData oneEdit = egg();
        oneEdit.setGeneValue(SPEED, 10);
        RandomSource random = RandomSource.create(17);
        Set<RiskBehaviour> seen = EnumSet.noneOf(RiskBehaviour.class);

        for (int i = 0; i < ROLLS; i++) {
            RiskBehaviour behaviour =
                    roll(oneEdit, species(), EditGates.DEFAULTS, always, random)
                            .variation()
                            .riskBehaviour();
            assertNotEquals(RiskBehaviour.NONE, behaviour);
            seen.add(behaviour);
        }
        assertEquals(EnumSet.complementOf(EnumSet.of(RiskBehaviour.NONE)), seen);
    }

    // Donors that change the roll

    @Test
    void aVillagerDonorAtTwentyFivePercentStaysInsideSevenAndAHalfPercent() {
        DinoData egg = egg();
        egg.addEntity(new DinoData.EntityInfo(EntityTypes.VILLAGER, null), 25);
        Predicate<EntityType<?>> villager = type -> type == EntityTypes.VILLAGER;
        RandomSource random = RandomSource.create(18);
        double furthest = 0;

        for (int i = 0; i < ROLLS; i++) {
            Map<Genes.Gene, Double> percents =
                    CloneRoll.roll(
                                    egg,
                                    species(),
                                    EditGates.DEFAULTS,
                                    RiskCoefficients.DEFAULTS,
                                    ColourGates.DEFAULTS,
                                    villager,
                                    random)
                            .variation()
                            .randomGenePercents();
            assertEquals(Set.copyOf(numberGenes()), percents.keySet());
            for (double percent : percents.values()) {
                assertTrue(Math.abs(percent) <= 7.5, "a villager at 25 % gave " + percent);
                furthest = Math.max(furthest, Math.abs(percent));
            }
        }
        assertTrue(furthest > 7, "the rolls never came near ±7.5: " + furthest);

        DinoData cow = egg();
        cow.addEntity(new DinoData.EntityInfo(EntityTypes.COW, null), 25);
        CloneVariation plain =
                CloneRoll.roll(
                                cow,
                                species(),
                                EditGates.DEFAULTS,
                                RiskCoefficients.DEFAULTS,
                                ColourGates.DEFAULTS,
                                villager,
                                random)
                        .variation();
        assertEquals(Map.of(), plain.randomGenePercents(), "a donor outside the tag");
    }

    /**
     * D578 caps one donor type at ±15 × min(1, share ÷ 50 %): two villager entries of 50 % each are
     * one donor at 100 %, which rolls once and stays inside ±15.
     */
    @Test
    void twoVillagerEntriesStayInsideFifteenPercent() {
        DinoData egg = egg();
        egg.setBasePercentage(0);
        egg.addEntity(new DinoData.EntityInfo(EntityTypes.VILLAGER, null), 50);
        egg.addEntity(new DinoData.EntityInfo(EntityTypes.VILLAGER, "minecraft:plains"), 50);
        Predicate<EntityType<?>> villager = type -> type == EntityTypes.VILLAGER;
        RandomSource random = RandomSource.create(19);
        double furthest = 0;

        for (int i = 0; i < ROLLS; i++) {
            Map<Genes.Gene, Double> percents =
                    CloneRoll.roll(
                                    egg,
                                    species(),
                                    EditGates.DEFAULTS,
                                    RiskCoefficients.DEFAULTS,
                                    ColourGates.DEFAULTS,
                                    villager,
                                    random)
                            .variation()
                            .randomGenePercents();
            for (double percent : percents.values()) {
                assertTrue(Math.abs(percent) <= 15, "two villager entries gave " + percent);
                furthest = Math.max(furthest, Math.abs(percent));
            }
        }
        assertTrue(furthest > 14, "the rolls never came near ±15: " + furthest);
    }

    /**
     * Rabbit DNA at the most share adds {@code editing.rabbit_albino_chance}, here 0.2, and only
     * albino (D579).
     */
    @Test
    void fullRabbitDnaAddsTheConfiguredAlbinoChance() {
        EditGates noMorph = gates(EditGates.DEFAULTS.variationPercent(), 0, 0.2);
        DinoData rabbit = egg();
        rabbit.addEntity(new DinoData.EntityInfo(EntityTypes.RABBIT, null), 50);
        RandomSource random = RandomSource.create(20);
        int albino = 0;

        for (int i = 0; i < MANY_ROLLS; i++) {
            Morph morph =
                    roll(rabbit, species(), noMorph, RiskCoefficients.DEFAULTS, random)
                            .variation()
                            .morph();
            assertNotEquals(Morph.MELANISTIC, morph, "rabbit DNA gave a melanistic morph");
            if (morph == Morph.ALBINO) {
                albino++;
            }
            assertEquals(
                    Morph.NONE,
                    roll(egg(), species(), noMorph, RiskCoefficients.DEFAULTS, random)
                            .variation()
                            .morph(),
                    "a morph with a morph chance of 0 and no rabbit");
        }
        // 20 % of 10,000 is 2,000; ±200 is five standard deviations.
        assertTrue(albino >= 1800 && albino <= 2200, "albino " + albino + " in " + MANY_ROLLS);
    }

    // Helpers

    private static Genes.Gene gene(String name) {
        return Objects.requireNonNull(Genes.byName(name), name);
    }

    private static List<Genes.Gene> numberGenes() {
        return GeneInit.getList().stream().filter(gene -> gene.kind() == GeneKind.NUMBER).toList();
    }

    private static List<Genes.Gene> numberGenesButSize() {
        return numberGenes().stream().filter(gene -> !gene.equals(SIZE)).toList();
    }

    /**
     * A genome at 100 %, as a hatch receives it. A pig stands in for the mod's dinosaurs, which a
     * unit test cannot register.
     */
    private static DinoData egg() {
        DinoData genome = new DinoData();
        genome.setBaseDino(EntityTypes.PIG);
        genome.setBasePercentage(100);
        return genome;
    }

    private static DinoData roll(DinoData genome, SpeciesData species, long seed) {
        return roll(genome, species, RandomSource.create(seed));
    }

    /** A roll with a morph chance of 0: a morph would replace the palette roll. */
    private static DinoData rollWithoutMorph(DinoData genome, SpeciesData species, long seed) {
        return rollWithoutMorph(genome, species, RandomSource.create(seed));
    }

    private static DinoData rollWithoutMorph(
            DinoData genome, SpeciesData species, RandomSource random) {
        EditGates noMorph = gates(EditGates.DEFAULTS.variationPercent(), 0);
        return roll(genome, species, noMorph, RiskCoefficients.DEFAULTS, random);
    }

    private static DinoData roll(DinoData genome, SpeciesData species, RandomSource random) {
        return roll(genome, species, EditGates.DEFAULTS, RiskCoefficients.DEFAULTS, random);
    }

    private static DinoData roll(
            DinoData genome,
            SpeciesData species,
            EditGates gates,
            RiskCoefficients coefficients,
            RandomSource random) {
        return CloneRoll.roll(genome, species, gates, coefficients, ColourGates.DEFAULTS, random);
    }

    /**
     * {@link SpeciesDataCodecTest#full()} with {@code palettes}; its gender weights are 1.0, 1.1.
     */
    private static SpeciesData species(Palette.Layer... palettes) {
        return species(SpeciesData.Look.DEFAULT_COLOUR_RANGE, palettes);
    }

    /** {@link #species(Palette.Layer...)} with a {@code look.colour_range}. */
    private static SpeciesData species(double colourRange, Palette.Layer... palettes) {
        SpeciesData full = SpeciesDataCodecTest.full();
        SpeciesData.Look look =
                new SpeciesData.Look(
                        full.look().eggModel(),
                        full.look().eggTint(),
                        full.look().variants(),
                        List.of(palettes),
                        colourRange);
        return new SpeciesData(
                full.entityType(),
                full.clade(),
                full.stats(),
                full.group(),
                full.breeding(),
                full.growth(),
                full.behaviour(),
                full.diet(),
                full.fossil(),
                full.movement(),
                look,
                full.carriedOver());
    }

    private static Palette.Layer layer(VariantLayer key, Palette... palettes) {
        return new Palette.Layer(key, List.of(palettes), Optional.empty());
    }

    private static Palette.Layer sexLayer(VariantLayer key, Gender sex, Palette... palettes) {
        return new Palette.Layer(key, Optional.of(sex), List.of(palettes), Optional.empty());
    }

    private static Palette palette(
            int hueMin,
            int hueMax,
            int saturationMin,
            int saturationMax,
            int lightnessMin,
            int lightnessMax,
            int weight) {
        return new Palette(
                new InclusiveRange<>(hueMin, hueMax),
                new InclusiveRange<>(saturationMin, saturationMax),
                new InclusiveRange<>(lightnessMin, lightnessMax),
                weight);
    }

    /** {@link EditGates#DEFAULTS} with another variation percent and morph chance. */
    private static EditGates gates(double variationPercent, double morphChance) {
        return gates(variationPercent, morphChance, EditGates.DEFAULTS.rabbitAlbinoChance());
    }

    /**
     * {@link EditGates#DEFAULTS} with another variation percent, morph chance and rabbit albino
     * chance.
     */
    private static EditGates gates(
            double variationPercent, double morphChance, double rabbitAlbinoChance) {
        EditGates d = EditGates.DEFAULTS;
        return new EditGates(
                d.cloneThreshold(),
                d.editThreshold(),
                d.genderSureThreshold(),
                d.genderRandomChance(),
                d.donorSlotThresholds(),
                d.donorMaxShare(),
                d.attackDefenseThreshold(),
                d.clonesPerEditSlot(),
                d.startingEditSlots(),
                d.specialSlotThresholds(),
                variationPercent,
                morphChance,
                d.sliderRangeAtEditThreshold(),
                d.sliderRangeAtFull(),
                d.previewCensorBelow(),
                d.hornListThreshold(),
                d.randomGeneRange(),
                rabbitAlbinoChance);
    }

    /** {@link RiskCoefficients#DEFAULTS} with other abnormal behaviour numbers. */
    private static RiskCoefficients abnormal(double perShareSquared, double perEdit) {
        RiskCoefficients d = RiskCoefficients.DEFAULTS;
        return new RiskCoefficients(
                d.failurePerShareSquared(),
                d.failurePerEdit(),
                perShareSquared,
                perEdit,
                d.tradeOffBase(),
                d.tradeOffPerShareSquared(),
                d.tradeOffPerEdit(),
                d.stressThreshold(),
                d.lonerGroupMax(),
                d.aggressionPercent());
    }

    /** Which of the four palettes a quarter turn apart a colour came from; 359° reads as 0. */
    private static int quarterOf(LayerColour colour) {
        return (int) Math.round(hslOf(colour.rgb())[0] / QUARTER_TURN) % FOUR;
    }

    private static boolean isInside(double[] hsl, Palette palette) {
        return hsl[0] >= palette.hue().minInclusive() - HUE_TOLERANCE
                && hsl[0] <= palette.hue().maxInclusive() + HUE_TOLERANCE
                && hsl[1] >= palette.saturation().minInclusive() - SATURATION_TOLERANCE
                && hsl[1] <= palette.saturation().maxInclusive() + SATURATION_TOLERANCE
                && hsl[2] >= palette.lightness().minInclusive() - LIGHTNESS_TOLERANCE
                && hsl[2] <= palette.lightness().maxInclusive() + LIGHTNESS_TOLERANCE;
    }

    private static void assertHsl(LayerColour colour, double hue, double saturation, double light) {
        double[] hsl = hslOf(colour.rgb());
        String message = "HSL " + hsl[0] + ", " + hsl[1] + ", " + hsl[2];
        assertEquals(hue, hsl[0], HUE_TOLERANCE, message);
        assertEquals(saturation, hsl[1], SATURATION_TOLERANCE, message);
        assertEquals(light, hsl[2], LIGHTNESS_TOLERANCE, message);
    }

    /**
     * Hue in degrees, saturation and lightness in percent, of an RGB colour: the textbook formula,
     * written apart from the code under test.
     */
    private static double[] hslOf(int rgb) {
        double r = ARGB.red(rgb) / 255.0;
        double g = ARGB.green(rgb) / 255.0;
        double b = ARGB.blue(rgb) / 255.0;
        double max = Math.max(r, Math.max(g, b));
        double min = Math.min(r, Math.min(g, b));
        double chroma = max - min;
        double lightness = (max + min) / 2;
        double saturation = chroma == 0 ? 0 : chroma / (1 - Math.abs(2 * lightness - 1));
        double hue;
        if (chroma == 0) {
            hue = 0;
        } else if (max == r) {
            hue = 60 * (((g - b) / chroma + 6) % 6);
        } else if (max == g) {
            hue = 60 * ((b - r) / chroma + 2);
        } else {
            hue = 60 * ((r - g) / chroma + 4);
        }
        return new double[] {hue, saturation * 100, lightness * 100};
    }

    /** An RGB colour of an HSL one, the textbook formula, for a player's pick in a test. */
    private static int rgbOf(double hue, double saturation, double lightness) {
        double s = saturation / 100;
        double l = lightness / 100;
        double chroma = (1 - Math.abs(2 * l - 1)) * s;
        double x = chroma * (1 - Math.abs((hue / 60) % 2 - 1));
        double m = l - chroma / 2;
        double[] rgb;
        int sector = (int) (hue / 60) % 6;
        rgb =
                switch (sector) {
                    case 0 -> new double[] {chroma, x, 0};
                    case 1 -> new double[] {x, chroma, 0};
                    case 2 -> new double[] {0, chroma, x};
                    case 3 -> new double[] {0, x, chroma};
                    case 4 -> new double[] {x, 0, chroma};
                    default -> new double[] {chroma, 0, x};
                };
        return ARGB.color(
                0,
                (int) Math.round((rgb[0] + m) * 255),
                (int) Math.round((rgb[1] + m) * 255),
                (int) Math.round((rgb[2] + m) * 255));
    }
}
