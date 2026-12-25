package net.dumbcode.projectnublar.entity.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.TurnEasing;
import net.minecraft.util.Mth;
import org.junit.jupiter.api.Test;

class DinoBodyRotationControlTest {
    private static final double TOP_TURN = 10;

    /** Vanilla wants no other body yaw here: the animal stands, and it looks to its front. */
    @Test
    void theBodyOfAStandingAnimalTurnsWithItsYaw() {
        float body = 0;
        float yaw = 0;
        float rate = 0;
        boolean follows = false;
        for (int tick = 1; tick <= 40; tick++) {
            float lastYaw = yaw;
            rate = TurnEasing.yawStep(170 - yaw, rate, TOP_TURN);
            yaw += rate;
            follows = DinoBodyRotationControl.followsYaw(follows, Math.abs(rate), gap(body, yaw));
            float wanted =
                    follows ? DinoBodyRotationControl.wantedYaw(body, body, yaw, lastYaw) : body;
            body += TurnEasing.bodyStep(Mth.wrapDegrees(wanted - body), TOP_TURN);
            assertTrue(gap(body, yaw) <= 25, "tick " + tick + ": " + body + " at yaw " + yaw);
        }
        assertEquals(170, body, 0.1);
        assertFalse(follows, "the look may turn the body again");
    }

    /** A look turns the body away from the yaw, which stays. */
    @Test
    void withNoTurnOfTheYawTheBodyDoesNotFollowIt() {
        assertFalse(DinoBodyRotationControl.followsYaw(false, 0, 60));
        assertTrue(DinoBodyRotationControl.followsYaw(true, 0, 60), "it still catches up");
    }

    /** The server sends a yaw in steps of 1.41 degrees, and a client takes 3 ticks for one. */
    @Test
    void theRoundedYawOfAClientIsNoTurn() {
        assertFalse(DinoBodyRotationControl.followsYaw(false, 1.41F / 3, 60));
        assertTrue(DinoBodyRotationControl.followsYaw(false, 0.5F, 60));
    }

    @Test
    void theBodyWaitsForAYawThatComesBackToIt() {
        assertEquals(75, DinoBodyRotationControl.wantedYaw(75, 75, 25, 0), "it comes back");
        assertEquals(77, DinoBodyRotationControl.wantedYaw(75, 75, 77, 75), "it goes on");
        assertEquals(25, DinoBodyRotationControl.wantedYaw(75, 25, 25, 0), "the animal moves");
    }

    private static float gap(float body, float yaw) {
        return Mth.degreesDifferenceAbs(body, yaw);
    }
}
