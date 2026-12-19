package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.client.renderer.layer.DinoLayer;
import net.dumbcode.projectnublar.entity.dinosaur.DinoLayerLists;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The layer table ({@link SpeciesLayers}) and the client's lists made from it ({@link
 * DinoLayerLists.BySex}, which {@code CommonClientClass} keeps per species and picks from by the
 * animal's sex) against the renderer's lists of {@code CommonClientClass.registerLayerNames} before
 * the table (F1.5b Task 14): for each species and sex, the layers that draw for that sex, with
 * their names, their order, their colour index and the layer that each is drawn below. A unit test
 * has no registered entity type, so the lists of that day are written out here. Before the table,
 * the male Tyrannosaurus layers {@code feet} and {@code yellow} and the male Brachiosaurus layer
 * {@code blue} stood in the shared list behind a gender test, so the female lists here do not hold
 * them. Two things are newer than that day, from F1.5b Task 17: the male Brachiosaurus {@code blue}
 * drew fixed and is a colour layer at the same place, and the Velociraptor had only its {@code
 * base}.
 */
class SpeciesLayersTest {
    private static final int FIXED = -1;

    /**
     * The twelve Triceratops horn layers that {@code withTriceratopsHorns} put after the other
     * layers of both sexes: horn set 1 to 4, each in brown, grey and black.
     */
    private static final List<Row> HORNS =
            List.of(
                    row("horn1", FIXED),
                    row("horn1_grey", FIXED),
                    row("horn1_black", FIXED),
                    row("horn2", FIXED),
                    row("horn2_grey", FIXED),
                    row("horn2_black", FIXED),
                    row("horn3", FIXED),
                    row("horn3_grey", FIXED),
                    row("horn3_black", FIXED),
                    row("horn4", FIXED),
                    row("horn4_grey", FIXED),
                    row("horn4_black", FIXED));

    /** The lists of that day by species path and sex, in list order. */
    private static final Map<String, Map<Gender, List<Row>>> BEFORE_THE_TABLE =
            Map.of(
                    "tyrannosaurus_rex",
                    sexes(
                            List.of(
                                    row("base", 0),
                                    row("belly", 2),
                                    row("back", 1),
                                    row("pattern", 3),
                                    row("mouth", FIXED),
                                    row("teeth", FIXED),
                                    row("eyes", FIXED),
                                    row("nostrils", FIXED),
                                    row("claws", FIXED)),
                            List.of(
                                    row("base", 0),
                                    row("belly", 2),
                                    row("back", 1),
                                    row("pattern", 3),
                                    row("mouth", FIXED),
                                    row("teeth", FIXED),
                                    row("eyes", FIXED),
                                    row("nostrils", FIXED),
                                    row("claws", FIXED),
                                    row("feet", 3, "mouth"),
                                    row("yellow", 2, "back"))),
                    "velociraptor",
                    sexes(
                            List.of(
                                    row("base", 0),
                                    row("belly", 2),
                                    row("back", 1),
                                    row("stripes", 3),
                                    row("head", 3),
                                    row("feet", 3),
                                    row("claws", FIXED),
                                    row("mouth", FIXED),
                                    row("nostrils", FIXED),
                                    row("eyes", FIXED)),
                            List.of(
                                    row("base", 0),
                                    row("belly", 2),
                                    row("yellow", 2),
                                    row("stripes", 3),
                                    row("head", 3),
                                    row("feet", 3),
                                    row("claws", FIXED),
                                    row("mouth", FIXED),
                                    row("nostrils", FIXED),
                                    row("eyes", FIXED))),
                    "dilophosaurus",
                    sexes(dilophosaurus(), dilophosaurus()),
                    "triceratops",
                    sexes(
                            withHorns(
                                    row("belly", 2),
                                    row("osteoderms", 1),
                                    row("toes", FIXED),
                                    row("mouth", FIXED),
                                    row("nostrils", FIXED),
                                    row("eyes", FIXED),
                                    row("eyelids", FIXED)),
                            withHorns(
                                    row("midtone", 1),
                                    row("darkercolor", 1),
                                    row("pattern", 3),
                                    row("head", 3),
                                    row("brown", 2),
                                    row("spots", 3),
                                    row("toes", FIXED),
                                    row("mouth", FIXED),
                                    row("eyesockets", 1),
                                    row("nostrils", FIXED),
                                    row("eyes", FIXED),
                                    row("eyelids", FIXED))),
                    "brachiosaurus",
                    sexes(
                            List.of(
                                    row("back", 1),
                                    row("belly", 2, "back"),
                                    row("eyes", FIXED),
                                    row("mouth", FIXED),
                                    row("nostrils", FIXED),
                                    row("toes", FIXED)),
                            List.of(
                                    row("back", 1),
                                    row("belly", 2, "back"),
                                    row("blue", 3),
                                    row("eyes", FIXED),
                                    row("mouth", FIXED),
                                    row("nostrils", FIXED),
                                    row("toes", FIXED))),
                    "gallimimus",
                    sexes(
                            List.of(
                                    row("body-darkness", 1),
                                    row("peach", 2),
                                    row("tail-darkness", 1),
                                    row("brown", 2),
                                    row("body-stripes", 3),
                                    row("belly", 2),
                                    row("tail-stripes", 2),
                                    row("claws", FIXED),
                                    row("mouth", FIXED),
                                    row("nostrils", FIXED),
                                    row("eyes", FIXED),
                                    row("eyelids", FIXED)),
                            List.of(
                                    row("speckle", 1),
                                    row("green", 2),
                                    row("belly", 2),
                                    row("tail", 1, "belly"),
                                    row("pattern", 2, "belly"),
                                    row("body-stripes", 3, "belly"),
                                    row("mouth", FIXED),
                                    row("claws", FIXED),
                                    row("nostrils", FIXED),
                                    row("eyes", FIXED),
                                    row("eyelids", FIXED))));

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    /**
     * The proof that the move changed nothing: for each species and sex, the table holds the layers
     * that drew for that sex before it, each with its colour index, the layer it is drawn below and
     * the kind of its rule, and the list that the client picks for an animal of that sex has the
     * same names, colour indices and draw order.
     */
    @Test
    void theClientListsEqualTheTable() {
        for (var dinosaur : EntityInit.DINOSAURS) {
            assertTrue(
                    BEFORE_THE_TABLE.containsKey(dinosaur.getId().getPath()),
                    dinosaur.getId() + " is not in the test's lists");
        }
        for (Map.Entry<String, Map<Gender, List<Row>>> species : BEFORE_THE_TABLE.entrySet()) {
            Identifier id = Constants.modLoc(species.getKey());
            for (Gender sex : Gender.values()) {
                String where = species.getKey() + " " + sex;
                List<Row> before = species.getValue().get(sex);
                List<SpeciesLayers.Layer> table = SpeciesLayers.of(id, VariantLayer.OWN_SET, sex);

                assertEquals(before, rowsOf(table), where + ": the table");
                for (SpeciesLayers.Layer layer : table) {
                    assertEquals(kindByRule(layer), layer.kind(), where + " " + layer.name());
                }
                assertEquals(
                        drawn(dinoLayersOf(before)),
                        drawn(DinoLayerLists.bySex(id).forAnimal(sex == Gender.MALE)),
                        where + ": the client's list");
            }
        }
    }

    @Test
    void aHornLayerIsADetail() {
        Identifier triceratops = Constants.modLoc("triceratops");
        for (Gender sex : Gender.values()) {
            for (Row horn : HORNS) {
                assertTrue(
                        SpeciesLayers.isDetail(triceratops, VariantLayer.OWN_SET, sex, horn.name()),
                        sex + " " + horn.name());
            }
            assertTrue(SpeciesLayers.isDetail(triceratops, VariantLayer.OWN_SET, sex, "eyes"));
        }
        // A colour layer and a layer of the other sex are no detail layers.
        assertFalse(
                SpeciesLayers.isDetail(
                        triceratops, VariantLayer.OWN_SET, Gender.FEMALE, "osteoderms"));
        assertFalse(
                SpeciesLayers.isDetail(triceratops, VariantLayer.OWN_SET, Gender.MALE, "belly"));
    }

    /** Another variant has no rows until F2.2 brings its skin set. */
    @Test
    void anUnknownSpeciesOrVariantHasNoLayers() {
        Identifier rex = Constants.modLoc("tyrannosaurus_rex");
        Identifier stegosaurus = Constants.modLoc("stegosaurus");

        assertEquals(List.of(), SpeciesLayers.of(stegosaurus, VariantLayer.OWN_SET, Gender.MALE));
        assertEquals(
                List.of(),
                SpeciesLayers.of(
                        Identifier.fromNamespaceAndPath("minecraft", "tyrannosaurus_rex"),
                        VariantLayer.OWN_SET,
                        Gender.MALE));
        assertEquals(List.of(), SpeciesLayers.of(rex, "sorna", Gender.MALE));
        assertFalse(SpeciesLayers.isDetail(rex, "sorna", Gender.MALE, "eyes"));
        assertFalse(SpeciesLayers.isDetail(stegosaurus, VariantLayer.OWN_SET, Gender.MALE, "eyes"));
        assertTrue(SpeciesLayers.isDetail(rex, VariantLayer.OWN_SET, Gender.MALE, "eyes"));
        assertEquals(List.of(), DinoLayerLists.bySex(stegosaurus).forAnimal(true));
    }

    /** The Dilophosaurus list of both sexes: the art has the red on top of the white outline. */
    private static List<Row> dilophosaurus() {
        return List.of(
                row("back", 1),
                row("belly", 2),
                row("pattern", 3),
                row("red", 3),
                row("whiteoutline", 3, "red"),
                row("mouth", FIXED),
                row("nostrils", FIXED),
                row("teeth", FIXED),
                row("eyes", FIXED),
                row("frills", FIXED),
                row("frillsgreen", FIXED),
                row("frillswhite", FIXED),
                row("frillsred", FIXED),
                row("claws", FIXED));
    }

    private static List<Row> withHorns(Row... rows) {
        List<Row> all = new ArrayList<>(List.of(rows));
        all.addAll(HORNS);
        return List.copyOf(all);
    }

    private static Map<Gender, List<Row>> sexes(List<Row> female, List<Row> male) {
        Map<Gender, List<Row>> sexes = new EnumMap<>(Gender.class);
        sexes.put(Gender.FEMALE, female);
        sexes.put(Gender.MALE, male);
        return sexes;
    }

    private static Row row(String name, int colourIndex) {
        return new Row(name, colourIndex, null);
    }

    private static Row row(String name, int colourIndex, String below) {
        return new Row(name, colourIndex, below);
    }

    private static List<Row> rowsOf(List<SpeciesLayers.Layer> table) {
        return table.stream()
                .map(layer -> new Row(layer.name(), layer.colourIndex(), layer.below()))
                .toList();
    }

    /** The kind by the plan's rule: Base, Belly, a detail layer of colour index -1, a pattern. */
    private static SpeciesLayers.Kind kindByRule(SpeciesLayers.Layer layer) {
        if (layer.name().equals(BaseSpecies.BASE_LAYER)) {
            return SpeciesLayers.Kind.BASE;
        }
        if (layer.name().equals("belly")) {
            return SpeciesLayers.Kind.BELLY;
        }
        return layer.colourIndex() == FIXED
                ? SpeciesLayers.Kind.DETAIL
                : SpeciesLayers.Kind.PATTERN;
    }

    /** The renderer's layers of a list as the renderer of that day built them. */
    private static List<DinoLayer> dinoLayersOf(List<Row> rows) {
        List<DinoLayer> layers = new ArrayList<>(rows.size());
        for (Row row : rows) {
            DinoLayer layer = new DinoLayer(row.name(), row.colourIndex());
            layers.add(row.below() == null ? layer : layer.below(row.below()));
        }
        return layers;
    }

    /** Each layer of a list as "name colour-index rank", rank 0 drawn first. */
    private static List<String> drawn(List<DinoLayer> layers) {
        int[] ranks = DinoLayer.drawOrder(layers);
        List<String> drawn = new ArrayList<>(layers.size());
        for (int i = 0; i < layers.size(); i++) {
            DinoLayer layer = layers.get(i);
            drawn.add(layer.getLayerName() + " " + layer.getBasicLayer() + " " + ranks[i]);
        }
        return drawn;
    }

    /** One layer of a list: its name, its colour index (-1: fixed) and the layer it is below. */
    private record Row(String name, int colourIndex, @Nullable String below) {}
}
