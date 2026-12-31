package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.gene.GeneData;
import net.dumbcode.projectnublar.api.gene.GeneKind;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.config.ColourGates;
import net.dumbcode.projectnublar.config.EditGates;
import net.dumbcode.projectnublar.config.RiskCoefficients;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.util.ARGB;
import net.minecraft.util.InclusiveRange;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * {@link CloneRoll}: the hatch roll that makes each clone of one genome differ: the stat and size
 * factors, the gender, the layer colours, the risk behaviour and a random-gene donor's percents.
 * The roll never changes the egg's genome. {@link RolledLookTest} has the horns.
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

    /** The Tyrannosaurus' lowest size factor: 3.78 blocks ÷ its base of 4 blocks (D795). */
    private static final double REX_LOWEST_SIZE = 0.945;

    private static final double SIZE_TOLERANCE = 1e-9;

    /** Seeds tried for a male draw below the range: about one draw in six is (0.92 to 0.945). */
    private static final int SEED_SEARCH = 100;

    /** A wide, mid-grey palette: enough colour that 8 bits read its hue back closely. */
    private static final Palette WIDE = palette(20, 40, 40, 60, 40, 60, 10);

    /** {@link #WIDE} on the other side of the hue circle. */
    private static final Palette COLD = palette(200, 220, 40, 60, 40, 60, 10);

    /** The default numbers of the server file; the species of this test have no horns. */
    private static final CloneRoll.Numbers DEFAULTS =
            numbers(EditGates.DEFAULTS, RiskCoefficients.DEFAULTS, ColourGates.DEFAULTS);

    private static final UUID BABY = UUID.fromString("00000000-0000-0000-0000-0000000000b1");

    private static final Genes.Gene SIZE = gene("size");
    private static final Genes.Gene GENDER = gene("gender");
    private static final Genes.Gene SPEED = gene("speed");

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    // Colours

    @Test
    void theNaturalRollsOfTheMaleBackSpreadOverTheRange() {
        SpeciesData species = SpeciesDataCodecTest.shipped("velociraptor");
        VariantLayer back = VariantLayer.ownSet("yellow");
        RandomSource random = RandomSource.create(14);
        int changed = 0;
        for (int i = 0; i < ROLLS; i++) {
            LayerColour colour = CloneRoll.rollNatural(species, Gender.MALE, random).get(back);
            Palette.Hsl hsl = Palette.hslOf(colour.rgb());
            if (hsl.lightness() <= 53
                    || hsl.lightness() >= 60
                    || hsl.saturation() <= 49
                    || hsl.saturation() >= 54) {
                changed++;
            }
        }
        assertTrue(
                changed >= 500, "Only " + changed + " male backs changed in " + ROLLS + " rolls");
    }

    @Test
    void theMaleBackWithNoRollKeepsItsColour() {
        var look = SpeciesDataCodecTest.shipped("velociraptor").look();
        var back =
                look.palettes().stream()
                        .filter(layer -> layer.isFor(Gender.MALE))
                        .filter(layer -> layer.key().equals(VariantLayer.ownSet("yellow")))
                        .findFirst()
                        .orElseThrow();
        assertEquals(Palette.rgbOf(37, 51.5F, 56.7F), back.paintedRgb(null));
    }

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

        DinoData hatched = roll(egg(), centred, 9);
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
            DinoData hatched = roll(egg(), species, random);
            Palette expected =
                    hatched.variation().gender().orElseThrow() == Gender.MALE ? male : female;
            double[] hsl = hslOf(hatched.variation().layerColours().get(BODY).rgb());
            assertTrue(isInside(hsl, expected), "roll " + i + " gave hue " + hsl[0]);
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
        DinoData hatched = roll(egg().withLayerColours(Map.of(BODY, picked)), species, 6);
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
            DinoData hatched = roll(egg, species, random);
            assertEquals(Map.of(BELLY, picked), hatched.layerColours(), "the player's colours");
            assertEquals(Set.of(BODY), hatched.variation().layerColours().keySet());
            assertEquals(picked, hatched.colourOf("belly"));
            assertFalse(hatched.colourOf("body").isUnset(), "the body got no natural colour");
        }
    }

    @Test
    void aLayerWithNoPaletteStaysUnset() {
        SpeciesData species = species(layer(BODY, WIDE));

        DinoData hatched = roll(egg(), species, 8);

        assertFalse(hatched.colourOf("body").isUnset());
        assertTrue(hatched.colourOf("belly").isUnset(), "a layer with no palette got a colour");
        assertEquals(Set.of(BODY), hatched.variation().layerColours().keySet());
        assertEquals(Map.of(), roll(egg(), SpeciesData.FALLBACK, 9).variation().layerColours());
    }

    // The donor tint (D878)

    /**
     * Half a bee: the first listed layer, the base, shifts to the bee's first swatch and the body
     * to its second, each one time. The outline follows the shifted body and is not shifted again.
     * The belly has the player's colour, bit for bit. Without families no layer matches another.
     */
    @Test
    void aRolledColourIsShiftedOneTime() {
        Palette.Offset offset = new Palette.Offset("body", 20, -10, -8);
        SpeciesData species =
                species(
                        layer(BODY, WIDE),
                        layer(BASE, COLD),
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

    /** One seed with no risk behaviour or family, so the mix changes no random draw. */
    private static DinoData rollWithNoRisk(DinoData genome, SpeciesData species) {
        ColourGates d = ColourGates.DEFAULTS;
        ColourGates noFamily =
                new ColourGates(
                        0,
                        d.familyHueSpan(),
                        d.lightnessStep(),
                        d.minDifference(),
                        d.maxDraws(),
                        d.donorTintStrength());
        return rollWith(
                genome,
                species,
                EggOrigin.LAB,
                numbers(EditGates.DEFAULTS, abnormal(0, 0), noFamily),
                RandomSource.create(22));
    }

    /**
     * The player gave the body nearly the colour of the base. A clone of a lab egg holds the moved
     * body among its player's colours, and the egg's genome keeps its own. A bred young keeps both
     * colours that it inherited. The origin changes no draw before them.
     */
    @Test
    void aNudgedColourOfThePlayerIsInTheCloneOnly() {
        SpeciesData species =
                species(medianLayer(BASE, WIDE), medianLayer(BODY, WIDE), medianLayer(BELLY, COLD));
        Map<VariantLayer, LayerColour> picked =
                Map.of(BASE, LayerColour.of(0x806040), BODY, LayerColour.of(0x886440));
        DinoData egg = egg().withLayerColours(picked);
        DinoData before = egg.copy();

        DinoData clone = rollFrom(EggOrigin.LAB, egg, species);
        DinoData young = rollFrom(EggOrigin.NEST, egg, species);

        assertEquals(before, egg, "the egg's genome changed");
        assertEquals(Set.of(BASE, BODY), clone.layerColours().keySet());
        assertEquals(picked.get(BASE), clone.layerColours().get(BASE));
        assertNotEquals(picked.get(BODY), clone.layerColours().get(BODY), "the body did not move");
        assertEquals(clone.layerColours().get(BODY), clone.colourOf("body"));
        assertEquals(Set.of(BELLY), clone.variation().layerColours().keySet());
        assertEquals(picked, young.layerColours());
        assertEquals(clone.variation().statFactors(), young.variation().statFactors());
        assertEquals(clone.variation().sizeFactor(), young.variation().sizeFactor());
        assertEquals(clone.variation().gender(), young.variation().gender());
    }

    private static DinoData rollFrom(EggOrigin origin, DinoData genome, SpeciesData species) {
        return rollWith(genome, species, origin, DEFAULTS, RandomSource.create(32));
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

        DinoData hatched = roll(egg, species, 21);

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
        assertFactorsInside(gates(20), 0.20);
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

    /** The weights of the shipped file: 3.311 blocks for a female and 3.01 for a male. */
    @Test
    void anAverageDilophosaurusHasTheHeightOfItsSex() {
        SpeciesData dilophosaurus = SpeciesDataCodecTest.shipped("dilophosaurus");
        assertEquals(3.311, averageHeight(dilophosaurus, Gender.FEMALE), SIZE_TOLERANCE);
        assertEquals(3.01, averageHeight(dilophosaurus, Gender.MALE), SIZE_TOLERANCE);
    }

    private static double averageHeight(SpeciesData species, Gender gender) {
        return CloneRoll.averageOfSex(species, egg(), gender).variation().sizeFactor()
                * species.growth().baseHeightBlocks();
    }

    @Test
    void theTwoSexesOfASpeciesWithNoWeightsAreEqual() {
        for (Gender gender : Gender.values()) {
            DinoData average = CloneRoll.averageOfSex(SpeciesData.FALLBACK, egg(), gender);
            assertEquals(CloneVariation.EMPTY, average.variation(), "a " + gender);
            assertEquals(gender, average.gender());
        }
    }

    /**
     * The average of an animal that hatched: its rolls are gone, also its sex and the weight in its
     * size. Its genes stay, a piebald one has the fixed patches, and the argument does not change.
     */
    @Test
    void anAverageAdultKeepsItsGenesAndNoRoll() {
        DinoData egg = egg().withGenderChoice(GenderChoice.FEMALE, true);
        egg.setGeneValue(SPEED, 10);
        PigmentGenes piebald =
                PigmentGenes.NORMAL.with(
                        PigmentGene.CELLS, PigmentCondition.PIEBALD, PigmentCondition.PIEBALD);
        DinoData hatched = roll(egg, species(layer(BODY, WIDE)), 32).withPigment(piebald);
        DinoData before = hatched.copy();

        DinoData female = CloneRoll.averageOfSex(species(), hatched, Gender.FEMALE);
        DinoData male = CloneRoll.averageOfSex(species(), hatched, Gender.MALE);

        assertEquals(before, hatched, "the argument changed");
        assertEquals(1.1, female.variation().sizeFactor(), SIZE_TOLERANCE);
        assertEquals(1.0, male.variation().sizeFactor(), SIZE_TOLERANCE);
        assertEquals(Map.of(SPEED, 10.0, GENDER, 1.0), female.getAdvancedGenes());
        assertEquals(Map.of(SPEED, 10.0, GENDER, 2.0), male.getAdvancedGenes());
        assertEquals(Gender.MALE, male.gender());
        assertEquals(piebald, male.pigment());
        PigmentLook look =
                new PigmentLook(PigmentRoll.fixedLook(piebald), Optional.empty(), Optional.empty());
        assertEquals(
                new CloneVariation(
                        Map.of(),
                        1.0,
                        Optional.empty(),
                        RiskBehaviour.NONE,
                        Map.of(),
                        Map.of(),
                        Optional.empty(),
                        false,
                        false,
                        look),
                male.variation());
    }

    /**
     * D795: 1,000 hatches of the Tyrannosaurus (base 4 blocks, range 3.78 to 6) never go below 3.78
     * blocks, a factor of 0.945, though a male draws from 0.92. A draw of 0.92 becomes 0.945, and
     * 1.08 stays.
     */
    @Test
    void theSizeRollStaysInTheHeightRange() {
        SpeciesData rex = species();
        RandomSource random = RandomSource.create(30);
        int held = 0;
        for (int i = 0; i < ROLLS; i++) {
            double size = roll(egg(), rex, random).variation().sizeFactor();
            assertTrue(size >= REX_LOWEST_SIZE - SIZE_TOLERANCE, "roll " + i + " gave " + size);
            if (Math.abs(size - REX_LOWEST_SIZE) < SIZE_TOLERANCE) {
                held++;
            }
        }
        assertTrue(held > 0, "no draw was below the range, so nothing was held");
        assertADrawBelowTheRangeIsHeld();

        CloneRoll.HeightRange range = CloneRoll.heightRange(rex, egg());
        assertEquals(REX_LOWEST_SIZE, range.hold(0.92), SIZE_TOLERANCE);
        assertEquals(1.08, range.hold(1.08), SIZE_TOLERANCE);
        assertEquals(1.5, range.hold(1.6), SIZE_TOLERANCE, "6 blocks at most");
    }

    /**
     * The heights of the lead (2026-12-29 and 2026-12-31): most adults inside the range of the
     * films, some below and some above it, for both sexes.
     */
    @Test
    void mostAdultsOfThreeSpeciesHaveTheHeightsOfTheLead() {
        assertHeights("triceratops", 3, 4, 2.9, 4.1);
        assertHeights("tyrannosaurus_rex", 4, 6, 3.78, 6.2);
        assertHeights("brachiosaurus", 12, 15, 11.74, 15.26);
    }

    private static void assertHeights(
            String name, double low, double high, double lowest, double highest) {
        SpeciesData species = SpeciesDataCodecTest.shipped(name);
        RandomSource random = RandomSource.create(32);
        int below = 0;
        int above = 0;
        for (int i = 0; i < MANY_ROLLS; i++) {
            double height =
                    roll(egg(), species, random).variation().sizeFactor()
                            * species.growth().baseHeightBlocks();
            assertTrue(height >= lowest && height <= highest, name + " of " + height + " blocks");
            below += height < low ? 1 : 0;
            above += height > high ? 1 : 0;
        }
        double fewest = 0.05 * MANY_ROLLS;
        double most = 0.12 * MANY_ROLLS;
        assertTrue(below > fewest && below < most, below + " " + name + " below " + low);
        assertTrue(above > fewest && above < most, above + " " + name + " above " + high);
    }

    /**
     * A species with no height range keeps the drawn factor, also a male's 0.92, while the same
     * seed of the ranged species is held ({@link #assertADrawBelowTheRangeIsHeld}).
     */
    @Test
    void aSpeciesWithNoRangeIsNotHeld() {
        SpeciesData open = withoutHeightRange(species());
        DinoData male = egg().withGenderChoice(GenderChoice.MALE, true);
        RandomSource random = RandomSource.create(31);
        double smallest = Double.MAX_VALUE;
        for (int i = 0; i < ROLLS; i++) {
            smallest = Math.min(smallest, roll(male, open, random).variation().sizeFactor());
        }
        assertTrue(smallest < 0.93, "the smallest of the draws from 0.92 is " + smallest);
        assertADrawBelowTheRangeIsHeld();

        assertEquals(0.92, CloneRoll.heightRange(open, male).hold(0.92));
        assertEquals(1.6, CloneRoll.heightRange(open, male).hold(1.6));
        assertEquals(0.92, CloneRoll.heightRange(SpeciesData.FALLBACK, egg()).hold(0.92));
    }

    /**
     * An animal saved with a size below its range, before the range held the roll, loads with its
     * saved size: a hatch holds a draw below the range ({@link #assertADrawBelowTheRangeIsHeld}), a
     * load never does.
     */
    @Test
    void anAnimalSavedBeforeKeepsItsFactor() {
        assertADrawBelowTheRangeIsHeld();

        CloneVariation small =
                new CloneVariation(
                        Map.of(),
                        0.90,
                        Optional.of(Gender.MALE),
                        RiskBehaviour.NONE,
                        Map.of(),
                        Map.of());
        CompoundTag saved =
                (CompoundTag)
                        DinoData.CODEC
                                .encodeStart(NbtOps.INSTANCE, egg().withVariation(small))
                                .getOrThrow();

        DinoData loaded = DinoData.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow();

        assertEquals(0.90, loaded.variation().sizeFactor(), SIZE_TOLERANCE);
    }

    /**
     * The seeded hatch that each size range test pairs with, which fails when the hatch does not
     * hold its draw: the first seed whose male draw for the Tyrannosaurus record without its range
     * is below 0.945 hatches at 0.945 (3.78 blocks) with the range. Both hatches of the seed draw
     * the same numbers, because the range draws none.
     */
    private static void assertADrawBelowTheRangeIsHeld() {
        SpeciesData ranged = species();
        SpeciesData open = withoutHeightRange(ranged);
        DinoData male = egg().withGenderChoice(GenderChoice.MALE, true);
        for (long seed = 0; seed < SEED_SEARCH; seed++) {
            double drawn = roll(male, open, seed).variation().sizeFactor();
            if (drawn < REX_LOWEST_SIZE) {
                double held = roll(male, ranged, seed).variation().sizeFactor();
                assertEquals(
                        REX_LOWEST_SIZE, held, SIZE_TOLERANCE, "seed " + seed + " drew " + drawn);
                assertEquals(
                        3.78, held * ranged.growth().baseHeightBlocks(), SIZE_TOLERANCE, "blocks");
                return;
            }
        }
        fail("none of " + SEED_SEARCH + " seeds drew below the range");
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

    /**
     * The player picks Male with a chance (D906) and the layers of the Nublar male. A female of
     * such an egg has none of these, so she wears the belly and the osteoderms of her sex, each in
     * a colour of its own. A male keeps the layers and their order.
     */
    @Test
    void picksForAMaleHatchAsAWholeAnimalOfEitherSex() {
        SpeciesData triceratops = SpeciesDataCodecTest.shipped("triceratops");
        CloneRoll.Rules rules =
                new CloneRoll.Rules(
                        new SpeciesLayers.OfSpecies(triceratops.entityType()),
                        DEFAULTS,
                        type -> false);
        List<VariantLayer> male = ownLayers("spots", "midtone", "darkercolor", "pattern", "head");
        LayerPicks picks = new LayerPicks(Map.of(), male);
        DinoData egg = egg().withGenderChoice(GenderChoice.MALE, false);
        egg =
                egg.withLookChoices(
                        egg.lookChoices().withPhenotype(Phenotype.NONE.withLayers(picks)));
        RandomSource random = RandomSource.create(14);
        Set<Gender> hatched = EnumSet.noneOf(Gender.class);

        for (int i = 0; i < 100; i++) {
            DinoData clone = CloneRoll.roll(egg, triceratops, hatch(EggOrigin.LAB), rules, random);
            Gender sex = clone.gender();
            List<VariantLayer> expected =
                    sex == Gender.MALE ? male : ownLayers("belly", "osteoderms");
            assertEquals(
                    expected,
                    clone.lookChoices().phenotype().layers().orElseThrow().order(),
                    "the layers of a " + sex);
            Set<VariantLayer> coloured = new HashSet<>(expected);
            coloured.add(BASE);
            assertEquals(
                    coloured, clone.variation().layerColours().keySet(), "the colours of a " + sex);
            assertEquals(GenderChoice.MALE, clone.genderChoice());
            assertFalse(clone.genderSure(), "the hatch made the sex sure");
            hatched.add(sex);
        }
        assertEquals(EnumSet.allOf(Gender.class), hatched);
    }

    private static List<VariantLayer> ownLayers(String... names) {
        return Stream.of(names).map(VariantLayer::ownSet).toList();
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
            DinoData young =
                    rollWith(mother.toBredYoung(), species, EggOrigin.NEST, DEFAULTS, random);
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
                    CloneRoll.roll(egg, species(), hatch(EggOrigin.LAB), DEFAULTS, villager, random)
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
                CloneRoll.roll(cow, species(), hatch(EggOrigin.LAB), DEFAULTS, villager, random)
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
                    CloneRoll.roll(egg, species(), hatch(EggOrigin.LAB), DEFAULTS, villager, random)
                            .variation()
                            .randomGenePercents();
            for (double percent : percents.values()) {
                assertTrue(Math.abs(percent) <= 15, "two villager entries gave " + percent);
                furthest = Math.max(furthest, Math.abs(percent));
            }
        }
        assertTrue(furthest > 14, "the rolls never came near ±15: " + furthest);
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

    private static DinoData roll(DinoData genome, SpeciesData species, RandomSource random) {
        return roll(genome, species, EditGates.DEFAULTS, RiskCoefficients.DEFAULTS, random);
    }

    private static DinoData roll(
            DinoData genome,
            SpeciesData species,
            EditGates gates,
            RiskCoefficients coefficients,
            RandomSource random) {
        CloneRoll.Numbers numbers = numbers(gates, coefficients, ColourGates.DEFAULTS);
        return rollWith(genome, species, EggOrigin.LAB, numbers, random);
    }

    /** A roll with no random-gene donor: a unit test has no bound entity tags. */
    private static DinoData rollWith(
            DinoData genome,
            SpeciesData species,
            EggOrigin origin,
            CloneRoll.Numbers numbers,
            RandomSource random) {
        return CloneRoll.roll(genome, species, hatch(origin), numbers, type -> false, random);
    }

    /** The hatch of an egg; the id of the baby changes nothing for a species with no horns. */
    private static HatchInput hatch(EggOrigin origin) {
        return HatchInput.of(BABY, origin);
    }

    private static CloneRoll.Numbers numbers(
            EditGates gates, RiskCoefficients risk, ColourGates colours) {
        return new CloneRoll.Numbers(gates, risk, colours, 0);
    }

    /**
     * {@link SpeciesDataCodecTest#full()} with {@code palettes}; its gender weights are 1.0, 1.1,
     * and its height is the Tyrannosaurus': base 4 blocks, range 3.78 to 6.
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
                full.carriedOver(),
                full.body(),
                full.mouth(),
                full.bodyProfile());
    }

    /** {@code species} with no {@code height_range_min} and no {@code height_range_max}. */
    private static SpeciesData withoutHeightRange(SpeciesData species) {
        SpeciesData.Growth growth = species.growth();
        return new SpeciesData(
                species.entityType(),
                species.clade(),
                species.stats(),
                species.group(),
                species.breeding(),
                new SpeciesData.Growth(
                        growth.growthDays(),
                        growth.baseHeightBlocks(),
                        Optional.empty(),
                        Optional.empty(),
                        growth.youngSizeRatios(),
                        growth.genderSizeWeights(),
                        growth.sizeVariationPercent()),
                species.behaviour(),
                species.diet(),
                species.fossil(),
                species.movement(),
                species.look(),
                species.carriedOver(),
                species.body(),
                species.mouth(),
                species.bodyProfile());
    }

    private static Palette.Layer layer(VariantLayer key, Palette... palettes) {
        return new Palette.Layer(key, List.of(palettes), Optional.empty());
    }

    /** A layer with a median, so that its drawn colour follows the lightness of its saved one. */
    private static Palette.Layer medianLayer(VariantLayer key, Palette... palettes) {
        return new Palette.Layer(
                key,
                Optional.empty(),
                List.of(palettes),
                Optional.empty(),
                Optional.of(new Palette.Median(40, 45)));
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

    /** {@link EditGates#DEFAULTS} with another variation percent. */
    private static EditGates gates(double variationPercent) {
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
                d.sliderRangeAtEditThreshold(),
                d.sliderRangeAtFull(),
                d.previewCensorBelow(),
                d.hornListThreshold(),
                d.randomGeneRange(),
                d.rabbitAlbinoChance());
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
