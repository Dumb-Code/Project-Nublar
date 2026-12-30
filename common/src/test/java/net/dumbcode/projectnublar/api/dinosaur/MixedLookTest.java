package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import it.unimi.dsi.fastutil.HashCommon;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesLayers.Kind;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.config.EditGates;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.levelgen.SingleThreadedRandomSource;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * {@link MixedLook}: which part of its look a young takes from which parent. The rows are written
 * here. The raptor is that of {@link LookRowsTest}: only its crest and its head quills have a file
 * for the other model. Every body layer of the Brachiosaurus has one. The two Gallimimus sets share
 * one model, and their males and females have other rows. The horse stands in for all of them.
 */
class MixedLookTest {
    /**
     * Two skin sets with a model each. The Nublar male has blue; Sorna red lies under the belly.
     */
    static final LookRows.Fitted BRACHIOSAURUS = MixedLookTest::brachiosaurusRows;

    private static final int YOUNG = 400;
    private static final UUID DRIVE_ID = UUID.fromString("00000000-0000-0000-0000-00000000d016");

    private static List<SkinSet> twoSets;
    private static List<SkinSet> gallimimusSets;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
        twoSets = LookRowsTest.setsOf(LookRowsTest.SORNA);
        gallimimusSets = LookRowsTest.setsOf(new SpeciesData.Variant("jw", "badlands", "jw"));
    }

    // The three body groups

    @Test
    void eachBodyGroupComesWholeFromOneParent() {
        DinoData mother = whole("sorna", Gender.FEMALE);
        DinoData father = whole("", Gender.MALE);

        // Base Nublar, belly Sorna, pattern Nublar; the three detail colours of the father.
        Phenotype young =
                brachiosaurus(
                        mother,
                        father,
                        Gender.MALE,
                        draws(false, true, false, false, false, false));

        assertEquals(Optional.of(""), young.variant());
        assertEquals("", fixed(young).get("base"));
        assertEquals(List.of(sorna("belly"), nublar("back"), nublar("blue")), order(young));
        for (int seed = 0; seed < YOUNG; seed++) {
            Phenotype other = brachiosaurus(mother, father, Gender.MALE, randomOf(seed));
            Set<VariantLayer> pattern = new HashSet<>(drawnOrder(other, Gender.MALE));
            assertTrue(pattern.removeIf(layer -> layer.layer().equals("belly")), "no belly");
            assertTrue(
                    pattern.equals(Set.of(nublar("back"), nublar("blue")))
                            || pattern.equals(Set.of(sorna("red"), sorna("stripes"))),
                    "seed " + seed + ": " + pattern);
        }
    }

    @Test
    void theModelIsThatOfTheBaseParent() {
        DinoData mother = whole("sorna", Gender.FEMALE);
        DinoData father = whole("", Gender.MALE);

        Phenotype ofMother =
                brachiosaurus(
                        mother, father, Gender.MALE, draws(true, false, false, true, true, true));
        Phenotype ofFather =
                brachiosaurus(
                        mother, father, Gender.MALE, draws(false, true, true, true, true, true));

        assertEquals(Optional.of("sorna"), ofMother.variant());
        assertEquals("sorna", fixed(ofMother).get("base"));
        assertEquals(Optional.of(""), ofFather.variant());
        assertEquals("", fixed(ofFather).get("base"));
    }

    /** The female Nublar set has no blue, so no daughter gets it from her father. */
    @Test
    void aFemaleYoungMixesTheFemaleRows() {
        DinoData mother = whole("sorna", Gender.FEMALE);
        DinoData father = whole("", Gender.MALE);

        Phenotype young =
                brachiosaurus(
                        mother, father, Gender.FEMALE, draws(true, true, false, true, true, true));

        assertEquals(Optional.of("sorna"), young.variant());
        assertEquals(List.of(sorna("belly"), nublar("back")), order(young));
        for (int seed = 0; seed < YOUNG; seed++) {
            Phenotype other = brachiosaurus(mother, father, Gender.FEMALE, randomOf(seed));
            assertFalse(drawnOrder(other, Gender.FEMALE).contains(nublar("blue")), "seed " + seed);
        }
    }

    @Test
    void overFourHundredYoungEveryCombinationOfBaseBellyAndPatternComes() {
        DinoData mother = whole("", Gender.FEMALE);
        DinoData father = whole("sorna", Gender.MALE);
        for (Gender sex : Gender.values()) {
            Set<List<String>> seen = new HashSet<>();
            for (int seed = 0; seed < YOUNG; seed++) {
                Phenotype young = brachiosaurus(mother, father, sex, randomOf(seed));
                List<VariantLayer> order = drawnOrder(young, sex);
                seen.add(
                        List.of(
                                young.modelVariant(),
                                setOf("belly", order),
                                order.contains(nublar("back")) ? "" : "sorna"));
            }
            assertEquals(8, seen.size(), sex + ": " + seen);
        }
    }

    // Parents of one look

    /** A named variant and its genes are the animal's own: the young has the skin alone. */
    @Test
    void twoParentsOfOneLookGiveThatLook() {
        LayerPicks mixed =
                new LayerPicks(
                        Map.of("base", "", "eyes", "sorna"),
                        List.of(sorna("stripes"), nublar("belly")));
        Phenotype named =
                new Phenotype(
                        Optional.of(""),
                        Optional.of("alpha"),
                        Optional.of(mixed),
                        Map.of(Genes.byName("aggression"), 20.0));
        Phenotype plain = new Phenotype(Optional.of(""), Optional.empty(), Optional.of(mixed));

        for (int seed = 0; seed < 20; seed++) {
            for (Gender sex : Gender.values()) {
                assertEquals(
                        plain,
                        brachiosaurus(
                                animal(named, Gender.FEMALE),
                                animal(plain, Gender.MALE),
                                sex,
                                randomOf(seed)));
                assertEquals(
                        pick("sorna"),
                        brachiosaurus(
                                whole("sorna", Gender.FEMALE),
                                whole("sorna", Gender.MALE),
                                sex,
                                randomOf(seed)));
                assertEquals(
                        Phenotype.NONE,
                        brachiosaurus(
                                animal(Phenotype.NONE, Gender.FEMALE),
                                animal(Phenotype.NONE, Gender.MALE),
                                sex,
                                randomOf(seed)),
                        "two animals with no saved set");
            }
        }
    }

    /** A young that takes every part from one side is a plain animal of that set. */
    @Test
    void aYoungWithEveryPartOfOneSetHasNoLayerPicks() {
        DinoData mother = whole("sorna", Gender.FEMALE);
        DinoData father = whole("", Gender.MALE);

        assertEquals(
                pick("sorna"),
                brachiosaurus(
                        mother, father, Gender.MALE, draws(true, true, true, true, true, true)));
        assertEquals(
                pick(""),
                raptor(
                        whole("", Gender.FEMALE),
                        whole("sorna", Gender.MALE),
                        Gender.MALE,
                        draws(true, true, true, true, true, true)));
        assertNotEquals(
                pick("sorna"),
                brachiosaurus(
                        mother, father, Gender.MALE, draws(true, true, true, true, false, true)),
                "one detail colour of the father");
    }

    // The raptor

    /**
     * The body, the crest and the head quills are one roll each. The belly and the stripes have a
     * file for their own model only, so they stay with the body.
     */
    @Test
    void aMaleRaptorYoungCanHaveEachOfTheEightCombinationsOfBodyCrestAndHeadQuills() {
        DinoData nublarFemale = whole("", Gender.FEMALE);
        DinoData sornaMale = whole("sorna", Gender.MALE);
        DinoData sornaFemale = whole("sorna", Gender.FEMALE);
        DinoData nublarMale = whole("", Gender.MALE);
        Set<Phenotype> looks = new HashSet<>();
        for (boolean sornaBody : new boolean[] {false, true}) {
            for (boolean sornaCrest : new boolean[] {false, true}) {
                for (boolean quills : new boolean[] {false, true}) {
                    Phenotype young =
                            raptor(
                                    nublarFemale,
                                    sornaMale,
                                    Gender.MALE,
                                    draws(!sornaBody, true, true, !sornaCrest, !quills, true));

                    assertRaptor(young, sornaBody, sornaCrest, quills);
                    assertEquals(EditVerdict.OK, checkRaptor(young, Gender.MALE), "" + young);
                    looks.add(young.withLayers(young.layers().map(this::withNoEyes).orElse(null)));
                    // The other way round: a Sorna mother shows no quills and passes them on.
                    assertRaptor(
                            raptor(
                                    sornaFemale,
                                    nublarMale,
                                    Gender.MALE,
                                    draws(sornaBody, true, true, sornaCrest, quills, true)),
                            sornaBody,
                            sornaCrest,
                            quills);
                }
            }
        }
        assertEquals(8, looks.size(), looks.toString());
    }

    private LayerPicks withNoEyes(LayerPicks picks) {
        return new LayerPicks(Map.of(), picks.order());
    }

    /** The crest of the own body is painted in the body, so it is no layer of the order. */
    private static void assertRaptor(
            Phenotype young, boolean sornaBody, boolean sornaCrest, boolean quills) {
        String body = sornaBody ? "sorna" : "";
        List<VariantLayer> expected = new ArrayList<>();
        expected.add(new VariantLayer(body, "belly"));
        expected.add(new VariantLayer(body, "stripes"));
        if (sornaBody && quills) {
            expected.add(sorna("quills"));
        }
        if (sornaBody != sornaCrest) {
            expected.add(new VariantLayer(sornaCrest ? "sorna" : "", "crest"));
        }
        if (!sornaBody && quills) {
            expected.add(sorna("quills"));
        }
        assertEquals(Optional.of(body), young.variant());
        assertEquals(Set.copyOf(expected), Set.copyOf(raptorOrder(young, Gender.MALE)), "" + young);
        assertEquals(expected.size(), raptorOrder(young, Gender.MALE).size());
        assertEquals(expected.subList(0, 2), raptorOrder(young, Gender.MALE).subList(0, 2));
    }

    @Test
    void aFemaleRaptorYoungHasNoQuills() {
        for (int seed = 0; seed < YOUNG; seed++) {
            Phenotype young =
                    raptor(
                            whole("sorna", Gender.FEMALE),
                            animal(withQuills(), Gender.MALE),
                            Gender.FEMALE,
                            randomOf(seed));
            assertFalse(raptorOrder(young, Gender.FEMALE).contains(sorna("quills")), "" + seed);
            assertEquals(EditVerdict.OK, checkRaptor(young, Gender.FEMALE), "seed " + seed);
        }
        // Two males of one look: the daughter still has only rows of a female.
        Phenotype young =
                raptor(
                        animal(withQuills(), Gender.MALE),
                        animal(withQuills(), Gender.MALE),
                        Gender.FEMALE,
                        randomOf(1));
        assertEquals(pick(""), young);
    }

    /**
     * Only head quills have a row. A saved look can still name another layer, such as one of a data
     * pack that is gone: no young takes it.
     */
    @Test
    void noYoungHasArmQuills() {
        VariantLayer armQuills = sorna("armquills");
        LayerPicks saved =
                new LayerPicks(Map.of(), List.of(sorna("belly"), sorna("stripes"), armQuills));
        DinoData father = animal(pick("sorna").withLayers(saved), Gender.MALE);
        Set<String> names = new HashSet<>();
        for (int seed = 0; seed < YOUNG; seed++) {
            for (Gender sex : Gender.values()) {
                for (DinoData mother :
                        List.of(
                                whole("", Gender.FEMALE),
                                whole("sorna", Gender.FEMALE),
                                animal(pick("sorna").withLayers(saved), Gender.FEMALE))) {
                    raptorOrder(raptor(mother, father, sex, randomOf(seed)), sex)
                            .forEach(layer -> names.add(layer.layer()));
                }
            }
        }
        assertEquals(Set.of("belly", "stripes", "crest", "quills"), names);
    }

    /** The mother shows the Sorna crest on a Nublar body. Her Sorna sons have it in the body. */
    @Test
    void aParentPassesOnTheCrestThatItShows() {
        LayerPicks sornaCrest =
                new LayerPicks(
                        Map.of(), List.of(nublar("belly"), nublar("stripes"), sorna("crest")));
        DinoData mother = animal(pick("").withLayers(sornaCrest), Gender.FEMALE);
        DinoData nublar = whole("", Gender.MALE);
        DinoData sorna = whole("sorna", Gender.MALE);

        assertEquals(
                List.of(nublar("belly"), nublar("stripes"), sorna("crest")),
                order(
                        raptor(
                                mother,
                                nublar,
                                Gender.MALE,
                                draws(false, false, false, true, true, true))));
        assertEquals(
                pick("sorna"),
                raptor(mother, sorna, Gender.MALE, draws(false, false, false, true, false, false)));
    }

    /** A father with the stripes of both sets passes on both with his pattern. */
    @Test
    void theStripesOfTwoSetsStayTogetherInAYoung() {
        var rows = new SpeciesLayers.OfSpecies(Constants.modLoc("velociraptor"));
        List<VariantLayer> both = List.of(nublar("belly"), nublar("stripes"), sorna("stripes"));
        DinoData father = animal(pick("").withLayers(new LayerPicks(Map.of(), both)), Gender.MALE);
        DinoData mother = whole("", Gender.FEMALE);
        Set<List<VariantLayer>> orders = new HashSet<>();
        for (int seed = 0; seed < YOUNG; seed++) {
            Phenotype young =
                    MixedLook.ofParents(rows, twoSets, mother, father, Gender.MALE, randomOf(seed));
            orders.add(young.layers().map(LayerPicks::order).orElse(List.of()));
        }
        assertEquals(
                Set.of(List.<VariantLayer>of(), both),
                orders,
                "a young is a whole animal, or has the pattern of the father");
    }

    // A parent of the other sex

    /**
     * The male and the female of a set have other pattern rows. A son of a JW mother gets the rows
     * of the JW male, with the layer that has the role of his belly.
     */
    @Test
    void aSonOfAnotherSetsMotherGetsTheMalePatternRowsOfThatSet() {
        DinoData mother = whole("jw", Gender.FEMALE);
        DinoData father = whole("", Gender.MALE);

        Phenotype pattern =
                gallimimus(mother, father, Gender.MALE, draws(false, false, true, false));
        Phenotype belly = gallimimus(mother, father, Gender.MALE, draws(false, true, false, false));
        Phenotype daughter =
                gallimimus(
                        whole("", Gender.FEMALE),
                        whole("jw", Gender.MALE),
                        Gender.FEMALE,
                        draws(true, false, false, true));

        assertEquals(
                List.of(jw("lighter-color"), nublar("belly"), jw("body-spots")), order(pattern));
        assertEquals(List.of(nublar("speckle"), jw("white"), nublar("body-stripes")), order(belly));
        assertEquals(List.of(jw("darker-color"), jw("belly"), jw("stripes")), order(daughter));
    }

    /** Both sexes of the base set have the body stripes, and this mother has them off. */
    @Test
    void aRowThatTheMotherHasOffStaysOff() {
        LayerPicks noStripes = new LayerPicks(Map.of(), List.of(nublar("peach"), nublar("belly")));
        DinoData mother = animal(pick("").withLayers(noStripes), Gender.FEMALE);
        LayerPicks noBelly = new LayerPicks(Map.of(), List.of(nublar("body-stripes")));
        DinoData bare = animal(pick("").withLayers(noBelly), Gender.FEMALE);
        DinoData father = whole("jw", Gender.MALE);

        assertEquals(
                List.of(nublar("speckle"), nublar("belly")),
                order(gallimimus(mother, father, Gender.MALE, draws(true, true, true, true))));
        assertEquals(
                List.of(nublar("speckle"), nublar("body-stripes")),
                order(gallimimus(bare, father, Gender.MALE, draws(true, true, true, true))));
    }

    /**
     * A male Triceratops has no belly row. His daughter still gets the belly of his set, and a son
     * gets none from his mother.
     */
    @Test
    void aRowThatOnlyTheOtherSexHasComesWithTheSetOfTheParent() {
        var rows = new SpeciesLayers.OfSpecies(Constants.modLoc("triceratops"));
        DinoData mother = whole("jw", Gender.FEMALE);
        DinoData father = whole("", Gender.MALE);

        Phenotype daughter =
                MixedLook.ofParents(
                        rows,
                        gallimimusSets,
                        mother,
                        father,
                        Gender.FEMALE,
                        draws(true, false, true, true, true, true, true, true));
        Phenotype son =
                MixedLook.ofParents(
                        rows,
                        gallimimusSets,
                        mother,
                        father,
                        Gender.MALE,
                        draws(false, true, false, false, false, false, false, false));

        assertEquals(List.of(nublar("belly"), jw("osteoderms")), order(daughter));
        assertEquals(pick(""), son);
    }

    /**
     * A father with the stripes of both sets gives his daughter both, with the back and the feet
     * that only the females of the two sets have.
     */
    @Test
    void aDaughterGetsTheStripesOfBothSetsFromHerFather() {
        var rows = new SpeciesLayers.OfSpecies(Constants.modLoc("velociraptor"));
        LayerPicks both =
                new LayerPicks(
                        Map.of(), List.of(nublar("belly"), nublar("stripes"), sorna("stripes")));
        DinoData father = animal(pick("").withLayers(both), Gender.MALE);
        DinoData mother = whole("", Gender.FEMALE);
        Set<List<VariantLayer>> orders = new HashSet<>();
        for (int seed = 0; seed < YOUNG; seed++) {
            Phenotype young =
                    MixedLook.ofParents(
                            rows, twoSets, mother, father, Gender.FEMALE, randomOf(seed));
            orders.add(young.layers().map(LayerPicks::order).orElse(List.of()));
        }
        assertEquals(
                Set.of(
                        List.<VariantLayer>of(),
                        List.of(
                                nublar("belly"),
                                nublar("back"),
                                nublar("stripes"),
                                sorna("stripes"),
                                sorna("feet"))),
                orders,
                "a young is a whole animal, or has the pattern of the father");
    }

    // A clone of the sex that the player did not pick

    /**
     * The player put the Nublar feet on a male with Sorna stripes. Only the Sorna female has feet
     * in her set, so the female clone gets hers too: two layers with one name.
     */
    @Test
    void aCloneOfTheOtherSexKeepsTwoLayersOfOneName() {
        var rows = new SpeciesLayers.OfSpecies(Constants.modLoc("velociraptor"));
        List<VariantLayer> male = List.of(nublar("belly"), nublar("feet"), sorna("stripes"));

        assertEquals(
                List.of(
                        nublar("belly"),
                        nublar("back"),
                        nublar("feet"),
                        sorna("stripes"),
                        sorna("feet")),
                order(MixedLook.forSex(rows, twoSets, picked(male), Gender.FEMALE)));
    }

    /** The yellow of the Nublar male gives way to the back of the female, at the place of hers. */
    @Test
    void aCloneOfTheOtherSexHasTheRowsOfItsOwnSex() {
        var rows = new SpeciesLayers.OfSpecies(Constants.modLoc("velociraptor"));
        List<VariantLayer> male =
                List.of(nublar("belly"), nublar("yellow"), nublar("stripes"), nublar("head"));

        assertEquals(
                List.of(nublar("belly"), nublar("back"), nublar("stripes"), nublar("head")),
                order(MixedLook.forSex(rows, twoSets, picked(male), Gender.FEMALE)));
    }

    /** Both sexes of the base set have the body stripes and a belly. */
    @Test
    void aLayerThatThePlayerHasOffStaysOffForBothSexes() {
        assertEquals(
                List.of(nublar("peach"), nublar("belly")),
                order(
                        MixedLook.forSex(
                                MixedLookTest::gallimimusRows,
                                gallimimusSets,
                                picked(List.of(nublar("speckle"), nublar("belly"))),
                                Gender.FEMALE)));
        assertEquals(
                List.of(nublar("peach"), nublar("body-stripes")),
                order(
                        MixedLook.forSex(
                                MixedLookTest::gallimimusRows,
                                gallimimusSets,
                                picked(List.of(nublar("speckle"), nublar("body-stripes"))),
                                Gender.FEMALE)));
    }

    /** The white of the JW male is a belly too, so the female has one belly: that of her set. */
    @Test
    void eachLayerOfTheOtherSexGivesWayToThoseOfItsOwnSet() {
        assertEquals(
                List.of(nublar("peach"), jw("belly"), nublar("body-stripes")),
                order(
                        MixedLook.forSex(
                                MixedLookTest::gallimimusRows,
                                gallimimusSets,
                                picked(
                                        List.of(
                                                nublar("speckle"),
                                                jw("white"),
                                                nublar("body-stripes"))),
                                Gender.FEMALE)));
    }

    @Test
    void theLookOfTheSexThatThePlayerPickedStaysTheSameObject() {
        DinoData egg = picked(List.of(nublar("speckle"), nublar("belly")));
        DinoData whole = DefaultBase.cleanGenome(EntityTypes.HORSE);
        LookRows.Fitted rows = MixedLookTest::gallimimusRows;

        assertSame(
                egg.lookChoices().phenotype(),
                MixedLook.forSex(rows, gallimimusSets, egg, Gender.MALE));
        DinoData unsureWhole = whole.withGenderChoice(GenderChoice.MALE, false);
        assertSame(
                unsureWhole.lookChoices().phenotype(),
                MixedLook.forSex(rows, gallimimusSets, unsureWhole, Gender.FEMALE));
    }

    /** An egg with these layers, for a male that is not sure. */
    private static DinoData picked(List<VariantLayer> order) {
        Phenotype look = pick("").withLayers(new LayerPicks(Map.of(), order));
        return DefaultBase.cleanGenome(EntityTypes.HORSE)
                .withLookChoices(
                        new LookChoices(look, Optional.empty(), Optional.empty(), List.of()))
                .withGenderChoice(GenderChoice.MALE, false);
    }

    /**
     * A Sequencer look can have the base of Sorna on the Nublar model. The young of such a mother
     * has both, and her sons the head quills of the Sorna male.
     */
    @Test
    void theBaseOfAMixedParentStaysOnItsModel() {
        LayerPicks sornaBase =
                new LayerPicks(
                        Map.of("base", "sorna"), List.of(nublar("belly"), nublar("stripes")));
        DinoData mother = animal(pick("").withLayers(sornaBase), Gender.FEMALE);
        DinoData father = whole("", Gender.MALE);
        LookRows.Fitted everyLayerFits =
                (set, model, sex) -> {
                    List<SpeciesLayers.Layer> rows = new ArrayList<>();
                    for (String name : List.of("base", "belly", "stripes")) {
                        rows.add(LookRowsTest.row(name));
                    }
                    if (sex == Gender.MALE && set.id().equals("sorna")) {
                        rows.add(quills());
                    }
                    return rows;
                };

        Phenotype son =
                MixedLook.ofParents(
                        everyLayerFits,
                        twoSets,
                        mother,
                        father,
                        Gender.MALE,
                        draws(true, true, true, true));

        assertEquals(Optional.of(""), son.variant());
        assertEquals(Map.of("base", "sorna"), fixed(son));
        assertEquals(List.of(nublar("belly"), nublar("stripes"), sorna("quills")), order(son));
        // With the rows of the test raptor the Sorna base has no file for the Nublar model.
        assertEquals("", fixed(raptorWithSornaEyes(mother)).get("base"));
    }

    private static Phenotype raptorWithSornaEyes(DinoData mother) {
        return raptor(
                mother,
                whole("sorna", Gender.MALE),
                Gender.MALE,
                draws(true, true, true, true, true, false));
    }

    // Files and order

    /** The Sorna belly and stripes of the raptor have no file for the Nublar model. */
    @Test
    void aLayerWithNoFittedFileForTheYoungsModelStaysWithTheBaseSet() {
        Phenotype young =
                raptor(
                        whole("", Gender.FEMALE),
                        whole("sorna", Gender.MALE),
                        Gender.MALE,
                        draws(true, false, false, true, false, true));

        assertEquals(Optional.of(""), young.variant());
        assertEquals(List.of(nublar("belly"), nublar("stripes"), sorna("quills")), order(young));
    }

    @Test
    void aLayerPaintedUnderTheBellyIsOrderedUnderIt() {
        DinoData mother = whole("", Gender.FEMALE);
        DinoData father = whole("sorna", Gender.MALE);

        Phenotype sornaPattern =
                brachiosaurus(
                        mother, father, Gender.MALE, draws(true, true, false, true, true, true));
        Phenotype sornaBelly =
                brachiosaurus(
                        mother, father, Gender.MALE, draws(true, false, true, true, true, true));

        assertEquals(List.of(sorna("red"), nublar("belly"), sorna("stripes")), order(sornaPattern));
        assertEquals(List.of(sorna("belly"), nublar("back"), nublar("blue")), order(sornaBelly));
    }

    /** The stripes of this Sorna male lie over his quills, also on a body with another belly. */
    @Test
    void aTraitKeepsItsPlaceAmongThePatternLayersOfItsSet() {
        LookRows.Fitted rows =
                (set, model, sex) ->
                        set.id().isEmpty()
                                ? List.of(LookRowsTest.row("belly"), LookRowsTest.row("back"))
                                : List.of(
                                        LookRowsTest.row("red"),
                                        LookRowsTest.row("belly"),
                                        quills(),
                                        LookRowsTest.row("stripes"));
        DinoData mother = whole("", Gender.FEMALE);
        DinoData father = whole("sorna", Gender.MALE);

        Phenotype nublarBelly =
                MixedLook.ofParents(
                        rows,
                        twoSets,
                        mother,
                        father,
                        Gender.MALE,
                        draws(false, true, false, false));
        Phenotype nublarPattern =
                MixedLook.ofParents(
                        rows,
                        twoSets,
                        mother,
                        father,
                        Gender.MALE,
                        draws(false, false, true, false));

        assertEquals(
                List.of(sorna("red"), nublar("belly"), sorna("quills"), sorna("stripes")),
                order(nublarBelly));
        assertEquals(
                List.of(sorna("belly"), nublar("back"), sorna("quills")), order(nublarPattern));
        assertEquals(
                pick("sorna"),
                MixedLook.ofParents(
                        rows,
                        twoSets,
                        mother,
                        father,
                        Gender.MALE,
                        draws(false, false, false, false)));
    }

    /** A Sequencer look has its own order of the pattern layers: a son takes it from his father. */
    @Test
    void theOrderOfThePatternComesFromAParentOfTheSameSex() {
        LayerPicks turned =
                new LayerPicks(Map.of(), List.of(nublar("blue"), nublar("belly"), nublar("back")));
        DinoData father = animal(pick("").withLayers(turned), Gender.MALE);

        Phenotype young =
                brachiosaurus(
                        whole("sorna", Gender.FEMALE),
                        father,
                        Gender.MALE,
                        draws(true, true, false, true, true, true));

        assertEquals(List.of(sorna("belly"), nublar("blue"), nublar("back")), order(young));
    }

    // Details

    @Test
    void theMixedDetailColourNamesItsSourceSet() {
        DinoData mother = whole("sorna", Gender.FEMALE);
        DinoData father = whole("", Gender.MALE);

        // One roll each for the eyes, the mouth and the toes.
        Phenotype young =
                brachiosaurus(
                        mother, father, Gender.MALE, draws(false, false, false, true, false, true));

        assertEquals(
                Map.of("base", "", "eyes", "sorna", "mouth", "", "toes", "sorna"), fixed(young));
        assertEquals(List.of(nublar("belly"), nublar("back"), nublar("blue")), order(young));
    }

    /** A detail colour that the parent itself has from another set goes on to the young. */
    @Test
    void aDetailColourOfAMixedParentIsPassedOn() {
        LayerPicks sornaEyes =
                new LayerPicks(
                        Map.of("eyes", "sorna"),
                        List.of(nublar("belly"), nublar("back"), nublar("blue")));
        DinoData father = animal(pick("").withLayers(sornaEyes), Gender.MALE);

        Phenotype young =
                brachiosaurus(
                        whole("", Gender.FEMALE),
                        father,
                        Gender.MALE,
                        draws(true, true, true, false, false, false));

        assertEquals(Map.of("base", "", "eyes", "sorna", "mouth", "", "toes", ""), fixed(young));
    }

    /** The rows of the Sorna female have no frills, so her sons and daughters keep their own. */
    @Test
    void aDetailThatTheOtherSetLacksKeepsItsOwnColour() {
        LookRows.Fitted rows =
                (set, model, sex) ->
                        set.id().isEmpty()
                                ? List.of(LookRowsTest.row("eyes"), detail("frills"))
                                : List.of(LookRowsTest.row("eyes"));

        Phenotype young =
                MixedLook.ofParents(
                        rows,
                        gallimimusSets,
                        whole("jw", Gender.FEMALE),
                        whole("", Gender.MALE),
                        Gender.MALE,
                        draws(false, false, false, true, true));

        assertEquals(Map.of("base", "", "eyes", "jw", "frills", ""), fixed(young));
    }

    /** The horns of a Triceratops are detail rows too, but a look does not decide them. */
    @Test
    void aHornRowIsNoDetailColour() {
        var rows = new SpeciesLayers.OfSpecies(Constants.modLoc("triceratops"));

        for (int seed = 0; seed < 50; seed++) {
            Phenotype young =
                    MixedLook.ofParents(
                            rows,
                            gallimimusSets,
                            whole("jw", Gender.FEMALE),
                            whole("", Gender.MALE),
                            Gender.MALE,
                            randomOf(seed));
            if (young.layers().isPresent()) {
                assertEquals(
                        Set.of("base", "toes", "mouth", "nostrils", "eyes", "eyelids"),
                        fixed(young).keySet());
            }
        }
    }

    // Many generations

    /**
     * Animals of a herd breed on and on, with raptors of every look among them. The server accepts
     * the look of each young as a wish, so each layer that it names has a file.
     */
    @Test
    void everyYoungOfManyGenerationsHasAFileForEachLayer() {
        RandomSource random = randomOf(16);
        List<DinoData> females =
                new ArrayList<>(List.of(whole("", Gender.FEMALE), whole("sorna", Gender.FEMALE)));
        List<DinoData> males =
                new ArrayList<>(List.of(whole("", Gender.MALE), whole("sorna", Gender.MALE)));
        Set<Phenotype> looks = new HashSet<>();
        for (int young = 0; young < 1000; young++) {
            Gender sex = random.nextBoolean() ? Gender.MALE : Gender.FEMALE;
            DinoData mother = females.get(random.nextInt(females.size()));
            DinoData father = males.get(random.nextInt(males.size()));
            Phenotype look = raptor(mother, father, sex, random);
            looks.add(look);
            assertEquals(EditVerdict.OK, checkRaptor(look, sex), look + " of " + sex);
            List<DinoData> herd = sex == Gender.MALE ? males : females;
            herd.add(animal(look, sex));
            if (herd.size() > 10) {
                herd.remove(random.nextInt(herd.size()));
            }
        }
        assertTrue(looks.size() > 8, "the herd did not mix: " + looks.size());
    }

    // The young of each species

    /** A young of the test raptor of {@link LookRowsTest}. */
    private static Phenotype raptor(
            DinoData mother, DinoData father, Gender sex, RandomSource random) {
        return MixedLook.ofParents(LookRowsTest.RAPTOR_ROWS, twoSets, mother, father, sex, random);
    }

    private static Phenotype brachiosaurus(
            DinoData mother, DinoData father, Gender sex, RandomSource random) {
        return MixedLook.ofParents(BRACHIOSAURUS, twoSets, mother, father, sex, random);
    }

    private static Phenotype gallimimus(
            DinoData mother, DinoData father, Gender sex, RandomSource random) {
        return MixedLook.ofParents(
                MixedLookTest::gallimimusRows, gallimimusSets, mother, father, sex, random);
    }

    // The rows

    private static List<SpeciesLayers.Layer> brachiosaurusRows(
            SkinSet set, @Nullable Identifier model, Gender sex) {
        Identifier ownModel = set.model().map(SkinModel::files).orElse(null);
        List<SpeciesLayers.Layer> rows = new ArrayList<>();
        rows.add(LookRowsTest.row("base"));
        if (set.id().isEmpty()) {
            rows.add(LookRowsTest.row("back"));
            // The art has the back on top.
            rows.add(row("belly", Kind.BELLY, "back"));
            if (sex == Gender.MALE) {
                rows.add(LookRowsTest.row("blue"));
            }
        } else {
            rows.add(LookRowsTest.row("red"));
            rows.add(LookRowsTest.row("belly"));
            rows.add(LookRowsTest.row("stripes"));
        }
        if (ownModel == null ? model == null : ownModel.equals(model)) {
            rows.add(LookRowsTest.row("eyes"));
            rows.add(detail("mouth"));
            rows.add(detail("toes"));
        }
        return rows;
    }

    private static List<SpeciesLayers.Layer> gallimimusRows(
            SkinSet set, @Nullable Identifier model, Gender sex) {
        boolean male = sex == Gender.MALE;
        if (set.id().isEmpty()) {
            return List.of(
                    LookRowsTest.row(male ? "speckle" : "peach"),
                    LookRowsTest.row("belly"),
                    LookRowsTest.row("body-stripes"),
                    LookRowsTest.row("eyes"));
        }
        return List.of(
                LookRowsTest.row(male ? "lighter-color" : "darker-color"),
                male ? row("white", Kind.BELLY, null) : LookRowsTest.row("belly"),
                LookRowsTest.row(male ? "body-spots" : "stripes"),
                LookRowsTest.row("eyes"));
    }

    private static SpeciesLayers.Layer quills() {
        return new SpeciesLayers.Layer("quills", Kind.PATTERN, 1, null, false, "quills", List.of());
    }

    private static SpeciesLayers.Layer detail(String name) {
        return row(name, Kind.DETAIL, null);
    }

    private static SpeciesLayers.Layer row(String name, Kind kind, @Nullable String below) {
        int colourIndex = kind == Kind.DETAIL ? SpeciesLayers.FIXED : 1;
        return new SpeciesLayers.Layer(name, kind, colourIndex, below, false, null, List.of());
    }

    // Animals and looks

    /** An animal of a whole skin set. */
    static DinoData whole(String set, Gender sex) {
        return animal(pick(set), sex);
    }

    private static DinoData animal(Phenotype look, Gender sex) {
        CloneVariation rolled =
                new CloneVariation(
                        Map.of(), 1, Optional.of(sex), RiskBehaviour.NONE, Map.of(), Map.of());
        return DefaultBase.cleanGenome(EntityTypes.HORSE)
                .withLookChoices(
                        new LookChoices(look, Optional.empty(), Optional.empty(), List.of()))
                .withVariation(rolled);
    }

    private static Phenotype pick(String set) {
        return new Phenotype(Optional.of(set), Optional.empty(), Optional.empty());
    }

    /** A Nublar male with head quills. */
    private static Phenotype withQuills() {
        return pick("").withLayers(
                        new LayerPicks(
                                Map.of(),
                                List.of(nublar("belly"), nublar("stripes"), sorna("quills"))));
    }

    private static List<VariantLayer> order(Phenotype look) {
        return look.layers().orElseThrow().order();
    }

    private static Map<String, String> fixed(Phenotype look) {
        return look.layers().orElseThrow().fixedLayers();
    }

    /** What a Brachiosaurus draws over its base: its layer picks, else the rows of its set. */
    private static List<VariantLayer> drawnOrder(Phenotype look, Gender sex) {
        return drawnOrder(look, sex, BRACHIOSAURUS);
    }

    private static List<VariantLayer> raptorOrder(Phenotype look, Gender sex) {
        return drawnOrder(look, sex, LookRowsTest.RAPTOR_ROWS);
    }

    private static List<VariantLayer> drawnOrder(Phenotype look, Gender sex, LookRows.Fitted rows) {
        return look.layers()
                .map(LayerPicks::order)
                .orElseGet(() -> LookRows.defaultOrder(rows, twoSets, look.modelVariant(), sex));
    }

    private static String setOf(String name, List<VariantLayer> order) {
        return order.stream()
                .filter(layer -> layer.layer().equals(name))
                .findFirst()
                .orElseThrow()
                .variant();
    }

    private static VariantLayer nublar(String layer) {
        return VariantLayer.ownSet(layer);
    }

    private static VariantLayer sorna(String layer) {
        return new VariantLayer("sorna", layer);
    }

    private static VariantLayer jw(String layer) {
        return new VariantLayer("jw", layer);
    }

    /**
     * A random source with these draws, one for each part of the look: true takes the part from the
     * mother. A draw too many fails the test.
     */
    private static RandomSource draws(boolean... fromMother) {
        return new SingleThreadedRandomSource(0) {
            private int next;

            @Override
            public boolean nextBoolean() {
                return fromMother[this.next++];
            }
        };
    }

    /** Small seeds next to each other give nearly the same first draw, so the seed is mixed. */
    private static RandomSource randomOf(long seed) {
        return RandomSource.create(HashCommon.mix(seed));
    }

    /**
     * The server's check of a look as a wish of the player: at 100 % DNA, with a sure sex, on a
     * drive that has hatched every set.
     */
    private static EditVerdict checkRaptor(Phenotype look, Gender sex) {
        EntityType<?> base = EntityTypes.HORSE;
        DNAData sample = new DNAData();
        sample.setEntityType(base);
        sample.setDnaPercentage(1);
        DriveData drive = DriveData.EMPTY.withSample(sample).withId(DRIVE_ID);
        List<BaseSpecies.DetailLayer> eyes = new ArrayList<>();
        for (SkinSet set : twoSets) {
            drive = drive.withHatch(base, set.id());
            for (Gender each : Gender.values()) {
                eyes.add(new BaseSpecies.DetailLayer(new VariantLayer(set.id(), "eyes"), each));
            }
        }
        BaseSpecies species =
                new BaseSpecies(
                        true,
                        false,
                        false,
                        twoSets.stream().map(SkinSet::id).toList(),
                        List.of(),
                        BaseSpecies.LookLists.NONE,
                        eyes,
                        Map.of(),
                        List.of(),
                        twoSets,
                        LookRowsTest.RAPTOR_ROWS);
        DinoData wish =
                DefaultBase.cleanGenome(base)
                        .withLookChoices(
                                new LookChoices(
                                        look, Optional.empty(), Optional.empty(), List.of()))
                        .withGenderChoice(
                                sex == Gender.MALE ? GenderChoice.MALE : GenderChoice.FEMALE, true);
        return EditRules.check(
                wish, new EditContext(drive, GeneTable.current(), EditGates.DEFAULTS, species));
    }
}
