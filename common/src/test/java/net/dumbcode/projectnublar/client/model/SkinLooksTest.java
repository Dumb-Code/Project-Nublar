package net.dumbcode.projectnublar.client.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.CloneVariation;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.HornLook;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.LayerPicks;
import net.dumbcode.projectnublar.api.dinosaur.LayerTint;
import net.dumbcode.projectnublar.api.dinosaur.LookChoices;
import net.dumbcode.projectnublar.api.dinosaur.LookRows;
import net.dumbcode.projectnublar.api.dinosaur.Palette;
import net.dumbcode.projectnublar.api.dinosaur.Phenotype;
import net.dumbcode.projectnublar.api.dinosaur.PigmentLook;
import net.dumbcode.projectnublar.api.dinosaur.RiskBehaviour;
import net.dumbcode.projectnublar.api.dinosaur.SkinData;
import net.dumbcode.projectnublar.api.dinosaur.SkinModel;
import net.dumbcode.projectnublar.api.dinosaur.SkinNumbers;
import net.dumbcode.projectnublar.api.dinosaur.SkinSet;
import net.dumbcode.projectnublar.api.dinosaur.SkinSets;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesLayers;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.client.renderer.bake.BakeCache.Room;
import net.dumbcode.projectnublar.client.renderer.bake.BakeKey;
import net.dumbcode.projectnublar.client.renderer.bake.BakeLayer;
import net.dumbcode.projectnublar.client.renderer.bake.BakerRig;
import net.dumbcode.projectnublar.client.renderer.bake.DrawnSkin;
import net.dumbcode.projectnublar.client.renderer.bake.DrawnSkin.Look;
import net.dumbcode.projectnublar.client.renderer.bake.LayerCompositor;
import net.dumbcode.projectnublar.client.renderer.bake.LayerSources;
import net.dumbcode.projectnublar.client.renderer.bake.LookPart;
import net.dumbcode.projectnublar.client.renderer.detail.FrameCount;
import net.dumbcode.projectnublar.client.renderer.detail.RenderNotices;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Which layers each animal draws, in which order and colour, and what it draws until its skin is
 * ready. The species, its rows, its files and the graphics card are those of the test.
 */
class SkinLooksTest {
    private static final Identifier RAPTOR = id("velociraptor");
    private static final Identifier SORNA_MODEL = id("velociraptor_sorna");
    private static final Identifier TRICERATOPS = id("triceratops");
    private static final UUID ANIMAL = new UUID(4, 6);

    private static final int BROWN = 0x462C20;
    private static final int GREEN = 0x3A5F2B;

    /** The painted colour of every texel of a file of the test: no grey, and not white. */
    private static final int PAINTED = 0xFF7A5C33;

    /**
     * The colour in which GeckoLib draws an invisible animal that the player still sees, as one of
     * his own team: white with an alpha of 38.
     */
    private static final int FAINT = 0x26FFFFFF;

    private static final Palette.Median BASE_MEDIAN = new Palette.Median(30, 38);
    private static final Palette.Median JW_MEDIAN = new Palette.Median(60, 70);

    private static final SkinSet BASE = set("", null);
    private static final SkinSet JW = set("jw", null);
    private static final SkinSet SORNA = set("sorna", SORNA_MODEL);

    private final BakerRig rig = new BakerRig();

    /** Asked for by each look that is made, one time or more. */
    private int fileQuestions;

    private Predicate<Identifier> exists = _ -> true;
    private Object loads = new Object();

    @BeforeAll
    static void startTheRegistries() {
        TestBootstrap.ensure();
    }

    @BeforeEach
    @AfterEach
    void forgetTheFiles() {
        RenderNotices.clear();
        SkinFiles.install(Map.of());
    }

    // The species of the test.

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("projectnublar", path);
    }

    private static SkinSet set(String id, @Nullable Identifier model) {
        return new SkinSet(
                id,
                id,
                List.of(),
                Optional.ofNullable(model).map(files -> new SkinModel(files, 1, 1, 1)),
                new SkinNumbers(1, 0, 0, 1, 1),
                1);
    }

    private static SpeciesLayers.Layer pattern(String name, @Nullable String below) {
        return new SpeciesLayers.Layer(
                name, SpeciesLayers.Kind.PATTERN, 3, below, false, null, List.of());
    }

    private static SpeciesLayers.Layer detail(String name) {
        return new SpeciesLayers.Layer(
                name, SpeciesLayers.Kind.DETAIL, SpeciesLayers.FIXED, null, false, null, List.of());
    }

    private static final SpeciesLayers.Layer BASE_ROW =
            new SpeciesLayers.Layer(
                    "base", SpeciesLayers.Kind.BASE, 0, null, false, null, List.of());

    private static final SpeciesLayers.Layer BELLY =
            new SpeciesLayers.Layer(
                    "belly", SpeciesLayers.Kind.BELLY, 2, null, false, null, List.of());

    /**
     * The rows of a raptor: each set has a base row, a back, a belly, stripes that are painted
     * under the belly, eyes and eyelids on its own model. The males of the Sorna set also have
     * quills, on both models; no other layer fits another model.
     */
    private static List<SpeciesLayers.Layer> raptorRows(
            SkinSet set, @Nullable Identifier model, Gender sex) {
        List<SpeciesLayers.Layer> rows = new ArrayList<>();
        if (Objects.equals(set.model().map(SkinModel::files).orElse(null), model)) {
            rows.addAll(
                    List.of(
                            BASE_ROW,
                            pattern("back", null),
                            BELLY,
                            detail("eyes"),
                            detail("eyelids"),
                            pattern("stripes", "belly")));
        }
        if (set.id().equals("sorna") && sex == Gender.MALE) {
            rows.add(pattern("quills", null));
        }
        return rows;
    }

    /**
     * The shipped rows with the four yellow tips in front of the horns. Both sexes share the files
     * of the tips.
     */
    private static LookRows.Fitted withYellowTips(LookRows.Fitted shipped) {
        return (set, model, sex) -> {
            List<SpeciesLayers.Layer> rows = new ArrayList<>();
            for (String horns : HornLook.SETS) {
                rows.add(
                        new SpeciesLayers.Layer(
                                horns + "_yellow",
                                SpeciesLayers.Kind.DETAIL,
                                SpeciesLayers.FIXED,
                                null,
                                true,
                                null,
                                List.of()));
            }
            for (SpeciesLayers.Layer row : shipped.rows(set, model, sex)) {
                if (!row.name().endsWith("_yellow")) {
                    rows.add(row);
                }
            }
            return rows;
        };
    }

    private static LookRows.Fitted rowsOf(Identifier species) {
        return species.equals(TRICERATOPS)
                ? withYellowTips(new SpeciesLayers.OfSpecies(species))
                : SkinLooksTest::raptorRows;
    }

    private static SpeciesProjection projection(Identifier species) {
        List<SkinSet> sets = species.equals(RAPTOR) ? List.of(BASE, JW, SORNA) : List.of(BASE);
        return new SpeciesProjection(
                species,
                2,
                "cretaceous",
                List.of(median("", BASE_MEDIAN), median("jw", JW_MEDIAN)),
                Optional.empty(),
                0,
                1,
                1,
                1,
                1,
                1,
                new SkinData(sets.stream().map(SkinData.Entry::new).toList(), Optional.empty()));
    }

    private static SpeciesProjection.LayerMedian median(String set, Palette.Median median) {
        return new SpeciesProjection.LayerMedian(new VariantLayer(set, "back"), null, median);
    }

    /** Checks the files of both species, and paints each one in the one colour of the test. */
    private SkinLooks.Source source() {
        Map<Identifier, SkinFiles.OfSpecies> files = new HashMap<>();
        for (Identifier species : List.of(RAPTOR, TRICERATOPS)) {
            files.put(
                    species,
                    SkinFiles.check(
                            species,
                            SkinSets.of(projection(species).skins()),
                            rowsOf(species),
                            this.exists));
        }
        SkinFiles.install(files);
        List<LayerSources.Skin> skins =
                files.values().stream().flatMap(of -> of.skins().stream()).toList();
        LayerSources texels = this.rig.baker.sources();
        texels.replace(
                LayerSources.decode(
                                skins,
                                (_, _) -> BakerRig.painted(PAINTED, BakerRig.SIDE),
                                Runnable::run)
                        .join());
        return new SkinLooks.Source(
                SkinLooksTest::rowsOf,
                (species, setId, sex) -> {
                    this.fileQuestions++;
                    return SkinFiles.of(species, setId, sex);
                },
                texels,
                () -> this.loads);
    }

    // The genomes of the test.

    private static DinoData genome(Gender sex, LookChoices look) {
        return new DinoData()
                .withVariation(variation(sex, 1, Map.of(), false, false))
                .withLookChoices(look);
    }

    private static DinoData genome(Gender sex, String variant) {
        return genome(sex, look(variant, null));
    }

    private static CloneVariation variation(
            Gender sex,
            double size,
            Map<VariantLayer, LayerColour> rolled,
            boolean yellowTips,
            boolean coloursEdited) {
        return new CloneVariation(
                Map.of(),
                size,
                Optional.of(sex),
                RiskBehaviour.NONE,
                Map.of(),
                rolled,
                Optional.empty(),
                yellowTips,
                coloursEdited,
                PigmentLook.NONE);
    }

    private static LookChoices look(String variant, @Nullable LayerPicks picks) {
        return new LookChoices(
                new Phenotype(Optional.of(variant), Optional.empty(), Optional.ofNullable(picks)),
                Optional.empty(),
                Optional.empty(),
                List.of());
    }

    private static LookChoices horns(String set, String colour) {
        return new LookChoices(Phenotype.NONE, Optional.of(set), Optional.of(colour), List.of());
    }

    private static VariantLayer layer(String set, String name) {
        return new VariantLayer(set, name);
    }

    private static DinoData mixed(Gender sex, String variant, VariantLayer... order) {
        return genome(sex, look(variant, new LayerPicks(Map.of(), List.of(order))));
    }

    private static DinoData brownBack(DinoData genome) {
        return genome.withLayerColours(Map.of(layer("", "back"), LayerColour.of(BROWN)));
    }

    // The looks of the test.

    private static SkinLooks.Animal animal(Identifier species, DinoData genome, UUID id, int step) {
        SpeciesProjection projection = projection(species);
        SkinSet set =
                SkinSets.resolve(
                        SkinSets.of(projection.skins()),
                        genome.lookChoices().phenotype().modelVariant());
        return new SkinLooks.Animal().set(species, genome, id, set, species, projection, step);
    }

    private Look lookOf(DinoData genome) {
        return lookOf(RAPTOR, genome);
    }

    private Look lookOf(Identifier species, DinoData genome) {
        return SkinLooks.lookOf(new DrawnSkin(), animal(species, genome, ANIMAL, 0), source());
    }

    /** The layer files of a key without the folder of the species and the ending. */
    private static List<String> files(BakeKey key) {
        return key.layers().stream()
                .map(layer -> layer.texture().getPath())
                .map(path -> path.replaceFirst("textures/entity/[a-z]+/", ""))
                .map(path -> path.replace(".png", ""))
                .toList();
    }

    private List<String> filesOf(DinoData genome) {
        return files(lookOf(genome).own().key());
    }

    /** The skin that a look bakes. */
    private static int[] baked(DrawnSkin.Request request) {
        int[] texels = new int[BakerRig.SIDE * BakerRig.SIDE];
        LayerCompositor.composite(texels, request.sources().get());
        return texels;
    }

    private Identifier draw(DrawnSkin state, Look look) {
        return SkinLooks.textureOf(state, look, this.rig.baker, FrameCount.now());
    }

    /** Draws an animal in a frame of its own; the skins that it asked for bake after it. */
    private Identifier frame(DrawnSkin state, Look look) {
        List<Identifier> drawn = new ArrayList<>();
        this.rig.frame(() -> drawn.add(draw(state, look)));
        return drawn.getFirst();
    }

    private @Nullable BakeKey drawnIn(DrawnSkin state, Look look, int frames) {
        for (int i = 1; i < frames; i++) {
            frame(state, look);
        }
        return this.rig.baker.keyOf(frame(state, look));
    }

    @Test
    void twoAnimalsWithEqualLooksShareOneKey() {
        Map<VariantLayer, LayerColour> rolled = Map.of(layer("", "back"), LayerColour.of(BROWN));
        DinoData small =
                genome(Gender.FEMALE, "")
                        .withVariation(variation(Gender.FEMALE, 0.9, rolled, false, false));
        DinoData painted = brownBack(genome(Gender.FEMALE, ""));
        SkinLooks.Source source = source();

        Look first = SkinLooks.lookOf(new DrawnSkin(), animal(RAPTOR, small, ANIMAL, 0), source);
        Look second =
                SkinLooks.lookOf(
                        new DrawnSkin(), animal(RAPTOR, painted, new UUID(7, 7), 0), source);

        assertNotSame(first.own().key(), second.own().key());
        assertEquals(first.own().key(), second.own().key(), "a rolled and a player's colour");
        DrawnSkin oneAnimal = new DrawnSkin();
        DrawnSkin otherAnimal = new DrawnSkin();
        drawnIn(oneAnimal, first, 4);
        int uploads = this.rig.uploads.size();
        assertEquals(first.own().key(), drawnIn(otherAnimal, second, 1));
        assertEquals(uploads, this.rig.uploads.size(), "the second animal needs no bake");
    }

    @Test
    void aMaleAndAFemaleHaveDifferentKeys() {
        BakeKey male = lookOf(genome(Gender.MALE, "")).own().key();
        BakeKey female = lookOf(genome(Gender.FEMALE, "")).own().key();

        assertNotEquals(male, female);
        assertEquals("male/base", files(male).getFirst());
        assertEquals("female/base", files(female).getFirst());
    }

    @Test
    void aTriceratopsHasExactlyOneHornRowInOneColour() {
        Map<String, String> endings = Map.of("brown", "", "grey", "_grey", "black", "_black");
        for (Gender sex : Gender.values()) {
            for (int set = 1; set <= 4; set++) {
                for (Map.Entry<String, String> colour : endings.entrySet()) {
                    DinoData genome = genome(sex, horns("horn" + set, colour.getKey()));
                    List<String> horns =
                            files(lookOf(TRICERATOPS, genome).own().key()).stream()
                                    .filter(file -> file.contains("/horn"))
                                    .toList();
                    String folder = sex.getSerializedName() + "/";
                    assertEquals(List.of(folder + "horn" + set + colour.getValue()), horns);
                }
            }
        }
    }

    @Test
    void anAnimalWithNoHornPickHasTheHornsOfItsId() {
        DinoData genome = genome(Gender.FEMALE, "");
        UUID id = UUID.fromString("00000000-0000-0000-0000-00000000000a");
        Look look = SkinLooks.lookOf(new DrawnSkin(), animal(TRICERATOPS, genome, id, 0), source());

        assertEquals("female/horn3_black", files(look.own().key()).getLast());
    }

    @Test
    void theYellowTipRowLiesOverTheHornRow() {
        DinoData plain = genome(Gender.MALE, horns("horn2", "grey"));
        DinoData tipped = plain.withVariation(variation(Gender.MALE, 1, Map.of(), true, false));

        List<String> layers = files(lookOf(TRICERATOPS, tipped).own().key());
        int horns = layers.indexOf("male/horn2_grey");
        assertTrue(horns > 0, layers.toString());
        assertEquals("shared/horn2_yellow", layers.get(horns + 1));
        assertEquals(1, layers.stream().filter(file -> file.endsWith("_yellow")).count());

        List<String> withNoTips = files(lookOf(TRICERATOPS, plain).own().key());
        assertFalse(withNoTips.stream().anyMatch(file -> file.endsWith("_yellow")));
    }

    @Test
    void aMixedLookTakesEachBodyLayerFromItsPickedSet() {
        LayerPicks picks =
                new LayerPicks(
                        Map.of("base", "jw", "eyes", "jw"),
                        List.of(layer("", "back"), layer("jw", "belly")));

        assertEquals(
                List.of("jw/female/base", "female/back", "jw/female/belly", "female/eyes"),
                filesOf(genome(Gender.FEMALE, look("", picks))),
                "the eyes are those of the drawn model");
    }

    @Test
    void aLookWithNoPickedBaseHasTheBaseOfTheSetThatItDraws() {
        assertEquals(
                List.of("jw/male/base", "male/back", "jw/male/eyes"),
                filesOf(mixed(Gender.MALE, "jw", layer("", "back"))));
    }

    @Test
    void aSavedOrderIsDrawnExactlyAlsoWhenItIsTheReverseOfTheArtistsOrder() {
        assertEquals(
                List.of(
                        "female/base",
                        "female/belly",
                        "female/stripes",
                        "female/back",
                        "female/eyes"),
                filesOf(
                        mixed(
                                Gender.FEMALE,
                                "",
                                layer("", "belly"),
                                layer("", "stripes"),
                                layer("", "back"))));
    }

    @Test
    void aWholeSetKeepsALayerPaintedUnderTheBellyUnderIt() {
        assertEquals(
                List.of(
                        "jw/female/base",
                        "jw/female/back",
                        "jw/female/stripes",
                        "jw/female/belly",
                        "jw/female/eyes"),
                filesOf(genome(Gender.FEMALE, "jw")));
    }

    @Test
    void aRowUnderARowThatIsAlsoUnderAnotherLiesUnderBoth() {
        SpeciesLayers.Layer low = pattern("low", "middle");
        SpeciesLayers.Layer middle = pattern("middle", "top");
        SpeciesLayers.Layer top = pattern("top", null);
        SpeciesLayers.Layer alone = pattern("alone", "gone");

        assertEquals(
                List.of(alone, low, middle, top),
                SkinLooks.inDrawingOrder(List.of(low, alone, top, middle)));
    }

    @Test
    void anEntryWithNoFileForTheDrawnModelIsLeftOutWithOneNotice() {
        DinoData genome = mixed(Gender.FEMALE, "", layer("sorna", "stripes"), layer("", "back"));

        List<String> lines =
                BakerRig.linesOf(() -> {
                    assertEquals(
                            List.of("female/base", "female/back", "female/eyes"), filesOf(genome));
                    filesOf(genome);
                });

        assertEquals(
                List.of(
                        "Missing skin layer for the drawn model: projectnublar:velociraptor, sorna"
                                + " set, layer stripes for projectnublar:velociraptor"),
                lines);
    }

    @Test
    void aFittedLayerWhoseFileIsGoneIsNamedOnceInTheLog() {
        String gone = "textures/entity/velociraptor/sorna/on_velociraptor/male/quills.png";
        this.exists = file -> !file.getPath().equals(gone);

        List<String> lines =
                BakerRig.linesOf(() ->
                        assertEquals(
                                List.of("male/base", "male/eyes"),
                                filesOf(mixed(Gender.MALE, "", layer("sorna", "quills")))));

        assertEquals(
                List.of("Missing skin layer for the drawn model: projectnublar:" + gone), lines);
    }

    @Test
    void aFemaleWithTheMaleQuillsInHerOrderDrawsNoQuills() {
        VariantLayer quills = layer("sorna", "quills");

        List<String> lines =
                BakerRig.linesOf(() -> {
                    assertEquals(
                            List.of("female/base", "female/eyes"),
                            filesOf(mixed(Gender.FEMALE, "", quills)));
                    assertEquals(
                            List.of("sorna/female/base", "sorna/female/eyes"),
                            filesOf(mixed(Gender.FEMALE, "sorna", quills)));
                });

        assertEquals(List.of(), lines, "she can inherit them, so this is no fault");
        assertEquals(
                List.of("male/base", "sorna/on_velociraptor/male/quills", "male/eyes"),
                filesOf(mixed(Gender.MALE, "", quills)));
    }

    @Test
    void aSetWithItsOwnModelDrawsThatModel() {
        Look look = lookOf(genome(Gender.FEMALE, "sorna"));

        assertEquals(SORNA_MODEL, look.model());
        assertEquals("sorna/female/base", files(look.own().key()).getFirst());
    }

    @Test
    void aBrokenSetWithItsOwnModelDrawsTheBaseSetOnTheModelOfTheSpecies() {
        this.exists = file -> !file.getPath().endsWith("sorna/male/stripes.png");
        LayerColour colour = LayerColour.of(BROWN);
        DinoData genome =
                genome(Gender.MALE, "sorna")
                        .withLayerColours(
                                Map.of(layer("sorna", "back"), colour, layer("", "back"), colour));

        Look look = lookOf(genome);

        assertEquals(RAPTOR, look.model());
        assertEquals(
                List.of("male/base", "male/back", "male/stripes", "male/belly", "male/eyes"),
                files(look.own().key()));
        assertEquals(
                LayerTint.pack(colour, BASE_MEDIAN, false),
                look.own().key().layers().get(1).packedColour());
        assertEquals("sorna/female/base", filesOf(genome(Gender.FEMALE, "sorna")).getFirst());
    }

    @Test
    void aBrokenSetOnTheModelOfTheSpeciesDrawsTheBaseSetInItsColours() {
        this.exists = file -> !file.getPath().endsWith("jw/male/eyes.png");
        LayerColour ofTheBaseSet = LayerColour.of(BROWN);
        DinoData genome =
                genome(Gender.MALE, "jw")
                        .withLayerColours(
                                Map.of(
                                        layer("jw", "back"),
                                        LayerColour.of(GREEN),
                                        layer("", "back"),
                                        ofTheBaseSet));

        BakeKey key = lookOf(genome).own().key();

        assertEquals("male/base", files(key).getFirst());
        assertEquals(
                LayerTint.pack(ofTheBaseSet, BASE_MEDIAN, false),
                key.layers().get(1).packedColour());
    }

    @Test
    void aPickFromABrokenSetIsTheSameLayerOfTheBaseSet() {
        this.exists = file -> !file.getPath().endsWith("jw/female/eyes.png");

        assertEquals(
                List.of("female/base", "female/belly", "female/back", "female/eyes"),
                filesOf(mixed(Gender.FEMALE, "", layer("jw", "belly"), layer("", "back"))));
    }

    @Test
    void aPickedBaseOfABrokenSetIsTheOneOfTheBaseSet() {
        this.exists = file -> !file.getPath().endsWith("jw/female/eyes.png");
        LayerPicks picks = new LayerPicks(Map.of("base", "jw"), List.of(layer("", "back")));

        assertEquals(
                List.of("female/base", "female/back", "female/eyes"),
                filesOf(genome(Gender.FEMALE, look("", picks))));
    }

    @Test
    void aPickedBaseWithNoFileForTheDrawnModelIsTheOneOfTheOwnSet() {
        LayerPicks picks = new LayerPicks(Map.of("base", "sorna"), List.of(layer("jw", "back")));

        List<String> lines =
                BakerRig.linesOf(() ->
                        assertEquals(
                                List.of("jw/female/base", "jw/female/back", "jw/female/eyes"),
                                filesOf(genome(Gender.FEMALE, look("jw", picks)))));

        assertEquals(
                List.of(
                        "Missing skin layer for the drawn model: projectnublar:velociraptor, sorna"
                                + " set, layer base for projectnublar:velociraptor"),
                lines);
    }

    /** The first frames after a join: the server has not sent the species yet. */
    @Test
    void anAnimalOfASpeciesThatTheServerDidNotSendYetDrawsItsBaseSet() {
        DinoData genome =
                brownBack(mixed(Gender.MALE, "", layer("jw", "belly"), layer("", "back")));
        SkinLooks.Animal animal =
                new SkinLooks.Animal().set(RAPTOR, genome, ANIMAL, BASE, RAPTOR, null, 0);

        BakeKey key = SkinLooks.lookOf(new DrawnSkin(), animal, source()).own().key();

        // The one known set stands in for the other one.
        assertEquals(List.of("male/base", "male/belly", "male/back", "male/eyes"), files(key));
        assertEquals(
                LayerTint.pack(LayerColour.of(BROWN), null, false),
                key.layers().get(2).packedColour(),
                "no median is known");
    }

    @Test
    void anAnimalWithNoSavedColourDrawsItsPaintedTexels() {
        Look look = lookOf(genome(Gender.FEMALE, ""));

        for (BakeLayer layer : look.own().key().layers()) {
            assertEquals(LayerTint.NONE, layer.packedColour(), layer.toString());
        }
        int[] expected = new int[BakerRig.SIDE * BakerRig.SIDE];
        Arrays.fill(expected, PAINTED);
        assertEquals(Arrays.toString(expected), Arrays.toString(baked(look.own())));
        // The base and the eyes are laid once, a colour layer with no colour two times.
        assertEquals(
                List.of(1, 2, 2, 2, 1),
                look.own().key().layers().stream().map(BakeLayer::passes).toList());
    }

    @Test
    void aFixedDetailDrawsItsPaintedTexels() {
        DinoData genome =
                genome(Gender.FEMALE, "")
                        .withLayerColours(Map.of(layer("", "eyes"), LayerColour.of(GREEN)));

        BakeLayer eyes = lookOf(genome).own().key().layers().getLast();

        assertEquals("textures/entity/velociraptor/female/eyes.png", eyes.texture().getPath());
        assertEquals(LayerTint.NONE, eyes.packedColour());
        assertEquals(1, eyes.passes());
    }

    @Test
    void aColourMovesFromTheMedianOfTheSetOfItsLayer() {
        VariantLayer own = layer("", "back");
        VariantLayer other = layer("jw", "back");
        LayerColour brown = LayerColour.of(BROWN);
        LayerColour green = LayerColour.of(GREEN);
        Map<VariantLayer, LayerColour> colours = Map.of(own, brown, other, green);

        BakeLayer picked =
                lookOf(mixed(Gender.FEMALE, "", other).withLayerColours(colours))
                        .own()
                        .key()
                        .layers()
                        .get(1);
        assertEquals(LayerTint.pack(green, JW_MEDIAN, false), picked.packedColour());

        // A colour of the player lies over a rolled one.
        DinoData rolled =
                genome(Gender.FEMALE, "")
                        .withVariation(
                                variation(Gender.FEMALE, 1, Map.of(own, green), false, false));
        assertEquals(
                LayerTint.pack(green, BASE_MEDIAN, false),
                lookOf(rolled).own().key().layers().get(1).packedColour());
        assertEquals(
                LayerTint.pack(brown, BASE_MEDIAN, false),
                lookOf(rolled.withLayerColours(colours))
                        .own()
                        .key()
                        .layers()
                        .get(1)
                        .packedColour());
    }

    @Test
    void aSolidLayerIsLaidTwoTimesAndASeeThroughOneOnce() {
        LayerColour halfClear = new LayerColour(BROWN, 100, 50, 100);
        DinoData genome =
                genome(Gender.FEMALE, "")
                        .withLayerColours(
                                Map.of(
                                        layer("", "base"), halfClear,
                                        layer("", "back"), halfClear,
                                        layer("", "belly"), LayerColour.of(GREEN)));

        List<BakeLayer> layers = lookOf(genome).own().key().layers();

        assertEquals(List.of(1, 1, 2, 2, 1), layers.stream().map(BakeLayer::passes).toList());
        assertTrue(LayerTint.isSolid(layers.getFirst().packedColour()), "nothing is under it");
        assertEquals(
                List.of(1, 2, 2, 2, 1),
                lookOf(genome).standIns().getFirst().key().layers().stream()
                        .map(BakeLayer::passes)
                        .toList(),
                "with no colours");
    }

    /** The packed colours of a raptor that wears its whole set, from the base to the eyes. */
    private List<Integer> packedColours(DinoData genome) {
        return lookOf(genome).own().key().layers().stream().map(BakeLayer::packedColour).toList();
    }

    private static DinoData coloured(String layer, LayerColour colour) {
        return genome(Gender.FEMALE, "").withLayerColours(Map.of(layer("", layer), colour));
    }

    private int[] bakedSkin(DinoData genome) {
        return baked(lookOf(genome).own());
    }

    /** A texel of the base alone, as where no other layer lies over it. */
    private int baseTexel(DinoData genome) {
        int[] texels = new int[BakerRig.SIDE * BakerRig.SIDE];
        LayerCompositor.composite(texels, lookOf(genome).own().sources().get().subList(0, 1));
        return texels[0];
    }

    @Test
    void onlyAColouredLayerGetsARecolourShiftedFromItsMedian() {
        DinoData genome =
                genome(Gender.FEMALE, "")
                        .withLayerColours(
                                Map.of(
                                        layer("", "back"), LayerColour.of(BROWN),
                                        layer("", "eyes"), LayerColour.of(GREEN)));

        int back = LayerTint.pack(LayerColour.of(BROWN), BASE_MEDIAN, false);
        assertNotEquals(LayerTint.NONE, back);
        assertEquals(
                List.of(LayerTint.NONE, back, LayerTint.NONE, LayerTint.NONE, LayerTint.NONE),
                packedColours(genome),
                "base, back, stripes and belly with no colour, fixed eyes");
    }

    @Test
    void aLayerWithNoMedianOnTheClientTakesTheHueOnly() {
        int belly = packedColours(coloured("belly", LayerColour.of(GREEN))).get(3);

        assertEquals(LayerTint.pack(LayerColour.of(GREEN), null, false), belly);
        assertEquals(127, ARGB.blue(belly), "each texel keeps its own lightness");
    }

    /** The sliders of a layer reach its skin: here 60 % tint and 40 % opacity. */
    @Test
    void aLayerPacksItsTintAndOpacity() {
        LayerColour belly = new LayerColour(GREEN, 100, 40, 60);

        int packed = packedColours(coloured("belly", belly)).get(3);

        assertEquals(0x96, ARGB.alpha(packed), "9 of 15 tint, 6 of 15 opacity");
        assertEquals(LayerTint.pack(belly, null, false), packed);
    }

    /**
     * At 0 % tint strength a layer goes back to its painted colour, and at 100 % it has its own.
     */
    @Test
    void aLayerWithNoTintStrengthDrawsItsPaintedTexels() {
        assertEquals(PAINTED, baseTexel(coloured("base", new LayerColour(GREEN, 100, 100, 0))));

        int green = baseTexel(coloured("base", new LayerColour(GREEN, 100, 100, 100)));
        assertEquals(LayerTint.hueOf(GREEN), LayerTint.hueOf(green), 2F / 256);
    }

    /** Nothing is under the base, so its opacity never draws. */
    @Test
    void theBaseIsAlwaysSolid() {
        DinoData genome = coloured("base", new LayerColour(BROWN, 100, 0, 60));

        BakeLayer base = lookOf(genome).own().key().layers().getFirst();

        assertEquals(0x9F, ARGB.alpha(base.packedColour()), "its tint strength stays");
        assertEquals(255, ARGB.alpha(baseTexel(genome)));
    }

    /** The opacity has 16 steps, so 98 % is solid too. */
    @Test
    void aSeeThroughLayerIsNotSolid() {
        assertEquals(2, passesOfTheBelly(100));
        assertEquals(2, passesOfTheBelly(98));
        assertEquals(1, passesOfTheBelly(50));
        assertEquals(1, passesOfTheBelly(0));
    }

    private int passesOfTheBelly(int opacityPercent) {
        LayerColour belly = new LayerColour(GREEN, 100, opacityPercent, 100);
        return lookOf(coloured("belly", belly)).own().key().layers().get(3).passes();
    }

    /** The Edit page changes the genome of the Sequencer in place; its preview must follow. */
    @Test
    void aGenomeColouredAgainInPlaceGetsItsNewRecolour() {
        DrawnSkin state = new DrawnSkin();
        SkinLooks.Source source = source();
        DinoData genome = brownBack(genome(Gender.FEMALE, ""));
        Look brown = SkinLooks.lookOf(state, animal(RAPTOR, genome, ANIMAL, 0), source);

        genome.setLayerColours(Map.of(layer("", "back"), LayerColour.of(GREEN)));
        Look green = SkinLooks.lookOf(state, animal(RAPTOR, genome, ANIMAL, 0), source);

        assertEquals(
                LayerTint.pack(LayerColour.of(BROWN), BASE_MEDIAN, false),
                brown.own().key().layers().get(1).packedColour());
        assertEquals(
                LayerTint.pack(LayerColour.of(GREEN), BASE_MEDIAN, false),
                green.own().key().layers().get(1).packedColour());
    }

    /**
     * The skin of an invisible animal is that of any other one, and solid, so the colour of
     * GeckoLib alone makes it faint: one alpha over the whole body, and no hole in it.
     */
    @Test
    void anInvisibleAnimalThatThePlayerSeesDrawsItsSkinInOneFaintAlpha() {
        LayerColour halfClear = new LayerColour(GREEN, 100, 40, 100);
        DinoData genome =
                genome(Gender.FEMALE, "")
                        .withLayerColours(
                                Map.of(layer("", "base"), halfClear, layer("", "back"), halfClear));

        int[] plain = bakedSkin(genome(Gender.FEMALE, ""));
        assertEquals(0x267A5C33, ARGB.multiply(plain[0], FAINT), "its painted colour, faint");
        for (int texel : bakedSkin(genome)) {
            assertEquals(0x26, ARGB.alpha(ARGB.multiply(texel, FAINT)));
        }
    }

    @Test
    void theUncolouredSkinOfALookHasItsOwnKeyAndRoom() {
        DinoData whole = genome(Gender.FEMALE, "");
        DinoData mixed = mixed(Gender.FEMALE, "", layer("jw", "belly"), layer("", "back"));
        BakeKey wholeSet = lookOf(whole).own().key();
        BakeKey bareMixed = lookOf(mixed).own().key();

        assertEquals(List.of("WHOLE_SET"), rooms(lookOf(whole)), "one skin, not two");
        assertEquals(List.of("PLAIN", "WHOLE_SET"), rooms(lookOf(brownBack(whole))));
        assertEquals(wholeSet, lookOf(brownBack(whole)).standIns().getFirst().key());

        assertEquals(List.of("UNCOLOURED", "WHOLE_SET"), rooms(lookOf(mixed)));
        assertEquals(List.of("PLAIN", "UNCOLOURED", "WHOLE_SET"), rooms(lookOf(brownBack(mixed))));
        assertEquals(bareMixed, lookOf(brownBack(mixed)).standIns().getFirst().key());
        assertEquals(wholeSet, lookOf(brownBack(mixed)).standIns().getLast().key());
        for (BakeLayer layer : bareMixed.layers()) {
            assertEquals(LayerTint.NONE, layer.packedColour());
        }
    }

    @Test
    void anAnimalWithEditedColoursGoesFirstAndYellowTipsAreNoWholeSet() {
        DinoData edited =
                brownBack(genome(Gender.FEMALE, ""))
                        .withVariation(variation(Gender.FEMALE, 1, Map.of(), false, true));
        assertEquals(List.of("PRIORITY", "WHOLE_SET"), rooms(lookOf(edited)));

        DinoData tipped =
                genome(Gender.MALE, horns("horn4", "brown"))
                        .withVariation(variation(Gender.MALE, 1, Map.of(), true, false));
        Look look = lookOf(TRICERATOPS, tipped);
        assertEquals(List.of("UNCOLOURED", "WHOLE_SET"), rooms(look));
        assertEquals("male/horn4", files(look.standIns().getFirst().key()).getLast());
    }

    private static List<String> rooms(Look look) {
        List<String> rooms = new ArrayList<>(List.of(look.own().room().name()));
        look.standIns().forEach(standIn -> rooms.add(standIn.room().name()));
        return rooms;
    }

    @Test
    void withTheUncolouredRoomAtItsLimitAMixedLookDrawsTheUncolouredSkinOfItsBodysSet() {
        Look look = lookOf(mixed(Gender.FEMALE, "jw", layer("", "belly")));
        BakeKey wholeSet = lookOf(genome(Gender.FEMALE, "jw")).own().key();
        List<BakeKey> others = new ArrayList<>();
        for (int i = 1; i <= 16; i++) {
            others.add(BakeKey.of(RAPTOR, wholeSet.layers(), LookPart.PLAIN, i));
        }
        Runnable herd = () -> others.forEach(key -> this.rig.ask(key, Room.UNCOLOURED));
        for (int i = 0; i < 17; i++) {
            this.rig.frame(herd);
        }

        DrawnSkin state = new DrawnSkin();
        List<Identifier> drawn = new ArrayList<>();
        for (int i = 0; i < 40; i++) {
            this.rig.frame(() -> {
                herd.run();
                drawn.add(draw(state, look));
            });
        }

        assertEquals(look.baseFile(), drawn.getFirst());
        for (Identifier texture : drawn.subList(1, drawn.size())) {
            assertEquals(wholeSet, this.rig.baker.keyOf(texture));
        }
        // The herd walks out of view, so the look gets a place of its own.
        assertEquals(look.own().key(), drawnIn(state, look, 25));
    }

    @Test
    void theBaseFileAloneIsDrawnOnlyBeforeTheFirstBake() {
        DinoData genome =
                brownBack(mixed(Gender.FEMALE, "", layer("jw", "belly"), layer("", "back")));
        Look look = lookOf(genome);
        DrawnSkin state = new DrawnSkin();

        assertEquals("textures/entity/velociraptor/female/base.png", look.baseFile().getPath());
        assertEquals(look.baseFile(), frame(state, look));
        List<BakeKey> drawn = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            BakeKey key = this.rig.baker.keyOf(frame(state, look));
            assertNotNull(key, "a finished skin in frame " + (i + 2));
            drawn.add(key);
        }

        assertEquals(look.own().key(), drawn.getLast());
        assertNull(state.waitingFor());
        List<BakeKey> ofTheLook = new ArrayList<>(List.of(look.own().key()));
        look.standIns().forEach(standIn -> ofTheLook.add(standIn.key()));
        assertTrue(ofTheLook.containsAll(drawn), "never the skin of another animal");
    }

    @Test
    void theSkinBeforeStaysInViewUntilTheNewOneIsUploaded() {
        DrawnSkin state = new DrawnSkin();
        SkinLooks.Source source = source();
        DinoData genome = brownBack(genome(Gender.FEMALE, ""));
        Look before = SkinLooks.lookOf(state, animal(RAPTOR, genome, ANIMAL, 0), source);
        assertEquals(before.own().key(), drawnIn(state, before, 4));

        DinoData green = genome.withLayerColours(Map.of(layer("", "back"), LayerColour.of(GREEN)));
        Look after = SkinLooks.lookOf(state, animal(RAPTOR, green, ANIMAL, 0), source);
        assertEquals(before.own().key(), drawnIn(state, after, 1), "the frame of the change");
        assertEquals(after.own().key(), state.waitingFor());
        assertEquals(after.own().key(), drawnIn(state, after, 1), "the next one");
        assertNull(state.waitingFor());
    }

    @Test
    void aStandInOfTheLookBeforeIsNotKept() {
        // The one place for a skin with colours is in use, so this animal never gets its own.
        this.rig.baker.sizes(1, 1);
        SkinLooks.Source source = source();
        Look ofTheCrowd = lookOf(brownBack(genome(Gender.MALE, "")));
        DrawnSkin crowd = new DrawnSkin();
        drawnIn(crowd, ofTheCrowd, 4);

        DrawnSkin state = new DrawnSkin();
        DinoData female = brownBack(genome(Gender.FEMALE, ""));
        Look before = SkinLooks.lookOf(state, animal(RAPTOR, female, ANIMAL, 0), source);
        DinoData male =
                genome(Gender.MALE, "jw")
                        .withLayerColours(Map.of(layer("jw", "back"), LayerColour.of(GREEN)));
        Look after = SkinLooks.lookOf(state, animal(RAPTOR, male, ANIMAL, 0), source);
        List<BakeKey> drawn = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            Look look = i < 4 ? before : after;
            this.rig.frame(() -> {
                draw(crowd, ofTheCrowd);
                drawn.add(this.rig.baker.keyOf(draw(state, look)));
            });
        }

        assertEquals(before.standIns().getFirst().key(), drawn.get(3));
        assertEquals(after.standIns().getFirst().key(), drawn.getLast());
    }

    @Test
    void anAnimalOfAScreenAsksForItsSkinInTheRoomOfThatScreen() {
        Look look = lookOf(genome(Gender.FEMALE, ""));
        DrawnSkin preview = new DrawnSkin();
        assertNull(preview.screenRoom());
        preview.showInScreen(Room.PREVIEW);
        assertEquals(Room.PREVIEW, preview.screenRoom());

        Identifier texture = frame(preview, look);

        assertEquals(look.own().key(), this.rig.baker.keyOf(texture), "ready in its own frame");
        assertNull(preview.waitingFor());
        DrawnSkin ofTheWorld = new DrawnSkin();
        assertEquals(look.baseFile(), frame(ofTheWorld, look), "another room has no skin yet");
    }

    @Test
    void aSecondViewOfAnAnimalInOneFrameAsksForNothing() {
        Look look = lookOf(genome(Gender.FEMALE, ""));
        DrawnSkin state = new DrawnSkin();
        drawnIn(state, look, 2);

        FrameCount.next();
        Identifier first = draw(state, look);
        // With no skin left, a second question would give the base file.
        this.rig.baker.clear();
        assertSame(first, draw(state, look));
        FrameCount.next();
        assertEquals(look.baseFile(), draw(state, look));
    }

    @Test
    void anUnchangedAnimalBuildsNoKeyInItsSecondFrame() {
        DrawnSkin state = new DrawnSkin();
        SkinLooks.Source source = source();
        DinoData genome = brownBack(genome(Gender.FEMALE, ""));
        Look first = SkinLooks.lookOf(state, animal(RAPTOR, genome, ANIMAL, 0), source);
        int questions = this.fileQuestions;
        assertTrue(questions > 0);

        assertSame(first, SkinLooks.lookOf(state, animal(RAPTOR, genome, ANIMAL, 0), source));
        // The server sends an equal genome as a new object.
        DinoData equal = brownBack(genome(Gender.FEMALE, ""));
        UUID sameId = new UUID(ANIMAL.getMostSignificantBits(), ANIMAL.getLeastSignificantBits());
        assertSame(first, SkinLooks.lookOf(state, animal(RAPTOR, equal, sameId, 0), source));
        assertEquals(questions, this.fileQuestions);
    }

    /** A genome that the server sent again is compared by its values in one frame only. */
    @Test
    void anEqualValueIsComparedByItsContentOnlyOnce() {
        List<Object> compares = new ArrayList<>();
        class Value {
            @Override
            public boolean equals(Object other) {
                compares.add(this);
                return other instanceof Value;
            }

            @Override
            public int hashCode() {
                return 1;
            }
        }
        DrawnSkin state = new DrawnSkin();
        Look look = lookOf(genome(Gender.MALE, ""));
        state.keep(look, new Object[] {new Value(), null});

        Object[] sentAgain = {new Value(), null};
        for (int frame = 0; frame < 3; frame++) {
            assertSame(look, state.lookOf(sentAgain));
        }

        assertEquals(1, compares.size());
    }

    @Test
    void theTextureOfAFrameHoldsOnlyForThatFrameAndThatLook() {
        DrawnSkin state = new DrawnSkin();
        Look look = lookOf(genome(Gender.MALE, ""));
        Identifier texture = id("dino_bake/slot_3");
        assertNull(state.textureOf(0));

        state.drewIn(texture, 5);
        assertSame(texture, state.textureOf(5));
        assertNull(state.textureOf(6));

        state.keep(look, new Object[0]);
        assertNull(state.textureOf(5), "a new look");
        state.drewIn(texture, 5);
        state.showInScreen(Room.PRIORITY);
        assertNull(state.textureOf(5), "another room");
    }

    @Test
    void eachValueOfAnAnimalThatChangesItsLookMakesANewOne() {
        SkinLooks.Source source = source();
        SpeciesProjection species = projection(RAPTOR);
        SpeciesProjection otherMedians = new SpeciesProjection(RAPTOR, 2, "cretaceous");
        DinoData genome = genome(Gender.MALE, "");
        CloneVariation tipped = variation(Gender.MALE, 1, Map.of(), true, false);
        Map<String, SkinLooks.Animal> changes =
                Map.of(
                        "colours of the player", raptor(brownBack(genome), ANIMAL, BASE, species),
                        "rolled values",
                                raptor(genome.withVariation(tipped), ANIMAL, BASE, species),
                        "picks", raptor(genome(Gender.MALE, "jw"), ANIMAL, BASE, species),
                        "skin set", raptor(genome, ANIMAL, JW, species),
                        "species data", raptor(genome, ANIMAL, BASE, otherMedians),
                        "id", raptor(genome, new UUID(1, 1), BASE, species),
                        "carcass step", animal(RAPTOR, genome, ANIMAL, 1));

        changes.forEach((change, animal) -> {
            DrawnSkin state = new DrawnSkin();
            Look before = SkinLooks.lookOf(state, raptor(genome, ANIMAL, BASE, species), source);
            Look after = SkinLooks.lookOf(state, animal, source);
            assertNotSame(before, after, change);
            assertSame(after, SkinLooks.lookOf(state, animal, source), change);
        });
        Look fresh = lookOf(genome);
        Look decayed = SkinLooks.lookOf(new DrawnSkin(), changes.get("carcass step"), source);
        assertNotEquals(fresh.own().key(), decayed.own().key());
    }

    private static SkinLooks.Animal raptor(
            DinoData genome, UUID id, SkinSet set, SpeciesProjection projection) {
        return new SkinLooks.Animal().set(RAPTOR, genome, id, set, RAPTOR, projection, 0);
    }

    @Test
    void aReloadOfTheFilesMakesTheLookAgain() {
        DrawnSkin state = new DrawnSkin();
        SkinLooks.Source source = source();
        SkinLooks.Animal animal = animal(RAPTOR, genome(Gender.MALE, ""), ANIMAL, 0);
        Look before = SkinLooks.lookOf(state, animal, source);

        this.loads = new Object();

        assertNotSame(before, SkinLooks.lookOf(state, animal, source));
    }

    @Test
    void aSexSwapOfAnUncolouredAnimalBuildsANewKey() {
        DrawnSkin state = new DrawnSkin();
        SkinLooks.Source source = source();
        // An animal of an old save: only its gene says its sex.
        DinoData genome = new DinoData();
        Look female = SkinLooks.lookOf(state, animal(RAPTOR, genome, ANIMAL, 0), source);
        genome.setGeneValue(Genes.byName("gender"), 2);
        Look male = SkinLooks.lookOf(state, animal(RAPTOR, genome, ANIMAL, 0), source);

        assertEquals("female/base", files(female.own().key()).getFirst());
        assertEquals("male/base", files(male.own().key()).getFirst());
    }

    @Test
    void growthDoesNotChangeTheKey() {
        DinoData small =
                genome(Gender.FEMALE, "")
                        .withVariation(variation(Gender.FEMALE, 0.5, Map.of(), false, false));
        DinoData large =
                genome(Gender.FEMALE, "")
                        .withVariation(variation(Gender.FEMALE, 1.5, Map.of(), false, false));

        assertEquals(lookOf(small).own().key(), lookOf(large).own().key());
    }

    @Test
    void theBaseRowIsNotCountedTwiceInTheKey() {
        DinoData genome =
                genome(Gender.FEMALE, "")
                        .withLayerColours(Map.of(layer("", "base"), LayerColour.of(BROWN)));

        List<String> layers = filesOf(genome);

        assertEquals(1, layers.stream().filter(file -> file.endsWith("/base")).count());
        assertEquals("female/base", layers.getFirst());
        assertEquals(
                LayerTint.pack(LayerColour.of(BROWN), null, true),
                lookOf(genome).own().key().layers().getFirst().packedColour());
    }
}
