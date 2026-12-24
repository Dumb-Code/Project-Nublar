package net.dumbcode.projectnublar.time;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.EggModels;
import net.dumbcode.projectnublar.api.dinosaur.EggOpening;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.machine.rule.DoorSwing;
import net.dumbcode.projectnublar.machine.rule.RunClock;
import net.dumbcode.projectnublar.time.CatchUpClockTest.Server;
import org.joml.Matrix4f;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The first late packet arrives in the middle of each motion. */
final class ClockMotionTest {
    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    private static double[] samples(int rate) {
        CatchUpClock clock = new CatchUpClock();
        clock.restart(100);
        Server server = new Server(rate);
        for (int tick = 0; tick < 16; tick++) {
            server.advance(clock);
        }
        double[] times = new double[240 * 4];
        for (int frame = 0; frame < times.length; frame++) {
            times[frame] = clock.at((frame % 4) / 4.0F);
            if (frame % 4 == 3) {
                server.advance(clock);
            }
        }
        return times;
    }

    @Test
    void theDoorOnlySwingsForwardAndOpensOnce() {
        for (int rate : new int[] {15, 10, 5}) {
            float previous = 0;
            int ends = 0;
            for (double now : samples(rate)) {
                float angle = DoorSwing.angle(true, 115, 0, (long) now, ClientClock.part(now));
                assertTrue(angle >= previous);
                if (angle == 90 && previous < 90) {
                    ends++;
                }
                previous = angle;
            }
            assertEquals(1, ends);
        }
    }

    @Test
    void thePrintedFractionNeverFallsWhenTheServerCorrectsTheTime() {
        RunClock print = new RunClock(100, 0, 60, true);
        for (int rate : new int[] {15, 10, 5}) {
            float previous = 0;
            for (double now : samples(rate)) {
                float fraction = print.fractionAt((long) now, ClientClock.part(now));
                assertTrue(fraction >= previous);
                previous = fraction;
            }
            assertEquals(1, previous, 1.0E-6F);
        }
    }

    @Test
    void theCapTurnsForwardAndThePieceComesToRestOnce() {
        Matrix4f rest = EggOpening.piecePose(EggModels.NORMAL, 0, 60);
        for (int rate : new int[] {15, 10, 5}) {
            float previousTurn = 0;
            boolean resting = false;
            int ends = 0;
            for (double now : samples(rate)) {
                float ticks = (float) (now - 92);
                Matrix4f pose = EggOpening.piecePose(EggModels.NORMAL, 0, ticks);
                // The cap turns one way until impact. Its loose pieces then bounce.
                if (ticks <= 37) {
                    float turn = -pose.m02();
                    assertTrue(turn >= previousTurn);
                    previousTurn = turn;
                }
                boolean atRest = pose.equals(rest);
                if (atRest && !resting) {
                    ends++;
                }
                resting = atRest;
            }
            assertTrue(previousTurn > 0);
            assertTrue(resting);
            assertEquals(1, ends);
        }
    }

    @Test
    void theBabyOnlyGrowsAndFinishesItsClimbOnce() {
        EggOpening.BabyPose standing = new EggOpening.BabyPose(1, 0, 0, 0);
        for (int rate : new int[] {15, 10, 5}) {
            float previous = 0;
            boolean finished = false;
            int ends = 0;
            for (double now : samples(rate)) {
                EggOpening.BabyPose pose = EggOpening.baby(Dinosaur.eggClimbTicks(now, 150));
                assertTrue(pose.scale() >= previous);
                previous = pose.scale();
                if (pose.equals(standing) && !finished) {
                    ends++;
                }
                finished = pose.equals(standing);
            }
            assertTrue(finished);
            assertEquals(1, ends);
        }
    }

    @Test
    void theClimbNeverGoesBackAcrossAFreeze() {
        CatchUpClock clock = new CatchUpClock();
        clock.restart(130);
        EggOpening.BabyPose before = climb(clock, 0.75F);
        EggOpening.BabyPose frozen = climb(clock, 1);
        EggOpening.BabyPose thawed = climb(clock, 0.25F);
        assertTrue(frozen.scale() > before.scale());
        assertEquals(frozen, thawed);
        clock.tick();
        assertTrue(climb(clock, 0.25F).scale() > thawed.scale());
    }

    private static EggOpening.BabyPose climb(CatchUpClock clock, float partialTick) {
        return EggOpening.baby(Dinosaur.eggClimbTicks(clock.at(partialTick), 160));
    }
}
