package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.UUID;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.LevelBodies.Body;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** A herd steers by offsets and speeds only, so it moves the same at any place in the world. */
class SteeringShiftTest {
    private static final int ANIMALS = 100;
    private static final double ATTRIBUTE = Dinosaur.BASE_MOVEMENT_SPEED;
    private static final double TOLERANCE = 1.0E-9;

    /** What the steering gets from the bodies for one animal. */
    private record Steering(int heading, String crowded, double free, double speed, Vec3 away) {}

    @Test
    void aSlowWalkerDoesNotKeepAHeadingThatTheGuardRefuses() {
        // Body 2 stands ahead with 1.55 between the trunks. In 10 ticks a walker of 0.05 comes to
        // 1.05, and the guard looks 0.6 ahead, to 0.95.
        Body self = TrunkGapTest.gallimimus(1, 0, 0, 0);
        LevelBodies level = new LevelBodies();
        level.begin(1);
        level.add(self);
        level.add(TrunkGapTest.gallimimus(2, 0, 3.18, 0));
        assertNotNull(level.blockerAt(self, 0, 1, HerdMoveControl.GUARD_AHEAD, false), "the guard");
        HerdSteering steering = new HerdSteering(null, new HerdMoveControl(null));
        assertNotNull(steering.crowderOn(level, self, 0, 0.05, ATTRIBUTE), "the steering");
    }

    @Test
    void aHeadingWhoseTurnSwingsTheTrunkIntoAMateIsClosedUnlessTheAnimalMakesRoom() {
        // The mate stands 2.2 beside the body. A half turn sweeps past it, clear at both ends.
        Body self = TrunkGapTest.gallimimus(1, 0, 0, -10);
        LevelBodies level = new LevelBodies();
        level.begin(1);
        level.add(self);
        level.add(TrunkGapTest.gallimimus(2, 2.2, 0, 0));
        int back = 6;
        assertEquals(-1, ContextSteering.dirZ(back), TOLERANCE);
        HerdMoveControl control = new HerdMoveControl(null);
        HerdSteering steering = new HerdSteering(null, control);
        steering.steerTo(0, -5, 1);
        Body holder = steering.crowderOn(level, self, back, 0.05, ATTRIBUTE);
        assertNotNull(holder);
        assertEquals(2, holder.entityId());
        assertNull(steering.crowderOn(level, self, 0, 0.05, ATTRIBUTE), "straight on");

        steering.stepBackTo(0, -5, 1);
        assertNull(steering.crowderOn(level, self, back, 0.05, ATTRIBUTE), "a step back");
        steering.steerTo(0, -5, 1);
        assertNotNull(steering.crowderOn(level, self, back, 0.05, ATTRIBUTE), "it walks again");

        control.requestSideStep(0, -5);
        assertNull(steering.crowderOn(level, self, back, 0.05, ATTRIBUTE), "a side step");
    }

    @Test
    void aFormationOfOneHundredSteersTheSameAtTheOriginAndTenThousandBlocksAway() {
        Steering[] atOrigin = steer(0, 0);
        // The second value moves the animals to other places in the cells of the grid, too.
        Steering[] farAway = steer(10_000, -10_003);
        int crowdedAnimals = 0;
        int followers = 0;
        for (int i = 0; i < ANIMALS; i++) {
            Steering here = atOrigin[i];
            Steering there = farAway[i];
            String who = "animal " + i;
            assertEquals(here.heading(), there.heading(), who);
            assertEquals(here.crowded(), there.crowded(), who);
            assertEquals(here.free(), there.free(), TOLERANCE, who);
            assertEquals(here.speed(), there.speed(), TOLERANCE, who);
            assertEquals(here.away().x, there.away().x, TOLERANCE, who);
            assertEquals(here.away().z, there.away().z, TOLERANCE, who);
            crowdedAnimals += here.crowded().contains("1") ? 1 : 0;
            followers += here.free() < ContextSteering.MATCH_RANGE ? 1 : 0;
        }
        // The formation is close enough that the bodies decide something.
        assertTrue(crowdedAnimals > 50, "crowded: " + crowdedAnimals);
        assertTrue(followers > 50, "followers: " + followers);
    }

    /** Rows of three that walk along z, not quite in line and at different speeds. */
    private static Steering[] steer(double shiftX, double shiftZ) {
        LevelBodies level = new LevelBodies();
        for (int tick = 0; tick < 2; tick++) {
            level.begin(tick);
            for (int i = 0; i < ANIMALS; i++) {
                double x = 2.9 * (i % 3) + 0.31 * Math.sin(7 * i);
                double z = -3.1 * (i / 3) + 0.42 * Math.cos(5 * i);
                double speed = 0.09 + 0.05 * Math.sin(3 * i);
                float yaw = (float) (12 * Math.sin(11 * i));
                level.add(
                        TrunkGapTest.gallimimus(i + 1, shiftX + x, shiftZ + z + speed * tick, yaw));
            }
        }
        Steering[] result = new Steering[ANIMALS];
        for (int i = 0; i < ANIMALS; i++) {
            result[i] = steer(level, level.bodyOf(new UUID(0, i + 1)));
        }
        return result;
    }

    private static Steering steer(LevelBodies level, Body self) {
        HerdSteering steering = new HerdSteering(null, new HerdMoveControl(null));
        double pace = GroundSpeed.groundSpeed(TravelOrder.CATCH_UP_SPEED, ATTRIBUTE);
        boolean[] masked = new boolean[ContextSteering.HEADINGS];
        double[] danger = new double[ContextSteering.HEADINGS];
        for (int heading = 0; heading < masked.length; heading++) {
            masked[heading] = steering.crowderOn(level, self, heading, pace, ATTRIBUTE) != null;
            boolean isNearMate =
                    level.anyWithin(
                            self,
                            self.x() + ContextSteering.dirX(heading),
                            self.z() + ContextSteering.dirZ(heading),
                            2.7);
            danger[heading] = isNearMate ? ContextSteering.DANGER_NEAR_MEMBER : 0;
        }
        int pick = ContextSteering.pick(0, 1, self.yaw(), ContextSteering.STOP, masked, danger, 10);
        Body ahead = level.nearestAhead(self, 0, 1, ContextSteering.MATCH_RANGE);
        double free = ahead == null ? ContextSteering.MATCH_RANGE : level.freeTo(self, ahead, 0, 1);
        double speed =
                ahead == null
                        ? pace
                        : ContextSteering.matchedSpeed(pace, ahead.speedAlong(0, 1), free, 0.03);
        String crowded = Arrays.toString(masked).replace("true", "1").replace("false", "0");
        return new Steering(pick, crowded, free, speed, HerdSpacing.away(level.inside(self)));
    }
}
