package net.dumbcode.projectnublar.entity.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import org.junit.jupiter.api.Test;

class YoungGuardTest {
    @Test
    void onlyAStepUpThatIsHigherThanTheLeastOneIsAHighStep() {
        assertTrue(YoungGuard.isHighStep(2, 2.5));
        assertFalse(YoungGuard.isHighStep(1, 2.5), "each animal can take it");
        assertFalse(YoungGuard.isHighStep(-2, 2.5), "a way down");
        assertFalse(YoungGuard.isHighStep(4, 2.5), "it was moved");
        assertFalse(YoungGuard.isHighStep(Double.NaN, 2.5), "the first tick");
    }

    /** A fence at x 13, from z 4 to z 20, and one at z 20: the young stands inside the corner. */
    @Test
    void theWayToAYoungThatLeansOnAFenceEndsBesideTheFence() {
        Predicate<BlockPos> isFree = at -> at.getX() != 13 && at.getZ() != 20;
        BlockPos inside = new BlockPos(12, 64, 12);
        BlockPos outside = new BlockPos(14, 64, 12);
        BlockPos fence = new BlockPos(13, 64, 12);
        Vec3 post = new Vec3(0.5, 0.75, 0.5);
        assertEquals(
                inside, YoungGuard.besideObstacle(new Vec3(13.07, 64, 12.2), fence, post, isFree));
        assertEquals(
                outside,
                YoungGuard.besideObstacle(new Vec3(13.9, 64, 12.2), fence, post, isFree),
                "on the other side");
        assertEquals(
                inside,
                YoungGuard.besideObstacle(new Vec3(13.2, 64, 12.02), fence, post, isFree),
                "the nearest block is a fence too");
        assertEquals(
                new BlockPos(12, 64, 19),
                YoungGuard.besideObstacle(
                        new Vec3(13.1, 64, 20.1), new BlockPos(13, 64, 20), post, isFree),
                "in the corner");
        assertEquals(
                fence,
                YoungGuard.besideObstacle(new Vec3(13.07, 64, 12.2), fence, post, at -> false),
                "no free block");
        // The door fills x 13 to 13.19, and the young stands behind it.
        Vec3 door = new Vec3(0.09, 0.5, 0.5);
        assertEquals(
                outside,
                YoungGuard.besideObstacle(new Vec3(13.4, 64, 12.4), fence, door, isFree),
                "a closed door stands at the edge of its block");
    }

    /** Steps begin at x 15 and at z 15, and others end at x 5 and at z 5. */
    @Test
    void aWideAdultGoesWhereItHasRoomBesideAYoungAtTheFootOfAStep() {
        Predicate<BlockPos> isFree =
                at -> at.getX() > 5 && at.getX() < 15 && at.getZ() > 5 && at.getZ() < 15;
        BlockPos open = new BlockPos(10, 64, 10);
        assertEquals(open, YoungGuard.roomBeside(open, 3, isFree), "in the open");
        assertEquals(
                new BlockPos(12, 64, 10),
                YoungGuard.roomBeside(new BlockPos(14, 64, 10), 3, isFree),
                "the step is in the east");
        assertEquals(
                new BlockPos(10, 64, 12),
                YoungGuard.roomBeside(new BlockPos(10, 64, 13), 3, isFree),
                "one block before the step in the south");
        assertEquals(
                new BlockPos(12, 64, 12),
                YoungGuard.roomBeside(new BlockPos(14, 64, 14), 3, isFree),
                "in the corner");
        BlockPos west = new BlockPos(6, 64, 6);
        assertEquals(west, YoungGuard.roomBeside(west, 3, isFree), "steps in the west and north");
        BlockPos foot = new BlockPos(14, 64, 10);
        assertEquals(foot, YoungGuard.roomBeside(foot, 1, isFree), "a narrow adult");
        assertEquals(foot, YoungGuard.roomBeside(foot, 3, at -> false), "no room anywhere");
    }

    /** A block in land that is not loaded counts as not free, here from x 16 on. */
    @Test
    void aYoungAtTheEdgeOfTheLoadedLandGivesAGoalWithTheWholeAdultInLoadedLand() {
        Predicate<BlockPos> isLoaded = at -> at.getX() < 16;
        for (int x = 11; x < 16; x++) {
            BlockPos goal = YoungGuard.roomBeside(new BlockPos(x, 64, 10), 3, isLoaded);
            assertEquals(new BlockPos(Math.min(x, 13), 64, 10), goal, "for a young at x " + x);
        }
    }

    @Test
    void aSlabUnderAYoungIsNoObstacleAndAFenceBesideItIsOne() {
        assertTrue(YoungGuard.isUnderfoot(Shapes.empty(), 64, 64), "air, or an open gate");
        assertTrue(YoungGuard.isUnderfoot(Shapes.box(0, 0, 0, 1, 0.5, 1), 64, 64.5), "a slab");
        assertFalse(
                YoungGuard.isUnderfoot(Shapes.box(0.375, 0, 0.375, 0.625, 1.5, 0.625), 64, 64),
                "a fence, a wall or a closed gate");
    }

    /** The adult jumped over a fence at x 13, from (12, 12) to (15, 13.5). */
    @Test
    void aYoungFartherAlongTheFenceIsStillBehindASlantedJump() {
        Vec3 middle = new Vec3(13.5, 64, 12.75);
        Vec3 way = YoungGuard.acrossObstacle(new Vec3(3, 0, 1.5));
        assertTrue(YoungGuard.isBefore(new Vec3(12.5, 64, 18), middle, way));
        assertTrue(YoungGuard.isBefore(new Vec3(12.5, 64, 6), middle, way));
        assertFalse(YoungGuard.isBefore(new Vec3(14.5, 64, 6), middle, way));

        Vec3 south = YoungGuard.acrossObstacle(new Vec3(0.5, 0, -3));
        assertTrue(YoungGuard.isBefore(new Vec3(20, 64, 13), middle, south));
        assertFalse(YoungGuard.isBefore(new Vec3(4, 64, 12), middle, south));
    }
}
