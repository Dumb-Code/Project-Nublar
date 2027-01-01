package net.dumbcode.projectnublar.entity.dinosaur.ai.task;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.entity.dinosaur.ai.task.Rest.Rules;
import net.dumbcode.projectnublar.entity.dinosaur.ai.task.Rest.StillTicks;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** When an animal is down, when it rests and for how long, and when it has stopped for that. */
class RestTest {
    private static final Vec3 HERE = new Vec3(10.5, 64, -3.5);
    private static final float MAX = 100;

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
        assertTrue(Rules.sleepsNow(true, true, false), "on dry ground");
        assertFalse(
                Rules.sleepsNow(false, true, false),
                "out of its window it lies down only when it is tired");
    }

    @Test
    void theWindowStartsNoSleepInWaterOrBeforeTheFirstSearchForFood() {
        assertFalse(Rules.sleepsNow(true, false, false), "in water or in the air");
        assertFalse(Rules.sleepsNow(true, true, true), "it has not looked for a carcass yet");
    }

    @Test
    void anUrgentNeedKeepsAnAnimalUpUnlessItIsWornOut() {
        assertTrue(Rules.isRestTime(false, false, true), "tired or in its window, no urgent need");
        assertFalse(Rules.isRestTime(false, false, false), "nothing makes it rest");
        assertFalse(Rules.isRestTime(false, true, true), "it stays awake to eat or drink");
        assertTrue(Rules.isRestTime(true, true, false), "worn out");
    }

    @Test
    void itHasStoppedAfterThreeTicksOfGameTimeWithNoMove() {
        StillTicks everyTick = new StillTicks();
        assertFalse(everyTick.hasStopped(100, HERE, true), "the first tick");
        assertFalse(everyTick.hasStopped(101, HERE, true), "the second");
        assertTrue(everyTick.hasStopped(102, HERE, true), "the third");
        assertTrue(everyTick.hasStopped(103, HERE, true), "it still stands");

        // The same three ticks, of which the brain sees only each second one.
        StillTicks everySecondTick = new StillTicks();
        assertFalse(everySecondTick.hasStopped(100, HERE, true), "the first tick");
        assertTrue(everySecondTick.hasStopped(102, HERE, true), "the third");
    }

    @Test
    void aMoveBeginsTheCountAgain() {
        StillTicks ticks = new StillTicks();
        ticks.hasStopped(100, HERE, true);
        ticks.hasStopped(101, HERE, true);
        assertFalse(ticks.hasStopped(102, HERE, false), "it moves");
        assertFalse(ticks.hasStopped(103, HERE, true));
        assertFalse(ticks.hasStopped(104, HERE, true));
        assertTrue(ticks.hasStopped(105, HERE, true));
    }

    @Test
    void aMoveThatTheBrainDidNotSeeBeginsTheCountAgainToo() {
        StillTicks ticks = new StillTicks();
        ticks.hasStopped(100, HERE, true);
        // It went on a little between two ticks of its brain, and stands again.
        Vec3 there = HERE.add(0.1, 0, 0);
        assertFalse(ticks.hasStopped(104, there, true));
        assertFalse(ticks.hasStopped(105, there, true));
        assertTrue(ticks.hasStopped(106, there, true));
    }

    @Test
    void aCutRestLeavesTheAnimalTired() {
        assertFalse(Rules.endsTiredness(isTired(30)), "cut long before the line");
        assertFalse(Rules.endsTiredness(isTired(39.9F)), "cut right below the line");
        assertTrue(Rules.endsTiredness(isTired(40)), "at the line");
        assertTrue(Rules.endsTiredness(isTired(MAX)), "at the end of a whole rest");
    }

    @Test
    void aRestOfAnUrgentAnimalEndsAtTheLineAndNotBefore() {
        assertTrue(Rules.isRestTime(isTired(39.9F), true, true), "39.9 %");
        assertFalse(Rules.isRestTime(isTired(40), true, true), "40 %");
        // The last argument: the memory that it is tired is still there.
        assertFalse(Rules.isRestTime(isTired(45), true, true), "45 %, with the memory");
    }

    @Test
    void aRestOfAnAnimalThatIsNotUrgentEndsAtFullStaminaAsBefore() {
        for (float stamina : new float[] {39.9F, 40, 99.9F}) {
            assertTrue(Rules.isRestTime(isTired(stamina), false, true), "the gate at " + stamina);
            assertFalse(Rules.isRested(false, stamina, MAX), "the rest at " + stamina);
        }
        assertTrue(Rules.isRested(false, MAX, MAX), "full");
        assertFalse(Rules.isRested(true, MAX, MAX), "in its sleep window it sleeps on");
    }

    /** Whether an animal with so many points of its 100 is below the line of 40 %. */
    private static boolean isTired(float stamina) {
        return DinoNeedsUtils.isTired(stamina, MAX, 0.40);
    }
}
