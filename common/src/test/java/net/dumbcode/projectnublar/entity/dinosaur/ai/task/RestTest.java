package net.dumbcode.projectnublar.entity.dinosaur.ai.task;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.entity.dinosaur.ai.task.Rest.Rules;
import org.junit.jupiter.api.Test;

/** When an animal is down, and when its sleep window makes it lie down. */
class RestTest {
    @Test
    void anAnimalIsDownWhileItSitsRestsOrGetsUp() {
        assertFalse(Rules.isDown(false, false, false, false, false));
        assertTrue(Rules.isDown(true, false, false, false, false), "sitting down");
        assertTrue(Rules.isDown(false, true, false, false, false), "resting");
        assertTrue(Rules.isDown(false, false, true, false, false), "getting up");
        assertTrue(
                Rules.isDown(false, false, false, true, false),
                "the resting memory, before the sit state shows");
        assertTrue(
                Rules.isDown(false, false, false, false, true),
                "the getting-up memory, in the tick between the rest and the get-up");
    }

    @Test
    void anAnimalLiesDownWhenItsSleepWindowStarts() {
        assertTrue(Rules.sleepsNow(true, false, true, false), "on dry ground, fed and watered");
        assertFalse(
                Rules.sleepsNow(false, false, true, false),
                "out of its window it lies down only when it is tired");
    }

    @Test
    void theWindowStartsNoSleepWhileItGetsUpIsInWaterOrStarves() {
        assertFalse(Rules.sleepsNow(true, true, true, false), "it gets up from a rest");
        assertFalse(Rules.sleepsNow(true, false, false, false), "in water or in the air");
        assertFalse(Rules.sleepsNow(true, false, true, true), "it stays awake to eat or drink");
    }
}
