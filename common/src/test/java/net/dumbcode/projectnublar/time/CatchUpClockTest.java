package net.dumbcode.projectnublar.time;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Plays a 20 TPS client against time packets, including late and repeated packets. */
final class CatchUpClockTest {
    private static final double EPSILON = 1.0E-8;

    /** One second of client ticks takes the server forward by exactly its tick rate. */
    static final class Server {
        private final int ticksPerSecond;
        private int clientTicks;
        private int elapsed;

        Server(int ticksPerSecond) {
            this.ticksPerSecond = ticksPerSecond;
        }

        void advance(CatchUpClock clock) {
            clock.tick();
            clientTicks++;
            int next = clientTicks * ticksPerSecond / 20;
            if (next != elapsed && next % 20 == 0) {
                clock.serverTime(100 + next);
            }
            elapsed = next;
        }
    }

    @Test
    void withAHealthyServerTheClockIsTheGameTime() {
        CatchUpClock clock = new CatchUpClock();
        clock.restart(100);
        Server server = new Server(20);
        for (int tick = 1; tick <= 100; tick++) {
            server.advance(clock);
            for (int frame = 0; frame < 4; frame++) {
                float part = frame / 4.0F;
                assertEquals(100 + tick + part, clock.at(part), EPSILON);
            }
        }
    }

    @Test
    void anExtraPacketAtAnUnpauseOnAHealthyServerChangesNothing() {
        for (int phase = 0; phase < 20; phase++) {
            CatchUpClock clock = new CatchUpClock();
            clock.restart(100);
            Server server = new Server(20);
            double previous = 100;
            for (int tick = 0; tick < 80; tick++) {
                if (tick == 20 + phase) {
                    // No ticks run in the pause. The client can tick once before it receives
                    // the time sent just before the server's first tick after the pause.
                    clock.tick();
                    clock.serverTime(100 + server.elapsed);
                } else {
                    server.advance(clock);
                }
                double shown = clock.at(0);
                String sample = "pause phase " + phase + ", client tick " + tick;
                assertEquals(100 + server.elapsed, shown, 1.0, sample);
                assertTrue(shown >= previous, sample);
                previous = shown;
            }
        }
    }

    @Test
    void at15And10And5TicksPerSecondTheShownTimeNeverFalls() {
        for (int rate : new int[] {15, 10, 5}) {
            CatchUpClock clock = new CatchUpClock();
            clock.restart(100);
            Server server = new Server(rate);
            double last = 100;
            for (int tick = 0; tick < 400; tick++) {
                server.advance(clock);
                for (int frame = 0; frame < 4; frame++) {
                    double shown = clock.at(frame / 4.0F);
                    assertTrue(shown >= last, "time fell at " + rate + " TPS");
                    last = shown;
                }
            }
            assertTrue(last >= 100 + 20 * rate, "clock stopped at " + rate + " TPS");
        }
    }

    @Test
    void fromTheSecondPacketAfterASlowdownItIsAtMost10TicksAheadOfTheServer() {
        checkLead(40, 120, 10);
    }

    @Test
    void beforeThatItIsAtMost20Ahead() {
        checkLead(0, 40, 20);
    }

    private static void checkLead(int start, int end, int limit) {
        for (int rate : new int[] {15, 10, 5}) {
            CatchUpClock clock = new CatchUpClock();
            clock.restart(100);
            Server server = new Server(rate);
            while (server.elapsed < end) {
                server.advance(clock);
                if (server.elapsed >= start) {
                    double ahead = clock.at(1) - (100 + server.elapsed);
                    assertTrue(ahead <= limit, rate + " TPS, ahead by " + ahead);
                }
            }
        }
    }

    @Test
    void aServerThatHangsFor5SecondsMakesTheClockWaitAndThenGoOn() {
        CatchUpClock clock = new CatchUpClock();
        clock.restart(100);
        for (int tick = 1; tick <= 100; tick++) {
            clock.tick();
            if (tick >= 20) {
                assertEquals(120, clock.at(0), EPSILON);
            }
        }
        Server server = new Server(20);
        for (int tick = 0; tick < 20; tick++) {
            server.advance(clock);
        }
        assertEquals(120, clock.at(0), EPSILON);
        server.advance(clock);
        assertEquals(121, clock.at(0), EPSILON);
    }

    @Test
    void aFrozenOrPausedGameAddsNothing() {
        CatchUpClock clock = new CatchUpClock();
        clock.restart(100);
        clock.tick();
        // The loader supplies frames but no normal tick while paused or frozen.
        for (int frame = 0; frame < 100; frame++) {
            assertEquals(101.25, clock.at(0.25F), EPSILON);
        }
        for (int frame = 0; frame < 100; frame++) {
            assertEquals(102, clock.at(1), EPSILON);
        }
        clock.tick();
        assertEquals(102.25, clock.at(0.25F), EPSILON);
    }

    @Test
    void aPacketWithTheSameTimeWhileFrozenChangesNothing() {
        CatchUpClock clock = new CatchUpClock();
        clock.restart(100);
        Server server = new Server(10);
        for (int tick = 0; tick < 40; tick++) {
            server.advance(clock);
        }
        double frozen = clock.at(1);
        clock.serverTime(120);
        assertEquals(frozen, clock.at(1), EPSILON);
        clock.tick();
        clock.tick();
        // The first step is 1. The second sees a half-tick lead at the old rate.
        assertEquals(121.95, clock.at(0), EPSILON);
    }

    @Test
    void aNewWorldStartsAtItsOwnTime() {
        CatchUpClock clock = new CatchUpClock();
        clock.restart(100);
        clock.tick();
        assertEquals(101.75, clock.at(0.75F), EPSILON);
        clock.restart(3);
        assertEquals(3, clock.at(0), EPSILON);
        assertEquals(3.5, clock.at(0.5F), EPSILON);
    }

    @Test
    void theStepIsNeverAbove2() {
        CatchUpClock clock = new CatchUpClock();
        clock.restart(100);
        clock.serverTime(140);
        clock.tick();
        // A large gap skips to the estimate before the first step.
        assertEquals(142, clock.at(0), EPSILON);
        assertEquals(144, clock.at(1), EPSILON);
        for (int tick = 0; tick < 20; tick++) {
            clock.tick();
            double start = clock.at(0);
            assertTrue(clock.at(1) - start <= 2 + EPSILON);
        }
    }

    @Test
    void aServerThatStopsRightAfterAPacketLeavesTheClockAtMost20TicksPastThatPacket() {
        CatchUpClock clock = new CatchUpClock();
        clock.restart(80);
        for (int tick = 0; tick < 20; tick++) {
            clock.tick();
        }
        clock.serverTime(100);
        for (int tick = 1; tick <= 100; tick++) {
            clock.tick();
            for (float part : new float[] {0, 0.25F, 0.75F, 1}) {
                double shown = clock.at(part);
                assertTrue(shown <= 120, "tick " + tick + " showed " + shown);
                if (tick == 20) {
                    assertEquals(120, shown, EPSILON);
                }
            }
        }
        Server server = new Server(5);
        double last = 120;
        for (int tick = 0; tick < 160; tick++) {
            server.advance(clock);
            double shown = clock.at(0.5F);
            assertTrue(shown >= last);
            last = shown;
        }
        assertTrue(last > 120);
    }

    @Test
    void aSampleBeforeInAndAfterAFreezeNeverFalls() {
        CatchUpClock clock = new CatchUpClock();
        clock.restart(100);
        assertEquals(100.75, clock.at(0.75F), EPSILON);
        assertEquals(101, clock.at(1), EPSILON);
        assertEquals(101, clock.at(0.25F), EPSILON);
        clock.tick();
        assertEquals(101.25, clock.at(0.25F), EPSILON);
    }
}
