package net.dumbcode.projectnublar.entity.dinosaur;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Which moves of a body are its own walk: only those take no step up onto a fence (F2.2). */
class BodyFitTest {
    @Test
    void aBodyWithForwardInputWalksAlsoWhenItGetsFaster() {
        assertTrue(BodyFit.isOwnWalk(true, 0.09, 0.07));
    }

    @Test
    void aBodyThatGlidesAfterItsLastStepStillWalks() {
        assertTrue(BodyFit.isOwnWalk(false, 0.04, 0.07));
    }

    @Test
    void aBodyThatGetsFasterWithNoInputIsPushed() {
        assertFalse(BodyFit.isOwnWalk(false, 0.12, 0.07));
    }

    @Test
    void aBodyAtRestThatIsPushedDoesNotWalk() {
        assertFalse(BodyFit.isOwnWalk(false, 0.05, 0));
    }

    @Test
    void aBodyThatACurrentPullsEvenlyDoesNotWalk() {
        assertFalse(BodyFit.isOwnWalk(false, 0.07, 0.07));
    }
}
