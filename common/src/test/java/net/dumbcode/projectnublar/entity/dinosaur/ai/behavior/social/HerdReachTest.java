package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** How high a herd gets up with its young (A9). */
class HerdReachTest {
    /** An adult Brachiosaurus steps 2.5 blocks high and jumps nowhere. */
    private static final HerdReach ADULT = HerdReach.of(2.5, 0);

    /** Its young up to growth 0.45. */
    private static final HerdReach YOUNG = HerdReach.of(1, 0);

    @Test
    void theYoungHoldsTheStepOfItsHerdDown() {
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

    @Test
    void aJourneyWithNoLookYetHasNoStepLimitAndNoJump() {
        JourneyState journey = new JourneyState();
        assertEquals(0, journey.jumpLimit());
        assertEquals(Double.POSITIVE_INFINITY, journey.climbLimit());
        journey.setReach(HerdReach.of(1, 1.6).and(ADULT));
        assertEquals(0, journey.jumpLimit());
        assertEquals(1.6, journey.climbLimit());
    }
}
