package net.dumbcode.projectnublar.client.model;

import static net.dumbcode.projectnublar.client.model.PigmentRig.ALBINO_BACK;
import static net.dumbcode.projectnublar.client.model.PigmentRig.ALBINO_BELLY;
import static net.dumbcode.projectnublar.client.model.PigmentRig.ALBINO_FRILL;
import static net.dumbcode.projectnublar.client.model.PigmentRig.ALBINO_HORN;
import static net.dumbcode.projectnublar.client.model.PigmentRig.ALBINO_IRIS;
import static net.dumbcode.projectnublar.client.model.PigmentRig.ALBINO_JW_BELLY;
import static net.dumbcode.projectnublar.client.model.PigmentRig.ALBINO_JW_IRIS;
import static net.dumbcode.projectnublar.client.model.PigmentRig.ALBINO_LID;
import static net.dumbcode.projectnublar.client.model.PigmentRig.ALBINO_PUPIL;
import static net.dumbcode.projectnublar.client.model.PigmentRig.ALBINO_SKIN;
import static net.dumbcode.projectnublar.client.model.PigmentRig.ALBINO_TIP;
import static net.dumbcode.projectnublar.client.model.PigmentRig.AMBER;
import static net.dumbcode.projectnublar.client.model.PigmentRig.ANIMAL;
import static net.dumbcode.projectnublar.client.model.PigmentRig.BACK_ROW;
import static net.dumbcode.projectnublar.client.model.PigmentRig.BASE_ROW;
import static net.dumbcode.projectnublar.client.model.PigmentRig.BELLY_ROW;
import static net.dumbcode.projectnublar.client.model.PigmentRig.BROWN;
import static net.dumbcode.projectnublar.client.model.PigmentRig.CREST;
import static net.dumbcode.projectnublar.client.model.PigmentRig.CREST_LEFT;
import static net.dumbcode.projectnublar.client.model.PigmentRig.CREST_ROW;
import static net.dumbcode.projectnublar.client.model.PigmentRig.CREST_TOP;
import static net.dumbcode.projectnublar.client.model.PigmentRig.DARK;
import static net.dumbcode.projectnublar.client.model.PigmentRig.EYES_ROW;
import static net.dumbcode.projectnublar.client.model.PigmentRig.FRILL;
import static net.dumbcode.projectnublar.client.model.PigmentRig.FRILLS_ROW;
import static net.dumbcode.projectnublar.client.model.PigmentRig.HIGHLIGHT;
import static net.dumbcode.projectnublar.client.model.PigmentRig.HORN;
import static net.dumbcode.projectnublar.client.model.PigmentRig.HORNS_ROW;
import static net.dumbcode.projectnublar.client.model.PigmentRig.IRIS;
import static net.dumbcode.projectnublar.client.model.PigmentRig.LEAF;
import static net.dumbcode.projectnublar.client.model.PigmentRig.PALE_SKIN;
import static net.dumbcode.projectnublar.client.model.PigmentRig.PUPIL;
import static net.dumbcode.projectnublar.client.model.PigmentRig.RAPTOR;
import static net.dumbcode.projectnublar.client.model.PigmentRig.SAND;
import static net.dumbcode.projectnublar.client.model.PigmentRig.SIDE;
import static net.dumbcode.projectnublar.client.model.PigmentRig.SKY;
import static net.dumbcode.projectnublar.client.model.PigmentRig.TIP;
import static net.dumbcode.projectnublar.client.model.PigmentRig.TRICERATOPS;
import static net.dumbcode.projectnublar.client.model.PigmentRig.VITILIGO_IRIS;
import static net.dumbcode.projectnublar.client.model.PigmentRig.albino;
import static net.dumbcode.projectnublar.client.model.PigmentRig.animal;
import static net.dumbcode.projectnublar.client.model.PigmentRig.assertColour;
import static net.dumbcode.projectnublar.client.model.PigmentRig.at;
import static net.dumbcode.projectnublar.client.model.PigmentRig.entry;
import static net.dumbcode.projectnublar.client.model.PigmentRig.eyes;
import static net.dumbcode.projectnublar.client.model.PigmentRig.eyesOf;
import static net.dumbcode.projectnublar.client.model.PigmentRig.files;
import static net.dumbcode.projectnublar.client.model.PigmentRig.layer;
import static net.dumbcode.projectnublar.client.model.PigmentRig.look;
import static net.dumbcode.projectnublar.client.model.PigmentRig.of;
import static net.dumbcode.projectnublar.client.model.PigmentRig.piebald;
import static net.dumbcode.projectnublar.client.model.PigmentRig.projection;
import static net.dumbcode.projectnublar.client.model.PigmentRig.rolled;
import static net.dumbcode.projectnublar.client.model.PigmentRig.row;
import static net.dumbcode.projectnublar.client.model.PigmentRig.set;
import static net.dumbcode.projectnublar.client.model.PigmentRig.showing;
import static net.dumbcode.projectnublar.client.model.PigmentRig.withPicks;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.JsonOps;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.IntStream;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.ChimeraSplit;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.EyeSide;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.LayerPicks;
import net.dumbcode.projectnublar.api.dinosaur.LayerTint;
import net.dumbcode.projectnublar.api.dinosaur.PiebaldPattern;
import net.dumbcode.projectnublar.api.dinosaur.PigmentCondition;
import net.dumbcode.projectnublar.api.dinosaur.PigmentGene;
import net.dumbcode.projectnublar.api.dinosaur.PigmentGenes;
import net.dumbcode.projectnublar.api.dinosaur.PigmentLook;
import net.dumbcode.projectnublar.api.dinosaur.PigmentLook.Chimera;
import net.dumbcode.projectnublar.api.dinosaur.PigmentLook.HalfLook;
import net.dumbcode.projectnublar.api.dinosaur.PigmentLook.Piebald;
import net.dumbcode.projectnublar.api.dinosaur.PigmentLook.Vitiligo;
import net.dumbcode.projectnublar.api.dinosaur.PigmentTable;
import net.dumbcode.projectnublar.api.dinosaur.SkinSet;
import net.dumbcode.projectnublar.api.dinosaur.SkinSets;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesLayers;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.api.dinosaur.VitiligoPattern;
import net.dumbcode.projectnublar.api.dinosaur.VitiligoRoll;
import net.dumbcode.projectnublar.client.renderer.bake.BakeCache.Room;
import net.dumbcode.projectnublar.client.renderer.bake.BakeKey;
import net.dumbcode.projectnublar.client.renderer.bake.BakeLayer;
import net.dumbcode.projectnublar.client.renderer.bake.BakerRig;
import net.dumbcode.projectnublar.client.renderer.bake.DrawnSkin;
import net.dumbcode.projectnublar.client.renderer.bake.DrawnSkin.Look;
import net.dumbcode.projectnublar.client.renderer.bake.LayerCompositor;
import net.dumbcode.projectnublar.client.renderer.bake.LookPart;
import net.dumbcode.projectnublar.client.renderer.detail.FrameCount;
import net.dumbcode.projectnublar.client.renderer.detail.RenderNotices;
import net.dumbcode.projectnublar.client.renderer.mask.PatchMask;
import net.dumbcode.projectnublar.entity.dinosaur.CarcassEntity;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * What a rare animal wears: the pigment look in its skin and in the key of its skin. The species,
 * its files, its model and its pigment table are those of {@link PigmentRig}.
 */
class PigmentLooksTest {
    /** The eye colour of the second half of a chimera. */
    private static final int PALE_BLUE = 0x8EDBEE;

    private final PigmentRig rig = new PigmentRig();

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

    // The key

    @Test
    void anAnimalThatShowsAConditionHasAPriorityKey() {
        DinoData normal = animal(Gender.FEMALE, "");

        Look look = this.rig.lookOf(albino(normal));

        assertEquals(Room.PRIORITY, look.own().room());
        LookPart part = look.own().key().look();
        assertEquals(new LookPart.TableEntry(RAPTOR, "", false), part.table());
        assertEquals(List.of("albino"), part.main().conditions());
        assertEquals(32, part.main().strengthStep());
        // Until it is ready the animal wears the skin that a normal one has.
        assertEquals(List.of(this.rig.lookOf(normal).own().key()), standInsOf(look));
        assertEquals(Room.WHOLE_SET, look.standIns().getFirst().room());
        assertEquals(LookPart.PLAIN, look.standIns().getFirst().key().look());
    }

    private static List<BakeKey> standInsOf(Look look) {
        return look.standIns().stream().map(DrawnSkin.Request::key).toList();
    }

    @Test
    void twoAlbinosOfOneStrengthShareOneSkinWhateverTheirSeeds() {
        DinoData genome = animal(Gender.MALE, "");
        Piebald unused = new Piebald(PiebaldPattern.SPLASHES, 9, 0.4);
        HalfLook other = new HalfLook(0.8, 99, Optional.of(unused), 0.7);

        BakeKey key = this.rig.keyOf(showing(genome, PigmentCondition.ALBINO, 0.8, 1));

        assertEquals(key, this.rig.keyOf(showing(genome, PigmentCondition.ALBINO, 0.8, 2)));
        assertEquals(key, this.rig.keyOf(showing(genome, PigmentCondition.ALBINO, other)));
        assertNotEquals(key, this.rig.keyOf(showing(genome, PigmentCondition.ALBINO, 0.7, 1)));
    }

    @Test
    void aCarrierHasTheKeyOfANormalAnimal() {
        DinoData normal = animal(Gender.MALE, "");
        DinoData carrier =
                rolled(
                                normal,
                                Gender.MALE,
                                new PigmentLook(
                                        new HalfLook(0.9, 3, Optional.empty(), 0.5),
                                        Optional.empty(),
                                        Optional.empty()),
                                false)
                        .withPigment(
                                PigmentGenes.NORMAL.with(
                                        PigmentGene.DARK,
                                        PigmentCondition.ALBINO,
                                        PigmentCondition.NORMAL));

        assertEquals(this.rig.lookOf(normal).own().key(), this.rig.lookOf(carrier).own().key());
        assertEquals(Room.WHOLE_SET, this.rig.lookOf(carrier).own().room());
    }

    @Test
    void twoPiebaldAnimalsNeverShareASkin() {
        DinoData genome = animal(Gender.FEMALE, "");
        Look first = this.rig.lookOf(piebald(genome, 1, 6, 0.5));
        Look second = this.rig.lookOf(piebald(genome, 2, 6, 0.5));

        assertNotEquals(first.own().key(), second.own().key());
        int[] ofFirst = this.rig.baked(first.own());
        int[] ofSecond = this.rig.baked(second.own());
        assertFalse(Arrays.equals(ofFirst, ofSecond), "two layouts");
        for (int[] skin : List.of(ofFirst, ofSecond)) {
            int white = 0;
            for (int column = 2; column < SIDE; column++) {
                int colour = skin[at(BASE_ROW + 5, column)];
                white += colour == 0xF4F4F1 ? 1 : 0;
                assertTrue(colour == 0xF4F4F1 || colour == BROWN, Integer.toHexString(colour));
            }
            assertTrue(white > 0 && white < SIDE - 2, white + " white texels of one row");
            assertColour(AMBER, skin[at(EYES_ROW, IRIS)], "no patch lies on the eyes");
        }
    }

    /**
     * The table names the eyes as a layer that the white leaves alone. One mask serves the rest.
     */
    @Test
    void everyLayerThatTheTableDoesNotLeaveOutGetsTheOnePatchMask() {
        Look look = this.rig.lookOf(piebald(animal(Gender.FEMALE, ""), 1, 6, 0.5));

        List<LayerCompositor.Source> sources = look.own().sources().get();

        assertEquals(
                List.of("female/base", "female/back", "female/belly", "female/eyes"),
                files(look.own().key()));
        assertNotNull(sources.get(0).main().patch());
        assertSame(sources.get(0).main().patch(), sources.get(1).main().patch());
        assertSame(sources.get(0).main().patch(), sources.get(2).main().patch());
        assertNull(sources.get(3).main().patch());
    }

    @Test
    void aSavedPiebaldLookWithNoSeedsDrawsNoPatch() {
        DinoData genome = animal(Gender.FEMALE, "");

        for (DinoData none : List.of(piebald(genome, 1, 0, 0.5), piebald(genome, 1, 6, 0))) {
            Look look = this.rig.lookOf(none);
            assertNull(look.own().key().look().main().patch());
            assertEquals(BROWN, this.rig.baked(look.own())[at(5, 5)]);
        }
    }

    /** The mask takes long, so another thread makes it, and the skin comes in a later frame. */
    @Test
    void aLookWithAPatchOrAGrownLayerBakesInTheBackground() {
        DinoData genome = animal(Gender.FEMALE, "");
        HalfLook grown = new HalfLook(1, 3, Optional.empty(), 1);
        for (DinoData slow :
                List.of(
                        piebald(genome, 1, 6, 0.5),
                        showing(genome, PigmentCondition.ABUNDANT, grown))) {
            Look look = this.rig.lookOf(slow);
            DrawnSkin state = new DrawnSkin();
            frame(state, look);
            frame(state, look);
            assertNotEquals(look.own().key(), state.key(), "not before the other thread ran");

            this.rig.bakes.background.runAll();
            for (int i = 0; i < 3; i++) {
                frame(state, look);
            }
            assertEquals(look.own().key(), state.key());
        }
        Look albino = this.rig.lookOf(albino(genome));
        DrawnSkin state = new DrawnSkin();
        frame(state, albino);
        frame(state, albino);
        assertEquals(albino.own().key(), state.key(), "an albino needs no mask");
    }

    /** Draws an animal in a frame of its own; the skins that it asked for bake after it. */
    private Identifier frame(DrawnSkin state, Look look) {
        List<Identifier> drawn = new ArrayList<>();
        this.rig.bakes.frame(() ->
                drawn.add(
                        SkinLooks.textureOf(state, look, this.rig.bakes.baker, FrameCount.now())));
        return drawn.getFirst();
    }

    @Test
    void anAbundantAnimalSpreadsItsPatternAndNoOtherLayer() {
        DinoData genome = animal(Gender.FEMALE, "");
        DinoData abundant =
                showing(genome, PigmentCondition.ABUNDANT, new HalfLook(1, 3, Optional.empty(), 1));

        int[] normal = this.rig.baked(genome);
        int[] grown = this.rig.baked(abundant);

        assertEquals(SIDE, count(normal, DARK));
        // The growth is half the area of the pattern at the most.
        assertEquals(SIDE + SIDE / 2, count(grown, DARK));
        assertEquals(new LookPart.Growth(1, 3), this.rig.keyOf(abundant).look().main().growth());
        DinoData small =
                showing(genome, PigmentCondition.ABUNDANT, new HalfLook(1, 3, Optional.empty(), 0));
        assertNull(this.rig.keyOf(small).look().main().growth());
    }

    /**
     * Half the growth is a quarter of the area, in the places that the seed of the animal gives.
     */
    @Test
    void anAbundantPatternGrowsByTheGrowthAndTheSeedOfTheAnimal() {
        int[] half = this.rig.baked(abundant(9, 0.5));

        assertEquals(SIDE + SIDE / 4, count(half, DARK));
        assertFalse(Arrays.equals(half, this.rig.baked(abundant(3, 0.5))));
    }

    private static DinoData abundant(long seed, double growth) {
        HalfLook look = new HalfLook(1, seed, Optional.empty(), growth);
        return showing(animal(Gender.FEMALE, ""), PigmentCondition.ABUNDANT, look);
    }

    private static int count(int[] skin, int rgb) {
        return (int) Arrays.stream(skin).filter(colour -> colour == rgb).count();
    }

    /** 0.736 and 0.764 are both the step 24 of 32, and the raw values would give two colours. */
    @Test
    void twoAnimalsInOneStrengthStepBakeEqualPixels() {
        DinoData genome = animal(Gender.FEMALE, "");
        Look first = this.rig.lookOf(showing(genome, PigmentCondition.ALBINO, 0.736, 1));
        Look second = this.rig.lookOf(showing(genome, PigmentCondition.ALBINO, 0.764, 2));

        assertEquals(first.own().key(), second.own().key());
        assertArrayEqual(this.rig.baked(first.own()), this.rig.baked(second.own()));
        Look weaker = this.rig.lookOf(showing(genome, PigmentCondition.ALBINO, 0.70, 1));
        assertFalse(Arrays.equals(this.rig.baked(first.own()), this.rig.baked(weaker.own())));
    }

    private static void assertArrayEqual(int[] expected, int[] actual) {
        assertEquals(Arrays.toString(expected), Arrays.toString(actual));
    }

    @Test
    void theGenomeIsEqualBeforeAndAfterTheLookIsBuilt() {
        DinoData genome =
                piebald(withPicks(Gender.MALE, "", eyesOf("jw")), 1, 6, 0.5)
                        .withLayerColours(Map.of(layer("", "back"), LayerColour.of(SKY)));
        var before = DinoData.CODEC.encodeStart(JsonOps.INSTANCE, genome);

        this.rig.baked(this.rig.lookOf(of(RAPTOR, genome, 2).rests(true)).own());

        assertEquals(
                before.getOrThrow(),
                DinoData.CODEC.encodeStart(JsonOps.INSTANCE, genome).getOrThrow());
    }

    // The colours

    @Test
    void anAlbinoWithNoSavedColourStartsFromItsPaintedTexels() {
        DinoData albino = albino(animal(Gender.FEMALE, ""));

        for (BakeLayer layer : this.rig.keyOf(albino).layers()) {
            assertEquals(LayerTint.NONE, layer.packedColour(), layer.toString());
        }
        int[] skin = this.rig.baked(albino);
        assertColour(ALBINO_SKIN, skin[at(BASE_ROW, 0)], "the middle colour of the paint");
        assertColour(0xE9D2CA, skin[at(BASE_ROW, 1)], "a lighter texel stays lighter");
        assertColour(ALBINO_BACK, skin[at(BACK_ROW, 5)], "the back");
        assertColour(ALBINO_IRIS, skin[at(EYES_ROW, IRIS)], "the iris");
        assertColour(ALBINO_PUPIL, skin[at(EYES_ROW, PUPIL)], "the pupil");
    }

    /** The belly of another set goes to the colour that the entry of that set names. */
    @Test
    void eachLayerTakesTheColoursOfItsOwnSet() {
        LayerPicks picks =
                new LayerPicks(Map.of(), List.of(layer("", "back"), layer("jw", "belly")));
        DinoData mixed = albino(withPicks(Gender.FEMALE, "", picks));

        int[] skin = this.rig.baked(mixed);

        assertColour(ALBINO_JW_BELLY, skin[at(BELLY_ROW, 5)], "the belly");
        assertColour(ALBINO_BACK, skin[at(BACK_ROW, 5)], "the back");
        assertEquals(
                List.of("", "", "jw", ""),
                this.rig.keyOf(mixed).layers().stream().map(BakeLayer::coloursOf).toList());
    }

    /**
     * A back in a picked blue is far from its paint, so the whole animal keeps its own hue under a
     * pale condition: the brown base gets a paler brown and not the green of the look.
     */
    @Test
    void aPaleConditionKeepsTheHueOfAnAnimalWithAColourOfItsOwn() {
        DinoData natural =
                showing(animal(Gender.FEMALE, ""), PigmentCondition.HYPOMELANISTIC, 1, 1);
        DinoData blue =
                natural.withLayerColours(Map.of(layer("", "back"), LayerColour.of(0x2040E0)));

        assertColour(PALE_SKIN, this.rig.baked(natural)[at(BASE_ROW, 0)], "a natural coat");
        assertColour(0xB9A790, this.rig.baked(blue)[at(BASE_ROW, 0)], "a coat of another colour");
    }

    @Test
    void aMixedLookDrawsADetailInTheMiddleColourOfItsSourceSet() {
        DinoData mixed = withPicks(Gender.FEMALE, "", eyesOf("jw"));

        int[] skin = this.rig.baked(mixed);
        assertColour(LEAF, skin[at(EYES_ROW, IRIS)], "the iris");
        assertColour(0x000000, skin[at(EYES_ROW, PUPIL)], "the pupil stays black");
        assertColour(0xFFFFFF, skin[at(EYES_ROW, HIGHLIGHT)], "the highlight stays white");
        assertTrue(
                files(this.rig.keyOf(mixed)).contains("female/eyes"),
                "the file of the drawn model");
        BakeLayer eyes = this.rig.keyOf(mixed).layers().getLast();
        assertEquals(ARGB.opaque(LEAF), eyes.movesTo());
        assertEquals("jw", eyes.coloursOf());

        int[] rare = this.rig.baked(albino(mixed));
        assertColour(ALBINO_JW_IRIS, rare[at(EYES_ROW, IRIS)], "the iris of an albino");
        assertColour(ALBINO_PUPIL, rare[at(EYES_ROW, PUPIL)], "the pupil of an albino");
    }

    /** With no table nothing tells a pupil from an iris, so the whole file moves. */
    @Test
    void aDetailOfAnotherSetMovesAsAWholeWithNoTable() {
        this.rig.raptorTable = null;
        DinoData mixed = withPicks(Gender.FEMALE, "", eyesOf("jw"));

        int[] skin = this.rig.baked(mixed);

        assertColour(LEAF, skin[at(EYES_ROW, IRIS)], "the iris");
        assertColour(0x009A96, skin[at(EYES_ROW, PUPIL)], "the pupil");
        assertNull(this.rig.keyOf(mixed).layers().getLast().coloursOf());
        assertEquals(List.of(), linesOf(mixed), "a normal animal needs no table");
    }

    @Test
    void twoSourceSetsForOneDetailFileGiveTwoKeysAndTwoColours() {
        DinoData ofJw = withPicks(Gender.FEMALE, "", eyesOf("jw"));
        DinoData ofGreen = withPicks(Gender.FEMALE, "", eyesOf("green"));

        assertEquals(files(this.rig.keyOf(ofJw)), files(this.rig.keyOf(ofGreen)));
        assertNotEquals(this.rig.keyOf(ofJw), this.rig.keyOf(ofGreen));
        assertColour(LEAF, this.rig.baked(ofJw)[at(EYES_ROW, IRIS)], "the eyes of the JW set");
        assertColour(SKY, this.rig.baked(ofGreen)[at(EYES_ROW, IRIS)], "the eyes of the green set");
    }

    /** The Sorna set has the eye colour of the base set in a file of its own. */
    @Test
    void theKeyNamesTheSetWhoseEntryGaveTheColoursOfADetail() {
        DinoData plain = withPicks(Gender.FEMALE, "jw", eyesOf(""));
        DinoData ofSorna = withPicks(Gender.FEMALE, "jw", eyesOf("sorna"));

        BakeLayer eyes = this.rig.keyOf(plain).layers().getLast();
        BakeLayer eyesOfSorna = this.rig.keyOf(ofSorna).layers().getLast();

        assertEquals(eyes.movesTo(), eyesOfSorna.movesTo());
        assertEquals("", eyes.coloursOf());
        assertEquals("sorna", eyesOfSorna.coloursOf());
        assertNotEquals(this.rig.keyOf(plain), this.rig.keyOf(ofSorna));
    }

    @Test
    void aDetailOfASetWithNoSuchFileKeepsItsOwnColour() {
        this.rig.exists = file -> !file.getPath().endsWith("jw/female/eyes.png");
        DinoData mixed = withPicks(Gender.FEMALE, "", eyesOf("jw"));

        assertEquals(BakeLayer.NO_MOVE, this.rig.keyOf(mixed).layers().getLast().movesTo());
        assertColour(AMBER, this.rig.baked(mixed)[at(EYES_ROW, IRIS)], "the iris");
    }

    /** The key holds the mixed eyes also with no colours, and no other animal has that skin. */
    @Test
    void theStandInOfAMixedLookHasItsEyesToo() {
        DinoData mixed = withPicks(Gender.FEMALE, "", eyesOf("jw"));

        Look normal = this.rig.lookOf(mixed);
        Look rare = this.rig.lookOf(albino(mixed));

        assertEquals(Room.UNCOLOURED, normal.own().room());
        assertEquals(normal.own().key(), rare.standIns().getFirst().key());
        assertColour(
                LEAF, this.rig.baked(rare.standIns().getFirst())[at(EYES_ROW, IRIS)], "the iris");
    }

    @Test
    void theYellowTipsTakeTheCondition() {
        DinoData tipped = rolled(animal(Gender.MALE, ""), Gender.MALE, PigmentLook.NONE, true);

        int[] normal = this.rig.baked(this.rig.lookOf(of(TRICERATOPS, tipped, 0)).own());
        assertColour(TIP, normal[at(HORNS_ROW, 0)], "the tips");
        assertColour(HORN, normal[at(HORNS_ROW, 8)], "the horns");

        int[] rare = this.rig.baked(this.rig.lookOf(of(TRICERATOPS, albino(tipped), 0)).own());
        assertColour(ALBINO_TIP, rare[at(HORNS_ROW, 0)], "the tips of an albino");
        assertColour(ALBINO_HORN, rare[at(HORNS_ROW, 8)], "the horns of an albino");
    }

    // The hidden bones

    @Test
    void aFittedCrestLeavesOutTheBodyTexelsOnTheHiddenBonesAndNoOther() {
        LayerPicks picks =
                new LayerPicks(Map.of(), List.of(layer("", "back"), layer("sorna", "crest")));

        int[] skin = this.rig.baked(withPicks(Gender.FEMALE, "", picks));

        for (int texel = 0; texel < skin.length; texel++) {
            int row = texel / SIDE;
            int column = texel % SIDE;
            boolean isOnCrest = row >= CREST_TOP && column >= CREST_LEFT;
            boolean isCrestPaint = row == CREST_ROW && isOnCrest && column < CREST_LEFT + 4;
            String place = row + ", " + column;
            if (isCrestPaint) {
                assertEquals(CREST, skin[texel], place);
            } else {
                assertEquals(isOnCrest, skin[texel] == -1, place);
            }
        }
        int[] plain = this.rig.baked(animal(Gender.FEMALE, ""));
        assertEquals(BROWN, plain[at(CREST_ROW, CREST_LEFT)], "with no such crest");
    }

    /** The paint of an abundant animal spreads first, so none of it gets under the crest. */
    @Test
    void aCrestAlsoHidesTheGrownPattern() {
        LayerPicks picks =
                new LayerPicks(Map.of(), List.of(layer("", "back"), layer("sorna", "crest")));
        DinoData abundant =
                showing(
                        withPicks(Gender.FEMALE, "", picks),
                        PigmentCondition.ABUNDANT,
                        new HalfLook(1, 3, Optional.empty(), 1));

        int[] skin = this.rig.baked(abundant);

        assertTrue(count(skin, DARK) > SIDE, "the pattern spreads");
        assertEquals(-1, skin[at(CREST_TOP, CREST_LEFT)]);
        assertEquals(-1, skin[at(SIDE - 1, SIDE - 1)]);
    }

    // The closed eyes

    @Test
    void aRestingRareAnimalHasItsClosedEyesInItsKeyAndANormalOneHasNot() {
        DinoData normal = animal(Gender.FEMALE, "");
        BakeKey awake = this.rig.keyOf(albino(normal));

        Look resting = this.rig.lookOf(of(RAPTOR, albino(normal), 0).rests(true));

        assertFalse(awake.look().eyesClosed());
        assertTrue(resting.own().key().look().eyesClosed());
        assertEquals("female/eyelids", files(resting.own().key()).getLast());
        assertFalse(files(awake).contains("female/eyelids"));
        assertColour(ALBINO_LID, this.rig.baked(resting.own())[at(EYES_ROW, IRIS)], "the lid");
        assertFalse(files(resting.standIns().getFirst().key()).contains("female/eyelids"));

        Look asleep = this.rig.lookOf(of(RAPTOR, normal, 0).rests(true));
        assertEquals(
                this.rig.keyOf(normal), asleep.own().key(), "its lids are a pass of their own");
    }

    @Test
    void aSetWithNoEyelidRowHasNoClosedEyesInItsKey() {
        DinoData green = albino(animal(Gender.FEMALE, "green"));

        BakeKey resting = this.rig.lookOf(of(RAPTOR, green, 0).rests(true)).own().key();

        assertEquals(this.rig.keyOf(green), resting);
        assertFalse(resting.look().eyesClosed());
    }

    @Test
    void aRestAndANewGeneMakeANewLookOnlyWhereTheyShow() {
        SkinLooks.Source source = this.rig.source();
        DinoData normal = animal(Gender.FEMALE, "");
        DrawnSkin state = new DrawnSkin();
        Look awake = SkinLooks.lookOf(state, of(RAPTOR, normal, 0), source);
        assertSame(awake, SkinLooks.lookOf(state, of(RAPTOR, normal, 0).rests(true), source));

        DinoData rare = normal.withPigment(albino(normal).pigment());
        Look ofRare = SkinLooks.lookOf(state, of(RAPTOR, rare, 0), source);
        assertNotSame(awake, ofRare);
        assertSame(ofRare, SkinLooks.lookOf(state, of(RAPTOR, rare, 0), source));
        Look resting = SkinLooks.lookOf(state, of(RAPTOR, rare, 0).rests(true), source);
        assertTrue(resting.own().key().look().eyesClosed());
        SkinLooks.Animal again = of(RAPTOR, rare, 0).rests(true);
        assertSame(resting, SkinLooks.lookOf(state, again, source));
        // The renderer fills one object for every animal, so a rest must not stay in it.
        SkinSet set = SkinSets.of(projection(RAPTOR).skins()).getFirst();
        again.set(RAPTOR, rare, ANIMAL, set, RAPTOR, projection(RAPTOR), 0);
        Look next = SkinLooks.lookOf(state, again, source);
        assertFalse(next.own().key().look().eyesClosed());
    }

    // The chroma factor

    @Test
    void aMaleAndAFemaleOfEqualFilesWithAnotherChromaFactorHaveDifferentKeys() {
        BakeKey male = this.rig.keyOf(animal(Gender.MALE, "jw"));
        BakeKey female = this.rig.keyOf(animal(Gender.FEMALE, "jw"));

        assertEquals(0.65, male.look().chromaFactor());
        assertEquals(1, female.look().chromaFactor());
        assertNotEquals(
                BakeKey.of(RAPTOR, female.layers(), male.look(), 0),
                BakeKey.of(RAPTOR, female.layers(), female.look(), 0));
        assertEquals(1, this.rig.keyOf(animal(Gender.MALE, "")).look().chromaFactor());
        // Every male of the set has it, so the plain males still share one skin.
        assertEquals(Room.WHOLE_SET, this.rig.lookOf(animal(Gender.MALE, "jw")).own().room());
    }

    @Test
    void aMaleOfASetAtSixtyFivePercentHasLessChromaAndTheSameLightness() {
        int[] skin = this.rig.baked(animal(Gender.MALE, "jw"));

        assertColour(0x725F45, skin[at(BASE_ROW, 0)], "the base");
        assertColour(LEAF, skin[at(EYES_ROW, IRIS)], "a detail keeps its colour");
        assertEquals(BROWN, this.rig.baked(animal(Gender.FEMALE, "jw"))[at(BASE_ROW, 0)]);
        int[] rare = this.rig.baked(albino(animal(Gender.MALE, "jw")));
        assertColour(0xD2C2BD, rare[at(BASE_ROW, 0)], "after the condition");
        assertColour(ALBINO_JW_IRIS, rare[at(EYES_ROW, IRIS)], "the iris of an albino");
    }

    @Test
    void aMaleOfASetAtSixtyFivePercentIsPalerAlsoWithNoTable() {
        this.rig.raptorTable = null;

        int[] skin = this.rig.baked(animal(Gender.MALE, "jw"));

        assertColour(0x725F45, skin[at(BASE_ROW, 0)], "the base");
        assertColour(LEAF, skin[at(EYES_ROW, IRIS)], "a detail keeps its colour");
    }

    /** The approved sheet of the male Dilophosaurus: his frill fades with his body. */
    @Test
    void theBakedFrillOfAPalerMaleHasLessChromaThanThatOfTheFemale() {
        this.rig.hasFrills = true;
        var ofGreen = new LayerPicks(Map.of("frills", "green"), List.of(layer("jw", "back")));

        assertFrills(FRILL, 0x92433A, sex -> animal(sex, "jw"), "a frill of the set");
        assertFrills(LEAF, 0x95AC6A, sex -> withPicks(sex, "jw", ofGreen), "a moved frill");
        assertFrills(ALBINO_FRILL, 0xE6CCC7, sex -> albino(animal(sex, "jw")), "an albino");
        assertFrills(LEAF, LEAF, sex -> animal(sex, "green"), "a set with equal sexes");
    }

    /** Compares each texel of the frill of both sexes with one colour for each. */
    private void assertFrills(
            int female, int male, Function<Gender, DinoData> genome, String what) {
        int[] ofFemale = this.rig.baked(genome.apply(Gender.FEMALE));
        int[] ofMale = this.rig.baked(genome.apply(Gender.MALE));
        for (int column = 0; column < SIDE; column++) {
            assertColour(female, ofFemale[at(FRILLS_ROW, column)], what + " on a female");
            assertColour(male, ofMale[at(FRILLS_ROW, column)], what + " on a male");
        }
    }

    /** The names of the shipped files: a frill fades, and the eye, the mouth and a claw do not. */
    @Test
    void theFrillOfAPalerMaleFadesAndNoOtherDetailDoes() {
        List<String> fading = new ArrayList<>();
        for (Gender sex : Gender.values()) {
            for (SpeciesLayers.Layer layer :
                    SpeciesLayers.of(Constants.modLoc("dilophosaurus"), "jptg", sex)) {
                if (layer.kind() == SpeciesLayers.Kind.DETAIL
                        && LookSources.isPaintedSkin(true, layer.name())) {
                    fading.add(sex + " " + layer.name());
                }
            }
        }

        assertEquals(
                List.of(
                        "MALE frills",
                        "MALE frillsgreen",
                        "MALE frillsred",
                        "FEMALE frills",
                        "FEMALE frillsgreen",
                        "FEMALE frillsred"),
                fading);
        assertTrue(LookSources.isPaintedSkin(false, "pattern"));
    }

    // What is not there

    private List<String> linesOf(DinoData... genomes) {
        RenderNotices.clear();
        return BakerRig.linesOf(() -> {
            for (DinoData genome : genomes) {
                this.rig.baked(this.rig.lookOf(genome).own());
            }
        });
    }

    @Test
    void aSpeciesWithNoTableDrawsNoTintAndLogsOnce() {
        this.rig.raptorTable = null;
        DinoData normal = animal(Gender.FEMALE, "");
        DinoData patched = piebald(normal, 1, 6, 0.5);

        assertArrayEqual(this.rig.baked(normal), this.rig.baked(albino(normal)));
        assertArrayEqual(this.rig.baked(normal), this.rig.baked(patched));
        assertEquals(LookPart.HalfPart.NONE.patch(), this.rig.keyOf(patched).look().main().patch());
        assertEquals(
                List.of("Missing pigment table: projectnublar:velociraptor"),
                linesOf(normal, albino(normal), patched, albino(animal(Gender.MALE, "jw"))));
        assertEquals(List.of(), linesOf(normal), "a normal animal needs none");
        // The layer of the lids leaves a rare animal alone, so its skin has them also now.
        BakeKey resting = this.rig.lookOf(of(RAPTOR, albino(normal), 0).rests(true)).own().key();
        assertEquals("female/eyelids", files(resting).getLast());
    }

    @Test
    void aSkinWithNoEntryDrawsNoTintAndIsNamedOnce() {
        this.rig.raptorTable =
                new PigmentTable(
                        List.of(entry("", Gender.FEMALE, ALBINO_BELLY, AMBER, ALBINO_IRIS)));
        DinoData male = animal(Gender.MALE, "");
        LayerPicks picks = new LayerPicks(Map.of(), List.of(layer("jw", "belly")));
        DinoData mixed = albino(withPicks(Gender.FEMALE, "", picks));

        assertArrayEqual(this.rig.baked(male), this.rig.baked(albino(male)));
        assertColour(SAND, this.rig.baked(mixed)[at(BELLY_ROW, 5)], "the belly of the JW set");
        assertColour(ALBINO_SKIN, this.rig.baked(mixed)[at(BASE_ROW, 0)], "the base");
        assertEquals(
                List.of(
                        "Missing pigment table: projectnublar:velociraptor, base set, male",
                        "Missing pigment table: projectnublar:velociraptor, jw set, female"),
                linesOf(albino(male), mixed, mixed));
    }

    /** A pack can have finer eyes than its base; they are left out, and nothing breaks. */
    @Test
    void eyesOfAnotherSizeThanTheSkinDoNotStopThePatches() {
        this.rig.eyesSide = SIDE * 2;
        DinoData piebald = piebald(animal(Gender.FEMALE, ""), 1, 6, 0.5);
        List<LayerCompositor.Source> sources = this.rig.lookOf(piebald).own().sources().get();

        assertNotNull(sources.getFirst().main().patch());
        long white =
                IntStream.range(0, SIDE * SIDE)
                        .filter(texel -> sources.getFirst().main().patch().strengthAt(texel) > 0)
                        .count();
        assertEquals(SIDE * SIDE / 2, white);
    }

    // Vitiligo

    /** An animal whose vitiligo covers half of its body in the end. */
    private static DinoData withVitiligo(DinoData genome) {
        return VitiligoRoll.with(
                genome, new Vitiligo(VitiligoPattern.FACE_FIRST, 0, 5, 0.5, 1_600, 1));
    }

    private DrawnSkin.Request spread(DinoData genome, int step) {
        return this.rig.lookOf(of(RAPTOR, genome, 0).vitiligoStep(step)).own();
    }

    /** Each step makes one new skin, and a frame at the same step makes nothing. */
    @Test
    void eachStepOfAVitiligoIsANewSkin() {
        DinoData animal = withVitiligo(animal(Gender.FEMALE, ""));
        SkinLooks.Source source = this.rig.source();
        DrawnSkin state = new DrawnSkin();
        Set<BakeKey> keys = new HashSet<>();
        for (int step = 0; step <= 16; step++) {
            Look look = SkinLooks.lookOf(state, of(RAPTOR, animal, 0).vitiligoStep(step), source);
            assertSame(
                    look,
                    SkinLooks.lookOf(state, of(RAPTOR, animal, 0).vitiligoStep(step), source));
            LookPart.Patch patch = look.own().key().look().main().patch();
            assertEquals(step, patch == null ? 0 : patch.step());
            assertEquals(step == 0 ? Room.WHOLE_SET : Room.PRIORITY, look.own().room());
            keys.add(look.own().key());
        }
        assertEquals(17, keys.size());
        // The renderer fills one object for every animal, so a step must not stay in it.
        SkinLooks.Animal again = of(RAPTOR, animal, 0).vitiligoStep(9);
        SkinSet set = SkinSets.of(projection(RAPTOR).skins()).getFirst();
        again.set(RAPTOR, animal, ANIMAL, set, RAPTOR, projection(RAPTOR), 0);
        assertNull(SkinLooks.lookOf(state, again, source).own().key().look().main().patch());
    }

    /** At step 0 nothing shows, so the animal shares the skin of a normal one until it dies. */
    @Test
    void aVitiligoThatDoesNotShowYetHasThePlainKey() {
        DinoData normal = animal(Gender.MALE, "jw");
        DinoData started = withVitiligo(normal);

        assertEquals(this.rig.keyOf(normal), this.rig.keyOf(started));
        assertNotEquals(this.rig.keyOf(normal), spread(started, 1).key());
        assertFalse(spread(started, 1).key().look().darkensWhole());
        assertTrue(this.rig.lookOf(of(RAPTOR, started, 1)).own().key().look().darkensWhole());
        assertFalse(this.rig.lookOf(of(RAPTOR, normal, 1)).own().key().look().darkensWhole());
    }

    /** 0, 8 and 128 of the 256 texels at the steps 0, 1 and 16, and none goes back. */
    @Test
    void theWhiteOfAVitiligoSpreadsFromStepToStep() {
        DinoData animal = withVitiligo(animal(Gender.FEMALE, ""));
        int[] before = new int[SIDE * SIDE];
        for (int step = 0; step <= 16; step++) {
            PatchMask patch = spread(animal, step).sources().get().getFirst().main().patch();
            assertEquals(step == 0, patch == null);
            int white = 0;
            for (int texel = 0; texel < before.length; texel++) {
                int strength = patch == null ? 0 : patch.strengthAt(texel);
                assertTrue(strength >= before[texel], "texel " + texel + " at step " + step);
                before[texel] = strength;
                white += strength > 0 ? 1 : 0;
            }
            assertEquals(8 * step, white, "the white texels at step " + step);
        }
        int[] skin = this.rig.baked(spread(animal, 16));
        int[] normal = this.rig.baked(animal(Gender.FEMALE, ""));
        for (int texel = SIDE; texel < 2 * SIDE; texel++) {
            boolean isWhite = Math.min(skin[texel] >> 16, skin[texel] & 0xFF) > 0xD0;
            assertEquals(before[texel] > 0, isWhite, "the back at " + texel);
            assertEquals(before[texel] == 0, skin[texel] == normal[texel], "" + texel);
        }
    }

    @Test
    void anAnimalWithVitiligoHasTheIrisOfThatLook() {
        int[] skin = this.rig.baked(spread(withVitiligo(animal(Gender.FEMALE, "")), 1));

        // Its strength is 0, so the iris is that of the artist; at the full one it has moved.
        assertColour(AMBER, skin[at(EYES_ROW, IRIS)], "the iris at strength 0");
        PigmentLook strong =
                new PigmentLook(
                        new HalfLook(1, 3, Optional.empty(), 0),
                        Optional.empty(),
                        Optional.empty());
        DinoData full =
                withVitiligo(rolled(animal(Gender.FEMALE, ""), Gender.FEMALE, strong, false));
        assertColour(
                AMBER, this.rig.baked(spread(full, 0))[at(EYES_ROW, IRIS)], "the iris at step 0");
        int[] moved = this.rig.baked(spread(full, 1));
        assertColour(VITILIGO_IRIS, moved[at(EYES_ROW, IRIS)], "the iris at strength 1");
        assertColour(0, moved[at(EYES_ROW, PUPIL)], "the pupil");
        assertNotNull(spread(full, 1).key().look().table(), "the key names the table entry");
        assertEquals(32, spread(full, 1).key().look().main().strengthStep());
    }

    // Chimeras

    private static DinoData chimera(
            DinoData genome,
            ChimeraSplit split,
            Map<VariantLayer, LayerColour> colours,
            DinoData secondHalf) {
        PigmentLook own = genome.variation().pigmentLook();
        Chimera second =
                new Chimera(
                        colours,
                        secondHalf.pigment(),
                        secondHalf.variation().pigmentLook().main(),
                        split,
                        0,
                        PALE_BLUE,
                        EyeSide.LEFT);
        PigmentLook both = new PigmentLook(own.main(), own.vitiligo(), Optional.of(second));
        return rolled(genome, genome.gender(), both, false).withPigment(genome.pigment());
    }

    /**
     * The whole test body is a left side, so from nose to tail the second half of a left eye has
     * all of it. An albino second half is white with a red eye, whatever eye colour it had; a
     * normal one keeps the pale blue.
     */
    @Test
    void theConditionsOfTheSecondHalfActOnItAndOnItsEye() {
        DinoData normal = animal(Gender.FEMALE, "");
        ChimeraSplit split = ChimeraSplit.NOSE_TO_TAIL;

        int[] white = this.rig.baked(chimera(normal, split, Map.of(), albino(normal)));
        assertColour(ALBINO_SKIN, white[at(BASE_ROW, 0)], "the base");
        assertColour(ALBINO_BACK, white[at(BACK_ROW, 0)], "the back");
        assertColour(ALBINO_IRIS, white[at(EYES_ROW, IRIS)], "the iris");
        assertColour(ALBINO_PUPIL, white[at(EYES_ROW, PUPIL)], "the pupil");

        int[] brown = this.rig.baked(chimera(albino(normal), split, Map.of(), normal));
        assertColour(BROWN, brown[at(BASE_ROW, 0)], "the base of a normal second half");
        assertColour(PALE_BLUE, brown[at(EYES_ROW, IRIS)], "its iris");
        assertColour(0, brown[at(EYES_ROW, PUPIL)], "its pupil");
        assertColour(0xFFFFFF, brown[at(EYES_ROW, HIGHLIGHT)], "its highlight");
    }

    /** Across the body the front half and the back half have 8 columns of the test skin each. */
    @Test
    void eachHalfOfAChimeraHasItsOwnColours() {
        Map<VariantLayer, LayerColour> green = Map.of(layer("", "back"), LayerColour.of(0x30A040));
        DinoData normal = animal(Gender.FEMALE, "");
        DinoData chimera = chimera(normal, ChimeraSplit.ACROSS, green, normal);

        Look look = this.rig.lookOf(chimera);
        assertEquals(Room.PRIORITY, look.own().room());
        assertNotEquals(this.rig.keyOf(normal), look.own().key());
        assertEquals(this.rig.keyOf(normal), look.standIns().getFirst().key());

        int[] skin = this.rig.baked(look.own());
        int dark = 0;
        for (int column = 0; column < SIDE; column++) {
            boolean isDark = skin[at(BACK_ROW, column)] == DARK;
            assertEquals(isDark, skin[at(BACK_ROW, column / 8 * 8)] == DARK, "" + column);
            dark += isDark ? 1 : 0;
        }
        assertEquals(8, dark, "the columns of the main half");
    }

    @Test
    void twoPiebaldHalvesLayTwoMasks() {
        DinoData normal = animal(Gender.FEMALE, "");
        DinoData chimera =
                chimera(
                        piebald(normal, 1, 6, 0.5),
                        ChimeraSplit.ACROSS,
                        Map.of(),
                        piebald(normal, 2, 9, 0.25));

        LayerCompositor.Source base = this.rig.lookOf(chimera).own().sources().get().getFirst();

        assertEquals(128, whiteOf(base.main().patch()));
        assertEquals(64, whiteOf(base.second().patch()));
        // 7 of the 16 columns: the one on the cut is of the main half.
        assertEquals(112, whiteOf(base.split()), "the texels of the second half");
    }

    private static long whiteOf(PatchMask mask) {
        return IntStream.range(0, SIDE * SIDE).filter(at -> mask.strengthAt(at) > 0).count();
    }

    /** Both halves get white flecks, from one mask that runs over the split. */
    @Test
    void theVitiligoOfAChimeraRunsOverBothHalves() {
        DinoData normal = animal(Gender.FEMALE, "");
        DinoData chimera = withVitiligo(chimera(normal, ChimeraSplit.ACROSS, Map.of(), normal));

        LayerCompositor.Source base = spread(chimera, 8).sources().get().getFirst();

        assertSame(base.main().patch(), base.second().patch());
        assertEquals(64, whiteOf(base.main().patch()));
    }

    /** Its lids are in its skin then, because the pass of the normal lids is off. */
    @Test
    void aRestingChimeraWithAConditionOnItsSecondHalfHasItsClosedEyesInItsSkin() {
        DinoData normal = animal(Gender.FEMALE, "");
        DinoData rare = chimera(normal, ChimeraSplit.NOSE_TO_TAIL, Map.of(), albino(normal));
        DinoData plain = chimera(normal, ChimeraSplit.NOSE_TO_TAIL, Map.of(), normal);

        DrawnSkin.Request resting = this.rig.lookOf(of(RAPTOR, rare, 0).rests(true)).own();

        assertTrue(resting.key().look().eyesClosed());
        assertColour(ALBINO_LID, this.rig.baked(resting)[at(EYES_ROW, IRIS)], "the lid");
        assertFalse(
                this.rig.lookOf(of(RAPTOR, plain, 0).rests(true)).own().key().look().eyesClosed());
    }

    // The carcass

    /**
     * At step 2 every layer has 0.7 of the brightness and 0.6 of the chroma of the living albino,
     * the eyes too. The genome keeps its colours, so nothing gets darker two times.
     */
    @Test
    void theCarcassOfAnAlbinoIsADarkerAndDullerAlbino() {
        DinoData albino = albino(withPicks(Gender.FEMALE, "", eyesOf("jw")));

        int[] dead = this.rig.baked(this.rig.lookOf(of(RAPTOR, albino, 2)).own());

        assertColour(0x928785, dead[at(BASE_ROW, 0)], "the base");
        assertColour(0x9C9C9C, dead[at(BELLY_ROW, 5)], "the belly");
        int[] ofBaseSet =
                this.rig.baked(
                        this.rig.lookOf(of(RAPTOR, albino(animal(Gender.FEMALE, "")), 2)).own());
        assertColour(0x874C56, ofBaseSet[at(EYES_ROW, IRIS)], "the iris");
        int[] male =
                this.rig.baked(
                        this.rig.lookOf(of(RAPTOR, albino(animal(Gender.MALE, "jw")), 2)).own());
        assertColour(0x8F8986, male[at(BASE_ROW, 0)], "a male at 65 %");
    }

    @Test
    void theStandInsOfARareCarcassAreAsDarkAsTheCarcass() {
        Look look = this.rig.lookOf(of(RAPTOR, albino(animal(Gender.MALE, "jw")), 2));

        assertFalse(look.standIns().isEmpty());
        for (DrawnSkin.Request standIn : look.standIns()) {
            assertEquals(2, standIn.key().carcassStep());
        }
    }

    @Test
    void theCarcassOfANormalAnimalOnlyGetsDarkerWhereItHasNoSavedColour() {
        DinoData normal = withPicks(Gender.FEMALE, "", eyesOf("jw"));

        int[] dead = this.rig.baked(this.rig.lookOf(of(RAPTOR, normal, 2)).own());

        assertColour(0x554023, dead[at(BASE_ROW, 0)], "the base");
        assertColour(0x647B2C, dead[at(EYES_ROW, IRIS)], "the iris of the JW set");
    }

    /** One rule darkens the genome of a carcass and the other one its skin, so the key says it. */
    @Test
    void theCarcassesOfAnAlbinoAndOfANormalAnimalHaveTwoKeysAlsoWithNoTable() {
        this.rig.raptorTable = null;
        DinoData normal = animal(Gender.FEMALE, "");
        PigmentLook spreading =
                new PigmentLook(
                        HalfLook.NONE,
                        Optional.of(
                                new PigmentLook.Vitiligo(
                                        VitiligoPattern.FROSTING, 0, 100, 0.4, 1_000, 1)),
                        Optional.empty());
        DinoData spotted = rolled(normal, Gender.FEMALE, spreading, false);

        for (DinoData genome : List.of(albino(normal), spotted)) {
            assertTrue(CarcassEntity.darkensInSkin(genome));
            BakeKey dead = this.rig.lookOf(of(RAPTOR, genome, 2)).own().key();
            assertNotEquals(this.rig.lookOf(of(RAPTOR, normal, 2)).own().key(), dead);
            int[] skin = this.rig.baked(this.rig.lookOf(of(RAPTOR, genome, 2)).own());
            assertNotEquals(0x554023, skin[at(BASE_ROW, 0)], "it is duller too");
        }
    }

    // The Edit preview

    /** The player changes a plain female into a piebald male of another set. */
    @Test
    void anEditPreviewNeverKeepsTheStandInOfTheLookBefore() {
        DrawnSkin preview = new DrawnSkin();
        preview.showInScreen(Room.PREVIEW);
        Look first = this.rig.lookOf(piebald(animal(Gender.FEMALE, ""), 1, 6, 0.5));
        for (int i = 0; i < 3; i++) {
            frame(preview, first);
        }
        assertEquals(first.standIns().getFirst().key(), preview.key(), "a stand-in");

        Look second = this.rig.lookOf(piebald(animal(Gender.MALE, "jw"), 2, 6, 0.5));
        List<BakeKey> drawn = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            drawn.add(this.rig.bakes.baker.keyOf(frame(preview, second)));
        }

        assertFalse(drawn.contains(first.standIns().getFirst().key()), "the look before");
        assertEquals(second.standIns().getFirst().key(), drawn.getLast());
        // The other thread ends the older look first, and starts the newer one after it.
        for (int i = 0; i < 6; i++) {
            this.rig.bakes.background.runAll();
            frame(preview, second);
        }
        assertEquals(second.own().key(), preview.key());
        assertFalse(preview.isStandIn());
    }

    /** While a colour is dragged, the first finished picture takes the place of the stand-in. */
    @Test
    void aPictureThatIsFinishedOnTheWayTakesThePlaceOfTheStandIn() {
        DrawnSkin preview = new DrawnSkin();
        preview.showInScreen(Room.PREVIEW);
        DinoData piebald = piebald(animal(Gender.FEMALE, ""), 1, 6, 0.5);
        Look older = this.rig.lookOf(piebald);
        Look newest =
                this.rig.lookOf(
                        piebald.withLayerColours(Map.of(layer("", "back"), LayerColour.of(SKY))));
        for (int i = 0; i < 3; i++) {
            frame(preview, older);
        }
        frame(preview, newest);
        assertTrue(preview.isStandIn());

        this.rig.bakes.background.runAll();
        frame(preview, newest);

        assertEquals(older.own().key(), this.rig.bakes.baker.keyOf(frame(preview, newest)));
    }
}
