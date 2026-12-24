package net.dumbcode.projectnublar.client.sequencer.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.Palette;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.client.screen.GuiEntityGroupRenderState;
import net.dumbcode.projectnublar.gui.motion.ContrastLevel;
import net.dumbcode.projectnublar.gui.motion.MotionSettings;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The card's animal is drawn once while it stands still, and again in each frame while it moves
 * (F1.4b Task 16): only a still picture has a key that lets the picture renderer show its last
 * texture again, and a new animal, layout, view or sex gets a new key, so an old texture never
 * shows. The animal follows the player's hand and the sex button (F1.4d, D911).
 */
class CardModelTest {
    private static final double TOLERANCE = 1.0e-3;
    private static final Object ANIMAL = new Object();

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
