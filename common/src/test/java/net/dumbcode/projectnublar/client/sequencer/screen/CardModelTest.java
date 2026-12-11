package net.dumbcode.projectnublar.client.sequencer.screen;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * The card's animal is drawn once while it stands still, and again in each frame while it moves
 * (F1.4b Task 16): only a still picture has a key that lets the picture renderer show its last
 * texture again, and a new animal or a new layout gets a new key, so an old texture never shows.
 */
class CardModelTest {
    private static final Object ANIMAL = new Object();

    @Test
    void anAnimalThatNeitherTurnsNorSlidesHasItsStillPicture() {
        assertSame(ANIMAL, CardModel.stillPicture(ANIMAL, 0.0, 0.0F));
    }

    @Test
    void aTurningAnimalIsDrawnAgainInEachFrame() {
        assertNull(CardModel.stillPicture(ANIMAL, 0.1, 0.0F));
    }

    @Test
    void aSlidingAnimalIsDrawnAgainInEachFrame() {
        assertNull(CardModel.stillPicture(ANIMAL, 0.0, 1.5F));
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
        CardModel card = new CardModel(new LegacyEntityPreview());
        Object before = card.pictureKey();

        card.show(null, 1.0);

        assertNotSame(before, card.pictureKey());
    }

    @Test
    void aNewLayoutGetsANewStillPicture() {
        CardModel card = new CardModel(new LegacyEntityPreview());
        Object before = card.pictureKey();

        card.setArea(CardModel.Area.NARROW);

        assertNotSame(before, card.pictureKey());
    }
}
