package net.dumbcode.projectnublar.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.LayerTextures;
import net.dumbcode.projectnublar.api.dinosaur.SkinModel;
import net.dumbcode.projectnublar.api.dinosaur.SkinSet;
import net.dumbcode.projectnublar.api.dinosaur.SkinSets;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesLayers;
import net.dumbcode.projectnublar.client.model.GlowRig;
import net.dumbcode.projectnublar.client.renderer.mask.CoverageAudit;
import net.dumbcode.projectnublar.client.renderer.mask.EyeshineMask;
import net.dumbcode.projectnublar.client.renderer.mask.ModelSurface;
import net.dumbcode.projectnublar.client.renderer.mask.Occupancy;
import net.dumbcode.projectnublar.client.renderer.mask.SparseLayer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Every skin set that a species file lists has all of its pictures, for each sex and for each model
 * that a layer was painted for. An animal of a set with a missing picture would wear the base set.
 *
 * <p>{@code skin-art-waiting.txt} names the layers whose picture is still to come, one in a line:
 * the path of the picture from {@code textures/entity/} on, a space, and its row of the Art list. A
 * line that starts with {@code #} is a note.
 */
class SkinAssetTest {
    private static final List<String> SPECIES =
            List.of(
                    "tyrannosaurus_rex",
                    "velociraptor",
                    "dilophosaurus",
                    "gallimimus",
                    "triceratops",
                    "brachiosaurus",
                    "parasaurolophus");

    private static final String TEXTURES = "/assets/projectnublar/textures/entity/";
    private static final String BASE = "base";
    private static final String EYELIDS = "eyelids";

    /** The sets whose layers code cut from a flat skin of the artist. */
    private static final Set<String> SETS_CUT_BY_CODE =
            Set.of("velociraptor/sorna", "dilophosaurus/jptg");

    /** The species, or the sets, whose eyelids the artist painted; an agent made the others. */
    private static final Set<String> EYELIDS_OF_THE_ARTIST =
            Set.of("gallimimus", "triceratops", "parasaurolophus/jp3", "parasaurolophus/tlw");

    private static final int SKIN = 1024;

    /** A side of a cheek box that is shorter is a rim, in units of the model file. */
    private static final float THINNEST_CHEEK = 0.5F;

    /** A corner of a side that looks straight out of the head is so near to the plane of it. */
    private static final float IN_PLANE = 0.01F;

    private static final Pattern CHEEK_BOX = Pattern.compile("cheek\\d+");

    /** The digest of each picture in the texture folders, by its path. */
    private static Map<String, Integer> pictures;

    private static List<Asset> assets;

    @BeforeAll
    static void readTheFiles() throws IOException, URISyntaxException {
        TestBootstrap.ensure();
        pictures = new HashMap<>();
        for (String species : SPECIES) {
            URL url = SkinAssetTest.class.getResource(TEXTURES + species);
            assertNotNull(url, species + " has no texture folder");
            Path folder = Path.of(url.toURI());
            try (Stream<Path> files = Files.walk(folder)) {
                files.filter(file -> file.toString().endsWith(".png"))
                        .forEach(file ->
                                pictures.put(
                                        species
                                                + "/"
                                                + folder.relativize(file)
                                                        .toString()
                                                        .replace('\\', '/'),
                                        digest(file)));
            }
        }
        assets = new ArrayList<>();
        for (String species : SPECIES) {
            assets.addAll(assetsOf(species));
        }
    }

    // The files.

    @Test
    void everyLayerOfEverySetHasItsPictures() throws IOException {
        assertEquals(List.of(), breaks(assets, pictures, waiting()));
    }

    /** The seven base sets and the eight others of Beta, so that the walk is not over nothing. */
    @Test
    void theWalkGoesOverFifteenSetsOfBothSexes() {
        Set<String> skins = new HashSet<>();
        assets.forEach(asset -> skins.add(asset.skin()));

        assertEquals(30, skins.size(), skins.toString());
        assertTrue(skins.contains("velociraptor, sorna set, male"), skins.toString());
        assertTrue(assets.stream().anyMatch(asset -> asset.model() != null));
    }

    @Test
    void withOnePictureOfAGenderLayerTakenAwayTheTestNamesSpeciesSetGenderAndLayer() {
        assertEquals(
                List.of(
                        "velociraptor, sorna set, male, quills: no file"
                                + " velociraptor/sorna/male/quills.png"),
                breaks(assets, without("velociraptor/sorna/male/quills.png"), Set.of()));
        assertEquals(
                List.of(
                        "tyrannosaurus_rex, base set, female, base: no file"
                                + " tyrannosaurus_rex/female/base.png"),
                breaks(assets, without("tyrannosaurus_rex/female/base.png"), Set.of()));
        assertEquals(
                List.of(
                        "velociraptor, base set, female, crest on velociraptor_sorna: no file"
                                + " velociraptor/on_velociraptor_sorna/female/crest.png"),
                breaks(
                        assets,
                        without("velociraptor/on_velociraptor_sorna/female/crest.png"),
                        Set.of()));
    }

    /** Both sexes draw the one picture, so both are named. */
    @Test
    void withTheOnePictureOfASharedLayerTakenAwayItNamesThatLayer() {
        assertEquals(
                List.of(
                        "gallimimus, jw set, male, eyes: no file gallimimus/jw/shared/eyes.png",
                        "gallimimus, jw set, female, eyes: no file gallimimus/jw/shared/eyes.png"),
                breaks(assets, without("gallimimus/jw/shared/eyes.png"), Set.of()));
    }

    @Test
    void aSharedLayerWithOnePicturePasses() {
        List<Asset> eyes = eyesOfTheTest(true);

        assertEquals(List.of(), breaks(eyes, Map.of("raptor/shared/eyes.png", 1), Set.of()));
        assertEquals(
                List.of(
                        "raptor, base set, male, eyes: a shared layer has one file, but there is"
                                + " also raptor/female/eyes.png",
                        "raptor, base set, female, eyes: a shared layer has one file, but there is"
                                + " also raptor/female/eyes.png"),
                breaks(
                        eyes,
                        Map.of("raptor/shared/eyes.png", 1, "raptor/female/eyes.png", 2),
                        Set.of()));
    }

    @Test
    void aByteCopyInBothSexFoldersFails() {
        List<Asset> eyes = eyesOfTheTest(false);

        assertEquals(
                List.of(
                        "raptor, base set, male, eyes: the same picture as"
                                + " raptor/female/eyes.png, so it belongs in the folder shared",
                        "raptor, base set, female, eyes: the same picture as"
                                + " raptor/male/eyes.png, so it belongs in the folder shared"),
                breaks(
                        eyes,
                        Map.of("raptor/male/eyes.png", 1, "raptor/female/eyes.png", 1),
                        Set.of()));
        assertEquals(
                List.of(),
                breaks(
                        eyes,
                        Map.of("raptor/male/eyes.png", 1, "raptor/female/eyes.png", 2),
                        Set.of()));
    }

    @Test
    void aWaitingLayerPassesUntilItsPictureIsIn() {
        String quills = "velociraptor/sorna/male/quills.png";

        assertEquals(List.of(), breaks(assets, without(quills), Set.of(quills)));
        assertEquals(
                List.of("skin-art-waiting.txt names " + quills + ", but that picture is in"),
                breaks(assets, pictures, Set.of(quills)));
        assertEquals(
                List.of("skin-art-waiting.txt names raptor/nothing.png, which no layer draws"),
                breaks(assets, pictures, Set.of("raptor/nothing.png")));
    }

    /** The pictures of one layer of two sexes. */
    private static List<Asset> eyesOfTheTest(boolean isShared) {
        return Stream.of(Gender.MALE, Gender.FEMALE)
                .map(sex -> {
                    String folder = isShared ? "shared" : sex.getSerializedName();
                    return new Asset(
                            "raptor",
                            SkinSets.BASE,
                            sex,
                            "eyes",
                            null,
                            isShared,
                            "raptor/" + folder + "/eyes.png",
                            true);
                })
                .toList();
    }

    private static Map<String, Integer> without(String file) {
        Map<String, Integer> fewer = new HashMap<>(pictures);
        assertNotNull(fewer.remove(file), file);
        return fewer;
    }

    /**
     * Returns one message for each picture that is not as its layer says.
     *
     * @param assets the layers
     * @param files the digest of each picture that is there, by its path
     * @param waiting the pictures that are still to come
     */
    private static List<String> breaks(
            List<Asset> assets, Map<String, Integer> files, Set<String> waiting) {
        List<String> breaks = new ArrayList<>();
        Set<String> drawn = new HashSet<>();
        for (Asset asset : assets) {
            drawn.add(asset.file());
            Integer picture = files.get(asset.file());
            if (picture == null) {
                if (!waiting.contains(asset.file())) {
                    breaks.add(asset + ": no file " + asset.file());
                }
                continue;
            }
            if (asset.isShared()) {
                for (Gender sex : Gender.values()) {
                    String own = asset.fileIn(sex.getSerializedName());
                    if (files.containsKey(own)) {
                        breaks.add(
                                asset + ": a shared layer has one file, but there is also " + own);
                    }
                }
            } else if (asset.isOfBothSexes()) {
                Gender otherSex = asset.sex() == Gender.MALE ? Gender.FEMALE : Gender.MALE;
                String other = asset.fileIn(otherSex.getSerializedName());
                if (picture.equals(files.get(other))) {
                    breaks.add(
                            asset
                                    + ": the same picture as "
                                    + other
                                    + ", so it belongs in the folder shared");
                }
            }
        }
        for (String file : waiting) {
            if (files.containsKey(file)) {
                breaks.add("skin-art-waiting.txt names " + file + ", but that picture is in");
            } else if (!drawn.contains(file)) {
                breaks.add("skin-art-waiting.txt names " + file + ", which no layer draws");
            }
        }
        return breaks;
    }

    private static Set<String> waiting() throws IOException {
        try (InputStream stream =
                SkinAssetTest.class.getResourceAsStream("/skin-art-waiting.txt")) {
            assertNotNull(stream, "skin-art-waiting.txt");
            Set<String> files = new LinkedHashSet<>();
            new String(stream.readAllBytes(), StandardCharsets.UTF_8)
                    .lines()
                    .filter(line -> !line.isBlank() && !line.startsWith("#"))
                    .forEach(line -> {
                        String[] words = line.split(" ", 2);
                        assertTrue(words.length == 2, line + " names no row of the Art list");
                        files.add(words[0]);
                    });
            return files;
        }
    }

    private static int digest(Path file) {
        try {
            return Arrays.hashCode(Files.readAllBytes(file));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    // The texels.

    /**
     * Paint off the model never shows, so in a layer that code made it is a mistake of the code.
     */
    @Test
    void noLayerMadeByCodeOrAnAgentHasAStrayTexel() throws IOException {
        List<String> stray = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (Asset asset : assets) {
            Identifier model = drawnModel(asset);
            if (!isMadeByCodeOrAnAgent(asset) || !seen.add(asset.file() + " " + model)) {
                continue;
            }
            int texels = CoverageAudit.strayTexels(surface(model), layer(asset.file()));
            if (texels > 0) {
                stray.add(asset + ": " + texels + " texels on no face of " + model.getPath());
            }
        }

        assertEquals(List.of(), stray);
        // The lids, the layers for another model and the sets that code cut.
        assertTrue(seen.size() > 80, "only " + seen.size() + " layers");
    }

    /**
     * Code stretches the paint of a cheek over the open mouth ({@code CheekSkin}), so a clear texel
     * there is a hole in the animal.
     */
    @Test
    void theCheeksOfEverySkinHaveNoClearTexel() throws IOException {
        Map<String, BitSet> painted = new TreeMap<>();
        Map<String, Identifier> models = new HashMap<>();
        for (Asset asset : assets) {
            if (asset.model() != null || !pictures.containsKey(asset.file())) {
                continue;
            }
            SparseLayer layer = layer(asset.file());
            BitSet texels = painted.computeIfAbsent(asset.skin(), _ -> new BitSet());
            for (int i = 0; i < layer.size(); i++) {
                texels.set(layer.index(i));
            }
            models.put(asset.skin(), drawnModel(asset));
        }

        List<String> holes = new ArrayList<>();
        for (Map.Entry<String, BitSet> skin : painted.entrySet()) {
            BitSet cheeks = cheekTexels(surface(models.get(skin.getKey())));
            assertTrue(!cheeks.isEmpty(), skin.getKey() + " has no cheek");
            cheeks.andNot(skin.getValue());
            if (!cheeks.isEmpty()) {
                holes.add(skin.getKey() + ": " + cheeks.cardinality() + " clear texels");
            }
        }
        assertEquals(List.of(), holes);
        assertEquals(30, painted.size());
    }

    /**
     * The texels of the two sides of each cheek bone. The rims of a panel are thinner than a texel.
     * A box across the mouth ({@code cheek1}) gives the skin the paint of its two outer sides, and
     * its other four are never drawn.
     */
    private static BitSet cheekTexels(ModelSurface surface) {
        BitSet texels = new BitSet();
        for (ModelSurface.Face face : surface.faces()) {
            float[] corners = face.corners();
            boolean isRim =
                    distance(corners, 0, 1) < THINNEST_CHEEK
                            || distance(corners, 1, 2) < THINNEST_CHEEK;
            boolean isSideOfPanel =
                    !isRim && Set.of("cheekLeft", "cheekRight").contains(face.bone());
            boolean isSideOfBox = CHEEK_BOX.matcher(face.bone()).matches() && looksOutward(corners);
            if (isSideOfPanel || isSideOfBox) {
                for (int v = Math.min(face.v0(), face.v1());
                        v < Math.max(face.v0(), face.v1());
                        v++) {
                    texels.set(
                            v * SKIN + Math.min(face.u0(), face.u1()),
                            v * SKIN + Math.max(face.u0(), face.u1()));
                }
            }
        }
        return texels;
    }

    /** Whether the corners of a side are all as far from the middle of the animal. */
    private static boolean looksOutward(float[] corners) {
        return Math.abs(corners[0] - corners[3]) < IN_PLANE
                && Math.abs(corners[3] - corners[6]) < IN_PLANE;
    }

    private static float distance(float[] corners, int from, int to) {
        return Vector3f.distance(
                corners[3 * from],
                corners[3 * from + 1],
                corners[3 * from + 2],
                corners[3 * to],
                corners[3 * to + 1],
                corners[3 * to + 2]);
    }

    /** The eyeshine is made in the game from the eyes layer of each set. */
    @Test
    void noEyeshineMaskHasABlackOrAStrayTexel() throws IOException {
        int masks = 0;
        for (Asset asset : assets) {
            SpeciesData.Eyeshine shine = species(asset.species()).eyeshine().orElse(null);
            if (shine == null || !asset.layer().equals("eyes")) {
                continue;
            }
            ModelSurface surface = surface(drawnModel(asset));
            SparseLayer mask =
                    EyeshineMask.eyeshine(
                                    layer(asset.file()), surface, shine.colour(), shine.pupil())
                            .texels();
            assertTrue(mask.size() > 0, asset + " has no eyeshine");
            for (int i = 0; i < mask.size(); i++) {
                int argb = mask.argb(i);
                assertTrue(
                        (argb & 0xFFFFFF) != 0 || ARGB.alpha(argb) == 0,
                        asset + " has a black texel in its eyeshine");
            }
            assertEquals(0, CoverageAudit.strayTexels(surface, mask), asset + " eyeshine");
            masks++;
        }
        // Two sexes of the Tyrannosaurus, of two sets each of five species, and of four sets of
        // the Parasaurolophus.
        assertEquals(30, masks);
    }

    /**
     * A crest for another body leaves the texels of that body's own crest clear. If such a texel
     * were on another bone too, the animal would get a hole there.
     */
    @Test
    void theHiddenCrestBonesShareNoTexelWithAnotherBone() throws IOException {
        int crests = 0;
        for (Asset asset : assets) {
            Set<String> hidden = hiddenBones(asset);
            if (hidden.isEmpty()) {
                continue;
            }
            ModelSurface surface = surface(drawnModel(asset));
            Set<String> bones = new HashSet<>();
            surface.faces().forEach(face -> bones.add(face.bone()));
            assertTrue(bones.containsAll(hidden), asset + ": no cube on one of " + hidden);
            Set<String> others = new HashSet<>(bones);
            others.removeAll(hidden);

            Occupancy ofHidden = Occupancy.ofBones(surface, hidden);
            Occupancy ofOthers = Occupancy.ofBones(surface, others);
            int shared = 0;
            for (int texel = 0; texel < SKIN * SKIN; texel++) {
                shared += ofHidden.contains(texel) && ofOthers.contains(texel) ? 1 : 0;
            }
            assertTrue(ofHidden.count() > 0, asset + " hides no texel");
            assertEquals(0, shared, asset + ": texels of the hidden bones on other bones");
            crests++;
        }
        assertEquals(4, crests);
    }

    private static Set<String> hiddenBones(Asset asset) throws IOException {
        SkinSet set = SkinSets.resolve(SkinSets.of(species(asset.species())), asset.set());
        for (SpeciesLayers.Layer row : rowsOf(asset.species(), set, asset)) {
            if (row.name().equals(asset.layer())) {
                return Set.copyOf(row.hides());
            }
        }
        return Set.of();
    }

    private static List<SpeciesLayers.Layer> rowsOf(String species, SkinSet set, Asset asset) {
        Identifier id = Constants.modLoc(species);
        Identifier model = asset.model();
        if (model == null) {
            return SpeciesLayers.of(id, set.id(), asset.sex());
        }
        return SpeciesLayers.fitted(id, set, model.equals(id) ? null : model, asset.sex());
    }

    /** Who made each layer: {@code docs/art/f2.4-art-manifest.md}. */
    private static boolean isMadeByCodeOrAnAgent(Asset asset) {
        boolean isMaleJpDilophosaurus =
                asset.species().equals("dilophosaurus")
                        && asset.set().isEmpty()
                        && asset.sex() == Gender.MALE;
        boolean isLidOfAnAgent =
                asset.layer().equals(EYELIDS)
                        && !EYELIDS_OF_THE_ARTIST.contains(asset.species())
                        && !EYELIDS_OF_THE_ARTIST.contains(asset.species() + "/" + asset.set());
        return asset.model() != null
                || isMaleJpDilophosaurus
                || isLidOfAnAgent
                || SETS_CUT_BY_CODE.contains(asset.species() + "/" + asset.set());
    }

    /** The model that draws a layer: the one it was painted for, else the one of its set. */
    private static Identifier drawnModel(Asset asset) throws IOException {
        if (asset.model() != null) {
            return asset.model();
        }
        SkinSet set = SkinSets.resolve(SkinSets.of(species(asset.species())), asset.set());
        String ofSpecies =
                asset.species().equals("tyrannosaurus_rex") && asset.sex() == Gender.MALE
                        ? "tyrannosaurus_rex_male"
                        : asset.species();
        return set.model().map(SkinModel::files).orElse(Constants.modLoc(ofSpecies));
    }

    private static final Map<Identifier, ModelSurface> surfaces = new HashMap<>();

    private static ModelSurface surface(Identifier model) throws IOException {
        ModelSurface known = surfaces.get(model);
        if (known == null) {
            GlowRig rig = new GlowRig();
            rig.shippedModel(model.getPath());
            known = rig.surface(model, SKIN);
            surfaces.put(model, known);
        }
        return known;
    }

    private static SparseLayer layer(String file) throws IOException {
        LayerTextures.Texture texture = LayerTextures.read(file);
        assertEquals(SKIN, texture.width(), file);
        assertEquals(SKIN, texture.height(), file);
        return SparseLayer.of(texture.argb(), SKIN, SKIN);
    }

    // The walk.

    /** Every layer of a species that a picture is needed for, set by set. */
    private static List<Asset> assetsOf(String species) throws IOException {
        Identifier id = Constants.modLoc(species);
        List<SkinSet> sets = SkinSets.of(species(species));
        Set<@Nullable Identifier> models = new LinkedHashSet<>();
        sets.forEach(set -> models.add(modelOf(set)));
        List<Asset> found = new ArrayList<>();
        for (SkinSet set : sets) {
            for (Gender sex : Gender.values()) {
                for (Identifier model : models) {
                    boolean isOwn = Objects.equals(model, modelOf(set));
                    Set<String> names = new LinkedHashSet<>();
                    if (isOwn) {
                        // Every set has a base picture, also when its rows name none.
                        names.add(BASE);
                    }
                    List<SpeciesLayers.Layer> rows = SpeciesLayers.fitted(id, set, model, sex);
                    rows.forEach(row -> names.add(row.name()));
                    Gender otherSex = sex == Gender.MALE ? Gender.FEMALE : Gender.MALE;
                    List<SpeciesLayers.Layer> ofOtherSex =
                            SpeciesLayers.fitted(id, set, model, otherSex);
                    for (String name : names) {
                        Predicate<SpeciesLayers.Layer> isIt = row -> row.name().equals(name);
                        found.add(
                                new Asset(
                                        species,
                                        set.id(),
                                        sex,
                                        name,
                                        isOwn ? null : model == null ? id : model,
                                        rows.stream()
                                                .filter(isIt)
                                                .anyMatch(SpeciesLayers.Layer::sharedByGenders),
                                        LayerTextures.fileOf(species, set, model, sex, name),
                                        name.equals(BASE) || ofOtherSex.stream().anyMatch(isIt)));
                    }
                }
            }
        }
        return found;
    }

    private static @Nullable Identifier modelOf(SkinSet set) {
        return set.model().map(SkinModel::files).orElse(null);
    }

    private static final Map<String, SpeciesData> records = new HashMap<>();

    private static SpeciesData species(String name) throws IOException {
        SpeciesData known = records.get(name);
        if (known == null) {
            String path = "/data/projectnublar/species/" + name + ".json";
            try (InputStream stream = SkinAssetTest.class.getResourceAsStream(path)) {
                assertNotNull(stream, path);
                var reader = new InputStreamReader(stream, StandardCharsets.UTF_8);
                known =
                        SpeciesData.CODEC
                                .parse(JsonOps.INSTANCE, JsonParser.parseReader(reader))
                                .getOrThrow();
            }
            records.put(name, known);
        }
        return known;
    }

    /**
     * One layer of a skin that needs a picture.
     *
     * @param species the path of the species id
     * @param set the id of the skin set
     * @param sex the sex that draws it
     * @param layer the layer name
     * @param model the model of another set that it was painted for; null on the model of its set
     * @param isShared whether both sexes draw one file
     * @param file the path of the picture from {@code textures/entity/} on
     * @param isOfBothSexes whether the other sex has a layer of this name too
     */
    private record Asset(
            String species,
            String set,
            Gender sex,
            String layer,
            @Nullable Identifier model,
            boolean isShared,
            String file,
            boolean isOfBothSexes) {
        private String skin() {
            return "%s, %s set, %s"
                    .formatted(
                            this.species,
                            this.set.isEmpty() ? "base" : this.set,
                            this.sex.getSerializedName());
        }

        /** The path of a picture of the same name in another folder beside this one. */
        private String fileIn(String folder) {
            String[] parts = this.file.split("/");
            parts[parts.length - 2] = folder;
            return String.join("/", parts);
        }

        @Override
        public String toString() {
            return skin()
                    + ", "
                    + this.layer
                    + (this.model == null ? "" : " on " + this.model.getPath());
        }
    }
}
