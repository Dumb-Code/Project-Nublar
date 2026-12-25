package net.dumbcode.projectnublar.client.model;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.LayerPicks;
import net.dumbcode.projectnublar.api.dinosaur.LookRows;
import net.dumbcode.projectnublar.api.dinosaur.SkinModel;
import net.dumbcode.projectnublar.api.dinosaur.SkinNumbers;
import net.dumbcode.projectnublar.api.dinosaur.SkinSet;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesLayers;
import net.dumbcode.projectnublar.client.model.GlowMasks.Pass;
import net.dumbcode.projectnublar.client.renderer.bake.BakeCache.Room;
import net.dumbcode.projectnublar.client.renderer.bake.BakerRig;
import net.dumbcode.projectnublar.client.renderer.bake.DrawnSkin;
import net.dumbcode.projectnublar.client.renderer.detail.FrameCount;
import net.dumbcode.projectnublar.client.renderer.detail.RenderNotices;
import net.dumbcode.projectnublar.client.renderer.mask.SparseLayer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Which glowing eyes, glow marks and eyelids each animal has. The species, its files and its small
 * models are those of the test.
 */
class GlowMasksTest {
    private static final String RAPTOR = "raptor";
    private static final String REX = "rex";
    private static final String SORNA_MODEL = "raptor_sorna";

    private static final SpeciesData.Eyeshine AMBER = new SpeciesData.Eyeshine(0xFFB93C, 0.55);
    private static final SpeciesData.Eyeshine GREEN = new SpeciesData.Eyeshine(0xC8F03C, 0.55);

    /** An iris texel of the artist, and what it is in each eyeshine. */
    private static final int IRIS = 0xFFA4AF4F;

    private static final int AMBER_IRIS = 0xFFFFB93C;
    private static final int GREEN_IRIS = 0xFFC8F03C;

    private static final SkinSet BASE = set("", null);
    private static final SkinSet SORNA = set("sorna", SORNA_MODEL);

    /** The second set of the shipped Gallimimus. */
    private static final SkinSet JW = set("jw", null);

    private static final Identifier GALLIMIMUS = GlowRig.id("gallimimus");

    /** Each set has eyes on its own model, and only the Sorna set has a row of eyelids. */
    private static final LookRows.Fitted ROWS =
            (set, model, _) -> {
                if (!Objects.equals(set.model().map(SkinModel::files).orElse(null), model)) {
                    return List.of();
                }
                return set.id().isEmpty()
                        ? List.of(detail("eyes"))
                        : List.of(detail("eyes"), detail("eyelids"));
            };

    private final GlowRig rig = new GlowRig();

    @BeforeAll
    static void startTheRegistries() {
        TestBootstrap.ensure();
    }

    @BeforeEach
    void loadTheModelsAndTheFiles() {
        RenderNotices.clear();
        // The right half of each box is the far side of the cube.
        this.rig.model(RAPTOR, "body - 0 0", "head body 4 0", "eye head 8 0", "tail body 0 2");
        this.rig.model(SORNA_MODEL, "body - 0 0", "head body 4 0", "eye head 8 4", "tail body 0 2");
        this.rig.model(REX, "body - 0 0", "eye body 8 0");
        for (String folder : List.of("raptor/male", "raptor/sorna/male", "rex/male")) {
            this.rig.layer(folder + "/base", GlowRig.clear());
        }
        this.rig.layer("raptor/male/eyes", GlowRig.texel(9, 1, IRIS));
        this.rig.layer("raptor/sorna/male/eyes", GlowRig.texel(9, 5, IRIS));
        this.rig.layer("raptor/sorna/male/eyelids", GlowRig.texel(8, 5, 0xFF705030));
        this.rig.layer("rex/male/eyes", GlowRig.texel(9, 1, IRIS));
    }

    @AfterEach
    void forgetTheNoticesAndTheCheckedFiles() {
        RenderNotices.clear();
        SkinFiles.install(Map.of());
    }

    // The species of the test.

    /** A skin set in the folder of its id; a model of null is the one of the species. */
    static SkinSet set(String id, @Nullable String model) {
        return new SkinSet(
                id,
                id,
                List.of(),
                Optional.ofNullable(model).map(files -> new SkinModel(GlowRig.id(files), 1, 1, 1)),
                new SkinNumbers(1, 0, 0, 1, 1),
                1);
    }

    private static SpeciesLayers.Layer detail(String name) {
        return new SpeciesLayers.Layer(
                name, SpeciesLayers.Kind.DETAIL, SpeciesLayers.FIXED, null, false, null, List.of());
    }

    private static SkinFiles.Resolved maleFiles(String species, SkinSet set) {
        return SkinFiles.check(GlowRig.id(species), List.of(BASE, SORNA), ROWS, _ -> true)
                .sets()
                .get(set.id())
                .get(Gender.MALE);
    }

    private static GlowMasks.Skin male(
            String species, SkinSet set, SpeciesData.@Nullable Eyeshine shine) {
        SkinFiles.Resolved files = maleFiles(species, set);
        Identifier model = files.model() == null ? GlowRig.id(species) : files.model();
        return new GlowMasks.Skin(GlowRig.id(species), set.id(), Gender.MALE, files, model, shine);
    }

    private static Identifier glowFile(String species, String model) {
        return GlowRig.id("textures/entity/%s/glow/%s_male_glowmask.png".formatted(species, model));
    }

    // One question in a frame of its own.

    private @Nullable Pass eyeshine(GlowMasks.Skin skin) {
        FrameCount.next();
        return this.rig.masks.eyeshine(skin);
    }

    private @Nullable Pass glowMarks(GlowMasks.Skin skin) {
        FrameCount.next();
        return this.rig.masks.glowMarks(skin);
    }

    /** {@code colours}: the set that the lids have their colour from. */
    private @Nullable Pass eyelids(GlowMasks.Skin skin, SkinSet colours) {
        FrameCount.next();
        return this.rig.masks.eyelids(skin, colours.id());
    }

    // The eyeshine.

    @Test
    void aSpeciesWithNoEyeshineBlockHasNoEyeshineMask() {
        assertNull(eyeshine(male(RAPTOR, BASE, null)));
        assertTrue(this.rig.uploads.isEmpty());

        Pass amber = eyeshine(male(RAPTOR, BASE, AMBER));
        assertNotNull(amber, "the same files, with the block");
        assertArrayEquals(GlowRig.texel(9, 1, AMBER_IRIS), this.rig.textures.get(amber.texture()));
    }

    @Test
    void theMaskOfAModelComesFromThatModelsOwnEyesFile() {
        Pass own = eyeshine(male(RAPTOR, BASE, AMBER));
        Pass sorna = eyeshine(male(RAPTOR, SORNA, AMBER));

        assertArrayEquals(GlowRig.texel(9, 1, AMBER_IRIS), this.rig.textures.get(own.texture()));
        assertArrayEquals(GlowRig.texel(9, 5, AMBER_IRIS), this.rig.textures.get(sorna.texture()));
        for (Pass pass : List.of(own, sorna)) {
            assertTrue(pass.bones().draws("eye"));
            assertFalse(pass.bones().draws("head"));
            assertTrue(pass.bones().walks("head"));
            assertFalse(pass.bones().walks("tail"));
        }
        for (Identifier name : this.rig.uploads) {
            assertFalse(name.getPath().endsWith("_e"), name.getPath());
        }
    }

    /**
     * The skin on the screen is the base file, then a baked skin with the eyes in another colour.
     */
    @Test
    void theMaskIsTheSameForABakedAndALayeredSkin() {
        GlowMasks.Skin layered = male(RAPTOR, BASE, AMBER);
        Pass before = eyeshine(this.rig.masks.add(layered));
        int[] texelsBefore = this.rig.textures.get(before.texture());

        BakerRig baker = new BakerRig().withFilesOf(RAPTOR);
        Identifier baked =
                baker.bake(new DrawnSkin(), BakerRig.key(RAPTOR, 0x3355AA), Room.PRIORITY);
        assertTrue(baker.textures.contains(baked));
        assertSame(before, eyeshine(layered), "the animal keeps its pass");

        this.rig.masks.forgetSpecies(GlowRig.id(RAPTOR));
        Pass after = eyeshine(male(RAPTOR, BASE, AMBER));
        assertEquals(before.texture(), after.texture());
        assertArrayEquals(texelsBefore, this.rig.textures.get(after.texture()));
        // It read the artist's files and nothing else.
        assertEquals(
                Set.of(
                        GlowRig.id("textures/entity/raptor/male/eyes.png"),
                        GlowRig.id("textures/entity/raptor/male/base.png")),
                new HashSet<>(this.rig.askedLayers));
        assertFalse(baker.textures.contains(after.texture()));
    }

    @Test
    void theEyesShineAsSoonAsTheirLayersAreRead() {
        Map<Identifier, SparseLayer> files = Map.copyOf(this.rig.layers);
        this.rig.layers.clear();
        GlowMasks.Skin skin = male(RAPTOR, SORNA, AMBER);

        assertNull(eyeshine(skin));
        assertNull(eyelids(skin, SORNA));

        this.rig.layers.putAll(files);
        assertNotNull(eyeshine(skin));
        assertNotNull(eyelids(skin, SORNA));
    }

    /** A layer that both sexes share can fit the base of one sex and not that of the other. */
    @Test
    void eyesOfAnotherSizeThanTheBaseDoNotShine() {
        this.rig.layers.put(
                GlowRig.id("textures/entity/raptor/male/base.png"),
                SparseLayer.of(new int[4 * 4], 4, 4));
        GlowMasks.Skin skin = male(RAPTOR, BASE, AMBER);

        List<String> lines = BakerRig.linesOf(() -> assertNull(eyeshine(skin)));

        assertEquals(1, lines.size(), lines::toString);
        assertTrue(lines.getFirst().contains("raptor/male/base.png"), lines::toString);
        assertNull(eyeshine(skin));
        assertTrue(this.rig.uploads.isEmpty());
    }

    // The glow marks.

    @Test
    void withNoGlowFileThereIsNoGlowMask() {
        GlowMasks.Skin bare = male(RAPTOR, BASE, AMBER);

        assertNull(glowMarks(bare));
        assertNull(glowMarks(bare));
        assertEquals(List.of(glowFile(RAPTOR, RAPTOR)), this.rig.askedFiles, "one look");

        Identifier file = glowFile(RAPTOR, SORNA_MODEL);
        this.rig.glowFiles.put(file, GlowRig.texel(1, 3, 0x01FFFFFF));
        Pass marks = glowMarks(male(RAPTOR, SORNA, AMBER));
        assertEquals(file, marks.texture(), "the file itself is the texture");
        assertTrue(this.rig.uploads.isEmpty());
        assertTrue(marks.bones().draws("tail"), "a texel with an alpha of 1 draws");
        assertFalse(marks.bones().draws("body"));
        assertFalse(marks.bones().walks("head"));
    }

    @Test
    void anOpaqueBlackTexelIsABadMask() {
        Identifier file = glowFile(RAPTOR, RAPTOR);
        int[] marks = GlowRig.texel(1, 3, 0x40FFFFFF);
        marks[0] = 0x80000000;
        int[] withBlack = marks.clone();
        withBlack[9] = 0xFF000000;
        this.rig.glowFiles.put(file, withBlack);
        GlowMasks.Skin skin = male(RAPTOR, BASE, null);

        List<String> lines =
                BakerRig.linesOf(() -> {
                    Pass pass = glowMarks(skin);
                    assertEquals(file, pass.texture());
                    assertTrue(pass.bones().isBad(), "the pass draws the whole model");
                    assertSame(pass, glowMarks(skin));
                });

        assertArrayEquals(marks, this.rig.textures.get(file), "only the black texel is clear");
        assertEquals(1, lines.size(), lines::toString);
        assertTrue(lines.getFirst().contains("Bad mask: " + file.getPath()), lines::toString);
    }

    // The eyelids.

    /** The old eyelid file of the base set lies in its folder, but no row names it. */
    @Test
    void aSetWithNoEyelidRowHasNoEyelidPass() {
        this.rig.layer("raptor/male/eyelids", GlowRig.texel(8, 1, 0xFF705030));

        assertNull(eyelids(male(RAPTOR, BASE, null), BASE));

        Pass lids = eyelids(male(RAPTOR, SORNA, null), SORNA);
        assertEquals(GlowRig.id("textures/entity/raptor/sorna/male/eyelids.png"), lids.texture());
        assertTrue(lids.bones().draws("eye"));
        assertFalse(lids.bones().draws("head"));
        assertTrue(this.rig.uploads.isEmpty(), "the file itself is the texture");
    }

    /** Both sets of the Gallimimus, each sex, with the lids in the colour of each set. */
    @Test
    void theClosedEyesHaveThePickedColourOnTheLidsOfTheWornSet() throws IOException {
        for (Gender sex : Gender.values()) {
            for (SkinSet worn : List.of(BASE, JW)) {
                GlowMasks.Skin resting = gallimimus(sex, worn);
                for (SkinSet picked : List.of(BASE, JW)) {
                    LayerPicks picks = new LayerPicks(Map.of("eyelids", picked.id()), List.of());
                    DinoData genome = PigmentRig.withPicks(sex, worn.id(), picks);
                    String colours = GlowMasks.eyelidColoursOf(genome, worn.id());
                    FrameCount.next();

                    Pass lids = this.rig.masks.eyelids(resting, colours);

                    String what = "%s, set '%s', lids of '%s'".formatted(sex, worn.id(), colours);
                    assertEquals(picked.id(), colours, what);
                    assertLids(lids, lidFile(sex, worn), lidFile(sex, picked), what);
                }
            }
        }
    }

    private void assertLids(Pass lids, Identifier shapeFile, Identifier colourFile, String what) {
        SparseLayer shape = this.rig.layers.get(shapeFile);
        if (shapeFile.equals(colourFile)) {
            assertEquals(shapeFile, lids.texture(), what);
            return;
        }
        int[] drawn = this.rig.textures.get(lids.texture());
        assertNotNull(drawn, what);
        SparseLayer shown = SparseLayer.of(drawn, shape.width(), shape.height());
        assertEquals(shape.size(), shown.size(), what);
        for (int i = 0; i < shape.size(); i++) {
            assertEquals(shape.index(i), shown.index(i), what);
        }
        int wanted = LookSources.middleOf(this.rig.layers.get(colourFile));
        PigmentRig.assertColour(
                ARGB.transparent(wanted), ARGB.transparent(LookSources.middleOf(shown)), what);
    }

    /** Two colours of the lids are two masks, so the second animal waits one frame. */
    @Test
    void eachPickedColourIsOneMaskAndGoesWithItsSpecies() throws IOException {
        GlowMasks masks = this.rig.masks;
        GlowMasks.Skin resting = masks.add(gallimimus(Gender.FEMALE, BASE));

        FrameCount.next();
        Pass own = masks.eyelids(resting, BASE.id());
        assertNotNull(own);
        assertNull(masks.eyelids(resting, JW.id()), "one mask in a frame");

        FrameCount.next();
        Pass picked = masks.eyelids(resting, JW.id());
        assertNotEquals(own.texture(), picked.texture());
        assertFalse(picked.bones().isBad(), "the lids lie on the model");
        assertSame(own, masks.eyelids(resting, BASE.id()));
        assertSame(picked, masks.eyelids(resting, JW.id()));
        assertEquals(List.of(picked.texture()), this.rig.uploads);

        masks.forgetSpecies(GALLIMIMUS);
        assertEquals(List.of(picked.texture()), this.rig.released);
    }

    /** The base set of the test has no eyelid row, and an animal with no picks wears its own. */
    @Test
    void aPickWithNoLidsAndNoPickAtAllKeepTheColourOfTheWornSet() {
        SkinFiles.OfSpecies files =
                SkinFiles.check(GlowRig.id(RAPTOR), List.of(BASE, SORNA), ROWS, _ -> true);
        SkinFiles.install(Map.of(GlowRig.id(RAPTOR), files));

        Pass lids = eyelids(male(RAPTOR, SORNA, null), BASE);

        assertEquals(GlowRig.id("textures/entity/raptor/sorna/male/eyelids.png"), lids.texture());
        assertTrue(this.rig.uploads.isEmpty());
        assertEquals("sorna", GlowMasks.eyelidColoursOf(new DinoData(), "sorna"));
    }

    /** An animal of the shipped Gallimimus, with its files read. Both sets draw one model. */
    private GlowMasks.Skin gallimimus(Gender sex, SkinSet worn) throws IOException {
        SkinFiles.OfSpecies files =
                SkinFiles.check(
                        GALLIMIMUS,
                        List.of(BASE, JW),
                        new SpeciesLayers.OfSpecies(GALLIMIMUS),
                        _ -> true);
        SkinFiles.install(Map.of(GALLIMIMUS, files));
        this.rig.shippedModel("gallimimus");
        this.rig.tables.put(GALLIMIMUS, GlowRig.shippedTable("gallimimus"));
        for (SkinSet set : List.of(BASE, JW)) {
            String path = lidFile(sex, set).getPath();
            this.rig.shippedLayer(
                    path.substring("textures/entity/".length(), path.length() - ".png".length()));
        }
        SkinFiles.Resolved ofWorn = files.sets().get(worn.id()).get(sex);
        return new GlowMasks.Skin(GALLIMIMUS, worn.id(), sex, ofWorn, GALLIMIMUS, null);
    }

    private static Identifier lidFile(Gender sex, SkinSet set) {
        String folder = "textures/entity/gallimimus/" + (set == JW ? "jw/" : "");
        return GlowRig.id(folder + sex.getSerializedName() + "/eyelids.png");
    }

    // A herd.

    /** After a join the files of every species are there in one frame. */
    @Test
    void aHerdThatComesIntoViewMakesOneMaskInEachFrame() {
        this.rig.glowFiles.put(glowFile(REX, REX), GlowRig.texel(1, 1, 0xFFFFFFFF));
        GlowMasks masks = this.rig.masks;
        GlowMasks.Skin raptor = male(RAPTOR, BASE, AMBER);
        GlowMasks.Skin sorna = male(RAPTOR, SORNA, AMBER);
        GlowMasks.Skin rex = male(REX, BASE, AMBER);

        // The frame makes the first mask; the other animals draw with none until theirs is there.
        FrameCount.next();
        Pass eyes = masks.eyeshine(raptor);
        assertNotNull(eyes);
        assertNull(masks.eyeshine(sorna));
        assertNull(masks.eyelids(sorna, SORNA.id()));
        assertNull(masks.glowMarks(rex));
        assertSame(eyes, masks.eyeshine(raptor), "a mask that is there is no new one");
        assertEquals(1, this.rig.uploads.size());

        FrameCount.next();
        Pass lids = masks.eyelids(sorna, SORNA.id());
        assertNotNull(lids);
        assertNull(masks.eyeshine(sorna), "one limit for every kind of mask");

        FrameCount.next();
        Pass marks = masks.glowMarks(rex);
        assertNotNull(marks);
        assertNull(masks.eyeshine(sorna));

        FrameCount.next();
        assertNotNull(masks.eyeshine(sorna));
        assertSame(eyes, masks.eyeshine(raptor));
        assertSame(lids, masks.eyelids(sorna, SORNA.id()));
        assertSame(marks, masks.glowMarks(rex));
    }

    /** An animal with no mask of a kind takes no place of the frame from the others. */
    @Test
    void anAnswerOfNoMaskDoesNotCountAsTheMaskOfTheFrame() {
        GlowMasks masks = this.rig.masks;

        FrameCount.next();
        assertNull(masks.eyeshine(male(RAPTOR, BASE, null)));
        assertNull(masks.glowMarks(male(RAPTOR, BASE, null)));
        assertNull(masks.eyelids(male(RAPTOR, BASE, null), BASE.id()));
        assertNotNull(masks.eyeshine(male(RAPTOR, SORNA, AMBER)));
    }

    // A changed species.

    @Test
    void forgettingOneSpeciesMakesItsMasksAgainAndKeepsThoseOfAnother() {
        this.rig.glowFiles.put(glowFile(RAPTOR, RAPTOR), GlowRig.texel(1, 3, 0xFFFFFFFF));
        SkinFiles.Resolved files = maleFiles(RAPTOR, BASE);
        Identifier raptor = GlowRig.id(RAPTOR);
        GlowMasks masks = this.rig.masks;
        GlowMasks.Skin before =
                masks.add(new GlowMasks.Skin(raptor, "", Gender.MALE, files, raptor, AMBER));
        SkinFiles.Resolved filesOfRex = maleFiles(REX, BASE);
        Identifier rexName = GlowRig.id(REX);
        GlowMasks.Skin rex =
                masks.add(new GlowMasks.Skin(rexName, "", Gender.MALE, filesOfRex, rexName, AMBER));
        Pass eyesBefore = eyeshine(before);
        glowMarks(before);
        Pass eyesOfRex = eyeshine(rex);

        masks.forgetSpecies(raptor);

        assertEquals(
                Set.of(eyesBefore.texture(), glowFile(RAPTOR, RAPTOR)),
                new HashSet<>(this.rig.released));
        assertNull(masks.find(files));
        assertSame(rex, masks.find(filesOfRex));
        assertSame(eyesOfRex, eyeshine(rex));

        // The species has another eyeshine now, and the same animal is still in view.
        Pass eyesAfter =
                eyeshine(
                        masks.add(
                                new GlowMasks.Skin(raptor, "", Gender.MALE, files, raptor, GREEN)));
        assertNotSame(eyesBefore, eyesAfter);
        assertEquals(eyesBefore.texture(), eyesAfter.texture(), "no new name for each reload");
        assertArrayEquals(
                GlowRig.texel(9, 1, GREEN_IRIS), this.rig.textures.get(eyesAfter.texture()));
        assertArrayEquals(
                GlowRig.texel(9, 1, AMBER_IRIS), this.rig.textures.get(eyesOfRex.texture()));

        masks.forgetAll();
        assertTrue(this.rig.textures.isEmpty(), "a reload frees every texture");
        assertNull(masks.find(filesOfRex), "and forgets every skin");
    }
}
