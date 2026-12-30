package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.client.renderer.layer.DinoLayer;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The layer table ({@link SpeciesLayers}) and the order in which the client lays its rows ({@link
 * LookRows#inDrawingOrder}) against the lists that the renderer had before the table: for each
 * species and sex, the layers that draw for that sex, with their names, their order, their colour
 * index and the layer that each is drawn below. A unit test has no registered entity type, so the
 * lists of that day are written out here. Before the table, the male Tyrannosaurus layers {@code
 * feet} and {@code yellow} and the male Brachiosaurus layer {@code blue} stood in the shared list
 * behind a gender test, so the female lists here do not hold them. Some things are newer than that
 * day: the male Brachiosaurus {@code blue} drew fixed and is a colour layer at the same place; the
 * Velociraptor had only its {@code base}; every species has eyelids; a Triceratops has the yellow
 * tips of its horns; and the male Dilophosaurus has a skin of its own, with three layers fewer than
 * the female. The Parasaurolophus is new: its lists are those of the artist's files.
 */
class SpeciesLayersTest {
    private static final int FIXED = -1;

    /**
     * The twelve Triceratops horn layers that {@code withTriceratopsHorns} put after the other
     * layers of both sexes, horn set 1 to 4, each in brown, grey and black, and after them the
     * yellow tips of each horn set.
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
                    row("horn4_black", FIXED),
                    row("horn1_yellow", FIXED),
                    row("horn2_yellow", FIXED),
                    row("horn3_yellow", FIXED),
                    row("horn4_yellow", FIXED));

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
                                    row("claws", FIXED),
                                    row("eyelids", FIXED)),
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
                                    row("yellow", 2, "back"),
                                    row("eyelids", FIXED))),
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
                                    row("eyes", FIXED),
                                    row("eyelids", FIXED)),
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
                                    row("eyes", FIXED),
                                    row("eyelids", FIXED))),
                    "dilophosaurus",
                    sexes(femaleDilophosaurus(), maleDilophosaurus()),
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
                                    row("toes", FIXED),
                                    row("eyelids", FIXED)),
                            List.of(
                                    row("back", 1),
                                    row("belly", 2, "back"),
                                    row("blue", 3),
                                    row("eyes", FIXED),
                                    row("mouth", FIXED),
                                    row("nostrils", FIXED),
                                    row("toes", FIXED),
                                    row("eyelids", FIXED))),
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
                                    row("eyelids", FIXED))),
                    "parasaurolophus",
                    sexes(
                            List.of(
                                    row("greenback", 1),
                                    row("purpleback", 1),
                                    row("red", 3),
                                    row("yellow", 2),
                                    row("stripes", 3),
                                    row("feet", 3),
                                    row("belly", 2),
                                    row("mouth", FIXED),
                                    row("eyes", FIXED),
                                    row("nostrils", FIXED),
                                    row("toes", FIXED),
                                    row("crest_walkeri", FIXED, "stripes"),
                                    row("crest_tubicen", FIXED, "stripes"),
                                    row("crest_cyrtocristatus", FIXED, "stripes"),
                                    row("eyelids", FIXED)),
                            List.of(
                                    row("greenback", 1),
                                    row("blackback", 1),
                                    row("stripes", 3),
                                    row("belly", 2),
                                    row("mouth", FIXED),
                                    row("eyes", FIXED),
                                    row("nostrils", FIXED),
                                    row("toes", FIXED),
                                    row("crest_walkeri", FIXED, "stripes"),
                                    row("crest_tubicen", FIXED, "stripes"),
                                    row("crest_cyrtocristatus", FIXED, "stripes"),
                                    row("eyelids", FIXED))));

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    /**
     * The proof that the move changed nothing: for each species and sex, the table holds the layers
     * that drew for that sex before it, each with its colour index, the layer it is drawn below and
     * the kind of its rule, and the client lays them in the same order.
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
                        rowsOf(LookRows.inDrawingOrder(table)).stream().map(Row::name).toList(),
                        where + ": the client's order");
            }
        }
    }

    /**
     * The layers of each other skin set as the artist stacked them. A name in brackets is a detail
     * layer, and a star marks a layer with one file for both sexes.
     */
    @Test
    void eachSetHasItsOwnLayersInTheOrderOfTheArtist() {
        assertSet(
                "velociraptor",
                "sorna",
                "base belly stripes eyesockets feet (claws)* (mouth)* (nostrils) (eyes) (eyelids)",
                "base belly red stripes blue eyesockets (claws)* (mouth)* (nostrils) (eyes) quills"
                        + " (eyelids)");
        String jptg =
                "base* back* belly* pattern* whiteoutline* (mouth)* (nostrils)* (teeth)* (eyes)*"
                        + " (frills)* (frillsgreen)* (frillsred)* (claws)* (eyelids)*";
        assertSet("dilophosaurus", "jptg", jptg, jptg);
        String horns =
                " (horn1)* (horn1_grey)* (horn1_black)* (horn2)* (horn2_grey)* (horn2_black)*"
                        + " (horn3)* (horn3_grey)* (horn3_black)* (horn4)* (horn4_grey)*"
                        + " (horn4_black)* (horn1_yellow)* (horn2_yellow)* (horn3_yellow)*"
                        + " (horn4_yellow)*";
        assertSet(
                "triceratops",
                "sorna",
                "belly midtone darkgreen purple feet (toes)* (mouth) snout eyesockets (nostrils)*"
                        + " (eyes)* (eyelids)"
                        + horns,
                "belly midtone darkgreen feet white osteoderms (mouth) (nostrils)* (toes)* (eyes)*"
                        + " (eyelids)"
                        + horns);
        String brachiosaurus = "red belly* stripes (eyes)* (mouth)* (nostrils)* (toes)* (eyelids)";
        assertSet("brachiosaurus", "sorna", brachiosaurus, brachiosaurus);
        assertSet(
                "gallimimus",
                "jw",
                "darker-color belly stripes (claws) (mouth)* (nostrils)* (eyes)* (eyelids)",
                "lighter-color head-light body-spots white leg-spots (claws) (nostrils)* (mouth)*"
                        + " (eyes)* (eyelids)");
        String crests = " (crest_walkeri) (crest_tubicen) (crest_cyrtocristatus) (eyelids)";
        assertSet(
                "parasaurolophus",
                "jp3",
                "belly spots stripes black-stripe tan-stripe red (mouth) (claws) (eyes) (nostrils)"
                        + crests,
                "dark-spots belly leg-stripes black-stripe tan-stripe red (mouth) (claws) (eyes)"
                        + " (nostrils)"
                        + crests);
        String jw = "back belly stripes (mouth)* (eyes)* (nostrils)* (toes)*" + crests;
        assertSet("parasaurolophus", "jw", jw, jw);
        assertSet(
                "parasaurolophus",
                "tlw",
                "tan-tail stripe-yellow tan dark-yellow back-striping brown (claws) (mouth)"
                        + " eyesockets (eyes) (nostrils)"
                        + crests,
                "tan feet yellow red brown (claws) (mouth) (eyes) (nostrils)" + crests);
    }

    /** The crest files paint the beak too, and would hide the nostrils from above. */
    @Test
    void theNostrilsOfAParasaurolophusLieOverEachCrest() {
        for (String set : List.of(VariantLayer.OWN_SET, "jp3", "jw", "tlw")) {
            for (Gender sex : Gender.values()) {
                List<String> drawn =
                        LookRows.inDrawingOrder(
                                        SpeciesLayers.of(
                                                Constants.modLoc("parasaurolophus"), set, sex))
                                .stream()
                                .map(SpeciesLayers.Layer::name)
                                .toList();
                for (String shape : CrestLook.SHAPES) {
                    int crest = drawn.indexOf("crest_" + shape);
                    assertTrue(crest >= 0, set + " " + sex + " " + shape);
                    assertTrue(crest < drawn.indexOf("nostrils"), set + " " + sex + " " + shape);
                }
            }
        }
    }

    /** A young of a JW male takes the white of its father as its belly. */
    @Test
    void theWhiteOfTheMaleJwGallimimusIsItsBelly() {
        List<String> bellies =
                SpeciesLayers.of(Constants.modLoc("gallimimus"), "jw", Gender.MALE).stream()
                        .filter(layer -> layer.kind() == SpeciesLayers.Kind.BELLY)
                        .map(SpeciesLayers.Layer::name)
                        .toList();

        assertEquals(List.of("white"), bellies);
    }

    /** What each body can wear of the other set of its species, so a young can mix the two. */
    @Test
    void theRaptorAndTheBrachiosaurusHaveLayersForTheModelOfTheirOtherSet() {
        assertFitted(
                "velociraptor",
                "",
                "velociraptor_sorna",
                "base belly back stripes head feet crest",
                "base belly yellow stripes head feet crest");
        assertFitted(
                "velociraptor",
                "sorna",
                null,
                "base belly stripes eyesockets feet crest",
                "base belly red stripes blue eyesockets quills crest");
        assertFitted(
                "brachiosaurus",
                "",
                "brachiosaurus_sorna",
                "base back belly",
                "base back belly blue");
        assertFitted(
                "brachiosaurus",
                "sorna",
                null,
                "base red belly* stripes",
                "base red belly* stripes");
        // A model that nothing was painted for.
        assertFitted("velociraptor", "", "brachiosaurus_sorna", "", "");
        assertFitted("velociraptor", "sorna", "brachiosaurus_sorna", "", "");
        assertFitted("triceratops", "sorna", "velociraptor_sorna", "", "");
    }

    /** A young gets the crest and the quills each from one parent, and shows one crest. */
    @Test
    void theCrestAndTheQuillsAreTraitsAndTheCrestHidesTheOneOfTheBody() {
        for (Gender sex : Gender.values()) {
            SpeciesLayers.Layer nublar =
                    fitted("velociraptor", "", "velociraptor_sorna", sex).getLast();
            SpeciesLayers.Layer sorna = fitted("velociraptor", "sorna", null, sex).getLast();

            assertEquals("crest", nublar.trait());
            assertEquals("crest", sorna.trait());
            assertEquals(
                    Set.of(
                            "crest1LSorna",
                            "crest2LSorna",
                            "crest3LSorna",
                            "crest4LSorna",
                            "crest1RSorna",
                            "crest2RSorna",
                            "crest3RSorna",
                            "crest4RSorna"),
                    Set.copyOf(nublar.hides()));
            assertEquals(
                    Set.of("crest1LNublar", "crest2LNublar", "crest1RNublar", "crest2RNublar"),
                    Set.copyOf(sorna.hides()));
        }
        for (SpeciesLayers.Layer row :
                SpeciesLayers.of(Constants.modLoc("velociraptor"), "sorna", Gender.MALE)) {
            assertEquals(row.name().equals("quills") ? "quills" : null, row.trait(), row.name());
            assertEquals(List.of(), row.hides(), row.name());
        }
    }

    /** Checks the rows of a set for each sex, on its own model. */
    private static void assertSet(String species, String set, String female, String male) {
        Identifier id = Constants.modLoc(species);
        String where = species + " " + set;
        assertEquals(female, words(SpeciesLayers.of(id, set, Gender.FEMALE)), where + " female");
        assertEquals(male, words(SpeciesLayers.of(id, set, Gender.MALE)), where + " male");
    }

    private static void assertFitted(
            String species, String set, @Nullable String model, String female, String male) {
        String where = species + " " + set + " on " + model;
        assertEquals(female, words(fitted(species, set, model, Gender.FEMALE)), where + " female");
        assertEquals(male, words(fitted(species, set, model, Gender.MALE)), where + " male");
    }

    /** The rows of a shipped skin set for a model; null for the model of the species. */
    private static List<SpeciesLayers.Layer> fitted(
            String species, String setId, @Nullable String model, Gender sex) {
        SkinSet set = SkinSets.resolve(SkinSets.of(SpeciesDataCodecTest.shipped(species)), setId);
        assertEquals(setId, set.id(), species);
        return SpeciesLayers.fitted(
                Constants.modLoc(species),
                set,
                model == null ? null : Constants.modLoc(model),
                sex);
    }

    private static String words(List<SpeciesLayers.Layer> rows) {
        return rows.stream()
                .map(row ->
                        (row.kind() == SpeciesLayers.Kind.DETAIL
                                        ? "(" + row.name() + ")"
                                        : row.name())
                                + (row.sharedByGenders() ? "*" : ""))
                .collect(Collectors.joining(" "));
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

    /** {@link SkinSetsTest} has the skin set that the table does not know. */
    @Test
    void anUnknownSpeciesHasNoLayers() {
        Identifier stegosaurus = Constants.modLoc("stegosaurus");

        assertEquals(List.of(), SpeciesLayers.of(stegosaurus, VariantLayer.OWN_SET, Gender.MALE));
        assertEquals(List.of(), SpeciesLayers.of(stegosaurus, "sorna", Gender.MALE));
        assertEquals(
                List.of(),
                SpeciesLayers.of(
                        Identifier.fromNamespaceAndPath("minecraft", "tyrannosaurus_rex"),
                        VariantLayer.OWN_SET,
                        Gender.MALE));
        assertFalse(SpeciesLayers.isDetail(stegosaurus, VariantLayer.OWN_SET, Gender.MALE, "eyes"));
    }

    /** The male skin has no paint for the white outline and two layers of the frill. */
    private static List<Row> maleDilophosaurus() {
        return List.of(
                row("back", 1),
                row("belly", 2),
                row("pattern", 3),
                row("red", 3),
                row("mouth", FIXED),
                row("nostrils", FIXED),
                row("teeth", FIXED),
                row("eyes", FIXED),
                row("frills", FIXED),
                row("frillsred", FIXED),
                row("claws", FIXED),
                row("eyelids", FIXED));
    }

    /** The female Dilophosaurus: the art has the red on top of the white outline. */
    private static List<Row> femaleDilophosaurus() {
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
                row("claws", FIXED),
                row("eyelids", FIXED));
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

    /** The names of the layers of a list, the one that is drawn first in front. */
    private static List<String> drawn(List<DinoLayer> layers) {
        int[] ranks = DinoLayer.drawOrder(layers);
        String[] drawn = new String[ranks.length];
        for (int i = 0; i < ranks.length; i++) {
            drawn[ranks[i]] = layers.get(i).getLayerName();
        }
        return List.of(drawn);
    }

    /** One layer of a list: its name, its colour index (-1: fixed) and the layer it is below. */
    private record Row(String name, int colourIndex, @Nullable String below) {}
}
