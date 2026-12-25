package net.dumbcode.projectnublar.client.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.ChimeraSplit;
import net.dumbcode.projectnublar.api.dinosaur.CloneVariation;
import net.dumbcode.projectnublar.api.dinosaur.CloneVariation.RolledHorns;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.EyeSide;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.LayerPicks;
import net.dumbcode.projectnublar.api.dinosaur.LayerTint;
import net.dumbcode.projectnublar.api.dinosaur.LookChoices;
import net.dumbcode.projectnublar.api.dinosaur.LookRows;
import net.dumbcode.projectnublar.api.dinosaur.Palette;
import net.dumbcode.projectnublar.api.dinosaur.Phenotype;
import net.dumbcode.projectnublar.api.dinosaur.PigmentCondition;
import net.dumbcode.projectnublar.api.dinosaur.PigmentGene;
import net.dumbcode.projectnublar.api.dinosaur.PigmentGenes;
import net.dumbcode.projectnublar.api.dinosaur.PigmentLook;
import net.dumbcode.projectnublar.api.dinosaur.PigmentLook.Chimera;
import net.dumbcode.projectnublar.api.dinosaur.PigmentLook.HalfLook;
import net.dumbcode.projectnublar.api.dinosaur.PigmentLook.Vitiligo;
import net.dumbcode.projectnublar.api.dinosaur.RiskBehaviour;
import net.dumbcode.projectnublar.api.dinosaur.SkinData;
import net.dumbcode.projectnublar.api.dinosaur.SkinModel;
import net.dumbcode.projectnublar.api.dinosaur.SkinNumbers;
import net.dumbcode.projectnublar.api.dinosaur.SkinSet;
import net.dumbcode.projectnublar.api.dinosaur.SkinSets;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesLayers;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.api.dinosaur.VitiligoPattern;
import net.dumbcode.projectnublar.client.renderer.bake.BakeKey;
import net.dumbcode.projectnublar.client.renderer.bake.BakeLayer;
import net.dumbcode.projectnublar.client.renderer.bake.BakerRig;
import net.dumbcode.projectnublar.client.renderer.bake.DrawnSkin;
import net.dumbcode.projectnublar.client.renderer.bake.DrawnSkin.Look;
import net.dumbcode.projectnublar.client.renderer.bake.LayerCompositor;
import net.dumbcode.projectnublar.client.renderer.bake.LayerSources;
import net.dumbcode.projectnublar.client.renderer.detail.FrameCount;
import net.dumbcode.projectnublar.client.renderer.detail.RenderNotices;
import net.dumbcode.projectnublar.client.renderer.mask.SparseLayer;
import net.dumbcode.projectnublar.entity.dinosaur.BareDinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.CarcassEntity;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * What the carcass of an animal wears: the look of the animal, darker and duller in each of its
 * four steps. The species, its rows, its files and the graphics card are those of the test.
 */
class CarcassLookTest {
    private static final Identifier RAPTOR = id("velociraptor");
    private static final Identifier SORNA_MODEL = id("velociraptor_sorna");
    private static final UUID ANIMAL = new UUID(4, 6);

    /** The steps of a carcass: 0 is fresh, 3 is the last quarter of its time. */
    private static final int STEPS = 4;

    private static final SkinSet BASE = set("", null);
    private static final SkinSet JW = set("jw", null);
    private static final SkinSet SORNA = set("sorna", SORNA_MODEL);

    /** Every painted texel is this grey: 128 in each channel. */
    private static final int GREY = 0xFF808080;

    /** The median of a layer that is painted in {@link #GREY}. */
    private static final Palette.Median GREY_MEDIAN = new Palette.Median(0, 50);

    /** A colour in which each channel can be told from the others: 200, 100 and 50. */
    private static final int ORANGE = 0xC86432;

    /** A saved colour of 70 % opacity, and what step 2 makes of it. */
    private static final LayerColour ORANGE_THIN = new LayerColour(ORANGE, 100, 70, 100);

    private static final LayerColour DARK_ORANGE = new LayerColour(0x8C4623, 60, 70, 100);

    /** A saved colour with no tint strength shows the paint, here 128, and at step 2 89. */
    private static final LayerColour PAINT_ONLY = new LayerColour(ORANGE, 100, 100, 0);

    private static final LayerColour DARK_PAINT = new LayerColour(0x595959, 60, 100, 100);

    /** The texel row that each layer file paints; the base file paints all of them. */
    private static final Map<String, Integer> ROWS = Map.of("back", 1, "belly", 2, "eyes", 3);

    /** The strength and the seed that each hatch rolls, also for an animal with no condition. */
    private static final PigmentLook STRONG =
            new PigmentLook(
                    new HalfLook(0.8, 77, Optional.empty(), 0), Optional.empty(), Optional.empty());

    private final BakerRig rig = new BakerRig();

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

    private static SpeciesLayers.Layer row(String name, SpeciesLayers.Kind kind, int colour) {
        return new SpeciesLayers.Layer(name, kind, colour, null, false, null, List.of());
    }

    /** Each set has a base, a back, a belly and eyes, all on its own model. */
    private static List<SpeciesLayers.Layer> rowsOf(
            SkinSet set, @Nullable Identifier model, Gender sex) {
        if (!Objects.equals(set.model().map(SkinModel::files).orElse(null), model)) {
            return List.of();
        }
        return List.of(
                row("base", SpeciesLayers.Kind.BASE, 0),
                row("back", SpeciesLayers.Kind.PATTERN, 1),
                row("belly", SpeciesLayers.Kind.BELLY, 2),
                row("eyes", SpeciesLayers.Kind.DETAIL, SpeciesLayers.FIXED));
    }

    /**
     * The layers of the base set have a lighter paint here (192) than those of the others (128).
     * The belly of a Sorna female is lighter still (224).
     */
    private static SpeciesProjection projection() {
        List<SpeciesProjection.LayerMedian> layers = new ArrayList<>();
        layers.add(paint(SORNA, "belly", Gender.FEMALE, 0xE0E0E0));
        layers.add(paint(SORNA, "belly", Gender.MALE, 0x808080));
        for (SkinSet set : List.of(BASE, JW, SORNA)) {
            for (String name : List.of("base", "back", "belly")) {
                if (set != SORNA || !name.equals("belly")) {
                    layers.add(paint(set, name, null, set == BASE ? 0xC0C0C0 : 0x808080));
                }
            }
        }
        List<SkinData.Entry> sets =
                List.of(BASE, JW, SORNA).stream().map(SkinData.Entry::new).toList();
        return new SpeciesProjection(
                RAPTOR,
                2,
                "cretaceous",
                layers,
                Optional.empty(),
                0,
                1,
                1,
                1,
                1,
                1,
                new SkinData(sets, Optional.empty()));
    }

    private static SpeciesProjection.LayerMedian paint(
            SkinSet set, String name, @Nullable Gender sex, int rgb) {
        return new SpeciesProjection.LayerMedian(layer(set.id(), name), sex, GREY_MEDIAN, rgb);
    }

    /** A layer file: the base paints every texel, and each other layer the texels of one row. */
    private static SparseLayer painted(Identifier file) {
        String path = file.getPath();
        String name = path.substring(path.lastIndexOf('/') + 1, path.length() - ".png".length());
        int[] texels = new int[BakerRig.SIDE * BakerRig.SIDE];
        for (int texel = 0; texel < texels.length; texel++) {
            boolean isPainted = name.equals("base") || texel / BakerRig.SIDE == ROWS.get(name);
            texels[texel] = isPainted ? GREY : 0;
        }
        return SparseLayer.of(texels, BakerRig.SIDE, BakerRig.SIDE);
    }

    private SkinLooks.Source source() {
        LookRows.Fitted rows = CarcassLookTest::rowsOf;
        SkinFiles.OfSpecies files =
                SkinFiles.check(RAPTOR, SkinSets.of(projection().skins()), rows, _ -> true);
        SkinFiles.install(Map.of(RAPTOR, files));
        LayerSources texels = this.rig.baker.sources();
        texels.replace(
                LayerSources.decode(
                                List.copyOf(files.skins()),
                                (file, _) -> painted(file),
                                Runnable::run)
                        .join());
        Object loads = new Object();
        return new SkinLooks.Source(_ -> rows, SkinFiles::of, texels, () -> loads);
    }

    // The genomes of the test.

    private static VariantLayer layer(String set, String name) {
        return new VariantLayer(set, name);
    }

    private static DinoData genome(
            String variant,
            @Nullable LayerPicks picks,
            Map<VariantLayer, LayerColour> ofPlayer,
            Map<VariantLayer, LayerColour> rolled) {
        return new DinoData()
                .withLookChoices(
                        new LookChoices(
                                new Phenotype(
                                        Optional.of(variant),
                                        Optional.empty(),
                                        Optional.ofNullable(picks)),
                                Optional.empty(),
                                Optional.empty(),
                                List.of()))
                .withLayerColours(ofPlayer)
                .withVariation(variation(rolled, STRONG));
    }

    /** What a hatch rolled, with no value that is the one of an animal with none. */
    private static CloneVariation variation(
            Map<VariantLayer, LayerColour> colours, PigmentLook look) {
        return new CloneVariation(
                Map.of(),
                1.1,
                Optional.of(Gender.MALE),
                RiskBehaviour.NONE,
                Map.of(),
                colours,
                Optional.of(new RolledHorns("horn2", "grey")),
                true,
                true,
                look);
    }

    private static DinoData orangeBack() {
        return genome("", null, Map.of(layer("", "back"), LayerColour.of(ORANGE)), Map.of());
    }

    private static DinoData withLook(DinoData genome, PigmentLook look) {
        return genome.withVariation(variation(genome.variation().layerColours(), look));
    }

    private static DinoData albino(DinoData genome) {
        return genome.withPigment(
                PigmentGenes.NORMAL.with(
                        PigmentGene.DARK, PigmentCondition.ALBINO, PigmentCondition.ALBINO));
    }

    // The carcasses of the test.

    /** The genome that a carcass gives its display animal. */
    private static DinoData shown(DinoData genome, int step) {
        return CarcassEntity.displayGenome(genome, projection(), step);
    }

    private static SkinLooks.Animal animal(DinoData shown, int step) {
        SpeciesProjection projection = projection();
        SkinSet set =
                SkinSets.resolve(
                        SkinSets.of(projection.skins()),
                        shown.lookChoices().phenotype().modelVariant());
        return new SkinLooks.Animal().set(RAPTOR, shown, ANIMAL, set, RAPTOR, projection, step);
    }

    private Look lookOf(DinoData genome, int step) {
        return SkinLooks.lookOf(new DrawnSkin(), animal(shown(genome, step), step), source());
    }

    /** The colour of each texel row in the finished skin of a carcass. */
    private int[] baked(DinoData genome, int step) {
        int[] texels = new int[BakerRig.SIDE * BakerRig.SIDE];
        LayerCompositor.composite(texels, lookOf(genome, step).own().sources().get());
        int[] rows = new int[BakerRig.SIDE];
        for (int row = 0; row < rows.length; row++) {
            rows[row] = texels[row * BakerRig.SIDE];
        }
        return rows;
    }

    private static List<String> files(BakeKey key) {
        return key.layers().stream()
                .map(layer -> layer.texture().getPath())
                .map(path -> path.replace("textures/entity/velociraptor/", "").replace(".png", ""))
                .toList();
    }

    private static void assertNear(int red, int green, int blue, int argb, int most, String what) {
        int off =
                Math.max(
                        Math.abs(ARGB.red(argb) - red),
                        Math.max(
                                Math.abs(ARGB.green(argb) - green),
                                Math.abs(ARGB.blue(argb) - blue)));
        String shown = "%s: %06X".formatted(what, argb & LayerColour.MAX_RGB);
        assertTrue(off <= most, shown + " is not near " + red + ", " + green + ", " + blue);
    }

    /**
     * Step 2 takes 0.7 of the brightness and keeps 0.6 of the saturation: 200, 100, 50 becomes 140,
     * 70, 35. The belly has a tint strength of 0, so it shows its paint: 128 in the Sorna set, 89
     * at step 2. The paint of the base set, 192, would give 134.
     */
    @Test
    void aCarcassOfAnotherSkinSetKeepsItsSetAndItsColours() {
        DinoData sorna =
                genome(
                        "sorna",
                        null,
                        Map.of(layer("sorna", "back"), ORANGE_THIN),
                        Map.of(layer("sorna", "belly"), PAINT_ONLY));

        assertSame(sorna, shown(sorna, 0), "a fresh carcass");
        assertEquals(
                genome(
                        "sorna",
                        null,
                        Map.of(layer("sorna", "back"), DARK_ORANGE),
                        Map.of(layer("sorna", "belly"), DARK_PAINT)),
                shown(sorna, 2),
                "the look and each other rolled value stay");
        BakeKey key = lookOf(sorna, 2).own().key();
        assertEquals(SORNA_MODEL, key.model());
        assertEquals(
                List.of(
                        "sorna/male/base",
                        "sorna/male/back",
                        "sorna/male/belly",
                        "sorna/male/eyes"),
                files(key));
        assertEquals(
                List.of(
                        LayerTint.NONE,
                        LayerTint.pack(DARK_ORANGE, GREY_MEDIAN, false),
                        LayerTint.pack(DARK_PAINT, GREY_MEDIAN, false),
                        LayerTint.NONE),
                key.layers().stream().map(BakeLayer::packedColour).toList());
    }

    /** A mixed young wears the belly of another set than its back. */
    @Test
    void theCarcassOfAMixedYoungKeepsTheColoursOfBothSets() {
        LayerPicks picks =
                new LayerPicks(Map.of(), List.of(layer("", "back"), layer("jw", "belly")));
        DinoData mixed =
                genome(
                        "",
                        picks,
                        Map.of(),
                        Map.of(layer("", "back"), ORANGE_THIN, layer("jw", "belly"), PAINT_ONLY));
        assertEquals(
                genome(
                        "",
                        picks,
                        Map.of(),
                        Map.of(layer("", "back"), DARK_ORANGE, layer("jw", "belly"), DARK_PAINT)),
                shown(mixed, 2));
        assertEquals(
                List.of("male/base", "male/back", "jw/male/belly", "male/eyes"),
                files(lookOf(mixed, 2).own().key()));
    }

    /** At step 2 the paint of the male, 128, becomes 89, and that of the female, 224, 156. */
    @Test
    void aColourDarkensFromThePaintOfTheSexOfTheAnimal() {
        VariantLayer belly = layer("sorna", "belly");
        DinoData male = genome("sorna", null, Map.of(belly, PAINT_ONLY), Map.of());
        DinoData female = new DinoData().withLayerColours(Map.of(belly, PAINT_ONLY));
        assertEquals(Gender.MALE, male.gender());
        assertEquals(Gender.FEMALE, female.gender());

        assertEquals(DARK_PAINT, shown(male, 2).layerColour(belly));
        assertEquals(new LayerColour(0x9C9C9C, 60, 100, 100), shown(female, 2).layerColour(belly));
    }

    /**
     * A reload of the data packs can change the model of a skin set. The death clip of the new
     * model would start while the time of the animal stands still, so the dead animal would stand.
     * The renderer lays a new one down when the carcass has none.
     */
    @Test
    void aCarcassGivesItsAnimalUpWhenTheAnimalDrawsAnotherModel() {
        CarcassEntity carcass = BareDinosaur.withoutConstructor(CarcassEntity.class);
        assertNull(carcass.displayAnimal());
        BareDinosaur animal = BareDinosaur.withoutConstructor(BareDinosaur.class);
        animal.model = RAPTOR;
        carcass.setDisplayAnimal(animal);
        assertSame(animal, carcass.displayAnimal());

        animal.model = SORNA_MODEL;
        assertNull(carcass.displayAnimal());

        BareDinosaur anew = BareDinosaur.withoutConstructor(BareDinosaur.class);
        anew.model = SORNA_MODEL;
        carcass.setDisplayAnimal(anew);
        assertSame(anew, carcass.displayAnimal());
    }

    /** The animal wears the base set then, whose paint of 192 becomes 134; no paint is white. */
    @Test
    void aColourOfASkinSetThatIsGoneDarkensFromThePaintOfTheBaseSet() {
        DinoData genome = genome("", null, Map.of(layer("gone", "belly"), PAINT_ONLY), Map.of());

        assertEquals(
                Map.of(layer("gone", "belly"), new LayerColour(0x868686, 60, 100, 100)),
                shown(genome, 2).layerColours());
        assertEquals(
                Map.of(layer("gone", "belly"), new LayerColour(0xB2B2B2, 60, 100, 100)),
                CarcassEntity.displayGenome(genome, null, 2).layerColours(),
                "before the server sent the species");
    }

    /** A genome holds up to 96 colours of the player and 96 of the hatch. */
    @Test
    void aGenomeWithTheMostColoursOfBothKindsDarkens() {
        Map<VariantLayer, LayerColour> ofPlayer = new HashMap<>();
        Map<VariantLayer, LayerColour> rolled = new HashMap<>();
        for (int i = 0; i < 96; i++) {
            ofPlayer.put(layer("", "player_" + i), LayerColour.of(ORANGE));
            rolled.put(layer("", "rolled_" + i), LayerColour.of(ORANGE));
        }

        DinoData dark = shown(genome("", null, ofPlayer, rolled), 2);

        LayerColour darker = new LayerColour(0x8C4623, 60, 100, 100);
        assertEquals(ofPlayer.keySet(), dark.layerColours().keySet());
        assertEquals(Set.of(darker), new HashSet<>(dark.layerColours().values()));
        assertEquals(rolled.keySet(), dark.variation().layerColours().keySet());
        assertEquals(Set.of(darker), new HashSet<>(dark.variation().layerColours().values()));
    }

    @Test
    void eachTintStepHasItsOwnKeyAndAStepBakesOnce() {
        DinoData plain = genome("", null, Map.of(), Map.of());
        for (DinoData genome : List.of(plain, orangeBack(), albino(orangeBack()))) {
            SkinLooks.Source source = source();
            Look living = SkinLooks.lookOf(new DrawnSkin(), animal(genome, 0), source);
            Set<BakeKey> keys = new HashSet<>();
            DrawnSkin state = new DrawnSkin();
            for (int step = 0; step < STEPS; step++) {
                // The renderer changes the genome of the display animal once for each step.
                SkinLooks.Animal display = animal(shown(genome, step), step);
                int before = this.rig.uploads.size();
                BakeKey key = SkinLooks.lookOf(state, display, source).own().key();
                for (int i = 0; i < 10; i++) {
                    this.rig.frame(() ->
                            SkinLooks.textureOf(
                                    state,
                                    SkinLooks.lookOf(state, display, source),
                                    this.rig.baker,
                                    FrameCount.now()));
                }
                assertEquals(key, state.key(), "the skin that it draws at step " + step);
                assertTrue(keys.add(key), "step " + step + " has the key of another one");
                if (step > 0) {
                    assertEquals(before + 1, this.rig.uploads.size(), "the skins of step " + step);
                }
            }
            assertTrue(keys.contains(living.own().key()), "a fresh carcass shares its skin");
        }
    }

    /**
     * Its saved colours stay as they are, because the condition starts from them: the skin darkens
     * the result.
     */
    @Test
    void aCarcassOfAnAlbinoShowsTheCondition() {
        DinoData albino = albino(orangeBack());
        Look living = SkinLooks.lookOf(new DrawnSkin(), animal(albino, 0), source());
        for (int step = 0; step < STEPS; step++) {
            DinoData shown = shown(albino, step);
            assertEquals(List.of(PigmentCondition.ALBINO), shown.pigment().shown());
            assertEquals(albino, shown, "the genome at step " + step);
            BakeKey key = lookOf(albino, step).own().key();
            assertEquals(living.own().key().look(), key.look(), "the look at step " + step);
            assertEquals(living.own().key().layers(), key.layers());
        }
    }

    /** A carrier looks normal, so its saved colours darken in the genome as those of any other. */
    @Test
    void theSkinDarkensAnAnimalWithAConditionVitiligoOrTwoHalvesAndNoOther() {
        HalfLook half = new HalfLook(0.8, 77, Optional.empty(), 0);
        Vitiligo vitiligo = new Vitiligo(VitiligoPattern.FROSTING, 0, 100, 0.4, 1_000, 1);
        Chimera chimera =
                new Chimera(
                        Map.of(),
                        PigmentGenes.NORMAL,
                        half,
                        ChimeraSplit.NOSE_TO_TAIL,
                        0,
                        0x8EDBEE,
                        EyeSide.LEFT);
        DinoData spotted =
                withLook(
                        orangeBack(),
                        new PigmentLook(HalfLook.NONE, Optional.of(vitiligo), Optional.empty()));
        DinoData split =
                withLook(
                        orangeBack(),
                        new PigmentLook(HalfLook.NONE, Optional.empty(), Optional.of(chimera)));
        DinoData carrier =
                orangeBack()
                        .withPigment(
                                PigmentGenes.NORMAL.with(
                                        PigmentGene.DARK,
                                        PigmentCondition.ALBINO,
                                        PigmentCondition.NORMAL));
        for (DinoData genome : List.of(albino(orangeBack()), spotted, split)) {
            assertTrue(CarcassEntity.darkensInSkin(genome));
            assertSame(genome, shown(genome, 3));
        }
        for (DinoData genome : List.of(orangeBack(), carrier)) {
            assertFalse(CarcassEntity.darkensInSkin(genome));
            assertEquals(
                    Map.of(layer("", "back"), new LayerColour(0x8C4623, 60, 100, 100)),
                    shown(genome, 2).layerColours());
        }
    }

    /** The grey paint of 128 times 1, 0.85, 0.7 and 0.55; and a colour gets darker and duller. */
    @Test
    void theCarcassOfAnAlbinoIsDarkerInEachStep() {
        DinoData albino = albino(orangeBack());
        int[] grey = {128, 109, 90, 70};
        int lightest = 256;
        double strongest = 1;
        for (int step = 0; step < STEPS; step++) {
            int[] rows = baked(albino, step);
            for (String unsaved : List.of("belly", "eyes")) {
                int level = grey[step];
                int argb = rows[ROWS.get(unsaved)];
                assertNear(level, level, level, argb, 2, unsaved + " at step " + step);
            }
            assertNear(grey[step], grey[step], grey[step], rows[0], 2, "the base at step " + step);
            int back = rows[ROWS.get("back")];
            int highest = Math.max(ARGB.red(back), Math.max(ARGB.green(back), ARGB.blue(back)));
            int lowest = Math.min(ARGB.red(back), Math.min(ARGB.green(back), ARGB.blue(back)));
            double strength = (highest - lowest) / (double) highest;
            assertTrue(highest < lightest, "the back at step " + step + " is not darker");
            assertTrue(strength < strongest, "the back at step " + step + " is not duller");
            lightest = highest;
            strongest = strength;
        }
    }

    /**
     * At step 2 the orange back becomes 140, 70, 35 with 0.6 of its saturation: 119, 77, 56. The
     * grey layers have no saved colour and become 90. A second factor of 0.7 would give 83 and 63.
     */
    @Test
    void eachLayerOfACarcassDarkensOnce() {
        int[] fresh = baked(orangeBack(), 0);
        assertNear(200, 100, 50, fresh[ROWS.get("back")], 4, "the fresh back");
        assertNear(128, 128, 128, fresh[ROWS.get("eyes")], 0, "the fresh eyes");

        int[] rows = baked(orangeBack(), 2);

        assertNear(119, 77, 56, rows[ROWS.get("back")], 4, "the back");
        assertNear(90, 90, 90, rows[0], 1, "the base");
        assertNear(90, 90, 90, rows[ROWS.get("belly")], 1, "the belly");
        assertNear(90, 90, 90, rows[ROWS.get("eyes")], 1, "the eyes");
    }
}
