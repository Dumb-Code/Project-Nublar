package net.dumbcode.projectnublar.client.sequencer.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.Palette;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.client.renderer.bake.BakeCache;
import net.dumbcode.projectnublar.client.renderer.bake.DrawnSkin;
import net.dumbcode.projectnublar.client.renderer.bake.SkinBaker;
import net.dumbcode.projectnublar.client.screen.GuiEntityGroupRenderState;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.gui.motion.ContrastLevel;
import net.dumbcode.projectnublar.gui.motion.MotionSettings;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The card's animal is drawn once while it stands still, and again in each frame while it moves
 * (F1.4b Task 16): only a still picture has a key that lets the picture renderer show its last
 * texture again, and a new animal, layout, view or sex gets a new key, so an old texture never
 * shows. The skin of a still dinosaur is a part of its picture. The animal follows the player's
 * hand and the sex button (F1.4d, D911).
 */
class CardModelTest {
    private static final double TOLERANCE = 1.0e-3;
    private static final Object ANIMAL = new Object();

    /** The slot of the first whole skin set: it comes after all others of the cache. */
    private static final String WHOLE_SET = "slot_145";

    /** The model area of a card that is not at the screen's corner. */
    private static final ScreenRectangle AREA =
            new ScreenRectangle(200, 40, CardModel.Area.WIDE.width(), CardModel.Area.WIDE.height());

    private final PreviewView view = new PreviewView();
    private final CardModel card = new CardModel(new LegacyEntityPreview(), this.view);

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @AfterEach
    void fullMotion() {
        MotionSettings.setSource(MotionSettings.DEFAULTS);
    }

    @Test
    void anAnimalThatNeitherTurnsNorSlidesHasItsStillPicture() {
        assertSame(ANIMAL, CardModel.stillPicture(ANIMAL, false, 0.0F));
    }

    @Test
    void aTurningAnimalIsDrawnAgainInEachFrame() {
        assertNull(CardModel.stillPicture(ANIMAL, true, 0.0F));
    }

    @Test
    void aSlidingAnimalIsDrawnAgainInEachFrame() {
        assertNull(CardModel.stillPicture(ANIMAL, false, 1.5F));
    }

    @Test
    void aStillAnimalKeepsItsRenderStateWhileItsPictureStays() {
        assertTrue(CardModel.keepsRenderState(ANIMAL, ANIMAL));
    }

    @Test
    void aNewStillPictureGetsANewRenderState() {
        assertFalse(CardModel.keepsRenderState(new Object(), ANIMAL));
        assertFalse(CardModel.keepsRenderState(ANIMAL, null));
    }

    @Test
    void aMovingAnimalGetsANewRenderStateInEachFrame() {
        assertFalse(CardModel.keepsRenderState(null, null));
        assertFalse(CardModel.keepsRenderState(null, ANIMAL));
    }

    @Test
    void aNewAnimalGetsANewStillPicture() {
        Object before = this.card.pictureKey();

        this.card.show(null, 1.0);

        assertNotSame(before, this.card.pictureKey());
    }

    @Test
    void aNewLayoutGetsANewStillPicture() {
        Object before = this.card.pictureKey();

        this.card.setArea(CardModel.Area.NARROW, InfoCardTextTest.placed(true).animalRoom());

        assertNotSame(before, this.card.pictureKey());
    }

    /** Vanilla lays a fish on its side while its state is not in water. */
    @Test
    void aFishStateIsInWaterAndAnotherAnimalsStateIsNot() {
        LivingEntityRenderState cod = new LivingEntityRenderState();
        LivingEntityRenderState cow = new LivingEntityRenderState();

        LegacyEntityPreview.showAsInWater(cod, true);
        LegacyEntityPreview.showAsInWater(cow, false);

        assertTrue(cod.isInWater);
        assertFalse(cow.isInWater);
    }

    @Test
    void aNewAnimalStartsANewView() {
        this.view.drag(70);
        zoomAtTheMiddle(4);

        this.card.show(null, 1.0);

        assertEquals(PreviewView.MIN_ZOOM, this.view.zoom());
        assertEquals(CardModel.START_DEGREES, this.view.degrees(), TOLERANCE);
    }

    @Test
    void theAnimalTurnsByItselfFromItsShowUntilTheHandHoldsIt() {
        this.card.show(null, 10.0);

        this.card.turn(10.0, false);
        assertEquals(CardModel.START_DEGREES, this.view.degrees(), TOLERANCE);
        this.card.turn(10.5, false);
        double turned = CardModel.START_DEGREES + 0.5 * CardModel.TURN_DEGREES_PER_SECOND;
        assertEquals(turned, this.view.degrees(), TOLERANCE);
        assertNull(this.card.picture(0));

        // It goes on from where the hand let it go, with no jump over the time of the hold.
        this.card.turn(12.0, true);
        this.card.turn(12.0, false);
        assertEquals(turned, this.view.degrees(), TOLERANCE);
    }

    @Test
    void aZoomedCardDrawsAtItsZoomInsideTheModelArea() {
        GuiEntityGroupRenderState plain = group();
        zoomAtTheMiddle(4);
        this.view.pan(12, -5, AREA.left(), AREA.top(), AREA.right(), AREA.bottom());
        GuiEntityGroupRenderState zoomed = group();

        assertEquals(2, this.view.zoom());
        assertEquals(2 * plain.scale(), zoomed.scale(), TOLERANCE);
        assertEquals(plain.bounds(), zoomed.bounds());
        // The name keeps its own row at every zoom.
        assertEquals(
                new ScreenRectangle(
                        AREA.left() + 1, AREA.top() + 16, AREA.width() - 2, AREA.height() - 17),
                zoomed.bounds());
        int middleX = AREA.left() + AREA.width() / 2;
        int middleY = AREA.top() + AREA.height() / 2;
        GuiEntityGroupRenderState.Entry feet = plain.entities().getFirst();
        GuiEntityGroupRenderState.Entry moved = zoomed.entities().getFirst();
        assertEquals(middleX, feet.x(), TOLERANCE);
        assertEquals(middleX + 12, moved.x(), TOLERANCE);
        assertEquals(middleY - 5 + 2 * (feet.y() - middleY), moved.y(), TOLERANCE);
    }

    @Test
    void aStillCardKeepsItsPictureKeyWithReducedMotion() {
        MotionSettings.setSource(new MotionSettings.Fixed(true, ContrastLevel.STANDARD));
        this.card.show(null, 1.0);
        Object still = pictureAt(1.0);
        assertNotNull(still);
        assertSame(still, pictureAt(2.0));

        // A drag, a zoom and a pan each make one new picture, which then stays.
        this.view.drag(5);
        Object dragged = pictureAt(3.0);
        assertNotSame(still, dragged);
        assertSame(dragged, pictureAt(4.0));
        zoomAtTheMiddle(4);
        Object zoomed = pictureAt(5.0);
        assertNotSame(dragged, zoomed);
        this.view.pan(3, 0, AREA.left(), AREA.top(), AREA.right(), AREA.bottom());
        Object panned = pictureAt(6.0);
        assertNotSame(zoomed, panned);
        assertSame(panned, pictureAt(7.0));
    }

    /** With reduced motion: the base file, the skin with no colours, and then nothing new. */
    @Test
    void aStillPictureIsDrawnAgainWhenItsSkinIsReady() {
        CardScene scene = new CardScene();

        GuiEntityGroupRenderState first = scene.frame();
        assertNotNull(first.stillPicture());
        assertEquals("base.png", nameOf(scene.rig.last().texture()));
        GuiEntityGroupRenderState ready = scene.frame();
        assertNotEquals(first.stillPicture(), ready.stillPicture(), "the skin does not show");
        assertEquals(WHOLE_SET, nameOf(scene.rig.last().texture()));

        for (int i = 0; i < 30; i++) {
            GuiEntityGroupRenderState next = scene.frame();
            assertSame(ready.stillPicture(), next.stillPicture());
            assertSame(stateOf(ready), stateOf(next));
        }
        assertEquals(2, scene.rig.extractions.size(), "a still animal is not extracted again");
    }

    /** Each slot for a look with colours is in use, and that of the whole set is ready. */
    @Test
    void theCardOfAnAnimalWithNoEditsWearsItsWholeSetInAFullCache() {
        for (boolean isMoving : List.of(false, true)) {
            CardScene scene = new CardScene();
            MotionSettings.setSource(new MotionSettings.Fixed(!isMoving, ContrastLevel.STANDARD));
            SkinBaker baker = scene.rig.looks.bakes.baker;
            for (int i = 0; i < 140; i++) {
                scene.rig.looks.bakes.frame(() -> {
                    scene.rig.looks.worldAsksFor(1, 128);
                    scene.rig.looks.skinOf(new DrawnSkin(), scene.rex.getDinoData());
                });
            }

            int bakes = baker.bakesMade();
            for (int i = 0; i < 40; i++) {
                scene.rig.looks.bakes.frame(() -> {
                    scene.rig.looks.worldAsksFor(1, 128);
                    scene.draw();
                });
                assertEquals(WHOLE_SET, nameOf(scene.rig.last().texture()), "frame " + i);
            }
            assertEquals(bakes, baker.bakesMade(), "the skin was ready");
            assertEquals(0, baker.evictions());
        }
    }

    /**
     * Edited animals, a new one in each frame, walk past the still card of another one. The cache
     * has room for 4 skins, and one that no animal drew in the last 20 frames gives its slot away.
     */
    @Test
    void aKeptStateStampsItsSlotEachTimeItDraws() {
        CardScene scene = new CardScene();
        scene.paint();
        scene.rig.looks.bakes.baker.sizes(4, 4);
        GuiEntityGroupRenderState ready = scene.ready();
        Identifier skin = scene.rig.last().texture();

        for (int i = 0; i < 200; i++) {
            int look = 1 + i;
            scene.rig.looks.bakes.frame(() -> {
                scene.rig.looks.worldAsksFor(look, 1);
                assertSame(ready.stillPicture(), scene.draw().stillPicture());
            });
        }

        SkinBaker baker = scene.rig.looks.bakes.baker;
        assertTrue(baker.evictions() > 20, "the herd took no slot");
        assertEquals(1, uploadsInto(scene, skin), "the slot of the card had another skin");
        assertEquals(3, scene.rig.extractions.size());
    }

    /** The card is not drawn for a time, as under another page, and its row stays. */
    @Test
    void aCardWhoseSlotWasReusedIsDrawnAgain() {
        CardScene scene = new CardScene();
        scene.paint();
        scene.rig.looks.bakes.baker.sizes(4, 4);
        GuiEntityGroupRenderState ready = scene.ready();
        Identifier skin = scene.rig.last().texture();
        for (int i = 0; i < 100; i++) {
            int look = 1 + i;
            scene.rig.looks.bakes.frame(() -> scene.rig.looks.worldAsksFor(look, 1));
        }
        assertTrue(uploadsInto(scene, skin) > 1, "no other animal took the slot");

        GuiEntityGroupRenderState again = scene.frame();
        assertNotEquals(ready.stillPicture(), again.stillPicture());
        assertNotSame(stateOf(ready), stateOf(again));
        Identifier standIn = scene.rig.last().texture();
        assertEquals("slot_21", nameOf(standIn), "its whole set with no colours");

        // The herd is gone: when a slot is free, the card wears its skin again.
        Object last = again.stillPicture();
        for (int i = 0; i < 40; i++) {
            last = scene.frame().stillPicture();
        }
        assertNotEquals(standIn, scene.rig.last().texture());
        assertTrue(nameOf(scene.rig.last().texture()).startsWith("slot_"));
        assertNotEquals(again.stillPicture(), last);
        assertSame(last, scene.frame().stillPicture());
    }

    /** After a reload the same slot can hold the skin again, with the paint of another pack. */
    @Test
    void aSkinThatCameBackIntoItsSlotIsDrawnAgain() {
        CardScene scene = new CardScene();
        GuiEntityGroupRenderState ready = scene.ready();
        Identifier skin = scene.rig.last().texture();

        scene.rig.looks.bakes.baker.clear();
        DrawnSkin other = new DrawnSkin();
        other.showInScreen(BakeCache.Room.PRIORITY);
        DinoData genome = scene.rex.getDinoData();
        scene.rig.looks.bakes.frame(() -> scene.rig.looks.skinOf(other, genome));

        GuiEntityGroupRenderState again = scene.frame();
        assertEquals(skin, scene.rig.last().texture(), "the skin has its slot again");
        assertNotEquals(ready.stillPicture(), again.stillPicture());
    }

    /** With full motion its clip moves, also while the hand holds it. A held cow stands still. */
    @Test
    void aHeldDinosaurIsDrawnInEachFrameAndAHeldCowOnce() {
        PreviewRig rig = new PreviewRig();
        CardModel moving =
                new CardModel(new LegacyEntityPreview(BakeCache.Room.PRIORITY, rig), this.view);
        moving.show(rowOf(PreviewRig.DINOSAUR), 1.0);
        moving.turn(1.5, true);
        assertNull(moving.picture(0));

        this.card.turn(1.5, true);
        assertNotNull(this.card.picture(0), "an animal that is no dinosaur");
    }

    @Test
    void theClipOfTheCardsDinosaurGoesOnWithTheFrameTime() {
        PreviewRig rig = new PreviewRig();
        CardModel moving =
                new CardModel(new LegacyEntityPreview(BakeCache.Room.PRIORITY, rig), this.view);
        moving.show(rowOf(PreviewRig.DINOSAUR), 10.0);
        Dinosaur rex = rig.made();
        moving.turn(10.25, false);
        moving.frame(rex, AREA.left(), AREA.top(), 0);
        assertEquals(5, rig.last().age(), TOLERANCE);
        moving.turn(11.0, true);
        moving.frame(rex, AREA.left(), AREA.top(), 0);
        assertEquals(20, rig.last().age(), TOLERANCE);
    }

    /**
     * The animals of the scene are 3 blocks high in a room of 40 px. With a female of 3.3 blocks
     * both sexes get the scale that she needs, so she stands a tenth taller than the male.
     */
    @Test
    void theCardDrawsBothSexesAtTheScaleOfTheLargerOne() {
        assertEquals(40 / 3.0, new CardScene().frame().scale(), TOLERANCE, "sexes of one size");

        CardScene scene = new CardScene(true);
        assertEquals(Gender.FEMALE, scene.card.sex());
        assertEquals(40 / 3.3, scene.frame().scale(), TOLERANCE);
        assertEquals(1.65, scene.rex.scaleFactor(), TOLERANCE);

        scene.card.swapSex();
        assertEquals(40 / 3.3, scene.frame().scale(), TOLERANCE);
        assertEquals(1.5, scene.rex.scaleFactor(), TOLERANCE);

        // The next row starts with the male, and still leaves room for the female.
        scene.card.show(rowOf(PreviewRig.DINOSAUR), 2);
        assertEquals(Gender.MALE, scene.rig.made().getDinoData().gender());
        assertEquals(40 / 3.3, scene.frame().scale(), TOLERANCE);
    }

    /** The room above the ring is 40 px high. The highest point of the clip takes all of it. */
    @Test
    void theCardLeavesTheRoomOfTheMainIdle() {
        CardScene scene = new CardScene();
        scene.rig.startAs(() -> LegacyEntityPreviewTest.genomeOf(PreviewRig.RAISED));

        scene.card.show(rowOf(PreviewRig.DINOSAUR), 2);

        assertEquals(40 / (1.5 * 3.585), scene.frame().scale(), TOLERANCE);
    }

    /**
     * The tail of the male Tyrannosaurus reaches 6.745 blocks at scale 1. In the Inspect view it
     * gets all of the picture, 332 px wide. On the small card the height gives the scale.
     */
    @Test
    void theCardLeavesTheRoomOfTheMovingTail() {
        CardScene scene = new CardScene();
        scene.rig.startAs(() -> LegacyEntityPreviewTest.genomeOf(PreviewRig.LONG_TAIL));
        scene.card.show(rowOf(PreviewRig.DINOSAUR), 2);
        assertEquals(40 / (1.5 * 4.195), scene.frame().scale(), TOLERANCE);

        scene.card.setArea(
                CardModel.Area.WIDE_INSPECT, InfoCard.animalRoom(AREA, AREA.top() + 2, true));
        assertEquals(332 / (1.5 * 2 * 6.745), scene.frame().scale(), TOLERANCE);
    }

    /** A card with a dinosaur and with reduced motion, so that it has a still picture. */
    private static final class CardScene {
        private final PreviewRig rig = new PreviewRig();
        private final CardModel card =
                new CardModel(
                        new LegacyEntityPreview(BakeCache.Room.PRIORITY, this.rig),
                        new PreviewView());
        private final Dinosaur rex;
        private double now = 1;

        private CardScene() {
            this(false);
        }

        private CardScene(boolean largerFemales) {
            if (largerFemales) {
                this.rig.sendLargerFemales();
            }
            MotionSettings.setSource(new MotionSettings.Fixed(true, ContrastLevel.STANDARD));
            this.card.show(rowOf(PreviewRig.DINOSAUR), this.now);
            this.rex = this.rig.made();
        }

        /** Gives its animal a colour that is not in the whole set of its species. */
        private void paint() {
            this.rex.setDinoData(
                    this.rex
                            .getDinoData()
                            .withLayerColours(
                                    Map.of(VariantLayer.ownSet("base"), LayerColour.of(0x3366CC))));
        }

        /** Draws the card while a frame is prepared. */
        private GuiEntityGroupRenderState draw() {
            this.now += 1.0 / 60.0;
            this.card.turn(this.now, false);
            return this.card.frame(this.rex, AREA.left(), AREA.top(), 0);
        }

        /** A frame with nothing but the card; the skin that it asked for bakes after it. */
        private GuiEntityGroupRenderState frame() {
            List<GuiEntityGroupRenderState> drawn = new ArrayList<>();
            this.rig.looks.bakes.frame(() -> drawn.add(draw()));
            return drawn.getFirst();
        }

        /** Draws the card until it wears its own skin, for a coloured one after its whole set. */
        private GuiEntityGroupRenderState ready() {
            frame();
            frame();
            return frame();
        }
    }

    private static SpeciesRow rowOf(EntityType<?> species) {
        return new SpeciesRow("row", new DriveData.Entry(species, null, 10_000));
    }

    private static EntityRenderState stateOf(GuiEntityGroupRenderState group) {
        return group.entities().getFirst().renderState();
    }

    private static String nameOf(Identifier texture) {
        return texture.getPath().substring(texture.getPath().lastIndexOf('/') + 1);
    }

    private static long uploadsInto(CardScene scene, Identifier slot) {
        return scene.rig.looks.bakes.uploads.stream()
                .filter(upload -> upload.texture().equals(slot))
                .count();
    }

    @Test
    void aNewSexMakesANewPicture() {
        Object before = this.card.pictureKey();

        this.card.swapSex();

        assertNotSame(before, this.card.pictureKey());
    }

    @Test
    void aClickOnTheSexButtonSwapsTheSexAndTheDriveGenomeDoesNotChange() {
        InfoCard.SexButton button = new InfoCard.SexButton(this.card);
        DinoData genome = new DinoData();
        assertEquals(genome.gender(), this.card.sex(), "the card starts on the look of today");
        List<DinoData> given = new ArrayList<>();

        this.card.followSex(genome, given::add);
        button.onPress(null);
        button.onPress(null);
        button.onPress(null);

        // The stand-in for the dinosaur gets each sex; the genome that it came with stays.
        assertEquals(
                List.of(Gender.FEMALE, Gender.MALE, Gender.FEMALE, Gender.MALE),
                given.stream().map(DinoData::gender).toList());
        assertFalse(genome.isGenderRolled());

        // A new row keeps the choice, and the last animal gets no more genomes.
        this.card.show(null, 1.0);
        assertEquals(Gender.MALE, this.card.sex());
        button.onPress(null);
        assertEquals(Gender.FEMALE, this.card.sex());
        assertEquals(4, given.size());
    }

    @Test
    void theHoverTextOfTheSexButtonNamesTheShownSex() {
        InfoCard info = InfoCardTextTest.placed(false);
        InfoCard.SexButton button = (InfoCard.SexButton) info.widgets().get(1);
        assertNull(info.tooltip(button.getX() + 1, button.getY() + 1), "no animal, no button");
        button.visible = true;
        button.active = true;

        assertEquals("gui.projectnublar.sequencer.edit.gender.female", hoverKey(info, button));
        button.onPress(null);
        assertEquals("gui.projectnublar.sequencer.edit.gender.male", hoverKey(info, button));
        button.onPress(null);
        assertEquals("gui.projectnublar.sequencer.edit.gender.female", hoverKey(info, button));
    }

    /** Returns the language key of the card's hover text with the pointer on the button. */
    private static String hoverKey(InfoCard info, InfoCard.SexButton button) {
        Component text = info.tooltip(button.getX() + 1, button.getY() + 1);
        assertNotNull(text);
        return ((TranslatableContents) text.getContents()).getKey();
    }

    @Test
    void anAnimalWhoseSexesLookTheSameHasNoSexButton() {
        Palette.Median brown = new Palette.Median(40, 30);
        Palette.Median green = new Palette.Median(60, 30);

        assertFalse(CardModel.sexesLookDifferent(null), "a vanilla animal");
        assertFalse(CardModel.sexesLookDifferent(species(layer("base", null, brown))));
        // The Dilophosaurus: an entry for each sex, with the same colours.
        assertFalse(
                CardModel.sexesLookDifferent(
                        species(
                                layer("base", Gender.MALE, brown),
                                layer("base", Gender.FEMALE, brown))));
        assertTrue(
                CardModel.sexesLookDifferent(
                        species(
                                layer("base", Gender.MALE, brown),
                                layer("base", Gender.FEMALE, green))));
        // The Tyrannosaurus: the males have one more layer.
        assertTrue(
                CardModel.sexesLookDifferent(
                        species(layer("base", null, brown), layer("feet", Gender.MALE, green))));
    }

    private static SpeciesProjection species(SpeciesProjection.LayerMedian... layers) {
        return new SpeciesProjection(
                Constants.modLoc("tyrannosaurus_rex"), 4F, "cretaceous", List.of(layers));
    }

    private static SpeciesProjection.LayerMedian layer(
            String name, @Nullable Gender sex, Palette.Median median) {
        return new SpeciesProjection.LayerMedian(VariantLayer.ownSet(name), sex, median);
    }

    private GuiEntityGroupRenderState group() {
        this.card.setArea(CardModel.Area.WIDE, InfoCard.animalRoom(AREA, AREA.top() + 2, false));
        return this.card.group(new EntityRenderState(), AREA.left(), AREA.top(), 0, null);
    }

    private @Nullable Object pictureAt(double seconds) {
        this.card.turn(seconds, false);
        return this.card.picture(0);
    }

    private void zoomAtTheMiddle(int steps) {
        this.view.zoomAt(
                steps,
                PreviewView.middle(AREA.left(), AREA.right()),
                PreviewView.middle(AREA.top(), AREA.bottom()),
                AREA.left(),
                AREA.top(),
                AREA.right(),
                AREA.bottom());
    }
}
