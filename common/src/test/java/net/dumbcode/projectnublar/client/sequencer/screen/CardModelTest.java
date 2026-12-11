package net.dumbcode.projectnublar.client.sequencer.screen;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.Test;

/**
 * The card's animal is drawn once while it stands still, and again in each frame while it moves
 * (F1.4b Task 16): only a still picture has a key that lets the picture renderer show its last
 * texture again.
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
}
