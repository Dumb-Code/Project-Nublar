package net.dumbcode.projectnublar.entity.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class TurnIntentTest {
    /** Yaw 0 looks to the south and 90 to the west, which is to the right of the south. */
    @Test
    void aYawThatGrowsIsATurnToTheRight() {
        assertEquals(TurnIntent.RIGHT, TurnIntent.ofYawChange(4F));
        assertEquals(TurnIntent.LEFT, TurnIntent.ofYawChange(-4F));
        assertEquals(TurnIntent.NONE, TurnIntent.ofYawChange(0F));
    }

    @Test
    void theTwoFlagsGiveTheIntentBack() {
        assertEquals(TurnIntent.LEFT, TurnIntent.ofFlags(true, false));
        assertEquals(TurnIntent.RIGHT, TurnIntent.ofFlags(false, true));
        assertEquals(TurnIntent.NONE, TurnIntent.ofFlags(false, false));
    }
}
