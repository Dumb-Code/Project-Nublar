package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.ColourUnits.Unit;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData.ColourFamily;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData.ColourLink;
import net.minecraft.util.InclusiveRange;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * {@link ColourUnits} sorts a species' colour layers into units in roll order, and measures a unit
 * with every layer that it holds.
 */
class ColourUnitsTest {
    private static final double DELTA = 1e-9;
    private static final LayerColour RED = LayerColour.of(0x803030);
    private static final LayerColour GREEN = LayerColour.of(0x308030);
    private static final LayerColour BLUE = LayerColour.of(0x303080);

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void theUnitTestCountsTheFollowerAndTheOffsetLayers() {
        Palette.Layer outline = offset("outline", "belly");
        Unit unit = unit(layer("body"), layer("belly"), outline);
        Map<VariantLayer, LayerColour> colours =
                Map.of(key("body"), RED, key("belly"), GREEN, key("outline"), BLUE);

        double own = ColourUnits.smallestDistance(unit, colours, List.of());
        assertTrue(own > 10, "red, green and blue are far apart: " + own);
        for (LayerColour colour : List.of(RED, GREEN)) {
            int drawn = LayerTint.drawn(colour, layer("other"), null);
            assertEquals(
                    0,
                    ColourUnits.smallestDistance(unit, colours, List.of(drawn)),
                    DELTA,
                    "" + colour);
        }
        int drawnOutline = LayerTint.drawn(BLUE, outline, layer("belly"));
        assertEquals(0, ColourUnits.smallestDistance(unit, colours, List.of(drawnOutline)), DELTA);

        Map<VariantLayer, LayerColour> alike =
                Map.of(key("body"), RED, key("belly"), RED, key("outline"), BLUE);
        assertEquals(
                0,
                ColourUnits.smallestDistance(unit, alike, List.of()),
                DELTA,
                "the layers of one unit count against each other");
    }

    @Test
    void aLayerWithNoColourIsNotTested() {
        Unit unit = unit(layer("body"), layer("belly"));
        Map<VariantLayer, LayerColour> colours = Map.of(key("body"), RED);

        assertEquals(
                Double.POSITIVE_INFINITY, ColourUnits.smallestDistance(unit, colours, List.of()));
        int drawnGreen = LayerTint.drawn(GREEN, layer("belly"), null);
        assertEquals(
                ColourDistance.deltaE00(LayerTint.drawn(RED, layer("body"), null), drawnGreen),
                ColourUnits.smallestDistance(unit, colours, List.of(drawnGreen)),
                DELTA);
    }

    @Test
    void aFollowerAndAnOffsetLayerAreNeverAUnitAlone() {
        SpeciesData.Look look =
                look(
                        List.of(
                                offset("outline", "body"),
                                layer("chin"),
                                offset("rim", "chin"),
                                layer("body")),
                        List.of(),
                        List.of(new ColourLink("body", "chin")));

        List<Unit> units = units(look);

        assertEquals(List.of("body"), leads(units));
        Unit unit = units.getFirst();
        assertNotNull(unit.follower());
        assertEquals("chin", unit.follower().key().layer());
        assertEquals(
                List.of("outline", "rim"),
                unit.offsets().stream().map(offset -> offset.key().layer()).toList());
        assertEquals("body", unit.sourceOf(unit.offsets().get(0)).key().layer());
        assertEquals("chin", unit.sourceOf(unit.offsets().get(1)).key().layer());
    }

    @Test
    void theOrderIsLeadsMembersLinksOthers() {
        ColourFamily skin = family("body", "belly", "throat");
        ColourFamily crest = family("crest", "horn");
        SpeciesData.Look look =
                look(
                        List.of(
                                layer("spots"),
                                layer("tail"),
                                layer("throat"),
                                layer("horn"),
                                layer("body"),
                                layer("belly"),
                                layer("fin"),
                                layer("crest"),
                                layer("stripes")),
                        List.of(skin, crest),
                        List.of(new ColourLink("tail", "fin")));

        List<Unit> units = units(look);

        assertEquals(
                List.of("body", "crest", "throat", "horn", "belly", "tail", "spots", "stripes"),
                leads(units));
        assertEquals(skin, units.get(0).family());
        assertTrue(units.get(0).familyLead());
        assertEquals(crest, units.get(3).family());
        assertFalse(units.get(3).familyLead());
        assertNull(units.get(5).family());
    }

    @Test
    void aSpeciesThatListsAFamilyHasNoImplicitOne() {
        SpeciesData.Look look =
                look(
                        List.of(layer("base"), layer("belly"), layer("stripes"), layer("spots")),
                        List.of(family("belly", "stripes")),
                        List.of());

        List<Unit> units = units(look);

        assertEquals(List.of("belly", "stripes", "base", "spots"), leads(units));
        assertNull(units.get(2).family());
        assertNull(units.get(3).family());
    }

    @Test
    void withNoFamilyListedTheLeadIsBase() {
        SpeciesData.Look look =
                look(
                        List.of(
                                layer("belly"),
                                layer("body"),
                                layer("base"),
                                layer("chin"),
                                offset("outline", "base")),
                        List.of(),
                        List.of(new ColourLink("belly", "chin")));

        List<Unit> units = units(look);

        assertEquals(List.of("base", "belly", "body"), leads(units));
        assertTrue(units.get(0).familyLead());
        ColourFamily family = units.get(0).family();
        assertNotNull(family);
        assertEquals(List.of("belly", "body"), family.members(), "no follower, no offset layer");
        assertEquals(Optional.empty(), family.chance());
        assertEquals(family, units.get(1).family());
        assertEquals(family, units.get(2).family());
    }

    @Test
    void aSpeciesWithBodyAndNoBaseTakesBody() {
        List<Unit> units = units(look(List.of(layer("belly"), layer("body"))));
        assertEquals(List.of("body", "belly"), leads(units));
        assertTrue(units.get(0).familyLead());

        List<Unit> neither = units(look(List.of(layer("belly"), layer("spots"))));
        assertEquals(List.of("belly", "spots"), leads(neither));
        assertNull(neither.get(0).family(), "a species with neither has no family");
    }

    @Test
    void aMaleOnlyLayerIsInTheMaleUnitsOnly() {
        Palette.Layer crest =
                new Palette.Layer(
                        key("crest"),
                        Optional.of(Gender.MALE),
                        layer("crest").palettes(),
                        Optional.empty());
        SpeciesData.Look look =
                look(
                        List.of(layer("body"), crest, layer("chin")),
                        List.of(family("crest", "body")),
                        List.of(new ColourLink("crest", "chin")));

        List<Unit> male = ColourUnits.of(look, VariantLayer.OWN_SET, Gender.MALE);
        List<Unit> female = ColourUnits.of(look, VariantLayer.OWN_SET, Gender.FEMALE);

        assertEquals(List.of("crest", "body"), leads(male));
        assertEquals(List.of("body", "chin"), leads(female), "no lead: its layers stand alone");
        assertNull(female.get(0).family());
        assertEquals(List.of(), ColourUnits.of(look, "sorna", Gender.MALE), "no other variant");
    }

    /**
     * The female Dilophosaurus draws its pattern, red and white outline with the colour index 3.
     * The male has no white outline.
     */
    @Test
    void threeLayersOfOneColourIndexAreThreeUnits() {
        SpeciesData.Look look = SpeciesDataCodecTest.shipped("dilophosaurus").look();
        for (Gender sex : Gender.values()) {
            List<String> sameIndex =
                    SpeciesLayers.of(Constants.modLoc("dilophosaurus"), VariantLayer.OWN_SET, sex)
                            .stream()
                            .filter(layer -> layer.colourIndex() == 3)
                            .map(SpeciesLayers.Layer::name)
                            .toList();
            assertEquals(sex == Gender.FEMALE ? 3 : 2, sameIndex.size(), sameIndex.toString());

            List<String> leads = leads(ColourUnits.of(look, VariantLayer.OWN_SET, sex));

            assertTrue(leads.containsAll(sameIndex), leads.toString());
            assertEquals("base", leads.getFirst());
        }
    }

    // Looks of two skin sets

    /**
     * The base and the tip are of the base set, the belly and the crest of Sorna. The Sorna belly
     * is in the family of the base, and the tip follows the Sorna crest.
     */
    @Test
    void aFamilyAndALinkHoldByNameOverTheLayersOfTwoSets() {
        SpeciesData.Look look =
                look(
                        List.of(
                                layer("tip"),
                                layer(sorna("base")),
                                layer(sorna("crest")),
                                layer(sorna("belly")),
                                layer("base"),
                                layer("belly")),
                        List.of(family("base", "belly")),
                        List.of(new ColourLink("crest", "tip")));

        List<Unit> units =
                ColourUnits.of(
                        look,
                        List.of(key("base"), sorna("belly"), sorna("crest"), key("tip")),
                        Gender.MALE);

        assertEquals(
                List.of(key("base"), sorna("belly"), sorna("crest")),
                units.stream().map(unit -> unit.lead().key()).toList());
        assertTrue(units.get(0).familyLead());
        assertEquals(units.get(0).family(), units.get(1).family());
        assertEquals(key("tip"), units.get(2).follower().key());
        assertEquals(
                List.of("base", "belly", "tip"),
                leads(ColourUnits.of(look, VariantLayer.OWN_SET, Gender.MALE)),
                "with no crest the tip stands alone");
    }

    /** An animal with the stripes of both sets has a colour for each, in the family of the base. */
    @Test
    void twoLayersOfOneNameAreTwoUnits() {
        SpeciesData.Look look =
                look(
                        List.of(
                                layer("base"),
                                layer("stripes"),
                                layer(sorna("base")),
                                layer(sorna("stripes"))),
                        List.of(family("base", "stripes")),
                        List.of());

        List<Unit> units =
                ColourUnits.of(
                        look, List.of(key("base"), key("stripes"), sorna("stripes")), Gender.MALE);

        assertEquals(
                List.of(key("base"), key("stripes"), sorna("stripes")),
                units.stream().map(unit -> unit.lead().key()).toList());
        assertEquals(units.get(0).family(), units.get(2).family());
    }

    /** The own source of the outline is off, so it follows the drawn layer of that name. */
    @Test
    void anOffsetLayerFollowsTheDrawnLayerWithTheNameOfItsSource() {
        Palette.Layer outline =
                new Palette.Layer(
                        sorna("outline"),
                        List.of(),
                        Optional.of(new Palette.Offset("red", 0, 0, -10)));
        SpeciesData.Look look =
                look(
                        List.of(layer("base"), layer("red"), layer(sorna("red")), outline),
                        List.of(),
                        List.of(new ColourLink("base", "red")));

        List<Unit> units =
                ColourUnits.of(
                        look, List.of(key("base"), key("red"), sorna("outline")), Gender.MALE);

        assertEquals(1, units.size());
        assertEquals(List.of(outline), units.getFirst().offsets());
        assertEquals(key("red"), units.getFirst().sourceOf(outline).key());
        assertEquals(
                List.of(List.of()),
                ColourUnits.of(look, List.of(key("base"), sorna("outline")), Gender.MALE).stream()
                        .map(Unit::offsets)
                        .toList(),
                "with no red at all it keeps the artist's colour");
    }

    /**
     * The file lists the crest of each raptor set, but a whole raptor has its crest in the body. A
     * look that names the other crest has a unit for it. An unknown set counts as the base set.
     */
    @Test
    void aWholeAnimalHasNoUnitForALayerOfAnotherModel() {
        SpeciesData.Look look =
                look(
                        List.of(
                                layer("base"),
                                layer("belly"),
                                layer("stripes"),
                                layer("crest"),
                                layer(sorna("base")),
                                layer(sorna("belly")),
                                layer(sorna("stripes")),
                                layer(sorna("quills")),
                                layer(sorna("crest"))));
        var sornaCrest =
                new LayerPicks(Map.of(), List.of(key("belly"), key("stripes"), sorna("crest")));

        List<VariantLayer> nublar = List.of(key("base"), key("belly"), key("stripes"));
        assertEquals(nublar, raptorLeads(look, pick("")));
        assertEquals(nublar, raptorLeads(look, Phenotype.NONE));
        assertEquals(nublar, raptorLeads(look, pick("gone")));
        assertEquals(
                List.of(sorna("base"), sorna("belly"), sorna("stripes"), sorna("quills")),
                raptorLeads(look, pick("sorna")));
        assertEquals(
                List.of(key("base"), key("belly"), key("stripes"), sorna("crest")),
                raptorLeads(look, pick("").withLayers(sornaCrest)));
        var sornaBase = new LayerPicks(Map.of("base", "sorna"), List.of(key("belly")));
        assertEquals(
                List.of(key("belly"), sorna("base")),
                raptorLeads(look, pick("").withLayers(sornaBase)).stream()
                        .sorted(Comparator.comparing(VariantLayer::variant))
                        .toList());
        assertEquals(
                List.of("base", "belly", "stripes", "crest"),
                leads(ColourUnits.ofAnimal(look, List.of(), null, pick(""), Gender.MALE)),
                "with no layer table each layer of the file counts");
    }

    /** The lead layers of the units of a male raptor with some picks. */
    private static List<VariantLayer> raptorLeads(SpeciesData.Look look, Phenotype picks) {
        List<SkinSet> sets = LookRowsTest.setsOf(LookRowsTest.SORNA);
        return ColourUnits.ofAnimal(look, sets, LookRowsTest.RAPTOR_ROWS, picks, Gender.MALE)
                .stream()
                .map(unit -> unit.lead().key())
                .toList();
    }

    private static Phenotype pick(String set) {
        return new Phenotype(Optional.of(set), Optional.empty(), Optional.empty());
    }

    private static Unit unit(Palette.Layer lead, Palette.Layer follower, Palette.Layer... offsets) {
        return new Unit(lead, follower, List.of(offsets), null, false, SpeciesData.Look.NONE);
    }

    private static List<Unit> units(SpeciesData.Look look) {
        return ColourUnits.of(look, VariantLayer.OWN_SET, Gender.FEMALE);
    }

    private static List<String> leads(List<Unit> units) {
        return units.stream().map(unit -> unit.lead().key().layer()).toList();
    }

    private static SpeciesData.Look look(List<Palette.Layer> layers) {
        return look(layers, List.of(), List.of());
    }

    private static SpeciesData.Look look(
            List<Palette.Layer> layers, List<ColourFamily> families, List<ColourLink> links) {
        return new SpeciesData.Look(
                Optional.empty(), 0xFFFFFF, List.of(), layers, 1.0, families, links);
    }

    private static ColourFamily family(String lead, String... members) {
        return new ColourFamily(lead, List.of(members), Optional.empty(), Optional.empty());
    }

    private static VariantLayer key(String name) {
        return VariantLayer.ownSet(name);
    }

    private static VariantLayer sorna(String name) {
        return new VariantLayer("sorna", name);
    }

    private static Palette.Layer layer(String name) {
        return layer(key(name));
    }

    /** A layer with one palette; every such layer draws one colour alike. */
    private static Palette.Layer layer(VariantLayer key) {
        Palette palette =
                new Palette(
                        new InclusiveRange<>(20, 40),
                        new InclusiveRange<>(20, 30),
                        new InclusiveRange<>(30, 50),
                        10);
        return new Palette.Layer(
                key,
                Optional.empty(),
                List.of(palette),
                Optional.empty(),
                Optional.of(new Palette.Median(25, 40)));
    }

    private static Palette.Layer offset(String name, String from) {
        return new Palette.Layer(
                key(name), List.of(), Optional.of(new Palette.Offset(from, 0, 0, -10)));
    }
}
