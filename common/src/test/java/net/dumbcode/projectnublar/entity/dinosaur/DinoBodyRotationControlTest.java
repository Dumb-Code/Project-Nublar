package net.dumbcode.projectnublar.entity.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.dumbcode.projectnublar.entity.dinosaur.DinoBodyRotationControl.Turn;
import org.junit.jupiter.api.Test;

/** The control takes the head before vanilla and eases the turn after vanilla. */
class DinoBodyRotationControlTest {
    private static final float EPSILON = 0.0001F;
    private static final double ADULT = 10;
    private static final int HEAD_LIMIT = 2;
    private static final float NO_PACKET = Float.NaN;

    @Test
    void anAnimalWhoseTicksWereLeftOutFacesItsRealDirectionWithin20Ticks() {
        Turn turn = standingAtZero(true, 100);

        // No ticks from 101 through 140. The head is only a third of the way round.
        turn.beginTick(141, true, -60, -180);
        turn.finishTick(0, -58, -60, ADULT, HEAD_LIMIT);
        assertEquals(-15, turn.body, EPSILON);
        assertEquals(-180, turn.head, EPSILON);
        assertEquals(141, turn.lastTickTime);
        assertEquals(1, turn.recoveriesStarted);

        // The animal stands. Vanilla waits ten ticks after the last large head turn.
        turn.beginTick(142, true, -180, -180);
        turn.finishTick(turn.body, -178, -180, ADULT, HEAD_LIMIT);
        for (int tick = 3; tick <= 12; tick++) {
            turn.beginTick(140 + tick, true, -180, NO_PACKET);
            turn.finishTick(turn.body, turn.body, -180, ADULT, HEAD_LIMIT);
            assertEquals(-180, turn.head, EPSILON);
        }

        // Vanilla then closes the head limit by 0.2 degrees per tick.
        float[] vanilla = {-178.2F, -178.4F, -178.6F, -178.8F, -179, -179.2F, -179.4F, -179.6F};
        for (int tick = 13; tick <= 20; tick++) {
            turn.beginTick(140 + tick, true, -180, NO_PACKET);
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
        turn.beginTick(2, true, -60, -180);
        turn.finishTick(0, -58, -60, ADULT, HEAD_LIMIT);
        turn.beginTick(3, true, -180, -180);
        turn.finishTick(turn.body, -178, -180, ADULT, HEAD_LIMIT);
        turn.beginTick(4, true, -180, NO_PACKET);
        turn.finishTick(turn.body, turn.body, -180, ADULT, HEAD_LIMIT);
        assertEquals(-45, turn.body, EPSILON);

        // A new target must not restart the 20 ticks.
        for (int tick = 4; tick <= 20; tick++) {
            boolean right = tick % 2 == 0;
            turn.beginTick(tick + 1, true, -60, right ? 90 : -90);
            turn.finishTick(turn.body, turn.body, -60, ADULT, HEAD_LIMIT);
            assertEquals(right ? -30 : -45, turn.body, EPSILON, "body at tick " + tick);
            assertEquals(right ? 90 : -90, turn.head, EPSILON, "head at tick " + tick);
        }
        turn.beginTick(22, true, 90, 90);
        turn.finishTick(turn.body, -30, 90, ADULT, HEAD_LIMIT);
        assertEquals(-30, turn.body, EPSILON);
        assertEquals(-28, turn.head, EPSILON);
        assertEquals(1, turn.recoveriesStarted);

        // A second gap can follow the final, clamped step with no further packet.
        turn.beginTick(23, true, 90, NO_PACKET);
        turn.finishTick(turn.body, -30, 90, ADULT, HEAD_LIMIT);
        assertEquals(-28, turn.head, EPSILON);
        turn.beginTick(25, true, -28, NO_PACKET);
        turn.finishTick(turn.body, -30, -28, ADULT, HEAD_LIMIT);
        assertEquals(-15, turn.body, EPSILON);
        assertEquals(90, turn.head, EPSILON);
        assertEquals(2, turn.recoveriesStarted);
    }

    @Test
    void aPacketThatComesWhileTheHeadStillMovesReplacesTheDirection() {
        Turn turn = standingAtZero(true, 10);
        double hatchling = 20;
        turn.beginTick(51, true, 30, 90);
        turn.finishTick(0, 28, 30, hatchling, HEAD_LIMIT);
        assertEquals(30, turn.body, EPSILON);
        assertEquals(90, turn.head, EPSILON);

        // The head is at 30 degrees again, this time on the way from 90 to -90.
        turn.beginTick(52, true, 30, -90);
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
            turn.beginTick(tick, true, head, tick < 3 ? -180 : NO_PACKET);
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
        Turn turn = new Turn();
        turn.beginTick(start, true, 75, NO_PACKET);
        turn.finishTick(75, 75, 75, ADULT, HEAD_LIMIT);
        assertEquals(start, turn.lastTickTime);
        assertEquals(0, turn.recoveriesStarted);

        // The spawn packet sets the head directly. There need not be a head packet yet.
        turn.beginTick(start + 2, true, 75, NO_PACKET);
        turn.finishTick(75, 75, 75, ADULT, HEAD_LIMIT);
        assertEquals(1, turn.recoveriesStarted);
        assertEquals(75, turn.body, EPSILON);
        assertEquals(75, turn.head, EPSILON);
    }

    @Test
    void theServerSideNeverRecovers() {
        Turn client = standingAtZero(true, 5);
        client.beginTick(46, true, 60, 120);
        client.finishTick(0, 58, 60, ADULT, HEAD_LIMIT);
        assertEquals(1, client.recoveriesStarted);
        assertEquals(15, client.body, EPSILON);
        assertEquals(120, client.head, EPSILON);

        Turn server = standingAtZero(false, 5);
        server.beginTick(46, false, 60, 120);
        server.finishTick(0, 58, 60, ADULT, HEAD_LIMIT);
        assertEquals(0, server.recoveriesStarted);
        assertEquals(15, server.body, EPSILON);
        assertEquals(17, server.head, EPSILON);
    }

    private static Turn standingAtZero(boolean client, long time) {
        Turn turn = new Turn();
        turn.beginTick(time, client, 0, NO_PACKET);
        turn.finishTick(0, 0, 0, ADULT, HEAD_LIMIT);
        return turn;
    }
}
