package net.dumbcode.projectnublar.entity.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** How high two animals both get up (A9). */
class HerdReachTest {
    /** An adult Brachiosaurus steps 2.5 blocks high and jumps nowhere. */
    private static final HerdReach ADULT = HerdReach.of(2.5, 0);

    /** Its young up to growth 0.45. */
    private static final HerdReach YOUNG = HerdReach.of(1, 0);

    @Test
    void aYoungHoldsTheStepOfItsParentDown() {
        assertEquals(1, HerdReach.ANY.and(ADULT).and(YOUNG).climbRise());
        assertEquals(1, HerdReach.ANY.and(YOUNG).and(ADULT).climbRise());
        assertEquals(2.5, HerdReach.ANY.and(ADULT).and(ADULT).climbRise(), "with no young");
    }

    @Test
    void anAnimalThatJumpsHigherThanItStepsClimbsByAJump() {
        HerdReach jumper = HerdReach.of(1, 1.6);
        assertEquals(1.6, jumper.climbRise());
        assertEquals(1.6, jumper.jumpRise());
        assertEquals(1.6, ADULT.and(jumper).climbRise());
        assertEquals(0, ADULT.and(jumper).jumpRise(), "one of the two does not jump");
    }
}
