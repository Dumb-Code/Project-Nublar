package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.util.List;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.EggVisual.EggLook;
import org.junit.jupiter.api.Test;

/** The look uses only vanilla model data. The Incubator wobble needs no saved clock. */
class EggVisualTest {
    private static final int MIN = 600;
    private static final int MAX = 1800;
    private static final int WINDOW = 1200;
    private static final float DEGREES = 4F;

    @Test
    void theModelDataNamesTheStageStampBrokenAndTint() {
        EggLook look = new EggLook(EggModels.ROUND, 0xDDE8D0, true, 2, false);
        assertEquals(Constants.modLoc("egg/round"), EggVisual.itemModel(look));
        var data = EggVisual.modelData(look);
        assertEquals(List.of(2F), data.floats());
        assertEquals(List.of(true, false), data.flags());
        assertEquals(List.of(), data.strings());
        assertEquals(List.of(0xDDE8D0), data.colors());
        EggLook broken = new EggLook(EggModels.NORMAL, 0xFFFFFF, false, 0, true);
        assertEquals(List.of(false, true), EggVisual.modelData(broken).flags());
    }

    @Test
    void twoWobbleStartsAreThirtyToNinetySecondsApart() {
        int previous = start(19, 0);
        for (int window = 1; window <= 100; window++) {
            int next = start(19, window);
            int gap = next - previous;
            assertTrue(gap >= MIN && gap <= MAX, "gap " + gap);
            assertEquals(DEGREES, wobble(19, next + 5), 1e-5F);
            assertEquals(-DEGREES, wobble(19, next + 15), 1e-5F);
            assertEquals(0F, wobble(19, next + 20));
            previous = next;
        }
    }

    private static float wobble(long seed, int tick) {
        return EggVisual.wobbleDegrees(seed, tick, 0F, MIN, MAX, DEGREES);
    }

    private static int start(long seed, int window) {
        int first = window * WINDOW;
        for (int tick = first; tick <= first + (MAX - MIN) / 2; tick++) {
            if (EggVisual.wobbleDegrees(seed, tick, 0.5F, MIN, MAX, DEGREES) > 0) {
                return tick;
            }
        }
        return fail("No wobble in window " + window);
    }

    @Test
    void theOffsetsDifferBetweenSeedsAndBetweenWindows() {
        int first = start(19, 0);
        assertNotEquals(first, start(20, 0));
        assertNotEquals(first, start(19, 1) - WINDOW);
        assertEquals(first, start(19, 0));
    }

    @Test
    void equalAndReversedIntervalsWork() {
        assertEquals(DEGREES, EggVisual.wobbleDegrees(19, MIN + 5, 0F, MIN, MIN, DEGREES), 1e-5F);
        for (int tick = 0; tick < 3 * WINDOW; tick++) {
            assertEquals(
                    wobble(19, tick), EggVisual.wobbleDegrees(19, tick, 0F, MAX, MIN, DEGREES));
        }
    }

    @Test
    void theWobbleNeverPassesItsDegrees() {
        for (int tick = 0; tick < 4 * WINDOW; tick++) {
            float angle = EggVisual.wobbleDegrees(37, tick, 0.5F, MIN, MAX, 2.5F);
            assertTrue(Math.abs(angle) <= 2.5F);
        }
    }
}
