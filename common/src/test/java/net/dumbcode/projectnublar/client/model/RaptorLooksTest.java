package net.dumbcode.projectnublar.client.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.ChimeraSplit;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.EyeSide;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.LayerPicks;
import net.dumbcode.projectnublar.api.dinosaur.LookRows;
import net.dumbcode.projectnublar.api.dinosaur.PigmentCondition;
import net.dumbcode.projectnublar.api.dinosaur.PigmentLook;
import net.dumbcode.projectnublar.api.dinosaur.PigmentLook.Chimera;
import net.dumbcode.projectnublar.api.dinosaur.PigmentLook.HalfLook;
import net.dumbcode.projectnublar.api.dinosaur.PigmentTable;
import net.dumbcode.projectnublar.api.dinosaur.SkinData;
import net.dumbcode.projectnublar.api.dinosaur.SkinModel;
import net.dumbcode.projectnublar.api.dinosaur.SkinSet;
import net.dumbcode.projectnublar.api.dinosaur.SkinSets;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesLayers;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.client.renderer.bake.BakerRig;
import net.dumbcode.projectnublar.client.renderer.bake.DrawnSkin;
import net.dumbcode.projectnublar.client.renderer.bake.LayerCompositor;
import net.dumbcode.projectnublar.client.renderer.bake.LayerSources;
import net.dumbcode.projectnublar.client.renderer.mask.ModelSurface;
import net.dumbcode.projectnublar.client.renderer.mask.Occupancy;
import net.dumbcode.projectnublar.client.renderer.mask.SparseLayer;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The shipped Velociraptor on its two models: one crest, whatever the order of its layers, and no
 * paint on quills that it does not have. The layer files, the models and the pigment table are
 * those of the mod.
 */
class RaptorLooksTest {
    private static final int SIDE = 1024;
    private static final String CREST = "crest";

    /** The arm quills. No layer file of the mod paints them. */
    private static final Set<String> ARM_QUILLS =
            Set.of("quills14", "quills15", "quills16", "quills17");

    private static final List<SkinSet> SETS = List.of(PigmentRig.BASE, PigmentRig.SORNA);
    private static final LookRows.Fitted ROWS = new SpeciesLayers.OfSpecies(PigmentRig.RAPTOR);

    private static final SpeciesProjection PROJECTION =
            new SpeciesProjection(
                    PigmentRig.RAPTOR,
                    2,
                    "cretaceous",
                    List.of(),
                    Optional.empty(),
                    0,
                    1,
                    1,
                    1,
                    1,
                    1,
                    new SkinData(
                            SETS.stream().map(SkinData.Entry::new).toList(), Optional.empty()));

    private static final GlowRig FILES = new GlowRig();
    private static final Map<Identifier, ModelSurface> SURFACES = new HashMap<>();
    private static PigmentTable table;

    @BeforeAll
    static void readTheModelsAndTheTable() throws IOException {
        TestBootstrap.ensure();
        for (Identifier model : List.of(PigmentRig.RAPTOR, PigmentRig.SORNA_MODEL)) {
            SURFACES.put(model, ModelSurfaces.make(FILES.shippedModel(model.getPath()), SIDE));
        }
        table = GlowRig.shippedTable(PigmentRig.RAPTOR.getPath());
    }

    @AfterAll
    static void forgetTheFiles() {
        FILES.layers.clear();
    }

    // The crests

    /** On its own model the body layers of a set paint its crest, the stripes among them. */
    @Test
    void aPickedCrestHidesTheCrestOfTheBodyAtEachPlaceInTheOrder() {
        SkinLooks.Source source = source(RaptorLooksTest::shipped);
        for (Gender sex : Gender.values()) {
            checkOneCrest(source, sex, PigmentRig.BASE, PigmentRig.SORNA);
            checkOneCrest(source, sex, PigmentRig.SORNA, PigmentRig.BASE);
        }
    }

    /** Lays the crest of {@code other} on an animal of the set {@code worn}. */
    private static void checkOneCrest(
            SkinLooks.Source source, Gender sex, SkinSet worn, SkinSet other) {
        Occupancy ofBody = crestOfBody(sex, worn, other);
        Identifier file =
                source.files().of(PigmentRig.RAPTOR, other.id(), sex).file(CREST, modelOf(worn));
        SparseLayer picked = source.texels().get(file);
        int layers = LookRows.defaultOrder(ROWS, SETS, worn.id(), sex).size();

        for (int place : new int[] {0, layers / 2, layers}) {
            DinoData genome = withCrest(sex, worn, other, place);
            int[] skin = skinOf(source, genome);

            String what = "%s, crest of '%s' at %d".formatted(sex, other.id(), place);
            assertEquals(0, paintedIn(skin, ofBody), what + ": the crest of the body");
            for (int i = 0; i < picked.size(); i++) {
                assertTrue(skin[picked.index(i)] != 0, what + ": the picked crest");
            }
        }
    }

    /** A resource pack can have smaller files of the Sorna set. The baker leaves that crest out. */
    @Test
    void aPickedCrestOfAnotherSizeLeavesTheCrestOfTheBody() {
        SparseLayer smaller = BakerRig.painted(0x808080, SIDE / 2);
        SkinLooks.Source source =
                source((file, _) ->
                        file.getPath().contains("/sorna/") ? smaller : shipped(file, false));
        Occupancy ofBody = crestOfBody(Gender.MALE, PigmentRig.BASE, PigmentRig.SORNA);
        int ownCrest = paintedIn(skinOf(source, PigmentRig.animal(Gender.MALE, "")), ofBody);
        assertTrue(ownCrest > 0, "the body has a crest");
        int layers = LookRows.defaultOrder(ROWS, SETS, SkinSets.BASE, Gender.MALE).size();

        for (int place : new int[] {0, layers}) {
            DinoData genome = withCrest(Gender.MALE, PigmentRig.BASE, PigmentRig.SORNA, place);
            int[] skin = skinOf(source, genome);

            assertEquals(ownCrest, paintedIn(skin, ofBody), "the crest at " + place);
        }
    }

    /** An animal with the layers of its set, and with the crest of another one at a place. */
    private static DinoData withCrest(Gender sex, SkinSet worn, SkinSet other, int place) {
        List<VariantLayer> order =
                new ArrayList<>(LookRows.defaultOrder(ROWS, SETS, worn.id(), sex));
        order.add(place, new VariantLayer(other.id(), CREST));
        return PigmentRig.withPicks(sex, worn.id(), new LayerPicks(Map.of(), order));
    }

    /** The texels of the crest that the crest of {@code other} hides on the model of a set. */
    private static Occupancy crestOfBody(Gender sex, SkinSet worn, SkinSet other) {
        Identifier model = modelOf(worn);
        for (SpeciesLayers.Layer row : ROWS.rows(other, model, sex)) {
            if (row.name().equals(CREST)) {
                ModelSurface surface = SURFACES.get(model == null ? PigmentRig.RAPTOR : model);
                return Occupancy.ofBones(surface, Set.copyOf(row.hides()));
            }
        }
        throw new AssertionError("no crest of '" + other.id() + "'");
    }

    // The quills

    @Test
    void theStripesOfAnAbundantFemaleGrowOntoNoQuills() {
        SkinLooks.Source source = source(RaptorLooksTest::shipped);
        DinoData normal = PigmentRig.animal(Gender.FEMALE, "");
        long painted = paintOf(layersOf(source, normal));

        for (double growth : new double[] {0.25, 0.5, 1}) {
            for (long seed : new long[] {1, 7, 21}) {
                List<SparseLayer> layers = layersOf(source, abundant(normal, growth, seed));

                String what = "growth %s, seed %d".formatted(growth, seed);
                assertTrue(paintOf(layers) > painted, what + ": the stripes do not grow");
                assertNoQuills(layers, what);
            }
        }
    }

    @Test
    void theStripesOfASecondHalfGrowOntoNoQuillsEither() {
        SkinLooks.Source source = source(RaptorLooksTest::shipped);
        DinoData normal = PigmentRig.animal(Gender.FEMALE, "");
        DinoData plain = chimera(normal, normal);
        DinoData striped = chimera(normal, abundant(normal, 1, 7));

        List<SparseLayer> layers = layersOf(source, striped);

        assertTrue(paintOf(layers) > paintOf(layersOf(source, plain)), "the stripes do not grow");
        assertNoQuills(layers, "the second half");
    }

    private static DinoData abundant(DinoData genome, double growth, long seed) {
        HalfLook look = new HalfLook(1, seed, Optional.empty(), growth);
        return PigmentRig.showing(genome, PigmentCondition.ABUNDANT, look);
    }

    private static DinoData chimera(DinoData genome, DinoData secondHalf) {
        Chimera second =
                new Chimera(
                        Map.of(),
                        secondHalf.pigment(),
                        secondHalf.variation().pigmentLook().main(),
                        ChimeraSplit.NOSE_TO_TAIL,
                        0,
                        0xB0C4DE,
                        EyeSide.LEFT);
        PigmentLook both = new PigmentLook(HalfLook.NONE, Optional.empty(), Optional.of(second));
        return PigmentRig.rolled(genome, genome.gender(), both, false);
    }

    private static void assertNoQuills(List<SparseLayer> layers, String what) {
        Occupancy quills = Occupancy.ofBones(SURFACES.get(PigmentRig.RAPTOR), ARM_QUILLS);
        for (SparseLayer layer : layers) {
            for (int i = 0; i < layer.size(); i++) {
                assertFalse(quills.contains(layer.index(i)), what + ": paint on a quill");
            }
        }
    }

    private static long paintOf(List<SparseLayer> layers) {
        return layers.stream().mapToLong(SparseLayer::size).sum();
    }

    // The shipped files

    private static @Nullable Identifier modelOf(SkinSet set) {
        return set.model().map(SkinModel::files).orElse(null);
    }

    private static boolean exists(Identifier file) {
        return RaptorLooksTest.class.getResource("/assets/projectnublar/" + file.getPath()) != null;
    }

    /** Reads a layer file once for all tests. */
    private static SparseLayer shipped(Identifier file, boolean ofMod) throws IOException {
        if (!FILES.layers.containsKey(file)) {
            String path = file.getPath();
            FILES.shippedLayer(
                    path.substring("textures/entity/".length(), path.length() - ".png".length()));
        }
        return FILES.layers.get(file);
    }

    private static SkinLooks.Source source(LayerSources.Reader reader) {
        SkinFiles.OfSpecies checked = SkinFiles.check(PROJECTION, RaptorLooksTest::exists);
        LayerSources texels = new BakerRig().baker.sources();
        texels.replace(LayerSources.decode(checked.skins(), reader, Runnable::run).join());
        return new SkinLooks.Source(
                SpeciesLayers.OfSpecies::new,
                (_, set, sex) -> checked.sets().get(set).get(sex),
                texels,
                () -> PROJECTION,
                _ -> table,
                (model, _) -> SURFACES.get(model));
    }

    /** What the bake lays of the finished skin of an animal. */
    private static List<LayerCompositor.Source> sourcesOf(
            SkinLooks.Source source, DinoData genome) {
        SkinSet worn = SkinSets.resolve(SETS, genome.lookChoices().phenotype().modelVariant());
        SkinLooks.Animal animal =
                new SkinLooks.Animal()
                        .set(
                                PigmentRig.RAPTOR,
                                genome,
                                PigmentRig.ANIMAL,
                                worn,
                                PigmentRig.RAPTOR,
                                PROJECTION,
                                0);
        return SkinLooks.lookOf(new DrawnSkin(), animal, source).own().sources().get();
    }

    /** The finished skin. As the baker does, it leaves a layer of another size out. */
    private static int[] skinOf(SkinLooks.Source source, DinoData genome) {
        int[] skin = new int[SIDE * SIDE];
        LayerCompositor.composite(
                skin,
                sourcesOf(source, genome).stream()
                        .filter(layer -> layer.main().texels().width() == SIDE)
                        .toList());
        return skin;
    }

    /** The texels of each layer, of both halves of a chimera. */
    private static List<SparseLayer> layersOf(SkinLooks.Source source, DinoData genome) {
        List<SparseLayer> layers = new ArrayList<>();
        for (LayerCompositor.Source layer : sourcesOf(source, genome)) {
            layers.add(layer.main().texels());
            if (layer.second() != null) {
                layers.add(layer.second().texels());
            }
        }
        return layers;
    }

    private static int paintedIn(int[] skin, Occupancy texels) {
        int painted = 0;
        for (int texel = 0; texel < skin.length; texel++) {
            painted += skin[texel] != 0 && texels.contains(texel) ? 1 : 0;
        }
        return painted;
    }
}
