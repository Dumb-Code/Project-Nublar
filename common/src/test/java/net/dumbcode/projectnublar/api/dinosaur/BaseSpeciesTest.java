package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.InclusiveRange;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * {@link BaseSpecies}: the server takes the variants and the named variants of a species from its
 * file, and a client takes them from the Edit tab's view, so both check a pick in the same way. The
 * mod's entity types are not in the registry in a unit test, so the tests give the facts an id.
 */
class BaseSpeciesTest {
    private static final Identifier RAPTOR = Constants.modLoc("velociraptor");
    private static final VariantLayer OWN_BODY = VariantLayer.ownSet("body");
    private static final VariantLayer SORNA_BODY = new VariantLayer("sorna", "body");

    private static final List<SpeciesData.Variant> VARIANTS =
            List.of(
                    new SpeciesData.Variant("nublar", "plains", "raptor_nublar"),
                    new SpeciesData.Variant("sorna", "forest", "raptor_sorna"));

    private static SpeciesData.Look look;
    private static SpeciesProjection projection;

    @BeforeAll
    static void makeASpeciesWithVariants() {
        TestBootstrap.ensure();
        var blue = new NamedVariant("blue", "sorna", Map.of(Genes.byName("aggression"), 40.0));
        var delta =
                new NamedVariant(
                        "delta", VariantLayer.OWN_SET, Map.of(Genes.byName("agility"), 10.0));
        look =
                new SpeciesData.Look(
                        Optional.empty(),
                        LayerColour.MAX_RGB,
                        VARIANTS,
                        List.of(layer(OWN_BODY), layer(SORNA_BODY)),
                        SpeciesData.Look.DEFAULT_COLOUR_RANGE,
                        List.of(),
                        List.of(),
                        List.of(blue, delta));
        projection =
                new SpeciesProjection(
                        RAPTOR,
                        1,
                        "cretaceous",
                        List.of(
                                new SpeciesProjection.LayerMedian(OWN_BODY, null, null),
                                new SpeciesProjection.LayerMedian(SORNA_BODY, null, null)));
    }

    @Test
    void theServerFactsHoldTheNamedVariants() {
        BaseSpecies server = BaseSpecies.ofLook(RAPTOR, false, look);

        assertEquals(look.namedVariants(), server.namedVariants());
        assertEquals(
                40.0,
                server.namedVariants().getFirst().genes().get(Genes.byName("aggression")),
                "the value as written");
        assertEquals(VARIANTS, server.variantData());
        assertEquals(List.of("nublar", "sorna"), server.variants());
    }

    /** All facts but the colour units, which no client has, are those of the server. */
    @Test
    void theClientFactsHoldTheViewsVariants() {
        BaseSpecies server = BaseSpecies.ofLook(RAPTOR, true, look);

        BaseSpecies client =
                BaseSpecies.ofProjection(RAPTOR, true, projection, VARIANTS, look.namedVariants());

        assertTrue(client.hasVariant("sorna"));
        assertFalse(client.hasVariant(VariantLayer.OWN_SET));
        assertFalse(server.colourUnits().isEmpty());
        assertEquals(
                new BaseSpecies(
                        true,
                        true,
                        false,
                        server.variants(),
                        server.colourLayers(),
                        server.lookLists(),
                        server.detailLayers(),
                        Map.of(),
                        server.namedVariants(),
                        server.variantData()),
                client);
    }

    @Test
    void withNoViewTheClientHasOnlyTheOwnSet() {
        BaseSpecies client =
                BaseSpecies.ofProjection(RAPTOR, false, projection, List.of(), List.of());

        assertEquals(List.of(VariantLayer.OWN_SET), client.variants());
        assertEquals(List.of(), client.variantData());
        assertEquals(List.of(), client.namedVariants());
        assertFalse(client.hasVariant("sorna"));
    }

    private static Palette.Layer layer(VariantLayer key) {
        Palette palette =
                new Palette(
                        new InclusiveRange<>(20, 40),
                        new InclusiveRange<>(20, 30),
                        new InclusiveRange<>(26, 34),
                        Palette.DEFAULT_WEIGHT);
        return new Palette.Layer(key, List.of(palette), Optional.empty());
    }
}
