package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.LevelBodies.Body;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/**
 * Which moves of a body are its own walk: only those take no step up onto a fence (F2.2). And who
 * walks on straight ahead past an animal that holds it.
 */
class BodyGuardTest {
    private static final DinoGroup WEST = new DinoGroup(20);
    private static final DinoGroup EAST = new DinoGroup(20);

    /**
     * The logged leader between two animals. It faces east, its way leads 6 degrees off that, and
     * the one in the north holds the turn.
     */
    @Test
    void pastAnAnimalOfAnotherHerdABodyWalksOnStraightAheadAndNotPastAMate() {
        assertTrue(isLetOnBetween(EAST, -95));
        assertFalse(isLetOnBetween(WEST, -95), "a mate");
        assertFalse(isLetOnBetween(EAST, -140), "its way leads 51 degrees off");
    }

    @Test
    void aBodyWithNoWayDoesNotWalkOnStraightAhead() {
        Body self = triceratops(65, WEST, 34.3615, 12.598, -89);
        Body blocker = triceratops(70, EAST, 35.1801, 10.0857, 90);
        LevelBodies bodies = snapshot(self, blocker);
        assertFalse(BodyGuard.goesStraightOn(bodies, self, blocker, 0, 0, false));
    }

    private static boolean isLetOnBetween(DinoGroup others, float wayYaw) {
        Body self = triceratops(65, WEST, 34.3615, 12.598, -89);
        Body north = triceratops(70, others, 35.1801, 10.0857, 90);
        Body south = triceratops(71, others, 33.54, 15.14, 90);
        LevelBodies bodies = snapshot(self, north, south);
        Vec3 way = Vec3.directionFromRotation(0, wayYaw);
        return BodyGuard.goesStraightOn(bodies, self, north, way.x, way.z, false);
    }

    private static Body triceratops(int id, DinoGroup herd, double x, double z, float yaw) {
        return TrunkGapTest.body(id, herd, TrunkGapTest.TRICERATOPS, 1, x, z, yaw);
    }

    private static LevelBodies snapshot(Body... all) {
        LevelBodies bodies = new LevelBodies();
        bodies.begin(1);
        for (Body body : all) {
            bodies.add(body);
        }
        return bodies;
    }

    @Test
    void aBodyWithForwardInputWalksAlsoWhenItGetsFaster() {
        assertTrue(BodyGuard.isOwnWalk(true, 0.09, 0.07));
    }

    @Test
    void aBodyThatGlidesAfterItsLastStepStillWalks() {
        assertTrue(BodyGuard.isOwnWalk(false, 0.04, 0.07));
    }

    @Test
    void aBodyThatGetsFasterWithNoInputIsPushed() {
        assertFalse(BodyGuard.isOwnWalk(false, 0.12, 0.07));
    }

    @Test
    void aBodyAtRestThatIsPushedDoesNotWalk() {
        assertFalse(BodyGuard.isOwnWalk(false, 0.05, 0));
    }

    @Test
    void aBodyThatACurrentPullsEvenlyDoesNotWalk() {
        assertFalse(BodyGuard.isOwnWalk(false, 0.07, 0.07));
    }
}
