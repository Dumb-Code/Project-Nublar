package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.TestBootstrap;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * {@link LookRows}: which layers a look can have on the model that it draws. The rows are those of
 * a test raptor. Each of its sets has a model of its own with a base, a belly and stripes; its
 * crest is painted in the body, and a fitted file puts that crest on the model of another set. The
 * male Sorna raptor has head quills, with a fitted file too. Public for the tests of the Edit page.
 */
public class LookRowsTest {
    /** The Sorna set: badlands, hills and caves, on a model of its own. */
    public static final SpeciesData.Variant SORNA =
            ofOwnModel("sorna", List.of("badlands", "hills", "caves"));

    /** A third set, so that the fitted crests of two sets lie on one model. */
    public static final SpeciesData.Variant ISLA = ofOwnModel("isla", List.of("swamp"));

    /** The rows of the test raptor. */
    public static final LookRows.Fitted RAPTOR_ROWS = LookRowsTest::raptorRows;

    private static List<SkinSet> raptor;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
        raptor = setsOf(SORNA);
    }

    /** The whole raptor of each set draws its own rows, so it has one crest. */
    @Test
    void theDefaultOrderOfASetHasNoFittedOnlyRow() {
        assertEquals(
                List.of(nublar("belly"), nublar("stripes")),
                LookRows.defaultOrder(RAPTOR_ROWS, raptor, SkinSets.BASE, Gender.MALE));
        assertEquals(
                List.of(sorna("belly"), sorna("stripes"), sorna("quills")),
                LookRows.defaultOrder(RAPTOR_ROWS, raptor, "sorna", Gender.MALE));
        assertTrue(
                LookRows.available(RAPTOR_ROWS, raptor, "sorna", Gender.MALE)
                        .contains(nublar("crest")),
                "the other crest is no row at all: the test proves nothing");
    }

    /** A set has its own rows on its own model, and only the fitted ones on another. */
    @Test
    void aRowWithNoFileForTheModelIsNotAvailable() {
        assertEquals(
                List.of(
                        nublar("base"),
                        nublar("belly"),
                        nublar("stripes"),
                        sorna("quills"),
                        sorna("crest")),
                LookRows.available(RAPTOR_ROWS, raptor, SkinSets.BASE, Gender.MALE));
        assertEquals(
                List.of(
                        nublar("crest"),
                        sorna("base"),
                        sorna("belly"),
                        sorna("stripes"),
                        sorna("quills")),
                LookRows.available(RAPTOR_ROWS, raptor, "sorna", Gender.MALE));
        assertEquals(
                LookRows.available(RAPTOR_ROWS, raptor, SkinSets.BASE, Gender.MALE),
                LookRows.available(RAPTOR_ROWS, raptor, "gone", Gender.MALE),
                "a set that is gone draws the model of the base set");
    }

    /** An animal has one belly and one crest, and any number of patterns (D811). */
    @Test
    void onlyASecondLayerOfOneBodyPartReplacesTheFirstAtItsPlace() {
        BaseSpecies species = raptorFacts(setsOf(SORNA, ISLA));
        List<VariantLayer> order = List.of(nublar("belly"), sorna("crest"), nublar("stripes"));
        VariantLayer otherCrest = new VariantLayer("isla", "crest");

        assertEquals(
                List.of(nublar("belly"), otherCrest, nublar("stripes")),
                LookRows.withPick(species, order, otherCrest));
        assertEquals(
                List.of(sorna("belly"), sorna("crest"), nublar("stripes")),
                LookRows.withPick(species, order, sorna("belly")));
        assertEquals(
                List.of(nublar("belly"), sorna("crest"), nublar("stripes"), sorna("quills")),
                LookRows.withPick(species, order, sorna("quills")),
                "a new part goes on top");
        assertEquals(
                List.of(nublar("belly"), sorna("crest"), nublar("stripes"), sorna("stripes")),
                LookRows.withPick(species, order, sorna("stripes")),
                "the stripes of two sets are two layers");
    }

    /**
     * The belly of the male JW Gallimimus is called white, and the white of the male Sorna
     * Triceratops is a pattern. Facts with no rows know the name alone.
     */
    @Test
    void aBellyIsKnownByItsKind() {
        BaseSpecies gallimimus = shippedFacts("gallimimus");
        assertTrue(LookRows.isBelly(gallimimus, nublar("belly")));
        assertTrue(LookRows.isBelly(gallimimus, new VariantLayer("jw", "belly")));
        assertTrue(LookRows.isBelly(gallimimus, new VariantLayer("jw", "white")));
        assertFalse(LookRows.isBelly(gallimimus, nublar("green")));
        assertFalse(LookRows.isBelly(gallimimus, new VariantLayer("gone", "belly")));
        assertFalse(LookRows.isBelly(shippedFacts("triceratops"), sorna("white")));

        assertTrue(LookRows.isBelly(BaseSpecies.NOT_A_DINOSAUR, nublar("belly")));
        assertFalse(LookRows.isBelly(BaseSpecies.NOT_A_DINOSAUR, new VariantLayer("jw", "white")));
    }

    @Test
    void aFemaleHasNoMaleRow() {
        for (String model : List.of(SkinSets.BASE, "sorna")) {
            assertFalse(
                    LookRows.available(RAPTOR_ROWS, raptor, model, Gender.FEMALE)
                            .contains(sorna("quills")),
                    model);
            assertTrue(
                    LookRows.available(RAPTOR_ROWS, raptor, model, Gender.MALE)
                            .contains(sorna("quills")),
                    model);
        }
        assertEquals(
                List.of(sorna("belly"), sorna("stripes")),
                LookRows.defaultOrder(RAPTOR_ROWS, raptor, "sorna", Gender.FEMALE));
    }

    /**
     * The real rows of the male Tyrannosaurus and the male Gallimimus: the feet lie under the mouth
     * and the yellow under the back, and three layers lie under the belly.
     */
    @Test
    void theDefaultOrderIsTheOneThatTheArtistStacked() {
        List<SkinSet> oneSet = setsOf();

        assertEquals(
                List.of("belly", "yellow", "back", "pattern", "feet"),
                namesOf("tyrannosaurus_rex", oneSet));
        assertEquals(
                List.of("speckle", "green", "tail", "pattern", "body-stripes", "belly"),
                namesOf("gallimimus", oneSet));
    }

    /**
     * Only two of the seven species have a {@code base} row, but each set has a base file for its
     * own model. On the model of another set it needs a fitted one.
     */
    @Test
    void everySetHasABaseOnItsOwnModelOnly() {
        LookRows.Fitted triceratops = new SpeciesLayers.OfSpecies(Constants.modLoc("triceratops"));

        List<VariantLayer> onTheSpeciesModel =
                LookRows.available(triceratops, raptor, SkinSets.BASE, Gender.FEMALE);

        assertEquals(nublar("base"), onTheSpeciesModel.getFirst());
        assertFalse(onTheSpeciesModel.contains(sorna("base")));
        assertFalse(onTheSpeciesModel.contains(nublar("eyes")), "a detail layer");
        LookRows.Fitted fittedBase = (set, model, sex) -> List.of(row("base"));
        assertTrue(
                LookRows.available(fittedBase, raptor, SkinSets.BASE, Gender.FEMALE)
                        .contains(sorna("base")));
    }

    private static List<String> namesOf(String species, List<SkinSet> sets) {
        var rows = new SpeciesLayers.OfSpecies(Constants.modLoc(species));
        return LookRows.defaultOrder(rows, sets, SkinSets.BASE, Gender.MALE).stream()
                .map(VariantLayer::layer)
                .toList();
    }

    private static VariantLayer nublar(String layer) {
        return VariantLayer.ownSet(layer);
    }

    private static VariantLayer sorna(String layer) {
        return new VariantLayer("sorna", layer);
    }

    /** The skin sets of a species whose file lists these variants, the base set first. */
    public static List<SkinSet> setsOf(SpeciesData.Variant... variants) {
        SpeciesData.Look look = SpeciesData.Look.NONE.withVariants(List.of(variants));
        return SkinSets.of(SpeciesData.FALLBACK.withLook(look));
    }

    /** The facts that the server has of one of the seven shipped species, with its real rows. */
    public static BaseSpecies shippedFacts(String species) {
        return BaseSpecies.ofLook(
                Constants.modLoc(species), false, SpeciesDataCodecTest.shipped(species));
    }

    private static BaseSpecies raptorFacts(List<SkinSet> sets) {
        return new BaseSpecies(
                true,
                false,
                false,
                sets.stream().map(SkinSet::id).toList(),
                List.of(),
                BaseSpecies.LookLists.NONE,
                List.of(),
                Map.of(),
                List.of(),
                sets,
                RAPTOR_ROWS);
    }

    private static SpeciesData.Variant ofOwnModel(String id, List<String> biomeGroups) {
        SkinModel model = new SkinModel(Constants.modLoc("raptor_" + id), 3.5, 2, 2);
        return new SpeciesData.Variant(
                id,
                id,
                biomeGroups,
                Optional.of(model),
                SkinSet.FULL_COLOUR_STRENGTH,
                SkinProfile.Overrides.NONE);
    }

    private static List<SpeciesLayers.Layer> raptorRows(
            SkinSet set, @Nullable Identifier model, Gender sex) {
        List<SpeciesLayers.Layer> rows = new ArrayList<>();
        Identifier ownModel = set.model().map(SkinModel::files).orElse(null);
        boolean own = ownModel == null ? model == null : ownModel.equals(model);
        if (own) {
            rows.add(row("base"));
            rows.add(row("belly"));
            rows.add(row("stripes"));
            rows.add(row("eyes"));
        }
        if (set.id().equals("sorna") && sex == Gender.MALE) {
            rows.add(row("quills", "quills"));
        }
        if (!own) {
            rows.add(row("crest", "crest"));
        }
        return rows;
    }

    /** One row of a test table: the kind follows from the name, as in {@link SpeciesLayers}. */
    public static SpeciesLayers.Layer row(String name) {
        return row(name, null);
    }

    private static SpeciesLayers.Layer row(String name, @Nullable String trait) {
        SpeciesLayers.Kind kind =
                switch (name) {
                    case "base" -> SpeciesLayers.Kind.BASE;
                    case "belly" -> SpeciesLayers.Kind.BELLY;
                    case "eyes" -> SpeciesLayers.Kind.DETAIL;
                    default -> SpeciesLayers.Kind.PATTERN;
                };
        int colourIndex = kind == SpeciesLayers.Kind.DETAIL ? SpeciesLayers.FIXED : 1;
        return new SpeciesLayers.Layer(name, kind, colourIndex, null, false, trait, List.of());
    }
}
