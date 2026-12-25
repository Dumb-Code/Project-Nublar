package net.dumbcode.projectnublar.entity.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.entity.dinosaur.DinoBodyRotationControl.Turn;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.TurnEasing;
import net.minecraft.util.Mth;
import org.junit.jupiter.api.Test;

/**
 * The body follows the turns of the yaw, and after a gap in the client ticks the turn catches up
 * with the head from the server.
 */
class DinoBodyRotationControlTest {
    private static final double TOP_TURN = 10;
    private static final float EPSILON = 0.0001F;
    private static final double ADULT = 10;
    private static final int HEAD_LIMIT = 2;

    @Test
    void aHeadPacketThatFinishedDuringShortTicksStillTurnsTheBody() {
        Turn turn = standingAtZero(true, 100);

        // The head took all three steps while the body missed 40 ticks.
        turn.readHead(-180, -180, 0);
        turn.beginTick(42, 100, true);
        turn.finishTick(0, -178, -180, ADULT, HEAD_LIMIT);
        assertEquals(1, turn.recoveriesStarted);
        assertEquals(-15, turn.body, EPSILON);
        assertEquals(-180, turn.head, EPSILON);

        // The packet target stays after the steps, even if the head has been turned back.
        turn.readHead(-17, -180, 0);
        turn.beginTick(43, 101, true);
        turn.finishTick(turn.body, -15, -17, ADULT, HEAD_LIMIT);
        assertEquals(-30, turn.body, EPSILON);
        assertEquals(-180, turn.head, EPSILON);

        // Once a packet is known, a change to zero takes precedence over a clamped head too.
        turn.readHead(-28, 0, 0);
        turn.beginTick(84, 142, true);
        turn.finishTick(turn.body, -30, -28, ADULT, HEAD_LIMIT);
        assertEquals(-20, turn.body, EPSILON);
        assertEquals(0, turn.head, EPSILON);
    }

    @Test
    void aGameTimeJumpBetweenConsecutiveAnimalTicksDoesNotStartRecovery() {
        Turn turn = standingAtZero(true, 100);
        turn.readHead(-60, -180, 2);
        turn.beginTick(2, 102, true);
        turn.finishTick(0, -58, -60, ADULT, HEAD_LIMIT);
        assertEquals(102, turn.lastTickTime);
        assertEquals(0, turn.recoveriesStarted);
        assertEquals(-15, turn.body, EPSILON);
        assertEquals(-17, turn.head, EPSILON);
    }

    @Test
    void shortTicksFromSpawnKeepTheSpawnAngleUntilAHeadPacketArrives() {
        Turn turn = new Turn(0);
        turn.readHead(90, 0, 0);
        turn.beginTick(41, 200, true);
        turn.finishTick(90, 90, 90, ADULT, HEAD_LIMIT);
        assertEquals(90, turn.body, EPSILON);
        assertEquals(90, turn.head, EPSILON);

        // Zero is also a real packet direction. Its three steps finished in the next gap.
        turn.readHead(0, 0, 0);
        turn.beginTick(82, 241, true);
        turn.finishTick(90, 2, 0, ADULT, HEAD_LIMIT);
        assertEquals(75, turn.body, EPSILON);
        assertEquals(0, turn.head, EPSILON);

        // Another animal got its first packet before the control ran even once.
        Turn hidden = new Turn(0);
        hidden.readHead(-90, -90, 0);
        hidden.beginTick(41, 200, true);
        hidden.finishTick(90, -88, -90, ADULT, HEAD_LIMIT);
        assertEquals(1, hidden.recoveriesStarted);
        assertEquals(75, hidden.body, EPSILON);
        assertEquals(-90, hidden.head, EPSILON);
    }

    @Test
    void anAnimalWhoseTicksWereLeftOutFacesItsRealDirectionWithin20Ticks() {
        Turn turn = standingAtZero(true, 100);

        // No body ticks from 101 through 140. The packet came just before the control ran.
        turn.readHead(-60, -180, 2);
        turn.beginTick(42, 141, true);
        turn.finishTick(0, -58, -60, ADULT, HEAD_LIMIT);
        assertEquals(-15, turn.body, EPSILON);
        assertEquals(-180, turn.head, EPSILON);
        assertEquals(141, turn.lastTickTime);
        assertEquals(1, turn.recoveriesStarted);

        // The animal stands. Vanilla waits ten ticks after the last large head turn.
        turn.readHead(-180, -180, 1);
        turn.beginTick(43, 142, true);
        turn.finishTick(turn.body, -178, -180, ADULT, HEAD_LIMIT);
        for (int tick = 3; tick <= 12; tick++) {
            turn.readHead(-180, -180, 0);
            turn.beginTick(41 + tick, 140 + tick, true);
            turn.finishTick(turn.body, turn.body, -180, ADULT, HEAD_LIMIT);
            assertEquals(-180, turn.head, EPSILON);
        }

        // Vanilla then closes the head limit by 0.2 degrees per tick.
        float[] vanilla = {-178.2F, -178.4F, -178.6F, -178.8F, -179, -179.2F, -179.4F, -179.6F};
        for (int tick = 13; tick <= 20; tick++) {
            turn.readHead(-180, -180, 0);
            turn.beginTick(41 + tick, 140 + tick, true);
            turn.finishTick(turn.body, vanilla[tick - 13], -180, ADULT, HEAD_LIMIT);
            if (tick == 17) {
                assertEquals(-178.24417F, turn.body, EPSILON);
            }
            if (tick == 18) {
                assertEquals(-179.2F, turn.body, EPSILON, "vanilla takes over within two degrees");
            }
        }
        assertEquals(-180, turn.body, 2);
        assertEquals(-180, turn.head, EPSILON);
        assertEquals(160, turn.lastTickTime);
        assertEquals(1, turn.recoveriesStarted);
    }

    @Test
    void aNewPacketInARecoveryGivesTheNewDirection() {
        Turn turn = standingAtZero(true, 0);
        turn.readHead(-60, -180, 2);
        turn.beginTick(3, 2, true);
        turn.finishTick(0, -58, -60, ADULT, HEAD_LIMIT);
        turn.readHead(-180, -180, 1);
        turn.beginTick(4, 3, true);
        turn.finishTick(turn.body, -178, -180, ADULT, HEAD_LIMIT);
        turn.readHead(-180, -180, 0);
        turn.beginTick(5, 4, true);
        turn.finishTick(turn.body, turn.body, -180, ADULT, HEAD_LIMIT);
        assertEquals(-45, turn.body, EPSILON);

        // A new target must not restart the 20 ticks.
        for (int tick = 4; tick <= 20; tick++) {
            boolean right = tick % 2 == 0;
            turn.readHead(-60, right ? 90 : -90, 2);
            turn.beginTick(tick + 2, tick + 1, true);
            turn.finishTick(turn.body, turn.body, -60, ADULT, HEAD_LIMIT);
            assertEquals(right ? -30 : -45, turn.body, EPSILON, "body at tick " + tick);
            assertEquals(right ? 90 : -90, turn.head, EPSILON, "head at tick " + tick);
        }
        turn.readHead(90, 90, 1);
        turn.beginTick(23, 22, true);
        turn.finishTick(turn.body, -30, 90, ADULT, HEAD_LIMIT);
        assertEquals(-30, turn.body, EPSILON);
        assertEquals(-28, turn.head, EPSILON);
        assertEquals(1, turn.recoveriesStarted);

        // A second gap can follow the final, clamped step with no further packet.
        turn.readHead(90, 90, 0);
        turn.beginTick(24, 23, true);
        turn.finishTick(turn.body, -30, 90, ADULT, HEAD_LIMIT);
        assertEquals(-28, turn.head, EPSILON);
        turn.readHead(-28, 90, 0);
        turn.beginTick(26, 25, true);
        turn.finishTick(turn.body, -30, -28, ADULT, HEAD_LIMIT);
        assertEquals(-15, turn.body, EPSILON);
        assertEquals(90, turn.head, EPSILON);
        assertEquals(2, turn.recoveriesStarted);
    }

    @Test
    void aPacketThatComesWhileTheHeadStillMovesReplacesTheDirection() {
        Turn turn = standingAtZero(true, 10);
        double hatchling = 20;
        turn.readHead(30, 90, 2);
        turn.beginTick(42, 51, true);
        turn.finishTick(0, 28, 30, hatchling, HEAD_LIMIT);
        assertEquals(30, turn.body, EPSILON);
        assertEquals(90, turn.head, EPSILON);

        // The head is at 30 degrees again, this time on the way from 90 to -90.
        turn.readHead(30, -90, 2);
        turn.beginTick(43, 52, true);
        turn.finishTick(turn.body, 30, 30, hatchling, HEAD_LIMIT);
        assertEquals(0, turn.body, EPSILON);
        assertEquals(-90, turn.head, EPSILON);
        assertEquals(1, turn.recoveriesStarted);
    }

    @Test
    void anAnimalWithAllItsTicksTurnsAsToday() {
        // While moving, vanilla takes the yaw for the body and keeps the head within two degrees.
        float[][] expectedBodyAndHead = {
            {-15, -17},
            {-30, -32},
            {-45, -47},
            {-60, -62},
            {-75, -77},
            {-90, -92},
            {-105, -107},
            {-120, -122},
            {-135, -137},
            {-150, -152},
            {-160, -162},
            {-166.66667F, -168.66667F},
            {-171.11111F, -173.11111F},
            {-174.07408F, -176.07408F},
            {-176.04939F, -178},
            {-177.36626F, -178},
            {-178.24417F, -178},
            {-178.82945F, -178},
            {-179.21964F, -178},
            {-180, -178}
        };
        // One packet. The clamp on each tick changes the start of the next head step.
        float[] headSteps = {-60, -98.5F, -180};
        Turn turn = standingAtZero(true, 0);
        for (int tick = 1; tick <= 20; tick++) {
            float head = tick <= 3 ? headSteps[tick - 1] : turn.head;
            turn.readHead(head, -180, Math.max(0, 3 - tick));
            turn.beginTick(tick + 1, tick, true);
            turn.finishTick(turn.body, -180, tick == 3 ? -180 : -178, ADULT, HEAD_LIMIT);
            float[] expected = expectedBodyAndHead[tick - 1];
            assertEquals(expected[0], turn.body, EPSILON, "body at tick " + tick);
            assertEquals(expected[1], turn.head, EPSILON, "head at tick " + tick);
        }
        assertEquals(0, turn.recoveriesStarted);
    }

    @Test
    void theFirstTickIsNoGap() {
        long start = 4_000_000_000L;
        Turn turn = new Turn(0);
        turn.readHead(75, 0, 0);
        turn.beginTick(1, start, true);
        turn.finishTick(75, 75, 75, ADULT, HEAD_LIMIT);
        assertEquals(start, turn.lastTickTime);
        assertEquals(0, turn.recoveriesStarted);

        // The spawn packet sets the head directly. There need not be a head packet yet.
        turn.readHead(75, 0, 0);
        turn.beginTick(3, start + 2, true);
        turn.finishTick(75, 75, 75, ADULT, HEAD_LIMIT);
        assertEquals(1, turn.recoveriesStarted);
        assertEquals(75, turn.body, EPSILON);
        assertEquals(75, turn.head, EPSILON);

        // A first packet to zero can still have steps left when the animal comes back.
        turn.readHead(50, 0, 2);
        turn.beginTick(5, start + 4, true);
        turn.finishTick(75, 52, 50, ADULT, HEAD_LIMIT);
        assertEquals(60, turn.body, EPSILON);
        assertEquals(0, turn.head, EPSILON);
    }

    @Test
    void theServerSideNeverRecovers() {
        Turn client = standingAtZero(true, 5);
        client.readHead(60, 120, 2);
        client.beginTick(42, 46, true);
        client.finishTick(0, 58, 60, ADULT, HEAD_LIMIT);
        assertEquals(1, client.recoveriesStarted);
        assertEquals(15, client.body, EPSILON);
        assertEquals(120, client.head, EPSILON);

        Turn server = standingAtZero(false, 5);
        server.beginTick(42, 46, false);
        server.finishTick(0, 58, 60, ADULT, HEAD_LIMIT);
        assertEquals(0, server.recoveriesStarted);
        assertEquals(15, server.body, EPSILON);
        assertEquals(17, server.head, EPSILON);
    }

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

    private static Turn standingAtZero(boolean client, long time) {
        Turn turn = new Turn(0);
        if (client) {
            turn.readHead(0, 0, 0);
        }
        turn.beginTick(1, time, client);
        turn.finishTick(0, 0, 0, ADULT, HEAD_LIMIT);
        return turn;
    }
}
