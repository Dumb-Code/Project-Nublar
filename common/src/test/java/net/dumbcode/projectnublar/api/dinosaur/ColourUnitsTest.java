package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.ColourUnits.Unit;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData.ColourFamily;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData.ColourLink;
import net.minecraft.util.InclusiveRange;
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

    @Test
    void theUnitTestCountsTheFollowerAndTheOffsetLayers() {
        Palette.Layer outline = offset("outline", "belly");
        Unit unit = new Unit(layer("body"), layer("belly"), List.of(outline), null, false);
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
        Unit unit = new Unit(layer("body"), layer("belly"), List.of(), null, false);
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

    /** The Dilophosaurus draws its pattern, red and white outline with the colour index 3. */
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
            assertEquals(3, sameIndex.size(), sameIndex.toString());

            List<String> leads = leads(ColourUnits.of(look, VariantLayer.OWN_SET, sex));

            assertTrue(leads.containsAll(sameIndex), leads.toString());
            assertEquals("base", leads.getFirst());
        }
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

    /** A layer with one palette; every such layer draws one colour alike. */
    private static Palette.Layer layer(String name) {
        Palette palette =
                new Palette(
                        new InclusiveRange<>(20, 40),
                        new InclusiveRange<>(20, 30),
                        new InclusiveRange<>(30, 50),
                        10);
        return new Palette.Layer(
                key(name),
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
