package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.PigmentLook.Chimera;
import net.dumbcode.projectnublar.api.dinosaur.PigmentLook.HalfLook;
import net.dumbcode.projectnublar.api.dinosaur.PigmentLook.Piebald;
import net.dumbcode.projectnublar.client.model.ChimeraRig;
import net.dumbcode.projectnublar.config.ColourGates;
import net.dumbcode.projectnublar.config.EditGates;
import net.dumbcode.projectnublar.config.PigmentRates;
import net.dumbcode.projectnublar.config.RiskCoefficients;
import net.minecraft.resources.Identifier;
import net.minecraft.util.InclusiveRange;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityTypes;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * {@link ChimeraRoll}: which eggs hatch a chimera, what its second half is, and how the two halves
 * look. The species of the rolls has two skin sets with one model, and a palette for each layer.
 * The skins are those of a male Tyrannosaurus, from its shipped files.
 */
class ChimeraRollTest {
    private static final UUID BABY = UUID.fromString("00000000-0000-0000-0000-000000000007");
    private static final String SORNA = "sorna";
    private static final double TOLERANCE = 1e-12;

    /** The chances to show and to carry a condition, tier by tier, of a clone with none. */
    private static final double[] NO_CONDITION = {0, 0, 0, 0, 0, 0, 0, 0};

    /** Half of the clones show piebald, and nearly all others abundant. */
    private static final double[] UNCOMMON = {0, 0, 0.5, 0, 0, 0, 0, 0};

    private static final int PALE_BLUE = 0x8EDBEE;

    /** The colour layers of a Tyrannosaurus, which are blue on the second half in these tests. */
    private static final List<String> REX_LAYERS =
            List.of("base", "belly", "yellow", "back", "pattern", "feet");

    private static SpeciesData species;
    private static DinoData egg;

    /** The skins of a Tyrannosaurus, which has no bones of its own for the eyes. */
    private static ChimeraRig rex;

    @BeforeAll
    static void bootstrap() throws IOException {
        TestBootstrap.ensure();
        species = species();
        egg = DefaultBase.cleanGenome(EntityTypes.PIG);
        rex = new ChimeraRig();
    }

    // How many eggs

    /** Of the lab and of a nest alike. */
    @Test
    void oneEggInFiveHundredIsAChimera() {
        for (EggOrigin origin : EggOrigin.values()) {
            CloneRoll.Rules rules = rules(PigmentRates.DEFAULTS);
            RandomSource random = RandomSource.create(1);
            int chimeras = 0;
            for (int i = 0; i < 500_000; i++) {
                HatchInput input = HatchInput.of(BABY, origin);
                chimeras +=
                        ChimeraRoll.roll(egg, species, input, Gender.MALE, rules, random)
                                        .isPresent()
                                ? 1
                                : 0;
            }
            assertEquals(1_000, chimeras, 130, "of 500,000 eggs: " + origin);
        }
        // The hatch itself makes the roll for both.
        for (int seed = 0; seed < 20; seed++) {
            for (EggOrigin origin : EggOrigin.values()) {
                String what = origin + ", seed " + seed;
                assertTrue(
                        hatch(egg, HatchInput.of(BABY, origin), sure(NO_CONDITION), seed)
                                .variation()
                                .pigmentLook()
                                .chimera()
                                .isPresent(),
                        what);
            }
        }
    }

    @Test
    void aFullCalicoShareAddsFivePercentAndAnotherCatNothing() {
        assertEquals(0.052, chance(cat("minecraft:calico", 50)), TOLERANCE);
        assertEquals(0.027, chance(cat("minecraft:calico", 25)), TOLERANCE);
        for (String other : List.of("minecraft:tabby", "minecraft:all_black", "x:calico")) {
            assertEquals(0.002, chance(cat(other, 50)), TOLERANCE, other);
        }

        RandomSource random = RandomSource.create(2);
        CloneRoll.Rules rules = rules(PigmentRates.DEFAULTS);
        HatchInput lab = HatchInput.of(BABY, EggOrigin.LAB);
        DinoData calico = cat("minecraft:calico", 50);
        int chimeras = 0;
        for (int i = 0; i < 20_000; i++) {
            chimeras +=
                    ChimeraRoll.roll(calico, species, lab, Gender.MALE, rules, random).isPresent()
                            ? 1
                            : 0;
        }
        assertEquals(1_040, chimeras, 130, "of 20,000 eggs with a full calico share");
    }

    private static double chance(DinoData genome) {
        return ChimeraRoll.chance(genome, EditGates.DEFAULTS, PigmentRates.DEFAULTS);
    }

    private static DinoData cat(String coat, double percent) {
        return DonorShareTest.mix(EntityTypes.CAT, coat, percent);
    }

    // The second half

    @Test
    void theTwoHalvesCanShowDifferentConditions() {
        PigmentRates rates = sure(new double[] {0.3, 0, 0.2, 0, 0, 0, 0, 0});
        int different = 0;
        int onlyOne = 0;
        for (int seed = 0; seed < 300; seed++) {
            DinoData clone = lab(rates, seed);
            List<PigmentCondition> main = clone.pigment().shown();
            List<PigmentCondition> second = chimeraOf(clone).genes().shown();
            different += main.equals(second) ? 0 : 1;
            onlyOne += main.isEmpty() != second.isEmpty() ? 1 : 0;
        }
        assertTrue(different > 200, different + " of 300 have two halves of other conditions");
        assertTrue(onlyOne > 20, onlyOne + " of 300 have one normal half");
    }

    /** The player picks a look for the whole animal. With no pick these eggs show nothing. */
    @Test
    void aPigmentPickShowsOnBothHalvesOfAChimera() {
        PigmentRates rates = sure(NO_CONDITION);
        HatchInput lab = HatchInput.of(BABY, EggOrigin.LAB);
        for (PigmentCondition picked : PigmentCondition.values()) {
            if (picked == PigmentCondition.NORMAL) {
                continue;
            }
            Phenotype look = egg.lookChoices().phenotype().withPigment(picked);
            DinoData withPick = egg.withLookChoices(egg.lookChoices().withPhenotype(look));
            for (int seed = 0; seed < 20; seed++) {
                DinoData clone = hatch(withPick, lab, rates, seed);
                assertEquals(List.of(picked), clone.pigment().shown(), "the main half");
                assertEquals(List.of(picked), chimeraOf(clone).genes().shown(), "the second half");
                DinoData plain = hatch(egg, lab, rates, seed);
                assertEquals(List.of(), plain.pigment().shown());
                assertEquals(List.of(), chimeraOf(plain).genes().shown());
            }
        }
    }

    @Test
    void aNormalMainHalfWithAPiebaldSecondHalfHasThePatchNumbersOfTheSecondHalf() {
        Set<PiebaldPattern> patterns = new HashSet<>();
        for (int seed = 0; seed < 400; seed++) {
            DinoData clone = lab(sure(UNCOMMON), seed);
            Chimera second = chimeraOf(clone);
            boolean isPiebald = second.genes().shown().contains(PigmentCondition.PIEBALD);
            HalfLook main = clone.variation().pigmentLook().main();
            assertEquals(isPiebald, second.look().piebald().isPresent(), "seed " + seed);
            assertTrue(second.look().strength() >= 0.6, "seed " + seed);
            if (!isPiebald || clone.pigment().shown().contains(PigmentCondition.PIEBALD)) {
                continue;
            }
            assertEquals(Optional.empty(), main.piebald(), "seed " + seed);
            Piebald patches = second.look().piebald().orElseThrow();
            patterns.add(patches.pattern());
            assertTrue(patches.seeds() >= patches.pattern().ranges().minSeeds(), "" + patches);
            assertTrue(patches.coverage() >= patches.pattern().ranges().minCoverage(), "" + seed);
        }
        assertEquals(Set.of(PiebaldPattern.values()), patterns);
    }

    /** The patches of each half lie by its own seed and its own numbers. */
    @Test
    void twoPiebaldHalvesHaveTwoLayouts() {
        int both = 0;
        for (int seed = 0; seed < 400; seed++) {
            DinoData clone = lab(sure(UNCOMMON), seed);
            HalfLook main = clone.variation().pigmentLook().main();
            HalfLook second = chimeraOf(clone).look();
            assertNotEquals(main.patchSeed(), second.patchSeed(), "seed " + seed);
            assertNotEquals(main.strength(), second.strength(), "seed " + seed);
            if (main.piebald().isPresent() && second.piebald().isPresent()) {
                both++;
                assertNotEquals(main.piebald(), second.piebald(), "seed " + seed);
            }
        }
        assertTrue(both > 40, both + " of 400 have two piebald halves");
    }

    /**
     * One natural colour for each layer that the animal draws and no other one: of a whole set its
     * own layers, of a look with picks those of both sets. It is not the colour of the main half.
     */
    @Test
    void theSecondHalfHasANaturalColourForEachLayerThatItDraws() {
        VariantLayer base = VariantLayer.ownSet("base");
        VariantLayer belly = VariantLayer.ownSet("belly");
        VariantLayer back = VariantLayer.ownSet("back");
        VariantLayer blue = VariantLayer.ownSet("blue");
        VariantLayer sornaBelly = new VariantLayer(SORNA, "belly");
        LayerPicks picks = new LayerPicks(Map.of(), List.of(sornaBelly, back));
        DinoData mixed =
                egg.withLookChoices(
                        new LookChoices(
                                new Phenotype(
                                        Optional.empty(), Optional.empty(), Optional.of(picks)),
                                Optional.empty(),
                                Optional.empty(),
                                List.of()));
        Map<VariantLayer, Set<LayerColour>> colours = new HashMap<>();
        int sameBase = 0;
        for (int seed = 0; seed < 100; seed++) {
            HatchInput male = new HatchInput(BABY, EggOrigin.LAB, null, null, Gender.MALE);
            DinoData clone = hatch(egg, male, sure(NO_CONDITION), seed);
            Map<VariantLayer, LayerColour> second = chimeraOf(clone).colours();
            assertEquals(Set.of(base, belly, back, blue), second.keySet(), "seed " + seed);
            second.forEach((layer, colour) ->
                    colours.computeIfAbsent(layer, _ -> new HashSet<>()).add(colour));
            sameBase += second.get(base).equals(clone.variation().layerColours().get(base)) ? 1 : 0;

            Map<VariantLayer, LayerColour> ofMixed =
                    chimeraOf(hatch(mixed, male, sure(NO_CONDITION), seed)).colours();
            assertEquals(Set.of(base, sornaBelly, back), ofMixed.keySet(), "seed " + seed);
        }
        assertTrue(sameBase < 5, sameBase + " of 100 have one base colour on both halves");
        colours.forEach((layer, of) -> assertTrue(of.size() > 50, layer + ": " + of.size()));
    }

    /**
     * The player picks Female with a chance and the layers of a female, and a male hatches. Both of
     * his halves have a colour for the blue, which only his sex has.
     */
    @Test
    void bothHalvesHaveTheLayersOfTheSexThatHatched() {
        List<VariantLayer> female =
                List.of(VariantLayer.ownSet("belly"), VariantLayer.ownSet("back"));
        Phenotype look = Phenotype.NONE.withLayers(new LayerPicks(Map.of(), female));
        DinoData picked =
                egg.withGenderChoice(GenderChoice.FEMALE, false)
                        .withLookChoices(egg.lookChoices().withPhenotype(look));
        HatchInput male = new HatchInput(BABY, EggOrigin.LAB, null, null, Gender.MALE);
        Set<VariantLayer> all = new HashSet<>(female);
        all.add(VariantLayer.ownSet("base"));
        all.add(VariantLayer.ownSet("blue"));

        DinoData clone = hatch(picked, male, sure(NO_CONDITION), 3);

        assertEquals(all, clone.variation().layerColours().keySet(), "the main half");
        assertEquals(all, chimeraOf(clone).colours().keySet(), "the second half");
    }

    /**
     * No other value of the clone changes, so an egg hatches the animal that its id gave before.
     */
    @Test
    void theSecondHalfChangesNoOtherValueOfTheClone() {
        for (int seed = 0; seed < 50; seed++) {
            DinoData chimera = lab(sure(UNCOMMON), seed);
            DinoData plain = lab(rates(UNCOMMON, 0, 0.2), seed);

            PigmentLook look = chimera.variation().pigmentLook();
            assertEquals(Optional.empty(), plain.variation().pigmentLook().chimera());
            assertEquals(Optional.empty(), look.vitiligo());
            assertEquals(
                    plain,
                    withLook(
                            chimera,
                            new PigmentLook(look.main(), Optional.empty(), Optional.empty())),
                    "seed " + seed);
        }
    }

    private static DinoData withLook(DinoData animal, PigmentLook look) {
        CloneVariation rolled = animal.variation();
        return animal.withVariation(
                new CloneVariation(
                        rolled.statFactors(),
                        rolled.sizeFactor(),
                        rolled.gender(),
                        rolled.riskBehaviour(),
                        rolled.randomGenePercents(),
                        rolled.layerColours(),
                        rolled.horns(),
                        rolled.yellowTips(),
                        rolled.coloursEdited(),
                        look));
    }

    // The split and the eye

    @Test
    void oneChimeraInFiveIsAPatchwork() {
        Map<ChimeraSplit, Integer> splits = new EnumMap<>(ChimeraSplit.class);
        Map<ChimeraSplit, Integer> leftEyes = new EnumMap<>(ChimeraSplit.class);
        for (Chimera chimera : manyChimeras(30_000)) {
            splits.merge(chimera.split(), 1, Integer::sum);
            leftEyes.merge(chimera.split(), chimera.eye() == EyeSide.LEFT ? 1 : 0, Integer::sum);
            assertEquals(0x8EDBEE, chimera.eyeColour());
        }
        assertEquals(6_000, splits.get(ChimeraSplit.PATCHWORK), 300);
        for (ChimeraSplit split : ChimeraSplit.values()) {
            if (split != ChimeraSplit.PATCHWORK) {
                assertEquals(8_000, splits.get(split), 350, "" + split);
            }
            double left = leftEyes.get(split) / (double) splits.get(split);
            assertEquals(0.5, left, 0.03, "the left eyes of " + split);
        }
    }

    /** 15 to 75 or 105 to 165 degrees: nearer to 0 or 90 it looks like one of the other splits. */
    @Test
    void aSlantedSplitNeverLooksLikeAnotherOne() {
        List<Double> low = new ArrayList<>();
        List<Double> high = new ArrayList<>();
        for (Chimera chimera : manyChimeras(30_000)) {
            double angle = chimera.angleDegrees();
            if (chimera.split() != ChimeraSplit.SLANTED) {
                assertEquals(0, angle, "the angle of " + chimera.split());
            } else {
                (angle < 90 ? low : high).add(angle);
            }
        }
        assertEquals(15, low.stream().min(Double::compare).orElseThrow(), 0.2);
        assertEquals(75, low.stream().max(Double::compare).orElseThrow(), 0.2);
        assertEquals(105, high.stream().min(Double::compare).orElseThrow(), 0.2);
        assertEquals(165, high.stream().max(Double::compare).orElseThrow(), 0.2);
        assertTrue(low.stream().allMatch(angle -> angle >= 15 && angle <= 75));
        assertTrue(high.stream().allMatch(angle -> angle >= 105 && angle <= 165));
        assertEquals(low.size(), high.size(), 350);
    }

    private static List<Chimera> manyChimeras(int count) {
        CloneRoll.Rules rules = rules(sure(NO_CONDITION));
        HatchInput lab = HatchInput.of(BABY, EggOrigin.LAB);
        RandomSource random = RandomSource.create(4);
        List<Chimera> chimeras = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            chimeras.add(
                    ChimeraRoll.roll(egg, species, lab, Gender.FEMALE, rules, random)
                            .orElseThrow());
        }
        return chimeras;
    }

    // The skin

    /** The eye on the side of the second half is pale blue, the other one as the artist drew it. */
    @Test
    void aTyrannosaurusChimeraHasTwoEyeColoursAlthoughItHasNoEyeBonePerSide() {
        assertFalse(rex.hasEyeBones());
        int[] plain = rex.bake(rex(null));
        for (EyeSide eye : EyeSide.values()) {
            boolean left = eye == EyeSide.LEFT;
            int[] skin = rex.bake(rex(second(ChimeraSplit.NOSE_TO_TAIL, 3, eye)));

            assertColour(PALE_BLUE, rex.iris(skin, left), "the eye of the second half: " + eye);
            assertEquals(rex.iris(plain, !left), rex.iris(skin, !left), "the other eye: " + eye);
            assertEquals(
                    rex.restOfTheEye(plain, left),
                    rex.restOfTheEye(skin, left),
                    "the pupil and the highlight: " + eye);
        }
    }

    /** Both eyes lie on one half, the front one, whichever half that is. */
    @Test
    void aSplitAcrossTheBodyStillHasTwoEyesOfTwoColours() {
        int[] plain = rex.bake(rex(null));
        Set<Boolean> heads = new HashSet<>();
        for (ChimeraSplit split : ChimeraSplit.values()) {
            for (int seed = 0; seed < 4; seed++) {
                EyeSide eye = seed % 2 == 0 ? EyeSide.LEFT : EyeSide.RIGHT;
                boolean left = eye == EyeSide.LEFT;
                int[] skin = rex.bake(rex(second(split, seed, eye)));
                String what = split + ", seed " + seed + ", " + eye;

                assertColour(PALE_BLUE, rex.iris(skin, left), what);
                assertEquals(rex.iris(plain, !left), rex.iris(skin, !left), what);
                if (split == ChimeraSplit.ACROSS) {
                    heads.add(rex.isBlueBesideTheEyes(plain, skin));
                }
            }
        }
        assertEquals(Set.of(true, false), heads, "the head is on either half");
    }

    @Test
    void withASplitFromNoseToTailTheSecondEyeIsOnTheSideOfTheSecondHalf() {
        int[] plain = rex.bake(rex(null));
        for (EyeSide eye : EyeSide.values()) {
            boolean left = eye == EyeSide.LEFT;
            for (int seed = 0; seed < 5; seed++) {
                int[] skin = rex.bake(rex(second(ChimeraSplit.NOSE_TO_TAIL, seed, eye)));
                String what = eye + ", seed " + seed;
                double onItsSide = rex.changed(plain, skin, left);
                double onTheOther = rex.changed(plain, skin, !left);
                assertTrue(onItsSide > 0.9, what + ": " + onItsSide + " of its side is blue");
                assertTrue(onTheOther < 0.1, what + ": " + onTheOther + " of the other side");
            }
        }
    }

    /** The stripes of an abundant second half grow there alone: the main half stays as it was. */
    @Test
    void anAbundantSecondHalfGrowsOnlyInsideItsHalf() {
        PigmentCondition abundant = PigmentCondition.ABUNDANT;
        PigmentGenes genes = PigmentGenes.NORMAL.with(PigmentGene.CELLS, abundant, abundant);
        int[] painted = rex.bake(rex(abundant(genes, 0)));

        int[] grown = rex.bake(rex(abundant(genes, 1)));

        double onItsSide = rex.changed(painted, grown, true);
        double onTheOther = rex.changed(painted, grown, false);
        assertTrue(onItsSide > 0.05, onItsSide + " of the second half has new stripes");
        assertTrue(onTheOther < 0.005, onTheOther + " of the main half changed");
    }

    private static Chimera abundant(PigmentGenes genes, double growth) {
        return new Chimera(
                Map.of(),
                genes,
                new HalfLook(1, 21, Optional.empty(), growth),
                ChimeraSplit.NOSE_TO_TAIL,
                0,
                PALE_BLUE,
                EyeSide.LEFT);
    }

    /** A normal second half in blue. */
    private static Chimera second(ChimeraSplit split, long seed, EyeSide eye) {
        Map<VariantLayer, LayerColour> blue = new HashMap<>();
        for (String layer : REX_LAYERS) {
            blue.put(VariantLayer.ownSet(layer), LayerColour.of(0x2040C0));
        }
        return new Chimera(
                blue,
                PigmentGenes.NORMAL,
                new HalfLook(0.8, seed, Optional.empty(), 0),
                split,
                split == ChimeraSplit.SLANTED ? 40 : 0,
                PALE_BLUE,
                eye);
    }

    /** A male in the colours of the artist, with this second half or with none. */
    private static DinoData rex(@Nullable Chimera second) {
        CloneVariation male =
                new CloneVariation(
                        Map.of(),
                        1,
                        Optional.of(Gender.MALE),
                        RiskBehaviour.NONE,
                        Map.of(),
                        Map.of());
        HalfLook main = new HalfLook(0.7, 77, Optional.empty(), 0);
        return withLook(
                egg.withVariation(male),
                new PigmentLook(main, Optional.empty(), Optional.ofNullable(second)));
    }

    private static void assertColour(int expected, int actual, String what) {
        for (int shift = 0; shift <= 16; shift += 8) {
            assertEquals(
                    expected >> shift & 0xFF,
                    actual >> shift & 0xFF,
                    2,
                    "%s: %06X, not %06X".formatted(what, actual, expected));
        }
    }

    // The young

    @Test
    void aChimeraPassesOnTheCopiesOfItsMainHalf() {
        PigmentCondition albino = PigmentCondition.ALBINO;
        PigmentCondition cyan = PigmentCondition.CYAN;
        Chimera second =
                new Chimera(
                        Map.of(),
                        PigmentGenes.NORMAL.with(PigmentGene.YELLOW, cyan, cyan),
                        HalfLook.NONE,
                        ChimeraSplit.ACROSS,
                        0,
                        0x8EDBEE,
                        EyeSide.LEFT);
        DinoData chimera =
                withLook(
                        egg.withPigment(PigmentGenes.NORMAL.with(PigmentGene.DARK, albino, albino)),
                        new PigmentLook(HalfLook.NONE, Optional.empty(), Optional.of(second)));
        for (int seed = 0; seed < 40; seed++) {
            DinoData young =
                    CloneRoll.bredYoung(
                            chimera,
                            chimera,
                            species,
                            BABY,
                            rules(rates(NO_CONDITION, 0, 0.2)),
                            RandomSource.create(seed));
            assertEquals(List.of(albino), young.pigment().shown(), "seed " + seed);
            assertEquals(Optional.empty(), young.variation().pigmentLook().chimera());
        }
    }

    /**
     * Two parents that each carry one copy of albino: both halves draw one copy from each of them,
     * and each half for itself. The chances of a lab clone count for neither.
     */
    @Test
    void aNestChimeraDrawsItsSecondHalfFromTheSameTwoParents() {
        PigmentCondition albino = PigmentCondition.ALBINO;
        PigmentCondition ino = PigmentCondition.INO;
        DinoData mother =
                egg.withPigment(
                        PigmentGenes.NORMAL.with(
                                PigmentGene.DARK, albino, PigmentCondition.NORMAL));
        DinoData father = egg.withPigment(PigmentGenes.NORMAL.with(PigmentGene.DARK, albino, ino));
        Set<List<PigmentCondition>> mains = new HashSet<>();
        Set<List<PigmentCondition>> seconds = new HashSet<>();
        int different = 0;
        for (int seed = 0; seed < 300; seed++) {
            DinoData young =
                    CloneRoll.bredYoung(
                            mother,
                            father,
                            species,
                            BABY,
                            rules(sure(new double[] {1, 0, 1, 0, 1, 0, 1, 0})),
                            RandomSource.create(seed * 7_919));
            PigmentGenes.Copies main = young.pigment().copies(PigmentGene.DARK);
            PigmentGenes ofSecond = chimeraOf(young).genes();
            PigmentGenes.Copies second = ofSecond.copies(PigmentGene.DARK);
            mains.add(List.of(main.first(), main.second()));
            seconds.add(List.of(second.first(), second.second()));
            different += main.equals(second) ? 0 : 1;
            assertEquals(PigmentCondition.NORMAL, ofSecond.shown(PigmentGene.CELLS), "" + seed);
        }
        Set<List<PigmentCondition>> all =
                Set.of(
                        List.of(albino, albino),
                        List.of(albino, ino),
                        List.of(PigmentCondition.NORMAL, albino),
                        List.of(PigmentCondition.NORMAL, ino));
        assertEquals(all, mains);
        assertEquals(all, seconds);
        assertEquals(225, different, 35, "of 300 young have halves of other copies");
    }

    /** Only a test hatches a nest egg with no known parents: its own copies stand for both. */
    @Test
    void aNestEggWithNoKnownParentsUsesItsOwnCopies() {
        PigmentCondition albino = PigmentCondition.ALBINO;
        DinoData albinoEgg =
                egg.withPigment(PigmentGenes.NORMAL.with(PigmentGene.DARK, albino, albino));
        for (int seed = 0; seed < 20; seed++) {
            HatchInput nest = HatchInput.of(BABY, EggOrigin.NEST);
            DinoData young = hatch(albinoEgg, nest, sure(NO_CONDITION), seed);
            assertEquals(List.of(albino), chimeraOf(young).genes().shown(), "seed " + seed);
        }
    }

    // Set-up

    private static Chimera chimeraOf(DinoData animal) {
        return animal.variation().pigmentLook().chimera().orElseThrow();
    }

    private static DinoData lab(PigmentRates rates, long seed) {
        return hatch(egg, HatchInput.of(BABY, EggOrigin.LAB), rates, seed);
    }

    private static DinoData hatch(DinoData egg, HatchInput input, PigmentRates rates, long seed) {
        return CloneRoll.roll(egg, species, input, rules(rates), RandomSource.create(seed));
    }

    private static CloneRoll.Rules rules(PigmentRates rates) {
        return new CloneRoll.Rules(
                ChimeraRollTest::rows,
                new CloneRoll.Numbers(
                        EditGates.DEFAULTS,
                        RiskCoefficients.DEFAULTS,
                        ColourGates.DEFAULTS,
                        0,
                        rates),
                type -> false);
    }

    /** Rates with which each egg is a chimera. */
    private static PigmentRates sure(double[] tiers) {
        return rates(tiers, 1, 0.2);
    }

    private static PigmentRates rates(double[] tiers, double chimera, double patchwork) {
        return new PigmentRates(
                tiers[0], tiers[1], tiers[2], tiers[3], tiers[4], tiers[5], tiers[6], tiers[7], 0,
                0, 0.6, 1, 0.2, 1, 0.02, 10, 2, 10, 40, 0.333, chimera, patchwork, 0, 0, 0, 0, 0);
    }

    private static List<SpeciesLayers.Layer> rows(
            SkinSet set, @Nullable Identifier model, Gender sex) {
        List<SpeciesLayers.Layer> rows = new ArrayList<>();
        rows.add(LookRowsTest.row("base"));
        rows.add(LookRowsTest.row("belly"));
        rows.add(LookRowsTest.row(set.id().equals(SORNA) ? "stripes" : "back"));
        rows.add(LookRowsTest.row("eyes"));
        if (sex == Gender.MALE && !set.id().equals(SORNA)) {
            rows.add(LookRowsTest.row("blue"));
        }
        return rows;
    }

    private static SpeciesData species() {
        List<Palette.Layer> palettes = new ArrayList<>();
        int hue = 0;
        for (String set : List.of("", SORNA)) {
            for (String layer : List.of("base", "belly", "back", "stripes", "blue")) {
                Palette palette =
                        new Palette(
                                new InclusiveRange<>(hue, hue + 30),
                                new InclusiveRange<>(30, 70),
                                new InclusiveRange<>(20, 70),
                                10);
                palettes.add(
                        new Palette.Layer(
                                new VariantLayer(set, layer), List.of(palette), Optional.empty()));
                hue += 30;
            }
        }
        SpeciesData.Variant sorna = new SpeciesData.Variant(SORNA, "forest", SORNA);
        return SpeciesDataCodecTest.full()
                .withLook(new SpeciesData.Look(Optional.empty(), List.of(sorna), palettes));
    }
}
